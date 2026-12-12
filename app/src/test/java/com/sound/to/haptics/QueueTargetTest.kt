package com.sound.to.haptics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QueueTargetTest {
    private val ids = listOf("a", "b", "c")

    @Test
    fun singleSongHasNoQueue() = assertNull(queueTarget(listOf("a"), "a", 1))

    @Test
    fun nextAndPreviousWrap() {
        assertEquals(1, queueTarget(ids, "a", 1))
        assertEquals(0, queueTarget(ids, "c", 1))
        assertEquals(2, queueTarget(ids, "a", -1))
    }

    @Test
    fun unknownCurrentStartsAtEdge() {
        assertEquals(0, queueTarget(ids, null, 1))
        assertEquals(2, queueTarget(ids, "x", -1))
    }
}
