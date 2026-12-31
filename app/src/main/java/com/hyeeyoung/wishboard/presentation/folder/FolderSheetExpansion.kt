package com.hyeeyoung.wishboard.presentation.folder

import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.model.folder.findCollectionOf

/** 폴더 지정 시트를 열 때는 선택된 폴더가 들어 있는 컬렉션만 펼쳐 둔다. */
fun initialExpandedCollectionIds(entries: List<FolderEntry>, selectedFolderId: Long?): Set<Long> =
    setOfNotNull(selectedFolderId?.let { entries.findCollectionOf(it)?.id })
