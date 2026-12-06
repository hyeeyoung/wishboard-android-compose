package com.hyeeyoung.wishboard.core.analytics

import android.content.Context
import com.hyeeyoung.wishboard.BuildConfig
import com.mixpanel.android.mpmetrics.MixpanelAPI
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 믹스패널 래퍼. 빌드 타입별 토큰(dev/prod)으로 인스턴스를 하나만 만든다.
 * 토큰이 비어 있거나 믹스패널 호출이 실패해도 앱 동작에는 영향이 없도록 모든 호출을 안전하게 감싼다.
 */
@Singleton
class WishBoardAnalytics @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val mixpanel: MixpanelAPI? = createMixpanel(context)

    /** 이벤트를 적재한다. */
    fun track(event: AnalyticsEvent) {
        Timber.d("$TAG track: ${event.name}, ${event.properties}")
        mixpanel?.let { runCatching { it.track(event.name, event.properties.toJsonObject()) }.logOnFailure() }
    }

    /**
     * 로그인·회원가입 응답의 서버 유저 ID([userId])로 유저를 식별한다.
     * distinct id로 쓰고, 이후 모든 이벤트에 `user_id`가 슈퍼 프로퍼티로 붙게 한다. ID가 없으면 건너뛴다.
     */
    fun identify(userId: Long?) {
        if (userId == null) {
            Timber.w("$TAG identify skipped: user id is null")
            return
        }
        mixpanel?.let {
            runCatching {
                it.identify(userId.toString())
                // Once는 이미 값이 있으면 덮어쓰지 않으므로, 강제 로그아웃 뒤 다른 계정으로 로그인한 경우를 위해 먼저 지운다.
                it.unregisterSuperProperty(PROPERTY_USER_ID)
                it.registerSuperPropertiesOnce(JSONObject().put(PROPERTY_USER_ID, userId))
            }.logOnFailure()
        }
        Timber.d("$TAG identify: $userId")
    }

    /** 로그아웃·탈퇴 성공 후 호출한다. 식별 정보와 슈퍼 프로퍼티를 지운다. */
    fun reset() {
        mixpanel?.let { runCatching { it.reset() }.logOnFailure() }
        Timber.d("$TAG reset")
    }

    private fun createMixpanel(context: Context): MixpanelAPI? {
        val token = BuildConfig.MIXPANEL_PROJECT_TOKEN
        if (token.isBlank()) {
            Timber.w("$TAG disabled: MIXPANEL_PROJECT_TOKEN is empty")
            return null
        }
        return runCatching { MixpanelAPI.getInstance(context, token, TRACK_AUTOMATIC_EVENTS) }
            .onFailure { Timber.e(it, "$TAG initialize failed") }
            .getOrNull()
    }

    private fun Result<*>.logOnFailure() {
        onFailure { Timber.e(it, "$TAG call failed") }
    }

    private fun Map<String, Any>.toJsonObject(): JSONObject = JSONObject().also { json ->
        forEach { (key, value) ->
            json.put(key, if (value is List<*>) JSONArray(value) else value)
        }
    }

    private companion object {
        const val TAG = "[Analytics]"
        const val TRACK_AUTOMATIC_EVENTS = true
        const val PROPERTY_USER_ID = "user_id"
    }
}
