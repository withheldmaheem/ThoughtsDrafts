# ThoughtsDrafts — Task Checklist

Status legend: [ ] Pending · [/] In Progress · [x] Verified & Passing · [~] Replaced by an explicitly approved requirement.

Never remove items. Add new items and use [~] only with an explanation.

## 1. Repository, build and release
1. [x] Create Android application project and package namespace.
2. [x] Stabilize Android SDK / Gradle CI build (Batch C1 run 52041272455 green).
3. [x] Add official Gradle 9.6.0 Wrapper scripts/JAR and pin published distribution SHA-256; CI wrapper validation is enabled.
4. [x] Verify AGP/Kotlin/KSP/Compose/Room compatibility with a green build.
5. [x] CI runs lintDebug, JVM unit tests, instrumentation-source compilation, release assembly and Room schema artifact upload; instrumentation execution remains device-only.
6. [x] Configure optional release signing without committing secrets; unsigned fallback assembled in Batch C1 run 52041272455.
7. [x] Document reproducible wrapper-based build, test, lint and release-assembly commands.

## 2. Shared shell and design system
8. [x] Shared torn-paper ThoughtsDrafts header.
9. [x] Shared recessed Search notes field.
10. [x] Shared horizontal Category chip row.
11. [x] Shared compact content viewport and responsive scrolling.
12. [x] Exactly five tabs: Home, To-Do, Transaction, Project, Settings.
13. [x] Remove duplicate FAB/search/header controls.
14. [x] Paper Cutout Zine + Neumorphism component system.
15. [x] Light theme.
16. [x] Paper theme.
17. [x] AMOLED theme with #000000 and visible 1.dp borders.
18. [ ] Accessibility: contrast, semantics, font scaling and 44–48dp touch targets.
19. [ ] Screenshot regression tests for all five screens and all three themes.

## 3. Home screen
20. [x] Database-backed 3×3 compact paper note grid.
21. [x] Real note title/body/category/tag/date rendering.
22. [x] Note open/edit navigation.
23. [x] Pin/favorite/filter interactions.
24. [x] Empty, loading and error states.
25. [x] Search result integration.

## 4. To-Do screen
26. [x] Persistent task entity and DAO.
27. [x] Task list with due date, priority and category.
28. [x] Completion toggle persisted to database.
29. [x] Sorting/filtering and overdue state.
30. [x] Task create/edit/delete flows.
31. [x] Empty/loading/error states.

## 5. Create / editor
32. [x] Persisted note editor with autosave.
33. [x] Title/body editing and dirty/saved state.
34. [x] Tags and category assignment.
35. [x] Checklist blocks.
36. [x] Code block support.
37. [x] Formatting dock actions (bold/italic/heading/list/code) with EditorFormatting JVM coverage; C2 CI 52043065638 passed.
38. [x] Undo/redo with bounded EditorTextHistory JVM coverage; C2 CI 52043065638 passed.
39. [x] Voice memo recording and playback.
40. [/] Editor accessibility and process-death restoration.

## 6. Project screen
41. [x] Project/folder entity, DAO and repository.
42. [/] 3×2 folder grid backed by real project data.
43. [x] Project open/create/rename/archive/delete.
44. [x] Recent files backed by persisted data.
45. [x] Encrypted Vault entry point and session state.
46. [x] No fabricated folder/file counts.

## 7. Settings
47. [x] Persistent theme selection (Light/Paper/AMOLED).
48. [x] Persist card tilt, density and haptics.
49. [x] Biometric lock setting and enrollment/error states.
50. [x] Vault auto-lock duration and lifecycle handling (Batch C1 CI 52041272455 green; device lifecycle QA pending).
51. [x] Hide previews / secure screen behavior.
52. [x] Real storage/database statistics (Batch C1 CI 52041272455 green; on-device values pending inspection).
53. [x] Export, backup and restore connected to real modules.
54. [x] About/version/build information (Batch C1 CI 52041272455 green).

## 8. Data, database and search
55. [x] Audit NoteEntity fields, indices, IDs and encryption boundary.
56. [x] Add task/project/folder/attachment/voice memo entities as needed.
57. [x] Official Room FTS4 entity using @Fts4(contentEntity = NoteEntity::class).
58. [x] Correct Room-generated FTS rowid/contentEntity mapping.
59. [x] Exclude encrypted Vault notes from FTS by schema/query design.
60. [x] Search query sanitizer and operator/quote edge-case tests.
61. [x] FTS insert/update/delete synchronization and rebuild strategy.
62. [x] DAO search query and paging/filter correctness.
63. [/] Repository APIs and transaction consistency.
64. [x] Injected IO dispatcher abstraction and coroutine test support.
65. [x] Room migrations and exported schema files.
66. [x] Database integrity and data-loss test sources (migration/Room instrumentation compiled in CI 52050887477; execution remains device-only).

## 9. Vault and security
67. [x] Audit VaultCrypto algorithm, nonce/IV and key handling.
68. [x] Isolate Android Keystore behind an interface.
69. [x] BiometricPrompt adapter behind an interface.
70. [x] Vault encrypted persistence separate from searchable plaintext notes.
71. [x] Vault session state and authentication gates.
72. [x] Lifecycle-aware auto-lock.
73. [x] FLAG_SECURE / sensitive-screen preview protection.
74. [x] Key invalidation, authentication failure and recovery behavior.
75. [x] JVM tests for crypto abstractions and Android instrumentation tests for platform adapters.
76. [x] Confirm no Vault plaintext enters FTS, logs, analytics or backups unintentionally.

