package com.hyeeyoung.wishboard.presentation.folder

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.hyeeyoung.wishboard.config.navigation.screen.MainScreen
import com.hyeeyoung.wishboard.core.extension.onFailure
import com.hyeeyoung.wishboard.data.local.WishBoardPreference
import com.hyeeyoung.wishboard.domain.model.wish.WishItemOwnershipStatus
import com.hyeeyoung.wishboard.domain.usecase.folder.GetFolderDetailUseCase
import com.hyeeyoung.wishboard.domain.usecase.folder.GetFolderDetailSummaryUseCase
import com.hyeeyoung.wishboard.domain.usecase.item.DeleteBulkWishItemsFromFolderUseCase
import com.hyeeyoung.wishboard.domain.usecase.item.DeleteBulkWishItemsUseCase
import com.hyeeyoung.wishboard.domain.usecase.user.GetMembershipUseCase
import com.hyeeyoung.wishboard.domain.util.resolveBulkDeleteTarget
import com.hyeeyoung.wishboard.domain.util.safeValueOf
import com.hyeeyoung.wishboard.presentation.common.BaseViewModel
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState
import com.hyeeyoung.wishboard.presentation.sign.model.snackbar.SnackbarMessage
import com.hyeeyoung.wishboard.presentation.util.WishBoardEventBus
import com.hyeeyoung.wishboard.presentation.wish.model.WishListViewType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FolderDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val localStorage: WishBoardPreference,
    getFolderDetailUseCase: GetFolderDetailUseCase,
    getFolderDetailSummaryUseCase: GetFolderDetailSummaryUseCase,
    private val deleteBulkWishItemsUseCase: DeleteBulkWishItemsUseCase,
    private val deleteBulkWishItemsFromFolderUseCase: DeleteBulkWishItemsFromFolderUseCase,
    private val getMembershipUseCase: GetMembershipUseCase,
) : BaseViewModel() {

    private val folderId = MutableStateFlow<Long?>(null)

    private val _isExcludeOwnedItems = MutableStateFlow(false)
    val isExcludeOwnedItems = _isExcludeOwnedItems.asStateFlow()

    /** 폴더 내 아이템 목록 조회 응답에서 온 요약 정보(전체 아이템 수, Plus 구독 여부, 총 가격) */
    val summary = combine(getFolderDetailSummaryUseCase(), _isExcludeOwnedItems) { summary, isExclude ->
        FolderDetailSummaryUiModel(
            totalItemCount = summary?.totalItemCount,
            isPlusSubscriber = summary?.isPlusSubscriber,
            totalPrices = if (isExclude) summary?.wishTotalPrices else summary?.totalPrices,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FolderDetailSummaryUiModel())

    @OptIn(ExperimentalCoroutinesApi::class)
    val wishList = combine(folderId.filterNotNull(), _isExcludeOwnedItems) { id, isExclude -> id to isExclude }
        .distinctUntilChanged()
        .flatMapLatest { (id, isExclude) ->
            getFolderDetailUseCase(id, itemStatus = if (isExclude) WishItemOwnershipStatus.WISH else null)
                .catch { exception ->
                    updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
                    emit(PagingData.empty())
                }
        }
        .cachedIn(viewModelScope)
        .stateIn(viewModelScope, SharingStarted.Eagerly, PagingData.empty())

    private val _refreshFolderDetailTrigger = Channel<Unit>()
    val refreshFolderDetailTrigger = _refreshFolderDetailTrigger.receiveAsFlow()

    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode = _isSelectionMode.asStateFlow()

    private val _isAllSelected = MutableStateFlow(false)
    val isAllSelected = _isAllSelected.asStateFlow()

    private val _selectedItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedItemIds = _selectedItemIds.asStateFlow()

    private val _excludedItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val excludedItemIds = _excludedItemIds.asStateFlow()

    private val _deleteSelectedItemsState = MutableStateFlow<WishBoardState<Unit>>(WishBoardState.Idle)
    val deleteSelectedItemsState = _deleteSelectedItemsState.asStateFlow()

    private val _viewType = MutableStateFlow(
        safeValueOf<WishListViewType>(localStorage.folderDetailViewType) ?: WishListViewType.GRID_2_COLUMN,
    )
    val viewType = _viewType.asStateFlow()

    init {
        val id = savedStateHandle.get<Long>(MainScreen.FolderDetail.ARG_FOLDER_ID)
        id?.let { folderId.update { id } }

        refreshFolderDetail()
    }

    private fun refreshFolderDetail() {
        viewModelScope.launch {
            WishBoardEventBus.onWishItemChanged.collect {
                _refreshFolderDetailTrigger.send(Unit)
            }
        }
    }

    /**
     * 결제 유도 화면에서 구독하고 돌아온 경우를 반영하기 위해 화면이 다시 보일 때마다 호출한다.
     * 구독 상태가 화면에 보이는 것과 달라졌으면 가격 합계를 다시 받도록 목록을 새로 불러온다.
     */
    fun refreshMembership() {
        viewModelScope.launch {
            getMembershipUseCase().onSuccess { membership ->
                val shownAsSubscriber = summary.value.isPlusSubscriber ?: return@onSuccess
                if (membership.isPaid != shownAsSubscriber) _refreshFolderDetailTrigger.send(Unit)
            }
        }
    }

    fun toggleSelectionMode() {
        _isSelectionMode.update { !it }
        _isAllSelected.update { false }
        _selectedItemIds.update { emptySet() }
        _excludedItemIds.update { emptySet() }
    }

    // isAllSelected가 true여도 excludedItemIds가 있으면 실제로는 전체가 선택된 상태가 아니므로,
    // 그 경우엔 "전체 해제"가 아니라 "전체 재선택"으로 동작해야 한다.
    fun toggleSelectAll() {
        val isEverythingSelected = _isAllSelected.value && _excludedItemIds.value.isEmpty()
        _isAllSelected.update { !isEverythingSelected }
        _selectedItemIds.update { emptySet() }
        _excludedItemIds.update { emptySet() }
    }

    // 전체 선택 상태에서 아이템을 재선택하면, 그 아이템만 전체 선택에서 제외한다.
    // totalItemCount는 화면이 헤더에 표시하는 값(totalItemCount ?: wishItems.itemCount)과 동일한 값을
    // 그대로 전달받는다 — ViewModel의 totalItemCount 상태만 보면 아직 채워지지 않은 시점에
    // 정규화가 누락될 수 있기 때문이다.
    fun toggleItemSelection(itemId: Long, totalItemCount: Int) {
        if (_isAllSelected.value) {
            _excludedItemIds.update {
                if (it.contains(itemId)) it - itemId else it + itemId
            }
            return
        }

        val selectedItemIds = _selectedItemIds.value.let {
            if (it.contains(itemId)) it - itemId else it + itemId
        }
        applySelectedItemIds(selectedItemIds, totalItemCount)
    }

    fun setItemSelected(itemId: Long, isSelected: Boolean, totalItemCount: Int) {
        if (_isAllSelected.value) {
            _excludedItemIds.update { if (isSelected) it - itemId else it + itemId }
            return
        }

        val selectedItemIds = if (isSelected) {
            _selectedItemIds.value + itemId
        } else {
            _selectedItemIds.value - itemId
        }
        applySelectedItemIds(selectedItemIds, totalItemCount)
    }

    // 개별 선택으로 전체 아이템이 다 선택되면, "전체 선택" 상태로 정규화한다.
    private fun applySelectedItemIds(selectedItemIds: Set<Long>, totalItemCount: Int) {
        if (totalItemCount > 0 && selectedItemIds.size >= totalItemCount) {
            _isAllSelected.update { true }
            _selectedItemIds.update { emptySet() }
        } else {
            _selectedItemIds.update { selectedItemIds }
        }
    }

    fun deleteSelectedItems(allLoadedItemIds: List<Long>) {
        val isExcludeOwned = _isExcludeOwnedItems.value
        val currentFolderId = folderId.value
        val target = resolveBulkDeleteTarget(
            isAllSelected = _isAllSelected.value,
            selectedItemIds = _selectedItemIds.value,
            excludedItemIds = _excludedItemIds.value,
            allLoadedItemIds = allLoadedItemIds,
        )

        _deleteSelectedItemsState.update { WishBoardState.Loading }

        viewModelScope.launch {
            val result = deleteBulkWishItemsUseCase(
                scope = target.scope,
                folderId = currentFolderId,
                itemStatus = if (isExcludeOwned) WishItemOwnershipStatus.WISH else null,
                itemIds = target.itemIds,
                excludeItemIds = target.excludeItemIds,
            )

            _deleteSelectedItemsState.update { WishBoardState.Idle }
            _isSelectionMode.update { false }
            _isAllSelected.update { false }
            _selectedItemIds.update { emptySet() }
            _excludedItemIds.update { emptySet() }

            result.onSuccess {
                updateSnackbarMessage("아이템을 위시리스트에서 삭제했어요!")
            }.onFailure { exception, _, _ ->
                updateSnackbarMessage(
                    message = "일시적인 오류가 발생했어요!\n잠시후 다시 시도해주세요",
                    exception = exception,
                )
            }

            // 500개 초과 시 여러 번에 나눠 삭제하므로, 실패해도 일부는 이미 삭제됐을 수 있어 항상 새로고침한다.
            _refreshFolderDetailTrigger.send(Unit)
            // 폴더탭의 아이템 수 등 다른 화면도 갱신되어야 하므로 전역으로 알린다.
            WishBoardEventBus.notifyWishItemChanged()
        }
    }

    // 선택한 아이템을 폴더에서 제거한다. 아이템은 삭제되지 않고 폴더 미지정 상태가 된다.
    fun removeSelectedItemsFromFolder(allLoadedItemIds: List<Long>) {
        val currentFolderId = folderId.value ?: return
        val target = resolveBulkDeleteTarget(
            isAllSelected = _isAllSelected.value,
            selectedItemIds = _selectedItemIds.value,
            excludedItemIds = _excludedItemIds.value,
            allLoadedItemIds = allLoadedItemIds,
        )

        _deleteSelectedItemsState.update { WishBoardState.Loading }

        viewModelScope.launch {
            val result = deleteBulkWishItemsFromFolderUseCase(
                folderId = currentFolderId,
                scope = target.scope,
                itemStatus = if (_isExcludeOwnedItems.value) WishItemOwnershipStatus.WISH else null,
                itemIds = target.itemIds,
                excludeItemIds = target.excludeItemIds,
            )

            _deleteSelectedItemsState.update { WishBoardState.Idle }
            _isSelectionMode.update { false }
            _isAllSelected.update { false }
            _selectedItemIds.update { emptySet() }
            _excludedItemIds.update { emptySet() }

            result.onSuccess {
                updateSnackbarMessage("아이템을 폴더에서 제거했어요!")
            }.onFailure { exception, _, _ ->
                updateSnackbarMessage(
                    message = "일시적인 오류가 발생했어요!\n잠시후 다시 시도해주세요",
                    exception = exception,
                )
            }

            // 500개 초과 시 여러 번에 나눠 요청하므로, 실패해도 일부는 이미 제거됐을 수 있어 항상 새로고침한다.
            _refreshFolderDetailTrigger.send(Unit)
            // 폴더탭의 아이템 수 등 다른 화면도 갱신되어야 하므로 전역으로 알린다.
            WishBoardEventBus.notifyWishItemChanged()
        }
    }

    fun updateViewType() {
        val newViewType = _viewType.value.next()
        _viewType.update { newViewType }
        localStorage.folderDetailViewType = newViewType.name
    }

    fun updateExcludeOwnedItems(isExclude: Boolean) {
        _isExcludeOwnedItems.update { isExclude }
        _isAllSelected.update { false }
        _selectedItemIds.update { emptySet() }
        _excludedItemIds.update { emptySet() }
    }
}
