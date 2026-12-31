package com.hyeeyoung.wishboard.domain.model.folder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream

class FolderEntryTest {
    private val entries = listOf(
        FolderEntry.Folder(FolderItem(id = 1, name = "신발")),
        FolderEntry.Collection(id = 1, name = "옷", folders = listOf(FolderItem(id = 4, name = "상의"))),
        FolderEntry.Collection(id = 9, name = "빈 컬렉션"),
    )

    @Test
    fun `컬렉션 안 폴더의 부모를 찾는다`() {
        assertEquals(1L, entries.findCollectionOf(4)?.id)
    }

    @Test
    fun `최상위 폴더는 컬렉션과 ID가 같아도 부모가 없다`() {
        assertNull(entries.findCollectionOf(1))
    }

    @Test
    fun `목록에 없는 폴더는 부모가 없고 포함되지도 않는다`() {
        assertNull(entries.findCollectionOf(99))
        assertFalse(entries.containsFolder(99))
    }

    @Test
    fun `컬렉션 ID는 폴더 ID로 치지 않는다`() {
        assertFalse(entries.containsFolder(9))
    }

    @Test
    fun `목록은 Java 직렬화를 거쳐도 그대로다`() {
        val bytes = ByteArrayOutputStream()
        ObjectOutputStream(bytes).use { it.writeObject(ArrayList(entries)) }
        val restored = ObjectInputStream(bytes.toByteArray().inputStream()).use { it.readObject() }

        assertEquals(entries, restored)
    }

    @Test
    fun `최상위와 컬렉션 안 폴더 모두 포함으로 본다`() {
        assertTrue(entries.containsFolder(1))
        assertTrue(entries.containsFolder(4))
    }
}
