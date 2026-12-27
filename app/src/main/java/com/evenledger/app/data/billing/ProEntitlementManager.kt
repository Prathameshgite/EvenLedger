package com.evenledger.app.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.evenledger.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProBillingState(
    val isProUnlocked: Boolean = false,
    val formattedPrice: String = "₹199",
    val isStoreAvailable: Boolean = false,
    val isBusy: Boolean = false,
    val statusMessage: String? = null
)

class ProEntitlementManager(
    context: Context,
    private val preferencesRepository: UserPreferencesRepository
) : PurchasesUpdatedListener {

    companion object {
        const val PRO_SKU_ID = "evenledger_pro_lifetime"
        const val FREE_PDF_LIMIT = 3
        const val FREE_RECEIPT_LIMIT = 5
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val appContext = context.applicationContext

    private val _state = MutableStateFlow(ProBillingState())
    val state: StateFlow<ProBillingState> = _state.asStateFlow()

    private var productDetails: ProductDetails? = null

    private val billingClient: BillingClient by lazy {
        BillingClient.newBuilder(appContext)
            .setListener(this)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .build()
            )
            .build()
    }

    init {
        scope.launch {
            preferencesRepository.preferences.collect { prefs ->
                _state.update { it.copy(isProUnlocked = prefs.proUnlocked) }
            }
        }
    }

    fun initializeBilling() {
        if (billingClient.isReady) {
            queryProductDetails()
            restorePurchases()
            return
        }
        runCatching {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        _state.update { it.copy(isStoreAvailable = true) }
                        queryProductDetails()
                        restorePurchases()
                    } else {
                        _state.update { it.copy(isStoreAvailable = false) }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _state.update { it.copy(isStoreAvailable = false) }
                }
            })
        }.onFailure {
            _state.update { it.copy(isStoreAvailable = false) }
        }
    }

    private fun queryProductDetails() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRO_SKU_ID)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )
            )
            .build()

        billingClient.queryProductDetailsAsync(params) { result, detailsList ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val first = detailsList.firstOrNull()
                productDetails = first
                val price = first?.oneTimePurchaseOfferDetails?.formattedPrice
                if (!price.isNullOrBlank()) {
                    _state.update { it.copy(formattedPrice = price) }
                }
            }
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            _state.update {
                it.copy(statusMessage = "Google Play Store is currently offline or unavailable.")
            }
            return
        }
        _state.update { it.copy(isBusy = true, statusMessage = null) }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(params) { result, purchases ->
            scope.launch {
                var unlocked = false
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    purchases.filter {
                        it.products.contains(PRO_SKU_ID) &&
                            it.purchaseState == Purchase.PurchaseState.PURCHASED
                    }.forEach { purchase ->
                        acknowledgeIfNeeded(purchase)
                        unlocked = true
                    }
                }
                if (unlocked) {
                    preferencesRepository.setProUnlocked(true)
                }
                _state.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = if (unlocked) {
                            "EvenLedger Pro restored."
                        } else {
                            "No previous Pro purchase found for this Google account."
                        }
                    )
                }
            }
        }
    }

    fun launchPurchase(activity: Activity) {
        val details = productDetails
        if (!billingClient.isReady || details == null) {
            _state.update {
                it.copy(
                    statusMessage = "Google Play Billing is unavailable offline or before Play Console SKU setup."
                )
            }
            return
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .build()
                )
            )
            .build()

        billingClient.launchBillingFlow(activity, flowParams)
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                scope.launch {
                    purchases.orEmpty().forEach { purchase ->
                        if (purchase.products.contains(PRO_SKU_ID) &&
                            purchase.purchaseState == Purchase.PurchaseState.PURCHASED
                        ) {
                            acknowledgeIfNeeded(purchase)
                            preferencesRepository.setProUnlocked(true)
                            _state.update { it.copy(statusMessage = "Thank you for supporting EvenLedger Pro!") }
                        }
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.update { it.copy(statusMessage = "Purchase cancelled.") }
            }
            else -> {
                _state.update {
                    it.copy(statusMessage = "Purchase unavailable (${result.debugMessage}).")
                }
            }
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (!purchase.isAcknowledged) {
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(ackParams) { }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(statusMessage = null) }
    }
}
