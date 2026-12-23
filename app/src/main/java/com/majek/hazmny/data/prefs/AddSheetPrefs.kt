package com.majek.hazmny.data.prefs

import android.content.Context
import com.majek.hazmny.data.PaymentMethod

/**
 * What شيت الإضافة remembers between openings: the envelope and the payment method he used
 * last. It saves two taps on every spend he records the same way he recorded the one before.
 *
 * Only a hint: a name that no longer exists in the open month falls back to the first
 * envelope, so a deleted or renamed envelope can never leave the sheet pointing at nothing.
 */
interface AddSheetDefaults {
    fun lastEnvelopeName(): String?
    fun lastPaymentMethod(): String?
    fun remember(envelopeName: String?, paymentMethod: String?)

    /** Used by tests and by any caller that has no preferences to read. */
    object None : AddSheetDefaults {
        override fun lastEnvelopeName(): String? = null
        override fun lastPaymentMethod(): String? = null
        override fun remember(envelopeName: String?, paymentMethod: String?) = Unit
    }
}

/** The real store: one small preferences file, written only when a spend is saved. */
class PrefsAddSheetDefaults(context: Context) : AddSheetDefaults {

    private val prefs =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun lastEnvelopeName(): String? =
        prefs.getString(ENVELOPE_KEY, null)?.takeIf { it.isNotBlank() }

    override fun lastPaymentMethod(): String? =
        PaymentMethod.normalize(prefs.getString(METHOD_KEY, null))

    override fun remember(envelopeName: String?, paymentMethod: String?) {
        prefs.edit()
            .putString(ENVELOPE_KEY, envelopeName?.takeIf { it.isNotBlank() })
            .putString(METHOD_KEY, PaymentMethod.normalize(paymentMethod))
            .apply()
    }

    private companion object {
        const val FILE = "hazmny_prefs"
        const val ENVELOPE_KEY = "add_sheet_last_envelope"
        const val METHOD_KEY = "add_sheet_last_payment_method"
    }
}
