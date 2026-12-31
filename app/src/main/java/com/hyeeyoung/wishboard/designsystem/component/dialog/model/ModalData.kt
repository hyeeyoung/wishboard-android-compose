package com.hyeeyoung.wishboard.designsystem.component.dialog.model

import android.content.Context
import android.content.Intent
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.result.ActivityResult
import androidx.annotation.StringRes
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.designsystem.component.dialog.screen.ModalActivity
import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import java.io.Serializable

sealed class ModalData : Serializable {
    sealed class Modal(@StringRes val title: Int) : ModalData() {
        data class Noti(
            val notiInfo: String,
        ) : Modal(title = R.string.modal_noti_setting_title)

        data class FolderList(
            val selectedFolder: FolderItem?,
            val folders: List<FolderItem>,
        ) : Modal(
            title = R.string.modal_folder_selection_title,
        )

        data class NewFolder(
            val folderName: String,
        ) : Modal(title = R.string.modal_new_folder_title)

        data class FolderNameEdit(
            val folderId: Long,
            val folderName: String,
        ) : Modal(title = R.string.modal_folder_name_edit_title)

        /** 폴더 탭에서 폴더와 컬렉션 중 하나를 골라 만드는 모달 */
        data object NewFolderOrCollection : Modal(title = R.string.modal_new_folder_or_collection_title)

        data class CollectionNameEdit(
            val collectionId: Long,
            val collectionName: String,
        ) : Modal(title = R.string.modal_collection_name_edit_title)

        data class ShopLink(
            val link: String,
        ) : Modal(title = R.string.modal_shop_link_title)
    }

    sealed class FullModal : ModalData() {
        object Onboarding : FullModal()
    }

    sealed class OptionModal(
        @StringRes val topOption: Int,
        @StringRes val bottomOption: Int,
        val isWarningBottomOption: Boolean = true,
        @StringRes val extraOption: Int? = null,
        /** false면 [topOption]을 빼고 [bottomOption] 하나만 보여준다. */
        val showsTopOption: Boolean = true,
    ) : ModalData() {
        data class FolderMore(
            val folderId: Long,
            val folderName: String,
            val folderThumbnail: String = "",
            /** 구독이 끝난 유저가 컬렉션 안 폴더의 더보기를 열면 삭제만 제공한다. */
            val isDeleteOnly: Boolean = false,
        ) : OptionModal(
            topOption = R.string.modal_folder_name_edit_title,
            bottomOption = R.string.dialog_folder_delete_title,
            isWarningBottomOption = false,
            extraOption = if (isDeleteOnly) null else R.string.modal_folder_thumbnail_edit_title,
            showsTopOption = !isDeleteOnly,
        )

        data class CollectionMore(
            val collectionId: Long,
            val collectionName: String,
            /** 구독이 끝난 유저에게는 컬렉션 삭제만 제공한다. */
            val isDeleteOnly: Boolean = false,
        ) : OptionModal(
            topOption = R.string.modal_collection_name_edit_title,
            bottomOption = R.string.dialog_collection_delete_title,
            isWarningBottomOption = false,
            showsTopOption = !isDeleteOnly,
        )

        object ImageSelection : OptionModal(
            topOption = R.string.modal_image_upload_camera,
            bottomOption = R.string.modal_image_upload_gallery,
            isWarningBottomOption = false,
        )
    }

    fun openModal(context: Context, resultLauncher: ManagedActivityResultLauncher<Intent, ActivityResult>? = null) {
        val intent = Intent(
            context,
            ModalActivity::class.java,
        ).apply { putExtra(ModalActivity.ARG_MODAL_DATA, this@ModalData) }

        if (resultLauncher != null) {
            resultLauncher.launch(intent)
        } else {
            context.startActivity(intent)
        }
    }
}
