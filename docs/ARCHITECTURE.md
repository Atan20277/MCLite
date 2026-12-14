# MCLite Architecture (M2 foundation)

## Principles
- Native Android UI (Views + ViewBinding), event-driven, no continuous polling.
- GitHub Actions is the only build/test verification path.
- Honest status reporting: no fake version lists, auth, renderer, or launch success.
- Single app module until a module has real responsibilities beyond UI glue.

## Layers
- UI (`MainActivity`, adapters): dashboard, sections, command center, settings.
- Domain/model (`core/model`): app sections, instance config, renderer modes, console lines.
- Instance repository (`core/instance`): JSON-backed local instance CRUD and isolation roots under `filesDir/instances/<id>`.
- Minecraft (`core/minecraft`): manifest/version-metadata/asset-index parsers, rule-aware install planner, hash-verifying download executor, and install service using real piston endpoints.
- Network (`core/network`): `HttpFetcher` abstraction with `UrlConnectionFetcher` implementation; tests inject a fake fetcher.
- Content (`core/content`): real per-instance file listing and enable/disable/delete for mods, resource packs, and shader packs.
- UI install flow: `install <version>` runs on a background thread, reports progress/errors, and updates instance state only after SHA-1 verification succeeds.
- Runtime (`core/runtime`): detects Android ART vs provisioned runtime with explicit compatibility truth.
- Auth (`core/auth`): local auth state model; requires external OAuth client registration; no fake accounts.
- Launch (`core/launch`): preflight validation that explicitly fails while implementation is absent.
- Settings (`core/settings`): SharedPreferences persistence.

## Build config
- AGP 8.7.3, Kotlin 2.0.21, Gradle 8.9 wrapper, JDK 21 (CI), minSdk 26, target/compile 35.

## Known blockers to full production
- Real Minecraft Java launch requires Android-compatible Java runtime packaging + native graphics/input bridges + device verification.
- Production auth requires Microsoft OAuth client registration details; none are present.
- Renderer native binaries require ABI/GPU/license verification per integration.
- Mod loader installers require upstream metadata flows and compatibility validation.
