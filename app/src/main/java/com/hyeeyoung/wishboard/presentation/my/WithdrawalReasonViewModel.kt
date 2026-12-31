package com.hyeeyoung.wishboard.presentation.my

import android.app.Activity
import androidx.lifecycle.viewModelScope
import com.android.billingclient.api.Purchase
import com.hyeeyoung.wishboard.core.extension.onFailure
import com.hyeeyoung.wishboard.data.billing.SubscriptionCanceller
import com.hyeeyoung.wishboard.data.billing.WishBoardBillingClient
import com.hyeeyoung.wishboard.domain.model.user.WithdrawalReason
import com.hyeeyoung.wishboard.domain.usecase.user.DeleteUserAccountUseCase
import com.hyeeyoung.wishboard.domain.usecase.user.GetMembershipUseCase
import com.hyeeyoung.wishboard.domain.usecase.user.GetWithdrawalReasonsUseCase
import com.hyeeyoung.wishboard.domain.usecase.user.SubmitWithdrawalFeedbackUseCase
import com.hyeeyoung.wishboard.domain.usecase.user.VerifyMembershipUseCase
import com.hyeeyoung.wishboard.presentation.common.BaseViewModel
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState
import com.hyeeyoung.wishboard.presentation.sign.model.snackbar.SnackbarMessage
import com.hyeeyoung.wishboard.presentation.util.extension.graphemeLength
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WithdrawalReasonUiState(
    val reasons: List<WithdrawalReason> = emptyList(),
    val fetchReasonsState: WishBoardState<Unit> = WishBoardState.Loading,
    val selectedReason: WithdrawalReason? = null,
    val etcText: String = "",
    val deleteAccountState: WishBoardState<Unit> = WishBoardState.Idle,
    /** 구독 중인 유저가 탈퇴하기를 눌렀을 때 띄우는 안내. 구독이 없으면 null */
    val guard: WithdrawalGuardUiModel? = null,
    val isGuardOpen: Boolean = false,
) {
    val isButtonEnabled: Boolean
        get() {
            val reason = selectedReason ?: return false
            return if (reason.detailRequired) etcText.isNotBlank() else true
        }
}

