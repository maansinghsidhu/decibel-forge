package io.appfactory.decibelforge.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.appfactory.decibelforge.R
import io.appfactory.decibelforge.platform.DistributionInfo

@Composable
fun LegalDocumentDialog(type: LegalDocType, onDismiss: () -> Unit) {
    val body =
        when (type) {
            LegalDocType.PRIVACY -> buildPrivacyPolicyCopy()
            LegalDocType.TERMS -> buildTermsCopy()
            LegalDocType.LICENSES -> buildLicensesCopy()
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(type.titleRes), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                body.forEach { paragraph ->
                    Text(text = paragraph, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@Composable
private fun buildPrivacyPolicyCopy(): List<String> = listOf(
    stringResource(R.string.legal_privacy_p1),
    stringResource(R.string.legal_privacy_p2),
    stringResource(if (DistributionInfo.IS_FOSS) R.string.legal_privacy_foss else R.string.legal_privacy_play),
    stringResource(R.string.legal_privacy_p4),
)

@Composable
private fun buildTermsCopy(): List<String> = listOf(
    stringResource(R.string.legal_terms_p1),
    stringResource(R.string.legal_terms_p2),
    stringResource(if (DistributionInfo.IS_FOSS) R.string.legal_terms_foss else R.string.legal_terms_play),
)

@Composable
private fun buildLicensesCopy(): List<String> = listOf(
    stringResource(R.string.legal_licenses_1),
    stringResource(R.string.legal_licenses_2),
    stringResource(R.string.legal_licenses_3),
    stringResource(R.string.legal_licenses_4),
    stringResource(R.string.legal_licenses_5),
)
