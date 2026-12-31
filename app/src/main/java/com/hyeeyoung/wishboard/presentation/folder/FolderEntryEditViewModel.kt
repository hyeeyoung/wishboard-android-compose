package com.hyeeyoung.wishboard.presentation.folder

import androidx.lifecycle.viewModelScope
import com.hyeeyoung.wishboard.core.extension.onFailure
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntryType
import com.hyeeyoung.wishboard.domain.usecase.folder.FolderEntryEditUseCases
import com.hyeeyoung.wishboard.presentation.common.BaseViewModel
import com.hyeeyoung.wishboard.presentation.folder.model.FolderTabUiModel
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState
import com.hyeeyoung.wishboard.presentation.sign.model.snackbar.SnackbarMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val COLLECTION_ADD_SUCCESS_MESSAGE = "컬렉션을 추가했어요!😉"

/** 폴더 · 컬렉션을 만들고, 이름을 바꾸고, 지우는 동작. 폴더 탭과 컬렉션 상세가 함께 쓴다. */
abstract class FolderEntryEditViewModel(
    private val editUseCases: FolderEntryEditUseCases,
) : BaseViewModel() {
    private val _uiModel = MutableStateFlow(FolderTabUiModel())
    val uiModel = _uiModel.asStateFlow()

    private var isCheckingSubscription = false

    /**
     * @param collectionId 폴더를 넣을 컬렉션. null이면 최상위에 만든다. 컬렉션을 만들 때는 쓰지 않는다.
     * @param onMembershipRequired Plus 구독이 필요한 요청(컬렉션, 컬렉션 안 폴더)을 미구독 유저가 보냈을 때 호출
     */
    fun createEntry(
        type: FolderEntryType,
        name: String,
        collectionId: Long? = null,
        afterSuccess: () -> Unit,
        onMembershipRequired: () -> Unit,
    ) {
        if (uiModel.value.addState is WishBoardState.Loading) return

        val trimmedName = name.trim()
        _uiModel.update { it.copy(addState = WishBoardState.Loading) }

        viewModelScope.launch {
            val result = when (type) {
                FolderEntryType.FOLDER -> editUseCases.postNewFolder(trimmedName, collectionId).map { }
                FolderEntryType.COLLECTION -> editUseCases.postNewCollection(trimmedName)
            }

            result.onSuccess {
                _uiModel.update { it.copy(addState = WishBoardState.Success(Unit), existingFolderName = "") }
                afterSuccess()
                updateSnackbarMessage(
                    when (type) {
                        FolderEntryType.FOLDER -> "폴더를 추가했어요!😉"
                        FolderEntryType.COLLECTION -> COLLECTION_ADD_SUCCESS_MESSAGE
                    },
                )
            }.onFailure { exception, errorCode, _ ->
                when (errorCode) {
                    HTTP_CONFLICT -> _uiModel.update { it.copy(existingFolderName = trimmedName) }
                    HTTP_FORBIDDEN -> onMembershipRequired()
                    else -> updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
                }
                _uiModel.update { it.copy(addState = WishBoardState.Failure) }
            }
        }
    }

    fun updateName(
        type: FolderEntryType,
        id: Long,
        name: String,
        afterSuccess: () -> Unit,
        onMembershipRequired: () -> Unit,
    ) {
        if (uiModel.value.updateState is WishBoardState.Loading) return

        val trimmedName = name.trim()
        _uiModel.update { it.copy(updateState = WishBoardState.Loading) }

        viewModelScope.launch {
            editUseCases.putName(folderId = id, folderName = trimmedName, type = type).onSuccess {
                _uiModel.update { it.copy(updateState = WishBoardState.Success(Unit), existingFolderName = "") }
                afterSuccess()
                updateSnackbarMessage(
                    when (type) {
                        FolderEntryType.FOLDER -> "폴더명을 수정했어요!📁"
                        FolderEntryType.COLLECTION -> "컬렉션명을 수정했어요!📁"
                    },
                )
            }.onFailure { exception, errorCode, _ ->
                when (errorCode) {
                    HTTP_CONFLICT -> _uiModel.update { it.copy(existingFolderName = trimmedName) }
                    HTTP_FORBIDDEN -> onMembershipRequired()
                    else -> updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
                }
                _uiModel.update { it.copy(updateState = WishBoardState.Failure) }
            }
        }
    }

    fun deleteEntry(type: FolderEntryType, id: Long?, afterSuccess: () -> Unit) {
        if (id == null) {
            updateSnackbarMessage(SnackbarMessage.DEFAULT)
            return
        }

        if (uiModel.value.deleteState is WishBoardState.Loading) return

        _uiModel.update { it.copy(deleteState = WishBoardState.Loading) }

        viewModelScope.launch {
            editUseCases.delete(folderId = id, type = type).onSuccess {
                afterSuccess()
                _uiModel.update { it.copy(deleteState = WishBoardState.Success(Unit)) }
                updateSnackbarMessage(
                    when (type) {
                        FolderEntryType.FOLDER -> "폴더를 삭제했어요!"
                        FolderEntryType.COLLECTION -> "컬렉션을 삭제했어요!"
                    },
                )
            }.onFailure { exception, _, _ ->
                updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
                _uiModel.update { it.copy(deleteState = WishBoardState.Failure) }
            }
        }
    }

    /**
     * Plus 전용 기능에 들어가기 전에 구독 여부를 확인한다.
     * 구독 상태는 언제든 바뀔 수 있어 저장해 둔 값을 쓰지 않고 호출할 때마다 서버에서 다시 받는다.
     */
    fun checkPlusSubscription(onResult: (isSubscriber: Boolean) -> Unit) {
        if (isCheckingSubscription) return
        isCheckingSubscription = true

        viewModelScope.launch {
            editUseCases.getMembership()
                .onSuccess { membership -> onResult(membership.isPaid) }
                .onFailure { exception, _, _ ->
                    updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
                }
            isCheckingSubscription = false
        }
    }

    /** 만들 종류를 바꾸면 이전 종류에서 받은 이름 중복 오류는 더 이상 맞지 않으므로 지운다. */
    fun clearExistingName() {
        _uiModel.update { it.copy(existingFolderName = null) }
    }

    fun clearModalData() {
        _uiModel.update {
            it.copy(
                addState = WishBoardState.Idle,
                updateState = WishBoardState.Idle,
                deleteState = WishBoardState.Idle,
                existingFolderName = null,
            )
        }
    }

    private companion object {
        const val HTTP_FORBIDDEN = 403 // Plus 구독이 필요한 기능 (MEMBERSHIP_REQUIRED)
        const val HTTP_CONFLICT = 409 // 같은 위치에 같은 이름이 이미 있음
    }
}
