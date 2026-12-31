package com.hyeeyoung.wishboard.presentation.payment

import com.hyeeyoung.wishboard.domain.model.user.BillingPeriod
import com.hyeeyoung.wishboard.domain.model.user.FreeTrialStatus
import com.hyeeyoung.wishboard.domain.model.user.Membership
import com.hyeeyoung.wishboard.domain.model.user.MembershipPayment
import com.hyeeyoung.wishboard.domain.model.user.MembershipPaymentDetail
import com.hyeeyoung.wishboard.domain.model.user.PaymentStatus
import com.hyeeyoung.wishboard.domain.model.user.parseServerDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.YearMonth

class PaymentHistoryModelTest {
    private fun membership(
        plan: String = "PLUS",
        freeTrialStatus: FreeTrialStatus = FreeTrialStatus.USED,
        isAutoRenew: Boolean = true,
    ) = Membership(
        plan = plan,
        expiresAt = "2027-01-12 14:32:00",
        isFreeTrial = freeTrialStatus == FreeTrialStatus.IN_PROGRESS,
        store = "GOOGLE",
        appAccountToken = "token",
        freeTrialStatus = freeTrialStatus,
        period = BillingPeriod.MONTHLY,
        isAutoRenew = isAutoRenew,
        nextPaymentAt = if (isAutoRenew) "2027-01-12 14:32:00" else null,
        nextPaymentPrice = if (isAutoRenew) 1900.0 else null,
    )

    private fun payment(
        id: Long = 1,
        status: PaymentStatus = PaymentStatus.PAID,
        price: Double? = 1900.0,
        paidAt: LocalDateTime? = LocalDateTime.of(2026, 12, 12, 14, 32),
    ) = MembershipPayment(
        id = id,
        store = "GOOGLE",
        period = BillingPeriod.MONTHLY,
        status = status,
        price = price,
        currency = "KRW",
        paidAt = paidAt,
    )

    @Test
    fun `구독 상태에 따라 유저 상태가 갈린다`() {
        assertEquals(PaymentHistoryUserState.NOT_SUBSCRIBED, PaymentHistoryUserState.of(null))
        assertEquals(PaymentHistoryUserState.NOT_SUBSCRIBED, PaymentHistoryUserState.of(membership(plan = "FREE")))
        assertEquals(PaymentHistoryUserState.SUBSCRIBED, PaymentHistoryUserState.of(membership()))
        assertEquals(
            PaymentHistoryUserState.SUBSCRIBED_TRIAL,
            PaymentHistoryUserState.of(membership(freeTrialStatus = FreeTrialStatus.IN_PROGRESS)),
        )
        assertEquals(
            PaymentHistoryUserState.NOT_SUBSCRIBED_TRIAL_REMAINING,
            PaymentHistoryUserState.of(membership(freeTrialStatus = FreeTrialStatus.IN_PROGRESS, isAutoRenew = false)),
        )
        // 해지해서 남은 기간만 쓰는 유저는 미구독 유저로 본다.
        assertEquals(
            PaymentHistoryUserState.NOT_SUBSCRIBED,
            PaymentHistoryUserState.of(membership(isAutoRenew = false)),
        )
    }

    @Test
    fun `구독 중이면 카드에 다음 결제일과 금액을 보여준다`() {
        val card = subscriptionCardOf(membership())!!

        assertEquals(false, card.isTrial)
        assertEquals("Wish Board Plus 월간", card.title)
        assertEquals(listOf("다음 결제일 2027.01.12 · 1,900원"), card.lines)
        assertEquals("Google Play에서 구독을 관리하거나 해지할 수 있어요", card.footer)
    }

    @Test
    fun `무료 체험 중이면 카드에 체험 마지막 날만 보여주고 하단 안내는 없다`() {
        val card = subscriptionCardOf(membership(freeTrialStatus = FreeTrialStatus.IN_PROGRESS))!!

        assertEquals(true, card.isTrial)
        assertEquals(listOf("2027.01.11까지 체험할 수 있어요!"), card.lines)
        assertNull(card.footer)
    }

    @Test
    fun `체험 중 해지했으면 카드에 체험 마지막 날만 보여준다`() {
        val card = subscriptionCardOf(membership(freeTrialStatus = FreeTrialStatus.IN_PROGRESS, isAutoRenew = false))!!

        assertEquals(listOf("2027.01.11까지 체험할 수 있어요!"), card.lines)
        assertNull(card.footer)
    }

    @Test
    fun `미구독 유저에게는 카드를 보여주지 않는다`() {
        assertNull(subscriptionCardOf(null))
        assertNull(subscriptionCardOf(membership(plan = "FREE")))
        assertNull(subscriptionCardOf(membership(isAutoRenew = false)))
    }

