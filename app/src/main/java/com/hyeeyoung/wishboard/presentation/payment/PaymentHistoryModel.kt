package com.hyeeyoung.wishboard.presentation.payment

import com.hyeeyoung.wishboard.domain.model.user.BillingPeriod
import com.hyeeyoung.wishboard.domain.model.user.FreeTrialStatus
import com.hyeeyoung.wishboard.domain.model.user.Membership
import com.hyeeyoung.wishboard.domain.model.user.MembershipPayment
import com.hyeeyoung.wishboard.domain.model.user.MembershipPaymentDetail
import com.hyeeyoung.wishboard.domain.model.user.PaymentStatus
import com.hyeeyoung.wishboard.domain.model.user.parseServerDateTime
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale

/** 결제 내역 화면이 유저의 현재 구독 상태에 따라 갈리는 경우 */
enum class PaymentHistoryUserState(val hasSubscriptionCard: Boolean, val canCancel: Boolean) {
    /** 구독하지 않았거나, 해지해서 남은 기간만 쓰고 있는 유저 */
    NOT_SUBSCRIBED(hasSubscriptionCard = false, canCancel = false),

    /** 자동 갱신 중인 유저 */
    SUBSCRIBED(hasSubscriptionCard = true, canCancel = true),

    /** 무료 체험 중이고 자동 갱신이 켜져 있는 유저 */
    SUBSCRIBED_TRIAL(hasSubscriptionCard = true, canCancel = true),

    /** 무료 체험 중에 해지해서 체험 기간만 남은 유저 */
    NOT_SUBSCRIBED_TRIAL_REMAINING(hasSubscriptionCard = true, canCancel = false),
    ;

    val isTrial: Boolean get() = this == SUBSCRIBED_TRIAL || this == NOT_SUBSCRIBED_TRIAL_REMAINING

    companion object {
        fun of(membership: Membership?): PaymentHistoryUserState {
            if (membership == null || !membership.isPaid) return NOT_SUBSCRIBED
            val isTrial = membership.freeTrialStatus == FreeTrialStatus.IN_PROGRESS
            return when {
                isTrial && membership.isAutoRenew -> SUBSCRIBED_TRIAL
                isTrial -> NOT_SUBSCRIBED_TRIAL_REMAINING
                membership.isAutoRenew -> SUBSCRIBED
                else -> NOT_SUBSCRIBED
            }
        }
    }
}

/**
 * 결제 내역 상단의 현재 구독 카드.
 * @param lines 제목 아래에 한 줄씩 보여줄 안내
 */
data class SubscriptionCardUiModel(
    val isTrial: Boolean,
    val title: String,
    val lines: List<String>,
    /** 카드 하단 안내. 무료 체험 중에는 보여주지 않는다. */
    val footer: String?,
)

fun subscriptionCardOf(membership: Membership?): SubscriptionCardUiModel? {
    val state = PaymentHistoryUserState.of(membership)
    if (membership == null || !state.hasSubscriptionCard) return null

    val storeName = storeNameOf(membership.store)
    val nextPaymentDate = parseServerDateTime(membership.nextPaymentAt)?.toLocalDate()?.format(DATE_FORMAT)
    val nextPaymentPrice = membership.nextPaymentPrice?.let { formatPaymentPrice(price = it, currency = null) }
    // 만료 시각이 곧 다음 결제 시각이라, 마지막으로 쓸 수 있는 날은 그 전날이다.
    val lastTrialDate = parseServerDateTime(membership.expiresAt)?.toLocalDate()?.minusDays(1)?.format(DATE_FORMAT)

    val lines = when (state) {
        PaymentHistoryUserState.SUBSCRIBED -> listOfNotNull(
            nextPaymentDate?.let { date -> listOfNotNull("다음 결제일 $date", nextPaymentPrice).joinToString(" · ") },
        )

        // 무료 체험은 끝나도 자동으로 결제되지 않으므로 결제 예정일을 보여주지 않는다.
        else -> listOfNotNull(lastTrialDate?.let { "${it}까지 체험할 수 있어요!" })
    }

    return SubscriptionCardUiModel(
        isTrial = state.isTrial,
        title = listOfNotNull("Wish Board Plus", periodLabelOf(membership.period)).joinToString(" "),
        lines = lines,
        footer = if (state.isTrial) null else "${storeName}에서 구독을 관리하거나 해지할 수 있어요",
    )
}

/** 결제 내역 목록의 한 줄 */
data class PaymentHistoryItemUiModel(
    val id: Long,
    val title: String,
    val subtitle: String,
    val price: String,
    val status: PaymentStatus,
) {
    /** 금액 아래에 보여줄 상태. 무료 체험은 상태를 보여주지 않는다. */
    val statusLabel: String?
        get() = when (status) {
            PaymentStatus.PAID -> "결제 완료"
            PaymentStatus.REFUNDED -> "환불 완료"
            PaymentStatus.TRIAL_IN_PROGRESS, PaymentStatus.TRIAL_ENDED -> null
        }

    val isRefunded: Boolean get() = status == PaymentStatus.REFUNDED
}

/** 같은 달에 결제한 내역 묶음. [month]는 결제 일시를 모르면 null */
data class PaymentHistoryGroup(val month: YearMonth?, val items: List<PaymentHistoryItemUiModel>) {
    val monthLabel: String? get() = month?.let { "${it.year}년 ${it.monthValue}월" }
}