## 10. Backup, import and export
77. [x] SAF document picker abstraction.
78. [x] Markdown export.
79. [x] JSON export with versioned schema.
80. [x] Encrypted backup format and integrity validation; PBKDF2-HMAC-SHA256 + AES-GCM round-trip, wrong-passphrase and tamper JVM tests passed in C2 CI 52043065638.
81. [x] Restore preview, stable-ID conflict summary and explicit transactional confirmation added; JVM conflict-count test passed, Android UI/device acceptance pending.
82. [x] Encrypted round-trip, wrong-passphrase, tamper and restore conflict-count JVM tests passed in C2 CI 52043065638.
83. [x] Explicit Vault exclusion policy shown in Settings and restore preview; source compiled in C2 CI, device/backup acceptance test pending.

## 11. Voice memo
84. [x] Recorder interface and Android MediaRecorder adapter.
85. [x] Runtime permission rationale and denial handling.
86. [x] Recording lifecycle, pause/resume/stop and interruption behavior (Batch C1 JVM CI passed; microphone interruption QA pending).
87. [x] Audio file persistence and metadata entity.
88. [x] Playback controls and cleanup.
89. [/] JVM tests for recorder coordinator and instrumentation tests for adapter.

## 12. ViewModel, navigation and integration
90. [x] Replace sample UI data with repositories/flows.
91. [x] Replace all empty click handlers with real actions or remove unavailable controls.
92. [x] Implement navigation state and back handling.
93. [x] ViewModel state/events for every screen.
94. [x] Data flow and error handling across Entity → DAO → Repository → ViewModel → UI.
95. [x] Persist settings and restore state after process recreation.

## 13. Automated tests and quality gates
96. [x] Search sanitizer unit tests (quotes, operators, punctuation, blank input, unicode).
97. [x] FTS4 indexing/query and Vault-exclusion instrumentation test sources compile in CI 52050887477; execution remains device-only.
98. [x] Repository coroutine/dispatcher tests.
99. [/] NotesViewModel instrumentation test added with in-memory Room; source compilation passed in CI 52043065638, execution device-only.
100. [x] Vault crypto/key adapter tests.
101. [x] Task and note persistence tests.
102. [x] Backup/export/restore tests.
103. [x] Voice memo coordinator tests.
104. [/] Five-tab Compose navigation smoke test added; source compilation passed in CI 52043065638, execution device-only.
105. [ ] Light/Paper/AMOLED screenshot regression tests.
106. [x] Full verification: :app:compileDebugKotlin and :app:testDebugUnitTest.
107. [ ] Instrumentation suite on emulator/device.
108. [ ] Final accessibility, privacy and performance audit.

## 14. Current execution queue
109. [x] Replace unavailable Briefcase icon with Folder in ThoughtsDraftsApp.kt; baseline compile passed in CI run 52018031376.
110. [x] Remove compileSdkMinor=1 to match API 36; baseline compile passed in CI run 52018031376.
111. [x] Resolve Biometric compatibility on compileSdk 36: run 52015013723 confirms 1.4.0 requires API 36.1; run 52015609348 confirms 1.3.0 is unavailable; biometric 1.1.0 resolved and baseline compile/tests passed in run 52018031376.
112. [x] Implement Room FTS4 with a data-preserving non-Vault content entity boundary; Slice 1 CI passed.
113. [x] Implement FTS query sanitizer and Unicode/operator tests; Slice 1 CI passed.
114. [x] Inject CoroutineDispatcher in repository and add repository tests; Slice 1 CI passed.
115. [x] Add ViewModel state/filter instrumentation tests and lifecycle-aware UI collection; test sources compile in CI 52050887477, execution remains device-only.
116. [x] Wire DataStore preferences and theme selection into UI; Batch 2 source committed, CI pending.
117. [x] Remove sample/fake content, hardcoded counts and empty handlers; Batch 2 source committed, static source scan clean, CI pending.
118. [x] Apply theme-aware colors and selected Neumorphic modifiers; Batch 2 source committed, CI pending.
119. [x] Add JVM sanitizer/repository tests and verify compileDebugKotlin + testDebugUnitTest; Slice 1 CI passed in runs 52020302151 and 52020296588.
120. [x] Run source grep audit; main source scan found no empty onClick/clickable handlers or sampleNotes in rewritten UI.

121. [x] Lock Vault schema boundary in DECISIONS.md: separate ciphertext-only vault_notes table/entity, never indexed by FTS4.

122. [x] Audit current v1 Vault representation: inVault is a Boolean on plaintext-capable NoteEntity; migration must fail closed when legacy Vault rows exist.
123. [x] Generate and commit actual Room v1 schema export from KSP; artifact room-schemas-52018911267.
124. [x] Implement transactional MIGRATION_1_2 and tests; Slice 1 CI compiled tests successfully.
125. [x] Add ciphertext-only Vault entity/table and ensure no FTS content/index relationship exists; Slice 1 CI passed.
126. [x] Implement Room FTS4 with unicode61 tokenizer and safe Unicode query sanitizer; Slice 1 CI passed.
127. [x] Inject repository dispatcher and add kotlinx-coroutines-test based JVM repository tests; Slice 1 CI passed.

128. [x] Capture generated Room v1 schema as a CI artifact before authoring MIGRATION_1_2; artifact room-schemas-52018911267 inspected.
129. [x] Slice 1 database implementation committed; CI and v2 schema artifact verified green.

130. [x] Confirm kotlinx-coroutines-test resolves and sanitizer/repository JVM tests pass in Slice 1 CI.
131. [x] Capture and inspect generated Room v1 schema artifact; artifact room-schemas-52018911267.


132. [x] Verify Slice 1 CI: app build, JVM unit tests and Android instrumentation source compilation passed in runs 52020302151 and 52020296588.
133. [x] Confirm generated v2 schema appears in room-schemas-52020302151 and review Room identity, FTS createSql and all four sync triggers; exact 2.json added to repository.
134. [/] Execute Android migration tests on emulator/device; CI currently compiles instrumentation sources only.
135. [x] Implement Batch 2: themes/UserPreferences/FLAG_SECURE/branding, remove sample content/empty click handlers and use AutoMirrored NoteAdd.

