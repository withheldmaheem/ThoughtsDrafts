# ThoughtsDrafts

ThoughtsDrafts is an offline-first Android notes and personal-workspace app built with Kotlin, Jetpack Compose, Room and DataStore. Its visual direction is a Paper Cutout Zine / Neumorphism hybrid.

## Product principles

- Local-first and usable offline; no account or network requirement.
- Five destinations: Home, To-Do, Transaction, Project and Settings.
- Full-screen note Reader with distinct View and Edit modes, checklist interaction, formatting, undo/redo and local reminders.
- Offline Income/Expense ledger with monthly balance summaries, quick-add flow and integer minor-unit storage.
- Quick-create Text, List and Audio actions.
- Light, Paper and AMOLED themes, global font scaling, Comfortable/Compact layout, Grid/List view and configurable currency symbol.
- Room-backed notes, tasks, projects, transactions, FTS4 search and note-linked local voice memos.
- No production deployment or automatic publishing from this repository.

## Architecture and security boundaries

- Single-activity Jetpack Compose UI with a dedicated V3 application shell.
- Room database schema version **5**. Historical Room schema snapshots 1.json–5.json are checked in under `app/schemas/`.
- Room FTS4 uses the Unicode-aware tokenizer and indexes note text plus tags; Vault records are not part of the FTS source.
- DataStore stores appearance, layout, currency and behavior preferences.
- Android Keystore AES-256-GCM protects Vault ciphertext. `VaultNotePayload.kt` provides the versioned v1 title/body/tags envelope; legacy body-only plaintext Vault entries remain readable.
- VaultCrypto and its Keystore key compatibility contract remain separate from Vault payload serialization.
- Vault payload v1 does not contain voice memo audio. Hiding a note with attached voice memos warns that audio files will be permanently deleted when the plaintext note is removed.
- Local reminders use AlarmManager and a non-exported reminder-delivery receiver. `ReminderBootReceiver` restores active future reminders after reboot, app replacement and exact-alarm permission grants. API 26–30 schedule exact alarms; Android 12+ uses exact alarms when special access is granted and an inexact fallback otherwise. Request-code mappings are persisted in app-private SharedPreferences. The in-app exact-alarm access prompt is still part of audit remediation.
- BackupCodec supports JSON, Markdown and ZIP backups, including notes, tasks, projects and transactions. Optional passphrase encryption uses the existing authenticated backup envelope. Vault ciphertext and voice memo audio files are intentionally excluded from ordinary backups.
- BiometricPrompt gates the in-app Vault session; ProcessLifecycleOwner locks the session according to the configured auto-lock policy.
- App-private AAC/MPEG-4 .m4a voice memos use MediaRecorder/MediaPlayer and require runtime microphone permission.

## Android application identity

- Display name: **ThoughtsDrafts**
- Package / application ID: `com.marufallammahim.thoughtsdrafts`
- Minimum SDK: 26
- Compile / target SDK: 36

## Build and verification

Use JDK 17 and the committed Gradle 9.6.0 Wrapper. Run:

    ./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug
    ./gradlew :app:assembleRelease

On Windows, use gradlew.bat with the same tasks. The wrapper pins the official Gradle 9.6.0 binary distribution and its published SHA-256 checksum.

## Current branch status

- The v3 Reader/Editor implementation and the v4 editor UX normalization work recorded in this repository's ledgers are present in main.
- Current audit-remediation branch: feat/ui-ux-and-audit-fixes, created directly from main commit 0d03b75775ca927c3b05aee1e29bed4e4c9594c1.
- This branch contains follow-up privacy, data-integrity, voice-memo reliability, Home search and Paper-Zine UI work. It must not be merged until its CI and review gates pass and the repository owner approves.
- main, feat/v3-reader-editor-transactions and feat/v4-editor-ux-normalize are not modified by this branch's commits.
- Room schema snapshots 1.json–5.json, BackupCodec.kt and VaultCrypto.kt remain protected contracts.

