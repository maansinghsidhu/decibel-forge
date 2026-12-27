package io.appfactory.decibelforge.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.decibelforge.AppContainer
import io.appfactory.decibelforge.R
import io.appfactory.decibelforge.data.local.UserPreferencesRepository
import io.appfactory.decibelforge.data.repository.AcousticSessionRepository
import io.appfactory.decibelforge.domain.model.AcousticBackupBundle
import io.appfactory.decibelforge.domain.model.AppThemeMode
import io.appfactory.decibelforge.domain.model.BackupPreferencesSnapshot
import io.appfactory.decibelforge.domain.model.UserPreferences
import io.appfactory.decibelforge.platform.AccountAuthRepository
import io.appfactory.decibelforge.platform.AccountState
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.platform.AuthProviderType
import io.appfactory.decibelforge.platform.BillingCatalogState
import io.appfactory.decibelforge.platform.BillingPlanOption
import io.appfactory.decibelforge.platform.CloudSyncRepository
import io.appfactory.decibelforge.platform.CloudSyncState
import io.appfactory.decibelforge.platform.DeleteAccountResult
import io.appfactory.decibelforge.platform.DistributionInfo
import io.appfactory.decibelforge.platform.EntitlementRepository
import io.appfactory.decibelforge.ui.screens.subscription.SubscriptionPlanOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

data class SettingsUiState(
    val tier: AppTier = AppTier.FREE,
    val isBillingLive: Boolean = false,
    val billingCatalog: BillingCatalogState = BillingCatalogState(),
    val preferences: UserPreferences = UserPreferences(),
    val accountState: AccountState = AccountState.SignedOut,
    val syncState: CloudSyncState = CloudSyncState(),
    val supportsCloudAuth: Boolean = false,
    val isAccountBusy: Boolean = false,
    val reauthRequiredProvider: AuthProviderType? = null,
    val reauthErrorMessage: String? = null,
    val statusMessage: String? = null,
    val subscriptionMessage: String? = null,
    val pendingShareUri: Uri? = null,
)

private data class SettingsActionState(
    val isAccountBusy: Boolean = false,
    val reauthProvider: AuthProviderType? = null,
    val reauthError: String? = null,
    val statusMessage: String? = null,
    val subscriptionMessage: String? = null,
    val pendingShareUri: Uri? = null,
)

