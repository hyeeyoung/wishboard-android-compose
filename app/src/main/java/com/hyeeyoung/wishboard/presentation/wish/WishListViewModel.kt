package com.hyeeyoung.wishboard.presentation.wish

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.hyeeyoung.wishboard.core.extension.onFailure
import com.hyeeyoung.wishboard.data.local.WishBoardPreference
import com.hyeeyoung.wishboard.domain.banner.HomeBannerStore
import com.hyeeyoung.wishboard.domain.model.wish.WishItem
import com.hyeeyoung.wishboard.domain.model.wish.WishItemOwnershipStatus
import com.hyeeyoung.wishboard.domain.usecase.event.ConnectEventStreamUseCase
import com.hyeeyoung.wishboard.domain.usecase.event.ObserveBannersUseCase
import com.hyeeyoung.wishboard.domain.usecase.event.ObserveUnreadStatusUseCase
import com.hyeeyoung.wishboard.domain.usecase.item.DeleteBulkWishItemsUseCase
import com.hyeeyoung.wishboard.domain.usecase.item.GetTotalWishItemsUseCase
import com.hyeeyoung.wishboard.domain.usecase.item.GetWishListUseCase
import com.hyeeyoung.wishboard.domain.model.wish.BulkDeleteScope
import com.hyeeyoung.wishboard.domain.usecase.item.UpdateBulkItemStatusUseCase
import com.hyeeyoung.wishboard.domain.util.resolveBulkDeleteTarget
import com.hyeeyoung.wishboard.domain.util.safeValueOf
import com.hyeeyoung.wishboard.presentation.common.BaseViewModel
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState
import com.hyeeyoung.wishboard.presentation.sign.model.snackbar.SnackbarMessage
import com.hyeeyoung.wishboard.presentation.util.WishBoardEventBus
import com.hyeeyoung.wishboard.presentation.wish.model.WishListFilterType
import com.hyeeyoung.wishboard.presentation.wish.model.WishListUiModel
import com.hyeeyoung.wishboard.presentation.wish.model.toItemStatus
import com.hyeeyoung.wishboard.presentation.wish.model.toUiModel
import com.hyeeyoung.wishboard.presentation.wish.model.WishListViewType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WishListViewModel @Inject constructor(
    private val localStorage: WishBoardPreference,
    getWishListUseCase: GetWishListUseCase,
    getTotalWishItemsUseCase: GetTotalWishItemsUseCase,
    private val deleteBulkWishItemsUseCase: DeleteBulkWishItemsUseCase,
    private val updateBulkItemStatusUseCase: UpdateBulkItemStatusUseCase,
    observeUnreadStatusUseCase: ObserveUnreadStatusUseCase,
    connectEventStreamUseCase: ConnectEventStreamUseCase,
    observeBannersUseCase: ObserveBannersUseCase,
    private val homeBannerStore: HomeBannerStore,
) : BaseViewModel() {
    private var _uiModel = MutableStateFlow(WishListUiModel())
    val uiModel = _uiModel.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val wishList: Flow<PagingData<WishItem>> = _uiModel
        .map { it.filterType }
        .distinctUntilChanged()
        .flatMapLatest { filterType ->
            getWishListUseCase(
                itemStatus = filterType.toItemStatus(),
            )
        }
        .cachedIn(viewModelScope)
        .catch { exception ->
            updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, PagingData.empty())

    private val _refreshWishListTrigger = Channel<Unit>()
    val refreshWishListTrigger = _refreshWishListTrigger.receiveAsFlow()

    private val _scrollToTopTrigger = Channel<Unit>()
    val scrollToTopTrigger = _scrollToTopTrigger.receiveAsFlow()

    init {
        initUiModel()
        refreshWishList()
        observeTotalItemCount(getTotalWishItemsUseCase)
        observeUnreadNotiCount(observeUnreadStatusUseCase, connectEventStreamUseCase)
        observeBanner(observeBannersUseCase)
    }

    private fun observeBanner(observeBannersUseCase: ObserveBannersUseCase) {
        viewModelScope.launch {
            homeBannerStore.currentBanner(observeBannersUseCase()).collect { banner ->
                _uiModel.update { it.copy(banner = banner?.toUiModel()) }
            }
        }
    }

    /** 위시리스트 화면에 (다시) 진입했을 때 호출한다. 탭을 전환해 돌아오면 다음 배너로 교체된다. */
    fun onScreenEntered() = homeBannerStore.onWishListEntered()

    /** 새로고침하면 받아둔 배너 목록에서 다음 배너로 교체한다. */
    fun showNextBanner() = homeBannerStore.showNext()

    /** 닫은 배너는 앱을 다시 실행하기 전까지 노출하지 않는다. */
    fun dismissBanner(bannerId: Long) = homeBannerStore.dismiss(bannerId)

    // 로그인 이후 위시리스트 탭에 진입하면 SSE 연결을 보장하고(이미 연결돼 있으면 무시), 안 읽은 알림 수를 구독한다.
    private fun observeUnreadNotiCount(
        observeUnreadStatusUseCase: ObserveUnreadStatusUseCase,
        connectEventStreamUseCase: ConnectEventStreamUseCase,
    ) {
        connectEventStreamUseCase()
        viewModelScope.launch {
            observeUnreadStatusUseCase().collect { status ->
                _uiModel.update { it.copy(unreadNotiCount = status.unreadCount) }
            }
        }
    }

    private fun refreshWishList() {
        viewModelScope.launch {
            WishBoardEventBus.onWishItemChanged.collect {
                _refreshWishListTrigger.send(Unit)
            }
        }
    }

    private fun observeTotalItemCount(getTotalWishItemsUseCase: GetTotalWishItemsUseCase) {
        viewModelScope.launch {
            getTotalWishItemsUseCase().collect { total ->
                _uiModel.update { it.copy(totalItemCount = total) }
            }
        }
    }

    private fun initUiModel() {
        _uiModel.update {
            it.copy(
                shouldShowOnboardingModal = localStorage.shouldShowOnboardingModal,
                viewType = safeValueOf<WishListViewType>(localStorage.wishListViewType)
                    ?: WishListViewType.GRID_2_COLUMN,
            )
        }
    }

    fun updateOnboardingModalStatus(isOnboardingComplete: Boolean) {
        if (isOnboardingComplete) {
            localStorage.clear(WishBoardPreference.SHOULD_SHOW_ONBOARDING_MODAL)
        }

        _uiModel.update {
            it.copy(shouldShowOnboardingModal = false)
        }
    }

    fun updateViewType() {
        val newViewType = uiModel.value.viewType.next()
        _uiModel.update {
            it.copy(viewType = newViewType)
        }
        localStorage.wishListViewType = newViewType.name
    }

    fun updateFilterType(filterType: WishListFilterType) {
        _uiModel.update {
            it.copy(
                filterType = filterType,
                isAllSelected = false,
                selectedItemIds = emptySet(),
                excludedItemIds = emptySet(),
            )
        }
        viewModelScope.launch { _scrollToTopTrigger.send(Unit) }
    }

    fun toggleSelectionMode() {
        _uiModel.update {
            it.copy(
                isSelectionMode = !it.isSelectionMode,
                isAllSelected = false,
                selectedItemIds = emptySet(),
                excludedItemIds = emptySet(),
            )
        }
    }

    // isAllSelected가 true여도 excludedItemIds가 있으면 실제로는 전체가 선택된 상태가 아니므로,
    // 그 경우엔 "전체 해제"가 아니라 "전체 재선택"으로 동작해야 한다.
    fun toggleSelectAll() {
        _uiModel.update {
            val isEverythingSelected = it.isAllSelected && it.excludedItemIds.isEmpty()
            it.copy(isAllSelected = !isEverythingSelected, selectedItemIds = emptySet(), excludedItemIds = emptySet())
        }
    }

    // 전체 선택 상태에서 아이템을 재선택하면, 그 아이템만 전체 선택에서 제외한다.
    fun toggleItemSelection(itemId: Long) {
        _uiModel.update {
            if (it.isAllSelected) {
                val excludedItemIds = if (it.excludedItemIds.contains(itemId)) {
                    it.excludedItemIds - itemId
                } else {
                    it.excludedItemIds + itemId
                }
                return@update it.copy(excludedItemIds = excludedItemIds)
            }

            val selectedItemIds = if (it.selectedItemIds.contains(itemId)) {
                it.selectedItemIds - itemId
            } else {
                it.selectedItemIds + itemId
            }
            it.withSelectedItemIds(selectedItemIds)
        }
    }

    fun setItemSelected(itemId: Long, isSelected: Boolean) {
        _uiModel.update {
            if (it.isAllSelected) {
                val excludedItemIds = if (isSelected) it.excludedItemIds - itemId else it.excludedItemIds + itemId
                return@update it.copy(excludedItemIds = excludedItemIds)
            }

            val selectedItemIds = if (isSelected) it.selectedItemIds + itemId else it.selectedItemIds - itemId
            it.withSelectedItemIds(selectedItemIds)
        }
    }

    // 개별 선택으로 전체 아이템이 다 선택되면, "전체 선택" 상태로 정규화한다.
    private fun WishListUiModel.withSelectedItemIds(selectedItemIds: Set<Long>): WishListUiModel {
        val total = totalItemCount
        return if (total != null && total > 0 && selectedItemIds.size >= total) {
            copy(isAllSelected = true, selectedItemIds = emptySet())
        } else {
            copy(selectedItemIds = selectedItemIds)
        }
    }

    fun deleteSelectedItems(allLoadedItemIds: List<Long>) {
        val model = uiModel.value
        val target = resolveBulkDeleteTarget(
            isAllSelected = model.isAllSelected,
            selectedItemIds = model.selectedItemIds,
            excludedItemIds = model.excludedItemIds,
            allLoadedItemIds = allLoadedItemIds,
        )

        _uiModel.update { it.copy(deleteSelectedItemsState = WishBoardState.Loading) }

        viewModelScope.launch {
            val result = deleteBulkWishItemsUseCase(
                scope = target.scope,
                itemStatus = model.filterType.toItemStatus(),
                itemIds = target.itemIds,
                excludeItemIds = target.excludeItemIds,
            )

            _uiModel.update {
                it.copy(
                    deleteSelectedItemsState = WishBoardState.Idle,
                    isSelectionMode = false,
                    isAllSelected = false,
                    selectedItemIds = emptySet(),
                    excludedItemIds = emptySet(),
                )
            }

            result.onSuccess {
                updateSnackbarMessage("아이템을 위시리스트에서 삭제했어요!")
            }.onFailure { exception, _, _ ->
                updateSnackbarMessage(
                    message = "일시적인 오류가 발생했어요!\n잠시후 다시 시도해주세요",
                    exception = exception,
                )
            }

            // 500개 초과 시 여러 번에 나눠 삭제하므로, 실패해도 일부는 이미 삭제됐을 수 있어 항상 새로고침한다.
            _refreshWishListTrigger.send(Unit)
            // 폴더탭 등 다른 화면의 아이템 수도 갱신되어야 하므로 전역으로 알린다.
            WishBoardEventBus.notifyWishItemChanged()
        }
    }

    // itemIds: 전환 대상 아이템 ID 목록 (이미 target status인 아이템은 제외한 상태)
    fun convertSelectedItems(targetStatus: WishItemOwnershipStatus, itemIds: List<Long>) {
        if (itemIds.isEmpty()) return

        _uiModel.update { it.copy(deleteSelectedItemsState = WishBoardState.Loading) }

        viewModelScope.launch {
            val result = updateBulkItemStatusUseCase(
                scope = BulkDeleteScope.SELECTED,
                targetStatus = targetStatus,
                itemIds = itemIds,
            )

            _uiModel.update {
                it.copy(
                    deleteSelectedItemsState = WishBoardState.Idle,
                    isSelectionMode = false,
                    isAllSelected = false,
                    selectedItemIds = emptySet(),
                    excludedItemIds = emptySet(),
                )
            }

            result.onSuccess {
                val message = if (targetStatus == WishItemOwnershipStatus.OWNED) {
                    "소장템으로 전환했어요! 👜"
                } else {
                    "위시템으로 전환했어요! ✨"
                }
                updateSnackbarMessage(message)
            }.onFailure { exception, _, _ ->
                updateSnackbarMessage(
                    message = "일시적인 오류가 발생했어요!\n잠시후 다시 시도해주세요",
                    exception = exception,
                )
            }

            _refreshWishListTrigger.send(Unit)
            WishBoardEventBus.notifyWishItemChanged()
        }
    }
}
