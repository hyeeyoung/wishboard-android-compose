package com.hyeeyoung.wishboard.data.remote.interceptor

import com.hyeeyoung.wishboard.config.GlobalState
import com.hyeeyoung.wishboard.domain.model.maintenance.MaintenanceInfo
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class MaintenanceInterceptorTest {
    private fun response(vararg headers: Pair<String, String>): Response =
        Response.Builder()
            .request(Request.Builder().url("https://api.wishboard.test/").build())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .apply { headers.forEach { (name, value) -> addHeader(name, value) } }
            .build()

    /** 서버 없이 실제 OkHttpClient 체인을 태운다. [headers]를 가진 503 응답을 가짜 최하단 인터셉터가 돌려준다. */
    private fun execute(vararg headers: Pair<String, String>) {
        val client = OkHttpClient.Builder()
            .addInterceptor(MaintenanceInterceptor())
            .addInterceptor(
                Interceptor { chain ->
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_2)
                        .code(503)
                        .message("")
                        .body("{}".toResponseBody("application/json".toMediaType()))
                        .apply { headers.forEach { (name, value) -> addHeader(name, value) } }
                        .build()
                },
            )
            .build()
        client.newCall(Request.Builder().url("https://api.wishboard.test/v2/item").build()).execute().close()
    }

    @Test
    fun `실제 서버 응답 헤더로 인터셉터를 태우면 GlobalState에 점검 정보가 반영되고 헤더가 사라지면 해제된다`() {
        GlobalState.maintenanceInfo.value = null

        execute(
            "x-maintenance-code" to "REGULAR",
            "x-maintenance-end-at" to "2026-12-06T14:19:56+09:00",
            "x-maintenance-mode" to "true",
            "x-maintenance-start-at" to "2026-12-06T12:20:12+09:00",
        )
        assertEquals(
            MaintenanceInfo(
                startAt = Instant.parse("2026-12-06T03:20:12Z"),
                endAt = Instant.parse("2026-12-06T05:19:56Z"),
            ),
            GlobalState.maintenanceInfo.value,
        )

        execute()
        assertNull(GlobalState.maintenanceInfo.value)
    }

    @Test
    fun `점검 헤더가 없으면 점검 중이 아니다`() {
        assertNull(response().toMaintenanceInfo())
    }

    @Test
    fun `점검 모드가 true가 아니면 점검 중이 아니다`() {
        assertNull(response("X-Maintenance-Mode" to "false").toMaintenanceInfo())
        assertNull(response("X-Maintenance-Mode" to "").toMaintenanceInfo())
        // 시간 헤더만 남아 있어도 점검 모드가 꺼져 있으면 무시한다
        assertNull(response("X-Maintenance-End-At" to "2025-12-07T06:00:00+09:00").toMaintenanceInfo())
    }

    @Test
    fun `점검 모드가 true이면 시작·종료 시간을 함께 읽는다`() {
        val info = response(
            "X-Maintenance-Mode" to "true",
            "X-Maintenance-Start-At" to "2025-12-07T02:00:00+09:00",
            "X-Maintenance-End-At" to "2025-12-07T06:30:00+09:00",
        ).toMaintenanceInfo()

        assertEquals(
            MaintenanceInfo(
                startAt = Instant.parse("2025-12-06T17:00:00Z"),
                endAt = Instant.parse("2025-12-06T21:30:00Z"),
            ),
            info,
        )
    }

    @Test
    fun `헤더 이름과 true 값은 대소문자를 구분하지 않는다`() {
        val info = response(
            "x-maintenance-mode" to "TRUE",
            "x-maintenance-end-at" to "1765054800",
        ).toMaintenanceInfo()

        assertEquals(Instant.ofEpochSecond(1765054800), info?.endAt)
    }

    @Test
    fun `시간 헤더가 없거나 잘못되어도 점검 상태는 유지하고 시간만 null이다`() {
        assertEquals(MaintenanceInfo(), response("X-Maintenance-Mode" to "true").toMaintenanceInfo())
        assertEquals(
            MaintenanceInfo(),
            response(
                "X-Maintenance-Mode" to "true",
                "X-Maintenance-End-At" to "soon",
            ).toMaintenanceInfo(),
        )
    }

    @Test
    fun `점검 시간은 오프셋 ISO, 오프셋 없는 ISO, epoch 초와 밀리초를 모두 파싱한다`() {
        val expected = Instant.parse("2025-12-06T21:00:00Z") // 2025-12-07 06:00 KST

        assertEquals(expected, "2025-12-07T06:00:00+09:00".toMaintenanceInstant())
        assertEquals(expected, "2025-12-06T21:00:00Z".toMaintenanceInstant())
        // 오프셋이 없으면 서버 기준 시간대(Asia/Seoul)로 해석한다
        assertEquals(expected, "2025-12-07T06:00:00".toMaintenanceInstant())
        assertEquals(expected, expected.epochSecond.toString().toMaintenanceInstant())
        assertEquals(expected, expected.toEpochMilli().toString().toMaintenanceInstant())
        assertEquals(expected, "  2025-12-07T06:00:00+09:00  ".toMaintenanceInstant())
        assertNull("".toMaintenanceInstant())
        assertNull("not-a-date".toMaintenanceInstant())
    }
}
