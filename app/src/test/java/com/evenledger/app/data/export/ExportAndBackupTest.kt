package com.evenledger.app.data.export

import com.evenledger.app.domain.format.TextSummaryFormatter
import com.evenledger.app.domain.math.DebtSimplifier
import com.evenledger.app.domain.model.Expense
import com.evenledger.app.domain.model.ExpenseCategory
import com.evenledger.app.domain.model.ExpensePayer
import com.evenledger.app.domain.model.ExpenseSplit
import com.evenledger.app.domain.model.Group
import com.evenledger.app.domain.model.GroupIcon
import com.evenledger.app.domain.model.GroupLedgerSummary
import com.evenledger.app.domain.model.Member
import com.evenledger.app.domain.model.SplitMode
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ExportAndBackupTest {

    @Test
    fun `json backup encodes and decodes cleanly preserving schema`() {
        val payload = EvenLedgerBackupPayload(
            schemaVersion = 1,
            exportedAtEpochMs = 1_750_000_000_000L,
            groups = listOf(
                BackupGroup(
                    name = "Weekend Escape",
                    iconName = GroupIcon.ROADTRIP.name,
                    baseCurrencyCode = "USD",
                    isArchived = false,
                    simplifyDebts = true,
                    createdAtEpochMs = 100L,
                    updatedAtEpochMs = 200L,
                    members = listOf(
                        BackupMember(1L, "You", 0, true, false, 0),
                        BackupMember(2L, "Sam", 1, false, false, 1)
                    ),
                    fxRates = listOf(BackupFxRate("EUR", 1_080_000L, 150L)),
                    expenses = listOf(
                        BackupExpense(
                            title = "Fuel",
                            categoryName = ExpenseCategory.TRANSPORT.name,
                            originalAmountMinor = 4000L,
                            currencyCode = "USD",
                            fxRateToBaseScaled = 1_000_000L,
                            baseAmountMinor = 4000L,
                            splitModeName = SplitMode.EQUAL.name,
                            taxMinor = 0L,
                            tipMinor = 0L,
                            expenseDateEpochDay = 20_100L,
                            notes = "Full tank",
                            createdAtEpochMs = 120L,
                            updatedAtEpochMs = 120L,
                            payers = listOf(BackupPayer(1L, 4000L, 4000L)),
                            splits = listOf(
                                BackupSplit(1L, 1L, 2000L),
                                BackupSplit(2L, 1L, 2000L)
                            ),
                            itemizedRows = emptyList()
                        )
                    ),
                    settlements = emptyList()
                )
            )
        )

        val encoded = JsonBackupSerializer.encode(payload)
        val decoded = JsonBackupSerializer.decode(encoded)
        assertThat(decoded).isEqualTo(payload)
    }

    @Test
    fun `v2 json backup round-trips budget pin upiId and templates while decoding legacy v1`() {
        val v2Payload = EvenLedgerBackupPayload(
            schemaVersion = 2,
            exportedAtEpochMs = 1_750_000_000_000L,
            groups = listOf(
                BackupGroup(
                    name = "Indiranagar Flat",
                    iconName = GroupIcon.HOME.name,
                    baseCurrencyCode = "INR",
                    isArchived = false,
                    simplifyDebts = true,
                    createdAtEpochMs = 100L,
                    updatedAtEpochMs = 200L,
                    budgetBaseMinor = 2_500_000L,
                    isPinned = true,
                    members = listOf(
                        BackupMember(1L, "You", 0, true, false, 0, upiId = null),
                        BackupMember(2L, "Priya", 1, false, false, 1, upiId = "priya@upi")
                    ),
                    fxRates = emptyList(),
                    expenses = emptyList(),
                    settlements = emptyList(),
                    templates = listOf(
                        BackupTemplate(
                            title = "Monthly Rent",
                            categoryName = ExpenseCategory.UTILITIES.name,
                            amountMinor = 1_800_000L,
                            currencyCode = "INR",
                            paidByMemberLocalId = 1L,
                            createdAtEpochMs = 150L
                        )
                    )
                )
            )
        )
        val decodedV2 = JsonBackupSerializer.decode(JsonBackupSerializer.encode(v2Payload))
        assertThat(decodedV2).isEqualTo(v2Payload)
        assertThat(decodedV2.groups.first().budgetBaseMinor).isEqualTo(2_500_000L)
        assertThat(decodedV2.groups.first().isPinned).isTrue()
        assertThat(decodedV2.groups.first().members[1].upiId).isEqualTo("priya@upi")
        assertThat(decodedV2.groups.first().templates).hasSize(1)

        // Legacy v1 JSON without v2 fields must decode cleanly with safe defaults
        val legacyV1 = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMs": 1700000000000,
              "groups": [
                {
                  "name": "Legacy Trip",
                  "iconName": "TRIP",
                  "baseCurrencyCode": "INR",
                  "isArchived": false,
                  "simplifyDebts": true,
                  "createdAtEpochMs": 1,
                  "updatedAtEpochMs": 2,
                  "members": [
                    { "localId": 1, "name": "You", "colorIndex": 0, "isSelf": true, "isArchived": false, "sortOrder": 0 }
                  ],
                  "fxRates": [],
                  "expenses": [],
                  "settlements": []
                }
              ]
            }
        """.trimIndent()
        val decodedV1 = JsonBackupSerializer.decode(legacyV1)
        assertThat(decodedV1.schemaVersion).isEqualTo(1)
        assertThat(decodedV1.groups.first().budgetBaseMinor).isNull()
        assertThat(decodedV1.groups.first().isPinned).isFalse()
        assertThat(decodedV1.groups.first().members.first().upiId).isNull()
        assertThat(decodedV1.groups.first().templates).isEmpty()
    }

    @Test
    fun `csv exporter prevents formula injection and outputs member balances`() {
        val m1 = Member(1L, 1L, "You", 0, true, false, 0)
        val m2 = Member(2L, 1L, "Sam", 1, false, false, 1)
        val exp = Expense(
            id = 1L,
            groupId = 1L,
            title = "=CMD() Lunch",
            category = ExpenseCategory.FOOD,
            originalAmountMinor = 2000L,
            currencyCode = "USD",
            fxRateToBaseScaled = 1_000_000L,
            baseAmountMinor = 2000L,
            splitMode = SplitMode.EQUAL,
            taxMinor = 0L,
            tipMinor = 0L,
            expenseDateEpochDay = 20_100L,
            notes = "",
            receiptPath = null,
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L,
            payers = listOf(ExpensePayer(1L, 2000L, 2000L)),
            splits = listOf(ExpenseSplit(1L, 1L, 1000L), ExpenseSplit(2L, 1L, 1000L))
        )
        val balances = DebtSimplifier.computeBalances(listOf(m1, m2), listOf(exp), emptyList())
        val summary = GroupLedgerSummary(
            group = Group(1L, "Road Trip", GroupIcon.ROADTRIP, "USD", false, true, 1L, 1L),
            members = listOf(m1, m2),
            expenses = listOf(exp),
            settlements = emptyList(),
            fxRates = emptyList(),
            balances = balances,
            simplifiedTransfers = DebtSimplifier.simplifyDebts(balances),
            directTransfers = DebtSimplifier.computeDirectTransfers(listOf(m1, m2), listOf(exp), emptyList()),
            totalGroupSpendBaseMinor = 2000L,
            selfNetBalanceBaseMinor = 1000L,
            categorySpendBaseMinor = mapOf(ExpenseCategory.FOOD to 2000L)
        )

        val csv = CsvExporter.buildGroupCsv(summary)
        assertThat(csv).contains("'=CMD() Lunch")
        assertThat(csv).contains("+$10.00")

        val shareText = TextSummaryFormatter.formatShareableSummary(summary)
        assertThat(shareText).contains("Sam → You: $10.00")
    }
}
