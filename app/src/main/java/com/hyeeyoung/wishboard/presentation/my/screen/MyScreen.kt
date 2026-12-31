package com.hyeeyoung.wishboard.presentation.my.screen

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.hyeeyoung.wishboard.BuildConfig
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.config.navigation.screen.MainScreen
import com.hyeeyoung.wishboard.config.navigation.screen.SignScreen
import com.hyeeyoung.wishboard.designsystem.component.WishBoardGlobalSnackbarMessage
import com.hyeeyoung.wishboard.designsystem.component.WishBoardToggleButton
import com.hyeeyoung.wishboard.designsystem.component.dialog.model.DialogData
import com.hyeeyoung.wishboard.designsystem.component.dialog.screen.WishBoardTwoButtonDialog
import com.hyeeyoung.wishboard.designsystem.component.divider.WishBoardThickDivider
import com.hyeeyoung.wishboard.designsystem.component.image.Image
import com.hyeeyoung.wishboard.designsystem.component.topbar.WishBoardMainTopBar
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.domain.model.user.UserInfo
import com.hyeeyoung.wishboard.presentation.my.MyViewModel
import com.hyeeyoung.wishboard.presentation.my.model.MyUiModel
import com.hyeeyoung.wishboard.presentation.my.model.PlusBadge
import com.hyeeyoung.wishboard.presentation.my.model.PlusMenu
import com.hyeeyoung.wishboard.presentation.paywall.PaywallEntryPoint
import com.hyeeyoung.wishboard.presentation.util.constant.WishBoardUrl
import com.hyeeyoung.wishboard.presentation.util.extension.moveToWebView
import com.hyeeyoung.wishboard.presentation.util.extension.rippleClickable
import com.hyeeyoung.wishboard.presentation.util.extension.sendMail
import com.hyeeyoung.wishboard.presentation.util.extension.toBase64Json

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyScreen(
    navController: NavHostController,
    viewModel: MyViewModel = hiltViewModel(),
) {
    val uiModel by viewModel.uiModel.collectAsStateWithLifecycle()
    val lazyListState = rememberLazyListState()

    WishBoardGlobalSnackbarMessage(snackbarChannel = viewModel.snackBarChannel)

    MainScreen.My.ScrollToTopEffect(lazyListState)

    LaunchedEffect(Unit) {
        viewModel.fetchUserInfo(isRefreshing = false)
    }

    MyScreen(
        uiModel = uiModel,
        lazyListState = lazyListState,
        navigate = { route ->
            navController.navigate(route)
        },
        updatePushState = viewModel::updatePushState,
        logout = {
            viewModel.logout {
                navController.navigate(SignScreen.Main.route) {
                    popUpTo(navController.graph.id) {
                        inclusive = true
                    }
                }
            }
        },
        moveToWebView = { title, url ->
            navController.moveToWebView(title = title, url = url)
        },
        getUserEmail = viewModel::getUserEmail,
        onRefresh = {
            viewModel.fetchUserInfo(isRefreshing = true)
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyScreen(
    uiModel: MyUiModel,
    lazyListState: LazyListState,
    navigate: (route: String) -> Unit,
    updatePushState: (Boolean) -> Unit,
    logout: () -> Unit,
    moveToWebView: (title: String?, url: String) -> Unit,
    getUserEmail: () -> String,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    var dialogData by remember { mutableStateOf<DialogData?>(null) }

    val plusMenuComponents = listOfNotNull(
        uiModel.plusMenu?.let { plusMenu ->
            MyMenuComponent.Menu(nameRes = plusMenu.nameRes, onClickMenu = {
                val entryPoint = if (plusMenu == PlusMenu.BENEFITS) {
                    PaywallEntryPoint.MY_PAGE_SUBSCRIBER
                } else {
                    PaywallEntryPoint.MY_PAGE
                }
                navigate(MainScreen.Paywall.routeOf(entryPoint.name))
            })
        },
        MyMenuComponent.Menu(nameRes = R.string.my_menu_payment_history, onClickMenu = {
            navigate(MainScreen.PaymentHistory.route)
        }),
    )

    val myMenuComponents =
        listOf(
            MyMenuComponent.Divider,
            MyMenuComponent.Menu(nameRes = R.string.my_menu_push_setting, endComponent = {
                WishBoardToggleButton(
                    selected = uiModel.userInfo.isPushAllowed ?: false,
                    onUpdate = updatePushState,
                )
            }),
            MyMenuComponent.Menu(nameRes = R.string.my_menu_change_password, onClickMenu = {
                navigate(MainScreen.MyPasswordChange.route)
            }),
            MyMenuComponent.Divider,
        ) + plusMenuComponents + listOf(
            MyMenuComponent.Divider,
            MyMenuComponent.Menu(nameRes = R.string.my_menu_bulk_register, onClickMenu = {
                navigate(MainScreen.BulkRegisterWebView.route)
            }),
            MyMenuComponent.Menu(nameRes = R.string.my_menu_manual, onClickMenu = {
                moveToWebView(WishBoardUrl.HOW_TO_USE.title, WishBoardUrl.HOW_TO_USE.url)
            }),
            MyMenuComponent.Menu(nameRes = R.string.my_menu_contact_us, onClickMenu = {
                with(context) {
                    sendMail(
                        getString(R.string.my_contact_us_email_title),
                        String.format(
                            getString(R.string.my_contact_us_email_content),
                            Build.BRAND,
                            Build.MODEL,
                            BuildConfig.VERSION_NAME,
                            Build.VERSION.SDK_INT,
                            getUserEmail(),
                        ),
                    )
                }
            }),
            MyMenuComponent.Menu(
                nameRes = R.string.my_menu_terms,
                onClickMenu = {
                    moveToWebView(WishBoardUrl.TERMS.title, WishBoardUrl.TERMS.url)
                },
            ),
            MyMenuComponent.Menu(
                nameRes = R.string.my_menu_privacy,
                onClickMenu = {
                    moveToWebView(
                        WishBoardUrl.PRIVACY_POLICY.title,
                        WishBoardUrl.PRIVACY_POLICY.url,
                    )
                },
            ),
            MyMenuComponent.Menu(
                nameRes = R.string.my_menu_open_source,
                onClickMenu = {
                    moveToWebView(WishBoardUrl.OPEN_SOURCE.title, WishBoardUrl.OPEN_SOURCE.url)
                },
            ),
            MyMenuComponent.Menu(
                nameRes = R.string.my_menu_version,
                endComponent = {
                    Text(
                        text = BuildConfig.VERSION_NAME,
                        style = WishBoardTheme.typography.montserratB1,
                        color = WishBoardTheme.colors.gray300,
                    )
                },
            ),
            MyMenuComponent.Divider,
            MyMenuComponent.Menu(
                nameRes = R.string.my_menu_logout,
                onClickMenu = { dialogData = DialogData.Logout },
            ),
            MyMenuComponent.Menu(
                nameRes = R.string.my_menu_withdraw,
                onClickMenu = {
                    navigate(MainScreen.MyWithdrawalReason.route)
                },
            ),
        ) + debugMenuComponents(navigate = navigate)

    Scaffold(
        topBar = {
            WishBoardMainTopBar(titleRes = R.string.my)
        },
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = uiModel.isRefreshing,
            onRefresh = {
                onRefresh()
            },
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(WishBoardTheme.colors.white)
                    .padding(top = paddingValues.calculateTopPadding()),
                state = lazyListState,
            ) {
                item {
                    Profile(
                        userInfo = uiModel.userInfo,
                        plusBadge = uiModel.plusBadge,
                        onClickProfileEdit = {
                            navigate("${MainScreen.MyProfile.route}/${uiModel.userInfo.toBase64Json()}")
                        },
                    )
                }

                items(myMenuComponents) { menuComponent ->
                    when (menuComponent) {
                        is MyMenuComponent.Menu -> MenuItem(menu = menuComponent)
                        is MyMenuComponent.Divider -> WishBoardThickDivider()
                    }
                }

                item { Spacer(modifier = Modifier.size(64.dp)) }
            }
        }

        WishBoardTwoButtonDialog(
            dialogData = dialogData,
            onClickConfirm = {
                when (dialogData) {
                    DialogData.Logout -> logout()
                    else -> {}
                }
            },
            onDismissRequest = {
                dialogData = null
            },
            dismissOnConfirm = dialogData is DialogData.Logout,
        )
    }
}

@Composable
fun Profile(userInfo: UserInfo, plusBadge: PlusBadge?, onClickProfileEdit: () -> Unit) {
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 34.dp, bottom = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            model = userInfo.profileImage,
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape),
            placeHolder = {
                androidx.compose.foundation.Image(
                    painter = painterResource(id = R.drawable.ic_placeholder_user_profile),
                    contentDescription = "",
                )
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp, end = 18.dp),
        ) {
            if (plusBadge != null) {
                Text(
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .background(color = WishBoardTheme.colors.gray700, shape = RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    text = stringResource(id = plusBadge.nameRes),
                    style = WishBoardTheme.typography.suitB5.copy(fontWeight = FontWeight.Bold, lineHeight = 14.sp),
                    color = WishBoardTheme.colors.white,
                )
            }

            Text(
                modifier = Modifier.fillMaxWidth(),
                text = userInfo.nickname,
                style = WishBoardTheme.typography.suitH2.copy(lineHeight = 20.sp),
                color = WishBoardTheme.colors.gray700,
            )
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                text = userInfo.email,
                style = WishBoardTheme.typography.suitB3,
                color = WishBoardTheme.colors.gray200,
            )
        }

        BadgeButton(
            onClick = { onClickProfileEdit() },
            text = stringResource(id = R.string.edit),
        )
    }
}

