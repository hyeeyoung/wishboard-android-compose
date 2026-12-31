package com.hyeeyoung.wishboard.data.remote.model.user

import com.hyeeyoung.wishboard.domain.model.user.BillingPeriod
import com.hyeeyoung.wishboard.domain.model.user.MembershipPayment
import com.hyeeyoung.wishboard.domain.model.user.MembershipPaymentDetail
import com.hyeeyoung.wishboard.domain.model.user.PaymentStatus
import com.hyeeyoung.wishboard.domain.model.user.parseServerDateTime
import kotlinx.serialization.Serializable

@Serializable
data class MembershipPaymentDto(
    val id: Long,
    val store: String? = null,
    val period: String? = null,
    val status: String? = null,
    val price: Double? = null,
    val currency: String? = null,
    val paidAt: String? = null,
) {
    fun toDomain() = MembershipPayment(
        id = id,
        store = store,
        period = BillingPeriod.of(period),
        status = PaymentStatus.of(status),
        price = price,
        currency = currency,
        paidAt = parseServerDateTime(paidAt),
    )
}

@Serializable
data class MembershipPaymentDetailDto(
    val id: Long,
    val store: String? = null,
    val period: String? = null,
    val status: String? = null,
    val price: Double? = null,
    val currency: String? = null,
    val paidAt: String? = null,
    val expiresAt: String? = null,
    val orderId: String? = null,
    val refundedAt: String? = null,
    val nextPaymentAt: String? = null,
    val nextPaymentPrice: Double? = null,
    val nextPaymentCurrency: String? = null,
) {
    fun toDomain() = MembershipPaymentDetail(
        payment = MembershipPayment(
            id = id,
            store = store,
            period = BillingPeriod.of(period),
            status = PaymentStatus.of(status),
            price = price,
            currency = currency,
            paidAt = parseServerDateTime(paidAt),
        ),
        expiresAt = parseServerDateTime(expiresAt),
        orderId = orderId,
        refundedAt = parseServerDateTime(refundedAt),
        nextPaymentAt = parseServerDateTime(nextPaymentAt),
        nextPaymentPrice = nextPaymentPrice,
        nextPaymentCurrency = nextPaymentCurrency,
    )
}
