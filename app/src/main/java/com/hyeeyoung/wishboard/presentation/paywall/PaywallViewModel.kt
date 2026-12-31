package com.hyeeyoung.wishboard.presentation.paywall

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.SubscriptionManagementActionFlowParams.SubscriptionManagementAction
import com.hyeeyoung.wishboard.config.navigation.screen.MainScreen
import com.hyeeyoung.wishboard.core.extension.onFailure
import com.hyeeyoung.wishboard.data.billing.PurchaseUpdate
import com.hyeeyoung.wishboard.data.billing.WishBoardBillingClient
import com.hyeeyoung.wishboard.domain.usecase.user.GetMembershipUseCase
import com.hyeeyoung.wishboard.domain.usecase.user.VerifyMembershipUseCase
import com.hyeeyoung.wishboard.domain.util.safeValueOf
import com.hyeeyoung.wishboard.presentation.common.BaseViewModel
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Period
import javax.inject.Inject
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class PaywallPlan(val label: String) {
    YEARLY("연간"),
    MONTHLY("월간"),
}

/**
 * 화면에 보여줄 요금제 하나.
 * @param price 정기 결제 가격 (무료 체험이 끝난 뒤의 가격)
 * @param freeTrialDays 무료 체험 일수. 무료 체험을 받을 수 없으면 null
 */
data class PaywallPlanOption(
    val plan: PaywallPlan,
    val price: Long,
    val freeTrialDays: Int?,
)

data class PaywallUiState(
    val entryPoint: PaywallEntryPoint = PaywallEntryPoint.UNKNOWN,
    val yearly: PaywallPlanOption = PaywallPlanOption(PaywallPlan.YEARLY, DEFAULT_YEARLY_PRICE, null),
    val monthly: PaywallPlanOption = PaywallPlanOption(PaywallPlan.MONTHLY, DEFAULT_MONTHLY_PRICE, null),
    val selectedPlan: PaywallPlan = PaywallPlan.MONTHLY,
    val purchaseState: WishBoardState<Unit> = WishBoardState.Idle,
    val restoreState: WishBoardState<Unit> = WishBoardState.Idle,
) {
    val selectedOption: PaywallPlanOption get() = if (selectedPlan == PaywallPlan.YEARLY) yearly else monthly

    /** 연간 요금제를 월 단위로 환산한 가격 */
    val yearlyPricePerMonth: Long get() = ceil(yearly.price / 12.0).toLong()

    /** 월간 요금제를 12개월 결제할 때보다 연간 요금제가 얼마나 싼지(%). 싸지 않으면 null */
    val yearlyDiscountPercent: Int?
        get() {
            val monthlyTotal = monthly.price * 12
            if (monthlyTotal <= 0 || yearly.price >= monthlyTotal) return null
            return ((1 - yearly.price.toDouble() / monthlyTotal) * 100).roundToInt()
        }

    companion object {
        // Play에서 상품 정보를 불러오기 전까지 보여주는 기본 가격
        const val DEFAULT_YEARLY_PRICE = 19_000L
        const val DEFAULT_MONTHLY_PRICE = 1_900L
    }
}

sealed interface PaywallEvent {
    /** 구독이 시작(또는 복원)되어 화면을 닫아야 한다. */
    data object Subscribed : PaywallEvent

    /** 구독 해지가 끝나 화면을 닫고 해지 완료를 알려야 한다. */
    data object SubscriptionCanceled : PaywallEvent
}

