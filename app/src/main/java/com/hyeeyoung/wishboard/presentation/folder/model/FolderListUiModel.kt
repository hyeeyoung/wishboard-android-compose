package com.hyeeyoung.wishboard.presentation.folder.model

import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState

data class FolderListUiModel(
    val folders: List<FolderEntry> = emptyList(),
    val fetchState: WishBoardState<Unit> = WishBoardState.Idle,
)
