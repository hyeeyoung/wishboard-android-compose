package com.hyeeyoung.wishboard.data.remote.model.folder

import com.hyeeyoung.wishboard.data.remote.model.base.PagedResponse
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntry
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntryType
import com.hyeeyoung.wishboard.domain.model.folder.FolderItem
import kotlinx.serialization.Serializable

/**
 * 최상위 폴더 또는 컬렉션 한 칸.
 * 페이징 목록(GET /v3/folder)과 전체 목록(GET /v3/folder/list)이 내려주는 필드가 달라 양쪽 필드를 모두 받는다.
 */
@Serializable
data class FolderEntryDto(
    val type: String = FolderEntryType.FOLDER.name,
    val id: Long,
    val name: String = "",
    /** 페이징 목록의 FOLDER 에만 있다 */
    val itemCount: Int = 0,
    /** 페이징 목록의 COLLECTION 에만 있다 */
    val folderCount: Int = 0,
    /** 페이징 목록: FOLDER 는 1칸, COLLECTION 은 최대 4칸. 사진이 없는 칸은 null */
    val thumbnails: List<String?> = emptyList(),
    /** 전체 목록: 폴더의 대표 사진. 컬렉션은 항상 null */
    val thumbnail: String? = null,
    /** 전체 목록에만 있다. 미구독 유저의 컬렉션처럼 감춰야 하는 항목이면 true */
    val hidden: Boolean = false,
    /** 전체 목록의 COLLECTION 에만 있는, 컬렉션 안의 폴더 */
    val folders: List<FolderEntryDto> = emptyList(),
) {
    fun toDomain(): FolderEntry =
        if (type == FolderEntryType.COLLECTION.name) {
            FolderEntry.Collection(
                id = id,
                name = name,
                folderCount = folderCount,
                thumbnails = thumbnails,
            )
        } else {
            FolderEntry.Folder(toFolderItem())
        }

    fun toFolderItem() = FolderItem(
        id = id,
        name = name,
        thumbnail = thumbnails.firstOrNull() ?: thumbnail ?: "",
        numOfWishItem = itemCount,
    )
}

/** 전체 목록을 변환한다. [includeHidden]이 false면 감춰야 하는 최상위 항목과 컬렉션 안 폴더를 뺀다. */
fun List<FolderEntryDto>.toDomain(includeHidden: Boolean): List<FolderEntry> {
    fun List<FolderEntryDto>.visible() = filter { includeHidden || !it.hidden }

    return visible().map { dto ->
        when (val entry = dto.toDomain()) {
            is FolderEntry.Collection -> entry.copy(folders = dto.folders.visible().map { it.toFolderItem() })
            is FolderEntry.Folder -> entry
        }
    }
}

@Serializable
data class CreateFolderEntryDto(
    val type: String,
    val name: String,
    /** 폴더를 넣을 컬렉션 ID. null이면 보내지 않으며 최상위에 만들어진다 */
    val collectionId: Long? = null,
)

@Serializable
data class UpdateFolderEntryNameDto(
    val type: String,
    val name: String,
)

@Serializable
data class FolderEntryResultDto(
    val type: String = FolderEntryType.FOLDER.name,
    val id: Long,
    val name: String = "",
    val collectionId: Long? = null,
) {
    fun toFolderItem() = FolderItem(id = id, name = name)
}

@Serializable
data class ReorderFolderEntriesDto(
    val items: List<Item>,
) {
    @Serializable
    data class Item(
        val type: String,
        val id: Long,
    )
}

/** 컬렉션 안 폴더 목록 한 페이지와, 함께 내려오는 컬렉션 이름 */
@Serializable
data class CollectionFoldersDto(
    val collectionName: String = "",
    val folders: PagedResponse<FolderItemDto>,
)
