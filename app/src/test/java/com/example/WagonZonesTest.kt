package com.example

import com.example.ui.components.WagonZones
import org.junit.Assert.assertEquals
import org.junit.Test

class WagonZonesTest {
    @Test
    fun tapsMapClockwiseFromStraight() {
        assertEquals(0, WagonZones.zoneAt(0f, -10f))   // straight up
        assertEquals(1, WagonZones.zoneAt(10f, -10f))  // up-right
        assertEquals(2, WagonZones.zoneAt(10f, 0f))    // right
        assertEquals(4, WagonZones.zoneAt(0f, 10f))    // behind
        assertEquals(6, WagonZones.zoneAt(-10f, 0f))   // left
        assertEquals(7, WagonZones.zoneAt(-10f, -10f)) // up-left
        assertEquals(0, WagonZones.zoneAt(-1f, -10f))  // just left of straight still straight
    }
}
