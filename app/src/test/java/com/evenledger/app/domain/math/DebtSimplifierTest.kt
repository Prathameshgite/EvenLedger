package com.evenledger.app.domain.math

import com.evenledger.app.domain.model.Expense
import com.evenledger.app.domain.model.ExpenseCategory
import com.evenledger.app.domain.model.ExpensePayer
import com.evenledger.app.domain.model.ExpenseSplit
import com.evenledger.app.domain.model.Member
import com.evenledger.app.domain.model.Settlement
import com.evenledger.app.domain.model.SplitMode
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DebtSimplifierTest {

    private val alice = Member(1L, 1L, "Alice", 0, true, false, 0)
    private val bob = Member(2L, 1L, "Bob", 1, false, false, 1)
    private val carol = Member(3L, 1L, "Carol", 2, false, false, 2)
    private val members = listOf(alice, bob, carol)

    @Test
    fun `simplifyDebts minimizes chained transfers and preserves net balances`() {
        // Expense 1: Alice pays 3000 split equally among Alice, Bob, Carol -> Bob owes 1000, Carol owes 1000
        // Expense 2: Bob pays 2000 split equally among Bob, Carol -> Carol owes Bob 1000
        // Net balances: Alice +2000, Bob 0, Carol -2000 => simplified is ONE transfer: Carol -> Alice 2000!
        val e1 = expense(
            id = 1L,
            amount = 3000L,
            payers = listOf(ExpensePayer(1L, 3000L, 3000L)),
            splits = listOf(
                ExpenseSplit(1L, 1L, 1000L),
                ExpenseSplit(2L, 1L, 1000L),
                ExpenseSplit(3L, 1L, 1000L)
            )
        )
        val e2 = expense(
            id = 2L,
            amount = 2000L,
            payers = listOf(ExpensePayer(2L, 2000L, 2000L)),
            splits = listOf(
                ExpenseSplit(2L, 1L, 1000L),
                ExpenseSplit(3L, 1L, 1000L)
            )
        )

        val balances = DebtSimplifier.computeBalances(members, listOf(e1, e2), emptyList())
        assertThat(balances.sumOf { it.netBalanceBaseMinor }).isEqualTo(0L)
        assertThat(balances.first { it.member.id == 1L }.netBalanceBaseMinor).isEqualTo(2000L)
        assertThat(balances.first { it.member.id == 2L }.netBalanceBaseMinor).isEqualTo(0L)
        assertThat(balances.first { it.member.id == 3L }.netBalanceBaseMinor).isEqualTo(-2000L)

        val simplified = DebtSimplifier.simplifyDebts(balances)
        assertThat(simplified).hasSize(1)
        assertThat(simplified.first().fromMember).isEqualTo(carol)
        assertThat(simplified.first().toMember).isEqualTo(alice)
        assertThat(simplified.first().amountBaseMinor).isEqualTo(2000L)

        // Direct transfers preserve pairwise edges (Bob -> Alice 1000, Carol -> Alice 1000, Carol -> Bob 1000)
        val direct = DebtSimplifier.computeDirectTransfers(members, listOf(e1, e2), emptyList())
        assertThat(direct).hasSize(3)
    }

    @Test
    fun `settlement reduces debts accurately to zero`() {
        val e1 = expense(
            id = 1L,
            amount = 3000L,
            payers = listOf(ExpensePayer(1L, 3000L, 3000L)),
            splits = listOf(
                ExpenseSplit(1L, 1L, 1000L),
                ExpenseSplit(2L, 1L, 1000L),
                ExpenseSplit(3L, 1L, 1000L)
            )
        )
        val s1 = Settlement(
            id = 10L,
            groupId = 1L,
            fromMemberId = 2L,
            toMemberId = 1L,
            amountBaseMinor = 1000L,
            currencyCode = "USD",
            originalAmountMinor = 1000L,
            settledDateEpochDay = 20_000L,
            note = "Venmo",
            createdAtEpochMs = 1L
        )
        val balances = DebtSimplifier.computeBalances(members, listOf(e1), listOf(s1))
        assertThat(balances.first { it.member.id == 2L }.netBalanceBaseMinor).isEqualTo(0L)
        assertThat(balances.first { it.member.id == 1L }.netBalanceBaseMinor).isEqualTo(1000L)
        assertThat(balances.first { it.member.id == 3L }.netBalanceBaseMinor).isEqualTo(-1000L)

        val simplified = DebtSimplifier.simplifyDebts(balances)
        assertThat(simplified).hasSize(1)
        assertThat(simplified.first().fromMember).isEqualTo(carol)
        assertThat(simplified.first().toMember).isEqualTo(alice)
        assertThat(simplified.first().amountBaseMinor).isEqualTo(1000L)
    }

    private fun expense(
        id: Long,
        amount: Long,
        payers: List<ExpensePayer>,
        splits: List<ExpenseSplit>
    ) = Expense(
        id = id,
        groupId = 1L,
        title = "Test",
        category = ExpenseCategory.FOOD,
        originalAmountMinor = amount,
        currencyCode = "USD",
        fxRateToBaseScaled = 1_000_000L,
        baseAmountMinor = amount,
        splitMode = SplitMode.EQUAL,
        taxMinor = 0L,
        tipMinor = 0L,
        expenseDateEpochDay = 20_000L,
        notes = "",
        receiptPath = null,
        createdAtEpochMs = 1L,
        updatedAtEpochMs = 1L,
        payers = payers,
        splits = splits
    )
}
