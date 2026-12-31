package com.hyeeyoung.wishboard.presentation.debug.subscription

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.hyeeyoung.wishboard.designsystem.component.button.WishBoardWideButton
import com.hyeeyoung.wishboard.designsystem.component.divider.WishBoardThickDivider
import com.hyeeyoung.wishboard.designsystem.component.textfield.WishBoardTextField
import com.hyeeyoung.wishboard.designsystem.component.topbar.WishBoardTopBar
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.domain.model.user.Membership
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardTopBarModel
import com.hyeeyoung.wishboard.presentation.util.extension.rippleClickable
import com.hyeeyoung.wishboard.presentation.util.extension.safePopBackStack

/** 디버그 빌드 전용. Play 구독 상품을 불러와 실제 결제 창까지 띄워보는 테스트 화면. */
@Composable
fun SubscriptionTestScreen(
    navController: NavController,
    viewModel: SubscriptionTestViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()

    SubscriptionTestScreen(
        uiState = uiState,
        onClickBack = { navController.safePopBackStack() },
        onProductIdsChange = viewModel::onProductIdsChange,
        onClickFetchProducts = viewModel::fetchProducts,
        onClickOption = { option -> activity?.let { viewModel.purchase(activity = it, option = option) } },
        onClickRestore = viewModel::restorePurchases,
        onClickAction = { action -> viewModel.onAction(action = action, activity = activity) },
        onClickRefreshStatus = viewModel::refreshSubscriptionStatus,
        onClickClearLogs = viewModel::clearLogs,
    )
}

@Composable
fun SubscriptionTestScreen(
    uiState: SubscriptionTestUiState,
    onClickBack: () -> Unit,
    onProductIdsChange: (String) -> Unit,
    onClickFetchProducts: () -> Unit,
    onClickOption: (SubscriptionOption) -> Unit,
    onClickRestore: () -> Unit,
    onClickAction: (SubscriptionTestAction) -> Unit,
    onClickRefreshStatus: () -> Unit,
    onClickClearLogs: () -> Unit,
) {
    Scaffold(
        topBar = {
            WishBoardTopBar(
                topBarModel = WishBoardTopBarModel(title = "구독 결제 테스트", onClickStartIcon = onClickBack),
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(WishBoardTheme.colors.white)
                .padding(top = paddingValues.calculateTopPadding()),
        ) {
            StatusBanner(uiState = uiState, onClickRefresh = onClickRefreshStatus)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Section(
                    step = 1,
                    title = "상품 불러오기",
                    description = "Play Console에 등록한 구독 상품 ID를 쉼표로 구분해 입력하세요. 상품이 0개면 결제 자체가 불가능합니다.",
                ) {
                    WishBoardTextField(
                        input = uiState.productIdsInput,
                        placeholder = "구독 상품 ID",
                        onTextChange = onProductIdsChange,
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    WishBoardWideButton(
                        state = uiState.fetchState,
                        enabled = uiState.fetchState != WishBoardState.Loading,
                        onClick = onClickFetchProducts,
                        text = "구독 상품 정보 불러오기",
                    )
                }

                WishBoardThickDivider()

                Section(
                    step = 2,
                    title = "결제",
                    description = "옵션을 누르면 Play 결제 창이 뜨고, 결제가 끝나면 서버에 구매 확인(verify)을 요청합니다. " +
                        "구독 중에 다른 옵션을 누르면 요금제 변경으로 요청합니다.",
                ) {
                    if (uiState.options.isEmpty()) {
                        EmptyOptions(isLoading = uiState.fetchState == WishBoardState.Loading)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.options.forEach { option ->
                                OptionItem(
                                    option = option,
                                    isSubscribed = option.basePlanId in uiState.subscribedBasePlanIds,
                                    onClick = { onClickOption(option) },
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.size(12.dp))
                    ActionList(
                        actions = listOf(SubscriptionTestAction.VERIFY, SubscriptionTestAction.ACKNOWLEDGE),
                        onClickAction = onClickAction,
                    )
                }

                WishBoardThickDivider()

                Section(
                    step = 3,
                    title = "상태 조회",
                    description = "서버 구독 상태는 GET /user 응답의 membership 필드입니다. " +
                        "나머지는 Play가 이 기기에 알려주는 값이라 만료일·유예 기간은 나오지 않습니다.",
                ) {
                    ActionList(
                        actions = listOf(
                            SubscriptionTestAction.SERVER_STATUS,
                            SubscriptionTestAction.LOCAL_ENTITLEMENT,
                            SubscriptionTestAction.STATUS_DETAIL,
                            SubscriptionTestAction.LATEST_PURCHASE,
                            SubscriptionTestAction.ALL_PURCHASES,
                            SubscriptionTestAction.STORE_INFO,
                        ),
                        onClickAction = onClickAction,
                    )
                }

                WishBoardThickDivider()

                Section(
                    step = 4,
                    title = "복원 · 해지 · 환불",
                    description = "복원용 API는 따로 없습니다. 보유한 구독을 결제 때와 같은 verify 로 보냅니다. " +
                        "해지해도 남은 기간까지는 구독이 유지됩니다.",
                ) {
                    WishBoardWideButton(
                        state = uiState.restoreState,
                        enabled = uiState.restoreState != WishBoardState.Loading,
                        onClick = onClickRestore,
                        text = "구매 복원 — POST verify",
                        isGreen = false,
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    ActionList(
                        actions = listOf(
                            SubscriptionTestAction.OPEN_MANAGEMENT,
                            SubscriptionTestAction.CANCEL_FLOW,
                            SubscriptionTestAction.RESTORE_FLOW,
                            SubscriptionTestAction.IN_APP_MESSAGES,
                            SubscriptionTestAction.REFUND,
                        ),
                        onClickAction = onClickAction,
                    )
                }

                WishBoardThickDivider()

                Section(
                    step = 5,
                    title = "구매 원본 데이터",
                    description = "서버는 purchaseToken 과 productId 만 받습니다. 아래는 값 대조용 디버그 기능입니다.",
                ) {
                    ActionList(
                        actions = listOf(SubscriptionTestAction.COPY_RAW, SubscriptionTestAction.SHOW_RAW),
                        onClickAction = onClickAction,
                    )
                }
            }

            LogPanel(logs = uiState.logs, onClickClear = onClickClearLogs)
        }
    }
}

@Composable
private fun StatusBanner(uiState: SubscriptionTestUiState, onClickRefresh: () -> Unit) {
    val subscriptionStatus = when {
        uiState.subscribedProductIds == null -> "조회 전"
        uiState.subscribedProductIds.isEmpty() -> "미구독"
        else -> "구독 중"
    }
    val serverStatus = uiState.serverMembership
        ?.let { membership ->
            listOfNotNull(membership.plan, membership.expiresAt?.let { "만료 $it" }).joinToString(" · ")
        }
        ?: "조회 전"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(WishBoardTheme.colors.gray50)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = "상품 ${uiState.productCount}개 · 기기: $subscriptionStatus · 서버: $serverStatus",
            style = WishBoardTheme.typography.suitB3,
            color = WishBoardTheme.colors.gray600,
        )
        TextAction(text = "새로고침", onClick = onClickRefresh)
    }
}

@Composable
private fun Section(step: Int, title: String, description: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(color = WishBoardTheme.colors.green500, shape = CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = step.toString(),
                    style = WishBoardTheme.typography.montserratB1.copy(fontSize = 12.sp),
                    color = WishBoardTheme.colors.gray700,
                )
            }
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = title,
                style = WishBoardTheme.typography.suitH3,
                color = WishBoardTheme.colors.gray700,
            )
        }

        Text(
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
            text = description,
            style = WishBoardTheme.typography.suitD3M,
            color = WishBoardTheme.colors.gray300,
        )

        content()
    }
}

