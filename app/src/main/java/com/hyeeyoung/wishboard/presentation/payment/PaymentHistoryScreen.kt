package com.hyeeyoung.wishboard.presentation.payment

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.hyeeyoung.wishboard.config.navigation.screen.MainScreen
import com.hyeeyoung.wishboard.designsystem.component.WishBoardGlobalSnackbarMessage
import com.hyeeyoung.wishboard.designsystem.component.dialog.temp.WishBoardModal
import com.hyeeyoung.wishboard.designsystem.component.loading.ThreeDotsLoadingView
import com.hyeeyoung.wishboard.designsystem.component.topbar.WishBoardTopBar
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.domain.model.user.PaymentStatus
import com.hyeeyoung.wishboard.presentation.paywall.CancelSubscriptionModalContent
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardTopBarModel
import com.hyeeyoung.wishboard.presentation.util.annotation.DefaultPreview
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable
import com.hyeeyoung.wishboard.presentation.util.extension.safePopBackStack
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentHistoryScreen(navController: NavController, viewModel: PaymentHistoryViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()

    WishBoardGlobalSnackbarMessage(snackbarChannel = viewModel.snackBarChannel)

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

    // Play 스토어의 구독 관리 화면에서 해지하고 돌아온 경우를 확인한다.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }

    PaymentHistoryScreen(
        uiState = uiState,
        onClickBack = navController::safePopBackStack,
        onClickPayment = { id -> navController.navigate(MainScreen.PaymentHistoryDetail.routeOf(id)) },
        onClickRestore = viewModel::restorePurchases,
        onClickCancel = viewModel::openCancelSheet,
    )
}

@Composable
fun PaymentHistoryScreen(
    uiState: PaymentHistoryUiState,
    onClickBack: () -> Unit,
    onClickPayment: (Long) -> Unit,
    onClickRestore: () -> Unit,
    onClickCancel: () -> Unit,
) {
    Scaffold(
        containerColor = WishBoardTheme.colors.white,
        topBar = {
            WishBoardTopBar(
                topBarModel = WishBoardTopBarModel(
                    title = "결제 내역",
                    startIcon = WishBoardTopBarModel.TopBarIcon.BACK,
                    onClickStartIcon = onClickBack,
                ),
            )
        },
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                ThreeDotsLoadingView()
            }
            return@Scaffold
        }

        // 하단 안내와 링크는 내역과 함께 스크롤된다. 내역이 짧으면 화면 하단에 붙는다.
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight),
            ) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    when {
                        // 불러오지 못했을 때는 내역이 없다고 안내하지 않고 비워 둔다.
                        uiState.isLoadFailed -> Unit
                        uiState.isEmpty -> EmptyPaymentHistory()
                        else -> PaymentHistoryList(
                            modifier = Modifier.align(Alignment.TopCenter),
                            uiState = uiState,
                            onClickPayment = onClickPayment,
                        )
                    }
                }

                PaymentHistoryFooter(
                    hasNotice = !uiState.isEmpty && !uiState.isLoadFailed,
                    canCancel = uiState.userState.canCancel,
                    isRestoreEnabled = !uiState.isRestoring,
                    onClickRestore = onClickRestore,
                    onClickCancel = onClickCancel,
                )
            }
        }
    }
}

