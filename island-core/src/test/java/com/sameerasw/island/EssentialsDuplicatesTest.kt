package com.sameerasw.island

import com.sameerasw.island.service.EssentialsDuplicates
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EssentialsDuplicatesTest {
    private fun matches(channel: String?, app: String = "com.sameerasw.essentials", flashlight: Boolean = true, provider: Boolean = true) =
        EssentialsDuplicates.matches(app, channel, { flashlight }, { provider })

    @Test fun skipsWhatTheIslandShows() {
        listOf("live_updates", "flashlight_live_update", "caffeinate_live", "location_reached_live").forEach {
            assertTrue(it, matches(it))
            assertTrue(it, matches(it, app = "com.sameerasw.essentials.debug"))
        }
    }

    @Test fun keepsThemWhenTheCardIsOff() {
        assertFalse(matches("flashlight_live_update", flashlight = false))
        assertFalse(matches("caffeinate_live", provider = false))
        assertFalse(matches("location_reached_live", provider = false))
    }

    @Test fun keepsOtherNotifications() {
        listOf("modes", "app_updates", "automation_notifications", null).forEach { assertFalse("$it", matches(it)) }
        assertFalse(matches("live_updates", app = "com.example"))
    }
}
