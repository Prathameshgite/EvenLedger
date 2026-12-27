package com.evenledger.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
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

    @Test
    fun pinDuplicateUndoAndTemplateLifecycle() = runBlocking {
        val g1 = repository.createGroup(
            name = "Unpinned Newer",
            icon = GroupIcon.TRIP,
            baseCurrencyCode = "INR",
            members = listOf(
                MemberDraft(null, "You", 0, true),
                MemberDraft(null, "Aarav", 1, false, upiId = "aarav@upi")
            ),
            budgetBaseMinor = 100_000L,
            isPinned = false
        )
        val g2 = repository.createGroup(
            name = "Pinned Flat",
            icon = GroupIcon.HOME,
            baseCurrencyCode = "INR",
            members = listOf(
                MemberDraft(null, "You", 0, true),
                MemberDraft(null, "Priya", 2, false, upiId = "priya@upi")
            ),
            budgetBaseMinor = 2_000_000L,
            isPinned = true
        )
        val ordered = repository.observeGroupOverviews().first()
        assertThat(ordered.first().group.id).isEqualTo(g2)
        assertThat(ordered.first().group.isPinned).isTrue()

        repository.setGroupPinned(g1, true)
        assertThat(repository.observeGroupOverviews().first().map { it.group.id }).contains(g1)

        val summaryBefore = repository.observeGroupSummary(g2).first()!!
        val youId = summaryBefore.members.first { it.isSelf }.id
        assertThat(summaryBefore.members.first { !it.isSelf }.upiId).isEqualTo("priya@upi")

        // Templates
        val tplId = repository.addExpenseTemplate(
            groupId = g2,
            title = "WiFi",
            category = ExpenseCategory.UTILITIES,
            amountMinor = 100_000L,
            currencyCode = "INR",
            paidByMemberId = youId
        )
        val createdExpenseId = repository.applyTemplate(tplId)!!
        val dupId = repository.duplicateExpense(createdExpenseId)!!
        assertThat(repository.observeGroupSummary(g2).first()!!.expenses).hasSize(2)

        // Delete with Undo reinsert
        val deletedSnapshot = repository.deleteExpense(dupId, pruneReceiptFile = false)!!
        assertThat(repository.observeGroupSummary(g2).first()!!.expenses).hasSize(1)
        repository.reinsertExpense(deletedSnapshot)
        assertThat(repository.observeGroupSummary(g2).first()!!.expenses).hasSize(2)

        // Delete template
        repository.deleteExpenseTemplate(tplId, g2)
        assertThat(repository.observeGroupSummary(g2).first()!!.templates).isEmpty()
    }

    @Test
    fun migration1To2PreservesExistingRowsAndMatchesRoomSchema() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_1_2_test.db"
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create authentic v1 SQLite database and insert v1 rows
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { raw ->
            raw.version = 1
            raw.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `groups` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `iconName` TEXT NOT NULL,
                    `baseCurrencyCode` TEXT NOT NULL,
                    `isArchived` INTEGER NOT NULL,
                    `simplifyDebts` INTEGER NOT NULL,
                    `createdAtEpochMs` INTEGER NOT NULL,
                    `updatedAtEpochMs` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            raw.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `members` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `groupId` INTEGER NOT NULL,
                    `name` TEXT NOT NULL,
                    `colorIndex` INTEGER NOT NULL,
                    `isSelf` INTEGER NOT NULL,
                    `isArchived` INTEGER NOT NULL,
                    `sortOrder` INTEGER NOT NULL,
                    FOREIGN KEY(`groupId`) REFERENCES `groups`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            raw.execSQL("CREATE INDEX IF NOT EXISTS `index_members_groupId` ON `members` (`groupId`)")
            raw.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `fx_rates` (
                    `groupId` INTEGER NOT NULL,
                    `currencyCode` TEXT NOT NULL,
                    `rateToBaseScaled` INTEGER NOT NULL,
                    `updatedAtEpochMs` INTEGER NOT NULL,
                    PRIMARY KEY(`groupId`, `currencyCode`),
                    FOREIGN KEY(`groupId`) REFERENCES `groups`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            raw.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `expenses` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `groupId` INTEGER NOT NULL,
                    `title` TEXT NOT NULL,
                    `categoryName` TEXT NOT NULL,
                    `originalAmountMinor` INTEGER NOT NULL,
                    `currencyCode` TEXT NOT NULL,
                    `fxRateToBaseScaled` INTEGER NOT NULL,
                    `baseAmountMinor` INTEGER NOT NULL,
                    `splitModeName` TEXT NOT NULL,
                    `taxMinor` INTEGER NOT NULL,
                    `tipMinor` INTEGER NOT NULL,
                    `expenseDateEpochDay` INTEGER NOT NULL,
                    `notes` TEXT NOT NULL,
                    `receiptPath` TEXT,
                    `createdAtEpochMs` INTEGER NOT NULL,
                    `updatedAtEpochMs` INTEGER NOT NULL,
                    FOREIGN KEY(`groupId`) REFERENCES `groups`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            raw.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_groupId` ON `expenses` (`groupId`)")
            raw.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_expenseDateEpochDay` ON `expenses` (`expenseDateEpochDay`)")
            raw.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `expense_payers` (
                    `expenseId` INTEGER NOT NULL,
                    `memberId` INTEGER NOT NULL,
                    `paidOriginalMinor` INTEGER NOT NULL,
                    `paidBaseMinor` INTEGER NOT NULL,
                    PRIMARY KEY(`expenseId`, `memberId`),
                    FOREIGN KEY(`expenseId`) REFERENCES `expenses`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`memberId`) REFERENCES `members`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            raw.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_payers_memberId` ON `expense_payers` (`memberId`)")
            raw.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `expense_splits` (
                    `expenseId` INTEGER NOT NULL,
                    `memberId` INTEGER NOT NULL,
                    `inputValueScaled` INTEGER NOT NULL,
                    `owedBaseMinor` INTEGER NOT NULL,
                    PRIMARY KEY(`expenseId`, `memberId`),
                    FOREIGN KEY(`expenseId`) REFERENCES `expenses`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`memberId`) REFERENCES `members`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            raw.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_splits_memberId` ON `expense_splits` (`memberId`)")
            raw.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `itemized_rows` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `expenseId` INTEGER NOT NULL,
                    `label` TEXT NOT NULL,
                    `amountMinor` INTEGER NOT NULL,
                    `participantMemberIdsCsv` TEXT NOT NULL,
                    `sortOrder` INTEGER NOT NULL,
                    FOREIGN KEY(`expenseId`) REFERENCES `expenses`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            raw.execSQL("CREATE INDEX IF NOT EXISTS `index_itemized_rows_expenseId` ON `itemized_rows` (`expenseId`)")
            raw.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `settlements` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `groupId` INTEGER NOT NULL,
                    `fromMemberId` INTEGER NOT NULL,
                    `toMemberId` INTEGER NOT NULL,
                    `amountBaseMinor` INTEGER NOT NULL,
                    `currencyCode` TEXT NOT NULL,
                    `originalAmountMinor` INTEGER NOT NULL,
                    `settledDateEpochDay` INTEGER NOT NULL,
                    `note` TEXT NOT NULL,
                    `createdAtEpochMs` INTEGER NOT NULL,
                    FOREIGN KEY(`groupId`) REFERENCES `groups`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`fromMemberId`) REFERENCES `members`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`toMemberId`) REFERENCES `members`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            raw.execSQL("CREATE INDEX IF NOT EXISTS `index_settlements_groupId` ON `settlements` (`groupId`)")
            raw.execSQL("CREATE INDEX IF NOT EXISTS `index_settlements_fromMemberId` ON `settlements` (`fromMemberId`)")
            raw.execSQL("CREATE INDEX IF NOT EXISTS `index_settlements_toMemberId` ON `settlements` (`toMemberId`)")

            raw.execSQL("INSERT INTO groups VALUES (1, 'V1 Goa Trip', 'TRIP', 'INR', 0, 1, 1000, 2000)")
            raw.execSQL("INSERT INTO members VALUES (1, 1, 'You', 0, 1, 0, 0)")
            raw.execSQL("INSERT INTO members VALUES (2, 1, 'Kabir', 1, 0, 0, 1)")
            raw.execSQL("INSERT INTO expenses VALUES (1, 1, 'Hotel', 'STAY', 500000, 'INR', 1000000, 500000, 'EQUAL', 0, 0, 20000, 'v1 note', NULL, 1000, 1000)")
            raw.execSQL("INSERT INTO expense_payers VALUES (1, 1, 500000, 500000)")
            raw.execSQL("INSERT INTO expense_splits VALUES (1, 1, 1, 250000), (1, 2, 1, 250000)")
        }

        val migratedDb = Room.databaseBuilder(context, EvenLedgerDatabase::class.java, dbName)
            .addMigrations(EvenLedgerDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        try {
            val migratedRepo = LedgerRepository(migratedDb, ReceiptImageStore(context))
            val summary = migratedRepo.observeGroupSummary(1L).first()!!
            assertThat(summary.group.name).isEqualTo("V1 Goa Trip")
            assertThat(summary.group.budgetBaseMinor).isNull()
            assertThat(summary.group.isPinned).isFalse()
            assertThat(summary.members).hasSize(2)
            assertThat(summary.members.all { it.upiId == null }).isTrue()
            assertThat(summary.expenses).hasSize(1)
            assertThat(summary.templates).isEmpty()
            assertThat(summary.selfNetBalanceBaseMinor).isEqualTo(250_000L)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
