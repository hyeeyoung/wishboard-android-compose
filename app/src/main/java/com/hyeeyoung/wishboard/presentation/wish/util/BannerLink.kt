package com.hyeeyoung.wishboard.presentation.wish.util

import com.hyeeyoung.wishboard.domain.model.banner.BannerType
import com.hyeeyoung.wishboard.presentation.wish.model.BannerUiModel

/** 배너를 탭했을 때 앱이 할 일. */
sealed interface BannerAction {
    /** 앱 내 화면으로 이동한다. */
    data class Navigate(val destination: DeeplinkDestination) : BannerAction

    /** 앱 내 웹뷰로 URL을 연다. */
    data class OpenWeb(val url: String) : BannerAction
}

/**
 * 배너의 [BannerUiModel.type]·[BannerUiModel.value]를 앱 동작으로 변환한다.
 * 처리할 수 없는 값이면 null을 반환하며, 이 경우 아무 동작도 하지 않는다. (크래시·빈 화면 금지)
 */
fun BannerUiModel.toAction(): BannerAction? = when (type) {
    BannerType.DEEPLINK -> BannerDeeplink.resolve(value)?.let { BannerAction.Navigate(it) }
    BannerType.WEB -> value?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        ?.let { BannerAction.OpenWeb(it) }
    BannerType.NONE -> null
}
