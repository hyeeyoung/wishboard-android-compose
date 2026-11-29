package com.hyeeyoung.wishboard.presentation.noti

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.config.navigation.screen.Calendar
import com.hyeeyoung.wishboard.designsystem.component.WishBoardEmptyView
import com.hyeeyoung.wishboard.designsystem.component.WishBoardGlobalSnackbarMessage
import com.hyeeyoung.wishboard.designsystem.component.button.LegacyWishBoardIconButton
import com.hyeeyoung.wishboard.designsystem.component.divider.WishBoardDivider
import com.hyeeyoung.wishboard.designsystem.component.image.Image
import com.hyeeyoung.wishboard.designsystem.component.image.WishBoardInitialPlaceHolder
import com.hyeeyoung.wishboard.designsystem.component.loading.ThreeDotsLoadingView
import com.hyeeyoung.wishboard.designsystem.component.topbar.WishBoardTopBar
import com.hyeeyoung.wishboard.designsystem.style.Green500
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.domain.model.noti.NotiType
import com.hyeeyoung.wishboard.domain.model.noti.NotiHistoryItem
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardTopBarModel
import com.hyeeyoung.wishboard.presentation.util.extension.formatAsTimeAgo
import com.hyeeyoung.wishboard.presentation.util.extension.getDomainName
import com.hyeeyoung.wishboard.presentation.util.extension.moveToWebView
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable
import com.hyeeyoung.wishboard.presentation.util.extension.safePopBackStack
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import timber.log.Timber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotiScreen(
    navController: NavHostController,
    viewModel: NotiViewModel = hiltViewModel(),
) {
    val uiModel by viewModel.uiModel.collectAsStateWithLifecycle()
    val context = LocalContext.current

    WishBoardGlobalSnackbarMessage(snackbarChannel = viewModel.snackBarChannel)

    LaunchedEffect(Unit) {
        viewModel.refreshNotiListTrigger.collectLatest {
            Timber.e("알림 리스트 리프레시")
            viewModel.fetchNotiHistory(true)
        }
    }

    PullToRefreshBox(
        isRefreshing = uiModel.isRefreshing,
        onRefresh = {
            viewModel.fetchNotiHistory(true)
        },
    ) {
        NotiScreen(
            notiList = uiModel.notiList,
            isFirstLoading = uiModel.isFirstLoading,
            isLoadingMore = uiModel.isLoadingMore,
            onLoadMore = viewModel::loadNextPage,
            updateReadState = { notificationId ->
                if (uiModel.notiList.find { it.notificationId == notificationId }?.isRead == false) {
                    val nm = NotificationManagerCompat.from(context)
                    nm.activeNotifications.firstOrNull()?.let { nm.cancel(it.tag, it.id) }
                }
                viewModel.updateReadState(notificationId)
            },
            updateSnackbarMessage = viewModel::updateSnackbarMessage,
            moveToWebView = { title, url ->
                navController.moveToWebView(
                    title = title,
                    url = url,
                )
            },
            onClickCalendar = {
                navController.navigate(Calendar.route)
            },
            onClickBack = navController::safePopBackStack,
        )
    }
}

