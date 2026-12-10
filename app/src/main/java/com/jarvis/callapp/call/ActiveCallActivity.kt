package com.jarvis.callapp.call

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.callapp.R
import com.jarvis.callapp.ui.theme.JarvisCallAppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ActiveCallActivity : ComponentActivity() {

    private var callId: String = ""
    private var isIncoming = false
    private var callStartTime = System.currentTimeMillis()
    private var handler = Handler(Looper.getMainLooper())
    private var timerRunnable: Runnable? = null
    private var callEnded = false

    private val callEndedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.jarvis.callapp.CALL_ENDED") {
                endCallScreen()
            }
        }
    }

    @Composable
    fun ActiveCallScreen(
        callerName: String,
        callDuration: String,
        isMuted: Boolean,
        isSpeakerOn: Boolean,
        onMuteToggle: () -> Unit,
        onSpeakerToggle: () -> Unit,
        onEndCall: () -> Unit
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.95f)
                .let { androidx.compose.foundation.background(Modifier.fillMaxSize(), it) }

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Caller avatar
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(160.dp)
                ) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.size(160.dp)
                            .background(Color.Cyan.copy(alpha = 0.15f), CircleShape)
                            .border(2.dp, Color.Cyan, CircleShape)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "JARVIS",
                            modifier = Modifier.size(90.dp),
                            tint = Color.Cyan
                        )
                    }
                }

                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(24.dp))

                // Caller name
                Text(
                    text = callerName,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))

                // Call duration
                Text(
                    text = callDuration,
                    fontSize = 18.sp,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )

                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(64.dp))

                // Control buttons
                androidx.compose.foundation.layout.Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(24.dp)
                ) {
                    // Mute button
                    IconButton(
                        onClick = { onMuteToggle() },
                        modifier = Modifier.size(72.dp),
                        colors = androidx.compose.material3.IconButtonDefaults.iconButtonColors(
                            containerColor = if (isMuted) Color.Red.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.1f),
                            contentColor = if (isMuted) Color.Red else Color.White
                        )
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = if (isMuted) "Unmute" else "Mute",
                            modifier = Modifier.size(28.dp),
                            tint = if (isMuted) Color.Red else Color.White
                        )
                    }

                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(32.dp))

                    // End call button
                    IconButton(
                        onClick = { onEndCall() },
                        modifier = Modifier.size(80.dp),
                        colors = androidx.compose.material3.IconButtonDefaults.iconButtonColors(
                            containerColor = Color.Red.copy(alpha = 0.3f),
                            contentColor = Color.Red
                        )
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "End call",
                            modifier = Modifier.size(32.dp).rotate(180f),
                            tint = Color.Red
                        )
                    }

                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(32.dp))

                    // Speaker button
                    IconButton(
                        onClick = { onSpeakerToggle() },
                        modifier = Modifier.size(72.dp),
                        colors = androidx.compose.material3.IconButtonDefaults.iconButtonColors(
                            containerColor = if (isSpeakerOn) Color.Cyan.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.1f),
                            contentColor = if (isSpeakerOn) Color.Cyan else Color.White
                        )
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = if (isSpeakerOn) "Speaker on" else "Speaker off",
                            modifier = Modifier.size(28.dp),
                            tint = if (isSpeakerOn) Color.Cyan else Color.White
                        )
                    }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )

        callId = intent.getStringExtra("callId") ?: ""
        isIncoming = intent.getBooleanExtra("isIncoming", false)
        callStartTime = System.currentTimeMillis()

        registerReceiver(callEndedReceiver, IntentFilter("com.jarvis.callapp.CALL_ENDED"))

        startCallTimer()

        setContent {
            JarvisCallAppTheme {
                ActiveCallScreen(
                    callerName = "JARVIS",
                    callDuration = "00:00",
                    isMuted = false,
                    isSpeakerOn = true,
                    onMuteToggle = { toggleMute() },
                    onSpeakerToggle = { toggleSpeaker() },
                    onEndCall = { endCall() }
                )
            }
        }
    }

    private fun startCallTimer() {
        timerRunnable = object : Runnable {
            override fun run() {
                if (!callEnded) {
                    val duration = (System.currentTimeMillis() - callStartTime) / 1000
                    val minutes = duration / 60
                    val seconds = duration % 60
                    val timeString = String.format("%02d:%02d", minutes, seconds)

                    // Update UI - in real app, use StateFlow/LiveData
                    // For now, just log
                    Log.d("ActiveCall", "Duration: $timeString")

                    handler.postDelayed(this, 1000)
                }
            }
        }
        handler.post(timerRunnable!!)
    }

    private fun toggleMute() {
        // Broadcast to CallManager
        val intent = Intent("com.jarvis.callapp.TOGGLE_MUTE").apply {
            putExtra("callId", callId)
        }
        sendBroadcast(intent)
    }

    private fun toggleSpeaker() {
        val intent = Intent("com.jarvis.callapp.TOGGLE_SPEAKER").apply {
            putExtra("callId", callId)
        }
        sendBroadcast(intent)
    }

    private fun endCall() {
        callEnded = true
        val intent = Intent("com.jarvis.callapp.END_CALL").apply {
            putExtra("callId", callId)
        }
        sendBroadcast(intent)
        endCallScreen()
    }

    private fun endCallScreen() {
        handler.removeCallbacksAndMessages(null)
        callEnded = true
        finish()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        try { unregisterReceiver(callEndedReceiver) } catch (e: Exception) {}
        super.onDestroy()
    }
}