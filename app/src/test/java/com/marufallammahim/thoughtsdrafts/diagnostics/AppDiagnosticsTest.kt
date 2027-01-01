package com.marufallammahim.thoughtsdrafts.diagnostics

import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDiagnosticsTest {
    private var nowNanos = 1_000_000_000L

    private fun prepare() {
        AppDiagnostics.resetForTest()
        AppDiagnostics.setClockForTest(nanos = { nowNanos }, millis = { 1_000L })
    }

    @After
    fun tearDown() {
        AppDiagnostics.resetForTest()
    }

    @Test
    fun ringBufferRetainsOnlyLatestFiveHundredEntries() {
        prepare()
        repeat(600) { AppDiagnostics.recordTap("Home", "button_$it") }
        val entries = AppDiagnostics.snapshot.value.entries
        assertEquals(500, entries.size)
        assertEquals("button_100", entries.first().action)
        assertEquals("button_599", entries.last().action)
    }

    @Test
    fun categoryFilteringReturnsOnlyRequestedCategory() {
        prepare()
        AppDiagnostics.recordTap("Home", "create_note")
        AppDiagnostics.recordNav("Home", "Editor")
        val taps = AppDiagnostics.entries(DiagnosticsCategory.TAP)
        assertEquals(1, taps.size)
        assertEquals(DiagnosticsCategory.TAP, taps.single().category)
    }

    @Test
    fun actionsAtOneHundredMillisecondsAreFlaggedSlow() {
        prepare()
        AppDiagnostics.measureAction("Home", "fast_action") { nowNanos += 99_000_000L }
        AppDiagnostics.measureAction("Home", "slow_action") { nowNanos += 100_000_000L }
        val entries = AppDiagnostics.snapshot.value.entries
        assertTrue(entries.any { it.action == "fast_action" && it.category == DiagnosticsCategory.ACTION && it.durationMs == 99L })
        assertTrue(entries.any { it.action == "slow_action" && it.category == DiagnosticsCategory.SLOW && it.durationMs == 100L })
    }

    @Test
    fun synchronousMeasureActionRecordsSuccessAndFailure() {
        prepare()
        assertEquals(42, AppDiagnostics.measureAction("Editor", "save_note") { 42 })
        val failure = runCatching {
            AppDiagnostics.measureAction("Editor", "delete_note") { throw IllegalStateException("safe test failure") }
        }.exceptionOrNull()
        assertTrue(failure is IllegalStateException)
        val entries = AppDiagnostics.snapshot.value.entries
        assertTrue(entries.any { it.action == "save_note" && it.status == "SUCCESS" })
        assertTrue(entries.any { it.action == "delete_note" && it.status == "ERROR" })
    }

    @Test
    fun suspendMeasureActionRecordsSuccessAndFailure() = runTest {
        prepare()
        assertEquals("ok", AppDiagnostics.measureActionSuspend("Backup", "export_zip") { "ok" })
        val failure = runCatching {
            AppDiagnostics.measureActionSuspend("Backup", "restore_json") { throw IllegalArgumentException("safe test failure") }
        }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
        val entries = AppDiagnostics.snapshot.value.entries
        assertTrue(entries.any { it.action == "export_zip" && it.status == "SUCCESS" })
        assertTrue(entries.any { it.action == "restore_json" && it.status == "ERROR" })
    }

    @Test
    fun recompositionEventsAreBatchedByComponent() {
        prepare()
        AppDiagnostics.recordRecompose("HomeNotes")
        AppDiagnostics.recordRecompose("HomeNotes")
        AppDiagnostics.recordRecompose("NoteCardV3")
        AppDiagnostics.flushRecompositionsForTest()
        val entries = AppDiagnostics.entries(DiagnosticsCategory.RECOMPOSE)
        assertEquals(2, entries.size)
        assertTrue(entries.any { it.screen == "HomeNotes" && it.details == "count=2" })
        assertTrue(entries.any { it.screen == "NoteCardV3" && it.details == "count=1" })
    }

    @Test
    fun vaultUnlockOutcomesAreRecordedWithoutSensitiveDetails() {
        prepare()
        AppDiagnostics.recordEvent("Vault", "unlock", "SUCCESS")
        AppDiagnostics.recordEvent("Vault", "unlock", "CANCELED")
        val entries = AppDiagnostics.entries(DiagnosticsCategory.VAULT)
        assertEquals(listOf("SUCCESS", "CANCELED"), entries.map { it.status })
        assertTrue(entries.all { it.details.contains("outcome=") })
    }
    @Test
    fun snapshotUpdatesImmediatelyWhenEventIsRecorded() {
        prepare()
        val before = AppDiagnostics.snapshot.value.totalEvents
        AppDiagnostics.recordTap("Settings", "copy_report")
        val after = AppDiagnostics.snapshot.value
        assertEquals(before + 1, after.totalEvents)
        assertEquals("copy_report", after.entries.last().action)
    }

    @Test
    fun legacyEventMessageIsRedactedFromReport() {
        prepare()
        AppDiagnostics.recordEvent("Editor", "private note title and body")
        AppDiagnostics.recordMetric(DiagnosticsCategory.PERF, "Home", "test_metric", "OK", details = "secret search phrase")
        AppDiagnostics.recordSearchMetrics("FTS", 3, 12L)
        val report = AppDiagnostics.readReport()
        assertFalse(report.contains("private note title"))
        assertFalse(report.contains("private note title and body"))
        assertTrue(report.contains("legacy_message_redacted"))
    }
}
