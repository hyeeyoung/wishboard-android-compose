package com.hyeeyoung.wishboard.presentation.folder

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.hyeeyoung.wishboard.domain.usecase.folder.FolderEntryEditUseCases
import com.hyeeyoung.wishboard.domain.usecase.folder.GetFolderEntriesUseCase
import com.hyeeyoung.wishboard.presentation.sign.model.snackbar.SnackbarMessage
import com.hyeeyoung.wishboard.presentation.util.WishBoardEventBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FolderViewModel @Inject constructor(
    getFolderEntriesUseCase: GetFolderEntriesUseCase,
    editUseCases: FolderEntryEditUseCases,
) : FolderEntryEditViewModel(editUseCases) {
    /** 최상위 폴더와 컬렉션이 섞여 있는 목록 */
    val folders = getFolderEntriesUseCase() // TODO fetchState
        .cachedIn(viewModelScope)
        .catch { exception ->
            updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, PagingData.empty())

    private val _refreshFolderListTrigger = Channel<Unit>()
    val refreshFolderListTrigger = _refreshFolderListTrigger.receiveAsFlow()

    init {
        refreshFolders()
    }

    private fun refreshFolders() {
        viewModelScope.launch {
            launch {
                WishBoardEventBus.onWishItemChanged.collect {
                    _refreshFolderListTrigger.send(Unit)
                }
            }

            launch {
                WishBoardEventBus.onFolderChanged.collect {
                    _refreshFolderListTrigger.send(Unit)
                }
            }
        }
    }
}
