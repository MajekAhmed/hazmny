package com.majek.hazmny.data

/**
 * How a spend was paid. Stored as a short text key, null when he has not said.
 *
 * It never changes a total on its own: it is there so the month can answer "how much went
 * from the card" without him keeping a second sheet.
 */
object PaymentMethod {
    const val CASH = "cash"
    const val ONLINE = "online"
    const val CARD = "card"

    /** Order he reads them in the chips: cash first, then the two that leave a trace. */
    val ALL = listOf(CASH, ONLINE, CARD)

    /** Anything unknown becomes null, so an odd key can never break a screen. */
    fun normalize(value: String?): String? =
        value?.trim()?.lowercase()?.takeIf { it in ALL }

    fun isKnown(value: String?): Boolean = normalize(value) != null
}
