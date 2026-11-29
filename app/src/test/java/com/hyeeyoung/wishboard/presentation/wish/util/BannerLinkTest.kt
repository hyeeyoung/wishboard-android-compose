package com.hyeeyoung.wishboard.presentation.wish.util

import com.hyeeyoung.wishboard.domain.model.banner.Banner
import com.hyeeyoung.wishboard.domain.model.banner.BannerPlacement
import com.hyeeyoung.wishboard.domain.model.banner.BannerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BannerLinkTest {
    private fun banner(type: BannerType, value: String?) = Banner(
        id = 1,
        placement = BannerPlacement.HOME_TOP,
        text = "",
        textColor = 0,
        backgroundColor = 0,
        type = type,
        value = value,
        dismissible = true,
    )

    @Test
    fun `WEB은 http(s) URL을 앱 내 웹뷰로 연다`() {
        assertEquals(
            BannerAction.OpenWeb("https://wishboard.kr"),
            banner(BannerType.WEB, "https://wishboard.kr").toAction(),
        )
        assertEquals(
            BannerAction.OpenWeb("http://wishboard.kr/notice?id=1"),
            banner(BannerType.WEB, "http://wishboard.kr/notice?id=1").toAction(),
        )
    }

    @Test
    fun `WEB이어도 http(s) URL이 아니면 아무 동작도 하지 않는다`() {
        assertNull(banner(BannerType.WEB, "javascript:alert(1)").toAction())
        assertNull(banner(BannerType.WEB, "intent://example").toAction())
        assertNull(banner(BannerType.WEB, null).toAction())
    }

    @Test
    fun `NONE은 아무 동작도 하지 않는다`() {
        assertNull(banner(BannerType.NONE, null).toAction())
    }

    @Test
    fun `딥링크는 아직 처리하지 않으므로 아무 동작도 하지 않는다`() {
        assertNull(banner(BannerType.DEEPLINK, "anything").toAction())
    }
}
