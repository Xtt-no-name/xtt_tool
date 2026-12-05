package com.xtt.toolbox.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * 现代风格浅色方案：冷浅灰画布、纯白卡片与碳黑主色，
 * 仅保留极低饱和的冷钢灰蓝作为微辅助色。
 */
val ModernLightColorScheme = lightColorScheme(
    primary = Color(0xFF101216),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE9ECF1),
    onPrimaryContainer = Color(0xFF101216),
    secondary = Color(0xFF4A5260),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEEF0F4),
    onSecondaryContainer = Color(0xFF1A1E26),
    tertiary = Color(0xFF4B6584),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE7EDF4),
    onTertiaryContainer = Color(0xFF1E2D3D),
    background = Color(0xFFF4F5F7),
    onBackground = Color(0xFF101216),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF101216),
    surfaceVariant = Color(0xFFECEEF2),
    onSurfaceVariant = Color(0xFF636A78),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F9FB),
    surfaceContainer = Color(0xFFF2F3F6),
    surfaceContainerHigh = Color(0xFFECEEF2),
    surfaceContainerHighest = Color(0xFFE2E5EC),
    outline = Color(0xFF8E95A3),
    outlineVariant = Color(0xFFE1E4EB),
    error = Color(0xFFC53030),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Color(0xFF742020),
    inverseSurface = Color(0xFF14171D),
    inverseOnSurface = Color(0xFFF5F7FA),
    inversePrimary = Color(0xFFCED4E0),
)

/**
 * 现代风格深色方案：纯黑画布、冷炭黑卡片与纯冷白主色，
 * 反色层级拉开对比，避免高饱和亮色块。
 */
val ModernDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF5F7FA),
    onPrimary = Color(0xFF0C0E12),
    primaryContainer = Color(0xFF222630),
    onPrimaryContainer = Color(0xFFF5F7FA),
    secondary = Color(0xFF9AA2B1),
    onSecondary = Color(0xFF101216),
    secondaryContainer = Color(0xFF1C2029),
    onSecondaryContainer = Color(0xFFE8ECF2),
    tertiary = Color(0xFF8AA4C1),
    onTertiary = Color(0xFF0F1822),
    tertiaryContainer = Color(0xFF1C2735),
    onTertiaryContainer = Color(0xFFDCE6F2),
    background = Color(0xFF090A0D),
    onBackground = Color(0xFFF5F7FA),
    surface = Color(0xFF12141A),
    onSurface = Color(0xFFF5F7FA),
    surfaceVariant = Color(0xFF1B1E26),
    onSurfaceVariant = Color(0xFF8D95A5),
    surfaceContainerLowest = Color(0xFF090A0D),
    surfaceContainerLow = Color(0xFF0F1116),
    surfaceContainer = Color(0xFF12141A),
    surfaceContainerHigh = Color(0xFF1A1D25),
    surfaceContainerHighest = Color(0xFF232732),
    outline = Color(0xFF636B7A),
    outlineVariant = Color(0xFF252A36),
    error = Color(0xFFEF5350),
    onError = Color(0xFF3A0C0C),
    errorContainer = Color(0xFF45191A),
    onErrorContainer = Color(0xFFFFD6D6),
    inverseSurface = Color(0xFFF2F4F8),
    inverseOnSurface = Color(0xFF101216),
    inversePrimary = Color(0xFF39414E),
)
