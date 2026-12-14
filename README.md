# MCLite

MCLite is a lightweight Minecraft Java launcher for Android project focused on performance, modular architecture, and a hybrid terminal-style GUI.

## Status
- **M0 (Foundation):** in progress / bootstrap implementation
- **M1 (Hybrid Terminal GUI):** pending
- **Minecraft launch on Android:** NOT IMPLEMENTED

## M0 Scope (this milestone)
- Android app skeleton (Kotlin, native Android UI)
- Gradle + Android configuration
- GitHub Actions CI (unit tests + debug APK artifact)
- Basic verifiable app bootstrap/status screen

## Build Policy
- GitHub repository is the source of truth.
- Build/test verification is done via **GitHub Actions only**.
- Do not use Termux as a development/build/test environment.
- Do not report a verified APK without a successful GitHub Actions run and downloadable artifact.

## Project Config (M0 baseline)
- Application ID: `com.atan.mclite`
- App name: `MCLite`
- Min SDK: `26`
- Target/Compile SDK: `35`
- JDK: `21` (CI)
- AGP: `8.7.3`
- Kotlin: `2.0.21`
- Gradle: `8.9` (wrapper)

## Planned Architecture (incremental)
Core modules are added only when they have real implementation:
- `app/` UI entry and Android integration
- `core/` shared state/config/models (real code only)
- future: launcher/runtime/instance/renderer/extension/controls/diagnostics modules as implemented

## CI
Workflow: `.github/workflows/android-ci.yml`
- Runs unit tests (`testDebugUnitTest`)
- Builds debug APK (`assembleDebug`)
- Uploads `MCLite-debug.apk` artifact

## License
MIT (see `LICENSE`).
