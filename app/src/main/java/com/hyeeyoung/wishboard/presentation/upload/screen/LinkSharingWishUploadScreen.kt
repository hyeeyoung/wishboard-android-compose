package com.hyeeyoung.wishboard.presentation.upload.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.designsystem.component.WishBoardSnackbarHost
import com.hyeeyoung.wishboard.designsystem.component.button.LegacyWishBoardIconButton
import com.hyeeyoung.wishboard.designsystem.component.button.WishBoardWideButton
import com.hyeeyoung.wishboard.designsystem.component.dialog.model.ModalData
import com.hyeeyoung.wishboard.designsystem.component.image.Image
import com.hyeeyoung.wishboard.designsystem.component.image.WishBoardInitialPlaceHolder
import com.hyeeyoung.wishboard.designsystem.component.loading.ThreeDotsLoadingView
import com.hyeeyoung.wishboard.designsystem.component.textfield.WishBoardMiniSingleTextField
import com.hyeeyoung.wishboard.designsystem.style.MontserratFamily
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.designsystem.util.LegacyPriceTransformation
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import com.hyeeyoung.wishboard.domain.model.noti.NotiInfo
import com.hyeeyoung.wishboard.domain.model.noti.NotiType
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState
import com.hyeeyoung.wishboard.presentation.upload.component.LinkSharingFolderRow
import com.hyeeyoung.wishboard.presentation.upload.model.ParsingUploadItemUiModel
import com.hyeeyoung.wishboard.presentation.upload.model.UploadInputType
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable
import com.hyeeyoung.wishboard.presentation.util.extension.toJson
import com.hyeeyoung.wishboard.presentation.util.extension.toNotiDateStr
import com.hyeeyoung.wishboard.presentation.util.safeLet
import kotlinx.datetime.LocalDateTime

private const val IMAGE_SIZE = 80

