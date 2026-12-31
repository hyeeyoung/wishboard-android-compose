package com.hyeeyoung.wishboard.presentation.paywall

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.config.navigation.screen.MainScreen
import com.hyeeyoung.wishboard.data.billing.SubscriptionCanceller
import com.hyeeyoung.wishboard.designsystem.component.WishBoardGlobalSnackbarMessage
import com.hyeeyoung.wishboard.designsystem.component.button.WishBoardWideButton
import com.hyeeyoung.wishboard.designsystem.component.dialog.temp.WishBoardModal
import com.hyeeyoung.wishboard.designsystem.component.topbar.WishBoardTopBar
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.presentation.folder.CollectionGuideModalContent
import com.hyeeyoung.wishboard.presentation.main.MainActivity
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState
import com.hyeeyoung.wishboard.presentation.sign.model.snackbar.WishBoardSnackbarVisuals
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardTopBarModel
import com.hyeeyoung.wishboard.presentation.util.annotation.DefaultPreview
import com.hyeeyoung.wishboard.presentation.util.constant.WishBoardUrl
import com.hyeeyoung.wishboard.presentation.util.extension.moveToWebView
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable
import com.hyeeyoung.wishboard.presentation.util.extension.safePopBackStack
import com.hyeeyoung.wishboard.presentation.util.extension.setPriceFormat
import kotlinx.coroutines.delay
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaywallScreen(navController: NavController, viewModel: PaywallViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()

    var isCollectionGuideOpen by remember { mutableStateOf(false) }

    WishBoardGlobalSnackbarMessage(snackbarChannel = viewModel.snackBarChannel)

    WishBoardModal(
        isOpen = isCollectionGuideOpen,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        onDismissRequest = { isCollectionGuideOpen = false },
        content = {
            CollectionGuideModalContent(onClickClose = { isCollectionGuideOpen = false })
        },
    )

    WishBoardModal(
        isOpen = uiState.isCancelSheetOpen,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        onDismissRequest = viewModel::closeCancelSheet,
        content = {
            CancelSubscriptionModalContent(
                lastDate = uiState.cancelLastDate,
                onClickClose = viewModel::closeCancelSheet,
                onClickCancel = { viewModel.cancelSubscription(activity) },
                onClickKeep = viewModel::closeCancelSheet,
            )
        },
    )

    LaunchedEffect(Unit) {
        viewModel.event.collect { event ->
            when (event) {
                is PaywallEvent.Subscribed -> {
                    // 화면을 닫은 뒤에도 보이도록 액티비티의 스낵바로 바로 보낸다.
                    event.message?.let { message ->
                        (activity as? MainActivity)?.sendSnackbarVisualChannel(
                            WishBoardSnackbarVisuals(message = message),
                        )
                    }
                    navController.safePopBackStack()
                }
                PaywallEvent.SubscriptionCanceled -> {
                    // 화면을 닫은 뒤에도 보이도록 액티비티의 스낵바로 바로 보낸다.
                    (activity as? MainActivity)?.sendSnackbarVisualChannel(
                        WishBoardSnackbarVisuals(message = SubscriptionCanceller.CANCELED_MESSAGE),
                    )
                    navController.safePopBackStack()
                }
            }
        }
    }

    // Play 스토어의 구독 관리 화면에서 해지하고 돌아온 경우를 확인한다.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }

    PaywallScreen(
        uiState = uiState,
        onClickClose = navController::safePopBackStack,
        onClickPlan = viewModel::selectPlan,
        onClickPurchase = { viewModel.purchase(activity) },
        onClickRestore = viewModel::restorePurchases,
        onClickCancel = viewModel::openCancelSheet,
        onClickCollectionGuide = { isCollectionGuideOpen = true },
        onClickSubscriptionNotice = { navController.navigate(MainScreen.SubscriptionNotice.route) },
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
    onClickCancel: () -> Unit,
    onClickCollectionGuide: () -> Unit,
    onClickSubscriptionNotice: () -> Unit,
    onClickTerms: () -> Unit,
    onClickPrivacyPolicy: () -> Unit,
) {
    // 이미 구독 중인 유저에게는 결제 영역 대신 해지하기 버튼을 보여준다.
    val isSubscriber = uiState.entryPoint.isSubscriber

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
            if (!isSubscriber) {
                PurchaseBar(
                    uiState = uiState,
                    onClickPurchase = onClickPurchase,
                    onClickRestore = onClickRestore,
                )
            }
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = paddingValues.calculateTopPadding(),
                    // 하단 결제 영역 위쪽의 그라데이션은 스크롤되는 내용 위에 겹쳐 보여야 한다.
                    bottom = if (isSubscriber) {
                        paddingValues.calculateBottomPadding()
                    } else {
                        (paddingValues.calculateBottomPadding() - BOTTOM_GRADIENT_HEIGHT).coerceAtLeast(0.dp)
                    },
                )
                .verticalScroll(rememberScrollState()),
        ) {
            Introduction()

            CollectionPreviewCarousel(modifier = Modifier.padding(bottom = 64.dp))

            Text(
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 32.dp),
                text = "위시템은 모두 얼마일까?\n폴더 내 아이템의 총 가격을\n확인해 보세요",
                style = WishBoardTheme.typography.suitH0,
                color = WishBoardTheme.colors.gray700,
            )

            TotalPricePreview(modifier = Modifier.padding(top = 32.dp, bottom = 64.dp))

            PlusFeatures(
                highlightedFeature = uiState.entryPoint.feature,
                onClickCollectionGuide = onClickCollectionGuide,
            )

            PlanOptions(uiState = uiState, isSelectable = !isSubscriber, onClickPlan = onClickPlan)

            PurchaseNotice(
                isSubscriber = isSubscriber,
                onClickSubscriptionNotice = onClickSubscriptionNotice,
                onClickTerms = onClickTerms,
                onClickPrivacyPolicy = onClickPrivacyPolicy,
            )

            if (isSubscriber) {
                CancelSubscriptionButton(onClick = onClickCancel)
            } else {
                Spacer(modifier = Modifier.height(BOTTOM_GRADIENT_HEIGHT))
            }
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
 * 컬렉션 미리보기 캐러셀. 회색 박스는 고정되어 있고 그 안의 제목과 화면 이미지만 넘어간다.
 * 일정 시간마다 다음 장으로 자동 전환하며 마지막 장 다음에는 첫 장이 이어서 나온다. 유저가 직접 좌우로 넘길 수도 있다.
 */
