package com.hyeeyoung.wishboard.domain.usecase.folder

import com.hyeeyoung.wishboard.domain.model.folder.FolderEntryType
import com.hyeeyoung.wishboard.domain.repository.FolderRepository
import javax.inject.Inject

class PutFolderNameUseCase @Inject constructor(
    private val repository: FolderRepository,
) {
    suspend operator fun invoke(
        folderId: Long,
        folderName: String,
        type: FolderEntryType = FolderEntryType.FOLDER,
    ): Result<Unit> = repository.updateName(type = type, id = folderId, name = folderName)
}
