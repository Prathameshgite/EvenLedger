package com.evenledger.app.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.evenledger.app.data.local.entity.ExpenseEntity
import com.evenledger.app.data.local.entity.ExpensePayerEntity
import com.evenledger.app.data.local.entity.ExpenseSplitEntity
import com.evenledger.app.data.local.entity.ExpenseTemplateEntity
import com.evenledger.app.data.local.entity.FxRateEntity
import com.evenledger.app.data.local.entity.GroupEntity
import com.evenledger.app.data.local.entity.ItemizedRowEntity
import com.evenledger.app.data.local.entity.MemberEntity
import com.evenledger.app.data.local.entity.SettlementEntity
import kotlinx.coroutines.flow.Flow

data class ExpenseWithRelations(
    @Embedded val expense: ExpenseEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "expenseId"
    )
    val payers: List<ExpensePayerEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "expenseId"
    )
    val splits: List<ExpenseSplitEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "expenseId"
    )
    val itemizedRows: List<ItemizedRowEntity>
)

@Dao
interface GroupDao {
    @Query("SELECT * FROM groups ORDER BY isArchived ASC, isPinned DESC, updatedAtEpochMs DESC")
    fun observeAllGroups(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM groups ORDER BY id ASC")
    suspend fun getAllGroupsOnce(): List<GroupEntity>

    @Query("SELECT * FROM groups WHERE id = :groupId")
    fun observeGroup(groupId: Long): Flow<GroupEntity?>

    @Query("SELECT * FROM groups WHERE id = :groupId")
    suspend fun getGroupOnce(groupId: Long): GroupEntity?

    @Insert
    suspend fun insertGroup(group: GroupEntity): Long

    @Update
    suspend fun updateGroup(group: GroupEntity)

    @Query("UPDATE groups SET simplifyDebts = :simplify, updatedAtEpochMs = :updatedAt WHERE id = :groupId")
    suspend fun updateSimplifyDebts(groupId: Long, simplify: Boolean, updatedAt: Long)

    @Query("UPDATE groups SET isArchived = :archived, updatedAtEpochMs = :updatedAt WHERE id = :groupId")
    suspend fun updateArchived(groupId: Long, archived: Boolean, updatedAt: Long)

    @Query("UPDATE groups SET isPinned = :pinned, updatedAtEpochMs = :updatedAt WHERE id = :groupId")
    suspend fun updatePinned(groupId: Long, pinned: Boolean, updatedAt: Long)

    @Query("UPDATE groups SET updatedAtEpochMs = :updatedAt WHERE id = :groupId")
    suspend fun touchGroup(groupId: Long, updatedAt: Long)

    @Query("DELETE FROM groups WHERE id = :groupId")
    suspend fun deleteGroup(groupId: Long)

    @Query("DELETE FROM groups")
    suspend fun deleteAllGroups()
}

@Dao
interface MemberDao {
    @Query("SELECT * FROM members ORDER BY groupId ASC, sortOrder ASC, id ASC")
    fun observeAllMembers(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE groupId = :groupId ORDER BY sortOrder ASC, id ASC")
    fun observeMembersForGroup(groupId: Long): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE groupId = :groupId ORDER BY sortOrder ASC, id ASC")
    suspend fun getMembersForGroupOnce(groupId: Long): List<MemberEntity>

    @Query("SELECT * FROM members ORDER BY id ASC")
    suspend fun getAllMembersOnce(): List<MemberEntity>

    @Insert
    suspend fun insertMember(member: MemberEntity): Long

    @Insert
    suspend fun insertMembers(members: List<MemberEntity>): List<Long>

    @Update
    suspend fun updateMember(member: MemberEntity)

    @Query("DELETE FROM members WHERE id = :memberId")
    suspend fun deleteMember(memberId: Long)
}

@Dao
interface FxRateDao {
    @Query("SELECT * FROM fx_rates WHERE groupId = :groupId ORDER BY currencyCode ASC")
    fun observeFxRates(groupId: Long): Flow<List<FxRateEntity>>

