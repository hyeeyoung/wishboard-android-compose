package com.hyeeyoung.wishboard.presentation.paywall

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.hyeeyoung.wishboard.BuildConfig
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.designsystem.component.topbar.WishBoardTopBar
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardTopBarModel
import com.hyeeyoung.wishboard.presentation.util.annotation.DefaultPreview
import com.hyeeyoung.wishboard.presentation.util.constant.WishBoardUrl
import com.hyeeyoung.wishboard.presentation.util.extension.moveToWebView
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable
import com.hyeeyoung.wishboard.presentation.util.extension.safePopBackStack
import com.hyeeyoung.wishboard.presentation.util.extension.sendMail
import com.hyeeyoung.wishboard.presentation.util.extension.setPriceFormat
import kotlin.math.roundToInt

@Composable
fun SubscriptionNoticeScreen(
    navController: NavController,
    viewModel: SubscriptionNoticeViewModel = hiltViewModel(),
) {
    val context = LocalContext.current

    SubscriptionNoticeScreen(
        onClickBack = navController::safePopBackStack,
        onClickTerms = {
            navController.moveToWebView(title = WishBoardUrl.TERMS.title, url = WishBoardUrl.TERMS.url)
        },
        onClickPrivacyPolicy = {
            navController.moveToWebView(
                title = WishBoardUrl.PRIVACY_POLICY.title,
                url = WishBoardUrl.PRIVACY_POLICY.url,
            )
        },
        onClickContactUs = {
            with(context) {
                sendMail(
                    getString(R.string.my_contact_us_email_title),
                    String.format(
                        getString(R.string.my_contact_us_email_content),
                        Build.BRAND,
                        Build.MODEL,
                        BuildConfig.VERSION_NAME,
                        Build.VERSION.SDK_INT,
                        viewModel.getUserEmail(),
                    ),
                )
            }
        },
    )
}

@Composable
fun SubscriptionNoticeScreen(
    onClickBack: () -> Unit,
    onClickTerms: () -> Unit,
    onClickPrivacyPolicy: () -> Unit,
    onClickContactUs: () -> Unit,
) {
    Scaffold(
        containerColor = WishBoardTheme.colors.white,
        topBar = {
            WishBoardTopBar(
                topBarModel = WishBoardTopBarModel(
                    title = "구독 유의사항",
                    startIcon = WishBoardTopBarModel.TopBarIcon.BACK,
                    onClickStartIcon = onClickBack,
                ),
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
        ) {
            PriceSummary()

            NoticeSection(title = "Plus 혜택") {
                PLUS_BENEFITS.forEachIndexed { index, benefit ->
                    NoticeLine(marker = "${index + 1}.", text = benefit)
                }
            }

            NOTICE_SECTIONS.forEach { (title, notices) ->
                SectionDivider()
                NoticeSection(title = title) {
                    notices.forEach { notice -> NoticeLine(marker = "•", text = notice) }
                }
            }

            SectionDivider()
            NoticeSection(title = "구독이 끝나면") {
                AFTER_SUBSCRIPTION_ENDS.forEach { item ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            modifier = Modifier.width(70.dp),
                            text = item.label,
                            style = WishBoardTheme.typography.suitH4.copy(lineHeight = 20.sp),
                            color = if (item.isRestricted) {
                                WishBoardTheme.colors.pink700
                            } else {
                                WishBoardTheme.colors.green700
                            },
                        )
                        NoticeText(modifier = Modifier.weight(1f), text = item.description)
                    }
                }
            }

            NOTICE_SECTIONS_AFTER_END.forEach { (title, notices) ->
                SectionDivider()
                NoticeSection(title = title) {
                    notices.forEach { notice -> NoticeLine(marker = "•", text = notice) }
                }
            }

            Row(
                modifier = Modifier.padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                FooterLink(text = WishBoardUrl.TERMS.title, onClick = onClickTerms)
                FooterLink(text = WishBoardUrl.PRIVACY_POLICY.title, onClick = onClickPrivacyPolicy)
                FooterLink(text = "문의하기", onClick = onClickContactUs)
            }
        }
    }
}

