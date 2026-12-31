package com.hyeeyoung.wishboard.presentation.folder

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.domain.model.folder.FolderTotalPrice
import com.hyeeyoung.wishboard.presentation.util.annotation.DefaultPreview
import com.hyeeyoung.wishboard.presentation.util.extension.rippleClickable
import com.hyeeyoung.wishboard.presentation.wish.model.WishListViewType
import com.hyeeyoung.wishboard.presentation.wish.screen.SelectableCircleButton
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/** 폴더 상세 헤더에서 아이템 개수 옆에 노출하는 총 가격 영역의 상태 */
sealed interface FolderTotalPriceState {
    /** 가격 영역 자체를 노출하지 않는다. (empty 뷰, 선택 모드, 구독 여부 확인 전) */
    data object Hidden : FolderTotalPriceState

    /** Plus 미구독 유저. 실제 가격 대신 블러 처리한 임의의 가격과 결제 유도 버튼을 노출한다. */
    data object Locked : FolderTotalPriceState

    /** Plus 구독 유저. 폴더 내 아이템의 총 가격을 통화별로 노출한다. */
    data class Visible(val totalPrices: List<FolderTotalPrice>) : FolderTotalPriceState {
        /** 통화가 섞여 있으면 환산하지 않고 통화별 합계를 나란히 보여준다. */
        val text: String get() = totalPrices.joinToString(separator = " · ") { it.toDisplayText() }
    }

    companion object {
        fun of(
            isSelectionMode: Boolean,
            itemCount: Int,
            isPlusSubscriber: Boolean?,
            totalPrices: List<FolderTotalPrice>?,
        ): FolderTotalPriceState = when {
            isSelectionMode || itemCount <= 0 || isPlusSubscriber == null -> Hidden
            !isPlusSubscriber -> Locked
            !totalPrices.isNullOrEmpty() -> Visible(totalPrices)
            else -> Hidden
        }
    }
}

/** 원화는 "783,000원", 그 외 통화는 "12.50 USD"처럼 소수 자릿수를 유지해 보여준다. */
internal fun FolderTotalPrice.toDisplayText(): String {
    val number = amount.toBigDecimalOrNull() ?: return "$amount $currency"
    val formatted = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = number.scale().coerceAtLeast(0)
        maximumFractionDigits = number.scale().coerceAtLeast(0)
    }.format(number)
    return if (currency == CURRENCY_KRW) "${formatted}원" else "$formatted $currency"
}

private const val CURRENCY_KRW = "KRW"

/**
 * 스크롤에 따라 접히는 타이틀 영역의 상태.
 * 리스트를 아래로 스크롤하면 타이틀 영역이 먼저 접히고, 리스트가 최상단에 닿은 뒤 더 당기면 다시 펼쳐진다.
 */
@Stable
class CollapsingTitleState {
    var heightPx by mutableFloatStateOf(0f)
        internal set

    /** 타이틀 영역이 위로 밀려 올라간 거리. 0(완전히 펼침) ~ -heightPx(완전히 접힘) */
    var offsetPx by mutableFloatStateOf(0f)
        private set

    val isCollapsed: Boolean get() = heightPx > 0f && offsetPx <= -heightPx

    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y >= 0f) return Offset.Zero
            return Offset(x = 0f, y = scrollBy(available.y))
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (available.y <= 0f) return Offset.Zero
            return Offset(x = 0f, y = scrollBy(available.y))
        }
    }

    /** @return 타이틀 영역이 실제로 움직인 거리 */
    private fun scrollBy(delta: Float): Float {
        val newOffset = (offsetPx + delta).coerceIn(-heightPx, 0f)
        val consumed = newOffset - offsetPx
        offsetPx = newOffset
        return consumed
    }

    fun expand() {
        offsetPx = 0f
    }

    fun collapse() {
        offsetPx = -heightPx
    }
}

