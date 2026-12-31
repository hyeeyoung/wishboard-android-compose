package com.hyeeyoung.wishboard.presentation.folder

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.hyeeyoung.wishboard.config.navigation.screen.MainScreen
import com.hyeeyoung.wishboard.domain.usecase.folder.FolderEntryEditUseCases
import com.hyeeyoung.wishboard.domain.usecase.folder.GetCollectionFoldersUseCase
import com.hyeeyoung.wishboard.domain.usecase.folder.GetCollectionNameUseCase
import com.hyeeyoung.wishboard.presentation.sign.model.snackbar.SnackbarMessage
import com.hyeeyoung.wishboard.presentation.util.WishBoardEventBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CollectionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getCollectionFoldersUseCase: GetCollectionFoldersUseCase,
    getCollectionNameUseCase: GetCollectionNameUseCase,
    editUseCases: FolderEntryEditUseCases,
) : FolderEntryEditViewModel(editUseCases) {
    val collectionId: Long = requireNotNull(savedStateHandle[MainScreen.CollectionDetail.ARG_COLLECTION_ID]) {
        "컬렉션 ID가 존재하지 않습니다."
    }

    /** 이전 화면에서 넘겨받은 컬렉션명. 목록 응답이 오면 서버가 내려준 이름으로 바뀐다. */
    private val initialCollectionName: String =
        savedStateHandle.get<String>(MainScreen.CollectionDetail.ARG_COLLECTION_NAME).orEmpty()

    val collectionName = getCollectionNameUseCase()
        .map { name -> name?.takeIf(String::isNotBlank) ?: initialCollectionName }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialCollectionName)

    /** 컬렉션에 들어 있는 폴더. 최근에 만든 순으로 고정이다. */
    val folders = getCollectionFoldersUseCase(collectionId)
        .cachedIn(viewModelScope)
        .catch { exception ->
            updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, PagingData.empty())

    private val _refreshFolderListTrigger = Channel<Unit>()
    val refreshFolderListTrigger = _refreshFolderListTrigger.receiveAsFlow()

    init {
        // 폴더 상세에서 아이템을 바꾸거나 대표 사진을 바꾸고 돌아오면 목록을 다시 불러온다.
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

    /** 컬렉션 안 폴더가 바뀌면 폴더 탭의 컬렉션 카드(폴더 수, 대표 사진)도 달라지므로 알려준다. */
    fun notifyCollectionChanged() {
        WishBoardEventBus.notifyFolderChanged()
    }
}
