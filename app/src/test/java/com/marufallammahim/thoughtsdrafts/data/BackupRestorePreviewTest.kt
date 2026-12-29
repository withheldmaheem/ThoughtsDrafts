package com.marufallammahim.thoughtsdrafts.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupRestorePreviewTest {
    @Test fun calculatesIncomingConflictsAndNewCountsForAllFourDataTypes() {
        val snapshot = BackupSnapshot(
            notes = listOf(NoteEntity("n1", "Note one", ""), NoteEntity("n2", "Note two", "")),
            tasks = listOf(TaskEntity("t1", "Task one"), TaskEntity("t2", "Task two")),
            projects = listOf(ProjectEntity("p1", "Project one"), ProjectEntity("p2", "Project two")),
            transactions = listOf(
                TransactionEntity("x1", "Income one", 100L, TransactionEntity.TYPE_INCOME, "Salary", occurredAt = 1L),
                TransactionEntity("x2", "Expense two", 200L, TransactionEntity.TYPE_EXPENSE, "Food", occurredAt = 2L)
            )
        )
        val preview = BackupRestorePreview.calculate(
            snapshot = snapshot,
            existingNoteIds = setOf("n1"),
            existingTaskIds = setOf("t1"),
            existingProjectIds = setOf("p1"),
            existingTransactionIds = setOf("x1")
        )
        assertEquals(2, preview.incomingNotes)
        assertEquals(2, preview.incomingTasks)
        assertEquals(2, preview.incomingProjects)
        assertEquals(2, preview.incomingTransactions)
        assertEquals(1, preview.noteConflicts)
        assertEquals(1, preview.taskConflicts)
        assertEquals(1, preview.projectConflicts)
        assertEquals(1, preview.transactionConflicts)
        assertEquals(1, preview.newNotes)
        assertEquals(1, preview.newTasks)
        assertEquals(1, preview.newProjects)
        assertEquals(1, preview.newTransactions)
    }
}
