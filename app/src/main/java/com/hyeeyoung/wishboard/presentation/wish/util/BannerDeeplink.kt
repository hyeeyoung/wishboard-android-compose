package com.hyeeyoung.wishboard.presentation.wish.util

import com.hyeeyoung.wishboard.config.navigation.screen.Calendar
import com.hyeeyoung.wishboard.config.navigation.screen.MainScreen

/** 딥링크가 도착할 곳. 어떤 NavController로 이동해야 하는지에 따라 나뉜다. */
sealed interface DeeplinkDestination {
    /** 바텀바가 없는 일반 화면. 메인 NavController 위에 쌓는다. */
    data class Screen(val route: String) : DeeplinkDestination

    /** 바텀바의 탭. 바텀바 NavController로 전환한다. */
    data class Tab(val route: String) : DeeplinkDestination
}

/**
 * 배너 `DEEPLINK`의 `value`를 이동할 화면으로 변환한다.
 *
 * `value`는 `키` 또는 `키/인자` 형태이다. (예: `noti`, `wish-item/123`)
 * 키는 서버와 약속한 값이라 앱 내부 라우트 이름이 바뀌어도 키는 그대로 유지된다.
 *
 * 새 화면을 딥링크로 열 수 있게 하려면 [rules]에 한 줄만 추가한다.
 * 등록되지 않은 키나 잘못된 인자는 null을 반환하며, 이 경우 아무 동작도 하지 않는다.
 */
object BannerDeeplink {
    private val rules: Map<String, (args: List<String>) -> DeeplinkDestination?> = mapOf(
        // 바텀바 탭
        "wishlist" to noArgs(DeeplinkDestination.Tab(MainScreen.Wishlist.route)),
        "folder" to noArgs(DeeplinkDestination.Tab(MainScreen.Folder.route)),
        "my" to noArgs(DeeplinkDestination.Tab(MainScreen.My.route)),
        // 일반 화면
        "noti" to noArgs(DeeplinkDestination.Screen(MainScreen.Noti.route)),
        "calendar" to noArgs(DeeplinkDestination.Screen(Calendar.route)),
        "upload" to noArgs(DeeplinkDestination.Screen(MainScreen.Upload.route)),
        "bulk-register" to noArgs(DeeplinkDestination.Screen(MainScreen.BulkRegisterWebView.route)),
        // 인자가 있는 화면
        "wish-item" to { args ->
            args.singleOrNull()?.toLongOrNull()
                ?.let { DeeplinkDestination.Screen("${MainScreen.WishItemDetail.route}/$it") }
        },
    )

    fun resolve(value: String?): DeeplinkDestination? {
        val segments = value?.trim()?.trim('/')?.split('/') ?: return null
        val rule = rules[segments.first()] ?: return null
        return rule(segments.drop(1))
    }

    // 인자를 받지 않는 화면에 인자가 붙어 있으면 잘못된 값으로 보고 무시한다.
    private fun noArgs(destination: DeeplinkDestination): (List<String>) -> DeeplinkDestination? =
        { args -> destination.takeIf { args.isEmpty() } }
}
