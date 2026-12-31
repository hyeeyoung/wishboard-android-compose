package com.hyeeyoung.wishboard.domain.model.user

import java.time.LocalDateTime

/** 구독 결제 주기 */
enum class BillingPeriod {
    MONTHLY,
    YEARLY,
    ;

    companion object {
        /** 서버가 모르는 상품이면 null 을 내려준다. */
        fun of(value: String?): BillingPeriod? = entries.firstOrNull { it.name == value }
    }
}

enum class PaymentStatus {
    PAID,
    REFUNDED,
    TRIAL_IN_PROGRESS,
    TRIAL_ENDED,
    ;

    /** 결제 없이 시작한 무료 체험 내역인지 */
    val isTrial: Boolean get() = this == TRIAL_IN_PROGRESS || this == TRIAL_ENDED

    companion object {
        /** 모르는 값이면 결제 완료로 다룬다. */
        fun of(value: String?): PaymentStatus = entries.firstOrNull { it.name == value } ?: PAID
    }
}

/**
 * 구독 결제 내역 한 건.
 * @param store 결제한 스토어 (APPLE, GOOGLE)
 * @param price 결제 금액. 무료 체험은 0이고, 환불된 결제도 원래 금액이다. 알 수 없으면 null
 * @param currency 통화 (ISO 4217). 알 수 없으면 null
 */
data class MembershipPayment(
    val id: Long,
    val store: String?,
    val period: BillingPeriod?,
    val status: PaymentStatus,
    val price: Double?,
    val currency: String?,
    val paidAt: LocalDateTime?,
)

/**
 * 결제 내역 상세.
 * @param expiresAt 이용 기간의 끝. 시작은 결제 일시다.
 * @param orderId 주문 번호 (Google 주문 번호, Apple 거래 ID)
 * @param nextPaymentAt 다음 결제일. 이 결제의 구독이 자동 갱신 중일 때만 있다.
 */
data class MembershipPaymentDetail(
    val payment: MembershipPayment,
    val expiresAt: LocalDateTime?,
    val orderId: String?,
    val refundedAt: LocalDateTime?,
    val nextPaymentAt: LocalDateTime?,
    val nextPaymentPrice: Double?,
    val nextPaymentCurrency: String?,
)

/** 서버가 내려주는 일시(Asia/Seoul, yyyy-MM-dd HH:mm:ss 또는 ISO 형식)를 읽는다. 읽을 수 없으면 null */
fun parseServerDateTime(value: String?): LocalDateTime? {
    if (value.isNullOrBlank()) return null
    return runCatching { LocalDateTime.parse(value.trim().replace(' ', 'T')) }.getOrNull()
}
