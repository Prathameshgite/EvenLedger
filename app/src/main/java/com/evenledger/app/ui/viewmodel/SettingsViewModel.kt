package com.evenledger.app.ui.viewmodel

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenledger.app.data.billing.ProBillingState
import com.evenledger.app.data.billing.ProEntitlementManager
import com.evenledger.app.data.preferences.UserPreferences
import com.evenledger.app.data.preferences.UserPreferencesRepository
import com.evenledger.app.data.repository.LedgerRepository
import com.evenledger.app.domain.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val proState: ProBillingState = ProBillingState(),
    val statusMessage: String? = null,
    val isBusy: Boolean = false
)

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val ledgerRepository: LedgerRepository,
    private val proEntitlementManager: ProEntitlementManager
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)
    private val isBusy = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferences,
        proEntitlementManager.state,
        statusMessage,
        isBusy
    ) { prefs, pro, msg, busy ->
        SettingsUiState(
            preferences = prefs,
            proState = pro,
            statusMessage = msg ?: pro.statusMessage,
            isBusy = busy || pro.isBusy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUseDynamicColor(enabled) }
    }

    fun setDefaultCurrency(code: String) {
        viewModelScope.launch { preferencesRepository.setDefaultCurrency(code) }
    }

    fun initializeBilling() {
        proEntitlementManager.initializeBilling()
    }

    fun launchProPurchase(activity: Activity) {
        proEntitlementManager.launchPurchase(activity)
    }

    fun restorePurchases() {
        proEntitlementManager.restorePurchases()
    }

    fun exportBackupToUri(context: Context, uri: Uri) {
        isBusy.value = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = ledgerRepository.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open backup file for writing.")
                }
            }
            isBusy.value = false
            statusMessage.value = if (result.isSuccess) {
                "Full JSON backup saved offline."
            } else {
                result.exceptionOrNull()?.message ?: "Backup failed."
            }
        }
    }

    fun restoreBackupFromUri(context: Context, uri: Uri) {
        isBusy.value = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                        it.readText()
                    } ?: error("Unable to read selected backup file.")
                    ledgerRepository.restoreBackupJson(raw).getOrThrow()
                }
            }
            isBusy.value = false
            statusMessage.value = if (result.isSuccess) {
                "Restored ${result.getOrDefault(0)} group(s) from backup."
            } else {
                "Restore failed: ${result.exceptionOrNull()?.message ?: "Invalid backup JSON"}"
            }
        }
    }

    fun clearStatusMessage() {
        statusMessage.value = null
        proEntitlementManager.clearMessage()
    }
}
