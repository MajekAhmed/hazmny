package com.majek.hazmny.ui.lock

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.data.lock.AppLock
import com.majek.hazmny.data.lock.LockSession
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.style.HazmnyStyle

/**
 * الإعدادات ← قفل التطبيق: the four digits, and the switch that turns the lock on.
 *
 * The digits are typed twice so a slip cannot lock him out of his own money, and
 * turning the lock off or changing the PIN asks for the current one first.
 */
@Composable
fun AppLockScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(AppLock.isEnabled(context)) }
    var currentText by remember { mutableStateOf("") }
    var pinText by remember { mutableStateOf("") }
    var confirmText by remember { mutableStateOf("") }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    fun clearInputs() {
        currentText = ""
        pinText = ""
        confirmText = ""
    }

    /** Turning it on, or changing the digits: the same two fields either way. */
    fun savePin() {
        if (!AppLock.isValidPin(pinText)) {
            errorRes = R.string.lock_short
            return
        }
        if (pinText != confirmText) {
            errorRes = R.string.lock_mismatch
            return
        }
        if (enabled && !AppLock.verify(context, currentText)) {
            errorRes = R.string.lock_wrong_current
            return
        }
        AppLock.setPin(context, pinText)
        // He just typed them, so this run stays open: the lock is for the next opening.
        LockSession.unlocked = true
        enabled = true
        errorRes = null
        clearInputs()
    }

    fun turnOff() {
        if (!AppLock.verify(context, currentText)) {
            errorRes = R.string.lock_wrong_current
            return
        }
        AppLock.clear(context)
        enabled = false
        errorRes = null
        clearInputs()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .testTag("app-lock-screen")
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.lock_settings_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.cancel),
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.TextSecondary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.lock_settings_hint),
            style = MaterialTheme.typography.labelSmall,
            color = HazmnyColors.TextSecondary
        )
        Spacer(Modifier.height(18.dp))
        if (enabled) {
            PinField(
                value = currentText,
                onValueChange = { currentText = it.take(AppLock.PIN_LENGTH); errorRes = null },
                label = stringResource(R.string.lock_pin_current),
                tag = "lock-current"
            )
            Spacer(Modifier.height(10.dp))
        }
        PinField(
            value = pinText,
            onValueChange = { pinText = it.take(AppLock.PIN_LENGTH); errorRes = null },
            label = stringResource(R.string.lock_pin_label),
            tag = "lock-pin"
        )
        Spacer(Modifier.height(10.dp))
        PinField(
            value = confirmText,
            onValueChange = { confirmText = it.take(AppLock.PIN_LENGTH); errorRes = null },
            label = stringResource(R.string.lock_pin_confirm),
            tag = "lock-confirm"
        )
        errorRes?.let {
            Text(
                text = stringResource(it),
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.RedAlert,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        PrimaryPill(
            text = stringResource(if (enabled) R.string.lock_change else R.string.lock_turn_on),
            background = HazmnyColors.NavyPrimary,
            onClick = ::savePin
        )
        if (enabled) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .clickable(onClick = ::turnOff)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.lock_turn_off),
                    style = MaterialTheme.typography.labelLarge,
                    color = HazmnyColors.RedAlert
                )
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun PrimaryPill(text: String, background: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White
        )
    }
}

@Composable
private fun PinField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    tag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        singleLine = true,
        shape = RoundedCornerShape(HazmnyStyle.CardRadius),
        label = { Text(label) },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
    )
}