136. [x] Verify Batch 2 CI run 52022135345: build, JVM unit tests, androidTest compilation and generated Room schema artifact.
137. [/] Execute Room migration/FTS instrumentation tests on emulator/device.
138. [ ] Perform UI screenshot/accessibility regression across Light, Paper and AMOLED; verify FLAG_SECURE behavior on a physical device.


## Batch 2 / Batch 3 execution record (2026-12-27)
139. [x] Batch 2 CI completed green: run 52022135345; Room schema artifact room-schemas-52022135345 uploaded.
140. [x] Implement SAF backup/restore for Markdown, versioned JSON and ZIP; validate payloads and restore notes/tasks transactionally; add JVM round-trip/validation tests.
141. [x] Implement .m4a MediaRecorder, runtime microphone permission, real amplitude/playback state and controller JVM tests.
142. [x] Implement BiometricPrompt Vault unlock, ProcessLifecycleOwner auto-lock, ciphertext-only repository boundary and no plaintext logging.
143. [x] Close To-Do create/priority, editor Pin/Archive, Project category navigation and search-to-Home UX gaps.
144. [x] Replace androidTest assets srcDir with directories API; add required lifecycle-process and JSON test dependencies.
145. [x] Verify Batch 3 Gradle build, JVM tests, androidTest compilation and Room schema artifact in its single CI run.
146. [ ] Exercise SAF flows, microphone permission/record/playback, biometric success/failure and background auto-lock on emulator/device.


## Batch 3 CI correction (2026-12-27)
147. [x] Fix VaultRepositoryTest JUnit initialization; Batch 3 correction run 52024797630 reported green by owner.
148. [x] Confirm Batch 3 correction CI green before Batch 4 (run 52024797630).
149. [x] Batch 4: enforce 16 MiB per-entry / 24 MiB total streamed ZIP decompression caps; add oversized ZIP and unsupported-entry tests.
150. [x] Batch 4: use MutableStateFlow.update for all VoiceMemoController state transitions; ignore late meter samples after stop.
151. [x] Batch 4: add official Gradle 9.6.0 wrapper scripts/JAR and published distribution checksum; CI validates the wrapper JAR.
152. [x] Batch 4: sync README and add CI lintDebug + unsigned assembleRelease checks (pending Batch 4 CI result).
153. [x] Batch 4: document device-only migration, BiometricPrompt, FLAG_SECURE, SAF, microphone/audio and visual/accessibility validation (execution still pending).

154. [x] Batch 4 source-review correction: rename the local VaultCrypto payload slice to encryptedBytes to avoid shadowing the ciphertext parameter; await the final CI run.


## Expanded Batch 4 UI completion
- [x] Add unlock-only Vault create/view/delete UI backed by encrypted VaultRepository; clear decrypted list and composer state on lock (CI pending).
- [x] Add repository tests for unlocked listing, locked clearing and delete behavior (CI pending).
- [x] Apply dot-grid canvas (not AMOLED), masking tape on pinned cards, semantic category/project accents and Zine waveform accents (CI pending).
- [x] Document note-linked `.m4a` attachments as a future Room schema v3 follow-up.
- [ ] Execute real-device/emulator acceptance: NotesDatabaseMigrationTest, BiometricPrompt, FLAG_SECURE, SAF, microphone recording/playback and Vault auto-lock UI behavior.


## UI smoothness pass (2026-12-27)
- [x] Set system-bar icon contrast dynamically: dark icons in Light/Paper, light icons in AMOLED.
- [x] Preserve SAF import format and navigation/search/filter state with rememberSaveable.
- [x] Add a 150 ms Crossfade between all five tab contents.
- [x] Apply IME insets and editor scrolling so Save note and VoiceMemoPanel remain reachable; keep To-Do input visible on compact screens.
- [x] Require confirmation before deleting ordinary notes or encrypted Vault notes.
- [ ] Verify this pass with one CI run, then exercise SAF rotation, keyboard/scroll behavior, all three themes and both delete dialogs on a physical device.


## rememberSaveable import correction (2026-12-27)
- [x] Correct MainActivity.kt and ThoughtsDraftsApp.kt to import androidx.compose.runtime.saveable.rememberSaveable.
- [x] Re-run CI against the correction commit; run 52050887477 confirmed Kotlin compilation, JVM tests, androidTest source compilation, lint, unsigned release assembly and Room schema artifact.
- [ ] Recheck the five UI smoothness changes on a physical device after CI.


## rememberSaveable dependency fix
- [x] Add the runtime-saveable artifact to the version catalog and app implementation dependencies.
- [x] Verify the corrected dependency graph and Kotlin compilation in a fresh CI run; device QA remains separate.


## Main-only Debug APK artifact
- [x] Add upload-artifact@v4 step for `app/build/outputs/apk/debug/*.apk` with exact push + refs/heads/main guard, run-specific artifact name, error on missing file and 30-day retention.
- [x] Verify workflow-change CI on the feature branch; feature/PR runs must not upload APK.
- [ ] Merge approved PR after green CI and verify the main push run publishes `thoughtsdrafts-debug-apk-...`.
- [ ] Download artifact and confirm it contains the Debug APK.


## v2.0 Batch A — calm tactile motion (2026-12-27)
- [x] Create shared `MotionSpecs.kt` with calm press, selection, page, waveform and security timing constants; Compose motion follows system Animator duration scale.
- [x] Integrate press-scale + preference-gated haptic feedback, selected-chip pop, animated page fade/slide, lazy item placement, completed-task opacity/strike, selected navigation icon scale/indicator, and unlock-only Vault panel reveal.
- [ ] Complete remaining detailed motion polish: press shadow-depth collapse, card straighten/lift, animated tape entry/exit, focus-sensitive search recess + clear affordance, drawn checkmark/strike progression, priority-pill entry, waveform interpolation/recording pulse, save-state morph and animated Vault lock test.
- [x] Run the corrected Batch A CI on `feat/v2-motion-and-checklist-complete`; the first run 52032587737 failed at Kotlin compilation because `animateItem` was incorrectly imported as a top-level extension. The scope receiver supplies it; imports have been removed. Verify build, JVM tests, androidTest source compilation, lint, release assembly and schema artifact.
- [ ] Device QA: animator scale 0/1/10, haptics preference, AMOLED no-shadow behavior, navigation/press feel, Vault lock instant hide and visual regressions.
- [x] Historical: Debug APK upload was main-only at that stage. Superseded by the current workflow allowlist for main, v4 and feat/ui-ux-and-audit-fixes.


