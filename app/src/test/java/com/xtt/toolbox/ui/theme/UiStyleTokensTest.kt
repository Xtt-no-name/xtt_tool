package com.xtt.toolbox.ui.theme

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
        assertFalse(tokens.useFloatingBottomBar)
        assertFalse(tokens.useModernCoverPlaceholder)
    }

    @Test
    fun classicDarkTokensKeepLegacyFlags() {
        val tokens = xttDesignTokensFor(UiStyle.CLASSIC, darkTheme = true)
        assertFalse(tokens.isModern)
        assertEquals(0.dp, tokens.cardElevation)
        assertTrue(tokens.showTopBarDivider)
        assertFalse(tokens.useFloatingBottomBar)
        assertFalse(tokens.useModernCoverPlaceholder)
    }

    @Test
    fun modernLightTokensEnableModernSurface() {
        val tokens = xttDesignTokensFor(UiStyle.MODERN, darkTheme = false)
        assertTrue(tokens.isModern)
        assertFalse(tokens.showTopBarDivider)
        assertTrue(tokens.useFloatingBottomBar)
        assertTrue(tokens.useModernCoverPlaceholder)
        assertTrue(tokens.cardElevation > 0.dp)
    }

    @Test
    fun modernDarkTokensEnableModernSurfaceWithoutLightElevation() {
        val tokens = xttDesignTokensFor(UiStyle.MODERN, darkTheme = true)
        assertTrue(tokens.isModern)
        assertFalse(tokens.showTopBarDivider)
        assertTrue(tokens.useFloatingBottomBar)
        assertTrue(tokens.useModernCoverPlaceholder)
        assertEquals(0.dp, tokens.cardElevation)
    }
}
