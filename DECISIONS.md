# ThoughtsDrafts — Decisions and Branch Log

Last updated: 2026-12-29

## Locked decisions (do not reverse without owner approval)
1. Project identity: ThoughtsDrafts; codename MindVaultArchive.
2. Android package and application ID: com.marufallammahim.thoughtsdrafts.
3. Display name: ThoughtsDrafts.
4. Shared screen order: torn-paper ThoughtsDrafts strip → recessed Search notes... → horizontal Category chips → compact high-density content → exactly five tabs (Home | To-Do | Create (+) | Project | Settings).
5. No duplicate search, no header search icon, no extra FAB plus.
6. Design: Paper Cutout Zine + Neumorphism.
7. Themes: Light, Paper, AMOLED; AMOLED background #000000 with visible 1.dp borders.
8. Search: official Room FTS4 via @Fts4(contentEntity = NoteEntity::class); do not implement custom SQLite FTS5.
9. Sanitize search input.
10. Vault storage boundary: encrypted Vault notes live in a separate `vault_notes` table/entity; the table stores ciphertext only and is never an FTS4 content or index source. Searchable `NoteEntity` rows are non-Vault only. Migration must preserve existing encrypted payloads byte-for-byte and must not decrypt/re-encrypt them during schema migration.
11. Inject IO dispatcher; isolate Android-only Keystore, BiometricPrompt, MediaRecorder and ContentResolver/SAF behind interfaces.
12. No fake data/counts, empty handlers, TODO placeholders, ignored tests, silent catches or fabricated verification.
13. Do not merge to main or deploy without explicit owner approval.

## Toolchain snapshot (Batch C1 CI verified; Batch C2 pending)
- JDK 17
- Android SDK platform: platforms;android-36
- Android build-tools: 36.0.0
- Gradle: 9.6.0
- Version catalog: AGP 9.4.0; Kotlin 2.5.0; KSP 2.3.15; Compose BOM 2026.06.00; Core KTX 1.17.0; Activity Compose 1.13.0; Lifecycle 2.10.0; Navigation Compose 2.9.7; Room 2.8.5; DataStore 1.3.0; Biometric 1.1.0; Coroutines 1.11.0; JUnit 4.13.2; AndroidX JUnit 1.3.0.
- Baseline compatibility verified by CI run 52018031376: biometric 1.1.0 resolved and existing assembleDebug/testDebugUnitTest passed. Newly added coroutine-test dependency and tests await the next run.

## Git Branch Log
Format: Date | Branch Name | Base | Purpose | Status | Key Files Touched

| Date | Branch Name | Base | Purpose | Status | Key Files Touched |
|---|---|---|---|---|---|
| 2026-12-26 | feat/production-local-first-compose-app | d065efc18019663e72dfe7322f6b450f18137a0a (observed parent of API 36.1 platform adjustment commit) | Build and implement local-first Compose Android app; resolve CI setup/build issues | Active; latest baseline before preflight f3538184726f4c8b24d2765c99540d58b62265dc; preflight 22fa23c3f9e1070bc4bb760a0a85e207934e7677; pure-Kotlin batch committed; corrected batch head pending CI | app/build.gradle.kts, gradle/libs.versions.toml, .github/workflows/android-ci.yml |
| 2026-12-27 | feat/production-local-first-compose-app | b12c9bfec471b3776ea6ffa0b911fceb4b7c75c7 | Establish four permanent repository memory ledgers and record CI failure/status | Complete; no branch switch or merge | PROJECT_MEMORY.md, TASK_CHECKLIST.md, DECISIONS.md, BUG_FIX_LOG.md |
| 2026-12-27 | feat/production-local-first-compose-app | 18755f29e86f17071259bed0bfae0be2bf49de26 | Replace unresolved Briefcase icon with Folder; fix first Kotlin compile blocker | Committed; not yet green-build verified | app/src/main/java/com/marufallammahim/thoughtsdrafts/ui/ThoughtsDraftsApp.kt |
| 2026-12-27 | feat/production-local-first-compose-app | c7f208cf45a8742095d76914b156f36466d79f69 | Remove compileSdkMinor=1 to align with API 36 CI platform | Committed; CI run 52015013723 failed later at AAR metadata | app/build.gradle.kts |
| 2026-12-27 | feat/production-local-first-compose-app | c7f208cf45a8742095d76914b156f36466d79f69 | Pin Biometric 1.1.0 after CI proved 1.4.0 requires API 36.1 and 1.3.0 cannot be resolved | Committed in f3538184726f4c8b24d2765c99540d58b62265dc; verification pending | gradle/libs.versions.toml |

