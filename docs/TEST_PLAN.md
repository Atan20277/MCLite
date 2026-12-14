# Test Plan (M2–M3)
- Unit tests (JVM): command statuses/suggestions, settings profile parsing, instance model invariants, manifest parsing + SHA1 verification, launch validator (ensures never passes while pipeline absent).
- CI: `.github/workflows/android-ci.yml` runs `testDebugUnitTest` + `assembleDebug`, uploads debug APK and SHA-256.
- M3 JVM tests: version metadata parsing/rules, client/library/asset planning, SHA-1 verification, resume/skip, and failure reporting with a fake fetcher (no network); command parser install/content action and usage tests; local content manager file tests.
- Device/real-launch and real-network install tests: NOT RUN. No production launch/install claim is made.
