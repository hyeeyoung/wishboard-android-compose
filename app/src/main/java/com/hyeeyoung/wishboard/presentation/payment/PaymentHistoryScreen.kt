package com.hyeeyoung.wishboard.presentation.payment

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.hyeeyoung.wishboard.designsystem.component.loading.ThreeDotsLoadingView
import com.hyeeyoung.wishboard.designsystem.component.topbar.WishBoardTopBar
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.domain.model.user.PaymentStatus
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardTopBarModel
import com.hyeeyoung.wishboard.presentation.util.annotation.DefaultPreview
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable
import com.hyeeyoung.wishboard.presentation.util.extension.safePopBackStack
import java.time.YearMonth

@Composable
fun PaymentHistoryScreen(navController: NavController, viewModel: PaymentHistoryViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()

    WishBoardGlobalSnackbarMessage(snackbarChannel = viewModel.snackBarChannel)

    // Play 스토어의 구독 관리 화면에서 해지하고 돌아온 경우를 확인한다.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }

    PaymentHistoryScreen(
        uiState = uiState,
        onClickBack = navController::safePopBackStack,
        onClickPayment = { id -> navController.navigate(MainScreen.PaymentHistoryDetail.routeOf(id)) },
        onClickRestore = viewModel::restorePurchases,
        onClickCancel = { viewModel.cancelSubscription(activity) },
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
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    uiState.isLoading -> ThreeDotsLoadingView()
                    // 불러오지 못했을 때는 내역이 없다고 안내하지 않고 비워 둔다.
                    uiState.isLoadFailed -> Unit
                    uiState.isEmpty -> EmptyPaymentHistory()
                    else -> PaymentHistoryList(uiState = uiState, onClickPayment = onClickPayment)
                }
            }

            if (!uiState.isLoading) {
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
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "앗! 결제 내역이 없어요!\nPlus를 구독하면 결제와 환불 내역을\n여기서 한눈에 볼 수 있어요.",
            style = WishBoardTheme.typography.suitD2.copy(lineHeight = 20.sp),
            color = WishBoardTheme.colors.gray200,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PaymentHistoryList(uiState: PaymentHistoryUiState, onClickPayment: (Long) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        uiState.subscriptionCard?.let { card ->
            item(key = "subscriptionCard") {
                Column {
                    SubscriptionCard(
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                        card = card,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(WishBoardTheme.colors.gray50),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        uiState.groups.forEach { group ->
            item(key = "month-${group.month}") {
                Text(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
                    text = group.monthLabel.orEmpty(),
                    style = WishBoardTheme.typography.suitD3.copy(lineHeight = 16.sp),
                    color = WishBoardTheme.colors.gray300,
                )
            }

            items(items = group.items, key = { it.id }) { item ->
                PaymentHistoryItem(item = item, onClick = { onClickPayment(item.id) })
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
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
                    .background(color = WishBoardTheme.colors.gray700, shape = RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                text = "무료 체험 중",
                style = WishBoardTheme.typography.suitH6.copy(lineHeight = 14.sp),
                color = WishBoardTheme.colors.white,
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Text(
            text = card.title,
            style = WishBoardTheme.typography.suitB1.copy(lineHeight = 22.sp),
            color = WishBoardTheme.colors.gray700,
        )

        card.lines.forEach { line ->
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = line,
                style = WishBoardTheme.typography.suitD3.copy(lineHeight = 16.sp),
                color = WishBoardTheme.colors.gray300,
            )
        }

        card.footer?.let { footer ->
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = footer,
                style = WishBoardTheme.typography.suitD3.copy(fontSize = 10.sp, lineHeight = 14.sp),
                color = WishBoardTheme.colors.gray300,
            )
        }
    }
}

@Composable
private fun PaymentHistoryItem(item: PaymentHistoryItemUiModel, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .noRippleClickable { onClick() }
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = item.title,
                style = WishBoardTheme.typography.suitB2.copy(lineHeight = 20.sp),
                color = WishBoardTheme.colors.gray700,
            )
            Text(
                text = item.subtitle,
                style = WishBoardTheme.typography.suitD3.copy(lineHeight = 16.sp),
                color = WishBoardTheme.colors.gray200,
            )
        }

        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = item.price,
                style = WishBoardTheme.typography.suitB2.copy(
                    lineHeight = 20.sp,
                    textDecoration = if (item.isRefunded) TextDecoration.LineThrough else null,
                ),
                color = if (item.isRefunded) WishBoardTheme.colors.gray200 else WishBoardTheme.colors.gray700,
            )
            item.statusLabel?.let { label ->
                Text(
                    text = label,
                    style = WishBoardTheme.typography.suitD3.copy(fontSize = 10.sp, lineHeight = 14.sp),
                    color = if (item.isRefunded) WishBoardTheme.colors.pink700 else WishBoardTheme.colors.gray300,
                )
            }
        }
    }
}

/** 화면 하단에 고정되는 환불 안내와 구매 복원·구독 해지 링크 */
@Composable
private fun PaymentHistoryFooter(
    hasNotice: Boolean,
    canCancel: Boolean,
    isRestoreEnabled: Boolean,
    onClickRestore: () -> Unit,
    onClickCancel: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (hasNotice) {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = WishBoardTheme.colors.gray50, shape = RoundedCornerShape(8.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                text = "결제와 환불은 Google Play에서 처리돼요. 환불은 Google Play 구매 내역에서 요청할 수 있어요.",
                style = WishBoardTheme.typography.suitD3.copy(fontSize = 10.sp, lineHeight = 14.sp),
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
