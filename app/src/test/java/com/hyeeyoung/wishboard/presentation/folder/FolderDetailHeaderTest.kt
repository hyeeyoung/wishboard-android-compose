package com.hyeeyoung.wishboard.presentation.folder

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderDetailHeaderTest {
    private fun priceState(
        isSelectionMode: Boolean = false,
        itemCount: Int = 7,
        isPlusSubscriber: Boolean? = false,
        totalPrice: Long? = null,
    ) = FolderTotalPriceState.of(isSelectionMode, itemCount, isPlusSubscriber, totalPrice)

    @Test
    fun `미구독 유저는 아이템이 있으면 블러 처리된 가격을 본다`() {
        assertEquals(FolderTotalPriceState.Locked, priceState(isPlusSubscriber = false))
    }

    @Test
    fun `구독 유저는 아이템이 있으면 총 가격을 본다`() {
        assertEquals(
            FolderTotalPriceState.Visible(1_783_000),
            priceState(isPlusSubscriber = true, totalPrice = 1_783_000),
        )
    }

    @Test
    fun `아이템이 없으면 구독 여부와 상관없이 가격을 노출하지 않는다`() {
        assertEquals(FolderTotalPriceState.Hidden, priceState(itemCount = 0, isPlusSubscriber = false))
        assertEquals(FolderTotalPriceState.Hidden, priceState(itemCount = 0, isPlusSubscriber = true, totalPrice = 0))
    }

    @Test
    fun `선택 모드에서는 아이템 개수와 상관없이 가격을 노출하지 않는다`() {
        assertEquals(FolderTotalPriceState.Hidden, priceState(isSelectionMode = true, isPlusSubscriber = false))
        assertEquals(
            FolderTotalPriceState.Hidden,
            priceState(isSelectionMode = true, isPlusSubscriber = true, totalPrice = 1_000),
        )
    }

    @Test
    fun `구독 여부를 아직 모르면 가격을 노출하지 않는다`() {
        assertEquals(FolderTotalPriceState.Hidden, priceState(isPlusSubscriber = null))
    }

    @Test
    fun `아래로 스크롤하면 타이틀 영역이 먼저 접히고 남은 만큼만 리스트가 스크롤된다`() {
        val state = CollapsingTitleState().apply { heightPx = 100f }
        val connection = state.nestedScrollConnection

        val consumed = connection.onPreScroll(Offset(0f, -60f), NestedScrollSource.UserInput)
        assertEquals(-60f, consumed.y)
        assertFalse(state.isCollapsed)

        val consumedRest = connection.onPreScroll(Offset(0f, -60f), NestedScrollSource.UserInput)
        assertEquals(-40f, consumedRest.y)
        assertTrue(state.isCollapsed)
    }

    @Test
    fun `위로 스크롤할 때는 리스트가 최상단에 닿은 뒤에만 타이틀 영역이 펼쳐진다`() {
        val state = CollapsingTitleState().apply {
            heightPx = 100f
            collapse()
        }
        val connection = state.nestedScrollConnection

        // 리스트가 스크롤을 소비하기 전에는 타이틀 영역이 가로채지 않는다.
        assertEquals(Offset.Zero, connection.onPreScroll(Offset(0f, 50f), NestedScrollSource.UserInput))
        assertTrue(state.isCollapsed)

        // 리스트가 최상단에 닿아 남은 스크롤만 타이틀 영역을 펼친다.
        val consumed = connection.onPostScroll(Offset.Zero, Offset(0f, 150f), NestedScrollSource.UserInput)
        assertEquals(100f, consumed.y)
        assertEquals(0f, state.offsetPx)
        assertFalse(state.isCollapsed)
    }
}
