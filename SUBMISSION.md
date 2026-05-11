# Submission Notes

## GitHub Project Link

Replace this line with your repository URL after pushing the project:

```text
https://github.com/<your-username>/<your-repository-name>
```

Suggested commands:

```bash
git init
git add .
git commit -m "Submit palm and finger detection assessment"
git branch -M main
git remote add origin https://github.com/<your-username>/<your-repository-name>.git
git push -u origin main
```

## Build And Run Instructions

### Requirements

- Android Studio
- JDK 17
- Android SDK with API 36 installed
- Physical Android device with camera access

Camera testing should be done on a real device. Emulator camera behavior is not reliable for palm/finger scan testing.

### Android Studio

1. Open the project in Android Studio.
2. Let Gradle sync finish.
3. Connect a physical Android device.
4. Select the `app` run configuration.
5. Run the app.
6. Grant camera and required storage/media permission when prompted.

### Command Line

```bash
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew test assembleDebug
```

If your JDK 17 path is different, update `JAVA_HOME` accordingly.

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Android Approach

The Android app is implemented in Kotlin using MVVM with clean architecture boundaries.

- XML layouts are used for UI.
- `BaseActivity` handles fragment navigation and runtime permissions.
- Camera preview, frame analysis, autofocus, and image capture use CameraX.
- Manual dependency creation is handled through `AppContainer`; Hilt/Dagger are not used.
- `PalmScanFragment` handles palm capture with a palm/five-finger overlay.
- `FingerScanFragment` handles finger capture with an oval overlay and scan counter.
- ViewModels expose UI state and call domain use cases.
- Domain use cases handle palm session creation, finger validation, and scan result logic.
- Data classes/repositories handle image storage, device metadata, frame analysis, dorsal detection, and demo-grade feature matching.

The computer-vision logic is demo-grade and interview-focused. It includes:

- luminosity classification,
- blur scoring,
- dorsal-side detection,
- thumb-position based left/right hand mapping,
- finger-side validation,
- feature-vector similarity for matching against the captured palm session.

## iOS Approach

This repository contains the Android implementation. For an iOS version, I would keep the same architecture and workflow:

- Swift with MVVM.
- UIKit or SwiftUI for screens.
- AVFoundation for custom camera preview and image capture.
- Vision/Core ML for hand landmark detection.
- A shared conceptual domain flow:
  - permission screen,
  - palm scan,
  - dorsal-side validation,
  - thumb-position left/right hand detection,
  - finger scan sequence,
  - blur/brightness validation,
  - final result screen.

The iOS implementation would mirror the Android domain rules, but use platform-native APIs:

- `AVCaptureSession` instead of CameraX.
- `VNDetectHumanHandPoseRequest` or a Core ML hand-landmark model instead of Android frame analyzer logic.
- `FileManager` app document/external container storage instead of Android external app-specific storage.

## Challenges And How They Were Addressed

- **Phone cameras are not biometric scanners:** Real minutiae extraction from normal camera images is not production-reliable. The app uses explainable demo-grade feature vectors and matching to show the intended flow.
- **Dorsal side detection is difficult without a trained model:** The app combines several cues: nail/low-saturation regions, knuckle/finger-joint structure, palm texture visibility, and surface-orientation score.
- **Left/right hand detection depends on orientation:** The app first detects palm side vs dorsal side, then maps thumb position differently for each surface side.
- **Camera frame orientation can differ from preview orientation:** The analyzer samples frames in an upright coordinate system before checking thumb position.
- **Permission denial cases:** A base permission flow handles denied and permanently denied permissions and guides the user to app settings.
- **Lighting and blur affect validation:** The analyzer computes brightness and blur scores, shows guidance, and blocks invalid finger captures.

## Important Logcat Tag

Use this tag for debugging scan decisions:

```text
PalmDetection
```

Logs include:

- palm/dorsal surface classification,
- surface confidence,
- thumb position,
- hand orientation confidence,
- final left/right classification,
- dorsal error trigger status.
