package com.majek.hazmny.data.lock

/**
 * Whether this run of the app has already been opened with the PIN.
 *
 * It lives in memory only: the process ending locks the app again, and leaving it
 * for another app locks it too (the activity says so when it stops).
 */
object LockSession {
    var unlocked: Boolean = false
}
