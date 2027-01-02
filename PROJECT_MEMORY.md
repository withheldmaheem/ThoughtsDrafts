# ThoughtsDrafts — Project Memory

Last updated: 2026-12-29
Repository: withheldmaheem/ThoughtsDrafts (fork of marufallammahim/ThoughtsDrafts)
Codename: MindVaultArchive
Application ID / namespace: com.marufallammahim.thoughtsdrafts
Display name: ThoughtsDrafts (manifest and launcher label now match).

## Historical v3 implementation state — pre-merge notes (superseded)

- At the time of this implementation pass, the active branch was feat/v3-reader-editor-transactions. Its v3 work was subsequently merged into main. Current follow-up work is isolated on feat/ui-ux-and-audit-fixes.
- Product surface: Home, To-Do, Transaction, Project and Settings; full-screen View/Edit note reader; quick-create FAB; offline Income/Expense ledger; local reminders; Font Size/Layout/Grid-List/Currency preferences.
- Room database version: **5**. Checked-in schema history is complete at `app/schemas/com.marufallammahim.thoughtsdrafts.data.NotesDatabase/{1,2,3,4,5}.json`. Room v5 includes FTS4 tag indexing; historical schema snapshots must remain intact.
- Vault payload: `security/VaultNotePayload.kt` defines the v1 title/body/tags envelope. Legacy body-only plaintext Vault records remain decodable. `VaultCrypto` remains the AES-256-GCM/Android Keystore boundary; ciphertext and key compatibility are unchanged.
- Reminder reboot handling: `media/ReminderScheduler.kt` contains `ReminderBootReceiver`, which reloads future non-archived reminders after `BOOT_COMPLETED`. Stable PendingIntent request-code mappings are persisted in app-private `SharedPreferences`.
- The obsolete `ui/ThoughtsDraftsApp.kt` legacy screen was removed after source-reference checks; `ThoughtsDraftsAppV3.kt` is the active shell.
- Ordinary JSON/Markdown/ZIP backups include notes, tasks, projects and transactions through `BackupCodec`. Vault ciphertext and voice memo audio are excluded. Vault hide encrypts title/body/tags only; attached audio is not included and is deleted with the source note, so the reader confirmation must warn before that operation.
- v3 baseline CI run **#300 / 52403198158** passed Debug assembly, JVM unit tests, Android-test source compilation, lint, Release assembly and Room schema artifact upload at commit `54febae6b3636c7f7cbc9c038544ca33bdfe9dbd`.
- Current follow-up patch (2026-12-29): hide pending-delete notes from Home/Project/recent feeds and guard opening; encode new and edited Settings Vault records with the same v1 envelope; warn about permanently removed attached voice memo audio. These source changes passed CI run #356 (52411568017); physical-device Undo/Vault confirmation QA remains pending.
- Remaining device/release work: execute instrumentation and reboot/notification flows on emulator or hardware; perform TalkBack and theme/font-scale QA; evaluate R8/resource shrinking; consider TransactionRepository extraction and further UI decomposition. Source compilation alone does not complete these checks.

## Source of truth
This file, the companion root ledgers, and README.md are the durable project record. Update all four after each feature completion, branch event, bug fix, or requirement change. Never mark work verified without an actual passing result.

## Architecture snapshot (observed on active branch)
- Android application using Kotlin, Jetpack Compose, Material 3, Room, DataStore, Coroutines and AndroidX Biometric.
- Package root: app/src/main/java/com/marufallammahim/thoughtsdrafts (actual module tree inspected).
- Observed files: MainActivity.kt; data/NoteEntity.kt, NotesDatabase.kt, NotesRepository.kt, UserPreferences.kt; security/VaultCrypto.kt; ui/ThoughtsDraftsApp.kt, NotesViewModel.kt, components/NeumorphicModifiers.kt, theme/Palette.kt, Shape.kt, Theme.kt, Type.kt.
- One instrumentation test observed: app/src/androidTest/java/com/marufallammahim/thoughtsdrafts/security/VaultCryptoTest.kt. The module tree has data/NoteEntity.kt, data/NotesDatabase.kt, data/NotesRepository.kt (not a data/local subpackage).
- Gradle wrapper files were not present in the observed recursive branch tree. CI currently provisions Gradle directly.
- CI setup: JDK 17, Android platform platforms;android-36, build-tools 36.0.0 and Gradle 9.6.0. Baseline `:app:assembleDebug` and existing `:app:testDebugUnitTest` passed in run 52018031376.
- Version catalog declares AGP 9.4.0, Kotlin 2.5.0, KSP 2.3.15, Compose BOM 2026.06.00, Core KTX 1.17.0, Activity Compose 1.13.0, Lifecycle 2.10.0, Navigation Compose 2.9.7, Room 2.8.5, DataStore 1.3.0, Biometric 1.1.0, Coroutines 1.11.0, JUnit 4.13.2, AndroidX JUnit 1.3.0. Baseline dependency resolution and compilation verified in run 52018031376, including biometric 1.1.0. New coroutine-test dependency and new JVM tests await current batch CI.

