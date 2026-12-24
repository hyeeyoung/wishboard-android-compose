package com.hyeeyoung.wishboard.presentation.debug.subscription

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.UnfetchedProduct
import com.hyeeyoung.wishboard.data.billing.PurchaseUpdate
import com.hyeeyoung.wishboard.core.extension.onFailure
import com.hyeeyoung.wishboard.data.billing.WishBoardBillingClient
import com.hyeeyoung.wishboard.domain.model.user.Membership
import com.hyeeyoung.wishboard.domain.usecase.user.GetMembershipUseCase
import com.hyeeyoung.wishboard.domain.usecase.user.VerifyMembershipUseCase
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

/** 결제 창을 띄울 수 있는 단위. Play 구독 상품의 요금제(base plan)·오퍼 하나에 해당한다. */
data class SubscriptionOption(
    val productId: String,
    val productName: String,
    val basePlanId: String,
    val offerId: String?,
    val offerToken: String,
    /** 정기 결제 가격 (할인 구간이 끝난 뒤의 가격) */
    val formattedPrice: String,
    val periodLabel: String,
    /** 무료 체험·할인 구간이 있을 때만 값이 있다. 예) "무료 1주 → ₩1,900 / 1개월" */
    val pricingPhasesLabel: String?,
)

data class SubscriptionTestUiState(
    val productIdsInput: String = SubscriptionTestViewModel.DEFAULT_PRODUCT_IDS,
    val options: List<SubscriptionOption> = emptyList(),
    val fetchState: WishBoardState<Unit> = WishBoardState.Idle,
    /** 이 기기 Play 계정이 구독 중인 상품 ID. 아직 조회 전이면 null */
    val subscribedProductIds: List<String>? = null,
    /**
     * 구독 중인 요금제(base plan) ID. Play는 구매 정보에 상품 ID만 주고 요금제는 알려주지 않아,
     * 이 기기의 이 화면에서 결제한 구매만 채워진다.
     */
    val subscribedBasePlanIds: Set<String> = emptySet(),
    /** 서버가 verify 응답으로 내려준 구독 상태. 아직 verify 전이면 null */
    val serverMembership: Membership? = null,
    val restoreState: WishBoardState<Unit> = WishBoardState.Idle,
    val logs: List<String> = emptyList(),
) {
    val productCount: Int get() = options.distinctBy { it.productId }.size
}

