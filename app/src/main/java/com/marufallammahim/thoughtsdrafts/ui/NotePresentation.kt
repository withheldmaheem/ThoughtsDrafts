package com.marufallammahim.thoughtsdrafts.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.marufallammahim.thoughtsdrafts.data.RichNoteDocument

data class ChecklistLine(val lineIndex: Int, val text: String, val checked: Boolean)

object NotePresentation {
    private val headingPrefix = Regex("^#{1,3}\\s+")
    private val checklistPrefix = Regex("^\\s*-\\s+\\[([ xX])\\]\\s+")
    private val checklistTogglePrefix = Regex("^(\\s*-\\s+\\[)([ xX])(\\]\\s+)")
    private val bulletPrefix = Regex("^-\\s+")
    private val headingLine = Regex("^(#{1,3})\\s+")
    private data class InlineFrame(val marker: String, val outputStart: Int)
    fun cleanMarkdownLine(line: String): String {
        val withoutHeading = line.trimStart().replaceFirst(headingPrefix, "")
        val withoutTask = withoutHeading.replaceFirst(checklistPrefix, "")
        val withoutBullet = withoutTask.replaceFirst(bulletPrefix, "")
        return markdownAnnotatedLine(withoutBullet).text.trim()
    }

    fun homeCardTitle(title: String, body: String): String {
        if (title.isNotBlank()) return title.trim()
        val firstLine = RichNoteDocument.toPlainText(body).lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
        return cleanMarkdownLine(firstLine).ifBlank { "Untitled" }
    }

    fun homePreview(body: String): String = RichNoteDocument.toPlainText(body).lineSequence()
        .map(::cleanMarkdownLine).filter { it.isNotBlank() }.joinToString(" ")
        .ifBlank { "No additional text" }

    fun checklist(body: String): List<ChecklistLine> = body.lines().mapIndexedNotNull { index, line ->
        val match = checklistPrefix.find(line) ?: return@mapIndexedNotNull null
        ChecklistLine(index, line.substring(match.range.last + 1), match.groupValues[1].equals("x", true))
    }

    fun toggleChecklistLine(body: String, lineIndex: Int, checked: Boolean): String {
        val lines = body.lines().toMutableList()
        if (lineIndex !in lines.indices || !checklistPrefix.containsMatchIn(lines[lineIndex])) return body
        val match = checklistTogglePrefix.find(lines[lineIndex]) ?: return body
        val statusRange = match.groups[2]?.range ?: return body
        lines[lineIndex] = lines[lineIndex].replaceRange(statusRange, if (checked) "x" else " ")
        return lines.joinToString("\n")
    }

    fun checkedItems(body: String): List<ChecklistLine> = checklist(body).filter { it.checked }
    fun uncheckedItems(body: String): List<ChecklistLine> = checklist(body).filterNot { it.checked }
    fun allChecklistItemsChecked(body: String): Boolean = checklist(body).let { it.isNotEmpty() && it.all(ChecklistLine::checked) }

    fun deleteCheckedItems(body: String): String = body.lines().filterNot { line ->
        checklistPrefix.find(line)?.groupValues?.get(1)?.equals("x", true) == true
    }.joinToString("\n").trimEnd()
    fun headingLevel(line: String): Int = headingLine.find(line)?.groupValues?.get(1)?.length ?: 0

    private fun markerAt(source: String, index: Int): String? {
        val marker = listOf("**", "__", "==", "^^", "`").firstOrNull { source.startsWith(it, index) }
        if (marker != null) return marker
        if (source[index] == '_') {
            val previous = source.getOrNull(index - 1)
            val next = source.getOrNull(index + 1)
            if ((previous?.isLetterOrDigit() == true || previous == '_') && (next?.isLetterOrDigit() == true || next == '_')) return null
            return "_"
        }
        return null
    }
    private fun inlineStyle(marker: String): SpanStyle = when (marker) {
        "**" -> SpanStyle(fontWeight = FontWeight.Bold)
        "~", "_" -> SpanStyle(fontStyle = FontStyle.Italic)
        "__" -> SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)
        "==" -> SpanStyle(background = Color(0x55FFE082))
        "^^" -> SpanStyle(color = Color(0xFFB45309))
        else -> SpanStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
    }
    fun markdownAnnotatedLine(line: String): AnnotatedString {
        var source = line
        headingLine.find(source)?.let { source = source.removeRange(it.range) }
        val bullet = source.startsWith("- ")
        if (bullet) source = source.removePrefix("- ")
        val output = StringBuilder()
        val spans = mutableListOf<Triple<Int, Int, SpanStyle>>()
        val stack = mutableListOf<InlineFrame>()
        var i = 0
        while (i < source.length) {
            if (source[i] == '~') {
                var runEnd = i
                while (runEnd < source.length && source[runEnd] == '~') runEnd++
                val runLength = runEnd - i
                if (runLength == 2) { i = runEnd; continue }
                if (runLength > 1) { output.append(source, i, runEnd); i = runEnd; continue }
                val closing = stack.indexOfLast { it.marker == "~" } >= 0
                val hasPair = source.indexOf('~', i + 1).let { it > i + 1 && source.getOrNull(it - 1) != '~' && source.getOrNull(it + 1) != '~' }
                if (!closing && !hasPair) { output.append('~'); i++; continue }
                val marker = "~"
                val open = stack.indexOfLast { it.marker == marker }
                if (open >= 0) {
                    while (stack.lastIndex > open) stack.removeAt(stack.lastIndex)
                    val frame = stack.removeAt(stack.lastIndex)
                    if (output.length > frame.outputStart) spans += Triple(frame.outputStart, output.length, inlineStyle(marker))
                } else stack += InlineFrame(marker, output.length)
                i++
                continue
            }
            if (source[i] == '`') {
                val close = source.indexOf('`', i + 1)
                if (close >= 0) {
                    val start = output.length
                    output.append(source, i + 1, close)
                    if (output.length > start) spans += Triple(start, output.length, inlineStyle("`"))
                    i = close + 1
                } else i++
                continue
            }
            val marker = markerAt(source, i)
            if (marker == null) { output.append(source[i]); i++; continue }
            val open = stack.indexOfLast { it.marker == marker }
            if (open >= 0) {
                while (stack.lastIndex > open) stack.removeAt(stack.lastIndex)
                val frame = stack.removeAt(stack.lastIndex)
                if (output.length > frame.outputStart) spans += Triple(frame.outputStart, output.length, inlineStyle(marker))
            } else stack += InlineFrame(marker, output.length)
            i += marker.length
        }
        return buildAnnotatedString {
            if (bullet) append("•  ")
            val offset = if (bullet) 3 else 0
            append(output.toString())
            spans.forEach { (start, end, style) -> if (end > start) addStyle(style, start + offset, end + offset) }
        }
    }

    fun highlightMatch(value: String, query: String): AnnotatedString = buildAnnotatedString {
        val needle = query.trim()
        if (needle.isBlank()) {
            append(value)
            return@buildAnnotatedString
        }
        val index = value.indexOf(needle, ignoreCase = true)
        if (index < 0) {
            append(value)
        } else {
            append(value.substring(0, index))
            withStyle(SpanStyle(background = Color(0x55E9917E), fontWeight = FontWeight.SemiBold)) {
                append(value.substring(index, index + needle.length))
            }
            append(value.substring(index + needle.length))
        }
    }

}
