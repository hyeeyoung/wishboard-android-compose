package com.hyeeyoung.wishboard.domain.banner

import com.hyeeyoung.wishboard.domain.model.banner.Banner
import com.hyeeyoung.wishboard.domain.model.banner.BannerPlacement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 홈 상단 배너의 노출 상태를 앱 프로세스 단위로 관리한다.
 *
 * - 닫은 배너 id는 메모리에만 저장하므로 앱이 종료되면 초기화된다. (서버로 보내지 않는다)
 * - 위시리스트 화면에 다시 진입하거나 새로고침할 때마다 다음 배너로 넘어간다. 자동 롤링은 없다.
 * - ViewModel이 아니라 싱글턴이 들고 있으므로 화면이 다시 만들어져도 상태가 유지된다.
 */
@Singleton
class HomeBannerStore @Inject constructor() {
    private val dismissedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val rotationIndex = MutableStateFlow(0)

    // 위시리스트 화면에 처음 진입(앱 시작)할 때는 목록의 첫 배너를 보여주고, 그 이후 진입부터 다음 배너로 넘긴다.
    private var hasEntered = false

    /** 서버가 보낸 [banners] 중 지금 보여줄 배너. 보여줄 배너가 없으면 null이다. */
    fun currentBanner(banners: Flow<List<Banner>>): Flow<Banner?> = combine(
        banners,
        dismissedIds,
        rotationIndex,
    ) { list, dismissed, index ->
        selectHomeBanner(list, dismissed, index)
    }

    fun dismiss(bannerId: Long) {
        dismissedIds.update { it + bannerId }
    }

    /** 위시리스트 화면에 진입했을 때 호출한다. 메인 스레드에서만 호출한다. */
    fun onWishListEntered() {
        if (!hasEntered) {
            hasEntered = true
            return
        }
        showNext()
    }

    /** 다음 배너로 넘긴다. 마지막 배너 다음은 처음으로 돌아간다. (예: 위시리스트 새로고침) */
    fun showNext() {
        rotationIndex.update { it + 1 }
    }
}

/** 홈 상단에 보여줄 배너를 고른다. 서버가 보낸 순서를 그대로 쓰고, 닫은 배너만 제외한다. */
internal fun selectHomeBanner(
    banners: List<Banner>,
    dismissedIds: Set<Long>,
    rotationIndex: Int,
): Banner? {
    val visible = banners.filter { it.placement == BannerPlacement.HOME_TOP && it.id !in dismissedIds }
    if (visible.isEmpty()) return null
    return visible[rotationIndex % visible.size]
}
