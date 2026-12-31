package com.hyeeyoung.wishboard.data.remote.model.folder

import com.hyeeyoung.wishboard.data.remote.model.base.PagedResponse
import com.hyeeyoung.wishboard.domain.model.folder.FolderDetailSummary
import com.hyeeyoung.wishboard.domain.model.folder.FolderTotalPrice
import com.hyeeyoung.wishboard.presentation.upload.model.WishItemDto
import kotlinx.serialization.Serializable

/** 폴더 내 아이템 목록 한 페이지와, 함께 내려오는 폴더 요약 정보 */
@Serializable
data class FolderDetailPageDto(
    val totalPages: Int,
    val totalElements: Int,
    val first: Boolean,
    val last: Boolean,
    val size: Int,
    val content: List<WishItemDto>,
    val number: Int,
    /** Plus 구독이 없으면 null, 구독 중이고 아이템이 없으면 빈 배열 */
    val totalPrices: List<FolderTotalPriceDto>? = null,
    val wishTotalPrices: List<FolderTotalPriceDto>? = null,
) {
    fun toPagedResponse() = PagedResponse(
        totalPages = totalPages,
        totalElements = totalElements,
        first = first,
        last = last,
        size = size,
        content = content,
        number = number,
    )

    fun toSummary() = FolderDetailSummary(
        totalItemCount = totalElements,
        totalPrices = totalPrices?.map { it.toDomain() },
        wishTotalPrices = wishTotalPrices?.map { it.toDomain() },
    )
}

@Serializable
data class FolderTotalPriceDto(
    val currency: String,
    val amount: String,
) {
    fun toDomain() = FolderTotalPrice(currency = currency, amount = amount)
}
