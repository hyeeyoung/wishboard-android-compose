package com.hyeeyoung.wishboard.presentation.paywall

/** 결제 유도 화면에 진입한 경로. 혜택 목록에서 "지금 보는 기능" 배지를 붙일 기능을 정한다. */
enum class PaywallEntryPoint(val feature: PlusFeature?) {
    /** 폴더 상세에서 블러 처리된 총 가격 옆 물음표 버튼 */
    FOLDER_TOTAL_PRICE(PlusFeature.FOLDER_TOTAL_PRICE),

    /** 새 폴더/컬렉션 추가 바텀시트의 컬렉션 버튼, 컬렉션 상세의 폴더 추가 버튼 */
    COLLECTION(PlusFeature.COLLECTION),

    /** 마이페이지의 Wish Board Plus 메뉴. 특정 기능을 보다가 온 것이 아니라 배지를 붙이지 않는다. */
    MY_PAGE(null),

    /** 이미 구독 중인 유저가 마이페이지의 Wish Board Plus 혜택 메뉴로 진입. 결제 영역 대신 해지하기 버튼을 노출한다. */
    MY_PAGE_SUBSCRIBER(null),
    UNKNOWN(null),
    ;

    val isSubscriber: Boolean get() = this == MY_PAGE_SUBSCRIBER
}

/** 결제 유도 화면에서 안내하는 위시보드 Plus 전용 혜택 */
enum class PlusFeature(val title: String, val description: String) {
    COLLECTION(
        title = "컬렉션으로 폴더 모으기",
        description = "컬렉션 안에 여러 폴더를 만들고, 위시템을 나눠 정리해요.",
    ),
    FOLDER_TOTAL_PRICE(
        title = "폴더별 총 가격 확인",
        description = "폴더에 담긴 아이템의 가격을 합산해 보여줘요.",
    ),
    AD_FREE_SAVE(
        title = "아이템 저장 후 광고 제거",
        description = "아이템을 저장할 때 광고 없이 즉시 저장해요.",
    ),
}
