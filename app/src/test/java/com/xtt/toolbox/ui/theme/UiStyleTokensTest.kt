package com.xtt.toolbox.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.data.settings.UiStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiStyleTokensTest {
    @Test
    fun classicLightTokensKeepLegacyFlags() {
        val tokens = xttDesignTokensFor(UiStyle.CLASSIC, darkTheme = false)
        assertFalse(tokens.isModern)
        assertEquals(0.dp, tokens.cardElevation)
        assertTrue(tokens.showTopBarDivider)
        assertFalse(tokens.useEditorialBottomBar)
        assertFalse(tokens.useModernCoverPlaceholder)
    }

    @Test
    fun classicDarkTokensKeepLegacyFlags() {
        val tokens = xttDesignTokensFor(UiStyle.CLASSIC, darkTheme = true)
        assertFalse(tokens.isModern)
        assertEquals(0.dp, tokens.cardElevation)
        assertTrue(tokens.showTopBarDivider)
        assertFalse(tokens.useEditorialBottomBar)
        assertFalse(tokens.useModernCoverPlaceholder)
    }

    @Test
    fun modernLightTokensUseEditorialFlatGeometry() {
        val tokens = xttDesignTokensFor(UiStyle.MODERN, darkTheme = false)
        assertTrue(tokens.isModern)
        assertTrue(tokens.showTopBarDivider)
        assertTrue(tokens.useEditorialBottomBar)
        assertTrue(tokens.useModernCoverPlaceholder)
        assertEquals(0.dp, tokens.cardElevation)
        assertEquals(2.dp, tokens.cardCornerRadius)
        assertEquals(Color(0xFFFCFCFA), ModernLightColorScheme.background)
        assertEquals(Color(0xFF1C1C1E), ModernLightColorScheme.primary)
    }

    @Test
    fun modernDarkTokensUsePureInkFlatGeometry() {
        val tokens = xttDesignTokensFor(UiStyle.MODERN, darkTheme = true)
        assertTrue(tokens.isModern)
        assertTrue(tokens.showTopBarDivider)
        assertTrue(tokens.useEditorialBottomBar)
        assertTrue(tokens.useModernCoverPlaceholder)
        assertEquals(0.dp, tokens.cardElevation)
        assertEquals(2.dp, tokens.cardCornerRadius)
        assertEquals(Color(0xFF0C0C0E), ModernDarkColorScheme.background)
        assertEquals(Color(0xFFE2E2DE), ModernDarkColorScheme.primary)
    }
}
