package com.hyeeyoung.wishboard.config

import com.hyeeyoung.wishboard.domain.model.maintenance.MaintenanceInfo
import kotlinx.coroutines.flow.MutableStateFlow

object GlobalState {
    // 서버 점검 중이면 값이 채워지고(API 응답 헤더 기준), 점검이 끝나 헤더가 사라지면 null로 돌아온다
    val maintenanceInfo: MutableStateFlow<MaintenanceInfo?> = MutableStateFlow(null)

    val autoLoginExpiryInfo: MutableStateFlow<Pair<Boolean, String>> = MutableStateFlow(false to "") // TODO 데이터타입 변경 필요
    var previousBottomBarRoute: MutableStateFlow<String?> = MutableStateFlow(null)
    var reselectedBottomBarRoute: MutableStateFlow<String?> = MutableStateFlow(null)

    // 현재 활성화된 화면이 아이템 선택 모드에 진입하면 값이 채워지고, 하단 네비게이션 바 대신 선택 모드 액션 바가 노출된다
    val bottomBarSelectionModeState: MutableStateFlow<BottomBarSelectionModeState?> = MutableStateFlow(null)
}

data class BottomBarSelectionModeState(
    val selectedItemCount: Int,
    val isAllSelected: Boolean,
    val onClickSelectAll: () -> Unit,
    val onClickDelete: () -> Unit,
    val moreOptions: MoreOptionsState? = null,
)

data class MoreOptionsState(
    val showConvertToWish: Boolean = false,
    val showConvertToOwned: Boolean = false,
    val onClickConvertToWish: () -> Unit = {},
    val onClickConvertToOwned: () -> Unit = {},
    // 폴더 상세에서만 노출되는 "폴더에서 제거" 메뉴. null이면 노출하지 않는다.
    val onClickRemoveFromFolder: (() -> Unit)? = null,
)