@HiltViewModel
class PaywallViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val billingClient: WishBoardBillingClient,
    private val getMembershipUseCase: GetMembershipUseCase,
    private val verifyMembershipUseCase: VerifyMembershipUseCase,
) : BaseViewModel() {
    private val _uiState = MutableStateFlow(
        PaywallUiState(
            entryPoint = savedStateHandle.get<String>(MainScreen.Paywall.ARG_ENTRY_POINT)
                ?.let { safeValueOf<PaywallEntryPoint>(it) }
                ?: PaywallEntryPoint.UNKNOWN,
        ),
    )
    val uiState = _uiState.asStateFlow()

    private val _event = Channel<PaywallEvent>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()

    /** 결제 창을 띄울 때 필요한 Play 상품 정보와 요금제별 오퍼 토큰 */
    private var productDetails: ProductDetails? = null
    private val offerTokens = mutableMapOf<PaywallPlan, String>()
    private var isCancelLaunching = false

    /** Play 스토어의 구독 관리 화면으로 나갔다가 돌아오면 해지했는지 확인해야 하는지 */
    private var isAwaitingCancelResult = false

    init {
        viewModelScope.launch {
            billingClient.purchaseUpdates.collect(::onPurchaseUpdate)
        }
        fetchPlans()
    }

    private fun fetchPlans() {
        viewModelScope.launch { loadPlans() }
    }

    /** @return 결제 창을 띄울 수 있을 만큼 상품 정보를 불러왔는지 */
    private suspend fun loadPlans(): Boolean {
        if (productDetails != null) return true
        if (!billingClient.connect().isOk) return false

        val (result, queryResult) = billingClient.querySubscriptionProducts(listOf(PRODUCT_ID))
        val details = queryResult.productDetailsList.firstOrNull { it.productId == PRODUCT_ID }
        if (!result.isOk || details == null) return false

        productDetails = details
        PaywallPlan.entries.forEach { plan ->
            val offer = details.findOffer(plan) ?: return@forEach
            val phases = offer.pricingPhases.pricingPhaseList
            val option = PaywallPlanOption(
                plan = plan,
                // 마지막 구간이 무료 체험·할인이 끝난 뒤의 정기 결제 가격이다.
                price = phases.last().priceAmountMicros / MICROS_PER_UNIT,
                freeTrialDays = phases.firstOrNull { it.priceAmountMicros == 0L }?.billingPeriod?.toDays(),
            )
            offerTokens[plan] = offer.offerToken
            _uiState.update {
                if (plan == PaywallPlan.YEARLY) it.copy(yearly = option) else it.copy(monthly = option)
            }
        }
        return true
    }

    fun selectPlan(plan: PaywallPlan) {
        _uiState.update { it.copy(selectedPlan = plan) }
    }

    fun purchase(activity: Activity?) {
        if (_uiState.value.purchaseState == WishBoardState.Loading) return

        viewModelScope.launch {
            _uiState.update { it.copy(purchaseState = WishBoardState.Loading) }

            val details = if (loadPlans()) productDetails else null
            val offerToken = offerTokens[_uiState.value.selectedPlan]
            if (activity == null || details == null || offerToken == null) {
                failPurchase(message = "상품 정보를 불러오지 못했어요.\n잠시후 다시 시도해주세요")
                return@launch
            }

            // 이미 구독 중이면 기존 구매 토큰을 넘겨야 Play가 신규 구매가 아닌 요금제 변경으로 처리한다.
            val oldPurchase = billingClient.querySubscriptionPurchases().second
                .firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            // 서버가 어느 계정의 결제인지 알 수 있도록 유저별 UUID를 함께 넘긴다.
            val appAccountToken = getMembershipUseCase().getOrNull()?.appAccountToken?.takeIf { it.isNotBlank() }

            val result = billingClient.launchSubscriptionFlow(
                activity = activity,
                productDetails = details,
                offerToken = offerToken,
                obfuscatedAccountId = appAccountToken,
                oldPurchaseToken = oldPurchase?.purchaseToken,
            )
            // 결제 창이 뜨면 결과는 purchaseUpdates로 온다.
            if (!result.isOk) failPurchase(message = PURCHASE_FAILURE_MESSAGE)
        }
    }

    private suspend fun onPurchaseUpdate(update: PurchaseUpdate) {
        when (update.result.responseCode) {
            BillingResponseCode.OK -> {
                if (verifyPurchases(update.purchases)) {
                    _uiState.update { it.copy(purchaseState = WishBoardState.Idle) }
                    _event.send(PaywallEvent.Subscribed)
                } else {
                    failPurchase(message = "결제를 확인하지 못했어요.\n구매 복원을 시도해주세요")
                }
            }

            BillingResponseCode.USER_CANCELED -> _uiState.update { it.copy(purchaseState = WishBoardState.Idle) }
            else -> failPurchase(message = PURCHASE_FAILURE_MESSAGE)
        }
    }

    /** 구매 복원: 이 기기 Play 계정이 보유한 구독을 다시 서버에 검증시킨다. */
    fun restorePurchases() {
        if (_uiState.value.restoreState == WishBoardState.Loading) return

        viewModelScope.launch {
            _uiState.update { it.copy(restoreState = WishBoardState.Loading) }

            val purchases = if (billingClient.connect().isOk) {
                billingClient.querySubscriptionPurchases().takeIf { it.first.isOk }?.second
            } else {
                null
            }

            when {
                purchases == null -> updateSnackbarMessage(message = "구매 내역을 불러오지 못했어요.\n잠시후 다시 시도해주세요")
                verifyPurchases(purchases) -> _event.send(PaywallEvent.Subscribed)
                else -> updateSnackbarMessage(message = "복원할 구매 내역이 없어요")
            }

            _uiState.update { it.copy(restoreState = WishBoardState.Idle) }
        }
    }

    /**
     * 구독 해지 화면을 띄운다. Play가 앱 안 해지 화면을 지원하면 그것을, 아니면 Play 스토어의 구독 관리 화면을 연다.
     * 해지해도 이용 기간이 끝날 때까지는 유료 등급이 유지되므로 화면 상태는 바꾸지 않는다.
     */
    fun cancelSubscription(activity: Activity?) {
        if (activity == null || isCancelLaunching) return

        viewModelScope.launch {
            isCancelLaunching = true
            val purchase = if (billingClient.connect().isOk) {
                billingClient.querySubscriptionPurchases().second
                    .firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            } else {
                null
            }
            val productId = purchase?.products?.firstOrNull()
            val isInAppCancelAvailable = purchase != null &&
                SubscriptionManagementAction.CANCEL in billingClient.getSupportedManagementActions() &&
                SubscriptionManagementAction.CANCEL in purchase.availableSubscriptionManagementActions

            if (purchase != null && productId != null && isInAppCancelAvailable) {
                // 해지 화면이 닫히면 결과가 온다.
                billingClient.launchManagementAction(
                    activity = activity,
                    action = SubscriptionManagementAction.CANCEL,
                    productId = productId,
                    purchaseToken = purchase.purchaseToken,
                )
                notifyIfCanceled()
            } else if (openPlaySubscriptions(activity)) {
                // 이미 해지해 둔 구독이면 돌아왔을 때 해지 완료로 알리지 않는다.
                isAwaitingCancelResult = purchase?.isAutoRenewing == true
            }
            isCancelLaunching = false
        }
    }

    /** Play 스토어의 구독 관리 화면에서 돌아왔을 때 호출한다. 그 사이 해지했다면 해지 완료를 알린다. */
    fun onResume() {
        if (!isAwaitingCancelResult) return
        isAwaitingCancelResult = false
        viewModelScope.launch { notifyIfCanceled() }
    }

    /** 보유한 구독의 자동 갱신이 꺼졌으면(=해지했으면) 해지 완료 이벤트를 보낸다. */
    private suspend fun notifyIfCanceled() {
        if (!billingClient.connect().isOk) return
        val (result, purchases) = billingClient.querySubscriptionPurchases()
        val purchase = purchases.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        if (result.isOk && purchase != null && !purchase.isAutoRenewing) {
            _event.send(PaywallEvent.SubscriptionCanceled)
        }
    }

    /** @return 구독 관리 화면을 열었는지 */
    private fun openPlaySubscriptions(activity: Activity): Boolean {
        val uri = Uri.parse(PLAY_SUBSCRIPTIONS_URL).buildUpon()
            .appendQueryParameter("sku", PRODUCT_ID)
            .appendQueryParameter("package", activity.packageName)
            .build()
        return try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, uri))
            true
        } catch (_: ActivityNotFoundException) {
            updateSnackbarMessage(message = "구독 관리 화면을 열지 못했어요.\nPlay 스토어에서 해지해 주세요")
            false
        }
    }

    /**
     * 결제가 끝난 구매를 서버에 검증시킨다. 서버가 Play에 확인(acknowledge 포함)한 뒤 구독 상태를 돌려준다.
     * @return 검증 결과 유료 등급이 되었는지
     */
    private suspend fun verifyPurchases(purchases: List<Purchase>): Boolean {
        var isPaid = false
        purchases
            .filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            .forEach { purchase ->
                val productId = purchase.products.firstOrNull() ?: return@forEach
                verifyMembershipUseCase(purchaseToken = purchase.purchaseToken, productId = productId)
                    .onSuccess { membership -> if (membership.isPaid) isPaid = true }
                    .onFailure { _, _, _ -> }
            }
        return isPaid
    }

    private fun failPurchase(message: String) {
        _uiState.update { it.copy(purchaseState = WishBoardState.Idle) }
        updateSnackbarMessage(message = message)
    }

    override fun onCleared() {
        billingClient.close()
        super.onCleared()
    }

    companion object {
        private const val PRODUCT_ID = WishBoardBillingClient.SUBSCRIPTION_PRODUCT_ID
        private const val PLAY_SUBSCRIPTIONS_URL = "https://play.google.com/store/account/subscriptions"
        private const val MICROS_PER_UNIT = 1_000_000L
        private const val PURCHASE_FAILURE_MESSAGE = "결제를 완료하지 못했어요.\n잠시후 다시 시도해주세요"
    }
}

private val BillingResult.isOk: Boolean get() = responseCode == BillingResponseCode.OK

/**
 * 요금제에 해당하는 오퍼를 고른다. Play는 유저가 받을 수 있는 오퍼만 내려주므로,
 * 무료 체험 구간이 있는 오퍼가 있으면 그것을, 없으면 기본 오퍼를 쓴다.
 */
private fun ProductDetails.findOffer(plan: PaywallPlan): ProductDetails.SubscriptionOfferDetails? {
    val billingPeriod = when (plan) {
        PaywallPlan.YEARLY -> "P1Y"
        PaywallPlan.MONTHLY -> "P1M"
    }
    val offers = subscriptionOfferDetails.orEmpty().filter { offer ->
        offer.pricingPhases.pricingPhaseList.lastOrNull()?.billingPeriod == billingPeriod
    }
    return offers.firstOrNull { offer -> offer.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L } }
        ?: offers.firstOrNull()
}

/** ISO 8601 기간(P1W, P7D …)을 일수로 바꾼다. */
private fun String.toDays(): Int? = runCatching { Period.parse(this).days }.getOrNull()?.takeIf { it > 0 }
