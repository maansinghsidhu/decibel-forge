package io.appfactory.decibelforge.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.decibelforge.R
import io.appfactory.decibelforge.platform.DistributionInfo

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LegalDocumentDialog(type: LegalDocType, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val privacyUrl = stringResource(R.string.legal_privacy_policy_url)
    val deleteAccountUrl = stringResource(R.string.legal_delete_account_url)
    val body =
        when (type) {
            LegalDocType.PRIVACY -> buildPrivacyPolicyCopy()
            LegalDocType.TERMS -> buildTermsCopy()
            LegalDocType.LICENSES -> buildLicensesCopy()
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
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
                if (type == LegalDocType.PRIVACY) {
                    OutlinedButton(
                        onClick = { openExternalUrl(context, privacyUrl) },
                        modifier = Modifier.fillMaxWidth().testTag("legal_open_privacy_url_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.settings_privacy_policy),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!DistributionInfo.IS_FOSS) {
                        OutlinedButton(
                            onClick = { openExternalUrl(context, deleteAccountUrl) },
                            modifier = Modifier.fillMaxWidth().testTag("legal_open_delete_url_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.settings_delete_account),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("legal_close_btn"),
            ) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

internal fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent =
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        context.startActivity(intent)
    }
}

@Composable
internal fun AccountWebPortalLinks(onOpenPrivacy: () -> Unit, onOpenDeleteAccount: () -> Unit) {
    Spacer(modifier = Modifier.height(4.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextButton(
            onClick = onOpenPrivacy,
            modifier = Modifier.testTag("account_privacy_portal_btn"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.settings_privacy_policy),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(
            onClick = onOpenDeleteAccount,
            modifier = Modifier.testTag("account_delete_portal_btn"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.settings_delete_account),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun buildPrivacyPolicyCopy(): List<String> = buildList {
    add(stringResource(R.string.legal_privacy_p1))
    add(stringResource(R.string.legal_privacy_p2))
    if (DistributionInfo.IS_FOSS) {
        add(stringResource(R.string.legal_privacy_foss))
    } else {
        add(stringResource(R.string.legal_privacy_play))
        add(stringResource(R.string.legal_privacy_p4))
    }
}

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
