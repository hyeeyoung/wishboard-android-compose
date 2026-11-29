package com.hyeeyoung.wishboard.data.remote.model.event

import com.hyeeyoung.wishboard.domain.model.banner.Banner
import com.hyeeyoung.wishboard.domain.model.banner.BannerPlacement
import com.hyeeyoung.wishboard.domain.model.banner.BannerType
import com.hyeeyoung.wishboard.domain.util.parseArgbColor
import com.hyeeyoung.wishboard.domain.util.safeValueOf
import kotlinx.serialization.Serializable

@Serializable
data class BannerDto(
    val id: Long,
    val placement: String? = null,
    val text: String = "",
    val textColor: String? = null,
    val backgroundColor: String? = null,
    val type: String? = null,
    val value: String? = null,
    val dismissible: Boolean = false,
) {
    /** 모르는 placement(앱이 아직 모르는 노출 위치)는 null을 반환해 목록에서 제외한다. */
    fun toDomain(): Banner? {
        val placement = safeValueOf<BannerPlacement>(placement) ?: return null
        return Banner(
            id = id,
            placement = placement,
            text = text,
            textColor = parseArgbColor(textColor) ?: DEFAULT_TEXT_COLOR,
            backgroundColor = parseArgbColor(backgroundColor) ?: DEFAULT_BACKGROUND_COLOR,
            // 모르는 type은 탭해도 반응이 없는 NONE으로 취급한다.
            type = safeValueOf<BannerType>(type) ?: BannerType.NONE,
            value = value,
            dismissible = dismissible,
        )
    }

    private companion object {
        const val DEFAULT_TEXT_COLOR = 0xFFFFFFFF.toInt()
        const val DEFAULT_BACKGROUND_COLOR = 0xFF2C2C2C.toInt()
    }
}