@Composable
private fun EmptyPaymentHistory() {
    Text(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 32.dp),
        text = "앗! 결제 내역이 없어요!\nPlus를 구독하면 결제와 환불 내역을\n여기서 한눈에 볼 수 있어요.",
        style = WishBoardTheme.typography.suitD2.copy(lineHeight = 20.sp),
        color = WishBoardTheme.colors.gray200,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun PaymentHistoryList(
    uiState: PaymentHistoryUiState,
    onClickPayment: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        uiState.subscriptionCard?.let { card ->
            SubscriptionCard(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 32.dp),
                card = card,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(WishBoardTheme.colors.gray50),
            )
        }

        // 구독 카드의 구분선 아래로는 32, 카드가 없으면 상단 바 아래로 24를 띄운다.
        Column(
            modifier = Modifier.padding(
                start = 16.dp,
                end = 16.dp,
                top = if (uiState.subscriptionCard != null) 32.dp else 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(34.dp),
        ) {
            uiState.groups.forEach { group ->
                group.items.forEach { item ->
                    PaymentHistoryItem(
                        monthLabel = group.monthLabel,
                        item = item,
                        onClick = { onClickPayment(item.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SubscriptionCard(card: SubscriptionCardUiModel, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = WishBoardTheme.colors.gray100, shape = RoundedCornerShape(16.dp))
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        if (card.isTrial) {
            Text(
                modifier = Modifier
                    .background(color = WishBoardTheme.colors.gray700, shape = RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                text = "무료 체험 중",
                style = WishBoardTheme.typography.suitH5.copy(lineHeight = 14.sp),
                color = WishBoardTheme.colors.white,
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        Text(
            text = card.title,
            style = WishBoardTheme.typography.suitH1.copy(lineHeight = 24.sp),
            color = PaymentTitleColor,
        )

        card.lines.forEach { line ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = line,
                style = WishBoardTheme.typography.suitD2.copy(lineHeight = 16.sp),
                color = PaymentDescriptionColor,
            )
        }

        card.footer?.let { footer ->
            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = footer,
                style = WishBoardTheme.typography.suitD3.copy(lineHeight = 14.sp),
                color = PaymentDescriptionColor,
            )
        }
    }
}

/** 결제 내역 한 건. 결제한 달, 상품명과 금액, 결제일·스토어와 상태를 세 줄로 보여준다. */
@Composable
private fun PaymentHistoryItem(monthLabel: String?, item: PaymentHistoryItemUiModel, onClick: () -> Unit) {
    val subStyle = WishBoardTheme.typography.suitD2.copy(lineHeight = 16.sp)

    Column(
        modifier = Modifier.fillMaxWidth().noRippleClickable { onClick() },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        monthLabel?.let { Text(text = it, style = subStyle, color = WishBoardTheme.colors.gray300) }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                modifier = Modifier.weight(1f),
                text = item.title,
                style = WishBoardTheme.typography.suitB1.copy(lineHeight = 18.sp),
                color = WishBoardTheme.colors.gray700,
            )
            Text(
                text = item.price,
                style = WishBoardTheme.typography.suitH2.copy(
                    lineHeight = 18.sp,
                    textDecoration = if (item.isRefunded) TextDecoration.LineThrough else null,
                ),
                color = if (item.isRefunded) WishBoardTheme.colors.gray200 else WishBoardTheme.colors.gray700,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(1f),
                text = item.subtitle,
                style = subStyle,
                color = WishBoardTheme.colors.gray300,
            )
            item.statusLabel?.let { label ->
                Text(
                    text = label,
                    style = WishBoardTheme.typography.suitD3.copy(lineHeight = 14.sp),
                    color = if (item.isRefunded) WishBoardTheme.colors.pink700 else WishBoardTheme.colors.gray300,
                )
            }
        }
    }
}

/** 내역 아래에 이어지는 환불 안내와 구매 복원·구독 해지 링크 */
@Composable
private fun PaymentHistoryFooter(
    hasNotice: Boolean,
    canCancel: Boolean,
    isRestoreEnabled: Boolean,
    onClickRestore: () -> Unit,
    onClickCancel: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 32.dp, bottom = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (hasNotice) {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = WishBoardTheme.colors.gray50, shape = RoundedCornerShape(10.dp))
                    .padding(16.dp),
                text = "결제와 환불은 Google Play에서 처리돼요. 환불은 Google Play 구매 내역에서 요청할 수 있어요.",
                style = WishBoardTheme.typography.suitD3.copy(lineHeight = 18.sp),
                color = WishBoardTheme.colors.gray300,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FooterLink(text = "구매 복원", isEnabled = isRestoreEnabled, onClick = onClickRestore)
            if (canCancel) FooterLink(text = "구독 해지", onClick = onClickCancel)
        }
    }
}

@Composable
private fun FooterLink(text: String, onClick: () -> Unit, isEnabled: Boolean = true) {
    Text(
        modifier = Modifier.noRippleClickable(enabled = isEnabled) { onClick() },
        text = text,
        style = WishBoardTheme.typography.suitB3.copy(lineHeight = 16.sp, textDecoration = TextDecoration.Underline),
        color = WishBoardTheme.colors.gray600,
    )
}

/** 디자인 시스템 토큰에 없는 결제 화면 전용 색 (제목 #202124, 설명 #6F7378, 환불 칩 배경 #FFF1F9) */
internal val PaymentTitleColor = Color(0xFF202124)
internal val PaymentDescriptionColor = Color(0xFF6F7378)
internal val PaymentRefundChipColor = Color(0xFFFFF1F9)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private val PREVIEW_GROUPS = listOf(
    PaymentHistoryGroup(
        month = YearMonth.of(2026, 12),
        items = listOf(PaymentHistoryItemUiModel(3, "Plus 월간 구독", "12.12 · Google Play", "1,900원", PaymentStatus.PAID)),
    ),
    PaymentHistoryGroup(
        month = YearMonth.of(2026, 11),
        items = listOf(
            PaymentHistoryItemUiModel(2, "Plus 월간 구독", "11.12 · Google Play", "1,900원", PaymentStatus.REFUNDED),
        ),
    ),
    PaymentHistoryGroup(
        month = YearMonth.of(2026, 10),
        items = listOf(
            PaymentHistoryItemUiModel(1, "Plus 월간 무료 체험", "10.12 · Google Play", "0원", PaymentStatus.TRIAL_ENDED),
        ),
    ),
)

@DefaultPreview
@Composable
private fun PreviewPaymentHistoryScreenSubscribed() {
    PaymentHistoryScreen(
        uiState = PaymentHistoryUiState(
            isLoading = false,
            userState = PaymentHistoryUserState.SUBSCRIBED,
            subscriptionCard = SubscriptionCardUiModel(
                isTrial = false,
                title = "Wish Board Plus 월간",
                lines = listOf("다음 결제일 2027.01.12 · 1,900원"),
                footer = "Google Play에서 구독을 관리하거나 해지할 수 있어요",
            ),
            groups = PREVIEW_GROUPS,
        ),
        onClickBack = {},
        onClickPayment = {},
        onClickRestore = {},
        onClickCancel = {},
    )
}

@DefaultPreview
@Composable
private fun PreviewPaymentHistoryScreenEmpty() {
    PaymentHistoryScreen(
        uiState = PaymentHistoryUiState(isLoading = false),
        onClickBack = {},
        onClickPayment = {},
        onClickRestore = {},
        onClickCancel = {},
    )
}