/** 요금제별 가격 요약 카드 */
@Composable
private fun PriceSummary() {
    val monthlyPrice = PaywallUiState.DEFAULT_MONTHLY_PRICE
    val yearlyPrice = PaywallUiState.DEFAULT_YEARLY_PRICE
    val monthlyTotal = monthlyPrice * 12
    val discountPercent = ((1 - yearlyPrice.toDouble() / monthlyTotal) * 100).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 32.dp)
            .background(color = WishBoardTheme.colors.gray50, shape = RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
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

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PriceCard(
                modifier = Modifier.weight(1f),
                name = "월간 구독",
                price = monthlyPrice,
                description = "매월 자동 결제",
            )
            PriceCard(
                modifier = Modifier.weight(1f),
                name = "연간 구독",
                price = yearlyPrice,
                description = "1년마다 자동 결제",
            )
        }

        Text(
            text = "표시 가격은 부가세가 포함된 금액이에요. " +
                "연간 구독은 월간 12개월(${monthlyTotal.setPriceFormat()}원)보다 약 $discountPercent% 저렴해요.",
            style = WishBoardTheme.typography.suitD3M,
            color = WishBoardTheme.colors.gray600,
        )
    }
}

@Composable
private fun PriceCard(name: String, price: Long, description: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(color = WishBoardTheme.colors.white, shape = RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = name,
            style = WishBoardTheme.typography.suitD3M,
            color = WishBoardTheme.colors.gray600,
        )
        Text(
            text = "${price.setPriceFormat()}원",
            style = WishBoardTheme.typography.suitH2.copy(lineHeight = 24.sp),
            color = WishBoardTheme.colors.gray700,
        )
        Text(
            text = description,
            style = WishBoardTheme.typography.suitD3M,
            color = WishBoardTheme.colors.gray300,
        )
    }
}

@Composable
private fun NoticeSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            modifier = Modifier.padding(bottom = 4.dp),
            text = title,
            style = WishBoardTheme.typography.suitH3.copy(lineHeight = 22.sp),
            color = WishBoardTheme.colors.gray700,
        )
        content()
    }
}

@Composable
private fun NoticeLine(marker: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NoticeText(text = marker)
        NoticeText(modifier = Modifier.weight(1f), text = text)
    }
}

@Composable
private fun NoticeText(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier,
        text = text,
        style = WishBoardTheme.typography.suitD2M,
        color = WishBoardTheme.colors.gray600,
    )
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 20.dp),
        thickness = 1.dp,
        color = WishBoardTheme.colors.gray100,
    )
}

@Composable
private fun FooterLink(text: String, onClick: () -> Unit) {
    Text(
        modifier = Modifier.noRippleClickable { onClick() },
        text = text,
        style = WishBoardTheme.typography.suitB5.copy(
            lineHeight = 14.sp,
            textDecoration = TextDecoration.Underline,
        ),
        color = WishBoardTheme.colors.gray600,
    )
}

/**
 * 구독이 끝난 뒤 기능별로 어떻게 되는지 한 줄.
 * @param isRestricted 쓸 수 없게 되는 항목인지. 그대로 유지되는 항목과 라벨 색을 다르게 쓴다.
 */
internal data class AfterEndItem(val label: String, val description: String, val isRestricted: Boolean)

private val PLUS_BENEFITS = listOf(
    "아이템 저장 후 나오는 광고 제거",
    "컬렉션(폴더 안 하위 폴더) 만들기 및 이용",
    "폴더별 아이템 총 가격 확인",
    "그 밖에 회사가 Plus 혜택으로 정해 미리 안내하는 기능",
)

