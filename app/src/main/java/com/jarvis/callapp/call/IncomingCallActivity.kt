package com.jarvis.callapp.call

import android.content.Intent
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PorterDuff
import androidx.compose.ui.graphics.PorterDuffColorFilter
import androidx.compose.ui.layout.ContentScale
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

class IncomingCallActivity : ComponentActivity() {

    private var ringtone: android.media.Ringtone? = null
    private var toneGenerator: ToneGenerator? = null
    private var countDownTimer: CountDownTimer? = null
    private var callId: String = ""
    private var from: String = "JARVIS"
    private var isAnswered = false

    @Composable
    fun IncomingCallScreen(
        callerName: String,
        onAnswer: () -> Unit,
        onDecline: () -> Unit
    ) {
        var pulseScale by remember { mutableStateOf(1f) }
        androidx.compose.animation.animateFloatAsState(
            targetValue = if (pulseScale == 1f) 1.1f else 1f,
            animationSpec = androidx.compose.animation.infiniteRepeatable(
                animation = androidx.compose.animation.tween(1000, delayMillis = 0),
                repeatMode = androidx.compose.animation.RepeatMode.Reverse
            )
        ).value.also { pulseScale = it }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.9f)
                .let { androidx.compose.foundation.background(Modifier.fillMaxSize(), it) }

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(200.dp)
                ) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .size(240.dp)
                            .graphicsLayer { scaleX = pulseScale; scaleY = pulseScale; alpha = 1.1f - pulseScale }
                            .background(Color.Cyan.copy(alpha = 0.3f), CircleShape)
                    )
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .size(280.dp)
                            .graphicsLayer { scaleX = pulseScale; scaleY = pulseScale; alpha = 1.1f - pulseScale }
                            .background(Color.Cyan.copy(alpha = 0.15f), CircleShape)
                    )

                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.size(180.dp)
                            .background(Color.Cyan.copy(alpha = 0.2f), CircleShape)
                            .border(3.dp, Color.Cyan, CircleShape)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "JARVIS",
                            modifier = Modifier.size(100.dp),
                            tint = Color.Cyan
                        )
                    }
                }

                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(32.dp))

                Text(
                    text = callerName,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Incoming call...",
                    fontSize = 18.sp,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )

                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(64.dp))

                androidx.compose.foundation.layout.Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(32.dp)
                ) {
                    IconButton(
                        onClick = { onDecline() },
                        modifier = Modifier.size(80.dp),
                        colors = androidx.compose.material3.IconButtonDefaults.iconButtonColors(
                            containerColor = Color.Red.copy(alpha = 0.2f),
                            contentColor = Color.Red
                        )
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "Decline",
                            modifier = Modifier.size(36.dp).rotate(180f),
                            tint = Color.Red
                        )
                    }

                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(48.dp))

                    IconButton(
                        onClick = { onAnswer() },
                        modifier = Modifier.size(80.dp),
                        colors = androidx.compose.material3.IconButtonDefaults.iconButtonColors(
                            containerColor = Color.Green.copy(alpha = 0.2f),
                            contentColor = Color.Green
                        )
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "Answer",
                            modifier = Modifier.size(36.dp),
                            tint = Color.Green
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
        from = intent.getStringExtra("from") ?: "JARVIS"
        val answer = intent.getBooleanExtra("answer", false)

        startRingtone()

        countDownTimer = object : CountDownTimer(30000, 1000) {
            override fun onTick(millisUntilFinished: Long) {}
            override fun onFinish() {
                if (!isAnswered) declineCall()
            }
        }.start()

        setContent {
            JarvisCallAppTheme {
                IncomingCallScreen(
                    callerName = from,
                    onAnswer = { answerCall() },
                    onDecline = { declineCall() }
                )
            }
        }

        if (answer || intent.action == "com.jarvis.callapp.ANSWER_CALL") {
            answerCall()
        } else if (intent.action == "com.jarvis.callapp.DECLINE_CALL") {
            declineCall()
        }
    }

    private fun startRingtone() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ringtone = RingtoneManager.getRingtone(this, uri)
            ringtone?.play()
        } catch (e: Exception) {
            toneGenerator = ToneGenerator(AudioManager.STREAM_RING, ToneGenerator.MAX_VOLUME)
            toneGenerator?.startTone(ToneGenerator.TONE_SUP_RINGTONE)
        }
    }

    private fun stopRingtone() {
        ringtone?.stop()
        toneGenerator?.stopTone()
    }

    private fun answerCall() {
        if (isAnswered) return
        isAnswered = true
        stopRingtone()
        countDownTimer?.cancel()
        val intent = Intent(this, ActiveCallActivity::class.java).apply {
            putExtra("callId", callId)
            putExtra("isIncoming", true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        startActivity(intent)
        finish()
    }

    private fun declineCall() {
        if (isAnswered) return
        isAnswered = true
        stopRingtone()
        countDownTimer?.cancel()
        val broadcastIntent = Intent("com.jarvis.callapp.CALL_DECLINED").apply {
            putExtra("callId", callId)
        }
        sendBroadcast(broadcastIntent)
        finish()
    }

    override fun onDestroy() {
        stopRingtone()
        countDownTimer?.cancel()
        super.onDestroy()
    }
}