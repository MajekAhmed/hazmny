package com.majek.hazmny.ui.style

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.majek.hazmny.R
import com.majek.hazmny.data.PaymentMethod
import com.majek.hazmny.theme.HazmnyHues

/**
 * The three ways a spend leaves his pocket, named and coloured in one place so the sheet and
 * the dashboard cannot drift apart.
 */
@StringRes
fun paymentMethodLabel(method: String): Int = when (method) {
    PaymentMethod.CASH -> R.string.payment_method_cash
    PaymentMethod.ONLINE -> R.string.payment_method_online
    else -> R.string.payment_method_card
}

fun paymentMethodAccent(method: String): Color = when (method) {
    PaymentMethod.CASH -> HazmnyHues.Green.base
    PaymentMethod.ONLINE -> HazmnyHues.Blue.base
    else -> HazmnyHues.Violet.base
}
