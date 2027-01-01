package com.custom.routemock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class AirplaneModeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_AIRPLANE_MODE_CHANGED) {
            val isAirplaneModeOn = intent.getBooleanExtra("state", false)
            
            // Wenn der Flugmodus ausgeschaltet wurde (false)
            if (!isAirplaneModeOn) {
                val storage = StorageManager(context)
                if (storage.wasSimulationRunning() && storage.getActivePoints().isNotEmpty()) {
                    val serviceIntent = Intent(context, MockLocationService::class.java).apply {
                        action = MockLocationService.ACTION_START
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                }
            }
        }
    }
}

