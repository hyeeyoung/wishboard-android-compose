package com.hyeeyoung.wishboard.presentation.wish.util

import com.hyeeyoung.wishboard.config.navigation.screen.MainScreen
import com.hyeeyoung.wishboard.domain.model.banner.BannerType
import com.hyeeyoung.wishboard.presentation.wish.model.BannerUiModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BannerLinkTest {
    private fun banner(type: BannerType, value: String?) = BannerUiModel(
        id = 1,
        text = "",
        textColor = null,
        backgroundColor = null,
        type = type,
        value = value,
        dismissible = true,
    )

    @Test
    fun `INTERNAL_WEB은 http(s) URL을 앱 내 웹뷰로 연다`() {
        assertEquals(
            BannerAction.OpenInternalWeb("https://wishboard.kr"),
            banner(BannerType.INTERNAL_WEB, "https://wishboard.kr").toAction(),
        )
        assertEquals(
            BannerAction.OpenInternalWeb("http://wishboard.kr/notice?id=1"),
            banner(BannerType.INTERNAL_WEB, "http://wishboard.kr/notice?id=1").toAction(),
        )
    }

    @Test
    fun `EXTERNAL_WEB은 http(s) URL을 외부 브라우저로 연다`() {
        assertEquals(
            BannerAction.OpenExternalWeb("https://wishboard.kr"),
            banner(BannerType.EXTERNAL_WEB, "https://wishboard.kr").toAction(),
        )
    }

    @Test
    fun `웹 타입이어도 http(s) URL이 아니면 아무 동작도 하지 않는다`() {
        listOf(BannerType.INTERNAL_WEB, BannerType.EXTERNAL_WEB).forEach { type ->
            assertNull(banner(type, "javascript:alert(1)").toAction())
            assertNull(banner(type, "intent://example").toAction())
            assertNull(banner(type, null).toAction())
        }
    }

    @Test
    fun `NONE은 아무 동작도 하지 않는다`() {
        assertNull(banner(BannerType.NONE, null).toAction())
    }

    @Test
    fun `DEEPLINK는 등록된 키만 앱 내 화면으로 이동한다`() {
        assertEquals(
            BannerAction.Navigate(DeeplinkDestination.Screen(MainScreen.Noti.route)),
            banner(BannerType.DEEPLINK, "noti").toAction(),
        )
    }

    @Test
    fun `처리할 수 없는 DEEPLINK 값은 아무 동작도 하지 않는다`() {
        assertNull(banner(BannerType.DEEPLINK, "unknown-screen").toAction())
        assertNull(banner(BannerType.DEEPLINK, null).toAction())
    }
}
