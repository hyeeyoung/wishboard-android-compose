package com.hyeeyoung.wishboard.presentation.payment

import android.app.Activity
import androidx.lifecycle.viewModelScope
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.Purchase
import com.hyeeyoung.wishboard.data.billing.SubscriptionCanceller
import com.hyeeyoung.wishboard.data.billing.WishBoardBillingClient
import com.hyeeyoung.wishboard.domain.usecase.user.GetMembershipPaymentsUseCase
import com.hyeeyoung.wishboard.domain.usecase.user.GetMembershipUseCase
import com.hyeeyoung.wishboard.domain.usecase.user.VerifyMembershipUseCase
import com.hyeeyoung.wishboard.presentation.common.BaseViewModel
import com.hyeeyoung.wishboard.presentation.paywall.cancelLastDateOf
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PaymentHistoryUiState(
    val isLoading: Boolean = true,
    val userState: PaymentHistoryUserState = PaymentHistoryUserState.NOT_SUBSCRIBED,
    val subscriptionCard: SubscriptionCardUiModel? = null,
    val groups: List<PaymentHistoryGroup> = emptyList(),
    val isRestoring: Boolean = false,
    /** 결제 내역을 불러오지 못했는지. 이때는 빈 화면 안내 대신 오류 토스트만 띄운다. */
    val isLoadFailed: Boolean = false,
    /** 구독 해지 확인 바텀시트를 띄울지 */
    val isCancelSheetOpen: Boolean = false,
    /** 해지해도 Plus를 쓸 수 있는 마지막 날. 모르면 null */
    val cancelLastDate: String? = null,
) {
    /** 보여줄 구독 카드도 결제 내역도 없을 때 빈 화면을 보여준다. */
    val isEmpty: Boolean get() = !isLoading && subscriptionCard == null && groups.isEmpty()
}

@HiltViewModel
class PaymentHistoryViewModel @Inject constructor(
    private val billingClient: WishBoardBillingClient,
    private val getMembershipUseCase: GetMembershipUseCase,
    private val getMembershipPaymentsUseCase: GetMembershipPaymentsUseCase,
    private val verifyMembershipUseCase: VerifyMembershipUseCase,
) : BaseViewModel() {
    private val _uiState = MutableStateFlow(PaymentHistoryUiState())
    val uiState = _uiState.asStateFlow()

    private val subscriptionCanceller = SubscriptionCanceller(billingClient)

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() = coroutineScope {
        val membership = async { getMembershipUseCase() }
        val payments = async { getMembershipPaymentsUseCase() }

        // 구독 상태를 못 받아도 결제 내역은 보여준다.
        val currentMembership = membership.await().getOrNull()
        payments.await()
            .onSuccess { list ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLoadFailed = false,
                        userState = PaymentHistoryUserState.of(currentMembership),
                        subscriptionCard = subscriptionCardOf(currentMembership),
                        cancelLastDate = cancelLastDateOf(currentMembership?.expiresAt),
                        groups = list.groupByMonth(),
                    )
                }
            }
            .onFailure { exception ->
                _uiState.update { it.copy(isLoading = false, isLoadFailed = true) }
                updateSnackbarMessage(message = LOAD_FAILURE_MESSAGE, exception = exception)
            }
    }

    /** 구매 복원: 이 기기 Play 계정이 보유한 구독을 다시 서버에 검증시키고 내역을 새로 받는다. */
    fun restorePurchases() {
        if (_uiState.value.isRestoring) return

        viewModelScope.launch {
            _uiState.update { it.copy(isRestoring = true) }

            val purchases = findPurchases()
            when {
                purchases == null -> updateSnackbarMessage(message = "구매 내역을 불러오지 못했어요.\n잠시후 다시 시도해주세요")
                verifyPurchases(purchases) -> {
                    load()
                    updateSnackbarMessage(message = "구매 내역을 복원했어요")
                }

                else -> updateSnackbarMessage(message = "복원할 구매 내역이 없어요")
            }

            _uiState.update { it.copy(isRestoring = false) }
        }
    }

    /** 구독 해지 링크를 눌렀을 때: 해지 확인 바텀시트를 띄운다. 이용 기간은 화면에 들어올 때 서버에서 받아 둔 값을 쓴다. */
    fun openCancelSheet() {
        _uiState.update { it.copy(isCancelSheetOpen = true) }
    }

    fun closeCancelSheet() {
        _uiState.update { it.copy(isCancelSheetOpen = false) }
    }

    /** 바텀시트에서 해지를 확정했을 때: 스토어의 구독 해지 화면을 띄운다. */
    fun cancelSubscription(activity: Activity?) {
        closeCancelSheet()
        if (activity == null) return

        viewModelScope.launch {
            when (subscriptionCanceller.launch(activity)) {
                SubscriptionCanceller.Launch.IN_APP_CLOSED -> notifyIfCanceled()
                SubscriptionCanceller.Launch.FAILED ->
                    updateSnackbarMessage(message = SubscriptionCanceller.OPEN_FAILURE_MESSAGE)

                SubscriptionCanceller.Launch.STORE_OPENED, null -> Unit
            }
        }
    }

    /** Play 스토어의 구독 관리 화면에서 돌아왔을 때 호출한다. 그 사이 해지했다면 해지 완료를 알린다. */
    fun onResume() {
        if (!subscriptionCanceller.consumeStoreReturn()) return
        viewModelScope.launch { notifyIfCanceled() }
    }

    private suspend fun notifyIfCanceled() {
        val purchase = subscriptionCanceller.findCanceledPurchase() ?: return
        // 서버가 해지된 상태를 바로 알 수 있도록 다시 검증시킨 뒤, 바뀐 구독 상태로 화면을 다시 그린다.
        verifyPurchases(listOf(purchase))
        load()
        updateSnackbarMessage(message = SubscriptionCanceller.CANCELED_MESSAGE)
    }

    private suspend fun findPurchases(): List<Purchase>? {
        if (billingClient.connect().responseCode != BillingResponseCode.OK) return null
        val (result, purchases) = billingClient.querySubscriptionPurchases()
        return purchases.takeIf { result.responseCode == BillingResponseCode.OK }
    }

    /** @return 검증 결과 유료 등급이 되었는지 */
    private suspend fun verifyPurchases(purchases: List<Purchase>): Boolean {
        var isPaid = false
        purchases
            .filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            .forEach { purchase ->
                val productId = purchase.products.firstOrNull() ?: return@forEach
                verifyMembershipUseCase(purchaseToken = purchase.purchaseToken, productId = productId)
                    .onSuccess { membership -> if (membership.isPaid) isPaid = true }
            }
        return isPaid
    }

    override fun onCleared() {
        billingClient.close()
        super.onCleared()
    }

    companion object {
        const val LOAD_FAILURE_MESSAGE = "일시적인 오류가 발생했어요!\n잠시후 다시 시도해주세요"
    }
}
