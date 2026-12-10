package com.jarvis.callapp

import android.app.Application
import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class JarvisCallApplication : Application() {

    companion object {
        @Suppress("UNUSED_PARAMETER")
        fun getContext(): Context? = instance
        private var instance: JarvisCallApplication? = null
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        FirebaseApp.initializeApp(this)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission()
        }

        org.webrtc.PeerConnectionFactory.initializeAndroidGlobals(
            this,
            true, true, null, null
        )

        fetchFcmToken()
    }

    private fun requestNotificationPermission() {}

    private fun fetchFcmToken() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val token = FirebaseMessaging.getInstance().getToken().await()
                println("[JARVIS] FCM Token: $token")
                PreferencesManager.saveFcmToken(token)
            } catch (e: Exception) {
                println("[JARVIS] FCM token fetch failed: $e")
            }
        }
    }
}