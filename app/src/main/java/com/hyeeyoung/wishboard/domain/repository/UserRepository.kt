package com.hyeeyoung.wishboard.domain.repository

import com.hyeeyoung.wishboard.domain.model.user.Membership
import com.hyeeyoung.wishboard.domain.model.user.MembershipPayment
import com.hyeeyoung.wishboard.domain.model.user.MembershipPaymentDetail
import com.hyeeyoung.wishboard.domain.model.user.UserAccount
import com.hyeeyoung.wishboard.domain.model.user.UserInfo
import com.hyeeyoung.wishboard.domain.model.user.UserProfile
import com.hyeeyoung.wishboard.domain.model.user.WithdrawalReason
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    /** 마지막으로 조회한 유저 정보. 서버에서 유저 정보를 받아올 때마다 갱신된다. */
    val cachedUserInfo: Flow<UserInfo?>

    /** 항상 서버에서 조회하고 캐시도 함께 갱신한다. */
    suspend fun fetchUserInfo(): Result<UserInfo>

    /** [fetchUserInfo]와 같은 조회로 구독 상태까지 함께 받는다. */
    suspend fun fetchUserAccount(): Result<UserAccount>

    /** 캐시가 없거나 유효 시간(10분)이 지났을 때만 서버에서 조회한다. */
    suspend fun refreshUserInfoIfStale(): Result<Unit>

    suspend fun getWithdrawalReasons(): Result<List<WithdrawalReason>>

    suspend fun submitWithdrawalFeedback(reasonCode: String, detail: String?): Result<Unit>

    suspend fun updateUserInfo(
        userProfile: UserProfile,
    ): Result<Unit>

    suspend fun updatePushState(isPushAllowed: Boolean): Result<Unit>

    suspend fun changePassword(password: String): Result<Unit>

    suspend fun deleteUserAccount(): Result<Unit>

    /** 구독 정보는 항상 최신이어야 하므로 캐시를 쓰지 않고 매번 서버에서 조회한다. */
    suspend fun fetchMembership(): Result<Membership>

    suspend fun verifyMembership(purchaseToken: String, productId: String): Result<Membership>

    /** 구독 결제 내역 전체를 최신순으로 조회한다. 내역이 없으면 빈 목록이다. */
    suspend fun fetchMembershipPayments(): Result<List<MembershipPayment>>

    suspend fun fetchMembershipPayment(id: Long): Result<MembershipPaymentDetail>
}
