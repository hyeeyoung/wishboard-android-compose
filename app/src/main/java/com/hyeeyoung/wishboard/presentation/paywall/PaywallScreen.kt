package com.hyeeyoung.wishboard.presentation.paywall

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.designsystem.component.WishBoardGlobalSnackbarMessage
import com.hyeeyoung.wishboard.designsystem.component.button.WishBoardWideButton
import com.hyeeyoung.wishboard.designsystem.component.topbar.WishBoardTopBar
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardTopBarModel
import com.hyeeyoung.wishboard.presentation.util.annotation.DefaultPreview
import com.hyeeyoung.wishboard.presentation.util.constant.WishBoardUrl
import com.hyeeyoung.wishboard.presentation.util.extension.moveToWebView
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable
import com.hyeeyoung.wishboard.presentation.util.extension.safePopBackStack
import com.hyeeyoung.wishboard.presentation.util.extension.setPriceFormat
import java.time.LocalDate

@Composable
fun PaywallScreen(navController: NavController, viewModel: PaywallViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()

    WishBoardGlobalSnackbarMessage(snackbarChannel = viewModel.snackBarChannel)

    LaunchedEffect(Unit) {
        viewModel.event.collect { event ->
            when (event) {
                PaywallEvent.Subscribed -> navController.safePopBackStack()
            }
        }
    }

    PaywallScreen(
        uiState = uiState,
        onClickClose = navController::safePopBackStack,
        onClickPlan = viewModel::selectPlan,
        onClickPurchase = { viewModel.purchase(activity) },
        onClickRestore = viewModel::restorePurchases,
        // TODO 컬렉션과 폴더 차이 안내 바텀시트가 구현되면 연결한다.
        onClickCollectionGuide = {},
        // TODO 구독 유의사항 화면이 구현되면 연결한다.
        onClickSubscriptionNotice = {},
        onClickTerms = {
            navController.moveToWebView(title = WishBoardUrl.TERMS.title, url = WishBoardUrl.TERMS.url)
        },
        onClickPrivacyPolicy = {
            navController.moveToWebView(
                title = WishBoardUrl.PRIVACY_POLICY.title,
                url = WishBoardUrl.PRIVACY_POLICY.url,
            )
        },
    )
}

@Composable
fun PaywallScreen(
    uiState: PaywallUiState,
    onClickClose: () -> Unit,
    onClickPlan: (PaywallPlan) -> Unit,
    onClickPurchase: () -> Unit,
    onClickRestore: () -> Unit,
    onClickCollectionGuide: () -> Unit,
    onClickSubscriptionNotice: () -> Unit,
    onClickTerms: () -> Unit,
    onClickPrivacyPolicy: () -> Unit,
) {
    Scaffold(
        containerColor = WishBoardTheme.colors.white,
        topBar = {
            WishBoardTopBar(
                topBarModel = WishBoardTopBarModel(
                    startIcon = WishBoardTopBarModel.TopBarIcon.CLOSE,
                    onClickStartIcon = onClickClose,
                ),
            )
        },
        bottomBar = {
            PurchaseBar(
                uiState = uiState,
                onClickPurchase = onClickPurchase,
                onClickRestore = onClickRestore,
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = paddingValues.calculateTopPadding(),
                    // 하단 결제 영역 위쪽의 그라데이션은 스크롤되는 내용 위에 겹쳐 보여야 한다.
                    bottom = (paddingValues.calculateBottomPadding() - BOTTOM_GRADIENT_HEIGHT).coerceAtLeast(0.dp),
                )
                .verticalScroll(rememberScrollState()),
        ) {
            Introduction()

            FeaturePreviewPager(
                modifier = Modifier.padding(bottom = 64.dp),
                previews = listOf(R.drawable.img_paywall_collection_preview to COLLECTION_PREVIEW_ASPECT_RATIO),
            )

            Text(
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 32.dp),
                text = "위시템은 모두 얼마일까?\n폴더 내 아이템의 총 가격을\n확인해 보세요",
                style = WishBoardTheme.typography.suitH0,
                color = WishBoardTheme.colors.gray700,
            )

            FeaturePreviewPager(
                modifier = Modifier.padding(top = 32.dp, bottom = 64.dp),
                previews = listOf(R.drawable.img_paywall_total_price_preview to TOTAL_PRICE_PREVIEW_ASPECT_RATIO),
            )

            PlusFeatures(
                highlightedFeature = uiState.entryPoint.feature,
                onClickCollectionGuide = onClickCollectionGuide,
            )

            PlanOptions(uiState = uiState, onClickPlan = onClickPlan)

            PurchaseNotice(
                onClickSubscriptionNotice = onClickSubscriptionNotice,
                onClickTerms = onClickTerms,
                onClickPrivacyPolicy = onClickPrivacyPolicy,
            )

            Spacer(modifier = Modifier.height(BOTTOM_GRADIENT_HEIGHT))
        }
    }
}