@HiltViewModel
class WithdrawalReasonViewModel @Inject constructor(
    private val getWithdrawalReasonsUseCase: GetWithdrawalReasonsUseCase,
    private val submitWithdrawalFeedbackUseCase: SubmitWithdrawalFeedbackUseCase,
    private val deleteUserAccountUseCase: DeleteUserAccountUseCase,
    private val getMembershipUseCase: GetMembershipUseCase,
    private val verifyMembershipUseCase: VerifyMembershipUseCase,
    private val billingClient: WishBoardBillingClient,
) : BaseViewModel() {
    private val _uiState = MutableStateFlow(WithdrawalReasonUiState())
    val uiState = _uiState.asStateFlow()

    private val subscriptionCanceller = SubscriptionCanceller(billingClient)

    init {
        fetchWithdrawalReasons()
    }

    private fun fetchWithdrawalReasons() {
        viewModelScope.launch {
            // 탈퇴하기를 눌렀을 때 바로 안내할 수 있도록 구독 상태를 미리 받아 둔다. 못 받으면 안내 없이 진행한다.
            val membership = async { getMembershipUseCase().getOrNull() }
            getWithdrawalReasonsUseCase().onSuccess { reasons ->
                val guard = withdrawalGuardOf(membership.await())
                _uiState.update {
                    it.copy(reasons = reasons, fetchReasonsState = WishBoardState.Success(Unit), guard = guard)
                }
            }.onFailure { exception, _, _ ->
                _uiState.update { it.copy(fetchReasonsState = WishBoardState.Failure) }
                updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
            }
        }
    }

    fun onSelectReason(reason: WithdrawalReason) {
        _uiState.update { it.copy(selectedReason = reason, etcText = "") }
    }

    fun onEtcTextChange(text: String) {
        // 화면의 글자 수 표시·입력 제한과 같은 기준(grapheme)으로 센다. length는 이모지를 2자 이상으로 세어 일찍 막힌다.
        if (text.graphemeLength() <= MAX_ETC_LENGTH) {
            _uiState.update { it.copy(etcText = text) }
        }
    }

    /** 탈퇴하기를 눌렀을 때: 구독 중이면 안내 모달을 먼저 띄우고, 아니면 바로 탈퇴한다. */
    fun requestWithdrawal(afterSuccess: () -> Unit) {
        if (!_uiState.value.isButtonEnabled) return
        if (_uiState.value.guard != null) {
            _uiState.update { it.copy(isGuardOpen = true) }
        } else {
            deleteAccount(afterSuccess)
        }
    }

    fun closeGuard() {
        _uiState.update { it.copy(isGuardOpen = false) }
    }

    /** 안내 모달에서 "그래도 탈퇴하기"를 눌렀을 때 */
    fun withdrawAnyway(afterSuccess: () -> Unit) {
        closeGuard()
        deleteAccount(afterSuccess)
    }

    /** 안내 모달에서 "구독 해지하러 가기"를 눌렀을 때: Play의 구독 해지 화면을 띄운다. */
    fun openSubscriptionManagement(activity: Activity?) {
        if (activity == null) return

        viewModelScope.launch {
            when (subscriptionCanceller.launch(activity)) {
                SubscriptionCanceller.Launch.IN_APP_CLOSED -> refreshGuard()
                SubscriptionCanceller.Launch.FAILED ->
                    updateSnackbarMessage(message = SubscriptionCanceller.OPEN_FAILURE_MESSAGE)

                SubscriptionCanceller.Launch.STORE_OPENED, null -> Unit
            }
        }
    }

    /** 스토어의 구독 관리 화면에서 돌아왔을 때 호출한다. 구독 상태를 다시 받아 안내를 바꾼다. */
    fun onResume() {
        if (!subscriptionCanceller.consumeStoreReturn()) return
        viewModelScope.launch { refreshGuard() }
    }

    private suspend fun refreshGuard() {
        // 해지했다면 서버가 바로 알 수 있도록 다시 검증시킨 뒤 구독 상태를 받는다.
        subscriptionCanceller.findCanceledPurchase()?.let { purchase -> verify(purchase) }
        val membership = getMembershipUseCase().getOrNull() ?: return
        val guard = withdrawalGuardOf(membership)
        _uiState.update { it.copy(guard = guard, isGuardOpen = it.isGuardOpen && guard != null) }
    }

    private suspend fun verify(purchase: Purchase) {
        val productId = purchase.products.firstOrNull() ?: return
        verifyMembershipUseCase(purchaseToken = purchase.purchaseToken, productId = productId)
    }

    fun deleteAccount(afterSuccess: () -> Unit) {
        if (_uiState.value.deleteAccountState is WishBoardState.Loading) return
        val reason = _uiState.value.selectedReason ?: return
        val detail = if (reason.detailRequired) _uiState.value.etcText.trim() else null
        _uiState.update { it.copy(deleteAccountState = WishBoardState.Loading) }
        viewModelScope.launch {
            submitWithdrawalFeedbackUseCase(reasonCode = reason.code, detail = detail).onFailure { exception, _, _ ->
                _uiState.update { it.copy(deleteAccountState = WishBoardState.Failure) }
                updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
            }.onSuccess {
                deleteAccountAfterFeedback(afterSuccess)
            }
        }
    }

    private suspend fun deleteAccountAfterFeedback(afterSuccess: () -> Unit) {
        deleteUserAccountUseCase().onSuccess {
            // 화면 전환 전까지 버튼 로딩 상태를 유지하기 위해 Success로 갱신하지 않는다.
            afterSuccess()
            updateSnackbarMessage("탈퇴 완료되었어요. 이용해주셔서 감사합니다!☺️")
        }.onFailure { exception, _, _ ->
            _uiState.update { it.copy(deleteAccountState = WishBoardState.Failure) }
            updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
        }
    }

    override fun onCleared() {
        billingClient.close()
        super.onCleared()
    }

    companion object {
        const val MAX_ETC_LENGTH = 200
    }
}
