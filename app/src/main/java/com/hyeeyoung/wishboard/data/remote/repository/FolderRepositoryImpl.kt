package com.hyeeyoung.wishboard.data.remote.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.hyeeyoung.wishboard.data.remote.model.base.BaseResponse
import com.hyeeyoung.wishboard.data.remote.model.common.PageSize
import com.hyeeyoung.wishboard.data.remote.model.folder.FolderNameDto
import com.hyeeyoung.wishboard.data.remote.model.folder.ReorderFolderListDto
import com.hyeeyoung.wishboard.data.remote.model.folder.UpdateFolderThumbnailDto
import com.hyeeyoung.wishboard.data.remote.paging.GeneralPagingSource
import com.hyeeyoung.wishboard.data.remote.service.FolderService
import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import com.hyeeyoung.wishboard.domain.model.folder.FolderOrderOption
import com.hyeeyoung.wishboard.domain.model.folder.FolderDetailSummary
import com.hyeeyoung.wishboard.domain.model.folder.FolderThumbnailImage
import com.hyeeyoung.wishboard.domain.model.wish.WishItem
import com.hyeeyoung.wishboard.domain.model.wish.WishItemOwnershipStatus
import com.hyeeyoung.wishboard.domain.repository.FolderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class FolderRepositoryImpl @Inject constructor(
    private val folderService: FolderService,
) : FolderRepository {
    private val _folderDetailSummary = MutableStateFlow<FolderDetailSummary?>(null)
    override val folderDetailSummary: StateFlow<FolderDetailSummary?> = _folderDetailSummary.asStateFlow()

    override fun fetchFolders(): Flow<PagingData<FolderItem>> =
        Pager(
            config = PagingConfig(
                initialLoadSize = PageSize.DEFAULT_SIZE,
                pageSize = PageSize.DEFAULT_SIZE,
                enablePlaceholders = true,
                prefetchDistance = PageSize.DEFAULT_PREFETCH_SIZE,
            ),
            pagingSourceFactory = {
                GeneralPagingSource(
                    loadPage = { page, size ->
                        folderService.fetchFolders(page = page, size = size)
                    },
                )
            },
        ).flow.map {
            it.map { it.toDomain() }
        }

    override suspend fun fetchFolderSummaries(orderOption: FolderOrderOption): Result<List<FolderItem>> = runCatching {
        folderService.fetchFolderSummaries(orderOption.name).data.map { it.toDomain() }
    }

    override fun fetchFolderDetail(
        folderId: Long,
        itemStatus: WishItemOwnershipStatus?,
    ): Flow<PagingData<WishItem>> = Pager(
        config = PagingConfig(
            initialLoadSize = PageSize.DEFAULT_SIZE,
            pageSize = PageSize.DEFAULT_SIZE,
            enablePlaceholders = true,
            prefetchDistance = PageSize.DEFAULT_PREFETCH_SIZE,
        ),
        pagingSourceFactory = {
            GeneralPagingSource(
                loadPage = { page, size ->
                    val response = folderService.fetchFolderDetail(
                        folderId = folderId,
                        page = page,
                        size = size,
                        itemStatus = itemStatus?.name,
                    )
                    _folderDetailSummary.value = response.data.toSummary()
                    BaseResponse(
                        success = response.success,
                        message = response.message,
                        code = response.code,
                        data = response.data.toPagedResponse(),
                    )
                },
            )
        },
    ).flow.map {
        it.map { it.toDomain() }
    }

    override suspend fun createFolder(folderName: String): Result<FolderItem> = runCatching {
        folderService.createFolder(folderName = FolderNameDto(folderName)).data.toDomain()
    }

    override suspend fun updateName(folderId: Long, folderName: String): Result<Unit> = runCatching {
        folderService.updateName(folderId = folderId, folderName = FolderNameDto(folderName))
    }

    override suspend fun deleteFolder(folderId: Long): Result<Unit> = runCatching {
        folderService.deleteFolder(folderId = folderId)
    }

    override suspend fun reorderFolders(folderIds: List<Long>): Result<Unit> = runCatching {
        folderService.reorderFolders(folderIds = ReorderFolderListDto(folderIds))
    }

    override suspend fun fetchFolderThumbnailImages(folderId: Long): Result<List<FolderThumbnailImage>> =
        runCatching {
            // 현재 적용된 대표 사진이 어느 페이지에 있을지 알 수 없으므로 마지막 페이지까지 모두 불러온다.
            val images = mutableListOf<FolderThumbnailImage>()
            var page = 0
            while (true) {
                val response = folderService.fetchFolderThumbnailImages(
                    folderId = folderId,
                    page = page,
                    size = THUMBNAIL_IMAGES_PAGE_SIZE,
                ).data
                images += response.content.map { it.toDomain() }
                if (response.last || response.content.isEmpty()) break
                page++
            }
            images
        }

    override suspend fun updateFolderThumbnail(folderId: Long, itemImageId: Long): Result<Unit> = runCatching {
        folderService.updateFolderThumbnail(
            folderId = folderId,
            thumbnail = UpdateFolderThumbnailDto(itemImageId = itemImageId),
        )
    }

    private companion object {
        const val THUMBNAIL_IMAGES_PAGE_SIZE = 100 // 서버가 허용하는 최대 페이지 크기
    }
}