## Real-device / emulator QA still required

- Execute Room migration and database instrumentation tests on an emulator/device; Android-test source compilation is not runtime execution.
- Verify reminder reboot recovery, notification permission grant/denial, alarm delivery and cancellation across supported API levels.
- Test biometric authentication, cancellation, lockout, unavailable biometrics and lifecycle auto-lock on supported hardware.
- Verify SAF import/export and encrypted backup restore with real document providers.
- Test recording, playback, interruption, attachment deletion and Vault hide behavior on physical hardware.
- Compare Light, Paper and AMOLED screenshots; test large font scales, touch targets, TalkBack and accessibility semantics.
- Evaluate R8 minification/resource shrinking separately before enabling it for Release. Current status: isMinifyEnabled = false and isShrinkResources = false; keep-rule validation has not been completed.

Release assembly is unsigned unless release-signing credentials are configured; successful assembly does not constitute a signed/store-ready release.


## Motion and interaction

The v3 implementation merged into main includes the shared Compose motion system for navigation, Home/search/Undo, note cards, reader/editor transitions, paper colors, checklists, voice memos, reminders, transactions, To-Do, projects, archive and settings. Theme tokens interpolate across Light/Paper/AMOLED. Motion uses standard Compose animation APIs and shared timings/springs; Vault lock and hidePreviews redaction remain immediate.

Persistence/security boundaries remain unchanged: Room v5 and schema snapshots `1.json`–`5.json`, BackupCodec and VaultCrypto contracts are preserved.

## Current implementation verification

- Motion implementation and the five root documentation updates are committed on `feat/v3-reader-editor-transactions`.
- The official Compose animation documentation and the project's Compose BOM `2026.06.00` were checked.
- Fresh build verification is pending. The following have not yet been run for the current branch head in this environment:
  - `./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug`
  - `./gradlew :app:assembleRelease`
- Instrumentation execution, Animator duration scale 0, Vault lifecycle, reminder delivery, TalkBack and theme visual regression still require emulator/physical-device QA.
- This historical v3 implementation phase did not merge or deploy. The v3 and v4 implementation work was subsequently merged into main; production deployment remains a separate owner-approved action.


## v4 editor and offline capture updates

