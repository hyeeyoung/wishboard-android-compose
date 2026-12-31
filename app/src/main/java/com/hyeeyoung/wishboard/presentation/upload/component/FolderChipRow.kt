package com.hyeeyoung.wishboard.presentation.upload.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import com.hyeeyoung.wishboard.presentation.folder.CollectionIcon
import com.hyeeyoung.wishboard.presentation.upload.model.caption
import com.hyeeyoung.wishboard.presentation.upload.model.isSelectedBy
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable
import com.hyeeyoung.wishboard.presentation.util.extension.rippleClickable

private val ChipShape = RoundedCornerShape(16.dp)
private val ChipPadding = PaddingValues(vertical = 6.dp, horizontal = 10.dp)
private val ChipMinWidth = 26.dp
private val CaptionSpacing = 6.dp

/**
 * 등록·수정 화면의 폴더 선택 줄.
 * [browsingCollection]이 있으면 그 컬렉션의 폴더만 보여주는 하위 폴더 선택 모드, 없으면 폴더와 컬렉션을 함께 보여주는 최상위 모드다.
 */
@Composable
fun FolderChipRow(
    modifier: Modifier = Modifier,
    entries: List<FolderEntry>,
    browsingCollection: FolderEntry.Collection?,
    selectedFolder: FolderItem?,
    onClickFolder: (FolderItem) -> Unit,
    onClickCollection: (FolderEntry.Collection) -> Unit,
    onClickCollectionCaption: (FolderEntry.Collection) -> Unit,
    onClickBack: () -> Unit,
    onClickNewFolder: () -> Unit,
    onClickShowAll: () -> Unit,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val textStyle = WishBoardTheme.typography.suitB5
    // 오른쪽 ">" 아이콘은 캡션을 뺀 칩 높이의 가운데에 둔다.
    val chipHeight = with(density) { textMeasurer.measure("폴더", textStyle).size.height.toDp() } +
        ChipPadding.calculateTopPadding() + ChipPadding.calculateBottomPadding()
    // LazyRow의 높이는 화면에 보이는 칩을 따르므로, 캡션 있는 칩이 스크롤로 벗어나도 아래 내용이 밀려 올라오지 않게 최소 높이를 잡는다.
    val hasCaption = browsingCollection == null && entries.any { it is FolderEntry.Collection }
    val rowMinHeight = if (hasCaption) {
        val captionStyle = WishBoardTheme.typography.suitD3
        chipHeight + CaptionSpacing + with(density) { textMeasurer.measure("폴더", captionStyle).size.height.toDp() }
    } else {
        chipHeight
    }

    // 최상위로 돌아왔을 때 보던 위치가 유지되도록 모드마다 스크롤 상태를 따로 둔다.
    val topListState = rememberLazyListState()
    val collectionListState = remember(browsingCollection?.id) { LazyListState() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(id = R.string.folder),
                color = WishBoardTheme.colors.gray700,
                style = WishBoardTheme.typography.suitB2,
            )

            if (browsingCollection != null) {
                Text(
                    modifier = Modifier.noRippleClickable { onClickBack() },
                    text = "돌아가기",
                    color = WishBoardTheme.colors.gray300,
                    style = WishBoardTheme.typography.suitD3,
                )
            }
        }

        Row(verticalAlignment = Alignment.Top) {
            Box(modifier = Modifier.weight(1f)) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = rowMinHeight),
                    state = if (browsingCollection == null) topListState else collectionListState,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    item {
                        Spacer(modifier = Modifier.width(dimensionResource(id = R.dimen.spacing_base)))

                        NewFolderChip(onClick = onClickNewFolder)
                    }

                    if (browsingCollection == null) {
                        items(entries, key = { it.key }) { entry ->
                            when (entry) {
                                is FolderEntry.Folder -> FolderChip(
                                    folder = entry.folder,
                                    isSelected = entry.id == selectedFolder?.id,
                                    onClick = onClickFolder,
                                )

                                is FolderEntry.Collection -> CollectionChip(
                                    collection = entry,
                                    selectedFolder = selectedFolder,
                                    onClickChip = { onClickCollection(entry) },
                                    onClickCaption = { onClickCollectionCaption(entry) },
                                )
                            }
                        }
                    } else {
                        items(browsingCollection.folders, key = { it.id }) { folder ->
                            FolderChip(
                                folder = folder,
                                isSelected = folder.id == selectedFolder?.id,
                                onClick = onClickFolder,
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                }

                // 캡션까지 포함한 줄 전체의 오른쪽 끝을 흐리게 덮는다.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(2f),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .fillMaxHeight()
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0x80FFFFFF), // 50%
                                        Color(0xE6FFFFFF), // 90%
                                        Color.White,
                                    ),
                                ),
                            ),
                    )
                }
            }

            if (entries.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .padding(end = dimensionResource(id = R.dimen.spacing_base))
                        .height(chipHeight)
                        .noRippleClickable { onClickShowAll() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_detail),
                        tint = Color.Unspecified,
                        contentDescription = "상세보기",
                    )
                }
            }
        }
    }
}

