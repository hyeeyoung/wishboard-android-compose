package com.hyeeyoung.wishboard.data.remote.model.auth

import com.hyeeyoung.wishboard.domain.util.JsonUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthResponseDtoTest {
    private fun parse(json: String) = JsonUtil.json.decodeFromString<AuthResponseDto>(json)

    private val token = """"token":{"accessToken":"a","refreshToken":"r"}"""

    @Test
    fun `userId를 파싱한다`() {
        assertEquals(42L, parse("""{"userId":42,"temporaryNickname":"닉",$token}""").userId)
    }

    @Test
    fun `서버가 userId를 내려주지 않아도 파싱에 실패하지 않는다`() {
        val response = parse("""{"temporaryNickname":null,$token}""")

        assertNull(response.userId)
        assertEquals("a", response.token.accessToken)
    }
}
