package com.marufallammahim.thoughtsdrafts

import androidx.lifecycle.ViewModel
import com.marufallammahim.thoughtsdrafts.data.BackupFormat

/** Holds a pending SAF export secret in memory across Activity recreation only. */
class BackupExportStateViewModel : ViewModel() {
    private var passphrase: CharArray? = null
    var pendingFormat: BackupFormat = BackupFormat.JSON
        private set

    fun store(format: BackupFormat, value: String) {
        clear()
        pendingFormat = format
        passphrase = value.toCharArray()
    }

    fun pendingPassphrase(): CharArray? = passphrase

    fun clear() {
        passphrase?.fill('\u0000')
        passphrase = null
    }

    override fun onCleared() {
        clear()
        super.onCleared()
    }
}
