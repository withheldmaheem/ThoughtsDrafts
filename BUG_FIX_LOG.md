# ThoughtsDrafts — Bug Fix and Failure Ledger

Append entries; never erase historical failures. A failure is not fixed until an exact fix and verification result are recorded.

Format: ID | Date | Branch | File/Component | Error/Mismatch | Root Cause | Exact Fix | Verification Result

| ID | Date | Branch | File/Component | Error/Mismatch | Root Cause | Exact Fix | Verification Result |
|---|---|---|---|---|---|---|---|
| OBS-001 | 2026-12-27 | feat/production-local-first-compose-app | app/src/main/java/com/marufallammahim/thoughtsdrafts/ui/ThoughtsDraftsApp.kt | CI run 52013799058: unresolved Briefcase at line 27 and Icons.Default.Briefcase at line 318 | Referenced Material icon symbol is unavailable through current dependency/API | NOT FIXED. Next: replace with a confirmed available icon (verify Icons.Default.Folder in the declared Material icons artifact), updating import and usage together | Reproduced in GitHub Actions job 160822057189. SDK install and Gradle setup passed; Kotlin compile failed; unit tests did not run. |
| OBS-002 | 2026-12-27 | feat/production-local-first-compose-app | Repository root memory files | All four requested ledgers were absent at branch head b12c9bf | Permanent repository memory convention had not yet been established | Create all four root ledgers and record verified state, requirements, branch history and exact next task | Pending until GitHub confirms all four commits and files can be read back |

## Historical notes
- Earlier CI run 52012698871 failed before compilation because Android SDK package platforms;android-37 was unavailable on the runner. Workflow was adjusted to install platforms;android-36 and build-tools 36.0.0. This setup step passed in run 52013799058.
- Do not claim the whole build is fixed: compilation now reaches Kotlin and fails on OBS-001.
- Run: https://github.com/withheldmaheem/ThoughtsDrafts/actions/runs/52013799058