@Composable
private fun OptionItem(option: SubscriptionOption, isSubscribed: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isSubscribed) WishBoardTheme.colors.green200 else WishBoardTheme.colors.white)
            .border(
                width = 1.dp,
                color = if (isSubscribed) WishBoardTheme.colors.green700 else WishBoardTheme.colors.gray100,
                shape = shape,
            )
            .rippleClickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    modifier = Modifier.weight(1f, fill = false),
                    text = option.productName,
                    style = WishBoardTheme.typography.suitH4,
                    color = WishBoardTheme.colors.gray700,
                )
                if (isSubscribed) Badge(text = "구독 중")
                if (option.offerId != null) Badge(text = "오퍼")
            }
            Text(
                modifier = Modifier.padding(top = 6.dp),
                text = listOfNotNull(option.productId, option.basePlanId, option.offerId).joinToString(" · "),
                style = WishBoardTheme.typography.suitD3M,
                color = WishBoardTheme.colors.gray300,
            )
            if (option.pricingPhasesLabel != null) {
                Text(
                    text = option.pricingPhasesLabel,
                    style = WishBoardTheme.typography.suitD3M,
                    color = WishBoardTheme.colors.gray600,
                )
            }
        }

        Column(modifier = Modifier.padding(start = 12.dp), horizontalAlignment = Alignment.End) {
            Text(
                text = option.formattedPrice,
                style = WishBoardTheme.typography.suitH3,
                color = WishBoardTheme.colors.gray700,
            )
            Text(
                modifier = Modifier.padding(top = 4.dp),
                text = "/ ${option.periodLabel}",
                style = WishBoardTheme.typography.suitD3,
                color = WishBoardTheme.colors.gray300,
            )
        }
    }
}

@Composable
private fun ActionList(actions: List<SubscriptionTestAction>, onClickAction: (SubscriptionTestAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        actions.forEach { action ->
            ActionItem(action = action, onClick = { onClickAction(action) })
        }
    }
}

@Composable
private fun ActionItem(action: SubscriptionTestAction, onClick: () -> Unit) {
    val backgroundColor = if (action.isPrimary) WishBoardTheme.colors.green500 else WishBoardTheme.colors.gray50

    Text(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .rippleClickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        text = action.label,
        style = WishBoardTheme.typography.suitB3,
        color = WishBoardTheme.colors.gray700,
    )
}

