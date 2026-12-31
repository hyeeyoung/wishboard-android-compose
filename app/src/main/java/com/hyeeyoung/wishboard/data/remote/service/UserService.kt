package com.hyeeyoung.wishboard.data.remote.service

import com.hyeeyoung.wishboard.data.remote.model.base.BaseResponse
import com.hyeeyoung.wishboard.data.remote.model.base.BaseResponseNoData
import com.hyeeyoung.wishboard.data.remote.model.base.PagedResponse
import com.hyeeyoung.wishboard.data.remote.model.user.MembershipDto
import com.hyeeyoung.wishboard.data.remote.model.user.MembershipPaymentDetailDto
import com.hyeeyoung.wishboard.data.remote.model.user.MembershipPaymentDto
import com.hyeeyoung.wishboard.data.remote.model.user.PasswordDto
import com.hyeeyoung.wishboard.data.remote.model.user.UserInfoDto
import com.hyeeyoung.wishboard.data.remote.model.user.VerifyMembershipRequestDto
import com.hyeeyoung.wishboard.data.remote.model.user.WithdrawalFeedbackDto
import com.hyeeyoung.wishboard.data.remote.model.user.WithdrawalReasonDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface UserService {
    @GET("user")
    suspend fun fetchUserInfo(): BaseResponse<UserInfoDto>

    @GET("user/withdrawal-reasons")
    suspend fun getWithdrawalReasons(): BaseResponse<List<WithdrawalReasonDto>>

    @POST("user/withdrawal-feedback")
    suspend fun submitWithdrawalFeedback(@Body feedback: WithdrawalFeedbackDto): BaseResponseNoData

    @Multipart
    @PUT("user")
    suspend fun updateUserInfo(
        @Part("request") nickname: RequestBody,
        @Part profileImg: MultipartBody.Part?,
    ): BaseResponseNoData

    @DELETE("user")
    suspend fun deleteUserAccount(): BaseResponseNoData

    @PUT("user/push-state/{pushState}")
    suspend fun updatePushState(@Path("pushState") push: Boolean): BaseResponseNoData

    @PUT("user/re-passwd")
    suspend fun changePassword(@Body password: PasswordDto): BaseResponseNoData

    @POST("user/membership/verify")
    suspend fun verifyMembership(@Body request: VerifyMembershipRequestDto): BaseResponse<MembershipDto>

    /** 구독 결제 내역을 최신순으로 조회한다. */
    @GET("user/membership/payments")
    suspend fun fetchMembershipPayments(
        @Query("page") page: Int,
        @Query("size") size: Int,
    ): BaseResponse<PagedResponse<MembershipPaymentDto>>

    @GET("user/membership/payments/{id}")
    suspend fun fetchMembershipPayment(@Path("id") id: Long): BaseResponse<MembershipPaymentDetailDto>
}
