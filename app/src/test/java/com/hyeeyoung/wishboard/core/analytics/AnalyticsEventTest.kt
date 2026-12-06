package com.hyeeyoung.wishboard.core.analytics

import com.hyeeyoung.wishboard.domain.model.wish.ParsedWishItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AnalyticsEventTest {
    private val domain = "naver.com"
    private val url = "https://www.naver.com/products/1?src=a"

    @Test
    fun `상품명 이미지 가격이 모두 있으면 실패 이벤트를 만들지 않는다`() {
        val item = ParsedWishItem(image = "https://img/1.png", name = "신발", price = "1000")

        assertNull(AnalyticsEvent.ItemParsingFailed.from(item, domain, url))
    }

    @Test
    fun `가격만 비어 있어도 missing_product_price로 실패 이벤트를 만든다`() {
        val item = ParsedWishItem(image = "https://img/1.png", name = "신발", price = "")

        val event = AnalyticsEvent.ItemParsingFailed.from(item, domain, url)

        assertEquals(listOf("missing_product_price"), event!!.properties["failure_reason"])
    }

    @Test
    fun `이름이 비어 있으면 missing_product_name을 담는다`() {
        val item = ParsedWishItem(image = "https://img/1.png", name = " ", price = "1000")

        val event = AnalyticsEvent.ItemParsingFailed.from(item, domain, url)

        assertNotNull(event)
        assertEquals("Item_Parsing_Failed", event!!.name)
        assertEquals(listOf("missing_product_name"), event.properties["failure_reason"])
        assertEquals("naver.com", event.properties["site_domain"])
        assertEquals(url, event.properties["site_url"])
    }

    @Test
    fun `이미지가 비어 있으면 missing_product_image를 담는다`() {
        val item = ParsedWishItem(image = null, name = "신발", price = "1000")

        val event = AnalyticsEvent.ItemParsingFailed.from(item, domain, url)

        assertEquals(listOf("missing_product_image"), event!!.properties["failure_reason"])
    }

    @Test
    fun `이미지와 가격이 비어 있으면 둘 다 담는다`() {
        val item = ParsedWishItem(image = "", name = "신발", price = null)

        val event = AnalyticsEvent.ItemParsingFailed.from(item, domain, url)

        assertEquals(
            listOf("missing_product_image", "missing_product_price"),
            event!!.properties["failure_reason"],
        )
    }

    @Test
    fun `파싱 결과가 없으면 세 항목이 모두 비어 있는 것으로 본다`() {
        val event = AnalyticsEvent.ItemParsingFailed.from(null, domain, url)

        assertEquals(
            listOf("missing_product_name", "missing_product_image", "missing_product_price"),
            event!!.properties["failure_reason"],
        )
    }
}
