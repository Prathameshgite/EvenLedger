package com.evenledger.app.data.export

import com.evenledger.app.domain.format.MoneyFormatter
import com.evenledger.app.domain.model.GroupLedgerSummary
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object CsvExporter {

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun buildGroupCsv(summary: GroupLedgerSummary): String {
        val baseCode = summary.group.baseCurrencyCode
        val memberMap = summary.members.associateBy { it.id }

        return buildString {
            appendLine(
                csvRow(
                    listOf(
                        "Type",
                        "Date",
                        "Title / Note",
                        "Category",
                        "Original Amount",
                        "Original Currency",
                        "Base Amount ($baseCode)",
                        "Split Mode",
                        "Paid By",
                        "Split Breakdown"
                    )
                )
            )

            summary.expenses.forEach { expense ->
                val date = LocalDate.ofEpochDay(expense.expenseDateEpochDay).format(dateFormatter)
                val paidBy = expense.payers.joinToString("; ") { p ->
                    val name = memberMap[p.memberId]?.name ?: "Member #${p.memberId}"
                    "$name: ${MoneyFormatter.formatMinor(p.paidBaseMinor, baseCode)}"
                }
                val splitText = expense.splits.joinToString("; ") { s ->
                    val name = memberMap[s.memberId]?.name ?: "Member #${s.memberId}"
                    "$name: ${MoneyFormatter.formatMinor(s.owedBaseMinor, baseCode)}"
                }
                appendLine(
                    csvRow(
                        listOf(
                            "Expense",
                            date,
                            expense.title,
                            expense.category.label,
                            MoneyFormatter.formatMinor(expense.originalAmountMinor, expense.currencyCode),
                            expense.currencyCode,
                            MoneyFormatter.formatMinor(expense.baseAmountMinor, baseCode),
                            expense.splitMode.name,
                            paidBy,
                            splitText
                        )
                    )
                )
            }

            summary.settlements.forEach { s ->
                val date = LocalDate.ofEpochDay(s.settledDateEpochDay).format(dateFormatter)
                val fromName = memberMap[s.fromMemberId]?.name ?: "Member #${s.fromMemberId}"
                val toName = memberMap[s.toMemberId]?.name ?: "Member #${s.toMemberId}"
                appendLine(
                    csvRow(
                        listOf(
                            "Settlement",
                            date,
                            s.note.ifBlank { "$fromName paid $toName" },
                            "Settlement",
                            MoneyFormatter.formatMinor(s.originalAmountMinor, s.currencyCode),
                            s.currencyCode,
                            MoneyFormatter.formatMinor(s.amountBaseMinor, baseCode),
                            "SETTLEMENT",
                            fromName,
                            "To $toName"
                        )
                    )
                )
            }

            appendLine()
            appendLine(csvRow(listOf("Member", "Total Paid ($baseCode)", "Fair Share ($baseCode)", "Net Balance ($baseCode)")))
            summary.balances.forEach { bal ->
                appendLine(
                    csvRow(
                        listOf(
                            bal.member.name,
                            MoneyFormatter.formatMinor(bal.totalPaidBaseMinor, baseCode),
                            MoneyFormatter.formatMinor(bal.totalOwedBaseMinor, baseCode),
                            MoneyFormatter.formatMinor(bal.netBalanceBaseMinor, baseCode, showPlusSign = true)
                        )
                    )
                )
            }
        }
    }

    private fun csvRow(fields: List<String>): String =
        fields.joinToString(",") { escapeCsv(it) }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        val sanitized = if (value.startsWith("=") || value.startsWith("+") || value.startsWith("-") || value.startsWith("@")) {
            // Prevent CSV spreadsheet formula injection if value isn't purely a negative currency figure
            if (value.matches(Regex("^-[0-9.,₹$€£¥A-Za-z ]+$"))) value else "'$value"
        } else {
            value
        }
        return if (needsQuotes) "\"${sanitized.replace("\"", "\"\"")}\"" else sanitized
    }
}
