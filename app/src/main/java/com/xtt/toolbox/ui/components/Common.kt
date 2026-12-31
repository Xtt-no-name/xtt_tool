package com.xtt.toolbox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.R
import com.xtt.toolbox.ui.theme.isModern
import com.xtt.toolbox.ui.theme.xttDesign

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
) {
    val design = MaterialTheme.xttDesign
    Surface(
        modifier = modifier,
        shape = if (design.isModern) RoundedCornerShape(4.dp) else RoundedCornerShape(50),
        color = if (design.isModern) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (design.isModern) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
        )
    }
}

@Composable
fun AppSectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val design = MaterialTheme.xttDesign
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(design.cardCornerRadius),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = design.cardElevation),
        border = BorderStroke(
            width = design.cardBorderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = design.cardBorderAlpha),
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content,
        )
    }
}

@Composable
fun InsetDivider(modifier: Modifier = Modifier) {
    val design = MaterialTheme.xttDesign
    HorizontalDivider(
        modifier = modifier.padding(start = 68.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(
            alpha = if (design.isModern) 0.45f else 0.55f,
        ),
    )
}

@Composable
fun EmptyStateCard(
    icon: @Composable () -> Unit,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    val design = MaterialTheme.xttDesign
    Card(
        modifier = modifier.fillMaxWidth(),
        // CLASSIC 沿用原有的 20.dp 圆角，MODERN 使用设计令牌。
        shape = RoundedCornerShape(if (design.isModern) design.cardCornerRadius else 20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = design.cardElevation),
        border = BorderStroke(
            width = design.cardBorderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = design.cardBorderAlpha),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer.copy(
                            alpha = if (design.isModern) 0.55f else 0.7f,
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                OutlinedButton(
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(actionLabel)
                }
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                TextButton(onClick = onSecondaryAction) {
                    Text(secondaryActionLabel)
                }
            }
        }
    }
}

@Composable
fun ScreenNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun ViewModeToggle(
    isGrid: Boolean,
    onModeChange: (Boolean) -> Unit,
) {
    val design = MaterialTheme.xttDesign
    if (design.isModern) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            ViewModeButtons(
                isGrid = isGrid,
                onModeChange = onModeChange,
                modifier = Modifier.padding(2.dp),
            )
        }
    } else {
        ViewModeButtons(isGrid = isGrid, onModeChange = onModeChange)
    }
}

@Composable
private fun ViewModeButtons(
    isGrid: Boolean,
    onModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val design = MaterialTheme.xttDesign
        val gridTint = if (design.isModern) {
            if (isGrid) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        } else {
            LocalContentColor.current
        }
        val listTint = if (design.isModern) {
            if (!isGrid) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        } else {
            LocalContentColor.current
        }
        ViewModeButton(
            selected = isGrid,
            description = stringResource(R.string.view_grid),
            onClick = { onModeChange(true) },
        ) {
            GridIcon(Modifier.size(18.dp), tint = gridTint)
        }
        ViewModeButton(
            selected = !isGrid,
            description = stringResource(R.string.view_list),
            onClick = { onModeChange(false) },
        ) {
            ListIcon(Modifier.size(18.dp), tint = listTint)
        }
    }
}

@Composable
private fun ViewModeButton(
    selected: Boolean,
    description: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val design = MaterialTheme.xttDesign
    if (design.isModern) {
        Surface(
            modifier = Modifier.size(32.dp),
            shape = RoundedCornerShape(4.dp),
            color = if (selected) {
                MaterialTheme.colorScheme.surfaceContainerHighest
            } else {
                Color.Transparent
            },
            shadowElevation = 0.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onClick)
                    .semantics {
                        contentDescription = description
                        role = Role.Button
                    },
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
        }
    } else {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        Color.Transparent
                    },
                )
                .clickable(onClick = onClick)
                .semantics {
                    contentDescription = description
                    role = Role.Button
                },
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
    }
}
