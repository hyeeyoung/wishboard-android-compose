package com.hyeeyoung.wishboard.domain.usecase.folder

import com.hyeeyoung.wishboard.domain.repository.FolderRepository
import javax.inject.Inject

class PostNewCollectionUseCase @Inject constructor(
    private val repository: FolderRepository,
) {
    suspend operator fun invoke(collectionName: String): Result<Unit> =
        repository.createCollection(collectionName = collectionName)
}
