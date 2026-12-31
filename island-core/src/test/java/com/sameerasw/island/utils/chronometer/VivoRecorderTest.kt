package com.sameerasw.island.utils.chronometer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VivoRecorderTest {
    @Test
    fun pauseLabelTakesPriorityOverFixedPauseRecordId() {
        assertTrue(
            ChronometerRepository.isVivoRecorderPaused(
                pauseLabel = "Resume",
                actionLabels = emptyList(),
                title = null,
                previousRunning = true,
            ),
        )
        assertFalse(
            ChronometerRepository.isVivoRecorderPaused(
                pauseLabel = "Pause",
                actionLabels = emptyList(),
                title = null,
                previousRunning = false,
            ),
        )
    }

    @Test
    fun nonEnglishLabelChangeTogglesStateAndUnchangedLabelKeepsState() {
        // Recording -> Paused: label changes from 暂停 to 继续 while previousRunning is true.
        assertTrue(
            ChronometerRepository.isVivoRecorderPaused(
                pauseLabel = "继续",
                actionLabels = emptyList(),
                title = "屏幕录制",
                previousRunning = true,
                previousPauseLabel = "暂停",
            ),
        )
        // Paused -> Resumed: label changes from 继续 to 暂停 while previousRunning is false.
        assertFalse(
            ChronometerRepository.isVivoRecorderPaused(
                pauseLabel = "暂停",
                actionLabels = emptyList(),
                title = "屏幕录制",
                previousRunning = false,
                previousPauseLabel = "继续",
            ),
        )
        // Unchanged repost while paused keeps paused state.
        assertTrue(
            ChronometerRepository.isVivoRecorderPaused(
                pauseLabel = "继续",
                actionLabels = emptyList(),
                title = "屏幕录制",
                previousRunning = false,
                previousPauseLabel = "继续",
            ),
        )
        // Unchanged repost while running keeps running state.
        assertFalse(
            ChronometerRepository.isVivoRecorderPaused(
                pauseLabel = "暂停",
                actionLabels = emptyList(),
                title = "屏幕录制",
                previousRunning = true,
                previousPauseLabel = "暂停",
            ),
        )
    }

    @Test
    fun pausedRepostKeepsPreviousFrozenMillis() {
        assertEquals(
            23_000L,
            ChronometerRepository.recorderFrozenMillis(
                running = false,
                previousRunning = false,
                previousFrozenMillis = 23_000L,
                previousDisplayMillis = 23_000L,
                elapsedMillis = 45_000L,
            ),
        )
        assertEquals(
            28_000L,
            ChronometerRepository.recorderFrozenMillis(
                running = false,
                previousRunning = true,
                previousFrozenMillis = 0L,
                previousDisplayMillis = 28_000L,
                elapsedMillis = 30_000L,
            ),
        )
        assertEquals(
            0L,
            ChronometerRepository.recorderFrozenMillis(
                running = true,
                previousRunning = false,
                previousFrozenMillis = 23_000L,
                previousDisplayMillis = 23_000L,
                elapsedMillis = 23_000L,
            ),
        )
    }
}
