package com.hyeeyoung.wishboard.presentation.folder

import com.hyeeyoung.wishboard.domain.model.folder.FolderTotalPrice

/**
 * 폴더 상세 헤더에 보여줄 요약 정보. 모두 폴더 내 아이템 목록 조회 응답에서 온 값이며,
 * 응답을 받기 전에는 전부 null이다.
 */
data class FolderDetailSummaryUiModel(
    /** 현재 필터 기준의 전체 아이템 수 */
    val totalItemCount: Int? = null,
    /** Plus 구독 여부. null이면 아직 알 수 없어 가격 영역을 노출하지 않는다. */
    val isPlusSubscriber: Boolean? = null,
    /** 통화별 총 가격. Plus 구독 유저에게만 있으며, 소장템 제외 중이면 위시 아이템만의 합계다. */
    val totalPrices: List<FolderTotalPrice>? = null,
)
