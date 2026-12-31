package com.hyeeyoung.wishboard.presentation.folder.model

import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState

data class FolderTabUiModel(
    /** 서버가 이미 있는 이름이라고 알려준 이름. 입력값이 이 값과 같으면 중복 오류를 보여준다. */
    val existingFolderName: String? = null,
    val addState: WishBoardState<Unit> = WishBoardState.Idle,
    val updateState: WishBoardState<Unit> = WishBoardState.Idle,
    val deleteState: WishBoardState<Unit> = WishBoardState.Idle,
)