    @Test
    fun `결제 내역을 순서를 유지한 채 달별로 묶는다`() {
        val groups = listOf(
            payment(id = 3, paidAt = LocalDateTime.of(2026, 12, 12, 14, 32)),
            payment(id = 2, status = PaymentStatus.REFUNDED, paidAt = LocalDateTime.of(2026, 11, 12, 9, 0)),
            payment(
                id = 1,
                status = PaymentStatus.TRIAL_ENDED,
                price = 0.0,
                paidAt = LocalDateTime.of(2026, 11, 5, 9, 0),
            ),
        ).groupByMonth()

        assertEquals(listOf(YearMonth.of(2026, 12), YearMonth.of(2026, 11)), groups.map { it.month })
        assertEquals("2026년 12월", groups[0].monthLabel)
        assertEquals(listOf(2L, 1L), groups[1].items.map { it.id })
    }

    @Test
    fun `결제 내역 한 줄은 상태에 따라 제목과 상태 문구가 달라진다`() {
        val paid = payment().toUiModel()
        assertEquals("Plus 월간 구독", paid.title)
        assertEquals("12.12 · Google Play", paid.subtitle)
        assertEquals("1,900원", paid.price)
        assertEquals("결제 완료", paid.statusLabel)

        val refunded = payment(status = PaymentStatus.REFUNDED).toUiModel()
        assertEquals(true, refunded.isRefunded)
        assertEquals("환불 완료", refunded.statusLabel)

        val trial = payment(status = PaymentStatus.TRIAL_ENDED, price = 0.0).toUiModel()
        assertEquals("Plus 월간 무료 체험", trial.title)
        assertEquals("0원", trial.price)
        assertNull(trial.statusLabel)
    }

    @Test
    fun `금액은 통화에 맞게 표기한다`() {
        assertEquals("19,000원", formatPaymentPrice(price = 19000.0, currency = "KRW"))
        assertEquals("$1.99", formatPaymentPrice(price = 1.99, currency = "USD"))
        assertEquals("-", formatPaymentPrice(price = null, currency = "KRW"))
    }

    @Test
    fun `상세 항목은 값이 있는 것만 시안 순서대로 나온다`() {
        val detail = MembershipPaymentDetail(
            payment = payment(),
            expiresAt = LocalDateTime.of(2027, 1, 12, 14, 32),
            orderId = "GPA.3381-2207-4410-55123",
            refundedAt = null,
            nextPaymentAt = LocalDateTime.of(2027, 1, 12, 14, 32),
            nextPaymentPrice = 1900.0,
            nextPaymentCurrency = "KRW",
        )

        assertEquals(
            listOf(
                DetailRowUiModel("결제일", "2026.12.12 14:32"),
                DetailRowUiModel("이용 기간", "2026.12.12 – 2027.01.11"),
                DetailRowUiModel("결제 수단", "Google Play"),
                DetailRowUiModel("다음 결제일", "2027.01.12"),
                DetailRowUiModel("주문 번호", "GPA.3381-2207-4410-55123", isCopyable = true),
            ),
            detailRowsOf(detail),
        )
    }

    @Test
    fun `환불된 결제는 환불일을 보여주고 다음 결제일은 없다`() {
        val detail = MembershipPaymentDetail(
            payment = payment(status = PaymentStatus.REFUNDED),
            expiresAt = LocalDateTime.of(2027, 1, 12, 14, 32),
            orderId = null,
            refundedAt = LocalDateTime.of(2026, 12, 20, 10, 0),
            nextPaymentAt = null,
            nextPaymentPrice = null,
            nextPaymentCurrency = null,
        )

        assertEquals(listOf("결제일", "환불일", "이용 기간", "결제 수단"), detailRowsOf(detail).map { it.label })
        assertNull(calloutOf(detail.payment))
    }

    @Test
    fun `체험 중인 내역은 다음 결제일과 하단 안내를 보여주지 않는다`() {
        val detail = MembershipPaymentDetail(
            payment = payment(status = PaymentStatus.TRIAL_IN_PROGRESS, price = 0.0),
            expiresAt = LocalDateTime.of(2026, 12, 26, 14, 32),
            orderId = null,
            refundedAt = null,
            nextPaymentAt = LocalDateTime.of(2026, 12, 26, 14, 32),
            nextPaymentPrice = 19000.0,
            nextPaymentCurrency = "KRW",
        )

        assertEquals(listOf("결제일", "이용 기간", "결제 수단"), detailRowsOf(detail).map { it.label })
        assertNull(calloutOf(detail.payment))
    }

    @Test
    fun `서버 일시는 공백 구분과 ISO 형식을 모두 읽는다`() {
        val expected = LocalDateTime.of(2026, 12, 12, 14, 32)
        assertEquals(expected, parseServerDateTime("2026-12-12 14:32:00"))
        assertEquals(expected, parseServerDateTime("2026-12-12T14:32:00"))
        assertNull(parseServerDateTime(null))
        assertNull(parseServerDateTime("알 수 없음"))
    }
}
