package com.evenledger.app.data.repository

import androidx.room.withTransaction
import com.evenledger.app.data.export.BackupExpense
import com.evenledger.app.data.export.BackupFxRate
import com.evenledger.app.data.export.BackupGroup
import com.evenledger.app.data.export.BackupItemizedRow
import com.evenledger.app.data.export.BackupMember
import com.evenledger.app.data.export.BackupPayer
import com.evenledger.app.data.export.BackupSettlement
import com.evenledger.app.data.export.BackupSplit
import com.evenledger.app.data.export.BackupTemplate
import com.evenledger.app.data.export.EvenLedgerBackupPayload
import com.evenledger.app.data.export.JsonBackupSerializer
import com.evenledger.app.data.export.ReceiptImageStore
import com.evenledger.app.data.local.EvenLedgerDatabase
import com.evenledger.app.data.local.dao.ExpenseWithRelations
import com.evenledger.app.data.local.entity.ExpenseEntity
import com.evenledger.app.data.local.entity.ExpensePayerEntity
import com.evenledger.app.data.local.entity.ExpenseSplitEntity
import com.evenledger.app.data.local.entity.ExpenseTemplateEntity
import com.evenledger.app.data.local.entity.FxRateEntity
import com.evenledger.app.data.local.entity.GroupEntity
import com.evenledger.app.data.local.entity.ItemizedRowEntity
import com.evenledger.app.data.local.entity.MemberEntity
import com.evenledger.app.data.local.entity.SettlementEntity
import com.evenledger.app.domain.format.MoneyFormatter
import com.evenledger.app.domain.math.DebtSimplifier
import com.evenledger.app.domain.math.SplitCalculator
import com.evenledger.app.domain.math.SplitResult
import com.evenledger.app.domain.model.CurrencyCatalog
import com.evenledger.app.domain.model.Expense
import com.evenledger.app.domain.model.ExpenseCategory
import com.evenledger.app.domain.model.ExpensePayer
import com.evenledger.app.domain.model.ExpenseSplit
import com.evenledger.app.domain.model.ExpenseTemplate
import com.evenledger.app.domain.model.FxRate
import com.evenledger.app.domain.model.Group
import com.evenledger.app.domain.model.GroupIcon
import com.evenledger.app.domain.model.GroupLedgerSummary
import com.evenledger.app.domain.model.GroupOverview
import com.evenledger.app.domain.model.ItemizedRow
import com.evenledger.app.domain.model.Member
import com.evenledger.app.domain.model.Settlement
import com.evenledger.app.domain.model.SplitMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class MemberDraft(
    val id: Long? = null,
    val name: String,
    val colorIndex: Int,
    val isSelf: Boolean,
    val upiId: String = ""
)

data class ExpenseWriteRequest(
    val expenseId: Long? = null,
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
    val payers: List<ExpensePayer>,
    val splits: List<ExpenseSplit>,
    val itemizedRows: List<ItemizedRow>
)

