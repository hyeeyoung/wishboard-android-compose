package com.hyeeyoung.wishboard.domain.model.folder

/** 폴더 내 아이템 목록 조회 응답이 목록과 함께 내려주는 폴더 요약 정보 */
data class FolderDetailSummary(
    /** 조회한 목록의 전체 아이템 수. 아이템 상태 필터가 적용된 값이다. */
    val totalItemCount: Int,
    /**
     * 폴더 전체 아이템의 통화별 가격 합계. 아이템 상태 필터나 페이지와 상관없이 항상 폴더 전체 기준이다.
     * Plus 구독이 없으면 null, 구독 중이면 통화별 합계(원화가 맨 앞)다.
     */
    val totalPrices: List<FolderTotalPrice>?,
    /** 소장템을 뺀 위시 아이템만의 통화별 가격 합계. 규칙은 [totalPrices]와 같다. */
    val wishTotalPrices: List<FolderTotalPrice>?,
) {
    /** 서버가 합계를 내려줬는지로 Plus 구독 여부를 판단한다. */
    val isPlusSubscriber: Boolean get() = totalPrices != null
}

data class FolderTotalPrice(
    /** 통화 코드 (ISO 4217) */
    val currency: String,
    /** 통화의 소수 자릿수에 맞춘 합계 금액 (KRW "783000", USD "12.50") */
    val amount: String,
)
