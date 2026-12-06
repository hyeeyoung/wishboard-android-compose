package com.hyeeyoung.wishboard.core.analytics

import com.hyeeyoung.wishboard.domain.model.wish.ParsedWishItem

/**
 * 믹스패널에 적재하는 이벤트.
 * 이벤트명은 단어마다 대문자로 시작해 밑줄로 잇고(`Click_Button`), 프로퍼티는 snake_case로 쓴다.
 * 새 이벤트는 여기에 먼저 정의한 뒤 [WishBoardAnalytics.track]으로 보낸다.
 */
sealed class AnalyticsEvent(
    val name: String,
    val properties: Map<String, Any> = emptyMap(),
) {
    /**
     * 클라이언트에서 아이템 파싱에 실패한 순간.
     * @param failureReasons 비어 있던 항목들
     * @param siteDomain 쇼핑몰 도메인(예: naver.com). `site_domain` 프로퍼티로 적재한다.
     * @param siteUrl 파싱을 시도한 전체 URL(도메인·경로·쿼리 포함). `site_url` 프로퍼티로 적재한다.
     */
    class ItemParsingFailed(
        failureReasons: List<FailureReason>,
        siteDomain: String,
        siteUrl: String,
    ) : AnalyticsEvent(
        name = "Item_Parsing_Failed",
        properties = mapOf(
            "failure_reason" to failureReasons.map { it.value },
            "site_domain" to siteDomain,
            "site_url" to siteUrl,
        ),
    ) {
        enum class FailureReason(val value: String) {
            MISSING_PRODUCT_NAME("missing_product_name"),
            MISSING_PRODUCT_IMAGE("missing_product_image"),
            MISSING_PRODUCT_PRICE("missing_product_price"),
        }

        companion object {
            /**
             * 파싱 결과([item], 파싱 자체가 실패했다면 null)에서 상품명·이미지·가격 중 하나라도 비어 있으면 이벤트를 만들고,
             * 셋 다 있으면 null을 반환한다.
             * @param siteDomain 쇼핑몰 도메인. 읽을 수 없으면 빈 문자열
             * @param siteUrl 파싱을 시도한 전체 URL
             */
            fun from(item: ParsedWishItem?, siteDomain: String, siteUrl: String): ItemParsingFailed? {
                val reasons = buildList {
                    if (item?.name.isNullOrBlank()) add(FailureReason.MISSING_PRODUCT_NAME)
                    if (item?.image.isNullOrBlank()) add(FailureReason.MISSING_PRODUCT_IMAGE)
                    if (item?.price.isNullOrBlank()) add(FailureReason.MISSING_PRODUCT_PRICE)
                }
                if (reasons.isEmpty()) return null
                return ItemParsingFailed(failureReasons = reasons, siteDomain = siteDomain, siteUrl = siteUrl)
            }
        }
    }
}
