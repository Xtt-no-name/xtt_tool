package com.xtt.toolbox.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * 瑞士刊物极简黑白（浅色 · 纸面版）：
 * 温润微纸白画布与松烟墨主色，柔和低对比灰阶过渡，避免生硬死白死黑反差。
 */
val ModernLightColorScheme = lightColorScheme(
    primary = Color(0xFF1C1C1E),
    onPrimary = Color(0xFFFAF9F6),
    primaryContainer = Color(0xFFEBEBE6),
    onPrimaryContainer = Color(0xFF1C1C1E),
    secondary = Color(0xFF525256),
    onSecondary = Color(0xFFFAF9F6),
    secondaryContainer = Color(0xFFF1F1ED),
    onSecondaryContainer = Color(0xFF222225),
    tertiary = Color(0xFF3A3A3E),
    onTertiary = Color(0xFFFAF9F6),
    tertiaryContainer = Color(0xFFEAEAE5),
    onTertiaryContainer = Color(0xFF1F1F22),
    background = Color(0xFFFCFCFA),
    onBackground = Color(0xFF1A1A1C),
    surface = Color(0xFFFCFCFA),
    onSurface = Color(0xFF1A1A1C),
    surfaceVariant = Color(0xFFF1F1ED),
    onSurfaceVariant = Color(0xFF6B6B70),
    surfaceContainerLowest = Color(0xFFFCFCFA),
    surfaceContainerLow = Color(0xFFF7F7F4),
    surfaceContainer = Color(0xFFF1F1ED),
    surfaceContainerHigh = Color(0xFFE6E6E1),
    surfaceContainerHighest = Color(0xFFDCDBD5),
    outline = Color(0xFF7A7A80),
    outlineVariant = Color(0xFFE2E2DD),
    error = Color(0xFFB91C1C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCECEC),
    onErrorContainer = Color(0xFF7F1D1D),
    inverseSurface = Color(0xFF1F1F22),
    inverseOnSurface = Color(0xFFF5F5F2),
    inversePrimary = Color(0xFFC8C8C4),
)

/**
 * 瑞士刊物极简黑白（深色 · 柔墨版）：
 * 柔黑深炭画布与温润纸白文字，控制亮度对比并避免刺眼纯白高亮块。
 */
val ModernDarkColorScheme = darkColorScheme(
    primary = Color(0xFFE2E2DE),
    onPrimary = Color(0xFF121214),
    primaryContainer = Color(0xFF242429),
    onPrimaryContainer = Color(0xFFE5E5E1),
    secondary = Color(0xFF9C9CA3),
    onSecondary = Color(0xFF121214),
    secondaryContainer = Color(0xFF1B1B20),
    onSecondaryContainer = Color(0xFFDFDFDC),
    tertiary = Color(0xFFC4C4C0),
    onTertiary = Color(0xFF141417),
    tertiaryContainer = Color(0xFF222227),
    onTertiaryContainer = Color(0xFFE4E4E0),
    background = Color(0xFF0C0C0E),
    onBackground = Color(0xFFE2E2DE),
    surface = Color(0xFF121215),
    onSurface = Color(0xFFE2E2DE),
    surfaceVariant = Color(0xFF1B1B20),
    onSurfaceVariant = Color(0xFF8C8C94),
    surfaceContainerLowest = Color(0xFF0A0A0C),
    surfaceContainerLow = Color(0xFF111114),
    surfaceContainer = Color(0xFF17171B),
    surfaceContainerHigh = Color(0xFF24242A),
    surfaceContainerHighest = Color(0xFF2E2E36),
    outline = Color(0xFF6E6E76),
    outlineVariant = Color(0xFF25252B),
    error = Color(0xFFE05252),
    onError = Color(0xFF2A0A0A),
    errorContainer = Color(0xFF3A1818),
    onErrorContainer = Color(0xFFFFD6D6),
    inverseSurface = Color(0xFFE4E4E0),
    inverseOnSurface = Color(0xFF141417),
    inversePrimary = Color(0xFF424248),
)
