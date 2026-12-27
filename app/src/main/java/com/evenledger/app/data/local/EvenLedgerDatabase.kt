package com.evenledger.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.evenledger.app.data.local.dao.ExpenseDao
import com.evenledger.app.data.local.dao.FxRateDao
import com.evenledger.app.data.local.dao.GroupDao
import com.evenledger.app.data.local.dao.MemberDao
import com.evenledger.app.data.local.dao.SettlementDao
import com.evenledger.app.data.local.entity.ExpenseEntity
import com.evenledger.app.data.local.entity.ExpensePayerEntity
import com.evenledger.app.data.local.entity.ExpenseSplitEntity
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
        SettlementEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class EvenLedgerDatabase : RoomDatabase() {
    abstract fun groupDao(): GroupDao
    abstract fun memberDao(): MemberDao
    abstract fun fxRateDao(): FxRateDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun settlementDao(): SettlementDao
}
