package com.hyeeyoung.wishboard.presentation.paywall

import androidx.lifecycle.ViewModel
import com.hyeeyoung.wishboard.data.local.WishBoardPreference
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SubscriptionNoticeViewModel @Inject constructor(
    private val localStorage: WishBoardPreference,
) : ViewModel() {
    /** 문의하기 메일에 첨부하기 위해 프리퍼런스에 저장된 사용자 이메일을 반환한다. */
    fun getUserEmail(): String = localStorage.userInfo.email
}
