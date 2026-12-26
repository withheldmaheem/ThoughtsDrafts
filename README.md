# Thoughts Drafts

Thoughts Drafts is a local-first Android notepad and personal workspace built with Kotlin and Jetpack Compose. Its visual direction is a paper-cutout zine / soft-neumorphism hybrid based on the five supplied mobile mockups.

## Product principles

- Offline-first storage; no account or network requirement.
- Five fixed destinations: Home, To-Do, Create, Project, Settings.
- Light, Paper and AMOLED appearance modes.
- Notes, tasks, projects, encrypted vault, voice memos and user-controlled exports.
- No production deployment or automatic publishing from this repository.

## Design tokens

The initial palette is centralized in `ui/theme/Palette.kt`. Values are approximations sampled from the supplied references and should be validated against screenshot-based visual regression tests.

## Architecture

- Single-activity Jetpack Compose UI.
- Room for local persistence.
- DataStore for preferences.
- Android Keystore AES-256-GCM encryption primitive is present; vault persistence must call it before any vault payload is written.
- Storage Access Framework for export and restore.

## Android application identity

- Display name: **Thoughts Drafts**
- Package / application ID: `com.marufallammahim.thoughtsdrafts`

## Build

Open the repository in a current stable Android Studio and use JDK 17 or the JDK required by the selected Android Gradle Plugin. Build with:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

The Gradle wrapper should be generated from the installed Gradle distribution in the development environment and committed with its wrapper JAR.

## Implementation status

This branch is an initial implementation bootstrap: Android/Compose build configuration, manifest, five-screen visual prototype, shared palette, Room note/task entities and DAO, DataStore preference model, AES-256-GCM Keystore primitive, CI workflow, and an instrumentation test for encryption/tamper detection. It is **not yet a production-complete application**. The visible screens still use sample in-memory content; persistence is not wired to the UI. Remaining work includes repository/ViewModel integration, real CRUD and FTS4 indexing, persisted theme/settings, biometric-gated vault flow and encrypted-at-rest vault persistence, SAF export/restore, real audio recording/playback, robust backup format/versioning, accessibility and contrast audits, screenshot regression tests, and successful CI/device builds.
