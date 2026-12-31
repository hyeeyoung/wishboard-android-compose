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

    private val listJson = """
        [{"type":"FOLDER","id":1,"name":"신발","hidden":false,"thumbnail":"https://img/a.jpg"},
         {"type":"COLLECTION","id":1,"name":"아우터","hidden":true,"thumbnail":null,
          "folders":[{"type":"FOLDER","id":2,"name":"무스탕","hidden":true,"thumbnail":null}]},
         {"type":"COLLECTION","id":3,"name":"옷","hidden":false,"thumbnail":null,
          "folders":[{"type":"FOLDER","id":4,"name":"상의","hidden":false,"thumbnail":"https://img/b.jpg"}]}]
    """.trimIndent()

    @Test
    fun `전체 목록의 컬렉션은 안의 폴더를 순서대로 가진다`() {
        val entries = json.decodeFromString<List<FolderEntryDto>>(listJson).toDomain(includeHidden = true)

        assertEquals(
            listOf(FolderItem(id = 2, name = "무스탕", thumbnail = "")),
            (entries[1] as FolderEntry.Collection).folders,
        )
    }

    @Test
    fun `hidden을 빼면 숨겨진 컬렉션이 사라지고 나머지는 그대로다`() {
        val entries = json.decodeFromString<List<FolderEntryDto>>(listJson).toDomain(includeHidden = false)

        assertEquals(listOf("FOLDER-1", "COLLECTION-3"), entries.map { it.key })
        assertEquals(listOf(4L), (entries[1] as FolderEntry.Collection).folders.map { it.id })
    }

    @Test
    fun `hidden을 빼면 보이는 컬렉션 안의 숨겨진 폴더도 빠진다`() {
        val dtos = json.decodeFromString<List<FolderEntryDto>>(
            """
            [{"type":"COLLECTION","id":3,"name":"옷","hidden":false,
              "folders":[{"type":"FOLDER","id":4,"name":"상의","hidden":true},
                         {"type":"FOLDER","id":5,"name":"하의","hidden":false}]}]
            """.trimIndent(),
        )

        val collection = dtos.toDomain(includeHidden = false).single() as FolderEntry.Collection

        assertEquals(listOf(5L), collection.folders.map { it.id })
    }

    @Test
    fun `컬렉션의 folders가 null이거나 없거나 모르는 키가 있어도 빈 폴더 목록이다`() {
        listOf(
            """[{"type":"COLLECTION","id":3,"name":"옷","folders":null}]""",
            """[{"type":"COLLECTION","id":3,"name":"옷"}]""",
            """[{"type":"COLLECTION","id":3,"name":"옷","unknownKey":{"a":1}}]""",
        ).forEach { body ->
            val entries = json.decodeFromString<List<FolderEntryDto>>(body).toDomain(includeHidden = false)

            assertEquals(listOf(FolderEntry.Collection(id = 3, name = "옷")), entries)
        }
    }

    @Test
    fun `숨겨진 최상위 폴더는 includeHidden일 때만 남는다`() {
        val dtos = json.decodeFromString<List<FolderEntryDto>>(
            """[{"type":"FOLDER","id":1,"name":"신발","hidden":true}]""",
        )

        assertEquals(emptyList<FolderEntry>(), dtos.toDomain(includeHidden = false))
        assertEquals(listOf("FOLDER-1"), dtos.toDomain(includeHidden = true).map { it.key })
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
