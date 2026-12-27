package com.evenledger.app.domain.model

enum class SplitMode {
    EQUAL,
    EXACT,
    PERCENT,
    SHARES,
    ITEMIZED
}

enum class ExpenseCategory(val label: String) {
    FOOD("Dining & Coffee"),
    GROCERIES("Groceries"),
    TRANSPORT("Transport"),
    STAY("Lodging"),
    UTILITIES("Utilities & Rent"),
    ENTERTAINMENT("Activities"),
    SHOPPING("Shopping"),
    OTHER("General")
}

enum class GroupIcon(val label: String) {
    TRIP("Trip"),
    HOME("Home"),
    COUPLE("Couple"),
    DINING("Dining"),
    EVENT("Event"),
    ROADTRIP("Road Trip")
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class Group(
    val id: Long,
    val name: String,
    val icon: GroupIcon,
    val baseCurrencyCode: String,
    val isArchived: Boolean,
    val simplifyDebts: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val budgetBaseMinor: Long? = null,
    val isPinned: Boolean = false
)

data class Member(
    val id: Long,
    val groupId: Long,
    val name: String,
    val colorIndex: Int,
    val isSelf: Boolean,
    val isArchived: Boolean,
    val sortOrder: Int,
    val upiId: String? = null
)

data class ExpenseTemplate(
    val id: Long,
    val groupId: Long,
    val title: String,
    val category: ExpenseCategory,
    val amountMinor: Long,
    val currencyCode: String,
    val paidByMemberId: Long?,
    val createdAtEpochMs: Long
)

data class FxRate(
    val groupId: Long,
    val currencyCode: String,
    /** Rate to convert 1 unit of currencyCode into baseCurrency, scaled by 1_000_000. */
    val rateToBaseScaled: Long,
    val updatedAtEpochMs: Long
)

data class ExpensePayer(
    val memberId: Long,
    val paidOriginalMinor: Long,
    val paidBaseMinor: Long
)

data class ExpenseSplit(
    val memberId: Long,
    val inputValueScaled: Long,
    val owedBaseMinor: Long
)

data class ItemizedRow(
    val id: Long = 0,
    val label: String,
    val amountMinor: Long,
    val participantMemberIds: List<Long>,
    val sortOrder: Int = 0
)

data class Expense(
    val id: Long,
    val groupId: Long,
    val title: String,
    val category: ExpenseCategory,
    val originalAmountMinor: Long,
    val currencyCode: String,
    val fxRateToBaseScaled: Long,
    val baseAmountMinor: Long,
    val splitMode: SplitMode,
    val taxMinor: Long,
    val tipMinor: Long,
    val expenseDateEpochDay: Long,
    val notes: String,
    val receiptPath: String?,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val payers: List<ExpensePayer>,
    val splits: List<ExpenseSplit>,
    val itemizedRows: List<ItemizedRow> = emptyList()
)

data class Settlement(
    val id: Long,
    val groupId: Long,
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountBaseMinor: Long,
    val currencyCode: String,
    val originalAmountMinor: Long,
    val settledDateEpochDay: Long,
    val note: String,
    val createdAtEpochMs: Long
)

data class MemberBalance(
    val member: Member,
    val totalPaidBaseMinor: Long,
    val totalOwedBaseMinor: Long,
    val settlementsSentBaseMinor: Long,
    val settlementsReceivedBaseMinor: Long,
    /** Positive: others owe this member. Negative: this member owes others. */
    val netBalanceBaseMinor: Long
)

data class DebtTransfer(
    val fromMember: Member,
    val toMember: Member,
    val amountBaseMinor: Long
)

data class GroupLedgerSummary(
    val group: Group,
    val members: List<Member>,
    val expenses: List<Expense>,
    val settlements: List<Settlement>,
    val fxRates: List<FxRate>,
    val balances: List<MemberBalance>,
    val simplifiedTransfers: List<DebtTransfer>,
    val directTransfers: List<DebtTransfer>,
    val totalGroupSpendBaseMinor: Long,
    val selfNetBalanceBaseMinor: Long,
    val categorySpendBaseMinor: Map<ExpenseCategory, Long>,
    val templates: List<ExpenseTemplate> = emptyList()
)

data class GroupOverview(
    val group: Group,
    val memberCount: Int,
    val expenseCount: Int,
    val totalSpendBaseMinor: Long,
    val selfNetBalanceBaseMinor: Long,
    val lastActivityEpochMs: Long
)
