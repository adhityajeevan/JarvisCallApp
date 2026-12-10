package com.jarvis.callapp.call

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.jarvis.callapp.MainActivity
import com.jarvis.callapp.PreferencesManager
import com.jarvis.callapp.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CallForegroundService : Service() {

    companion object {
        const val CHANNEL_ID = "jarvis_call_service"
        const val NOTIFICATION_ID = 2001
    }

    private var callManager: CallManager? = null
    private var notificationManager: NotificationManager? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        startForegroundService()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "JARVIS Call Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps JARVIS call connection alive"
                setSound(null, null)
                enableVibration(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun startForegroundService() {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("JARVIS Call Active")
            .setContentText("Ready for incoming calls")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Initialize CallManager if not already
        if (callManager == null) {
            initializeCallManager()
        }
        return START_STICKY
    }

    private fun initializeCallManager() {
        CoroutineScope(Dispatchers.IO).launch {
            val fcmToken = PreferencesManager.getFcmToken().await() ?: ""
            val userId = PreferencesManager.getUserId().await() ?: "jarvis_user_${System.currentTimeMillis()}"
            val serverUrl = PreferencesManager.getSignalingServer().await() ?: "wss://your-signaling-server.com/ws"

            callManager = CallManager(
                context = this@CallForegroundService,
                signalingClient = SignalingClient(
                    serverUrl = serverUrl,
                    userId = userId,
                    fcmToken = fcmToken,
                    listener = object : SignalingClient.SignalingListener {
                        override fun onConnected() { Log.d("CallForegroundService", "Signaling connected") }
                        override fun onDisconnected() { Log.d("CallForegroundService", "Signaling disconnected") }
                        override fun onOffer(offer: org.webrtc.SessionDescription) {}
                        override fun onAnswer(answer: org.webrtc.SessionDescription) {}
                        override fun onIceCandidate(candidate: org.webrtc.IceCandidate) {}
                        override fun onCallInitiated(callId: String, from: String) {}
                        override fun onCallAccepted(callId: String) {}
                        override fun onCallEnded(callId: String) {}
                        override fun onCallRejected(callId: String) {}
                        override fun onError(message: String) { Log.e("CallForegroundService", "Error: $message") }
                    }
                ),
                listener = object : CallManager.CallListener {
                    override fun onCallStateChanged(state: CallManager.CallState) {}
                    override fun onIncomingCall(callId: String, from: String) {}
                    override fun onCallConnected() {}
                    override fun onCallEnded() {}
                    override fun onError(message: String) {}
                }
            )
            callManager?.initialize()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        callManager?.destroy()
        super.onDestroy()
    }
}