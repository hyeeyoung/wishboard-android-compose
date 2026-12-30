package com.hyeeyoung.wishboard.presentation.debug.subscription

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.FeatureType
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.InAppMessageResult
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.SubscriptionManagementActionFlowParams.SubscriptionManagementAction
import com.android.billingclient.api.UnfetchedProduct
import com.hyeeyoung.wishboard.core.extension.onFailure
import com.hyeeyoung.wishboard.data.billing.PurchaseUpdate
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
import org.json.JSONObject
import java.time.Instant
import java.time.LocalTime
import java.time.Period
import java.time.ZoneId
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

/** 테스트 화면의 버튼 하나에 해당하는 동작. [isPrimary]면 주요 동작으로 강조해 보여준다. */
enum class SubscriptionTestAction(val label: String, val isPrimary: Boolean = false) {
    VERIFY("구매 확인 (결제·복원 공통) — POST verify", isPrimary = true),
    ACKNOWLEDGE("구매 확인 처리 (acknowledge) — 수동"),
    SERVER_STATUS("서버 구독 상태 조회 — GET /user", isPrimary = true),
    LOCAL_ENTITLEMENT("현재 구독 권한 (로컬)"),
    STATUS_DETAIL("구독 상태 상세 (자동 갱신·정지·변경 예약)"),
    LATEST_PURCHASE("최신 거래 조회"),
    ALL_PURCHASES("전체 거래 내역"),
    STORE_INFO("앱·스토어 정보 (설치 출처·결제 국가)"),
    OPEN_MANAGEMENT("구독 관리 열기 (Play 구독 센터)"),
    CANCEL_FLOW("앱 안에서 해지 — CANCEL"),
    RESTORE_FLOW("앱 안에서 해지 철회 — RESTORE"),
    IN_APP_MESSAGES("결제 문제 안내 띄우기 (In-App Messaging)"),
    REFUND("환불 요청 (Play 주문 내역 열기)"),
    COPY_RAW("구매 원본 JSON·서명 클립보드 복사"),
    SHOW_RAW("구매 원본 JSON 펼쳐 보기"),
}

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
    @ApplicationContext private val context: Context,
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
                    log("✅ 서버 검증 완료\n${membership.describe()}")
                }
                .onFailure { exception, errorCode, errorBody ->
                    val reason = errorBody ?: exception.message.orEmpty()
                    log("❌ 서버 검증 실패 — ${errorCode ?: exception.javaClass.simpleName} $reason")
                }
        }
    }

    fun onAction(action: SubscriptionTestAction, activity: Activity?) {
        viewModelScope.launch {
            logDivider()
            log("▶ ${action.label}")
            val startedAt = System.currentTimeMillis()

            when (action) {
                SubscriptionTestAction.VERIFY -> verifyOwnedPurchases()
                SubscriptionTestAction.ACKNOWLEDGE -> acknowledgePurchases()
                SubscriptionTestAction.SERVER_STATUS -> fetchServerMembership()
                SubscriptionTestAction.LOCAL_ENTITLEMENT -> if (ensureConnected()) querySubscriptionStatus()
                SubscriptionTestAction.STATUS_DETAIL -> logStatusDetail()
                SubscriptionTestAction.LATEST_PURCHASE -> logLatestPurchase()
                SubscriptionTestAction.ALL_PURCHASES -> logAllPurchases()
                SubscriptionTestAction.STORE_INFO -> logStoreInfo()
                SubscriptionTestAction.OPEN_MANAGEMENT -> openManagement(activity)
                SubscriptionTestAction.CANCEL_FLOW ->
                    launchManagementAction(activity, SubscriptionManagementAction.CANCEL)
                SubscriptionTestAction.RESTORE_FLOW ->
                    launchManagementAction(activity, SubscriptionManagementAction.RESTORE)
                SubscriptionTestAction.IN_APP_MESSAGES -> showInAppMessages(activity)
                SubscriptionTestAction.REFUND -> openRefund(activity)
                SubscriptionTestAction.COPY_RAW -> copyRawPurchase()
                SubscriptionTestAction.SHOW_RAW -> logRawPurchase()
            }
            logElapsed(startedAt)
        }
    }

    /** 보유한 구독을 조회만 한다. 화면 상태는 바꾸지 않는다. @return 조회 실패 시 null */
    private suspend fun queryPurchases(includeSuspended: Boolean = false): List<Purchase>? {
        if (!ensureConnected()) return null

        val (result, purchases) = billingClient.querySubscriptionPurchases(includeSuspended = includeSuspended)
        if (!result.isOk) {
            log("❌ 구매 조회 실패 — ${result.describe()}")
            return null
        }
        if (purchases.isEmpty()) log("보유한 구독 구매가 없습니다.")
        return purchases
    }

    private suspend fun verifyOwnedPurchases() {
        val purchases = queryPurchases()?.takeIf { it.isNotEmpty() } ?: return
        verifyPurchases(purchases)
        querySubscriptionStatus()
    }

    /** 서버 verify 없이 앱에서 직접 구매 확인(acknowledge)한다. iOS의 거래 완료 처리(finish)에 대응한다. */
    private suspend fun acknowledgePurchases() {
        val purchases = queryPurchases()?.takeIf { it.isNotEmpty() } ?: return
        val targets = purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isAcknowledged }
        if (targets.isEmpty()) {
            log("확인이 필요한 구매가 없습니다. (이미 모두 acknowledged)")
            return
        }

        targets.forEach { purchase ->
            val result = billingClient.acknowledge(purchase.purchaseToken)
            val mark = if (result.isOk) "✅" else "❌"
            log("$mark acknowledge ${purchase.products.joinToString()} — ${result.describe()}")
        }
        querySubscriptionStatus()
    }

    private suspend fun fetchServerMembership() {
        getMembershipUseCase()
            .onSuccess { membership ->
                _uiState.update { it.copy(serverMembership = membership) }
                log("✅ 서버 구독 상태\n${membership.describe()}")
            }
            .onFailure { exception, errorCode, errorBody ->
                val reason = errorBody ?: exception.message.orEmpty()
                log("❌ 서버 구독 상태 조회 실패 — ${errorCode ?: exception.javaClass.simpleName} $reason")
            }
    }

    private suspend fun logStatusDetail() {
        val purchases = queryPurchases(includeSuspended = true)?.takeIf { it.isNotEmpty() } ?: return
        purchases.forEach { purchase ->
            val pendingUpdate = purchase.pendingPurchaseUpdate?.products?.joinToString()
            val productsAutoRenew = purchase.productsList.joinToString { "${it.productId}=${it.isAutoRenewing}" }
            val basePlanId = basePlanIdByToken.getString(purchase.purchaseToken, null)
            val actions = purchase.availableSubscriptionManagementActions.joinToString().ifEmpty { "없음" }
            log(
                """
                products    : ${purchase.products.joinToString()}
                basePlan    : ${basePlanId ?: "알 수 없음 (이 화면 밖에서 결제)"}
                state       : ${purchase.purchaseState.toPurchaseStateName()}
                autoRenew   : ${purchase.isAutoRenewing} ($productsAutoRenew)
                suspended   : ${purchase.isSuspended}
                pendingPlan : ${pendingUpdate ?: "없음"}
                acknowledged: ${purchase.isAcknowledged}
                actions     : $actions
                purchasedAt : ${purchase.purchaseTime.toDateTimeText()}
                """.trimIndent(),
            )
        }
        log("만료일·유예 기간·갱신 횟수는 Play가 앱에 주지 않습니다. 서버(GET /user)의 expiresAt 을 확인하세요.")
    }

    private suspend fun logLatestPurchase() {
        val latest = queryPurchases(includeSuspended = true)?.maxByOrNull { it.purchaseTime } ?: return
        log("purchasedAt : ${latest.purchaseTime.toDateTimeText()}")
        logPurchase(latest)
    }

    private suspend fun logAllPurchases() {
        val purchases = queryPurchases(includeSuspended = true) ?: return
        purchases.sortedByDescending { it.purchaseTime }.forEachIndexed { index, purchase ->
            log("[${index + 1}/${purchases.size}] ${purchase.purchaseTime.toDateTimeText()}")
            logPurchase(purchase)
        }
        log("Play는 현재 보유 중인 구매만 앱에 줍니다. 만료·환불된 과거 거래는 서버(Play Developer API)에서만 조회됩니다.")
    }

    /** iOS의 앱 영수증(AppTransaction)에 대응하는 정보가 없어, 설치 출처와 스토어 설정을 대신 보여준다. */
    private suspend fun logStoreInfo() {
        val packageManager = context.packageManager
        val packageInfo = packageManager.getPackageInfo(context.packageName, 0)
        val installer = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                packageManager.getInstallSourceInfo(context.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                packageManager.getInstallerPackageName(context.packageName)
            }
        }.getOrNull()
        log(
            """
            package     : ${context.packageName}
            version     : ${packageInfo.versionName} (${PackageInfoCompat.getLongVersionCode(packageInfo)})
            installer   : ${installer ?: "없음 (직접 설치)"}
            installedAt : ${packageInfo.firstInstallTime.toDateTimeText()}
            updatedAt   : ${packageInfo.lastUpdateTime.toDateTimeText()}
            """.trimIndent(),
        )

        if (!ensureConnected()) return
        val (result, config) = billingClient.getBillingConfig()
        log(if (result.isOk) "결제 국가   : ${config?.countryCode}" else "❌ 결제 국가 조회 실패 — ${result.describe()}")

        val features = listOf(
            FeatureType.SUBSCRIPTIONS,
            FeatureType.SUBSCRIPTIONS_UPDATE,
            FeatureType.IN_APP_MESSAGING,
            FeatureType.INCLUDE_SUSPENDED_SUBSCRIPTIONS,
        ).joinToString("\n") { feature ->
            "${feature.padEnd(28)}: ${billingClient.isFeatureSupported(feature).responseCode.toResponseCodeName()}"
        }
        log("지원 기능\n$features")
        log("앱 안 구독 관리 액션 : ${billingClient.getSupportedManagementActions().joinToString().ifEmpty { "없음" }}")
    }

    private suspend fun openManagement(activity: Activity?) {
        // 구독 중인 상품이 있으면 그 상품의 관리 화면으로, 없으면 구독 목록으로 간다.
        val productId = queryPurchases(includeSuspended = true)?.firstOrNull()?.products?.firstOrNull()
        val url = if (productId != null) {
            "$PLAY_SUBSCRIPTIONS_URL?sku=$productId&package=${context.packageName}"
        } else {
            PLAY_SUBSCRIPTIONS_URL
        }
        openUrl(activity, url)
    }

    private fun openRefund(activity: Activity?) {
        log("Play에는 앱에서 환불을 요청하는 API가 없습니다. 유저는 주문 내역에서, 운영자는 Play Console·서버 API로 환불합니다.")
        openUrl(activity, PLAY_ORDER_HISTORY_URL)
    }

    private fun openUrl(activity: Activity?, url: String) {
        if (activity == null) {
            log("❌ 화면을 찾지 못했습니다.")
            return
        }
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            log("열기 : $url")
        } catch (exception: ActivityNotFoundException) {
            log("❌ 열 수 있는 앱이 없습니다 — ${exception.message.orEmpty()}")
        }
    }

    private suspend fun launchManagementAction(activity: Activity?, action: SubscriptionManagementAction) {
        if (activity == null) {
            log("❌ 화면을 찾지 못했습니다.")
            return
        }
        val purchase = queryPurchases(includeSuspended = true)?.firstOrNull() ?: return
        val productId = purchase.products.firstOrNull() ?: return

        log("스토어 지원 액션 : ${billingClient.getSupportedManagementActions().joinToString().ifEmpty { "없음" }}")
        log("이 구매에서 가능 : ${purchase.availableSubscriptionManagementActions.joinToString().ifEmpty { "없음" }}")

        val result = billingClient.launchManagementAction(
            activity = activity,
            action = action,
            productId = productId,
            purchaseToken = purchase.purchaseToken,
        )
        val mark = if (result.isOk) "✅" else "❌"
        log("$mark $action 결과 — ${result.describe()}")
        if (result.isOk) querySubscriptionStatus()
    }

    private suspend fun showInAppMessages(activity: Activity?) {
        if (activity == null) {
            log("❌ 화면을 찾지 못했습니다.")
            return
        }
        if (!ensureConnected()) return

        val result = billingClient.showInAppMessages(activity) { messageResult ->
            val description = when (messageResult.responseCode) {
                InAppMessageResult.InAppMessageResponseCode.NO_ACTION_NEEDED -> "띄울 메시지 없음 (NO_ACTION_NEEDED)"
                InAppMessageResult.InAppMessageResponseCode.SUBSCRIPTION_STATUS_UPDATED ->
                    "구독 상태가 바뀜 (SUBSCRIPTION_STATUS_UPDATED) — 구매 복원으로 서버에 다시 확인시키세요."
                else -> "알 수 없는 응답 (${messageResult.responseCode})"
            }
            log("In-App Messaging 응답 — $description")
        }
        if (!result.isOk) log("❌ In-App Messaging 요청 실패 — ${result.describe()}")
    }

    /** iOS의 JWS에 대응. Play는 구매 원본 JSON과 그 서명을 준다. */
    private suspend fun copyRawPurchase() {
        val latest = queryPurchases(includeSuspended = true)?.maxByOrNull { it.purchaseTime } ?: return
        val text = "originalJson:\n${latest.originalJson}\n\nsignature:\n${latest.signature}"
        val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboardManager.setPrimaryClip(ClipData.newPlainText("purchase", text))
        log("✅ 최신 구매의 원본 JSON·서명을 복사했습니다. (${text.length}자)")
    }

    private suspend fun logRawPurchase() {
        val latest = queryPurchases(includeSuspended = true)?.maxByOrNull { it.purchaseTime } ?: return
        val prettyJson = runCatching { JSONObject(latest.originalJson).toString(2) }.getOrDefault(latest.originalJson)
        log("originalJson\n$prettyJson")
        log("signature\n${latest.signature}")
        log("서버는 purchaseToken 과 productId 만 받습니다. 위 값은 대조용입니다.")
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
            suspended   : ${purchase.isSuspended}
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
        private const val PLAY_SUBSCRIPTIONS_URL = "https://play.google.com/store/account/subscriptions"
        private const val PLAY_ORDER_HISTORY_URL = "https://play.google.com/store/account/orderhistory"
        private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss")
    }
}

private val BillingResult.isOk: Boolean get() = responseCode == BillingResponseCode.OK

private fun BillingResult.describe(): String {
    val message = debugMessage.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
    return "${responseCode.toResponseCodeName()}($responseCode)$message"
}

private fun Membership.describe(): String =
    """
    plan        : $plan
    expiresAt   : ${expiresAt ?: "없음"}
    freeTrial   : $isFreeTrial
    store       : ${store ?: "없음"}
    accountToken: $appAccountToken
    """.trimIndent()

private val DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

private fun Long.toDateTimeText(): String =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(DATE_TIME_FORMATTER)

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
