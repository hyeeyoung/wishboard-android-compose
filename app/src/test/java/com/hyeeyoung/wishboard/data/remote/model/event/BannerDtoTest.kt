package com.hyeeyoung.wishboard.data.remote.model.event

import com.hyeeyoung.wishboard.domain.model.banner.BannerPlacement
import com.hyeeyoung.wishboard.domain.model.banner.BannerType
import com.hyeeyoung.wishboard.domain.util.JsonUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BannerDtoTest {
    private fun parse(json: String) =
        JsonUtil.json.decodeFromString<List<BannerDto>>(json).mapNotNull { it.toDomain() }

    @Test
    fun `가이드의 banners 이벤트를 파싱한다`() {
        val banners = parse(
            """[{"id":1,"placement":"HOME_TOP","text":"기존 위시리스트를 위시보드로 옮겨보세요 📦",
            "textColor":"#FFFFFF","backgroundColor":"#2C2C2C","type":"DEEPLINK","value":"some-screen","dismissible":true},
            {"id":2,"placement":"HOME_TOP","text":"공지","textColor":"#1A1A1A","backgroundColor":"#FFFFFF",
            "type":"NONE","value":null,"dismissible":false}]""",
        )

        assertEquals(2, banners.size)
        assertEquals(1L, banners[0].id)
        assertEquals(BannerType.DEEPLINK, banners[0].type)
        assertEquals("some-screen", banners[0].value)
        assertEquals("#2C2C2C", banners[0].backgroundColor)
        assertEquals(true, banners[0].dismissible)
        assertEquals(BannerType.NONE, banners[1].type)
        assertNull(banners[1].value)
        assertEquals(false, banners[1].dismissible)
    }

    @Test
    fun `빈 배열이면 빈 목록이다`() {
        assertEquals(emptyList<Any>(), parse("[]"))
    }

    @Test
    fun `모르는 placement의 배너는 제외하고 모르는 type은 NONE으로 취급한다`() {
        val banners = parse(
            """[{"id":1,"placement":"SOMEWHERE_NEW","text":"a","type":"NONE"},
            {"id":2,"placement":"HOME_TOP","text":"b","type":"POPUP","unknownField":1}]""",
        )

        assertEquals(1, banners.size)
        assertEquals(2L, banners[0].id)
        assertEquals(BannerPlacement.HOME_TOP, banners[0].placement)
        assertEquals(BannerType.NONE, banners[0].type)
    }

    @Test
    fun `INTERNAL_WEB과 EXTERNAL_WEB 타입을 파싱하고, 기존 WEB은 NONE으로 취급한다`() {
        val banners = parse(
            """[{"id":1,"placement":"HOME_TOP","text":"a","type":"INTERNAL_WEB","value":"https://a.kr"},
            {"id":2,"placement":"HOME_TOP","text":"b","type":"EXTERNAL_WEB","value":"https://b.kr"},
            {"id":3,"placement":"HOME_TOP","text":"c","type":"WEB","value":"https://c.kr"}]""",
        )

        assertEquals(BannerType.INTERNAL_WEB, banners[0].type)
        assertEquals(BannerType.EXTERNAL_WEB, banners[1].type)
        assertEquals(BannerType.NONE, banners[2].type)
    }

    @Test
    fun `색상은 변환하지 않고 서버가 준 문자열 그대로 둔다`() {
        val banners = parse(
            """[{"id":1,"placement":"HOME_TOP","text":"a","textColor":"#802C2C2C","backgroundColor":"not-a-color"},
            {"id":2,"placement":"HOME_TOP","text":"b"}]""",
        )

        assertEquals("#802C2C2C", banners[0].textColor)
        assertEquals("not-a-color", banners[0].backgroundColor)
        assertNull(banners[1].textColor)
        assertNull(banners[1].backgroundColor)
    }
}
