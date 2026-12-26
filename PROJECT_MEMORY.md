# ThoughtsDrafts — Project Memory

Last updated: 2026-12-27
Repository: withheldmaheem/ThoughtsDrafts (fork of marufallammahim/ThoughtsDrafts)
Codename: MindVaultArchive
Application ID / namespace: com.marufallammahim.thoughtsdrafts
Display name: Thoughts Drafts

## Source of truth
This file and the three companion root files are the durable project record. Update all four after each feature completion, branch event, bug fix, or requirement change. Never mark work verified without an actual passing result.

## Architecture snapshot (observed on active branch)
- Android application using Kotlin, Jetpack Compose, Material 3, Room, DataStore, Coroutines and AndroidX Biometric.
- Package root: app/src/main/java/com/marufallammahim/thoughtsdrafts.
- Observed files: MainActivity.kt; data/NoteEntity.kt, NotesDatabase.kt, NotesRepository.kt, UserPreferences.kt; security/VaultCrypto.kt; ui/ThoughtsDraftsApp.kt, NotesViewModel.kt, components/NeumorphicModifiers.kt, theme/Palette.kt, Shape.kt, Theme.kt, Type.kt.
- One instrumentation test observed: app/src/androidTest/java/com/marufallammahim/thoughtsdrafts/security/VaultCryptoTest.kt.
- Gradle wrapper files were not present in the observed recursive branch tree. CI currently provisions Gradle directly.
- CI setup verified only: JDK 17, Android platform platforms;android-36, build-tools 36.0.0 and Gradle 9.6.0 provisioned successfully. This is not a successful build.
- Version catalog declares AGP 9.4.0, Kotlin 2.5.0, KSP 2.3.15, Compose BOM 2026.06.00, Core KTX 1.17.0, Activity Compose 1.13.0, Lifecycle 2.10.0, Navigation Compose 2.9.7, Room 2.8.5, DataStore 1.3.0, Biometric 1.4.0, Coroutines 1.11.0, JUnit 4.13.2, AndroidX JUnit 1.3.0. Compatibility is NOT verified; CI currently fails during Kotlin compilation before tests.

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
- Branch head observed: b12c9bfec471b3776ea6ffa0b911fceb4b7c75c7.
- Latest API 36.1 platform adjustment commit base: 6bae7ff9b55cdff824dba4870e530f0a46f8c3be; its earlier parent: d065efc18019663e72dfe7322f6b450f18137a0a.
- Done & verified: Android SDK platform installation and Gradle 9.6.0 provisioning in Actions completed successfully (setup only).
- In progress: initial application build / architecture hardening; permanent repository memory system is being established.
- Blocked: CI compile fails in ThoughtsDraftsApp.kt because androidx.compose.material.icons.filled.Briefcase and Icons.Default.Briefcase are unresolved (lines 27 and 318). Unit tests did not run because compilation stopped first.
- Not yet implemented/verified: official Room FTS4 index, query sanitization, Vault exclusion, complete UI/data integration, persistence, backup/restore, voice memo, biometric vault lifecycle, JVM tests and screenshot regression tests.
- Exact next task: replace the unresolved Project navigation icon in ThoughtsDraftsApp.kt with a confirmed available Material icon, update import and usage consistently, then rerun :app:compileDebugKotlin and :app:testDebugUnitTest through CI and inspect the complete log.

## Current CI failure
Workflow run 52013799058; job 160822057189.
Exact errors: ThoughtsDraftsApp.kt:27:47 Unresolved reference Briefcase; ThoughtsDraftsApp.kt:318:66 Unresolved reference Briefcase on receiver Icons.Filled.
Root cause: referenced icon symbol is unavailable through the currently declared Material icons dependency/API. No fix has been applied yet.
