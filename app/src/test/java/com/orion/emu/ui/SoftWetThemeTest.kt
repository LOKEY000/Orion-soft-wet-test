package com.orion.emu.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoftWetThemeTest {
    @Test
    fun lookAndWallpaperKeysResolveCleanlyAndFallbackToDefaults() {
        assertEquals(OrionLook.ORION, OrionLook.fromKey("orion"))
        assertEquals(OrionLook.SOFT_AND_WET, OrionLook.fromKey("soft_wet"))
        assertEquals(OrionLook.ORION, OrionLook.fromKey("unknown"))
        assertEquals(OrionLook.ORION, OrionLook.fromKey(null))

        assertEquals(SoftWetWallpaper.OBSIDIAN, SoftWetWallpaper.fromKey("obsidian"))
        assertEquals(SoftWetWallpaper.COASTAL, SoftWetWallpaper.fromKey("coastal"))
        assertEquals(SoftWetWallpaper.OBSIDIAN, SoftWetWallpaper.fromKey("other"))
        assertEquals(SoftWetWallpaper.OBSIDIAN, SoftWetWallpaper.fromKey(null))
    }

    @Test
    fun softAndWetFloatingBubblesPopSpawnTrailAndStayBounded() {
        val state = SoftAndWetState()
        state.ensureInitialized(1080f, 2400f, screenDensity = 3f)
        assertEquals(SOFT_WET_AMBIENT_COUNT, state.bubbles.size)

        // Tapping an existing bubble pops it quietly and replaces the ambient sphere
        val bubble = state.bubbles.first()
        state.onPointerDown(bubble.x, bubble.y)
        state.onPointerUp(bubble.x, bubble.y)
        assertTrue(state.bursts.isNotEmpty())
        assertTrue(state.sparks.isNotEmpty())
        assertEquals(SOFT_WET_AMBIENT_COUNT, state.bubbles.size)

        // Tapping empty space spawns a gentle new bubble
        state.onPointerDown(1f, 1f)
        state.onPointerUp(1f, 1f)
        assertTrue(state.bubbles.size >= SOFT_WET_AMBIENT_COUNT)

        // Dragging emits trail bubbles and caps particle budgets safely
        state.onPointerDown(100f, 500f)
        for (stepIdx in 1..40) {
            state.onPointerMove(100f + stepIdx * 12f, 500f + stepIdx * 4f)
            state.advance(0.016f)
        }
        state.onPointerUp(580f, 660f)
        assertTrue(state.bubbles.size <= SOFT_WET_MAX_BUBBLES)
        assertTrue(state.bursts.size <= SOFT_WET_MAX_BURSTS)
        assertTrue(state.sparks.size <= SOFT_WET_MAX_SPARKS)

        val starPts = starPathPoints(50f, 50f, 20f, 7.4f, 0f)
        assertEquals(10, starPts.size)
    }
}
