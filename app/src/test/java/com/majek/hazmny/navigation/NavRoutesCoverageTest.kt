package com.majek.hazmny.navigation

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every route the app declares has a destination in the graph.
 *
 * مصادر الدخل shipped with a route, a navigate call and no composable behind it, so opening
 * it from الإعدادات threw IllegalArgumentException and closed the app. A still cannot catch
 * that and neither can a screen test: the crash lives in the wiring between screens. This
 * test reads the declarations and the graph and compares them, so a route added in one place
 * and forgotten in the other fails the build instead of the app.
 *
 * The graph is the only place destinations are registered and it is built at runtime, so its
 * source file is the record this test parses.
 */
class NavRoutesCoverageTest {

    @Test
    fun everyDeclaredRouteHasADestination() {
        val source = navGraphSource().readText()
        val registered = Regex("""composable\(\s*(?:route\s*=\s*)?Routes\.([A-Za-z0-9_]+)""")
            .findAll(source)
            .map { it.groupValues[1] }
            .toSet()
        assertTrue(
            "no destination was found in NavGraph.kt, so this check would pass on an empty graph",
            registered.isNotEmpty()
        )

        val declared = Routes::class.java.declaredFields
            .filter {
                it.type == String::class.java &&
                    java.lang.reflect.Modifier.isStatic(it.modifiers)
            }
            .map { it.name }
            .toSet()
        assertTrue("Routes declares no route constants", declared.isNotEmpty())

        val missing = (declared - registered).sorted()
        assertTrue(
            "declared in Routes and reachable by navigate(), but no composable in " +
                "HazmnyNavHost registers them: $missing",
            missing.isEmpty()
        )
    }

    /**
     * Unit tests run from the module directory, but the path is not worth guessing: both
     * shapes are tried and the failure says where it looked.
     */
    private fun navGraphSource(): File {
        val candidates = listOf(
            File("src/main/java/com/majek/hazmny/navigation/NavGraph.kt"),
            File("app/src/main/java/com/majek/hazmny/navigation/NavGraph.kt")
        )
        return candidates.firstOrNull { it.isFile }
            ?: error(
                "NavGraph.kt was not found from ${File(".").absolutePath}; looked in " +
                    candidates.joinToString { it.path }
            )
    }
}