## Phase 0 source audit (2026-12-27)
Sections 2–13 (items 8–108) were audited against the source. The Phase 0 backup import fix and the then-current main-only APK guard were merged in commit 8c414764c97ff9a82bfbf6bf52e60337435cedd3 after green CI run 52034245943. The guard was later expanded to selected feature branches; this does not change the v2 Batch A status or imply device verification.
- Shared shell, three themes, five destinations, notes/tasks flows, FTS4, repository dispatcher, ciphertext-only Vault storage, SAF backup formats and MediaRecorder/MediaPlayer adapters exist in source.
- Partial gaps remain in compact 3×3 layout, note metadata, task edit/delete/due-date UX, editor autosave/history/formatting, dedicated Project persistence, settings statistics/About, encrypted backups, voice memo metadata/pause-resume, and broader ViewModel/Compose/accessibility tests.
- Android instrumentation source compilation is not execution. Migration, crypto, biometric, FLAG_SECURE, SAF provider, audio and screenshot acceptance remain device-only.
- Phase 0 CI run 52034245943 passed before merge. v2 Batch A CI run 52032882356 passed on its original feature-branch tree; a post-sync run is required before Batch B.

## Batch B — Home, To-Do, Editor and Project (2026-12-27)
- [x] Restore the PR #2 audited status markers for numbered items 8–108; preserve all v2 Batch A notes.
- [x] Home: explicit loading/error/empty states and persisted title/body/category/tags/updated date.
- [x] To-Do: edit/delete confirmation, due-date picker, overdue state, category and loading/error/empty states.
- [x] Editor: saveable draft fields, saveable tab state, dirty BackHandler warning, debounced autosave, dirty/saved indicator, Undo/Redo history and Markdown formatting dock.
- [x] Persist note-linked .m4a attachment metadata and remove associated files when a note/attachment is deleted.
- [x] Add ProjectEntity, DAO/repository lifecycle actions, persisted recent notes and Settings-linked encrypted Vault entry point.
- [x] Room MIGRATION_2_3 adds tags/projects/voice_memos without rebuilding notes_fts or modifying vault_notes; 2→3 migration test source compiles in CI; instrumentation execution remains pending.
- [x] KSP-generated schema 3.json was generated by CI run 52036792149, inspected, and committed byte-for-byte from the staging branch; final target-branch CI remains pending.
- [ ] Physical-device migration, editor process-death, voice attachment, theme/accessibility QA.


## Batch C1 — source implementation (2026-12-27)
- [x] Persist/apply Vault auto-lock duration (Immediate / 1 min / 5 min), cancel pending lock on foreground and dispose lifecycle callbacks; Batch C1 CI 52041272455 green, device lifecycle QA pending.
- [x] Add actual database/WAL/SHM and voice-memo disk usage plus BuildConfig version/build panel; Batch C1 CI 52041272455 green.
- [x] Add optional env/untracked-keystore.properties release signing with unsigned fallback; Batch C1 release assembly passed in CI 52041272455.
- [x] Add MediaRecorder pause/resume with API 26+ guard, monotonic active-time accounting and JVM test; Batch C1 JVM CI passed, device microphone validation pending.
- [x] Tighten APK upload guard to push + refs/heads/main; feature-branch CI 52041272455 completed without an APK artifact.
- [ ] Verify foreground cancellation, immediate/delayed Vault lock, MediaRecorder interruption, microphone permission and Settings disk figures on emulator/physical device.


## v2.0 Batch C2 — source implementation (2026-12-27)
- [x] Remove redundant migration-test non-null assertion; C2 CI 52043065638 passed with no compiler/lint warning lines.
- [x] Add passphrase encrypted backup with PBKDF2-HMAC-SHA256 (210,000 iterations) and AES-256-GCM; encrypted round-trip, wrong-passphrase and tamper JVM tests passed in CI 52043065638.
- [x] Wire encrypted SAF export/import and clear transient plaintext buffers; Vault notes/ciphertext remain excluded from all backups.
- [x] Add stable-ID conflict preview and explicit confirmation before transactional Room merge.
- [x] ProjectRepository fake-DAO JVM tests passed; ProjectDao in-memory Room instrumentation test source compiled in CI 52043065638 (device execution pending).
- [x] Add bounded EditorTextHistory and EditorFormatting helpers with JVM Undo/Redo/formatting tests.
- [/] In-memory Room NotesViewModel instrumentation test and five-tab Compose navigation smoke test compiled in CI 52043065638; execution device-only.
- [x] Final C2 CI run 52043065638 passed: Debug build, lint, JVM tests, androidTest source compilation, Release assembly and Room schema artifact upload. Initial run 52042708717 failure was corrected in commit 6f71d960.
- [ ] Execute instrumentation/device checks: ProjectDao, NotesViewModel, five-tab navigation, SAF import/export, wrong-passphrase UI, restore preview/merge, migration and visual/accessibility regression.

- [x] Correct AndroidViewModelFactory compatibility and replace deprecated Compose junit4 rule; C2 CI run 52043065638 compiled all added test sources without compiler/lint warnings.

## Pass 1 + Pass 2 final verification (2026-12-27)

