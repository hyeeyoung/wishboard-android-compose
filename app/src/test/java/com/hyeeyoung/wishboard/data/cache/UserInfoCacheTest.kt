package com.hyeeyoung.wishboard.data.cache

import com.hyeeyoung.wishboard.domain.model.user.UserInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserInfoCacheTest {
    private var now = 0L
    private val cache = UserInfoCache(nowMillis = { now })
    private val user = UserInfo(email = EMAIL, nickname = "위시", profileImage = "https://example.com/a.jpg")

    @Test
    fun `조회한 적이 없으면 유효하지 않다`() {
        assertFalse(cache.isFresh(EMAIL))
    }

    @Test
    fun `조회 후 10분 안에는 유효하고 10분이 지나면 만료된다`() {
        cache.put(user)

        now = UserInfoCache.TTL_MILLIS - 1
        assertTrue(cache.isFresh(EMAIL))

        now = UserInfoCache.TTL_MILLIS
        assertFalse(cache.isFresh(EMAIL))
    }

    @Test
    fun `다시 조회하면 유효 시간이 새로 시작된다`() {
        cache.put(user)
        now = UserInfoCache.TTL_MILLIS - 1
        cache.put(user.copy(profileImage = null))

        now += UserInfoCache.TTL_MILLIS - 1
        assertTrue(cache.isFresh(EMAIL))
        assertNull(cache.userInfo.value?.profileImage)
    }

    @Test
    fun `다른 유저의 캐시는 유효하지 않다`() {
        cache.put(user)

        assertFalse(cache.isFresh("other@wishboard.com"))
    }

    @Test
    fun `무효화하면 값은 남기고 다시 조회하게 한다`() {
        cache.put(user)
        cache.invalidate()

        assertFalse(cache.isFresh(EMAIL))
        assertEquals(user, cache.userInfo.value)
    }

    @Test
    fun `미리 채운 값은 보여주기만 하고 유효한 캐시로 치지 않으며 조회한 값을 덮어쓰지 않는다`() {
        cache.seed(user)
        assertEquals(user, cache.userInfo.value)
        assertFalse(cache.isFresh(EMAIL))

        val fetched = user.copy(nickname = "새 닉네임")
        cache.put(fetched)
        cache.seed(user)
        assertEquals(fetched, cache.userInfo.value)
    }

    @Test
    fun `비우면 값과 유효 시간이 모두 사라진다`() {
        cache.put(user)
        cache.clear()

        assertNull(cache.userInfo.value)
        assertFalse(cache.isFresh(EMAIL))
    }

    private companion object {
        const val EMAIL = "user@wishboard.com"
    }
}
