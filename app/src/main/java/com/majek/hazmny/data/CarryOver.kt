package com.majek.hazmny.data

/**
 * ترحيل فايض الظرف. Switch, not a rule: with it off the new month starts on exactly last
 * month's allocations, the way it always has. With it on, each envelope carries what was
 * left in it, so money he did not spend is still there to spend.
 *
 * An overspent envelope never drags the next month below zero: the carry stops at zero and
 * the rest stays a fact about the month that overspent, not a debt on the new one.
 */
object CarryOver {

    fun allocation(
        previousAllocationPiastres: Long,
        previousSpentPiastres: Long,
        enabled: Boolean
    ): Long {
        if (!enabled) return previousAllocationPiastres
        val leftover = previousAllocationPiastres - previousSpentPiastres
        return (previousAllocationPiastres + leftover).coerceAtLeast(0L)
    }
}
