package com.xtt.toolbox.ui.components

import com.xtt.toolbox.ui.MainTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeCubeGeometryTest {
    @Test
    fun loopIndexMapsPositiveZeroAndNegativeIndicesToFourFaces() {
        assertEquals(MainTab.PROFILE, HomeCubeGeometry.loopIndexToTab(0))
        assertEquals(MainTab.READING, HomeCubeGeometry.loopIndexToTab(1))
        assertEquals(MainTab.WRITING, HomeCubeGeometry.loopIndexToTab(2))
        assertEquals(MainTab.TOOLBOX, HomeCubeGeometry.loopIndexToTab(3))
        assertEquals(MainTab.PROFILE, HomeCubeGeometry.loopIndexToTab(4))
        assertEquals(MainTab.TOOLBOX, HomeCubeGeometry.loopIndexToTab(-1))
        assertEquals(
            MainTab.READING,
            HomeCubeGeometry.loopIndexToTab(HomeCubeGeometry.initialLoopIndex(MainTab.READING)),
        )
    }

    @Test
    fun shortestLoopTargetWrapsAcrossToolboxAndProfileInOneStep() {
        val toolboxPage = HomeCubeGeometry.initialLoopIndex(MainTab.TOOLBOX)
        assertEquals(
            toolboxPage + 1,
            HomeCubeGeometry.shortestLoopTarget(toolboxPage, MainTab.PROFILE),
        )
        val profilePage = HomeCubeGeometry.initialLoopIndex(MainTab.PROFILE)
        assertEquals(
            profilePage - 1,
            HomeCubeGeometry.shortestLoopTarget(profilePage, MainTab.TOOLBOX),
        )
        assertEquals(
            profilePage,
            HomeCubeGeometry.shortestLoopTarget(profilePage, MainTab.PROFILE),
        )
        val readingPage = HomeCubeGeometry.initialLoopIndex(MainTab.READING)
        assertEquals(
            readingPage - 1,
            HomeCubeGeometry.shortestLoopTarget(readingPage, MainTab.PROFILE),
        )
        assertEquals(
            readingPage + 1,
            HomeCubeGeometry.shortestLoopTarget(readingPage, MainTab.WRITING),
        )
    }

    @Test
    fun cubeTransformMatchesConvexCuboidSeamAndVisibilityBounds() {
        val center = HomeCubeGeometry.computeCubeTransform(0f)
        assertTrue(center.visible)
        assertEquals(0f, center.rotationY, 0.0001f)
        assertEquals(1f, center.scale, 0.0001f)
        assertEquals(0f, center.scrimAlpha, 0.0001f)

        val leavingHalf = HomeCubeGeometry.computeCubeTransform(-0.5f)
        assertTrue(leavingHalf.visible)
        assertEquals(-45f, leavingHalf.rotationY, 0.0001f)
        assertEquals(1f, leavingHalf.pivotX, 0.0001f)
        assertTrue(leavingHalf.seamOnRight)
        assertTrue(leavingHalf.scale < 1f && leavingHalf.scale > 0.94f)
        assertTrue(leavingHalf.scrimAlpha > 0f && leavingHalf.scrimAlpha < 0.28f)

        val enteringHalf = HomeCubeGeometry.computeCubeTransform(0.5f)
        assertTrue(enteringHalf.visible)
        assertEquals(45f, enteringHalf.rotationY, 0.0001f)
        assertEquals(0f, enteringHalf.pivotX, 0.0001f)
        assertFalse(enteringHalf.seamOnRight)

        val offscreen = HomeCubeGeometry.computeCubeTransform(1f)
        assertFalse(offscreen.visible)
        assertFalse(HomeCubeGeometry.computeCubeTransform(-1.2f).visible)
    }

    @Test
    fun profileRevealFractionTransitionsSmoothlyOnlyBetweenProfileAndReading() {
        assertEquals(1f, HomeCubeGeometry.profileRevealFraction(0, 0f), 0.0001f)
        assertEquals(0.5f, HomeCubeGeometry.profileRevealFraction(0, 0.5f), 0.0001f)
        assertEquals(0.25f, HomeCubeGeometry.profileRevealFraction(1, -0.25f), 0.0001f)
        assertEquals(0f, HomeCubeGeometry.profileRevealFraction(1, 0f), 0.0001f)
        assertEquals(0f, HomeCubeGeometry.profileRevealFraction(2, 0.3f), 0.0001f)
        assertEquals(0f, HomeCubeGeometry.profileRevealFraction(3, 0f), 0.0001f)
    }
}
