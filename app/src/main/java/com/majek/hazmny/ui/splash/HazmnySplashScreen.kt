package com.majek.hazmny.ui.splash

import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.motion.HazmnyMotion
import com.majek.hazmny.ui.style.HazmnyStyle
import kotlinx.coroutines.delay

/**
 * In-app splash: the logo on the app background with a small spring entrance,
 * and the dots loader underneath. Same background colour as the OS splash, so
 * the handover from the system splash is invisible.
 */
@Composable
fun HazmnySplashScreen(
    modifier: Modifier = Modifier,
    showLoader: Boolean = true,
    animated: Boolean = true,
    staticPhase: Int = 0,
    onFinished: (() -> Unit)? = null,
    holdMillis: Long = 900L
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
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyStyle.AnchorGradient),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.logo_mascot),
                contentDescription = null,
                modifier = Modifier
                    .size(176.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
            )
            if (showLoader) {
                Spacer(modifier = Modifier.height(28.dp))
                WindowsDotsLoader(
                    color = Color.White,
                    animated = animated,
                    staticPhase = staticPhase
                )
            }
        }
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
