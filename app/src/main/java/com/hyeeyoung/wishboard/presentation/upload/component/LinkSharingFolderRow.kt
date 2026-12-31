package com.hyeeyoung.wishboard.presentation.upload.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.designsystem.component.image.Image
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import com.hyeeyoung.wishboard.presentation.folder.CollectionThumbnailGrid
import com.hyeeyoung.wishboard.presentation.upload.model.browsingCollection
import com.hyeeyoung.wishboard.presentation.upload.model.caption
import com.hyeeyoung.wishboard.presentation.upload.model.isSelectedBy
import com.hyeeyoung.wishboard.presentation.util.extension.coloredForeground
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable

private val CardSize = 72.dp
private val CardShape = RoundedCornerShape(10.dp)
private val CardTextSpacing = 8.dp
private val CardTextLineHeight = 16.sp
private val RowContentPadding = PaddingValues(horizontal = 16.dp)

/**
 * 링크 공유 화면의 폴더 선택 줄.
 * [browsingCollectionId]의 컬렉션이 있으면 그 컬렉션의 폴더만 보여주는 하위 폴더 모드, 없으면 폴더와 컬렉션을 함께 보여주는 최상위 모드다.
 */
@Composable
fun LinkSharingFolderRow(
    modifier: Modifier = Modifier,
    entries: List<FolderEntry>,
    browsingCollectionId: Long?,
    selectedFolder: FolderItem?,
    isLogin: Boolean,
    onClickFolder: (FolderItem) -> Unit,
    onClickCollection: (FolderEntry.Collection) -> Unit,
    onClickCollectionTexts: (FolderEntry.Collection) -> Unit,
    onClickBack: () -> Unit,
    onClickNewFolder: () -> Unit,
) {
    val browsingCollection = entries.browsingCollection(browsingCollectionId)

    // 최상위로 돌아왔을 때 보던 위치가 유지되도록 모드마다 스크롤 상태를 따로 둔다.
    val topListState = rememberLazyListState()
    val collectionListState = remember(browsingCollection?.id) { LazyListState() }

    // LazyRow의 높이는 화면에 보이는 카드를 따르므로, 더 높은 컬렉션 카드가 스크롤로 벗어나도 줄 높이가 유지되게 한다.
    val hasCollectionCard = browsingCollection == null && entries.any { it is FolderEntry.Collection }
    val rowMinHeight = if (hasCollectionCard) {
        CardSize + CardTextSpacing + with(LocalDensity.current) { (CardTextLineHeight * 2).toDp() }
    } else {
        CardSize
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            // 머리줄이 생기거나 사라질 때 시트 높이가 튀지 않고 부드럽게 바뀌게 한다.
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (browsingCollection != null) {
            CollectionHeader(collection = browsingCollection, onClickBack = onClickBack)
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = rowMinHeight),
            state = if (browsingCollection == null) topListState else collectionListState,
            contentPadding = RowContentPadding,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            item {
                NewFolderCard(isLogin = isLogin, onClick = onClickNewFolder)
            }

            if (browsingCollection == null) {
                items(entries, key = { it.key }) { entry ->
                    when (entry) {
                        is FolderEntry.Folder -> FolderCard(
                            folder = entry.folder,
                            isSelected = entry.id == selectedFolder?.id,
                            onClick = onClickFolder,
                        )

                        is FolderEntry.Collection -> CollectionCard(
                            collection = entry,
                            selectedFolder = selectedFolder,
                            onClickImage = { onClickCollection(entry) },
                            onClickTexts = { onClickCollectionTexts(entry) },
                        )
                    }
                }
            } else {
                items(browsingCollection.folders, key = { it.id }) { folder ->
                    FolderCard(
                        folder = folder,
                        isSelected = folder.id == selectedFolder?.id,
                        onClick = onClickFolder,
                    )
                }
            }
        }
    }
}