@Suppress("TooManyFunctions")
class SettingsViewModel(
    private val appContext: Context,
    private val entitlementRepository: EntitlementRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val accountAuthRepository: AccountAuthRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    private val sessionRepository: AcousticSessionRepository,
) : ViewModel() {
    private val actionState = MutableStateFlow(SettingsActionState())

    val uiState: StateFlow<SettingsUiState> =
        combine(
            combine(entitlementRepository.tier, entitlementRepository.billingCatalog) { tier, catalog ->
                tier to catalog
            },
            preferencesRepository.preferences,
            accountAuthRepository.accountState,
            cloudSyncRepository.syncState,
            actionState,
        ) { (tier, catalog), prefs, account, sync, actions ->
            SettingsUiState(
                tier = tier,
                isBillingLive = entitlementRepository.isBillingLive,
                billingCatalog = catalog,
                preferences = prefs,
                accountState = account,
                syncState = sync,
                supportsCloudAuth = accountAuthRepository.supportsCloudAuth,
                isAccountBusy = actions.isAccountBusy,
                reauthRequiredProvider = actions.reauthProvider,
                reauthErrorMessage = actions.reauthError,
                statusMessage = actions.statusMessage,
                subscriptionMessage = actions.subscriptionMessage,
                pendingShareUri = actions.pendingShareUri,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue =
            SettingsUiState(
                tier = entitlementRepository.tier.value,
                isBillingLive = entitlementRepository.isBillingLive,
                billingCatalog = entitlementRepository.billingCatalog.value,
                accountState = accountAuthRepository.accountState.value,
                syncState = cloudSyncRepository.syncState.value,
                supportsCloudAuth = accountAuthRepository.supportsCloudAuth,
            ),
        )

    fun setProTier(enabled: Boolean, planTitle: String? = null) {
        viewModelScope.launch {
            runCatching {
                entitlementRepository.setPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE)
                if (planTitle != null) {
                    val unlockedMsg = appContext.getString(R.string.settings_msg_pro_unlocked, planTitle)
                    actionState.update { it.copy(subscriptionMessage = unlockedMsg) }
                }
            }.onFailure { if (it is CancellationException) throw it }
        }
    }

    fun upgradeSubscription(activity: Activity?, plan: SubscriptionPlanOption) {
        viewModelScope.launch {
            runCatching {
                val unlocked =
                    entitlementRepository.purchaseOrPreviewUpgrade(
                        activity = activity,
                        plan = BillingPlanOption(plan.productId),
                    )
                val planTitle = appContext.getString(plan.titleRes)
                val msg =
                    when {
                        unlocked -> appContext.getString(R.string.settings_msg_pro_unlocked, planTitle)
                        entitlementRepository.billingCatalog.value.hasPendingPurchase ->
                            appContext.getString(R.string.sub_pending_notice)
                        else -> null
                    }
                if (msg != null) {
                    actionState.update { it.copy(subscriptionMessage = msg) }
                }
            }.onFailure { if (it is CancellationException) throw it }
        }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            runCatching {
                val restored = entitlementRepository.restorePurchases()
                val msg =
                    when {
                        restored -> appContext.getString(R.string.settings_msg_pro_restored)
                        DistributionInfo.IS_FOSS -> appContext.getString(R.string.settings_msg_local_refreshed)
                        else -> appContext.getString(R.string.settings_msg_no_play_purchase)
                    }
                actionState.update { it.copy(subscriptionMessage = msg) }
            }.onFailure { if (it is CancellationException) throw it }
        }
    }

    fun updatePreferences(
        thresholdAlertDb: Float? = null,
        themeMode: AppThemeMode? = null,
        dynamicColorEnabled: Boolean? = null,
        peakHoldEnabled: Boolean? = null,
        thresholdHapticsEnabled: Boolean? = null,
    ) {
        viewModelScope.launch {
            thresholdAlertDb?.let { preferencesRepository.setThresholdAlertDb(it) }
            val hasDisplayUpdate =
                listOfNotNull(themeMode, dynamicColorEnabled, peakHoldEnabled, thresholdHapticsEnabled).isNotEmpty()
            if (hasDisplayUpdate) {
                preferencesRepository.updateDisplaySettings(
                    themeMode = themeMode,
                    dynamicColorEnabled = dynamicColorEnabled,
                    peakHoldEnabled = peakHoldEnabled,
                    thresholdHapticsEnabled = thresholdHapticsEnabled,
                )
            }
        }
    }

    fun syncNow() {
        if (actionState.value.isAccountBusy) return
        val account = accountAuthRepository.accountState.value as? AccountState.SignedIn ?: return
        viewModelScope.launch {
            actionState.update { it.copy(isAccountBusy = true, statusMessage = null) }
            val result = cloudSyncRepository.syncNow(account)
            val fallbackErr =
                cloudSyncRepository.syncState.value.statusMessage
                    ?: appContext.getString(R.string.settings_msg_sync_unavailable)
            actionState.update { state ->
                state.copy(
                    isAccountBusy = false,
                    statusMessage =
                    result.fold(
                        onSuccess = { it.statusMessage ?: appContext.getString(R.string.settings_msg_sync_complete) },
                        onFailure = { fallbackErr },
                    ),
                )
            }
        }
    }

    fun signOut() {
        if (actionState.value.isAccountBusy) return
        viewModelScope.launch {
            actionState.update { it.copy(isAccountBusy = true) }
            accountAuthRepository.signOut()
            cloudSyncRepository.resetLocalSyncMetadata()
            actionState.update {
                it.copy(
                    isAccountBusy = false,
                    reauthProvider = null,
                    reauthError = null,
                    statusMessage = appContext.getString(R.string.settings_msg_signed_out),
                )
            }
        }
    }

    fun deleteAccount() {
        if (actionState.value.isAccountBusy) return
        viewModelScope.launch {
            executeAccountDeletion(appContext, accountAuthRepository, cloudSyncRepository, actionState)
        }
    }

    fun reauthenticateAndDelete(activity: Activity? = null, password: String? = null) {
        if (actionState.value.isAccountBusy) return
        viewModelScope.launch {
            actionState.update { it.copy(isAccountBusy = true, reauthError = null) }
            val reauth =
                if (password != null) {
                    accountAuthRepository.reauthenticateWithPassword(password)
                } else {
                    accountAuthRepository.reauthenticateWithGoogle(activity)
                }
            if (reauth.isFailure) {
                actionState.update {
                    it.copy(
                        isAccountBusy = false,
                        reauthError =
                        reauth.exceptionOrNull()?.message
                            ?: appContext.getString(R.string.settings_msg_reauth_failed),
                    )
                }
            } else {
                executeAccountDeletion(appContext, accountAuthRepository, cloudSyncRepository, actionState)
            }
        }
    }

    fun exportLocalBackup() {
        viewModelScope.launch {
            val uriResult = writeLocalBackupFile(appContext, sessionRepository, preferencesRepository)
            uriResult.fold(
                onSuccess = { uri ->
                    actionState.update {
                        it.copy(
                            pendingShareUri = uri,
                            statusMessage = appContext.getString(R.string.settings_msg_backup_ready),
                        )
                    }
                },
                onFailure = {
                    actionState.update {
                        it.copy(statusMessage = appContext.getString(R.string.settings_msg_backup_failed))
                    }
                },
            )
        }
    }

    fun clearCachedExports() {
        viewModelScope.launch {
            val deletedCount = purgeCachedExportFiles(appContext)
            actionState.update {
                it.copy(statusMessage = appContext.getString(R.string.settings_msg_cache_cleared, deletedCount))
            }
        }
    }

    fun clearTransientState(
        clearStatus: Boolean = false,
        clearSubscription: Boolean = false,
        consumeShare: Boolean = false,
        dismissReauth: Boolean = false,
    ) {
        actionState.update { current ->
            current.copy(
                statusMessage = if (clearStatus) null else current.statusMessage,
                subscriptionMessage = if (clearSubscription) null else current.subscriptionMessage,
                pendingShareUri = if (consumeShare) null else current.pendingShareUri,
                reauthProvider = if (dismissReauth) null else current.reauthProvider,
                reauthError = if (dismissReauth) null else current.reauthError,
            )
        }
    }

    companion object {
        fun factory(context: Context, container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(
                    appContext = context.applicationContext,
                    entitlementRepository = container.entitlementRepository,
                    preferencesRepository = container.userPreferencesRepository,
                    accountAuthRepository = container.accountAuthRepository,
                    cloudSyncRepository = container.cloudSyncRepository,
                    sessionRepository = container.sessionRepository,
                ) as T
            }
    }
}

