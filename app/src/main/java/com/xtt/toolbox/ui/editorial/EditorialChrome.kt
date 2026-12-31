package com.xtt.toolbox.ui.editorial

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xtt.toolbox.R
import com.xtt.toolbox.data.profile.AvatarImageState
import com.xtt.toolbox.ui.MainTab
import com.xtt.toolbox.ui.components.BackArrowIcon
import com.xtt.toolbox.ui.components.BookIcon
import com.xtt.toolbox.ui.components.PenIcon
import com.xtt.toolbox.ui.components.PersonIcon
import com.xtt.toolbox.ui.components.ToolboxIcon

/** 瑞士刊物风主页面刊头：宽字距英文索引、大字号刊头标题、功能键与方形微框头像。 */
@Composable
fun EditorialMastheadTopBar(
    title: String,
    indexLabel: String,
    avatarState: AvatarImageState,
    onAvatarClick: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = indexLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    actions()
                    Spacer(Modifier.width(6.dp))
                    EditorialAvatarChip(
                        avatarState = avatarState,
                        onClick = onAvatarClick,
                        size = 34.dp,
                    )
                }
            }
            EditorialHairlineDivider()
        }
    }
}

/** 瑞士刊物风二级页面顶栏：返回箭头、索引副标与标题、可选右侧动作与细线。 */
@Composable
fun EditorialSubPageTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    indexLabel: String? = null,
    backContentDescription: String = stringResource(R.string.back),
    actions: @Composable RowScope.() -> Unit = {},
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.semantics {
                        contentDescription = backContentDescription
                    },
                ) {
                    BackArrowIcon(tint = MaterialTheme.colorScheme.onBackground)
                }
                Column(Modifier.weight(1f)) {
                    if (!indexLabel.isNullOrBlank()) {
                        Text(
                            text = indexLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.3.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                actions()
            }
            EditorialHairlineDivider()
        }
    }
}

/** 瑞士刊物风方形头像按钮，采用柔和细边框避免刺眼。 */
@Composable
fun EditorialAvatarChip(
    avatarState: AvatarImageState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    val description = stringResource(R.string.open_profile)
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        when (avatarState) {
            is AvatarImageState.Ready -> Image(
                bitmap = avatarState.bitmap.asImageBitmap(),
                contentDescription = "用户头像",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )

            AvatarImageState.Loading -> Unit

            AvatarImageState.None,
            AvatarImageState.Failed,
            -> PersonIcon(
                modifier = Modifier.size(size * 0.52f),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * 贴底极细索引导航栏：
 * 顶部仅 0.75dp 细线，选中项以顶部 2dp 实线指示条与粗体区分，零多余底泡。
 */
@Composable
fun EditorialBottomIndexBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            EditorialHairlineDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                MainTab.BOTTOM_BAR_TABS.forEach { tab ->
                    val isSelected = tab == selected
                    val contentColor = if (isSelected) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val fullLabel = stringResource(tab.labelRes)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable(role = Role.Tab) { onSelect(tab) }
                            .semantics {
                                this.selected = isSelected
                                role = Role.Tab
                                contentDescription = fullLabel
                            },
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth(0.52f)
                                    .height(2.dp)
                                    .background(MaterialTheme.colorScheme.onBackground),
                            )
                        }
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            when (tab) {
                                MainTab.PROFILE -> PersonIcon(
                                    modifier = Modifier.size(16.dp),
                                    tint = contentColor,
                                )
                                MainTab.READING -> BookIcon(
                                    modifier = Modifier.size(16.dp),
                                    tint = contentColor,
                                )
                                MainTab.WRITING -> PenIcon(
                                    modifier = Modifier.size(16.dp),
                                    tint = contentColor,
                                )
                                MainTab.TOOLBOX -> ToolboxIcon(
                                    modifier = Modifier.size(16.dp),
                                    tint = contentColor,
                                )
                            }
                            Text(
                                text = tab.shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = contentColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 极细铅笔分割线（0.75dp）。 */
@Composable
fun EditorialHairlineDivider(
    modifier: Modifier = Modifier,
    strong: Boolean = false,
) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = if (strong) 1.dp else 0.75.dp,
        color = if (strong) {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
    )
}

/** 瑞士索引区块头：左侧编号与标题，右侧可选动作，下方带极细分隔线。 */
@Composable
fun EditorialSectionHeader(
    index: String,
    title: String,
    modifier: Modifier = Modifier,
    countText: String? = null,
    showDivider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = index,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!countText.isNullOrBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = countText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.weight(1f))
            trailing?.invoke()
        }
        if (showDivider) {
            EditorialHairlineDivider()
        }
    }
}

/** 克制柔和的极简操作按钮：避免深色纯白刺眼，浅色深色均保持沉稳清晰。 */
@Composable
fun EditorialPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(4.dp),
        color = if (enabled) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        contentColor = if (enabled) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/** 极细直线进度条。 */
@Composable
fun EditorialProgressLine(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 2.dp,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(height)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}