@Composable
private fun CollectionPreviewCarousel(modifier: Modifier = Modifier) {
    val previews = COLLECTION_PREVIEWS
    // 끝없이 넘길 수 있도록 페이지 수를 크게 잡고 가운데에서 시작한다. 실제 장은 페이지 번호를 장수로 나눈 나머지다.
    val pagerState = rememberPagerState(
        initialPage = previews.size * PREVIEW_LOOP_COUNT / 2,
    ) { previews.size * PREVIEW_LOOP_COUNT }
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()

    // 유저가 넘기는 중에는 멈추고, 페이지가 바뀔 때마다 시간을 다시 잰다.
    LaunchedEffect(isDragged, pagerState.settledPage) {
        if (isDragged) return@LaunchedEffect
        delay(PREVIEW_AUTO_ADVANCE_MILLIS)
        pagerState.animateScrollToPage(pagerState.settledPage + 1)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalPager(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .aspectRatio(COLLECTION_PREVIEW_ASPECT_RATIO)
                .clip(RoundedCornerShape(21.dp))
                .background(WishBoardTheme.colors.gray50),
            state = pagerState,
        ) { page ->
            CollectionPreviewPage(preview = previews[page % previews.size])
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(previews.size) { page ->
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(
                            color = if (page == pagerState.currentPage % previews.size) {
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

/** 캐러셀 한 장. 위에는 지금 보여주는 화면이 어디인지 알려주는 제목을, 아래에는 화면 이미지를 둔다. */
@Composable
private fun CollectionPreviewPage(preview: CollectionPreview) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 18.dp, end = 18.dp, top = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                modifier = Modifier.width(14.dp),
                painter = painterResource(id = R.drawable.ic_folder_filled),
                contentDescription = null,
                tint = WishBoardTheme.colors.gray700,
            )
            Text(
                modifier = Modifier.padding(start = 10.dp),
                text = preview.title,
                style = WishBoardTheme.typography.suitH4.copy(lineHeight = 20.sp),
                color = WishBoardTheme.colors.gray700,
            )
            Text(
                modifier = Modifier.padding(start = 8.dp),
                text = "› ${preview.subtitle}",
                style = WishBoardTheme.typography.suitD2M,
                color = WishBoardTheme.colors.gray700,
            )
        }

        // 이미지는 박스 아래쪽에서 잘려 보인다.
        Image(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            painter = painterResource(id = preview.imageRes),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            alignment = Alignment.TopCenter,
        )
    }
}

/** 폴더별 총 가격 미리보기. 회색 박스 안에 폴더 상세 화면 이미지를 두며, 이미지는 박스 아래쪽에서 잘려 보인다. */
@Composable
private fun TotalPricePreview(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .aspectRatio(TOTAL_PRICE_PREVIEW_ASPECT_RATIO)
            .clip(RoundedCornerShape(21.dp))
            .background(WishBoardTheme.colors.gray50)
            .padding(start = 18.dp, end = 18.dp, top = 18.dp),
    ) {
        Image(
            modifier = Modifier.fillMaxSize(),
            painter = painterResource(id = R.drawable.img_price_carousel),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            alignment = Alignment.TopCenter,
        )
    }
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
private fun PlanOptions(uiState: PaywallUiState, isSelectable: Boolean, onClickPlan: (PaywallPlan) -> Unit) {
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
                "월 ${pricePerMonth}원 · 매년 결제"
            },
            periodUnit = "/년",
            isSelected = isSelectable && uiState.selectedPlan == PaywallPlan.YEARLY,
            isSelectable = isSelectable,
            badge = uiState.yearlyDiscountPercent?.let { "약 $it% 할인 🎉" },
            onClick = { onClickPlan(PaywallPlan.YEARLY) },
        )

        PlanOptionCard(
            option = uiState.monthly,
            description = if (monthlyTrialDays != null) "${monthlyTrialDays}일 무료 체험 후 매월 결제" else "매월 결제",
            periodUnit = "/월",
            isSelected = isSelectable && uiState.selectedPlan == PaywallPlan.MONTHLY,
            isSelectable = isSelectable,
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
    isSelectable: Boolean,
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
                .noRippleClickable(enabled = isSelectable) { onClick() }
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
    isSubscriber: Boolean,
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
                text = if (isSubscriber) "요금제를 바꾸고 싶다면" else "결제 전 꼭 확인해 주세요",
                style = WishBoardTheme.typography.suitH2.copy(lineHeight = 20.sp),
                color = WishBoardTheme.colors.gray700,
            )

            if (isSubscriber) {
                Text(
                    text = "지금 구독을 해지하고, 이용 기간이 끝난 뒤 새 요금제로 구독해 주세요. " +
                        "해지해도 남은 기간에는 Plus를 계속 쓸 수 있어요.",
                    style = WishBoardTheme.typography.suitD3M,
                    color = WishBoardTheme.colors.gray600,
                )
            } else {
                PurchaseNoticeList()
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

@Composable
private fun PurchaseNoticeList() {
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
}

@Composable
private fun CancelSubscriptionButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(WishBoardTheme.colors.gray100)
                .noRippleClickable { onClick() }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            text = "해지하기",
            style = WishBoardTheme.typography.suitB2.copy(lineHeight = 16.sp),
            color = WishBoardTheme.colors.gray700,
        )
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
                        append("지금 ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("${price}이 결제") }
                        append("되고, 이후 ")
                        append(if (isYearly) "매년" else "매월")
                        append(" 자동 결제돼요.")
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

/**
 * 컬렉션 미리보기 캐러셀 한 장.
 * @param title 화면 이미지 위에 굵게 노출하는 위치 이름
 * @param subtitle 위치 이름 옆에 덧붙이는 설명
 */
private data class CollectionPreview(val title: String, val subtitle: String, @DrawableRes val imageRes: Int)

// 폴더 탭 → 컬렉션 안의 폴더들 → 폴더 상세 순서로 노출한다.
private val COLLECTION_PREVIEWS = listOf(
    CollectionPreview(title = "폴더탭", subtitle = "신발 컬렉션", imageRes = R.drawable.img_folder_carousel1),
    CollectionPreview(title = "신발 컬렉션", subtitle = "4개의 폴더들", imageRes = R.drawable.img_folder_carousel2),
    CollectionPreview(title = "신발 컬렉션", subtitle = "운동화 폴더", imageRes = R.drawable.img_folder_carousel3),
)

// 캐러셀이 다음 이미지로 넘어가는 간격
private const val PREVIEW_AUTO_ADVANCE_MILLIS = 4_000L

// 캐러셀을 끝없이 넘길 수 있도록 이미지 묶음을 반복하는 횟수
private const val PREVIEW_LOOP_COUNT = 10_000

// 컬렉션 캐러셀 박스와 총 가격 미리보기 박스의 가로/세로 비율 (피그마 기준 327x451, 327x319)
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
private fun PreviewPaywallScreenSubscriber() {
    PaywallScreen(
        uiState = PaywallUiState(entryPoint = PaywallEntryPoint.MY_PAGE_SUBSCRIBER),
        onClickClose = {},
        onClickPlan = {},
        onClickPurchase = {},
        onClickRestore = {},
        onClickCancel = {},
        onClickCollectionGuide = {},
        onClickSubscriptionNotice = {},
        onClickTerms = {},
        onClickPrivacyPolicy = {},
    )
}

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
        onClickCancel = {},
        onClickCollectionGuide = {},
        onClickSubscriptionNotice = {},
        onClickTerms = {},
        onClickPrivacyPolicy = {},
    )
}
