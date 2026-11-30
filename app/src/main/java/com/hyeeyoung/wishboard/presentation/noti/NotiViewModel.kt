package com.hyeeyoung.wishboard.presentation.noti

import androidx.lifecycle.viewModelScope
import com.hyeeyoung.wishboard.core.extension.onFailure
import com.hyeeyoung.wishboard.data.remote.model.common.PageSize
import com.hyeeyoung.wishboard.domain.usecase.noti.GetNotiHistoryUseCase
import com.hyeeyoung.wishboard.domain.usecase.noti.PutNotiReadStateUseCase
import com.hyeeyoung.wishboard.presentation.common.BaseViewModel
import com.hyeeyoung.wishboard.presentation.noti.model.NotiListUiModel
import com.hyeeyoung.wishboard.presentation.sign.model.snackbar.SnackbarMessage
import com.hyeeyoung.wishboard.presentation.util.WishBoardEventBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotiViewModel @Inject constructor(
    private val getNotiHistoryUseCase: GetNotiHistoryUseCase,
    private val putNotiReadStateUseCase: PutNotiReadStateUseCase,
) : BaseViewModel() {
    private var _uiModel = MutableStateFlow(NotiListUiModel())
    val uiModel = _uiModel.asStateFlow()

    private val _refreshNotiListTrigger = Channel<Unit>()
    val refreshNotiListTrigger = _refreshNotiListTrigger.receiveAsFlow()

    // 다음에 불러올 페이지(0부터). 첫 페이지를 받은 뒤에 1이 된다.
    private var nextPage = 0
    private var loadJob: Job? = null

    init {
        fetchNotiHistory(false)
        refreshNotiList()
    }

    private fun refreshNotiList() {
        viewModelScope.launch {
            WishBoardEventBus.onWishItemChanged.collect {
                _refreshNotiListTrigger.send(Unit)
            }
        }
    }

    /** 첫 페이지부터 다시 불러온다. 새 알림은 이 방법으로 받는다. */
    fun fetchNotiHistory(didRefresh: Boolean) {
        _uiModel.update { it.copy(isRefreshing = didRefresh, isLoadingMore = false) }

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            getNotiHistoryUseCase(page = 0, size = PageSize.DEFAULT_SIZE).onSuccess { page ->
                nextPage = 1
                _uiModel.update {
                    it.copy(
                        notiList = page.items.distinctBy { noti -> noti.notificationId },
                        isLastPage = page.isLast,
                        isRefreshing = false,
                        isFirstLoading = false,
                    )
                }
            }.onFailure { exception, _, _ ->
                _uiModel.update { it.copy(isRefreshing = false, isFirstLoading = false) }
                updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
            }
        }
    }

    /** 목록 끝에 가까워지면 다음 페이지를 불러온다. 이미 불러오는 중이거나 마지막 페이지면 아무 일도 하지 않는다. */
    fun loadNextPage() {
        val state = _uiModel.value
        if (state.isFirstLoading || state.isRefreshing || state.isLoadingMore || state.isLastPage) return

        _uiModel.update { it.copy(isLoadingMore = true) }
        loadJob = viewModelScope.launch {
            getNotiHistoryUseCase(page = nextPage, size = PageSize.DEFAULT_SIZE).onSuccess { page ->
                nextPage++
                _uiModel.update {
                    // 스크롤하는 동안 새 알림이 생기면 다음 페이지에 한 건이 겹쳐 올 수 있어 알림 ID로 거른다.
                    it.copy(
                        notiList = (it.notiList + page.items).distinctBy { noti -> noti.notificationId },
                        isLastPage = page.isLast,
                        isLoadingMore = false,
                    )
                }
            }.onFailure { exception, _, _ ->
                _uiModel.update { it.copy(isLoadingMore = false) }
                updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
            }
        }
    }

    fun updateReadState(notificationId: Long) {
        val targetNoti = uiModel.value.notiList.find { it.notificationId == notificationId } ?: return
        if (targetNoti.isRead) return

        _uiModel.update {
            it.copy(
                notiList = it.notiList.map { noti ->
                    if (noti.notificationId == notificationId) noti.markAsRead() else noti
                },
            )
        }

        viewModelScope.launch {
            putNotiReadStateUseCase(notificationId = notificationId)
        }
    }
}
