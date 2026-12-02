package io.appfactory.decibelforge.ui.screens.meter

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.decibelforge.domain.engine.AcousticReferenceCatalog
import io.appfactory.decibelforge.domain.model.AcousticSnapshot
import io.appfactory.decibelforge.domain.model.ExposureRiskLevel
import io.appfactory.decibelforge.domain.model.FrequencyWeighting
import io.appfactory.decibelforge.domain.model.ProFeatureGate
import io.appfactory.decibelforge.domain.model.SignalSourceMode
import io.appfactory.decibelforge.domain.model.TimeWeighting
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.ui.components.AnalogVuGauge
import io.appfactory.decibelforge.ui.components.BezelMetricCell
import io.appfactory.decibelforge.ui.components.InstrumentCard
import io.appfactory.decibelforge.ui.components.OscilloscopeWaveformCanvas
import io.appfactory.decibelforge.ui.components.ProPreviewPromptDialog
import io.appfactory.decibelforge.ui.components.TierBadgePill
import java.util.Locale

@Composable
fun MeterScreen(
    viewModel: MeterViewModel,
    onOpenSettings: () -> Unit,
    onOpenRta: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    var showReferenceScale by remember { mutableStateOf(false) }

    val micPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.onMicPermissionUpdated()
        }

    LaunchedEffect(state.monitor.snapshot.isThresholdExceeded, state.preferences.thresholdHapticsEnabled) {
        if (state.monitor.snapshot.isThresholdExceeded && state.preferences.thresholdHapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    if (state.showProPrompt) {
        ProPreviewPromptDialog(
            featureTitle = ProFeatureGate.SESSION_LOGGING.title,
            featureSummary = ProFeatureGate.SESSION_LOGGING.summary,
            onOpenSettings = onOpenSettings,
            onDismiss = viewModel::dismissProPrompt,
        )
    }

    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MeterTopHeader(
            state = state,
            onToggleSource = {
                val next =
                    if (state.preferences.signalSourceMode == SignalSourceMode.MICROPHONE) {
                        SignalSourceMode.SIMULATED
                    } else {
                        SignalSourceMode.MICROPHONE
                    }
                viewModel.setSourceAndProfile(next)
            },
        )

        if (state.preferences.signalSourceMode == SignalSourceMode.MICROPHONE &&
            !state.monitor.hasMicPermission
        ) {
            MicPermissionNoticeBanner(
                onRequestPermission = {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
            )
        }

        MeterDialCard(
            state = state,
            onWeightingChange = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.setWeighting(it)
            },
            onTimeWeightingChange = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.setTimeWeighting(it)
            },
            onResetStats = { viewModel.resetMeter(peaksOnly = false) },
        )

        LoggingActionRow(
            state = state,
            onToggleLogging = { viewModel.toggleLogging() },
            onOpenRta = onOpenRta,
        )

        SafeExposureCard(
            snapshot = state.monitor.snapshot,
            expanded = showReferenceScale,
            onToggleExpand = { showReferenceScale = !showReferenceScale },
        )
    }
}

@Composable
private fun MeterTopHeader(state: MeterUiState, onToggleSource: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = "DecibelForge",
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                String.format(
                    Locale.US,
                    "CAL %+.1f dB • %s",
                    state.preferences.calibrationOffsetDb,
                    state.monitor.snapshot.sourceMode.label.uppercase(Locale.US),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = state.monitor.snapshot.sourceMode == SignalSourceMode.SIMULATED,
                onClick = onToggleSource,
                label = {
                    Text(
                        text =
                        if (state.monitor.snapshot.sourceMode == SignalSourceMode.SIMULATED) {
                            "LAB"
                        } else {
                            "MIC"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                },
                modifier = Modifier.testTag("quick_source_toggle"),
            )
            TierBadgePill(tier = state.tier)
        }
    }
}