## Branch guardrails
- Historical note: this decision applied while v3 was under implementation. The v3 work has since merged into main; current audit remediation is isolated on feat/ui-ux-and-audit-fixes.
- Do not switch branches unless necessary; log each event immediately.
- Do not merge into main; no approval has been given.
- Keep development and CI fixes on this feature branch.
- Update all four ledgers after branch events and requirement changes.


## Vault schema decision record
- Locked on 2026-12-27: create a dedicated `vault_notes` table/entity containing encrypted ciphertext only. Do not place Vault plaintext in `NoteEntity`; do not attach FTS4 to `vault_notes`; do not include Vault rows in Home, Recent, or search queries.
- Migration constraint: copy existing encrypted payloads byte-for-byte into `vault_notes`; never decrypt or re-encrypt during migration. Implementation and migration tests remain pending.
- FTS4 remains the official Room `@Fts4(contentEntity = NoteEntity::class)` index for non-Vault notes only.


## Engineering review — Slice 1 (2026-12-27)

### Vault migration: fail closed, preserve legacy data
- The current v1 schema has `NoteEntity.inVault: Boolean`, but it has no ciphertext column and no dedicated Vault entity/table. The current DAO reads all notes and its search uses LIKE. `VaultCrypto` encrypts a byte array to a Base64 string (12-byte GCM IV prepended to authenticated ciphertext), but there is no evidence in the schema that legacy `inVault = 1` rows contain that format. Therefore the proposed unconditional SQL copy of those rows into a ciphertext-only table would be unsafe: title/body may be plaintext.
- Chosen migration policy: add a versioned Room `MIGRATION_1_2` and commit the generated v1/v2 schema exports. Migration must be transactional and must refuse to complete if any legacy `inVault = 1` rows exist until an explicit, separately designed recovery/reencryption flow can classify and protect them. A failed migration must leave v1 intact; never copy plaintext into `vault_notes`, silently encrypt/decrypt, drop, or reinterpret legacy content. For a clean v1 database with zero Vault rows, migrate non-Vault notes and create an empty ciphertext-only `vault_notes` table. Add a migration test for both zero-row success and nonzero-row fail-closed/data-preservation. Do not use destructive fallback.
- Historical preflight note: at the time of the initial review, no Room schema export was committed. The generated v1 schema was subsequently captured from CI artifact room-schemas-52018911267 and committed; the v2 schema is generated by the current CI run.

### FTS tokenizer and query contract
- Choose Room FTS4 `FtsOptions.TOKENIZER_UNICODE61` for Bengali and other Unicode-script tokenization. The existing database does not yet have FTS4. The `simple` tokenizer is ASCII-oriented and is a weaker default for Bengali text.
- `unicode61` still treats punctuation such as underscore and hyphen as token boundaries by default; it does not preserve an identifier such as `db_sync_handler.kt` as one token. Normalize punctuation into token boundaries in the sanitizer and use AND-combined quoted terms with optional prefix matching on the final token. Keep a narrowly scoped literal substring fallback only for punctuation-heavy code identifiers if UX tests demonstrate the need; do not run broad LIKE over all note bodies on every query.
- Sanitizer contract: trim; split on Unicode punctuation/symbol/whitespace boundaries; discard empty tokens; quote each token by constructing FTS-safe quoted terms (never pass raw operators/quotes); combine terms with AND; apply prefix wildcard only to the final token; blank/punctuation-only input returns an empty result without issuing FTS SQL. Test Bengali words, mixed Bengali/Latin, emoji-only, quotes, OR/NOT/NEAR, parentheses, hyphenated identifiers, underscore identifiers, periods, and trailing partial terms.

### Slice boundaries and ergonomics
- Dispatcher injection is accepted; prefer a small `DispatcherProvider` interface (main/io/default) or a single injected IO dispatcher if only repository IO is required. JVM tests should use kotlinx-coroutines-test and a deterministic test dispatcher.
- Keep Keystore, BiometricPrompt, MediaRecorder and SAF platform adapters behind interfaces, but do not widen Slice 1 into unrelated adapter implementations unless the current code requires them.
- Theme/FLAG_SECURE wiring, branding, modifiers, grid/dock ergonomics and frame-rate profiling are later slices. For compact devices prefer adaptive grids only if measured cell sizing still preserves the intended 3-column layout; minimum 44–48dp touch target is a hard accessibility constraint. Do not add hit-slop by shrinking visible content or stacking redundant padding.
- This initial review was superseded by the Slice 1 implementation record below; the migration and FTS source/tests are now committed and awaiting CI/device verification.


