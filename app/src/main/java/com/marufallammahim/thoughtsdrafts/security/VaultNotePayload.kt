package com.marufallammahim.thoughtsdrafts.security

import org.json.JSONArray
import org.json.JSONObject

/** Versioned plaintext envelope; legacy Vault records remain readable as body-only strings. */
data class DecryptedVaultNote(
    val title: String,
    val body: String,
    val tags: String,
    val attachmentPaths: List<String> = emptyList(),
    val legacy: Boolean = false
)

object VaultNotePayload {
    private const val FORMAT = "thoughtsdrafts.vault-note.v1"

    fun encode(title: String, body: String, tags: String, attachmentPaths: List<String> = emptyList()): String =
        JSONObject()
            .put("format", FORMAT)
            .put("title", title)
            .put("body", body)
            .put("tags", tags)
            .put("attachments", JSONArray(attachmentPaths))
            .toString()

    fun decode(value: String): DecryptedVaultNote {
        val json = runCatching { JSONObject(value) }.getOrNull()
        if (json?.optString("format") != FORMAT) {
            return DecryptedVaultNote(title = "", body = value, tags = "", legacy = true)
        }
        val attachments = json.optJSONArray("attachments")
        return DecryptedVaultNote(
            title = json.optString("title"),
            body = json.optString("body"),
            tags = json.optString("tags"),
            attachmentPaths = buildList {
                if (attachments != null) for (index in 0 until attachments.length()) {
                    attachments.optString(index).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        )
    }
}