@Composable
fun NotiScreen(
    notiList: List<NotiHistoryItem>,
    isFirstLoading: Boolean,
    isLoadingMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    updateReadState: (id: Long) -> Unit,
    updateSnackbarMessage: (String) -> Unit,
    moveToWebView: (title: String?, url: String) -> Unit,
    onClickCalendar: () -> Unit,
    onClickBack: () -> Unit,
) {
    val snackbarMsgForNotiLink = stringResource(id = R.string.noti_item_url_snackbar_text)
    val lazyListState = rememberLazyListState()
    LoadMoreEffect(lazyListState = lazyListState, itemCount = notiList.size, onLoadMore = onLoadMore)

    Scaffold(
        topBar = {
            WishBoardTopBar(
                topBarModel = WishBoardTopBarModel(
                    title = stringResource(id = R.string.noti),
                    onClickStartIcon = onClickBack,
                ),
                endComponent = {
                    Row(modifier = it) {
                        LegacyWishBoardIconButton(iconRes = R.drawable.ic_calendar, onClick = { onClickCalendar() })
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                },
            )
        },
    ) { paddingValues ->
        val contentModifier = Modifier
            .fillMaxSize()
            .background(WishBoardTheme.colors.white)
            .padding(top = paddingValues.calculateTopPadding())

        if (isFirstLoading) {
            Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                ThreeDotsLoadingView()
            }
        } else if (notiList.isEmpty()) {
            WishBoardEmptyView(modifier = contentModifier, guideTextRes = R.string.empty_noti_guide_text)
        } else {
            LazyColumn(state = lazyListState, modifier = contentModifier.padding(top = 7.dp)) {
                itemsIndexed(notiList, key = { _, noti -> noti.notificationId }) { idx, noti ->
                    when (noti) {
                        is NotiHistoryItem.ItemNoti -> ItemNotiRow(
                            noti = noti,
                            onClickNotiWithLink = { site ->
                                moveToWebView(site.getDomainName(), site)
                                updateReadState(noti.notificationId)
                            },
                            onClickNotiWithoutLink = {
                                updateSnackbarMessage(snackbarMsgForNotiLink)
                                updateReadState(noti.notificationId)
                            },
                        )

                        is NotiHistoryItem.SystemNoti -> SystemNotiRow(
                            noti = noti,
                            onClick = { updateReadState(noti.notificationId) },
                        )
                    }
                    if (idx < notiList.lastIndex) WishBoardDivider()
                }
                if (isLoadingMore) {
                    item(key = "loading_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            ThreeDotsLoadingView()
                        }
                    }
                }
            }
        }
    }
}

/** 목록 끝에 가까워지면 [onLoadMore]를 호출한다. 목록이 늘어나면 다시 감시한다. */
@Composable
private fun LoadMoreEffect(lazyListState: LazyListState, itemCount: Int, onLoadMore: () -> Unit) {
    val currentOnLoadMore by androidx.compose.runtime.rememberUpdatedState(onLoadMore)
    LaunchedEffect(lazyListState, itemCount) {
        snapshotFlow {
            val lastVisible = lazyListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= itemCount - LOAD_MORE_THRESHOLD
        }
            .distinctUntilChanged()
            .filter { it && itemCount > 0 }
            .collect { currentOnLoadMore() }
    }
}

private const val LOAD_MORE_THRESHOLD = 3

@Composable
private fun ItemNotiRow(
    noti: NotiHistoryItem.ItemNoti,
    onClickNotiWithLink: (String) -> Unit = {},
    onClickNotiWithoutLink: () -> Unit = {},
) {
    val imageSize = 80
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .noRippleClickable {
                if (!noti.itemUrl.isNullOrEmpty()) {
                    onClickNotiWithLink(noti.itemUrl)
                } else {
                    onClickNotiWithoutLink()
                }
            },
    ) {
        Image(
            model = noti.itemImage,
            modifier = Modifier
                .size(imageSize.dp)
                .clip(CircleShape),
            placeHolder = { imageModifier ->
                WishBoardInitialPlaceHolder(modifier = imageModifier)
            },
        )
        Column(
            modifier = Modifier
                .height(imageSize.dp)
                .padding(start = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    modifier = Modifier.padding(end = 4.dp),
                    text = "${noti.notiType.label} ${stringResource(id = R.string.noti)}",
                    style = WishBoardTheme.typography.suitH5,
                    color = WishBoardTheme.colors.gray700,
                )
                if (!noti.isRead) Canvas(modifier = Modifier.size(8.dp), onDraw = { drawCircle(color = Green500) })
            }

            Text(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .weight(1f),
                text = noti.itemName,
                style = WishBoardTheme.typography.suitD3M,
                color = WishBoardTheme.colors.gray700,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = noti.notiDate?.formatAsTimeAgo() ?: "",
                style = WishBoardTheme.typography.suitD3,
                color = WishBoardTheme.colors.gray200,
            )
        }
    }
}

