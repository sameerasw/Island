package com.sameerasw.island.services.handlers

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import com.sameerasw.island.bridge.SystemBridge

class SoundModeHandler(private val context: Context) {
    fun setMode(ringerMode: Int): Int? {
        if (SystemBridge.current.setRingerMode(ringerMode)) return ringerMode
        if (!context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted) return null
        context.getSystemService(AudioManager::class.java).ringerMode = ringerMode
        return ringerMode
    }
}