## Locked UI and technical requirements
1. All five screens share this exact top-to-bottom order: ThoughtsDrafts torn-paper strip → recessed Search notes... → horizontal Category chips → ultra-compact high-density content → slim five-tab bottom bar: Home | To-Do | Create (+) | Project | Settings.
2. No duplicate controls: no extra FAB +, no header search icon, no duplicate search.
3. Style: Paper Cutout Zine + Neumorphism.
4. Themes: Light / Paper / AMOLED. AMOLED uses #000000 background and visible 1.dp borders; do not rely on invisible shadows.
5. Search uses official Room @Fts4(contentEntity = NoteEntity::class), not custom SQLite FTS5.
6. Sanitize search input so malformed FTS syntax/operators cannot crash search.
7. Encrypted Vault notes must never be indexed in FTS4.
8. Keep Entity ↔ DAO ↔ FTS4 ↔ Repository ↔ ViewModel ↔ UI ↔ Tests synchronized.
9. Inject IO dispatchers for testability. Isolate Android-only Keystore, BiometricPrompt, MediaRecorder and ContentResolver/SAF APIs behind interfaces for JVM tests.
10. No fake/sample production content, fabricated counts, empty handlers, TODO stubs, silent catches, ignored tests or unsupported verification claims.

## Live status snapshot
- Historical note: this pass was performed on feat/v3-reader-editor-transactions before its merge to main. Current audit remediation is on feat/ui-ux-and-audit-fixes.
- Baseline source/dependency commit: f3538184726f4c8b24d2765c99540d58b62265dc. Schema preflight commit: 22fa23c3f9e1070bc4bb760a0a85e207934e7677. Pure-Kotlin batch commit: 880d1172d36e26bcb3e4bc6cc06120fafc9744b2 (corrected head pending CI).
- Latest API 36.1 platform adjustment commit base: 6bae7ff9b55cdff824dba4870e530f0a46f8c3be; its earlier parent: d065efc18019663e72dfe7322f6b450f18137a0a.
- Done & verified: Android SDK/Gradle setup, biometric 1.1.0 resolution, baseline debug assembly and baseline JVM tests passed in Actions run 52018031376.
- Slice 1 database batch is green on CI runs 52020302151 and 52020296588 at commit 1efa74e9227297b932df717e249128ea5245a747. The generated v2 schema artifact was downloaded and inspected; 2.json is included in the current atomic batch. Android instrumentation sources compiled; migration tests still require emulator/device execution.
- Previous Kotlin blocker: unresolved Briefcase icon was replaced with Folder in commit ea792c3. Subsequent CI run 52015013723 failed at checkDebugAarMetadata because biometric 1.4.0 requires API 36.1 while workflow installs API 36. The attempted biometric 1.3.0 pin failed in CI run 52015609348 because the artifact could not be resolved from Google Maven or Maven Central. Changed to biometric 1.1.0 in commit f353818; baseline compile and existing unit tests passed in run 52018031376.
- Still pending: complete UI/data integration, backup/restore, voice memo, biometric Vault lifecycle, screenshot regression tests and full instrumentation execution. Slice 1 source is committed; CI/device verification is pending.
- Batch 2 is now committed in the current atomic push: MainActivity observes DataStore UserPreferences, applies Light/Paper/AMOLED and FLAG_SECURE, UI uses repository-backed notes/tasks, sample data and empty handlers are removed, and branding/icons are corrected. CI verification pending.

## Historical CI failure — resolved baseline blocker
Workflow run 52013799058; job 160822057189.
Exact errors: ThoughtsDraftsApp.kt:27:47 and :318:66 unresolved Briefcase.
Root cause: icon symbol unavailable through the declared Material icons artifact. Fix applied in commit ea792c3c7f29bd6e55508aed287bfdf1b0b6d5a0 by replacing Briefcase with Folder. Baseline compilation passed in run 52018031376.


## Locked Vault storage decision (2026-12-27)
- Vault data belongs in a separate `vault_notes` table/entity storing ciphertext only; it must never be an FTS4 content/index source. Existing v1 inVault rows may contain plaintext, so migration must fail closed and preserve v1 intact until a separately approved recovery flow is available.
- `NoteEntity` is the non-Vault searchable content entity. For clean v1 databases with no inVault rows, migrate non-Vault notes and create an empty vault table. If any legacy inVault rows exist, abort transaction without modifying v1; do not assume title/body are ciphertext.
- Decision recorded in DECISIONS.md; implementation and migration tests are recorded in the Slice 1 implementation section below.


## Batch workflow update (2026-12-27)
- Agreed execution model: one cohesive vertical batch, one atomic Git commit/push, then one CI run. Avoid docs-only/micro-patch pushes that repeatedly cancel CI.
- Safety prerequisite: current v1 Room schema JSON is absent from git. Preflight run 52018031376 passed baseline compile/tests and biometric 1.1.0 resolution but returned no artifact because the glob did not capture nested output. Current workflow uses `app/schemas/`.
- Pure Kotlin sanitizer/dispatcher foundations are committed. The v1 schema artifact has now been inspected and Slice 1 FTS4/Vault migration code and tests are committed; CI verification remains pending.

