package com.majek.hazmny.data.backup

import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.database.entities.EnvelopeEntry
import com.majek.hazmny.data.database.entities.EnvelopeItem
import com.majek.hazmny.data.database.entities.ExtraExpense
import com.majek.hazmny.data.database.entities.IncomeSource
import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.database.entities.MonthEnvelope
import com.majek.hazmny.data.database.entities.MonthIncome
import com.majek.hazmny.data.database.entities.MonthOnlinePayment
import com.majek.hazmny.data.database.entities.OnlineObligation
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Everything the app holds, as one file he owns.
 *
 * The old app's data lives only on his phone, with no copy anywhere else, which is how it
 * came to be the one thing that could be lost. This is the same idea done properly: a JSON
 * file with every row the app stores, ids included, so a restore puts things back as they
 * were rather than as a summary of them.
 *
 * Amounts stay in piastres exactly as stored, dates stay ISO, and nothing is rounded,
 * totalled or dropped: a backup that recomputes is a backup that can disagree with the app.
 */
object BackupDocument {

    const val Kind = "hazmny-backup"
    const val Version = 2

    /** Every row the app has, gathered. The builder only reads it. */
    data class Snapshot(
        val months: List<Month> = emptyList(),
        val envelopeTemplates: List<Envelope> = emptyList(),
        val monthEnvelopes: List<MonthEnvelope> = emptyList(),
        val envelopeItems: List<EnvelopeItem> = emptyList(),
        val envelopeEntries: List<EnvelopeEntry> = emptyList(),
        val onlineObligations: List<OnlineObligation> = emptyList(),
        val onlinePayments: List<MonthOnlinePayment> = emptyList(),
        val extraExpenses: List<ExtraExpense> = emptyList(),
        val incomeSources: List<IncomeSource> = emptyList(),
        val monthIncome: List<MonthIncome> = emptyList(),
        val currency: String = "EGP"
    )

    fun build(snapshot: Snapshot, at: java.time.LocalDateTime = java.time.LocalDateTime.now()): String {
        val root = JSONObject()
        root.put("app", "hazmny")
        root.put("kind", Kind)
        root.put("version", Version)
        root.put("at", at.toString())
        root.put("currency", snapshot.currency)

        root.put("envelopeTemplates", snapshot.envelopeTemplates.mapJson { envelope ->
            JSONObject().apply {
                put("id", envelope.id)
                put("name", envelope.name)
                put("icon", envelope.icon ?: JSONObject.NULL)
                put("color", envelope.color ?: JSONObject.NULL)
                put("kind", envelope.kind)
                put("sortOrder", envelope.sortOrder)
                put("isActive", envelope.isActive)
            }
        })
        root.put("onlineObligations", snapshot.onlineObligations.mapJson { obligation ->
            JSONObject().apply {
                put("id", obligation.id)
                put("name", obligation.name)
                put("amount", obligation.amount)
                put("category", obligation.category)
                put("paymentTool", obligation.paymentTool)
                put("startDate", obligation.startDate.dateOrNull())
                put("endDate", obligation.endDate.dateOrNull())
                put("priority", obligation.priority)
                put("isActive", obligation.isActive)
            }
        })
        root.put("incomeSources", snapshot.incomeSources.mapJson { source ->
            JSONObject().apply {
                put("id", source.id)
                put("name", source.name)
                put("isSalary", source.isSalary)
                put("sortOrder", source.sortOrder)
                put("isActive", source.isActive)
            }
        })

        // A month carries its own children, so a restore never has to guess which row
        // belongs to which month.
        root.put("months", snapshot.months.sortedWith(compareBy({ it.year }, { it.month })).mapJson { month ->
            JSONObject().apply {
                put("id", month.id)
                put("month", month.month)
                put("year", month.year)
                put("labelMonth", month.displayMonth)
                put("labelYear", month.displayYear)
                put("salaryAmount", month.salaryAmount)
                put("salaryDay", month.salaryDay)
                put("isClosed", month.isClosed)

                put("income", snapshot.monthIncome.filter { it.monthId == month.id }.mapJson { row ->
                    JSONObject().apply {
                        put("incomeSourceId", row.incomeSourceId)
                        put("amount", row.amount)
                    }
                })

                val envelopes = snapshot.monthEnvelopes.filter { it.monthId == month.id }
                put("envelopes", envelopes.mapJson { monthEnvelope ->
                    JSONObject().apply {
                        put("id", monthEnvelope.id)
                        put("envelopeId", monthEnvelope.envelopeId)
                        put("allocatedAmount", monthEnvelope.allocatedAmount)
                        put("items", snapshot.envelopeItems
                            .filter { it.monthEnvelopeId == monthEnvelope.id }
                            .mapJson { item ->
                                JSONObject().apply {
                                    put("name", item.name)
                                    put("amount", item.amount)
                                    put("iconKey", item.iconKey ?: JSONObject.NULL)
                                    put("colorKey", item.colorKey ?: JSONObject.NULL)
                                    put("isPaid", item.isPaid)
                                    put("paidDate", item.paidDate.dateOrNull())
                                    put("paymentMethod", item.paymentMethod ?: JSONObject.NULL)
                                    put("sortOrder", item.sortOrder)
                                }
                            })
                        put("entries", snapshot.envelopeEntries
                            .filter { it.monthEnvelopeId == monthEnvelope.id }
                            .mapJson { entry ->
                                JSONObject().apply {
                                    put("description", entry.description)
                                    put("amount", entry.amount)
                                    put("date", entry.date.toString())
                                    put("paymentMethod", entry.paymentMethod ?: JSONObject.NULL)
                                }
                            })
                    }
                })

                put("online", snapshot.onlinePayments.filter { it.monthId == month.id }.mapJson { payment ->
                    JSONObject().apply {
                        put("obligationId", payment.obligationId)
                        put("amountPaid", payment.amountPaid)
                        put("isPaid", payment.isPaid)
                        put("paidDate", payment.paidDate.dateOrNull())
                        put("paymentMethod", payment.paymentMethod ?: JSONObject.NULL)
                    }
                })

                put("extras", snapshot.extraExpenses.filter { it.monthId == month.id }.mapJson { extra ->
                    JSONObject().apply {
                        put("description", extra.description)
                        put("amount", extra.amount)
                        put("date", extra.date.toString())
                        put("paymentMethod", extra.paymentMethod ?: JSONObject.NULL)
                    }
                })
            }
        })

        return root.toString(2)
    }

    /** The name he sees in the share sheet: dated, so two files never look alike. */
    fun fileName(at: java.time.LocalDateTime = java.time.LocalDateTime.now()): String {
        val pad = { n: Int -> n.toString().padStart(2, '0') }
        return "hazmny-backup-${at.year}-${pad(at.monthValue)}-${pad(at.dayOfMonth)}-" +
            "${pad(at.hour)}-${pad(at.minute)}.json"
    }

    private fun LocalDate?.dateOrNull(): Any = this?.toString() ?: JSONObject.NULL

    private fun <T> List<T>.mapJson(block: (T) -> JSONObject): JSONArray {
        val array = JSONArray()
        forEach { array.put(block(it)) }
        return array
    }
}