@Composable
private fun Introduction() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(
            modifier = Modifier
                .height(26.dp)
                .background(color = WishBoardTheme.colors.gray700, shape = RoundedCornerShape(13.dp))
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Wish Board Plus",
                style = WishBoardTheme.typography.montserratB1.copy(fontSize = 12.sp, lineHeight = 14.sp),
                color = WishBoardTheme.colors.white,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "컬렉션으로 여러 폴더를\n하나로 모아 정리해 보세요",
                style = WishBoardTheme.typography.suitH0,
                color = WishBoardTheme.colors.gray700,
            )
            Text(
                text = "신발 › 부츠 · 로퍼처럼 카테고리를 한 단계 더 나눠 정리할 수 있어요.",
                style = WishBoardTheme.typography.suitD1.copy(lineHeight = 22.sp),
                color = WishBoardTheme.colors.gray600,
            )
        }
    }
}

/**
 * Plus 기능 미리보기 이미지. 이미지가 여러 장이면 좌우로 넘겨볼 수 있고 인디케이터를 노출한다.
 * @param previews 이미지 리소스와 가로/세로 비율
 */
@Composable
private fun FeaturePreviewPager(previews: List<Pair<Int, Float>>, modifier: Modifier = Modifier) {
    val pagerState = rememberPagerState { previews.size }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalPager(state = pagerState) { page ->
            val (imageRes, aspectRatio) = previews[page]
            FeaturePreviewImage(imageRes = imageRes, aspectRatio = aspectRatio)
        }

        if (previews.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(previews.size) { page ->
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(
                                color = if (page == pagerState.currentPage) {
                                    WishBoardTheme.colors.gray700
                                } else {
                                    WishBoardTheme.colors.gray150
                                },
                                shape = CircleShape,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturePreviewImage(@DrawableRes imageRes: Int, aspectRatio: Float) {
    Image(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .aspectRatio(aspectRatio),
        painter = painterResource(id = imageRes),
        contentDescription = null,
        contentScale = ContentScale.FillWidth,
    )
}

@Composable
private fun PlusFeatures(highlightedFeature: PlusFeature?, onClickCollectionGuide: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontFamily = WishBoardTheme.typography.montserratH2.fontFamily)) { append("Plus ") }
                append("전용 혜택이예요!")
            },
            style = WishBoardTheme.typography.suitH2.copy(lineHeight = 20.sp),
            color = WishBoardTheme.colors.gray700,
        )

        PlusFeature.entries.forEach { feature ->
            PlusFeatureItem(
                feature = feature,
                isHighlighted = feature == highlightedFeature,
                onClickCollectionGuide = onClickCollectionGuide,
            )
        }
    }
}