@HiltViewModel
class SubscriptionTestViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val billingClient: WishBoardBillingClient,
    private val getMembershipUseCase: GetMembershipUseCase,
    private val verifyMembershipUseCase: VerifyMembershipUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SubscriptionTestUiState())
    val uiState = _uiState.asStateFlow()

    /** 결제 창을 띄울 때 원본 ProductDetails가 필요해 productId 기준으로 보관한다. */
    private val productDetailsById = mutableMapOf<String, ProductDetails>()

    /** 구매 토큰 → 결제한 요금제 ID. Play가 요금제를 알려주지 않아 결제 시점에 직접 기록해 둔다. */
    private val basePlanIdByToken = context.getSharedPreferences(PREFERENCE_NAME, Context.MODE_PRIVATE)

    /** 결제 창을 띄운 옵션. 결제 결과가 오면 어떤 요금제였는지 기록하는 데 쓴다. */
    private var launchedOption: SubscriptionOption? = null

    init {
        viewModelScope.launch {
            billingClient.purchaseUpdates.collect(::onPurchaseUpdate)
        }
        fetchProducts()
    }

    fun onProductIdsChange(input: String) {
        _uiState.update { it.copy(productIdsInput = input) }
    }

    fun fetchProducts() {
        if (_uiState.value.fetchState == WishBoardState.Loading) return

        val productIds = _uiState.value.productIdsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (productIds.isEmpty()) {
            log("❌ 상품 ID를 입력해 주세요.")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(fetchState = WishBoardState.Loading) }
            logDivider()
            log("▶ 구독 상품 조회 — ${productIds.joinToString()}")
            val startedAt = System.currentTimeMillis()

            val options = queryOptions(productIds)
            _uiState.update {
                it.copy(
                    options = options.orEmpty(),
                    fetchState = if (options == null) WishBoardState.Failure else WishBoardState.Success(Unit),
                )
            }
            if (options != null) {
                val mark = if (options.isEmpty()) "❌" else "✅"
                log("$mark 상품 ${_uiState.value.productCount}개 · 옵션 ${options.size}개 확인")
                querySubscriptionStatus()
            }
            logElapsed(startedAt)
        }
    }

    /** @return 조회 자체가 실패하면 null */
    private suspend fun queryOptions(productIds: List<String>): List<SubscriptionOption>? {
        if (!ensureConnected()) return null

        val (result, queryResult) = billingClient.querySubscriptionProducts(productIds)
        if (!result.isOk) {
            log("❌ 상품 조회 실패 — ${result.describe()}")
            return null
        }

        productDetailsById.clear()
        queryResult.productDetailsList.forEach { productDetailsById[it.productId] = it }

        val options = queryResult.productDetailsList.flatMap { it.toOptions() }
        options.forEach { option ->
            log(
                """
                id          : ${option.productId}
                name        : ${option.productName}
                basePlan    : ${option.basePlanId}
                offer       : ${option.offerId ?: "없음"}
                price       : ${option.formattedPrice}
                period      : ${option.periodLabel}
                phases      : ${option.pricingPhasesLabel ?: "없음"}
                """.trimIndent(),
            )
        }
        queryResult.unfetchedProductList.forEach { unfetched ->
            log("⚠️ 불러오지 못한 상품 — ${unfetched.productId} (${unfetched.statusCode.toUnfetchedStatusName()})")
        }
        return options
    }

    fun refreshSubscriptionStatus() {
        viewModelScope.launch {
            logDivider()
            log("▶ 구독 상태 조회")
            if (ensureConnected()) querySubscriptionStatus()
        }
    }

    /** @return 구독 중인 구매 목록. 조회 실패 시 null */
    private suspend fun querySubscriptionStatus(): List<Purchase>? {
        val (result, purchases) = billingClient.querySubscriptionPurchases()
        if (!result.isOk) {
            log("❌ 구독 상태 조회 실패 — ${result.describe()}")
            return null
        }

        _uiState.update {
            it.copy(
                subscribedProductIds = purchases.flatMap { purchase -> purchase.products },
                subscribedBasePlanIds = purchases
                    .mapNotNull { purchase -> basePlanIdByToken.getString(purchase.purchaseToken, null) }
                    .toSet(),
            )
        }
        if (purchases.isEmpty()) log("구독 상태 : 미구독") else purchases.forEach(::logPurchase)
        return purchases
    }

    fun purchase(activity: Activity, option: SubscriptionOption) {
        viewModelScope.launch {
            logDivider()
            log("▶ 구독 구매 — ${option.productId} / ${option.basePlanId}${option.offerId?.let { " / $it" }.orEmpty()}")

            if (!ensureConnected()) return@launch
            val productDetails = productDetailsById[option.productId] ?: run {
                log("❌ 상품 정보가 없습니다. 상품을 다시 불러와 주세요.")
                return@launch
            }

            // 이미 구독 중이면 기존 구매 토큰을 넘겨야 Play가 신규 구매가 아닌 요금제 변경으로 처리한다.
            val oldPurchase = querySubscriptionStatus()
                ?.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            if (oldPurchase != null) {
                log("구독 중(${oldPurchase.products.joinToString()})이라 요금제 변경으로 요청합니다.")
            }

            val appAccountToken = fetchAppAccountToken()
            launchedOption = option

            val result = billingClient.launchSubscriptionFlow(
                activity = activity,
                productDetails = productDetails,
                offerToken = option.offerToken,
                obfuscatedAccountId = appAccountToken,
                oldPurchaseToken = oldPurchase?.purchaseToken,
            )
            if (!result.isOk) log("❌ 결제 창을 띄우지 못했습니다 — ${result.describe()}")
        }
    }

    /**
     * 결제에 넣을 유저별 UUID를 서버(GET /v2/user 의 membership)에서 받아온다.
     * @return 받아오지 못하면 null. 이 경우 토큰 없이 결제하며, 구독은 처음 verify 한 계정에 귀속된다.
     */
    private suspend fun fetchAppAccountToken(): String? {
        var appAccountToken: String? = null
        getMembershipUseCase()
            .onSuccess { membership ->
                _uiState.update { it.copy(serverMembership = membership) }
                appAccountToken = membership.appAccountToken.takeIf { it.isNotBlank() }
            }
            .onFailure { exception, errorCode, errorBody ->
                val reason = errorBody ?: exception.message.orEmpty()
                log("⚠️ 서버 구독 상태 조회 실패 — ${errorCode ?: exception.javaClass.simpleName} $reason")
            }

        log(
            if (appAccountToken != null) {
                "appAccountToken : $appAccountToken (obfuscatedAccountId 로 전달)"
            } else {
                "⚠️ appAccountToken 이 없어 계정 식별값 없이 결제합니다."
            },
        )
        return appAccountToken
    }

    private suspend fun onPurchaseUpdate(update: PurchaseUpdate) {
        when (update.result.responseCode) {
            BillingResponseCode.OK -> {
                log("✅ 결제 완료 — 구매 ${update.purchases.size}건")
                update.purchases.forEach(::logPurchase)
                launchedOption?.let { option ->
                    val editor = basePlanIdByToken.edit()
                    update.purchases
                        .filter { option.productId in it.products }
                        .forEach { editor.putString(it.purchaseToken, option.basePlanId) }
                    editor.apply()
                }
                verifyPurchases(update.purchases)
                // 서버가 구매 확인(acknowledge)을 했는지 보이도록 다시 조회한다.
                querySubscriptionStatus()
            }

            BillingResponseCode.USER_CANCELED -> log("유저가 결제 창을 닫았습니다.")
            else -> log("❌ 결제 실패 — ${update.result.describe()}")
        }
    }

    /** 구매 복원: 이 기기 Play 계정이 보유한 구독을 다시 서버에 검증시킨다. */
    fun restorePurchases() {
        if (_uiState.value.restoreState == WishBoardState.Loading) return

        viewModelScope.launch {
            _uiState.update { it.copy(restoreState = WishBoardState.Loading) }
            logDivider()
            log("▶ 구매 복원")
            val startedAt = System.currentTimeMillis()

            val purchases = if (ensureConnected()) querySubscriptionStatus() else null
            when {
                purchases == null -> Unit
                purchases.isEmpty() -> log("❌ 복원할 구매가 없습니다.")
                else -> {
                    verifyPurchases(purchases)
                    querySubscriptionStatus()
                }
            }

            _uiState.update { it.copy(restoreState = WishBoardState.Idle) }
            logElapsed(startedAt)
        }
    }

    /** 결제가 끝난 구매를 서버에 검증시킨다. 서버가 Play에 확인(acknowledge 포함)한 뒤 구독 상태를 돌려준다. */
    private suspend fun verifyPurchases(purchases: List<Purchase>) {
        purchases.forEach { purchase ->
            val productId = purchase.products.firstOrNull() ?: return@forEach
            if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) {
                log("⚠️ 결제가 끝나지 않은 구매라 검증을 건너뜁니다 — $productId")
                return@forEach
            }

            log("▶ 구매 확인 — POST /v2/user/membership/verify ($productId)")
            verifyMembershipUseCase(purchaseToken = purchase.purchaseToken, productId = productId)
                .onSuccess { membership ->
                    _uiState.update { it.copy(serverMembership = membership) }
                    log(
                        """
                        ✅ 서버 검증 완료
                        plan        : ${membership.plan}
                        expiresAt   : ${membership.expiresAt ?: "없음"}
                        freeTrial   : ${membership.isFreeTrial}
                        store       : ${membership.store ?: "없음"}
                        accountToken: ${membership.appAccountToken}
                        """.trimIndent(),
                    )
                }
                .onFailure { exception, errorCode, errorBody ->
                    val reason = errorBody ?: exception.message.orEmpty()
                    log("❌ 서버 검증 실패 — ${errorCode ?: exception.javaClass.simpleName} $reason")
                }
        }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
    }

    private suspend fun ensureConnected(): Boolean {
        val result = billingClient.connect()
        if (!result.isOk) log("❌ Play 결제 서비스 연결 실패 — ${result.describe()}")
        return result.isOk
    }

    private fun logPurchase(purchase: Purchase) {
        log(
            """
            products    : ${purchase.products.joinToString()}
            state       : ${purchase.purchaseState.toPurchaseStateName()}
            orderId     : ${purchase.orderId ?: "없음"}
            autoRenew   : ${purchase.isAutoRenewing}
            acknowledged: ${purchase.isAcknowledged}
            accountId   : ${purchase.accountIdentifiers?.obfuscatedAccountId ?: "없음"}
            token       : ${purchase.purchaseToken}
            """.trimIndent(),
        )
    }

    private fun log(message: String) {
        val line = "[${LocalTime.now().format(TIME_FORMATTER)}] $message"
        _uiState.update { it.copy(logs = (it.logs + line).takeLast(MAX_LOG_COUNT)) }
    }

    private fun logDivider() {
        if (_uiState.value.logs.isNotEmpty()) _uiState.update { it.copy(logs = it.logs + LOG_DIVIDER) }
    }

    private fun logElapsed(startedAt: Long) {
        log("⏱ ${String.format(Locale.US, "%.2f", (System.currentTimeMillis() - startedAt) / 1000f)}초")
    }

    override fun onCleared() {
        billingClient.close()
        super.onCleared()
    }

    companion object {
        /**
         * Play Console에 등록한 구독 상품 ID. 화면에서 바꿔서 조회할 수 있다.
         * 월간·연간은 별도 상품이 아니라 이 상품의 기본 요금제(base plan)다.
         */
        const val DEFAULT_PRODUCT_IDS = "wishboard.membership"
        const val LOG_DIVIDER = "────────────────────────"
        private const val MAX_LOG_COUNT = 300
        private const val PREFERENCE_NAME = "debug_subscription_test"
        private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss")
    }
}

