package io.appfactory.decibelforge.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.decibelforge.domain.model.AppThemeMode
import io.appfactory.decibelforge.domain.model.ProFeatureGate
import io.appfactory.decibelforge.domain.model.UserPreferences
import io.appfactory.decibelforge.platform.AccountState
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.platform.DistributionInfo
import io.appfactory.decibelforge.ui.components.InstrumentCard
import io.appfactory.decibelforge.ui.components.TierBadgePill
import java.util.Locale

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val activity = LocalContext.current as? Activity

    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("INSTRUMENT SETUP", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Calibration, entitlements & theme",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TierBadgePill(tier = state.tier)
        }

        ProPreviewCard(
            state = state,
            onTogglePro = { enabled ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.setProPreviewEnabled(enabled)
            },
        )

        ThresholdAlertCard(
            state = state,
            onThresholdChange = { viewModel.setThresholdAlertDb(it) },
            onToggleHaptics = { viewModel.updateAppearance(thresholdHapticsEnabled = it) },
        )

        AppearanceCard(
            state = state,
            onThemeSelected = { viewModel.updateAppearance(themeMode = it) },
            onDynamicColorChange = { viewModel.updateAppearance(dynamicColorEnabled = it) },
            onPeakHoldChange = { viewModel.updateAppearance(peakHoldEnabled = it) },
        )

        PrivacyAndAccountCard(
            state = state,
            onToggleAccount = { viewModel.toggleAccountSignIn(activity) },
        )
    }
}

@Composable
private fun ProPreviewCard(state: SettingsUiState, onTogglePro: (Boolean) -> Unit) {
    val isPro = state.tier == AppTier.PRO
    InstrumentCard(
        borderColor =
        if (isPro) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("FREE <-> PRO PREVIEW", style = MaterialTheme.typography.labelMedium)
                Text(
                    text = if (isPro) "Pro Preview Unlocked" else "Free Tier Active",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.testTag("tier_status_label"),
                )
                Text(
                    text = "Source: ${state.entitlementSource.name} • Billing live: ${state.isBillingLive}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = isPro,
                onCheckedChange = onTogglePro,
                modifier = Modifier.testTag("pro_preview_switch"),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        ProFeatureGate.entries.forEach { gate ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = gate.title,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Text(
                    text = if (isPro) "ACTIVE" else "PRO",
                    style = MaterialTheme.typography.labelSmall,
                    color =
                    if (isPro) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
        }
    }
}

@Composable
private fun ThresholdAlertCard(
    state: SettingsUiState,
    onThresholdChange: (Float) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
) {
    val threshold = state.preferences.thresholdAlertDb
    InstrumentCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("THRESHOLD ALERT TRIGGER", style = MaterialTheme.typography.labelMedium)
                Text(
                    text = "Logs exceedances & haptic warning above limit",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = String.format(Locale.US, "%.0f dB", threshold),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("threshold_readout"),
            )
        }

        Slider(
            value = threshold,
            onValueChange = { onThresholdChange(kotlin.math.round(it)) },
            valueRange = UserPreferences.MIN_THRESHOLD_DB..UserPreferences.MAX_THRESHOLD_DB,
            modifier = Modifier.fillMaxWidth().testTag("threshold_slider"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onThresholdChange(threshold - 5f) },
                    modifier = Modifier.testTag("threshold_minus_btn"),
                ) {
                    Text("-5 dB")
                }
                OutlinedButton(
                    onClick = { onThresholdChange(threshold + 5f) },
                    modifier = Modifier.testTag("threshold_plus_btn"),
                ) {
                    Text("+5 dB")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Haptics", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Switch(
                    checked = state.preferences.thresholdHapticsEnabled,
                    onCheckedChange = onToggleHaptics,
                )
            }
        }
    }
}

@Composable
private fun AppearanceCard(
    state: SettingsUiState,
    onThemeSelected: (AppThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onPeakHoldChange: (Boolean) -> Unit,
) {
    InstrumentCard {
        Text("INSTRUMENT DISPLAY", style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.preferences.themeMode == mode,
                    onClick = { onThemeSelected(mode) },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("theme_${mode.name}"),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Material You Dynamic Color", style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = state.preferences.dynamicColorEnabled,
                onCheckedChange = onDynamicColorChange,
                modifier = Modifier.testTag("dynamic_color_switch"),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("RTA Spectrum Peak-Hold Markers", style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = state.preferences.peakHoldEnabled,
                onCheckedChange = onPeakHoldChange,
            )
        }
    }
}

@Composable
private fun PrivacyAndAccountCard(state: SettingsUiState, onToggleAccount: () -> Unit) {
    val account = state.accountState
    InstrumentCard {
        Text("PRIVACY & DISTRIBUTION", style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text("Channel: ${DistributionInfo.CHANNEL}", style = MaterialTheme.typography.bodyMedium)
        Text(
            text = "100% offline • No INTERNET permission • No raw audio saved",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.tertiary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val statusText =
                when (account) {
                    AccountState.SignedOut -> "Local Offline Mode"
                    is AccountState.SignedIn -> "${account.displayName} (${account.provider})"
                }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            OutlinedButton(
                onClick = onToggleAccount,
                modifier = Modifier.testTag("account_auth_btn"),
            ) {
                Text(if (account is AccountState.SignedIn) "Sign Out" else "Profile")
            }
        }
    }
}
