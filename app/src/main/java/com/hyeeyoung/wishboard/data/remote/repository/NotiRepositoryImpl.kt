package com.hyeeyoung.wishboard.data.remote.repository

import com.hyeeyoung.wishboard.data.remote.service.NotiService
import com.hyeeyoung.wishboard.domain.model.noti.NotiHistoryPage
import com.hyeeyoung.wishboard.domain.repository.NotiRepository
import com.hyeeyoung.wishboard.presentation.sign.model.NotiItem
import javax.inject.Inject

class NotiRepositoryImpl @Inject constructor(
    private val notiService: NotiService,
) : NotiRepository {
    override suspend fun fetchNotiHistory(page: Int, size: Int): Result<NotiHistoryPage> = runCatching {
        val response = notiService.fetchNotiHistory(page = page, size = size).data
        NotiHistoryPage(
            // 모르는 category는 건너뛴다.
            items = response.content.mapNotNull { it.toDomain() },
            isLast = response.last,
        )
    }

    override suspend fun fetchAllNotiList(): Result<List<NotiItem>> = runCatching {
        notiService.fetchAllNotiList().data.map { it.toDomain() }
    }

    override suspend fun updateNotiReadState(notificationId: Long): Result<Unit> = runCatching {
        notiService.updateNotiReadState(notificationId = notificationId)
    }
}
