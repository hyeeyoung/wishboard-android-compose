package com.hyeeyoung.wishboard.presentation.folder

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.designsystem.component.WishBoardEmptyView
import com.hyeeyoung.wishboard.designsystem.component.dialog.temp.ModalTitle
import com.hyeeyoung.wishboard.designsystem.component.divider.WishBoardDivider
import com.hyeeyoung.wishboard.designsystem.component.image.Image
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable

private val NestedFolderIndent = 20.dp

/**
 * 리스트가 소비하고 남은 스크롤/플링을 부모(바텀시트)로 전달하지 않아,
 * 리스트 스크롤이 시트를 내리는 드래그 제스처로 인식되지 않도록 한다.
 */
private val consumeRemainingScrollConnection = object : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

@Composable
fun FolderListModalContent(
    selectedFolderId: Long?,
    entries: List<FolderEntry>,
    onClickFolder: (FolderItem, FolderEntry.Collection?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var selectedId by remember { mutableStateOf(selectedFolderId) }
    var expandedCollectionIds by remember {
        mutableStateOf(initialExpandedCollectionIds(entries, selectedFolderId))
    }
    // 폴더 리스트 바텀시트의 전체 높이가 디바이스(화면) 높이의 2/3가 되도록, 시트가 따로 차지하는 내비게이션 바 높이는 제외한다.
    val density = LocalDensity.current
    val windowHeight = with(density) { LocalView.current.rootView.height.toDp() }
        .takeIf { it > 0.dp } ?: LocalConfiguration.current.screenHeightDp.dp
    val navigationBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val sheetHeight = windowHeight * 2 / 3 - navigationBarHeight
    Column(modifier = Modifier.height(sheetHeight)) {
        ModalTitle(
            title = stringResource(id = R.string.folder),
            onDismissRequest = onDismissRequest,
        )

        if (entries.isEmpty()) {
            Spacer(modifier = Modifier.weight(1f))

            WishBoardEmptyView(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .background(WishBoardTheme.colors.white),
                guideTextRes = R.string.empty_folder_guide_text,
            )

            Spacer(modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier
                    // ModalTitle 높이(45dp)와 합쳐 Figma의 리스트 시작 위치(시트 상단에서 50dp)에 맞춘다.
                    .padding(top = 5.dp)
                    .background(WishBoardTheme.colors.white)
                    .nestedScroll(consumeRemainingScrollConnection),
                contentPadding = PaddingValues(bottom = 64.dp),
            ) {
                // 폴더와 컬렉션은 ID가 겹칠 수 있어 종류가 담긴 key를 쓴다.
                itemsIndexed(entries, key = { _, entry -> entry.key }) { idx, entry ->
                    when (entry) {
                        is FolderEntry.Collection -> CollectionSection(
                            collection = entry,
                            isExpanded = entry.id in expandedCollectionIds,
                            selectedFolderId = selectedId,
                            onToggle = {
                                expandedCollectionIds =
                                    if (entry.id in expandedCollectionIds) {
                                        expandedCollectionIds - entry.id
                                    } else {
                                        expandedCollectionIds + entry.id
                                    }
                            },
                            onClickFolder = { folder ->
                                selectedId = folder.id
                                onClickFolder(folder, entry)
                            },
                        )

                        is FolderEntry.Folder -> HorizontalFolderItem(
                            folder = entry.folder,
                            isSelected = entry.folder.id == selectedId,
                            onClickFolder = { folder ->
                                selectedId = folder.id
                                onClickFolder(folder, null)
                            },
                        )
                    }

                    if (idx != entries.lastIndex) WishBoardDivider()
                }
            }
        }
    }
}

/** 컬렉션 행과 그 안의 폴더들. 안의 폴더는 펼치고 접을 때 높이가 늘고 줄면서 나타나고 사라진다. */
@Composable
private fun CollectionSection(
    collection: FolderEntry.Collection,
    isExpanded: Boolean,
    selectedFolderId: Long?,
    onToggle: () -> Unit,
    onClickFolder: (FolderItem) -> Unit,
) {
    Column {
        HorizontalCollectionItem(name = collection.name, isExpanded = isExpanded, onClick = onToggle)

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
        ) {
            Column {
                collection.folders.forEachIndexed { idx, folder ->
                    // 같은 컬렉션 안의 폴더 행 사이 구분선은 행과 똑같이 들여쓴다.
                    Box(modifier = Modifier.padding(start = if (idx > 0) NestedFolderIndent else 0.dp)) {
                        WishBoardDivider()
                    }

                    HorizontalFolderItem(
                        folder = folder,
                        isSelected = folder.id == selectedFolderId,
                        startIndent = NestedFolderIndent,
                        onClickFolder = onClickFolder,
                    )
                }
            }
        }
    }
}

