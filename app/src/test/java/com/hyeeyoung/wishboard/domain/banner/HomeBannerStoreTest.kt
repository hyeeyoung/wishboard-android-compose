package com.hyeeyoung.wishboard.domain.banner

import com.hyeeyoung.wishboard.domain.model.banner.Banner
import com.hyeeyoung.wishboard.domain.model.banner.BannerPlacement
import com.hyeeyoung.wishboard.domain.model.banner.BannerType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeBannerStoreTest {
    private fun banner(id: Long) = Banner(
        id = id,
        placement = BannerPlacement.HOME_TOP,
        text = "banner $id",
        textColor = "#FFFFFF",
        backgroundColor = "#2C2C2C",
        type = BannerType.NONE,
        value = null,
        dismissible = true,
    )

    @Test
    fun `배너가 없으면 null이다`() {
        assertNull(selectHomeBanner(emptyList(), emptySet(), 0))
    }

    @Test
    fun `처음에는 목록의 첫 배너를 보여준다`() {
        assertEquals(1L, selectHomeBanner(listOf(banner(1), banner(2)), emptySet(), 0)?.id)
    }

    @Test
    fun `인덱스가 늘면 다음 배너로 넘어가고 마지막 다음은 처음으로 돌아간다`() {
        val banners = listOf(banner(1), banner(2))
        assertEquals(2L, selectHomeBanner(banners, emptySet(), 1)?.id)
        assertEquals(1L, selectHomeBanner(banners, emptySet(), 2)?.id)
    }

    @Test
    fun `닫은 배너는 제외한다`() {
        val banners = listOf(banner(1), banner(2))
        assertEquals(2L, selectHomeBanner(banners, setOf(1L), 0)?.id)
        assertNull(selectHomeBanner(banners, setOf(1L, 2L), 0))
    }

    @Test
    fun `위시리스트 첫 진입은 첫 배너, 재진입부터 다음 배너로 교체된다`() = runBlocking {
        val store = HomeBannerStore()
        val banners = MutableStateFlow(listOf(banner(1), banner(2)))
        val current = store.currentBanner(banners)

        store.onWishListEntered()
        assertEquals(1L, current.first()?.id)

        store.onWishListEntered()
        assertEquals(2L, current.first()?.id)

        store.onWishListEntered()
        assertEquals(1L, current.first()?.id)
    }

    @Test
    fun `showNext를 호출하면 다음 배너로 넘어가고 마지막 다음은 처음으로 돌아간다`() = runBlocking {
        val store = HomeBannerStore()
        val current = store.currentBanner(MutableStateFlow(listOf(banner(1), banner(2))))

        assertEquals(1L, current.first()?.id)
        store.showNext()
        assertEquals(2L, current.first()?.id)
        store.showNext()
        assertEquals(1L, current.first()?.id)
    }

    @Test
    fun `배너를 닫으면 그 배너는 더 이상 노출되지 않는다`() = runBlocking {
        val store = HomeBannerStore()
        val current = store.currentBanner(MutableStateFlow(listOf(banner(1))))

        assertEquals(1L, current.first()?.id)
        store.dismiss(1L)
        assertNull(current.first())
    }

    @Test
    fun `닫은 뒤 서버가 목록을 다시 보내도 닫은 배너는 숨겨진다`() = runBlocking {
        val store = HomeBannerStore()
        val banners = MutableStateFlow(listOf(banner(1)))
        val current = store.currentBanner(banners)

        store.dismiss(1L)
        banners.value = listOf(banner(1), banner(3))

        assertEquals(3L, current.first()?.id)
    }

    @Test
    fun `화면이 다시 만들어져도 싱글턴이 닫은 상태를 유지한다`() = runBlocking {
        val store = HomeBannerStore()
        val banners = MutableStateFlow(listOf(banner(1)))

        store.dismiss(1L)

        // ViewModel이 새로 만들어져 같은 store로 다시 구독하는 상황
        assertNull(store.currentBanner(banners).first())
    }
}
