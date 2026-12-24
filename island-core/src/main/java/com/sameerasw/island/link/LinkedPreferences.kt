package com.sameerasw.island.link

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import java.util.WeakHashMap

internal class PreferenceChange(val clear: Boolean, val removed: Set<String>, val values: Map<String, Any>)

// Works like the platform one: reads come from memory, and an edit shows at once while it is stored in the background
internal class LinkedPreferences(
    private val store: (PreferenceChange) -> Unit,
    private val awaitStored: () -> Boolean,
    private val notifyOnMain: (() -> Unit) -> Unit = ::postToMain,
) : SharedPreferences {
    private val lock = Any()
    private var values: Map<String, Any> = emptyMap()
    private var unstored = 0
    private val listeners = WeakHashMap<SharedPreferences.OnSharedPreferenceChangeListener, Unit>()

    fun onStored() {
        synchronized(lock) { unstored-- }
    }

    // False means an edit isn't stored yet, so the values that were read may be missing it
    fun replace(next: Map<String, Any>): Boolean {
        val changed = synchronized(lock) {
            if (unstored > 0) return false
            val before = values
            values = next
            (before.keys + next.keys).filter { before[it] != next[it] }
        }
        announce(changed)
        return true
    }

    private fun change(change: PreferenceChange) {
        val changed = synchronized(lock) {
            val before = values
            val next = if (change.clear) HashMap() else HashMap(before)
            next.keys.removeAll(change.removed)
            next.putAll(change.values)
            values = next
            unstored++
            store(change)
            (before.keys + next.keys).filter { before[it] != next[it] }
        }
        announce(changed)
    }

    private fun announce(keys: List<String>) {
        if (keys.isEmpty()) return
        val targets = synchronized(lock) { listeners.keys.toList() }
        if (targets.isEmpty()) return
        notifyOnMain { keys.forEach { key -> targets.forEach { it.onSharedPreferenceChanged(this, key) } } }
    }

    private fun snapshot() = synchronized(lock) { values }

    override fun getAll(): MutableMap<String, *> = HashMap(snapshot())

    override fun getString(key: String?, defValue: String?): String? = snapshot()[key] as String? ?: defValue

    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        (snapshot()[key] as Set<String>?)?.toMutableSet() ?: defValues

    override fun getInt(key: String?, defValue: Int): Int = snapshot()[key] as Int? ?: defValue

    override fun getLong(key: String?, defValue: Long): Long = snapshot()[key] as Long? ?: defValue

    override fun getFloat(key: String?, defValue: Float): Float = snapshot()[key] as Float? ?: defValue

    override fun getBoolean(key: String?, defValue: Boolean): Boolean = snapshot()[key] as Boolean? ?: defValue

    override fun contains(key: String?): Boolean = key in snapshot()

    override fun edit(): SharedPreferences.Editor = Editor()

    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        synchronized(lock) { listeners[listener] = Unit }
    }

    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        synchronized(lock) { listeners.remove(listener) }
    }

    private inner class Editor : SharedPreferences.Editor {
        private var clear = false
        private val removed = HashSet<String>()
        private val put = HashMap<String, Any>()

        private fun set(key: String, value: Any?) = apply {
            if (value == null) {
                put.remove(key)
                removed += key
            } else {
                removed -= key
                put[key] = value
            }
        }

        override fun putString(key: String, value: String?) = set(key, value)

        override fun putStringSet(key: String, values: MutableSet<String>?) = set(key, values?.toSet())

        override fun putInt(key: String, value: Int) = set(key, value)

        override fun putLong(key: String, value: Long) = set(key, value)

        override fun putFloat(key: String, value: Float) = set(key, value)

        override fun putBoolean(key: String, value: Boolean) = set(key, value)

        override fun remove(key: String) = set(key, null)

        override fun clear() = apply { clear = true }

        override fun apply() {
            if (!clear && removed.isEmpty() && put.isEmpty()) return
            change(PreferenceChange(clear, removed.toSet(), put.toMap()))
            clear = false
            removed.clear()
            put.clear()
        }

        override fun commit(): Boolean {
            apply()
            return awaitStored()
        }
    }
}

private fun postToMain(block: () -> Unit) {
    if (Looper.myLooper() == Looper.getMainLooper()) block() else Handler(Looper.getMainLooper()).post(block)
}
