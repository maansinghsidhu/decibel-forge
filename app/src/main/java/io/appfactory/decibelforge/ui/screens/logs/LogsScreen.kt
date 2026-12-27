package io.appfactory.decibelforge.ui.screens.logs

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.decibelforge.R
import io.appfactory.decibelforge.domain.model.AcousticSession
import io.appfactory.decibelforge.domain.model.AcousticSessionDetail
import io.appfactory.decibelforge.domain.model.ProFeatureGate
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.ui.components.BezelMetricCell
import io.appfactory.decibelforge.ui.components.InstrumentCard
import io.appfactory.decibelforge.ui.components.ProPreviewPromptDialog
import io.appfactory.decibelforge.ui.components.SessionTimelineChart
import io.appfactory.decibelforge.ui.components.TierBadgePill
import java.util.Locale

@Composable
fun LogsScreen(viewModel: LogsViewModel, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    if (state.showProExportPrompt) {
        ProPreviewPromptDialog(
            featureTitle = stringResource(ProFeatureGate.SIGNED_REPORT_EXPORT.titleRes),
            featureSummary = stringResource(ProFeatureGate.SIGNED_REPORT_EXPORT.summaryRes),
            onOpenSettings = onOpenSettings,
            onDismiss = viewModel::dismissPrompts,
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
        LogsHeader(tier = state.tier)

        if (!state.statusMessage.isNullOrBlank() && state.lastExport == null) {
            Text(
                text = state.statusMessage.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.testTag("logs_status_banner"),
            )
        }

        if (state.sessions.isEmpty()) {
            InstrumentCard(modifier = Modifier.testTag("logs_empty_state")) {
                Text(
                    text = stringResource(R.string.logs_empty_state),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else {
            state.sessions.forEachIndexed { idx, session ->
                SessionSummaryRow(
                    session = session,
                    selected = session.id == state.selectedDetail?.session?.id,
                    onClick = { viewModel.selectSession(session.id) },
                    modifier = Modifier.testTag("session_card_$idx"),
                )
            }
        }

        state.selectedDetail?.let { detail ->
            SessionDetailCard(
                detail = detail,
                tier = state.tier,
                lastExport = state.lastExport,
                onExport = viewModel::exportSelectedSession,
                onDelete = { viewModel.deleteSession(detail.session.id) },
                onShareArtifact = { artifact ->
                    val intent =
                        Intent(Intent.ACTION_SEND).apply {
                            type = artifact.format.mimeType
                            putExtra(Intent.EXTRA_STREAM, artifact.shareUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    runCatching {
                        context.startActivity(
                            Intent.createChooser(
                                intent,
                                context.getString(R.string.logs_share_chooser, artifact.fileName),
                            ),
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun LogsHeader(tier: AppTier) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = stringResource(R.string.logs_header_title),
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.logs_header_subtitle),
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
private fun SessionSummaryRow(
    session: AcousticSession,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color =
        if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border =
        BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                    stringResource(
                        R.string.logs_row_meta,
                        session.locationLabel,
                        session.durationSeconds,
                        session.exceedanceCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = String.format(Locale.US, "%.1f %s", session.leqDb, session.weighting.unitLabel),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.logs_row_peak, session.lMaxDb),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun SessionDetailCard(
    detail: AcousticSessionDetail,
    tier: AppTier,
    lastExport: ExportedArtifact?,
    onExport: (ExportFormat) -> Unit,
    onDelete: () -> Unit,
    onShareArtifact: (ExportedArtifact) -> Unit,
) {
    val s = detail.session
    val calStr = String.format(Locale.US, "%+.1f", s.calibrationOffsetDb)
    InstrumentCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(s.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = onDelete, modifier = Modifier.testTag("delete_session_btn")) {
                Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
            }
        }
        Text(
            text =
            stringResource(
                R.string.logs_detail_meta,
                s.weighting.unitLabel,
                stringResource(s.timeWeighting.labelRes),
                calStr,
                s.thresholdDb,
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))
        SessionTimelineChart(samples = detail.samples, thresholdDb = s.thresholdDb)
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BezelMetricCell(
                stringResource(R.string.logs_metric_leq),
                String.format(Locale.US, "%.1f", s.leqDb),
                Modifier.weight(1f),
            )
            BezelMetricCell(
                stringResource(R.string.meter_metric_lmax),
                String.format(Locale.US, "%.1f", s.lMaxDb),
                Modifier.weight(1f),
            )
            BezelMetricCell(
                stringResource(R.string.meter_metric_l90),
                String.format(Locale.US, "%.1f", s.l90Db),
                Modifier.weight(1f),
            )
            BezelMetricCell(
                stringResource(R.string.logs_metric_alerts),
                s.exceedanceCount.toString(),
                Modifier.weight(1f),
            )
        }
        if (detail.incidents.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(stringResource(R.string.logs_incident_markers), style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            detail.incidents.forEach { inc ->
                Text(
                    text =
                    stringResource(
                        R.string.logs_incident_row,
                        inc.offsetSeconds,
                        inc.peakDb,
                        inc.dominantFrequencyHz,
                        inc.label,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        SessionExportSection(
            tier = tier,
            lastExport = lastExport,
            onExport = onExport,
            onShareArtifact = onShareArtifact,
        )
    }
}

@Composable
private fun SessionExportSection(
    tier: AppTier,
    lastExport: ExportedArtifact?,
    onExport: (ExportFormat) -> Unit,
    onShareArtifact: (ExportedArtifact) -> Unit,
) {
    Text(
        text =
        stringResource(
            if (tier == AppTier.PRO) R.string.logs_export_header else R.string.logs_export_header_pro,
        ),
        style = MaterialTheme.typography.labelMedium,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = { onExport(ExportFormat.CSV) },
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            modifier = Modifier.weight(1f).testTag("export_csv_btn"),
        ) {
            Text(
                stringResource(R.string.logs_export_csv),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = { onExport(ExportFormat.JSON) },
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            modifier = Modifier.weight(1f).testTag("export_json_btn"),
        ) {
            Text(
                stringResource(R.string.logs_export_json),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Button(
            onClick = { onExport(ExportFormat.PDF) },
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            modifier = Modifier.weight(1f).testTag("export_pdf_btn"),
        ) {
            Text(
                stringResource(R.string.logs_export_pdf),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    if (lastExport != null) {
        Spacer(modifier = Modifier.height(8.dp))
        ExportVerifiedBadgeCard(lastExport = lastExport, onShareArtifact = onShareArtifact)
    }
}

@Composable
private fun ExportVerifiedBadgeCard(
    lastExport: ExportedArtifact,
    onShareArtifact: (ExportedArtifact) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = Modifier.fillMaxWidth().testTag("export_sha256_badge"),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.logs_export_verified, lastExport.fileName),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                    text = stringResource(R.string.logs_export_sha256, lastExport.sha256Signature.take(18)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
            TextButton(
                onClick = { onShareArtifact(lastExport) },
                modifier = Modifier.testTag("export_share_btn"),
            ) {
                Text(stringResource(R.string.action_share))
            }
        }
    }
}
