package com.hyeeyoung.wishboard.presentation.folder

import org.junit.Assert.assertEquals
import org.junit.Test

class CollectionThumbnailGridTest {
    @Test
    fun `빈 컬렉션은 네 칸 모두 흰색 칸이다`() {
        assertEquals(
            List(4) { CollectionThumbnailCell.Empty },
            collectionThumbnailCells(emptyList()),
        )
    }

    @Test
    fun `폴더가 4개 미만이면 남는 칸을 흰색 칸으로 채운다`() {
        assertEquals(
            listOf(
                CollectionThumbnailCell.Thumbnail("a"),
                CollectionThumbnailCell.Thumbnail("b"),
                CollectionThumbnailCell.Thumbnail("c"),
                CollectionThumbnailCell.Empty,
            ),
            collectionThumbnailCells(listOf("a", "b", "c")),
        )
    }

    @Test
    fun `대표 사진이 없는 폴더의 칸은 플레이스홀더이고 흰색 칸과 구분된다`() {
        assertEquals(
            listOf(
                CollectionThumbnailCell.Thumbnail("a"),
                CollectionThumbnailCell.Placeholder,
                CollectionThumbnailCell.Empty,
                CollectionThumbnailCell.Empty,
            ),
            collectionThumbnailCells(listOf("a", null)),
        )
    }

    @Test
    fun `빈 문자열 대표 사진도 플레이스홀더로 본다`() {
        assertEquals(
            CollectionThumbnailCell.Placeholder,
            collectionThumbnailCells(listOf("", " "))[1],
        )
    }

    @Test
    fun `폴더가 4개면 서버가 준 순서 그대로 네 칸을 채운다`() {
        assertEquals(
            listOf("a", "b", "c", "d").map { CollectionThumbnailCell.Thumbnail(it) },
            collectionThumbnailCells(listOf("a", "b", "c", "d")),
        )
    }

    @Test
    fun `네 칸을 넘는 사진은 버린다`() {
        assertEquals(4, collectionThumbnailCells(listOf("a", "b", "c", "d", "e")).size)
    }
}