/** 컬렉션은 고를 수 없어 선택 아이콘 대신 펼침 화살표를 보여주며, 행을 누르면 펼치거나 접는다. */
@Composable
private fun HorizontalCollectionItem(name: String, isExpanded: Boolean, onClick: () -> Unit) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "collectionChevronRotation",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .noRippleClickable { onClick() }
            .padding(horizontal = dimensionResource(id = R.dimen.spacing_base), vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(color = WishBoardTheme.colors.gray50, shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            CollectionIcon(modifier = Modifier.width(15.dp), tint = WishBoardTheme.colors.gray150)
        }

        Text(
            modifier = Modifier
                .padding(start = 10.dp)
                .weight(1f),
            text = name,
            style = WishBoardTheme.typography.suitD2,
            color = WishBoardTheme.colors.gray700,
        )

        Spacer(modifier = Modifier.size(10.dp))
        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            Icon(
                modifier = Modifier
                    .size(width = 12.dp, height = 7.5.dp)
                    .rotate(chevronRotation),
                painter = painterResource(id = R.drawable.ic_chevron_down),
                contentDescription = null,
                tint = WishBoardTheme.colors.gray200,
            )
        }
    }
}

@Composable
fun HorizontalFolderItem(
    folder: FolderItem,
    isSelected: Boolean,
    onClickFolder: (FolderItem) -> Unit,
    startIndent: Dp = 0.dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startIndent)
            .padding(horizontal = dimensionResource(id = R.dimen.spacing_base), vertical = 8.dp)
            .noRippleClickable { onClickFolder(folder) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            model = folder.thumbnail,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape),
        )

        Text(
            modifier = Modifier
                .padding(start = 10.dp)
                .weight(1f),
            text = folder.name,
            style = WishBoardTheme.typography.suitD2,
            color = WishBoardTheme.colors.gray700,
        )

        Spacer(modifier = Modifier.size(10.dp))
        Icon(
            modifier = Modifier.size(24.dp),
            painter = painterResource(
                id = if (isSelected) R.drawable.ic_folder_check_on else R.drawable.ic_folder_check_off,
            ),
            contentDescription = null,
            tint = Color.Unspecified,
        )
    }
}

private val previewEntries = listOf(
    FolderEntry.Collection(
        id = 1L,
        name = "옷",
        folders = listOf(FolderItem(id = 1L, name = "아우터"), FolderItem(id = 2L, name = "상의")),
    ),
    FolderEntry.Folder(FolderItem(id = 3L, name = "운동화")),
    FolderEntry.Folder(FolderItem(id = 4L, name = "가방")),
)

@Preview(showBackground = true)
@Composable
private fun PreviewFolderListModalContentCollapsed() {
    FolderListModalContent(
        selectedFolderId = 3L,
        entries = previewEntries,
        onClickFolder = { _, _ -> },
        onDismissRequest = {},
    )
}

@Preview(showBackground = true)
@Composable
private fun PreviewFolderListModalContentExpanded() {
    FolderListModalContent(
        selectedFolderId = 2L,
        entries = previewEntries,
        onClickFolder = { _, _ -> },
        onDismissRequest = {},
    )
}
