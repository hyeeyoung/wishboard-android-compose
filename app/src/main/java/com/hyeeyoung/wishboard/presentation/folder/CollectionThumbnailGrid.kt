package com.hyeeyoung.wishboard.presentation.folder

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hyeeyoung.wishboard.designsystem.component.image.Image
import com.hyeeyoung.wishboard.designsystem.component.image.WishBoardInitialPlaceHolder
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme

/** 컬렉션 카드의 2x2 격자 한 칸에 무엇을 그릴지 */
sealed interface CollectionThumbnailCell {
    /** 폴더의 대표 사진 */
    data class Thumbnail(val url: String) : CollectionThumbnailCell

    /** 폴더는 있지만 대표 사진이 없는 칸 */
    data object Placeholder : CollectionThumbnailCell

    /** 폴더가 4개 미만이라 남는 칸. 흰색으로 채운다. */
    data object Empty : CollectionThumbnailCell
}

const val COLLECTION_THUMBNAIL_CELL_COUNT = 4

/**
 * 서버가 내려준 컬렉션 대표 사진 목록을 항상 4칸으로 맞춘다.
 * 서버는 최근에 만든 폴더부터 폴더 수만큼만(최대 4개) 내려주고, 사진이 없는 폴더의 칸은 null이다.
 */
fun collectionThumbnailCells(thumbnails: List<String?>): List<CollectionThumbnailCell> {
    val cells = thumbnails.take(COLLECTION_THUMBNAIL_CELL_COUNT).map { url ->
        if (url.isNullOrBlank()) CollectionThumbnailCell.Placeholder else CollectionThumbnailCell.Thumbnail(url)
    }
    return cells + List(COLLECTION_THUMBNAIL_CELL_COUNT - cells.size) { CollectionThumbnailCell.Empty }
}

/**
 * 컬렉션 안 폴더의 대표 사진을 2x2 격자로 보여준다. 좌상단 → 우상단 → 좌하단 → 우하단 순서로 채운다.
 * [blankCellColor]가 있으면 사진이 없는 칸(대표 사진이 없는 폴더의 칸과 남는 칸 모두)을 플레이스홀더나 테두리 없이 그 색으로만 채운다.
 */
@Composable
fun CollectionThumbnailGrid(
    thumbnails: List<String?>,
    modifier: Modifier = Modifier,
    cellSpacing: Dp = CELL_SPACING,
    cellShape: Shape = CELL_SHAPE,
    blankCellColor: Color? = null,
) {
    val cells = collectionThumbnailCells(thumbnails)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f),
        verticalArrangement = Arrangement.spacedBy(cellSpacing),
    ) {
        cells.chunked(2).forEach { rowCells ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(cellSpacing),
            ) {
                rowCells.forEach { cell ->
                    CollectionThumbnailCellView(
                        cell = cell,
                        shape = cellShape,
                        blankColor = blankCellColor,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CollectionThumbnailCellView(
    cell: CollectionThumbnailCell,
    shape: Shape,
    blankColor: Color?,
    modifier: Modifier,
) {
    val showsImage = cell is CollectionThumbnailCell.Thumbnail ||
        (cell == CollectionThumbnailCell.Placeholder && blankColor == null)

    when {
        // 대표 사진이 없는 칸도 폴더 카드와 같은 이미지 컴포넌트로 그려, 플레이스홀더가 똑같이 보이게 한다.
        showsImage ->
            Image(
                model = (cell as? CollectionThumbnailCell.Thumbnail)?.url,
                modifier = modifier.clip(shape),
                placeHolder = { placeholderModifier -> WishBoardInitialPlaceHolder(modifier = placeholderModifier) },
            )

        // 사진이 없는 칸을 한 가지 색으로만 채우는 경우
        blankColor != null -> Box(
            modifier = modifier
                .clip(shape)
                .background(blankColor),
        )

        else -> Box(
            modifier = modifier
                .clip(shape)
                .background(WishBoardTheme.colors.white)
                .border(width = 1.dp, color = WishBoardTheme.colors.gray100, shape = shape),
        )
    }
}

private val CELL_SPACING = 11.dp
private val CELL_SHAPE = RoundedCornerShape(11.dp)

@Preview(showBackground = true)
@Composable
private fun PreviewCollectionThumbnailGrid() {
    CollectionThumbnailGrid(
        modifier = Modifier.width(164.dp),
        thumbnails = listOf("https://url.kr/8vwf1e", null, "https://url.kr/8vwf1e"),
    )
}

@Preview(showBackground = true)
@Composable
private fun PreviewEmptyCollectionThumbnailGrid() {
    CollectionThumbnailGrid(modifier = Modifier.width(164.dp), thumbnails = emptyList())
}
