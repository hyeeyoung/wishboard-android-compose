package com.hyeeyoung.wishboard.presentation.folder

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.config.navigation.screen.MainScreen
import com.hyeeyoung.wishboard.designsystem.component.WishBoardEmptyView
import com.hyeeyoung.wishboard.designsystem.component.WishBoardGlobalSnackbarMessage
import com.hyeeyoung.wishboard.designsystem.component.button.WishBoardIconButton
import com.hyeeyoung.wishboard.designsystem.component.dialog.model.DialogData
import com.hyeeyoung.wishboard.designsystem.component.dialog.model.ModalData
import com.hyeeyoung.wishboard.designsystem.component.dialog.screen.WishBoardTwoButtonDialog
import com.hyeeyoung.wishboard.designsystem.component.dialog.temp.WishBoardModal
import com.hyeeyoung.wishboard.designsystem.component.image.Image
import com.hyeeyoung.wishboard.designsystem.component.image.WishBoardInitialPlaceHolder
import com.hyeeyoung.wishboard.designsystem.component.loading.ThreeDotsLoadingView
import com.hyeeyoung.wishboard.designsystem.component.topbar.WishBoardMainTopBar
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntryType
import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import com.hyeeyoung.wishboard.presentation.folder.model.FolderTabUiModel
import com.hyeeyoung.wishboard.presentation.paywall.PaywallEntryPoint
import com.hyeeyoung.wishboard.presentation.util.WishBoardPullToRefreshBox
import com.hyeeyoung.wishboard.presentation.util.extension.navigateIfResumed
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable
import com.hyeeyoung.wishboard.presentation.util.extension.rememberModalLauncher
import com.hyeeyoung.wishboard.presentation.util.getFakeLoadingPagingData
import com.hyeeyoung.wishboard.presentation.util.getFakePagingData
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderScreen(
    wishNavController: NavHostController,
    viewModel: FolderViewModel = hiltViewModel(),
) {
    val folders = viewModel.folders.collectAsLazyPagingItems()
    val uiModel by viewModel.uiModel.collectAsStateWithLifecycle()
    var modalData by remember { mutableStateOf<ModalData.Modal?>(null) }
    var isCollectionGuideOpen by remember { mutableStateOf(false) }
    val lazyGridState = rememberLazyGridState()
    val lifecycleOwner = LocalLifecycleOwner.current

    // 바텀시트는 별도 창이라 열어 둔 채 이동하면 결제 유도 화면 위에 남으므로, 먼저 닫고 이동한다.
    val navigateToPaywall = {
        modalData = null
        isCollectionGuideOpen = false
        wishNavController.navigate(MainScreen.Paywall.routeOf(PaywallEntryPoint.COLLECTION.name))
    }

    WishBoardGlobalSnackbarMessage(snackbarChannel = viewModel.snackBarChannel)

    MainScreen.Folder.ScrollToTopEffect(lazyGridState)

    LaunchedEffect(Unit) {
        viewModel.refreshFolderListTrigger.collectLatest {
            folders.refresh()
            if (folders.itemCount > 0 && folders.loadState.refresh !is LoadState.Loading) {
                lazyGridState.scrollToItem(0)
            }
        }
    }

    FolderScreen(
        uiModel = uiModel,
        folders = folders,
        lazyGridState = lazyGridState,
        onClickFolder = { folder ->
            wishNavController.navigateIfResumed(
                lifecycleOwner = lifecycleOwner,
                route = "${MainScreen.FolderDetail.route}/${folder.id}/${folder.name}",
            )
        },
        onClickCollection = { collection ->
            wishNavController.navigateIfResumed(
                lifecycleOwner = lifecycleOwner,
                route = "${MainScreen.CollectionDetail.route}/${collection.id}/${Uri.encode(collection.name)}",
            )
        },
        deleteEntry = { type, id ->
            viewModel.deleteEntry(
                type = type,
                id = id,
                afterSuccess = {
                    folders.refresh()
                },
            )
        },
        showModal = { modal: ModalData.Modal ->
            modalData = modal
        },
        clearModalData = {
            viewModel.clearModalData()
        },
        checkPlusSubscription = viewModel::checkPlusSubscription,
        onClickReorder = {
            wishNavController.navigate(route = MainScreen.FolderOrder.route)
        },
        onClickEditThumbnail = { folderId, folderName, thumbnailUrl ->
            // 더보기 모달(ModalActivity)의 결과 콜백에서 호출되는데, 이때 화면은 아직 RESUMED가 아니라서
            // navigateIfResumed를 쓰면 이동이 무시된다.
            wishNavController.navigate(
                route = "${MainScreen.FolderThumbnail.route}/$folderId/${Uri.encode(folderName)}" +
                    "?${MainScreen.FolderThumbnail.ARG_THUMBNAIL_URL}=${Uri.encode(thumbnailUrl)}",
            )
        },
    )

    WishBoardModal(
        isOpen = isCollectionGuideOpen,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        onDismissRequest = { isCollectionGuideOpen = false },
        content = {
            CollectionGuideModalContent(onClickClose = { isCollectionGuideOpen = false })
        },
    )

    WishBoardModal(
        isOpen = modalData != null,
        titleRes = modalData?.title ?: return,
        onDismissRequest = {
            modalData = null
        },
        content = {
            when (val data = modalData) {
                is ModalData.Modal.NewFolderOrCollection -> {
                    var selectedType by remember { mutableStateOf(FolderEntryType.FOLDER) }
                    val isCollectionSelected = selectedType == FolderEntryType.COLLECTION

                    FolderUploadModalContent(
                        folderName = null,
                        uploadState = uiModel.addState,
                        existingFolderName = uiModel.existingFolderName,
                        placeholderRes = if (isCollectionSelected) {
                            R.string.modal_collection_upload_placeholder
                        } else {
                            R.string.modal_folder_upload_placeholder
                        },
                        errorMsgRes = if (isCollectionSelected) {
                            R.string.modal_collection_upload_error
                        } else {
                            R.string.modal_folder_upload_error
                        },
                        headerContent = {
                            FolderEntryTypeSelector(
                                selectedType = selectedType,
                                onSelectType = { type ->
                                    if (type == selectedType) return@FolderEntryTypeSelector

                                    when (type) {
                                        FolderEntryType.FOLDER -> {
                                            selectedType = type
                                            viewModel.clearExistingName()
                                        }

                                        // 컬렉션은 Plus 전용이라, 미구독 유저가 고르면 결제 유도 화면으로 보낸다.
                                        FolderEntryType.COLLECTION -> viewModel.checkPlusSubscription { isSubscriber ->
                                            if (isSubscriber) {
                                                selectedType = type
                                                viewModel.clearExistingName()
                                            } else {
                                                navigateToPaywall()
                                            }
                                        }
                                    }
                                },
                                onClickGuide = { isCollectionGuideOpen = true },
                            )
                        },
                        onClickComplete = { name ->
                            viewModel.createEntry(
                                type = selectedType,
                                name = name,
                                afterSuccess = {
                                    modalData = null
                                    folders.refresh()
                                },
                                onMembershipRequired = navigateToPaywall,
                            )
                        },
                    )
                }

                is ModalData.Modal.FolderNameEdit -> {
                    FolderUploadModalContent(
                        folderName = data.folderName,
                        uploadState = uiModel.updateState,
                        existingFolderName = uiModel.existingFolderName,
                        onClickComplete = { name ->
                            viewModel.updateName(
                                type = FolderEntryType.FOLDER,
                                id = data.folderId,
                                name = name,
                                afterSuccess = {
                                    modalData = null
                                    folders.refresh()
                                },
                                onMembershipRequired = navigateToPaywall,
                            )
                        },
                    )
                }

                is ModalData.Modal.CollectionNameEdit -> {
                    FolderUploadModalContent(
                        folderName = data.collectionName,
                        uploadState = uiModel.updateState,
                        existingFolderName = uiModel.existingFolderName,
                        placeholderRes = R.string.modal_collection_upload_placeholder,
                        errorMsgRes = R.string.modal_collection_upload_error,
                        onClickComplete = { name ->
                            viewModel.updateName(
                                type = FolderEntryType.COLLECTION,
                                id = data.collectionId,
                                name = name,
                                afterSuccess = {
                                    modalData = null
                                    folders.refresh()
                                },
                                onMembershipRequired = navigateToPaywall,
                            )
                        },
                    )
                }

                else -> {}
            }
        },
    )
}

