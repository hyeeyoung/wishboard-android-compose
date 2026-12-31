package com.hyeeyoung.wishboard.presentation.folder

import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderSheetExpansionTest {
    private val top = FolderItem(id = 1, name = "운동화")
    private val inner = FolderItem(id = 4, name = "아우터")
    private val clothes = FolderEntry.Collection(id = 1, name = "옷", folders = listOf(inner))
    private val empty = FolderEntry.Collection(id = 9, name = "빈 컬렉션")
    private val entries = listOf(clothes, FolderEntry.Folder(top), empty)

    @Test
    fun `선택된 폴더가 들어 있는 컬렉션만 처음에 펼친다`() {
        assertEquals(setOf(1L), initialExpandedCollectionIds(entries, selectedFolderId = 4))
        assertEquals(emptySet<Long>(), initialExpandedCollectionIds(entries, selectedFolderId = 1))
        assertEquals(emptySet<Long>(), initialExpandedCollectionIds(entries, selectedFolderId = 99))
    }
}
