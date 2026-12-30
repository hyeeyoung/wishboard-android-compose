package com.hyeeyoung.wishboard.presentation.folder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.config.navigation.screen.MainScreen
import com.hyeeyoung.wishboard.designsystem.component.WishBoardEmptyView
import com.hyeeyoung.wishboard.designsystem.component.WishBoardGlobalSnackbarMessage
import com.hyeeyoung.wishboard.config.MoreOptionsState
import com.hyeeyoung.wishboard.designsystem.component.bottombar.SelectionModeBottomBar
import com.hyeeyoung.wishboard.designsystem.component.button.SelectionModeIconButton
import com.hyeeyoung.wishboard.designsystem.component.dialog.model.DialogData
import com.hyeeyoung.wishboard.designsystem.component.dialog.screen.WishBoardTwoButtonDialog
import com.hyeeyoung.wishboard.designsystem.component.divider.WishBoardDivider
import com.hyeeyoung.wishboard.designsystem.component.loading.ThreeDotsLoadingView
import com.hyeeyoung.wishboard.designsystem.component.topbar.WishBoardTopBar
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.domain.model.wish.WishItem
import com.hyeeyoung.wishboard.presentation.paywall.PaywallEntryPoint
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardTopBarModel
import com.hyeeyoung.wishboard.presentation.util.annotation.DefaultPreview
import com.hyeeyoung.wishboard.presentation.util.extension.dragToSelectItems
import com.hyeeyoung.wishboard.presentation.util.extension.safePopBackStack
import com.hyeeyoung.wishboard.presentation.util.getFakeLoadingPagingData
import com.hyeeyoung.wishboard.presentation.util.getFakePagingData
import com.hyeeyoung.wishboard.presentation.wish.component.WishItemForGridView
import com.hyeeyoung.wishboard.presentation.wish.component.WishItemForListView
import com.hyeeyoung.wishboard.presentation.wish.model.WishListViewType
import kotlinx.coroutines.flow.collectLatest
import timber.log.Timber

@Composable
fun FolderDetailScreen(
    navController: NavController,
    folderName: String,
    folderId: Long,
    collectionName: String? = null,
    viewModel: FolderDetailViewModel = hiltViewModel(),
) {
    val wishList = viewModel.wishList.collectAsLazyPagingItems()
    val totalItemCount by viewModel.totalItemCount.collectAsStateWithLifecycle()
    val isSelectionMode by viewModel.isSelectionMode.collectAsStateWithLifecycle()
    val isAllSelected by viewModel.isAllSelected.collectAsStateWithLifecycle()
    val selectedItemIds by viewModel.selectedItemIds.collectAsStateWithLifecycle()
    val excludedItemIds by viewModel.excludedItemIds.collectAsStateWithLifecycle()
    val deleteSelectedItemsState by viewModel.deleteSelectedItemsState.collectAsStateWithLifecycle()
    val viewType by viewModel.viewType.collectAsStateWithLifecycle()
    val isExcludeOwnedItems by viewModel.isExcludeOwnedItems.collectAsStateWithLifecycle()
    val isPlusSubscriber by viewModel.isPlusSubscriber.collectAsStateWithLifecycle()
    val totalPrice by viewModel.totalPrice.collectAsStateWithLifecycle()
    val lazyGridState = rememberLazyGridState()
    val lazyListState = rememberLazyListState()
    var dialogData by remember { mutableStateOf<DialogData?>(null) }

    WishBoardGlobalSnackbarMessage(snackbarChannel = viewModel.snackBarChannel)

    if (viewType != WishListViewType.LIST) {
        MainScreen.FolderDetail.ScrollToTopEffect(lazyGridState)
    } else {
        MainScreen.FolderDetail.ScrollToTopEffect(lazyListState)
    }

    // 결제 유도 화면에서 구독하고 돌아오면 가격 영역이 바로 바뀌도록, 화면이 다시 보일 때마다 구독 여부를 갱신한다.
    LifecycleResumeEffect(Unit) {
        viewModel.refreshMembership()
        onPauseOrDispose {}
    }

    LaunchedEffect(Unit) {
        viewModel.refreshFolderDetailTrigger.collectLatest {
            Timber.e("폴더 상세 리프레시")
            wishList.refresh()
        }
    }

    val selectedItemCount = if (isAllSelected) {
        (totalItemCount ?: wishList.itemCount) - excludedItemIds.size
    } else {
        selectedItemIds.size
    }

    FolderDetailScreen(
        wishItems = wishList,
        folderName = folderName,
        collectionName = collectionName,
        lazyGridState = lazyGridState,
        lazyListState = lazyListState,
        totalItemCount = totalItemCount,
        isPlusSubscriber = isPlusSubscriber,
        totalPrice = totalPrice,
        isSelectionMode = isSelectionMode,
        isAllSelected = isAllSelected,
        selectedItemIds = selectedItemIds,
        excludedItemIds = excludedItemIds,
        selectedItemCount = selectedItemCount,
        deleteSelectedItemsState = deleteSelectedItemsState,
        viewType = viewType,
        isExcludeOwnedItems = isExcludeOwnedItems,
        onClickItem = { id ->
            navController.navigate("${MainScreen.WishItemDetail.route}/$id")
        },
        onClickTotalPriceGuide = {
            navController.navigate(MainScreen.Paywall.routeOf(PaywallEntryPoint.FOLDER_TOTAL_PRICE.name))
        },
        onClickBack = navController::safePopBackStack,
        onClickToggleSelectionMode = viewModel::toggleSelectionMode,
        onClickToggleItemSelection = { id ->
            viewModel.toggleItemSelection(id, totalItemCount ?: wishList.itemCount)
        },
        onDragSelectItem = { id, isSelected ->
            viewModel.setItemSelected(id, isSelected, totalItemCount ?: wishList.itemCount)
        },
        onClickSelectAll = viewModel::toggleSelectAll,
        onClickDeleteSelected = { dialogData = DialogData.BulkWishItemDelete(selectedItemCount) },
        onClickRemoveFromFolderSelected = {
            dialogData = DialogData.BulkWishItemRemoveFromFolder(selectedItemCount)
        },
        updateViewType = viewModel::updateViewType,
        updateExcludeOwnedItems = viewModel::updateExcludeOwnedItems,
    )

    WishBoardTwoButtonDialog(
        dialogData = dialogData,
        onClickConfirm = {
            val allLoadedItemIds = (0 until wishList.itemCount).mapNotNull { idx -> wishList[idx]?.id }
            when (dialogData) {
                is DialogData.BulkWishItemRemoveFromFolder -> viewModel.removeSelectedItemsFromFolder(allLoadedItemIds)
                else -> viewModel.deleteSelectedItems(allLoadedItemIds)
            }
        },
        onDismissRequest = { dialogData = null },
    )
}

