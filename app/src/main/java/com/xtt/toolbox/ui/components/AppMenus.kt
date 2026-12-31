package com.xtt.toolbox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.R
import com.xtt.toolbox.ui.theme.isModern
import com.xtt.toolbox.ui.theme.xttDesign

/**
 * 全应用统一的操作菜单外观。功能、选项和触发方式仍由调用方决定。
 * 背景/圆角/描边/阴影使用当前 Material 3 主题，危险项单独使用 error 色。
 */
@Composable
fun AppActionMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val design = MaterialTheme.xttDesign
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = RoundedCornerShape(if (design.isModern) 4.dp else 14.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = if (design.isModern) 0.dp else 2.dp,
        shadowElevation = if (design.isModern) 0.dp else 8.dp,
        border = BorderStroke(
            if (design.isModern) 0.75.dp else 1.dp,
            if (design.isModern) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            },
        ),
        content = content,
    )
}

@Composable
fun AppActionMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    danger: Boolean = false,
) {
    val contentColor = if (danger) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    DropdownMenuItem(
        text = {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor,
            )
        },
        onClick = onClick,
        modifier = modifier,
        leadingIcon = icon?.let {
            {
                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                        it()
                    }
                }
            }
        },
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
    )
}

/** 统一确认框；删除等危险操作保留 error 色，取消永远在次要按钮。 */
@Composable
fun AppConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String,
    destructive: Boolean = false,
) {
    val design = MaterialTheme.xttDesign
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    color = if (destructive) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel)
            }
        },
        shape = RoundedCornerShape(if (design.isModern) 6.dp else 20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    )
}

@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val design = MaterialTheme.xttDesign
    val shape = RoundedCornerShape(if (design.isModern) 6.dp else 12.dp)
    val containerColor = if (design.isModern) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = MaterialTheme.colorScheme.onSurface
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        val interactionSource = remember { MutableInteractionSource() }
        val dismissLabel = stringResource(R.string.snackbar_dismiss)
        Snackbar(
            snackbarData = data,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClickLabel = dismissLabel,
                ) {
                    if (hostState.currentSnackbarData === data) {
                        data.dismiss()
                    }
                },
            shape = shape,
            containerColor = containerColor,
            contentColor = contentColor,
            actionContentColor = MaterialTheme.colorScheme.primary,
            dismissActionContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
