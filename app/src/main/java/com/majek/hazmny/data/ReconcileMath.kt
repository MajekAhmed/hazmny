package com.majek.hazmny.data

/**
 * تسوية الظرف: he counts what is actually left and the app writes the difference.
 *
 * The sign is the whole thing: a positive [delta] means the app believed there was more money
 * left than there is, so it adds to the envelope's spending. A negative one hands the money
 * back. Nothing is ever edited in place.
 */
object ReconcileMath {

    fun delta(currentRemainingPiastres: Long, realRemainingPiastres: Long): Long =
        currentRemainingPiastres - realRemainingPiastres
}
