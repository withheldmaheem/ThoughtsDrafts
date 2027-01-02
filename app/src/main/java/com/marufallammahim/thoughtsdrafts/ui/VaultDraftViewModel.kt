package com.marufallammahim.thoughtsdrafts.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel

/** Holds the Vault draft in memory only: it survives rotation and never enters saved state. */
class VaultDraftViewModel : ViewModel() {
    var search by mutableStateOf("")
    var editingId by mutableStateOf<String?>(null)
    var title by mutableStateOf("")
    var tags by mutableStateOf("")
    var bodyValue by mutableStateOf(TextFieldValue(""))
    var originalBodyDocument by mutableStateOf("")
    var bodyChanged by mutableStateOf(false)

    fun clear() {
        search = ""
        editingId = null
        title = ""
        tags = ""
        bodyValue = TextFieldValue("")
        originalBodyDocument = ""
        bodyChanged = false
    }
}
