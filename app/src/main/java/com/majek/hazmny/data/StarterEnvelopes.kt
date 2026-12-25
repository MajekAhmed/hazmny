package com.majek.hazmny.data

/**
 * The envelopes a brand-new install starts with, in the order the wizard's split step shows
 * them, and the names are the mockup's own: seven rows, no personal names, and any of them can
 * be renamed later from the envelope screen like any other envelope.
 *
 * Nothing exists in a release build on first launch, so «وَرَّع الأظرف» had nothing to
 * distribute and «اقترح توزيع» had nothing to fill: the second step of the wizard was a dead
 * end for the one person the wizard exists for. These are the names the approved mockup draws,
 * and they are only written when the app has no envelope at all — an existing ledger is never
 * touched, and a user who deleted every envelope on purpose keeps his empty list until he adds
 * one himself... except that a list emptied on purpose is indistinguishable from a fresh
 * install, so the guard is the month: the starter set is only written while the app has no
 * month either, which is the true first run.
 */
object StarterEnvelopes {

    /** Name and the icon key the envelope editor already understands (EnvelopeIconChoices). */
    data class Starter(val name: String, val icon: String)

    val SET: List<Starter> = listOf(
        Starter("معروف البيت", "home"),
        Starter("مواصلات", "car"),
        Starter("طعام بره", "restaurant"),
        Starter("مرافق", "bolt"),
        Starter("تعليم", "school"),
        Starter("طوارئ", "warning"),
        Starter("مصاريف شخصية", "person")
    )

    val NAMES: List<String> = SET.map { it.name }

    /** True when this really is a first run: nothing to lose by starting the set. */
    fun shouldSeed(envelopeCount: Int, monthCount: Int): Boolean =
        envelopeCount == 0 && monthCount == 0
}
