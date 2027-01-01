package com.sameerasw.island.plugins.timebattery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChargingDetailsTest {
    @Test
    fun readsMicroampsAndMilliampsWithEitherSign() {
        assertEquals(2500, CurrentScale().toMa(2_500_000))
        assertEquals(2500, CurrentScale().toMa(-2_500_000))
        assertEquals(2500, CurrentScale().toMa(2500))
        assertEquals(2500, CurrentScale().toMa(-2500))
    }

    @Test
    fun keepsReadingMicroampsForSmallValues() {
        val scale = CurrentScale()
        scale.toMa(2_500_000)
        assertEquals(6, scale.toMa(6000))
    }

    @Test
    fun readsMillivoltsAndVolts() {
        assertEquals(4321, voltageToMv(4321))
        assertEquals(4000, voltageToMv(4))
        assertNull(voltageToMv(0))
    }
}
