package com.hyeeyoung.wishboard.config.navigation.screen

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hyeeyoung.wishboard.config.GlobalState

sealed class MainScreen(override val route: String) : Screen {
    data object Root : MainScreen(route = "mainRoot") {
        const val ARG_IS_FIRST_LAUNCH: String = "isFirstLaunch"
        val routeWithArg = "$route/{$ARG_IS_FIRST_LAUNCH}"
    }

    data object Wishlist : MainScreen(route = "wishlist")

    data object WishItemDetail : MainScreen(route = "wishItemDetail") {
        const val ARG_WISH_ITEM_ID: String = "wishItemId"
        val routeWithArg = "$route/{$ARG_WISH_ITEM_ID}"
    }

    data object Folder : MainScreen(route = "folder")

    data object FolderOrder : MainScreen(route = "folderOrder")

    data object FolderDetail : MainScreen(route = "folderDetail") {
        const val ARG_FOLDER_ID: String = "folderId"
        const val ARG_FOLDER_NAME: String = "folderName"

        /** 폴더가 속한 컬렉션명. 컬렉션에 속하지 않은 폴더면 빈 문자열 */
        const val ARG_COLLECTION_NAME: String = "collectionName"
        val routeWithArg =
            "$route/{$ARG_FOLDER_ID}/{$ARG_FOLDER_NAME}?$ARG_COLLECTION_NAME={$ARG_COLLECTION_NAME}"
    }

    data object CollectionDetail : MainScreen(route = "collectionDetail") {
        const val ARG_COLLECTION_ID: String = "collectionId"
        const val ARG_COLLECTION_NAME: String = "collectionName"
        val routeWithArg = "$route/{$ARG_COLLECTION_ID}/{$ARG_COLLECTION_NAME}"
    }

    data object FolderThumbnail : MainScreen(route = "folderThumbnail") {
        const val ARG_FOLDER_ID: String = "folderId"
        const val ARG_FOLDER_NAME: String = "folderName"

        /** 폴더 탭에서 보이던 현재 썸네일 URL. 없으면 빈 문자열 */
        const val ARG_THUMBNAIL_URL: String = "thumbnailUrl"
        val routeWithArg = "$route/{$ARG_FOLDER_ID}/{$ARG_FOLDER_NAME}?$ARG_THUMBNAIL_URL={$ARG_THUMBNAIL_URL}"
    }

    data object Upload : MainScreen(route = "upload") {
        const val ARG_ITEM_DETAIL: String = "itemDetail"
        val routeWithArg = "$route?$ARG_ITEM_DETAIL={$ARG_ITEM_DETAIL}"
    }

    data object Noti : MainScreen(route = "noti")

    data object My : MainScreen(route = "my")

    data object MyProfile : MainScreen(route = "myProfile") {
        const val ARG_USER_INFO: String = "userInfo"
        val routeWithArg = "$route/{$ARG_USER_INFO}"
    }

    data object MyPasswordChange : MainScreen(route = "myPasswordChange")

    data object MyWithdrawalReason : MainScreen(route = "myWithdrawalReason")

    data object BulkRegisterWebView : MainScreen(route = "bulkRegisterWebView")

    /** 위시보드 Plus 결제 유도 화면 */
    data object Paywall : MainScreen(route = "paywall") {
        /** 어떤 Plus 기능을 보다가 진입했는지 ([com.hyeeyoung.wishboard.presentation.paywall.PaywallEntryPoint] 이름) */
        const val ARG_ENTRY_POINT: String = "entryPoint"
        val routeWithArg = "$route?$ARG_ENTRY_POINT={$ARG_ENTRY_POINT}"

        fun routeOf(entryPoint: String) = "$route?$ARG_ENTRY_POINT=$entryPoint"
    }

    /** 위시보드 Plus 구독 유의사항 화면 */
    data object SubscriptionNotice : MainScreen(route = "subscriptionNotice")

    /** 구독 결제 내역 화면 */
    data object PaymentHistory : MainScreen(route = "paymentHistory")

    /** 결제 내역 한 건의 상세 화면 */
    data object PaymentHistoryDetail : MainScreen(route = "paymentHistoryDetail") {
        const val ARG_PAYMENT_ID: String = "paymentId"
        val routeWithArg = "$route/{$ARG_PAYMENT_ID}"

        fun routeOf(paymentId: Long) = "$route/$paymentId"
    }

    /** 디버그 빌드에서만 진입할 수 있는 구독 결제 테스트 화면 */
    data object DebugSubscriptionTest : MainScreen(route = "debugSubscriptionTest")

    data object ImageDetail : MainScreen(route = "imageDetail") {
        const val ARG_IMAGES: String = "images"
        const val ARG_INITIAL_INDEX: String = "initialIndex"
        val routeWithArg = "$route?$ARG_IMAGES={$ARG_IMAGES}&$ARG_INITIAL_INDEX={$ARG_INITIAL_INDEX}"
    }

    /** 메인 바텀바 메뉴에서 해당 메뉴의 시작 루트를 반환. 단, NavGraphBuilder.navigation() 사용 시 startDestination 경로는 파라미터 route + "start" 합성 */
    fun getStartRouteForMainTab(): String = when (this) {
        Wishlist, Upload, Noti, My -> this.route
        Folder -> this.route + "Start"
        else -> throw IllegalStateException("StartDestination이 정의되어있지 않음.")
    }

    private fun getRealRoute(): String? =
        when (this) {
            Wishlist -> Wishlist.route
            Folder -> Folder.getStartRouteForMainTab()
            FolderDetail -> FolderDetail.routeWithArg
            Upload -> Upload.route
            My -> My.route
            else -> null
        }

    @Composable
    fun ScrollToTopEffect(state: LazyGridState) {
        val route by GlobalState.reselectedBottomBarRoute.collectAsStateWithLifecycle()
        LaunchedEffect(route) {
            if (route == getRealRoute()) {
                state.animateScrollToItem(0)
                GlobalState.reselectedBottomBarRoute.value = null
            }
        }
    }

    @Composable
    fun ScrollToTopEffect(state: LazyListState) {
        val route by GlobalState.reselectedBottomBarRoute.collectAsStateWithLifecycle()
        LaunchedEffect(route) {
            if (route == getRealRoute()) {
                state.animateScrollToItem(0)
                GlobalState.reselectedBottomBarRoute.value = null
            }
        }
    }
}
