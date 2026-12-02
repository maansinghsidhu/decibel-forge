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
import androidx.compose.ui.unit.dp
import io.appfactory.decibelforge.platform.DistributionInfo

enum class LegalDocType(val title: String) {
    PRIVACY("Privacy Policy"),
    TERMS("Terms of Service"),
    LICENSES("Open-Source Licenses"),
}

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
        title = { Text(type.title, style = MaterialTheme.typography.titleLarge) },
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
                Text("Close")
            }
        },
    )
}

private fun buildPrivacyPolicyCopy(): List<String> = listOf(
    "DecibelForge is designed around strict acoustic privacy. Microphone audio buffers are processed in memory " +
        "for real-time SPL, FFT spectrum, and RT60 measurements, and raw audio is never recorded or stored.",
    "Local Storage: Logged sessions store only scalar acoustic telemetry (LAeq, LMax, LMin, L90, exceedance " +
        "timestamps, and dominant frequency bands) along with your calibration preferences in local storage.",
    if (DistributionInfo.IS_FOSS) {
        "FOSS Edition: This build declares zero INTERNET permissions, zero analytics SDKs, and zero cloud accounts."
    } else {
        "Google Play Edition (Optional Cloud Sync): Account sign-in is completely optional. If you choose to sign " +
            "in with Google or Email/Password, only saved session summaries and preferences are backed up to your " +
            "private user path inside DecibelForge's isolated Firestore database."
    },
    "Account Deletion: Signed-in users can permanently delete their cloud account and all synced cloud backups at " +
        "any time from Settings -> Account -> Delete Account.",
)

private fun buildTermsCopy(): List<String> = listOf(
    "DecibelForge is licensed under the Apache License 2.0 and provides acoustic estimation tools for educational, " +
        "studio setup, and informational sound monitoring.",
    "Measurement Accuracy: Smartphone MEMS microphones vary by manufacturer and hardware aging. Always calibrate " +
        "against a Class 1/Class 2 external 94 dB SPL acoustic calibrator before relying on readings for regulatory " +
        "or occupational compliance.",
    if (DistributionInfo.IS_FOSS) {
        "Open-Source Distribution: All features in the FOSS build operate strictly offline on your device."
    } else {
        "Subscriptions & Pro Toolkit: Pro features unlock long-duration session logging, RT60 clap-decay analysis, " +
            "custom threshold alerts, and SHA-256 signed report exports, managed through Google Play."
    },
)

private fun buildLicensesCopy(): List<String> = listOf(
    "DecibelForge — Apache License 2.0",
    "Jetpack Compose, Material 3, Room, DataStore, Glance, Navigation & Lifecycle — Apache License 2.0",
    "Kotlin Coroutines & Kotlinx Serialization — Apache License 2.0",
    "AndroidX Credentials & Google Identity (Play edition only) — Apache License 2.0",
    "Firebase Auth & Cloud Firestore Android SDK (Play edition only) — Apache License 2.0",
)
