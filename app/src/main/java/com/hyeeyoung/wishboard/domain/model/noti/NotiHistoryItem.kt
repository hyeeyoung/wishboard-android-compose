package com.hyeeyoung.wishboard.domain.model.noti

import kotlinx.datetime.LocalDateTime

/** v3 알림 탭의 알림 한 건. 아이템 알림과 시스템 알림이 함께 내려온다. */
sealed interface NotiHistoryItem {
    /** 읽음 처리와 중복 제거의 기준이 되는 알림 ID. (아이템 알림의 itemId와 다르다) */
    val notificationId: Long
    val notiDate: LocalDateTime?
    val isRead: Boolean

    fun markAsRead(): NotiHistoryItem

    /** 아이템의 재입고·오픈 등 아이템 알림. */
    data class ItemNoti(
        override val notificationId: Long,
        override val notiDate: LocalDateTime?,
        override val isRead: Boolean,
        val itemId: Long,
        val itemName: String,
        val itemImage: String?,
        val itemUrl: String?,
        val notiType: NotiType,
    ) : NotiHistoryItem {
        override fun markAsRead() = copy(isRead = true)
    }

    /** 어드민이 보내는 공지·안내. 아이템이 없다. */
    data class SystemNoti(
        override val notificationId: Long,
        override val notiDate: LocalDateTime?,
        override val isRead: Boolean,
        val title: String,
        val body: String,
    ) : NotiHistoryItem {
        override fun markAsRead() = copy(isRead = true)
    }
}

/** 알림 목록의 한 페이지. */
data class NotiHistoryPage(
    val items: List<NotiHistoryItem>,
    val isLast: Boolean,
)
