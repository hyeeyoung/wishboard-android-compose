package com.hyeeyoung.wishboard.presentation.payment

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.hyeeyoung.wishboard.BuildConfig
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.data.billing.SubscriptionCanceller
import com.hyeeyoung.wishboard.designsystem.component.WishBoardGlobalSnackbarMessage
import com.hyeeyoung.wishboard.designsystem.component.loading.ThreeDotsLoadingView
import com.hyeeyoung.wishboard.designsystem.component.topbar.WishBoardTopBar
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.domain.model.user.BillingPeriod
import com.hyeeyoung.wishboard.domain.model.user.MembershipPayment
import com.hyeeyoung.wishboard.domain.model.user.MembershipPaymentDetail
import com.hyeeyoung.wishboard.domain.model.user.PaymentStatus
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardTopBarModel
import com.hyeeyoung.wishboard.presentation.util.annotation.DefaultPreview
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable
import com.hyeeyoung.wishboard.presentation.util.extension.openExternalBrowser
import com.hyeeyoung.wishboard.presentation.util.extension.safePopBackStack
import com.hyeeyoung.wishboard.presentation.util.extension.sendMail
import java.time.LocalDateTime

@Composable
fun PaymentHistoryDetailScreen(
    navController: NavController,
    viewModel: PaymentHistoryDetailViewModel = hiltViewModel(),
) {
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val context = LocalContext.current

    WishBoardGlobalSnackbarMessage(snackbarChannel = viewModel.snackBarChannel)

    PaymentHistoryDetailScreen(
        detail = detail,
        onClickBack = navController::safePopBackStack,
        onClickCopyOrderId = { orderId ->
            context.copyToClipboard(label = "주문 번호", text = orderId)
            // Android 13부터는 시스템이 복사했다고 알려주므로 그 아래 버전에서만 직접 알린다.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                viewModel.updateSnackbarMessage(message = "주문 번호를 복사했어요")
            }
        },
        onClickStore = { store ->
            context.openExternalBrowser(
                if (store == STORE_APPLE) APP_STORE_SUBSCRIPTIONS_URL else SubscriptionCanceller.PLAY_ORDER_HISTORY_URL,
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
fun PaymentHistoryDetailScreen(
    detail: MembershipPaymentDetail?,
    onClickBack: () -> Unit,
    onClickCopyOrderId: (String) -> Unit,
    onClickStore: (store: String?) -> Unit,
    onClickContactUs: () -> Unit,
) {
    Scaffold(
        containerColor = WishBoardTheme.colors.white,
        topBar = {
            WishBoardTopBar(
                topBarModel = WishBoardTopBarModel(
                    startIcon = WishBoardTopBarModel.TopBarIcon.BACK,
                    onClickStartIcon = onClickBack,
                ),
            )
        },
    ) { paddingValues ->
        if (detail == null) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                ThreeDotsLoadingView()
            }
            return@Scaffold
        }

        val payment = detail.payment
        val callout = calloutOf(payment)

        // 콜아웃은 위 영역과 32dp 이상 떨어뜨리고, 공간이 남으면 화면 하단에서 64dp 띄워 붙인다.
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight),
            ) {
                PaymentSummary(payment = payment)

                Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(WishBoardTheme.colors.gray50))

                Column(
                    modifier = Modifier.padding(start = 23.dp, end = 23.dp, top = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(32.dp),
                ) {
                    detailRowsOf(detail).forEach { row ->
                        DetailRow(row = row, onClickCopy = onClickCopyOrderId)
                    }
                }

                if (callout != null) {
                    Spacer(modifier = Modifier.weight(1f))
                    Callout(
                        callout = callout,
                        onClickStore = { onClickStore(payment.store) },
                        onClickContactUs = onClickContactUs,
                    )
                    Spacer(modifier = Modifier.height(64.dp))
                }
            }
        }
    }
}