@Composable
private fun NewFolderChip(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(ChipShape)
            .rippleClickable { onClick() }
            .border(width = 1.dp, color = WishBoardTheme.colors.gray100, shape = ChipShape)
            .padding(ChipPadding),
    ) {
        Text(
            text = "+ 새 폴더",
            style = WishBoardTheme.typography.suitH5,
            color = WishBoardTheme.colors.gray600,
        )
    }
}

@Composable
private fun FolderChip(folder: FolderItem, isSelected: Boolean, onClick: (FolderItem) -> Unit) {
    Box(
        modifier = Modifier
            .clip(ChipShape)
            .background(if (isSelected) WishBoardTheme.colors.gray600 else WishBoardTheme.colors.gray50)
            .rippleClickable { onClick(folder) }
            .padding(ChipPadding),
    ) {
        Text(
            text = folder.name,
            style = WishBoardTheme.typography.suitB5,
            color = if (isSelected) WishBoardTheme.colors.gray50 else WishBoardTheme.colors.gray200,
        )
    }
}

/** 컬렉션 칩과 그 아래 캡션. 캡션은 안에 선택된 폴더가 있으면 폴더명, 없으면 폴더 수를 보여준다. */
@Composable
private fun CollectionChip(
    collection: FolderEntry.Collection,
    selectedFolder: FolderItem?,
    onClickChip: () -> Unit,
    onClickCaption: () -> Unit,
) {
    val isSelected = collection.isSelectedBy(selectedFolder)
    val captionColor = if (isSelected) WishBoardTheme.colors.gray600 else WishBoardTheme.colors.gray200

    ChipWithCaption(
        // "폴더 n개"는 잘리면 안 되고, 선택한 폴더명만 칩 너비에 맞춰 줄인다.
        isCaptionLimitedToChip = isSelected,
        chip = {
            Row(
                modifier = Modifier
                    .widthIn(min = ChipMinWidth)
                    .clip(ChipShape)
                    .background(if (isSelected) WishBoardTheme.colors.gray600 else WishBoardTheme.colors.gray50)
                    .rippleClickable { onClickChip() }
                    .padding(ChipPadding),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = collection.name,
                    style = WishBoardTheme.typography.suitB5,
                    color = if (isSelected) WishBoardTheme.colors.gray50 else WishBoardTheme.colors.gray200,
                )
                // 시안의 아이콘은 선택 여부와 상관없이 회색 폴더에 밝은 안쪽 테두리다. 미선택 칩에서는 테두리가 배경색과 같아 틈처럼 보인다.
                CollectionIcon(
                    modifier = Modifier.width(14.77.dp),
                    tint = WishBoardTheme.colors.gray300,
                    outlineColor = WishBoardTheme.colors.gray50,
                )
            }
        },
        caption = {
            Row(modifier = Modifier.noRippleClickable { onClickCaption() }) {
                // 선택 상태에서는 ">"가 먼저 자리를 차지하고, 남는 너비 안에서 글자만 말줄임한다.
                Text(
                    // 미선택 캡션은 너비 제한 없이 재는데, 그때 weight를 주면 글자가 너비 0이 되므로 선택 상태에만 준다.
                    modifier = if (isSelected) Modifier.weight(1f, fill = false) else Modifier,
                    text = collection.caption(selectedFolder),
                    style = WishBoardTheme.typography.suitD3,
                    color = captionColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = " >",
                    style = WishBoardTheme.typography.suitD3,
                    color = captionColor,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        },
    )
}

/**
 * 칩 아래에 캡션을 가운데 맞춰 놓는다.
 * [isCaptionLimitedToChip]이면 캡션을 칩 너비 안에서 재고, 아니면 캡션이 더 넓을 때 전체 너비를 캡션에 맞춘다.
 */
@Composable
private fun ChipWithCaption(
    isCaptionLimitedToChip: Boolean,
    chip: @Composable () -> Unit,
    caption: @Composable () -> Unit,
) {
    Layout(contents = listOf(chip, caption)) { (chipMeasurables, captionMeasurables), constraints ->
        val chipPlaceable = chipMeasurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val captionPlaceable = captionMeasurables.first().measure(
            if (isCaptionLimitedToChip) Constraints(maxWidth = chipPlaceable.width) else Constraints(),
        )
        val spacing = CaptionSpacing.roundToPx()
        val width = maxOf(chipPlaceable.width, captionPlaceable.width)

        layout(width = width, height = chipPlaceable.height + spacing + captionPlaceable.height) {
            chipPlaceable.placeRelative(x = (width - chipPlaceable.width) / 2, y = 0)
            captionPlaceable.placeRelative(
                x = (width - captionPlaceable.width) / 2,
                y = chipPlaceable.height + spacing,
            )
        }
    }
}

private val previewCollection = FolderEntry.Collection(
    id = 1L,
    name = "옷장",
    folders = listOf(
        FolderItem(id = 1L, name = "아우터"),
        FolderItem(id = 2L, name = "아주아주 긴 이름을 가진 겨울 니트 폴더"),
    ),
)

private val previewEmptyCollection = FolderEntry.Collection(id = 2L, name = "여름 신발")

private val previewEntries = listOf(
    previewCollection,
    FolderEntry.Folder(FolderItem(id = 3L, name = "운동화")),
    FolderEntry.Folder(FolderItem(id = 4L, name = "가방")),
)

@Composable
private fun PreviewFolderChipRowContent(
    entries: List<FolderEntry> = previewEntries,
    browsingCollection: FolderEntry.Collection? = null,
    selectedFolder: FolderItem? = null,
) {
    FolderChipRow(
        modifier = Modifier.padding(horizontal = dimensionResource(id = R.dimen.spacing_base)),
        entries = entries,
        browsingCollection = browsingCollection,
        selectedFolder = selectedFolder,
        onClickFolder = {},
        onClickCollection = {},
        onClickCollectionCaption = {},
        onClickBack = {},
        onClickNewFolder = {},
        onClickShowAll = {},
    )
}

@Preview(showBackground = true)
@Composable
private fun PreviewFolderChipRowUnselected() {
    PreviewFolderChipRowContent()
}

@Preview(showBackground = true)
@Composable
private fun PreviewFolderChipRowSelected() {
    // 긴 폴더명은 칩 너비 안에서 말줄임되고 ">"는 남는다.
    PreviewFolderChipRowContent(selectedFolder = previewCollection.folders.last())
}

@Preview(showBackground = true)
@Composable
private fun PreviewFolderChipRowInCollection() {
    PreviewFolderChipRowContent(
        browsingCollection = previewCollection,
        selectedFolder = previewCollection.folders.first(),
    )
}

@Preview(showBackground = true)
@Composable
private fun PreviewFolderChipRowEmptyCollection() {
    val entries = listOf(previewEmptyCollection)

    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        PreviewFolderChipRowContent(entries = entries)
        PreviewFolderChipRowContent(entries = entries, browsingCollection = previewEmptyCollection)
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewFolderChipRowShortCollectionName() {
    val collection = FolderEntry.Collection(id = 3L, name = "옷", folders = previewCollection.folders)
    val entries = listOf(collection, FolderEntry.Folder(FolderItem(id = 3L, name = "운동화")))

    // 위(미선택): 칩보다 넓은 "폴더 n개 >"를 자르지 않고, 칩을 캡션 가운데에 둔다. 아래(선택): 긴 폴더명을 칩 너비 안에서 말줄임한다.
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        PreviewFolderChipRowContent(entries = entries)
        PreviewFolderChipRowContent(entries = entries, selectedFolder = collection.folders.last())
    }
}