@Composable
fun LinkSharingWishUploadScreen(
    uiModel: ParsingUploadItemUiModel,
    snackbarHostState: SnackbarHostState,
    updateModalData: (ModalData.Modal) -> Unit,
    onTextChange: (UploadInputType, TextFieldValue) -> Unit,
    setNotiInfo: (NotiInfo) -> Unit,
    onSelectFolder: (FolderItem) -> Unit,
    onClickCollection: (FolderEntry.Collection) -> Unit,
    onClickCollectionTexts: (FolderEntry.Collection) -> Unit,
    onClickBack: () -> Unit,
    onClickSave: () -> Unit,
    onClickClose: () -> Unit = {},
) {
    Box(
        modifier = Modifier
            .systemBarsPadding()
            .imePadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .noRippleClickable { onClickClose() },
            )
            Box(contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = (IMAGE_SIZE / 2).dp)
                        .background(
                            color = WishBoardTheme.colors.white,
                            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                        )
                        .padding(bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(top = 5.dp, end = 8.dp),
                    ) {
                        LegacyWishBoardIconButton(
                            modifier = Modifier.background(WishBoardTheme.colors.white),
                            iconRes = R.drawable.ic_close,
                            onClick = { onClickClose() },
                        )
                    }

                    Spacer(modifier = Modifier.size(7.dp))

                    if (uiModel.parseState is WishBoardState.Loading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            ThreeDotsLoadingView()
                        }
                    } else {
                        val textFieldModifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)
                        WishBoardMiniSingleTextField(
                            modifier = textFieldModifier,
                            textFieldValue = uiModel.itemName,
                            placeholder = stringResource(id = R.string.wish_item_link_sharing_upload_name),
                            maxLength = MAX_ITEM_NAME_LENGTH,
                            onTextChange = { input ->
                                onTextChange(UploadInputType.ITEM_NAME, input)
                            },
                        )

                        WishBoardMiniSingleTextField(
                            modifier = textFieldModifier,
                            textFieldValue = uiModel.itemPrice,
                            style = TextStyle(
                                fontFamily = MontserratFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            ),
                            placeholder = stringResource(id = R.string.wish_item_link_sharing_upload_price),
                            onTextChange = { input ->
                                onTextChange(UploadInputType.ITEM_PRICE, input)
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            visualTransformation = LegacyPriceTransformation(),
                        )

                        Spacer(modifier = Modifier.size(5.dp))

                        Row(
                            modifier = Modifier
                                .noRippleClickable {
                                    updateModalData(
                                        ModalData.Modal.Noti(
                                            NotiInfo(
                                                notiType = uiModel.itemNotiType,
                                                notiDate = uiModel.itemNotiDate,
                                            ).toJson(),
                                        ),
                                    )
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                modifier = Modifier.size(12.dp),
                                painter = painterResource(id = R.drawable.ic_notice),
                                contentDescription = null,
                                tint = WishBoardTheme.colors.gray700,
                            )
                            Text(
                                modifier = Modifier.padding(start = 4.dp),
                                text = safeLet(uiModel.itemNotiType, uiModel.itemNotiDate) { type, date ->
                                    "${date.toNotiDateStr()} ${type.label}"
                                } ?: stringResource(id = R.string.wish_item_link_sharing_upload_noti_setting),
                                style = WishBoardTheme.typography.suitD3,
                                color = WishBoardTheme.colors.gray700,
                            )

                            if (uiModel.itemNotiType != null) {
                                Spacer(modifier = Modifier.size(2.dp))
                                Icon(
                                    modifier = Modifier
                                        .padding(2.dp)
                                        .noRippleClickable {
                                            setNotiInfo(NotiInfo(null, null))
                                        }
                                        .size(14.dp),
                                    painter = painterResource(id = R.drawable.ic_delete_circle),
                                    contentDescription = null,
                                    tint = Color.Unspecified,
                                )
                            }
                        }

                        LinkSharingFolderRow(
                            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
                            entries = uiModel.folderEntries,
                            browsingCollectionId = uiModel.browsingCollectionId,
                            selectedFolder = uiModel.selectedFolder,
                            isLogin = uiModel.isLogin,
                            onClickFolder = onSelectFolder,
                            onClickCollection = onClickCollection,
                            onClickCollectionTexts = onClickCollectionTexts,
                            onClickBack = onClickBack,
                            onClickNewFolder = {
                                // 최상위에서는 폴더와 컬렉션 중에 고르고, 컬렉션 안에서는 폴더만 만든다.
                                updateModalData(
                                    if (uiModel.browsingCollectionId == null) {
                                        ModalData.Modal.NewFolderOrCollection
                                    } else {
                                        ModalData.Modal.NewFolder(folderName = "")
                                    },
                                )
                            },
                        )
                    }

                    val buttonTextRes =
                        if (uiModel.isLogin) {
                            R.string.wish_item_link_sharing_upload
                        } else {
                            R.string.wish_item_link_sharing_upload_after_login
                        }

                    WishBoardWideButton(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        enabled = uiModel.isLogin && uiModel.itemName.text.isNotBlank() &&
                            uiModel.itemPrice.text.isNotBlank(),
                        onClick = onClickSave,
                        text = stringResource(id = buttonTextRes),
                        state = uiModel.wishItemUploadState,
                    )
                }

                val imageModifier = Modifier
                    .size(IMAGE_SIZE.dp)
                    .clip(CircleShape)
                if (!uiModel.downloadImageUrl.isNullOrBlank()) {
                    Image(
                        modifier = imageModifier,
                        model = uiModel.downloadImageUrl,
                        contentDescription = null,
                    )
                } else {
                    WishBoardInitialPlaceHolder(
                        modifier = imageModifier.background(WishBoardTheme.colors.black),
                        tintColor = WishBoardTheme.colors.white,
                    )
                }
            }
        }

        WishBoardSnackbarHost(
            modifier = Modifier
                .navigationBarsPadding()
                .align(Alignment.BottomCenter),
            hostState = snackbarHostState,
        )
    }
}

@Preview(showSystemUi = true)
@Composable
fun PreviewLinkSharingWishUploadScreen() {
    LinkSharingWishUploadScreen(
        uiModel = ParsingUploadItemUiModel(
            isLogin = false,
            itemNotiType = NotiType.SALE_START,
            itemNotiDate = LocalDateTime(2024, 3, 22, 13, 0),
        ),
        snackbarHostState = SnackbarHostState(),
        onTextChange = { _, _ -> },
        setNotiInfo = { },
        onSelectFolder = {},
        onClickCollection = {},
        onClickCollectionTexts = {},
        onClickBack = {},
        onClickSave = {},
        updateModalData = {},
    )
}

@Preview(showSystemUi = true)
@Composable
fun PreviewLinkSharingWishUploadScreenFirstLoading() {
    LinkSharingWishUploadScreen(
        uiModel = ParsingUploadItemUiModel(
            isLogin = true,
            parseState = WishBoardState.Loading,
        ),
        snackbarHostState = SnackbarHostState(),
        onTextChange = { _, _ -> },
        setNotiInfo = { },
        onSelectFolder = {},
        onClickCollection = {},
        onClickCollectionTexts = {},
        onClickBack = {},
        onClickSave = {},
        updateModalData = {},
    )
}