- [x] Close Pass 1 source fixes: editor state/history and dirty autosave, cached date formatting, navigation/data-loss handling, VoiceMemo lifecycle/attachment/playback cleanup, Keystore/biometric/SAF safeguards, IO-backed storage metrics, search debounce and rendering/performance improvements.
- [x] Close Pass 2 source fixes: TextFieldValue selection-aware inline/block formatting, bounded undo/redo, project assignment and live DAO counts, project note filtering, archived notes/projects with one-tap unarchive, shared MotionSpecs, lazy row placement animation and interactive accessibility labels/touch targets.
- [x] Add/expand JVM tests for editor selection/history bounds, voice memo rapid stop/pause-resume/empty-file cleanup, BackupCodec malformed/oversized/unsupported payloads, Vault key invalidation recovery, and note/project detach/unarchive/count flows.
- [x] Verify full CI run 52050887477 on commit 080a4200165132d171eb3e39d44e4bb6d81946db: assembleDebug, testDebugUnitTest, compileDebugAndroidTestKotlin, lintDebug and assembleRelease all passed; Room schema artifact uploaded.
- [x] Confirm feature-branch workflow skipped the main-only Debug APK upload step.
- [ ] Device/emulator acceptance remains separate: migration/FTS execution, microphone permission/interruption and real playback, biometric/auto-lock/FLAG_SECURE, SAF provider flows, process-death behavior, touch/contrast/font-scale and Light/Paper/AMOLED screenshot regression.

## Paper Cutout Zine UI pass (2026-12-27)
- [x] Implement the Paper/Light/AMOLED design-token foundation, reusable torn-paper/tape/folder vector surfaces, custom shell controls, pastel Home and To-Do surfaces, editor paper card and waveform, Project folder tiles, and pastel Settings panels; source compiled and quality gates passed in CI run 52084622073.
- [ ] Complete physical-device visual regression for all five screens, exact spacing/color comparison, system animator scales (0/1/10), accessibility/font scaling, and AMOLED privacy checks.


## V3 reader/editor and transaction release audit — 2026-12-29

- [x] Establish `feat/v3-reader-editor-transactions` as the active feature branch; preserve `main` and do not create additional branches without approval.
- [x] Implement the five-destination shell: Home, To-Do, Transaction, Project and Settings.
- [x] Implement the full-screen note reader/editor with View/Edit modes, undo/redo, checklist interaction, formatting and local reminders.
- [x] Implement offline Income/Expense transactions, monthly summaries, Quick Add, Home ledger integration and integer minor-unit storage.
- [x] Add Font Size, Layout, Grid/List View Mode and currency preferences.
- [x] Upgrade Room to schema v5 and retain exported snapshots 1.json–5.json.
- [x] Add FTS4 tags indexing with the Room migration and migration test source.
- [x] Add the VaultNotePayload v1 envelope for title/body/tags while retaining legacy body-only decode compatibility.
- [x] Add ReminderBootReceiver reboot rescheduling and persisted request-code mapping.
- [x] Preserve VaultCrypto AES-256-GCM/Keystore and BackupCodec contracts.
- [x] Remove unused legacy ThoughtsDraftsApp.kt after source reference checks.
- [x] Baseline CI run #300 (52403198158) passed Debug build, JVM unit tests, Android-test compilation, lintDebug, Release assembly and schema artifact upload at 54febae6b3636c7f7cbc9c038544ca33bdfe9dbd.
- [ ] Verify the current pending-delete feed filtering/open guards, Settings Vault v1 encoding consistency and attached-audio Vault warning with a fresh CI run.
- [ ] Execute Room migration/instrumentation tests on an emulator or physical device (source compilation is not execution).
- [ ] Validate reboot reminder delivery, notification permission denial/grant, exact-alarm fallback and alarm cancellation on API 26–36 devices.
- [ ] Complete TalkBack, large-font, touch-target, Light/Paper/AMOLED screenshot and visual regression QA on device.
- [ ] Evaluate and test R8 minification/resource shrinking for Release before enabling it.
- [ ] Extract TransactionRepository only after a non-breaking interface and test plan are agreed.
- [ ] Evaluate encrypted voice memo support in Vault before changing the Vault payload/audio storage contract.

## Next Feature Plan

1. **TransactionRepository:** extract DAO access behind a repository consistent with NotesRepository/ProjectRepository, with fake-DAO JVM tests and no UI contract change.
2. **Compose screen decomposition:** split the large ThoughtsDraftsAppV3 shell/settings responsibilities into focused composables while preserving layout, motion, accessibility and state ownership.
3. **Encrypted Vault audio:** design authenticated encryption, key lifecycle, attachment metadata, migration and backup semantics before implementation; until then, keep the explicit audio-loss warning.
4. **Release hardening:** trial R8 minification and resource shrinking with explicit Room/serialization/biometric keep rules and full Release verification before enabling.
5. **Device acceptance:** complete reminder reboot/permission, migration, biometric lifecycle, audio, TalkBack and theme/font-scale QA across supported API levels.


## Motion implementation pass — 2026-12-29

- [x] Add shared MotionSpecs timings, springs, haptic tick and bounded shake helper; preserve the pre-existing press/selection/navigation modifiers.
- [x] Add Home shell/navigation/search/Undo/ledger/filter/FAB/card/empty-state motion and immediate pending-delete/preview hiding.
- [x] Add Reader/Edit/palette/top-action/dock/checklist/audio/reminder/voice-memo motion.
- [x] Add transaction month/counter/filter/list/quick-add/category/error motion.
- [x] Add To-Do completion strike/fade delay, project folder/progress/selection transitions, archive slide-out and lock/unlock icon behavior.
- [x] Add theme-token interpolation, settings segmented selectors/font preview, existing PaperPillToggle integration, secure Vault reveal, encrypted passphrase visibility and restore feedback.
- [x] Keep development on `feat/v3-reader-editor-transactions`; do not create a branch or change `main`.
- [x] Preserve Room schema snapshots `1.json`–`5.json`, `BackupCodec` and `VaultCrypto` contracts (none of these files/contracts were modified in this pass).
- [x] Verify `:app:assembleDebug :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug` in GitHub Actions run #356 (52411568017).
- [x] Verify `:app:assembleRelease` in GitHub Actions run #356 (52411568017).
- [x] Obtain fresh CI run #356 (52411568017): Debug build/test/lint/Android-test compilation and Release assembly passed.
- [ ] Device/emulator QA: Animator duration scale 0, lock/background/auto-lock instant hide, hidePreviews instant redaction, Undo timeout, touch targets, TalkBack, and Light/Paper/AMOLED visual regression.
- [ ] Verify actual voice memo pause/resume semantics, reminder delivery, and restore progress/success behavior on device.