class LedgerRepository(
    private val db: EvenLedgerDatabase,
    private val receiptImageStore: ReceiptImageStore
) {
    private val groupDao = db.groupDao()
    private val memberDao = db.memberDao()
    private val fxRateDao = db.fxRateDao()
    private val expenseDao = db.expenseDao()
    private val settlementDao = db.settlementDao()
    private val templateDao = db.expenseTemplateDao()

    fun observeGroupOverviews(): Flow<List<GroupOverview>> {
        return combine(
            groupDao.observeAllGroups(),
            memberDao.observeAllMembers(),
            expenseDao.observeAllExpensesWithRelations(),
            settlementDao.observeAllSettlements()
        ) { groupEntities, memberEntities, expenseRelations, settlementEntities ->
            val membersByGroup = memberEntities.groupBy { it.groupId }
            val expensesByGroup = expenseRelations.groupBy { it.expense.groupId }
            val settlementsByGroup = settlementEntities.groupBy { it.groupId }

            groupEntities.map { groupEntity ->
                val group = groupEntity.toDomain()
                val members = membersByGroup[group.id].orEmpty().map { it.toDomain() }
                val expenses = expensesByGroup[group.id].orEmpty().map { it.toDomain() }
                val settlements = settlementsByGroup[group.id].orEmpty().map { it.toDomain() }
                val balances = DebtSimplifier.computeBalances(members, expenses, settlements)
                val selfBalance = balances.firstOrNull { it.member.isSelf }?.netBalanceBaseMinor ?: 0L
                val totalSpend = expenses.sumOf { it.baseAmountMinor }
                val lastActivity = maxOf(
                    group.updatedAtEpochMs,
                    expenses.maxOfOrNull { it.updatedAtEpochMs } ?: 0L,
                    settlements.maxOfOrNull { it.createdAtEpochMs } ?: 0L
                )

                GroupOverview(
                    group = group,
                    memberCount = members.count { !it.isArchived },
                    expenseCount = expenses.size,
                    totalSpendBaseMinor = totalSpend,
                    selfNetBalanceBaseMinor = selfBalance,
                    lastActivityEpochMs = lastActivity
                )
            }
        }.flowOn(Dispatchers.Default)
    }

    fun observeGroupSummary(groupId: Long): Flow<GroupLedgerSummary?> {
        val coreFlow = combine(
            groupDao.observeGroup(groupId),
            memberDao.observeMembersForGroup(groupId),
            expenseDao.observeExpensesForGroup(groupId),
            settlementDao.observeSettlementsForGroup(groupId),
            fxRateDao.observeFxRates(groupId)
        ) { groupEntity, memberEntities, expenseRelations, settlementEntities, fxEntities ->
            val group = groupEntity?.toDomain() ?: return@combine null
            val members = memberEntities.map { it.toDomain() }
            val expenses = expenseRelations.map { it.toDomain() }
            val settlements = settlementEntities.map { it.toDomain() }
            val fxRates = fxEntities.map { it.toDomain() }

            val balances = DebtSimplifier.computeBalances(members, expenses, settlements)
            val simplifiedTransfers = DebtSimplifier.simplifyDebts(balances)
            val directTransfers = DebtSimplifier.computeDirectTransfers(members, expenses, settlements)
            val totalSpend = expenses.sumOf { it.baseAmountMinor }
            val selfBalance = balances.firstOrNull { it.member.isSelf }?.netBalanceBaseMinor ?: 0L
            val categoryTotals = expenses
                .groupBy { it.category }
                .mapValues { (_, list) -> list.sumOf { it.baseAmountMinor } }

            GroupLedgerSummary(
                group = group,
                members = members,
                expenses = expenses,
                settlements = settlements,
                fxRates = fxRates,
                balances = balances,
                simplifiedTransfers = simplifiedTransfers,
                directTransfers = directTransfers,
                totalGroupSpendBaseMinor = totalSpend,
                selfNetBalanceBaseMinor = selfBalance,
                categorySpendBaseMinor = categoryTotals
            )
        }
        return combine(coreFlow, templateDao.observeTemplatesForGroup(groupId)) { summary, templateEntities ->
            summary?.copy(templates = templateEntities.map { it.toDomain() })
        }.flowOn(Dispatchers.Default)
    }

    suspend fun getReceiptCount(): Int = withContext(Dispatchers.IO) {
        expenseDao.getAllReceiptPaths().size
    }

    suspend fun getExpense(expenseId: Long): Expense? = withContext(Dispatchers.IO) {
        expenseDao.getExpenseWithRelations(expenseId)?.toDomain()
    }

    suspend fun createGroup(
        name: String,
        icon: GroupIcon,
        baseCurrencyCode: String,
        members: List<MemberDraft>,
        budgetBaseMinor: Long? = null,
        isPinned: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val groupId = groupDao.insertGroup(
                GroupEntity(
                    name = name.trim(),
                    iconName = icon.name,
                    baseCurrencyCode = baseCurrencyCode.uppercase(),
                    isArchived = false,
                    simplifyDebts = true,
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now,
                    budgetBaseMinor = budgetBaseMinor?.takeIf { it > 0L },
                    isPinned = isPinned
                )
            )
            val memberEntities = members.mapIndexed { index, draft ->
                MemberEntity(
                    groupId = groupId,
                    name = draft.name.trim(),
                    colorIndex = draft.colorIndex,
                    isSelf = draft.isSelf,
                    isArchived = false,
                    sortOrder = index,
                    upiId = draft.upiId.trim().ifEmpty { null }
                )
            }
            memberDao.insertMembers(memberEntities)
            groupId
        }
    }

    suspend fun updateGroup(
        groupId: Long,
        name: String,
        icon: GroupIcon,
        baseCurrencyCode: String,
        members: List<MemberDraft>,
        budgetBaseMinor: Long? = null,
        isPinned: Boolean? = null
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val existing = groupDao.getGroupOnce(groupId) ?: return@withTransaction
            groupDao.updateGroup(
                existing.copy(
                    name = name.trim(),
                    iconName = icon.name,
                    baseCurrencyCode = baseCurrencyCode.uppercase(),
                    updatedAtEpochMs = now,
                    budgetBaseMinor = budgetBaseMinor?.takeIf { it > 0L },
                    isPinned = isPinned ?: existing.isPinned
                )
            )
            val existingMembers = memberDao.getMembersForGroupOnce(groupId).associateBy { it.id }
            val keptIds = mutableSetOf<Long>()
            members.forEachIndexed { index, draft ->
                val existingId = draft.id
                val normalizedUpi = draft.upiId.trim().ifEmpty { null }
                if (existingId != null && existingMembers.containsKey(existingId)) {
                    keptIds.add(existingId)
                    memberDao.updateMember(
                        existingMembers.getValue(existingId).copy(
                            name = draft.name.trim(),
                            colorIndex = draft.colorIndex,
                            isSelf = draft.isSelf,
                            isArchived = false,
                            sortOrder = index,
                            upiId = normalizedUpi
                        )
                    )
                } else {
                    val insertedId = memberDao.insertMember(
                        MemberEntity(
                            groupId = groupId,
                            name = draft.name.trim(),
                            colorIndex = draft.colorIndex,
                            isSelf = draft.isSelf,
                            isArchived = false,
                            sortOrder = index,
                            upiId = normalizedUpi
                        )
                    )
                    keptIds.add(insertedId)
                }
            }
            // Archive removed members cleanly if referenced, or keep data integrity
            existingMembers.values.filter { it.id !in keptIds }.forEach { removed ->
                memberDao.updateMember(removed.copy(isArchived = true))
            }
        }
    }

    suspend fun setSimplifyDebts(groupId: Long, simplify: Boolean) = withContext(Dispatchers.IO) {
        groupDao.updateSimplifyDebts(groupId, simplify, System.currentTimeMillis())
    }

    suspend fun setGroupArchived(groupId: Long, archived: Boolean) = withContext(Dispatchers.IO) {
        groupDao.updateArchived(groupId, archived, System.currentTimeMillis())
    }

    suspend fun setGroupPinned(groupId: Long, pinned: Boolean) = withContext(Dispatchers.IO) {
        groupDao.updatePinned(groupId, pinned, System.currentTimeMillis())
    }

    suspend fun deleteGroup(groupId: Long) = withContext(Dispatchers.IO) {
        db.withTransaction {
            groupDao.deleteGroup(groupId)
        }
        val activeReceipts = expenseDao.getAllReceiptPaths().toSet()
        receiptImageStore.pruneOrphans(activeReceipts)
    }

    suspend fun upsertFxRate(groupId: Long, currencyCode: String, rateToBaseScaled: Long) =
        withContext(Dispatchers.IO) {
            fxRateDao.upsertFxRate(
                FxRateEntity(
                    groupId = groupId,
                    currencyCode = currencyCode.uppercase(),
                    rateToBaseScaled = rateToBaseScaled,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
            groupDao.touchGroup(groupId, System.currentTimeMillis())
        }

    suspend fun saveExpense(request: ExpenseWriteRequest): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        var previousReceiptToDelete: String? = null

        val savedId = db.withTransaction {
            val existing = request.expenseId?.let { expenseDao.getExpenseWithRelations(it) }
            if (existing != null &&
                existing.expense.receiptPath != null &&
                existing.expense.receiptPath != request.receiptPath
            ) {
                previousReceiptToDelete = existing.expense.receiptPath
            }

            val entity = ExpenseEntity(
                id = existing?.expense?.id ?: 0L,
                groupId = request.groupId,
                title = request.title.trim(),
                categoryName = request.category.name,
                originalAmountMinor = request.originalAmountMinor,
                currencyCode = request.currencyCode.uppercase(),
                fxRateToBaseScaled = request.fxRateToBaseScaled,
                baseAmountMinor = request.baseAmountMinor,
                splitModeName = request.splitMode.name,
                taxMinor = request.taxMinor,
                tipMinor = request.tipMinor,
                expenseDateEpochDay = request.expenseDateEpochDay,
                notes = request.notes.trim(),
                receiptPath = request.receiptPath,
                createdAtEpochMs = existing?.expense?.createdAtEpochMs ?: now,
                updatedAtEpochMs = now
            )

            val expenseId = if (existing == null) {
                expenseDao.insertExpense(entity)
            } else {
                expenseDao.updateExpense(entity)
                expenseDao.deletePayersForExpense(entity.id)
                expenseDao.deleteSplitsForExpense(entity.id)
                expenseDao.deleteItemizedRowsForExpense(entity.id)
                entity.id
            }

            expenseDao.insertPayers(
                request.payers.map {
                    ExpensePayerEntity(
                        expenseId = expenseId,
                        memberId = it.memberId,
                        paidOriginalMinor = it.paidOriginalMinor,
                        paidBaseMinor = it.paidBaseMinor
                    )
                }
            )
            expenseDao.insertSplits(
                request.splits.map {
                    ExpenseSplitEntity(
                        expenseId = expenseId,
                        memberId = it.memberId,
                        inputValueScaled = it.inputValueScaled,
                        owedBaseMinor = it.owedBaseMinor
                    )
                }
            )
            if (request.itemizedRows.isNotEmpty()) {
                expenseDao.insertItemizedRows(
                    request.itemizedRows.mapIndexed { idx, row ->
                        ItemizedRowEntity(
                            expenseId = expenseId,
                            label = row.label.trim(),
                            amountMinor = row.amountMinor,
                            participantMemberIdsCsv = row.participantMemberIds.joinToString(","),
                            sortOrder = idx
                        )
                    }
                )
            }

            if (request.currencyCode.isNotBlank() && request.fxRateToBaseScaled > 0L) {
                val group = groupDao.getGroupOnce(request.groupId)
                if (group != null && !group.baseCurrencyCode.equals(request.currencyCode, ignoreCase = true)) {
                    fxRateDao.upsertFxRate(
                        FxRateEntity(
                            groupId = request.groupId,
                            currencyCode = request.currencyCode.uppercase(),
                            rateToBaseScaled = request.fxRateToBaseScaled,
                            updatedAtEpochMs = now
                        )
                    )
                }
            }
            groupDao.touchGroup(request.groupId, now)
            expenseId
        }

        receiptImageStore.deleteReceiptFile(previousReceiptToDelete)
        savedId
    }

    suspend fun deleteExpense(expenseId: Long, pruneReceiptFile: Boolean = true): Expense? =
        withContext(Dispatchers.IO) {
            val existing = expenseDao.getExpenseWithRelations(expenseId) ?: return@withContext null
            val snapshot = existing.toDomain()
            db.withTransaction {
                expenseDao.deleteExpense(expenseId)
                groupDao.touchGroup(existing.expense.groupId, System.currentTimeMillis())
            }
            if (pruneReceiptFile) {
                receiptImageStore.deleteReceiptFile(existing.expense.receiptPath)
            }
            snapshot
        }

    suspend fun pruneOrphanReceipts() = withContext(Dispatchers.IO) {
        val activeReceipts = expenseDao.getAllReceiptPaths().toSet()
        receiptImageStore.pruneOrphans(activeReceipts)
    }

    suspend fun reinsertExpense(expense: Expense): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val newId = expenseDao.insertExpense(
                ExpenseEntity(
                    id = expense.id,
                    groupId = expense.groupId,
                    title = expense.title,
                    categoryName = expense.category.name,
                    originalAmountMinor = expense.originalAmountMinor,
                    currencyCode = expense.currencyCode,
                    fxRateToBaseScaled = expense.fxRateToBaseScaled,
                    baseAmountMinor = expense.baseAmountMinor,
                    splitModeName = expense.splitMode.name,
                    taxMinor = expense.taxMinor,
                    tipMinor = expense.tipMinor,
                    expenseDateEpochDay = expense.expenseDateEpochDay,
                    notes = expense.notes,
                    receiptPath = expense.receiptPath,
                    createdAtEpochMs = expense.createdAtEpochMs,
                    updatedAtEpochMs = now
                )
            )
            expenseDao.insertPayers(
                expense.payers.map {
                    ExpensePayerEntity(newId, it.memberId, it.paidOriginalMinor, it.paidBaseMinor)
                }
            )
            expenseDao.insertSplits(
                expense.splits.map {
                    ExpenseSplitEntity(newId, it.memberId, it.inputValueScaled, it.owedBaseMinor)
                }
            )
            if (expense.itemizedRows.isNotEmpty()) {
                expenseDao.insertItemizedRows(
                    expense.itemizedRows.mapIndexed { idx, row ->
                        ItemizedRowEntity(
                            expenseId = newId,
                            label = row.label,
                            amountMinor = row.amountMinor,
                            participantMemberIdsCsv = row.participantMemberIds.joinToString(","),
                            sortOrder = idx
                        )
                    }
                )
            }
            groupDao.touchGroup(expense.groupId, now)
            newId
        }
    }

    suspend fun duplicateExpense(expenseId: Long): Long? = withContext(Dispatchers.IO) {
        val source = expenseDao.getExpenseWithRelations(expenseId)?.toDomain() ?: return@withContext null
        val now = System.currentTimeMillis()
        val today = LocalDate.now().toEpochDay()
        val copyTitle = if (source.title.endsWith("(Copy)")) source.title else "${source.title} (Copy)".take(80)
        saveExpense(
            ExpenseWriteRequest(
                expenseId = null,
                groupId = source.groupId,
                title = copyTitle,
                category = source.category,
                originalAmountMinor = source.originalAmountMinor,
                currencyCode = source.currencyCode,
                fxRateToBaseScaled = source.fxRateToBaseScaled,
                baseAmountMinor = source.baseAmountMinor,
                splitMode = source.splitMode,
                taxMinor = source.taxMinor,
                tipMinor = source.tipMinor,
                expenseDateEpochDay = today,
                notes = source.notes,
                receiptPath = null,
                payers = source.payers,
                splits = source.splits,
                itemizedRows = source.itemizedRows.map { it.copy(id = 0) }
            )
        ).also {
            db.withTransaction {
                groupDao.touchGroup(source.groupId, now)
            }
        }
    }

    suspend fun addExpenseTemplate(
        groupId: Long,
        title: String,
        category: ExpenseCategory,
        amountMinor: Long,
        currencyCode: String,
        paidByMemberId: Long?
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val id = templateDao.insertTemplate(
                ExpenseTemplateEntity(
                    groupId = groupId,
                    title = title.trim(),
                    categoryName = category.name,
                    amountMinor = amountMinor,
                    currencyCode = currencyCode.uppercase(),
                    paidByMemberId = paidByMemberId,
                    createdAtEpochMs = now
                )
            )
            groupDao.touchGroup(groupId, now)
            id
        }
    }

    suspend fun deleteExpenseTemplate(templateId: Long, groupId: Long) = withContext(Dispatchers.IO) {
        db.withTransaction {
            templateDao.deleteTemplate(templateId)
            groupDao.touchGroup(groupId, System.currentTimeMillis())
        }
    }

    suspend fun applyTemplate(templateId: Long): Long? = withContext(Dispatchers.IO) {
        val template = templateDao.getTemplateOnce(templateId) ?: return@withContext null
        val group = groupDao.getGroupOnce(template.groupId) ?: return@withContext null
        val activeMembers = memberDao.getMembersForGroupOnce(template.groupId).filter { !it.isArchived }
        if (activeMembers.isEmpty() || template.amountMinor <= 0L) return@withContext null

        val payerId = template.paidByMemberId
            ?.takeIf { id -> activeMembers.any { it.id == id } }
            ?: activeMembers.firstOrNull { it.isSelf }?.id
            ?: activeMembers.first().id

        val sameCurrency = template.currencyCode.equals(group.baseCurrencyCode, ignoreCase = true)
        val fxRateScaled = if (sameCurrency) {
            MoneyFormatter.FX_SCALE
        } else {
            fxRateDao.getAllFxRatesOnce()
                .firstOrNull {
                    it.groupId == group.id && it.currencyCode.equals(template.currencyCode, ignoreCase = true)
                }?.rateToBaseScaled ?: MoneyFormatter.FX_SCALE
        }
        val origDigits = CurrencyCatalog.of(template.currencyCode).minorDigits
        val baseDigits = CurrencyCatalog.of(group.baseCurrencyCode).minorDigits
        val baseAmountMinor = if (sameCurrency) {
            template.amountMinor
        } else {
            MoneyFormatter.convertToBaseMinor(template.amountMinor, origDigits, baseDigits, fxRateScaled)
        }

        val equalResult = SplitCalculator.calculateEqual(baseAmountMinor, activeMembers.map { it.id })
        val shares = (equalResult as? SplitResult.Valid)?.sharesMinor ?: return@withContext null
        val category = runCatching { ExpenseCategory.valueOf(template.categoryName) }
            .getOrDefault(ExpenseCategory.OTHER)

        saveExpense(
            ExpenseWriteRequest(
                expenseId = null,
                groupId = group.id,
                title = template.title,
                category = category,
                originalAmountMinor = template.amountMinor,
                currencyCode = template.currencyCode,
                fxRateToBaseScaled = fxRateScaled,
                baseAmountMinor = baseAmountMinor,
                splitMode = SplitMode.EQUAL,
                taxMinor = 0L,
                tipMinor = 0L,
                expenseDateEpochDay = LocalDate.now().toEpochDay(),
                notes = "Logged from Quick Bill",
                receiptPath = null,
                payers = listOf(ExpensePayer(payerId, template.amountMinor, baseAmountMinor)),
                splits = shares.entries.map { (memberId, shareMinor) ->
                    ExpenseSplit(memberId, 1L, shareMinor)
                },
                itemizedRows = emptyList()
            )
        )
    }

    suspend fun addSettlement(
        groupId: Long,
        fromMemberId: Long,
        toMemberId: Long,
        amountBaseMinor: Long,
        currencyCode: String,
        originalAmountMinor: Long,
        settledDateEpochDay: Long,
        note: String
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val id = settlementDao.insertSettlement(
                SettlementEntity(
                    groupId = groupId,
                    fromMemberId = fromMemberId,
                    toMemberId = toMemberId,
                    amountBaseMinor = amountBaseMinor,
                    currencyCode = currencyCode.uppercase(),
                    originalAmountMinor = originalAmountMinor,
                    settledDateEpochDay = settledDateEpochDay,
                    note = note.trim(),
                    createdAtEpochMs = now
                )
            )
            groupDao.touchGroup(groupId, now)
            id
        }
    }

    suspend fun deleteSettlement(settlementId: Long, groupId: Long) = withContext(Dispatchers.IO) {
        db.withTransaction {
            settlementDao.deleteSettlement(settlementId)
            groupDao.touchGroup(groupId, System.currentTimeMillis())
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val groups = groupDao.getAllGroupsOnce()
        val membersByGroup = memberDao.getAllMembersOnce().groupBy { it.groupId }
        val fxByGroup = fxRateDao.getAllFxRatesOnce().groupBy { it.groupId }
        val expensesByGroup = expenseDao.getAllExpensesWithRelationsOnce().groupBy { it.expense.groupId }
        val settlementsByGroup = settlementDao.getAllSettlementsOnce().groupBy { it.groupId }
        val templatesByGroup = templateDao.getAllTemplatesOnce().groupBy { it.groupId }

        val backupGroups = groups.map { g ->
            BackupGroup(
                name = g.name,
                iconName = g.iconName,
                baseCurrencyCode = g.baseCurrencyCode,
                isArchived = g.isArchived,
                simplifyDebts = g.simplifyDebts,
                createdAtEpochMs = g.createdAtEpochMs,
                updatedAtEpochMs = g.updatedAtEpochMs,
                budgetBaseMinor = g.budgetBaseMinor,
                isPinned = g.isPinned,
                members = membersByGroup[g.id].orEmpty().map { m ->
                    BackupMember(
                        localId = m.id,
                        name = m.name,
                        colorIndex = m.colorIndex,
                        isSelf = m.isSelf,
                        isArchived = m.isArchived,
                        sortOrder = m.sortOrder,
                        upiId = m.upiId
                    )
                },
                fxRates = fxByGroup[g.id].orEmpty().map { fx ->
                    BackupFxRate(
                        currencyCode = fx.currencyCode,
                        rateToBaseScaled = fx.rateToBaseScaled,
                        updatedAtEpochMs = fx.updatedAtEpochMs
                    )
                },
                expenses = expensesByGroup[g.id].orEmpty().map { rel ->
                    val e = rel.expense
                    BackupExpense(
                        title = e.title,
                        categoryName = e.categoryName,
                        originalAmountMinor = e.originalAmountMinor,
                        currencyCode = e.currencyCode,
                        fxRateToBaseScaled = e.fxRateToBaseScaled,
                        baseAmountMinor = e.baseAmountMinor,
                        splitModeName = e.splitModeName,
                        taxMinor = e.taxMinor,
                        tipMinor = e.tipMinor,
                        expenseDateEpochDay = e.expenseDateEpochDay,
                        notes = e.notes,
                        createdAtEpochMs = e.createdAtEpochMs,
                        updatedAtEpochMs = e.updatedAtEpochMs,
                        payers = rel.payers.map { p ->
                            BackupPayer(p.memberId, p.paidOriginalMinor, p.paidBaseMinor)
                        },
                        splits = rel.splits.map { s ->
                            BackupSplit(s.memberId, s.inputValueScaled, s.owedBaseMinor)
                        },
                        itemizedRows = rel.itemizedRows.sortedBy { it.sortOrder }.map { row ->
                            BackupItemizedRow(
                                label = row.label,
                                amountMinor = row.amountMinor,
                                participantMemberLocalIds = row.participantMemberIdsCsv
                                    .split(',')
                                    .mapNotNull { it.trim().toLongOrNull() },
                                sortOrder = row.sortOrder
                            )
                        }
                    )
                },
                settlements = settlementsByGroup[g.id].orEmpty().map { s ->
                    BackupSettlement(
                        fromMemberLocalId = s.fromMemberId,
                        toMemberLocalId = s.toMemberId,
                        amountBaseMinor = s.amountBaseMinor,
                        currencyCode = s.currencyCode,
                        originalAmountMinor = s.originalAmountMinor,
                        settledDateEpochDay = s.settledDateEpochDay,
                        note = s.note,
                        createdAtEpochMs = s.createdAtEpochMs
                    )
                },
                templates = templatesByGroup[g.id].orEmpty().map { t ->
                    BackupTemplate(
                        title = t.title,
                        categoryName = t.categoryName,
                        amountMinor = t.amountMinor,
                        currencyCode = t.currencyCode,
                        paidByMemberLocalId = t.paidByMemberId,
                        createdAtEpochMs = t.createdAtEpochMs
                    )
                }
            )
        }

        JsonBackupSerializer.encode(
            EvenLedgerBackupPayload(
                schemaVersion = 2,
                exportedAtEpochMs = System.currentTimeMillis(),
                groups = backupGroups
            )
        )
    }

    suspend fun restoreBackupJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JsonBackupSerializer.decode(rawJson)
            db.withTransaction {
                groupDao.deleteAllGroups()
                payload.groups.forEach { bg ->
                    val newGroupId = groupDao.insertGroup(
                        GroupEntity(
                            name = bg.name,
                            iconName = bg.iconName,
                            baseCurrencyCode = bg.baseCurrencyCode,
                            isArchived = bg.isArchived,
                            simplifyDebts = bg.simplifyDebts,
                            createdAtEpochMs = bg.createdAtEpochMs,
                            updatedAtEpochMs = bg.updatedAtEpochMs,
                            budgetBaseMinor = bg.budgetBaseMinor,
                            isPinned = bg.isPinned
                        )
                    )
                    val memberIdMap = mutableMapOf<Long, Long>()
                    bg.members.forEach { bm ->
                        val newMemberId = memberDao.insertMember(
                            MemberEntity(
                                groupId = newGroupId,
                                name = bm.name,
                                colorIndex = bm.colorIndex,
                                isSelf = bm.isSelf,
                                isArchived = bm.isArchived,
                                sortOrder = bm.sortOrder,
                                upiId = bm.upiId
                            )
                        )
                        memberIdMap[bm.localId] = newMemberId
                    }
                    fxRateDao.upsertFxRates(
                        bg.fxRates.map { fx ->
                            FxRateEntity(newGroupId, fx.currencyCode, fx.rateToBaseScaled, fx.updatedAtEpochMs)
                        }
                    )
                    bg.expenses.forEach { be ->
                        val newExpenseId = expenseDao.insertExpense(
                            ExpenseEntity(
                                groupId = newGroupId,
                                title = be.title,
                                categoryName = be.categoryName,
                                originalAmountMinor = be.originalAmountMinor,
                                currencyCode = be.currencyCode,
                                fxRateToBaseScaled = be.fxRateToBaseScaled,
                                baseAmountMinor = be.baseAmountMinor,
                                splitModeName = be.splitModeName,
                                taxMinor = be.taxMinor,
                                tipMinor = be.tipMinor,
                                expenseDateEpochDay = be.expenseDateEpochDay,
                                notes = be.notes,
                                receiptPath = null,
                                createdAtEpochMs = be.createdAtEpochMs,
                                updatedAtEpochMs = be.updatedAtEpochMs
                            )
                        )
                        expenseDao.insertPayers(
                            be.payers.mapNotNull { bp ->
                                val mappedId = memberIdMap[bp.memberLocalId] ?: return@mapNotNull null
                                ExpensePayerEntity(newExpenseId, mappedId, bp.paidOriginalMinor, bp.paidBaseMinor)
                            }
                        )
                        expenseDao.insertSplits(
                            be.splits.mapNotNull { bs ->
                                val mappedId = memberIdMap[bs.memberLocalId] ?: return@mapNotNull null
                                ExpenseSplitEntity(newExpenseId, mappedId, bs.inputValueScaled, bs.owedBaseMinor)
                            }
                        )
                        if (be.itemizedRows.isNotEmpty()) {
                            expenseDao.insertItemizedRows(
                                be.itemizedRows.map { row ->
                                    val mappedCsv = row.participantMemberLocalIds
                                        .mapNotNull { memberIdMap[it] }
                                        .joinToString(",")
                                    ItemizedRowEntity(
                                        expenseId = newExpenseId,
                                        label = row.label,
                                        amountMinor = row.amountMinor,
                                        participantMemberIdsCsv = mappedCsv,
                                        sortOrder = row.sortOrder
                                    )
                                }
                            )
                        }
                    }
                    bg.settlements.forEach { bs ->
                        val fromId = memberIdMap[bs.fromMemberLocalId] ?: return@forEach
                        val toId = memberIdMap[bs.toMemberLocalId] ?: return@forEach
                        settlementDao.insertSettlement(
                            SettlementEntity(
                                groupId = newGroupId,
                                fromMemberId = fromId,
                                toMemberId = toId,
                                amountBaseMinor = bs.amountBaseMinor,
                                currencyCode = bs.currencyCode,
                                originalAmountMinor = bs.originalAmountMinor,
                                settledDateEpochDay = bs.settledDateEpochDay,
                                note = bs.note,
                                createdAtEpochMs = bs.createdAtEpochMs
                            )
                        )
                    }
                    bg.templates.forEach { bt ->
                        templateDao.insertTemplate(
                            ExpenseTemplateEntity(
                                groupId = newGroupId,
                                title = bt.title,
                                categoryName = bt.categoryName,
                                amountMinor = bt.amountMinor,
                                currencyCode = bt.currencyCode,
                                paidByMemberId = bt.paidByMemberLocalId?.let { memberIdMap[it] },
                                createdAtEpochMs = bt.createdAtEpochMs
                            )
                        )
                    }
                }
            }
            receiptImageStore.pruneOrphans(emptySet())
            payload.groups.size
        }
    }

    suspend fun seedSampleGroups(): Long = withContext(Dispatchers.IO) {
        val today = LocalDate.now().toEpochDay()
        val now = System.currentTimeMillis()
        db.withTransaction {
            val tripId = groupDao.insertGroup(
                GroupEntity(
                    name = "Goa Weekend Trip",
                    iconName = GroupIcon.TRIP.name,
                    baseCurrencyCode = "INR",
                    isArchived = false,
                    simplifyDebts = true,
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now,
                    budgetBaseMinor = 3_000_000L, // ₹30,000.00 trip budget
                    isPinned = true
                )
            )
            val mIds = memberDao.insertMembers(
                listOf(
                    MemberEntity(groupId = tripId, name = "You", colorIndex = 0, isSelf = true, isArchived = false, sortOrder = 0),
                    MemberEntity(groupId = tripId, name = "Aarav", colorIndex = 1, isSelf = false, isArchived = false, sortOrder = 1, upiId = "aarav@upi"),
                    MemberEntity(groupId = tripId, name = "Diya", colorIndex = 2, isSelf = false, isArchived = false, sortOrder = 2, upiId = "diya@upi"),
                    MemberEntity(groupId = tripId, name = "Kabir", colorIndex = 3, isSelf = false, isArchived = false, sortOrder = 3, upiId = "kabir@upi")
                )
            )
            val (you, _, diya, kabir) = mIds
            fxRateDao.upsertFxRate(FxRateEntity(tripId, "USD", 85_000_000L, now)) // 1 USD = ₹85.00

            val e1 = expenseDao.insertExpense(
                ExpenseEntity(
                    groupId = tripId,
                    title = "North Goa Villa Stay",
                    categoryName = ExpenseCategory.STAY.name,
                    originalAmountMinor = 1_440_000L, // ₹14,400.00
                    currencyCode = "INR",
                    fxRateToBaseScaled = 1_000_000L,
                    baseAmountMinor = 1_440_000L,
                    splitModeName = SplitMode.EQUAL.name,
                    taxMinor = 0L,
                    tipMinor = 0L,
                    expenseDateEpochDay = today - 2,
                    notes = "3 nights pool villa booking",
                    receiptPath = null,
                    createdAtEpochMs = now - 300_000L,
                    updatedAtEpochMs = now - 300_000L
                )
            )
            expenseDao.insertPayers(listOf(ExpensePayerEntity(e1, you, 1_440_000L, 1_440_000L)))
            expenseDao.insertSplits(mIds.map { ExpenseSplitEntity(e1, it, 1L, 360_000L) })

            // Multi-currency travel expense in USD converted to INR
            val e2 = expenseDao.insertExpense(
                ExpenseEntity(
                    groupId = tripId,
                    title = "Duty-Free Snacks & Coffee",
                    categoryName = ExpenseCategory.FOOD.name,
                    originalAmountMinor = 6_000L, // $60.00 -> ₹5,100.00
                    currencyCode = "USD",
                    fxRateToBaseScaled = 85_000_000L,
                    baseAmountMinor = 510_000L,
                    splitModeName = SplitMode.EQUAL.name,
                    taxMinor = 0L,
                    tipMinor = 0L,
                    expenseDateEpochDay = today - 1,
                    notes = "Airport lounge & snacks",
                    receiptPath = null,
                    createdAtEpochMs = now - 200_000L,
                    updatedAtEpochMs = now - 200_000L
                )
            )
            expenseDao.insertPayers(listOf(ExpensePayerEntity(e2, diya, 6_000L, 510_000L)))
            expenseDao.insertSplits(mIds.map { ExpenseSplitEntity(e2, it, 1L, 127_500L) })

            val e3 = expenseDao.insertExpense(
                ExpenseEntity(
                    groupId = tripId,
                    title = "Self-Drive Thar & Fuel",
                    categoryName = ExpenseCategory.TRANSPORT.name,
                    originalAmountMinor = 640_000L, // ₹6,400.00
                    currencyCode = "INR",
                    fxRateToBaseScaled = 1_000_000L,
                    baseAmountMinor = 640_000L,
                    splitModeName = SplitMode.EQUAL.name,
                    taxMinor = 0L,
                    tipMinor = 0L,
                    expenseDateEpochDay = today,
                    notes = "Full tank & highway tolls",
                    receiptPath = null,
                    createdAtEpochMs = now - 100_000L,
                    updatedAtEpochMs = now - 100_000L
                )
            )
            expenseDao.insertPayers(listOf(ExpensePayerEntity(e3, kabir, 640_000L, 640_000L)))
            expenseDao.insertSplits(mIds.map { ExpenseSplitEntity(e3, it, 1L, 160_000L) })

            // Second group: Bengaluru Apartment Utilities
            val homeId = groupDao.insertGroup(
                GroupEntity(
                    name = "Indiranagar Flat",
                    iconName = GroupIcon.HOME.name,
                    baseCurrencyCode = "INR",
                    isArchived = false,
                    simplifyDebts = true,
                    createdAtEpochMs = now - 500_000L,
                    updatedAtEpochMs = now - 50_000L
                )
            )
            val homeMembers = memberDao.insertMembers(
                listOf(
                    MemberEntity(groupId = homeId, name = "You", colorIndex = 0, isSelf = true, isArchived = false, sortOrder = 0),
                    MemberEntity(groupId = homeId, name = "Priya", colorIndex = 4, isSelf = false, isArchived = false, sortOrder = 1, upiId = "priya@upi")
                )
            )
            templateDao.insertTemplate(
                ExpenseTemplateEntity(
                    groupId = tripId,
                    title = "Beach Shack Dinner",
                    categoryName = ExpenseCategory.FOOD.name,
                    amountMinor = 240_000L, // ₹2,400.00
                    currencyCode = "INR",
                    paidByMemberId = mIds[0],
                    createdAtEpochMs = now - 80_000L
                )
            )
            templateDao.insertTemplate(
                ExpenseTemplateEntity(
                    groupId = homeId,
                    title = "Monthly Flat Rent",
                    categoryName = ExpenseCategory.UTILITIES.name,
                    amountMinor = 1_800_000L, // ₹18,000.00
                    currencyCode = "INR",
                    paidByMemberId = homeMembers[0],
                    createdAtEpochMs = now - 60_000L
                )
            )
            templateDao.insertTemplate(
                ExpenseTemplateEntity(
                    groupId = homeId,
                    title = "Fiber WiFi & BESCOM",
                    categoryName = ExpenseCategory.UTILITIES.name,
                    amountMinor = 248_000L, // ₹2,480.00
                    currencyCode = "INR",
                    paidByMemberId = homeMembers[1],
                    createdAtEpochMs = now - 55_000L
                )
            )
            val eHome = expenseDao.insertExpense(
                ExpenseEntity(
                    groupId = homeId,
                    title = "Fiber WiFi & BESCOM",
                    categoryName = ExpenseCategory.UTILITIES.name,
                    originalAmountMinor = 248_000L, // ₹2,480.00
                    currencyCode = "INR",
                    fxRateToBaseScaled = 1_000_000L,
                    baseAmountMinor = 248_000L,
                    splitModeName = SplitMode.EQUAL.name,
                    taxMinor = 0L,
                    tipMinor = 0L,
                    expenseDateEpochDay = today,
                    notes = "Monthly flat utilities",
                    receiptPath = null,
                    createdAtEpochMs = now - 50_000L,
                    updatedAtEpochMs = now - 50_000L
                )
            )
            expenseDao.insertPayers(listOf(ExpensePayerEntity(eHome, homeMembers[1], 248_000L, 248_000L)))
            expenseDao.insertSplits(
                listOf(
                    ExpenseSplitEntity(eHome, homeMembers[0], 1L, 124_000L),
                    ExpenseSplitEntity(eHome, homeMembers[1], 1L, 124_000L)
                )
            )

            tripId
        }
    }

    private fun GroupEntity.toDomain() = Group(
        id = id,
        name = name,
        icon = runCatching { GroupIcon.valueOf(iconName) }.getOrDefault(GroupIcon.TRIP),
        baseCurrencyCode = baseCurrencyCode,
        isArchived = isArchived,
        simplifyDebts = simplifyDebts,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs,
        budgetBaseMinor = budgetBaseMinor,
        isPinned = isPinned
    )

    private fun MemberEntity.toDomain() = Member(
        id = id,
        groupId = groupId,
        name = name,
        colorIndex = colorIndex,
        isSelf = isSelf,
        isArchived = isArchived,
        sortOrder = sortOrder,
        upiId = upiId
    )

    private fun ExpenseTemplateEntity.toDomain() = ExpenseTemplate(
        id = id,
        groupId = groupId,
        title = title,
        category = runCatching { ExpenseCategory.valueOf(categoryName) }.getOrDefault(ExpenseCategory.OTHER),
        amountMinor = amountMinor,
        currencyCode = currencyCode,
        paidByMemberId = paidByMemberId,
        createdAtEpochMs = createdAtEpochMs
    )

    private fun FxRateEntity.toDomain() = FxRate(
        groupId = groupId,
        currencyCode = currencyCode,
        rateToBaseScaled = rateToBaseScaled,
        updatedAtEpochMs = updatedAtEpochMs
    )

    private fun ExpenseWithRelations.toDomain(): Expense {
        val e = expense
        return Expense(
            id = e.id,
            groupId = e.groupId,
            title = e.title,
            category = runCatching { ExpenseCategory.valueOf(e.categoryName) }.getOrDefault(ExpenseCategory.OTHER),
            originalAmountMinor = e.originalAmountMinor,
            currencyCode = e.currencyCode,
            fxRateToBaseScaled = e.fxRateToBaseScaled,
            baseAmountMinor = e.baseAmountMinor,
            splitMode = runCatching { SplitMode.valueOf(e.splitModeName) }.getOrDefault(SplitMode.EQUAL),
            taxMinor = e.taxMinor,
            tipMinor = e.tipMinor,
            expenseDateEpochDay = e.expenseDateEpochDay,
            notes = e.notes,
            receiptPath = e.receiptPath,
            createdAtEpochMs = e.createdAtEpochMs,
            updatedAtEpochMs = e.updatedAtEpochMs,
            payers = payers.map { ExpensePayer(it.memberId, it.paidOriginalMinor, it.paidBaseMinor) },
            splits = splits.map { ExpenseSplit(it.memberId, it.inputValueScaled, it.owedBaseMinor) },
            itemizedRows = itemizedRows.sortedBy { it.sortOrder }.map { row ->
                ItemizedRow(
                    id = row.id,
                    label = row.label,
                    amountMinor = row.amountMinor,
                    participantMemberIds = row.participantMemberIdsCsv
                        .split(',')
                        .mapNotNull { it.trim().toLongOrNull() },
                    sortOrder = row.sortOrder
                )
            }
        )
    }

    private fun SettlementEntity.toDomain() = Settlement(
        id = id,
        groupId = groupId,
        fromMemberId = fromMemberId,
        toMemberId = toMemberId,
        amountBaseMinor = amountBaseMinor,
        currencyCode = currencyCode,
        originalAmountMinor = originalAmountMinor,
        settledDateEpochDay = settledDateEpochDay,
        note = note,
        createdAtEpochMs = createdAtEpochMs
    )
}
