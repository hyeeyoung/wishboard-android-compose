package com.hyeeyoung.wishboard.presentation.upload.model

import android.net.Uri
import androidx.compose.ui.text.input.TextFieldValue
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import com.hyeeyoung.wishboard.domain.model.noti.NotiType
import com.hyeeyoung.wishboard.domain.model.wish.WishItemUploadInfo
import com.hyeeyoung.wishboard.domain.model.wish.WishItemUploadType
import com.hyeeyoung.wishboard.domain.util.WishBoardDateFormat
import com.hyeeyoung.wishboard.domain.util.WishBoardDateFormat.toUtcFormattedString
import com.hyeeyoung.wishboard.presentation.common.model.ImageType
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState
import com.hyeeyoung.wishboard.presentation.util.extension.getValidUrl
import kotlinx.datetime.LocalDateTime

data class ParsingUploadItemUiModel(
    val accessToken: String = "",
    val selectedFolder: FolderItem? = null,
    val itemName: TextFieldValue = TextFieldValue(),
    val itemPrice: TextFieldValue = TextFieldValue(),
    val itemUrl: String = "",
    val itemNotiType: NotiType? = null,
    val itemNotiDate: LocalDateTime? = null,
    /** 파싱 혹은 아이템 수정(기존 이미지) 시점에서 사용 */
    val downloadImageUrl: String? = null,
    /** 카메라 혹은 갤러리 이미지, 아이템 등록 중 사용(실시간) */
    val itemImageUri: Uri? = null,
    val itemMemo: String = "",
    val folderEntries: List<FolderEntry> = emptyList(),
    /** 하위 폴더 선택 모드에서 보고 있는 컬렉션 ID. null이면 최상위 모드 */
    val browsingCollectionId: Long? = null,
    val folderFetchState: WishBoardState<Unit> = WishBoardState.Idle,
    val folderAddState: WishBoardState<Unit> = WishBoardState.Idle,
    val existingFolderName: String? = null,
    val isLogin: Boolean = true,
    val wishItemUploadState: WishBoardState<Unit> = WishBoardState.Idle,
    /** 링크 공유로 진입해 아이템 정보를 파싱해오는 최초 API 호출의 로딩 상태 */
    val parseState: WishBoardState<Unit> = WishBoardState.Idle,
) {
    fun toDomain(itemImage: ImageType?, uploadType: WishItemUploadType): WishItemUploadInfo {
        val dateStr = itemNotiDate?.toUtcFormattedString(WishBoardDateFormat.YYYY_MM_DD_HH_MM_SS)
        val site =
            if (itemUrl.isEmpty()) {
                null
            } else if (uploadType == WishItemUploadType.PARSING) {
                itemUrl.getValidUrl()
            } else {
                itemUrl
            }

        return WishItemUploadInfo(
            folderId = selectedFolder?.id,
            itemName = itemName.text.trim(),
            itemPrice = itemPrice.text.replace(",", "").toIntOrNull(),
            itemUrl = site?.trim(),
            itemMemo = itemMemo.trim(),
            itemNotiType = itemNotiType,
            itemNotiDate = dateStr,
            itemImage = itemImage?.let { listOf(it) },
        )
    }
}
