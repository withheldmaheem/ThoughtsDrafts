package com.marufallammahim.thoughtsdrafts.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupTransactionsTest {
    @Test fun transactionAndNoteMetadataRoundTrip() {
        val snapshot = BackupSnapshot(
            notes = listOf(
                NoteEntity(
                    id = "note-1",
                    title = "Remember",
                    body = "Bring notebook",
                    reminderAt = 1_800_000L,
                    paperColorKey = "MUSTARD"
                )
            ),
            tasks = emptyList(),
            transactions = listOf(
                TransactionEntity(
                    id = "tx-1",
                    title = "Lunch",
                    amountMinor = 12_500L,
                    type = TransactionEntity.TYPE_EXPENSE,
                    category = "Food",
                    noteText = "Campus cafe",
                    occurredAt = 1_700_000L,
                    createdAt = 1_600_000L,
                    updatedAt = 1_700_000L
                )
            )
        )
        val restored = BackupCodec.decode(
            BackupCodec.encode(snapshot, BackupFormat.JSON),
            BackupFormat.JSON
        )
        assertEquals(snapshot, restored)
    }

    @Test fun oldV1BackupWithoutTransactionArrayStillRestores() {
        val legacy = """{"format":"thoughtsdrafts","version":1,"notes":[{"id":"n","title":"Old","body":"body","category":"Note","projectId":null,"pinned":false,"archived":false,"createdAt":1,"updatedAt":2}],"tasks":[]}"""
        val restored = BackupCodec.decode(legacy.toByteArray(), BackupFormat.JSON)
        assertEquals(emptyList<TransactionEntity>(), restored.transactions)
        assertEquals(null, restored.notes.single().reminderAt)
        assertEquals("DEFAULT", restored.notes.single().paperColorKey)
    }
}
