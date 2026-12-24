package com.sameerasw.island.duo

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.gestures.CompactGestures
import com.sameerasw.island.gestures.SlideMode
import com.sameerasw.island.gestures.SlideSettings
import com.sameerasw.island.ui.IslandHaptics
import kotlin.math.abs
import kotlin.math.hypot

internal class DuoSlideSettings(private val settings: IslandSettings) : SlideSettings {
    override val mode get() = settings.getDuoSlideMode()
    override val track get() = settings.isDuoShowMediaEnabled() && settings.isDuoSlideTrackEnabled()
    override val inverted get() = settings.isDuoSlideInvertDirectionEnabled()

    // The ring shows the level itself
    override val showsVolumePanel = false
}

// What each gesture does right now, or null for nothing
internal interface DuoTaps {
    fun tap(): (() -> Unit)?
    fun doubleTap(): (() -> Unit)?
    fun longPress(): (() -> Unit)?
    fun swipeDown(): (() -> Unit)?
}

// Slides are the island's own, this only draws them on the ring
internal class DuoGestures(
    private val context: Context,
    private val slides: CompactGestures,
    private val view: DuoOverlayView,
    private val taps: DuoTaps,
) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val density = context.resources.displayMetrics.density
    private val slop = 12f * density
    private val volumeStep = 18f * density
    private val soundModeReach = 38f * density
    private val trackReach = 65f * density
    private val pullReach = 24f * density

    var placement: DuoPlacement? = null
    var touchRadius = 0f
    var ringRadius = 1f

    private var mode = SlideMode.None
    private var downX = 0f
    private var downY = 0f
    private var downAt = 0L
    private var lastStepX = 0f
    private var lastPercent = 0
    private var active = false
    private var sliding = false
    private var armed = false
    private var committed = false
    private var held = false
    private var pulled = false
    private var secondTap = false
    private var waitingForSecondTap = false

    private val handler = Handler(Looper.getMainLooper())
    private var pendingTap: (() -> Unit)? = null
    private val runPendingTap = Runnable {
        val action = pendingTap
        pendingTap = null
        waitingForSecondTap = false
        action?.let(::perform)
    }
    private val hold = Runnable {
        taps.longPress()?.let {
            held = true
            IslandHaptics.longPress(context)
            it()
        }
    }

    fun release() = handler.removeCallbacksAndMessages(null)

    private fun perform(action: () -> Unit) {
        IslandHaptics.tap(context)
        action()
    }

    fun onTouch(event: MotionEvent): Boolean {
        val center = placement ?: return false
        val x = event.rawX
        val y = event.rawY
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                active = hypot(x - center.centerX, y - center.centerY) <= touchRadius
                if (!active) return false
                mode = slides.slideMode
                downX = x
                downY = y
                lastStepX = x
                downAt = SystemClock.uptimeMillis()
                sliding = false
                armed = false
                committed = false
                held = false
                pulled = false
                secondTap = waitingForSecondTap
                waitingForSecondTap = false
                handler.removeCallbacks(runPendingTap)
                if (taps.longPress() != null) handler.postDelayed(hold, HOLD_MS)
                view.triggerTapAnimation()
            }
            MotionEvent.ACTION_MOVE -> if (active && !held) {
                if (hypot(x - downX, y - downY) > slop) handler.removeCallbacks(hold)
                if (!pull(x, y)) slide(x, y)
            }
            MotionEvent.ACTION_UP -> if (active) {
                handler.removeCallbacks(hold)
                view.releaseTrackRotation()
                view.releasePullDown()
                val still = hypot(x - downX, y - downY) < slop && SystemClock.uptimeMillis() - downAt < TAP_MS
                when {
                    mode == SlideMode.Track && armed -> {
                        IslandHaptics.commit(context)
                        slides.slideCommit(x - downX)
                    }
                    !sliding && !held && !pulled && still -> tapped()
                }
                active = false
            }
            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(hold)
                view.releaseTrackRotation()
                view.releasePullDown()
                active = false
            }
        }
        return true
    }

    private fun tapped() {
        val double = taps.doubleTap()
        if (double != null && secondTap) {
            IslandHaptics.commit(context)
            double()
            return
        }
        val single = taps.tap()
        if (double == null) {
            single?.let(::perform)
            return
        }
        // Waits, as this could still become a double tap
        waitingForSecondTap = true
        pendingTap = single
        handler.postDelayed(runPendingTap, DOUBLE_TAP_MS)
    }

    private fun pull(x: Float, y: Float): Boolean {
        val dy = y - downY
        if (sliding || (!pulled && dy <= abs(x - downX) * 1.1f)) return false
        val action = taps.swipeDown() ?: return false
        val offset = (dy * 0.4f).coerceIn(0f, 25f * density)
        view.setPullDownOffset(offset, 1f + (offset / (65f * density)).coerceAtMost(0.22f))
        if (!pulled && dy >= pullReach) {
            pulled = true
            IslandHaptics.commit(context)
            action()
        }
        return true
    }

    private fun slide(x: Float, y: Float) {
        val dx = x - downX
        if (mode == SlideMode.None) return
        if (!sliding) {
            if (abs(dx) <= slop || abs(dx) <= abs(y - downY) * 1.1f) return
            sliding = true
            slides.slideBegin()
            lastPercent = slides.levelPercent()
        }
        when (mode) {
            SlideMode.Volume -> {
                if (abs(x - lastStepX) >= volumeStep) {
                    slides.slideStep(forward = x > lastStepX)
                    lastStepX = x
                    IslandHaptics.sliderStep(context)
                }
                view.setInteractiveVolume(
                    audio.getStreamVolume(AudioManager.STREAM_MUSIC),
                    audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
                )
            }
            SlideMode.Brightness -> {
                val percent = slides.slideTo(dx, context.resources.displayMetrics.widthPixels * 0.6f)
                if (percent / 5 != lastPercent / 5) IslandHaptics.sliderStep(context)
                lastPercent = percent
                view.setInteractiveBrightness(percent, 100)
            }
            SlideMode.SoundMode -> {
                if (!committed && abs(dx) >= soundModeReach) {
                    committed = true
                    IslandHaptics.commit(context)
                    slides.slideCommit(dx)
                }
                view.setInteractiveSoundMode(audio.ringerMode)
            }
            SlideMode.Track -> {
                val radius = ((placement?.cameraRadius ?: 0f) + 14f * density) * ringRadius
                val turn = dx / radius.coerceAtLeast(1f) * DEGREES_PER_RADIAN
                // Follows the finger, or the other way around when mirrored
                view.setInteractiveTrackRotation(if (slides.trackForward(dx) == dx > 0f) -turn else turn)
                val past = abs(dx) >= trackReach
                if (past && !armed) IslandHaptics.thresholdReached(context)
                armed = past
            }
            SlideMode.None -> Unit
        }
    }

    private companion object {
        const val TAP_MS = 350L
        const val DOUBLE_TAP_MS = 260L
        const val HOLD_MS = 450L
        const val DEGREES_PER_RADIAN = 57.29578f
    }
}
