package com.hyeeyoung.wishboard.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryProductDetailsResult
import com.android.billingclient.api.QueryPurchasesParams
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

    /** 이 기기의 Play 계정이 보유한 구독 구매 목록 */
    suspend fun querySubscriptionPurchases(): Pair<BillingResult, List<Purchase>> {
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()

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

    fun close() {
        client.endConnection()
    }
}
