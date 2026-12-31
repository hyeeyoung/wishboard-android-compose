package com.hyeeyoung.wishboard.presentation.upload.screen

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.systemuicontroller.rememberSystemUiController
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.config.GlobalState
import com.hyeeyoung.wishboard.designsystem.component.LocalSnackbarHostState
import com.hyeeyoung.wishboard.designsystem.component.WishBoardGlobalSnackbarMessage
import com.hyeeyoung.wishboard.designsystem.component.WishBoardSnackbarMessage
import com.hyeeyoung.wishboard.designsystem.component.dialog.model.ModalData
import com.hyeeyoung.wishboard.designsystem.component.dialog.temp.ModalTitle
import com.hyeeyoung.wishboard.designsystem.component.dialog.temp.WishBoardModal
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntryType
import com.hyeeyoung.wishboard.domain.model.noti.NotiInfo
import com.hyeeyoung.wishboard.domain.model.wish.WishItemUploadType
import com.hyeeyoung.wishboard.presentation.folder.CollectionGuideModalContent
import com.hyeeyoung.wishboard.presentation.folder.FolderUploadModalContent
import com.hyeeyoung.wishboard.presentation.folder.NewFolderOrCollectionModalContent
import com.hyeeyoung.wishboard.presentation.main.MainActivity.Companion.wishBoardSnackbarHostState
import com.hyeeyoung.wishboard.presentation.noti.NotiModalContent
import com.hyeeyoung.wishboard.presentation.sign.model.snackbar.SnackbarMessage
import com.hyeeyoung.wishboard.presentation.sign.model.snackbar.WishBoardSnackbarVisuals
import com.hyeeyoung.wishboard.presentation.upload.WishItemUploadViewModel
import com.hyeeyoung.wishboard.presentation.upload.model.UploadInputType
import com.hyeeyoung.wishboard.presentation.util.extension.fromJson
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@AndroidEntryPoint
class LinkSharingWishUploadActivity : ComponentActivity() {
    private val viewModel: WishItemUploadViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        var url = ""
        if (intent.action == Intent.ACTION_SEND) {
            if (intent.type == "text/plain") {
                url = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                viewModel.getParsedWishItem(uploadType = WishItemUploadType.PARSING, context = this, site = url)
                viewModel.getFolders(uploadType = WishItemUploadType.PARSING)
            }
        }

