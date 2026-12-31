package com.hyeeyoung.wishboard.domain.repository

import androidx.paging.PagingData
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntryType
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

    /** 마지막으로 조회한 컬렉션 상세의 컬렉션 이름. 아직 응답을 받지 못했으면 null */
    val collectionName: StateFlow<String?>

    /** 최상위 폴더와 컬렉션을 한 목록으로 조회한다. 컬렉션 안의 폴더는 나오지 않는다. */
    fun fetchFolderEntries(): Flow<PagingData<FolderEntry>>

    /** 페이징 없이 최상위 폴더와 컬렉션 전체를 조회한다. */
    suspend fun fetchAllFolderEntries(orderOption: FolderOrderOption): Result<List<FolderEntry>>

    /** 컬렉션에 들어 있는 폴더를 최근에 만든 순으로 조회한다. */
    fun fetchCollectionFolders(collectionId: Long): Flow<PagingData<FolderItem>>

    suspend fun fetchFolderSummaries(orderOption: FolderOrderOption): Result<List<FolderItem>>

    fun fetchFolderDetail(folderId: Long, itemStatus: WishItemOwnershipStatus? = null): Flow<PagingData<WishItem>>

    /** [collectionId]가 있으면 그 컬렉션 안에, 없으면 최상위에 폴더를 만든다. */
    suspend fun createFolder(folderName: String, collectionId: Long? = null): Result<FolderItem>

    suspend fun createCollection(collectionName: String): Result<Unit>

    suspend fun updateName(type: FolderEntryType, id: Long, name: String): Result<Unit>

    suspend fun delete(type: FolderEntryType, id: Long): Result<Unit>

    /** 최상위 폴더와 컬렉션 전체를 위에서 아래 순서대로 전달한다. */
    suspend fun reorder(entries: List<FolderEntry>): Result<Unit>

    /** 대표 사진 후보를 모든 페이지에서 불러온다. 현재 적용된 대표 사진은 [FolderThumbnailImage.isSelected]로 구분한다. */
    suspend fun fetchFolderThumbnailImages(folderId: Long): Result<List<FolderThumbnailImage>>

    suspend fun updateFolderThumbnail(folderId: Long, itemImageId: Long): Result<Unit>
}
