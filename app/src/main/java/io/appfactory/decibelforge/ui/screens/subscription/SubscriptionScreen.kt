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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.decibelforge.R
import io.appfactory.decibelforge.domain.model.ProFeatureGate
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.platform.DistributionInfo
import io.appfactory.decibelforge.ui.components.InstrumentCard
import io.appfactory.decibelforge.ui.components.TierBadgePill
import io.appfactory.decibelforge.ui.screens.settings.LegalDocType
import io.appfactory.decibelforge.ui.screens.settings.LegalDocumentDialog
import io.appfactory.decibelforge.ui.screens.settings.SettingsUiState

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
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        SubscriptionTopBar(tier = state.tier, onBack = onBack)
        Spacer(modifier = Modifier.height(8.dp))
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CurrentPlanStatusCard(isPro = isPro, statusMessage = state.subscriptionMessage)

            PlanSelectorSection(
                selectedPlan = selectedPlan,
                state = state,
                onSelectPlan = { selectedPlan = it },
            )

            SubscriptionActionCard(
                isPro = isPro,
                selectedPlan = selectedPlan,
                state = state,
                onUpgrade = { onUpgradeSelected(selectedPlan) },
                onRestore = onRestorePurchases,
                onManagePlaySubscription = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_SUBSCRIPTIONS_URL))
                    runCatching { context.startActivity(intent) }
                },
                onOpenPrivacy = { activeLegalDoc = LegalDocType.PRIVACY },
                onOpenTerms = { activeLegalDoc = LegalDocType.TERMS },
            )

            FeatureComparisonCard(isPro = isPro, supportsCloud = !DistributionInfo.IS_FOSS)
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SubscriptionTopBar(tier: AppTier, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("subscription_back_btn")) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = stringResource(R.string.sub_header_title),
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.sub_header_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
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
                Text(stringResource(R.string.sub_current_plan), style = MaterialTheme.typography.labelMedium)
                Text(
                    text = stringResource(if (isPro) R.string.sub_status_pro else R.string.sub_status_free),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.testTag("subscription_status_label"),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(if (isPro) R.string.sub_status_pro_desc else R.string.sub_status_free_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!statusMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.testTag("subscription_status_msg"),
            )
        }
    }
}

@Composable
private fun FeatureComparisonCard(isPro: Boolean, supportsCloud: Boolean) {
    val freeBadge = stringResource(R.string.sub_badge_free)
    val proBadge = stringResource(if (isPro) R.string.sub_badge_active else R.string.sub_badge_pro)
    InstrumentCard {
        Text(stringResource(R.string.sub_comparison_header), style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.sub_included_free_header),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.tertiary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        listOf(
            R.string.sub_free_feat_1,
            R.string.sub_free_feat_2,
            R.string.sub_free_feat_3,
            R.string.sub_free_feat_4,
        ).forEach { featureRes ->
            ComparisonRow(text = stringResource(featureRes), badge = freeBadge, highlight = false)
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.sub_pro_toolkit_header),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        ProFeatureGate.entries.forEach { gate ->
            ComparisonRow(
                text = stringResource(gate.titleRes),
                badge = proBadge,
                highlight = true,
            )
        }
        if (supportsCloud) {
            ComparisonRow(
                text = stringResource(R.string.sub_pro_cloud_feat),
                badge = proBadge,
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
    state: SettingsUiState,
    onSelectPlan: (SubscriptionPlanOption) -> Unit,
) {
    InstrumentCard {
        Text(stringResource(R.string.sub_select_plan), style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SubscriptionPlanOption.entries.forEach { plan ->
                val selected = plan == selectedPlan
                val livePrice = state.billingCatalog.offersByProductId[plan.productId]?.formattedPrice ?: plan.priceLabel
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
                        .heightIn(min = 48.dp)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelectPlan(plan) })
                        .testTag("plan_${plan.name}"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(stringResource(plan.titleRes), style = MaterialTheme.typography.titleMedium)
                                if (!DistributionInfo.IS_FOSS) {
                                    Text(
                                        text = livePrice,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                plan.badgeRes?.let { badgeRes ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.primary,
                                    ) {
                                        Text(
                                            text = stringResource(badgeRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = stringResource(plan.subtitleRes),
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
    state: SettingsUiState,
    onUpgrade: () -> Unit,
    onRestore: () -> Unit,
    onManagePlaySubscription: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    val planTitle = stringResource(selectedPlan.titleRes)
    val livePrice = state.billingCatalog.offersByProductId[selectedPlan.productId]?.formattedPrice
        ?: selectedPlan.priceLabel
    InstrumentCard {
        if (state.billingCatalog.hasPendingPurchase && !isPro) {
            Text(
                text = stringResource(R.string.sub_pending_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        Button(
            onClick = onUpgrade,
            enabled = !isPro,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("subscription_upgrade_btn"),
        ) {
            val buttonLabel =
                when {
                    isPro -> stringResource(R.string.sub_btn_pro_active)
                    DistributionInfo.IS_FOSS || !state.isBillingLive ->
                        stringResource(R.string.sub_btn_unlock_foss, planTitle)
                    else -> stringResource(R.string.sub_btn_unlock_play, planTitle, livePrice)
                }
            Text(text = buttonLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onRestore,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("subscription_restore_btn"),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.sub_btn_restore), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (!DistributionInfo.IS_FOSS) {
                OutlinedButton(
                    onClick = onManagePlaySubscription,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("subscription_manage_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_manage_plan), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            TextButton(
                onClick = onOpenTerms,
                modifier = Modifier.testTag("subscription_terms_btn"),
            ) {
                Text(stringResource(R.string.settings_terms_of_service), style = MaterialTheme.typography.labelMedium)
            }
            TextButton(
                onClick = onOpenPrivacy,
                modifier = Modifier.testTag("subscription_privacy_btn"),
            ) {
                Text(stringResource(R.string.settings_privacy_policy), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
