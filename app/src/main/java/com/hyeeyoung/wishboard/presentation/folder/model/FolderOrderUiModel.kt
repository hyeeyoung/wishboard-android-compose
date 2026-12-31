package com.hyeeyoung.wishboard.presentation.folder.model

import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState

data class FolderOrderUiModel(
    /** 서버에 저장된 순서의 최상위 폴더와 컬렉션 */
    val originFolders: List<FolderEntry> = emptyList(),
    /** 유저가 화면에서 바꾼 순서 */
    val customFolders: List<FolderEntry> = emptyList(),
    val fetchState: WishBoardState<Unit> = WishBoardState.Idle,
    val saveState: WishBoardState<Unit> = WishBoardState.Idle,
    val enabledSaveButton: Boolean = false,
)
