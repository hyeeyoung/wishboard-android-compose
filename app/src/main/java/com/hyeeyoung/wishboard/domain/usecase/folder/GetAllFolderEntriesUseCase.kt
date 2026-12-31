package com.hyeeyoung.wishboard.domain.usecase.folder

import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.model.folder.FolderOrderOption
import com.hyeeyoung.wishboard.domain.repository.FolderRepository
import javax.inject.Inject

/** 페이징 없이 최상위 폴더와 컬렉션 전체를 조회한다. 폴더 정렬 화면에서 쓴다. */
class GetAllFolderEntriesUseCase @Inject constructor(
    private val repository: FolderRepository,
) {
    suspend operator fun invoke(orderOption: FolderOrderOption): Result<List<FolderEntry>> =
        repository.fetchAllFolderEntries(orderOption)
}
