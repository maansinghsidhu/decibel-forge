package io.appfactory.decibelforge.ui.screens.subscription

enum class SubscriptionPlanOption(
    val title: String,
    val priceLabel: String,
    val subtitle: String,
    val badge: String?,
) {
    MONTHLY("Monthly", "$2.99 / mo", "Flexible month-to-month access", null),
    YEARLY("Annual", "$19.99 / yr", "Best value for regular studio & field work", "SAVE 44%"),
    LIFETIME("Lifetime", "$39.99 once", "Pay once, own DecibelForge Pro forever", "ONE-TIME"),
}
