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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.decibelforge.R
import io.appfactory.decibelforge.domain.engine.AcousticReferenceCatalog
import io.appfactory.decibelforge.domain.model.ProFeatureGate
import io.appfactory.decibelforge.domain.model.RoomDimensionsMeters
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
                    text = stringResource(R.string.room_header_title),
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.room_header_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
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
        Text(stringResource(R.string.room_dimensions_header), style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = state.lengthInput,
                onValueChange = { onDimensionChange(it, null, null) },
                label = {
                    Text(stringResource(R.string.room_dim_length), maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("room_length_input"),
            )
            OutlinedTextField(
                value = state.widthInput,
                onValueChange = { onDimensionChange(null, it, null) },
                label = {
                    Text(stringResource(R.string.room_dim_width), maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("room_width_input"),
            )
            OutlinedTextField(
                value = state.heightInput,
                onValueChange = { onDimensionChange(null, null, it) },
                label = {
                    Text(stringResource(R.string.room_dim_height), maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("room_height_input"),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        RoomPresetRow(dimensions = state.dimensions, onPreset = onPreset)
    }
}

private data class RoomPreset(
    val tag: String,
    val labelRes: Int,
    val lengthM: Float,
    val widthM: Float,
    val heightM: Float,
)

private val ROOM_PRESETS =
    listOf(
        RoomPreset("room_preset_booth", R.string.room_preset_booth, 2.4f, 2.0f, 2.3f),
        RoomPreset("room_preset_studio", R.string.room_preset_studio, 4.8f, 3.6f, 2.7f),
        RoomPreset("room_preset_living", R.string.room_preset_living, 6.0f, 4.5f, 2.9f),
    )

private fun matchesPreset(dims: RoomDimensionsMeters, preset: RoomPreset): Boolean =
    kotlin.math.abs(dims.lengthM - preset.lengthM) < 0.05f &&
        kotlin.math.abs(dims.widthM - preset.widthM) < 0.05f &&
        kotlin.math.abs(dims.heightM - preset.heightM) < 0.05f

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomPresetRow(dimensions: RoomDimensionsMeters, onPreset: (Float, Float, Float) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ROOM_PRESETS.forEach { preset ->
            FilterChip(
                selected = matchesPreset(dimensions, preset),
                onClick = { onPreset(preset.lengthM, preset.widthM, preset.heightM) },
                label = { Text(stringResource(preset.labelRes), maxLines = 1) },
                modifier = Modifier.testTag(preset.tag),
            )
        }
    }
}

@Composable
private fun ProLockedRoomCard(previewModes: List<StandingWaveMode>, onOpenSettings: () -> Unit) {
    val lengthLabel = stringResource(R.string.room_axis_length)
    val widthLabel = stringResource(R.string.room_axis_width)
    val heightLabel = stringResource(R.string.room_axis_height)
    InstrumentCard(borderColor = MaterialTheme.colorScheme.primary) {
        Text(stringResource(ProFeatureGate.RT60_ACOUSTICS.titleRes), style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(ProFeatureGate.RT60_ACOUSTICS.summaryRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        val top3 =
            previewModes.take(3).joinToString(" • ") { mode ->
                val localizedAxis =
                    when (mode.axis) {
                        "Length" -> lengthLabel
                        "Width" -> widthLabel
                        "Height" -> heightLabel
                        else -> mode.axis
                    }
                val axisInitial = localizedAxis.firstOrNull() ?: mode.axis.firstOrNull() ?: "?"
                String.format(Locale.US, "%s1 %.1f Hz", axisInitial, mode.frequencyHz)
            }
        Text(
            text = stringResource(R.string.room_preview_modes, top3),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.testTag("room_preview_modes_text"),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onOpenSettings,
            modifier = Modifier.fillMaxWidth().testTag("room_pro_unlock_btn"),
        ) {
            Text(stringResource(R.string.pro_dialog_view_plans), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        Text(stringResource(R.string.room_rt60_header), style = MaterialTheme.typography.labelMedium)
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
                Text(
                    stringResource(if (isCapturing) R.string.room_analyzing else R.string.room_clap_impulse_test),
                )
            }
            OutlinedButton(
                onClick = onRunLive,
                enabled = !isCapturing,
                modifier = Modifier.weight(1f).testTag("run_live_clap_btn"),
            ) {
                Text(stringResource(R.string.room_live_mic_capture))
            }
        }

        if (result != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BezelMetricCell(
                    label = stringResource(R.string.room_metric_rt60),
                    value = stringResource(R.string.room_metric_sec_format, result.rt60Seconds),
                    modifier = Modifier.weight(1f).testTag("rt60_result_readout"),
                    valueColor = MaterialTheme.colorScheme.primary,
                )
                BezelMetricCell(
                    label = stringResource(R.string.room_metric_t20),
                    value = stringResource(R.string.room_metric_sec_format, result.t20Seconds),
                    modifier = Modifier.weight(1f),
                )
                BezelMetricCell(
                    label = stringResource(R.string.room_metric_r2),
                    value = String.format(Locale.US, "%.2f", result.regressionR2),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = localizedRoomCharacter(result),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.testTag("room_character_label"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Rt60DecayChart(decayPointsDb = result.decayCurvePointsDb)
        }
    }
}

@Composable
private fun StandingWaveTableCard(modes: List<StandingWaveMode>) {
    InstrumentCard {
        Text(stringResource(R.string.room_standing_waves_header), style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(6.dp))
        modes.take(9).forEach { mode ->
            val matchText =
                mode.matchedMeasuredPeakHz?.let { peak ->
                    val prom = mode.prominenceDb ?: 0f
                    stringResource(R.string.room_mode_matched, peak, prom)
                } ?: stringResource(R.string.room_mode_calculated)
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(
                    text = stringResource(R.string.room_mode_title, localizedAxisLabel(mode.axis), mode.order),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.room_mode_subtitle, mode.frequencyHz, matchText),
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
        Text(stringResource(R.string.room_benchmarks_header), style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(6.dp))
        AcousticReferenceCatalog.roomTargetBenchmarks.forEach { b ->
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    text =
                    stringResource(
                        R.string.room_benchmark_title,
                        stringResource(AcousticReferenceCatalog.benchmarkRoomTypeRes(b.roomType)),
                        b.minRt60Sec,
                        b.maxRt60Sec,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = stringResource(AcousticReferenceCatalog.benchmarkAdviceRes(b.roomType)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun localizedAxisLabel(axis: String): String = when (axis) {
    "Length" -> stringResource(R.string.room_axis_length)
    "Width" -> stringResource(R.string.room_axis_width)
    "Height" -> stringResource(R.string.room_axis_height)
    else -> axis
}

@Composable
private fun localizedRoomCharacter(result: Rt60DecayResult): String {
    if (result.rt60Seconds <= 0f) {
        return stringResource(R.string.room_char_insufficient)
    }
    return when {
        result.rt60Seconds < 0.25f -> stringResource(R.string.room_char_dry)
        result.rt60Seconds < 0.45f -> stringResource(R.string.room_char_controlled)
        result.rt60Seconds < 0.70f -> stringResource(R.string.room_char_balanced)
        result.rt60Seconds < 1.10f -> stringResource(R.string.room_char_live)
        else -> stringResource(R.string.room_char_reverberant)
    }
}
