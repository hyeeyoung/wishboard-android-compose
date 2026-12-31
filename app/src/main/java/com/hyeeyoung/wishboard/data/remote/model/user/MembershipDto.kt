package com.hyeeyoung.wishboard.data.remote.model.user

import com.hyeeyoung.wishboard.domain.model.user.BillingPeriod
import com.hyeeyoung.wishboard.domain.model.user.FreeTrialStatus
import com.hyeeyoung.wishboard.domain.model.user.Membership
import kotlinx.serialization.Serializable

@Serializable
data class VerifyMembershipRequestDto(
    val store: String,
    val purchaseToken: String,
    val productId: String,
) {
    companion object {
        const val STORE_GOOGLE = "GOOGLE"
    }
}

@Serializable
data class MembershipDto(
    val plan: String,
    val expiresAt: String? = null,
    val freeTrial: Boolean = false,
    val store: String? = null,
    val appAccountToken: String = "",
    val freeTrialStatus: String? = null,
    val period: String? = null,
    val autoRenew: Boolean = false,
    val nextPaymentAt: String? = null,
    val nextPaymentPrice: Double? = null,
) {
    fun toDomain() = Membership(
        plan = plan,
        expiresAt = expiresAt,
        isFreeTrial = freeTrial,
        store = store,
        appAccountToken = appAccountToken,
        freeTrialStatus = FreeTrialStatus.of(value = freeTrialStatus, isFreeTrial = freeTrial),
        period = BillingPeriod.of(period),
        isAutoRenew = autoRenew,
        nextPaymentAt = nextPaymentAt,
        nextPaymentPrice = nextPaymentPrice,
    )
}
