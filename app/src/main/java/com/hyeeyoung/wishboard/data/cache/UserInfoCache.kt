package com.hyeeyoung.wishboard.data.cache

import android.os.SystemClock
import com.hyeeyoung.wishboard.domain.model.user.UserInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 유저 정보 조회 응답을 앱이 떠 있는 동안 메모리에 들고 있는 캐시.
 * 탭 바처럼 자주 그려지는 곳이 매번 API를 호출하지 않도록, 마지막 조회 후 [TTL_MILLIS] 동안은 조회한 값을 그대로 쓴다.
 */
@Singleton
class UserInfoCache internal constructor(
    private val nowMillis: () -> Long,
) {
    @Inject
    constructor() : this(SystemClock::elapsedRealtime)

    private val _userInfo = MutableStateFlow<UserInfo?>(null)
    val userInfo: StateFlow<UserInfo?> = _userInfo.asStateFlow()

    @Volatile
    private var fetchedAtMillis: Long? = null

    /** 캐시가 만료됐을 때 여러 곳에서 동시에 조회를 시작하지 않도록 잡는 락 */
    val refreshMutex = Mutex()

    /** 서버에서 방금 받아온 값을 저장하고 유효 시간을 새로 시작한다. */
    fun put(userInfo: UserInfo) {
        _userInfo.value = userInfo
        fetchedAtMillis = nowMillis()
    }

    /** 서버 응답을 받기 전에 우선 보여줄 값을 채운다. 이미 값이 있으면 덮어쓰지 않고, 유효한 캐시로 치지도 않는다. */
    fun seed(userInfo: UserInfo) {
        _userInfo.compareAndSet(null, userInfo)
    }

    /** [ownerEmail] 유저의 정보를 [TTL_MILLIS] 안에 조회한 적이 있으면 true */
    fun isFresh(ownerEmail: String): Boolean {
        val fetchedAt = fetchedAtMillis ?: return false
        return _userInfo.value?.email == ownerEmail && nowMillis() - fetchedAt < TTL_MILLIS
    }

    /** 값은 그대로 보여주되 다음 확인 때 다시 조회하게 한다. (프로필 수정 직후) */
    fun invalidate() {
        fetchedAtMillis = null
    }

    /** 로그아웃·탈퇴 시 값을 비운다. */
    fun clear() {
        _userInfo.value = null
        fetchedAtMillis = null
    }

    companion object {
        const val TTL_MILLIS = 10 * 60 * 1000L
    }
}
