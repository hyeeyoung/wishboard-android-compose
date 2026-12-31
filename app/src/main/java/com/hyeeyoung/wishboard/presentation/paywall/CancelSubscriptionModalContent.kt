package com.hyeeyoung.wishboard.presentation.paywall

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.designsystem.component.button.WishBoardIconButton
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.domain.model.user.parseServerDateTime
import com.hyeeyoung.wishboard.presentation.util.annotation.DefaultPreview
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable
import java.time.format.DateTimeFormatter

/**
 * 구독 해지 버튼을 눌렀을 때, 해지하면 달라지는 점을 알리고 한 번 더 확인받는 바텀시트 내용.
 * @param lastDate 해지해도 Plus를 쓸 수 있는 마지막 날([cancelLastDateOf]). 모르면 null
 */
@Composable
fun CancelSubscriptionModalContent(
    lastDate: String?,
    onClickClose: () -> Unit,
    onClickCancel: () -> Unit,
    onClickKeep: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(WishBoardTheme.colors.white)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 34.dp),
    ) {
        WishBoardIconButton(
            modifier = Modifier.align(Alignment.End),
            size = 30.dp,
            iconRes = R.drawable.ic_close,
            contentDescription = "닫기",
            onClick = onClickClose,
        )

        Spacer(modifier = Modifier.height(13.dp))

        Text(
            text = "구독이 끝나면 Plus 혜택이 사라져요",
            style = WishBoardTheme.typography.suitH1,
            color = WishBoardTheme.colors.black,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AFTER_SUBSCRIPTION_ENDS.forEach { item ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        modifier = Modifier.width(70.dp),
                        text = item.label,
                        style = WishBoardTheme.typography.suitH5.copy(lineHeight = 20.sp),
                        color = if (item.isRestricted) {
                            WishBoardTheme.colors.pink700
                        } else {
                            WishBoardTheme.colors.green700
                        },
                    )
                    Text(
                        modifier = Modifier.weight(1f),
                        text = item.description,
                        style = WishBoardTheme.typography.suitD3.copy(lineHeight = 20.sp),
                        color = WishBoardTheme.colors.gray700,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            modifier = Modifier
                .fillMaxWidth()
                .background(color = WishBoardTheme.colors.gray50, shape = RoundedCornerShape(10.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            text = buildAnnotatedString {
                append("지금 Plus를 해지해도 ")
                if (lastDate != null) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(lastDate) }
                    append("까지")
                } else {
                    append("이용 기간이 끝날 때까지")
                }
                append(" 계속 이용하실 수 있습니다. 해당 날짜 이후로는 요금이 청구되지 않습니다.")
            },
            style = WishBoardTheme.typography.suitD3.copy(lineHeight = 20.sp),
            color = WishBoardTheme.colors.gray300,
        )

        Spacer(modifier = Modifier.height(32.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SheetButton(
                modifier = Modifier.weight(1f),
                text = "그래도 해지하기",
                isFilled = false,
                onClick = onClickCancel,
            )
            SheetButton(
                modifier = Modifier.weight(1f),
                text = "Plus 혜택 유지하기",
                isFilled = true,
                onClick = onClickKeep,
            )
        }
    }
}

@Composable
private fun SheetButton(text: String, isFilled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .then(
                if (isFilled) {
                    Modifier.background(WishBoardTheme.colors.gray700)
                } else {
                    Modifier.border(width = 1.dp, color = WishBoardTheme.colors.gray100, shape = shape)
                },
            )
            .noRippleClickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = WishBoardTheme.typography.suitB2.copy(lineHeight = 16.sp),
            color = if (isFilled) WishBoardTheme.colors.white else WishBoardTheme.colors.gray700,
        )
    }
}

/**
 * 해지해도 Plus를 쓸 수 있는 마지막 날을 "2026. 12. 30." 형식으로 만든다.
 * 만료 시각이 곧 다음 결제 시각이라, 마지막으로 쓸 수 있는 날은 그 전날이다.
 * @param expiresAt 서버가 내려준 구독 만료 시각
 */
fun cancelLastDateOf(expiresAt: String?): String? =
    parseServerDateTime(expiresAt)?.toLocalDate()?.minusDays(1)?.format(CANCEL_LAST_DATE_FORMAT)

private val CANCEL_LAST_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy. MM. dd.")

@DefaultPreview
@Composable
private fun PreviewCancelSubscriptionModalContent() {
    CancelSubscriptionModalContent(
        lastDate = "2026. 12. 30.",
        onClickClose = {},
        onClickCancel = {},
        onClickKeep = {},
    )
}
