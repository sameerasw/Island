package com.sameerasw.island.link

import android.os.Bundle

internal object PreferenceBundle {
    fun of(values: Map<String, Any?>): Bundle = Bundle().apply {
        values.forEach { (key, value) ->
            when (value) {
                is Boolean -> putBoolean(key, value)
                is Int -> putInt(key, value)
                is Long -> putLong(key, value)
                is Float -> putFloat(key, value)
                is String -> putString(key, value)
                is Set<*> -> putStringArrayList(key, ArrayList(value.filterIsInstance<String>()))
            }
        }
    }

    @Suppress("DEPRECATION")
    fun read(bundle: Bundle): Map<String, Any> {
        val result = HashMap<String, Any>()
        bundle.keySet().forEach { key ->
            when (val value = bundle.get(key)) {
                null -> Unit
                is ArrayList<*> -> result[key] = value.filterIsInstance<String>().toSet()
                else -> result[key] = value
            }
        }
        return result
    }
}
