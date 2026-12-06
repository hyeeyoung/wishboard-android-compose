package com.hyeeyoung.wishboard.presentation.common

import androidx.compose.material3.SnackbarDuration
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hyeeyoung.wishboard.config.GlobalState
import com.hyeeyoung.wishboard.presentation.sign.model.snackbar.WishBoardSnackbarVisuals
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import java.net.ConnectException

open class BaseViewModel : ViewModel() {
    val snackBarChannel = Channel<WishBoardSnackbarVisuals>(
        capacity = 5,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    fun updateSnackbarMessage(
        message: String,
        vibrate: Boolean = false,
        duration: SnackbarDuration = SnackbarDuration.Short,
        exception: Throwable? = null,
    ) {
        if (exception is ConnectException) return
        // 서버 점검 중에는 점검 안내(알럿/스낵바)가 이미 원인을 알려주므로, 오류 스낵바를 함께 띄우지 않는다.
        // 점검 스낵바는 이 함수를 거치지 않고 globalSnackbarChannel로 따로 보내므로 영향이 없다.
        if (GlobalState.maintenanceInfo.value != null) return

        viewModelScope.launch {
            snackBarChannel.send(
                WishBoardSnackbarVisuals(
                    message = message,
                    vibrate = vibrate,
                    duration = duration,
                ),
            )
        }
    }

    override fun onCleared() {
        super.onCleared()

        snackBarChannel.close()
    }
}