## Slice 1 pure Kotlin batch (2026-12-27)
- Added FtsQuerySanitizer with Unicode punctuation/symbol boundaries, quoted AND terms, final-token prefix matching and null for empty input. Added JUnit4 tests for Bengali, mixed scripts, FTS operators, quoting, punctuation-heavy identifiers and partial terms.
- Added DispatcherProvider and applied injected IO dispatching to repository flows and suspend writes. Added kotlinx-coroutines-test and fake-DAO JVM tests.
- Changed schema artifact upload path to app/schemas/. The previous preflight run 52018031376 passed baseline compilation/tests and verified biometric 1.1.0 but produced no artifact.
- New code and tests await CI verification. No local Gradle build was run.


## Slice 1 database implementation (2026-12-27)
- Committed the exact generated v1 schema from room-schemas-52018911267 at app/schemas/com.marufallammahim.thoughtsdrafts.data.NotesDatabase/1.json; identityHash 4b9e466d1f832ee186d9052044e5718e.
- Removed inVault from searchable NoteEntity; introduced ciphertext-only VaultNoteEntity/vault_notes and VaultDao. Vault is not an FTS source.
- Added NotesFtsEntity with Room @Fts4(contentEntity = NoteEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61); NotesDatabase v2 registers MIGRATION_1_2.
- Migration's first operation counts notes.inVault=1 and throws before any schema/data changes if count is nonzero. Clean migration rebuilds notes without inVault, creates empty vault_notes, leaves tasks untouched, installs Room-compatible FTS triggers and rebuilds the index.
- NotesRepository.searchNotes sanitizes FTS MATCH expressions; null tokens return flowOf(emptyList()) without a DAO call. NotesViewModel uses repository search flow. No LIKE fallback.
- Added JVM repository tests and Android instrumentation tests for clean migration, FTS indexing, Vault exclusion and legacy fail-closed preservation. CI compiles androidTest sources; instrumentation execution still requires an emulator/device.
- CI verification completed in runs 52020302151 and 52020296588; both passed app + JVM unit-test + Android instrumentation-source compilation and uploaded room-schemas artifacts. Instrumentation tests were not executed on an emulator. No local Gradle build was available.


## Batch 2 implementation record (2026-12-27)
- MainActivity collects UserPreferences with collectAsStateWithLifecycle, selects PaperTheme.LIGHT/PAPER/AMOLED and toggles WindowManager.LayoutParams.FLAG_SECURE from hidePreviews.
- Display label is ThoughtsDrafts in AndroidManifest. UI brand header uses ThoughtsDrafts.
- Replaced sample note/task/folder/settings content with Room-backed notes/tasks and data-derived category groups; removed all empty click handlers and empty clickable blocks from the main app source.
- Home note cards open the editor; create/save/delete actions call NotesViewModel; task completion persists through the repository. Settings persist theme, card tilt, density and hide-previews preferences. Unsupported biometric/haptics toggles were removed rather than left inert.
- Applied LocalThoughtsDraftsColors.current and selective softExtruded/softRecessed/tornPaperHeader modifiers. Create icon now uses Icons.AutoMirrored.Filled.NoteAdd.
- NotesViewModel opts into ExperimentalCoroutinesApi for flatMapLatest. FTS search excludes archived notes in SQL; migration instrumentation test now covers archived exclusion and FTS insert/update/delete triggers.
- Downloaded CI artifact room-schemas-52020302151 and inspected exact Room 2.8.5 2.json. Migration FTS createSql and all four contentSyncTriggers were aligned exactly with generated SQL. The exact generated 2.json is included at app/schemas/com.marufallammahim.thoughtsdrafts.data.NotesDatabase/2.json.
- Batch 2 and schema/migration alignment CI verification pending. No local Gradle execution; no emulator instrumentation execution claimed.


## Batch 2 final verification and Batch 3 implementation (2026-12-27)
- Batch 2 commit 4746f57e82d0407f750d2bab421b2b9b7196f8c8 passed GitHub Actions run 52022135345 (completed/success). Run artifact room-schemas-52022135345 is available (artifact id 17940943249). This supersedes earlier Batch 2 pending statements above.
- Batch 3 source work is being assembled on the same feature branch for one atomic push. Added versioned JSON backup codec, reversible Markdown export metadata, ZIP bundle, SAF ContentResolver adapter, validated restore snapshot, and Room transaction for merging notes/tasks. Vault records are deliberately excluded from ordinary backups; ciphertext is not exported as plaintext.
- Added Android MediaRecorder AAC/MPEG-4 .m4a adapter, runtime RECORD_AUDIO permission UI, actual maxAmplitude sampling state, MediaPlayer playback and controller tests.
- Added BiometricPrompt authentication on FragmentActivity, process-lifecycle auto-lock observer, VaultSession and a VaultRepository that encrypts before Room persistence and only decrypts after unlock. Vault entity remains ciphertext-only and is never in FTS.
- Added To-Do task creation with priority, editor Pin/Archive toggles, Project category navigation, and search-to-Home navigation. Replaced androidTest assets srcDir with directories.add and added lifecycle-process + JVM JSON test dependency.
- Batch 3 source verification and CI are pending until the atomic push. No local Gradle build or physical-device recording/biometric/SAF execution is available in this environment.