Implementation and CI checks are marked [x] where verified. Device/instrumentation checks remain pending; Android-test source compilation is not the same as executing instrumentation tests.


## V3 follow-up motion audit fixes — 2026-12-29

- [x] Keep Home empty-state content centered above the list/grid using a shared full-size Box.
- [x] Remove the snackbar action-label non-null assertion.
- [x] Restore enter transitions for Undo snackbar and paper palette with MutableTransitionState; animate backup status changes with AnimatedContent.
- [x] Mount Vault reveal AnimatedVisibility independently of the locked/unlocked branch; keep ExitTransition.None for instant lock hiding.
- [x] Group project folder rows into one animated LazyColumn item to eliminate phantom gaps while a project is selected.
- [x] Guard empty SettingLineV3 options and use a 48dp segmented control height.
- [x] Hoist transaction chip animated colors out of Modifier expressions.
- [x] Verify debug tasks and Release assembly in Android CI run #356 (52411568017); run passed. Android-test sources compiled, but instrumentation was not executed on an emulator/device.
- [ ] Complete physical-device visual, accessibility and Vault lock/hidePreviews instant-redaction acceptance.


## v4 editor UX normalization — \`feat/v4-editor-ux-normalize\`

### Implemented in this branch
- [x] Horizontal top-right action rows; 48dp controls and coral Save pill.
- [x] Guard empty-note sharing.
- [x] Weighted editor content and dock-owned navigation/IME insets; retain edge-to-edge and adjustResize.
- [x] Paper-Zine dock with Voice, Checklist, Color, and formatting-strip toggle.
- [x] Automatic RECORD_AUDIO request on Voice activation, inline denial state, and Settings deep link for permanent denial.
- [x] Debounced autosave, Back save, and ON_PAUSE/ON_STOP save hooks; skip empty new drafts while allowing empty edits to existing notes.
- [x] Restored torn-paper header across the main shell.
- [x] 20 background / 8 text palette resolver, Auto WCAG contrast selection, legacy color decoding, and \`BG_KEY|TEXT_KEY\` storage.
- [x] Home first-line title fallback, display-only Markdown cleanup, color-aware cards, list/grid control, sort preference, recent-search persistence/clear, matched-substring highlighting, and clickable tag-to-search navigation.
- [x] Checklist grouping, checked-item delete with Undo snackbar, all-checked title treatment in reader/Home, and Enter continuation helper.
- [x] Markdown heading/bold/italic/inline-code/bullet reading preview.
- [x] Four note templates and offline calendar diary.
- [x] Quick-capture and sticky-note RemoteViews widgets; widget queries are restricted to regular notes.
- [x] Removed cancellable delayed task completion mutation; completion now persists immediately.
- [x] Consolidated minor-unit formatting in TransactionMath.
- [x] Removed a release-signing non-null assertion; release shrinking remains disabled pending keep-rule verification.
- [x] Added focused palette, card-presentation/search-highlight, checklist, and Enter-continuation unit tests.

### Not yet implemented / not claimed complete
- [ ] Home long-press multi-select action bar (Pin / Color / Move to Project / Archive / Delete).
- [ ] Home list-card and Transaction-row SwipeToDismissBox gestures with full directional Pin/Archive/Delete actions.
- [ ] A full visual contrast audit for all manually selected text/background combinations (Auto is covered by unit tests).
- [x] Scanned all 61 Kotlin files under `app/src`; no Navigation Compose references found, then removed the dependency from `app/build.gradle.kts`.
- [ ] Compiler-warning review for all prior audit warnings and full R8/ProGuard keep-rule validation.

### Verification
- [ ] \`./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug\`
- [ ] \`./gradlew :app:assembleRelease\`
- [ ] Confirm current-head GitHub Actions run is green and inspect artifacts.
- [ ] Device checks: keyboard/IME gap, RECORD_AUDIO dialog and permanent denial, widget add/resize/update/open, Room v4→v5 migration, animator scale 0, Vault 0ms lock.


## v4 follow-up completion record (2026-12-29)
- [x] Fix dark-background editor text, cursor, and placeholder colors; remove nested editor weight.
- [x] Apply navigation-bar insets to the floating Edit pill.
- [x] Use Home's first-line title fallback in View Mode.
- [x] Toggle Voice strip only when recording is not active.
- [x] Clear sticky-widget preference keys from onDeleted; use deterministic request codes and warm DEFAULT paper.
- [x] Replace deprecated ReceiptLong icon reference.
- [x] Add Home multi-select, batch Pin/Color/Move/Archive/Delete actions, and five-second Undo for archive/delete.
- [x] Add conservative Home List and Transaction swipe actions with transaction restoration through the existing Undo callback.
- [x] Add Calendar Diary shortcut to the Projects utility row.
- [x] Add JVM tests for batch note transforms and widget request-code/key helpers.
- [x] Record R8 status: release minification and resource shrinking are disabled; keep rules are not yet validated.
- [ ] Run current-head CI and confirm Debug APK upload; record exact result.
- [ ] Device checks: keyboard/IME gap, RECORD_AUDIO dialog and permanent denial, widget add/resize/delete, dark-note typing readability, multi-select and swipe feel, Room v4→v5 migration, animator scale 0, Vault 0ms lock.
## Main merge record — 2026-12-29

- [x] Merge `feat/v3-reader-editor-transactions` into `main` via PR #8 without force-pushing or deleting the feature branch.
- [x] Merge commit: `cc132a376561e9e8145522bb20634435bdc3414a`.
- [x] Preserve Room schema snapshots `1.json`–`5.json`, `BackupCodec`, and `VaultCrypto`; no protected files were deleted in the merge.
- [ ] Confirm main-branch Android CI completes and uploads the Debug APK artifact.


## UI/UX and audit remediation — feat/ui-ux-and-audit-fixes (2026-12-29)

### Branch and protected contracts
- [x] Create feat/ui-ux-and-audit-fixes directly from main commit 0d03b75775ca927c3b05aee1e29bed4e4c9594c1.
- [x] Keep main, feat/v3-reader-editor-transactions and feat/v4-editor-ux-normalize out of scope.
- [x] Preserve Room schema snapshots 1.json–5.json, data/BackupCodec.kt and security/VaultCrypto.kt.
- [ ] Verify zero !!, zero unconditional AnimatedVisibility(true), no Navigation Compose and no deprecated ReceiptLong references across all production Kotlin files.

### Privacy, correctness and restore
- [ ] Verify widget and notification hidePreviews redaction on Android devices.
- [ ] Verify stale alarm intents are rejected and rescheduled alarms are delivered correctly.
- [ ] Verify four-type restore preview and post-restore widget refresh on device.
- [ ] Execute Room v1→v5 migration instrumentation, including fail-closed legacy Vault rows.
- [ ] Verify project detach/delete rollback behavior with Room instrumentation.
- [ ] Verify Home, Project and Recent pending-delete filtering plus Undo and open guards.

### Voice memo and editor
- [x] Execute JVM tests for voice normalization, labels, controller lifecycle, metering exceptions, pending-pause stop race and disposal finalization.
- [ ] Verify MediaRecorder start/stop/pause/resume/play on physical Redmi/Xiaomi, Realme, Samsung and emulator hardware where available.
- [ ] Verify audio-focus loss auto-pause and manual resume.
- [ ] Verify Gemini-style waveform motion and 45ms meter sampling on a physical device.
- [ ] Verify playback errors are surfaced without crashes and metadata loading remains off the main thread.

### UI/UX and accessibility
- [ ] Verify 60dp Paper-Zine header spacing and torn-paper visual on Light/Paper/AMOLED.
- [ ] Verify Home pull-down search reveal/collapse feel, tag navigation and focus/query keep-open behavior.
- [ ] Verify search never appears on To-Do, Transaction, Project, Settings or the full-screen editor.
- [ ] Verify dark-note text readability, editor bottom dock IME insets and View-mode Edit pill insets.
- [ ] Verify 48dp touch targets, TalkBack semantics, large font scaling and no clipped labels.
- [ ] Verify Animator duration scale 0 behavior and Vault 0ms lock/redaction.

### Build and release
- [x] Run ./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug — CI run 52521126624 passed.
- [x] Run ./gradlew :app:assembleRelease — CI run 52521126624 passed.
- [x] Confirm feature-branch GitHub Actions run 52521126624 passed and Debug APK artifact 18144157803 was uploaded.
- [x] Keep R8 minification and resource shrinking disabled; no verified keep-rule set exists yet.
- [ ] Physical-device checks remain pending until performed; Android-test source compilation does not count as instrumentation execution.


## Stability/editor completion gate — 2026-12-31

### Implemented in code (still require CI confirmation on the final SHA)
- [x] Versioned rich-note document model and plain-text conversion exist.
- [x] FTS search fallback preserves LIKE fallback behavior; cancellation is rethrown.
- [x] Active and archived note flows share cancellation-safe recovery and diagnostic callbacks.
- [x] Transaction amount limits/overflow guards and related JVM tests exist.
- [x] Diagnostics persistence is dispatched to `Dispatchers.IO`; UI reads use the in-memory snapshot.
- [x] Voice playback uses asynchronous `MediaPlayer.prepareAsync()` with prepared/error/completion callbacks.
- [x] Compose diagnostics copy uses the newer suspending `LocalClipboard` API.
- [x] Protected Room schema, backup codec, vault crypto, and database version constraints remain in force.

### Still required before 100% completion
- [ ] Finish persistent active typing styles, selection formatting, rich undo/redo, and checklist keyboard behavior in the editor.
- [ ] Verify Bengali/IME composition and cursor mapping with robust tests and physical devices.
- [ ] Finish the dedicated full-screen Vault Notes list and private rich editor; verify lifecycle-safe `FLAG_SECURE`.
- [ ] Complete the inline nameless audio pill and real-amplitude waveform UX.
- [ ] Complete remaining ViewModel, Vault, transaction, and serialization regression coverage.
- [ ] Complete performance, animation, accessibility, and static-hygiene audits.
- [ ] Run all five CI stages green on the final commit and confirm the Debug APK artifact.
- [ ] Perform Xiaomi/MIUI physical-device QA.

Do not mark any unchecked item complete based on source inspection alone. Do not add Mind map, Image/Gallery, or Doodle.

### Vault UI progress

- [x] Dedicated full-screen Vault Notes list, search, create/edit/delete actions, lock action, and Back navigation are implemented.
- [x] Vault save/delete actions use the existing encrypted repository path; existing rich body is preserved for metadata-only edits.
- [ ] Full WYSIWYG rich editor inside Vault (selection styles, persistent typing styles, history, IME/checklist behavior).
- [ ] Verify `FLAG_SECURE` transitions on real devices and across Activity lifecycle/configuration changes.

### Latest code-level completion update

- [x] Public editor cursor-anchored active formatting for bold/italic/underline/highlight/accent and selection-based formatting.
- [x] Rich note serialization imports/round-trips the added inline styles; view/share/count paths remove raw markers.
- [x] Shared undo/redo history is wired in the public and private editor surfaces.
- [x] Checklist Enter continuation preserves nested indentation; empty-row Enter, hardware Backspace, and soft-keyboard marker deletion are guarded. IME composing text is not rewritten.
- [x] Dedicated full-screen Vault list and rich private editor with search, create/edit/delete, lock, and Back navigation.
- [x] `FLAG_SECURE` is applied/cleared through a Compose lifecycle effect; repository encryption and DB operations remain off main.
- [x] Audio amplitude waveform, nameless attachment playback controls, record/stop morph, keyboard dismissal, and asynchronous playback preparation are wired.
- [x] Active/archived Flow recovery regression tests and FTS fallback/cancellation tests added.
- [x] All five root documentation files updated to reflect current implementation and remaining verification.

### Still required before release sign-off

- [ ] Final five-stage GitHub Actions run green on the final commit, with Debug APK artifact confirmed.
- [ ] Complete animation/reduced-motion/accessibility audit and performance profile on mid-range hardware.
- [ ] Physical Xiaomi/MIUI QA for Bengali IME composition, checklist soft-keyboard behavior, SAF ZIP, microphone lifecycle/waveform, Vault `FLAG_SECURE`, and Back navigation.


## Audit remediation — 2027-01-02
- [x] Preserve archived state when editing notes (F6; source change committed, CI pending).
- [x] Redact exception messages from diagnostics (O14; source change committed, CI pending).
- [x] Gate biometric-lock disable on Vault unlocked state and lock session when enabling (F1; CI pending).
- [x] Move Vault auto-lock observer to Application / ProcessLifecycleOwner and validate elapsedRealtime (F9; CI/device QA pending).
- [x] Restore reminders on boot, package replacement and exact-alarm permission grant; exact scheduling on API 26–30 and permitted API 31+ (F10/O5; inexact fallback implemented; settings prompt still pending).
- [x] Normalize blank titles in backup export snapshots without changing BackupCodec (F7; export test pending).
- [x] Run complete Gradle test, Android-test compilation, lint, Debug APK and Release assembly CI on audit/full-codebase-remediation (run #1021 / 53328457043 passed; Debug APK and Room schema artifacts uploaded).
- [ ] Complete remaining P0/P1/P2/P3 audit findings and regression tests before release.
### Implemented source fixes (2027-01-02; verification pending)
- [x] F1 biometric-lock disable gate and immediate VaultSession lock on enable.
- [x] F2 all four undo snackbar paths use timeout cancellation instead of a sibling delay.
- [x] F3 Back no longer clears pending-delete UI without cancelling the deletion.
- [x] F4 archived selection offers Unarchive; pinning preserves archived state.
- [x] F5 Transaction Quick Add request is consumed after opening.
- [x] F6 editor preserves the archived flag.
- [x] F7 blank note titles are normalized only in the export snapshot; export test still pending.
- [x] F9 Application-owned ProcessLifecycleObserver uses elapsedRealtime; automated timing test still pending.
- [x] F10/O5 reminder restore covers boot, package replacement and exact-alarm grant; API 26–30 exact alarms and API 31+ fallback are implemented. Settings permission prompt still pending.
- [x] O3 remove duplicate Home substring filtering after FTS/LIKE results and add “No matches” state; FTS regression tests still pending.
- [x] O4 load the persisted category for reminder/widget-opened notes.
- [x] O6 stop active recording on lifecycle ON_STOP; device/background delivery QA still pending.
- [x] O11 restore Material ripple and default focus indication; explicit 2dp focus ring still pending.

### Still open
- [x] O1 move up-to-80-entry editor undo/redo history from rememberSaveable into NotesViewModel, retaining only a lightweight draft ID.
- [x] O2 lossless RichNoteDocument-to-Markdown Vault edit serialization and round-trip tests.
- [x] O7 Vault plaintext draft memory-only state, immediate clearing on lock, and unsaved Back confirmation.
- [x] O8 unified export action with encrypt-toggle behavior and passphrase confirmation; CI #1017 passed.
- [x] O9 displayed-month transaction query for Diary; O10 convert Diary sheet to one LazyColumn.
- [x] O11 Settings segmented controls and toggles expose explicit 2dp focus rings plus RadioButton/Switch roles, selected/on-off descriptions and readable labels; device TalkBack/focus traversal QA remains.
- [x] O12 reminder storage is epoch milliseconds only; null/non-positive values are invalid, and positive values are never guessed as seconds. Local picker-date conversion and unit tests cover the policy.
- [x] O13 reminder picker preserves existing local date/time and session-keyed dialog visibility; Activity recreation/rotation still needs device verification.
- [x] O15 in-memory ViewModel retention and empty-output cleanup; CI #1017 passed.
- [x] O16 scanned all 88 app Kotlin source/test files; BatchBEditorContent had only its own declaration and was removed.
- [/] F11 widget privacy/theme, responsive Project grid, 48dp To-Do targets, custom-control semantics and WCAG-AA fallback for manual note text/background combinations are implemented and unit-tested; visual typography/card sizing, motion and widget acceptance still require emulator/device QA.
- [x] O16 reference audit: scanned all 88 Kotlin source/test files; no call sites or test references remained after deleting the unused editor.
- [/] F11 follow-up: widget setup redacts titles/previews while preferences load fail-closed; hidden/empty surfaces follow Light/Paper/AMOLED; Project grid adapts to width; To-Do chips are 48dp and overflow controls have item-specific labels. Contrast/semantics regression tests are added; visual/device acceptance remains open.
- [/] Added reminder epoch-millisecond/invalid-value tests and exhaustive WCAG-AA text/background pair tests; latest CI #1021 passed. Remaining instrumentation, physical-device and visual acceptance are still open.
