package com.evenledger.app.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenledger.app.data.billing.ProEntitlementManager
import com.evenledger.app.data.export.CsvExporter
import com.evenledger.app.data.export.PdfReportExporter
import com.evenledger.app.data.preferences.UserPreferencesRepository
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
    val freePdfExportsRemaining: Int = ProEntitlementManager.FREE_PDF_LIMIT,
    val isProUnlocked: Boolean = false,
    val statusMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class GroupDetailViewModel(
    private val ledgerRepository: LedgerRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val currentGroupId = MutableStateFlow<Long?>(null)
    private val selectedTab = MutableStateFlow(GroupDetailTab.EXPENSES)
    private val searchQuery = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow<ExpenseCategory?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)

    private val summaryFlow = currentGroupId.flatMapLatest { id ->
        if (id == null) flowOf(null) else ledgerRepository.observeGroupSummary(id)
    }

    val uiState: StateFlow<GroupDetailUiState> = combine(
        currentGroupId,
        summaryFlow,
        preferencesRepository.preferences,
        selectedTab,
        searchQuery,
        categoryFilter,
        statusMessage
    ) { values ->
        val groupId = values[0] as Long?
        val summary = values[1] as GroupLedgerSummary?
        val prefs = values[2] as com.evenledger.app.data.preferences.UserPreferences
        val tab = values[3] as GroupDetailTab
        val query = values[4] as String
        val catFilter = values[5] as ExpenseCategory?
        val message = values[6] as String?

        val q = query.trim().lowercase()
        val filtered = summary?.expenses.orEmpty().filter { exp ->
            val catMatch = catFilter == null || exp.category == catFilter
            val queryMatch = q.isEmpty() ||
                exp.title.lowercase().contains(q) ||
                exp.notes.lowercase().contains(q)
            catMatch && queryMatch
        }

        GroupDetailUiState(
            isLoading = groupId != null && summary == null,
            summary = summary,
            selectedTab = tab,
            searchQuery = query,
            selectedCategoryFilter = catFilter,
            filteredExpenses = filtered,
            freePdfExportsRemaining = (ProEntitlementManager.FREE_PDF_LIMIT - prefs.freePdfExportsUsed).coerceAtLeast(0),
            isProUnlocked = prefs.proUnlocked,
            statusMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GroupDetailUiState()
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
                ledgerRepository.deleteExpense(expenseId)
            }.onSuccess {
                statusMessage.value = "Expense removed."
            }.onFailure { err ->
                statusMessage.value = err.message ?: "Unable to delete expense."
            }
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
                if (!uiState.value.isProUnlocked) {
                    preferencesRepository.incrementFreePdfExportsUsed()
                }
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