## Batch execution protocol (2026-12-27)
- Prefer one complete, self-audited vertical batch per atomic push, followed by one CI run. Do not trigger CI for each individual source or ledger file.
- Exception: a schema-capture preflight is required because the Room v1 schema is not committed. The preflight used `app/schemas/*.json`; run 52018031376 passed baseline compile/tests and biometric 1.1.0 resolution but produced no artifact. The current batch changes the upload path to `app/schemas/`.
- Do not guess the v1 schema. Pure Kotlin sanitizer/dispatcher foundations are now implemented separately; Vault migration and Room FTS4 registration remain gated on the actual v1 schema artifact.


## Pure Kotlin foundations batch (2026-12-27)
- FTS sanitizer: split on Unicode punctuation, symbols and whitespace; quote each term, AND terms, prefix the final term, and return null for empty/punctuation-only input.
- Repository dispatcher injection: DAO flows use flowOn(dispatchers.io); suspend writes use withContext(dispatchers.io). Default uses Dispatchers.IO; tests inject a deterministic dispatcher.
- Added kotlinx-coroutines-test at the shared Coroutines version and JVM tests for sanitizer and repository dispatching.
- No Room entity registration, database version change, Vault migration or FTS4 table is included. Preflight run 52018031376 returned no schema artifact.
- Current batch commit requires CI verification; no local Gradle execution was available.


## Slice 1 database implementation record (2026-12-27)
- Exact generated v1 Room schema was supplied and inspected from artifact room-schemas-52018911267; the generated JSON is committed at the package-qualified app/schemas path.
- v2 NoteEntity excludes inVault. NotesFtsEntity is Room FTS4 external-content over only title/body from NoteEntity with unicode61 tokenizer. VaultNoteEntity stores ciphertext plus opaque id/timestamps only and is not related to FTS.
- MIGRATION_1_2 first counts legacy inVault=1 rows. Nonzero count throws before any DDL/DML. Zero count rebuilds notes without inVault, creates an empty vault_notes table, leaves tasks untouched, installs Room-compatible FTS sync triggers and rebuilds the index.
- Repository search sanitizes input and queries FTS MATCH; punctuation-only input returns empty flow without SQL. No LIKE fallback.
- Instrumentation tests cover clean migration, FTS indexing, Vault exclusion and preservation on fail-closed migration. CI compiles instrumentation test sources; running them still requires an emulator/device.



## Slice 1 final verification and SQL contract
- CI runs 52020302151 and 52020296588 passed for commit 1efa74e9227297b932df717e249128ea5245a747. Both uploaded Room schema artifacts. The first artifact was downloaded; 2.json identityHash is 76e6b94369c3309deff35d7160f92901.
- FTS4 canonical createSql and all four contentSyncTriggers in MIGRATION_1_2 were aligned exactly to the generated Room 2.8.5 schema, including tokenizer/content argument order, backticks and trigger SQL.
- Search contract: exclude archived notes (notes.archived = 0) from FTS results, matching the active Home list. Archive visibility can be added as an explicit search scope if/when an Archive screen is implemented.
- flatMapLatest is annotated with @OptIn(ExperimentalCoroutinesApi::class) to address the compiler opt-in warning.

## Batch 2 decisions
- MainActivity observes DataStore preferences as lifecycle-aware state; theme selection drives PaperTheme.LIGHT/PAPER/AMOLED. hidePreviews toggles FLAG_SECURE on the activity window.
- Do not expose inert settings toggles: biometric lock and haptics controls are omitted until their real platform implementations exist. Persisted preferences fields remain for later integration.
- Notes/tasks shown in Compose are database-backed. Project/category grouping derives from actual note categories; no invented counts or sample rows.
- Batch 2 is an atomic branch commit; CI and device-level visual/security verification remain pending.


## Batch 3 decisions (2026-12-27)
- Ordinary backups contain only non-Vault notes and tasks. Vault ciphertext is excluded rather than silently exported; no plaintext is ever included in backup files.
- JSON backup has an explicit format identifier and schema version. Markdown exports embed a base64-encoded structured metadata payload in a marker so restore is lossless while the remainder stays human-readable. ZIP includes JSON and Markdown members; restore validates the structured JSON member before any database write.
- Restore merges by stable IDs with Room REPLACE inside a DAO transaction; malformed/unsupported/duplicate records fail validation before persistence.
- Voice memos are app-private local .m4a files. RECORD_AUDIO permission is requested at recording time; amplitude uses MediaRecorder.maxAmplitude and playback uses MediaPlayer, not generated waveform data.
- BiometricPrompt is hosted by FragmentActivity. ProcessLifecycleOwner onStop locks the Vault session. VaultRepository requires an unlocked session, encrypts bytes before persistence, and decrypts only after unlock; temporary plaintext byte arrays are zeroed after use.
- Keep biometric pinned to 1.1.0 for compileSdk 36 compatibility. Batch 3 CI and device validation are pending.


