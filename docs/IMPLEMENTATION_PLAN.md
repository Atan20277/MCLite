# MCLite Implementation Plan (based on actual repo audit)

## Audit snapshot (main @ 72272e5)
- Stack: single Android app module (`app`), Kotlin, AGP 8.7.3, Gradle 8.9, JDK 21 CI, minSdk 26 / target/compile 35.
- UI: native Views + ViewBinding, single `MainActivity`, terminal-style dashboard/console.
- Implemented (real): section navigation, command parser/history/autocomplete, persistent local settings (SharedPreferences), app heap diagnostics from `Runtime.getRuntime()`, honest blocked `launch` command, unit tests for command/settings/app info, GitHub Actions CI producing debug APK artifact.
- Incomplete/placeholders (honest): Java runtime detection/provisioning, Minecraft version/install engine, auth, real instances storage, mod loaders/mods/packs, renderer integration, controls editor, extension system, real launch pipeline.
- Technical debt / limits: monolithic `MainActivity` UI/state, no data repositories for domain objects, no networking/download/storage verification layer, no native integration layer, no device-tested launch evidence.

## Product reality / blockers (must remain explicit)
- **Real Minecraft Java launch on Android is NOT implemented** and cannot be marked production-ready without: Android-compatible Java runtime packaging, LWJGL/GLFW/OpenAL/native bridge for Android, graphics surface integration, input bridge, game asset/library management, and real-device verification.
- **Microsoft authentication** requires a registered OAuth client (Azure application/client ID + redirect URI policy) and compliance with Microsoft/Minecraft terms. No credentials exist in repo; no fake auth will be added.
- **Renderer binaries (GL4ES/MobileGlues/Zink/VirGL/etc.)** require per-ABI binaries, license review, GPU/device compatibility testing, and native packaging. No fake "installed/working" renderer claims.
- **Mod loader installers (Fabric/Forge/NeoForge/Quilt)** require network metadata/install flows and compatibility validation; not fully verifiable in this environment.

## Incremental delivery strategy (GitHub Actions verified)
### M2 (this PR): real foundation, no fake launch
- Expand terminal UI to all required sections with honest state.
- Implement real domain models + JSON persistence for instances (create/delete/duplicate/select/config metadata).
- Implement real Minecraft manifest client/parser (piston-meta) and SHA1 verification utility (tested).
- Implement Java runtime detector/compatibility model (real local checks; reports unavailable when absent).
- Implement auth state model + secure-storage interface scaffold (no fake logged-in account, no secrets).
- Implement renderer registry/planner with explicit "not installed/unverified" states.
- Add docs: architecture, blockers, license report, test notes.
- CI: unit tests + debug APK artifact.

### M3 (this PR): real install engine core
- `HttpFetcher` abstraction + `UrlConnectionFetcher` using Mojang/piston endpoints with timeouts and HTTP error handling.
- Real version manifest fetch/cache, version metadata fetch with SHA-1 check, asset index fetch with SHA-1 check.
- Rule-aware library planning (allow/disallow with OS/arch/version regex) and asset object URL planning.
- Download executor with atomic `.part` files, SHA-1 verification, skip-if-verified resume, cancellation, and failure reporting.
- JVM tests with a fake fetcher (fixture JSON, no network) for parser/rules/planner/verification/resume/failure paths.
- UI wiring: `install <version-id>` command fetches the manifest, resolves the version, downloads into the shared game root, verifies hashes, and only then marks the selected instance READY. Progress/errors are shown in the terminal. Real-device install runs are still pending.

### M4 (this PR): local content management
- Real per-instance mods/resourcepacks/shaderpacks scanning with `.disabled` toggle and delete operations.
- Terminal `content <type> <list|enable|disable|delete>` command; section views show real file state.
- Storage import UI and load-order editing are still NOT IMPLEMENTED.

### M5+: runtime/auth integration
- Bundle/provision Android-compatible Java runtime (artifact strategy + ABI checks).
- Microsoft OAuth device-code/PKCE flow (requires client ID config via secrets/properties, never committed).

### M5+: mod loaders
- Fabric/Quilt/Forge/NeoForge installers with compatibility matrix.

### M6+: renderer/input/launch (device-gated)
- Native surface + renderer bridge + input bridge + process launch/log/crash handling.
- Real-device test matrix required before any launch claim.
