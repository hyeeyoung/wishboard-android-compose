package com.hyeeyoung.wishboard.domain.model.user

/** 서버가 스토어에 확인한 뒤 내려주는 현재 구독 상태 */
data class Membership(
    /** 이용 중인 등급. 등급이 늘어날 수 있어 [PLAN_FREE]가 아닌 값은 모두 유료 등급으로 다룬다. */
    val plan: String,
    /** 만료 시각 (Asia/Seoul, yyyy-MM-dd HH:mm:ss). 무료 등급이면 null */
    val expiresAt: String?,
    val isFreeTrial: Boolean,
    /** 이 구독을 결제한 스토어 (APPLE, GOOGLE). 무료 등급이면 null */
    val store: String?,
    /** 결제할 때 그대로 넣는 유저별 UUID (Play Billing의 obfuscatedAccountId) */
    val appAccountToken: String,
    val freeTrialStatus: FreeTrialStatus = FreeTrialStatus.NOT_USED,
    /** 결제 주기. 무료 등급이거나 서버가 모르는 상품이면 null */
    val period: BillingPeriod? = null,
    /** 자동 갱신 중인지. 유료 등급인데 false 면 해지했고 [expiresAt]까지만 쓸 수 있다. */
    val isAutoRenew: Boolean = false,
    /** 다음 결제 일시와 금액. 자동 갱신 중일 때만 있다. */
    val nextPaymentAt: String? = null,
    val nextPaymentPrice: Double? = null,
) {
    val isPaid: Boolean get() = plan != PLAN_FREE

    /** 무료 체험을 지금 쓰고 있거나 이미 써 본 계정인지 */
    val hasFreeTrialHistory: Boolean get() = freeTrialStatus != FreeTrialStatus.NOT_USED

    companion object {
        const val PLAN_FREE = "FREE"
    }
}

/** 무료 체험 상태. 체험은 계정당 한 번이며 iOS와 Android를 합쳐서 센다. */
enum class FreeTrialStatus {
    NOT_USED,

    /** 지금 체험 중. 체험 뒤 첫 결제가 실패한 유예 기간은 [USED]다. */
    IN_PROGRESS,

    /** 체험을 썼고 끝남. 무료 등급으로 돌아가도 유지된다. */
    USED,
    ;

    companion object {
        /** 서버가 값을 내려주지 않거나 모르는 값이면, 체험 중 여부만으로 판단한다. */
        fun of(value: String?, isFreeTrial: Boolean): FreeTrialStatus =
            entries.firstOrNull { it.name == value } ?: if (isFreeTrial) IN_PROGRESS else NOT_USED
    }
}
