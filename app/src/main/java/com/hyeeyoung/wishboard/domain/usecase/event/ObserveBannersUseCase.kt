package com.hyeeyoung.wishboard.domain.usecase.event

import com.hyeeyoung.wishboard.domain.model.banner.Banner
import com.hyeeyoung.wishboard.domain.repository.EventRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveBannersUseCase @Inject constructor(
    private val repository: EventRepository,
) {
    operator fun invoke(): Flow<List<Banner>> = repository.banners
}
