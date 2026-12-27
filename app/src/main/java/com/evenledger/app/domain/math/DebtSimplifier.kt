package com.evenledger.app.domain.math

import com.evenledger.app.domain.model.DebtTransfer
import com.evenledger.app.domain.model.Expense
import com.evenledger.app.domain.model.Member
import com.evenledger.app.domain.model.MemberBalance
import com.evenledger.app.domain.model.Settlement
import kotlin.math.min

object DebtSimplifier {

    fun computeBalances(
        members: List<Member>,
        expenses: List<Expense>,
        settlements: List<Settlement>
    ): List<MemberBalance> {
        val paidMap = mutableMapOf<Long, Long>()
        val owedMap = mutableMapOf<Long, Long>()
        val sentMap = mutableMapOf<Long, Long>()
        val receivedMap = mutableMapOf<Long, Long>()

        expenses.forEach { expense ->
            expense.payers.forEach { payer ->
                paidMap[payer.memberId] = (paidMap[payer.memberId] ?: 0L) + payer.paidBaseMinor
            }
            expense.splits.forEach { split ->
                owedMap[split.memberId] = (owedMap[split.memberId] ?: 0L) + split.owedBaseMinor
            }
        }

        settlements.forEach { settlement ->
            sentMap[settlement.fromMemberId] =
                (sentMap[settlement.fromMemberId] ?: 0L) + settlement.amountBaseMinor
            receivedMap[settlement.toMemberId] =
                (receivedMap[settlement.toMemberId] ?: 0L) + settlement.amountBaseMinor
        }

        return members.map { member ->
            val paid = paidMap[member.id] ?: 0L
            val owed = owedMap[member.id] ?: 0L
            val sent = sentMap[member.id] ?: 0L
            val received = receivedMap[member.id] ?: 0L
            // Net balance: (what member fronted + repayments sent) - (member's share + repayments received)
            val net = (paid + sent) - (owed + received)
            MemberBalance(
                member = member,
                totalPaidBaseMinor = paid,
                totalOwedBaseMinor = owed,
                settlementsSentBaseMinor = sent,
                settlementsReceivedBaseMinor = received,
                netBalanceBaseMinor = net
            )
        }
    }

    /**
     * Greedy minimum-cash-flow simplification: pairs largest debtor with largest creditor.
     * Guarantees sum of transfers settles all non-zero net balances using at most N-1 transactions.
     */
    fun simplifyDebts(balances: List<MemberBalance>): List<DebtTransfer> {
        data class Node(val member: Member, var amount: Long)

        val creditors = balances
            .filter { it.netBalanceBaseMinor > 0L }
            .map { Node(it.member, it.netBalanceBaseMinor) }
            .toMutableList()
        val debtors = balances
            .filter { it.netBalanceBaseMinor < 0L }
            .map { Node(it.member, -it.netBalanceBaseMinor) }
            .toMutableList()

        val transfers = mutableListOf<DebtTransfer>()

        while (creditors.isNotEmpty() && debtors.isNotEmpty()) {
            creditors.sortWith(compareByDescending<Node> { it.amount }.thenBy { it.member.id })
            debtors.sortWith(compareByDescending<Node> { it.amount }.thenBy { it.member.id })

            val creditor = creditors.first()
            val debtor = debtors.first()
            val transferAmount = min(creditor.amount, debtor.amount)

            if (transferAmount > 0L) {
                transfers.add(
                    DebtTransfer(
                        fromMember = debtor.member,
                        toMember = creditor.member,
                        amountBaseMinor = transferAmount
                    )
                )
            }

            creditor.amount -= transferAmount
            debtor.amount -= transferAmount

            if (creditor.amount == 0L) creditors.removeAt(0)
            if (debtor.amount == 0L) debtors.removeAt(0)
        }

        return transfers
    }

    /**
     * Computes pairwise net IOUs without multi-hop debt simplification.
     * Multi-payer expenses attribute debts proportionally across payers using Largest Remainder Method.
     */
    fun computeDirectTransfers(
        members: List<Member>,
        expenses: List<Expense>,
        settlements: List<Settlement>
    ): List<DebtTransfer> {
        val memberById = members.associateBy { it.id }
        val directedLedger = mutableMapOf<Pair<Long, Long>, Long>()

        fun addEdge(fromId: Long, toId: Long, amount: Long) {
            if (fromId == toId || amount <= 0L) return
            val key = fromId to toId
            directedLedger[key] = (directedLedger[key] ?: 0L) + amount
        }

        expenses.forEach { expense ->
            val payerWeights = expense.payers
                .filter { it.paidBaseMinor > 0L }
                .associate { it.memberId to it.paidBaseMinor }
            if (payerWeights.isEmpty()) return@forEach

            expense.splits.forEach { split ->
                if (split.owedBaseMinor <= 0L) return@forEach
                val attributedToPayers = SplitCalculator.apportionLargestRemainder(
                    totalMinor = split.owedBaseMinor,
                    weights = payerWeights
                )
                attributedToPayers.forEach { (payerId, owedToThisPayer) ->
                    addEdge(fromId = split.memberId, toId = payerId, amount = owedToThisPayer)
                }
            }
        }

        // Settlements from A -> B reduce A's debt to B (equivalent to edge B -> A in credit graph)
        settlements.forEach { settlement ->
            addEdge(
                fromId = settlement.toMemberId,
                toId = settlement.fromMemberId,
                amount = settlement.amountBaseMinor
            )
        }

        val memberIds = members.map { it.id }.sorted()
        val transfers = mutableListOf<DebtTransfer>()
        for (i in memberIds.indices) {
            for (j in (i + 1) until memberIds.size) {
                val a = memberIds[i]
                val b = memberIds[j]
                val aOwesB = directedLedger[a to b] ?: 0L
                val bOwesA = directedLedger[b to a] ?: 0L
                val net = aOwesB - bOwesA
                val memberA = memberById[a] ?: continue
                val memberB = memberById[b] ?: continue
                if (net > 0L) {
                    transfers.add(DebtTransfer(fromMember = memberA, toMember = memberB, amountBaseMinor = net))
                } else if (net < 0L) {
                    transfers.add(DebtTransfer(fromMember = memberB, toMember = memberA, amountBaseMinor = -net))
                }
            }
        }

        return transfers.sortedByDescending { it.amountBaseMinor }
    }
}
