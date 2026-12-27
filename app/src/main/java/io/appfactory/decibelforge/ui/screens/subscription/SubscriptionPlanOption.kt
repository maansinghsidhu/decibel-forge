package io.appfactory.decibelforge.ui.screens.subscription

import androidx.annotation.StringRes
import io.appfactory.decibelforge.R

enum class SubscriptionPlanOption(
    val productId: String,
    val title: String,
    val priceLabel: String,
    val subtitle: String,
    val badge: String?,
) {
    MONTHLY(
        productId = "decibelforge_pro_monthly",
        title = "Monthly",
        priceLabel = "$2.99 / mo",
        subtitle = "Flexible month-to-month access",
        badge = null,
    ),
    YEARLY(
        productId = "decibelforge_pro_yearly",
        title = "Annual",
        priceLabel = "$19.99 / yr",
        subtitle = "Best value for regular studio & field work",
        badge = "SAVE 44%",
    ),
    LIFETIME(
        productId = "decibelforge_pro_lifetime",
        title = "Lifetime",
        priceLabel = "$39.99 once",
        subtitle = "Pay once, own DecibelForge Pro forever",
        badge = "ONE-TIME",
    ),
    ;

    val isSubscription: Boolean
        get() = this != LIFETIME

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.sub_plan_monthly_title
                YEARLY -> R.string.sub_plan_yearly_title
                LIFETIME -> R.string.sub_plan_lifetime_title
            }

    @get:StringRes
    val subtitleRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.sub_plan_monthly_subtitle
                YEARLY -> R.string.sub_plan_yearly_subtitle
                LIFETIME -> R.string.sub_plan_lifetime_subtitle
            }

    @get:StringRes
    val badgeRes: Int?
        get() =
            when (this) {
                MONTHLY -> null
                YEARLY -> R.string.sub_plan_yearly_badge
                LIFETIME -> R.string.sub_plan_lifetime_badge
            }

    companion object {
        val allProductIds: Set<String> = entries.mapTo(mutableSetOf()) { it.productId }

        fun fromProductId(productId: String): SubscriptionPlanOption? =
            entries.firstOrNull { it.productId == productId }
    }
}
