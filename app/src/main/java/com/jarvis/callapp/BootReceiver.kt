package com.jarvis.callapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED || intent?.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            Log.d("BootReceiver", "Boot completed, initializing JARVIS Call")

            // Initialize Firebase
            try {
                FirebaseApp.initializeApp(context)
            } catch (e: Exception) {
                Log.e("BootReceiver", "Firebase init failed", e)
            }

            // Start foreground service to keep WebSocket alive
            val serviceIntent = Intent(context, CallForegroundService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context?.startForegroundService(serviceIntent)
            } else {
                context?.startService(serviceIntent)
            }
        }
    }
}