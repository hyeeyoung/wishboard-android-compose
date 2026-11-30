package com.hyeeyoung.wishboard.domain.banner

import com.hyeeyoung.wishboard.domain.model.banner.Banner
import com.hyeeyoung.wishboard.domain.model.banner.BannerPlacement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 홈 상단 배너의 노출 상태를 앱 프로세스 단위로 관리한다.
 *
 * - 닫은 배너 id는 메모리에만 저장하므로 앱이 종료되면 초기화된다. (서버로 보내지 않는다)
 * - 위시리스트 화면에 다시 진입하거나 새로고침할 때마다 다음 배너로 넘어간다. 자동 롤링은 없다.
 * - 서버가 새 목록을 보내도 보이던 배너가 목록에 남아 있으면 그대로 두고, 빠졌으면(예: 노출 종료) 바로 다음 배너로 바꾼다.
 *   보여줄 배너가 없으면(빈 목록이거나 남은 배너를 모두 닫음) null이다.
 * - ViewModel이 아니라 싱글턴이 들고 있으므로 화면이 다시 만들어져도 상태가 유지된다.
 */
@Singleton
class HomeBannerStore @Inject constructor() {
    private val dismissedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val rotationCount = MutableStateFlow(0)

    // 마지막으로 고른 결과. 화면이 다시 만들어져 새로 구독해도 이어서 보여주기 위해 들고 있다.
    private var lastSelection = HomeBannerSelection()

    // 위시리스트 화면에 처음 진입(앱 시작)할 때는 목록의 첫 배너를 보여주고, 그 이후 진입부터 다음 배너로 넘긴다.
    private var hasEntered = false

    /** 서버가 보낸 [banners] 중 지금 보여줄 배너. 보여줄 배너가 없으면 null이다. */
    fun currentBanner(banners: Flow<List<Banner>>): Flow<Banner?> = flow {
        // 구독할 때마다 마지막 선택을 이어받는다.
        val selections = combine(banners, dismissedIds, rotationCount) { list, dismissed, rotation ->
            Triple(list, dismissed, rotation)
        }.scan(lastSelection) { previous, (list, dismissed, rotation) ->
            selectHomeBanner(list, dismissed, rotation, previous)
        }.drop(1) // scan의 초기값은 건너뛴다.
        emitAll(selections.onEach { lastSelection = it }.map { it.banner })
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
        rotationCount.update { it + 1 }
    }
}

/**
 * 지금 보여주는 배너와, 그 배너를 고른 시점에 보이던 배너 id 순서.
 * 보이던 배너가 목록에서 사라졌을 때 "그 다음 배너"가 무엇이었는지 찾는 데 쓴다.
 */
internal data class HomeBannerSelection(
    val banner: Banner? = null,
    val visibleIds: List<Long> = emptyList(),
    val rotation: Int = 0,
)

/**
 * 홈 상단에 보여줄 배너를 고른다. 서버가 보낸 순서를 그대로 쓰고, 닫은 배너만 제외한다.
 *
 * - [rotation]이 [previous]보다 늘었으면 다음 배너로 넘긴다.
 * - 그대로면 보이던 배너를 유지하고, 목록에서 빠졌으면 이전 순서상 그 다음 배너로 바꾼다.
 */
internal fun selectHomeBanner(
    banners: List<Banner>,
    dismissedIds: Set<Long>,
    rotation: Int,
    previous: HomeBannerSelection = HomeBannerSelection(),
): HomeBannerSelection {
    val visible = banners.filter { it.placement == BannerPlacement.HOME_TOP && it.id !in dismissedIds }
    val visibleIds = visible.map { it.id }
    val shownId = previous.banner?.id
    val picked = when {
        visible.isEmpty() -> null
        shownId == null -> visible.first()
        rotation != previous.rotation -> visible[(visibleIds.indexOf(shownId) + 1) % visible.size]
        shownId in visibleIds -> visible[visibleIds.indexOf(shownId)]
        else -> previous.visibleIds.successorsOf(shownId).firstOrNull { it in visibleIds }
            ?.let { successorId -> visible[visibleIds.indexOf(successorId)] }
            ?: visible.first()
    }
    return HomeBannerSelection(banner = picked, visibleIds = visibleIds, rotation = rotation)
}

// [id] 다음부터 끝까지, 이어서 처음부터 [id] 앞까지 순서대로의 id. 모르는 id면 빈 목록이다.
private fun List<Long>.successorsOf(id: Long): List<Long> {
    val index = indexOf(id)
    if (index < 0) return emptyList()
    return drop(index + 1) + take(index)
}
