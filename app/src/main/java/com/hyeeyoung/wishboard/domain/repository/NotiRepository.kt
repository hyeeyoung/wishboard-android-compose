package com.hyeeyoung.wishboard.domain.repository

import com.hyeeyoung.wishboard.domain.model.noti.NotiHistoryPage
import com.hyeeyoung.wishboard.presentation.sign.model.NotiItem

interface NotiRepository {
    /** 알림 탭(v3)의 [page]번째 페이지. 0부터 시작하며, 아이템 알림과 시스템 알림이 함께 온다. */
    suspend fun fetchNotiHistory(page: Int, size: Int): Result<NotiHistoryPage>

    suspend fun fetchAllNotiList(): Result<List<NotiItem>>

    suspend fun updateNotiReadState(notificationId: Long): Result<Unit>
}
