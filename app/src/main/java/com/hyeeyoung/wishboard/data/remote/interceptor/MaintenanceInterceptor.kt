package com.hyeeyoung.wishboard.data.remote.interceptor

import com.hyeeyoung.wishboard.config.GlobalState
import com.hyeeyoung.wishboard.domain.model.maintenance.MaintenanceInfo
import okhttp3.Interceptor
import okhttp3.Response
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 모든 API 응답 헤더의 점검 정보를 읽어 [GlobalState.maintenanceInfo]에 반영한다.
 * - 점검 중: `X-Maintenance-Mode: true` (+ `X-Maintenance-Start-At`, `X-Maintenance-End-At`)
 * - 점검 종료: 헤더가 제거되므로 응답에서 헤더가 사라지면 점검 상태도 해제한다.
 * 네트워크 오류 등으로 응답을 받지 못한 경우에는 상태를 바꾸지 않는다.
 */
@Singleton
class MaintenanceInterceptor @Inject constructor() : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        GlobalState.maintenanceInfo.value = response.toMaintenanceInfo()
        return response
    }

    companion object {
        const val HEADER_MAINTENANCE_MODE = "X-Maintenance-Mode"
        const val HEADER_MAINTENANCE_START_AT = "X-Maintenance-Start-At"
        const val HEADER_MAINTENANCE_END_AT = "X-Maintenance-End-At"
    }
}

/** 점검 중이 아니면 null */
internal fun Response.toMaintenanceInfo(): MaintenanceInfo? {
    val isMaintenance = header(MaintenanceInterceptor.HEADER_MAINTENANCE_MODE)?.trim().equals(
        "true",
        ignoreCase = true,
    )
    if (!isMaintenance) return null

    return MaintenanceInfo(
        startAt = header(MaintenanceInterceptor.HEADER_MAINTENANCE_START_AT)?.toMaintenanceInstant(),
        endAt = header(MaintenanceInterceptor.HEADER_MAINTENANCE_END_AT)?.toMaintenanceInstant(),
    )
}

private val SERVER_ZONE: ZoneId = ZoneId.of("Asia/Seoul")

/**
 * 점검 시간 헤더 값을 [Instant]로 변환한다. 지원 포맷:
 * - 오프셋/Z 포함 ISO-8601 (`2025-12-07T06:00:00+09:00`, `2025-12-06T21:00:00Z`)
 * - 오프셋 없는 ISO-8601 (`2025-12-07T06:00:00`): 서버 기준 시간대(Asia/Seoul)로 해석
 * - epoch 초(10자리 이하) / epoch 밀리초
 * 파싱할 수 없으면 null
 */
internal fun String.toMaintenanceInstant(): Instant? {
    val value = trim()
    if (value.isEmpty()) return null

    value.toLongOrNull()?.let { epoch ->
        return if (value.length <= EPOCH_SECONDS_MAX_LENGTH) {
            Instant.ofEpochSecond(epoch)
        } else {
            Instant.ofEpochMilli(epoch)
        }
    }

    return runCatching { OffsetDateTime.parse(value).toInstant() }.getOrNull()
        ?: runCatching { LocalDateTime.parse(value).atZone(SERVER_ZONE).toInstant() }.getOrNull()
}

private const val EPOCH_SECONDS_MAX_LENGTH = 10
