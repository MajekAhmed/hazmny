package com.majek.hazmny.theme

import androidx.compose.ui.graphics.Color

/**
 * One hue family per kind of thing, each with the three tones a card actually needs: the
 * base for an icon or a mark, a very light tint for the surface it sits on, and a deep tone
 * for text on that tint. Named here and nowhere else, so a screen never holds a literal.
 *
 * Every tint sits at the same perceived lightness (L* 92-93 in CIELAB, chroma 18, hue kept
 * from the base), so three cards in three hues weigh the same on screen and the row reads
 * as one component rather than three. Change a tint by eye and that breaks; the numbers
 * are the point.
 */
data class HueFamily(
    val base: Color,
    /** The surface: an icon tile, a chip, a card behind a figure. */
    val tint: Color,
    /** Text or an icon drawn on [tint]. */
    val deep: Color
)

object HazmnyHues {

    val Navy = HueFamily(Color(0xFF1B3F72), Color(0xFFE0EAFF), Color(0xFF12294C))
    val Blue = HueFamily(Color(0xFF2A7BE4), Color(0xFFE1EAFF), Color(0xFF1B4F9C))
    val Teal = HueFamily(Color(0xFF30B0C7), Color(0xFFBFF4FF), Color(0xFF1B7386))
    val Green = HueFamily(Color(0xFF27B87A), Color(0xFFCEF4DD), Color(0xFF15734C))
    val Amber = HueFamily(Color(0xFFF0A500), Color(0xFFFFE7CA), Color(0xFF8A5F00))
    val Orange = HueFamily(Color(0xFFE8722C), Color(0xFFFFE3D0), Color(0xFF9A4313))
    val Violet = HueFamily(Color(0xFF7C5CD6), Color(0xFFF2E6FF), Color(0xFF4B3390))
    val Pink = HueFamily(Color(0xFFD6538C), Color(0xFFFFDFEE), Color(0xFF8E2A55))
    val Red = HueFamily(Color(0xFFE84040), Color(0xFFFFE0DA), Color(0xFF9A2020))
    val Slate = HueFamily(Color(0xFF6B7280), Color(0xFFEDEEF0), Color(0xFF3D434D))

    /** In the order a list of envelopes or a ring cycles through them. */
    val all = listOf(Blue, Green, Amber, Violet, Teal, Orange, Pink, Slate)

    /**
     * A stable family for a name: the same envelope keeps its colour between screens and
     * between runs, without storing a colour for it.
     */
    fun forName(name: String): HueFamily =
        all[(name.hashCode().rem(all.size) + all.size) % all.size]

    /** The family a stored colour key means, when he picked one in the editor. */
    fun forKey(key: String?): HueFamily? = when (key) {
        "navy" -> Navy
        "blue" -> Blue
        "teal" -> Teal
        "green" -> Green
        "amber" -> Amber
        "orange" -> Orange
        "violet" -> Violet
        "pink" -> Pink
        "red" -> Red
        "slate" -> Slate
        else -> null
    }
}