/** 디버그 빌드에서만 마이페이지 최하단에 노출하는 테스트용 메뉴 */
private fun debugMenuComponents(navigate: (route: String) -> Unit): List<MyMenuComponent> =
    if (BuildConfig.DEBUG) {
        listOf(
            MyMenuComponent.Divider,
            MyMenuComponent.Menu(nameRes = R.string.my_menu_debug_subscription_test, onClickMenu = {
                navigate(MainScreen.DebugSubscriptionTest.route)
            }),
        )
    } else {
        emptyList()
    }

sealed class MyMenuComponent {
    data class Menu(
        @StringRes val nameRes: Int,
        val onClickMenu: (() -> Unit)? = null,
        val endComponent: (@Composable () -> Unit)? = null,
    ) : MyMenuComponent()

    data object Divider : MyMenuComponent()
}

@Composable
fun MenuItem(menu: MyMenuComponent.Menu) {
    val enabled = menu.nameRes != R.string.my_menu_version && menu.nameRes != R.string.my_menu_push_setting

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .rippleClickable(
                enabled = enabled,
                debounceIntervalMillis = if (menu.nameRes == R.string.my_menu_contact_us) 500L else 0L,
            ) { menu.onClickMenu?.let { onclick -> onclick() } }
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(id = menu.nameRes),
            style = WishBoardTheme.typography.suitD1,
            color = WishBoardTheme.colors.gray600,
        )
        menu.endComponent?.let { endComponent -> endComponent() }
    }
}