/** 하위 폴더 모드의 머리줄. 누르면 최상위 모드로 돌아간다. */
@Composable
private fun CollectionHeader(collection: FolderEntry.Collection, onClickBack: () -> Unit) {
    val textStyle = WishBoardTheme.typography.suitB4.copy(lineHeight = 14.sp)

    Row(
        modifier = Modifier
            .padding(RowContentPadding)
            .noRippleClickable { onClickBack() },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(14.dp),
            painter = painterResource(id = R.drawable.ic_back),
            contentDescription = "뒤로",
            tint = WishBoardTheme.colors.black,
        )
        // 이름이 길어도 폴더 수는 남도록 이름만 말줄임한다.
        Row {
            Text(
                modifier = Modifier.weight(1f, fill = false),
                text = collection.name,
                style = textStyle,
                color = WishBoardTheme.colors.gray700,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = " · ${collection.caption(null)}",
                style = textStyle,
                color = WishBoardTheme.colors.gray300,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun NewFolderCard(isLogin: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(CardSize)
            .noRippleClickable(enabled = isLogin) { onClick() },
        verticalArrangement = Arrangement.spacedBy(CardTextSpacing),
    ) {
        Box(
            modifier = Modifier
                .size(CardSize)
                .border(width = 1.dp, color = WishBoardTheme.colors.gray100, shape = CardShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_plus_circle_gray),
                contentDescription = null,
                tint = Color.Unspecified,
            )
        }

        CardName(
            name = stringResource(id = R.string.wish_item_link_sharing_upload_new_folder),
            color = WishBoardTheme.colors.gray300,
        )
    }
}

@Composable
private fun FolderCard(folder: FolderItem, isSelected: Boolean, onClick: (FolderItem) -> Unit) {
    Column(
        modifier = Modifier
            .width(CardSize)
            .noRippleClickable { onClick(folder) },
        verticalArrangement = Arrangement.spacedBy(CardTextSpacing),
    ) {
        CardImage(isSelected = isSelected) {
            Image(
                model = folder.thumbnail,
                modifier = Modifier.size(CardSize),
                alphaColor = cardDimColor(isSelected),
            )
        }

        CardName(
            name = folder.name,
            color = if (isSelected) WishBoardTheme.colors.gray700 else WishBoardTheme.colors.gray200,
        )
    }
}

/**
 * 컬렉션 카드. 안에 선택된 폴더가 있으면 선택 상태로, 둘째 줄에 그 폴더명을 보여준다.
 * 이미지와 글자는 선택 상태에서 하는 일이 달라 누르는 영역을 나눈다. 둘 사이 여백은 글자 영역에 속한다.
 */
@Composable
private fun CollectionCard(
    collection: FolderEntry.Collection,
    selectedFolder: FolderItem?,
    onClickImage: () -> Unit,
    onClickTexts: () -> Unit,
) {
    val isSelected = collection.isSelectedBy(selectedFolder)
    val nameColor = if (isSelected) WishBoardTheme.colors.gray700 else WishBoardTheme.colors.gray200
    val nameStyle = cardNameStyle()

    Column(
        // 이미지는 안쪽 클릭 영역이 먼저 받고, 나머지(여백과 글자)는 여기서 받는다.
        modifier = Modifier
            .width(CardSize)
            .noRippleClickable { onClickTexts() },
        verticalArrangement = Arrangement.spacedBy(CardTextSpacing),
    ) {
        Box(modifier = Modifier.noRippleClickable { onClickImage() }) {
            CardImage(isSelected = isSelected) {
                CollectionThumbnailGrid(
                    thumbnails = collection.folders.map { it.thumbnail.ifEmpty { null } },
                    modifier = Modifier
                        .size(CardSize)
                        .coloredForeground(cardDimColor(isSelected))
                        // 칸 사이로 비치는 흰 선
                        .background(WishBoardTheme.colors.white),
                    cellSpacing = 1.dp,
                    cellShape = RectangleShape,
                    blankCellColor = WishBoardTheme.colors.white,
                )
            }
        }

        Column(
            modifier = Modifier.width(CardSize),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // ">"가 먼저 자리를 차지하고, 남는 너비 안에서 이름만 말줄임한다.
            Row(
                modifier = Modifier.width(CardSize),
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    modifier = Modifier.weight(1f, fill = false),
                    text = collection.name,
                    style = nameStyle,
                    color = nameColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = " >",
                    style = nameStyle,
                    color = nameColor,
                    maxLines = 1,
                    softWrap = false,
                )
            }

            Text(
                text = collection.caption(selectedFolder),
                style = WishBoardTheme.typography.suitD3.copy(fontSize = 10.sp, lineHeight = CardTextLineHeight),
                color = if (isSelected) WishBoardTheme.colors.green700 else WishBoardTheme.colors.gray300,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** 폴더·컬렉션 카드의 이미지 자리. 선택 상태면 가운데에 체크를 얹는다. */
@Composable
private fun CardImage(isSelected: Boolean, image: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(CardSize)
            .clip(CardShape),
        contentAlignment = Alignment.Center,
    ) {
        image()

        if (isSelected) {
            Icon(
                painter = painterResource(id = R.drawable.ic_check_white),
                contentDescription = "선택됨",
                tint = Color.Unspecified,
            )
        }
    }
}

@Composable
private fun cardDimColor(isSelected: Boolean): Color =
    if (isSelected) WishBoardTheme.colors.blackAlpha70 else WishBoardTheme.colors.blackAlpha30

@Composable
private fun cardNameStyle(): TextStyle = WishBoardTheme.typography.suitH6.copy(lineHeight = CardTextLineHeight)

@Composable
private fun CardName(name: String, color: Color) {
    Text(
        modifier = Modifier.width(CardSize),
        text = name,
        style = cardNameStyle(),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
    )
}

private val previewCollection = FolderEntry.Collection(
    id = 1L,
    name = "신발",
    folders = listOf(
        FolderItem(id = 1L, name = "운동화"),
        FolderItem(id = 2L, name = "구두"),
        FolderItem(id = 3L, name = "부츠"),
    ),
)

private val previewEmptyCollection = FolderEntry.Collection(id = 2L, name = "여름 옷")

private val previewEntries = listOf(
    previewCollection,
    FolderEntry.Folder(FolderItem(id = 1L, name = "가방")),
    FolderEntry.Folder(FolderItem(id = 4L, name = "악세서리")),
)

@Composable
private fun PreviewLinkSharingFolderRowContent(
    entries: List<FolderEntry> = previewEntries,
    browsingCollectionId: Long? = null,
    selectedFolder: FolderItem? = null,
) {
    LinkSharingFolderRow(
        modifier = Modifier.padding(vertical = 8.dp),
        entries = entries,
        browsingCollectionId = browsingCollectionId,
        selectedFolder = selectedFolder,
        isLogin = true,
        onClickFolder = {},
        onClickCollection = {},
        onClickCollectionTexts = {},
        onClickBack = {},
        onClickNewFolder = {},
    )
}

@Preview(showBackground = true)
@Composable
private fun PreviewLinkSharingFolderRowUnselected() {
    PreviewLinkSharingFolderRowContent()
}

@Preview(showBackground = true)
@Composable
private fun PreviewLinkSharingFolderRowCollectionSelected() {
    PreviewLinkSharingFolderRowContent(selectedFolder = previewCollection.folders.first())
}

@Preview(showBackground = true)
@Composable
private fun PreviewLinkSharingFolderRowInCollection() {
    PreviewLinkSharingFolderRowContent(
        browsingCollectionId = previewCollection.id,
        selectedFolder = previewCollection.folders.first(),
    )
}

@Preview(showBackground = true)
@Composable
private fun PreviewLinkSharingFolderRowEmptyCollection() {
    val entries = listOf(previewEmptyCollection)

    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        PreviewLinkSharingFolderRowContent(entries = entries)
        PreviewLinkSharingFolderRowContent(entries = entries, browsingCollectionId = previewEmptyCollection.id)
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewLinkSharingFolderRowLongNames() {
    val folder = FolderItem(id = 1L, name = "아주아주 긴 이름을 가진 겨울 니트 폴더")
    val collection = FolderEntry.Collection(id = 3L, name = "아주아주 긴 이름의 겨울 옷장 컬렉션", folders = listOf(folder))
    val entries = listOf(
        collection,
        FolderEntry.Folder(FolderItem(id = 5L, name = "아주아주 긴 이름의 최상위 폴더")),
    )

    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        PreviewLinkSharingFolderRowContent(entries = entries)
        PreviewLinkSharingFolderRowContent(entries = entries, selectedFolder = folder)
        PreviewLinkSharingFolderRowContent(entries = entries, browsingCollectionId = collection.id)
    }
}