@Composable
private fun MicPermissionNoticeBanner(onRequestPermission: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Mic off — running calibrated Lab Signal Gen fallback.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            OutlinedButton(
                onClick = onRequestPermission,
                modifier = Modifier.testTag("grant_mic_btn"),
            ) {
                Text("Enable Mic", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MeterDialCard(
    state: MeterUiState,
    onWeightingChange: (FrequencyWeighting) -> Unit,
    onTimeWeightingChange: (TimeWeighting) -> Unit,
    onResetStats: () -> Unit,
) {
    val snap = state.monitor.snapshot
    InstrumentCard {
        AnalogVuGauge(
            currentDb = snap.weightedDb,
            lMaxDb = snap.lMaxDb,
            thresholdDb = state.preferences.thresholdAlertDb,
            unitLabel = state.preferences.weighting.unitLabel,
            timeWeightingLabel = state.preferences.timeWeighting.label,
            isThresholdExceeded = snap.isThresholdExceeded,
        )

        Spacer(modifier = Modifier.height(6.dp))
        OscilloscopeWaveformCanvas(
            samples = snap.waveformSamples,
            isAlerting = snap.isThresholdExceeded,
        )

        Spacer(modifier = Modifier.height(12.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            FrequencyWeighting.entries.forEachIndexed { idx, w ->
                SegmentedButton(
                    selected = state.preferences.weighting == w,
                    onClick = { onWeightingChange(w) },
                    shape = SegmentedButtonDefaults.itemShape(idx, FrequencyWeighting.entries.size),
                    icon = {},
                    modifier = Modifier.testTag("weighting_${w.name}"),
                ) {
                    Text(w.unitLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TimeWeighting.entries.forEach { tw ->
                FilterChip(
                    selected = state.preferences.timeWeighting == tw,
                    onClick = { onTimeWeightingChange(tw) },
                    label = { Text(tw.name, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    modifier = Modifier.testTag("time_weighting_${tw.name}"),
                )
            }
            TextButton(
                onClick = onResetStats,
                modifier = Modifier.testTag("reset_stats_btn"),
            ) {
                Text("Reset Stats", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        MetricsGridRow(snap = snap, unit = state.preferences.weighting.unitLabel)
    }
}

@Composable
private fun MetricsGridRow(snap: AcousticSnapshot, unit: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BezelMetricCell(
            label = "L${unit.removePrefix("dB")}EQ",
            value = String.format(Locale.US, "%.1f", snap.leqDb),
            modifier = Modifier.weight(1f),
            valueColor = MaterialTheme.colorScheme.primary,
        )
        BezelMetricCell(
            label = "LMAX",
            value = String.format(Locale.US, "%.1f", snap.lMaxDb),
            modifier = Modifier.weight(1f),
            valueColor = MaterialTheme.colorScheme.secondary,
        )
        BezelMetricCell(
            label = "LMIN",
            value = String.format(Locale.US, "%.1f", snap.lMinDb),
            modifier = Modifier.weight(1f),
        )
        BezelMetricCell(
            label = "L90",
            value = String.format(Locale.US, "%.1f", snap.l90Db),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LoggingActionRow(state: MeterUiState, onToggleLogging: () -> Unit, onOpenRta: () -> Unit) {
    val isLogging = state.monitor.isLogging
    val isPro = state.tier == AppTier.PRO
    InstrumentCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onToggleLogging,
                colors =
                if (isLogging) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier.weight(1f).testTag("toggle_logging_btn"),
            ) {
                val text =
                    when {
                        isLogging -> "Stop & Save (${state.monitor.loggingElapsedSec}s)"
                        isPro -> "Log Session"
                        else -> "Log Session (Pro)"
                    }
                Text(text, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onOpenRta,
                modifier = Modifier.testTag("meter_open_rta_btn"),
            ) {
                Text("1/3 RTA", style = MaterialTheme.typography.labelLarge)
            }
        }
        val status = state.monitor.statusNotice
        if (isLogging) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text =
                String.format(
                    Locale.US,
                    "Recording timeline • Alerts > %.0f dB: %d • Zero raw audio stored",
                    state.preferences.thresholdAlertDb,
                    state.monitor.loggingExceedanceCount,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        } else if (!status.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = status,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}

@Composable
private fun SafeExposureCard(snapshot: AcousticSnapshot, expanded: Boolean, onToggleExpand: () -> Unit) {
    val exposure = snapshot.safeExposure
    val badgeColor =
        when (exposure.riskLevel) {
            ExposureRiskLevel.SAFE -> MaterialTheme.colorScheme.tertiary
            ExposureRiskLevel.CAUTION -> MaterialTheme.colorScheme.secondary
            ExposureRiskLevel.HAZARDOUS -> MaterialTheme.colorScheme.primary
            ExposureRiskLevel.CRITICAL -> MaterialTheme.colorScheme.error
        }

    InstrumentCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("OSHA / NIOSH EXPOSURE", style = MaterialTheme.typography.labelMedium)
            Text(
                text = exposure.riskLevel.label.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = exposure.guidanceSummary,
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text =
                String.format(
                    Locale.US,
                    "Peak Band: %.0f Hz • Dose Rate: %.1f%%/hr",
                    snapshot.peakFrequencyHz,
                    exposure.nioshDosePercentPerHour,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            TextButton(onClick = onToggleExpand) {
                Text(if (expanded) "Hide Scale" else "dB Scale", maxLines = 1)
            }
        }
        if (expanded) {
            Spacer(modifier = Modifier.height(6.dp))
            AcousticReferenceCatalog.splReferenceScale.forEach { anchor ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${anchor.dbA} dBA — ${anchor.title}",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    Text(
                        text = anchor.exposureNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
