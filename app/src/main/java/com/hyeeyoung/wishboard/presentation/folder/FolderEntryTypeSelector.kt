package com.hyeeyoung.wishboard.presentation.folder

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyeeyoung.wishboard.R
import com.hyeeyoung.wishboard.designsystem.style.WishBoardTheme
import com.hyeeyoung.wishboard.domain.model.folder.FolderEntryType
import com.hyeeyoung.wishboard.presentation.util.extension.noRippleClickable

/**
 * 새 폴더 · 컬렉션 추가 바텀시트에서 폴더와 컬렉션 중 무엇을 만들지 고르는 영역
 *
 * @param isCollectionLocked 앱 안에서 구독으로 이어줄 수 없는 화면(링크 공유)에서, 미구독 유저에게 컬렉션이 Plus 전용임을 알린다.
 */
@Composable
fun FolderEntryTypeSelector(
    selectedType: FolderEntryType,
    onSelectType: (FolderEntryType) -> Unit,
    onClickGuide: () -> Unit,
    modifier: Modifier = Modifier,
    isCollectionLocked: Boolean = false,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.End,
    ) {
        FolderEntryTypeOption(
            icon = { tint ->
                Icon(
                    modifier = Modifier.size(21.dp),
                    painter = painterResource(id = R.drawable.ic_folder_filled),
                    contentDescription = null,
                    tint = tint,
                )
            },
            title = stringResource(id = R.string.folder),
            description = stringResource(id = R.string.folder_entry_type_folder_description),
            isSelected = selectedType == FolderEntryType.FOLDER,
            onClick = { onSelectType(FolderEntryType.FOLDER) },
        )

        FolderEntryTypeOption(
            icon = { tint -> CollectionIcon(modifier = Modifier.width(18.dp), tint = tint) },
            title = stringResource(id = R.string.collection),
            description = stringResource(
                id = if (isCollectionLocked) {
                    R.string.folder_entry_type_collection_locked_description
                } else {
                    R.string.folder_entry_type_collection_description
                },
            ),
            isSelected = selectedType == FolderEntryType.COLLECTION,
            onClick = { onSelectType(FolderEntryType.COLLECTION) },
            badge = if (isCollectionLocked) {
                { PlusOnlyBadge() }
            } else {
                null
            },
        )

        Row(
            modifier = Modifier.noRippleClickable { onClickGuide() },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(id = R.string.collection_guide_link),
                style = WishBoardTheme.typography.suitD3,
                color = WishBoardTheme.colors.gray300,
                textDecoration = TextDecoration.Underline,
            )

            Icon(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(WishBoardTheme.colors.gray300),
                painter = painterResource(id = R.drawable.ic_question_mark),
                contentDescription = null,
                tint = WishBoardTheme.colors.white,
            )
        }
    }
}

@Composable
private fun FolderEntryTypeOption(
    icon: @Composable (tint: Color) -> Unit,
    title: String,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    badge: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isSelected) WishBoardTheme.colors.gray700 else WishBoardTheme.colors.gray100,
                shape = OPTION_SHAPE,
            )
            .clip(OPTION_SHAPE)
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            }
            .noRippleClickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(color = WishBoardTheme.colors.gray50, shape = RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center,
        ) {
            icon(if (isSelected) WishBoardTheme.colors.gray700 else WishBoardTheme.colors.gray300)
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = WishBoardTheme.typography.suitH4,
                    color = WishBoardTheme.colors.gray700,
                )
                badge?.invoke()
            }
            Text(
                text = description,
                style = WishBoardTheme.typography.suitD3M,
                color = WishBoardTheme.colors.gray300,
            )
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(color = WishBoardTheme.colors.black, shape = CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    modifier = Modifier.size(15.dp),
                    painter = painterResource(id = R.drawable.ic_check_small_white),
                    contentDescription = null,
                    tint = WishBoardTheme.colors.white,
                )
            }
        }
    }
}

@Composable
private fun PlusOnlyBadge() {
    Row(
        modifier = Modifier
            .background(color = WishBoardTheme.colors.gray100, shape = RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(14.dp),
            painter = painterResource(id = R.drawable.ic_lock_filled),
            contentDescription = null,
            tint = WishBoardTheme.colors.gray200,
        )
        Text(
            text = stringResource(id = R.string.plus_only_badge),
            style = WishBoardTheme.typography.suitB5.copy(lineHeight = 14.sp),
            color = WishBoardTheme.colors.gray300,
        )
    }
}

private val OPTION_SHAPE = RoundedCornerShape(12.dp)

@Preview(showBackground = true)
@Composable
private fun PreviewLockedFolderEntryTypeSelector() {
    FolderEntryTypeSelector(
        selectedType = FolderEntryType.FOLDER,
        onSelectType = {},
        onClickGuide = {},
        isCollectionLocked = true,
    )
}

@Preview(showBackground = true)
@Composable
private fun PreviewFolderEntryTypeSelector() {
    FolderEntryTypeSelector(
        selectedType = FolderEntryType.COLLECTION,
        onSelectType = {},
        onClickGuide = {},
    )
}
