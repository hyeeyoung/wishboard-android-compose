package com.hyeeyoung.wishboard.config.navigation.navhost

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.hyeeyoung.wishboard.config.navigation.navgraph.folderNavGraph
import com.hyeeyoung.wishboard.config.navigation.screen.MainScreen
import com.hyeeyoung.wishboard.presentation.my.screen.MyScreen
import com.hyeeyoung.wishboard.presentation.util.extension.navigateToBottomTab
import com.hyeeyoung.wishboard.presentation.wish.screen.WishListScreen

/** 바텀바가 보이는 화면 전용 네비게이션 그래프를 정의 */
@Composable
fun BottomBarNavHost(
    modifier: Modifier = Modifier,
    isFirstLaunch: Boolean,
    bottomNavController: NavHostController,
    wishNavController: NavHostController,
) {
    // 바텀탭(위시리스트/폴더/마이) 간 전환에는 애니메이션이 없어야 하므로 기본 트랜지션을 지정하지 않는다.
    // 탭 내부에서 상세 화면으로 진입하는 경우(예: 폴더 상세)는 해당 destination에서 개별적으로 트랜지션을 지정한다.
    NavHost(
        modifier = modifier,
        navController = bottomNavController,
        startDestination = MainScreen.Wishlist.route,
    ) {
        // 메인 탭
        composable(route = MainScreen.Wishlist.route) {
            WishListScreen(
                navController = wishNavController,
                isFirstLaunch = isFirstLaunch,
                onNavigateToTab = bottomNavController::navigateToBottomTab,
            )
        }

        folderNavGraph(wishNavController = wishNavController)

        composable(route = MainScreen.My.route) {
            MyScreen(navController = wishNavController)
        }
    }
}
