package com.hyeeyoung.wishboard.presentation.folder

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme

/**
 * 폴더 두 장이 겹친 모양의 컬렉션 아이콘.
 * 두 폴더 사이의 틈을 배경색으로 칠하지 않고 투명하게 뚫어, 어떤 배경 위에서도 [tint] 한 가지 색으로 그릴 수 있다.
 * [outlineColor]를 주면 틈을 뚫는 대신 그 색으로 각 폴더의 안쪽 테두리를 그린다.
 * 너비를 정해주면 높이는 아이콘 비율에 맞춰진다.
 */
@Composable
fun CollectionIcon(
    modifier: Modifier = Modifier,
    tint: Color = WishBoardTheme.colors.gray700,
    outlineColor: Color? = null,
) {
    val backFolder = remember { PathParser().parsePathString(BACK_FOLDER_PATH).toPath() }
    val frontFolder = remember { PathParser().parsePathString(FRONT_FOLDER_PATH).toPath() }

    Canvas(
        modifier = modifier
            .aspectRatio(VIEWPORT_WIDTH / VIEWPORT_HEIGHT)
            // BlendMode.Clear가 아이콘 뒤의 배경까지 지우지 않도록 별도 레이어에 그린다.
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
    ) {
        scale(scale = size.width / VIEWPORT_WIDTH, pivot = Offset.Zero) {
            val outline = Stroke(width = OUTLINE_WIDTH)

            if (outlineColor != null) {
                // 테두리는 폴더 안쪽으로만 보이게, 폴더 모양으로 잘라서 그린다.
                listOf(backFolder, frontFolder).forEach { folder ->
                    drawPath(path = folder, color = tint)
                    clipPath(path = folder) {
                        drawPath(path = folder, color = outlineColor, style = outline)
                    }
                }
                return@scale
            }

            drawPath(path = backFolder, color = tint)
            drawPath(path = backFolder, color = Color.Black, style = outline, blendMode = BlendMode.Clear)

            // 앞 폴더가 놓일 자리를 먼저 비워, 뒤 폴더와 겹치는 부분에 틈이 생기게 한다.
            drawPath(path = frontFolder, color = Color.Black, blendMode = BlendMode.Clear)
            drawPath(path = frontFolder, color = tint)
            drawPath(path = frontFolder, color = Color.Black, style = outline, blendMode = BlendMode.Clear)
        }
    }
}

private const val VIEWPORT_WIDTH = 18f
private const val VIEWPORT_HEIGHT = 17.0617f
private const val OUTLINE_WIDTH = 1.37971f

private const val BACK_FOLDER_PATH =
    "M15.9529 13.7537H4.80133C4.25928 13.7529 3.73967 13.5344 3.35653 13.1463C2.97338 12.7582 2.75797 " +
        "12.2321 2.75757 11.6834V2.06878C2.75837 1.52036 2.97396 0.994629 3.35706 0.606834C3.74017 " +
        "0.219039 4.25954 0.000816253 4.80133 1.43571e-07H8.28609C8.39324 -7.15828e-05 8.49874 0.026733 " +
        "8.59315 0.0780177C8.68757 0.129302 8.76795 0.203469 8.82713 0.293888L10.0289 " +
        "2.11661H15.9529C16.4949 2.11701 17.0147 2.33506 17.3981 2.7229C17.7816 3.11074 17.9973 3.6367 " +
        "17.9982 4.18539V11.6834C17.9976 12.2323 17.7819 12.7585 17.3984 13.1466C17.015 13.5348 16.4951 " +
        "13.7531 15.9529 13.7537Z"

private const val FRONT_FOLDER_PATH =
    "M13.1953 17.0617H2.04376C1.50171 17.0609 0.982106 16.8424 0.598957 16.4543C0.215808 16.0662 " +
        "0.000403015 15.54 0 14.9914V5.37677C0.000806239 4.82834 0.216389 4.30261 0.599495 3.91482C0.9826 " +
        "3.52702 1.50197 3.3088 2.04376 3.30798H5.52852C5.63567 3.30791 5.74117 3.33472 5.83558 " +
        "3.386C5.93 3.43729 6.01039 3.51145 6.06956 3.60187L7.27128 5.42459H13.1953C13.7374 5.425 14.2571 " +
        "5.64304 14.6406 6.03088C15.024 6.41872 15.2398 6.94468 15.2406 7.49337V14.9914C15.24 15.5403 " +
        "15.0243 16.0665 14.6409 16.4546C14.2574 16.8427 13.7376 17.0611 13.1953 17.0617Z"

@Preview(showBackground = true, backgroundColor = 0xFF474747)
@Composable
private fun PreviewOutlinedCollectionIcon() {
    CollectionIcon(
        modifier = Modifier.size(width = 72.dp, height = 72.dp),
        tint = WishBoardTheme.colors.gray300,
        outlineColor = WishBoardTheme.colors.gray50,
    )
}

@Preview(showBackground = true)
@Composable
private fun PreviewCollectionIcon() {
    CollectionIcon(modifier = Modifier.size(width = 72.dp, height = 72.dp))
}