private val BillingResult.isOk: Boolean get() = responseCode == BillingResponseCode.OK

private fun BillingResult.describe(): String {
    val message = debugMessage.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
    return "${responseCode.toResponseCodeName()}($responseCode)$message"
}

private fun ProductDetails.toOptions(): List<SubscriptionOption> =
    subscriptionOfferDetails.orEmpty().mapNotNull { offer ->
        val phases = offer.pricingPhases.pricingPhaseList
        // 마지막 구간이 할인·체험이 끝난 뒤의 정기 결제 가격이다.
        val regularPhase = phases.lastOrNull() ?: return@mapNotNull null

        SubscriptionOption(
            productId = productId,
            productName = name,
            basePlanId = offer.basePlanId,
            offerId = offer.offerId,
            offerToken = offer.offerToken,
            formattedPrice = regularPhase.formattedPrice,
            periodLabel = regularPhase.billingPeriod.toPeriodLabel(),
            pricingPhasesLabel = phases.takeIf { it.size > 1 }?.joinToString(" → ") { phase ->
                val price = if (phase.priceAmountMicros == 0L) "무료" else phase.formattedPrice
                val period = phase.billingPeriod.toPeriodLabel()
                val cycle = if (phase.billingCycleCount > 1) " × ${phase.billingCycleCount}회" else ""
                "$price / $period$cycle"
            },
        )
    }

