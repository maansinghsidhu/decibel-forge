package io.appfactory.decibelforge.ui.screens.room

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.decibelforge.domain.engine.AcousticReferenceCatalog
import io.appfactory.decibelforge.domain.model.ProFeatureGate
import io.appfactory.decibelforge.domain.model.Rt60DecayResult
import io.appfactory.decibelforge.domain.model.StandingWaveMode
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.ui.components.BezelMetricCell
import io.appfactory.decibelforge.ui.components.InstrumentCard
import io.appfactory.decibelforge.ui.components.Rt60DecayChart
import io.appfactory.decibelforge.ui.components.TierBadgePill
import java.util.Locale

@Composable
fun RoomAcousticsScreen(viewModel: RoomAcousticsViewModel, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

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
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "ROOM ACOUSTICS",
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "RT60 clap decay & standing-wave modes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TierBadgePill(tier = state.tier)
        }

        RoomGeometryCard(
            state = state,
            onDimensionChange = viewModel::updateDimension,
            onPreset = viewModel::applyPreset,
        )

        if (state.tier != AppTier.PRO) {
            ProLockedRoomCard(
                previewModes = state.previewModes,
                onOpenSettings = onOpenSettings,
            )
        } else {
            Rt60ActionCard(
                isCapturing = state.isCapturing,
                result = state.result,
                onRunSimulated = { viewModel.runClapDecayAudit(useSimulatedImpulse = true) },
                onRunLive = { viewModel.runClapDecayAudit(useSimulatedImpulse = false) },
            )
            StandingWaveTableCard(
                modes = state.result?.standingWaveModes ?: state.previewModes,
            )
        }

        RoomBenchmarksCard()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomGeometryCard(
    state: RoomAcousticsUiState,
    onDimensionChange: (String?, String?, String?) -> Unit,
    onPreset: (Float, Float, Float) -> Unit,
) {
    InstrumentCard {
        Text("ROOM DIMENSIONS (METERS)", style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = state.lengthInput,
                onValueChange = { onDimensionChange(it, null, null) },
                label = { Text("L (m)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("room_length_input"),
            )
            OutlinedTextField(
                value = state.widthInput,
                onValueChange = { onDimensionChange(null, it, null) },
                label = { Text("W (m)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("room_width_input"),
            )
            OutlinedTextField(
                value = state.heightInput,
                onValueChange = { onDimensionChange(null, null, it) },
                label = { Text("H (m)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("room_height_input"),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = false,
                onClick = { onPreset(2.4f, 2.0f, 2.3f) },
                label = { Text("Vocal Booth", maxLines = 1) },
            )
            FilterChip(
                selected = false,
                onClick = { onPreset(4.8f, 3.6f, 2.7f) },
                label = { Text("Studio", maxLines = 1) },
            )
            FilterChip(
                selected = false,
                onClick = { onPreset(6.0f, 4.5f, 2.9f) },
                label = { Text("Living Room", maxLines = 1) },
            )
        }
    }
}

@Composable
private fun ProLockedRoomCard(previewModes: List<StandingWaveMode>, onOpenSettings: () -> Unit) {
    InstrumentCard(borderColor = MaterialTheme.colorScheme.primary) {
        Text(ProFeatureGate.RT60_ACOUSTICS.title, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = ProFeatureGate.RT60_ACOUSTICS.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        val top3 = previewModes.take(3).joinToString(" • ") {
            String.format(Locale.US, "%s1 %.1f Hz", it.axis.first(), it.frequencyHz)
        }
        Text(
            text = "Preview Axial Fundamentals: $top3",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onOpenSettings,
            modifier = Modifier.fillMaxWidth().testTag("room_pro_unlock_btn"),
        ) {
            Text("View Pro Plans", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Rt60ActionCard(
    isCapturing: Boolean,
    result: Rt60DecayResult?,
    onRunSimulated: () -> Unit,
    onRunLive: () -> Unit,
) {
    InstrumentCard {
        Text("RT60 CLAP-DECAY AUDIT", style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onRunSimulated,
                enabled = !isCapturing,
                modifier = Modifier.weight(1f).testTag("run_rt60_test_btn"),
            ) {
                Text(if (isCapturing) "Analyzing..." else "Clap Impulse Test")
            }
            OutlinedButton(
                onClick = onRunLive,
                enabled = !isCapturing,
                modifier = Modifier.weight(1f).testTag("run_live_clap_btn"),
            ) {
                Text("Live Mic Capture")
            }
        }

        if (result != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BezelMetricCell(
                    label = "RT60",
                    value = String.format(Locale.US, "%.2fs", result.rt60Seconds),
                    modifier = Modifier.weight(1f).testTag("rt60_result_readout"),
                    valueColor = MaterialTheme.colorScheme.primary,
                )
                BezelMetricCell(
                    label = "T20",
                    value = String.format(Locale.US, "%.2fs", result.t20Seconds),
                    modifier = Modifier.weight(1f),
                )
                BezelMetricCell(
                    label = "R² FIT",
                    value = String.format(Locale.US, "%.2f", result.regressionR2),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = result.roomCharacter,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Rt60DecayChart(decayPointsDb = result.decayCurvePointsDb)
        }
    }
}

@Composable
private fun StandingWaveTableCard(modes: List<StandingWaveMode>) {
    InstrumentCard {
        Text("AXIAL STANDING-WAVE MODES", style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(6.dp))
        modes.take(9).forEach { mode ->
            val matchText =
                mode.matchedMeasuredPeakHz?.let { peak ->
                    val prom = mode.prominenceDb ?: 0f
                    String.format(Locale.US, "MATCHED %.0f Hz (+%.1f dB)", peak, prom)
                } ?: "Calculated"
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(
                    text = "${mode.axis} Mode #${mode.order}",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = String.format(Locale.US, "%.1f Hz • %s", mode.frequencyHz, matchText),
                    style = MaterialTheme.typography.labelMedium,
                    color =
                    if (mode.matchedMeasuredPeakHz != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun RoomBenchmarksCard() {
    InstrumentCard {
        Text("TARGET RT60 BENCHMARKS", style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(6.dp))
        AcousticReferenceCatalog.roomTargetBenchmarks.forEach { b ->
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    text =
                    String.format(
                        Locale.US,
                        "%s (%.2fs – %.2fs)",
                        b.roomType,
                        b.minRt60Sec,
                        b.maxRt60Sec,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = b.advice,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
