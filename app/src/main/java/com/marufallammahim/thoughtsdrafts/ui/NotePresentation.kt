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
    private val italicCleanToken = Regex("(?<!\\w)_([^_]+)_(?!\\w)")
    private val tildeCleanToken = Regex("~(.*?)~")
    private val inlineMarkdownToken = Regex("\\*\\*(.*?)\\*\\*|__(.*?)__|==(.*?)==|\\^\\^(.*?)\\^\\^|~(.*?)~|(?<!_)_([^_]+)_(?!_)|\\x60([^\\x60]+)\\x60")

    fun cleanMarkdownLine(line: String): String {
        val withoutHeading = line.trimStart().replaceFirst(headingPrefix, "")
        val withoutTask = withoutHeading.replaceFirst(checklistPrefix, "")
        val withoutBullet = withoutTask.replaceFirst(bulletPrefix, "")
        return withoutBullet.replace("**", "").replace("__", "").replace("==", "").replace("^^", "").replace(tildeCleanToken, "$1")
            .replace("\u0060", "").replace(italicCleanToken, "$1").trim()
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

    fun markdownAnnotatedLine(line: String): AnnotatedString = buildAnnotatedString {
        var source = line
        val heading = headingLine.find(source)
        if (heading != null) source = source.removeRange(heading.range)
        val isBullet = source.startsWith("- ")
        if (isBullet) source = source.removePrefix("- ")
        if (isBullet) append("•  ")
        var cursor = 0
        inlineMarkdownToken.findAll(source).forEach { match ->
            append(source.substring(cursor, match.range.first))
            when {
                match.groups[1] != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(match.groupValues[1]) }
                match.groups[2] != null -> withStyle(SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)) { append(match.groupValues[2]) }
                match.groups[3] != null -> withStyle(SpanStyle(background = Color(0x55FFE082))) { append(match.groupValues[3]) }
                match.groups[4] != null -> withStyle(SpanStyle(color = Color(0xFFB45309))) { append(match.groupValues[4]) }
                match.groups[5] != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(match.groupValues[5]) }
                match.groups[6] != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(match.groupValues[6]) }
                else -> withStyle(SpanStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)) { append(match.groupValues[7]) }
            }
            cursor = match.range.last + 1
        }
        append(source.substring(cursor))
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
