package com.evenledger.app.domain.format

import com.evenledger.app.domain.model.GroupLedgerSummary

object TextSummaryFormatter {

    fun formatShareableSummary(summary: GroupLedgerSummary): String {
        val currency = summary.group.baseCurrencyCode
        val transfers = if (summary.group.simplifyDebts) {
            summary.simplifiedTransfers
        } else {
            summary.directTransfers
        }

        return buildString {
            appendLine("${summary.group.name} — EvenLedger Summary")
            appendLine("Total group spend: ${MoneyFormatter.formatMinor(summary.totalGroupSpendBaseMinor, currency)}")
            appendLine("Expenses logged: ${summary.expenses.size}")
            appendLine()

            appendLine("Balances:")
            summary.balances.forEach { bal ->
                val formatted = MoneyFormatter.formatMinor(bal.netBalanceBaseMinor, currency, showPlusSign = true)
                val status = when {
                    bal.netBalanceBaseMinor > 0L -> "gets back"
                    bal.netBalanceBaseMinor < 0L -> "owes"
                    else -> "settled"
                }
                appendLine("• ${bal.member.name}: $formatted ($status)")
            }

            appendLine()
            if (transfers.isEmpty()) {
                appendLine("All settled up! No payments needed.")
            } else {
                appendLine(
                    if (summary.group.simplifyDebts) "Suggested simplified transfers:"
                    else "Direct transfers:"
                )
                transfers.forEach { t ->
                    appendLine(
                        "• ${t.fromMember.name} → ${t.toMember.name}: ${
                            MoneyFormatter.formatMinor(t.amountBaseMinor, currency)
                        }"
                    )
                }
            }
        }.trim()
    }
}
