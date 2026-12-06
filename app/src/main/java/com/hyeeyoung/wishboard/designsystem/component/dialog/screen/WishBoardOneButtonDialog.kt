package com.hyeeyoung.wishboard.designsystem.component.dialog.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hyeeyoung.wishboard.designsystem.component.dialog.model.DialogData
import com.hyeeyoung.wishboard.designsystem.component.divider.WishBoardDivider
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme

@Composable
fun WishBoardOneButtonDialog(
    dialogData: DialogData?,
    dismissOnConfirm: Boolean = true,
    onClickConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    // 일부 텍스트에 스타일을 적용해야 할 때 dialogData의 descriptionRes 대신 사용한다
    description: AnnotatedString? = null,
    content: (@Composable () -> Unit)? = null,
) {
    if (dialogData == null) return
    Dialog(onDismissRequest = { onDismissRequest() }, properties = properties) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(color = WishBoardTheme.colors.white, shape = RoundedCornerShape(16.dp))
                .padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(dialogData.dialogTextRes.titleRes),
                style = WishBoardTheme.typography.suitH3,
                color = WishBoardTheme.colors.gray600,
            )
            Text(
                modifier = Modifier.padding(top = 8.dp, bottom = 0.dp, start = 16.dp, end = 16.dp),
                text = description ?: AnnotatedString(stringResource(dialogData.dialogTextRes.descriptionRes)),
                style = WishBoardTheme.typography.suitD2M,
                color = WishBoardTheme.colors.gray300,
                textAlign = TextAlign.Center,
            )

            if (content == null) {
                Spacer(modifier = Modifier.size(32.dp))
            } else {
                content()
            }

            WishBoardDivider()

            Text(
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = WishBoardTheme.colors.gray150),
                    ) {
                        onClickConfirm()
                        if (dismissOnConfirm) {
                            onDismissRequest()
                        }
                    }
                    .padding(vertical = 16.dp),
                text = stringResource(id = dialogData.dialogTextRes.confirmBtnTextRes),
                style = WishBoardTheme.typography.suitB3,
                color =
                if (dialogData.isWarningDialog) {
                    WishBoardTheme.colors.pink700
                } else {
                    WishBoardTheme.colors.green700
                },
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview
@Composable
fun PreviewWishBoardOneButtonDialog() {
    WishBoardOneButtonDialog(
        dialogData = DialogData.AppUpdate,
        onClickConfirm = {},
        onDismissRequest = {},
    )
}
