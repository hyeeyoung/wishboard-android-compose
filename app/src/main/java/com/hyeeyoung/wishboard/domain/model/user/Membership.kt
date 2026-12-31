package com.hyeeyoung.wishboard.domain.model.user

/** 서버가 스토어에 확인한 뒤 내려주는 현재 구독 상태 */
data class Membership(
    /** 이용 중인 등급. 등급이 늘어날 수 있어 [PLAN_FREE]가 아닌 값은 모두 유료 등급으로 다룬다. */
    val plan: String,
    /** 만료 시각 (Asia/Seoul, yyyy-MM-dd HH:mm:ss). 무료 등급이면 null */
    val expiresAt: String?,
    val isFreeTrial: Boolean,
    /** 이 구독을 결제한 스토어 (APPLE, GOOGLE). 무료 등급이면 null */
    val store: String?,
    /** 결제할 때 그대로 넣는 유저별 UUID (Play Billing의 obfuscatedAccountId) */
    val appAccountToken: String,
) {
    val isPaid: Boolean get() = plan != PLAN_FREE

    companion object {
        const val PLAN_FREE = "FREE"
    }
}
