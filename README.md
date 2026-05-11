# Palm & Finger Detection Assessment

For evaluator-facing submission details, GitHub placeholder, build/run steps, platform approach, and challenges, see:

```text
SUBMISSION.md
```

## Plan

This project is implemented as a simple Android Kotlin assessment app using MVVM with clean architecture boundaries.

- UI is built with XML fragments.
- Camera preview, frame analysis, autofocus, and image capture use CameraX.
- Hilt and Dagger are not used.
- Dependencies are created manually in `AppContainer`.
- Palm and finger validation is demo-grade computer vision, designed to be readable and explainable in an interview.

The app does not claim production biometric accuracy. A normal mobile camera is not enough for certified minutiae extraction, so the project uses deterministic frame-quality and feature-vector checks to show how the real workflow would be structured.

## Workflow

1. `PermissionFragment` asks for camera and version-specific storage/media permission.
2. `PalmScanFragment` opens the rear camera with a palm-only five-finger overlay.
3. Camera frames are analyzed for brightness, blur, hand side, finger count, and dorsal-side risk.
4. A valid palm capture creates a `PalmSession` with five finger feature records.
5. `FingerScanFragment` asks for each finger in order: Thumb, Index, Middle, Ring, Little.
6. Before each finger is saved, the app validates hand side, expected finger, lighting, blur, dorsal side, and feature similarity.
7. Valid images are saved in `Finger Data`.
8. `ResultFragment` shows the final blur score, brightness score, focus distance, camera information, and saved image paths.

## Code Flow

`MainActivity` extends `BaseActivity`.

- `BaseActivity` handles fragment replacement and runtime permissions.
- `MainActivity` implements `ScanNavigator` for moving between screens.
- Fragments only handle Android UI and CameraX binding.
- ViewModels hold UI state and call use cases.
- Use cases contain the assessment rules.
- Repositories handle storage, camera/device metadata, and scan session state.

Main packages:

- `presentation`: fragments, ViewModels, and custom overlay views.
- `domain`: models, repository interfaces, and use cases.
- `data`: image storage, device metadata, frame analyzer, and feature matcher.
- `di`: manual dependency container.
- `core`: permission helper.

## Important Rules Covered

- Custom base activity for fragments and permissions.
- Runtime permission handling with denied/permanently denied guidance.
- CameraX custom camera with rear camera preview.
- Palm overlay and finger oval overlay.
- Low light, bright light, normal light classification.
- Blur score check before saving finger images.
- Autofocus request before capture.
- Left/right hand detection heuristic.
- Palm dorsal and finger dorsal warning messages.
- Finger counter like `1/5`.
- Saved image names follow the required palm/finger format.
- Device ID and camera metadata are shown on the result screen.

## Build And Run

Open the project in Android Studio and run the `app` module on a real Android device. Camera testing should be done on a physical device because emulator camera behavior is limited.

Command line:

```bash
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew test assembleDebug
```

## Interview Explanation

The app is intentionally structured so each layer has one job:

- The fragment owns CameraX and XML views.
- The ViewModel owns screen state.
- The domain use case decides whether a palm or finger is valid.
- The data layer saves files and reads camera/device information.

For real production biometric validation, I would replace `CameraFrameAnalyzer` and `DemoFeatureMatcher` with a trained palm/fingerprint model or biometric SDK, while keeping the same MVVM flow.
