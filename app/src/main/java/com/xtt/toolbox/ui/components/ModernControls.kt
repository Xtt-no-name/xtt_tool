package com.xtt.toolbox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.data.settings.UiStyle
import com.xtt.toolbox.ui.theme.isModern
import com.xtt.toolbox.ui.theme.xttDesign

/** 极简黑白柔和分段选择：无外框灰槽 + 柔和选中滑块，深浅双模式均不刺眼。 */
@Composable
fun <T> ModernSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = MaterialTheme.xttDesign
    val containerRadius = if (design.isModern) 6.dp else 14.dp
    val itemRadius = if (design.isModern) 4.dp else 10.dp
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val selectedColor = if (design.isModern) {
        if (design.isDark) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surface
        }
    } else {
        MaterialTheme.colorScheme.primary
    }
    val selectedTextColor = if (design.isModern) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(containerRadius),
        color = trackColor,
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(itemRadius))
                        .clickable(role = Role.Tab) { onSelect(value) }
                        .semantics { this.selected = isSelected },
                    shape = RoundedCornerShape(itemRadius),
                    color = if (isSelected) selectedColor else Color.Transparent,
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) {
                            selectedTextColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** 极细直线进度条：现代风格使用锐利直线，经典风格保持圆润轨道。 */
@Composable
fun ModernProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 2.dp,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val design = MaterialTheme.xttDesign
    val shape = if (design.isModern) RoundedCornerShape(0.dp) else RoundedCornerShape(50)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(
                if (design.isModern) {
                    MaterialTheme.colorScheme.outlineVariant
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .clip(shape)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

/** 双风格预览选项卡片，可用于首次选择弹窗与设置页外观选项。 */
@Composable
fun UiStylePreviewCard(
    style: UiStyle,
    title: String,
    subtitle: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = MaterialTheme.xttDesign
    val corner = if (design.isModern) 2.dp else design.cardCornerRadius
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(corner),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.75.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            UiStyleMiniPreview(style = style, isDark = design.isDark)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = if (design.isModern) {
                            RoundedCornerShape(4.dp)
                        } else {
                            RoundedCornerShape(50)
                        },
                        color = if (design.isModern) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        contentColor = if (design.isModern) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                    ) {
                        Text(
                            text = badge,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 76.dp 微型界面缩略图，直观展示杂志刊物风极简黑白与经典风格的版式差异。 */
@Composable
fun UiStyleMiniPreview(
    style: UiStyle,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    when (style) {
        UiStyle.CLASSIC -> ClassicMiniPreview(isDark = isDark, modifier = modifier)
        UiStyle.MODERN -> ModernMiniPreview(isDark = isDark, modifier = modifier)
    }
}

@Composable
private fun ClassicMiniPreview(
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val canvas = if (isDark) Color(0xFF161D19) else Color(0xFFF5F1E8)
    val topBar = if (isDark) Color(0xFF33413A) else Color(0xFFC9D2C7)
    val cardColor = if (isDark) Color(0xFF232D27) else Color(0xFFFBF8F0)
    val cardBorder = if (isDark) Color(0xFF3C4A42) else Color(0xFFD8D3C5)
    val lineColor = if (isDark) Color(0xFF7E8F85) else Color(0xFF9AA79E)
    val bottomBar = if (isDark) Color(0xFF222B26) else Color(0xFFE8E2D4)
    val cardShape = RoundedCornerShape(5.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(canvas),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(9.dp)
                .background(topBar),
        )
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(2) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(cardShape)
                        .background(cardColor)
                        .border(1.dp, cardBorder, cardShape),
                ) {
                    Column(
                        modifier = Modifier.padding(7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(0.7f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(lineColor),
                        )
                        Box(
                            Modifier
                                .fillMaxWidth(0.45f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(lineColor.copy(alpha = 0.6f)),
                        )
                    }
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(11.dp)
                .background(bottomBar),
        )
    }
}

/** 瑞士刊物风缩略图：柔和纸面/柔墨画布、刊头细线、无框双列书封陈列与贴底极细索引栏。 */
@Composable
private fun ModernMiniPreview(
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val canvas = if (isDark) Color(0xFF0C0C0E) else Color(0xFFFCFCFA)
    val ink = if (isDark) Color(0xFFE2E2DE) else Color(0xFF1C1C1E)
    val tint = if (isDark) Color(0xFF1B1B20) else Color(0xFFF1F1ED)
    val line = if (isDark) Color(0xFF25252B) else Color(0xFFE2E2DD)
    val muted = if (isDark) Color(0xFF6A6A72) else Color(0xFFA0A0A6)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(canvas)
            .border(0.75.dp, line, RoundedCornerShape(4.dp)),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .width(34.dp)
                        .height(5.dp)
                        .background(ink),
                )
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .size(7.dp)
                        .border(0.75.dp, muted, RoundedCornerShape(1.5.dp)),
                )
            }
            Box(Modifier.fillMaxWidth().height(0.75.dp).background(line))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(2) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .background(tint)
                                .border(0.5.dp, line),
                        )
                        Box(Modifier.fillMaxWidth(0.7f).height(2.5.dp).background(ink))
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            Box(Modifier.fillMaxWidth().height(0.75.dp).background(line))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth(0.6f)
                            .height(1.5.dp)
                            .background(ink),
                    )
                    Box(
                        Modifier
                            .align(Alignment.Center)
                            .width(12.dp)
                            .height(2.dp)
                            .background(ink),
                    )
                }
                repeat(2) {
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        Box(Modifier.width(10.dp).height(2.dp).background(muted))
                    }
                }
            }
        }
    }
}
