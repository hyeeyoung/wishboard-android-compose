package com.hyeeyoung.wishboard.presentation.folder

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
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
import com.hyeeyoung.wishboard.designsystem.component.WishBoardGlobalSnackbarMessage
import com.hyeeyoung.wishboard.designsystem.component.button.WishBoardIconButton
import com.hyeeyoung.wishboard.designsystem.component.dialog.model.DialogData
import com.hyeeyoung.wishboard.designsystem.component.dialog.model.ModalData
import com.hyeeyoung.wishboard.designsystem.component.dialog.screen.WishBoardTwoButtonDialog
import com.hyeeyoung.wishboard.designsystem.component.dialog.temp.WishBoardModal
import com.hyeeyoung.wishboard.designsystem.component.loading.ThreeDotsLoadingView
import com.hyeeyoung.wishboard.designsystem.component.topbar.WishBoardTopBar
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntryType
import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import com.hyeeyoung.wishboard.presentation.paywall.PaywallEntryPoint
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardTopBarModel
import com.hyeeyoung.wishboard.presentation.util.WishBoardPullToRefreshBox
import com.hyeeyoung.wishboard.presentation.util.extension.navigateIfResumed
import com.hyeeyoung.wishboard.presentation.util.extension.rememberModalLauncher
import com.hyeeyoung.wishboard.presentation.util.extension.rippleClickable
import com.hyeeyoung.wishboard.presentation.util.extension.safePopBackStack
import com.hyeeyoung.wishboard.presentation.util.getFakeLoadingPagingData
import com.hyeeyoung.wishboard.presentation.util.getFakePagingData
import kotlinx.coroutines.flow.collectLatest