@Composable
private fun PlusFeatureItem(feature: PlusFeature, isHighlighted: Boolean, onClickCollectionGuide: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(color = WishBoardTheme.colors.gray700, shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_check_small_white),
                contentDescription = null,
                tint = Color.Unspecified,
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = feature.title,
                    style = WishBoardTheme.typography.suitH3,
                    color = WishBoardTheme.colors.gray700,
                )

                if (isHighlighted) {
                    Text(
                        modifier = Modifier
                            .background(color = WishBoardTheme.colors.green200, shape = RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        text = "지금 보는 기능",
                        style = WishBoardTheme.typography.suitH5.copy(lineHeight = 14.sp),
                        color = HighlightBadgeTextColor,
                    )
                }
            }

            Text(
                text = feature.description,
                style = WishBoardTheme.typography.suitD2M,
                color = WishBoardTheme.colors.gray300,
            )

            if (feature == PlusFeature.COLLECTION) {
                Row(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .noRippleClickable { onClickCollectionGuide() },
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "컬렉션과 폴더, 어떻게 다른가요",
                        style = WishBoardTheme.typography.suitB3.copy(
                            lineHeight = 16.sp,
                            textDecoration = TextDecoration.Underline,
                        ),
                        color = WishBoardTheme.colors.gray300,
                    )
                    Icon(
                        modifier = Modifier
                            .size(14.dp)
                            .background(color = WishBoardTheme.colors.gray300, shape = CircleShape),
                        painter = painterResource(id = R.drawable.ic_question_mark),
                        contentDescription = null,
                        tint = WishBoardTheme.colors.white,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanOptions(uiState: PaywallUiState, onClickPlan: (PaywallPlan) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val yearlyTrialDays = uiState.yearly.freeTrialDays
        val monthlyTrialDays = uiState.monthly.freeTrialDays
        val pricePerMonth = uiState.yearlyPricePerMonth.setPriceFormat()

        PlanOptionCard(
            option = uiState.yearly,
            description = if (yearlyTrialDays != null) {
                "월 ${pricePerMonth}원 · ${yearlyTrialDays}일 무료 체험 후 매년 결제"
            } else {
                "월 ${pricePerMonth}원 꼴 · 12개월분 한 번에 결제"
            },
            periodUnit = "/년",
            isSelected = uiState.selectedPlan == PaywallPlan.YEARLY,
            badge = uiState.yearlyDiscountPercent?.let { "약 $it% 할인 🎉" },
            onClick = { onClickPlan(PaywallPlan.YEARLY) },
        )

        PlanOptionCard(
            option = uiState.monthly,
            description = if (monthlyTrialDays != null) "${monthlyTrialDays}일 무료 체험 후 매월 결제" else "매월 결제",
            periodUnit = "/월",
            isSelected = uiState.selectedPlan == PaywallPlan.MONTHLY,
            badge = null,
            onClick = { onClickPlan(PaywallPlan.MONTHLY) },
        )
    }
}

/** @param badge 선택된 카드의 상단 테두리에 걸쳐 노출하는 배지 문구 */
@Composable
private fun PlanOptionCard(
    option: PaywallPlanOption,
    description: String,
    periodUnit: String,
    isSelected: Boolean,
    badge: String?,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val isBadgeVisible = isSelected && badge != null

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // 배지가 카드 상단 테두리에 절반쯤 걸치도록 배지 높이의 절반만큼 카드를 내린다.
                .padding(top = if (isBadgeVisible) 12.dp else 0.dp)
                .clip(shape)
                .background(WishBoardTheme.colors.white)
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) WishBoardTheme.colors.green500 else WishBoardTheme.colors.gray100,
                    shape = shape,
                )
                .noRippleClickable { onClick() }
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = option.plan.label,
                    style = WishBoardTheme.typography.suitH3,
                    color = WishBoardTheme.colors.gray700,
                )
                Text(
                    text = description,
                    style = WishBoardTheme.typography.suitD3.copy(lineHeight = 14.sp),
                    color = WishBoardTheme.colors.gray600,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Row {
                Text(
                    modifier = Modifier.alignByBaseline(),
                    text = option.price.setPriceFormat(),
                    style = WishBoardTheme.typography.montserratH2.copy(lineHeight = 20.sp),
                    color = WishBoardTheme.colors.gray700,
                )
                Text(
                    modifier = Modifier.alignByBaseline(),
                    text = "원",
                    style = WishBoardTheme.typography.suitH3.copy(fontWeight = FontWeight.Black),
                    color = WishBoardTheme.colors.gray700,
                )
                Text(
                    modifier = Modifier.alignByBaseline(),
                    text = periodUnit,
                    style = WishBoardTheme.typography.suitB5.copy(lineHeight = 18.sp),
                    color = WishBoardTheme.colors.gray600,
                )
            }
        }

        if (isBadgeVisible) {
            Box(
                modifier = Modifier
                    .padding(start = 20.dp)
                    .height(24.dp)
                    .background(color = WishBoardTheme.colors.green500, shape = RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badge.orEmpty(),
                    style = WishBoardTheme.typography.suitH5.copy(lineHeight = 14.sp),
                    color = WishBoardTheme.colors.gray700,
                )
            }
        }
    }
}

@Composable
private fun PurchaseNotice(
    onClickSubscriptionNotice: () -> Unit,
    onClickTerms: () -> Unit,
    onClickPrivacyPolicy: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(color = WishBoardTheme.colors.gray50, shape = RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "결제 전 꼭 확인해 주세요",
                style = WishBoardTheme.typography.suitH2.copy(lineHeight = 20.sp),
                color = WishBoardTheme.colors.gray700,
            )

            Column(modifier = Modifier.padding(start = 2.dp)) {
                PURCHASE_NOTICES.forEach { notice ->
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text(
                            text = "•",
                            style = WishBoardTheme.typography.suitD3M,
                            color = WishBoardTheme.colors.gray600,
                        )
                        Text(
                            modifier = Modifier.weight(1f),
                            text = notice,
                            style = WishBoardTheme.typography.suitD3M,
                            color = WishBoardTheme.colors.gray600,
                        )
                    }
                }
            }

            Text(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .noRippleClickable { onClickSubscriptionNotice() },
                text = "구독 유의사항 전체 보기",
                style = WishBoardTheme.typography.suitH4.copy(
                    lineHeight = 16.sp,
                    textDecoration = TextDecoration.Underline,
                ),
                color = WishBoardTheme.colors.gray600,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        ) {
            val linkStyle = WishBoardTheme.typography.suitB5.copy(
                lineHeight = 14.sp,
                textDecoration = TextDecoration.Underline,
            )
            Text(
                modifier = Modifier.noRippleClickable { onClickTerms() },
                text = WishBoardUrl.TERMS.title,
                style = linkStyle,
                color = WishBoardTheme.colors.gray600,
            )
            Text(
                modifier = Modifier.noRippleClickable { onClickPrivacyPolicy() },
                text = WishBoardUrl.PRIVACY_POLICY.title,
                style = linkStyle,
                color = WishBoardTheme.colors.gray600,
            )
        }
    }
}