/** 결제 내역을 서버가 준 순서(최신순)를 유지한 채 결제한 달별로 묶는다. */
fun List<MembershipPayment>.groupByMonth(): List<PaymentHistoryGroup> =
    groupBy { payment -> payment.paidAt?.let(YearMonth::from) }
        .map { (month, payments) -> PaymentHistoryGroup(month = month, items = payments.map { it.toUiModel() }) }

fun MembershipPayment.toUiModel() = PaymentHistoryItemUiModel(
    id = id,
    title = listOfNotNull("Plus", periodLabelOf(period), if (status.isTrial) "무료 체험" else "구독").joinToString(" "),
    subtitle = listOfNotNull(paidAt?.format(MONTH_DAY_FORMAT), storeNameOf(store)).joinToString(" · "),
    price = formatPaymentPrice(price = price, currency = currency),
    status = status,
)

fun periodLabelOf(period: BillingPeriod?): String? = when (period) {
    BillingPeriod.MONTHLY -> "월간"
    BillingPeriod.YEARLY -> "연간"
    null -> null
}

fun storeNameOf(store: String?): String = if (store == STORE_APPLE) "App Store" else "Google Play"

/** 원화(또는 통화를 모를 때)는 "1,900원", 그 밖의 통화는 그 통화 표기로 보여준다. 금액을 모르면 "-" */
fun formatPaymentPrice(price: Double?, currency: String?): String {
    if (price == null) return "-"
    if (currency == null || currency == CURRENCY_KRW) {
        return "${NumberFormat.getNumberInstance(Locale.US).format(price.toLong())}원"
    }
    return runCatching {
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            this.currency = Currency.getInstance(currency)
        }.format(price)
    }.getOrDefault("$price $currency")
}

fun LocalDateTime.toDateTimeText(): String = format(DATE_TIME_FORMAT)

fun LocalDate.toDateText(): String = format(DATE_FORMAT)

const val STORE_APPLE = "APPLE"
const val APP_STORE_SUBSCRIPTIONS_URL = "https://apps.apple.com/account/subscriptions"
private const val CURRENCY_KRW = "KRW"
private val DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy.MM.dd")
private val DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm")
private val MONTH_DAY_FORMAT = DateTimeFormatter.ofPattern("MM.dd")

/** 결제 내역 상세의 한 줄. [isCopyable]이면 값을 눌러 복사할 수 있다. */
data class DetailRowUiModel(val label: String, val value: String, val isCopyable: Boolean = false)

/** 상세 화면에 보여줄 항목. 값이 없는 항목은 빠진다. */
fun detailRowsOf(detail: MembershipPaymentDetail): List<DetailRowUiModel> {
    val payment = detail.payment
    // 만료 시각이 곧 다음 결제 시각이라, 이용 기간의 마지막 날은 그 전날이다.
    val lastDate = detail.expiresAt?.toLocalDate()?.minusDays(1)
    val usagePeriod = payment.paidAt?.toLocalDate()?.let { start ->
        listOfNotNull(start, lastDate?.takeIf { !it.isBefore(start) }).joinToString(" – ") { it.toDateText() }
    }
    // 무료 체험은 끝나도 자동으로 결제되지 않으므로 다음 결제일을 보여주지 않는다.
    val nextPayment = detail.nextPaymentAt?.takeIf { !payment.status.isTrial }?.toLocalDate()?.toDateText()

    return listOfNotNull(
        payment.paidAt?.let { DetailRowUiModel(label = "결제일", value = it.toDateTimeText()) },
        detail.refundedAt?.let { DetailRowUiModel(label = "환불일", value = it.toDateTimeText()) },
        usagePeriod?.let { DetailRowUiModel(label = "이용 기간", value = it) },
        DetailRowUiModel(label = "결제 수단", value = storeNameOf(payment.store)),
        nextPayment?.let { DetailRowUiModel(label = "다음 결제일", value = it) },
        detail.orderId?.takeIf { it.isNotBlank() }
            ?.let { DetailRowUiModel(label = "주문 번호", value = it, isCopyable = true) },
    )
}

fun statusLabelOf(status: PaymentStatus): String = when (status) {
    PaymentStatus.PAID -> "결제 완료"
    PaymentStatus.REFUNDED -> "환불 완료"
    PaymentStatus.TRIAL_IN_PROGRESS -> "체험 중"
    PaymentStatus.TRIAL_ENDED -> "체험 종료"
}

/** 상세 화면 하단의 안내 */
data class CalloutUiModel(val title: String, val description: String)

/** 결제 완료된 내역에만 환불 안내를 보여준다. */
fun calloutOf(payment: MembershipPayment): CalloutUiModel? = when (payment.status) {
    PaymentStatus.PAID -> CalloutUiModel(
        title = "환불이 필요하신가요?",
        description = "${storeNameOf(payment.store)} 구매 내역에서 직접 요청할 수 있어요. 해결이 안 되면 문의해 주세요.",
    )

    PaymentStatus.REFUNDED, PaymentStatus.TRIAL_IN_PROGRESS, PaymentStatus.TRIAL_ENDED -> null
}
