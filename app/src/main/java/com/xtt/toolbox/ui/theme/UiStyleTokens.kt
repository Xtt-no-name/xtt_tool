package com.xtt.toolbox.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.data.settings.UiStyle

/** 与 UI 风格绑定的形状、边框与展示开关，供组件按风格渲染。 */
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
    val useEditorialBottomBar: Boolean,
    val useModernCoverPlaceholder: Boolean,
)

/** 当前是否为现代（瑞士极简黑白）风格。 */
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
        useEditorialBottomBar = false,
        useModernCoverPlaceholder = false,
    )

    UiStyle.MODERN -> XttDesignTokens(
        style = style,
        isDark = darkTheme,
        cardCornerRadius = 2.dp,
        tileCornerRadius = 2.dp,
        controlCornerRadius = 4.dp,
        dialogCornerRadius = 6.dp,
        cardElevation = 0.dp,
        cardBorderWidth = 0.75.dp,
        cardBorderAlpha = 1f,
        showTopBarDivider = true,
        useEditorialBottomBar = true,
        useModernCoverPlaceholder = true,
    )
}

/** 当前主题下的设计令牌，由 XttToolboxTheme 注入。 */
val LocalXttDesign = staticCompositionLocalOf { xttDesignTokensFor(UiStyle.CLASSIC, false) }

/** 读取当前设计令牌。 */
val MaterialTheme.xttDesign: XttDesignTokens
    @Composable
    @ReadOnlyComposable
    get() = LocalXttDesign.current
