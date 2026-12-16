package com.moto.gestos

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (Prefs.isEnabled(c)) {
            c.startForegroundService(Intent(c, GestureService::class.java))
        }
    }
}
