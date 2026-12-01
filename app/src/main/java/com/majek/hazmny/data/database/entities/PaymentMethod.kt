package com.majek.hazmny.data.database.entities

/**
 * How a fixed monthly obligation is paid.
 *
 * Both kinds behave the same way: a fixed amount that is paid once per month and
 * marked as paid. The difference is only where the money leaves from:
 * - [ONLINE]: bank account / card. Shown on the online screen (`PROJECT.md §7`).
 * - [CASH]: from the salary in hand. Shown next to the envelope cash total.
 *
 * A fixed obligation never belongs to an envelope: envelopes are reserved money
 * spent in parts during the month (owner decision, 2026-11-30).
 */
enum class PaymentMethod {
    ONLINE,
    CASH,
}
