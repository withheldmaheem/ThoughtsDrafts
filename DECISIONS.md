# ThoughtsDrafts — Decisions and Branch Log

Last updated: 2026-12-27

## Locked decisions (do not reverse without owner approval)
1. Project identity: ThoughtsDrafts; codename MindVaultArchive.
2. Android package and application ID: com.marufallammahim.thoughtsdrafts.
3. Display name: Thoughts Drafts.
4. Shared screen order: torn-paper ThoughtsDrafts strip → recessed Search notes... → horizontal Category chips → compact high-density content → exactly five tabs (Home | To-Do | Create (+) | Project | Settings).
5. No duplicate search, no header search icon, no extra FAB plus.
6. Design: Paper Cutout Zine + Neumorphism.
7. Themes: Light, Paper, AMOLED; AMOLED background #000000 with visible 1.dp borders.
8. Search: official Room FTS4 via @Fts4(contentEntity = NoteEntity::class); do not implement custom SQLite FTS5.
9. Sanitize search input.
10. Encrypted Vault notes must be strictly excluded from FTS4.
11. Inject IO dispatcher; isolate Android-only Keystore, BiometricPrompt, MediaRecorder and ContentResolver/SAF behind interfaces.
12. No fake data/counts, empty handlers, TODO placeholders, ignored tests, silent catches or fabricated verification.
13. Do not merge to main or deploy without explicit owner approval.

## Toolchain snapshot (observed, not green-build verified)
- JDK 17
- Android SDK platform: platforms;android-36
- Android build-tools: 36.0.0
- Gradle: 9.6.0
- Version catalog: AGP 9.4.0; Kotlin 2.5.0; KSP 2.3.15; Compose BOM 2026.06.00; Core KTX 1.17.0; Activity Compose 1.13.0; Lifecycle 2.10.0; Navigation Compose 2.9.7; Room 2.8.5; DataStore 1.3.0; Biometric 1.4.0; Coroutines 1.11.0; JUnit 4.13.2; AndroidX JUnit 1.3.0.
- Compatibility remains unverified until compile and tests pass.

## Git Branch Log
Format: Date | Branch Name | Base | Purpose | Status | Key Files Touched

| Date | Branch Name | Base | Purpose | Status | Key Files Touched |
|---|---|---|---|---|---|
| 2026-12-26 | feat/production-local-first-compose-app | d065efc18019663e72dfe7322f6b450f18137a0a (observed parent of API 36.1 platform adjustment commit) | Build and implement local-first Compose Android app; resolve CI setup/build issues | Active; latest observed head a8ba71ae1548a48a49f0eacf13cd6f215e1efc28; CI run 52015554119 queued | app/build.gradle.kts, gradle/libs.versions.toml, .github/workflows/android-ci.yml |
| 2026-12-27 | feat/production-local-first-compose-app | b12c9bfec471b3776ea6ffa0b911fceb4b7c75c7 | Establish four permanent repository memory ledgers and record CI failure/status | Complete; no branch switch or merge | PROJECT_MEMORY.md, TASK_CHECKLIST.md, DECISIONS.md, BUG_FIX_LOG.md |
| 2026-12-27 | feat/production-local-first-compose-app | 18755f29e86f17071259bed0bfae0be2bf49de26 | Replace unresolved Briefcase icon with Folder; fix first Kotlin compile blocker | Committed; not yet green-build verified | app/src/main/java/com/marufallammahim/thoughtsdrafts/ui/ThoughtsDraftsApp.kt |
| 2026-12-27 | feat/production-local-first-compose-app | c7f208cf45a8742095d76914b156f36466d79f69 | Remove compileSdkMinor=1 to align with API 36 CI platform | Committed; CI run 52015013723 failed later at AAR metadata | app/build.gradle.kts |
| 2026-12-27 | feat/production-local-first-compose-app | c7f208cf45a8742095d76914b156f36466d79f69 | Downgrade Biometric 1.4.0 to 1.3.0 due API 36.1 requirement | Committed; CI run 52015554119 queued | gradle/libs.versions.toml |

## Branch guardrails
- Active branch: feat/production-local-first-compose-app.
- Do not switch branches unless necessary; log each event immediately.
- Do not merge into main; no approval has been given.
- Keep development and CI fixes on this feature branch.
- Update all four ledgers after branch events and requirement changes.
