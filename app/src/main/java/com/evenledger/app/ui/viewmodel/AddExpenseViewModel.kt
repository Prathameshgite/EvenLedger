package com.evenledger.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenledger.app.data.export.ReceiptImageStore
import com.evenledger.app.data.repository.ExpenseWriteRequest
import com.evenledger.app.data.repository.LedgerRepository
import com.evenledger.app.domain.format.MoneyFormatter
import com.evenledger.app.domain.math.ItemizedCalculationInput
import com.evenledger.app.domain.math.SplitCalculator
import com.evenledger.app.domain.math.SplitResult
import com.evenledger.app.domain.math.SplitValidationError
import com.evenledger.app.domain.model.CurrencyCatalog
import com.evenledger.app.domain.model.ExpenseCategory
import com.evenledger.app.domain.model.ExpensePayer
import com.evenledger.app.domain.model.ExpenseSplit
import com.evenledger.app.domain.model.ItemizedRow
import com.evenledger.app.domain.model.Member
import com.evenledger.app.domain.model.SplitMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

@Serializable
data class ItemizedDraftRow(
    val localKey: Long,
    val label: String,
    val amountInput: String,
    val participantIds: List<Long>
)

@Serializable
data class ExpenseFormDraft(
    val groupId: Long = -1L,
    val expenseId: Long? = null,
    val title: String = "",
    val amountInput: String = "",
    val currencyCode: String = "INR",
    val fxRateInput: String = "1.00",
    val categoryName: String = ExpenseCategory.FOOD.name,
    val splitModeName: String = SplitMode.EQUAL.name,
    val multiPayerEnabled: Boolean = false,
    val primaryPayerId: Long? = null,
    val payerAmounts: Map<Long, String> = emptyMap(),
    val equalSelectedIds: List<Long> = emptyList(),
    val exactInputs: Map<Long, String> = emptyMap(),
    val percentInputs: Map<Long, String> = emptyMap(),
    val shareInputs: Map<Long, String> = emptyMap(),
    val itemizedRows: List<ItemizedDraftRow> = emptyList(),
    val taxInput: String = "",
    val tipInput: String = "",
    val expenseDateEpochDay: Long = LocalDate.now().toEpochDay(),
    val notes: String = "",
    val receiptPath: String? = null
)

data class AddExpenseUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isImportingReceipt: Boolean = false,
    val groupName: String = "",
    val baseCurrencyCode: String = "INR",
    val members: List<Member> = emptyList(),
    val draft: ExpenseFormDraft = ExpenseFormDraft(),
    val validationMessage: String? = null,
    val computedPreviewSharesBaseMinor: Map<Long, Long> = emptyMap(),
    val convertedBasePreviewMinor: Long = 0L,
    val receiptCountTotal: Int = 0
)

class AddExpenseViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val ledgerRepository: LedgerRepository,
    private val receiptImageStore: ReceiptImageStore
) : ViewModel() {

    companion object {
        private const val DRAFT_KEY = "expense_form_draft_json"
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    }

    private val _uiState = MutableStateFlow(AddExpenseUiState())
    val uiState: StateFlow<AddExpenseUiState> = _uiState.asStateFlow()

    private var savedFxRates: Map<String, Long> = emptyMap()
    private var nextItemKey = 1L

    fun load(groupId: Long, expenseId: Long?) {
        val existingRestored = restoreDraftIfMatching(groupId, expenseId)
        viewModelScope.launch {
            val summary = ledgerRepository.observeGroupSummary(groupId).firstOrNull()
            if (summary == null) {
                _uiState.update { it.copy(isLoading = false, validationMessage = "Group not found.") }
                return@launch
            }
            savedFxRates = summary.fxRates.associate { it.currencyCode to it.rateToBaseScaled }
            val activeMembers = summary.members.filter { !it.isArchived }
            val memberIds = activeMembers.map { it.id }
            val selfId = activeMembers.firstOrNull { it.isSelf }?.id ?: memberIds.firstOrNull()
            val receiptCount = ledgerRepository.getReceiptCount()

            val initialDraft = if (existingRestored != null) {
                existingRestored
            } else if (expenseId != null) {
                val existing = ledgerRepository.getExpense(expenseId)
                if (existing != null) {
                    val origDigits = CurrencyCatalog.of(existing.currencyCode).minorDigits
                    val defaultSplits = memberIds.associateWith { "" }.toMutableMap()
                    val exactMap = defaultSplits.toMutableMap()
                    val pctMap = defaultSplits.toMutableMap()
                    val shareMap = memberIds.associateWith { "1" }.toMutableMap()

                    when (existing.splitMode) {
                        SplitMode.EXACT -> existing.splits.forEach {
                            exactMap[it.memberId] = MoneyFormatter.minorToEditableDecimal(it.inputValueScaled, origDigits)
                        }
                        SplitMode.PERCENT -> existing.splits.forEach {
                            val pct = BigDecimal.valueOf(it.inputValueScaled).movePointLeft(2).stripTrailingZeros().toPlainString()
                            pctMap[it.memberId] = pct
                        }
                        SplitMode.SHARES -> existing.splits.forEach {
                            shareMap[it.memberId] = it.inputValueScaled.toString()
                        }
                        else -> Unit
                    }

                    val itemized = existing.itemizedRows.mapIndexed { idx, row ->
                        nextItemKey = maxOf(nextItemKey, idx + 2L)
                        ItemizedDraftRow(
                            localKey = (idx + 1).toLong(),
                            label = row.label,
                            amountInput = MoneyFormatter.minorToEditableDecimal(row.amountMinor, origDigits),
                            participantIds = row.participantMemberIds
                        )
                    }

                    ExpenseFormDraft(
                        groupId = groupId,
                        expenseId = expenseId,
                        title = existing.title,
                        amountInput = MoneyFormatter.minorToEditableDecimal(existing.originalAmountMinor, origDigits),
                        currencyCode = existing.currencyCode,
                        fxRateInput = MoneyFormatter.formatFxRate(existing.fxRateToBaseScaled),
                        categoryName = existing.category.name,
                        splitModeName = existing.splitMode.name,
                        multiPayerEnabled = existing.payers.size > 1,
                        primaryPayerId = existing.payers.firstOrNull()?.memberId ?: selfId,
                        payerAmounts = memberIds.associateWith { id ->
                            existing.payers.firstOrNull { it.memberId == id }
                                ?.let { MoneyFormatter.minorToEditableDecimal(it.paidOriginalMinor, origDigits) }
                                ?: ""
                        },
                        equalSelectedIds = if (existing.splitMode == SplitMode.EQUAL) {
                            existing.splits.filter { it.owedBaseMinor > 0L }.map { it.memberId }
                        } else memberIds,
                        exactInputs = exactMap,
                        percentInputs = pctMap,
                        shareInputs = shareMap,
                        itemizedRows = itemized.ifEmpty { defaultItemizedRows(memberIds) },
                        taxInput = MoneyFormatter.minorToEditableDecimal(existing.taxMinor, origDigits),
                        tipInput = MoneyFormatter.minorToEditableDecimal(existing.tipMinor, origDigits),
                        expenseDateEpochDay = existing.expenseDateEpochDay,
                        notes = existing.notes,
                        receiptPath = existing.receiptPath
                    )
                } else {
                    newBlankDraft(groupId, summary.group.baseCurrencyCode, memberIds, selfId)
                }
            } else {
                newBlankDraft(groupId, summary.group.baseCurrencyCode, memberIds, selfId)
            }

            updateDraftState(
                draft = initialDraft,
                groupName = summary.group.name,
                baseCurrency = summary.group.baseCurrencyCode,
                members = activeMembers,
                receiptCount = receiptCount
            )
        }
    }

    private fun newBlankDraft(
        groupId: Long,
        baseCurrency: String,
        memberIds: List<Long>,
        selfId: Long?
    ): ExpenseFormDraft {
        val equalPct = if (memberIds.isEmpty()) emptyMap() else {
            val baseBps = 10_000 / memberIds.size
            val rem = 10_000 % memberIds.size
            memberIds.mapIndexed { idx, id ->
                val bps = baseBps + if (idx < rem) 1 else 0
                id to BigDecimal.valueOf(bps.toLong()).movePointLeft(2).stripTrailingZeros().toPlainString()
            }.toMap()
        }
        return ExpenseFormDraft(
            groupId = groupId,
            expenseId = null,
            currencyCode = baseCurrency,
            fxRateInput = "1.00",
            primaryPayerId = selfId,
            payerAmounts = memberIds.associateWith { "" },
            equalSelectedIds = memberIds,
            exactInputs = memberIds.associateWith { "" },
            percentInputs = equalPct,
            shareInputs = memberIds.associateWith { "1" },
            itemizedRows = defaultItemizedRows(memberIds)
        )
    }

    private fun defaultItemizedRows(memberIds: List<Long>): List<ItemizedDraftRow> {
        return listOf(
            ItemizedDraftRow(
                localKey = nextItemKey++,
                label = "Item 1",
                amountInput = "",
                participantIds = memberIds
            )
        )
    }

    private fun restoreDraftIfMatching(groupId: Long, expenseId: Long?): ExpenseFormDraft? {
        val raw = savedStateHandle.get<String>(DRAFT_KEY) ?: return null
        return runCatching {
            val parsed = json.decodeFromString<ExpenseFormDraft>(raw)
            if (parsed.groupId == groupId && parsed.expenseId == expenseId) {
                nextItemKey = maxOf(
                    nextItemKey,
                    (parsed.itemizedRows.maxOfOrNull { it.localKey } ?: 0L) + 1L
                )
                parsed
            } else null
        }.getOrNull()
    }

    private fun persistDraft(draft: ExpenseFormDraft) {
        savedStateHandle[DRAFT_KEY] = json.encodeToString(draft)
    }

    private fun updateDraft(transform: (ExpenseFormDraft) -> ExpenseFormDraft) {
        val current = _uiState.value
        val nextDraft = transform(current.draft)
        updateDraftState(
            draft = nextDraft,
            groupName = current.groupName,
            baseCurrency = current.baseCurrencyCode,
            members = current.members,
            receiptCount = current.receiptCountTotal
        )
    }

    private fun updateDraftState(
        draft: ExpenseFormDraft,
        groupName: String,
        baseCurrency: String,
        members: List<Member>,
        receiptCount: Int
    ) {
        persistDraft(draft)
        val preview = computeLivePreview(draft, baseCurrency, members)
        _uiState.update {
            it.copy(
                isLoading = false,
                groupName = groupName,
                baseCurrencyCode = baseCurrency,
                members = members,
                draft = draft,
                convertedBasePreviewMinor = preview.first,
                computedPreviewSharesBaseMinor = preview.second,
                receiptCountTotal = receiptCount,
                validationMessage = null
            )
        }
    }

    private fun computeLivePreview(
        draft: ExpenseFormDraft,
        baseCurrency: String,
        members: List<Member>
    ): Pair<Long, Map<Long, Long>> {
        val origSpec = CurrencyCatalog.of(draft.currencyCode)
        val baseSpec = CurrencyCatalog.of(baseCurrency)
        val mode = runCatching { SplitMode.valueOf(draft.splitModeName) }.getOrDefault(SplitMode.EQUAL)
        val rateScaled = if (draft.currencyCode.equals(baseCurrency, ignoreCase = true)) {
            MoneyFormatter.FX_SCALE
        } else {
            MoneyFormatter.parseFxRateScaled(draft.fxRateInput) ?: return 0L to emptyMap()
        }

        val originalTotalMinor = if (mode == SplitMode.ITEMIZED) {
            val itemsSum = draft.itemizedRows.sumOf {
                MoneyFormatter.parseDecimalToMinor(it.amountInput, origSpec.minorDigits) ?: 0L
            }
            val tax = MoneyFormatter.parseDecimalToMinor(draft.taxInput, origSpec.minorDigits) ?: 0L
            val tip = MoneyFormatter.parseDecimalToMinor(draft.tipInput, origSpec.minorDigits) ?: 0L
            itemsSum + tax + tip
        } else {
            MoneyFormatter.parseDecimalToMinor(draft.amountInput, origSpec.minorDigits) ?: 0L
        }

        if (originalTotalMinor <= 0L) return 0L to emptyMap()
        val baseTotalMinor = MoneyFormatter.convertToBaseMinor(
            originalMinor = originalTotalMinor,
            originalDigits = origSpec.minorDigits,
            baseDigits = baseSpec.minorDigits,
            rateToBaseScaled = rateScaled
        )

        val splitRes = calculateOriginalSplits(draft, originalTotalMinor, origSpec.minorDigits, members.map { it.id })
        if (splitRes !is SplitResult.Valid) return baseTotalMinor to emptyMap()
        val baseShares = SplitCalculator.apportionLargestRemainder(baseTotalMinor, splitRes.sharesMinor)
        return baseTotalMinor to baseShares
    }

    fun onTitleChange(value: String) = updateDraft { it.copy(title = value) }
    fun onAmountChange(value: String) = updateDraft { it.copy(amountInput = value) }
    fun onFxRateChange(value: String) = updateDraft { it.copy(fxRateInput = value) }
    fun onNotesChange(value: String) = updateDraft { it.copy(notes = value) }
    fun onDateChange(epochDay: Long) = updateDraft { it.copy(expenseDateEpochDay = epochDay) }
    fun onCategorySelect(category: ExpenseCategory) = updateDraft { it.copy(categoryName = category.name) }
    fun onSplitModeSelect(mode: SplitMode) = updateDraft { it.copy(splitModeName = mode.name) }

    fun onCurrencySelect(currencyCode: String) {
        val baseCode = _uiState.value.baseCurrencyCode
        val rate = if (currencyCode.equals(baseCode, ignoreCase = true)) {
            "1.00"
        } else {
            savedFxRates[currencyCode.uppercase()]?.let { MoneyFormatter.formatFxRate(it) } ?: "1.00"
        }
        updateDraft { it.copy(currencyCode = currencyCode.uppercase(), fxRateInput = rate) }
    }

    fun onMultiPayerToggle(enabled: Boolean) = updateDraft { it.copy(multiPayerEnabled = enabled) }
    fun onPrimaryPayerSelect(memberId: Long) = updateDraft { it.copy(primaryPayerId = memberId) }
    fun onPayerAmountChange(memberId: Long, value: String) = updateDraft {
        it.copy(payerAmounts = it.payerAmounts + (memberId to value))
    }

    fun onToggleEqualParticipant(memberId: Long) = updateDraft { draft ->
        val next = if (memberId in draft.equalSelectedIds) {
            draft.equalSelectedIds - memberId
        } else {
            draft.equalSelectedIds + memberId
        }
        draft.copy(equalSelectedIds = next)
    }

    fun onExactInputChange(memberId: Long, value: String) = updateDraft {
        it.copy(exactInputs = it.exactInputs + (memberId to value))
    }

    fun onPercentInputChange(memberId: Long, value: String) = updateDraft {
        it.copy(percentInputs = it.percentInputs + (memberId to value))
    }

    fun onShareInputChange(memberId: Long, value: String) = updateDraft {
        it.copy(shareInputs = it.shareInputs + (memberId to value))
    }

    fun addItemizedRow() = updateDraft { draft ->
        val allIds = _uiState.value.members.map { it.id }
        val newRow = ItemizedDraftRow(
            localKey = nextItemKey++,
            label = "Item ${draft.itemizedRows.size + 1}",
            amountInput = "",
            participantIds = allIds
        )
        draft.copy(itemizedRows = draft.itemizedRows + newRow)
    }

    fun removeItemizedRow(localKey: Long) = updateDraft { draft ->
        if (draft.itemizedRows.size <= 1) draft
        else draft.copy(itemizedRows = draft.itemizedRows.filterNot { it.localKey == localKey })
    }

    fun updateItemizedRowLabel(localKey: Long, label: String) = updateDraft { draft ->
        draft.copy(
            itemizedRows = draft.itemizedRows.map {
                if (it.localKey == localKey) it.copy(label = label) else it
            }
        )
    }

    fun updateItemizedRowAmount(localKey: Long, amount: String) = updateDraft { draft ->
        draft.copy(
            itemizedRows = draft.itemizedRows.map {
                if (it.localKey == localKey) it.copy(amountInput = amount) else it
            }
        )
    }

    fun toggleItemizedParticipant(localKey: Long, memberId: Long) = updateDraft { draft ->
        draft.copy(
            itemizedRows = draft.itemizedRows.map { row ->
                if (row.localKey != localKey) row
                else {
                    val next = if (memberId in row.participantIds) {
                        row.participantIds - memberId
                    } else {
                        row.participantIds + memberId
                    }
                    row.copy(participantIds = next)
                }
            }
        )
    }

    fun onTaxInputChange(value: String) = updateDraft { it.copy(taxInput = value) }
    fun onTipInputChange(value: String) = updateDraft { it.copy(tipInput = value) }

    fun importReceipt(uri: Uri) {
        _uiState.update { it.copy(isImportingReceipt = true, validationMessage = null) }
        viewModelScope.launch {
            val result = receiptImageStore.importReceiptFromUri(uri)
            if (result.isSuccess) {
                val path = result.getOrThrow()
                updateDraft { it.copy(receiptPath = path) }
                _uiState.update { it.copy(isImportingReceipt = false) }
            } else {
                _uiState.update {
                    it.copy(
                        isImportingReceipt = false,
                        validationMessage = result.exceptionOrNull()?.message ?: "Could not attach receipt image."
                    )
                }
            }
        }
    }

    fun removeReceipt() {
        updateDraft { it.copy(receiptPath = null) }
    }

    fun saveExpense(onSaved: () -> Unit) {
        val state = _uiState.value
        val draft = state.draft
        val title = draft.title.trim()
        if (title.isEmpty()) {
            _uiState.update { it.copy(validationMessage = "Please enter an expense title.") }
            return
        }

        val origSpec = CurrencyCatalog.of(draft.currencyCode)
        val baseSpec = CurrencyCatalog.of(state.baseCurrencyCode)
        val mode = runCatching { SplitMode.valueOf(draft.splitModeName) }.getOrDefault(SplitMode.EQUAL)
        val isSameCurrency = draft.currencyCode.equals(state.baseCurrencyCode, ignoreCase = true)
        val rateScaled = if (isSameCurrency) {
            MoneyFormatter.FX_SCALE
        } else {
            MoneyFormatter.parseFxRateScaled(draft.fxRateInput) ?: run {
                _uiState.update { it.copy(validationMessage = "Enter a valid positive exchange rate.") }
                return
            }
        }

        var taxMinor = 0L
        var tipMinor = 0L
        val originalTotalMinor = if (mode == SplitMode.ITEMIZED) {
            val parsedTax = if (draft.taxInput.isBlank()) 0L
            else MoneyFormatter.parseDecimalToMinor(draft.taxInput, origSpec.minorDigits) ?: run {
                _uiState.update { it.copy(validationMessage = "Enter a valid tax amount.") }
                return
            }
            val parsedTip = if (draft.tipInput.isBlank()) 0L
            else MoneyFormatter.parseDecimalToMinor(draft.tipInput, origSpec.minorDigits) ?: run {
                _uiState.update { it.copy(validationMessage = "Enter a valid tip amount.") }
                return
            }
            taxMinor = parsedTax
            tipMinor = parsedTip
            var sum = 0L
            draft.itemizedRows.forEachIndexed { index, row ->
                val amt = MoneyFormatter.parseDecimalToMinor(row.amountInput, origSpec.minorDigits) ?: run {
                    _uiState.update {
                        it.copy(validationMessage = "Enter a valid amount for ${row.label.ifBlank { "Item ${index + 1}" }}.")
                    }
                    return
                }
                sum += amt
            }
            sum + taxMinor + tipMinor
        } else {
            MoneyFormatter.parseDecimalToMinor(draft.amountInput, origSpec.minorDigits) ?: run {
                _uiState.update { it.copy(validationMessage = "Enter a valid expense amount.") }
                return
            }
        }

        if (originalTotalMinor <= 0L) {
            _uiState.update { it.copy(validationMessage = "Expense amount must be greater than zero.") }
            return
        }

        val baseTotalMinor = MoneyFormatter.convertToBaseMinor(
            originalMinor = originalTotalMinor,
            originalDigits = origSpec.minorDigits,
            baseDigits = baseSpec.minorDigits,
            rateToBaseScaled = rateScaled
        )

        val memberIds = state.members.map { it.id }
        val splitRes = calculateOriginalSplits(draft, originalTotalMinor, origSpec.minorDigits, memberIds)
        if (splitRes is SplitResult.Invalid) {
            _uiState.update {
                it.copy(validationMessage = describeSplitError(splitRes.error, origSpec.code, origSpec.minorDigits))
            }
            return
        }
        val origShares = (splitRes as SplitResult.Valid).sharesMinor
        val baseShares = SplitCalculator.apportionLargestRemainder(baseTotalMinor, origShares)

        // Validate payers
        val payersOriginalMap: Map<Long, Long> = if (!draft.multiPayerEnabled) {
            val payerId = draft.primaryPayerId ?: memberIds.firstOrNull() ?: run {
                _uiState.update { it.copy(validationMessage = "Select who paid for this expense.") }
                return
            }
            mapOf(payerId to originalTotalMinor)
        } else {
            val map = linkedMapOf<Long, Long>()
            for (member in state.members) {
                val raw = draft.payerAmounts[member.id].orEmpty().trim()
                if (raw.isNotEmpty()) {
                    val amt = MoneyFormatter.parseDecimalToMinor(raw, origSpec.minorDigits) ?: run {
                        _uiState.update {
                            it.copy(validationMessage = "Invalid payer amount for ${member.name}.")
                        }
                        return
                    }
                    if (amt > 0L) map[member.id] = amt
                }
            }
            val payerSum = map.values.sum()
            if (payerSum != originalTotalMinor) {
                val diff = MoneyFormatter.formatMinor(originalTotalMinor - payerSum, origSpec.code)
                _uiState.update {
                    it.copy(validationMessage = "Multi-payer amounts must equal the total (remaining: $diff).")
                }
                return
            }
            map
        }

        val basePaidShares = SplitCalculator.apportionLargestRemainder(baseTotalMinor, payersOriginalMap)
        val payersList = payersOriginalMap.map { (memberId, origPaid) ->
            ExpensePayer(
                memberId = memberId,
                paidOriginalMinor = origPaid,
                paidBaseMinor = basePaidShares[memberId] ?: 0L
            )
        }

        val splitsList = state.members.mapNotNull { m ->
            val owedBase = baseShares[m.id] ?: 0L
            val inputScaled = when (mode) {
                SplitMode.EQUAL -> if (m.id in draft.equalSelectedIds) 1L else 0L
                SplitMode.EXACT -> origShares[m.id] ?: 0L
                SplitMode.PERCENT -> parsePercentBps(draft.percentInputs[m.id].orEmpty())?.toLong() ?: 0L
                SplitMode.SHARES -> draft.shareInputs[m.id]?.trim()?.toLongOrNull() ?: 0L
                SplitMode.ITEMIZED -> origShares[m.id] ?: 0L
            }
            if (owedBase == 0L && inputScaled == 0L) null
            else ExpenseSplit(memberId = m.id, inputValueScaled = inputScaled, owedBaseMinor = owedBase)
        }

        val itemizedDomain = if (mode == SplitMode.ITEMIZED) {
            draft.itemizedRows.mapIndexed { idx, row ->
                ItemizedRow(
                    label = row.label.ifBlank { "Item ${idx + 1}" },
                    amountMinor = MoneyFormatter.parseDecimalToMinor(row.amountInput, origSpec.minorDigits) ?: 0L,
                    participantMemberIds = row.participantIds,
                    sortOrder = idx
                )
            }
        } else emptyList()

        _uiState.update { it.copy(isSaving = true, validationMessage = null) }
        viewModelScope.launch {
            runCatching {
                ledgerRepository.saveExpense(
                    ExpenseWriteRequest(
                        expenseId = draft.expenseId,
                        groupId = draft.groupId,
                        title = title,
                        category = runCatching { ExpenseCategory.valueOf(draft.categoryName) }
                            .getOrDefault(ExpenseCategory.OTHER),
                        originalAmountMinor = originalTotalMinor,
                        currencyCode = draft.currencyCode,
                        fxRateToBaseScaled = rateScaled,
                        baseAmountMinor = baseTotalMinor,
                        splitMode = mode,
                        taxMinor = taxMinor,
                        tipMinor = tipMinor,
                        expenseDateEpochDay = draft.expenseDateEpochDay,
                        notes = draft.notes,
                        receiptPath = draft.receiptPath,
                        payers = payersList,
                        splits = splitsList,
                        itemizedRows = itemizedDomain
                    )
                )
            }.onSuccess {
                savedStateHandle.remove<String>(DRAFT_KEY)
                _uiState.update { it.copy(isSaving = false) }
                onSaved()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        validationMessage = err.message ?: "Failed to save expense."
                    )
                }
            }
        }
    }

    private fun calculateOriginalSplits(
        draft: ExpenseFormDraft,
        totalOriginalMinor: Long,
        minorDigits: Int,
        allMemberIds: List<Long>
    ): SplitResult {
        val mode = runCatching { SplitMode.valueOf(draft.splitModeName) }.getOrDefault(SplitMode.EQUAL)
        return when (mode) {
            SplitMode.EQUAL -> SplitCalculator.calculateEqual(totalOriginalMinor, draft.equalSelectedIds)
            SplitMode.EXACT -> {
                val map = linkedMapOf<Long, Long>()
                for (id in allMemberIds) {
                    val raw = draft.exactInputs[id].orEmpty().trim()
                    val parsed = if (raw.isEmpty()) 0L
                    else MoneyFormatter.parseDecimalToMinor(raw, minorDigits)
                        ?: return SplitResult.Invalid(SplitValidationError.NegativeInput)
                    map[id] = parsed
                }
                SplitCalculator.calculateExact(totalOriginalMinor, map)
            }
            SplitMode.PERCENT -> {
                val map = linkedMapOf<Long, Int>()
                for (id in allMemberIds) {
                    val raw = draft.percentInputs[id].orEmpty().trim()
                    val bps = if (raw.isEmpty()) 0
                    else parsePercentBps(raw)
                        ?: return SplitResult.Invalid(SplitValidationError.NegativeInput)
                    map[id] = bps
                }
                SplitCalculator.calculatePercent(totalOriginalMinor, map)
            }
            SplitMode.SHARES -> {
                val map = linkedMapOf<Long, Long>()
                for (id in allMemberIds) {
                    val raw = draft.shareInputs[id].orEmpty().trim()
                    val weight = if (raw.isEmpty()) 0L
                    else raw.toLongOrNull()
                        ?: return SplitResult.Invalid(SplitValidationError.NegativeInput)
                    map[id] = weight
                }
                SplitCalculator.calculateShares(totalOriginalMinor, map)
            }
            SplitMode.ITEMIZED -> {
                val items = draft.itemizedRows.mapIndexed { idx, row ->
                    val amt = MoneyFormatter.parseDecimalToMinor(row.amountInput, minorDigits) ?: 0L
                    ItemizedCalculationInput(
                        label = row.label.ifBlank { "Item ${idx + 1}" },
                        amountMinor = amt,
                        participantMemberIds = row.participantIds
                    )
                }
                val tax = if (draft.taxInput.isBlank()) 0L
                else MoneyFormatter.parseDecimalToMinor(draft.taxInput, minorDigits) ?: -1L
                val tip = if (draft.tipInput.isBlank()) 0L
                else MoneyFormatter.parseDecimalToMinor(draft.tipInput, minorDigits) ?: -1L
                SplitCalculator.calculateItemized(items, tax, tip, allMemberIds)
            }
        }
    }

    private fun parsePercentBps(raw: String): Int? {
        val cleaned = raw.trim().replace(",", "")
        if (cleaned.isEmpty() || cleaned.startsWith("-")) return null
        return runCatching {
            val bd = BigDecimal(cleaned)
            if (bd < BigDecimal.ZERO) return null
            bd.movePointRight(2).setScale(0, RoundingMode.HALF_UP).intValueExact()
        }.getOrNull()
    }

    private fun describeSplitError(
        error: SplitValidationError,
        currencyCode: String,
        minorDigits: Int
    ): String = when (error) {
        SplitValidationError.EmptyParticipants -> "Select at least one participant for this split."
        SplitValidationError.NonPositiveTotal -> "Amount must be greater than zero."
        SplitValidationError.NegativeInput -> "Check split inputs — negative or invalid numbers found."
        is SplitValidationError.ExactSumMismatch -> {
            val formatted = MoneyFormatter.formatMinor(kotlin.math.abs(error.differenceMinor), currencyCode)
            if (error.differenceMinor > 0) "Exact split is short by $formatted."
            else "Exact split exceeds total by $formatted."
        }
        is SplitValidationError.PercentSumMismatch -> {
            val currentPct = error.currentTotalBps / 100.0
            "Percentages currently sum to ${"%.2f".format(currentPct)}% (must be 100%)."
        }
        SplitValidationError.ZeroTotalWeight -> "At least one member must have share weight > 0."
        SplitValidationError.EmptyItems -> "Add at least one itemized entry."
        is SplitValidationError.ItemWithoutParticipants -> "Item #${error.itemIndex + 1} needs at least one person."
    }

    fun clearValidationError() {
        _uiState.update { it.copy(validationMessage = null) }
    }
}
