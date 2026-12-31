package com.hyeeyoung.wishboard.presentation.my.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.presentation.my.WithdrawalGuardRow
import com.hyeeyoung.wishboard.presentation.my.WithdrawalGuardType
import com.hyeeyoung.wishboard.presentation.my.WithdrawalGuardUiModel
import com.hyeeyoung.wishboard.presentation.util.annotation.DefaultPreview
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable

/**
 * 구독 중인 유저가 탈퇴하기를 눌렀을 때 띄우는 안내 모달.
 * @param onClickPrimary 자동 갱신 중이면 구독 해지하러 가기, 그 밖에는 계속 이용하기
 * @param onDismiss 뒤로 가기나 배경을 눌러 닫을 때
 */
@Composable
fun WithdrawalGuardDialog(
    guard: WithdrawalGuardUiModel,
    onClickPrimary: () -> Unit,
    onClickWithdrawAnyway: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(DIM_AMOUNT) }

        // 창이 화면 너비를 다 쓰므로, 카드 바깥(좌우 여백 포함)을 누르면 닫히도록 직접 받는다.
        Box(
            modifier = Modifier.fillMaxSize().noRippleClickable { onDismiss() },
            contentAlignment = Alignment.Center,
        ) {
            WithdrawalGuardContent(
                modifier = Modifier.noRippleClickable { },
                guard = guard,
                onClickPrimary = onClickPrimary,
                onClickWithdrawAnyway = onClickWithdrawAnyway,
            )
        }
    }
}

@Composable
private fun WithdrawalGuardContent(
    guard: WithdrawalGuardUiModel,
    onClickPrimary: () -> Unit,
    onClickWithdrawAnyway: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 24.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(modifier)
            .background(WishBoardTheme.colors.white)
            .verticalScroll(rememberScrollState())
            .padding(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(color = WishBoardTheme.colors.pink700.copy(alpha = 0.1f), shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(painter = painterResource(R.drawable.ic_warning_circle), contentDescription = null)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            modifier = Modifier.fillMaxWidth(),
            text = guard.title,
            style = WishBoardTheme.typography.suitH0.copy(lineHeight = 22.sp),
            color = WishBoardTheme.colors.gray700,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            modifier = Modifier.fillMaxWidth(),
            text = guard.description,
            style = WishBoardTheme.typography.suitD1.copy(lineHeight = 22.sp),
            color = WishBoardTheme.colors.gray600,
            textAlign = TextAlign.Center,
        )

        if (guard.rows.isNotEmpty()) {
            Spacer(modifier = Modifier.height(19.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = InfoBoxColor, shape = RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                guard.rows.forEach { row -> GuardRow(row = row) }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(WishBoardTheme.colors.gray700)
                .noRippleClickable { onClickPrimary() },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = guard.primaryLabel,
                style = WishBoardTheme.typography.suitH2.copy(lineHeight = 18.sp),
                color = WishBoardTheme.colors.white,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier.fillMaxWidth().height(34.dp).noRippleClickable { onClickWithdrawAnyway() },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "그래도 탈퇴하기",
                style = WishBoardTheme.typography.suitB1.copy(lineHeight = 18.sp),
                color = WishBoardTheme.colors.gray300,
            )
        }
    }
}

@Composable
private fun GuardRow(row: WithdrawalGuardRow) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = row.label,
            style = WishBoardTheme.typography.suitD2.copy(lineHeight = 18.sp),
            color = WishBoardTheme.colors.gray300,
        )
        Text(
            text = row.value,
            style = WishBoardTheme.typography.suitB3.copy(lineHeight = 20.sp),
            color = WishBoardTheme.colors.gray700,
        )
    }
}

private const val DIM_AMOUNT = 0.4f
private val InfoBoxColor = Color(0xFFF6F6F6)

@DefaultPreview
@Composable
private fun PreviewWithdrawalGuardContent() {
    WithdrawalGuardContent(
        guard = WithdrawalGuardUiModel(
            type = WithdrawalGuardType.AUTO_RENEWING,
            title = "구독을 먼저 해지해 주세요",
            description = "탈퇴해도 Google Play 구독은 자동으로 해지되지 않아요. 해지하지 않으면 탈퇴 후에도 매월 결제가 계속돼요.",
            rows = listOf(
                WithdrawalGuardRow(label = "다음 결제일", value = "2027.01.12"),
                WithdrawalGuardRow(label = "결제 금액", value = "월 1,900원"),
            ),
            primaryLabel = "구독 해지하러 가기",
            store = "GOOGLE",
        ),
        onClickPrimary = {},
        onClickWithdrawAnyway = {},
    )
}
