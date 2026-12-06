package com.hyeeyoung.wishboard.designsystem.component.dialog.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.DialogProperties
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.designsystem.component.dialog.model.DialogData
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardString
import com.hyeeyoung.wishboard.presentation.util.buildStringWithSpans

/**
 * 서비스 점검 안내 알럿. 점검 중에는 앱을 사용할 수 없으므로 닫을 수 없고, "앱 종료"만 선택할 수 있다.
 * @param endTimeText 점검 종료 시간 문구(예: `12월 7일 오전 6시`). null이면 종료 시간 문구를 노출하지 않는다.
 */
@Composable
fun WishBoardMaintenanceDialog(endTimeText: String?, onClickExit: () -> Unit) {
    val descriptionText = stringResource(id = R.string.dialog_maintenance_description)
    val endTimePrefix = stringResource(id = R.string.dialog_maintenance_end_time_prefix)
    val description = remember(descriptionText, endTimePrefix, endTimeText) {
        buildStringWithSpans(
            spanStrings = buildList {
                add(WishBoardString.NormalString(descriptionText))
                if (endTimeText != null) {
                    add(WishBoardString.NormalString("\n\n$endTimePrefix"))
                    add(WishBoardString.SpanString(endTimeText))
                }
            },
            spanStyle = SpanStyle(fontWeight = FontWeight.Bold),
        )
    }

    WishBoardOneButtonDialog(
        dialogData = DialogData.Maintenance,
        dismissOnConfirm = false,
        onClickConfirm = onClickExit,
        onDismissRequest = {},
        // 딤 영역 터치, 백버튼 모두 알럿을 닫지 않는다. "앱 종료"로만 벗어날 수 있다.
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        description = description,
    )
}

@Preview(showBackground = true, name = "점검 알럿 - 정각")
@Composable
fun PreviewWishBoardMaintenanceDialog() {
    WishBoardMaintenanceDialog(endTimeText = "12월 7일 오전 6시", onClickExit = {})
}

@Preview(showBackground = true, name = "점검 알럿 - 분 노출")
@Composable
fun PreviewWishBoardMaintenanceDialogWithMinute() {
    WishBoardMaintenanceDialog(endTimeText = "12월 7일 오전 6시 30분", onClickExit = {})
}

@Preview(showBackground = true, name = "점검 알럿 - 종료 시간 없음")
@Composable
fun PreviewWishBoardMaintenanceDialogWithoutEndTime() {
    WishBoardMaintenanceDialog(endTimeText = null, onClickExit = {})
}
