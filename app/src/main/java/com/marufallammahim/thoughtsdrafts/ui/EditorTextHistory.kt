package com.marufallammahim.thoughtsdrafts.ui

data class EditorTextHistory(val entries: List<String>, val index: Int) {
    constructor(initialText: String = "") : this(listOf(initialText), 0)
    init { require(entries.isNotEmpty() && index in entries.indices) }
    val current: String get() = entries[index]
    val canUndo: Boolean get() = index > 0
    val canRedo: Boolean get() = index < entries.lastIndex
    fun push(value: String): EditorTextHistory {
        if (value == current) return this
        val next = (entries.take(index + 1) + value).takeLast(80)
        return EditorTextHistory(next, next.lastIndex)
    }
    fun undo() = if (canUndo) copy(index = index - 1) else this
    fun redo() = if (canRedo) copy(index = index + 1) else this
}
object EditorFormatting {
    fun apply(body: String, marker: String): String = when (marker) {
        "- [ ] ", "- ", "### " -> body.lines().joinToString("\n") { if (it.isBlank()) it else marker + it }
        "CODE" -> "    " + body.replace("\n", "\n    ")
        else -> marker + body + marker
    }
}
