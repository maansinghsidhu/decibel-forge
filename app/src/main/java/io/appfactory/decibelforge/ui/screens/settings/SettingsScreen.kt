package io.appfactory.decibelforge.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.decibelforge.BuildConfig
import io.appfactory.decibelforge.R
import io.appfactory.decibelforge.domain.model.AppThemeMode
import io.appfactory.decibelforge.domain.model.UserPreferences
import io.appfactory.decibelforge.platform.AccountState
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.platform.DistributionInfo
import io.appfactory.decibelforge.platform.SyncStatus
import io.appfactory.decibelforge.ui.components.InstrumentCard
import io.appfactory.decibelforge.ui.components.TierBadgePill
import io.appfactory.decibelforge.ui.components.findActivity
import java.text.DateFormat
import java.util.Date

private const val REPO_URL = "https://github.com/maansinghsidhu/decibel-forge"

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var deleteStep by rememberSaveable { mutableStateOf(0) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var activeLegalDoc by rememberSaveable { mutableStateOf<LegalDocType?>(null) }
    var developerExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.pendingShareUri) {
        val shareUri = state.pendingShareUri ?: return@LaunchedEffect
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        runCatching {
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.settings_backup_chooser)))
        }
        viewModel.clearTransientState(consumeShare = true)
    }

    LaunchedEffect(state.isAccountBusy, state.reauthRequiredProvider, state.accountState) {
        val deleteFinished = state.reauthRequiredProvider != null || state.accountState is AccountState.SignedOut
        if (deleteStep == 2 && !state.isAccountBusy && deleteFinished) {
            deleteStep = 0
        }
    }

    SettingsDialogsHost(
        state = state,
        showLogoutDialog = showLogoutDialog,
        deleteStep = deleteStep,
        showClearCacheDialog = showClearCacheDialog,
        showLanguageDialog = showLanguageDialog,
        activeLegalDoc = activeLegalDoc,
        onDismissLogout = { showLogoutDialog = false },
        onConfirmLogout = {
            showLogoutDialog = false
            viewModel.signOut()
        },
        onDismissDelete = { deleteStep = 0 },
        onContinueDeleteStep1 = { deleteStep = 2 },
        onConfirmDeleteStep2 = viewModel::deleteAccount,
        onReauthGoogle = { viewModel.reauthenticateAndDelete(activity = context.findActivity()) },
        onReauthPassword = { pw -> viewModel.reauthenticateAndDelete(password = pw) },
        onDismissReauth = { viewModel.clearTransientState(dismissReauth = true) },
        onDismissClearCache = { showClearCacheDialog = false },
        onConfirmClearCache = {
            showClearCacheDialog = false
            viewModel.clearCachedExports()
        },
        onDismissLanguage = { showLanguageDialog = false },
        onDismissLegal = { activeLegalDoc = null },
    )

    SettingsContentList(
        state = state,
        developerExpanded = developerExpanded,
        viewModel = viewModel,
        onOpenAuth = onOpenAuth,
        onOpenSubscription = onOpenSubscription,
        onOpenLanguagePicker = { showLanguageDialog = true },
        onRequestLogout = { showLogoutDialog = true },
        onRequestDelete = { deleteStep = 1 },
        onRequestClearCache = { showClearCacheDialog = true },
        onOpenLegal = { activeLegalDoc = it },
        onToggleDeveloper = { developerExpanded = !developerExpanded },
        modifier = modifier,
    )
}

