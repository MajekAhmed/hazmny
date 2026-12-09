package com.majek.hazmny.ui.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.ui.style.HazmnyStyle

/**
 * The app's one loading picture: the logo and the dots under it.
 *
 * The splash and every screen that has to wait draw this, so a wait never looks like an
 * empty page with a spinner on it. The logo is the real artwork, the same file عن التطبيق
 * and the lock screen use.
 */
@Composable
fun HazmnyLoadingMark(
    modifier: Modifier = Modifier,
    logoSize: Dp = 132.dp,
    showLoader: Boolean = true,
    animated: Boolean = true,
    staticPhase: Int = 0,
    dotColor: Color = Color.White
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(R.drawable.logo_mascot),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.size(logoSize)
        )
        if (showLoader) {
            Spacer(modifier = Modifier.height(24.dp))
            WindowsDotsLoader(
                color = dotColor,
                animated = animated,
                staticPhase = staticPhase
            )
        }
    }
}

/**
 * A whole screen of it, on the navy the OS splash hands over to: the wait between the
 * system splash and the first figures looks like the splash, not like a blank page.
 */
@Composable
fun HazmnyLoadingScreen(
    modifier: Modifier = Modifier,
    logoSize: Dp = 132.dp,
    animated: Boolean = true,
    staticPhase: Int = 0
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyStyle.AnchorGradient),
        contentAlignment = Alignment.Center
    ) {
        HazmnyLoadingMark(
            logoSize = logoSize,
            animated = animated,
            staticPhase = staticPhase
        )
    }
}
