package com.hyeeyoung.wishboard.data.remote.service

import com.hyeeyoung.wishboard.data.remote.model.base.BaseResponse
import com.hyeeyoung.wishboard.data.remote.model.base.BaseResponseNoData
import com.hyeeyoung.wishboard.data.remote.model.base.PagedResponse
import com.hyeeyoung.wishboard.data.remote.model.noti.NotiItemDto
import com.hyeeyoung.wishboard.data.remote.model.noti.NotificationV3Dto
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface NotiService {
    // BASE_URL이 /v2/ 로 끝나므로, 앞에 /를 붙여 호스트 루트 기준(/v3/...)으로 호출한다.
    @GET("/v3/noti")
    suspend fun fetchNotiHistory(
        @Query("page") page: Int,
        @Query("size") size: Int,
    ): BaseResponse<PagedResponse<NotificationV3Dto>>

    @GET("noti/calendar")
    suspend fun fetchAllNotiList(): BaseResponse<List<NotiItemDto>>

    @PUT("/v3/noti/{notificationId}/read-state")
    suspend fun updateNotiReadState(@Path("notificationId") notificationId: Long): BaseResponseNoData
}