@Composable
fun FolderDetailScreen(
    wishItems: LazyPagingItems<WishItem>,
    folderName: String,
    collectionName: String?,
    lazyGridState: LazyGridState,
    lazyListState: LazyListState,
    totalItemCount: Int?,
    isPlusSubscriber: Boolean?,
    totalPrice: Long?,
    isSelectionMode: Boolean,
    isAllSelected: Boolean,
    selectedItemIds: Set<Long>,
    excludedItemIds: Set<Long>,
    selectedItemCount: Int,
    deleteSelectedItemsState: WishBoardState<Unit>,
    viewType: WishListViewType,
    isExcludeOwnedItems: Boolean,
    onClickItem: (id: Long) -> Unit,
    onClickTotalPriceGuide: () -> Unit,
    onClickBack: () -> Unit,
    onClickToggleSelectionMode: () -> Unit,
    onClickToggleItemSelection: (id: Long) -> Unit,
    onDragSelectItem: (id: Long, isSelected: Boolean) -> Unit,
    onClickSelectAll: () -> Unit,
    onClickDeleteSelected: () -> Unit,
    onClickRemoveFromFolderSelected: () -> Unit,
    updateViewType: () -> Unit,
    updateExcludeOwnedItems: (Boolean) -> Unit,
) {
    // 전체 선택 상태에서는 excludedItemIds에 없는 아이템만 선택된 것으로 취급한다.
    val isItemSelected: (Long) -> Boolean = { id ->
        if (isAllSelected) !excludedItemIds.contains(id) else selectedItemIds.contains(id)
    }

    // 최초 진입 시의 로딩만 전체 화면 로딩뷰로 보여주고, 이후 당겨서 새로고침할 때는 보여주지 않는다.
    var hasLoadedOnce by remember { mutableStateOf(false) }
    LaunchedEffect(wishItems.loadState.refresh) {
        if (wishItems.loadState.refresh !is LoadState.Loading) {
            hasLoadedOnce = true
        }
    }
    val isFirstLoading = !hasLoadedOnce && wishItems.loadState.refresh is LoadState.Loading

    val itemCount = totalItemCount ?: wishItems.itemCount
    val isEmpty = wishItems.itemCount == 0 &&
        wishItems.loadState.refresh is LoadState.NotLoading &&
        wishItems.loadState.append.endOfPaginationReached

    // 스크롤을 내리면 타이틀 영역이 접히면서 탑바에 폴더명이 노출되고, 최상단으로 올리면 다시 타이틀 영역이 펼쳐진다.
    val titleState = remember { CollapsingTitleState() }
    val isTitleCollapsed by remember { derivedStateOf { titleState.isCollapsed } }

    // 선택 모드에서는 타이틀 영역이 없으므로, 선택 모드를 끝낼 때 현재 스크롤 위치에 맞춰 타이틀 영역을 다시 맞춘다.
    LaunchedEffect(isSelectionMode) {
        if (isSelectionMode) return@LaunchedEffect
        val isScrolled = if (viewType != WishListViewType.LIST) {
            lazyGridState.firstVisibleItemIndex > 0 || lazyGridState.firstVisibleItemScrollOffset > 0
        } else {
            lazyListState.firstVisibleItemIndex > 0 || lazyListState.firstVisibleItemScrollOffset > 0
        }
        if (isScrolled) titleState.collapse() else titleState.expand()
    }

    // 스크롤할 아이템이 없으면 다시 펼칠 방법이 없으므로, 로딩 중이거나 empty 뷰일 때는 항상 펼쳐 둔다.
    LaunchedEffect(isFirstLoading, isEmpty) {
        if (isFirstLoading || isEmpty) titleState.expand()
    }

    Scaffold(
        topBar = {
            if (isSelectionMode) {
                WishBoardTopBar(
                    topBarModel = WishBoardTopBarModel(
                        startIcon = WishBoardTopBarModel.TopBarIcon.CLOSE,
                        onClickStartIcon = onClickToggleSelectionMode,
                    ),
                )
            } else {
                WishBoardTopBar(
                    topBarModel = WishBoardTopBarModel(
                        title = folderName.takeIf { isTitleCollapsed },
                        onClickStartIcon = onClickBack,
                    ),
                    endComponent = { modifier ->
                        Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
                            SelectionModeIconButton(onClick = onClickToggleSelectionMode)
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (isSelectionMode) {
                SelectionModeBottomBar(
                    selectedItemCount = selectedItemCount,
                    // excludedItemIds가 있으면 실제로는 전체 선택 상태가 아니므로 버튼엔 "전체 선택"이 노출돼야 한다.
                    isAllSelected = isAllSelected && excludedItemIds.isEmpty(),
                    onClickSelectAll = onClickSelectAll,
                    onClickDelete = onClickDeleteSelected,
                    moreOptions = MoreOptionsState(onClickRemoveFromFolder = onClickRemoveFromFolderSelected),
                )
            }
        },
    ) { paddingValues ->
        val contentModifier = Modifier
            .fillMaxSize()
            .background(WishBoardTheme.colors.white)
            .padding(
                top = paddingValues.calculateTopPadding(),
                bottom = paddingValues.calculateBottomPadding(),
            )

        if (deleteSelectedItemsState is WishBoardState.Loading) {
            Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                ThreeDotsLoadingView()
            }
        } else {
            Column(
                modifier = if (isSelectionMode) {
                    contentModifier
                } else {
                    contentModifier.nestedScroll(titleState.nestedScrollConnection)
                },
            ) {
                // 선택 모드에서는 타이틀 영역을 노출하지 않고, 스크롤에 따라 접히는 분기도 없다.
                if (!isSelectionMode) {
                    FolderDetailTitle(
                        state = titleState,
                        folderName = folderName,
                        collectionName = collectionName,
                    )
                }

                // 아이템이 없어도 항상 노출
                FolderDetailSummaryBar(
                    itemCount = itemCount,
                    totalPriceState = FolderTotalPriceState.of(
                        isSelectionMode = isSelectionMode,
                        itemCount = if (isEmpty) 0 else itemCount,
                        isPlusSubscriber = isPlusSubscriber,
                        totalPrice = totalPrice,
                    ),
                    viewType = viewType,
                    isExcludeOwnedItems = isExcludeOwnedItems,
                    onClickTotalPriceGuide = onClickTotalPriceGuide,
                    updateViewType = updateViewType,
                    updateExcludeOwnedItems = updateExcludeOwnedItems,
                )

                if (isFirstLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ThreeDotsLoadingView()
                    }
                } else if (isEmpty) {
                    WishBoardEmptyView(
                        modifier = Modifier.fillMaxSize(),
                        guideTextRes = R.string.empty_wishlist_guide_text,
                    )
                } else if (viewType != WishListViewType.LIST) {
                    LazyVerticalGrid(
                        modifier = Modifier.dragToSelectItems(
                            gridState = lazyGridState,
                            enabled = isSelectionMode,
                            idAt = { idx -> wishItems[idx]?.id },
                            isSelected = isItemSelected,
                            onSelectedChange = onDragSelectItem,
                        ),
                        columns = GridCells.Fixed(if (viewType == WishListViewType.GRID_2_COLUMN) 2 else 3),
                        state = lazyGridState,
                    ) {
                        items(count = wishItems.itemCount, key = wishItems.itemKey { it.id }) { idx ->
                            val item = wishItems[idx]
                            item?.let {
                                WishItemForGridView(
                                    wishItem = item,
                                    isSelected = isItemSelected(item.id),
                                    onClickItem = {
                                        if (isSelectionMode) {
                                            onClickToggleItemSelection(item.id)
                                        } else {
                                            onClickItem(item.id)
                                        }
                                    },
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.dragToSelectItems(
                            listState = lazyListState,
                            enabled = isSelectionMode,
                            idAt = { idx -> wishItems[idx]?.id },
                            isSelected = isItemSelected,
                            onSelectedChange = onDragSelectItem,
                        ),
                        state = lazyListState,
                    ) {
                        items(count = wishItems.itemCount, key = wishItems.itemKey { it.id }) { idx ->
                            val item = wishItems[idx]
                            item?.let {
                                WishBoardDivider()
                                WishItemForListView(
                                    wishItem = item,
                                    isSelected = isItemSelected(item.id),
                                    onClickItem = {
                                        if (isSelectionMode) {
                                            onClickToggleItemSelection(item.id)
                                        } else {
                                            onClickItem(item.id)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
@DefaultPreview
fun PreviewFolderDetailScreen() {
    val wishItem =
        WishItem(
            1L,
            "21SS SAGE SHIRT [4COLOR]",
            "https://url.kr/8vwf1e",
            108000,
        )

    FolderDetailScreen(
        wishItems = getFakePagingData(List(8) { index: Int -> wishItem.copy(id = index.toLong()) }),
        folderName = "상의",
        collectionName = "옷",
        lazyGridState = rememberLazyGridState(),
        lazyListState = rememberLazyListState(),
        totalItemCount = 8,
        isPlusSubscriber = false,
        totalPrice = null,
        isSelectionMode = false,
        isAllSelected = false,
        selectedItemIds = emptySet(),
        excludedItemIds = emptySet(),
        selectedItemCount = 0,
        deleteSelectedItemsState = WishBoardState.Idle,
        viewType = WishListViewType.GRID_2_COLUMN,
        isExcludeOwnedItems = false,
        onClickItem = {},
        onClickTotalPriceGuide = {},
        onClickBack = {},
        onClickToggleSelectionMode = {},
        onClickToggleItemSelection = {},
        onDragSelectItem = { _, _ -> },
        onClickSelectAll = {},
        onClickDeleteSelected = {},
        onClickRemoveFromFolderSelected = {},
        updateViewType = {},
        updateExcludeOwnedItems = {},
    )
}

@Composable
@DefaultPreview
fun PreviewFolderDetailScreenFirstLoading() {
    FolderDetailScreen(
        wishItems = getFakeLoadingPagingData(),
        folderName = "상의",
        collectionName = "옷",
        lazyGridState = rememberLazyGridState(),
        lazyListState = rememberLazyListState(),
        totalItemCount = null,
        isPlusSubscriber = null,
        totalPrice = null,
        isSelectionMode = false,
        isAllSelected = false,
        selectedItemIds = emptySet(),
        excludedItemIds = emptySet(),
        selectedItemCount = 0,
        deleteSelectedItemsState = WishBoardState.Idle,
        viewType = WishListViewType.GRID_2_COLUMN,
        isExcludeOwnedItems = false,
        onClickItem = {},
        onClickTotalPriceGuide = {},
        onClickBack = {},
        onClickToggleSelectionMode = {},
        onClickToggleItemSelection = {},
        onDragSelectItem = { _, _ -> },
        onClickSelectAll = {},
        onClickDeleteSelected = {},
        onClickRemoveFromFolderSelected = {},
        updateViewType = {},
        updateExcludeOwnedItems = {},
    )
}
