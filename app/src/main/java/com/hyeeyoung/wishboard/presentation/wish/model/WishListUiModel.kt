package com.hyeeyoung.wishboard.presentation.wish.model

import com.hyeeyoung.wishboard.domain.model.banner.Banner
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState

data class WishListUiModel(
    val shouldShowOnboardingModal: Boolean = false,
    val viewType: WishListViewType = WishListViewType.GRID_2_COLUMN,
    val totalItemCount: Int? = null,
    val filterType: WishListFilterType = WishListFilterType.ALL,
    val banner: Banner? = null,
    val isSelectionMode: Boolean = false,
    val isAllSelected: Boolean = false,
    val selectedItemIds: Set<Long> = emptySet(),
    val excludedItemIds: Set<Long> = emptySet(),
    val deleteSelectedItemsState: WishBoardState<Unit> = WishBoardState.Idle,
    val unreadNotiCount: Int = 0,
)
