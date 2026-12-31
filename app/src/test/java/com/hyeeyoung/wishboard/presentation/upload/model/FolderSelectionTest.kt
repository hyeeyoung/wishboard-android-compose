package com.hyeeyoung.wishboard.presentation.upload.model

import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderSelectionTest {
    private val gloves = FolderItem(id = 4, name = "장갑")
    private val goods = FolderEntry.Collection(
        id = 1,
        name = "패션잡화",
        folders = listOf(gloves, FolderItem(id = 5, name = "목도리")),
    )
    private val empty = FolderEntry.Collection(id = 9, name = "빈 컬렉션")
    private val entries = listOf(goods, FolderEntry.Folder(FolderItem(id = 1, name = "상의")), empty)

    @Test
    fun `선택 전 캡션은 폴더 개수다`() {
        assertEquals("폴더 2개", goods.caption(null))
        assertEquals("폴더 0개", empty.caption(null))
    }

    @Test
    fun `안의 폴더가 선택되면 캡션은 폴더명이고 칩이 선택 상태다`() {
        assertEquals("장갑", goods.caption(gloves))
        assertTrue(goods.isSelectedBy(gloves))
    }

    @Test
    fun `컬렉션과 ID가 같은 최상위 폴더를 골라도 컬렉션은 선택되지 않는다`() {
        assertFalse(goods.isSelectedBy(FolderItem(id = 1, name = "상의")))
    }

    @Test
    fun `목록에 없는 폴더가 선택돼 있으면 어떤 컬렉션도 선택 상태가 아니다`() {
        assertTrue(listOf(goods, empty).none { it.isSelectedBy(FolderItem(id = 99, name = "숨김")) })
    }

    @Test
    fun `목록에 없는 폴더가 선택돼 있으면 저장할 때 그 폴더 ID가 나간다`() {
        val uiModel = ManualUploadItemUiModel(
            selectedFolder = FolderItem(id = 99, name = "숨김"),
            folderEntries = entries,
        )

        assertEquals(99L, uiModel.toDomain(itemImage = emptyList()).folderId)
    }

    private val hidden = FolderItem(id = 99, name = "숨김")

    private fun savedFolderId(
        selected: FolderItem?,
        original: FolderItem?,
        folderEntries: List<FolderEntry> = entries,
    ) = ManualUploadItemUiModel(selectedFolder = selected, originalFolder = original, folderEntries = folderEntries)
        .toDomain(itemImage = emptyList())
        .folderId

    @Test
    fun `숨겨진 원래 폴더는 선택을 해제해도 저장할 때 원래 폴더 ID가 나간다`() {
        assertEquals(99L, savedFolderId(selected = null, original = hidden))
    }

    @Test
    fun `목록에 보이는 원래 폴더는 선택을 해제하면 폴더 없이 저장한다`() {
        assertNull(savedFolderId(selected = null, original = FolderItem(id = 1, name = "상의")))
        assertNull(savedFolderId(selected = null, original = gloves))
    }

    @Test
    fun `숨겨진 원래 폴더가 있어도 다른 폴더를 고르면 그 폴더 ID가 나간다`() {
        assertEquals(4L, savedFolderId(selected = gloves, original = hidden))
    }

    @Test
    fun `원래 폴더가 없으면 선택 해제는 폴더 없이 저장한다`() {
        assertNull(savedFolderId(selected = null, original = null))
    }

    @Test
    fun `폴더 목록을 받지 못했으면 원래 폴더 ID를 지킨다`() {
        assertEquals(99L, savedFolderId(selected = null, original = hidden, folderEntries = emptyList()))
    }

    @Test
    fun `이미 목록에 있는 폴더를 다시 넣어도 목록은 그대로다`() {
        assertEquals(entries, entries.withNewFolder(FolderItem(id = 1, name = "상의"), collectionId = null))
        assertEquals(entries, entries.withNewFolder(gloves, collectionId = 1))
        assertEquals(entries, entries.withNewFolder(gloves, collectionId = null))
    }

    @Test
    fun `하위 모드에서 만든 폴더는 그 컬렉션 맨 앞에만 들어간다`() {
        val updated = entries.withNewFolder(FolderItem(id = 7, name = "모자"), collectionId = 1)

        assertEquals(listOf(7L, 4L, 5L), (updated[0] as FolderEntry.Collection).folders.map { it.id })
        assertEquals(entries.size, updated.size)
    }

    @Test
    fun `최상위에서 만든 폴더는 목록 맨 앞에 온다`() {
        assertEquals("FOLDER-7", entries.withNewFolder(FolderItem(id = 7, name = "모자"), null).first().key)
    }

    @Test
    fun `없는 컬렉션을 보고 있으면 최상위 모드다`() {
        assertNull(entries.browsingCollection(99))
        assertEquals(goods, entries.browsingCollection(1))
    }
}
