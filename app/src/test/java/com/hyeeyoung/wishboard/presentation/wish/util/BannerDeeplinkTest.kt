package com.hyeeyoung.wishboard.presentation.wish.util

import com.hyeeyoung.wishboard.config.navigation.screen.Calendar
import com.hyeeyoung.wishboard.config.navigation.screen.MainScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BannerDeeplinkTest {
    @Test
    fun `탭 키는 바텀바 탭으로 연결된다`() {
        assertEquals(DeeplinkDestination.Tab(MainScreen.Folder.route), BannerDeeplink.resolve("folder"))
        assertEquals(DeeplinkDestination.Tab(MainScreen.My.route), BannerDeeplink.resolve("my"))
        assertEquals(DeeplinkDestination.Tab(MainScreen.Wishlist.route), BannerDeeplink.resolve("wishlist"))
    }

    @Test
    fun `일반 화면 키는 해당 라우트로 연결된다`() {
        assertEquals(DeeplinkDestination.Screen(MainScreen.Noti.route), BannerDeeplink.resolve("noti"))
        assertEquals(DeeplinkDestination.Screen(Calendar.route), BannerDeeplink.resolve("calendar"))
        assertEquals(DeeplinkDestination.Screen(MainScreen.Upload.route), BannerDeeplink.resolve("upload"))
        assertEquals(
            DeeplinkDestination.Screen(MainScreen.BulkRegisterWebView.route),
            BannerDeeplink.resolve("bulk-register"),
        )
    }

    @Test
    fun `인자가 있는 화면은 인자를 붙여 연결한다`() {
        assertEquals(
            DeeplinkDestination.Screen("${MainScreen.WishItemDetail.route}/123"),
            BannerDeeplink.resolve("wish-item/123"),
        )
    }

    @Test
    fun `앞뒤 공백과 슬래시는 무시한다`() {
        assertEquals(DeeplinkDestination.Screen(MainScreen.Noti.route), BannerDeeplink.resolve("/noti"))
        assertEquals(DeeplinkDestination.Screen(MainScreen.Noti.route), BannerDeeplink.resolve(" noti/ "))
    }

    @Test
    fun `등록되지 않은 키는 null이다`() {
        assertNull(BannerDeeplink.resolve("unknown"))
        assertNull(BannerDeeplink.resolve(""))
        assertNull(BannerDeeplink.resolve(null))
    }

    @Test
    fun `인자가 잘못되면 null이다`() {
        assertNull(BannerDeeplink.resolve("wish-item"))
        assertNull(BannerDeeplink.resolve("wish-item/abc"))
        assertNull(BannerDeeplink.resolve("wish-item/1/2"))
        // 인자를 받지 않는 화면에 인자가 붙은 경우
        assertNull(BannerDeeplink.resolve("noti/1"))
    }

    @Test
    fun `라우트 이름을 그대로 넣어도 열리지 않는다`() {
        // 서버가 약속한 키만 허용한다. 필수 인자가 있는 내부 라우트로 이동해 크래시 나는 것을 막는다.
        assertNull(BannerDeeplink.resolve(MainScreen.MyProfile.route))
        assertNull(BannerDeeplink.resolve(MainScreen.WishItemDetail.route))
    }
}
