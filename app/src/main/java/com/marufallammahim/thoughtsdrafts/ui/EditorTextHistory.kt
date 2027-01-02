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
    private val inlineMarkers = setOf("**", "~", "_", "__", "==", "^^")
    fun activeFormats(v: TextFieldValue): Set<String> {
        val text = v.text
        val start = v.selection.min.coerceIn(0, text.length)
        val end = v.selection.max.coerceIn(start, text.length)
        val active = linkedSetOf<String>()
        fun has(marker: String): Boolean {
            val escaped = Regex.escape(marker)
            return Regex("$escaped([^\\n]*?)$escaped").findAll(text).any { m ->
                val a = m.range.first + marker.length
                val b = m.range.last + 1 - marker.length
                if (start == end) start in a..b else start >= a && end <= b
            }
        }
        if (has("**")) active += "Bold"
        if (has("~") || Regex("(?<![\\w_])_([^_\\n]+)_(?![\\w_])").findAll(text).any { m ->
            if (start == end) start in (m.range.first + 1)..m.range.last else start >= m.range.first + 1 && end <= m.range.last
        }) active += "Italic"
        if (has("__")) active += "Underline"
        if (has("==")) active += "Highlight"
        if (has("^^")) active += "Accent"
        val ls = text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let { if (start == 0 || it < 0) 0 else it + 1 }
        val le = text.indexOf('\n', start).let { if (it < 0) text.length else it }
        val line = text.substring(ls, le)
        val prefix = text.substring(ls, minOf(start, le))
        if (has("`") || line.startsWith("    ")) active += "Code"
        if (prefix.startsWith("#") && Regex("^#{1,3}\\s").containsMatchIn(line)) active += "Heading"
        if (prefix.startsWith("- ") || prefix.startsWith("* ")) active += "Bullet"
        return active
    }
    fun apply(body: String, marker: String): String =
        apply(TextFieldValue(body, TextRange(0, body.length)), marker).text

    /** Markers pair left to right on one line, so a closing marker is never read as an opening one. */
    private fun enclosingPair(text: String, marker: String, start: Int, end: Int): Pair<Int, Int>? {
        var lineStart = 0
        for (line in text.split('\n')) {
            var opening = line.indexOf(marker)
            while (opening >= 0) {
                val closing = line.indexOf(marker, opening + marker.length)
                if (closing < 0) break
                if (start >= lineStart + opening + marker.length && end <= lineStart + closing) {
                    return lineStart + opening to lineStart + closing
                }
                opening = line.indexOf(marker, closing + marker.length)
            }
            lineStart += line.length + 1
        }
        return null
    }

    fun apply(value: TextFieldValue, marker: String): TextFieldValue {
        val text = value.text
        val start = minOf(value.selection.min, text.length)
        val end = minOf(value.selection.max, text.length)
        if (marker in inlineMarkers) {
            val selected = text.substring(start, end)
            enclosingPair(text, marker, start, end)?.let { (opening, closing) ->
                val result = text.removeRange(closing, closing + marker.length)
                    .removeRange(opening, opening + marker.length)
                val selection = if (start == end) TextRange((start - marker.length).coerceAtLeast(opening))
                    else TextRange(start - marker.length, end - marker.length)
                return value.copy(text = result, selection = selection, composition = null)
            }
            val wrappedOutsideSelection = start >= marker.length && end + marker.length <= text.length &&
                text.substring(start - marker.length, start) == marker &&
                text.substring(end, end + marker.length) == marker
            if (wrappedOutsideSelection) {
                val result = text.removeRange(end, end + marker.length).removeRange(start - marker.length, start)
                return value.copy(text = result, selection = TextRange(start - marker.length, end - marker.length), composition = null)
            }
            if (selected.startsWith(marker) && selected.endsWith(marker) && selected.length >= marker.length * 2) {
                val unwrapped = selected.removePrefix(marker).removeSuffix(marker)
                val result = text.replaceRange(start, end, unwrapped)
                return value.copy(text = result, selection = TextRange(start, start + unwrapped.length), composition = null)
            }
            val result = text.replaceRange(start, end, marker + selected + marker)
            val selection = if (start == end) TextRange(start + marker.length) else
                TextRange(start + marker.length, start + marker.length + selected.length)
            return value.copy(text = result, selection = selection, composition = null)
        }

        val lineStart = text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let {
            if (start == 0 || it < 0) 0 else it + 1
        }
        val lineEnd = text.indexOf('\n', end).let { if (it < 0) text.length else it }
        val selectedLines = text.substring(lineStart, lineEnd)
        val transformed = selectedLines.lines().joinToString("\n") { line ->
            when (marker) {
                "### ", "- ", "- [ ] " -> if (line.startsWith(marker)) line.removePrefix(marker) else marker + line
                "CODE" -> if (line.startsWith("    ")) line.removePrefix("    ") else "    " + line
                else -> line
            }
        }
        val result = text.replaceRange(lineStart, lineEnd, transformed)
        fun mapPosition(position: Int): Int {
            var mapped = position
            var lineOffset = lineStart
            selectedLines.lines().forEachIndexed { index, line ->
                val addedPrefix = transformed.lines()[index].length - line.length
                if (position >= lineOffset) mapped += addedPrefix
                lineOffset += line.length + 1
            }
            return mapped.coerceIn(0, result.length)
        }
        return value.copy(
            text = result,
            selection = TextRange(mapPosition(value.selection.start), mapPosition(value.selection.end)),
            composition = null
        )
    }
}

