package com.hyeeyoung.wishboard.presentation.noti.model

import com.hyeeyoung.wishboard.domain.model.noti.NotiHistoryItem

data class NotiListUiModel(
    val notiList: List<NotiHistoryItem> = emptyList(),
    val isRefreshing: Boolean = false,
    val isFirstLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val isLastPage: Boolean = false,
)
