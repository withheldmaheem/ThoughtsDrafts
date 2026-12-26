# ThoughtsDrafts — Project Memory

Last updated: 2026-12-27
Repository: withheldmaheem/ThoughtsDrafts (fork of marufallammahim/ThoughtsDrafts)
Codename: MindVaultArchive
Application ID / namespace: com.marufallammahim.thoughtsdrafts
Display name: ThoughtsDrafts (manifest still says 'Thoughts Drafts'; branding fix pending)

## Source of truth
This file and the three companion root files are the durable project record. Update all four after each feature completion, branch event, bug fix, or requirement change. Never mark work verified without an actual passing result.

## Architecture snapshot (observed on active branch)
- Android application using Kotlin, Jetpack Compose, Material 3, Room, DataStore, Coroutines and AndroidX Biometric.
- Package root: app/src/main/java/com/marufallammahim/thoughtsdrafts (actual module tree inspected).
- Observed files: MainActivity.kt; data/NoteEntity.kt, NotesDatabase.kt, NotesRepository.kt, UserPreferences.kt; security/VaultCrypto.kt; ui/ThoughtsDraftsApp.kt, NotesViewModel.kt, components/NeumorphicModifiers.kt, theme/Palette.kt, Shape.kt, Theme.kt, Type.kt.
- One instrumentation test observed: app/src/androidTest/java/com/marufallammahim/thoughtsdrafts/security/VaultCryptoTest.kt. The module tree has data/NoteEntity.kt, data/NotesDatabase.kt, data/NotesRepository.kt (not a data/local subpackage).
- Gradle wrapper files were not present in the observed recursive branch tree. CI currently provisions Gradle directly.
- CI setup verified only: JDK 17, Android platform platforms;android-36, build-tools 36.0.0 and Gradle 9.6.0 provisioned successfully. This is not a successful build.
- Version catalog declares AGP 9.4.0, Kotlin 2.5.0, KSP 2.3.15, Compose BOM 2026.06.00, Core KTX 1.17.0, Activity Compose 1.13.0, Lifecycle 2.10.0, Navigation Compose 2.9.7, Room 2.8.5, DataStore 1.3.0, Biometric 1.1.0, Coroutines 1.11.0, JUnit 4.13.2, AndroidX JUnit 1.3.0. Compatibility is NOT verified; Latest relevant run 52016442763 was cancelled; no current green build exists.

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
- Active branch: feat/production-local-first-compose-app.
- Latest observed branch head before this documentation update: 6ce5db33da90a1ee2249f6093eee48b865383567 (ledger-only commit; dependency/source commit f3538184726f4c8b24d2765c99540d58b62265dc).
- Latest API 36.1 platform adjustment commit base: 6bae7ff9b55cdff824dba4870e530f0a46f8c3be; its earlier parent: d065efc18019663e72dfe7322f6b450f18137a0a.
- Done & verified: Android SDK platform installation and Gradle 9.6.0 provisioning in Actions completed successfully (setup only).
- In progress: biometric pinned to 1.1.0; run 52016442763 was cancelled, so 1.1.0 remains unverified. Current module uses Room v1 schema with inVault plaintext-capable fields, no FTS4, and no committed app/schemas export directory. Vault migration is deliberately fail-closed pending generated v1 schema and migration tests. FTS/Vault and UI integration remain outstanding.
- Previous Kotlin blocker: unresolved Briefcase icon was replaced with Folder in commit ea792c3. Subsequent CI run 52015013723 failed at checkDebugAarMetadata because biometric 1.4.0 requires API 36.1 while workflow installs API 36. The attempted biometric 1.3.0 pin failed in CI run 52015609348 because the artifact could not be resolved from Google Maven or Maven Central. Changed to biometric 1.1.0 in commit f353818; CI verification remains pending.
- Not yet implemented/verified: official Room FTS4 index, Vault exclusion, complete UI/data integration, persistence, backup/restore, voice memo, biometric vault lifecycle and screenshot regression tests. Pure Kotlin sanitizer/repository dispatcher foundations and JVM tests are now committed; their CI verification is pending.
- Exact next task: generate and commit Room v1 schema export from the actual Room processor, then implement/test MIGRATION_1_2 with a fail-closed guard for any legacy inVault rows. Only after migration safety passes should FTS4 be attached to non-Vault NoteEntity.

## Current CI failure
Workflow run 52013799058; job 160822057189.
Exact errors: ThoughtsDraftsApp.kt:27:47 Unresolved reference Briefcase; ThoughtsDraftsApp.kt:318:66 Unresolved reference Briefcase on receiver Icons.Filled.
Root cause: referenced icon symbol is unavailable through the currently declared Material icons dependency/API. Fix applied in commit ea792c3c7f29bd6e55508aed287bfdf1b0b6d5a0: replaced Briefcase import and Icons.Default.Briefcase reference with Folder equivalents. CI verification pending.


## Locked Vault storage decision (2026-12-27)
- Vault data belongs in a separate `vault_notes` table/entity storing ciphertext only; it must never be an FTS4 content/index source. Existing v1 inVault rows may contain plaintext, so migration must fail closed and preserve v1 intact until a separately approved recovery flow is available.
- `NoteEntity` is the non-Vault searchable content entity. For clean v1 databases with no inVault rows, migrate non-Vault notes and create an empty vault table. If any legacy inVault rows exist, abort transaction without modifying v1; do not assume title/body are ciphertext.
- Decision recorded in DECISIONS.md; implementation and migration tests are still pending.


## Batch workflow update (2026-12-27)
- Agreed execution model: one cohesive vertical batch, one atomic Git commit/push, then one CI run. Avoid docs-only/micro-patch pushes that repeatedly cancel CI.
- Safety prerequisite: the current v1 Room schema JSON is absent from git. CI workflow now uploads any KSP-generated `app/schemas/*.json` snapshot even when a later step fails. This run is intended to capture the exact generated v1 schema and verify biometric 1.1.0 dependency resolution.
- No Slice 1 source implementation is claimed in this batch. FTS4/Vault schema changes remain blocked until the generated v1 schema artifact is inspected and legacy `inVault=1` behavior can be tested safely.
