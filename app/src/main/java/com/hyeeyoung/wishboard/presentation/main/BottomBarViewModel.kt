package com.hyeeyoung.wishboard.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hyeeyoung.wishboard.domain.usecase.user.ObserveUserInfoUseCase
import com.hyeeyoung.wishboard.domain.usecase.user.RefreshUserInfoIfStaleUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BottomBarViewModel @Inject constructor(
    observeUserInfoUseCase: ObserveUserInfoUseCase,
    private val refreshUserInfoIfStaleUseCase: RefreshUserInfoIfStaleUseCase,
) : ViewModel() {
    /** MY 탭에 보여줄 프로필 이미지. 없으면 null이며 이때는 기본 아이콘을 보여준다. */
    val profileImageUrl = observeUserInfoUseCase()
        .map { userInfo -> userInfo?.profileImage?.takeIf { it.isNotBlank() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** 캐시가 만료됐을 때만 서버를 호출한다. 실패해도 탭 바는 기존 값을 그대로 보여주면 되므로 따로 알리지 않는다. */
    fun refreshProfileIfStale() {
        viewModelScope.launch { refreshUserInfoIfStaleUseCase() }
    }
}