@Composable
private fun SystemNotiRow(noti: NotiHistoryItem.SystemNoti, onClick: () -> Unit = {}) {
    val imageSize = 80
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .noRippleClickable(onClick = onClick),
    ) {
        Image(
            model = null,
            modifier = Modifier
                .size(imageSize.dp)
                .clip(CircleShape),
            placeHolder = { imageModifier ->
                WishBoardInitialPlaceHolder(modifier = imageModifier)
            },
        )
        Column(
            modifier = Modifier
                .height(imageSize.dp)
                .padding(start = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .weight(1f, fill = false),
                    text = noti.title,
                    style = WishBoardTheme.typography.suitH5,
                    color = WishBoardTheme.colors.gray700,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!noti.isRead) Canvas(modifier = Modifier.size(8.dp), onDraw = { drawCircle(color = Green500) })
            }

            Text(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .weight(1f),
                text = noti.body,
                style = WishBoardTheme.typography.suitD3M,
                color = WishBoardTheme.colors.gray700,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = noti.notiDate?.formatAsTimeAgo() ?: "",
                style = WishBoardTheme.typography.suitD3,
                color = WishBoardTheme.colors.gray200,
            )
        }
    }
}

@Composable
@Preview
fun PreviewNotiScreen() {
    val itemNoti = NotiHistoryItem.ItemNoti(
        notificationId = 1L,
        notiDate = kotlinx.datetime.LocalDateTime(2025, 3, 20, 13, 13),
        isRead = false,
        itemId = 1L,
        itemName = "Bean Ring Gold",
        itemImage = "https://url.kr/8vwf1e",
        itemUrl = "https://www.naver.com/",
        notiType = NotiType.RESTOCK,
    )
    val systemNoti = NotiHistoryItem.SystemNoti(
        notificationId = 100L,
        notiDate = kotlinx.datetime.LocalDateTime(2025, 3, 21, 9, 0),
        isRead = false,
        title = "위시보드 업데이트 안내",
        body = "새로운 기능이 추가됐어요. 지금 확인해보세요!",
    )

    val notiList = listOf(systemNoti) + List(6) { idx -> itemNoti.copy(notificationId = idx.toLong()) }

    NotiScreen(
        notiList = notiList,
        isFirstLoading = false,
        updateReadState = {},
        updateSnackbarMessage = {},
        moveToWebView = { _, _ -> },
        onClickCalendar = {},
        onClickBack = {},
    )
}

@Composable
@Preview
fun PreviewNotiScreenFirstLoading() {
    NotiScreen(
        notiList = emptyList(),
        isFirstLoading = true,
        updateReadState = {},
        updateSnackbarMessage = {},
        moveToWebView = { _, _ -> },
        onClickCalendar = {},
        onClickBack = {},
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewNotiItem() {
    Column {
        ItemNotiRow(
            noti = NotiHistoryItem.ItemNoti(
                notificationId = 1L,
                notiDate = kotlinx.datetime.LocalDateTime(2024, 3, 20, 13, 13),
                isRead = false,
                itemId = 1L,
                itemName = "Bean Ring Gold",
                itemImage = "https://url.kr/8vwf1e",
                itemUrl = "https://www.naver.com/",
                notiType = NotiType.RESTOCK,
            ),
        )
        SystemNotiRow(
            noti = NotiHistoryItem.SystemNoti(
                notificationId = 2L,
                notiDate = kotlinx.datetime.LocalDateTime(2024, 3, 20, 13, 13),
                isRead = false,
                title = "위시보드 업데이트 안내",
                body = "새로운 기능이 추가됐어요. 지금 확인해보세요!",
            ),
        )
    }
}
