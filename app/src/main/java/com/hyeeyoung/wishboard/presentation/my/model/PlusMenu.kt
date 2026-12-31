package com.hyeeyoung.wishboard.presentation.my.model

import androidx.annotation.StringRes
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.domain.model.user.FreeTrialStatus
import com.hyeeyoung.wishboard.domain.model.user.Membership

/** 마이페이지의 Wish Board Plus 메뉴. 유저의 구독 상태에 따라 이름만 달라지고, 누르면 모두 결제 유도 화면으로 간다. */
enum class PlusMenu(@StringRes val nameRes: Int) {
    /** 구독 전이고 무료 체험을 받을 수 있는 유저 */
    FREE_TRIAL(R.string.my_menu_plus_free_trial),

    /** 구독 전이고 무료 체험은 받을 수 없는 유저 */
    TRY_PLUS(R.string.my_menu_plus_try),

    /** 이용 중인 유저 (무료 체험 중 포함) */
    BENEFITS(R.string.my_menu_plus_benefits),
}

/**
 * @param hasFreeTrialHistory 서버가 아는 무료 체험 이력 (계정당 한 번, iOS·Android 통합)
 * @param isFreeTrialOfferedByStore 스토어가 이 기기의 계정에 무료 체험 오퍼를 주는지.
 * 서버에 이력이 없어도 스토어가 체험 대상이 아니라고 하면 체험 문구를 보여주지 않는다.
 */
fun plusMenuOf(isPaid: Boolean, hasFreeTrialHistory: Boolean, isFreeTrialOfferedByStore: Boolean): PlusMenu = when {
    isPaid -> PlusMenu.BENEFITS
    !hasFreeTrialHistory && isFreeTrialOfferedByStore -> PlusMenu.FREE_TRIAL
    else -> PlusMenu.TRY_PLUS
}

/** 프로필 닉네임 위에 붙는 배지. 이용 중인 유저에게만 보여준다. */
enum class PlusBadge(@StringRes val nameRes: Int) {
    PLUS(R.string.my_badge_plus),
    FREE_TRIAL(R.string.my_badge_plus_free_trial),
}

fun plusBadgeOf(membership: Membership): PlusBadge? = when {
    !membership.isPaid -> null
    membership.freeTrialStatus == FreeTrialStatus.IN_PROGRESS -> PlusBadge.FREE_TRIAL
    else -> PlusBadge.PLUS
}
