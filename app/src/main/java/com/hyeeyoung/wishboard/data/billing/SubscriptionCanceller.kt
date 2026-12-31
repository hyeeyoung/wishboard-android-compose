package com.hyeeyoung.wishboard.data.billing

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.SubscriptionManagementActionFlowParams.SubscriptionManagementAction

/**
 * 구독 해지 화면을 띄우고, 유저가 실제로 해지했는지 확인한다.
 * Play가 앱 안 해지 화면을 지원하면 그것을, 아니면 Play 스토어의 구독 관리 화면을 연다.
 */
class SubscriptionCanceller(private val billingClient: WishBoardBillingClient) {
    enum class Launch {
        /** 앱 안 해지 화면이 닫혔다. 바로 [findCanceledPurchase]로 확인하면 된다. */
        IN_APP_CLOSED,

        /** Play 스토어로 나갔다. 앱으로 돌아왔을 때 [consumeStoreReturn]으로 확인한다. */
        STORE_OPENED,
        FAILED,
    }

    private var isLaunching = false

    /** Play 스토어의 구독 관리 화면으로 나갔다가 돌아오면 해지했는지 확인해야 하는지 */
    private var isAwaitingStoreReturn = false

    /** @return 해지 화면을 이미 띄우는 중이면 null */
    suspend fun launch(activity: Activity): Launch? {
        if (isLaunching) return null
        isLaunching = true
        try {
            val purchase = findActivePurchase()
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
                return Launch.IN_APP_CLOSED
            }

            if (!openPlaySubscriptions(activity)) return Launch.FAILED
            // 이미 해지해 둔 구독이면 돌아왔을 때 해지 완료로 알리지 않는다.
            isAwaitingStoreReturn = purchase?.isAutoRenewing == true
            return Launch.STORE_OPENED
        } finally {
            isLaunching = false
        }
    }

    /** 화면이 다시 보일 때 호출한다. @return Play 스토어에서 돌아온 것이라 해지 여부를 확인해야 하는지 */
    fun consumeStoreReturn(): Boolean {
        val isAwaiting = isAwaitingStoreReturn
        isAwaitingStoreReturn = false
        return isAwaiting
    }

    /** @return 보유한 구독의 자동 갱신이 꺼졌으면(=해지했으면) 그 구매, 아니면 null */
    suspend fun findCanceledPurchase(): Purchase? = findActivePurchase()?.takeIf { !it.isAutoRenewing }

    private suspend fun findActivePurchase(): Purchase? {
        if (billingClient.connect().responseCode != BillingResponseCode.OK) return null
        val (result, purchases) = billingClient.querySubscriptionPurchases()
        if (result.responseCode != BillingResponseCode.OK) return null
        return purchases.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
    }

    private fun openPlaySubscriptions(activity: Activity): Boolean {
        val uri = Uri.parse(PLAY_SUBSCRIPTIONS_URL).buildUpon()
            .appendQueryParameter("sku", WishBoardBillingClient.SUBSCRIPTION_PRODUCT_ID)
            .appendQueryParameter("package", activity.packageName)
            .build()
        return try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, uri))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    companion object {
        const val PLAY_SUBSCRIPTIONS_URL = "https://play.google.com/store/account/subscriptions"
        const val PLAY_ORDER_HISTORY_URL = "https://play.google.com/store/account/orderhistory"
        const val CANCELED_MESSAGE = "구독이 해지됐어요. 언제든 다시 시작할 수 있어요."
        const val OPEN_FAILURE_MESSAGE = "구독 관리 화면을 열지 못했어요.\nPlay 스토어에서 해지해 주세요"
    }
}
