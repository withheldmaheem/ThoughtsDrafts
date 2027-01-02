package com.marufallammahim.thoughtsdrafts.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteFlowRecoveryTest {
    @Test fun activeNotesFlowEmitsEmptyFallbackAndReportsFailure() = runTest {
        val failures = mutableListOf<Throwable>()
        val emissions = flow<List<String>> {
            emit(listOf("active"))
            throw IllegalStateException("active database unavailable")
        }.recoverNotesFlow(failures::add).toList()

        assertEquals(listOf(listOf("active"), emptyList<String>()), emissions)
        assertEquals("active database unavailable", failures.single().message)
    }

    @Test fun archivedNotesFlowEmitsEmptyFallbackAndReportsFailure() = runTest {
        val failures = mutableListOf<Throwable>()
        val emissions = flow<List<String>> {
            emit(listOf("archived"))
            throw IllegalStateException("archived database unavailable")
        }.recoverNotesFlow(failures::add).toList()

        assertEquals(listOf(listOf("archived"), emptyList<String>()), emissions)
        assertEquals("archived database unavailable", failures.single().message)
    }

    @Test fun noteFlowRecoveryNeverConvertsCancellationToAnEmptyList() = runTest {
        val cancellation = CancellationException("cancel flow")
        try {
            flow<List<String>> { throw cancellation }.recoverNotesFlow { }.toList()
            throw AssertionError("Expected cancellation to propagate")
        } catch (actual: CancellationException) {
            assertEquals(cancellation.message, actual.message)
        }
    }
}
