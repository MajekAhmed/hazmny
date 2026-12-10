package com.majek.hazmny.ui.splash

import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.majek.hazmny.ui.motion.HazmnyMotion
import com.majek.hazmny.ui.style.HazmnyStyle
import kotlinx.coroutines.delay

/**
 * In-app splash: the logo on the app background with a small spring entrance, and the dots
 * loader underneath. Same background colour as the OS splash, so the handover from the
 * system splash is invisible.
 *
 * It sits over the shell rather than in front of it: the dashboard is already composing and
 * reading the database underneath, so the wait is not the splash time plus the load time.
 * [holdMillis] is only a floor.
 */
/** Test hook: the on-device walkthrough waits for this tag to disappear. */
const val SPLASH_TAG = "hazmny-splash"

@Composable
fun HazmnySplashScreen(
    modifier: Modifier = Modifier,
    showLoader: Boolean = true,
    animated: Boolean = true,
    staticPhase: Int = 0,
    onFinished: (() -> Unit)? = null,
    holdMillis: Long = 600L
) {
    var visible by remember { mutableStateOf(!animated) }
    LaunchedEffect(Unit) {
        visible = true
        if (onFinished != null) {
            delay(holdMillis)
            onFinished()
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.94f,
        animationSpec = HazmnyMotion.enterSpring(),
        label = "splashLogo"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = HazmnyMotion.enterSpring(),
        label = "splashAlpha"
    )

    Box(
        // Tagged so the on-device walkthrough can wait for the logo to go before it
        // photographs a screen: the shell composes underneath, so every picture taken
        // during the hold showed the splash instead of the step it was named after.
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyStyle.AnchorGradient)
            .testTag(SPLASH_TAG),
        contentAlignment = Alignment.Center
    ) {
        HazmnyLoadingMark(
            logoSize = 176.dp,
            showLoader = showLoader,
            animated = animated,
            staticPhase = staticPhase,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
        )
    }
}

/** Animator duration scale 0 means the owner turned system animations off. */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) > 0f
    }
}