@Composable
private fun SettingsContentList(
    state: SettingsUiState,
    developerExpanded: Boolean,
    viewModel: SettingsViewModel,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenLegal: (LegalDocType) -> Unit,
    onToggleDeveloper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SettingsHeader(tier = state.tier)

        state.statusMessage?.let { msg ->
            StatusBanner(
                message = msg,
                onDismiss = { viewModel.clearTransientState(clearStatus = true) },
            )
        }

        AccountAndSyncCard(
            state = state,
            onOpenAuth = onOpenAuth,
            onSyncNow = viewModel::syncNow,
            onRequestLogout = onRequestLogout,
            onRequestDeleteAccount = onRequestDelete,
            onExportLocalBackup = viewModel::exportLocalBackup,
        )

        SubscriptionOverviewCard(tier = state.tier, onOpenSubscription = onOpenSubscription)

        ThresholdAlertCard(
            state = state,
            onThresholdChange = { viewModel.updatePreferences(thresholdAlertDb = it) },
            onToggleHaptics = { viewModel.updatePreferences(thresholdHapticsEnabled = it) },
        )

        AppearanceCard(
            state = state,
            onThemeSelected = { viewModel.updatePreferences(themeMode = it) },
            onDynamicColorChange = { viewModel.updatePreferences(dynamicColorEnabled = it) },
            onPeakHoldChange = { viewModel.updatePreferences(peakHoldEnabled = it) },
        )

        LanguageSectionCard(onOpenLanguagePicker = onOpenLanguagePicker)

        DataAndPrivacyCard(
            onExportBackup = viewModel::exportLocalBackup,
            onRequestClearCache = onRequestClearCache,
            onOpenPrivacy = { onOpenLegal(LegalDocType.PRIVACY) },
            onOpenTerms = { onOpenLegal(LegalDocType.TERMS) },
        )

        AboutAndGrowthCard(
            context = context,
            onOpenLicenses = { onOpenLegal(LegalDocType.LICENSES) },
        )

        if (BuildConfig.DEBUG || BuildConfig.FLAVOR == "foss") {
            DeveloperPreviewCard(
                expanded = developerExpanded,
                isPro = state.tier == AppTier.PRO,
                onToggleExpanded = onToggleDeveloper,
                onTogglePro = { enabled ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.setProTier(enabled)
                },
            )
        }
    }
}

@Composable
private fun SettingsDialogsHost(
    state: SettingsUiState,
    showLogoutDialog: Boolean,
    deleteStep: Int,
    showClearCacheDialog: Boolean,
    showLanguageDialog: Boolean,
    activeLegalDoc: LegalDocType?,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onDismissDelete: () -> Unit,
    onContinueDeleteStep1: () -> Unit,
    onConfirmDeleteStep2: () -> Unit,
    onReauthGoogle: () -> Unit,
    onReauthPassword: (String) -> Unit,
    onDismissReauth: () -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
    onDismissLanguage: () -> Unit,
    onDismissLegal: () -> Unit,
) {
    if (showLogoutDialog) {
        LogoutConfirmDialog(onConfirm = onConfirmLogout, onDismiss = onDismissLogout)
    }
    if (deleteStep == 1) {
        DeleteAccountStep1Dialog(onContinue = onContinueDeleteStep1, onDismiss = onDismissDelete)
    } else if (deleteStep == 2) {
        DeleteAccountStep2Dialog(
            isBusy = state.isAccountBusy,
            onConfirmDelete = onConfirmDeleteStep2,
            onDismiss = onDismissDelete,
        )
    }
    state.reauthRequiredProvider?.let { provider ->
        ReauthenticateDeleteDialog(
            providerType = provider,
            errorMessage = state.reauthErrorMessage,
            isBusy = state.isAccountBusy,
            onReauthGoogle = onReauthGoogle,
            onReauthPassword = onReauthPassword,
            onDismiss = onDismissReauth,
        )
    }
    if (showClearCacheDialog) {
        ClearCacheConfirmDialog(onConfirm = onConfirmClearCache, onDismiss = onDismissClearCache)
    }
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = onDismissLanguage)
    }
    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(type = doc, onDismiss = onDismissLegal)
    }
}

@Composable
private fun SettingsHeader(tier: AppTier) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = stringResource(R.string.settings_header_title),
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.settings_header_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TierBadgePill(tier = tier)
    }
}

