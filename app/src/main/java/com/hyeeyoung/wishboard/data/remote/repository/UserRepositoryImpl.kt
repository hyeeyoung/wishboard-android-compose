package com.hyeeyoung.wishboard.data.remote.repository

import com.hyeeyoung.wishboard.core.analytics.WishBoardAnalytics
import com.hyeeyoung.wishboard.data.cache.UserInfoCache
import com.hyeeyoung.wishboard.data.local.WishBoardPreference
import com.hyeeyoung.wishboard.data.remote.model.user.NicknameRequestDto
import com.hyeeyoung.wishboard.data.remote.model.user.PasswordDto
import com.hyeeyoung.wishboard.data.remote.model.user.UserInfoDto
import com.hyeeyoung.wishboard.data.remote.model.user.VerifyMembershipRequestDto
import com.hyeeyoung.wishboard.data.remote.model.user.WithdrawalFeedbackDto
import com.hyeeyoung.wishboard.data.remote.service.UserService
import com.hyeeyoung.wishboard.domain.model.user.Membership
import com.hyeeyoung.wishboard.domain.model.user.MembershipPayment
import com.hyeeyoung.wishboard.domain.model.user.MembershipPaymentDetail
import com.hyeeyoung.wishboard.domain.model.user.UserAccount
import com.hyeeyoung.wishboard.domain.model.user.UserInfo
import com.hyeeyoung.wishboard.domain.model.user.UserProfile
import com.hyeeyoung.wishboard.domain.model.user.WithdrawalReason
import com.hyeeyoung.wishboard.domain.repository.UserRepository
import com.hyeeyoung.wishboard.presentation.util.extension.toJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.withLock
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

class UserRepositoryImpl @Inject constructor(
    private val userService: UserService,
    private val localStorage: WishBoardPreference,
    private val analytics: WishBoardAnalytics,
    private val userInfoCache: UserInfoCache,
) : UserRepository {
    override val cachedUserInfo: Flow<UserInfo?> = userInfoCache.userInfo

    override suspend fun fetchUserInfo(): Result<UserInfo> = runCatching {
        fetchRemoteUserInfo().toDomain()
    }

    override suspend fun fetchUserAccount(): Result<UserAccount> = runCatching {
        val remoteUserInfo = fetchRemoteUserInfo()
        UserAccount(userInfo = remoteUserInfo.toDomain(), membership = remoteUserInfo.membership?.toDomain())
    }

    override suspend fun refreshUserInfoIfStale(): Result<Unit> = runCatching {
        // 앱을 막 켰을 때도 서버 응답을 기다리지 않고 지난번에 저장해 둔 프로필을 바로 보여준다.
        localStorage.userInfo.takeIf { it.email.isNotBlank() }?.let(userInfoCache::seed)

        userInfoCache.refreshMutex.withLock {
            if (!userInfoCache.isFresh(ownerEmail = localStorage.userInfo.email)) fetchRemoteUserInfo()
        }
    }

    /** 서버에서 유저 정보를 받아 로컬 저장소와 캐시에 반영한다. 유저 정보 API를 호출하는 곳은 모두 이 함수를 거친다. */
    private suspend fun fetchRemoteUserInfo(): UserInfoDto {
        val remoteUserInfo = userService.fetchUserInfo().data
        val nickName = remoteUserInfo.nickname ?: localStorage.userInfo.nickname.ifBlank { null }

        return remoteUserInfo.copy(nickname = nickName).also { userInfoDto ->
            val userInfo = userInfoDto.toDomain()
            localStorage.userInfo = userInfo
            userInfoCache.put(userInfo)
        }
    }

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
        userInfoCache.invalidate()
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
        userInfoCache.clear()
        analytics.reset()
    }.map { }

    override suspend fun getWithdrawalReasons(): Result<List<WithdrawalReason>> = runCatching {
        userService.getWithdrawalReasons().data.map { it.toDomain() }
    }

    override suspend fun fetchMembership(): Result<Membership> = runCatching {
        checkNotNull(fetchRemoteUserInfo().membership) { "응답에 membership 이 없습니다." }.toDomain()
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

    override suspend fun fetchMembershipPayments(): Result<List<MembershipPayment>> = runCatching {
        val payments = mutableListOf<MembershipPayment>()
        var page = 0
        // 결제는 많아야 한 달에 한 건이라 끝까지 이어서 받는다. 응답이 이상해도 무한히 돌지 않도록 상한을 둔다.
        do {
            val response = userService.fetchMembershipPayments(page = page, size = PAYMENT_PAGE_SIZE).data
            payments += response.content.map { it.toDomain() }
            page++
        } while (!response.last && response.content.isNotEmpty() && page < PAYMENT_MAX_PAGES)
        payments
    }

    override suspend fun fetchMembershipPayment(id: Long): Result<MembershipPaymentDetail> = runCatching {
        userService.fetchMembershipPayment(id).data.toDomain()
    }

    private companion object {
        const val PAYMENT_PAGE_SIZE = 50
        const val PAYMENT_MAX_PAGES = 20
    }
}
