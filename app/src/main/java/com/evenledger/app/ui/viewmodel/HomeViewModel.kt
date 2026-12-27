package com.evenledger.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenledger.app.data.preferences.UserPreferences
import com.evenledger.app.data.preferences.UserPreferencesRepository
import com.evenledger.app.data.repository.LedgerRepository
import com.evenledger.app.data.repository.MemberDraft
import com.evenledger.app.domain.model.GroupIcon
import com.evenledger.app.domain.model.GroupOverview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val showArchived: Boolean = false,
    val groups: List<GroupOverview> = emptyList(),
    val filteredGroups: List<GroupOverview> = emptyList(),
    val defaultCurrencyCode: String = "INR",
    val samplePromptDismissed: Boolean = false,
    val selectedGroupId: Long? = null,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val ledgerRepository: LedgerRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val showArchived = MutableStateFlow(false)
    private val selectedGroupId = MutableStateFlow<Long?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HomeUiState> = combine(
        ledgerRepository.observeGroupOverviews(),
        preferencesRepository.preferences,
        searchQuery,
        showArchived,
        selectedGroupId,
        errorMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allGroups = values[0] as List<GroupOverview>
        val prefs = values[1] as UserPreferences
        val query = values[2] as String
        val archived = values[3] as Boolean
        val selectedId = values[4] as Long?
        val error = values[5] as String?

        val q = query.trim().lowercase()
        val visible = allGroups.filter { overview ->
            val archiveMatch = if (archived) overview.group.isArchived else !overview.group.isArchived
            val queryMatch = q.isEmpty() ||
                overview.group.name.lowercase().contains(q) ||
                overview.group.baseCurrencyCode.lowercase().contains(q)
            archiveMatch && queryMatch
        }

        val resolvedSelectedId = when {
            selectedId != null && allGroups.any { it.group.id == selectedId } -> selectedId
            else -> visible.firstOrNull()?.group?.id
        }

        HomeUiState(
            isLoading = false,
            searchQuery = query,
            showArchived = archived,
            groups = allGroups,
            filteredGroups = visible,
            defaultCurrencyCode = prefs.defaultCurrencyCode,
            samplePromptDismissed = prefs.sampleDataPromptDismissed,
            selectedGroupId = resolvedSelectedId,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onToggleShowArchived(show: Boolean) {
        showArchived.value = show
    }

    fun selectGroup(groupId: Long?) {
        selectedGroupId.value = groupId
    }

    fun createGroup(
        name: String,
        icon: GroupIcon,
        baseCurrencyCode: String,
        members: List<MemberDraft>,
        budgetBaseMinor: Long? = null,
        isPinned: Boolean = false,
        onCreated: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching {
                ledgerRepository.createGroup(name, icon, baseCurrencyCode, members, budgetBaseMinor, isPinned)
            }.onSuccess { id ->
                selectedGroupId.value = id
                onCreated(id)
            }.onFailure { err ->
                errorMessage.value = err.message ?: "Unable to create group."
            }
        }
    }

    fun updateGroup(
        groupId: Long,
        name: String,
        icon: GroupIcon,
        baseCurrencyCode: String,
        members: List<MemberDraft>,
        budgetBaseMinor: Long? = null,
        isPinned: Boolean? = null
    ) {
        viewModelScope.launch {
            runCatching {
                ledgerRepository.updateGroup(groupId, name, icon, baseCurrencyCode, members, budgetBaseMinor, isPinned)
            }.onFailure { err ->
                errorMessage.value = err.message ?: "Unable to update group."
            }
        }
    }

    fun setGroupPinned(groupId: Long, pinned: Boolean) {
        viewModelScope.launch {
            runCatching {
                ledgerRepository.setGroupPinned(groupId, pinned)
            }.onFailure { err ->
                errorMessage.value = err.message ?: "Unable to update pin status."
            }
        }
    }

    fun setGroupArchived(groupId: Long, archived: Boolean) {
        viewModelScope.launch {
            runCatching {
                ledgerRepository.setGroupArchived(groupId, archived)
            }.onFailure { err ->
                errorMessage.value = err.message ?: "Unable to update archive status."
            }
        }
    }

    fun deleteGroup(groupId: Long) {
        viewModelScope.launch {
            runCatching {
                ledgerRepository.deleteGroup(groupId)
            }.onSuccess {
                if (selectedGroupId.value == groupId) {
                    selectedGroupId.value = null
                }
            }.onFailure { err ->
                errorMessage.value = err.message ?: "Unable to delete group."
            }
        }
    }

    fun seedSampleGroups() {
        viewModelScope.launch {
            runCatching {
                val createdId = ledgerRepository.seedSampleGroups()
                preferencesRepository.setSampleDataPromptDismissed(true)
                selectedGroupId.value = createdId
            }.onFailure { err ->
                errorMessage.value = err.message ?: "Could not load sample data."
            }
        }
    }

    fun clearError() {
        errorMessage.update { null }
    }
}
