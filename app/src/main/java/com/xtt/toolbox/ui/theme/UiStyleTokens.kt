package com.xtt.toolbox.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.data.settings.UiStyle

/** 与 UI 风格绑定的形状、边框与装饰性颜色，供组件按风格渲染。 */
@Immutable
data class XttDesignTokens(
    val style: UiStyle,
    val isDark: Boolean,
    val cardCornerRadius: Dp,
    val tileCornerRadius: Dp,
    val controlCornerRadius: Dp,
    val dialogCornerRadius: Dp,
    val cardElevation: Dp,
    val cardBorderWidth: Dp,
    val cardBorderAlpha: Float,
    val showTopBarDivider: Boolean,
    val useFloatingBottomBar: Boolean,
    val useModernCoverPlaceholder: Boolean,
    val segmentedTrackColor: Color,
    val iconChipBackground: Color,
    val subtleShadowColor: Color,
)

/** 当前是否为现代风格。 */
val XttDesignTokens.isModern: Boolean
    get() = style == UiStyle.MODERN

/** 按 UI 风格与明暗主题生成对应的设计令牌。 */
fun xttDesignTokensFor(style: UiStyle, darkTheme: Boolean): XttDesignTokens = when (style) {
    UiStyle.CLASSIC -> XttDesignTokens(
        style = style,
        isDark = darkTheme,
        cardCornerRadius = 18.dp,
        tileCornerRadius = 16.dp,
        controlCornerRadius = 10.dp,
        dialogCornerRadius = 24.dp,
        cardElevation = 0.dp,
        cardBorderWidth = 1.dp,
        cardBorderAlpha = 0.55f,
        showTopBarDivider = true,
        useFloatingBottomBar = false,
        useModernCoverPlaceholder = false,
        segmentedTrackColor = Color.Transparent,
        iconChipBackground = Color.Transparent,
        subtleShadowColor = Color.Transparent,
    )

    UiStyle.MODERN -> XttDesignTokens(
        style = style,
        isDark = darkTheme,
        cardCornerRadius = 18.dp,
        tileCornerRadius = 16.dp,
        controlCornerRadius = 12.dp,
        dialogCornerRadius = 22.dp,
        cardElevation = if (darkTheme) 0.dp else 1.5.dp,
        cardBorderWidth = if (darkTheme) 1.dp else 0.75.dp,
        cardBorderAlpha = if (darkTheme) 0.9f else 0.75f,
        showTopBarDivider = false,
        useFloatingBottomBar = true,
        useModernCoverPlaceholder = true,
        segmentedTrackColor = if (darkTheme) Color(0xFF191C24) else Color(0xFFE9ECF1),
        iconChipBackground = if (darkTheme) Color(0xFF171A22) else Color(0xFFFFFFFF),
        subtleShadowColor = if (darkTheme) {
            Color.Black.copy(alpha = 0.4f)
        } else {
            Color(0xFF101216).copy(alpha = 0.07f)
        },
    )
}

/** 当前主题下的设计令牌，由 XttToolboxTheme 注入。 */
val LocalXttDesign = staticCompositionLocalOf { xttDesignTokensFor(UiStyle.CLASSIC, false) }

/** 读取当前设计令牌。 */
val MaterialTheme.xttDesign: XttDesignTokens
    @Composable
    @ReadOnlyComposable
    get() = LocalXttDesign.current
