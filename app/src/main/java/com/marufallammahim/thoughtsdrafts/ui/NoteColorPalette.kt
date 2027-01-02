package com.marufallammahim.thoughtsdrafts.ui

import androidx.compose.ui.graphics.Color

data class NoteColorChoice(val key: String, val label: String, val hex: String)
data class NoteColorSelection(val backgroundKey: String, val textKey: String)

/** Stores both selections in the existing paperColorKey column as BG_KEY|TEXT_KEY. */
object NoteColorPalette {
    val backgrounds = listOf(
        NoteColorChoice("WARM_IVORY", "Warm Ivory", "#FAF4E1"),
        NoteColorChoice("BUTTER_CREAM", "Butter Cream", "#FFF1B8"),
        NoteColorChoice("SOFT_SAND", "Soft Sand", "#EFE6D5"),
        NoteColorChoice("BLUSH_PINK", "Blush Pink", "#FADDE1"),
        NoteColorChoice("PEACH_GLOW", "Peach Glow", "#FCE1CC"),
        NoteColorChoice("MINT_MIST", "Mint Mist", "#DDF3E4"),
        NoteColorChoice("SAGE_LEAF", "Sage Leaf", "#DFE8D6"),
        NoteColorChoice("SKY_PAPER", "Sky Paper", "#DCEBF7"),
        NoteColorChoice("LAVENDER_CLOUD", "Lavender Cloud", "#E6E0F5"),
        NoteColorChoice("COOL_ASH", "Cool Ash", "#E6E8EA"),
        NoteColorChoice("HONEY_MUSTARD", "Honey Mustard", "#E6C665"),
        NoteColorChoice("TERRACOTTA_CORAL", "Terracotta Coral", "#E08E79"),
        NoteColorChoice("TEAL_BREEZE", "Teal Breeze", "#7AB8B1"),
        NoteColorChoice("SLATE_BLUE", "Slate Blue", "#4A627A"),
        NoteColorChoice("PLUM_DUSK", "Plum Dusk", "#5B4B6B"),
        NoteColorChoice("FOREST_INK", "Forest Ink", "#2E4F41"),
        NoteColorChoice("ESPRESSO_PAPER", "Espresso Paper", "#4E3B31"),
        NoteColorChoice("MIDNIGHT_NAVY", "Midnight Navy", "#1E2A3A"),
        NoteColorChoice("BURGUNDY_NOTE", "Burgundy Note", "#5C2A35"),
        NoteColorChoice("GRAPHITE_DARK", "Graphite Dark", "#232528")
    )
    val textColors = listOf(
        NoteColorChoice("AUTO", "Auto", "#000000"),
        NoteColorChoice("INK_BLACK", "Ink Black", "#1F1F1C"),
        NoteColorChoice("CHARCOAL", "Charcoal", "#42423E"),
        NoteColorChoice("ESPRESSO", "Espresso", "#4A3228"),
        NoteColorChoice("NAVY", "Navy", "#1B365D"),
        NoteColorChoice("FOREST", "Forest", "#1F4D36"),
        NoteColorChoice("CRIMSON", "Crimson", "#8C2323"),
        NoteColorChoice("IVORY_WHITE", "Ivory White", "#F4F2EA")
    )
    private val legacy = mapOf(
        "DEFAULT" to "DEFAULT", "IVORY" to "WARM_IVORY",
        "MUSTARD" to "HONEY_MUSTARD", "CORAL" to "TERRACOTTA_CORAL",
        "TEAL" to "TEAL_BREEZE"
    )

    fun decode(value: String?): NoteColorSelection {
        val raw = value.orEmpty().trim()
        if (raw.isBlank()) return NoteColorSelection("DEFAULT", "AUTO")
        if ('|' in raw) {
            val parts = raw.split('|', limit = 2)
            val bg = parts[0].takeIf { it == "DEFAULT" || backgrounds.any { item -> item.key == it } } ?: "DEFAULT"
            val text = parts.getOrNull(1)?.takeIf { key -> textColors.any { it.key == key } } ?: "AUTO"
            return NoteColorSelection(bg, text)
        }
        return NoteColorSelection(legacy[raw.uppercase()] ?: "DEFAULT", "AUTO")
    }

    fun encode(backgroundKey: String, textKey: String): String {
        val bg = backgroundKey.takeIf { it == "DEFAULT" || backgrounds.any { item -> item.key == it } } ?: "DEFAULT"
        val text = textKey.takeIf { key -> textColors.any { it.key == key } } ?: "AUTO"
        return "$bg|$text"
    }

    fun backgroundHex(key: String): String? = backgrounds.firstOrNull { it.key == key }?.hex

    fun textHex(key: String, backgroundHex: String): String {
        val dark = "#1F1F1C"
        val light = "#F4F2EA"
        val requested = if (key == "AUTO") null else textColors.firstOrNull { it.key == key }?.hex
        if (requested != null && contrastRatio(requested, backgroundHex) >= 4.5) return requested
        // Keep a manual color when readable; otherwise choose the higher-contrast neutral.
        return listOf(dark, light).maxBy { contrastRatio(it, backgroundHex) }
    }

    fun contrastRatio(foregroundHex: String, backgroundHex: String): Double {
        val foreground = luminance(foregroundHex)
        val background = luminance(backgroundHex)
        return (maxOf(foreground, background) + 0.05) / (minOf(foreground, background) + 0.05)
    }

    private fun luminance(hex: String): Double {
        val value = hex.removePrefix("#")
        require(value.length == 6) { "Expected #RRGGBB" }
        fun channel(offset: Int): Double {
            val srgb = value.substring(offset, offset + 2).toInt(16) / 255.0
            return if (srgb <= 0.04045) srgb / 12.92 else Math.pow((srgb + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(0) + 0.7152 * channel(2) + 0.0722 * channel(4)
    }
}

/** Safe parser for persisted palette values. */
fun parseColorOr(hex: String?, fallback: Color): Color {
    val value = hex?.removePrefix("#") ?: return fallback
    val argb = try {
        when (value.length) {
            3 -> 0xFF000000L or value.map { it.toString().repeat(2) }.joinToString("").toLong(16)
            4 -> value.map { it.toString().repeat(2) }.joinToString("").toLong(16)
            6 -> 0xFF000000L or value.toLong(16)
            8 -> value.toLong(16)
            else -> return fallback
        }
    } catch (_: NumberFormatException) { return fallback }
    return Color(argb)
}
