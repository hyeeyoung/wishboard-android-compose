package com.hyeeyoung.wishboard.data.remote.service

import com.hyeeyoung.wishboard.data.remote.model.base.BaseResponse
import com.hyeeyoung.wishboard.data.remote.model.base.BaseResponseNoData
import com.hyeeyoung.wishboard.data.remote.model.base.PagedResponse
import com.hyeeyoung.wishboard.data.remote.model.folder.FolderDetailPageDto
import com.hyeeyoung.wishboard.data.remote.model.folder.CollectionFoldersDto
import com.hyeeyoung.wishboard.data.remote.model.folder.CreateFolderEntryDto
import com.hyeeyoung.wishboard.data.remote.model.folder.FolderEntryDto
import com.hyeeyoung.wishboard.data.remote.model.folder.FolderEntryResultDto
import com.hyeeyoung.wishboard.data.remote.model.folder.FolderThumbnailImageDto
import com.hyeeyoung.wishboard.data.remote.model.folder.FolderSummaryDto
import com.hyeeyoung.wishboard.data.remote.model.folder.ReorderFolderEntriesDto
import com.hyeeyoung.wishboard.data.remote.model.folder.UpdateFolderEntryNameDto
import com.hyeeyoung.wishboard.data.remote.model.folder.UpdateFolderThumbnailDto
import com.hyeeyoung.wishboard.domain.model.folder.FolderOrderOption
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface FolderService {
    // BASE_URL이 /v2/ 로 끝나므로, 앞에 /를 붙여 호스트 루트 기준(/v3/...)으로 호출한다.

    /** 최상위 폴더와 컬렉션을 한 목록으로 조회한다. 컬렉션 안의 폴더는 나오지 않는다. */
    @GET("/v3/folder")
    suspend fun fetchFolderEntries(
        @Query("page") page: Int,
        @Query("size") size: Int,
        @Query("order") order: String = FolderOrderOption.CUSTOM.name,
    ): BaseResponse<PagedResponse<FolderEntryDto>>

    /** 페이징 없이 최상위 폴더와 컬렉션 전체를 조회한다. */
    @GET("/v3/folder/list")
    suspend fun fetchAllFolderEntries(
        @Query("order") order: String,
    ): BaseResponse<List<FolderEntryDto>>

    @GET("/v3/folder/collection/{collectionId}")
    suspend fun fetchCollectionFolders(
        @Path("collectionId") collectionId: Long,
        @Query("page") page: Int,
        @Query("size") size: Int,
    ): BaseResponse<CollectionFoldersDto>

    @POST("/v3/folder")
    suspend fun createFolderEntry(@Body body: CreateFolderEntryDto): BaseResponse<FolderEntryResultDto>

    @PUT("/v3/folder/{id}")
    suspend fun updateFolderEntryName(
        @Path("id") id: Long,
        @Body body: UpdateFolderEntryNameDto,
    ): BaseResponseNoData

    @DELETE("/v3/folder/{id}")
    suspend fun deleteFolderEntry(
        @Path("id") id: Long,
        @Query("type") type: String,
    ): BaseResponseNoData

    @PUT("/v3/folder/order")
    suspend fun reorderFolderEntries(@Body body: ReorderFolderEntriesDto): BaseResponseNoData

    @GET("folder/list")
    suspend fun fetchFolderSummaries(
        @Query("order") order: String,
    ): BaseResponse<List<FolderSummaryDto>>

    @GET("/v3/folder/{folderId}/item")
    suspend fun fetchFolderDetail(
        @Path("folderId") folderId: Long,
        @Query("page") page: Int,
        @Query("size") size: Int,
        @Query("itemStatus") itemStatus: String? = null,
    ): BaseResponse<FolderDetailPageDto>

    @GET("folder/{folderId}/thumbnail/images")
    suspend fun fetchFolderThumbnailImages(
        @Path("folderId") folderId: Long,
        @Query("page") page: Int,
        @Query("size") size: Int,
    ): BaseResponse<PagedResponse<FolderThumbnailImageDto>>

    @PUT("folder/{folderId}/thumbnail")
    suspend fun updateFolderThumbnail(
        @Path("folderId") folderId: Long,
        @Body thumbnail: UpdateFolderThumbnailDto,
    ): BaseResponseNoData
}
