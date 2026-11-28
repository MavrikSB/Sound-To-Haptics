package com.sound.to.haptics.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbientColorsTest {
    private fun rgb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    @Test
    fun gridKeepsWhereEachColourSitsInTheCover() {
        val w = 8
        val h = 8
        val pixels = IntArray(w * h) { i -> if (i % w < w / 2) rgb(220, 30, 30) else rgb(30, 40, 210) }
        val grid = AmbientColors.pickGrid(pixels, w, h)
        assertEquals(16, grid.size)
        for (row in 0 until 4) {
            assertEquals(rgb(220, 30, 30), grid[row * 4])
            assertEquals(rgb(220, 30, 30), grid[row * 4 + 1])
            assertEquals(rgb(30, 40, 210), grid[row * 4 + 2])
            assertEquals(rgb(30, 40, 210), grid[row * 4 + 3])
        }
    }

    @Test
    fun cellsAverageTheirPixels() {
        val pixels = intArrayOf(rgb(0, 0, 0), rgb(200, 100, 50), rgb(0, 0, 0), rgb(200, 100, 50))
        val grid = AmbientColors.pickGrid(pixels, 2, 2, n = 1)
        assertEquals(listOf(rgb(100, 50, 25)), grid)
    }

    @Test
    fun emptyImageGivesNothing() {
        assertTrue(AmbientColors.pickGrid(IntArray(0), 0, 0).isEmpty())
    }
}