@Composable
private fun BadgeButton(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
    text: String,
) {
    Button(
        modifier = modifier.defaultMinSize(minWidth = 1.dp, minHeight = 1.dp),
        onClick = { onClick() },
        shape = RoundedCornerShape(12.dp),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = WishBoardTheme.colors.gray100,
            contentColor = WishBoardTheme.colors.gray600,
        ),
        contentPadding = PaddingValues(vertical = 4.dp, horizontal = 10.dp),
    ) {
        Text(
            text = text,
            style = WishBoardTheme.typography.suitB3,
        )
    }
}

@Composable
@Preview
fun PreviewMyScreen() {
    MyScreen(
        uiModel = MyUiModel(
            userInfo = UserInfo(
                email = "youngjin@naver.com",
                nickname = "새침한 진주",
                isPushAllowed = true,
            ),
            plusMenu = PlusMenu.BENEFITS,
            plusBadge = PlusBadge.FREE_TRIAL,
        ),
        lazyListState = rememberLazyListState(),
        navigate = {},
        updatePushState = {},
        logout = {},
        moveToWebView = { _, _ -> },
        getUserEmail = { "wishboard@example.com" },
        onRefresh = {},
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewMyMenuItem() {
    MenuItem(
        menu = MyMenuComponent.Menu(nameRes = R.string.my_menu_push_setting, endComponent = {}),
    )
}
