package com.hyeeyoung.wishboard.presentation.wish.model

import androidx.compose.ui.graphics.Color
import com.hyeeyoung.wishboard.domain.model.banner.Banner
import com.hyeeyoung.wishboard.domain.model.banner.BannerType

/**
 * 화면에 그리기 위한 배너. 색상은 [Color]로 변환돼 있고, 서버가 색을 주지 않았거나 형식이 잘못됐으면 null이다.
 * null이면 화면에서 기본 색을 쓴다.
 */
data class BannerUiModel(
    val id: Long,
    val text: String,
    val textColor: Color?,
    val backgroundColor: Color?,
    val type: BannerType,
    val value: String?,
    val dismissible: Boolean,
)

fun Banner.toUiModel() = BannerUiModel(
    id = id,
    text = text,
    textColor = textColor.toColorOrNull(),
    backgroundColor = backgroundColor.toColorOrNull(),
    type = type,
    value = value,
    dismissible = dismissible,
)

// Color.parseColor는 `#RRGGBB`(불투명)와 `#AARRGGBB`(알파가 앞 2자리)를 지원하고, 형식이 틀리면 예외를 던진다.
private fun String?.toColorOrNull(): Color? = this?.let {
    runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
}