private val NOTICE_SECTIONS = listOf(
    "자동 갱신과 해지" to listOf(
        "이용 기간이 끝나면 같은 금액으로 자동 결제돼요.",
        "해지는 결제한 스토어에서 할 수 있어요. Google Play: Play 스토어 › 결제 및 정기 결제, " +
            "App Store: 설정 › Apple 계정 › 구독.",
        "해지해도 이미 결제한 기간이 끝날 때까지 Plus를 쓸 수 있어요. " +
            "다음 결제를 막으려면 결제일 24시간 전까지 해지해 주세요.",
        "위시보드 회원 탈퇴만으로는 스토어 구독이 해지되지 않아요. 탈퇴 전에 꼭 구독을 해지해 주세요.",
    ),
    "무료 체험" to listOf(
        "처음 구독할 때 7일 동안 무료로 이용할 수 있어요. 체험 여부는 위시보드 계정 기준으로 정해져요.",
        "체험이 끝나면 선택한 요금제로 자동 결제돼요.",
        "결제를 원하지 않으면 App Store 결제는 체험이 끝나기 24시간 전까지 스토어에서 해지해 주세요. " +
            "Google Play 결제는 체험이 끝나기 전까지만 해지하면 결제되지 않아요.",
        "체험 중 만든 컬렉션도 구독이 끝나면 아래 \"구독이 끝나면\" 기준대로 보관돼요.",
    ),
    "청약철회와 환불" to listOf(
        "결제일로부터 7일 이내이고 Plus 혜택을 한 번도 이용하지 않았다면 청약철회(전액 환불)를 요청할 수 있어요.",
        "무료 체험 후 결제된 경우 7일은 첫 결제일부터 계산하고, 체험 중 이용은 이용한 것으로 보지 않아요.",
        "컬렉션 만들기, 폴더별 총 가격 확인처럼 디지털 콘텐츠 제공이 시작된 경우에는 " +
            "「전자상거래법」 제17조 제2항에 따라 청약철회가 제한될 수 있어요.",
        "환불은 결제한 스토어의 절차를 따라요. Google Play 결제는 Google Play 구매 내역에서, " +
            "App Store 결제는 Apple 환불 요청 페이지에서 신청할 수 있어요. 해결되지 않으면 메일로 문의해 주세요.",
    ),
    "결제에 실패했을 때" to listOf(
        "스토어가 정한 유예 기간 동안은 Plus 혜택이 유지됩니다.",
        "결제가 되지 않으면 즉시 구독이 종료돼요.",
    ),
)

internal val AFTER_SUBSCRIPTION_ENDS = listOf(
    AfterEndItem(
        label = "그대로",
        description = "기본 폴더와 아이템은 지금처럼 모두 쓸 수 있어요.",
        isRestricted = false,
    ),
    AfterEndItem(
        label = "보관",
        description = "컬렉션과 그 안의 폴더, 아이템은 지우지 않고 보관해요. 조회, 삭제, 아이템 정보 수정은 " +
            "그대로 할 수 있고, 아이템을 컬렉션 밖 폴더로 옮길 수도 있어요.",
        isRestricted = false,
    ),
    AfterEndItem(
        label = "제한",
        description = "컬렉션 새로 만들기와 이름 바꾸기, 컬렉션 내 폴더 추가, 컬렉션 내 폴더에 아이템 담기, " +
            "폴더별 총 가격 확인은 이용이 제한돼요.",
        isRestricted = true,
    ),
    AfterEndItem(
        label = "다시 노출",
        description = "아이템 저장 후 광고가 노출돼요.",
        isRestricted = true,
    ),
)

private val NOTICE_SECTIONS_AFTER_END = listOf(
    "다시 구독하면" to listOf(
        "보관 중이던 하위 폴더와 아이템의 제한이 바로 풀리고, Plus 혜택이 모두 복원돼요.",
        "보관된 데이터는 회원 탈퇴 전까지 삭제하지 않아요.",
    ),
    "가격 변경" to listOf(
        "구독 가격이 오르면 미리 알려 드리고, 바뀐 가격이 적용되기 전 30일 이내에 동의를 받아요. " +
            "동의하지 않으면 바뀐 가격으로 결제되지 않고, 이용 기간이 끝나면 구독이 종료돼요.",
    ),
)

@Composable
@DefaultPreview
private fun PreviewSubscriptionNoticeScreen() {
    SubscriptionNoticeScreen(
        onClickBack = {},
        onClickTerms = {},
        onClickPrivacyPolicy = {},
        onClickContactUs = {},
    )
}
