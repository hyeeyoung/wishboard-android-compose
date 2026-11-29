package com.hyeeyoung.wishboard.domain.model.banner

/**
 * 서버가 SSE `banners` 이벤트로 내려주는 배너.
 * 색상은 ARGB Int이며, 탭했을 때의 동작은 [type]과 [value]로 결정한다.
 */
data class Banner(
    val id: Long,
    val placement: BannerPlacement,
    val text: String,
    val textColor: Int,
    val backgroundColor: Int,
    val type: BannerType,
    val value: String?,
    val dismissible: Boolean,
)

enum class BannerPlacement {
    HOME_TOP,
}

enum class BannerType {
    DEEPLINK,
    WEB,
    NONE,
}
