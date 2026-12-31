package com.hyeeyoung.wishboard.data.remote.model.folder

import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntryType
import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import com.hyeeyoung.wishboard.domain.util.JsonUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderEntryDtoTest {
    private val json = JsonUtil.json

    @Test
    fun `페이징 목록의 폴더는 thumbnails 첫 칸을 대표 사진으로 쓴다`() {
        val dto = json.decodeFromString<FolderEntryDto>(
            """{"type":"FOLDER","id":3,"name":"가방","itemCount":10,"thumbnails":["https://img/a.jpg"]}""",
        )

        assertEquals(
            FolderEntry.Folder(FolderItem(id = 3, name = "가방", thumbnail = "https://img/a.jpg", numOfWishItem = 10)),
            dto.toDomain(),
        )
    }

    @Test
    fun `대표 사진이 없는 폴더는 thumbnails 칸이 null이고 빈 문자열로 바꾼다`() {
        val dto = json.decodeFromString<FolderEntryDto>(
            """{"type":"FOLDER","id":3,"name":"가방","itemCount":0,"thumbnails":[null]}""",
        )

        assertEquals("", (dto.toDomain() as FolderEntry.Folder).folder.thumbnail)
    }

    @Test
    fun `페이징 목록의 컬렉션은 폴더 수와 사진이 없는 칸(null)을 그대로 가진다`() {
        val dto = json.decodeFromString<FolderEntryDto>(
            """{"type":"COLLECTION","id":3,"name":"신발","folderCount":12,"thumbnails":["https://img/a.jpg",null]}""",
        )

        assertEquals(
            FolderEntry.Collection(
                id = 3,
                name = "신발",
                folderCount = 12,
                thumbnails = listOf("https://img/a.jpg", null),
            ),
            dto.toDomain(),
        )
    }

    @Test
    fun `전체 목록의 폴더는 thumbnail 필드를 대표 사진으로 쓴다`() {
        val dto = json.decodeFromString<FolderEntryDto>(
            """{"type":"FOLDER","id":1,"name":"신발","hidden":false,"thumbnail":"https://img/a.jpg"}""",
        )

        assertEquals("https://img/a.jpg", (dto.toDomain() as FolderEntry.Folder).folder.thumbnail)
    }

    @Test
    fun `전체 목록의 컬렉션은 thumbnail이 null이고 안의 폴더 목록은 무시한다`() {
        val dto = json.decodeFromString<FolderEntryDto>(
            """
            {"type":"COLLECTION","id":1,"name":"아우터","hidden":true,"thumbnail":null,
             "folders":[{"type":"FOLDER","id":1,"name":"무스탕","hidden":true,"thumbnail":null}]}
            """.trimIndent(),
        )

        assertEquals(FolderEntry.Collection(id = 1, name = "아우터"), dto.toDomain())
    }

    @Test
    fun `폴더와 컬렉션은 ID가 같아도 key가 다르다`() {
        val folder = FolderEntry.Folder(FolderItem(id = 1, name = "신발"))
        val collection = FolderEntry.Collection(id = 1, name = "신발")

        assertTrue(folder.key != collection.key)
        assertEquals(FolderEntryType.FOLDER, folder.type)
        assertEquals(FolderEntryType.COLLECTION, collection.type)
    }

    @Test
    fun `최상위 폴더를 만들 때는 collectionId를 보내지 않는다`() {
        val body = json.encodeToString(
            CreateFolderEntryDto.serializer(),
            CreateFolderEntryDto(type = FolderEntryType.FOLDER.name, name = "신발"),
        )

        assertFalse(body.contains("collectionId"))
    }

    @Test
    fun `컬렉션 안에 폴더를 만들 때는 collectionId를 보낸다`() {
        val body = json.encodeToString(
            CreateFolderEntryDto.serializer(),
            CreateFolderEntryDto(type = FolderEntryType.FOLDER.name, name = "로퍼", collectionId = 7),
        )

        assertTrue(body.contains("\"collectionId\": 7"))
    }

    @Test
    fun `컬렉션 안 폴더 응답에서 컬렉션 이름과 폴더 목록을 꺼낸다`() {
        val dto = json.decodeFromString<CollectionFoldersDto>(
            """
            {"collectionId":7,"collectionName":"신발",
             "folders":{"totalPages":1,"totalElements":2,"first":true,"last":true,"size":10,"number":0,
               "content":[{"id":1,"folderName":"운동화","folderThumbnail":null,"itemCount":12},
                          {"id":2,"folderName":"로퍼","folderThumbnail":"https://img/a.jpg","itemCount":1}]}}
            """.trimIndent(),
        )

        assertEquals("신발", dto.collectionName)
        assertEquals(
            listOf(
                FolderItem(id = 1, name = "운동화", thumbnail = "", numOfWishItem = 12),
                FolderItem(id = 2, name = "로퍼", thumbnail = "https://img/a.jpg", numOfWishItem = 1),
            ),
            dto.folders.content.map { it.toDomain() },
        )
    }
}