@Composable
private fun PaymentSummary(payment: MembershipPayment) {
    val isRefunded = payment.status == PaymentStatus.REFUNDED

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            modifier = Modifier
                .background(
                    color = if (isRefunded) PaymentRefundChipColor else WishBoardTheme.colors.gray50,
                    shape = RoundedCornerShape(12.dp),
                )
                .padding(horizontal = 12.dp, vertical = 6.dp),
            text = statusLabelOf(payment.status),
            style = WishBoardTheme.typography.suitB3.copy(lineHeight = 16.sp),
            color = if (isRefunded) WishBoardTheme.colors.pink700 else WishBoardTheme.colors.gray600,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = formatPaymentPrice(price = payment.price, currency = payment.currency),
            style = WishBoardTheme.typography.suitH0.copy(fontSize = 32.sp, lineHeight = 38.sp),
            color = PaymentTitleColor,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = listOfNotNull("Wish Board Plus", periodLabelOf(payment.period), "구독").joinToString(" "),
            style = WishBoardTheme.typography.suitD2.copy(lineHeight = 16.sp),
            color = PaymentDescriptionColor,
        )
    }
}

@Composable
private fun DetailRow(row: DetailRowUiModel, onClickCopy: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = row.label,
            style = WishBoardTheme.typography.suitD2.copy(lineHeight = 16.sp),
            color = WishBoardTheme.colors.gray300,
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .noRippleClickable(enabled = row.isCopyable) { onClickCopy(row.value) },
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                modifier = Modifier.weight(1f, fill = false),
                text = row.value,
                style = WishBoardTheme.typography.suitD2.copy(
                    fontSize = if (row.isCopyable) 12.sp else 14.sp,
                    lineHeight = if (row.isCopyable) 14.sp else 16.sp,
                ),
                color = WishBoardTheme.colors.gray700,
                textAlign = TextAlign.End,
            )
            if (row.isCopyable) {
                Image(
                    modifier = Modifier.size(width = 16.dp, height = 18.dp),
                    painter = painterResource(R.drawable.ic_copy),
                    contentDescription = "주문 번호 복사",
                )
            }
        }
    }
}

@Composable
private fun Callout(callout: CalloutUiModel, onClickStore: () -> Unit, onClickContactUs: () -> Unit) {
    Column(
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 32.dp)
            .fillMaxWidth()
            .background(color = WishBoardTheme.colors.gray50, shape = RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = callout.title,
            style = WishBoardTheme.typography.suitH3.copy(lineHeight = 16.sp),
            color = PaymentTitleColor,
        )
        Text(
            text = callout.description,
            style = WishBoardTheme.typography.suitD3.copy(lineHeight = 18.sp),
            color = PaymentDescriptionColor,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            CalloutLink(text = "스토어로 이동하기", onClick = onClickStore)
            CalloutLink(text = "문의하기", onClick = onClickContactUs)
        }
    }
}

@Composable
private fun CalloutLink(text: String, onClick: () -> Unit) {
    Text(
        modifier = Modifier.noRippleClickable { onClick() },
        text = text,
        style = WishBoardTheme.typography.suitB3.copy(lineHeight = 16.sp, textDecoration = TextDecoration.Underline),
        color = WishBoardTheme.colors.gray600,
    )
}

private fun Context.copyToClipboard(label: String, text: String) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

private const val APP_STORE_SUBSCRIPTIONS_URL = "https://apps.apple.com/account/subscriptions"

@DefaultPreview
@Composable
private fun PreviewPaymentHistoryDetailScreen() {
    PaymentHistoryDetailScreen(
        detail = MembershipPaymentDetail(
            payment = MembershipPayment(
                id = 12,
                store = "GOOGLE",
                period = BillingPeriod.MONTHLY,
                status = PaymentStatus.PAID,
                price = 1900.0,
                currency = "KRW",
                paidAt = LocalDateTime.of(2026, 12, 12, 14, 32),
            ),
            expiresAt = LocalDateTime.of(2027, 1, 12, 14, 32),
            orderId = "GPA.3381-2207-4410-55123",
            refundedAt = null,
            nextPaymentAt = LocalDateTime.of(2027, 1, 12, 14, 32),
            nextPaymentPrice = 1900.0,
            nextPaymentCurrency = "KRW",
        ),
        onClickBack = {},
        onClickCopyOrderId = {},
        onClickStore = {},
        onClickContactUs = {},
    )
}
