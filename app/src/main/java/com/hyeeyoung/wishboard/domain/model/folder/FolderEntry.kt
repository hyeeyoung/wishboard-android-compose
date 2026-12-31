package com.hyeeyoung.wishboard.domain.model.folder

enum class FolderEntryType {
    FOLDER, COLLECTION
}

/** 폴더 탭 최상위 목록의 한 칸. 폴더이거나, 여러 폴더를 묶은 컬렉션이다. */
sealed interface FolderEntry {
    val id: Long
    val name: String
    val type: FolderEntryType

    /** 폴더와 컬렉션은 ID가 겹칠 수 있어, 목록에서 항목을 구분할 때는 종류와 ID를 함께 쓴다. */
    val key: String get() = "${type.name}-$id"

    data class Folder(val folder: FolderItem) : FolderEntry {
        override val id: Long get() = folder.id
        override val name: String get() = folder.name
        override val type: FolderEntryType get() = FolderEntryType.FOLDER
    }

    data class Collection(
        override val id: Long,
        override val name: String,
        val folderCount: Int = 0,
        /** 최근에 만든 폴더부터 최대 4개의 대표 사진. 사진이 없는 폴더의 칸은 null이고, 폴더 수만큼만 들어 있다. */
        val thumbnails: List<String?> = emptyList(),
    ) : FolderEntry {
        override val type: FolderEntryType get() = FolderEntryType.COLLECTION
    }
}
