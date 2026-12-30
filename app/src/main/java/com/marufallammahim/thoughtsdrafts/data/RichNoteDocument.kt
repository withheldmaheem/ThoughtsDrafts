package com.marufallammahim.thoughtsdrafts.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.util.Base64

data class RichNoteDocument(val blocks: List<RichBlock>) {
    fun plainText(): String = blocks.joinToString("\n") { it.text }
    fun hasRichContent(): Boolean = blocks.any { it.type != RichBlockType.PARAGRAPH || it.bullet || it.checked || it.spans.isNotEmpty() }

    fun encode(): String {
        if (!hasRichContent()) return plainText()
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeInt(VERSION)
            out.writeInt(blocks.size)
            blocks.forEach { block ->
                out.writeInt(block.type.ordinal)
                out.writeBoolean(block.checked)
                out.writeBoolean(block.bullet)
                out.writeString(block.text)
                out.writeInt(block.spans.size)
                block.spans.forEach { span ->
                    out.writeInt(span.start)
                    out.writeInt(span.end)
                    out.writeInt(span.styles.fold(0) { bits, style -> bits or (1 shl style.ordinal) })
                }
            }
        }
        return PREFIX + Base64.getEncoder().encodeToString(bytes.toByteArray())
    }

    fun editText(blockIndex: Int, start: Int, end: Int, replacement: String, activeStyles: Set<InlineStyle> = emptySet()): RichNoteDocument {
        val block = blocks.getOrNull(blockIndex) ?: return this
        val safeStart = start.coerceIn(0, block.text.length)
        val safeEnd = end.coerceIn(safeStart, block.text.length)
        val nextText = block.text.replaceRange(safeStart, safeEnd, replacement)
        val delta = replacement.length - (safeEnd - safeStart)
        val spans = mutableListOf<RichSpan>()
        block.spans.forEach { span ->
            val a = span.start.coerceIn(0, block.text.length)
            val b = span.end.coerceIn(a, block.text.length)
            if (safeStart == safeEnd) {
                when {
                    safeStart < a -> spans += span.copy(start = a + replacement.length, end = b + replacement.length)
                    safeStart > b -> spans += span.copy(start = a, end = b)
                    else -> spans += span.copy(start = a, end = (b + replacement.length).coerceAtMost(nextText.length))
                }
            } else {
                if (a < safeStart) spans += span.copy(start = a, end = minOf(b, safeStart))
                if (b > safeEnd) spans += span.copy(start = maxOf(a, safeEnd) + delta, end = b + delta)
            }
        }
        if (replacement.isNotEmpty() && activeStyles.isNotEmpty()) spans += RichSpan(safeStart, safeStart + replacement.length, activeStyles)
        val updated = blocks.toMutableList()
        updated[blockIndex] = block.copy(text = nextText, spans = normalizeSpans(spans, nextText.length))
        return copy(blocks = updated)
    }

    fun continueChecklist(blockIndex: Int): RichNoteDocument {
        val block = blocks.getOrNull(blockIndex) ?: return this
        if (block.type != RichBlockType.CHECKLIST) return this
        return copy(blocks = blocks.toMutableList().apply { add(blockIndex + 1, RichBlock(RichBlockType.CHECKLIST)) })
    }

    fun backspaceAtStart(blockIndex: Int, cursor: Int): RichNoteDocument {
        val block = blocks.getOrNull(blockIndex) ?: return this
        if (cursor != 0 || block.type != RichBlockType.CHECKLIST) return this
        return copy(blocks = blocks.toMutableList().apply { this[blockIndex] = block.copy(type = RichBlockType.PARAGRAPH, checked = false) })
    }

    fun toggleChecklist(blockIndex: Int): RichNoteDocument {
        val block = blocks.getOrNull(blockIndex) ?: return this
        if (block.type != RichBlockType.CHECKLIST) return this
        return copy(blocks = blocks.toMutableList().apply { this[blockIndex] = block.copy(checked = !block.checked) })
    }

    companion object {
        const val PREFIX = "TD_RICH_V1:"
        private const val VERSION = 1
        private const val MAX_TEXT_BYTES = 1_048_576

        fun toPlainText(rawBody: String?): String = fromStored(rawBody).plainText()

        private fun DataOutputStream.writeString(value: String) {
            val bytes = value.toByteArray(Charsets.UTF_8)
            require(bytes.size <= MAX_TEXT_BYTES)
            writeInt(bytes.size)
            write(bytes)
        }

        private fun DataInputStream.readString(): String {
            val length = readInt()
            require(length in 0..MAX_TEXT_BYTES)
            val bytes = ByteArray(length)
            readFully(bytes)
            return bytes.toString(Charsets.UTF_8)
        }

        private val checklist = Regex("^\\s*-\\s*\\[([ xX])\\]\\s*(.*)$")
        private val heading = Regex("^\\s*(#{1,3})\\s+(.*)$")
        private val bullet = Regex("^\\s*[-*]\\s+(.*)$")

        fun fromStored(raw: String?): RichNoteDocument {
            val value = raw.orEmpty()
            if (!value.startsWith(PREFIX)) return fromMarkdown(value)
            return try {
                val input = DataInputStream(ByteArrayInputStream(Base64.getDecoder().decode(value.removePrefix(PREFIX))))
                require(input.readInt() == VERSION)
                val count = input.readInt().coerceIn(0, 10_000)
                val blocks = List(count) {
                    val type = RichBlockType.values().getOrElse(input.readInt()) { RichBlockType.PARAGRAPH }
                    val checked = input.readBoolean()
                    val isBullet = input.readBoolean()
                    val text = input.readString()
                    val spanCount = input.readInt().coerceIn(0, 20_000)
                    val spans = List(spanCount) {
                        val start = input.readInt()
                        val end = input.readInt()
                        val bits = input.readInt()
                        RichSpan(start, end, InlineStyle.values().filter { bits and (1 shl it.ordinal) != 0 }.toSet())
                    }.filter { it.styles.isNotEmpty() && it.end > it.start }
                    RichBlock(type, text, checked, isBullet, spans)
                }
                RichNoteDocument(blocks)
            } catch (_: Exception) {
                RichNoteDocument(listOf(RichBlock()))
            }
        }

        fun fromMarkdown(raw: String): RichNoteDocument {
            if (raw.isEmpty()) return RichNoteDocument(listOf(RichBlock()))
            return RichNoteDocument(raw.lines().map { line ->
                val task = checklist.matchEntire(line)
                val title = heading.matchEntire(line)
                val list = bullet.matchEntire(line)
                val block = when {
                    task != null -> RichBlock(RichBlockType.CHECKLIST, task.groupValues[2], task.groupValues[1].equals("x", true))
                    title != null -> RichBlock(when (title.groupValues[1].length) {
                        1 -> RichBlockType.HEADING_1
                        2 -> RichBlockType.HEADING_2
                        else -> RichBlockType.HEADING_3
                    }, title.groupValues[2])
                    list != null -> RichBlock(text = list.groupValues[1], bullet = true)
                    else -> RichBlock(text = line)
                }
                importInlineMarkdown(block)
            })
        }

        fun clampRange(length: Int, start: Int, end: Int): IntRange {
            if (length <= 0) return 0..-1
            val safeStart = start.coerceIn(0, length)
            val safeEnd = end.coerceIn(safeStart, length)
            return safeStart until safeEnd
        }

        private fun importInlineMarkdown(block: RichBlock): RichBlock {
            val token = Regex("\\*\\*(.*?)\\*\\*|__(.*?)__|==(.*?)==|\\^\\^(.*?)\\^\\^|//(.*?)//|(?<!_)_([^_]+)_(?!_)")
            val clean = StringBuilder()
            val spans = mutableListOf<RichSpan>()
            var cursor = 0
            token.findAll(block.text).forEach { match ->
                clean.append(block.text.substring(cursor, match.range.first))
                val value = (1..6).firstNotNullOfOrNull { match.groups[it]?.value }.orEmpty()
                val style = when {
                    match.groups[1] != null -> InlineStyle.BOLD
                    match.groups[2] != null -> InlineStyle.UNDERLINE
                    match.groups[3] != null -> InlineStyle.HIGHLIGHT
                    match.groups[4] != null -> InlineStyle.ACCENT
                    else -> InlineStyle.ITALIC
                }
                val start = clean.length
                clean.append(value)
                if (value.isNotEmpty()) spans += RichSpan(start, clean.length, setOf(style))
                cursor = match.range.last + 1
            }
            clean.append(block.text.substring(cursor))
            return block.copy(text = clean.toString(), spans = spans)
        }

        private fun normalizeSpans(spans: List<RichSpan>, length: Int): List<RichSpan> = spans.mapNotNull { span ->
            val start = span.start.coerceIn(0, length)
            val end = span.end.coerceIn(start, length)
            if (start == end || span.styles.isEmpty()) null else span.copy(start = start, end = end)
        }.sortedWith(compareBy<RichSpan> { it.start }.thenBy { it.end })
    }
}

enum class RichBlockType { PARAGRAPH, HEADING_1, HEADING_2, HEADING_3, CHECKLIST }
enum class InlineStyle { BOLD, ITALIC, UNDERLINE, HIGHLIGHT, ACCENT }
data class RichSpan(val start: Int, val end: Int, val styles: Set<InlineStyle>)
data class RichBlock(
    val type: RichBlockType = RichBlockType.PARAGRAPH,
    val text: String = "",
    val checked: Boolean = false,
    val bullet: Boolean = false,
    val spans: List<RichSpan> = emptyList()
)
