package com.hyeeyoung.wishboard.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingConfig
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.GetBillingConfigParams
import com.android.billingclient.api.InAppMessageParams
import com.android.billingclient.api.InAppMessageResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryProductDetailsResult
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.SubscriptionManagementActionFlowParams
import com.android.billingclient.api.SubscriptionManagementActionFlowParams.SubscriptionManagementAction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import kotlin.coroutines.resume

/** 결제 시트가 닫힌 뒤 Play가 알려주는 구매 결과 */
data class PurchaseUpdate(val result: BillingResult, val purchases: List<Purchase>)

/**
 * Play Billing 콜백 API를 코루틴으로 감싼 래퍼.
 * 사용하는 쪽(ViewModel 등)의 생명주기가 끝날 때 반드시 [close]를 호출해야 한다.
 */
class WishBoardBillingClient @Inject constructor(@ApplicationContext context: Context) {
    private val _purchaseUpdates = MutableSharedFlow<PurchaseUpdate>(extraBufferCapacity = 8)
    val purchaseUpdates: SharedFlow<PurchaseUpdate> = _purchaseUpdates.asSharedFlow()

    private val connectMutex = Mutex()

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener { result, purchases ->
            _purchaseUpdates.tryEmit(PurchaseUpdate(result = result, purchases = purchases.orEmpty()))
        }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    /** 이미 연결되어 있으면 바로 OK를 반환한다. */
    suspend fun connect(): BillingResult = connectMutex.withLock {
        if (client.isReady) {
            return@withLock BillingResult.newBuilder().setResponseCode(BillingClient.BillingResponseCode.OK).build()
        }

        suspendCancellableCoroutine { continuation ->
            client.startConnection(
                object : BillingClientStateListener {
                    // 자동 재연결 시 다시 호출될 수 있어 최초 한 번만 resume 한다.
                    override fun onBillingSetupFinished(result: BillingResult) {
                        if (continuation.isActive) continuation.resume(result)
                    }

                    override fun onBillingServiceDisconnected() = Unit
                },
            )
        }
    }

    suspend fun querySubscriptionProducts(productIds: List<String>): Pair<BillingResult, QueryProductDetailsResult> {
        val products = productIds.map { productId ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()

        return suspendCancellableCoroutine { continuation ->
            client.queryProductDetailsAsync(params) { result, queryResult ->
                if (continuation.isActive) continuation.resume(result to queryResult)
            }
        }
    }

    /**
     * Play가 이 기기의 계정에 무료 체험 오퍼를 주는지. Play는 유저가 받을 수 있는 오퍼만 내려준다.
     * @return 연결이나 조회에 실패해 알 수 없으면 null
     */
    suspend fun isFreeTrialOffered(productId: String = SUBSCRIPTION_PRODUCT_ID): Boolean? {
        if (connect().responseCode != BillingClient.BillingResponseCode.OK) return null

        val (result, queryResult) = querySubscriptionProducts(listOf(productId))
        val details = queryResult.productDetailsList.firstOrNull { it.productId == productId }
        if (result.responseCode != BillingClient.BillingResponseCode.OK || details == null) return null

        return details.subscriptionOfferDetails.orEmpty().any { offer ->
            offer.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L }
        }
    }

    /**
     * 이 기기의 Play 계정이 보유한 구독 구매 목록
     * @param includeSuspended 결제 실패 등으로 정지된 구독까지 포함할지. Play 스토어가 지원하지 않으면 무시한다.
     */
    suspend fun querySubscriptionPurchases(includeSuspended: Boolean = false): Pair<BillingResult, List<Purchase>> {
        val canIncludeSuspended = includeSuspended &&
            isFeatureSupported(BillingClient.FeatureType.INCLUDE_SUSPENDED_SUBSCRIPTIONS).responseCode ==
            BillingClient.BillingResponseCode.OK
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .apply { if (canIncludeSuspended) includeSuspendedSubscriptions(true) }
            .build()

        return suspendCancellableCoroutine { continuation ->
            client.queryPurchasesAsync(params) { result, purchases ->
                if (continuation.isActive) continuation.resume(result to purchases)
            }
        }
    }

