package com.evenledger.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.evenledger.app.data.local.dao.ExpenseDao
import com.evenledger.app.data.local.dao.ExpenseTemplateDao
import com.evenledger.app.data.local.dao.FxRateDao
import com.evenledger.app.data.local.dao.GroupDao
import com.evenledger.app.data.local.dao.MemberDao
import com.evenledger.app.data.local.dao.SettlementDao
import com.evenledger.app.data.local.entity.ExpenseEntity
import com.evenledger.app.data.local.entity.ExpensePayerEntity
import com.evenledger.app.data.local.entity.ExpenseSplitEntity
import com.evenledger.app.data.local.entity.ExpenseTemplateEntity
import com.evenledger.app.data.local.entity.FxRateEntity
import com.evenledger.app.data.local.entity.GroupEntity
import com.evenledger.app.data.local.entity.ItemizedRowEntity
import com.evenledger.app.data.local.entity.MemberEntity
import com.evenledger.app.data.local.entity.SettlementEntity

@Database(
    entities = [
        GroupEntity::class,
        MemberEntity::class,
        FxRateEntity::class,
        ExpenseEntity::class,
        ExpensePayerEntity::class,
        ExpenseSplitEntity::class,
        ItemizedRowEntity::class,
        SettlementEntity::class,
        ExpenseTemplateEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class EvenLedgerDatabase : RoomDatabase() {
    abstract fun groupDao(): GroupDao
    abstract fun memberDao(): MemberDao
    abstract fun fxRateDao(): FxRateDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun settlementDao(): SettlementDao
    abstract fun expenseTemplateDao(): ExpenseTemplateDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE groups ADD COLUMN budgetBaseMinor INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE groups ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE members ADD COLUMN upiId TEXT DEFAULT NULL")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expense_templates` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `groupId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `amountMinor` INTEGER NOT NULL,
                        `currencyCode` TEXT NOT NULL,
                        `paidByMemberId` INTEGER,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        FOREIGN KEY(`groupId`) REFERENCES `groups`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_expense_templates_groupId` ON `expense_templates` (`groupId`)"
                )
            }
        }
    }
}
