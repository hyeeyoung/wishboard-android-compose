package com.hyeeyoung.wishboard.presentation.main

import android.os.Bundle
import android.os.Process
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.google.accompanist.systemuicontroller.rememberSystemUiController
import com.hyeeyoung.wishboard.BuildConfig
import com.hyeeyoung.wishboard.config.GlobalState
import com.hyeeyoung.wishboard.config.navigation.navhost.WishBoardNavHost
import com.hyeeyoung.wishboard.config.navigation.screen.SignScreen
import com.hyeeyoung.wishboard.designsystem.component.LocalSnackbarHostState
import com.hyeeyoung.wishboard.designsystem.component.WishBoardSnackbarMessage
import com.hyeeyoung.wishboard.designsystem.component.dialog.screen.WishBoardMaintenanceDialog
import com.hyeeyoung.wishboard.designsystem.style.WishboardTheme
import com.hyeeyoung.wishboard.presentation.debug.DebugFloatingButton
import com.hyeeyoung.wishboard.presentation.sign.model.snackbar.WishBoardSnackbarVisuals
import com.hyeeyoung.wishboard.presentation.util.extension.toMaintenanceEndTimeText
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val navController = rememberNavController()
            val systemUiController = rememberSystemUiController()

            WishBoardSnackbarMessage(snackbarChannel = viewModel.globalSnackbarChannel)

            WishboardTheme {
                CompositionLocalProvider(LocalSnackbarHostState provides wishBoardSnackbarHostState) {
                    SideEffect {
                        systemUiController.setSystemBarsColor(
                            color = Color.White,
                            darkIcons = true,
                        )
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        WishBoardNavHost(navController = navController)

                        if (BuildConfig.DEBUG) {
                            DebugFloatingButton()
                        }
                    }

                    // 서버 점검 중에는 모든 화면 위에 점검 안내 알럿을 노출한다 (링크 공유 화면은 별도 Activity에서 스낵바로 안내)
                    val maintenanceInfo by GlobalState.maintenanceInfo.collectAsStateWithLifecycle()
                    maintenanceInfo?.let { info ->
                        WishBoardMaintenanceDialog(
                            endTimeText = remember(info.endAt) { info.endAt?.toMaintenanceEndTimeText() },
                            onClickExit = ::exitApp,
                        )
                    }
                }
            }

            viewModel.checkAuthLoginState {
                navController.navigate(SignScreen.Main.route) {
                    popUpTo(navController.graph.id) {
                        inclusive = true
                    }
                }
            }
        }
    }

    /**
     * 앱을 완전히 종료한다. 액티비티만 닫으면 프로세스가 남아 최근 앱 목록에 보이고 메모리의 점검 상태도 그대로여서,
     * 점검이 끝난 뒤 다시 열어도 이전 점검 알럿이 먼저 뜰 수 있다. 그래서 태스크를 제거하고 프로세스까지 종료한다.
     */
    private fun exitApp() {
        finishAndRemoveTask()
        Process.killProcess(Process.myPid())
    }

    fun sendSnackbarVisualChannel(snackbarVisuals: WishBoardSnackbarVisuals) {
        viewModel.sendSnackbarChannel(snackbarVisuals)
    }

    companion object {
        var wishBoardSnackbarHostState: SnackbarHostState = SnackbarHostState()
    }
}
