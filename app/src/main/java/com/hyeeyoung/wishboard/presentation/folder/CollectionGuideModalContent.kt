package com.hyeeyoung.wishboard.presentation.folder

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.designsystem.component.button.WishBoardIconButton
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme

/** "컬렉션과 폴더, 어떻게 다른가요?" 안내 바텀시트의 내용 */
@Composable
fun CollectionGuideModalContent(onClickClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(WishBoardTheme.colors.white)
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
            text = stringResource(id = R.string.collection_guide_title),
            style = WishBoardTheme.typography.suitH1,
            color = WishBoardTheme.colors.black,
        )

        Spacer(modifier = Modifier.height(32.dp))

        CollectionHierarchyExample()

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            modifier = Modifier
                .fillMaxWidth()
                .background(color = WishBoardTheme.colors.gray50, shape = RoundedCornerShape(10.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            text = stringResource(id = R.string.collection_guide_description),
            style = WishBoardTheme.typography.suitD2M,
            color = WishBoardTheme.colors.gray300,
        )
    }
}

/** 컬렉션 > 폴더까지만 만들 수 있고, 폴더 안의 폴더는 만들 수 없다는 것을 예시로 보여준다. */
@Composable
private fun CollectionHierarchyExample() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = WishBoardTheme.colors.gray100, shape = RoundedCornerShape(12.dp))
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CollectionIcon(modifier = Modifier.width(20.dp))
            Text(
                text = "신발",
                style = WishBoardTheme.typography.suitH3,
                color = WishBoardTheme.colors.gray700,
            )
        }

        Column(
            modifier = Modifier.padding(start = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HierarchyFolderRow(name = "로퍼", isAvailable = true)
            HierarchyFolderRow(name = "부츠", isAvailable = true)
            HierarchyFolderRow(modifier = Modifier.padding(start = 32.dp), name = "미들 부츠", isAvailable = false)
        }
    }
}

@Composable
private fun HierarchyFolderRow(
    name: String,
    isAvailable: Boolean,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int = R.drawable.ic_folder_filled,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(22.dp),
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = if (isAvailable) WishBoardTheme.colors.gray700 else WishBoardTheme.colors.gray300,
        )
        Text(
            text = name,
            style = WishBoardTheme.typography.suitD1,
            color = if (isAvailable) WishBoardTheme.colors.gray700 else WishBoardTheme.colors.gray200,
        )
        Box(
            modifier = Modifier
                .background(
                    color = if (isAvailable) WishBoardTheme.colors.green200 else UnavailableBadgeBackground,
                    shape = RoundedCornerShape(20.dp),
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = stringResource(
                    id = if (isAvailable) {
                        R.string.collection_guide_available
                    } else {
                        R.string.collection_guide_unavailable
                    },
                ),
                style = WishBoardTheme.typography.suitB2,
                color = if (isAvailable) AvailableBadgeText else WishBoardTheme.colors.pink700,
            )
        }
    }
}

// 디자인 시안의 값. 앱 테마의 green700(#68EB72)과 달라 이 화면에서만 쓴다.
private val AvailableBadgeText = Color(0xFF16E225)
private val UnavailableBadgeBackground = Color(0xFFFFECF8)

@Preview
@Composable
private fun PreviewCollectionGuideModalContent() {
    CollectionGuideModalContent(onClickClose = {})
}
