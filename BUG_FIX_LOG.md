# ThoughtsDrafts — Bug Fix and Failure Ledger

Append entries; never erase historical failures. A failure is not fixed until an exact fix and verification result are recorded.

Format: ID | Date | Branch | File/Component | Error/Mismatch | Root Cause | Exact Fix | Verification Result

| ID | Date | Branch | File/Component | Error/Mismatch | Root Cause | Exact Fix | Verification Result |
|---|---|---|---|---|---|---|---|
| OBS-001 | 2026-12-27 | feat/production-local-first-compose-app | app/src/main/java/com/marufallammahim/thoughtsdrafts/ui/ThoughtsDraftsApp.kt | CI run 52013799058: unresolved Briefcase import and usage | Briefcase symbol unavailable in the declared Material icons artifact | Replaced import androidx.compose.material.icons.filled.Briefcase and Icons.Default.Briefcase with the standard Folder icon in both locations; commit ea792c3c7f29bd6e55508aed287bfdf1b0b6d5a0 | CI run 52014775536 executing; verification pending. |
| OBS-002 | 2026-12-27 | feat/production-local-first-compose-app | Repository root memory files | All four requested ledgers were absent at branch head b12c9bf | Permanent repository memory convention had not yet been established | Created PROJECT_MEMORY.md, TASK_CHECKLIST.md, DECISIONS.md and BUG_FIX_LOG.md as sequential commits; fetched all four from the active branch and verified content | Resolved: all four files were read back successfully. |
| OBS-003 | 2026-12-27 | feat/production-local-first-compose-app | app/build.gradle.kts | compileSdkMinor=1 does not match runner platform package platforms;android-36 | CI installs API 36.0 only; requesting 36.1 causes SDK resolution mismatch | Removed compileSdkMinor=1 and retained compileSdk=36; commit c7f208cf45a8742095d76914b156f36466d79f69 | Source committed; CI run 52015013723 progressed past SDK setup but failed at AAR metadata. Not green-build verified. |
| OBS-004 | 2026-12-27 | feat/production-local-first-compose-app | gradle/libs.versions.toml | androidx.biometric:biometric:1.4.0 requires compileSdk 36.1+ | Dependency AAR metadata minimumCompileSdk exceeds CI compileSdk 36 | Initially changed biometric to 1.3.0 (commit a8ba71ae1548a48a49f0eacf13cd6f215e1efc28); subsequently pinned to 1.1.0 (commit f3538184726f4c8b24d2765c99540d58b62265dc) | Exact CI run 52015013723 log confirms androidx.biometric:biometric:1.4.0 is the dependency requiring compileSdk 36.1. New 1.1.0 pin not yet CI-verified. |
| OBS-005 | 2026-12-27 | feat/production-local-first-compose-app | gradle/libs.versions.toml / CI run 52015609348 | androidx.biometric:biometric:1.3.0 could not be resolved; Gradle searched Google Maven and Maven Central and found no biometric-1.3.0.pom | Version 1.3.0 is not a published artifact in the configured repositories | Replaced biometric = \"1.3.0\" with biometric = \"1.1.0\" in commit f3538184726f4c8b24d2765c99540d58b62265dc | CI run 52015609348 failed at :app:processDebugNavigationResources before Kotlin compilation; 1.1.0 resolution/AAR metadata still pending CI verification. |

## Historical notes
- Earlier CI run 52012698871 failed before compilation because Android SDK package platforms;android-37 was unavailable on the runner. Workflow was adjusted to install platforms;android-36 and build-tools 36.0.0. This setup step passed in run 52013799058.
- Do not claim the whole build is fixed: compilation now reaches Kotlin and fails on OBS-001.
- Run: https://github.com/withheldmaheem/ThoughtsDrafts/actions/runs/52013799058
