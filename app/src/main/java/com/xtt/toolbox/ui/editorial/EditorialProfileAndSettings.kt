package com.xtt.toolbox.ui.editorial

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.data.profile.AvatarImageState
import com.xtt.toolbox.data.settings.ThemeMode
import com.xtt.toolbox.data.settings.UiStyle
import com.xtt.toolbox.domain.reading.ReaderSettings
import com.xtt.toolbox.domain.writing.WritingDailyStat
import com.xtt.toolbox.ui.components.ChevronRightIcon
import com.xtt.toolbox.ui.components.ModernSegmentedControl
import com.xtt.toolbox.ui.components.PenIcon
import com.xtt.toolbox.ui.components.PersonIcon
import com.xtt.toolbox.ui.components.UiStylePreviewCard
import com.xtt.toolbox.ui.profile.ProfileUiState
import com.xtt.toolbox.ui.profile.WritingHeatmap

/** 瑞士刊物风个人中心：出版人名片 + 单色写作热力图 + 索引式通栏功能清单。 */
@Composable
internal fun EditorialProfileContent(
    versionName: String,
    writingHistory: List<WritingDailyStat>,
    profileState: ProfileUiState,
    avatarState: AvatarImageState,
    selectedHeatmapDate: String?,
    onSelectedHeatmapDateChange: (String?) -> Unit,
    onPickAvatar: () -> Unit,
    onClearAvatar: () -> Unit,
    onEditNickname: () -> Unit,
    onOpenSettings: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenUpdateCheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val blankInteraction = remember { MutableInteractionSource() }
    val activeDays = remember(writingHistory) { writingHistory.count { it.netWords > 0 } }
    val totalNetWords = remember(writingHistory) {
        writingHistory.sumOf { it.netWords.coerceAtLeast(0) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = blankInteraction,
                indication = null,
            ) {
                onSelectedHeatmapDateChange(null)
            },
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        item(key = "editorial_profile_masthead") {
            EditorialProfileMastheadCard(
                nickname = profileState.nickname,
                avatarState = avatarState,
                showClearAvatar = profileState.avatarPath != null,
                onPickAvatar = onPickAvatar,
                onEditNickname = onEditNickname,
                onClearAvatar = onClearAvatar,
            )
        }

        item(key = "editorial_profile_heatmap") {
            Column(Modifier.fillMaxWidth()) {
                EditorialSectionHeader(
                    index = "01",
                    title = "写作活跃度",
                    countText = "$activeDays 天 · ${totalNetWords}字",
                )
                Spacer(Modifier.height(12.dp))
                WritingHeatmap(
                    stats = writingHistory,
                    selectedDate = selectedHeatmapDate,
                    onSelectedDateChange = onSelectedHeatmapDateChange,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item(key = "editorial_profile_preferences") {
            Column(Modifier.fillMaxWidth()) {
                EditorialSectionHeader(
                    index = "02",
                    title = "偏好设置",
                    countText = "PREFERENCES",
                )
                EditorialProfileRow(
                    title = "外观与阅读设置",
                    description = "切换界面风格、深浅模式、书架显示与阅读排版",
                    onClick = onOpenSettings,
                )
                EditorialHairlineDivider()
            }
        }

        item(key = "editorial_profile_data") {
            Column(Modifier.fillMaxWidth()) {
                EditorialSectionHeader(
                    index = "03",
                    title = "数据档案",
                    countText = "LOCAL BACKUP",
                )
                EditorialProfileRow(
                    title = "创建本地备份",
                    description = "导出作品、正文、图片、统计和个人资料",
                    onClick = onBackup,
                )
                EditorialHairlineDivider()
                EditorialProfileRow(
                    title = "恢复本地备份",
                    description = "校验后恢复，恢复前会保护现有数据",
                    onClick = onRestore,
                )
                EditorialHairlineDivider()
            }
        }

        item(key = "editorial_profile_about") {
            Column(Modifier.fillMaxWidth()) {
                EditorialSectionHeader(
                    index = "04",
                    title = "关于与版本",
                    countText = "ARCHIVE",
                )
                EditorialProfileRow(
                    title = "关于应用",
                    description = "版本、本地存储与隐私说明",
                    onClick = onOpenAbout,
                )
                EditorialHairlineDivider()
                EditorialProfileRow(
                    title = "应用版本",
                    description = "",
                    trailingValue = versionName,
                    showChevron = false,
                    onClick = {},
                )
                EditorialHairlineDivider()
                EditorialProfileRow(
                    title = "检查更新",
                    description = "查询最新稳定版本（支持国内加速）",
                    onClick = onOpenUpdateCheck,
                )
                EditorialHairlineDivider()
                EditorialProfileRow(
                    title = "应用内显示名称",
                    description = "",
                    trailingValue = profileState.nickname,
                    onClick = onEditNickname,
                )
                EditorialHairlineDivider()
            }
        }
    }
}

@Composable
private fun EditorialProfileMastheadCard(
    nickname: String,
    avatarState: AvatarImageState,
    showClearAvatar: Boolean,
    onPickAvatar: () -> Unit,
    onEditNickname: () -> Unit,
    onClearAvatar: () -> Unit,
) {
    val avatarShape = RoundedCornerShape(4.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(avatarShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, avatarShape)
                .clickable(onClick = onPickAvatar)
                .semantics { contentDescription = "选择头像" },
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
                    modifier = Modifier.size(30.dp),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = nickname,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable(onClick = onEditNickname),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
                PenIcon(
                    modifier = Modifier
                        .size(15.dp)
                        .clickable(onClick = onEditNickname),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "本地离线 · 点击头像更换",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showClearAvatar) {
                TextButton(
                    onClick = onClearAvatar,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Text(
                        text = "恢复默认头像",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialProfileRow(
    title: String,
    description: String,
    onClick: () -> Unit,
    trailingValue: String? = null,
    showChevron: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = showChevron, onClick = onClick)
            .padding(vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (description.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!trailingValue.isNullOrBlank()) {
            Spacer(Modifier.width(12.dp))
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.Monospace,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showChevron) {
            Spacer(Modifier.width(8.dp))
            ChevronRightIcon(
                modifier = Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 瑞士刊物风设置页：无嵌套圆角白卡，全部按编号索引通栏排布。 */
@Composable
internal fun EditorialSettingsContent(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    readerSettings: ReaderSettings,
    onReaderSettingsChange: (ReaderSettings) -> Unit,
    searchHistoryEnabled: Boolean,
    onSearchHistoryEnabledChange: (Boolean) -> Unit,
    showHiddenContent: Boolean,
    onShowHiddenContentChange: (Boolean) -> Unit,
    cubeNavigationEnabled: Boolean,
    onCubeNavigationEnabledChange: (Boolean) -> Unit,
    uiStyle: UiStyle,
    onUiStyleChange: (UiStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        item(key = "editorial_settings_style") {
            Column(Modifier.fillMaxWidth()) {
                EditorialSectionHeader(
                    index = "01",
                    title = "界面风格",
                    countText = "INTERFACE",
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    UiStylePreviewCard(
                        style = UiStyle.MODERN,
                        title = "极简黑白",
                        subtitle = "杂志刊物风纯黑白画布、细线架构与贴底索引栏",
                        badge = "当前",
                        selected = uiStyle == UiStyle.MODERN,
                        onClick = { onUiStyleChange(UiStyle.MODERN) },
                        modifier = Modifier.weight(1f),
                    )
                    UiStylePreviewCard(
                        style = UiStyle.CLASSIC,
                        title = "经典风格",
                        subtitle = "保留原有暖白灰绿配色与经典布局",
                        badge = null,
                        selected = uiStyle == UiStyle.CLASSIC,
                        onClick = { onUiStyleChange(UiStyle.CLASSIC) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item(key = "editorial_settings_appearance") {
            Column(Modifier.fillMaxWidth()) {
                EditorialSectionHeader(
                    index = "02",
                    title = "深浅模式",
                    countText = "APPEARANCE",
                )
                Spacer(Modifier.height(14.dp))
                ModernSegmentedControl(
                    options = listOf(
                        ThemeMode.SYSTEM to "跟随系统",
                        ThemeMode.LIGHT to "浅色纸面",
                        ThemeMode.DARK to "深色纯墨",
                    ),
                    selected = themeMode,
                    onSelect = onThemeModeChange,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item(key = "editorial_settings_navigation") {
            Column(Modifier.fillMaxWidth()) {
                EditorialSectionHeader(
                    index = "03",
                    title = "交互导航",
                    countText = "NAVIGATION",
                )
                EditorialSettingToggleRow(
                    title = "3D 立体切页导航",
                    description = "开启后，主界面以四面长方体 3D 旋转切换并隐藏底部导航栏；关闭时使用普通左右滑动并显示底部导航栏。",
                    checked = cubeNavigationEnabled,
                    onCheckedChange = onCubeNavigationEnabledChange,
                )
                EditorialHairlineDivider()
            }
        }

        item(key = "editorial_settings_shelf") {
            Column(Modifier.fillMaxWidth()) {
                EditorialSectionHeader(
                    index = "04",
                    title = "书架显示",
                    countText = "SHELF",
                )
                EditorialSettingToggleRow(
                    title = "显示隐藏内容",
                    description = "开启后显示被标记为隐藏的作品和分组；关闭只影响书架显示，不会删除或改变隐藏状态。",
                    checked = showHiddenContent,
                    onCheckedChange = onShowHiddenContentChange,
                )
                EditorialHairlineDivider()
            }
        }

        item(key = "editorial_settings_reader") {
            Column(Modifier.fillMaxWidth()) {
                EditorialSectionHeader(
                    index = "05",
                    title = "阅读排版",
                    countText = "TYPOGRAPHY",
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "与阅读器共用同一份本地设置；修改后返回阅读器生效。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                EditorialReaderSlider(
                    title = "字号",
                    value = readerSettings.fontSizeSp,
                    range = ReaderSettings.MIN_FONT_SIZE_SP..ReaderSettings.MAX_FONT_SIZE_SP,
                    valueText = "${readerSettings.fontSizeSp.toInt()} sp",
                    onValue = {
                        onReaderSettingsChange(
                            readerSettings.copy(fontSizeSp = it).normalized(),
                        )
                    },
                )
                EditorialHairlineDivider()
                EditorialReaderSlider(
                    title = "行距",
                    value = readerSettings.lineHeightSp,
                    range = ReaderSettings.MIN_LINE_HEIGHT_SP..ReaderSettings.MAX_LINE_HEIGHT_SP,
                    valueText = "${readerSettings.lineHeightSp.toInt()} sp",
                    onValue = {
                        onReaderSettingsChange(
                            readerSettings.copy(lineHeightSp = it).normalized(),
                        )
                    },
                )
                EditorialHairlineDivider()
                EditorialReaderSlider(
                    title = "段间距",
                    value = readerSettings.paragraphSpacingDp,
                    range = ReaderSettings.MIN_PARAGRAPH_SPACING_DP..
                        ReaderSettings.MAX_PARAGRAPH_SPACING_DP,
                    valueText = "${readerSettings.paragraphSpacingDp.toInt()} dp",
                    onValue = {
                        onReaderSettingsChange(
                            readerSettings.copy(paragraphSpacingDp = it).normalized(),
                        )
                    },
                )
                EditorialHairlineDivider()
                EditorialReaderSlider(
                    title = "左右边距",
                    value = readerSettings.horizontalPaddingDp,
                    range = ReaderSettings.MIN_HORIZONTAL_PADDING_DP..
                        ReaderSettings.MAX_HORIZONTAL_PADDING_DP,
                    valueText = "${readerSettings.horizontalPaddingDp.toInt()} dp",
                    onValue = {
                        onReaderSettingsChange(
                            readerSettings.copy(horizontalPaddingDp = it).normalized(),
                        )
                    },
                )
                EditorialHairlineDivider()
            }
        }

        item(key = "editorial_settings_search") {
            Column(Modifier.fillMaxWidth()) {
                EditorialSectionHeader(
                    index = "06",
                    title = "搜索记录",
                    countText = "SEARCH",
                )
                EditorialSettingToggleRow(
                    title = "记录搜索历史",
                    description = "开启后保留最近的搜索记录，关闭后不记录和显示搜索历史。",
                    checked = searchHistoryEnabled,
                    onCheckedChange = onSearchHistoryEnabledChange,
                )
                EditorialHairlineDivider()
            }
        }
    }
}

@Composable
private fun EditorialSettingToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )
    }
}

@Composable
private fun EditorialReaderSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onValue: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value,
            onValueChange = onValue,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )
    }
}
