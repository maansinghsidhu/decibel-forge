package io.appfactory.decibelforge.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class AppTier {
    FREE,
    PRO,
}

enum class EntitlementSource {
    DEFAULT_FREE,
    LOCAL_PREVIEW_UNLOCK,
    PLAY_BILLING,
}

data class BillingPlanOption(val productId: String)

data class BillingProductOffer(
    val productId: String,
    val formattedPrice: String,
)

data class BillingCatalogState(
    val isStoreReady: Boolean = false,
    val offersByProductId: Map<String, BillingProductOffer> = emptyMap(),
    val hasPendingPurchase: Boolean = false,
)

/**
 * Single source of truth for Free vs Pro entitlements across the app.
 * UI & ViewModels read [tier] only, allowing full Free/Pro testing before
 * Google Play Billing is connected in `src/play/`.
 */
interface EntitlementRepository {
    val tier: StateFlow<AppTier>
    val source: StateFlow<EntitlementSource>
    val billingCatalog: StateFlow<BillingCatalogState>
    val isBillingLive: Boolean

    suspend fun setPreviewTier(tier: AppTier)

    suspend fun refreshEntitlements()

    suspend fun purchaseOrPreviewUpgrade(activity: Activity?, plan: BillingPlanOption): Boolean

    suspend fun restorePurchases(): Boolean
}