The isolated \`feat/v4-editor-ux-normalize\` branch adds a more focused Paper-Zine editor: a bottom floating dock, permission-aware voice capture, autosave, Markdown reading preview, interactive checklist grouping, and a 20-background / 8-text note palette. Color selections use the existing \`paperColorKey\` field as \`BG_KEY|TEXT_KEY\`; legacy color keys remain supported and no Room schema migration is introduced.

Home now restores the torn-paper brand header, cleans Markdown from card previews, supports grid/list and sort preferences, remembers/clears recent searches, highlights matches, and lets tag chips launch a matching Home search. Offline templates, a calendar diary, a quick-capture widget, and a selectable sticky-note widget are also included. The sticky widget reads only regular notes and never queries Vault storage.

See \`TASK_CHECKLIST.md\` for implementation boundaries, unfinished UX items, Gradle verification, and manual device checks. The v4 implementation was subsequently merged into main; this paragraph documents its original feature-branch stage. 


### v4 follow-up
Home supports long-press multi-select with batch pin/color/project/archive/delete actions and Undo, plus guarded swipe actions in List and Transaction views. Editor typing colors/cursors follow the selected paper palette, sticky widgets clean up deleted instances, and Projects provides a Calendar Diary shortcut. Release shrinking remains disabled pending complete R8 keep-rule validation.


## Audit-remediation branch verification

- Debug CI runs JVM tests, Android-test source compilation, lint and Debug APK assembly; Release assembly runs separately after Debug KSP.
- Android-test source compilation is not instrumentation execution. Physical-device/emulator checks for voice recording, playback, audio focus, waveform motion, widgets, reminders, Room migrations, Vault lock timing, Animator scale 0, TalkBack and font scaling remain pending until actually performed.
- Debug APK artifact upload is enabled for feat/ui-ux-and-audit-fixes pushes. Release signing remains optional; a successful unsigned Release assembly is not store-ready.


## Implementation status — 2026-12-31

The active stability/editor work is being developed on `fix/v5-master-stability-editor-ux`; `main` remains the protected baseline. The current implementation includes a versioned rich-note document codec and plain-text preview conversion, FTS search with LIKE fallback, cancellation-safe active/archived note flow recovery, local bounded diagnostics, inline voice memo recording/playback, and the existing encrypted Vault repository.

**Not yet complete or device-verified:** the full WYSIWYG editing toolbar/history and IME edge cases, a dedicated full-screen Vault list/editor, the complete inline recording waveform/pill interaction, all root-documentation audit details, final all-green CI, and Xiaomi/MIUI physical-device QA. The Vault must not be described as a full-screen private editor until that screen is implemented. No Mind map, Image/Gallery, or Doodle feature is included.

Room remains at database version 5. The checked-in schema snapshots, `data/BackupCodec.kt`, and `security/VaultCrypto.kt` are protected from edits in this workstream.

### Vault screen update

The Settings Vault entry now opens a dedicated full-screen encrypted-note list with search, create, edit, delete confirmation, lock, and back navigation. New/edited content is submitted through the existing `VaultRepository` encryption path. Existing rich-body payloads are preserved when editing only title/tags. The full-screen editor currently provides a plain-text body field; full rich selection/typing-style editing in the Vault is still pending.

### Rich editor and private editor progress

The note editor now supports persistent cursor-anchored formatting for bold, italic, underline, highlight, and accent color, selection formatting, undo/redo, and checklist continuation/backspace recovery. Formatting markers are transformed away in the editor/reader and stripped from share text and plain-text counts. The full-screen Vault editor reuses the same formatting, checklist, and history behavior while saving through the encrypted Vault repository. Bengali/IME behavior is guarded in code but still requires real-device verification.


## Live diagnostics and loading states

The Diagnostics panel is backed by a bounded 500-entry in-memory ring buffer and a StateFlow snapshot, so new events update the Settings UI without polling. A serialized IO writer batches ordinary events at 500 ms intervals and immediately schedules critical error/crash and lifecycle flushes. The log is capped at 500 entries / approximately 512 KB and uses a synced temporary file followed by replacement; the UI distinguishes pending writes, the last successful persistence time, and write errors.

Diagnostics use allowlisted screen/action identifiers, counts, durations, system/device metrics, and exception stack traces. They do not record note titles or bodies, search text, passwords, backup passphrases, filenames, SAF URIs, or Vault plaintext/ciphertext. Available measurements include action latency and slow-action flags, throttled frame jank, cold-start milestones, database/search counts, memory/storage, lifecycle/IME/system state, voice recording and playback timing, and backup format/count/size metrics.

Shared SkeletonBlock / SkeletonRows primitives provide a lightweight alpha pulse and become static when the system animator scale is disabled. Home, task/project, transaction, Calendar, Vault, and existing-note editor loading paths use skeleton placeholders rather than a blank spinner screen.


## Audit remediation status (2027-01-02)

Active remediation branch: `audit/full-codebase-remediation`. This branch is not release-verified until its Android CI workflow is green. Recent fixes preserve archived-note state during edits, redact exception messages from diagnostics, gate biometric-lock disable on Vault unlock, move auto-lock observation to Application/ProcessLifecycleOwner with elapsed-realtime validation, restore reminders after boot/app replacement/exact-alarm grants, and normalize blank note titles only in exported snapshots. See `BUG_FIX_LOG.md` and `TASK_CHECKLIST.md` for item-level status. The protected Room schema snapshots 1–5, Room database version 5, BackupCodec and VaultCrypto contracts remain unchanged.