package com.hyeeyoung.wishboard.data.remote.model.noti

import com.hyeeyoung.wishboard.data.remote.model.base.PagedResponse
import com.hyeeyoung.wishboard.domain.model.noti.NotiHistoryItem
import com.hyeeyoung.wishboard.domain.model.noti.NotiType
import com.hyeeyoung.wishboard.domain.util.JsonUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationV3DtoTest {
    private fun parse(content: String) = JsonUtil.json.decodeFromString<PagedResponse<NotificationV3Dto>>(
        """{"totalPages":3,"totalElements":25,"first":true,"last":false,"size":10,"number":0,"content":$content}""",
    ).content.mapNotNull { it.toDomain() }

    @Test
    fun `시스템 알림과 아이템 알림을 category로 구분해 파싱한다`() {
        val list = parse(
            """[
            {"notificationId":12,"category":"SYSTEM","notificationDate":"2026-10-06T12:00:00","readState":false,
             "title":"위시보드 업데이트 안내","body":"새로운 기능이 추가됐어요.",
             "itemId":null,"itemName":null,"itemUrl":null,"itemImages":null,"itemNotificationType":null},
            {"notificationId":7,"category":"ITEM","notificationDate":"2026-10-06T11:30:00","readState":true,
             "title":null,"body":null,"itemId":9,"itemName":"SOFT BALL CHAIN MINI BAG","itemUrl":"https://a.kr",
             "itemImages":[{"itemImg":"x","itemImageUrl":"https://img.kr/1.jpg"}],"itemNotificationType":"OPEN"}]""",
        )

        assertEquals(2, list.size)
        val system = list[0] as NotiHistoryItem.SystemNoti
        assertEquals(12L, system.notificationId)
        assertEquals("위시보드 업데이트 안내", system.title)
        assertEquals(false, system.isRead)

        val item = list[1] as NotiHistoryItem.ItemNoti
        assertEquals(7L, item.notificationId)
        assertEquals(9L, item.itemId)
        assertEquals("https://img.kr/1.jpg", item.itemImage)
        assertEquals("https://a.kr", item.itemUrl)
        assertEquals(NotiType.OPEN, item.notiType)
        assertEquals(true, item.isRead)
    }

    @Test
    fun `모르는 category는 건너뛴다`() {
        val list = parse(
            """[{"notificationId":1,"category":"PROMOTION","notificationDate":"2026-10-06T12:00:00","readState":false},
            {"notificationId":2,"category":"SYSTEM","notificationDate":"2026-10-06T12:00:00","readState":false,
             "title":"t","body":"b"}]""",
        )

        assertEquals(1, list.size)
        assertEquals(2L, list[0].notificationId)
    }

    @Test
    fun `ITEM인데 필수 필드가 없으면 건너뛰고, 빈 itemUrl은 null로 둔다`() {
        val list = parse(
            """[{"notificationId":1,"category":"ITEM","notificationDate":"2026-10-06T12:00:00","readState":false},
            {"notificationId":2,"category":"ITEM","notificationDate":"2026-10-06T12:00:00","readState":false,
             "itemId":3,"itemName":"n","itemUrl":"","itemNotificationType":"UNKNOWN"}]""",
        )

        assertEquals(1, list.size)
        val item = list[0] as NotiHistoryItem.ItemNoti
        assertNull(item.itemUrl)
        assertNull(item.itemImage)
        // 모르는 알림 종류는 OPEN으로 취급한다. (기존 v2 동작과 동일)
        assertEquals(NotiType.OPEN, item.notiType)
    }

    @Test
    fun `markAsRead는 읽음 상태만 바꾼다`() {
        val system = NotiHistoryItem.SystemNoti(1, null, false, "t", "b")
        val read = system.markAsRead()

        assertTrue(read.isRead)
        assertEquals(system.copy(isRead = true), read)
    }
}