## Batch 3 CI correction decision (2026-12-27)
- Run 52023930779 reached app assembly and Android instrumentation-source compilation successfully, but the JVM test task failed during JUnit initialization of VaultRepositoryTest.
- The two test functions must return Unit/void. Convert them to block-bodied functions rather than weakening assertions or suppressing the failing test.
- Do not begin Batch 4 until the correction commit receives a green CI run. Batch 4 remains limited to bounded ZIP decompression, StateFlow.update, Gradle Wrapper, README/release/lint QA and honest device-validation notes.

## Batch 4 decisions (2026-12-27)
- ZIP restore accepts only thoughtsdrafts.json and thoughtsdrafts.md. It rejects directories, unknown names and duplicate members. Each member is capped at 16 MiB and total decompressed archive data at 24 MiB. Declared sizes are checked before streaming; actual bytes are counted in bounded chunks, including entries with unknown declared size. No ZIP entry is read with unbounded readBytes().
- VoiceMemoController updates StateFlow through update{} only. The meter mutates state only while recording remains true; stop marks recording false before cancelling the meter to prevent a late sample from reviving recording state.
- Gradle 9.6.0 is the wrapper version because that is the established CI toolchain. Wrapper distribution URL is the official services.gradle.org binary distribution and distributionSha256Sum is the published Gradle checksum. Official wrapper JAR is sourced from the gradle/gradle v9.6.0 tag; setup-gradle v4+ validates wrapper JAR integrity in CI.
- CI tasks: :app:assembleDebug, :app:testDebugUnitTest, :app:compileDebugAndroidTestKotlin, :app:lintDebug and :app:assembleRelease. Release assembly is unsigned; signing/store readiness is not claimed.
- CI compilation of androidTest sources does not execute instrumentation. NotesDatabaseMigrationTest, BiometricPrompt, FLAG_SECURE, SAF, microphone/MediaRecorder/MediaPlayer and screenshot/accessibility checks remain emulator/physical-device acceptance items.

## Batch 4 source-review correction
- Keep VaultCipher.decrypt's parameter name ciphertext. The Android adapter's local byte slice is named encryptedBytes to avoid a same-scope redeclaration; no crypto behavior changes.


## Expanded Batch 4 UI decisions (2026-12-27)
- Vault list is decrypted only inside an unlock-scoped Flow. When VaultSession.locked changes, flatMapLatest switches to an empty list; decrypted output is checked against the current session again before emission. UI composer text and transient messages reset on lock. The UI offers create, view and delete only while unlocked.
- Vault note plaintext remains transient UI state; the Room row continues to store ciphertext only. Ordinary backup remains intentionally unaware of Vault rows.
- Reuse the existing Zine tokens/modifiers rather than introducing a second design system: dot grid only in Light/Paper, tape on pinned cards only outside AMOLED, semantic accent mapping for category/project cards, and mustard/teal/coral waveform bars.
- `.m4a` memo files are currently local and independent of note entities. A note-to-memo relation requires a deliberate Room schema v3 migration and is deferred; no implicit attachment mapping is added.


## UI smoothness pass decisions (2026-12-27)
- System-bar icon appearance is theme-driven: isAppearanceLightStatusBars and isAppearanceLightNavigationBars are true for Light/Paper (dark icons) and false for AMOLED (light icons).
- Keep SAF restore format, selected tab, search query and category filter in rememberSaveable state so configuration changes do not reset an in-progress picker flow or navigation context.
- Use a short 150 ms Crossfade for the five destination content surfaces; do not animate the persistent header/search/chip/bottom-navigation shell.
- Apply IME padding to the content viewport and vertical scrolling to the editor. Keep editor body height bounded so Save note and VoiceMemoPanel can scroll into view on compact devices; the To-Do input remains at the top.
- Deletion of ordinary notes and Vault notes is destructive and requires explicit AlertDialog confirmation. Confirmation does not change repository/DAO deletion contracts.
- Add androidx.compose.animation:animation explicitly for Crossfade. Device validation remains required for rotation/SAF, keyboard insets, theme-specific system bars and dialog UX.


