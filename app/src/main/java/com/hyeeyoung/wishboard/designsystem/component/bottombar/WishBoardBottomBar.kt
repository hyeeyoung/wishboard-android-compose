package com.hyeeyoung.wishboard.designsystem.component.bottombar

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.config.GlobalState
import com.hyeeyoung.wishboard.config.navigation.screen.MainScreen
import com.hyeeyoung.wishboard.designsystem.component.divider.WishBoardDivider
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.presentation.main.BottomBarViewModel
import com.hyeeyoung.wishboard.presentation.util.extension.navigateToBottomTab
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable

@Composable
fun WishBoardBottomBar(
    navController: NavHostController = rememberNavController(),
    viewModel: BottomBarViewModel = hiltViewModel(),
    onClickAdd: () -> Unit = {},
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val profileImageUrl by viewModel.profileImageUrl.collectAsStateWithLifecycle()

    // 탭을 옮기거나 앱으로 돌아올 때마다 확인하지만, 캐시가 유효한 동안(10분)에는 서버를 호출하지 않는다.
    LifecycleResumeEffect(currentRoute) {
        viewModel.refreshProfileIfStale()
        onPauseOrDispose {}
    }
    val previousRoute by GlobalState.previousBottomBarRoute.collectAsStateWithLifecycle()

    LaunchedEffect(previousRoute) {
        if (previousRoute == currentRoute) {
            GlobalState.reselectedBottomBarRoute.value = currentRoute
            GlobalState.previousBottomBarRoute.value = null
        }
    }

    WishBoardBottomBar(
        profileImageUrl = profileImageUrl,
        isSelected = { navItem ->
            isSelectedMenu(currentRoute = currentRoute, navItem = navItem)
        },
        onSelect = { navItem ->
            if (navItem.screen.route == BottomNavItem.Add.screen.route) {
                onClickAdd()
            } else {
                GlobalState.previousBottomBarRoute.value = getSelectedScreen(currentRoute)
                navController.navigateToBottomTab(navItem.screen.route)
            }
        },
    )
}

@Composable
fun WishBoardBottomBar(
    onSelect: (BottomNavItem) -> Unit,
    isSelected: (BottomNavItem) -> Boolean,
    profileImageUrl: String? = null,
) {
    val density = LocalDensity.current
    val textMeasure = rememberTextMeasurer()
    val textStyle = WishBoardTheme.typography.montserratD1
    val wishListTabLabel = stringResource(id = BottomNavItem.WishList.label)
    val textWidth = density.run { textMeasure.measure(wishListTabLabel, textStyle).size.width.toDp() }
        .coerceAtLeast(MIN_ITEM_WIDTH)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            WishBoardDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WishBoardTheme.colors.white)
                    .padding(horizontal = 32.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BottomNavItem.entries.forEach { navItem ->
                    BottomBarIconButton(
                        textWidth = textWidth,
                        navItem = navItem,
                        profileImageUrl = profileImageUrl.takeIf { navItem == BottomNavItem.My },
                        textStyle = textStyle,
                        isSelected = isSelected(navItem),
                        onSelect = { onSelect(navItem) },
                    )
                }
            }
        }
    }
}

fun isSelectedMenu(currentRoute: String?, navItem: BottomNavItem): Boolean {
    return currentRoute == navItem.screen.getStartRouteForMainTab()
}

fun getSelectedScreen(currentRoute: String?): String? =
    when (currentRoute) {
        MainScreen.Wishlist.route -> MainScreen.Wishlist.route
        MainScreen.Folder.getStartRouteForMainTab() -> MainScreen.Folder.getStartRouteForMainTab()
        MainScreen.Upload.route -> MainScreen.Upload.route
        MainScreen.My.route -> MainScreen.My.route
        else -> null
    }

@Composable
fun BottomBarIconButton(
    textWidth: Dp,
    textStyle: TextStyle,
    navItem: BottomNavItem,
    isSelected: Boolean,
    onSelect: () -> Unit,
    profileImageUrl: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .noRippleClickable { onSelect() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ICON_LABEL_SPACING, Alignment.CenterVertically),
    ) {
        val btnColor = if (isSelected) WishBoardTheme.colors.gray700 else WishBoardTheme.colors.gray150

        // 모든 탭이 같은 24dp 프레임을 쓰고, 그 안에서 아이콘(20dp)·프로필 이미지(22dp)를 가운데에 둔다.
        Box(modifier = Modifier.size(ICON_FRAME_SIZE), contentAlignment = Alignment.Center) {
            val icon: @Composable () -> Unit = {
                Icon(
                    modifier = Modifier.size(ICON_SIZE),
                    painter = painterResource(id = navItem.icon),
                    contentDescription = null,
                    tint = btnColor,
                )
            }
            if (profileImageUrl == null) {
                icon()
            } else {
                // 프로필 이미지를 불러오는 중이거나 실패하면 기존 아이콘을 그대로 보여준다.
                SubcomposeAsyncImage(
                    model = profileImageUrl,
                    contentScale = ContentScale.Crop,
                    contentDescription = null,
                    loading = { icon() },
                    error = { icon() },
                    success = {
                        // 선택된 탭일 때만 이미지 안쪽에 선을 그린다.
                        val border = if (isSelected) {
                            Modifier.border(PROFILE_BORDER_WIDTH, WishBoardTheme.colors.black, CircleShape)
                        } else {
                            Modifier
                        }
                        SubcomposeAsyncImageContent(
                            modifier = Modifier
                                .size(PROFILE_IMAGE_SIZE)
                                .clip(CircleShape)
                                .then(border),
                        )
                    },
                )
            }
        }

        Text(
            modifier = Modifier.width(textWidth),
            text = stringResource(id = navItem.label),
            style = textStyle,
            color = btnColor,
            textAlign = TextAlign.Center,
        )
    }
}

private val ICON_FRAME_SIZE = 24.dp
private val ICON_SIZE = 20.dp
private val ICON_LABEL_SPACING = 4.dp
private val PROFILE_IMAGE_SIZE = 22.dp
private val PROFILE_BORDER_WIDTH = 1.dp
private val MIN_ITEM_WIDTH = 45.dp

enum class BottomNavItem(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    val screen: MainScreen,
) {
    WishList(R.string.nav_menu_label_wishlist, R.drawable.ic_nav_wish_list, MainScreen.Wishlist),
    Folder(R.string.nav_menu_label_folder, R.drawable.ic_nav_folder, MainScreen.Folder),
    Add(R.string.nav_menu_label_add, R.drawable.ic_nav_write, MainScreen.Upload),
    My(R.string.nav_menu_label_my, R.drawable.ic_nav_my, MainScreen.My),
}

@Preview
@Composable
fun PreviewWishBoardBottomBar() {
    WishBoardBottomBar(
        isSelected = { it == BottomNavItem.WishList },
        onSelect = {},
    )
}

@Preview
@Composable
fun PreviewWishBoardBottomBarWithProfileImage() {
    WishBoardBottomBar(
        isSelected = { it == BottomNavItem.My },
        onSelect = {},
        profileImageUrl = "https://example.com/profile.jpg",
    )
}
