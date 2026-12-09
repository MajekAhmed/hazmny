package com.majek.hazmny.data.crash

/**
 * Which screen the app was on, for the crash note.
 *
 * The crash he reported came back as a Compose runtime stack with no line of the app's
 * own code in it, so the note could not say where it happened. This is one string and no
 * dependencies at all — no Compose, no Room, no resources — written by the nav host when
 * the route changes and read by [CrashLog] when it writes a note. It is deliberately
 * dumb: nothing here can fail, and nothing here is shown to him.
 */
object ScreenTrace {

    /** The route of the screen on top, e.g. `income` or `envelope_detail/12`. */
    @Volatile
    var route: String? = null
        private set

    fun onRoute(newRoute: String?) {
        route = newRoute
    }
}
