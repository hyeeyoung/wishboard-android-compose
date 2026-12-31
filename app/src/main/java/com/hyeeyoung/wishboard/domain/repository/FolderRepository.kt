package com.hyeeyoung.wishboard.domain.repository

import androidx.paging.PagingData
import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import com.hyeeyoung.wishboard.domain.model.folder.FolderOrderOption
import com.hyeeyoung.wishboard.domain.model.folder.FolderDetailSummary
import com.hyeeyoung.wishboard.domain.model.folder.FolderThumbnailImage
import com.hyeeyoung.wishboard.domain.model.wish.WishItem
import com.hyeeyoung.wishboard.domain.model.wish.WishItemOwnershipStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface FolderRepository {
    /** 마지막으로 조회한 폴더 상세의 요약 정보(전체 아이템 수, 가격 합계). 아직 응답을 받지 못했으면 null */
    val folderDetailSummary: StateFlow<FolderDetailSummary?>

    fun fetchFolders(): Flow<PagingData<FolderItem>>

    suspend fun fetchFolderSummaries(orderOption: FolderOrderOption): Result<List<FolderItem>>

    fun fetchFolderDetail(folderId: Long, itemStatus: WishItemOwnershipStatus? = null): Flow<PagingData<WishItem>>

    suspend fun createFolder(folderName: String): Result<FolderItem>

    suspend fun updateName(folderId: Long, folderName: String): Result<Unit>

    suspend fun deleteFolder(folderId: Long): Result<Unit>

    suspend fun reorderFolders(folderIds: List<Long>): Result<Unit>

    /** 대표 사진 후보를 모든 페이지에서 불러온다. 현재 적용된 대표 사진은 [FolderThumbnailImage.isSelected]로 구분한다. */
    suspend fun fetchFolderThumbnailImages(folderId: Long): Result<List<FolderThumbnailImage>>

    suspend fun updateFolderThumbnail(folderId: Long, itemImageId: Long): Result<Unit>
}
