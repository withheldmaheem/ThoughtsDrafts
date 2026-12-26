# ThoughtsDrafts

ThoughtsDrafts is a local-first Android notepad and personal workspace built with Kotlin and Jetpack Compose. Its visual direction is a paper-cutout zine / soft-neumorphism hybrid based on the five supplied mobile mockups.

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
- Android Keystore AES-GCM for vault encryption (implementation is a required security milestone before vault content is stored).
- Storage Access Framework for export and restore.

## Build

Open the repository in a current stable Android Studio and use JDK 17 or the JDK required by the selected Android Gradle Plugin. Build with:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

The Gradle wrapper should be generated from the installed Gradle distribution in the development environment and committed with its wrapper JAR.

## Implementation status

This branch is the initial project bootstrap: Gradle configuration, app manifest, Compose entry point, shared palette, and Room note/task persistence foundation. It is **not yet a production-complete application**. Remaining work includes the five fully interactive screens, FTS indexing, DataStore settings, AES-GCM vault + BiometricPrompt integration, SAF backup/restore, voice recording/playback, accessibility verification, and device/emulator test runs.
