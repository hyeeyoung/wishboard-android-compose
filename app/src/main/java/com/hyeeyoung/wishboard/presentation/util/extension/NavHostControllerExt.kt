package com.hyeeyoung.wishboard.presentation.util.extension

import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.hyeeyoung.wishboard.config.navigation.screen.WebView
import com.hyeeyoung.wishboard.config.navigation.screen.WebView.ARG_TITLE
import com.hyeeyoung.wishboard.config.navigation.screen.WebView.ARG_URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** 바텀바 탭으로 전환한다. 탭을 떠날 때 상태를 저장하고, 돌아오면 복원한다. */
fun NavController.navigateToBottomTab(route: String) {
    navigate(route = route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

fun NavController.moveToWebView(title: String? = null, url: String) {
    val encodedUrl = URLEncoder.encode(url, StandardCharsets.UTF_8.toString())
    val titleArgUrl = if (title != null) "&$ARG_TITLE=$title" else ""
    val route = "${WebView.route}?$ARG_URL=$encodedUrl$titleArgUrl"
    navigate(route)
}
