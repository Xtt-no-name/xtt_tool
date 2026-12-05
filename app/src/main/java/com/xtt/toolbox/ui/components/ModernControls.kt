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
import androidx.compose.foundation.shape.CircleShape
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

/** 现代风格分段选择：高对比黑白反色滑块，选中项以主色实底突出。 */
@Composable
fun <T> ModernSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = MaterialTheme.xttDesign
    val trackColor = design.segmentedTrackColor
        .takeIf { it != Color.Transparent }
        ?: MaterialTheme.colorScheme.surfaceVariant
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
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
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Tab) { onSelect(value) }
                        .semantics { this.selected = isSelected },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.Transparent
                    },
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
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

/** 现代风格细进度条：圆角胶囊轨道与填充条，无动画抖动。 */
@Composable
fun ModernProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 3.dp,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .clip(CircleShape)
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
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(design.cardCornerRadius))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(design.cardCornerRadius),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.75.dp else 1.dp,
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
                        shape = RoundedCornerShape(50),
                        color = if (design.isModern) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        contentColor = if (design.isModern) {
                            MaterialTheme.colorScheme.onPrimary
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

/** 72.dp 微型界面缩略图，直观展示两种风格的画布、卡片与底栏差异。 */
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
            .height(72.dp)
            .clip(RoundedCornerShape(12.dp))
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
                        .height(30.dp)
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

@Composable
private fun ModernMiniPreview(
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val canvas = if (isDark) Color(0xFF090A0D) else Color(0xFFF4F5F7)
    val inkColor = if (isDark) Color(0xFFF5F7FA) else Color(0xFF101216)
    val cardColor = if (isDark) Color(0xFF12141A) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0xFF252A36) else Color(0xFFE1E4EB)
    val mutedColor = if (isDark) Color(0xFF3A4150) else Color(0xFFC9CED8)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(canvas),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 9.dp, end = 9.dp, top = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .width(48.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(inkColor),
            )
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(inkColor),
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(2) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(cardColor)
                        .border(0.75.dp, cardBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        Modifier
                            .width(14.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(mutedColor),
                    )
                    Box(
                        Modifier
                            .fillMaxWidth(0.8f)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(inkColor),
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
                .width(76.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(50))
                .background(cardColor)
                .border(0.75.dp, cardBorder, RoundedCornerShape(50))
                .padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .width(26.dp)
                    .fillMaxHeight()
                    .padding(vertical = 2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(inkColor),
            )
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(3.5.dp)
                    .clip(CircleShape)
                    .background(mutedColor),
            )
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier
                    .size(3.5.dp)
                    .clip(CircleShape)
                    .background(mutedColor),
            )
        }
    }
}