    @Query("SELECT * FROM fx_rates ORDER BY groupId ASC, currencyCode ASC")
    suspend fun getAllFxRatesOnce(): List<FxRateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFxRate(rate: FxRateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFxRates(rates: List<FxRateEntity>)

    @Query("DELETE FROM fx_rates WHERE groupId = :groupId AND currencyCode = :currencyCode")
    suspend fun deleteFxRate(groupId: Long, currencyCode: String)
}

@Dao
interface ExpenseDao {
    @Transaction
    @Query("SELECT * FROM expenses ORDER BY expenseDateEpochDay DESC, createdAtEpochMs DESC")
    fun observeAllExpensesWithRelations(): Flow<List<ExpenseWithRelations>>

    @Transaction
    @Query("SELECT * FROM expenses WHERE groupId = :groupId ORDER BY expenseDateEpochDay DESC, createdAtEpochMs DESC")
    fun observeExpensesForGroup(groupId: Long): Flow<List<ExpenseWithRelations>>

    @Transaction
    @Query("SELECT * FROM expenses WHERE id = :expenseId")
    suspend fun getExpenseWithRelations(expenseId: Long): ExpenseWithRelations?

    @Transaction
    @Query("SELECT * FROM expenses ORDER BY id ASC")
    suspend fun getAllExpensesWithRelationsOnce(): List<ExpenseWithRelations>

    @Insert
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Insert
    suspend fun insertPayers(payers: List<ExpensePayerEntity>)

    @Insert
    suspend fun insertSplits(splits: List<ExpenseSplitEntity>)

    @Insert
    suspend fun insertItemizedRows(rows: List<ItemizedRowEntity>)

    @Query("DELETE FROM expense_payers WHERE expenseId = :expenseId")
    suspend fun deletePayersForExpense(expenseId: Long)

    @Query("DELETE FROM expense_splits WHERE expenseId = :expenseId")
    suspend fun deleteSplitsForExpense(expenseId: Long)

    @Query("DELETE FROM itemized_rows WHERE expenseId = :expenseId")
    suspend fun deleteItemizedRowsForExpense(expenseId: Long)

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteExpense(expenseId: Long)

    @Query("SELECT receiptPath FROM expenses WHERE receiptPath IS NOT NULL")
    suspend fun getAllReceiptPaths(): List<String>
}

@Dao
interface SettlementDao {
    @Query("SELECT * FROM settlements ORDER BY settledDateEpochDay DESC, createdAtEpochMs DESC")
    fun observeAllSettlements(): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM settlements WHERE groupId = :groupId ORDER BY settledDateEpochDay DESC, createdAtEpochMs DESC")
    fun observeSettlementsForGroup(groupId: Long): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM settlements ORDER BY id ASC")
    suspend fun getAllSettlementsOnce(): List<SettlementEntity>

    @Insert
    suspend fun insertSettlement(settlement: SettlementEntity): Long

    @Query("DELETE FROM settlements WHERE id = :settlementId")
    suspend fun deleteSettlement(settlementId: Long)
}

@Dao
interface ExpenseTemplateDao {
    @Query("SELECT * FROM expense_templates WHERE groupId = :groupId ORDER BY createdAtEpochMs ASC, id ASC")
    fun observeTemplatesForGroup(groupId: Long): Flow<List<ExpenseTemplateEntity>>

    @Query("SELECT * FROM expense_templates ORDER BY id ASC")
    suspend fun getAllTemplatesOnce(): List<ExpenseTemplateEntity>

    @Query("SELECT * FROM expense_templates WHERE id = :templateId")
    suspend fun getTemplateOnce(templateId: Long): ExpenseTemplateEntity?

    @Insert
    suspend fun insertTemplate(template: ExpenseTemplateEntity): Long

    @Query("DELETE FROM expense_templates WHERE id = :templateId")
    suspend fun deleteTemplate(templateId: Long)
}
