package com.evenledger.app.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenledger.app.data.export.CsvExporter
import com.evenledger.app.data.export.PdfReportExporter
import com.evenledger.app.data.repository.LedgerRepository
import com.evenledger.app.domain.format.MoneyFormatter
import com.evenledger.app.domain.format.TextSummaryFormatter
import com.evenledger.app.domain.model.Expense
import com.evenledger.app.domain.model.ExpenseCategory
import com.evenledger.app.domain.model.GroupLedgerSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class GroupDetailTab(val label: String) {
    EXPENSES("Expenses"),
    BALANCES("Balances"),
    INSIGHTS("Charts & FX")
}

data class GroupDetailUiState(
    val isLoading: Boolean = true,
    val summary: GroupLedgerSummary? = null,
    val selectedTab: GroupDetailTab = GroupDetailTab.EXPENSES,
    val searchQuery: String = "",
    val selectedCategoryFilter: ExpenseCategory? = null,
    val filteredExpenses: List<Expense> = emptyList(),
    val statusMessage: String? = null,
    val pendingUndoExpense: Expense? = null,
    val pendingUndoTemplateExpenseId: Long? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class GroupDetailViewModel(
    private val ledgerRepository: LedgerRepository
) : ViewModel() {

    private val currentGroupId = MutableStateFlow<Long?>(null)
    private val selectedTab = MutableStateFlow(GroupDetailTab.EXPENSES)
    private val searchQuery = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow<ExpenseCategory?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val pendingUndoExpense = MutableStateFlow<Expense?>(null)
    private val pendingUndoTemplateExpenseId = MutableStateFlow<Long?>(null)

    private val summaryFlow = currentGroupId.flatMapLatest { id ->
        if (id == null) flowOf(null) else ledgerRepository.observeGroupSummary(id)
    }

    val uiState: StateFlow<GroupDetailUiState> = combine(
        combine(
            currentGroupId,
            summaryFlow,
            selectedTab,
            searchQuery,
            categoryFilter
        ) { groupId, summary, tab, query, catFilter ->
            DetailCore(groupId, summary, tab, query, catFilter)
        },
        statusMessage,
        pendingUndoExpense,
        pendingUndoTemplateExpenseId
    ) { core, message, undoExp, undoTemplateExpId ->
        val q = core.query.trim().lowercase()
        val filtered = core.summary?.expenses.orEmpty().filter { exp ->
            val catMatch = core.catFilter == null || exp.category == core.catFilter
            val queryMatch = q.isEmpty() ||
                exp.title.lowercase().contains(q) ||
                exp.notes.lowercase().contains(q)
            catMatch && queryMatch
        }

        GroupDetailUiState(
            isLoading = core.groupId != null && core.summary == null,
            summary = core.summary,
            selectedTab = core.tab,
            searchQuery = core.query,
            selectedCategoryFilter = core.catFilter,
            filteredExpenses = filtered,
            statusMessage = message,
            pendingUndoExpense = undoExp,
            pendingUndoTemplateExpenseId = undoTemplateExpId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GroupDetailUiState()
    )

    private data class DetailCore(
        val groupId: Long?,
        val summary: GroupLedgerSummary?,
        val tab: GroupDetailTab,
        val query: String,
        val catFilter: ExpenseCategory?
    )

    fun setGroupId(groupId: Long?) {
        if (currentGroupId.value != groupId) {
            currentGroupId.value = groupId
            searchQuery.value = ""
            categoryFilter.value = null
        }
    }

    fun selectTab(tab: GroupDetailTab) {
        selectedTab.value = tab
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onCategoryFilterChange(category: ExpenseCategory?) {
        categoryFilter.value = category
    }

    fun toggleSimplifyDebts(simplify: Boolean) {
        val groupId = currentGroupId.value ?: return
        viewModelScope.launch {
            ledgerRepository.setSimplifyDebts(groupId, simplify)
        }
    }

    fun deleteExpense(expenseId: Long) {
        viewModelScope.launch {
            runCatching {
                ledgerRepository.deleteExpense(expenseId, pruneReceiptFile = false)
            }.onSuccess { deleted ->
                if (deleted != null) {
                    pendingUndoTemplateExpenseId.value = null
                    pendingUndoExpense.value = deleted
                    statusMessage.value = "Removed '${deleted.title}'."
                }
            }.onFailure { err ->
                statusMessage.value = err.message ?: "Unable to delete expense."
            }
        }
    }

    fun undoDeleteExpense() {
        val snapshot = pendingUndoExpense.value ?: return
        pendingUndoExpense.value = null
        viewModelScope.launch {
            runCatching {
                ledgerRepository.reinsertExpense(snapshot)
            }.onSuccess {
                statusMessage.value = "Restored '${snapshot.title}'."
            }.onFailure { err ->
                statusMessage.value = err.message ?: "Unable to restore expense."
            }
        }
    }

    fun finalizePendingDeleteCleanup() {
        val hadPending = pendingUndoExpense.value != null
        pendingUndoExpense.value = null
        if (hadPending) {
            viewModelScope.launch {
                ledgerRepository.pruneOrphanReceipts()
            }
        }
    }

    fun duplicateExpense(expenseId: Long) {
        viewModelScope.launch {
            runCatching {
                ledgerRepository.duplicateExpense(expenseId)
            }.onSuccess { newId ->
                if (newId != null) {
                    pendingUndoExpense.value = null
                    pendingUndoTemplateExpenseId.value = newId
                    statusMessage.value = "Expense duplicated for today."
                }
            }.onFailure { err ->
                statusMessage.value = err.message ?: "Unable to duplicate expense."
            }
        }
    }

    fun addTemplate(
        title: String,
        category: ExpenseCategory,
        amountMinor: Long,
        currencyCode: String,
        paidByMemberId: Long?
    ) {
        val groupId = currentGroupId.value ?: return
        viewModelScope.launch {
            runCatching {
                ledgerRepository.addExpenseTemplate(groupId, title, category, amountMinor, currencyCode, paidByMemberId)
            }.onSuccess {
                statusMessage.value = "Quick Bill saved."
            }.onFailure { err ->
                statusMessage.value = err.message ?: "Unable to save Quick Bill."
            }
        }
    }

    fun deleteTemplate(templateId: Long) {
        val groupId = currentGroupId.value ?: return
        viewModelScope.launch {
            runCatching {
                ledgerRepository.deleteExpenseTemplate(templateId, groupId)
            }.onSuccess {
                statusMessage.value = "Quick Bill removed."
            }
        }
    }

    fun applyTemplate(templateId: Long, templateTitle: String) {
        viewModelScope.launch {
            runCatching {
                ledgerRepository.applyTemplate(templateId)
            }.onSuccess { newExpenseId ->
                if (newExpenseId != null) {
                    pendingUndoExpense.value = null
                    pendingUndoTemplateExpenseId.value = newExpenseId
                    statusMessage.value = "Logged '$templateTitle' for today."
                }
            }.onFailure { err ->
                statusMessage.value = err.message ?: "Unable to log Quick Bill."
            }
        }
    }

    fun undoCreatedExpense() {
        val expenseId = pendingUndoTemplateExpenseId.value ?: return
        pendingUndoTemplateExpenseId.value = null
        viewModelScope.launch {
            ledgerRepository.deleteExpense(expenseId, pruneReceiptFile = true)
        }
    }

    fun clearUndoTemplateExpense() {
        pendingUndoTemplateExpenseId.value = null
    }

    fun setGroupPinned(pinned: Boolean) {
        val groupId = currentGroupId.value ?: return
        viewModelScope.launch {
            ledgerRepository.setGroupPinned(groupId, pinned)
            statusMessage.value = if (pinned) "Group pinned to top." else "Group unpinned."
        }
    }

    fun recordSettlement(
        fromMemberId: Long,
        toMemberId: Long,
        amountBaseMinor: Long,
        settledDateEpochDay: Long,
        note: String
    ) {
        val summary = uiState.value.summary ?: return
        viewModelScope.launch {
            runCatching {
                ledgerRepository.addSettlement(
                    groupId = summary.group.id,
                    fromMemberId = fromMemberId,
                    toMemberId = toMemberId,
                    amountBaseMinor = amountBaseMinor,
                    currencyCode = summary.group.baseCurrencyCode,
                    originalAmountMinor = amountBaseMinor,
                    settledDateEpochDay = settledDateEpochDay,
                    note = note
                )
            }.onSuccess {
                statusMessage.value = "Settlement recorded."
            }.onFailure { err ->
                statusMessage.value = err.message ?: "Could not record settlement."
            }
        }
    }

    fun deleteSettlement(settlementId: Long) {
        val groupId = currentGroupId.value ?: return
        viewModelScope.launch {
            ledgerRepository.deleteSettlement(settlementId, groupId)
            statusMessage.value = "Settlement deleted."
        }
    }

    fun saveFxRate(currencyCode: String, rawRate: String) {
        val groupId = currentGroupId.value ?: return
        val scaled = MoneyFormatter.parseFxRateScaled(rawRate)
        if (scaled == null) {
            statusMessage.value = "Enter a valid positive exchange rate."
            return
        }
        viewModelScope.launch {
            ledgerRepository.upsertFxRate(groupId, currencyCode, scaled)
            statusMessage.value = "Updated rate for $currencyCode."
        }
    }

    fun buildShareSummaryText(): String? {
        val summary = uiState.value.summary ?: return null
        return TextSummaryFormatter.formatShareableSummary(summary)
    }

    fun exportCsvToUri(context: Context, uri: Uri) {
        val summary = uiState.value.summary ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val csv = CsvExporter.buildGroupCsv(summary)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file.")
                }
            }
            statusMessage.value = if (result.isSuccess) {
                "CSV ledger exported successfully."
            } else {
                result.exceptionOrNull()?.message ?: "CSV export failed."
            }
        }
    }

    fun exportPdfToUri(context: Context, uri: Uri) {
        val summary = uiState.value.summary ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val out = context.contentResolver.openOutputStream(uri)
                        ?: error("Unable to open destination PDF file.")
                    PdfReportExporter.writeGroupReport(summary, out).getOrThrow()
                }
            }
            if (result.isSuccess) {
                statusMessage.value = "PDF settlement report saved."
            } else {
                statusMessage.value = result.exceptionOrNull()?.message ?: "PDF export failed."
            }
        }
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }
}
