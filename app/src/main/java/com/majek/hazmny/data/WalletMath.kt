package com.majek.hazmny.data

/**
 * حساب رصيد المحفظة: الافتتاحي + اللي دخل − اللي خرج.
 *
 * الأرقام دي بتتجمّع من الصفوف نفسها (مصاريف ومرتبات وتحويلات) مش من رقم مخزّن، عشان
 * الرصيد مايختلفش عن السجل. التحويل بيتحسب مرة داخل ومرة خارج بنفس المبلغ، فصافي أثره
 * على مجموع المحافظ صفر.
 *
 * المحفظة ينفع تبقى بالسالب: معناه إنه صرف فلوس مش في المحفظة (سلفة أو سحب مش مسجل)،
 * والحركة بتتسجل زي ما هي والتنبيه هو اللي بيقول، مش منع الحركة.
 */
object WalletMath {

    data class Balance(
        val wallet: Wallet,
        val openingPiastres: Long,
        val inPiastres: Long,
        val outPiastres: Long
    ) {
        val piastres: Long get() = openingPiastres + inPiastres - outPiastres
        val isNegative: Boolean get() = piastres < 0L
    }

    fun balance(wallet: Wallet, opening: Long, inflow: Long, outflow: Long): Balance =
        Balance(wallet = wallet, openingPiastres = opening, inPiastres = inflow, outPiastres = outflow)

    /** مجموع اللي معاه: كاش + بنك − اللي على الكارت (الكارت رصيده سالب أصلاً). */
    fun total(balances: Collection<Balance>): Long = balances.sumOf { it.piestres }
}
