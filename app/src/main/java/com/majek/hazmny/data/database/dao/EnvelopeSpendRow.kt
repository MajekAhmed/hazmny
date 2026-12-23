package com.majek.hazmny.data.database.dao

/** One envelope's total spend in a month, for ترحيل الفايض. */
data class EnvelopeSpendRow(
    val envelopeId: Long,
    val spent: Long
)
