package com.hyeeyoung.wishboard.presentation.util.extension

import java.time.Instant
import java.time.ZoneId

/**
 * 점검 종료 시간을 알럿 문구용으로 변환한다. 예) `12월 7일 오전 6시`, `12월 7일 오전 6시 30분`
 * 분이 0분이면 노출하지 않는다.
 */
fun Instant.toMaintenanceEndTimeText(zone: ZoneId = ZoneId.systemDefault()): String {
    val time = atZone(zone)
    val period = if (time.hour < NOON_HOUR) "오전" else "오후"
    val hour12 = (time.hour % NOON_HOUR).let { if (it == 0) NOON_HOUR else it }
    val dateAndHour = "${time.monthValue}월 ${time.dayOfMonth}일 $period ${hour12}시"

    return if (time.minute == 0) dateAndHour else "$dateAndHour ${time.minute}분"
}

private const val NOON_HOUR = 12