## rememberSaveable import correction (2026-12-27)
- rememberSaveable is provided by androidx.compose.runtime.saveable, not androidx.compose.runtime. Both app entry/UI source imports must use the saveable package.
- Treat the remaining diagnostics from run 52027736762 as potentially cascading from the unresolved import; only address any diagnostics that persist in the fresh compiler output.


## rememberSaveable dependency decision (2026-12-27)
- Keep both source imports as androidx.compose.runtime.saveable.rememberSaveable; they were already correct at branch head 80bbccb.
- Declare androidx.compose.runtime:runtime-saveable explicitly through the Compose BOM version catalog alias androidx-compose-runtime-saveable and app dependency libs.androidx.compose.runtime.saveable. Do not add an independent version while the Compose BOM is applied.
- Treat CI run 52027736762's unresolved symbol as a missing runtime-saveable module; fresh CI must determine whether any other diagnostics remain.


## Main-only Debug APK distribution (2026-12-27)
- Debug APK artifacts are published only from a push event whose ref is exactly `refs/heads/main`; pull requests, feature branches and manual workflow dispatch are intentionally excluded.
- Upload is a required step on main (`if-no-files-found: error`) and retains the run-specific APK artifact for 30 days. The artifact is not a signed release and does not imply Play Store readiness.
- Merge is gated on the feature-branch workflow change passing CI. Download readiness is confirmed only after the post-merge main run completes and the APK artifact is listed.


## v2.0 Batch A — calm tactile motion (2026-12-27)
- Centralize timing and interaction scales in `ui/components/MotionSpecs.kt`; do not scatter motion constants across screens. Compose animation APIs are used so platform Animator duration scaling is respected.
- Keep haptic feedback preference-gated through persisted `AppPreferences.haptics`. The current shared paper press uses a short Compose haptic tick and a 100 ms 0.97x press followed by a spring release.
- Destination content uses a small fade + horizontal slide; lazy content uses placement animation. AMOLED remains governed by existing border-based Neumorphic modifiers; do not add elevation shadows in the motion layer.
- Vault panel entrance is animated only while unlocked; its exit timing is zero so lock/background state does not intentionally fade plaintext out. Verify actual composition removal and FLAG_SECURE on device.
- Add the v2 branch to CI push triggers, but retain the exact main-only APK artifact guard without broadening it.


## Lazy item animation API correction (2026-12-27)
- Call `Modifier.animateItem()` inside LazyColumn/LazyVerticalGrid item content using the implicit LazyItemScope/LazyGridItemScope receiver; do not import `animateItem` from lazy package paths. CI run 52032587737 confirmed those imports are unresolved with the repository's Compose BOM.


## Bounded backup import decision (2026-12-27)
- Apply the 24 MiB maximum to the complete SAF input stream for JSON, Markdown and ZIP alike, not only to ZIP entries after archive parsing.
- Read in fixed-size chunks and reject as soon as the next chunk would exceed the cap. Do not call readBytes() or allocate an unbounded input buffer.
- Throw BackupValidationException before calling BackupCodec.decode(); close the SAF stream through use on both success and failure.
- The JVM regression test uses oversized non-ZIP JSON input so the input boundary itself is tested independently of ZIP decompression limits.
- Main-only Debug APK artifact guard is exactly if: github.ref == 'refs/heads/main'. No secrets or signing material are added.

## Room v2→v3 and Batch B persistence decision (2026-12-27)
- Version 3 adds `tags` to existing notes plus dedicated `projects` and `voice_memos` tables. Existing notes/tasks retain their rows and primary keys.
- MIGRATION_2_3 performs `ALTER TABLE notes ADD COLUMN tags TEXT NOT NULL DEFAULT ''` and creates the new tables/index only. It does not drop/recreate notes, notes_fts, FTS4 sync triggers, or vault_notes.
- Voice memo audio remains an app-private `.m4a` file; Room stores its ID, owning note ID, file path and timestamp. Note deletion removes its associated audio files and metadata.
- Recent files are derived from real persisted notes ordered by updatedAt. Project deletion detaches notes rather than deleting their content; archive hides the project from the active list.
- The exact `3.json` must be generated by KSP in CI, downloaded and inspected before it is committed; never hand-author schema identity hashes.

## KSP and Room default-value verification (2026-12-27)
- `NoteEntity.tags` uses `@ColumnInfo(defaultValue = "''")` to match the migration SQL `ALTER TABLE notes ADD COLUMN tags TEXT NOT NULL DEFAULT ''` and the KSP-generated v3 schema. Keep the annotation and migration default synchronized.
- CI runs Debug KSP/build/test/lint first and Release assembly in a second Gradle invocation. This serializes schema writes and avoids the parallel variant KSP JSON EOF race observed on run #157.
- KSP-generated schema 3.json is committed only after CI artifact generation and inspection. Identity hash currently generated: `4d9a804382f9e963900b051ef6fffe47`.


