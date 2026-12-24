package com.sameerasw.island.utils

import android.content.Context
import android.provider.Settings
import com.sameerasw.island.bridge.SystemBridge
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt

class LinearBrightness(private val context: Context) {
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "brightness-write") }
    private val latest = AtomicReference<Float?>(null)
    private var baseGamma = 0f

    fun begin() {
        baseGamma = gammaOf(read())
    }

    fun slide(dx: Float, rangePx: Float): Int {
        val gamma = (baseGamma + dx / rangePx.coerceAtLeast(1f)).coerceIn(0f, 1f)
        submit(linearOf(gamma).coerceIn(MIN_LINEAR, 1f))
        return (gamma * 100f).roundToInt()
    }

    fun percent(): Int = (gammaOf(read()) * 100f).roundToInt()

    private fun read(): Float =
        runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f
        }.getOrDefault(0.5f)

    private fun submit(value: Float) {
        if (latest.getAndSet(value) != null) return
        worker.execute {
            while (true) {
                val next = latest.getAndSet(null) ?: break
                write(next)
            }
        }
    }

    private fun write(value: Float) {
        if (SystemBridge.current.setBrightness(value)) return
        runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                (value * 255f).roundToInt().coerceIn(1, 255),
            )
        }
    }

    private fun gammaOf(linear: Float): Float {
        val norm = linear * 12f
        val ret = if (norm <= 1f) sqrt(norm) * R else A * ln(norm - B) + C
        return ret.coerceIn(0f, 1f)
    }

    private fun linearOf(gamma: Float): Float {
        val ret = if (gamma <= R) (gamma / R) * (gamma / R) else exp((gamma - C) / A) + B
        return (ret / 12f).coerceIn(0f, 1f)
    }

    companion object {
        private const val MIN_LINEAR = 0.0001f
        private const val R = 0.5f
        private const val A = 0.17883277f
        private const val B = 0.28466892f
        private const val C = 0.55991073f
    }
}
