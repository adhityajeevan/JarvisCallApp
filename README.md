# JARVIS Call App - VoIP Companion

Free forever phone calls between JARVIS and your Android device using WebRTC.

## 📱 What This Is

A Kotlin + Jetpack Compose Android app that receives VoIP calls from your JARVIS system. No phone number required, completely free, works on WiFi or mobile data.

## ✨ Features

- **Full-screen incoming call UI** - Like WhatsApp/WhatsApp Web
- **Push notifications** - FCM for reliable delivery when app is closed
- **Microphone access** - 2-way voice conversation
- **Wake lock** - Keeps screen on during calls
- **Speakerphone** - Switch between earpiece and speaker
- **Push-to-talk mute** - Hold to mute/unmute
- **Auto-answer** - Optional for hands-free use

## 📦 Project Structure

```
JarvisCallApp/
├── app/
│   ├── src/main/java/com/jarvis/callapp/
│   │   ├── MainActivity.kt          # Main call screen
│   │   ├── BootReceiver.kt          # Auto-start on boot
│   │   ├── CallManager.kt           # WebRTC call manager
│   │   ├── jarvis_call_app/
│   │   └── ui/theme/
│   └── src/main/res/
│       ├── drawable/                 # App icons
│       ├── values/                   # Strings, colors, themes
│       └── xml/                      # Backup rules, etc
└── ...
```

## 🔧 Setup Instructions

### 1. Android App Setup

1. Open in Android Studio Hedgehog or newer
2. **Edit `local.properties`**:
   ```properties
   sdk.dir=/path/to/your/android/sdk
   ```

3. **Configure signaling server** in `MainActivity.kt`:
   ```kotlin
   serverUrl = "wss://your-signaling-server.com/ws"
   ```

4. **Build & Install** from Android Studio or:
   ```bash
   cd JarvisCallApp
   ./gradlew assembleDebug
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

### 2. Signaling Server Setup

Choose one option:

#### Option A: Vercel Deployment (Recommended)

```bash
cd jarvis-signaling-server
npm install
vercel
```

#### Option B: Railway/Render (Persistent WebSocket)

1. Push `jarvis-signaling-server/` to GitHub
2. Connect to Railway/Render
3. Set framework: Node.js
4. Set Build Command: `npm install`
5. Set Start Command: `node server.js`

#### Option C: Self-host

```bash
# On VPS
git clone https://your/repo
cd jarvis-signaling-server
npm install
pm2 start server.js
```

### 3. Configure FCM (Push Notifications)

1. Create Firebase project at console.firebase.google.com
2. Create Android app with package name: `com.jarvis.callapp`
3. Download `google-services.json` → place in `app/src/main/`
4. Update `AndroidManifest.xml` with your package name:
   ```xml
   <meta-data android:name="com.google.android.gms.version" android:value="@integer/google_play_services_version"/>
   ```

### 4. Connect JARVIS Core

Add to your JARVIS HUD core:

```python
# In jarvis_hud_core.py

def handle_call_command(prompt: str) -> dict:
    """Called when user asks JARVIS to call"""
    if "call" in prompt.lower():
        # Use REST API or WebSocket to initiate call
        api_url = "https://your-signaling-server.com/api/call"
        payload = {
            "from": "jarvis_core",
            "to": "android_user_id",
            "message": "JARVIS is calling..."
        }
        requests.post(api_url, json=payload)
        return {"reply": "Calling your phone now!", "actions": ["SURGE"]}
    return None

# Register this in query_companion or autonomous_agent_think_and_act
```

## 🎮 How It Works

1. **Call Initiation**: JARVIS connects to signaling server
2. **Push Notification**: FCM sends notification to your phone
3. **Incoming Call UI**: Full-screen activity wakes up the phone
4. **Connection**: WebRTC establishes peer-to-peer audio
5. **Conversation**: 2-way voice over data connection

## 🔌 API Reference

### WebSocket Endpoint
```
ws://your-server.com?userId=<your_user_id>
```

### REST API - Initiate Call
```
POST /api/call
{
    "from": "jarvis_core",
    "to": "android_user_id",
    "message": "Optional message"
}
```

### WebSocket Messages

| Type | Direction | Description |
|------|-----------|-------------|
| `register` | Client → Server | Register with FCM token |
| `offer` | Server → Client | WebRTC offer (incoming call) |
| `answer` | Client → Server | WebRTC answer |
| `candidate` | Both | ICE candidate |
| `incoming_call` | Server → Client | Push notification |
| `accept` | Client → Server | Callee accepted |
| `call_accepted` | Server → Caller | Callee responded |
| `end` | Both | End call |
| `call_ended` | Server → Both | Notify ended |
| `reject` | Callee | Reject incoming call |

## 🛠️ Troubleshooting

### App won't connect
- Check WebSocket URL in MainActivity
- Verify phone has internet connection
- Check server logs

### No push notifications
- Verify `google-services.json` is correct
- Check FCM token being sent
- Test with FCM test message

### Audio issues
- Grant microphone permission
- Check `MediaProjection` or audio focus
- Try different WebRTC audio codecs

### Build errors
```bash
# Clean and rebuild
./gradlew clean
./gradlew assembleDebug
```

## 📊 Development Status

- ✅ Basic VoIP call
- ✅ Push notifications
- ✅ Full-screen call UI
- ✅ Audio handling
- 🔄 WebRTC server-side offer/answer (needs aiortc integration)

## 📄 License

Custom - Free for JARVIS project users only.