@Composable
fun FolderScreen(
    uiModel: FolderTabUiModel,
    folders: LazyPagingItems<FolderEntry>,
    lazyGridState: LazyGridState,
    onClickFolder: (FolderItem) -> Unit,
    onClickCollection: (FolderEntry.Collection) -> Unit,
    deleteEntry: (type: FolderEntryType, id: Long?) -> Unit,
    showModal: (ModalData.Modal) -> Unit,
    onClickReorder: () -> Unit,
    onClickEditThumbnail: (folderId: Long, folderName: String, thumbnailUrl: String) -> Unit,
    clearModalData: () -> Unit,
    checkPlusSubscription: (onResult: (isSubscriber: Boolean) -> Unit) -> Unit,
) {
    var dialogData by remember { mutableStateOf<DialogData?>(null) }
    val context = LocalContext.current
    val modalLauncher = rememberModalLauncher(
        afterExtraOptionInput = { data ->
            clearModalData()

            if (data is ModalData.OptionModal.FolderMore) {
                onClickEditThumbnail(data.folderId, data.folderName, data.folderThumbnail)
            }
        },
    ) { isTopOption, data ->
        clearModalData()

        when (data) {
            is ModalData.OptionModal.FolderMore -> {
                if (isTopOption) {
                    showModal(ModalData.Modal.FolderNameEdit(folderId = data.folderId, folderName = data.folderName))
                } else {
                    dialogData = DialogData.FolderDelete(folderId = data.folderId)
                }
            }

            is ModalData.OptionModal.CollectionMore -> {
                if (isTopOption) {
                    showModal(
                        ModalData.Modal.CollectionNameEdit(
                            collectionId = data.collectionId,
                            collectionName = data.collectionName,
                        ),
                    )
                } else {
                    dialogData = DialogData.CollectionDelete(collectionId = data.collectionId)
                }
            }

            else -> {}
        }
    }

    val canReorder = folders.itemCount >= 2 &&
        folders.loadState.refresh is LoadState.NotLoading

    // 최초 진입 시의 로딩만 전체 화면 로딩뷰로 보여주고, 이후 당겨서 새로고침할 때는 보여주지 않는다.
    var hasLoadedOnce by remember { mutableStateOf(false) }
    LaunchedEffect(folders.loadState.refresh) {
        if (folders.loadState.refresh !is LoadState.Loading) {
            hasLoadedOnce = true
        }
    }
    val isFirstLoading = !hasLoadedOnce && folders.loadState.refresh is LoadState.Loading

    WishBoardTwoButtonDialog(
        dialogData = dialogData,
        onClickConfirm = {
            when (val data = dialogData) {
                is DialogData.FolderDelete -> deleteEntry(FolderEntryType.FOLDER, data.folderId)

                is DialogData.CollectionDelete -> deleteEntry(FolderEntryType.COLLECTION, data.collectionId)

                else -> {}
            }
        },
        onDismissRequest = { dialogData = null },
    )

    Scaffold(topBar = {
        WishBoardMainTopBar(
            titleRes = R.string.folder,
            endComponent = {
                Row(modifier = Modifier.padding(end = 13.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (canReorder) {
                        WishBoardIconButton(
                            iconRes = R.drawable.ic_sort,
                            size = 30.dp,
                            contentDescription = "폴더 정렬",
                            onClick = {
                                onClickReorder()
                            },
                        )
                    }

                    WishBoardIconButton(
                        iconRes = R.drawable.ic_plus,
                        size = 30.dp,
                        contentDescription = "폴더 또는 컬렉션 추가",
                        onClick = {
                            clearModalData()
                            showModal(ModalData.Modal.NewFolderOrCollection)
                        },
                    )
                }
            },
        )
    }) { paddingValues ->
        val contentModifier = Modifier
            .fillMaxSize()
            .background(WishBoardTheme.colors.white)
            .padding(top = paddingValues.calculateTopPadding(), start = 8.dp, end = 8.dp)

        WishBoardPullToRefreshBox(
            loadState = folders.loadState.refresh,
            onRefresh = {
                folders.refresh()
            },
        ) {
            if (isFirstLoading) {
                Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                    ThreeDotsLoadingView()
                }
            } else if (
                folders.itemCount == 0 &&
                folders.loadState.refresh is LoadState.NotLoading &&
                folders.loadState.append.endOfPaginationReached
            ) {
                LazyColumn(
                    modifier = contentModifier,
                    verticalArrangement = Arrangement.Center,
                ) {
                    item {
                        WishBoardEmptyView(modifier = contentModifier, guideTextRes = R.string.empty_folder_guide_text)
                    }
                }
            } else {
                LazyVerticalGrid(
                    modifier = contentModifier,
                    state = lazyGridState,
                    columns = GridCells.Fixed(2),
                ) {
                    // 폴더와 컬렉션은 ID가 겹칠 수 있어 종류까지 포함한 key를 쓴다.
                    items(count = folders.itemCount, key = folders.itemKey { it.key }) { idx ->
                        when (val entry = folders[idx]) {
                            is FolderEntry.Folder -> FolderItem(
                                folder = entry.folder,
                                onClickFolder = {
                                    onClickFolder(entry.folder)
                                },
                                onClickMore = { selectedFolder ->
                                    ModalData.OptionModal.FolderMore(
                                        folderId = selectedFolder.id,
                                        folderName = selectedFolder.name,
                                        folderThumbnail = selectedFolder.thumbnail,
                                    )
                                        .openModal(context = context, resultLauncher = modalLauncher)
                                },
                            )

                            is FolderEntry.Collection -> CollectionItem(
                                collection = entry,
                                onClickCollection = {
                                    onClickCollection(entry)
                                },
                                onClickMore = {
                                    // 컬렉션명 수정은 Plus 전용이라, 구독이 끝난 유저에게는 삭제만 보여준다.
                                    checkPlusSubscription { isSubscriber ->
                                        ModalData.OptionModal.CollectionMore(
                                            collectionId = entry.id,
                                            collectionName = entry.name,
                                            isDeleteOnly = !isSubscriber,
                                        )
                                            .openModal(context = context, resultLauncher = modalLauncher)
                                    }
                                },
                            )

                            null -> {}
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FolderItem(folder: FolderItem, onClickFolder: () -> Unit, onClickMore: (FolderItem) -> Unit) {
    FolderEntryCard(
        name = folder.name,
        countText = stringResource(id = R.string.folder_wish_item_count, folder.numOfWishItem),
        onClick = onClickFolder,
        onClickMore = { onClickMore(folder) },
        thumbnail = {
            Image(
                model = folder.thumbnail,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp)),
                placeHolder = { modifier ->
                    WishBoardInitialPlaceHolder(modifier = modifier)
                },
            )
        },
    )
}

/** 컬렉션 카드. 폴더 카드와 같은 크기이고, 대표 사진 자리에 안에 든 폴더의 사진을 2x2 격자로 보여준다. */
@Composable
fun CollectionItem(collection: FolderEntry.Collection, onClickCollection: () -> Unit, onClickMore: () -> Unit) {
    FolderEntryCard(
        name = collection.name,
        countText = stringResource(id = R.string.collection_folder_count, collection.folderCount),
        onClick = onClickCollection,
        onClickMore = onClickMore,
        thumbnail = {
            CollectionThumbnailGrid(thumbnails = collection.thumbnails)
        },
    )
}

@Composable
private fun FolderEntryCard(
    name: String,
    countText: String,
    onClick: () -> Unit,
    onClickMore: () -> Unit,
    thumbnail: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .noRippleClickable { onClick() },
    ) {
        thumbnail()

        Row(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 16.dp)
                    .weight(1f),
            ) {
                Text(
                    text = name,
                    style = WishBoardTheme.typography.suitB2,
                    color = WishBoardTheme.colors.gray700,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    modifier = Modifier.padding(top = 6.dp),
                    text = countText,
                    style = WishBoardTheme.typography.suitD3,
                    color = WishBoardTheme.colors.gray300,
                )
            }

            Icon(
                modifier = Modifier
                    .noRippleClickable { onClickMore() }
                    .padding(start = 4.dp),
                painter = painterResource(id = R.drawable.ic_more),
                contentDescription = "더보기",
                tint = WishBoardTheme.colors.gray200,
            )
        }
    }
}

@Preview
@Composable
fun PreviewFolderScreen() {
    val folder = FolderItem(
        id = 1L,
        name = "아우터",
        thumbnail = "https://url.kr/8vwf1e",
        numOfWishItem = 1,
    )

    FolderScreen(
        uiModel = FolderTabUiModel(),
        folders = getFakePagingData(
            listOf<FolderEntry>(
                FolderEntry.Collection(
                    id = 1L,
                    name = "신발",
                    folderCount = 3,
                    thumbnails = listOf("https://url.kr/8vwf1e", null, "https://url.kr/8vwf1e"),
                ),
            ) + List(7) { index: Int ->
                FolderEntry.Folder(folder.copy(id = index.toLong()))
            },
        ),
        lazyGridState = LazyGridState(),
        onClickFolder = {},
        onClickCollection = {},
        deleteEntry = { _, _ -> },
        showModal = {},
        clearModalData = {},
        checkPlusSubscription = {},
        onClickReorder = {},
        onClickEditThumbnail = { _, _, _ -> },
    )
}

@Preview
@Composable
fun PreviewFolderScreenFirstLoading() {
    FolderScreen(
        uiModel = FolderTabUiModel(),
        folders = getFakeLoadingPagingData(),
        lazyGridState = LazyGridState(),
        onClickFolder = {},
        onClickCollection = {},
        deleteEntry = { _, _ -> },
        showModal = {},
        clearModalData = {},
        checkPlusSubscription = {},
        onClickReorder = {},
        onClickEditThumbnail = { _, _, _ -> },
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewFolderItem() {
    val folder = FolderItem(
        id = 1L,
        name = "Bean Ring Gold",
        thumbnail = "https://url.kr/8vwf1e",
        numOfWishItem = 1,
    )

    FolderItem(
        folder = folder,
        onClickFolder = {},
        onClickMore = {},
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewCollectionItem() {
    CollectionItem(
        collection = FolderEntry.Collection(
            id = 1L,
            name = "신발",
            folderCount = 12,
            thumbnails = listOf("https://url.kr/8vwf1e", "https://url.kr/8vwf1e", null),
        ),
        onClickCollection = {},
        onClickMore = {},
    )
}
