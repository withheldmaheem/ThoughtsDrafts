package com.marufallammahim.thoughtsdrafts.data

import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

class BackupServiceTest {
    @Test
    fun rejectsOversizedNonZipInputBeforeDecoding() {
        val storage = object : DocumentStorage {
            override fun openRead(uri: String): InputStream =
                ByteArrayInputStream(ByteArray(24 * 1024 * 1024 + 1))

            override fun openWrite(uri: String): OutputStream = ByteArrayOutputStream()
        }

        assertThrows(BackupValidationException::class.java) {
            BackupService(storage).import("memory://oversized-json", BackupFormat.JSON)
        }
    }
}
