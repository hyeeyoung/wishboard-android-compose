package com.hyeeyoung.wishboard.presentation.util.extension

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class InstantExtTest {
    private val seoul = ZoneId.of("Asia/Seoul")

    private fun format(kst: String) = LocalDateTime.parse(kst).atZone(seoul).toInstant().toMaintenanceEndTimeText(seoul)

    @Test
    fun `0분이면 분을 노출하지 않는다`() {
        assertEquals("12월 7일 오전 6시", format("2025-12-07T06:00:00"))
        assertEquals("12월 7일 오전 6시", format("2025-12-07T06:00:59"))
    }

    @Test
    fun `0분이 아니면 분을 함께 노출한다`() {
        assertEquals("12월 7일 오전 6시 30분", format("2025-12-07T06:30:00"))
        assertEquals("12월 7일 오전 6시 5분", format("2025-12-07T06:05:00"))
    }

    @Test
    fun `오전과 오후를 12시간제로 표기한다`() {
        assertEquals("12월 7일 오전 12시", format("2025-12-07T00:00:00"))
        assertEquals("12월 7일 오후 12시", format("2025-12-07T12:00:00"))
        assertEquals("12월 7일 오후 1시 15분", format("2025-12-07T13:15:00"))
        assertEquals("12월 7일 오후 11시 59분", format("2025-12-07T23:59:00"))
    }

    @Test
    fun `월과 일은 0을 채우지 않는다`() {
        assertEquals("1월 2일 오전 3시", format("2026-01-02T03:00:00"))
    }

    @Test
    fun `주어진 시간대 기준으로 변환한다`() {
        val instant = Instant.parse("2025-12-06T21:00:00Z")

        assertEquals("12월 7일 오전 6시", instant.toMaintenanceEndTimeText(seoul))
        assertEquals("12월 6일 오후 9시", instant.toMaintenanceEndTimeText(ZoneId.of("UTC")))
    }
}
