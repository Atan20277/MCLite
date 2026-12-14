# MCLite

MCLite is a lightweight Minecraft Java launcher project for Android, focused on a modular architecture and a hybrid terminal-style GUI.

## Status (M4 foundation)

| Area | State |
| --- | --- |
| Terminal dashboard, navigation, command center, persistent settings | Implemented (M0–M1.1) |
| Local instance repository (JSON create/delete/duplicate/select) | Implemented (M2) |
| Minecraft install engine (manifest/metadata/assets, SHA-1, resume) + `install <version>` command | Implemented (M3/M3.1); real network/device run not yet validated |
| Java runtime / auth / launch preflight diagnostics | Implemented as honest status models (M2) |
| Per-instance mods/resource packs/shader packs file management | Implemented (M4); storage import/load-order NOT IMPLEMENTED |
| Authenticated Microsoft account flow | NOT IMPLEMENTED (requires real OAuth app registration) |
| Minecraft version/client/asset download engine | Implemented in code; real device/network verification pending |
| Real Minecraft Java launch on Android | NOT IMPLEMENTED |
| Renderer integration, mod loaders, controls, extensions | NOT IMPLEMENTED |

**No fake launch success, fake auth, fake version list, or fake renderer status is reported.** See [docs/IMPLEMENTATION_PLAN.md](docs/IMPLEMENTATION_PLAN.md) and [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the repo-grounded plan and current boundaries.

## Build Policy
- GitHub repository is the source of truth.
- Build/test verification is done via **GitHub Actions only**.
- Do not use Termux as a development/build/test environment.
- Do not report a verified APK without a successful GitHub Actions run and downloadable artifact.
- GitHub Actions proves compilation/tests only; a real-device test is required before any launch claim.

## Project Config
- Application ID: `com.atan.mclite`
- App name: `MCLite`
- Min SDK: `26`
- Target/Compile SDK: `35`
- JDK: `21` (CI)
- AGP: `8.7.3`
- Kotlin: `2.0.21`
- Gradle: `8.9` (wrapper)

## Architecture
Core packages are added only with real implementation:
- `app/` — Android UI entry (`MainActivity`, ViewBinding, terminal sections)
- `core/model` — app sections, instance config, renderer modes
- `core/instance` — JSON local instance repository with isolated per-instance dirs
- `core/minecraft` — manifest parser + hash verification (no built-in fake version list)
- `core/runtime` — Android ART vs provisioned Java runtime status
- `core/auth` — local auth state; real OAuth configuration required
- `core/launch` — preflight validation that explicitly blocks while launch is absent
- `core/command`, `core/settings`, `core/dashboard` — command processing, persistence, real status fields

## CI
Workflow: `.github/workflows/android-ci.yml`
- Runs unit tests (`testDebugUnitTest`)
- Builds debug APK (`assembleDebug`)
- Uploads `MCLite-debug.apk` artifact with SHA-256 checksum

## Known blockers to full production
- Real Minecraft Java launch requires an Android-compatible Java runtime, native graphics/input bridges, asset/library installation, and real-device verification.
- Microsoft authentication requires a registered OAuth client; no client ID or redirect policy is committed.
- Renderer binaries require per-ABI packaging, license review, and GPU/device compatibility testing.
- Mod-loader installers require upstream metadata flows and compatibility validation.

## Docs
- [Implementation plan](docs/IMPLEMENTATION_PLAN.md)
- [Architecture](docs/ARCHITECTURE.md)
- [License report](docs/LICENSE_REPORT.md)
- [Test plan](docs/TEST_PLAN.md)

## License
MIT (see `LICENSE`).
