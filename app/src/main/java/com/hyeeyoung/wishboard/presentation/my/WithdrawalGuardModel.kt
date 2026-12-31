package com.hyeeyoung.wishboard.presentation.my

import com.hyeeyoung.wishboard.domain.model.user.BillingPeriod
import com.hyeeyoung.wishboard.domain.model.user.FreeTrialStatus
import com.hyeeyoung.wishboard.domain.model.user.Membership
import com.hyeeyoung.wishboard.domain.model.user.parseServerDateTime
import com.hyeeyoung.wishboard.presentation.payment.formatPaymentPrice
import com.hyeeyoung.wishboard.presentation.payment.storeNameOf
import java.time.format.DateTimeFormatter

/** 구독 중인 유저가 탈퇴하려 할 때 먼저 알려야 하는 내용의 종류 */
enum class WithdrawalGuardType {
    /** 자동 갱신 중: 탈퇴해도 스토어 구독은 해지되지 않으므로 먼저 해지하도록 안내한다. */
    AUTO_RENEWING,

    /** 무료 체험 중: 결제 이력이 없어 구독 중이라고 생각하지 못하는 경우라 따로 안내한다. */
    FREE_TRIAL,

    /** 이미 해지했고 이용 기간이 남음: 남은 혜택이 사라진다는 점만 안내한다. */
    CANCELED,
}

data class WithdrawalGuardRow(val label: String, val value: String)

data class WithdrawalGuardUiModel(
    val type: WithdrawalGuardType,
    val title: String,
    val description: String,
    val rows: List<WithdrawalGuardRow>,
    val primaryLabel: String,
    /** 구독을 결제한 스토어 (APPLE, GOOGLE) */
    val store: String?,
)

/** @return 탈퇴 전에 띄울 안내. 이용 중인 구독이 없으면 null */
fun withdrawalGuardOf(membership: Membership?): WithdrawalGuardUiModel? {
    if (membership == null || !membership.isPaid) return null

    val lastDateRow = parseServerDateTime(membership.expiresAt)?.let { expiresAt ->
        WithdrawalGuardRow(label = "Plus 이용 가능", value = "${expiresAt.minusDays(1).format(GUARD_DATE_FORMAT)}까지")
    }

    return when {
        membership.freeTrialStatus == FreeTrialStatus.IN_PROGRESS -> WithdrawalGuardUiModel(
            type = WithdrawalGuardType.FREE_TRIAL,
            title = "무료 체험 혜택이 사라져요",
            description = "탈퇴하면 남은 무료 체험 혜택도 함께 사라져요.",
            rows = listOfNotNull(lastDateRow),
            primaryLabel = KEEP_USING_LABEL,
            store = membership.store,
        )

        membership.isAutoRenew -> autoRenewingGuardOf(membership)

        else -> WithdrawalGuardUiModel(
            type = WithdrawalGuardType.CANCELED,
            title = "남은 Plus 기간이 함께 사라져요",
            description = "구독은 이미 해지되어 더 결제되지 않아요. 다만 탈퇴하면 남은 기간의 Plus 혜택도 바로 쓸 수 없어요.",
            rows = listOfNotNull(lastDateRow),
            primaryLabel = KEEP_USING_LABEL,
            store = membership.store,
        )
    }
}

private fun autoRenewingGuardOf(membership: Membership): WithdrawalGuardUiModel {
    val cycle = when (membership.period) {
        BillingPeriod.MONTHLY -> "매월 "
        BillingPeriod.YEARLY -> "매년 "
        null -> ""
    }
    val pricePrefix = when (membership.period) {
        BillingPeriod.MONTHLY -> "월 "
        BillingPeriod.YEARLY -> "연 "
        null -> ""
    }
    val nextPaymentAt = parseServerDateTime(membership.nextPaymentAt ?: membership.expiresAt)

    return WithdrawalGuardUiModel(
        type = WithdrawalGuardType.AUTO_RENEWING,
        title = "구독을 먼저 해지해 주세요",
        description = "탈퇴해도 ${storeNameOf(membership.store)} 구독은 자동으로 해지되지 않아요. " +
            "해지하지 않으면 탈퇴 후에도 ${cycle}결제가 계속돼요.",
        rows = listOfNotNull(
            nextPaymentAt?.let { WithdrawalGuardRow(label = "다음 결제일", value = it.format(GUARD_DATE_FORMAT)) },
            membership.nextPaymentPrice?.let { price ->
                WithdrawalGuardRow(
                    label = "결제 금액",
                    value = pricePrefix + formatPaymentPrice(price = price, currency = null),
                )
            },
        ),
        primaryLabel = "구독 해지하러 가기",
        store = membership.store,
    )
}

private const val KEEP_USING_LABEL = "계속 이용하기"
private val GUARD_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy.MM.dd")
