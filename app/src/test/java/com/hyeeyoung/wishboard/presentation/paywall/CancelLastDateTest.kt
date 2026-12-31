package com.hyeeyoung.wishboard.presentation.paywall

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CancelLastDateTest {
    @Test
    fun `마지막 이용일은 만료일 전날이다`() {
        assertEquals("2026. 12. 30.", cancelLastDateOf("2026-12-31 14:32:00"))
        assertEquals("2026. 12. 31.", cancelLastDateOf("2027-01-01 00:00:00"))
    }

    @Test
    fun `만료 시각을 모르면 날짜가 없다`() {
        assertNull(cancelLastDateOf(null))
        assertNull(cancelLastDateOf(""))
    }
}
