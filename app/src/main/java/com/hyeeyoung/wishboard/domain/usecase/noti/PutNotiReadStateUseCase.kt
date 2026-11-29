package com.hyeeyoung.wishboard.domain.usecase.noti

import com.hyeeyoung.wishboard.domain.repository.NotiRepository
import javax.inject.Inject

class PutNotiReadStateUseCase @Inject constructor(
    private val repository: NotiRepository,
) {
    suspend operator fun invoke(notificationId: Long): Result<Unit> =
        repository.updateNotiReadState(notificationId)
}
