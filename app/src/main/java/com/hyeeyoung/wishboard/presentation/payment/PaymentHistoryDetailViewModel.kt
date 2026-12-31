package com.hyeeyoung.wishboard.presentation.payment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.hyeeyoung.wishboard.config.navigation.screen.MainScreen
import com.hyeeyoung.wishboard.data.local.WishBoardPreference
import com.hyeeyoung.wishboard.domain.model.user.MembershipPaymentDetail
import com.hyeeyoung.wishboard.domain.usecase.user.GetMembershipPaymentUseCase
import com.hyeeyoung.wishboard.presentation.common.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PaymentHistoryDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getMembershipPaymentUseCase: GetMembershipPaymentUseCase,
    private val localStorage: WishBoardPreference,
) : BaseViewModel() {
    private val paymentId: Long? = savedStateHandle.get<Long>(MainScreen.PaymentHistoryDetail.ARG_PAYMENT_ID)

    /** 불러오는 중이거나 불러오지 못했으면 null */
    private val _detail = MutableStateFlow<MembershipPaymentDetail?>(null)
    val detail = _detail.asStateFlow()

    init {
        viewModelScope.launch {
            val id = paymentId ?: return@launch
            getMembershipPaymentUseCase(id)
                .onSuccess { _detail.value = it }
                .onFailure { exception ->
                    updateSnackbarMessage(
                        message = PaymentHistoryViewModel.LOAD_FAILURE_MESSAGE,
                        exception = exception,
                    )
                }
        }
    }

    /** 문의하기 메일에 첨부하기 위해 프리퍼런스에 저장된 사용자 이메일을 반환한다. */
    fun getUserEmail(): String = localStorage.userInfo.email
}
