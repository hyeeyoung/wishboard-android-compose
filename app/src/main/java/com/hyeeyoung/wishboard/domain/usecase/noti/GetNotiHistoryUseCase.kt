package com.hyeeyoung.wishboard.domain.usecase.noti

import com.hyeeyoung.wishboard.domain.model.noti.NotiHistoryPage
import com.hyeeyoung.wishboard.domain.repository.NotiRepository
import javax.inject.Inject

class GetNotiHistoryUseCase @Inject constructor(
    private val repository: NotiRepository,
) {
    suspend operator fun invoke(page: Int, size: Int): Result<NotiHistoryPage> =
        repository.fetchNotiHistory(page = page, size = size)
}
