package com.sameerasw.island.plugins.brief

import org.junit.Assert.assertEquals
import org.junit.Test

class BriefSectionsTest {
    @Test
    fun chargingFollowsBatteryByDefault() {
        assertEquals(
            listOf(BriefSections.BATTERY, BriefSections.CHARGING, BriefSections.LIVE, BriefSections.CALENDAR),
            BriefSections.ordered(emptyList(), emptyList()),
        )
    }

    @Test
    fun chargingJoinsAnOrderSavedWithoutIt() {
        assertEquals(
            listOf(BriefSections.CALENDAR, BriefSections.BATTERY, BriefSections.CHARGING, BriefSections.LIVE),
            BriefSections.ordered(listOf(BriefSections.CALENDAR, BriefSections.BATTERY, BriefSections.LIVE), emptyList()),
        )
    }
}
