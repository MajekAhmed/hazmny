package com.majek.hazmny.data

/**
 * محفظة لكل طريقة دفع: الكاش اللي في جيبه، الحساب البنكي اللي الراتب بينزل عليه،
 * وكارت المشتريات اللي بيربط عليه.
 *
 * المحفظة هي مكان الفلوس. الظرف ميزانية، مش مكان فلوس، فالاتنين مايتجمعوش في رقم واحد
 * ومابيتخصمش بعض. المصروف الواحد بيلمس الاتنين: بيقلل رصيد المحفظة اللي دفع منها،
 * وبيقلل متبقي الظرف اللي اتحمّل عليه.
 */
enum class Wallet(val key: String) {
    CASH(PaymentMethod.CASH),
    BANK(PaymentMethod.ONLINE),
    CARD(PaymentMethod.CARD);

    companion object {
        /** طريقة الدفع بتحوّل لمحفظتها. null يعني «مش محددة» ومابتدخلش أي رصيد. */
        fun ofPaymentMethod(method: String?): Wallet? =
            when (PaymentMethod.normalize(method)) {
                PaymentMethod.CASH -> CASH
                PaymentMethod.ONLINE -> BANK
                PaymentMethod.CARD -> CARD
                else -> null
            }

        fun ofKey(key: String?): Wallet? = entries.firstOrNull { it.key == key }
    }
}
