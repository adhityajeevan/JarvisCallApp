package com.jarvis.callapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.jarvis.callapp.call.CallManager
import com.jarvis.callapp.ui.theme.JarvisCallAppTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var callState by remember { mutableStateOf(CallManager.CallState.IDLE) }
    private var hasPermissions by remember { mutableStateOf(false) }

    private val requestPermissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasPermissions = permissions.values.all { it }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        checkPermissions()

        setContent {
            MaterialTheme(
                colors = darkColorScheme(
                    primary = Color(0xFF00FFFF),
                    onPrimary = Color.Black,
                    background = Color(0xFF000000),
                    surface = Color(0xFF111111),
                    onSurface = Color(0xFFEEEEEE)
                ),
                typography = Typography(),
                content = {
                    JarvisCallAppTheme {
                        MainScreen(
                            callState = callState,
                            hasPermissions = hasPermissions,
                            onCallClick = { /* Call initiated */ },
                            onRequestPermissions = { checkPermissions() }
                        )
                    }
                }
            )
        }
    }

    private fun checkPermissions() {
        val requiredPermissions = arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.INTERNET,
            Manifest.permission.ACCESS_NETWORK_STATE,
            Manifest.permission.POST_NOTIFICATIONS
        )

        val missingPermissions = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }.toTypedArray()

        if (missingPermissions.isNotEmpty()) {
            requestPermissions.launch(missingPermissions)
        } else {
            hasPermissions = true
        }
    }
}

@Composable
fun MainScreen(
    callState: CallManager.CallState,
    hasPermissions: Boolean,
    onCallClick: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    val isInCall = callState != CallManager.CallState.IDLE
    val backgroundColor = when (callState) {
        CallManager.CallState.CONNECTED -> Color(0xFF004400)
        CallManager.CallState.RINGING -> Color(0xFF440000)
        else -> Color(0xFF000000)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // JARVIS Orb Avatar
        Box(
            modifier = Modifier.size(200.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .background(Color(0xFF00FFFF).copy(alpha = 0.1f), CircleShape)
                    .border(3.dp, Color(0xFF00FFFF), CircleShape)
            ) {
                Text(
                    text = "J",
                    fontSize = 80.sp,
                    color = Color(0xFF00FFFF),
                    fontWeight = FontWeight.BOLD
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "JARVIS CALL",
            fontSize = 28.sp,
            color = Color(0xFF00FFFF)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = when (callState) {
                CallManager.CallState.IDLE -> "Ready to receive calls"
                CallManager.CallState.CONNECTING -> "Connecting..."
                CallManager.CallState.RINGING -> "Ringing..."
                CallManager.CallState.CONNECTING -> "Connected"
                CallManager.CallState.ENDING -> "Disconnecting..."
                CallManager.CallState.ENDED -> "Call ended"
            },
            fontSize = 16.sp,
            color = Color.White.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(48.dp))

        if (!isInCall) {
            Button(
                onClick = { onCallClick() },
                enabled = hasPermissions,
                modifier = Modifier.size(120.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF00FFFF),
                    contentColor = Color.Black
                ),
                shape = CircleShape
            ) {
                Text("CALL", fontWeight = FontWeight.Bold)
            }
        } else {
            Button(
                onClick = { /* End call */ },
                modifier = Modifier.size(120.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF004444),
                    contentColor = Color.White
                ),
                shape = CircleShape
            ) {
                Text("END", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!hasPermissions) {
            Text(
                text = "Grant permissions for calls",
                fontSize = 12.sp,
                color = Color.Red
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Free VoIP • No phone number • Works on WiFi/Data",
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.5f)
        )
    }
}