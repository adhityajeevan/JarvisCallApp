# Quick APK Options

## Option 1: Simplified Build (No WebRTC)
Edit `app/build.gradle.kts` - remove these lines:
```kotlin
implementation("org.webrtc:google-webrtc:1.0.32006")
```
Build will be faster. Add WebRTC later when you confirm it works.

## Option 2: Use Expo/React Native (Browser Build)
```bash
npx create-expo-app jarvis-call-app
cd jarvis-call-app
npx expo install react-native-webrtc expo-notifications
npx expo export --platform android
# Get APK from dist/
```

## Option 3: Use Online APK Builder
Go to: https://build.phonegap.com/
1. Create account
2. Upload zip of your project
3. Get APK in email
4. Install on phone