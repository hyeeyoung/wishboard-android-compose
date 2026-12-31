package com.hyeeyoung.wishboard.domain.usecase.folder

import com.hyeeyoung.wishboard.domain.repository.FolderRepository
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/** 컬렉션 안 폴더를 조회할 때 함께 내려온 컬렉션 이름 */
class GetCollectionNameUseCase @Inject constructor(
    private val repository: FolderRepository,
) {
    operator fun invoke(): StateFlow<String?> = repository.collectionName
}
