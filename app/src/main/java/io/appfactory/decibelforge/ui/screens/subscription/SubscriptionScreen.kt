package io.appfactory.decibelforge.ui.screens.subscription

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.decibelforge.domain.model.ProFeatureGate
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.platform.DistributionInfo
import io.appfactory.decibelforge.ui.components.InstrumentCard
import io.appfactory.decibelforge.ui.components.TierBadgePill
import io.appfactory.decibelforge.ui.screens.settings.LegalDocType
import io.appfactory.decibelforge.ui.screens.settings.LegalDocumentDialog
import io.appfactory.decibelforge.ui.screens.settings.SettingsUiState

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

private const val PLAY_SUBSCRIPTIONS_URL = "https://play.google.com/store/account/subscriptions"

@Composable
fun SubscriptionScreen(
    state: SettingsUiState,
    onUpgradeSelected: (SubscriptionPlanOption) -> Unit,
    onRestorePurchases: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedPlan by rememberSaveable { mutableStateOf(SubscriptionPlanOption.YEARLY) }
    var activeLegalDoc by rememberSaveable { mutableStateOf<LegalDocType?>(null) }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(type = doc, onDismiss = { activeLegalDoc = null })
    }

    val isPro = state.tier == AppTier.PRO

    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SubscriptionTopBar(tier = state.tier, onBack = onBack)

        CurrentPlanStatusCard(isPro = isPro, statusMessage = state.subscriptionMessage)

        FeatureComparisonCard(isPro = isPro, supportsCloud = !DistributionInfo.IS_FOSS)

        PlanSelectorSection(
            selectedPlan = selectedPlan,
            onSelectPlan = { selectedPlan = it },
        )

        SubscriptionActionCard(
            isPro = isPro,
            selectedPlan = selectedPlan,
            onUpgrade = { onUpgradeSelected(selectedPlan) },
            onRestore = onRestorePurchases,
            onManagePlaySubscription = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_SUBSCRIPTIONS_URL))
                runCatching { context.startActivity(intent) }
            },
            onOpenPrivacy = { activeLegalDoc = LegalDocType.PRIVACY },
            onOpenTerms = { activeLegalDoc = LegalDocType.TERMS },
        )
    }
}

@Composable
private fun SubscriptionTopBar(tier: AppTier, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("subscription_back_btn")) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
        }
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = "PLANS & PRO TOOLKIT",
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Precision acoustics without ads or telemetry",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TierBadgePill(tier = tier)
    }
}

@Composable
private fun CurrentPlanStatusCard(isPro: Boolean, statusMessage: String?) {
    InstrumentCard(
        borderColor =
        if (isPro) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Verified,
                contentDescription = null,
                tint = if (isPro) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("CURRENT PLAN", style = MaterialTheme.typography.labelMedium)
                Text(
                    text = if (isPro) "DecibelForge Pro Active" else "Free Instrument Tier",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.testTag("subscription_status_label"),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text =
            if (isPro) {
                "All studio logging, RT60 clap-decay, custom alerts, and SHA-256 report exports are unlocked."
            } else {
                "Core dBA/dBC/dBZ meter, 1/3-octave RTA, and ±15 dB calibration are free forever."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!statusMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}

@Composable
private fun FeatureComparisonCard(isPro: Boolean, supportsCloud: Boolean) {
    InstrumentCard {
        Text("FREE VS PRO COMPARISON", style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Included Free (Always Offline, Zero Ads)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.tertiary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        listOf(
            "Calibrated dBA / dBC / dBZ meter & analog VU gauge",
            "28-band 1/3-octave RTA spectrum (31.5 Hz – 16 kHz)",
            "±15.0 dB mic calibration & Lab Signal Generator",
            "NIOSH / OSHA exposure meter & Quick Settings Tile",
        ).forEach { feature ->
            ComparisonRow(text = feature, badge = "FREE", highlight = false)
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "DecibelForge Pro Acoustic Toolkit",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        ProFeatureGate.entries.forEach { gate ->
            ComparisonRow(
                text = gate.title,
                badge = if (isPro) "ACTIVE" else "PRO",
                highlight = true,
            )
        }
        if (supportsCloud) {
            ComparisonRow(
                text = "Priority Encrypted Cloud Session Backup",
                badge = if (isPro) "ACTIVE" else "PRO",
                highlight = true,
            )
        }
    }
}

@Composable
private fun ComparisonRow(text: String, badge: String, highlight: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = badge,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanSelectorSection(
    selectedPlan: SubscriptionPlanOption,
    onSelectPlan: (SubscriptionPlanOption) -> Unit,
) {
    InstrumentCard {
        Text("SELECT PRO PLAN", style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SubscriptionPlanOption.entries.forEach { plan ->
                val selected = plan == selectedPlan
                val borderColor =
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color =
                    if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(width = if (selected) 1.5.dp else 1.dp, color = borderColor),
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable { onSelectPlan(plan) }
                        .testTag("plan_${plan.name}"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RadioButton(selected = selected, onClick = { onSelectPlan(plan) })
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(plan.title, style = MaterialTheme.typography.titleMedium)
                                if (!DistributionInfo.IS_FOSS) {
                                    Text(
                                        text = plan.priceLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                plan.badge?.let { badgeText ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.primary,
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = plan.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubscriptionActionCard(
    isPro: Boolean,
    selectedPlan: SubscriptionPlanOption,
    onUpgrade: () -> Unit,
    onRestore: () -> Unit,
    onManagePlaySubscription: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    InstrumentCard {
        Button(
            onClick = onUpgrade,
            enabled = !isPro,
            modifier = Modifier.fillMaxWidth().testTag("subscription_upgrade_btn"),
        ) {
            val buttonLabel =
                when {
                    isPro -> "Pro Toolkit Active"
                    DistributionInfo.IS_FOSS -> "Unlock ${selectedPlan.title} Pro Toolkit"
                    else -> "Unlock ${selectedPlan.title} (${selectedPlan.priceLabel})"
                }
            Text(text = buttonLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onRestore,
                modifier = Modifier.weight(1f).testTag("subscription_restore_btn"),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Restore", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!DistributionInfo.IS_FOSS) {
                OutlinedButton(
                    onClick = onManagePlaySubscription,
                    modifier = Modifier.weight(1f).testTag("subscription_manage_btn"),
                ) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Manage Plan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            TextButton(onClick = onOpenTerms) {
                Text("Terms of Service", style = MaterialTheme.typography.labelMedium)
            }
            TextButton(onClick = onOpenPrivacy) {
                Text("Privacy Policy", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