## Batch 3 CI diagnosis and correction (2026-12-27)
- Batch 3 commit 89eb8e7dbc016ffe49dbef4aa6bb48ddf5cf38a2 was built by Actions run 52023930779. Android debug assembly and Android instrumentation-source compilation passed; the JVM task ran 25 tests and reported one initialization failure in VaultRepositoryTest.
- Root cause: the two expression-bodied Kotlin @Test functions inferred a non-Unit return type from runBlocking/assertThrows. JUnit 4 requires public test methods returning void; this is a test declaration issue, not a VaultRepository production failure.
- Corrected both tests to block-bodied functions with no returned value. Correction is committed separately and awaits a fresh CI run.
- The run uploaded room-schemas-52023930779 (artifact id 17941449502). No emulator/device tests were executed; migration instrumentation, biometric, FLAG_SECURE, SAF and audio hardware behavior remain device-validation items.
- Batch 4 remains gated on a green correction CI run. Gradle Wrapper and ZIP resource limits are not yet implemented.

## Batch 4 final polish (2026-12-27)
- Batch 3 correction commit 5ee104a8d612e353f67667d26f5838bce279440e was reported green by the owner: run 52024797630 completed with BUILD SUCCESSFUL in 2m 39s, 56 tasks, JVM unit tests passing, androidTest sources compiled and room-schemas-52024797630.zip uploaded. The obsolete srcDir warning is gone.
- ZIP restore now bounds each decompressed member to 16 MiB and the entire archive to 24 MiB. It checks declared size before reading, counts actual streamed bytes (including unknown-size DEFLATED members), rejects unsupported/duplicate entries and never uses unbounded readBytes() on ZIP input.
- VoiceMemoController uses MutableStateFlow.update for every state mutation. Meter updates are conditional on recording still being active, so a late meter sample cannot restore recording state after stop.
- VaultCrypto.decrypt parameter is named ciphertext to match VaultCipher.
- Added official Gradle 9.6.0 wrapper scripts and wrapper JAR from the Gradle v9.6.0 source tag. Official published SHA-256 values: distribution gradle-9.6.0-bin.zip bbaeb2fef8710818cf0e261201dab964c572f92b942812df0c3620d62a529a01; wrapper JAR 497c8c2a7e5031f6aa847f88104aa80a93532ec32ee17bdb8d1d2f67a194a9c7. Wrapper configuration pins the distribution checksum; setup-gradle v4+ validates wrapper-JAR integrity in CI.
- CI now runs wrapper-based debug assembly, JVM tests, androidTest source compilation, lintDebug and unsigned assembleRelease. Device-only tests remain outstanding: NotesDatabaseMigrationTest, BiometricPrompt, FLAG_SECURE, SAF providers, microphone/MediaRecorder/MediaPlayer, and visual/accessibility QA.
- No local Gradle execution or physical-device/emulator execution was available during this edit. The single Batch 4 CI run is the verification gate; release assembly is unsigned, not store-ready.

## Batch 4 source-review correction
- Post-push review caught a Kotlin local-variable shadowing conflict after aligning VaultCrypto.decrypt's parameter name with VaultCipher. Renamed the local AES-GCM payload slice to encryptedBytes; the public parameter remains ciphertext. This corrective commit is part of the same final-polish verification gate.


## Expanded Batch 4 UI completion (2026-12-27)
- Added an unlock-only Vault notes panel in Settings, backed by VaultRepository: create, view and delete operations act on encrypted Room records. The repository exposes decrypted content only through an unlock-scoped flow; lock switches to an empty list, and a post-decryption session check prevents stale content emission after lock.
- Vault composer draft and transient message reset when the UI observes the locked state. Manual lock control complements ProcessLifecycleOwner background auto-lock.
- Brought existing Zine modifiers/tokens into use: subtle dot-grid canvas in Light/Paper only, masking tape on pinned cards outside AMOLED, category/project accents from mustard/teal/coral/vault tokens, and multi-accent live waveform bars.
- Voice memos remain app-private files and are not yet linked to a note row. Attaching memos to specific notes is intentionally deferred to a future Room schema v3 migration.
- Expanded UI and repository tests are committed; final CI is the verification gate. Device QA remains outstanding for migration instrumentation, BiometricPrompt, FLAG_SECURE, SAF, microphone/audio and actual lock/background UI behavior.

## UI smoothness pass (2026-12-27)
- MainActivity sets status-bar and navigation-bar icon appearance through WindowInsetsControllerCompat: dark icons for Light/Paper and light icons for AMOLED.
- Import format uses rememberSaveable so the selected Markdown/JSON/ZIP restore format survives activity recreation while the SAF picker is open. Destination, search query and category filter are saveable as well.
- The content viewport applies imePadding; the editor scrolls vertically with a bounded body-field height so Save note and VoiceMemoPanel remain reachable on compact screens. The To-Do input stays at the top of its reduced viewport.
- Note and Vault-note deletion require an AlertDialog confirmation. Device behavior and visual fit still require emulator/physical-device QA.
- Added the explicit Compose animation artifact for the 150 ms Crossfade. This batch awaits its single CI run; no local Gradle/device test is claimed.


