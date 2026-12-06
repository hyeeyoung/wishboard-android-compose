package com.hyeeyoung.wishboard.domain.model.maintenance

import java.time.Instant

/**
 * 서버 점검 정보. 점검 중에는 모든 API 응답 헤더에 점검 관련 값이 내려오고, 점검이 끝나면 헤더가 제거된다.
 * @param startAt 점검 시작 시간 (헤더가 없거나 파싱에 실패하면 null)
 * @param endAt 점검 종료 시간 (헤더가 없거나 파싱에 실패하면 null)
 */
data class MaintenanceInfo(
    val startAt: Instant? = null,
    val endAt: Instant? = null,
)