/** 컬렉션명(있을 때만)과 폴더명을 노출하는 타이틀 영역. [state]의 offset만큼 위로 접힌다. */
@Composable
fun FolderDetailTitle(
    state: CollapsingTitleState,
    folderName: String,
    collectionName: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(maxHeight = Constraints.Infinity))
                val offset = state.offsetPx.roundToInt().coerceIn(-placeable.height, 0)
                layout(placeable.width, placeable.height + offset) {
                    placeable.place(0, offset)
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { state.heightPx = it.height.toFloat() }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!collectionName.isNullOrBlank()) {
                Text(
                    text = collectionName,
                    style = WishBoardTheme.typography.suitH3,
                    color = WishBoardTheme.colors.gray200,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = folderName,
                style = WishBoardTheme.typography.suitH0.copy(lineHeight = 26.sp),
                color = WishBoardTheme.colors.gray700,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 아이템 개수·총 가격과 소장템 제외·뷰 타입 버튼을 노출하는 영역. 타이틀 영역이 접혀도 탑바 아래에 고정된다. */
@Composable
fun FolderDetailSummaryBar(
    itemCount: Int,
    totalPriceState: FolderTotalPriceState,
    viewType: WishListViewType,
    isExcludeOwnedItems: Boolean,
    onClickTotalPriceGuide: () -> Unit,
    updateViewType: () -> Unit,
    updateExcludeOwnedItems: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "전체 ${itemCount}개" + if (totalPriceState == FolderTotalPriceState.Hidden) "" else " · ",
                style = WishBoardTheme.typography.suitD3.copy(lineHeight = 14.sp),
                color = WishBoardTheme.colors.gray200,
            )

            when (totalPriceState) {
                FolderTotalPriceState.Hidden -> Unit

                FolderTotalPriceState.Locked -> {
                    BlurredPriceText(price = LOCKED_TOTAL_PRICE_PLACEHOLDER)
                    TotalPriceText(text = "원")
                    TotalPriceGuideButton(onClick = onClickTotalPriceGuide)
                }

                is FolderTotalPriceState.Visible -> {
                    TotalPriceText(text = totalPriceState.text)
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            SelectableCircleButton(
                modifier = Modifier.padding(end = 5.dp),
                isSelected = isExcludeOwnedItems,
                onClick = { updateExcludeOwnedItems(!isExcludeOwnedItems) },
            )

            Text(
                modifier = Modifier.padding(end = 10.dp),
                text = "소장템 제외",
                style = WishBoardTheme.typography.suitD3,
                color = WishBoardTheme.colors.gray200,
            )

            Icon(
                modifier = Modifier
                    .size(24.dp)
                    .rippleClickable { updateViewType() },
                painter = painterResource(id = viewType.iconRes),
                contentDescription = viewType.description,
                tint = Color.Unspecified,
            )
        }
    }
}

@Composable
private fun TotalPriceText(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier,
        text = text,
        style = WishBoardTheme.typography.suitH5.copy(lineHeight = 14.sp),
        color = WishBoardTheme.colors.gray200,
    )
}

/** 미구독 유저에게 보여주는 블러 처리된 가격. 실제 가격이 아니므로 스크린 리더는 읽지 않는다. */
@Composable
private fun BlurredPriceText(price: String) {
    val style = WishBoardTheme.typography.suitH5.copy(lineHeight = 14.sp)
    val color = WishBoardTheme.colors.gray200

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Text(
            modifier = Modifier
                .blur(radius = PRICE_BLUR_RADIUS, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                .clearAndSetSemantics {},
            text = price,
            style = style,
            color = color,
        )
    } else {
        // Modifier.blur는 Android 12 미만에서 동작하지 않아, 글자는 투명하게 두고 번진 그림자만 그려 블러를 흉내 낸다.
        val blurRadiusPx = with(LocalDensity.current) { (PRICE_BLUR_RADIUS * 2).toPx() }
        Text(
            modifier = Modifier.clearAndSetSemantics {},
            text = price,
            style = style.copy(shadow = Shadow(color = color, blurRadius = blurRadiusPx)),
            color = Color.Transparent,
        )
    }
}

@Composable
private fun TotalPriceGuideButton(onClick: () -> Unit) {
    Icon(
        modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(WishBoardTheme.colors.gray200)
            .rippleClickable { onClick() },
        painter = painterResource(id = R.drawable.ic_question_mark),
        contentDescription = "총 가격 안내",
        tint = WishBoardTheme.colors.white,
    )
}

/** 미구독 유저에게 블러 처리해 보여주는 임의의 가격. 실제 총 가격과 무관하다. */
private const val LOCKED_TOTAL_PRICE_PLACEHOLDER = "783,000"
private val PRICE_BLUR_RADIUS = 4.dp

@Composable
@DefaultPreview
private fun PreviewFolderDetailHeaderLocked() {
    Column(modifier = Modifier.background(WishBoardTheme.colors.white)) {
        FolderDetailTitle(state = CollapsingTitleState(), folderName = "운동화", collectionName = "신발")
        FolderDetailSummaryBar(
            itemCount = 7,
            totalPriceState = FolderTotalPriceState.Locked,
            viewType = WishListViewType.GRID_2_COLUMN,
            isExcludeOwnedItems = false,
            onClickTotalPriceGuide = {},
            updateViewType = {},
            updateExcludeOwnedItems = {},
        )
    }
}

@Composable
@DefaultPreview
private fun PreviewFolderDetailHeaderVisible() {
    Column(modifier = Modifier.background(WishBoardTheme.colors.white)) {
        FolderDetailTitle(state = CollapsingTitleState(), folderName = "운동화", collectionName = null)
        FolderDetailSummaryBar(
            itemCount = 7,
            totalPriceState = FolderTotalPriceState.Visible(listOf(FolderTotalPrice("KRW", "1783000"))),
            viewType = WishListViewType.GRID_2_COLUMN,
            isExcludeOwnedItems = false,
            onClickTotalPriceGuide = {},
            updateViewType = {},
            updateExcludeOwnedItems = {},
        )
    }
}
