package io.appfactory.decibelforge.ui.screens.meter

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.decibelforge.R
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
    val onToggleLogging = rememberLoggingToggleHandler(state = state, onToggle = viewModel::toggleLogging)

    LaunchedEffect(state.monitor.snapshot.isThresholdExceeded, state.preferences.thresholdHapticsEnabled) {
        if (state.monitor.snapshot.isThresholdExceeded && state.preferences.thresholdHapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    if (state.showProPrompt) {
        ProPreviewPromptDialog(
            featureTitle = stringResource(ProFeatureGate.SESSION_LOGGING.titleRes),
            featureSummary = stringResource(ProFeatureGate.SESSION_LOGGING.summaryRes),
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
            onToggleLogging = onToggleLogging,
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
private fun rememberLoggingToggleHandler(state: MeterUiState, onToggle: () -> Unit): () -> Unit {
    val context = LocalContext.current
    var askedNotificationPermission by rememberSaveable { mutableStateOf(false) }
    val notificationLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            onToggle()
        }
    return {
        val hasNotificationPermission =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
        val shouldRequestNotification =
            !state.monitor.isLogging &&
                state.tier == AppTier.PRO &&
                !askedNotificationPermission &&
                !hasNotificationPermission
        if (shouldRequestNotification) {
            askedNotificationPermission = true
            runCatching {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }.onFailure {
                onToggle()
            }
        } else {
            onToggle()
        }
    }
}

@Composable
private fun MeterTopHeader(state: MeterUiState, onToggleSource: () -> Unit) {
    val sourceLabel = stringResource(state.monitor.snapshot.sourceMode.labelRes).uppercase(Locale.getDefault())
    val calOffsetText = String.format(Locale.US, "%+.1f", state.preferences.calibrationOffsetDb)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.meter_header_subtitle, calOffsetText, sourceLabel),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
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
                        text = stringResource(state.monitor.snapshot.sourceMode.shortChipRes),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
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
                text = stringResource(R.string.meter_mic_off_banner),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            OutlinedButton(
                onClick = onRequestPermission,
                modifier = Modifier.testTag("grant_mic_btn"),
            ) {
                Text(
                    stringResource(R.string.meter_enable_mic),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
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
            timeWeightingLabel = stringResource(state.preferences.timeWeighting.labelRes),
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
                    label = {
                        Text(
                            text = stringResource(tw.shortNameRes),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier.testTag("time_weighting_${tw.name}"),
                )
            }
            TextButton(
                onClick = onResetStats,
                modifier = Modifier.testTag("reset_stats_btn"),
            ) {
                Text(
                    stringResource(R.string.meter_reset_stats),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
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
            label = stringResource(R.string.meter_metric_leq, unit.removePrefix("dB")),
            value = String.format(Locale.US, "%.1f", snap.leqDb),
            modifier = Modifier.weight(1f),
            valueColor = MaterialTheme.colorScheme.primary,
        )
        BezelMetricCell(
            label = stringResource(R.string.meter_metric_lmax),
            value = String.format(Locale.US, "%.1f", snap.lMaxDb),
            modifier = Modifier.weight(1f),
            valueColor = MaterialTheme.colorScheme.secondary,
        )
        BezelMetricCell(
            label = stringResource(R.string.meter_metric_lmin),
            value = String.format(Locale.US, "%.1f", snap.lMinDb),
            modifier = Modifier.weight(1f),
        )
        BezelMetricCell(
            label = stringResource(R.string.meter_metric_l90),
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
                        isLogging ->
                            stringResource(R.string.meter_stop_and_save_elapsed, state.monitor.loggingElapsedSec)
                        isPro -> stringResource(R.string.meter_log_session)
                        else -> stringResource(R.string.meter_log_session_pro)
                    }
                Text(text, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onOpenRta,
                modifier = Modifier.testTag("meter_open_rta_btn"),
            ) {
                Text(stringResource(R.string.meter_open_rta), style = MaterialTheme.typography.labelLarge)
            }
        }
        val status = state.monitor.statusNotice
        if (isLogging) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text =
                stringResource(
                    R.string.meter_recording_timeline,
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
                modifier = Modifier.testTag("meter_status_notice"),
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
    val guidanceText =
        when {
            exposure.nioshMaxMinutes.isInfinite() -> stringResource(R.string.exposure_guidance_safe)
            exposure.nioshMaxMinutes >= 60.0 ->
                stringResource(R.string.exposure_guidance_hours, exposure.nioshMaxMinutes / 60.0)
            exposure.nioshMaxMinutes >= 1.0 ->
                stringResource(R.string.exposure_guidance_minutes, exposure.nioshMaxMinutes)
            else ->
                stringResource(
                    R.string.exposure_guidance_seconds,
                    (exposure.nioshMaxMinutes * 60.0).coerceAtLeast(1.0),
                )
        }

    InstrumentCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.meter_exposure_header), style = MaterialTheme.typography.labelMedium)
            Text(
                text = stringResource(exposure.riskLevel.labelRes).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = guidanceText, style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text =
                stringResource(
                    R.string.meter_peak_dose_rate,
                    snapshot.peakFrequencyHz,
                    exposure.nioshDosePercentPerHour,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            TextButton(
                onClick = onToggleExpand,
                modifier = Modifier.testTag("toggle_reference_scale_btn"),
            ) {
                Text(
                    stringResource(if (expanded) R.string.meter_hide_scale else R.string.meter_show_scale),
                    maxLines = 1,
                )
            }
        }
        if (expanded) {
            Spacer(modifier = Modifier.height(6.dp))
            ExposureReferenceScaleList()
        }
    }
}

@Composable
private fun ExposureReferenceScaleList() {
    Column(modifier = Modifier.fillMaxWidth().testTag("exposure_reference_scale_list")) {
        AcousticReferenceCatalog.splReferenceScale.forEach { anchor ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text =
                    stringResource(
                        R.string.meter_scale_entry_format,
                        anchor.dbA,
                        stringResource(AcousticReferenceCatalog.anchorTitleRes(anchor.dbA)),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Text(
                    text = stringResource(AcousticReferenceCatalog.anchorExposureNoteRes(anchor.dbA)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