    /**
     * 결제 시트를 띄운다. 반환값은 시트를 띄우는 데 성공했는지이고, 실제 구매 결과는 [purchaseUpdates]로 온다.
     * @param obfuscatedAccountId 서버가 내려준 유저별 UUID(appAccountToken). Play가 구매 정보에 그대로 실어 서버에 돌려줘
     * 서버가 어느 계정의 결제인지 알 수 있다.
     * @param oldPurchaseToken 이미 구독 중일 때 기존 구매 토큰. 넘기면 신규 구매가 아닌 요금제 변경으로 처리된다.
     */
    fun launchSubscriptionFlow(
        activity: Activity,
        productDetails: ProductDetails,
        offerToken: String,
        obfuscatedAccountId: String? = null,
        oldPurchaseToken: String? = null,
    ): BillingResult {
        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .setOfferToken(offerToken)
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .apply {
                if (!obfuscatedAccountId.isNullOrBlank()) setObfuscatedAccountId(obfuscatedAccountId)
                if (oldPurchaseToken != null) {
                    setSubscriptionUpdateParams(
                        BillingFlowParams.SubscriptionUpdateParams.newBuilder()
                            .setOldPurchaseToken(oldPurchaseToken)
                            .build(),
                    )
                }
            }
            .build()

        return client.launchBillingFlow(activity, flowParams)
    }

    /** @param feature [BillingClient.FeatureType] 값 */
    fun isFeatureSupported(feature: String): BillingResult = client.isFeatureSupported(feature)

    /**
     * 구매 확인(acknowledge). 결제 후 3일 안에 하지 않으면 Play가 자동 환불한다.
     * 실제 서비스에서는 서버가 verify 과정에서 처리하므로, 이 함수는 수동 테스트용이다.
     */
    suspend fun acknowledge(purchaseToken: String): BillingResult {
        val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchaseToken).build()

        return suspendCancellableCoroutine { continuation ->
            client.acknowledgePurchase(params) { result ->
                if (continuation.isActive) continuation.resume(result)
            }
        }
    }

    /** Play 계정의 결제 국가 등 스토어 설정 */
    suspend fun getBillingConfig(): Pair<BillingResult, BillingConfig?> =
        suspendCancellableCoroutine { continuation ->
            client.getBillingConfigAsync(GetBillingConfigParams.newBuilder().build()) { result, config ->
                if (continuation.isActive) continuation.resume(result to config)
            }
        }

    /** 이 기기의 Play 스토어가 앱 안에서 띄워줄 수 있는 구독 관리 액션 */
    fun getSupportedManagementActions(): Set<SubscriptionManagementAction> =
        runCatching { client.supportedSubscriptionManagementActions }.getOrDefault(emptySet())

    /** 해지·해지 철회 같은 구독 관리 화면을 앱 안에서 띄운다. 유저가 화면을 닫으면 결과가 온다. */
    suspend fun launchManagementAction(
        activity: Activity,
        action: SubscriptionManagementAction,
        productId: String,
        purchaseToken: String,
    ): BillingResult {
        val params = SubscriptionManagementActionFlowParams.newBuilder()
            .setSubscriptionManagementAction(action)
            .setProductId(productId)
            .setPurchaseToken(purchaseToken)
            .build()

        return suspendCancellableCoroutine { continuation ->
            client.launchSubscriptionManagementActionFlow(activity, params) { response ->
                if (continuation.isActive) continuation.resume(response.billingResult)
            }
        }
    }

    /**
     * 결제 수단 문제 등 Play가 유저에게 알릴 메시지가 있으면 앱 위에 띄운다.
     * @param onResult 띄울 메시지가 없었거나, 유저가 메시지에 응답했을 때 호출된다.
     */
    fun showInAppMessages(activity: Activity, onResult: (InAppMessageResult) -> Unit): BillingResult {
        val params = InAppMessageParams.newBuilder().addAllInAppMessageCategoriesToShow().build()
        return client.showInAppMessages(activity, params) { result -> onResult(result) }
    }

    fun close() {
        client.endConnection()
    }

    companion object {
        /** Play Console에 등록한 구독 상품 ID. 월간·연간은 별도 상품이 아니라 이 상품의 기본 요금제(base plan)다. */
        const val SUBSCRIPTION_PRODUCT_ID = "wishboard.membership"
    }
}
