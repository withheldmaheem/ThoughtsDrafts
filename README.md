# ThoughtsDrafts

ThoughtsDrafts is a local-first Android notes and personal-workspace app built with Kotlin, Jetpack Compose, Room and DataStore. Its visual direction is a Paper Cutout Zine / Neumorphism hybrid.

## Product principles

- Offline-first storage; no account or network requirement.
- Five destinations: Home, To-Do, Create, Project and Settings.
- Light, Paper and AMOLED appearance modes.
- Room-backed notes and tasks, FTS4 search, a separate encrypted Vault with an unlock-only note list, local voice memos, and user-controlled backups.
- Ordinary backups include notes and tasks only; Vault ciphertext is intentionally excluded. Vault note plaintext is shown only while the session is unlocked and the decrypted list is cleared on lock/background.
- No production deployment or automatic publishing from this repository.

## Architecture and security boundaries

- Single-activity Jetpack Compose UI.
- Room v2 with a Unicode-aware FTS4 index over non-archived, non-Vault notes.
- DataStore for user preferences.
- Android Keystore AES-256-GCM for Vault payload encryption; the Vault table stores ciphertext only and is excluded from FTS and ordinary backups.
- BiometricPrompt gates the in-app Vault session; ProcessLifecycleOwner locks the session when the app moves to the background. The Keystore key is not configured as a per-use biometric-authenticated key.
- Storage Access Framework for JSON, Markdown and ZIP backup export/restore. ZIP restore enforces a 16 MiB per-entry and 24 MiB total uncompressed limit.
- App-private AAC/MPEG-4 .m4a voice memos use MediaRecorder/MediaPlayer and require runtime microphone permission. Attaching saved memos to specific notes is a future Room schema v3 follow-up.

## Android application identity

- Display name: **ThoughtsDrafts**
- Package / application ID: com.marufallammahim.thoughtsdrafts
- Minimum SDK: 26
- Compile / target SDK: 36

## Build and verification

Use JDK 17 and the committed Gradle 9.6.0 Wrapper. Run:

    ./gradlew --version
    ./gradlew :app:assembleDebug
    ./gradlew :app:testDebugUnitTest
    ./gradlew :app:lintDebug
    ./gradlew :app:assembleRelease

On Windows, use gradlew.bat with the same tasks. The wrapper pins the official Gradle 9.6.0 binary distribution and its published SHA-256 checksum. The Gradle setup action in CI validates the Wrapper JAR.

## Current implementation status

The feature branch now contains the local-first Room/FTS4 data layer, repository-backed note/task flows, persisted theme/preferences, backup/restore adapters, voice memo adapters/controller, and biometric-gated Vault session/repository. CI verifies JVM unit tests, Android instrumentation-source compilation, lint and release assembly. Instrumentation-source compilation is not a substitute for executing tests on an Android runtime.

## Real-device / emulator QA still required

- **NotesDatabaseMigrationTest:** execute the Room v1→v2 migration, FTS trigger and fail-closed legacy-Vault cases on an emulator/device.
- **BiometricPrompt:** test successful authentication, cancellation, lockout, unavailable biometrics and lifecycle auto-lock on supported hardware/API levels.
- **FLAG_SECURE:** verify screenshots, app-switcher previews and screen-capture behavior on device.
- **SAF:** exercise document creation/opening, provider cancellation, permissions, malformed files and large restore behavior against real document providers.
- **Microphone/audio:** grant/deny RECORD_AUDIO, record, stop, play, interrupt and background the app; confirm output files and resource cleanup on real hardware.
- **Vault UI/security:** verify add/view/delete while unlocked, confirm the decrypted list and editor draft clear immediately on manual lock and background auto-lock, and test corrupt ciphertext handling.
- **Visual/accessibility:** compare Light, Paper and AMOLED screenshots; test font scaling, contrast, touch targets and TalkBack.

Release assembly is unsigned and does not constitute a signed/store-ready release. No physical-device test is claimed here.