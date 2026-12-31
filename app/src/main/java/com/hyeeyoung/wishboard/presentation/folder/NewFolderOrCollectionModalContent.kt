package com.hyeeyoung.wishboard.presentation.folder

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntryType
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState

/**
 * 폴더와 컬렉션 중 하나를 골라 만드는 바텀시트의 내용. 폴더 탭, 아이템 등록·수정 화면, 링크 공유 화면이 함께 쓴다.
 *
 * @param checkPlusSubscription 컬렉션을 고를 때 구독 여부를 확인한다.
 * @param onClearExistingName 만들 종류를 바꾸면 이전 종류에서 받은 이름 중복 오류를 지운다.
 * @param onRequirePaywall 미구독 유저가 컬렉션을 골랐을 때 결제 유도 화면으로 보낸다.
 * @param isCollectionLocked 컬렉션 선택지에 Plus 전용 안내를 붙인다.
 */
@Composable
fun NewFolderOrCollectionModalContent(
    uploadState: WishBoardState<Unit>,
    existingFolderName: String?,
    checkPlusSubscription: (onResult: (isSubscriber: Boolean) -> Unit) -> Unit,
    onClearExistingName: () -> Unit,
    onClickGuide: () -> Unit,
    onRequirePaywall: () -> Unit,
    onCreate: (type: FolderEntryType, name: String) -> Unit,
    isCollectionLocked: Boolean = false,
) {
    var selectedType by remember { mutableStateOf(FolderEntryType.FOLDER) }
    val isCollectionSelected = selectedType == FolderEntryType.COLLECTION

    FolderUploadModalContent(
        folderName = null,
        uploadState = uploadState,
        existingFolderName = existingFolderName,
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
                            onClearExistingName()
                        }

                        // 컬렉션은 Plus 전용이라, 미구독 유저가 고르면 결제 유도 화면으로 보낸다.
                        FolderEntryType.COLLECTION -> checkPlusSubscription { isSubscriber ->
                            if (isSubscriber) {
                                selectedType = type
                                onClearExistingName()
                            } else {
                                onRequirePaywall()
                            }
                        }
                    }
                },
                onClickGuide = onClickGuide,
                isCollectionLocked = isCollectionLocked,
            )
        },
        onClickComplete = { name -> onCreate(selectedType, name) },
    )
}

@Preview(showBackground = true)
@Composable
private fun PreviewNewFolderOrCollectionModalContent() {
    NewFolderOrCollectionModalContent(
        uploadState = WishBoardState.Idle,
        existingFolderName = null,
        checkPlusSubscription = {},
        onClearExistingName = {},
        onClickGuide = {},
        onRequirePaywall = {},
        onCreate = { _, _ -> },
    )
}
