package com.majek.hazmny.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The bar on its own, once per resting position, so the neck can be checked at
 * every slot. These are resting states only: a still cannot show the morph.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class GooeyNavBarScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val tabs = listOf(
        NavTab("dashboard", Icons.Filled.Home, R.string.dashboard),
        NavTab("envelopes", Icons.AutoMirrored.Filled.List, R.string.envelopes),
        NavTab("online", Icons.Filled.ShoppingCart, R.string.online),
        NavTab("history", Icons.Filled.DateRange, R.string.history)
    )

    private fun render(route: String, name: String) {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HazmnyColors.AppBackground)
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        GooeyNavBar(
                            tabs = tabs,
                            currentRoute = route,
                            onNavigate = {},
                            modifier = Modifier.padding(bottom = 0.dp),
                            // A device's gesture area is 24dp here, so the still
                            // shows the labels clearing it.
                            bottomInset = 24.dp
                        )
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/$name")
    }

    @Test
    fun barAtHome() = render("dashboard", "navbar-home-ar.png")

    @Test
    fun barAtEnvelopes() = render("envelopes", "navbar-envelopes-ar.png")

    @Test
    fun barAtHistory() = render("history", "navbar-history-ar.png")
}
