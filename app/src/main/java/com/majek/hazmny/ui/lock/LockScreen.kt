package com.majek.hazmny.ui.lock

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.data.lock.AppLock
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.style.HazmnyStyle

/**
 * The lock itself: his logo, four dots, and a keypad. Nothing behind it is drawn until
 * the digits are right, so a screenshot of the app is not a way around it.
 */
@Composable
fun LockScreen(
    pin: String,
    hasError: Boolean,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onDeviceLock: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyStyle.AnchorGradient)
            .testTag("lock-screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(72.dp))
        Image(
            painter = painterResource(R.drawable.logo_mascot_hd),
            contentDescription = null,
            modifier = Modifier.size(72.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.lock_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.lock_subtitle),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.75f)
        )
        Spacer(Modifier.height(26.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(AppLock.PIN_LENGTH) { index ->
                val filled = index < pin.length
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(
                            if (filled) Color.White else Color.White.copy(alpha = 0.28f)
                        )
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = if (hasError) stringResource(R.string.lock_wrong) else " ",
            style = MaterialTheme.typography.labelMedium,
            color = HazmnyColors.RedAlert,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.weight(1f))
        Keypad(onDigit = onDigit, onBackspace = onBackspace)
        if (onDeviceLock != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.lock_use_device),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onDeviceLock)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .testTag("lock-device")
            )
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun Keypad(onDigit: (Char) -> Unit, onBackspace: () -> Unit) {
    val rows = listOf("123", "456", "789")
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { digit -> Key(digit.toString()) { onDigit(digit) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(72.dp))
            Key("0") { onDigit('0') }
            Key(stringResource(R.string.lock_delete), onBackspace)
        }
    }
}

@Composable
private fun Key(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Medium,
            color = Color.White
        )
    }
}