## DEC-0XX — Batch C1 settings, release signing and voice memo behavior (2026-12-27)
- Vault auto-lock uses persisted minute values 0/1/5. A process foreground transition cancels a pending timer; backgrounding schedules the selected delay, and zero locks immediately.
- Release signing is optional and enabled only when store file, store password, key alias and key password are all supplied by environment variables or an untracked root keystore.properties file. Otherwise release output remains unsigned.
- Voice memo pause/resume is exposed through the recorder contract; Android's MediaRecorder adapter checks API 26+ and the controller measures active segments with a monotonic clock so paused time is excluded.
- Storage figures report the actual database plus WAL/SHM files and app-private voice-memos directory.


## v2.0 Batch C1 verification
- Commit e9594238175c36340215fc7031eab378c7b2128a passed Android CI run 52041272455 (run #167): Debug build/lint/JVM tests/androidTest source compilation passed; Release assembly passed; Room schema artifact uploaded. Feature branch produced no APK artifact, matching the exact main-push-only condition.
- Physical-device checks remain open: Vault lifecycle auto-lock, real storage figures, microphone pause/resume/interruption, and platform behavior.

## v2.0 Batch C2 decisions
- Encrypted ordinary backups use PBKDF2-HMAC-SHA256 with 210,000 iterations, random 16-byte salt, AES-256-GCM, random 12-byte nonce and 128-bit authentication tag. The fixed envelope version defines KDF parameters; GCM authentication rejects wrong passphrases and modified ciphertext before payload decoding.
- Encrypted backup passphrases require at least eight characters, are transient, are not persisted, and char buffers are cleared after use. Plaintext encoded/decrypted byte arrays are cleared by BackupService after encryption/decode.
- Vault rows/ciphertext are always excluded. BackupSnapshot includes only ordinary notes and tasks; this is a fixed security boundary, not a selectable inclusion setting.
- Restore preview counts incoming/new/conflicting note/task IDs. The user must confirm; then DAO restoreSnapshot applies one Room transaction with REPLACE semantics for matching stable IDs.
- Editor history is a bounded 80-entry pure Kotlin value model; formatting transformations are isolated for deterministic JVM tests.
- ProjectDao, NotesViewModel and five-tab Compose tests are instrumentation tests. CI compiles these sources only; emulator/device execution remains mandatory before marking them verified.
- CI run 52042708717 failed because encrypted BackupCodecTest methods were outside the test class. Commit 6f71d960 corrected the fixture scope, switched to the Compose junit4.v2 rule, and preserved NotesViewModel's public one-Application constructor alongside the injected-database constructor. Follow-up CI run 52043065638 passed Debug build/lint/JVM tests/androidTest compilation and Release assembly; no compiler/lint warning lines were reported. Instrumentation execution remains device-only.


## V3 architecture decisions — 2026-12-29

1. **Room v5 / FTS4 tags:** Room schema version is 5. `NotesFtsEntity` indexes note tags alongside searchable note text through the explicit Room migration. Preserve schema snapshots 1.json–5.json as immutable migration history.
2. **Vault payload envelope:** New Vault plaintext is serialized by `VaultNotePayload.encode(...)` into the versioned `thoughtsdrafts.vault-note.v1` envelope containing title, body and tags before passing to `VaultCrypto`. `VaultNotePayload.decode` continues to accept legacy body-only plaintext entries. VaultCrypto's AES-256-GCM and Keystore contract is unchanged.
3. **Undo visibility and timing:** `pendingNoteDelete` is the pending-note marker and must hide that note immediately from filtered, project and recent lists and block opening during the Undo window. A single `activeSnackbarJob` is cancelled/replaced when another deletion begins; competing timeout jobs must not dismiss a newer snackbar.
4. **Reminder reboot persistence:** `ReminderBootReceiver` handles `BOOT_COMPLETED`, loads active future reminders from Room and schedules them again. Reminder PendingIntent request codes use a persisted app-private SharedPreferences mapping rather than relying only on `String.hashCode()`.
5. **Transaction amount input:** `TransactionMath.isValidAmountInput` accepts digits and at most one decimal point, with no more than two fractional digits; stored amounts remain integer minor units.
6. **Vault audio boundary:** VaultNotePayload v1 protects title/body/tags only. Voice memo audio is not encrypted into Vault; moving a note with attached memos must warn that those audio files will be permanently deleted.
7. **Backup boundary:** BackupCodec serializes notes, tasks, projects and transactions in its existing formats/encryption envelope. Vault ciphertext and voice memo audio are excluded; do not silently expand or change the backup contract.

## Active branch continuation — 2026-12-29

| Date | Branch | Starting point | Scope | Status |
|---|---|---|---|---|
| 2026-12-29 | `feat/v3-reader-editor-transactions` | `54febae6b3636c7f7cbc9c038544ca33bdfe9dbd` | Pending-delete visibility/open guards, consistent Settings Vault payload encoding, attached-audio loss warning and synchronized project documentation | In progress; current patch CI pending; `main` untouched |


## Motion and interaction decisions — 2026-12-29

1. **Motion budget:** Use standard Jetpack Compose animation APIs for UI state transitions. Ordinary finite transitions stay crisp (typically 120–250ms, never intentionally over 300ms); explicitly requested 5-second Undo progress, 1,600ms breathing and 700ms recording pulse are functional/repeating exceptions.
2. **Shared motion tokens:** Keep timing and springs centralized in `ui/components/MotionSpecs.kt`. Use `graphicsLayer` for visual transforms where possible; do not animate layout constraints frame-by-frame.
3. **System reduced motion:** Prefer Compose `animate*`, `AnimatedContent`, `AnimatedVisibility` and `Animatable` so the system Animator duration scale is respected. Only use bounded delays where the product behavior explicitly requires a checklist commit delay or an exit-before-removal cue.
4. **Vault security overrides motion:** On lock, backgrounding or auto-lock, decrypted Vault content must disappear immediately; Vault list `AnimatedVisibility` uses `ExitTransition.None`. The locked icon also snaps rather than crossfading. Never animate or delay `FLAG_SECURE` or sensitive-content hiding.
5. **Preview privacy:** `hidePreviews` is implemented as immediate conditional redaction in Home and Project note previews, not a fade. Pending note deletion remains excluded from filtered, project and recent lists throughout Undo.
6. **No persistence/crypto redesign:** Motion work must not change Room v5 schema history (`1.json`–`5.json`), BackupCodec serialization/encryption, VaultCrypto key/AES-GCM behavior or VaultNotePayload v1 encoding.
7. **Verification gate:** Source changes are not considered verified until the exact debug test/compile/lint/assemble and release assemble commands pass on the current feature branch. Device reduced-motion, Vault lifecycle and visual QA remain separate acceptance checks.


## v4 editor UX normalization decisions

- **Historical branch isolation:** v4 was initially isolated on \`feat/v4-editor-ux-normalize\`, branched from the v3 feature head. The v4 implementation was subsequently merged into main without rewriting the v3 branch.
- **No schema migration:** encode color choices in the existing \`paperColorKey\` column as \`BG_KEY|TEXT_KEY\`. Decode all five legacy keys; do not edit schema snapshots.
- **Color contrast:** Auto selects the higher-contrast of \`#1F1F1C\` and \`#F4F2EA\` using WCAG relative luminance. The 20 backgrounds are unit-tested against 4.5:1.
- **Insets:** \`enableEdgeToEdge()\` and \`adjustResize\` remain. The root consumes status-bar insets; the dock owns navigation-bar and IME padding, avoiding an additional root-level IME inset.
- **Widgets:** use platform \`AppWidgetProvider\` + \`RemoteViews\`, not Glance, to avoid introducing a second Compose/Kotlin compatibility dependency. Sticky widgets resolve only public \`notes\` rows; Vault remains isolated.
- **Autosave:** debounce at 700ms, save on Back and lifecycle pause/stop, and do not create an empty new note. Existing notes may be saved empty after deliberate edits.
- **Release shrinking:** keep minification/resource shrinking disabled until Room, DataStore, serialization, BackupCodec, and VaultCrypto keep rules are validated by a clean release build.
- **Navigation dependency:** do not remove \`navigation-compose\` until a complete source reference scan confirms zero usage.


## v4 follow-up decisions (2026-12-29)
- Multi-select batch note transformations are pure helpers. Archive is reversible via a five-second snackbar; batch delete remains pending/hidden during the same undo window and is physically deleted only after expiry.
- Swipe actions: Home List uses start-to-end Pin (or Archive when already pinned) and end-to-start Delete. Transactions use end-to-start Delete and the existing exact-entity restore callback. Both use an explicit conservative positional threshold.
- Widget lifecycle: sticky-widget preference keys are removed in AppWidgetProvider.onDeleted; quick-capture PendingIntent request codes use stable action indexes rather than hash codes. DEFAULT widget background is warm ivory.
- R8 status: isMinifyEnabled = false and isShrinkResources = false. No full keep-rule set for Room, DataStore, serialization, BackupCodec, and VaultCrypto has been validated; do not enable shrinking until both debug tests and release assembly pass with those rules.


## UI/UX and audit remediation decisions — 2026-12-29

1. **Biometric boundary:** BiometricPrompt is an app-level Vault session gate. The Android Keystore key is not currently created with setUserAuthenticationRequired(true); do not describe it as per-operation biometric-bound key access.
2. **Legacy Vault migration:** Preserve the MIGRATION_1_2 fail-closed check. If legacy inVault = 1 rows exist, abort migration without copying, dropping, or reinterpreting them. The planned recovery is an explicit user-facing legacy-data export/recovery flow followed by separately reviewed encryption and migration; no automatic plaintext migration is allowed.
3. **R8:** Keep isMinifyEnabled = false and isShrinkResources = false. No complete, tested keep-rule set for Room, DataStore, serialization, BackupCodec and VaultCrypto has been verified with assembleRelease.
4. **Home search:** Search is Home-only and starts hidden. A user pull-down at the Home list top reveals it; upward user scroll collapses it only when the field is unfocused and the query is blank. Focus, nonblank query and View-mode tag navigation keep it open.
5. **Preview privacy:** hidePreviews is fail-closed when the preference cannot be read by a widget or reminder receiver. Sticky widgets and reminder notifications must never render note title/body when enabled.
6. **Reminder identity:** Each alarm carries its exact scheduled timestamp. The receiver rejects missing, stale, archived, cleared and implausibly early reminder intents.
7. **Voice recorder lifecycle:** Recorder state transitions are serialized under one lock; blocking MediaRecorder operations run on IO. Audio-focus loss pauses recording; amplitude read failures produce a zero meter sample without terminating the recording.
8. **Project delete:** Note detachment and project deletion execute inside one Room database transaction.


## Stability/editor decisions — 2026-12-31

- Continue implementation only on `fix/v5-master-stability-editor-ux`; preserve `main`.
- Keep Room database version at 5 and do not alter schema snapshots `1.json`–`5.json`, `data/BackupCodec.kt`, or `security/VaultCrypto.kt`.
- Keep rich-note serialization versioned behind the `RichNoteDocument` model; use plain-text conversion for previews, sharing, and counts so raw Markdown markers are not exposed.
- FTS cancellation is control flow, not a search failure: propagate `CancellationException`; only non-cancellation FTS failures may trigger LIKE fallback.
- Active and archived note flows use the same recovery policy: log non-cancellation failures and emit an empty list rather than terminating collection.
- Diagnostics persistence belongs on `Dispatchers.IO`; UI report reads are memory-only. Crash logs use a background writer while preserving the process uncaught-exception chain.
- `MediaPlayer` instances are thread-confined. Use `prepareAsync()` with callbacks rather than blocking the UI thread in `prepare()`.
- Use Compose `LocalClipboard` and its suspending clipboard API for diagnostic copy actions.
- Mind map, Image/Gallery, and Doodle are explicitly out of scope.

### Vault screen implementation note

- The Settings Vault entry routes to a dedicated full-screen list/editor surface; the encrypted repository remains the sole persistence path.
- Keep crypto and Vault DAO work on the repository's IO dispatcher; never expose Vault content to the public Notes FTS, widgets, reminders, or backup flow.
- Preserve an existing encoded rich body when only title/tags are changed. The current Vault body editor remains plain text pending full rich-editor integration.

### Rich editor implementation decisions

- Inline formatting uses cursor-wrapped markers so a collapsed toolbar action establishes an active typing style; repeating the action inside that span removes it. Supported styles are bold, italic, underline, highlight, and accent color.
- The rich visual transformation preserves source length and uses identity offset mapping; it hides formatting syntax while retaining source offsets. IME composing values are not rewritten by checklist continuation logic.
- Checklist continuation preserves indentation; empty task rows terminate cleanly; both hardware Backspace and soft-input deletion at a task's content start convert the row to a paragraph.
- Public and Vault editors share formatting and history helpers. Vault payload decoding/encoding uses `Dispatchers.Default`; encryption and DAO access remain on the repository's `Dispatchers.IO`.
- The secure window flag is owned by a `DisposableEffect` keyed to the window, hide-preview preference, and Vault unlock state.
