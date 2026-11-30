package com.hyeeyoung.wishboard.domain.model.banner

/**
 * 서버가 SSE `banners` 이벤트로 내려주는 배너.
 * 색상은 서버가 준 `#RRGGBB` 또는 `#AARRGGBB` 문자열 그대로 들고 있고, 변환은 UI 단에서 한다.
 * 탭했을 때의 동작은 [type]과 [value]로 결정한다.
 */
data class Banner(
    val id: Long,
    val placement: BannerPlacement,
    val text: String,
    val textColor: String?,
    val backgroundColor: String?,
    val type: BannerType,
    val value: String?,
    val dismissible: Boolean,
)

enum class BannerPlacement {
    HOME_TOP,
}

enum class BannerType {
    /** 앱 내 화면으로 이동 */
    DEEPLINK,

    /** 앱 내 웹뷰로 열기 */
    INTERNAL_WEB,

    /** 외부 브라우저로 열기 */
    EXTERNAL_WEB,
    NONE,
}