private suspend fun executeAccountDeletion(
    appContext: Context,
    accountAuthRepository: AccountAuthRepository,
    cloudSyncRepository: CloudSyncRepository,
    actionState: MutableStateFlow<SettingsActionState>,
) {
    actionState.update { it.copy(isAccountBusy = true, reauthError = null, statusMessage = null) }
    val result = accountAuthRepository.deleteAccount { uid -> cloudSyncRepository.deleteUserCloudData(uid) }
    when (result) {
        DeleteAccountResult.Success -> {
            cloudSyncRepository.resetLocalSyncMetadata()
            actionState.update {
                it.copy(
                    isAccountBusy = false,
                    reauthProvider = null,
                    reauthError = null,
                    statusMessage = appContext.getString(R.string.settings_msg_account_deleted),
                )
            }
        }
        is DeleteAccountResult.RequiresRecentLogin -> {
            actionState.update {
                it.copy(
                    isAccountBusy = false,
                    reauthProvider = result.providerType,
                    reauthError = null,
                )
            }
        }
        is DeleteAccountResult.Failure -> {
            actionState.update {
                it.copy(
                    isAccountBusy = false,
                    reauthProvider = null,
                    statusMessage = result.message,
                )
            }
        }
    }
}

private val backupJsonCodec = Json {
    prettyPrint = true
    encodeDefaults = true
}

private suspend fun writeLocalBackupFile(
    appContext: Context,
    sessionRepository: AcousticSessionRepository,
    preferencesRepository: UserPreferencesRepository,
): Result<Uri> = withContext(Dispatchers.IO) {
    runCatching {
        val sessions = sessionRepository.getAllSessionDetails()
        val prefs = preferencesRepository.preferences.first()
        val bundle =
            AcousticBackupBundle(
                exportedAtEpochMs = System.currentTimeMillis(),
                preferences = BackupPreferencesSnapshot.from(prefs),
                sessions = sessions,
            )
        val exportDir = File(appContext.filesDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, "decibelforge_backup.json")
        outFile.writeText(backupJsonCodec.encodeToString(bundle))
        FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", outFile)
    }
}

private suspend fun purgeCachedExportFiles(appContext: Context): Int = withContext(Dispatchers.IO) {
    var count = 0
    File(appContext.filesDir, "exports").listFiles()?.forEach { file ->
        if (file.delete()) count++
    }
    appContext.cacheDir.listFiles()?.forEach { file ->
        if (file.isFile && file.delete()) count++
    }
    count
}
