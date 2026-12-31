package com.xtt.toolbox.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageCropPresetTest {
    @Test
    fun avatarPresetCentersMaxSquareInsidePortraitSource() {
        val rect = initialCropRectForPreset(
            preset = ImageCropPreset.AVATAR,
            sourceWidth = 1080,
            sourceHeight = 1920,
        )
        assertEquals(1080, rect.width)
        assertEquals(1080, rect.height)
        assertEquals(0, rect.left)
        assertEquals(420, rect.top)
    }

    @Test
    fun avatarPresetCentersMaxSquareInsideLandscapeSource() {
        val rect = initialCropRectForPreset(
            preset = ImageCropPreset.AVATAR,
            sourceWidth = 2000,
            sourceHeight = 1000,
        )
        assertEquals(1000, rect.width)
        assertEquals(1000, rect.height)
        assertEquals(500, rect.left)
        assertEquals(0, rect.top)
    }

    @Test
    fun coverPresetAppliesThreeToFourBookCoverRatioInsideSource() {
        val rect = initialCropRectForPreset(
            preset = ImageCropPreset.COVER,
            sourceWidth = 1600,
            sourceHeight = 1200,
        )
        assertEquals(900, rect.width)
        assertEquals(1200, rect.height)
        assertTrue(rect.left >= 0 && rect.right <= 1600)
        assertTrue(rect.top >= 0 && rect.bottom <= 1200)
    }

    @Test
    fun writingImagePresetStartsWithFullUncroppedSource() {
        val rect = initialCropRectForPreset(
            preset = ImageCropPreset.WRITING_IMAGE,
            sourceWidth = 1440,
            sourceHeight = 2560,
        )
        assertEquals(0, rect.left)
        assertEquals(0, rect.top)
        assertEquals(1440, rect.right)
        assertEquals(2560, rect.bottom)
    }
}