@Composable
private fun Badge(text: String) {
    Text(
        modifier = Modifier
            .background(color = WishBoardTheme.colors.gray700, shape = RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        text = text,
        style = WishBoardTheme.typography.suitH6,
        color = WishBoardTheme.colors.green500,
    )
}

@Composable
private fun EmptyOptions(isLoading: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = WishBoardTheme.colors.gray50, shape = RoundedCornerShape(12.dp))
            .padding(vertical = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (isLoading) "상품을 불러오는 중이에요" else "불러온 구독 상품이 없어요",
            style = WishBoardTheme.typography.suitD2,
            color = WishBoardTheme.colors.gray200,
        )
    }
}

@Composable
private fun LogPanel(logs: List<String>, onClickClear: () -> Unit) {
    val clipboardManager = LocalClipboardManager.current
    val listState = rememberLazyListState()
    var isExpanded by rememberSaveable { mutableStateOf(true) }

    // 새 로그가 쌓이면 항상 마지막 줄이 보이도록 한다.
    LaunchedEffect(logs.size, isExpanded) {
        if (isExpanded && logs.isNotEmpty()) listState.scrollToItem(logs.lastIndex)
    }

    Column(modifier = Modifier.background(WishBoardTheme.colors.gray700)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = "로그",
                style = WishBoardTheme.typography.suitH4,
                color = WishBoardTheme.colors.white,
            )
            TextAction(text = if (isExpanded) "접기" else "펼치기", isDark = true) { isExpanded = !isExpanded }
            TextAction(text = "지우기", isDark = true, onClick = onClickClear)
            TextAction(text = "복사", isDark = true) {
                clipboardManager.setText(AnnotatedString(logs.joinToString("\n")))
            }
        }

        if (isExpanded) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            ) {
                if (logs.isEmpty()) {
                    item { LogLine(text = "아직 로그가 없어요") }
                }
                items(logs) { log -> LogLine(text = log) }
            }
        }
    }
}

@Composable
private fun LogLine(text: String) {
    Text(
        text = text,
        style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 16.sp),
        color = when {
            text.contains("❌") -> WishBoardTheme.colors.pink700
            text.contains("✅") -> WishBoardTheme.colors.green500
            text == SubscriptionTestViewModel.LOG_DIVIDER -> WishBoardTheme.colors.gray300
            else -> WishBoardTheme.colors.gray100
        },
    )
}

@Composable
private fun TextAction(text: String, isDark: Boolean = false, onClick: () -> Unit) {
    Text(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .rippleClickable(debounceIntervalMillis = 0L) { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        text = text,
        style = WishBoardTheme.typography.suitB4,
        color = if (isDark) WishBoardTheme.colors.gray150 else WishBoardTheme.colors.gray600,
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Preview
@Composable
private fun PreviewSubscriptionTestScreen() {
    SubscriptionTestScreen(
        uiState = SubscriptionTestUiState(
            options = listOf(
                SubscriptionOption(
                    productId = "wishboard.membership.plus.monthly",
                    productName = "위시보드 플러스 (1개월)",
                    basePlanId = "monthly",
                    offerId = null,
                    offerToken = "",
                    formattedPrice = "₩1,900",
                    periodLabel = "1개월",
                    pricingPhasesLabel = null,
                ),
                SubscriptionOption(
                    productId = "wishboard.membership.plus.yearly",
                    productName = "위시보드 플러스 (1년)",
                    basePlanId = "yearly",
                    offerId = "first-week-free",
                    offerToken = "",
                    formattedPrice = "₩19,000",
                    periodLabel = "1년",
                    pricingPhasesLabel = "무료 / 1주 → ₩19,000 / 1년",
                ),
            ),
            fetchState = WishBoardState.Success(Unit),
            subscribedProductIds = listOf("wishboard.membership.plus.monthly"),
            subscribedBasePlanIds = setOf("monthly"),
            serverMembership = Membership(
                plan = "PLUS",
                expiresAt = "2027-01-24 21:37:32",
                isFreeTrial = false,
                store = "GOOGLE",
                appAccountToken = "77697368-626f-8001-8000-000000000001",
            ),
            logs = listOf(
                "[21:37:32] ▶ 구독 상품 조회 — wishboard.membership.plus.monthly",
                "[21:37:32] ✅ 상품 2개 · 옵션 2개 확인",
                "[21:37:32] ⏱ 0.72초",
                SubscriptionTestViewModel.LOG_DIVIDER,
                "[21:37:40] ❌ 결제 실패 — ITEM_ALREADY_OWNED(7)",
            ),
        ),
        onClickBack = {},
        onProductIdsChange = {},
        onClickFetchProducts = {},
        onClickOption = {},
        onClickRestore = {},
        onClickAction = {},
        onClickRefreshStatus = {},
        onClickClearLogs = {},
    )
}
