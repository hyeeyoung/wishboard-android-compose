package com.hyeeyoung.wishboard.presentation.upload.model

import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import com.hyeeyoung.wishboard.domain.model.folder.containsFolder

/** 하위 폴더 선택 모드에서 보고 있는 컬렉션. 목록에 없으면 null(최상위 모드) */
fun List<FolderEntry>.browsingCollection(browsingCollectionId: Long?): FolderEntry.Collection? =
    filterIsInstance<FolderEntry.Collection>().find { it.id == browsingCollectionId }

/** 컬렉션 칩이 선택 상태인지: 선택된 폴더가 이 컬렉션 안에 있다 */
fun FolderEntry.Collection.isSelectedBy(selectedFolder: FolderItem?): Boolean =
    folders.any { it.id == selectedFolder?.id }

/** 칩 아래 캡션의 글자 부분. 선택됐으면 폴더명, 아니면 "폴더 n개". 뒤의 " >" 는 화면이 붙인다 */
fun FolderEntry.Collection.caption(selectedFolder: FolderItem?): String =
    selectedFolder?.takeIf { isSelectedBy(it) }?.name ?: "폴더 ${folders.size}개"

/**
 * 저장할 폴더 ID. 원래 폴더가 목록에 없으면(숨겨짐) 화면에서 해제할 수 없으므로, 선택이 없을 때는 원래 폴더를 지킨다.
 * 목록을 받지 못한 경우도 사용자가 원래 폴더를 보고 해제한 것이 아니라서 같은 규칙을 따른다.
 */
fun List<FolderEntry>.folderIdToSave(selectedFolder: FolderItem?, originalFolder: FolderItem?): Long? =
    selectedFolder?.id ?: originalFolder?.id?.takeIf { !containsFolder(it) }

/** 새 폴더를 목록에 넣는다. [collectionId]가 있으면 그 컬렉션의 folders 맨 앞, 없으면 최상위 맨 앞 */
fun List<FolderEntry>.withNewFolder(folder: FolderItem, collectionId: Long?): List<FolderEntry> {
    // 생성 응답보다 목록 재조회가 먼저 반영되면 이미 들어 있다. 다시 넣으면 LazyList의 key가 겹친다.
    if (containsFolder(folder.id)) return this
    if (collectionId == null) return listOf(FolderEntry.Folder(folder)) + this

    return map { entry ->
        if (entry is FolderEntry.Collection && entry.id == collectionId) {
            entry.copy(folders = listOf(folder) + entry.folders)
        } else {
            entry
        }
    }
}
