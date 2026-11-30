package com.hyeeyoung.wishboard.presentation.wish.util

import com.hyeeyoung.wishboard.domain.model.banner.BannerType
import com.hyeeyoung.wishboard.presentation.wish.model.BannerUiModel

/** 배너를 탭했을 때 앱이 할 일. */
sealed interface BannerAction {
    /** 앱 내 화면으로 이동한다. */
    data class Navigate(val destination: DeeplinkDestination) : BannerAction

    /** 앱 내 웹뷰로 URL을 연다. */
    data class OpenInternalWeb(val url: String) : BannerAction

    /** 외부 브라우저(인텐트)로 URL을 연다. */
    data class OpenExternalWeb(val url: String) : BannerAction
}

/**
 * 배너의 [BannerUiModel.type]·[BannerUiModel.value]를 앱 동작으로 변환한다.
 * 처리할 수 없는 값이면 null을 반환하며, 이 경우 아무 동작도 하지 않는다. (크래시·빈 화면 금지)
 */
fun BannerUiModel.toAction(): BannerAction? = when (type) {
    BannerType.DEEPLINK -> BannerDeeplink.resolve(value)?.let { BannerAction.Navigate(it) }
    BannerType.INTERNAL_WEB -> value.toHttpUrlOrNull()?.let { BannerAction.OpenInternalWeb(it) }
    BannerType.EXTERNAL_WEB -> value.toHttpUrlOrNull()?.let { BannerAction.OpenExternalWeb(it) }
    BannerType.NONE -> null
}

/** 웹으로 열 수 있는 값은 http(s) URL뿐이다. (javascript:, intent: 등 차단) */
private fun String?.toHttpUrlOrNull(): String? =
    this?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