## rememberSaveable import correction (2026-12-27)
- CI run 52027736762 failed at Kotlin compilation because rememberSaveable was imported from androidx.compose.runtime in MainActivity.kt and ThoughtsDraftsApp.kt. The API is in androidx.compose.runtime.saveable.
- Corrected both imports to androidx.compose.runtime.saveable.rememberSaveable. The downstream when/getValue/type-inference diagnostics appeared after the unresolved symbol and will be re-evaluated by the fresh CI run; no independent fix is applied without evidence.
- This correction commit updates all four root ledgers. Fresh CI is the verification gate; no local Gradle or device test is claimed.


## rememberSaveable dependency correction (2026-12-27)
- Source review confirmed the imports in MainActivity.kt and ThoughtsDraftsApp.kt already use androidx.compose.runtime.saveable.rememberSaveable. The actual unresolved-reference cause was the missing explicit runtime-saveable artifact, not the import package.
- Added the version-catalog alias for androidx.compose.runtime:runtime-saveable and declared implementation(libs.androidx.compose.runtime.saveable) in app/build.gradle.kts. The existing Compose BOM manages its version.
- Fresh CI is required to verify dependency resolution and re-evaluate the previous compiler diagnostics. No local Gradle build or device test is claimed.


## Main-only Debug APK artifact (2026-12-27)
- Added a Debug APK upload step after the build/test step. Its condition is exactly `github.event_name == 'push' && github.ref == 'refs/heads/main'`; PRs, feature-branch pushes and workflow-dispatch runs do not upload APK artifacts.
- Artifact name is `thoughtsdrafts-debug-apk-${{ github.run_id }}`, source is `app/build/outputs/apk/debug/*.apk`, missing APKs fail the step, retention is 30 days.
- Dependency fix commit `cab0f013e46c44cbf51e1357f9d4532eee8ced54` passed Android CI run `52029159613` (build, lint, JVM tests, androidTest source compilation and Room schema artifact upload). Instrumentation tests were compiled, not run on a device/emulator.
- Workflow change is on the feature branch and must pass its own CI before PR merge. Main-only APK is produced only by a successful push run on `main` after merge.


## v2.0 Batch A — calm tactile motion (2026-12-27)
- Created `feat/v2-motion-and-checklist-complete` from `main` commit `74b05becccbea9ad93508688978d42ad766c7f29`.
- Batch A adds reusable `ui/components/MotionSpecs.kt` and integrates press-scale/haptic feedback (respecting `AppPreferences.haptics`), chip selection pop, fade/slide destination transitions, lazy item placement animation, task completion opacity/strike, navigation icon pop/indicator, and animated Vault reveal. These changes are committed together with all four root ledgers.
- Remaining motion details are explicitly pending in TASK_CHECKLIST.md; no claim of full tactile animation completion or CI verification until the single Batch A run finishes. Physical-device behavior remains unverified.
- Android CI push trigger now includes this feature branch. Debug APK upload condition remains exactly `github.event_name == 'push' && github.ref == 'refs/heads/main'` and is therefore excluded from this branch and PR events.


## Batch A compile correction (2026-12-27)
- CI run `52032587737` failed in Kotlin compilation because `androidx.compose.foundation.lazy.animateItem` and `androidx.compose.foundation.lazy.grid.animateItem` were imported as top-level functions. In this Compose API the `animateItem()` extension is supplied by the implicit lazy item scope, so explicit imports are invalid and were removed.
- The first run's schema artifact uploaded, but build/lint/tests did not complete successfully. A fresh CI run against the correction commit is required. No Batch A green status is claimed.


## Phase 0 blocker correction (2026-12-27)
- Main baseline: 74b05becccbea9ad93508688978d42ad766c7f29.
- Created blocker branch fix/v1.0-backup-import-limit from main before further v2 work.
- BackupService.import() previously used unbounded InputStream.readBytes(); it now enforces a 24 MiB hard cap for every format using fixed-size streaming reads before decoding.
- Added a JVM test using oversized non-ZIP JSON input to verify the cap before decoder invocation.
- Updated the main-only Debug APK condition to the exact if: github.ref == 'refs/heads/main'.
- Commit 8c414764c97ff9a82bfbf6bf52e60337435cedd3 was merged after green CI run 52034245943.

## Batch B implementation (2026-12-27)
- Sync commit 901d3c3e75ffb760c62ffb8947143f76885f3e27 includes the two-parent main→v2 merge. Sync CI run 52034980070 passed on commit dcf5b1a7466e35111c0f247a6163ab7c92e9d244.
- PR #2 audited status markers for checklist items 8–108 are restored directly from commit 8c414764c97ff9a82bfbf6bf52e60337435cedd3; Batch A execution notes remain intact.
- Batch B source adds note tags, ProjectEntity/ProjectDao/ProjectRepository, VoiceMemoEntity/DAO, task edit/delete/due-date flows, editor saveable state/autosave/history/formatting, persisted .m4a metadata and Room MIGRATION_2_3.
- Do not claim Batch B CI success or physical-device verification until the generated schema artifact is inspected, exact 3.json is committed, and final target-branch CI completes.

