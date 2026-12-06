package com.hyeeyoung.wishboard.presentation.util.extension

import org.junit.Assert.assertEquals
import org.junit.Test

/** 믹스패널 site_url에 적재하는 값이므로, 도메인만 남는지 고정해 둔다. */
class DomainNameTest {
    @Test
    fun `www와 경로 쿼리를 버리고 도메인만 남긴다`() {
        assertEquals("naver.com", "https://www.naver.com/search?q=shoes".getDomainName())
        assertEquals("m.musinsa.com", "http://m.musinsa.com/app/goods/1#top".getDomainName())
    }

    @Test
    fun `스킴이 없는 링크도 도메인을 읽는다`() {
        assertEquals("ver.me", "ver.me/xxx".getDomainName())
    }
}
