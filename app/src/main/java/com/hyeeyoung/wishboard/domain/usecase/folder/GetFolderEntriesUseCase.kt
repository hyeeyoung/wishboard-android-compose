package com.hyeeyoung.wishboard.domain.usecase.folder

import androidx.paging.PagingData
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.repository.FolderRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** 폴더 탭에 보여줄 최상위 폴더와 컬렉션 목록 */
class GetFolderEntriesUseCase @Inject constructor(
    private val repository: FolderRepository,
) {
    operator fun invoke(): Flow<PagingData<FolderEntry>> =
        repository.fetchFolderEntries()
}