## Batch B verification results (2026-12-27)
- PR #2 merged as 8c414764c97ff9a82bfbf6bf52e60337435cedd3; main→v2 two-parent sync commit 901d3c3e75ffb760c62ffb8947143f76885f3e27; sync CI #156 (52034980070) green.
- PR #2 audited statuses for numbered checklist items 8–108 were restored from the merge commit. The 154-item ledger is now 42 [x], 84 [/], 28 [ ], 0 [~]. Batch A notes remain preserved.
- Batch B staging CI #160 (52036792149) and schema-commit CI #161 (52037175864) passed. Debug build, JVM unit tests, Android-test source compilation, lint and release assembly all passed; #161 also committed the exact KSP-generated Room 3.json to the staging branch.
- KSP schema v3 identity hash: 4d9a804382f9e963900b051ef6fffe47. Schema contains notes.tags defaultValue '', the original FTS4 unicode61 table with all four sync triggers, unchanged vault_notes ciphertext table, tasks, projects and voice_memos.
- Batch B code is assembled for the target branch; target-branch CI must still pass before it is called fully verified. Device/emulator migration execution, process-death restore, audio playback/attachment lifecycle, and UI/accessibility regression remain pending.


## Batch B target verification (2026-12-27)
- Target feature-branch CI run 52037580385 passed on commit 418293a674b7171b76d083ea343a999739a7cc55: Debug build, JVM unit tests, Android-test source compilation, lint, sequential Release assembly and Room schema artifact upload succeeded. Debug APK correctly skipped off main.
- The KSP-generated schema 3.json committed to the branch has identity hash 4d9a804382f9e963900b051ef6fffe47. The migration test source compiles, but MigrationTestHelper instrumentation was not executed on a device/emulator.
- Batch A motion source remains present and has green CI runs 52032882356 and 52034980070. Detailed motion polish and device-level checks remain open.
- No emulator/physical-device tests were run by this workflow; biometric, FLAG_SECURE, process-death, audio playback/attachment, SAF and Light/Paper/AMOLED visual acceptance remain pending.


## Batch C1 — Settings, signing, lifecycle and voice memo (2026-12-27)
- Implemented persisted Vault auto-lock choices (Immediate / 1 min / 5 min), a main-thread delayed lock, foreground cancellation and observer disposal.
- Added on-disk database/WAL/SHM and app-private voice-memo size reporting, plus BuildConfig version/build display.
- Added optional release signing from environment variables or an untracked root keystore.properties; incomplete signing material leaves release unsigned. No credentials are stored in source.
- Added recorder/controller pause-resume state and monotonic elapsed-time accounting with deterministic JVM coverage; Android MediaRecorder pause/resume is guarded at API 26+.
- Tightened APK publication to require push + refs/heads/main. Batch C1 CI run 52041272455 passed debug build/lint/JVM tests/androidTest compilation, unsigned release assembly and Room schema upload; feature branch published no APK. Physical-device lifecycle/microphone checks remain pending.


