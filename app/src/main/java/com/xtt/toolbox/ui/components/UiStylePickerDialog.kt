package com.xtt.toolbox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.xtt.toolbox.data.settings.UiStyle

/** 首次启动的界面风格选择弹窗：必须确认后才能进入主界面。 */
@Composable
fun UiStylePickerDialog(
    selectedStyle: UiStyle,
    onSelectStyle: (UiStyle) -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(
        onDismissRequest = onConfirm,
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(if (selectedStyle == UiStyle.MODERN) 6.dp else 24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = if (selectedStyle == UiStyle.MODERN) 0.dp else 10.dp,
            border = BorderStroke(
                if (selectedStyle == UiStyle.MODERN) 0.75.dp else 1.dp,
                if (selectedStyle == UiStyle.MODERN) {
                    MaterialTheme.colorScheme.outlineVariant
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                },
            ),
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
                Text(
                    text = "选择界面风格",
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "新增「极简黑白」全新现代界面，并完整保留经典风格。" +
                        "点击下方卡片可实时预览，之后随时可在「个人中心 → 设置」中切换。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    UiStylePreviewCard(
                        style = UiStyle.MODERN,
                        title = "极简黑白",
                        subtitle = "杂志刊物风纯黑白画布、细线架构与贴底索引栏",
                        badge = "推荐",
                        selected = selectedStyle == UiStyle.MODERN,
                        onClick = { onSelectStyle(UiStyle.MODERN) },
                        modifier = Modifier.weight(1f),
                    )
                    UiStylePreviewCard(
                        style = UiStyle.CLASSIC,
                        title = "经典风格",
                        subtitle = "保留原有暖白灰绿配色与经典布局",
                        badge = null,
                        selected = selectedStyle == UiStyle.CLASSIC,
                        onClick = { onSelectStyle(UiStyle.CLASSIC) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onConfirm,
                    shape = RoundedCornerShape(if (selectedStyle == UiStyle.MODERN) 2.dp else 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Text("确认使用")
                }
            }
        }
    }
}
