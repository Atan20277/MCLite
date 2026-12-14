# Test Plan (M2)
- Unit tests (JVM): command statuses/suggestions, settings profile parsing, instance model invariants, manifest parsing + SHA1 verification, launch validator (ensures never passes while pipeline absent).
- CI: `.github/workflows/android-ci.yml` runs `testDebugUnitTest` + `assembleDebug`, uploads debug APK and SHA-256.
- Device/real-launch tests: NOT RUN. No production launch claim is made.
