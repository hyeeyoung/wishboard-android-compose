package com.hyeeyoung.wishboard.presentation.folder

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import com.hyeeyoung.wishboard.designsystem.style.WishboardTheme
import com.hyeeyoung.wishboard.domain.model.folder.FolderTotalPrice
import com.hyeeyoung.wishboard.domain.model.wish.WishItem
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState
import com.hyeeyoung.wishboard.presentation.util.getFakePagingData
import com.hyeeyoung.wishboard.presentation.wish.model.WishListViewType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FolderDetailScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var isSelectionMode by mutableStateOf(false)
    private var totalPriceGuideClickCount = 0

    private fun setContent(
        itemCount: Int = 12,
        isPlusSubscriber: Boolean? = false,
        totalPrices: List<FolderTotalPrice>? = null,
    ) {
        composeRule.setContent {
            WishboardTheme {
                FolderDetailScreen(
                    wishItems = getFakePagingData(
                        List(itemCount) { index -> WishItem(index.toLong(), "아이템 $index", "", 10_000) },
                    ),
                    folderName = FOLDER_NAME,
                    collectionName = COLLECTION_NAME,
                    lazyGridState = rememberLazyGridState(),
                    lazyListState = rememberLazyListState(),
                    summary = FolderDetailSummaryUiModel(itemCount, isPlusSubscriber, totalPrices),
                    isSelectionMode = isSelectionMode,
                    isAllSelected = false,
                    selectedItemIds = emptySet(),
                    excludedItemIds = emptySet(),
                    selectedItemCount = 0,
                    deleteSelectedItemsState = WishBoardState.Idle,
                    viewType = WishListViewType.GRID_2_COLUMN,
                    isExcludeOwnedItems = false,
                    onClickItem = {},
                    onClickTotalPriceGuide = { totalPriceGuideClickCount++ },
                    onClickBack = {},
                    onClickToggleSelectionMode = { isSelectionMode = !isSelectionMode },
                    onClickToggleItemSelection = {},
                    onDragSelectItem = { _, _ -> },
                    onClickSelectAll = {},
                    onClickDeleteSelected = {},
                    onClickRemoveFromFolderSelected = {},
                    updateViewType = {},
                    updateExcludeOwnedItems = {},
                )
            }
        }
    }

    @Test
    fun 최상단에서는_타이틀_영역에만_폴더명과_컬렉션명이_노출된다() {
        setContent()

        composeRule.onNodeWithText(COLLECTION_NAME).assertIsDisplayed()
        // 탑바에는 타이틀이 없고, 펼쳐진 타이틀 영역에만 폴더명이 있다.
        composeRule.onAllNodesWithText(FOLDER_NAME).assertCountEquals(1)
    }

    @Test
    fun 스크롤을_내리면_타이틀_영역이_접히고_탑바에_폴더명이_노출된다() {
        setContent()

        composeRule.onRoot().performTouchInput { swipeUp() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(COLLECTION_NAME).assertIsNotDisplayed()
        // 접힌 타이틀 영역의 폴더명 + 탑바 타이틀
        composeRule.onAllNodesWithText(FOLDER_NAME).assertCountEquals(2)
    }

    @Test
    fun 스크롤을_최상단으로_올리면_탑바_타이틀이_사라지고_타이틀_영역이_다시_펼쳐진다() {
        setContent()

        composeRule.onRoot().performTouchInput { swipeUp() }
        // 탑바가 아닌 리스트 영역 안에서 끌어내려야 스크롤된다.
        repeat(3) {
            composeRule.onRoot().performTouchInput { swipeDown(startY = height * 0.4f, endY = height * 0.9f) }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(COLLECTION_NAME).assertIsDisplayed()
        composeRule.onAllNodesWithText(FOLDER_NAME).assertCountEquals(1)
    }

    @Test
    fun 미구독_유저가_물음표_버튼을_누르면_결제_유도_화면으로_이동한다() {
        setContent(isPlusSubscriber = false)

        composeRule.onNodeWithContentDescription(TOTAL_PRICE_GUIDE).performClick()

        assertEquals(1, totalPriceGuideClickCount)
    }

    @Test
    fun 구독_유저에게는_총_가격을_노출하고_물음표_버튼은_노출하지_않는다() {
        setContent(isPlusSubscriber = true, totalPrices = listOf(FolderTotalPrice("KRW", "1783000")))

        composeRule.onNodeWithText("1,783,000원").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(TOTAL_PRICE_GUIDE).assertDoesNotExist()
    }

    @Test
    fun 아이템이_없으면_empty_뷰를_보여주고_가격_영역을_노출하지_않는다() {
        setContent(itemCount = 0, isPlusSubscriber = false)

        composeRule.onNodeWithText("전체 0개").assertIsDisplayed()
        composeRule.onNodeWithText("앗, 아이템이 없어요!", substring = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(TOTAL_PRICE_GUIDE).assertDoesNotExist()
    }

    @Test
    fun 선택_모드에서는_타이틀_영역과_가격_영역을_노출하지_않는다() {
        isSelectionMode = true
        setContent(isPlusSubscriber = false)

        composeRule.onNodeWithText("전체 12개").assertIsDisplayed()
        composeRule.onNodeWithText(COLLECTION_NAME).assertDoesNotExist()
        composeRule.onNodeWithText(FOLDER_NAME).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(TOTAL_PRICE_GUIDE).assertDoesNotExist()
    }

    private companion object {
        const val FOLDER_NAME = "운동화"
        const val COLLECTION_NAME = "신발"
        const val TOTAL_PRICE_GUIDE = "총 가격 안내"
    }
}