        setContent {
            val context = LocalContext.current
            val uiModel by viewModel.parsingUiModel.collectAsStateWithLifecycle()
            val systemUiController = rememberSystemUiController()
            val coroutineScope = rememberCoroutineScope()
            var modalData by remember { mutableStateOf<ModalData.Modal?>(null) }
            var isCollectionGuideOpen by remember { mutableStateOf(false) }
            // 이 화면에서는 구독으로 이어줄 수 없어, 구독이 확인되기 전까지 컬렉션에 Plus 전용 안내를 붙인다.
            var isSubscriber by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                viewModel.checkPlusSubscriptionSilently { isSubscriber = it }
            }
            val sheetState = rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
                confirmValueChange = { newState ->
                    if (modalData is ModalData.Modal.Noti) {
                        newState != SheetValue.Hidden
                    } else {
                        true
                    }
                },
            )

            CompositionLocalProvider(LocalSnackbarHostState provides wishBoardSnackbarHostState) {
                val snackbarHostState = LocalSnackbarHostState.current

                SideEffect {
                    systemUiController.setNavigationBarColor(Color.White)
                }

                WishBoardSnackbarMessage(
                    snackbarHostState = snackbarHostState,
                    snackbarChannel = viewModel.globalSnackbarChannel,
                )

                // 링크 공유 화면은 점검 알럿 대신 스낵바로만 안내한다. 점검 상태가 새로 감지될 때마다 노출
                LaunchedEffect(Unit) {
                    GlobalState.maintenanceInfo.filterNotNull().collect {
                        viewModel.sendSnackbarChannel(WishBoardSnackbarVisuals(message = SnackbarMessage.MAINTENANCE))
                    }
                }

                WishBoardGlobalSnackbarMessage(
                    snackbarChannel = viewModel.snackBarChannel,
                    sendSnackbarChannel = {
                        sendSnackbarVisualChannel(it)
                    },
                )

                LinkSharingWishUploadScreen(
                    uiModel = uiModel,
                    snackbarHostState = snackbarHostState,
                    updateModalData = {
                        if (it is ModalData.Modal.NewFolder || it is ModalData.Modal.NewFolderOrCollection) {
                            viewModel.clearExistingName(uploadType = WishItemUploadType.PARSING)
                        }
                        modalData = it
                        coroutineScope.launch { sheetState.show() }
                    },
                    onTextChange = { type, input ->
                        when (type) {
                            UploadInputType.ITEM_NAME -> viewModel.onItemNameChanged(
                                name = input,
                                uploadType = WishItemUploadType.PARSING,
                            )
                            UploadInputType.ITEM_PRICE -> viewModel.onItemPriceChanged(
                                price = input,
                                uploadType = WishItemUploadType.PARSING,
                            )
                            else -> {}
                        }
                    },
                    setNotiInfo = { viewModel.setNotiInfo(notiInfo = it, uploadType = WishItemUploadType.PARSING) },
                    onSelectFolder = {
                        viewModel.updateSelectedFolder(folderItem = it, uploadType = WishItemUploadType.PARSING)
                    },
                    onClickCollection = {
                        viewModel.onClickCollection(collection = it, uploadType = WishItemUploadType.PARSING)
                    },
                    onClickCollectionTexts = {
                        viewModel.enterCollection(collectionId = it.id, uploadType = WishItemUploadType.PARSING)
                    },
                    onClickBack = { viewModel.exitCollection(uploadType = WishItemUploadType.PARSING) },
                    onClickSave = {
                        viewModel.uploadWishItemForParsing(
                            context = context,
                            afterSuccess = {
                                finish()
                            },
                        )
                    },
                    onClickClose = { finish() },
                )
            }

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
                sheetState = sheetState,
                onDismissRequest = {
                    modalData = null
                },
                content = {
                    when (modalData) {
                        is ModalData.Modal.NewFolder -> {
                            Column {
                                ModalTitle(
                                    title = stringResource(id = R.string.modal_new_folder_title),
                                    onDismissRequest = {
                                        coroutineScope.launch { sheetState.hide() }
                                        modalData = null
                                    },
                                )

                                FolderUploadModalContent(
                                    folderName = null,
                                    uploadState = uiModel.folderAddState,
                                    existingFolderName = uiModel.existingFolderName,
                                    onClickComplete = { name ->
                                        viewModel.createFolder(
                                            folderName = name,
                                            uploadType = WishItemUploadType.PARSING,
                                        ) {
                                            coroutineScope.launch { sheetState.hide() }
                                            modalData = null
                                        }
                                    },
                                )
                            }
                        }

                        is ModalData.Modal.NewFolderOrCollection -> {
                            val closeSheet = {
                                coroutineScope.launch { sheetState.hide() }
                                modalData = null
                            }

                            Column {
                                ModalTitle(
                                    title = stringResource(id = R.string.modal_new_folder_or_collection_title),
                                    onDismissRequest = { closeSheet() },
                                )

                                NewFolderOrCollectionModalContent(
                                    uploadState = uiModel.folderAddState,
                                    existingFolderName = uiModel.existingFolderName,
                                    checkPlusSubscription = { onResult ->
                                        viewModel.checkPlusSubscription { isPaid ->
                                            isSubscriber = isPaid
                                            onResult(isPaid)
                                        }
                                    },
                                    onClearExistingName = {
                                        viewModel.clearExistingName(uploadType = WishItemUploadType.PARSING)
                                    },
                                    onClickGuide = { isCollectionGuideOpen = true },
                                    // 미구독 유저에게는 선택지의 Plus 전용 안내가 이유를 알려 주므로 따로 이동하지 않는다.
                                    onRequirePaywall = {},
                                    onCreate = { type, name ->
                                        when (type) {
                                            FolderEntryType.FOLDER -> viewModel.createFolder(
                                                folderName = name,
                                                uploadType = WishItemUploadType.PARSING,
                                            ) { closeSheet() }

                                            FolderEntryType.COLLECTION -> viewModel.createCollection(
                                                name = name,
                                                uploadType = WishItemUploadType.PARSING,
                                                afterSuccess = { closeSheet() },
                                                onMembershipRequired = { isSubscriber = false },
                                            )
                                        }
                                    },
                                    isCollectionLocked = !isSubscriber,
                                )
                            }
                        }

                        is ModalData.Modal.Noti -> {
                            val notiData = (modalData as ModalData.Modal.Noti)

                            NotiModalContent(
                                notiInfo = notiData.notiInfo.fromJson<NotiInfo>(),
                                onClickComplete = { type, date ->
                                    viewModel.isValidNotiDate(
                                        notiInfo = NotiInfo(
                                            notiType = type,
                                            notiDate = date,
                                        ),
                                        uploadType = WishItemUploadType.PARSING,
                                    )
                                    coroutineScope.launch { sheetState.hide() }
                                    modalData = null
                                },
                                onDismissRequest = {
                                    coroutineScope.launch { sheetState.hide() }
                                    modalData = null
                                },
                            )
                        }

                        else -> {}
                    }
                },
            )
        }
    }

    private fun sendSnackbarVisualChannel(snackbarVisuals: WishBoardSnackbarVisuals) {
        viewModel.sendSnackbarChannel(snackbarVisuals)
    }
}
