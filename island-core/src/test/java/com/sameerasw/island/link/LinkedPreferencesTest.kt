package com.sameerasw.island.link

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkedPreferencesTest {
    private val stored = mutableListOf<PreferenceChange>()
    private val prefs = LinkedPreferences(store = { stored += it }, awaitStored = { true }, notifyOnMain = { it() })

    @Test
    fun editShowsBeforeItIsStored() {
        prefs.edit().putInt("size", 3).putString("name", "pill").apply()

        assertEquals(3, prefs.getInt("size", 0))
        assertEquals("pill", prefs.getString("name", null))
        assertEquals(mapOf("size" to 3, "name" to "pill"), stored.single().values)
    }

    @Test
    fun oldValuesDoNotUndoAnUnstoredEdit() {
        prefs.replace(mapOf("size" to 1))
        prefs.edit().putInt("size", 2).apply()

        assertFalse(prefs.replace(mapOf("size" to 1)))
        assertEquals(2, prefs.getInt("size", 0))

        prefs.onStored()
        assertTrue(prefs.replace(mapOf("size" to 5)))
        assertEquals(5, prefs.getInt("size", 0))
    }

    @Test
    fun clearDropsEverythingButTheNewValues() {
        prefs.replace(mapOf("old" to true, "kept" to 1L))
        prefs.edit().putLong("kept", 2L).clear().apply()

        assertEquals(mapOf("kept" to 2L), prefs.all)
        assertTrue(stored.single().clear)
    }

    @Test
    fun removedAndNullValuesFallBackToTheDefault() {
        prefs.replace(mapOf("a" to "x", "b" to "y"))
        prefs.edit().remove("a").putString("b", null).apply()

        assertNull(prefs.getString("a", null))
        assertEquals("default", prefs.getString("b", "default"))
        assertEquals(setOf("a", "b"), stored.single().removed)
    }

    @Test
    fun listenersHearOnlyAboutChangedKeys() {
        val heard = mutableListOf<String?>()
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> heard += key }
        prefs.replace(mapOf("a" to 1, "b" to 2))
        prefs.registerOnSharedPreferenceChangeListener(listener)

        prefs.replace(mapOf("a" to 1, "b" to 3))
        prefs.edit().putInt("a", 1).apply()

        assertEquals(listOf("b"), heard)
    }
}