## Current branch state — v2.0 (2026-12-27)
- Historical development branch for this batch: feat/v3-reader-editor-transactions (v3 baseline head 54febae6b3636c7f7cbc9c038544ca33bdfe9dbd). This work was later merged into main; the current audit branch is feat/ui-ux-and-audit-fixes.
- Batch C1 commit e9594238175c36340215fc7031eab378c7b2128a is green: Android CI run 52041272455 (run #167) completed successfully. Debug build/lint/JVM tests/androidTest source compilation, unsigned release assembly and Room schema artifact upload passed. No APK artifact was published from this feature branch, as intended by the main-only upload guard.
- Batch C2 is implemented on the active branch: PBKDF2-HMAC-SHA256 + AES-GCM encrypted ordinary backup, bounded encrypted SAF import/export, Vault exclusion policy, restore conflict preview/transaction confirmation, project DAO/repository tests, ViewModel and five-tab Compose instrumentation tests, and pure JVM editor history/formatting tests.
- C2 run #168 (52042708717) exposed an encrypted test fixture-scope error and a deprecated Compose rule. Both were fixed in commit 6f71d960299c933f56c88510f97cad86bf623f48. C2 run #169 (52043065638) is green: Debug build, lint, JVM tests, androidTest source compilation, Release assembly and Room schema artifact upload all passed. The feature-branch APK upload was skipped as intended. The successful run reported no compiler/lint warning lines.
- NotesViewModel now retains a public Application-only constructor for AndroidViewModelFactory while exposing an injectable database constructor for instrumentation tests.
- C2 device/instrumentation execution remains pending. CI compiles androidTest but does not run it; ProjectDao, NotesViewModel, five-tab Compose navigation, real SAF encrypted import/export, restore dialog/merge and physical-device acceptance still require emulator/device execution.


## Motion implementation pass — 2026-12-29

- Historical note: this pass was committed to feat/v3-reader-editor-transactions before its merge into main. Current remediation uses feat/ui-ux-and-audit-fixes.
- Compose BOM remains `2026.06.00`; the pass uses standard Compose animation APIs and does not upgrade dependencies.
- Shared motion language is in `ui/components/MotionSpecs.kt`: color/paper/menu timings, 35ms stagger, 140ms shake, 200ms checklist delay, 180ms counters, 200ms pin stamp, shared tactile/slide springs, preference-aware haptic tick and bounded GPU-layer shake.
- Shell/Home: sliding single bottom-nav indicator, filled/outlined icon morph, custom five-second Undo countdown, focused search treatment and clear affordance, stable keyed/animated note items, ledger counter/ratio, animated filters, staggered quick actions, compact scroll-aware FAB, note tilt/pin stamp, grid/list transition, breathing empty state and instant preview redaction.
- Reader/editor: 180ms mode transition, animated top actions/Edit pill, paper background/accent transitions, Undo/Redo feedback, save pulse, checklist strike/fade and dock pop, animated formatting/audio panels, recording pulse/waveform, voice-memo playback equalizer, reminder chip/preset/bell motion.
- Transactions: directional month change, animated summaries and balance accent, filter selection, keyed item transitions, sliding Income/Expense selector, category icon pop and invalid-amount shake.
- To-Do/Projects/Archive/Vault: delayed completion with immediate strike/fade, folder lift/progress fill, directional folder/selected-note transitions, unarchive slide/fade and unlock-only icon crossfade (locking snaps).
- Settings/theme: sliding segmented selectors, font-size sample, existing `PaperPillToggle`, animated global color tokens, encrypted passphrase reveal and restore progress/success feedback.
- Security invariants: Vault decrypted UI exits with `ExitTransition.None` and the unlocked Settings branch is removed immediately on lock. `hidePreviews` uses immediate conditional redaction. Pending-deleted note IDs remain excluded from filtered/project/recent feeds. No `FLAG_SECURE` behavior was changed.
- Data/crypto invariants: Room schema snapshots `1.json`–`5.json`, `BackupCodec`, `VaultCrypto`, `VaultNotePayload` encoding semantics and database contracts were not edited.
- Verification status: Android CI run #356 (52411568017) passed Debug assembly, JVM unit tests, Android-test Kotlin compilation, lintDebug and unsigned Release assembly. The commands ran on GitHub Actions; they were not executed on the user's Arch laptop. Instrumentation execution and device visual/security QA remain pending.


## Follow-up motion audit fixes — 2026-12-29

- Applied the seven requested follow-up corrections on `feat/v3-reader-editor-transactions`: centered Home empty state; removed the snackbar action-label non-null assertion; restored snackbar and palette enter transitions with `MutableTransitionState`; changed backup status transitions to `AnimatedContent`; mounted Vault reveal visibility outside the unlocked-only branch while retaining `ExitTransition.None`; grouped the project grid into one LazyColumn item; guarded empty settings selector options and increased the segment height to 48dp; and hoisted transaction chip color animations above the Box modifier chain.
- CI run #355 (52411343098) caught missing imports for `MutableTransitionState`; added imports in both affected Kotlin files. Final run #356 (52411568017) passed the debug build/test/lint/Android-test compilation step and unsigned Release assembly. The Room schema artifact upload succeeded; the main-only APK upload was correctly skipped on this feature branch.
- The successful CI command covered `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:compileDebugAndroidTestKotlin`, `:app:lintDebug`, and `:app:assembleRelease`. Instrumentation tests were compiled, not executed. Physical-device animation, TalkBack, theme and instant Vault/hidePreviews security acceptance remains pending.
- Historical note: this v3 pass did not change main at the time. The implementation has since merged; Room schema snapshots 1.json–5.json, BackupCodec, and VaultCrypto remain protected and unchanged.


## Main merge record — 2026-12-29

- Merged `feat/v3-reader-editor-transactions` (verified head `a4788a417101ac4bcfb3687fb872b59460ac7ce5`) into `main` via PR #8.
- Merge commit: `cc132a376561e9e8145522bb20634435bdc3414a`.
- Pre-merge CI: run #356 (52411568017) passed on the implementation commit; latest feature head CI run 52412467435 also passed.
- Main-branch CI was triggered by the merge push; verify its final result and Debug APK artifact in the Actions run linked from the merge handoff.
- Feature branch remains intact. Room schema snapshots `1.json`–`5.json`, `BackupCodec`, and `VaultCrypto` are retained; no protected files were deleted.


## Audit remediation branch — 2026-12-29

- Branch: feat/ui-ux-and-audit-fixes; created directly from main commit 0d03b75775ca927c3b05aee1e29bed4e4c9594c1.
- Scope: preview privacy for widgets/notifications, stale alarm validation, four-type restore preview, post-restore widget refresh, atomic project deletion, batch-delete list/open guards, Home-only pull-down search, compact Paper-Zine header, real-data Project folder-grid polish, VoiceMemo lifecycle/fallback/audio focus and reactive waveform, editor metadata/playback safety, accessibility touch targets and documentation.
- Never edit or regenerate Room schema snapshots 1.json–5.json; never modify data/BackupCodec.kt or security/VaultCrypto.kt.
- Keep main, feat/v3-reader-editor-transactions and feat/v4-editor-ux-normalize untouched.
- Keep R8 minification and resource shrinking disabled until complete keep rules are validated with Release assembly.
- Device-only verification is not complete merely because JVM tests, lint, Android-test compilation or APK assembly pass.


## Stability/editor branch update — 2026-12-31

- Active work branch: `fix/v5-master-stability-editor-ux`; never push implementation changes directly to `main`.
- Protected boundary: Room schema snapshots `1.json`–`5.json`, `data/BackupCodec.kt`, `security/VaultCrypto.kt`, and Room database `version = 5`.
- Existing work includes the versioned `RichNoteDocument` data model, plain-text preview conversion, FTS-to-LIKE fallback, active/archived Flow recovery, transaction amount guards, local diagnostics, and inline voice memo recording/playback.
- Diagnostics file load/write/clear operations are dispatched through `Dispatchers.IO`; in-memory report reads are synchronous and do not perform disk I/O. Crash persistence uses a dedicated background writer.
- Voice memo playback uses `MediaPlayer.prepareAsync()` and listeners; the player remains thread-confined to its creation/callback thread.
- The settings diagnostics copy action uses Compose `LocalClipboard`/suspending clipboard APIs.
- Current work is not yet a 100% release: complete WYSIWYG behavior, full-screen Vault UI, broader tests, full docs audit, final CI, and physical device QA remain gates. Do not mark them complete without code/log evidence.
- Excluded features remain excluded: Mind map, Image/Gallery, Doodle.

### Vault UI progress

- The Settings Vault entry opens a dedicated full-screen list with search, create/edit/delete, lock, and explicit back navigation.
- The private editor submits payloads through `VaultRepository`, which encrypts/decrypts on `Dispatchers.IO`; only ciphertext is stored by the Vault DAO.
- Existing encoded rich body content is preserved when title/tags are edited without changing the body.
- The full-screen Vault editor body field is currently plain text. Full rich selection/active typing-style support and device-level `FLAG_SECURE` verification remain incomplete.

### Rich editor / Vault editor progress

- Public and private rich editors share formatting helpers and the same length-preserving visual transformation.
- Cursor-anchored style wrappers keep bold, italic, underline, highlight, and accent formatting active while typing; selection formatting and bounded undo/redo history are wired.
- `RichNoteDocument` imports and serializes bold/italic/underline/highlight/accent spans. Plain text conversion removes syntax for previews, sharing, and character counts.
- Checklist continuation preserves indentation. Empty checklist Enter, hardware Backspace at item start, and soft-keyboard deletion recovery are handled; composing IME text is not rewritten.
- The full-screen Vault editor now includes the rich formatting toolbar, checklist handling, undo/redo, search, create/edit/delete, and encrypted save. Vault payload parsing/serialization is dispatched to `Dispatchers.Default`; repository crypto/DAO operations remain on `Dispatchers.IO`.
- `FLAG_SECURE` is managed with a Compose `DisposableEffect` and cleared on disposal when the hide-previews preference does not require it.
- These are code-level implementations only; Bengali/MIUI physical-device validation and the final CI gate remain outstanding.

## Audit remediation continuation — 2027-01-02

- Active branch remains `audit/full-codebase-remediation`; keep `main` untouched and do not merge without explicit approval.
- O16 reference audit scanned all 88 Kotlin files under `app/src`; `BatchBEditorContent` had only its own declaration and was removed. No call sites or test references were found.
- F11 partial fixes: sticky-widget configuration now fails closed while preferences load and redacts note titles/previews when hidePreviews is enabled; hidden/empty widget surfaces use the selected Light/Paper/AMOLED palette; Project grid adapts between two and three columns; To-Do chips have 48dp minimum height and overflow controls use item-specific labels.
- Added a widget theme-palette JVM test. Reminder chooser/date-time form visibility now uses session-keyed saveable state for Activity recreation.
- These continuation changes are prepared for one consolidated commit/push and require a fresh CI run. Widget, reminder rotation, screenshot, accessibility and physical-device acceptance remain unverified until performed.


## Audit continuation — 2027-01-02
- Reminder storage is epoch milliseconds only. Null and non-positive legacy values mean no reminder; positive values are never heuristically converted from seconds.
- Existing reminder date/time initializes the picker from the local calendar date and local hour/minute, with Material DatePicker's UTC-midnight bridge. Reminder dialog visibility is session-saveable; Activity recreation still needs device verification.
- Settings segmented controls and toggles expose RadioButton/Switch roles, selected/on-off descriptions and visible 2dp focus rings. To-Do chips and drawn checkboxes expose RadioButton/Checkbox semantics and state.
- Every manual note text/background palette pair resolves to at least 4.5:1 contrast; exhaustive JVM coverage was added. Low-contrast manual text choices fall back to the higher-contrast neutral.
- CI run #1021 (53328457043) passed Debug build, JVM tests, Android-test source compilation, lint, Release assembly, Debug APK upload and Room schema artifact upload. Device instrumentation and physical Xiaomi/MIUI visual/accessibility/security QA remain outstanding.
