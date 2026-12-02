package io.appfactory.decibelforge.platform

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS local account repository for F-Droid and GitHub Releases.
 */
class PlatformAccountAuthRepository() : AccountAuthRepository {
    constructor(
        @Suppress("UNUSED_PARAMETER") context: Context,
    ) : this()

    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = false
    override val supportsCloudAuth: Boolean = false

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> =
        activateLocalProfile()

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        activateLocalProfile()

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = activateLocalProfile()

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Password reset is not used in offline FOSS builds."))

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> = Result.success(Unit)

    override suspend fun deleteAccount(onDeleteCloudData: suspend (uid: String) -> Result<Unit>): DeleteAccountResult {
        onDeleteCloudData("foss-local")
        _accountState.value = AccountState.SignedOut
        return DeleteAccountResult.Success
    }

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }

    private fun activateLocalProfile(): Result<AccountState.SignedIn> {
        val local =
            AccountState.SignedIn(
                uid = "foss-local",
                displayName = "Local Station",
                email = "offline@local.device",
                provider = "Local (FOSS)",
                isPreviewSession = true,
                providerType = AuthProviderType.FOSS_LOCAL,
            )
        _accountState.value = local
        return Result.success(local)
    }
}
