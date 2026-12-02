package io.appfactory.decibelforge.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class AuthProviderType {
    GOOGLE,
    EMAIL_PASSWORD,
    LOCAL_PREVIEW,
    FOSS_LOCAL,
}

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: String,
        val isPreviewSession: Boolean = false,
        val providerType: AuthProviderType = AuthProviderType.LOCAL_PREVIEW,
    ) : AccountState
}

sealed interface DeleteAccountResult {
    data object Success : DeleteAccountResult

    data class RequiresRecentLogin(val providerType: AuthProviderType) : DeleteAccountResult

    data class Failure(val message: String) : DeleteAccountResult
}

/**
 * Optional Google OAuth + Email/Password Firebase Auth abstraction.
 * Never blocks offline-first launch; `foss` uses local-only profile behavior and
 * `play` uses Credential Manager + tenant-isolated Firebase Auth (with preview fallback when unprovisioned).
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val isFirebaseConfigured: Boolean
    val supportsCloudAuth: Boolean

    suspend fun signIn(activity: Activity? = null): Result<AccountState.SignedIn> = signInWithGoogle(activity)

    suspend fun signInWithGoogle(activity: Activity? = null): Result<AccountState.SignedIn>

    suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn>

    suspend fun signUpWithEmail(displayName: String, email: String, password: String): Result<AccountState.SignedIn>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun reauthenticateWithGoogle(activity: Activity? = null): Result<Unit>

    suspend fun reauthenticateWithPassword(password: String): Result<Unit>

    suspend fun deleteAccount(onDeleteCloudData: suspend (uid: String) -> Result<Unit>): DeleteAccountResult

    suspend fun signOut()
}
