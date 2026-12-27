package io.appfactory.decibelforge.platform

import android.app.Activity
import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
import io.appfactory.decibelforge.BuildConfig
import io.appfactory.decibelforge.ui.screens.subscription.SubscriptionPlanOption
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

private val Context.playEntitlementDataStore by preferencesDataStore(
    name = "play_billing_entitlements",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

private val playEntitlementExceptionHandler = CoroutineExceptionHandler { _, _ -> }

/**
 * Play Store Billing Library v8 EntitlementRepository for DecibelForge (`com.decibelforge`).
 * Supports SUBS (`monthly`, `yearly`) and INAPP (`lifetime`), auto-reconnection, partial-query
 * revocation safety, pending-purchase notice without granting unverified Pro, and QA preview toggle.
 */
@Suppress("TooManyFunctions")
class PlatformEntitlementRepository(
    context: Context,
    private val scope: CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO + playEntitlementExceptionHandler),
) : EntitlementRepository {
    private val appContext = context.applicationContext
    private val dataStore = appContext.playEntitlementDataStore
    private val cachedPlayProKey = booleanPreferencesKey("cached_play_pro")
    private val previewTierKey = stringPreferencesKey("preview_tier_override")

    private val queryMutex = Mutex()
    private val productDetailsMap = mutableMapOf<SubscriptionPlanOption, ProductDetails>()
    private var pendingPurchaseDeferred: CompletableDeferred<Boolean>? = null

    @Volatile
    private var manualUpdateEpoch: Long = 0L

    private val _tier = MutableStateFlow(AppTier.FREE)
    override val tier: StateFlow<AppTier> = _tier.asStateFlow()

    private val _source = MutableStateFlow(EntitlementSource.DEFAULT_FREE)
    override val source: StateFlow<EntitlementSource> = _source.asStateFlow()

    private val _billingCatalog = MutableStateFlow(BillingCatalogState())
    override val billingCatalog: StateFlow<BillingCatalogState> = _billingCatalog.asStateFlow()

    override val isBillingLive: Boolean = BuildConfig.BILLING_ENABLED

    private val purchasesUpdatedListener =
        PurchasesUpdatedListener { billingResult, purchases ->
            scope.launch {
                val handled = handlePurchasesUpdate(billingResult, purchases.orEmpty())
                pendingPurchaseDeferred?.complete(handled)
                pendingPurchaseDeferred = null
            }
        }

    private val billingClient: BillingClient by lazy {
        BillingClient
            .newBuilder(appContext)
            .setListener(purchasesUpdatedListener)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder().enableOneTimeProducts().build(),
            ).enableAutoServiceReconnection()
            .build()
    }

    init {
        scope.launch(playEntitlementExceptionHandler) {
            restoreCachedEntitlementState()
            if (isBillingLive) {
                refreshEntitlements()
            }
        }
    }

    override suspend fun setPreviewTier(tier: AppTier) {
        manualUpdateEpoch += 1
        dataStore.edit { prefs -> prefs[previewTierKey] = tier.name }
        recomputeEffectiveTier()
    }

    override suspend fun refreshEntitlements() {
        restoreCachedEntitlementState()
        if (!isBillingLive) return
        queryMutex.withLock {
            val epochAtStart = manualUpdateEpoch
            if (!ensureConnected()) {
                _billingCatalog.update { it.copy(isStoreReady = false) }
                return
            }
            queryCatalogDetails()
            val (subsResult, subsPurchases) = queryPurchases(BillingClient.ProductType.SUBS)
            val (inappResult, inappPurchases) = queryPurchases(BillingClient.ProductType.INAPP)
            val subsOk = subsResult.responseCode == BillingClient.BillingResponseCode.OK
            val inappOk = inappResult.responseCode == BillingClient.BillingResponseCode.OK
            val combined = buildList {
                if (subsOk) addAll(subsPurchases)
                if (inappOk) addAll(inappPurchases)
            }
            val allowRevoke = subsOk && inappOk
            applyPlayPurchases(
                purchases = combined,
                allowRevoke = allowRevoke,
                epochAtStart = epochAtStart,
            )
            _billingCatalog.update { it.copy(isStoreReady = true) }
        }
    }

    override suspend fun purchaseOrPreviewUpgrade(activity: Activity?, plan: BillingPlanOption): Boolean {
        if (!isBillingLive || activity == null) {
            setPreviewTier(AppTier.PRO)
            return true
        }
        val option =
            SubscriptionPlanOption.fromProductId(plan.productId) ?: SubscriptionPlanOption.YEARLY
        val resolvedDetails = resolveProductDetails(option)
        val offerToken =
            if (option.isSubscription) {
                resolvedDetails?.subscriptionOfferDetails?.firstOrNull()?.offerToken
            } else {
                ""
            }
        return if (resolvedDetails != null && offerToken != null) {
            launchBillingPurchase(activity, resolvedDetails, offerToken.takeIf { option.isSubscription })
        } else {
            false
        }
    }

    private suspend fun resolveProductDetails(option: SubscriptionPlanOption): ProductDetails? {
        val details =
            if (!ensureConnected()) {
                null
            } else {
                var found = productDetailsMap[option]
                if (found == null) {
                    queryCatalogDetails()
                    found = productDetailsMap[option]
                }
                found
            }
        return details
    }

    private suspend fun launchBillingPurchase(
        activity: Activity,
        details: ProductDetails,
        offerToken: String?,
    ): Boolean {
        val productParamsBuilder =
            BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details)
        if (offerToken != null) {
            productParamsBuilder.setOfferToken(offerToken)
        }
        val flowParams =
            BillingFlowParams
                .newBuilder()
                .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
                .build()
        val purchaseWaiter = CompletableDeferred<Boolean>()
        pendingPurchaseDeferred = purchaseWaiter
        val launchResult = billingClient.launchBillingFlow(activity, flowParams)
        return when {
            launchResult.responseCode == BillingClient.BillingResponseCode.OK ->
                withTimeoutOrNull(PURCHASE_TIMEOUT_MS) { purchaseWaiter.await() } ?: false
            launchResult.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                pendingPurchaseDeferred = null
                refreshEntitlements()
                tier.value == AppTier.PRO
            }
            else -> {
                pendingPurchaseDeferred = null
                false
            }
        }
    }

    override suspend fun restorePurchases(): Boolean {
        refreshEntitlements()
        return tier.value == AppTier.PRO
    }

    private suspend fun restoreCachedEntitlementState() {
        val prefs =
            dataStore.data
                .catch { e ->
                    if (e is IOException) emit(emptyPreferences()) else throw e
                }.first()
        val playPro = prefs[cachedPlayProKey] == true
        val preview =
            runCatching { AppTier.valueOf(prefs[previewTierKey] ?: AppTier.FREE.name) }
                .getOrDefault(AppTier.FREE)
        emitEffectiveTier(playPro = playPro, preview = preview)
    }

    private suspend fun recomputeEffectiveTier() {
        restoreCachedEntitlementState()
    }

    private fun emitEffectiveTier(playPro: Boolean, preview: AppTier) {
        when {
            playPro -> {
                _tier.value = AppTier.PRO
                _source.value = EntitlementSource.PLAY_BILLING
            }
            preview == AppTier.PRO -> {
                _tier.value = AppTier.PRO
                _source.value = EntitlementSource.LOCAL_PREVIEW_UNLOCK
            }
            else -> {
                _tier.value = AppTier.FREE
                _source.value = EntitlementSource.DEFAULT_FREE
            }
        }
    }

    private suspend fun ensureConnected(): Boolean {
        if (billingClient.isReady) return true
        val connected = CompletableDeferred<Boolean>()
        billingClient.startConnection(
            object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    connected.complete(result.responseCode == BillingClient.BillingResponseCode.OK)
                }

                override fun onBillingServiceDisconnected() {
                    if (!connected.isCompleted) connected.complete(false)
                }
            },
        )
        return withTimeoutOrNull(CONNECT_TIMEOUT_MS) { connected.await() } ?: false
    }

    private suspend fun queryCatalogDetails() {
        val subsProducts =
            SubscriptionPlanOption.entries
                .filter { it.isSubscription }
                .map { opt ->
                    QueryProductDetailsParams.Product
                        .newBuilder()
                        .setProductId(opt.productId)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                }
        val inappProducts =
            SubscriptionPlanOption.entries
                .filterNot { it.isSubscription }
                .map { opt ->
                    QueryProductDetailsParams.Product
                        .newBuilder()
                        .setProductId(opt.productId)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                }
        val collectedOffers = mutableMapOf<String, BillingProductOffer>()
        queryTypeDetails(subsProducts).forEach { pd ->
            val opt = SubscriptionPlanOption.fromProductId(pd.productId) ?: return@forEach
            productDetailsMap[opt] = pd
            val phase = pd.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.firstOrNull()
            val formatted = phase?.formattedPrice ?: opt.priceLabel
            collectedOffers[opt.productId] = BillingProductOffer(productId = opt.productId, formattedPrice = formatted)
        }
        queryTypeDetails(inappProducts).forEach { pd ->
            val opt = SubscriptionPlanOption.fromProductId(pd.productId) ?: return@forEach
            productDetailsMap[opt] = pd
            val formatted = pd.oneTimePurchaseOfferDetails?.formattedPrice ?: opt.priceLabel
            collectedOffers[opt.productId] = BillingProductOffer(productId = opt.productId, formattedPrice = formatted)
        }
        _billingCatalog.update { it.copy(offersByProductId = collectedOffers) }
    }

    private suspend fun queryTypeDetails(
        products: List<QueryProductDetailsParams.Product>,
    ): List<ProductDetails> {
        if (products.isEmpty()) return emptyList()
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        val deferred = CompletableDeferred<List<ProductDetails>>()
        billingClient.queryProductDetailsAsync(params) { result, list ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                deferred.complete(list.productDetailsList)
            } else {
                deferred.complete(emptyList())
            }
        }
        return withTimeoutOrNull(QUERY_TIMEOUT_MS) { deferred.await() } ?: emptyList()
    }

    private suspend fun queryPurchases(productType: String): Pair<BillingResult, List<Purchase>> {
        val params = QueryPurchasesParams.newBuilder().setProductType(productType).build()
        val deferred = CompletableDeferred<Pair<BillingResult, List<Purchase>>>()
        billingClient.queryPurchasesAsync(params) { result, purchases ->
            deferred.complete(result to purchases)
        }
        return withTimeoutOrNull(QUERY_TIMEOUT_MS) { deferred.await() }
            ?: (
                BillingResult
                    .newBuilder()
                    .setResponseCode(BillingClient.BillingResponseCode.ERROR)
                    .build() to emptyList()
                )
    }

    private suspend fun handlePurchasesUpdate(
        billingResult: BillingResult,
        purchases: List<Purchase>,
    ): Boolean {
        return when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val epochNow = manualUpdateEpoch
                applyPlayPurchases(purchases = purchases, allowRevoke = false, epochAtStart = epochNow)
                tier.value == AppTier.PRO
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                refreshEntitlements()
                tier.value == AppTier.PRO
            }
            else -> false
        }
    }

    private suspend fun applyPlayPurchases(
        purchases: List<Purchase>,
        allowRevoke: Boolean,
        epochAtStart: Long,
    ) {
        val matching =
            purchases.filter { purchase ->
                purchase.products.any { it in SubscriptionPlanOption.allProductIds }
            }
        val hasPending = matching.any { it.purchaseState == Purchase.PurchaseState.PENDING }
        val activePurchased = matching.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        activePurchased.filterNot { it.isAcknowledged }.forEach { acknowledge(it) }

        val hasPlayPro = activePurchased.isNotEmpty()
        if (epochAtStart != manualUpdateEpoch) return
        if (hasPlayPro) {
            dataStore.edit { prefs -> prefs[cachedPlayProKey] = true }
        } else if (allowRevoke && !hasPending) {
            dataStore.edit { prefs -> prefs[cachedPlayProKey] = false }
        }
        _billingCatalog.update { it.copy(hasPendingPurchase = hasPending) }
        recomputeEffectiveTier()
    }

    private suspend fun acknowledge(purchase: Purchase) {
        val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
        val deferred = CompletableDeferred<Unit>()
        billingClient.acknowledgePurchase(params) { deferred.complete(Unit) }
        withTimeoutOrNull(QUERY_TIMEOUT_MS) { deferred.await() }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 8_000L
        const val QUERY_TIMEOUT_MS = 8_000L
        const val PURCHASE_TIMEOUT_MS = 60_000L
    }
}
