# Android Library & Toolchain Upgrade Design

## Intent & Why

Upgrade the `qrwari` Android application to current stable build tooling and Jetpack/third-party libraries for maintainability, security, and Play Store readiness while preserving full compatibility with Android 14 (API 34) and older supported devices.

## Goals, Non-Goals, Anti-Goals

- **Goals:**
  - Upgrade Gradle and Android Gradle Plugin (AGP) to the latest stable 9.x pair using AGP 9's built-in Kotlin support.
  - Align Kotlin, the Compose Compiler plugin, and KSP to matching latest stable versions managed in the Gradle version catalog.
  - Upgrade AndroidX libraries (Compose BOM, Core, Activity, Lifecycle, Navigation, DataStore, Room 2.8.x) and migrate Coil from 2.7 to Coil 3.
  - Clean up redundant hardcoded Compose artifact versions so the Compose BOM is the single source of truth.
  - Preserve full Android 14 (API 34) runtime and API compatibility (`minSdk = 29`).
  - Verify clean debug and release builds, unit tests, and Android Lint checks.
- **Non-Goals:**
  - Migrating Room 2 to Room 3 (`androidx.room3` package rewrite).
  - Removing currently unused dependencies (such as ML Kit text recognition or unused catalog entries).
  - Refactoring app features, UI layouts, or navigation routes to type-safe serialization routes.
  - Bumping `versionCode` or `versionName` for a Play Store release.
- **Anti-Goals:**
  - Raising `minSdk` above 34 or breaking Android 14 runtime behavior (photo picker URI persistence, FileProvider sharing, Material dynamic colors).
  - Adding unnecessary Coil network dependencies (`coil-network-okhttp` / `ktor`) when the app only loads local `content://` bill image URIs.
  - Leaving `android.builtInKotlin=false` workarounds in `gradle.properties`.

## Constraints

- `minSdk` MUST remain `29` (Android 10), keeping Android 14 (API 34) and earlier devices supported.
- `targetSdk` remains `36` (avoiding unrelated Android 17 behavioral shifts), while `compileSdk` is raised to `37` (with minor API level if required by latest Compose BOM / Core AAR metadata).
- JDK toolchain MUST remain `17` (matching CI and AGP 9 minimum requirements).
- `app/build.gradle.kts` `versionCode = 3` and `versionName = "2.0.1"` MUST NOT change.
- Debug build, release build (with `isMinifyEnabled = true` / R8), unit tests (`testDebugUnitTest`), and Android Lint (`lintDebug`) MUST all pass cleanly.

## Approaches Considered

1. **Option 1 — Modernize toolchain + low-risk majors (Selected):**
   Upgrade to AGP 9.x + Gradle 9.x with built-in Kotlin and aligned KSP, update Compose BOM (removing duplicate pinned Compose versions), update all AndroidX libraries on the Room 2.8.x line, and migrate Coil 2.7 → Coil 3 (only one screen uses `AsyncImage` for local URIs).
   - *Trade-off:* Requires Android Studio 2025.2.3 (Otter) or newer, avoids Room 3's package-wide rewrite.
   - *Why selected:* Brings the project cleanly onto the current AGP 9 / Gradle 9 / Coil 3 ecosystem without unnecessary database migration churn.
2. **Option 2 — Drop-in updates on AGP 8:**
   Stay on AGP 8.13 / Gradle 8.13, fix the KSP mismatch, and update only AGP 8-compatible libraries.
   - *Trade-off:* Keeps older Android Studio compatibility, but stays behind on AGP 9, newer Core/Compose BOM requirements, and Coil 3.
3. **Option 3 — Full bleeding-edge majors:**
   Same as Option 1 plus migrating Room 2 → Room 3 (`androidx.room3`).
   - *Trade-off:* Unnecessary churn across all Room entities, DAOs, and database setup for a KMP-oriented rewrite this Android-only app does not need.

## Decided Implementation Choices

- Move to AGP 9.x built-in Kotlin: remove `org.jetbrains.kotlin.android` from `build.gradle.kts`, `app/build.gradle.kts`, and `gradle/libs.versions.toml`; keep `org.jetbrains.kotlin.plugin.compose` and top-level `kotlin { jvmToolchain(17) ... }` outside `android { }`.
- Move the KSP plugin declaration into `gradle/libs.versions.toml` and update it to the latest stable 2.3.x release compatible with AGP 9.
- Remove hardcoded `foundation`, `ui`, `animation`, and `compose-material` versions from `gradle/libs.versions.toml` and deduplicate `androidx-ui` / `compose-material-icons` so all Compose UI artifacts resolve from `androidx-compose-bom`.
- Migrate `io.coil-kt:coil-compose:2.7.0` to `io.coil-kt.coil3:coil-compose:3.x` without network fetcher artifacts, and update `BillImagePager.kt` to import `coil3.compose.AsyncImage`.
- Keep CI (`.github/workflows/android-ci.yml`) aligned with JDK 17 and verify the CI commands (`assembleDebug`, `testDebugUnitTest`, `lintDebug`) plus `assembleRelease`.

## Left to the Builder

- Pin exact latest stable patch versions confirmed to resolve on Google Maven / Maven Central during Gradle sync (including checking exact `compileSdk` minor level requirement of the resolved Compose BOM and `core-ktx` artifacts).
- Fix any Kotlin/Compose/Room compiler errors, deprecation removals, or R8/Lint issues surfaced by the upgraded toolchain or libraries, ensuring zero `NewApi` or Android 14 compatibility regressions.
