package com.marufallammahim.thoughtsdrafts.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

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
    fun apply(body: String, marker: String): String =
        apply(TextFieldValue(body, TextRange(body.length)), marker).text

    fun apply(value: TextFieldValue, marker: String): TextFieldValue {
        val text = value.text
        val start = minOf(value.selection.min, text.length)
        val end = minOf(value.selection.max, text.length)
        if (marker == "**" || marker == "_") {
            val prefix = marker
            val suffix = marker
            val selected = text.substring(start, end)
            val replacement = prefix + selected + suffix
            val result = text.replaceRange(start, end, replacement)
            val selection = if (start == end) TextRange(start + prefix.length) else
                TextRange(start + prefix.length, start + prefix.length + selected.length)
            return value.copy(text = result, selection = selection, composition = null)
        }

        val lineStart = text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let {
            if (start == 0 || it < 0) 0 else it + 1
        }
        val lineEnd = text.indexOf('\n', end).let { if (it < 0) text.length else it }
        val selectedLines = text.substring(lineStart, lineEnd)
        val transformed = selectedLines.lines().joinToString("\n") { line ->
            when (marker) {
                "### " -> if (line.startsWith("### ")) line else marker + line
                "- ", "- [ ] " -> if (line.startsWith(marker)) line else marker + line
                "CODE" -> if (line.startsWith("    ")) line else "    " + line
                else -> line
            }
        }
        val result = text.replaceRange(lineStart, lineEnd, transformed)
        val delta = transformed.length - selectedLines.length
        return value.copy(
            text = result,
            selection = TextRange(
                (value.selection.start + if (value.selection.start >= lineEnd) delta else 0).coerceIn(0, result.length),
                (value.selection.end + if (value.selection.end >= lineEnd) delta else 0).coerceIn(0, result.length)
            ),
            composition = null
        )
    }
}
