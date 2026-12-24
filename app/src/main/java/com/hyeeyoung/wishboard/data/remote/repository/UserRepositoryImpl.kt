package com.hyeeyoung.wishboard.data.remote.repository

import com.hyeeyoung.wishboard.core.analytics.WishBoardAnalytics
import com.hyeeyoung.wishboard.data.local.WishBoardPreference
import com.hyeeyoung.wishboard.data.remote.model.user.NicknameRequestDto
import com.hyeeyoung.wishboard.data.remote.model.user.PasswordDto
import com.hyeeyoung.wishboard.data.remote.model.user.VerifyMembershipRequestDto
import com.hyeeyoung.wishboard.data.remote.model.user.WithdrawalFeedbackDto
import com.hyeeyoung.wishboard.data.remote.service.UserService
import com.hyeeyoung.wishboard.domain.model.user.Membership
import com.hyeeyoung.wishboard.domain.model.user.UserInfo
import com.hyeeyoung.wishboard.domain.model.user.UserProfile
import com.hyeeyoung.wishboard.domain.model.user.WithdrawalReason
import com.hyeeyoung.wishboard.domain.repository.UserRepository
import com.hyeeyoung.wishboard.presentation.util.extension.toJson
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

class UserRepositoryImpl @Inject constructor(
    private val userService: UserService,
    private val localStorage: WishBoardPreference,
    private val analytics: WishBoardAnalytics,
) : UserRepository {
    override suspend fun fetchUserInfo(): Result<UserInfo> = runCatching {
        val remoteUserInfo = userService.fetchUserInfo().data
        val nickName = if (remoteUserInfo.nickname != null) {
            remoteUserInfo.nickname
        } else {
            localStorage.userInfo.nickname.ifBlank { null }
        }

        remoteUserInfo.copy(nickname = nickName).toDomain()
    }.onSuccess { localStorage.userInfo = it }

    override suspend fun submitWithdrawalFeedback(reasonCode: String, detail: String?): Result<Unit> = runCatching {
        userService.submitWithdrawalFeedback(WithdrawalFeedbackDto(reason = reasonCode, detail = detail))
    }.map { }

    override suspend fun updateUserInfo(userProfile: UserProfile): Result<Unit> = runCatching {
        userService.updateUserInfo(
            nickname = NicknameRequestDto(nickname = userProfile.nickName).toJson().toRequestBody(
                "application/json".toMediaTypeOrNull(),
            ),
            profileImg = userProfile.profileImage,
        )
    }.onSuccess {
        localStorage.clear(WishBoardPreference.USER_INFO)
    }.map { }

    override suspend fun updatePushState(isPushAllowed: Boolean): Result<Unit> = runCatching {
        userService.updatePushState(isPushAllowed)
    }.onSuccess {
        localStorage.userInfo = localStorage.userInfo.copy(isPushAllowed = isPushAllowed)
    }.map { }

    override suspend fun changePassword(password: String): Result<Unit> = runCatching {
        userService.changePassword(PasswordDto(newPassword = password))
    }

    override suspend fun deleteUserAccount(): Result<Unit> = runCatching {
        userService.deleteUserAccount()
    }.onSuccess {
        localStorage.clear()
        analytics.reset()
    }.map { }

    override suspend fun getWithdrawalReasons(): Result<List<WithdrawalReason>> = runCatching {
        userService.getWithdrawalReasons().data.map { it.toDomain() }
    }

    override suspend fun fetchMembership(): Result<Membership> = runCatching {
        checkNotNull(userService.fetchUserInfo().data.membership) { "응답에 membership 이 없습니다." }.toDomain()
    }

    override suspend fun verifyMembership(purchaseToken: String, productId: String): Result<Membership> =
        runCatching {
            userService.verifyMembership(
                VerifyMembershipRequestDto(
                    store = VerifyMembershipRequestDto.STORE_GOOGLE,
                    purchaseToken = purchaseToken,
                    productId = productId,
                ),
            ).data.toDomain()
        }
}