/** 컬렉션 상세. 컬렉션에 들어 있는 폴더를 보여주고, 폴더를 추가 · 수정 · 삭제한다. */
@Composable
fun CollectionDetailScreen(
    navController: NavHostController,
    viewModel: CollectionDetailViewModel = hiltViewModel(),
) {
    val folders = viewModel.folders.collectAsLazyPagingItems()
    val uiModel by viewModel.uiModel.collectAsStateWithLifecycle()
    val collectionName by viewModel.collectionName.collectAsStateWithLifecycle()
    var modalData by remember { mutableStateOf<ModalData.Modal?>(null) }
    val lazyGridState = rememberLazyGridState()
    val lifecycleOwner = LocalLifecycleOwner.current

    // 바텀시트는 별도 창이라 열어 둔 채 이동하면 결제 유도 화면 위에 남으므로, 먼저 닫고 이동한다.
    val navigateToPaywall = {
        modalData = null
        navController.navigate(MainScreen.Paywall.routeOf(PaywallEntryPoint.COLLECTION.name))
    }

    val afterFolderChanged = {
        modalData = null
        folders.refresh()
        viewModel.notifyCollectionChanged()
    }

    WishBoardGlobalSnackbarMessage(snackbarChannel = viewModel.snackBarChannel)

    LaunchedEffect(Unit) {
        viewModel.refreshFolderListTrigger.collectLatest {
            folders.refresh()
        }
    }

    CollectionDetailScreen(
        collectionName = collectionName,
        folders = folders,
        lazyGridState = lazyGridState,
        onClickBack = navController::safePopBackStack,
        onClickAddFolder = {
            // 컬렉션 안 폴더는 Plus 전용이라, 미구독(구독 해지) 유저는 결제 유도 화면으로 보낸다.
            viewModel.checkPlusSubscription { isSubscriber ->
                if (isSubscriber) {
                    viewModel.clearModalData()
                    modalData = ModalData.Modal.NewFolder(folderName = "")
                } else {
                    navigateToPaywall()
                }
            }
        },
        onClickFolder = { folder ->
            navController.navigateIfResumed(
                lifecycleOwner = lifecycleOwner,
                route = "${MainScreen.FolderDetail.route}/${folder.id}/${Uri.encode(folder.name)}" +
                    "?${MainScreen.FolderDetail.ARG_COLLECTION_NAME}=${Uri.encode(collectionName)}",
            )
        },
        deleteFolder = { id ->
            viewModel.deleteEntry(type = FolderEntryType.FOLDER, id = id, afterSuccess = afterFolderChanged)
        },
        showModal = { modal: ModalData.Modal ->
            modalData = modal
        },
        clearModalData = viewModel::clearModalData,
        checkPlusSubscription = viewModel::checkPlusSubscription,
        onClickEditThumbnail = { folderId, folderName, thumbnailUrl ->
            // 더보기 모달(ModalActivity)의 결과 콜백에서 호출되는데, 이때 화면은 아직 RESUMED가 아니라서
            // navigateIfResumed를 쓰면 이동이 무시된다.
            navController.navigate(
                route = "${MainScreen.FolderThumbnail.route}/$folderId/${Uri.encode(folderName)}" +
                    "?${MainScreen.FolderThumbnail.ARG_THUMBNAIL_URL}=${Uri.encode(thumbnailUrl)}",
            )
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
                is ModalData.Modal.NewFolder -> {
                    FolderUploadModalContent(
                        folderName = null,
                        uploadState = uiModel.addState,
                        existingFolderName = uiModel.existingFolderName,
                        onClickComplete = { name ->
                            viewModel.createEntry(
                                type = FolderEntryType.FOLDER,
                                name = name,
                                collectionId = viewModel.collectionId,
                                afterSuccess = afterFolderChanged,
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
                                afterSuccess = afterFolderChanged,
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
fun CollectionDetailScreen(
    collectionName: String,
    folders: LazyPagingItems<FolderItem>,
    lazyGridState: LazyGridState,
    onClickBack: () -> Unit,
    onClickAddFolder: () -> Unit,
    onClickFolder: (FolderItem) -> Unit,
    deleteFolder: (id: Long?) -> Unit,
    showModal: (ModalData.Modal) -> Unit,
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

        if (data is ModalData.OptionModal.FolderMore) {
            if (isTopOption) {
                showModal(ModalData.Modal.FolderNameEdit(folderId = data.folderId, folderName = data.folderName))
            } else {
                dialogData = DialogData.FolderDelete(folderId = data.folderId)
            }
        }
    }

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
            (dialogData as? DialogData.FolderDelete)?.let { deleteFolder(it.folderId) }
        },
        onDismissRequest = { dialogData = null },
    )

    Scaffold(topBar = {
        WishBoardTopBar(
            topBarModel = WishBoardTopBarModel(
                title = collectionName,
                startIcon = WishBoardTopBarModel.TopBarIcon.BACK,
                onClickStartIcon = onClickBack,
            ),
            endComponent = { modifier ->
                WishBoardIconButton(
                    modifier = modifier.padding(end = 13.dp),
                    iconRes = R.drawable.ic_plus,
                    size = 30.dp,
                    contentDescription = "폴더 추가",
                    onClick = onClickAddFolder,
                )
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
                // 당겨서 새로고침이 동작하려면 스크롤할 수 있는 컨테이너여야 한다.
                LazyColumn(modifier = contentModifier) {
                    item {
                        CollectionEmptyView(
                            modifier = Modifier.fillParentMaxSize(),
                            onClickAddFolder = onClickAddFolder,
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    modifier = contentModifier,
                    state = lazyGridState,
                    columns = GridCells.Fixed(2),
                ) {
                    items(count = folders.itemCount, key = folders.itemKey { it.id }) { idx ->
                        val folder = folders[idx]

                        folder?.let {
                            FolderItem(
                                folder = folder,
                                onClickFolder = {
                                    onClickFolder(folder)
                                },
                                onClickMore = { selectedFolder ->
                                    // 컬렉션 안 폴더의 수정은 Plus 전용이라, 구독이 끝난 유저에게는 삭제만 보여준다.
                                    checkPlusSubscription { isSubscriber ->
                                        ModalData.OptionModal.FolderMore(
                                            folderId = selectedFolder.id,
                                            folderName = selectedFolder.name,
                                            folderThumbnail = selectedFolder.thumbnail,
                                            isDeleteOnly = !isSubscriber,
                                        )
                                            .openModal(context = context, resultLauncher = modalLauncher)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 컬렉션에 폴더가 하나도 없을 때. 우측 상단 + 버튼과 같은 동작을 하는 폴더 추가 버튼을 함께 보여준다. */
@Composable
private fun CollectionEmptyView(modifier: Modifier = Modifier, onClickAddFolder: () -> Unit) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(id = R.string.empty_collection_guide_text),
            style = WishBoardTheme.typography.suitD2M,
            color = WishBoardTheme.colors.gray200,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(WishBoardTheme.colors.gray700)
                .rippleClickable { onClickAddFolder() }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            text = stringResource(id = R.string.collection_add_folder),
            style = WishBoardTheme.typography.suitB2,
            color = WishBoardTheme.colors.white,
        )
    }
}

@Preview
@Composable
private fun PreviewCollectionDetailScreen() {
    val folder = FolderItem(
        id = 1L,
        name = "운동화",
        thumbnail = "https://url.kr/8vwf1e",
        numOfWishItem = 12,
    )

    CollectionDetailScreen(
        collectionName = "신발",
        folders = getFakePagingData(List(4) { index -> folder.copy(id = index.toLong()) }),
        lazyGridState = LazyGridState(),
        onClickBack = {},
        onClickAddFolder = {},
        onClickFolder = {},
        deleteFolder = {},
        showModal = {},
        onClickEditThumbnail = { _, _, _ -> },
        clearModalData = {},
        checkPlusSubscription = {},
    )
}

@Preview
@Composable
private fun PreviewCollectionDetailScreenEmpty() {
    CollectionDetailScreen(
        collectionName = "신발",
        folders = getFakePagingData(emptyList()),
        lazyGridState = LazyGridState(),
        onClickBack = {},
        onClickAddFolder = {},
        onClickFolder = {},
        deleteFolder = {},
        showModal = {},
        onClickEditThumbnail = { _, _, _ -> },
        clearModalData = {},
        checkPlusSubscription = {},
    )
}

@Preview
@Composable
private fun PreviewCollectionDetailScreenFirstLoading() {
    CollectionDetailScreen(
        collectionName = "신발",
        folders = getFakeLoadingPagingData(),
        lazyGridState = LazyGridState(),
        onClickBack = {},
        onClickAddFolder = {},
        onClickFolder = {},
        deleteFolder = {},
        showModal = {},
        onClickEditThumbnail = { _, _, _ -> },
        clearModalData = {},
        checkPlusSubscription = {},
    )
}
