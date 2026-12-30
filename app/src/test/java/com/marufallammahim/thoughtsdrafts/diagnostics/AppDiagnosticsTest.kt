package com.marufallammahim.thoughtsdrafts.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDiagnosticsTest {
    @Test fun ringBufferKeepsNewestTwoHundredEntriesAndClearResetsIt() {
        AppDiagnostics.clear()
        repeat(220) { AppDiagnostics.recordEvent("UnitTest", "event-$it") }
        assertEquals(200, AppDiagnostics.entryCount())
        val report = AppDiagnostics.readReport()
        assertFalse(report.contains("event-0"))
        assertTrue(report.contains("event-219"))
        AppDiagnostics.clear()
        assertEquals(0, AppDiagnostics.entryCount())
        assertEquals("", AppDiagnostics.readReport())
    }
}
