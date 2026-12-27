package com.cartman.scanner.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FrameStabilizerTest {

    @Test
    fun locksAfterThreeMatchingFramesWithinOneSecond() {
        var now = 1_000L
        val stabilizer = FrameStabilizer(nowMs = { now })

        assertNull(stabilizer.submit(4500L))
        now += 250L
        assertNull(stabilizer.submit(4500L))
        now += 250L
        assertEquals(4500L, stabilizer.submit(4500L))
    }

    @Test
    fun doesNotLockOnFlickeringReadings() {
        var now = 1_000L
        val stabilizer = FrameStabilizer(nowMs = { now })

        assertNull(stabilizer.submit(4500L))
        now += 200L
        assertNull(stabilizer.submit(4800L))
        now += 200L
        assertNull(stabilizer.submit(4500L))
        now += 200L
        assertNull(stabilizer.submit(4900L))
    }

    @Test
    fun expiresOldReadingsOutsideWindow() {
        var now = 1_000L
        val stabilizer = FrameStabilizer(nowMs = { now })

        assertNull(stabilizer.submit(4500L))
        now += 600L
        assertNull(stabilizer.submit(4500L))
        now += 600L // first reading is now 1200ms old (> 1000ms)
        assertNull(stabilizer.submit(4500L))
        now += 200L // now 3 readings exist within 1000ms
        assertEquals(4500L, stabilizer.submit(4500L))
    }

    @Test
    fun clearsStaleLockAfter1500msWithoutMatch() {
        var now = 1_000L
        val stabilizer = FrameStabilizer(nowMs = { now })

        stabilizer.submit(4500L)
        now += 200L
        stabilizer.submit(4500L)
        now += 200L
        assertEquals(4500L, stabilizer.submit(4500L))

        now += 1_000L
        assertEquals(4500L, stabilizer.submit(null)) // still within 1500ms grace

        now += 600L // 1600ms since last match
        assertNull(stabilizer.submit(null))
    }

    @Test
    fun resetClearsLockImmediately() {
        var now = 1_000L
        val stabilizer = FrameStabilizer(nowMs = { now })

        stabilizer.submit(4500L)
        now += 100L
        stabilizer.submit(4500L)
        now += 100L
        assertEquals(4500L, stabilizer.submit(4500L))

        stabilizer.reset()
        assertNull(stabilizer.submit(null))
    }
}