/** 화면 하단에 고정되는 결제 영역. 선택한 요금제의 자동 결제 안내와 결제 시작·구매 복원 버튼을 노출한다. */
@Composable
private fun PurchaseBar(uiState: PaywallUiState, onClickPurchase: () -> Unit, onClickRestore: () -> Unit) {
    val option = uiState.selectedOption
    val trialDays = option.freeTrialDays
    val isYearly = option.plan == PaywallPlan.YEARLY
    val price = "${option.price.setPriceFormat()}원"

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(BOTTOM_GRADIENT_HEIGHT)
                .background(Brush.verticalGradient(listOf(Color.Transparent, WishBoardTheme.colors.white))),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(WishBoardTheme.colors.white)
                .padding(start = 24.dp, end = 24.dp, top = 2.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = buildAnnotatedString {
                    if (trialDays != null) {
                        val billingStartDate = LocalDate.now().plusDays(trialDays.toLong())
                        append("체험이 끝나는 ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append("${billingStartDate.monthValue}월 ${billingStartDate.dayOfMonth}일부터 ")
                            append(if (isYearly) "매년 " else "매월 ")
                            append(price)
                        }
                        append("이 자동 결제돼요.\n체험 중 해지하면 결제되지 않아요.\n")
                        append("아래 버튼을 누르면 체험 후 유료 전환에 동의하게 돼요.")
                    } else {
                        append(if (isYearly) "1년마다 " else "1개월마다 ")
                        append(price)
                        append("이 자동 결제돼요. 언제든 해지할 수 있어요.")
                    }
                },
                style = WishBoardTheme.typography.suitD3M,
                color = WishBoardTheme.colors.gray600,
                textAlign = TextAlign.Center,
            )

            WishBoardWideButton(
                modifier = Modifier.height(56.dp),
                state = uiState.purchaseState,
                enabled = true,
                onClick = onClickPurchase,
                text = if (trialDays != null) {
                    "${trialDays}일 무료 체험 후 ${option.plan.label} Plus 시작하기"
                } else {
                    "${option.plan.label} Plus 시작하기"
                },
                shape = RoundedCornerShape(14.dp),
                isGreen = false,
            )

            Text(
                modifier = Modifier.noRippleClickable(enabled = uiState.restoreState != WishBoardState.Loading) {
                    onClickRestore()
                },
                text = "구매 복원",
                style = WishBoardTheme.typography.suitB3.copy(
                    lineHeight = 16.sp,
                    textDecoration = TextDecoration.Underline,
                ),
                color = WishBoardTheme.colors.gray600,
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private val BOTTOM_GRADIENT_HEIGHT = 36.dp

// 피그마의 green_700(#16E225). 디자인시스템의 green700(#68EB72)과 값이 달라 이 화면에서만 따로 쓴다.
private val HighlightBadgeTextColor = Color(0xFF16E225)

// 미리보기 이미지의 가로/세로 비율 (피그마 기준 327x451, 327x319)
private const val COLLECTION_PREVIEW_ASPECT_RATIO = 327f / 451f
private const val TOTAL_PRICE_PREVIEW_ASPECT_RATIO = 327f / 319f

private val PURCHASE_NOTICES = listOf(
    "구독은 결제한 스토어(Google Play·App Store)에서 해지할 수 있어요.",
    "결제 후 7일 이내이고 Plus 기능을 쓰지 않았다면 청약철회(전액 환불)를 요청할 수 있어요. " +
        "컬렉션 생성·총 가격 확인 등 기능을 쓴 뒤에는 철회가 제한될 수 있어요.",
    "구독이 끝나면 컬렉션 내 하위 폴더는 지워지지 않고 조회·삭제만 할 수 있어요. 다시 구독하면 바로 복원돼요.",
)

@Composable
@DefaultPreview
private fun PreviewPaywallScreen() {
    PaywallScreen(
        uiState = PaywallUiState(
            entryPoint = PaywallEntryPoint.FOLDER_TOTAL_PRICE,
            yearly = PaywallPlanOption(PaywallPlan.YEARLY, price = 19_000, freeTrialDays = 7),
            monthly = PaywallPlanOption(PaywallPlan.MONTHLY, price = 1_900, freeTrialDays = 7),
        ),
        onClickClose = {},
        onClickPlan = {},
        onClickPurchase = {},
        onClickRestore = {},
        onClickCollectionGuide = {},
        onClickSubscriptionNotice = {},
        onClickTerms = {},
        onClickPrivacyPolicy = {},
    )
}
