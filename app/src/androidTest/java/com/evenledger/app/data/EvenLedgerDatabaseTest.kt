package com.evenledger.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.evenledger.app.data.export.ReceiptImageStore
import com.evenledger.app.data.local.EvenLedgerDatabase
import com.evenledger.app.data.repository.ExpenseWriteRequest
import com.evenledger.app.data.repository.LedgerRepository
import com.evenledger.app.data.repository.MemberDraft
import com.evenledger.app.domain.model.ExpenseCategory
import com.evenledger.app.domain.model.ExpensePayer
import com.evenledger.app.domain.model.ExpenseSplit
import com.evenledger.app.domain.model.GroupIcon
import com.evenledger.app.domain.model.SplitMode
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class EvenLedgerDatabaseTest {

    private lateinit var db: EvenLedgerDatabase
    private lateinit var repository: LedgerRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, EvenLedgerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LedgerRepository(db, ReceiptImageStore(context))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun createGroupSaveExpensesSettleAndRestoreJsonRoundTrip() = runBlocking {
        val groupId = repository.createGroup(
            name = "Alpine Trip",
            icon = GroupIcon.TRIP,
            baseCurrencyCode = "USD",
            members = listOf(
                MemberDraft(null, "You", 0, isSelf = true),
                MemberDraft(null, "Maya", 1, isSelf = false)
            )
        )

        val initialSummary = repository.observeGroupSummary(groupId).first()!!
        val youId = initialSummary.members.first { it.isSelf }.id
        val mayaId = initialSummary.members.first { !it.isSelf }.id

        repository.saveExpense(
            ExpenseWriteRequest(
                groupId = groupId,
                title = "Cabin Booking",
                category = ExpenseCategory.STAY,
                originalAmountMinor = 10_000L,
                currencyCode = "USD",
                fxRateToBaseScaled = 1_000_000L,
                baseAmountMinor = 10_000L,
                splitMode = SplitMode.EQUAL,
                taxMinor = 0L,
                tipMinor = 0L,
                expenseDateEpochDay = LocalDate.now().toEpochDay(),
                notes = "2 nights",
                receiptPath = null,
                payers = listOf(ExpensePayer(youId, 10_000L, 10_000L)),
                splits = listOf(
                    ExpenseSplit(youId, 1L, 5_000L),
                    ExpenseSplit(mayaId, 1L, 5_000L)
                ),
                itemizedRows = emptyList()
            )
        )

        val afterExpense = repository.observeGroupSummary(groupId).first()!!
        assertThat(afterExpense.selfNetBalanceBaseMinor).isEqualTo(5_000L)
        assertThat(afterExpense.simplifiedTransfers).hasSize(1)
        assertThat(afterExpense.simplifiedTransfers.first().amountBaseMinor).isEqualTo(5_000L)

        // Export backup before settling, then settle, then restore backup and confirm pre-settlement state returns
        val backupJson = repository.exportBackupJson()

        repository.addSettlement(
            groupId = groupId,
            fromMemberId = mayaId,
            toMemberId = youId,
            amountBaseMinor = 5_000L,
            currencyCode = "USD",
            originalAmountMinor = 5_000L,
            settledDateEpochDay = LocalDate.now().toEpochDay(),
            note = "Cash"
        )
        val afterSettle = repository.observeGroupSummary(groupId).first()!!
        assertThat(afterSettle.selfNetBalanceBaseMinor).isEqualTo(0L)
        assertThat(afterSettle.simplifiedTransfers).isEmpty()

        val restoredCount = repository.restoreBackupJson(backupJson).getOrThrow()
        assertThat(restoredCount).isEqualTo(1)
        val restoredGroups = repository.observeGroupOverviews().first()
        assertThat(restoredGroups).hasSize(1)
        assertThat(restoredGroups.first().selfNetBalanceBaseMinor).isEqualTo(5_000L)
    }
}
