# Shaky — Universal Android Gesture Launcher

Shaky is a battery-efficient, background-persistent shake gesture launcher for Android. It enables users to map customizable shake gestures (from 2 to 10 shakes) to launch target applications, activate systems tools, or interact with a local voice assistant. 

The application is engineered for high stability and consistent performance across diverse Android OEM devices (Samsung, Realme, Motorola, etc.) and versions ranging from **Android 11 to 16 (API 30–36)**.

---

## ✨ Features

- 📱 **Universal OEM Sensor Compatibility**: Prefers hardware-accelerated linear acceleration (`Sensor.TYPE_LINEAR_ACCELERATION`) when available to utilize native hardware sensor fusion.
- 🕒 **Adaptive Calibration Delay**: Ignores the first 500ms of accelerometer registrations to eliminate startup noise and allow filters to converge.
- 🟢 **Floating Assist Ball Overlay**: A draggable floating ball (`AssistBallService`) overlays all screens to allow quick toggles of shake monitoring, changing colors dynamically based on active status (Green = Active, Red = Paused).
- 📳 **Haptic & Visual Feedback**: Vibrations and customizable visual card overlays inform you when a gesture has been successfully recognized.
- 🦺 **Pocket Detection Proximity Guard**: Utilizes the proximity sensor to temporarily suspend shake detection while in a pocket or bag, eliminating accidental app launches.
- 🔋 **Battery-Aware Rate control**: Automatically drops the sensor delay rate to conserve power if device battery falls below 15%.
- 🎯 **Visual Calibration Tool**: Settings screen features a live calibration panel showing real-time accelerometer magnitude and peak magnitude, allowing you to fine-tune your threshold.
- ⏹️ **Pause & Resume Controls**: Quick action notifications allow you to temporarily pause monitoring during intensive activities without terminating the background service.

---

## 🚀 Installation & Setup

### Option 1: Install Pre-compiled APK (Recommended for Users)
1. Download the latest release APK from the GitHub releases page.
2. Tap the downloaded APK file. If prompted, enable **"Install from Unknown Sources"** in your Android Security Settings.
3. Open the app and grant the necessary permissions:
   - **Notifications**: Required to keep the foreground monitoring service active.
   - **Display over other apps**: Required for the Assist Ball and launching apps from the background.

### Option 2: Build from Source (For Developers)
To compile, run, or edit this app in Android Studio:
1. Clone this repository:
   ```bash
   git clone https://github.com/aayushks38/Shaky.git
   ```
2. Open Android Studio and select **Open an Existing Project**, pointing it to the cloned directory.
3. Let Gradle sync and download dependencies.
4. Connect an Android device (Android 11+) or launch an emulator.
5. Click **Run** or use terminal command:
   ```bash
   # Build the debug APK
   ./gradlew assembleDebug
   ```

---

## 🛠️ Codebase Structure

- `com.nova.shaky.sensor`: Core sensor physics logic (`ShakeDetector`, `PocketDetector`).
- `com.nova.shaky.service`: Foreground persistence management (`ShakeMonitorService`, `AssistBallService`, `OverlayWindowHelper`).
- `com.nova.shaky.ui`: View layers (`MainActivity`, `SettingsActivity`, `AboutActivity`).
- `com.nova.shaky.viewmodel`: MVVM architecture bindings (`MainViewModel`, `SettingsViewModel`).
- `com.nova.shaky.utils`: Helpers for notifications, vibration, permissions, and background task launching.

---

## 🔒 Security & Privacy

- **No Server Connections**: All shake detection, pocket suppression, and local assistant features execute entirely on the device.
- **Git Protection**: Sensitive developer signing keystores (`*.jks`) and build credentials (`local.properties`) are strictly ignored using a custom `.gitignore` to prevent leakage.
