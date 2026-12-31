package com.xtt.toolbox.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.data.settings.ThemeMode
import com.xtt.toolbox.data.settings.UiStyle
import com.xtt.toolbox.domain.reading.ReaderSettings
import com.xtt.toolbox.ui.components.AppSectionCard
import com.xtt.toolbox.ui.components.ModernSegmentedControl
import com.xtt.toolbox.ui.components.SectionHeader
import com.xtt.toolbox.ui.components.UiStylePreviewCard
import com.xtt.toolbox.ui.editorial.EditorialSettingsContent
import com.xtt.toolbox.ui.theme.isModern
import com.xtt.toolbox.ui.theme.xttDesign

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    readerSettings: ReaderSettings,
    onReaderSettingsChange: (ReaderSettings) -> Unit,
    searchHistoryEnabled: Boolean,
    onSearchHistoryEnabledChange: (Boolean) -> Unit,
    showHiddenContent: Boolean = true,
    onShowHiddenContentChange: (Boolean) -> Unit = {},
    cubeNavigationEnabled: Boolean = false,
    onCubeNavigationEnabledChange: (Boolean) -> Unit = {},
    uiStyle: UiStyle = UiStyle.CLASSIC,
    onUiStyleChange: (UiStyle) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val design = MaterialTheme.xttDesign
    if (design.isModern) {
        EditorialSettingsContent(
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            readerSettings = readerSettings,
            onReaderSettingsChange = onReaderSettingsChange,
            searchHistoryEnabled = searchHistoryEnabled,
            onSearchHistoryEnabledChange = onSearchHistoryEnabledChange,
            showHiddenContent = showHiddenContent,
            onShowHiddenContentChange = onShowHiddenContentChange,
            cubeNavigationEnabled = cubeNavigationEnabled,
            onCubeNavigationEnabledChange = onCubeNavigationEnabledChange,
            uiStyle = uiStyle,
            onUiStyleChange = onUiStyleChange,
            modifier = modifier,
        )
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "界面风格")
                if (design.isModern) {
                    AppSectionCard {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            UiStylePreviewCard(
                                style = UiStyle.MODERN,
                                title = "极简黑白",
                                subtitle = "冷调黑白高对比、全新极简布局与悬浮底栏",
                                badge = "推荐",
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
                } else {
                    AppSectionCard {
                        UiStyleChoice(
                            label = "经典风格（当前老版）",
                            value = UiStyle.CLASSIC,
                            selected = uiStyle,
                            onChange = onUiStyleChange,
                        )
                        UiStyleChoice(
                            label = "极简黑白（新版）",
                            value = UiStyle.MODERN,
                            selected = uiStyle,
                            onChange = onUiStyleChange,
                        )
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "外观设置")
                if (design.isModern) {
                    AppSectionCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "深浅模式",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            ModernSegmentedControl(
                                options = listOf(
                                    ThemeMode.SYSTEM to "跟随系统",
                                    ThemeMode.LIGHT to "浅色",
                                    ThemeMode.DARK to "深色",
                                ),
                                selected = themeMode,
                                onSelect = onThemeModeChange,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else {
                    AppSectionCard {
                        ThemeChoice("跟随系统", ThemeMode.SYSTEM, themeMode, onThemeModeChange)
                        ThemeChoice("浅色模式", ThemeMode.LIGHT, themeMode, onThemeModeChange)
                        ThemeChoice("深色模式", ThemeMode.DARK, themeMode, onThemeModeChange)
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "交互导航")
                AppSectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "3D 立体切页导航",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "开启后，主界面以四面长方体 3D 旋转切换并隐藏底部导航栏；关闭时使用普通左右滑动并显示底部导航栏。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = cubeNavigationEnabled,
                            onCheckedChange = onCubeNavigationEnabledChange,
                            colors = if (design.isModern) {
                                modernSwitchColors()
                            } else {
                                SwitchDefaults.colors()
                            },
                        )
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "书架设置")
                AppSectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "显示隐藏内容",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "开启后显示被标记为隐藏的作品和分组；关闭只影响书架显示，不会删除或改变隐藏状态。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = showHiddenContent,
                            onCheckedChange = onShowHiddenContentChange,
                            colors = if (design.isModern) {
                                modernSwitchColors()
                            } else {
                                SwitchDefaults.colors()
                            },
                        )
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "阅读设置")
                AppSectionCard {
                    Text(
                        text = "与阅读器共用同一份本地设置；修改后返回阅读器生效。",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ReaderSlider(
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
                    ReaderSlider(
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
                    ReaderSlider(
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
                    ReaderSlider(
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
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "搜索设置")
                AppSectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "记录搜索历史",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "开启后保留最近的搜索记录，关闭后不记录和显示搜索历史。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = searchHistoryEnabled,
                            onCheckedChange = onSearchHistoryEnabledChange,
                            colors = if (design.isModern) {
                                modernSwitchColors()
                            } else {
                                SwitchDefaults.colors()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun modernSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
    uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
)

@Composable
private fun UiStyleChoice(
    label: String,
    value: UiStyle,
    selected: UiStyle,
    onChange: (UiStyle) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(value) }
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected == value, onClick = { onChange(value) })
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ThemeChoice(
    label: String,
    value: ThemeMode,
    selected: ThemeMode,
    onChange: (ThemeMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(value) }
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected == value, onClick = { onChange(value) })
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ReaderSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onValue: (Float) -> Unit,
) {
    val design = MaterialTheme.xttDesign
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (design.isModern) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Text(
                        text = valueText,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            } else {
                Text(
                    valueText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValue,
            valueRange = range,
        )
        Spacer(Modifier.height(2.dp))
    }
}
