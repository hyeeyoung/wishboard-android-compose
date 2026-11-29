package com.hyeeyoung.wishboard.data.remote.model.event

import com.hyeeyoung.wishboard.domain.model.banner.Banner
import com.hyeeyoung.wishboard.domain.model.banner.BannerPlacement
import com.hyeeyoung.wishboard.domain.model.banner.BannerType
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
            textColor = textColor,
            backgroundColor = backgroundColor,
            // 모르는 type은 탭해도 반응이 없는 NONE으로 취급한다.
            type = safeValueOf<BannerType>(type) ?: BannerType.NONE,
            value = value,
            dismissible = dismissible,
        )
    }
}
