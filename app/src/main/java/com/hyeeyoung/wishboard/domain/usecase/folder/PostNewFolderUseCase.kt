package com.hyeeyoung.wishboard.domain.usecase.folder

import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import com.hyeeyoung.wishboard.domain.repository.FolderRepository
import javax.inject.Inject

class PostNewFolderUseCase @Inject constructor(
    private val repository: FolderRepository,
) {
    /** [collectionId]가 있으면 그 컬렉션 안에, 없으면 최상위에 폴더를 만든다. */
    suspend operator fun invoke(folderName: String, collectionId: Long? = null): Result<FolderItem> =
        repository.createFolder(folderName = folderName, collectionId = collectionId)
}
