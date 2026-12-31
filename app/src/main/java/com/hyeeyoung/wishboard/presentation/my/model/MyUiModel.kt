package com.hyeeyoung.wishboard.presentation.my.model

import android.net.Uri
import androidx.compose.ui.text.input.TextFieldValue
import com.hyeeyoung.wishboard.domain.model.user.UserInfo
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState

data class MyUiModel(
    val userInfo: UserInfo = UserInfo(),
    /** 구독 상태를 받기 전에는 어떤 이름으로 보여줄지 알 수 없어 null */
    val plusMenu: PlusMenu? = null,
    val plusBadge: PlusBadge? = null,
    val nicknameInput: TextFieldValue = TextFieldValue(),
    val imageUriInput: Uri? = null,
    val passwordInput: String = "",
    val rePasswordInput: String = "",
    val isValidPassword: Boolean? = null,
    val existingNickname: String? = null,
    val accessToken: String = "",
    val isRefreshing: Boolean = false,
    val fetchProfileState: WishBoardState<Unit> = WishBoardState.Idle,
    val updateProfileState: WishBoardState<Unit> = WishBoardState.Idle,
    val updatePasswordState: WishBoardState<Unit> = WishBoardState.Idle,
)
