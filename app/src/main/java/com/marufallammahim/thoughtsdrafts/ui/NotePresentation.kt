package com.marufallammahim.thoughtsdrafts.ui

data class ChecklistLine(val lineIndex: Int, val text: String, val checked: Boolean)

object NotePresentation {
    private val headingPrefix = Regex("^#{1,3}\\s+")
    private val checklistPrefix = Regex("^- \\[([ xX])\\]\\s+")
    private val bulletPrefix = Regex("^-\\s+")

    fun cleanMarkdownLine(line: String): String {
        val withoutHeading = line.replaceFirst(headingPrefix, "")
        val withoutTask = withoutHeading.replaceFirst(checklistPrefix, "")
        val withoutBullet = withoutTask.replaceFirst(bulletPrefix, "")
        return withoutBullet.replace("**", "").replace("__", "")
            .replace("\u0060", "")
            .replace(Regex("(?<!\\w)_([^_]+)_(?!\\w)"), "$1").trim()
    }

    fun homeCardTitle(title: String, body: String): String {
        if (title.isNotBlank()) return title.trim()
        val firstLine = body.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
        return cleanMarkdownLine(firstLine).ifBlank { "Untitled" }
    }

    fun homePreview(body: String): String = body.lineSequence()
        .map(::cleanMarkdownLine).filter { it.isNotBlank() }.joinToString(" ")
        .ifBlank { "No additional text" }

    fun checklist(body: String): List<ChecklistLine> = body.lines().mapIndexedNotNull { index, line ->
        val match = checklistPrefix.find(line) ?: return@mapIndexedNotNull null
        ChecklistLine(index, line.substring(match.range.last + 1), match.groupValues[1].equals("x", true))
    }

    fun toggleChecklistLine(body: String, lineIndex: Int, checked: Boolean): String {
        val lines = body.lines().toMutableList()
        if (lineIndex !in lines.indices || !checklistPrefix.containsMatchIn(lines[lineIndex])) return body
        lines[lineIndex] = if (checked) lines[lineIndex].replaceFirst(Regex("^- \\[ \\]"), "- [x]")
            else lines[lineIndex].replaceFirst(Regex("^- \\[[xX]\\]"), "- [ ]")
        return lines.joinToString("\n")
    }

    fun checkedItems(body: String): List<ChecklistLine> = checklist(body).filter { it.checked }
    fun uncheckedItems(body: String): List<ChecklistLine> = checklist(body).filterNot { it.checked }
    fun allChecklistItemsChecked(body: String): Boolean = checklist(body).let { it.isNotEmpty() && it.all(ChecklistLine::checked) }

    fun deleteCheckedItems(body: String): String = body.lines().filterNot { line ->
        checklistPrefix.find(line)?.groupValues?.get(1)?.equals("x", true) == true
    }.joinToString("\n").trimEnd()
}