/** ISO 8601 기간(P1M, P1Y, P1W …)을 "1개월" 같은 표기로 바꾼다. */
private fun String.toPeriodLabel(): String = runCatching {
    val period = Period.parse(this)
    buildList {
        if (period.years > 0) add("${period.years}년")
        if (period.months > 0) add("${period.months}개월")
        if (period.days > 0) add(if (period.days % 7 == 0) "${period.days / 7}주" else "${period.days}일")
    }.joinToString(" ").ifEmpty { this }
}.getOrDefault(this)

private fun Int.toResponseCodeName(): String = when (this) {
    BillingResponseCode.SERVICE_TIMEOUT -> "SERVICE_TIMEOUT"
    BillingResponseCode.FEATURE_NOT_SUPPORTED -> "FEATURE_NOT_SUPPORTED"
    BillingResponseCode.SERVICE_DISCONNECTED -> "SERVICE_DISCONNECTED"
    BillingResponseCode.OK -> "OK"
    BillingResponseCode.USER_CANCELED -> "USER_CANCELED"
    BillingResponseCode.SERVICE_UNAVAILABLE -> "SERVICE_UNAVAILABLE"
    BillingResponseCode.BILLING_UNAVAILABLE -> "BILLING_UNAVAILABLE"
    BillingResponseCode.ITEM_UNAVAILABLE -> "ITEM_UNAVAILABLE"
    BillingResponseCode.DEVELOPER_ERROR -> "DEVELOPER_ERROR"
    BillingResponseCode.ERROR -> "ERROR"
    BillingResponseCode.ITEM_ALREADY_OWNED -> "ITEM_ALREADY_OWNED"
    BillingResponseCode.ITEM_NOT_OWNED -> "ITEM_NOT_OWNED"
    BillingResponseCode.NETWORK_ERROR -> "NETWORK_ERROR"
    else -> "UNKNOWN"
}

private fun Int.toUnfetchedStatusName(): String = when (this) {
    UnfetchedProduct.StatusCode.INVALID_PRODUCT_ID_FORMAT -> "INVALID_PRODUCT_ID_FORMAT"
    UnfetchedProduct.StatusCode.PRODUCT_NOT_FOUND -> "PRODUCT_NOT_FOUND"
    UnfetchedProduct.StatusCode.NO_ELIGIBLE_OFFER -> "NO_ELIGIBLE_OFFER"
    UnfetchedProduct.StatusCode.NOT_ELIGIBLE_FOR_CROSS_SELL -> "NOT_ELIGIBLE_FOR_CROSS_SELL"
    else -> "UNKNOWN"
}

private fun Int.toPurchaseStateName(): String = when (this) {
    Purchase.PurchaseState.PURCHASED -> "PURCHASED"
    Purchase.PurchaseState.PENDING -> "PENDING"
    else -> "UNSPECIFIED"
}
