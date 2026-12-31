package com.hyeeyoung.wishboard.data.remote.model.wish

import com.hyeeyoung.wishboard.domain.util.JsonUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WishItemDetailDtoTest {
    private val json = JsonUtil.json

    private fun detailJson(extra: String) = """
        {"id":1,"folderId":2,"folderName":"무스탕","itemImages":[],"itemName":"자켓","itemPrice":"138000",
         "itemUrl":null,"itemMemo":null,"itemNotificationDate":null,"itemNotificationType":null,
         "createdAt":"2026-12-01T00:00:00","version":3,"itemStatus":"WISH"$extra}
    """.trimIndent()

    @Test
    fun `컬렉션 안 폴더면 컬렉션 ID와 이름을 가진다`() {
        val detail = json.decodeFromString<WishItemDetailDto>(
            detailJson(""","collectionId":7,"collectionName":"아우터""""),
        ).toDomain()

        assertEquals(7L, detail.collectionId)
        assertEquals("아우터", detail.collectionName)
    }

    @Test
    fun `컬렉션 필드가 없거나 null이면 컬렉션이 없다`() {
        listOf("", ""","collectionId":null,"collectionName":null""").forEach { extra ->
            val detail = json.decodeFromString<WishItemDetailDto>(detailJson(extra)).toDomain()

            assertNull(detail.collectionId)
            assertNull(detail.collectionName)
        }
    }

    @Test
    fun `컬렉션 이름이 빈 문자열이면 null이다`() {
        val detail = json.decodeFromString<WishItemDetailDto>(
            detailJson(""","collectionId":7,"collectionName":"""""),
        ).toDomain()

        assertNull(detail.collectionName)
    }
}
