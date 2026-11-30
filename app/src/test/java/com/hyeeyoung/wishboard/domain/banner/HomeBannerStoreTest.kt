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

    private fun select(
        banners: List<Banner>,
        dismissed: Set<Long> = emptySet(),
        rotation: Int = 0,
        previous: HomeBannerSelection = HomeBannerSelection(),
    ) = selectHomeBanner(banners, dismissed, rotation, previous)

    @Test
    fun `배너가 없으면 null이다`() {
        assertNull(select(emptyList()).banner)
    }

    @Test
    fun `처음에는 목록의 첫 배너를 보여준다`() {
        assertEquals(1L, select(listOf(banner(1), banner(2))).banner?.id)
    }

    @Test
    fun `회전하면 다음 배너로 넘어가고 마지막 다음은 처음으로 돌아간다`() {
        val banners = listOf(banner(1), banner(2))
        val first = select(banners)
        val second = select(banners, rotation = 1, previous = first)
        val third = select(banners, rotation = 2, previous = second)
        assertEquals(2L, second.banner?.id)
        assertEquals(1L, third.banner?.id)
    }

    @Test
    fun `닫은 배너는 제외한다`() {
        val banners = listOf(banner(1), banner(2))
        assertEquals(2L, select(banners, dismissed = setOf(1L)).banner?.id)
        assertNull(select(banners, dismissed = setOf(1L, 2L)).banner)
    }

    @Test
    fun `새 목록에도 보이던 배너가 있으면 그대로 유지한다`() {
        // 2번을 보는 중에 앞의 1번이 빠져도 2번이 그대로 보여야 한다.
        val shown = select(
            listOf(banner(1), banner(2), banner(3)),
            rotation = 1,
            previous = select(listOf(banner(1), banner(2), banner(3))),
        )
        assertEquals(2L, shown.banner?.id)

        val updated = select(listOf(banner(2), banner(3)), rotation = 1, previous = shown)
        assertEquals(2L, updated.banner?.id)
    }

    @Test
    fun `보이던 배너가 목록에서 빠지면 바로 다음 배너로 바꾼다`() {
        val all = listOf(banner(1), banner(2), banner(3))
        val shown = select(all)
        assertEquals(1L, shown.banner?.id)

        assertEquals(2L, select(listOf(banner(2), banner(3)), previous = shown).banner?.id)
    }

    @Test
    fun `마지막 배너가 빠지면 목록의 처음 배너로 돌아간다`() {
        val all = listOf(banner(1), banner(2), banner(3))
        val shown = select(all, rotation = 2, previous = select(all, rotation = 1, previous = select(all)))
        assertEquals(3L, shown.banner?.id)

        assertEquals(1L, select(listOf(banner(1), banner(2)), rotation = 2, previous = shown).banner?.id)
    }

    @Test
    fun `보이던 배너와 그 다음 배너가 함께 빠지면 그 뒤에 남은 배너로 바꾼다`() {
        val all = listOf(banner(1), banner(2), banner(3))
        val shown = select(all)

        assertEquals(3L, select(listOf(banner(3)), previous = shown).banner?.id)
    }

    @Test
    fun `보이던 배너만 남았다가 빠지면 숨긴다`() {
        val shown = select(listOf(banner(1)))
        assertNull(select(emptyList(), previous = shown).banner)
    }

    @Test
    fun `남은 배너를 모두 닫으면 숨긴다`() {
        val shown = select(listOf(banner(1), banner(2)))
        assertNull(select(listOf(banner(1), banner(2)), dismissed = setOf(1L, 2L), previous = shown).banner)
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

    @Test
    fun `서버가 새 목록을 보내 보이던 배너가 빠지면 다음 배너로 바꾸고, 빈 목록이면 숨긴다`() = runBlocking {
        val store = HomeBannerStore()
        val banners = MutableStateFlow(listOf(banner(1), banner(2)))
        val current = store.currentBanner(banners)

        assertEquals(1L, current.first()?.id)

        banners.value = listOf(banner(2))
        assertEquals(2L, current.first()?.id)

        banners.value = emptyList()
        assertNull(current.first())
    }

    @Test
    fun `새 목록에도 보이던 배너가 있으면 목록이 바뀌어도 그대로 유지한다`() = runBlocking {
        val store = HomeBannerStore()
        val banners = MutableStateFlow(listOf(banner(1), banner(2), banner(3)))
        val current = store.currentBanner(banners)

        assertEquals(1L, current.first()?.id)
        store.showNext()
        assertEquals(2L, current.first()?.id)

        banners.value = listOf(banner(2), banner(3))
        assertEquals(2L, current.first()?.id)
    }
}
