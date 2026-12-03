package io.appfactory.decibelforge.ui.screens.subscription

import androidx.annotation.StringRes
import io.appfactory.decibelforge.R

enum class SubscriptionPlanOption(
    val title: String,
    val priceLabel: String,
    val subtitle: String,
    val badge: String?,
) {
    MONTHLY("Monthly", "$2.99 / mo", "Flexible month-to-month access", null),
    YEARLY("Annual", "$19.99 / yr", "Best value for regular studio & field work", "SAVE 44%"),
    LIFETIME("Lifetime", "$39.99 once", "Pay once, own DecibelForge Pro forever", "ONE-TIME"),
    ;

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
}