/** Updates one checklist row by position; identical neighboring labels remain independent. */
object ChecklistFormatting {
    private val checklistLine = Regex("^(\\s*)- \\[(?: |x|X)\\] (.*)$")

    fun continueChecklistOnEnter(value: TextFieldValue): TextFieldValue {
        if (value.composition != null || !value.selection.collapsed) return value
        val cursor = value.selection.end.coerceIn(0, value.text.length)
        if (cursor == 0 || value.text.getOrNull(cursor - 1) != '\n') return value
        val lineStart = value.text.lastIndexOf('\n', (cursor - 2).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val previousLine = value.text.substring(lineStart, cursor - 1)
        val match = checklistLine.matchEntire(previousLine) ?: return value
        val indent = match.groupValues[1]
        return if (match.groupValues[2].isBlank()) {
            val updated = value.text.removeRange(lineStart, cursor - 1)
            value.copy(text = updated, selection = TextRange((lineStart + 1).coerceAtMost(updated.length)), composition = null)
        } else {
            val prefix = indent + "- [ ] "
            val updated = value.text.substring(0, cursor) + prefix + value.text.substring(cursor)
            value.copy(text = updated, selection = TextRange(cursor + prefix.length), composition = null)
        }
    }

    /** Detects the soft-keyboard deletion of the marker's trailing space before it can corrupt the checklist prefix. */
    fun recoverBackspaceFromIme(previous: TextFieldValue, current: TextFieldValue): TextFieldValue? {
        if (previous.composition != null || current.composition != null || !previous.selection.collapsed) return null
        val cursor = previous.selection.start.coerceIn(0, previous.text.length)
        if (cursor == 0 || current.text != previous.text.removeRange(cursor - 1, cursor)) return null
        val lineStart = previous.text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val lineEnd = previous.text.indexOf('\n', cursor).let { if (it < 0) previous.text.length else it }
        val line = previous.text.substring(lineStart, lineEnd)
        val match = checklistLine.matchEntire(line) ?: return null
        val contentStart = lineStart + match.groupValues[1].length + 6
        if (cursor != contentStart) return null
        val updated = previous.text.removeRange(lineStart, contentStart)
        return current.copy(text = updated, selection = TextRange(lineStart), composition = null)
    }

    /** Convert a checklist item to a paragraph when Backspace is pressed at its content start. */
    fun backspaceAtChecklistStart(value: TextFieldValue): TextFieldValue? {
        if (!value.selection.collapsed) return null
        val cursor = value.selection.start.coerceIn(0, value.text.length)
        val lineStart = value.text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (cursor == 0 || it < 0) 0 else it + 1 }
        val lineEnd = value.text.indexOf('\n', cursor).let { if (it < 0) value.text.length else it }
        val line = value.text.substring(lineStart, lineEnd)
        val match = checklistLine.matchEntire(line) ?: return null
        val contentStart = lineStart + match.groupValues[1].length + 6
        if (cursor != contentStart) return null
        val updated = value.text.removeRange(lineStart, contentStart)
        return value.copy(text = updated, selection = TextRange(lineStart), composition = null)
    }

    fun toggleLine(body: String, targetIndex: Int, checked: Boolean): String {
        val lines = body.lines()
        if (targetIndex !in lines.indices) return body
        return lines.mapIndexed { index, line ->
            if (index != targetIndex) line
            else {
                val match = checklistLine.matchEntire(line)
                val indent = match?.groupValues?.get(1).orEmpty()
                val label = match?.groupValues?.get(2) ?: line
                indent + (if (checked) "- [x] " else "- [ ] ") + label
            }
        }.joinToString("\n")
    }
}
