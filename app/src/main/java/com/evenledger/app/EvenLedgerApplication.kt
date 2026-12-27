package com.evenledger.app

import android.app.Application
import androidx.room.Room
import com.evenledger.app.data.billing.ProEntitlementManager
import com.evenledger.app.data.export.ReceiptImageStore
import com.evenledger.app.data.local.EvenLedgerDatabase
import com.evenledger.app.data.preferences.UserPreferencesRepository
import com.evenledger.app.data.repository.LedgerRepository

class AppContainer(application: Application) {
    val database: EvenLedgerDatabase = Room.databaseBuilder(
        application,
        EvenLedgerDatabase::class.java,
        "evenledger.db"
    ).build()

    val receiptImageStore = ReceiptImageStore(application)
    val preferencesRepository = UserPreferencesRepository(application)
    val ledgerRepository = LedgerRepository(database, receiptImageStore)
    val proEntitlementManager = ProEntitlementManager(application, preferencesRepository)
}

class EvenLedgerApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
