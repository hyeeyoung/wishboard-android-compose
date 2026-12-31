package com.hyeeyoung.wishboard.domain.usecase.folder

import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.model.folder.FolderOrderOption
import com.hyeeyoung.wishboard.domain.repository.FolderRepository
import javax.inject.Inject

/**
 * 페이징 없이 최상위 폴더와 컬렉션 전체를 조회한다.
 * 감춰야 하는 항목은 빼며, 폴더 정렬 화면처럼 모두 보여줘야 할 때만 [includeHidden]을 true로 넘긴다.
 */
class GetAllFolderEntriesUseCase @Inject constructor(
    private val repository: FolderRepository,
) {
    suspend operator fun invoke(
        orderOption: FolderOrderOption,
        includeHidden: Boolean = false,
    ): Result<List<FolderEntry>> = repository.fetchAllFolderEntries(orderOption, includeHidden)
}
