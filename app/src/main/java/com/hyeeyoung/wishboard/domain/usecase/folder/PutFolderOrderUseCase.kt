package com.hyeeyoung.wishboard.domain.usecase.folder

import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.repository.FolderRepository
import javax.inject.Inject

class PutFolderOrderUseCase @Inject constructor(
    private val repository: FolderRepository,
) {
    /** 최상위 폴더와 컬렉션 전체를 위에서 아래 순서대로 전달한다. */
    suspend operator fun invoke(entries: List<FolderEntry>): Result<Unit> =
        repository.reorder(entries)
}
