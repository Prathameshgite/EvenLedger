package com.evenledger.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import com.evenledger.app.AppContainer

class EvenLedgerViewModelFactory(
    private val container: AppContainer
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> {
                HomeViewModel(container.ledgerRepository, container.preferencesRepository) as T
            }
            modelClass.isAssignableFrom(GroupDetailViewModel::class.java) -> {
                GroupDetailViewModel(container.ledgerRepository, container.preferencesRepository) as T
            }
            modelClass.isAssignableFrom(AddExpenseViewModel::class.java) -> {
                AddExpenseViewModel(
                    savedStateHandle = extras.createSavedStateHandle(),
                    ledgerRepository = container.ledgerRepository,
                    receiptImageStore = container.receiptImageStore
                ) as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(
                    preferencesRepository = container.preferencesRepository,
                    ledgerRepository = container.ledgerRepository,
                    proEntitlementManager = container.proEntitlementManager
                ) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
