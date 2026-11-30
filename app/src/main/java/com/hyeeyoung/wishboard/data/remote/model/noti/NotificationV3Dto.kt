package com.hyeeyoung.wishboard.data.remote.model.noti

import com.hyeeyoung.wishboard.data.remote.model.wish.WishItemImage
import com.hyeeyoung.wishboard.data.util.extension.toInstantToLocalDateTime
import com.hyeeyoung.wishboard.domain.model.noti.NotiHistoryItem
import com.hyeeyoung.wishboard.domain.model.noti.NotiType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * `GET /v3/noti` 응답의 알림 한 건. [category]에 따라 쓰는 필드가 다르다.
 * - ITEM: item* 필드
 * - SYSTEM: title, body
 */
@Serializable
data class NotificationV3Dto(
    @SerialName("notificationId")
    val notificationId: Long,
    @SerialName("category")
    val category: String,
    @SerialName("notificationDate")
    val notificationDate: String? = null,
    @SerialName("readState")
    val readState: Boolean = false,
    @SerialName("title")
    val title: String? = null,
    @SerialName("body")
    val body: String? = null,
    @SerialName("itemId")
    val itemId: Long? = null,
    @SerialName("itemName")
    val itemName: String? = null,
    @SerialName("itemUrl")
    val itemUrl: String? = null,
    @SerialName("itemImages")
    val itemImages: List<WishItemImage>? = null,
    @SerialName("itemNotificationType")
    val itemNotificationType: String? = null,
) {
    /** 모르는 category이거나 필요한 필드가 없으면 null을 반환한다. (목록에서 건너뛴다) */
    fun toDomain(): NotiHistoryItem? {
        val date = notificationDate?.toInstantToLocalDateTime()
        return when (category) {
            CATEGORY_ITEM -> NotiHistoryItem.ItemNoti(
                notificationId = notificationId,
                notiDate = date,
                isRead = readState,
                itemId = itemId ?: return null,
                itemName = itemName ?: return null,
                itemImage = itemImages?.firstOrNull()?.url,
                itemUrl = itemUrl?.takeIf { it.isNotBlank() },
                notiType = NotiType.fromDomain(itemNotificationType) ?: NotiType.OPEN,
            )

            CATEGORY_SYSTEM -> NotiHistoryItem.SystemNoti(
                notificationId = notificationId,
                notiDate = date,
                isRead = readState,
                title = title.orEmpty(),
                body = body.orEmpty(),
            )

            else -> null
        }
    }

    private companion object {
        const val CATEGORY_ITEM = "ITEM"
        const val CATEGORY_SYSTEM = "SYSTEM"
    }
}