@Composable
private fun StatusBanner(message: String, onDismiss: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
        modifier = Modifier.fillMaxWidth().testTag("settings_status_banner"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("settings_status_dismiss_btn"),
            ) {
                Text(stringResource(R.string.action_dismiss), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun AccountAndSyncCard(
    state: SettingsUiState,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onExportLocalBackup: () -> Unit,
) {
    if (!state.supportsCloudAuth) {
        FossPrivacyCard(onExportLocalBackup = onExportLocalBackup)
        return
    }

    val account = state.accountState
    val context = LocalContext.current
    val privacyUrl = stringResource(R.string.legal_privacy_policy_url)
    val deleteAccountUrl = stringResource(R.string.legal_delete_account_url)
    InstrumentCard {
        Text(stringResource(R.string.settings_account_header), style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(8.dp))
        when (account) {
            AccountState.SignedOut -> {
                Text(
                    text = stringResource(R.string.settings_account_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onOpenAuth,
                    modifier = Modifier.fillMaxWidth().testTag("account_auth_btn"),
                ) {
                    Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.settings_account_sign_in),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            is AccountState.SignedIn -> {
                SignedInAccountHeader(account = account)
                Spacer(modifier = Modifier.height(10.dp))
                SignedInSyncRow(
                    state = state,
                    onSyncNow = onSyncNow,
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(6.dp))
                SignedInActionsRow(
                    isBusy = state.isAccountBusy,
                    onRequestLogout = onRequestLogout,
                    onRequestDeleteAccount = onRequestDeleteAccount,
                )
            }
        }
        if (!DistributionInfo.IS_FOSS) {
            AccountWebPortalLinks(
                onOpenPrivacy = { openExternalUrl(context, privacyUrl) },
                onOpenDeleteAccount = { openExternalUrl(context, deleteAccountUrl) },
            )
        }
    }
}

@Composable
private fun FossPrivacyCard(onExportLocalBackup: () -> Unit) {
    InstrumentCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
            Text(stringResource(R.string.settings_foss_header), style = MaterialTheme.typography.labelMedium)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.settings_foss_badge),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.tertiary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.settings_foss_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onExportLocalBackup,
            modifier = Modifier.fillMaxWidth().testTag("foss_local_backup_btn"),
        ) {
            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                stringResource(R.string.settings_foss_export),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SignedInAccountHeader(account: AccountState.SignedIn) {
    val initials =
        account.displayName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "DF" }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = account.email.ifBlank { account.provider },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SignedInSyncRow(state: SettingsUiState, onSyncNow: () -> Unit) {
    val syncLabel =
        state.syncState.lastSyncedEpochMs?.let { ts ->
            val formatted = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(ts))
            stringResource(R.string.settings_sync_last, formatted)
        } ?: stringResource(R.string.settings_sync_never)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = state.syncState.statusMessage ?: syncLabel,
                style = MaterialTheme.typography.bodyMedium,
                color =
                if (state.syncState.status == SyncStatus.ERROR) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.tertiary
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (state.syncState.lastSyncedEpochMs != null && state.syncState.statusMessage != null) {
                Text(
                    text = syncLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        OutlinedButton(
            onClick = onSyncNow,
            enabled = !state.isAccountBusy,
            modifier = Modifier.testTag("sync_now_btn"),
        ) {
            Text(
                stringResource(
                    if (state.syncState.status == SyncStatus.SYNCING) {
                        R.string.settings_syncing
                    } else {
                        R.string.settings_sync_now
                    },
                ),
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SignedInActionsRow(isBusy: Boolean, onRequestLogout: () -> Unit, onRequestDeleteAccount: () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OutlinedButton(
            onClick = onRequestLogout,
            enabled = !isBusy,
            modifier = Modifier.testTag("logout_btn"),
        ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.settings_log_out), maxLines = 1)
        }
        TextButton(
            onClick = onRequestDeleteAccount,
            enabled = !isBusy,
            modifier = Modifier.testTag("delete_account_btn"),
        ) {
            Icon(
                Icons.Outlined.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                stringResource(R.string.settings_delete_account),
                color = MaterialTheme.colorScheme.error,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SubscriptionOverviewCard(tier: AppTier, onOpenSubscription: () -> Unit) {
    val isPro = tier == AppTier.PRO
    InstrumentCard(
        borderColor =
        if (isPro) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    ) {
        Text(stringResource(R.string.settings_subscription_header), style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text =
            stringResource(
                if (isPro) R.string.settings_tier_pro_unlocked else R.string.settings_tier_free_active,
            ),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.testTag("tier_status_label"),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text =
            stringResource(
                if (isPro) R.string.settings_tier_pro_desc else R.string.settings_tier_free_desc,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onOpenSubscription,
            modifier = Modifier.fillMaxWidth().testTag("open_subscription_btn"),
        ) {
            Text(
                text =
                stringResource(
                    if (isPro) R.string.settings_manage_plan else R.string.settings_upgrade_plans,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(stringResource(R.string.settings_threshold_header), style = MaterialTheme.typography.labelMedium)
                Text(
                    text = stringResource(R.string.settings_threshold_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.settings_threshold_db_format, threshold),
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

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onThresholdChange(threshold - 5f) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("threshold_minus_btn"),
                ) {
                    Text(stringResource(R.string.settings_threshold_minus), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onThresholdChange(threshold + 5f) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("threshold_plus_btn"),
                ) {
                    Text(stringResource(R.string.settings_threshold_plus), maxLines = 1)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.settings_haptics), style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.width(6.dp))
                Switch(
                    checked = state.preferences.thresholdHapticsEnabled,
                    onCheckedChange = onToggleHaptics,
                    modifier = Modifier.testTag("threshold_haptics_switch"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceCard(
    state: SettingsUiState,
    onThemeSelected: (AppThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onPeakHoldChange: (Boolean) -> Unit,
) {
    InstrumentCard {
        Text(stringResource(R.string.settings_display_header), style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.preferences.themeMode == mode,
                    onClick = { onThemeSelected(mode) },
                    label = {
                        Text(stringResource(mode.labelRes), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    },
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
            Text(
                text = stringResource(R.string.settings_dynamic_color),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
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
            Text(
                text = stringResource(R.string.settings_peak_hold),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Switch(
                checked = state.preferences.peakHoldEnabled,
                onCheckedChange = onPeakHoldChange,
                modifier = Modifier.testTag("peak_hold_switch"),
            )
        }
    }
}

@Composable
private fun DataAndPrivacyCard(
    onExportBackup: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    InstrumentCard {
        Text(stringResource(R.string.settings_data_privacy_header), style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onExportBackup,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f).testTag("export_local_backup_btn"),
            ) {
                Text(stringResource(R.string.settings_local_backup), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onRequestClearCache,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f).testTag("clear_cache_btn"),
            ) {
                Text(stringResource(R.string.settings_clear_cache), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = onOpenPrivacy, modifier = Modifier.testTag("privacy_policy_btn")) {
                Text(stringResource(R.string.settings_privacy_policy), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = onOpenTerms, modifier = Modifier.testTag("terms_of_service_btn")) {
                Text(stringResource(R.string.settings_terms_of_service), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun AboutAndGrowthCard(context: Context, onOpenLicenses: () -> Unit) {
    InstrumentCard {
        Text(stringResource(R.string.settings_about_header), style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { openStoreListing(context) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f).testTag("about_star_btn"),
            ) {
                Icon(Icons.Outlined.StarOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    stringResource(if (DistributionInfo.IS_FOSS) R.string.settings_star else R.string.settings_rate),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = { shareApp(context) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f).testTag("about_share_btn"),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.action_share), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { sendFeedback(context) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f).testTag("about_feedback_btn"),
            ) {
                Icon(Icons.Outlined.Feedback, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.settings_report), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text =
                stringResource(
                    R.string.settings_version_format,
                    BuildConfig.VERSION_NAME,
                    BuildConfig.VERSION_CODE,
                    DistributionInfo.CHANNEL,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(
                onClick = onOpenLicenses,
                modifier = Modifier.testTag("about_licenses_btn"),
            ) {
                Text(stringResource(R.string.settings_licenses), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun DeveloperPreviewCard(
    expanded: Boolean,
    isPro: Boolean,
    onToggleExpanded: () -> Unit,
    onTogglePro: (Boolean) -> Unit,
) {
    InstrumentCard {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpanded)
                .testTag("developer_section_toggle"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.settings_developer_header), style = MaterialTheme.typography.labelMedium)
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription =
                stringResource(if (expanded) R.string.settings_cd_collapse else R.string.settings_cd_expand),
            )
        }
        if (expanded) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        stringResource(R.string.settings_preview_pro_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.settings_preview_pro_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = isPro,
                    onCheckedChange = onTogglePro,
                    modifier = Modifier.testTag("pro_preview_switch"),
                )
            }
        }
    }
}

private fun openStoreListing(context: Context) {
    if (DistributionInfo.IS_FOSS) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL))) }
        return
    }
    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}"))
    val webIntent =
        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}"))
    if (runCatching { context.startActivity(marketIntent) }.isFailure) {
        runCatching { context.startActivity(webIntent) }
    }
}

private fun shareApp(context: Context) {
    val shareUrl =
        if (DistributionInfo.IS_FOSS) {
            REPO_URL
        } else {
            "https://play.google.com/store/apps/details?id=${context.packageName}"
        }
    val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                context.getString(R.string.settings_share_text, shareUrl),
            )
        }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.settings_share_chooser)))
    }
}

private fun sendFeedback(context: Context) {
    val mailIntent =
        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:maanindersinghsidhu@gmail.com")).apply {
            putExtra(
                Intent.EXTRA_SUBJECT,
                context.getString(R.string.settings_feedback_subject, BuildConfig.VERSION_NAME),
            )
        }
    if (DistributionInfo.IS_FOSS || runCatching { context.startActivity(mailIntent) }.isFailure) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("$REPO_URL/issues"))) }
    }
}
