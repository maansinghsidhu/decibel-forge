package io.appfactory.decibelforge.platform

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import io.appfactory.decibelforge.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

private const val RECENT_AUTH_WINDOW_SECONDS = 240L
private const val MILLIS_THRESHOLD = 10_000_000_000L

/**
 * Play-flavor Google OAuth (Credential Manager) + Email/Password Firebase Auth repository.
 * Strictly isolated to Auth Tenant [BuildConfig.FIREBASE_TENANT_ID] (`decibel-forge-ezkej`).
 * Automatically falls back to a Local Preview session when `google-services.json` is absent in CI.
 */
class PlatformAccountAuthRepository(private val context: Context) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val supportsCloudAuth: Boolean = true

    override val isFirebaseConfigured: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    init {
        if (isFirebaseConfigured) {
            tenantAuth().currentUser?.let { user ->
                _accountState.value = user.toSignedInState()
            }
        }
    }

    private fun resolveWebClientId(): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) return BuildConfig.GOOGLE_WEB_CLIENT_ID
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId) else ""
    }

    private fun tenantAuth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
        val configuredTenantId = BuildConfig.FIREBASE_TENANT_ID.trim()
        if (configuredTenantId.isNotEmpty() && tenantId != configuredTenantId) {
            setTenantId(configuredTenantId)
        }
    }

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        if (!isFirebaseConfigured) {
            val preview = createPreviewUser("preview-google-user", "Acoustic Engineer (Preview)", "Google (Preview)")
            _accountState.value = preview
            return Result.success(preview)
        }
        val webClientId = resolveWebClientId()
        if (webClientId.isBlank() || activity == null) {
            return Result.failure(IllegalStateException("Google Sign-In is unavailable on this screen."))
        }
        return executeAuthCall {
            val googleCred = requestGoogleCredential(activity, webClientId)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = tenantAuth().signInWithCredential(firebaseCred).await()
            val user = checkNotNull(authResult.user) { "Sign-in did not return an account." }
            val signedIn = user.toSignedInState(fallbackName = googleCred.displayName, fallbackEmail = googleCred.id)
            _accountState.value = signedIn
            signedIn
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        val trimmedEmail = email.trim()
        if (!isFirebaseConfigured) {
            val name = trimmedEmail.substringBefore('@').ifBlank { "Studio User" }
            val preview = createPreviewUser("preview-email-user", name, "Email (Preview)", trimmedEmail)
            _accountState.value = preview
            return Result.success(preview)
        }
        return executeAuthCall {
            val authResult = tenantAuth().signInWithEmailAndPassword(trimmedEmail, password).await()
            val user = checkNotNull(authResult.user) { "Sign-in did not return an account." }
            val signedIn = user.toSignedInState()
            _accountState.value = signedIn
            signedIn
        }
    }

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        val trimmedEmail = email.trim()
        val trimmedName = displayName.trim().ifBlank { trimmedEmail.substringBefore('@').ifBlank { "Studio User" } }
        if (!isFirebaseConfigured) {
            val preview = createPreviewUser("preview-email-user", trimmedName, "Email (Preview)", trimmedEmail)
            _accountState.value = preview
            return Result.success(preview)
        }
        return executeAuthCall {
            val authResult = tenantAuth().createUserWithEmailAndPassword(trimmedEmail, password).await()
            val user = checkNotNull(authResult.user) { "Account creation did not return a user." }
            if (trimmedName.isNotBlank()) {
                val update = UserProfileChangeRequest.Builder().setDisplayName(trimmedName).build()
                runCatching { user.updateProfile(update).await() }
                    .onFailure { if (it is CancellationException) throw it }
            }
            val signedIn = user.toSignedInState(fallbackName = trimmedName, fallbackEmail = trimmedEmail)
            _accountState.value = signedIn
            signedIn
        }
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val trimmed = email.trim()
        return if (!isFirebaseConfigured) {
            Result.success(Unit)
        } else {
            executeAuthCall {
                tenantAuth().sendPasswordResetEmail(trimmed).await()
            }
        }
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> {
        val webClientId = resolveWebClientId()
        val user = if (isFirebaseConfigured) tenantAuth().currentUser else null
        return when {
            !isFirebaseConfigured -> Result.success(Unit)
            user == null -> Result.failure(IllegalStateException("No active session."))
            webClientId.isBlank() || activity == null ->
                Result.failure(IllegalStateException("Google verification unavailable."))
            else ->
                executeAuthCall {
                    val googleCred = requestGoogleCredential(activity, webClientId)
                    val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                    user.reauthenticate(firebaseCred).await()
                    user.getIdToken(true).await()
                    Unit
                }
        }
    }

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
        val user = if (isFirebaseConfigured) tenantAuth().currentUser else null
        val email = user?.email?.takeIf { it.isNotBlank() }
        return when {
            !isFirebaseConfigured -> Result.success(Unit)
            user == null -> Result.failure(IllegalStateException("No active session."))
            email == null -> Result.failure(IllegalStateException("No email address associated with this account."))
            else ->
                executeAuthCall {
                    val cred = EmailAuthProvider.getCredential(email, password)
                    user.reauthenticate(cred).await()
                    user.getIdToken(true).await()
                    Unit
                }
        }
    }

    override suspend fun deleteAccount(onDeleteCloudData: suspend (uid: String) -> Result<Unit>): DeleteAccountResult {
        val currentState = _accountState.value as? AccountState.SignedIn
        val user = if (isFirebaseConfigured) tenantAuth().currentUser else null
        var outcome: DeleteAccountResult? = null
        if (!isFirebaseConfigured || currentState?.isPreviewSession == true || user == null) {
            onDeleteCloudData(currentState?.uid ?: "preview-user")
            _accountState.value = AccountState.SignedOut
            outcome = DeleteAccountResult.Success
        } else {
            val providerType = user.resolveProviderType()
            if (!isRecentAuthFresh(user)) {
                outcome = DeleteAccountResult.RequiresRecentLogin(providerType)
            } else {
                val cloudCleanup = onDeleteCloudData(user.uid)
                outcome =
                    if (cloudCleanup.isFailure) {
                        val msg = cloudCleanup.exceptionOrNull()?.message ?: "Failed to delete cloud backup."
                        DeleteAccountResult.Failure(msg)
                    } else {
                        deleteFirebaseUser(user, providerType)
                    }
            }
        }
        return outcome
    }

    override suspend fun signOut() {
        if (isFirebaseConfigured) {
            runCatching { tenantAuth().signOut() }
        }
        _accountState.value = AccountState.SignedOut
    }

    private suspend fun deleteFirebaseUser(user: FirebaseUser, providerType: AuthProviderType): DeleteAccountResult {
        return try {
            user.delete().await()
            runCatching { tenantAuth().signOut() }
            _accountState.value = AccountState.SignedOut
            DeleteAccountResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            DeleteAccountResult.RequiresRecentLogin(providerType)
        } catch (e: Throwable) {
            DeleteAccountResult.Failure(mapAuthError(e))
        }
    }

    private suspend fun isRecentAuthFresh(user: FirebaseUser): Boolean {
        val tokenResult =
            try {
                user.getIdToken(false).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                null
            }
        val rawAuthTime = tokenResult?.authTimestamp ?: 0L
        val authSec = if (rawAuthTime > MILLIS_THRESHOLD) rawAuthTime / 1000L else rawAuthTime
        val nowSec = System.currentTimeMillis() / 1000L
        return rawAuthTime > 0L && (nowSec - authSec) <= RECENT_AUTH_WINDOW_SECONDS
    }

    private suspend fun requestGoogleCredential(activity: Activity, webClientId: String): GoogleIdTokenCredential {
        val googleIdOption =
            GetGoogleIdOption
                .Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val credentialManager = CredentialManager.create(activity)
        val response = credentialManager.getCredential(activity, request)
        return GoogleIdTokenCredential.createFrom(response.credential.data)
    }

    private suspend inline fun <T> executeAuthCall(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(IllegalStateException(mapAuthError(e), e))
    }
}

private fun createPreviewUser(
    uid: String,
    name: String,
    provider: String,
    email: String = "preview@decibelforge.local",
): AccountState.SignedIn = AccountState.SignedIn(
    uid = uid,
    displayName = name,
    email = email.ifBlank { "preview@decibelforge.local" },
    provider = provider,
    isPreviewSession = true,
    providerType = AuthProviderType.LOCAL_PREVIEW,
)

private fun FirebaseUser.resolveProviderType(): AuthProviderType {
    val isGoogle = providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
    return if (isGoogle) AuthProviderType.GOOGLE else AuthProviderType.EMAIL_PASSWORD
}

private fun FirebaseUser.toSignedInState(
    fallbackName: String? = null,
    fallbackEmail: String? = null,
): AccountState.SignedIn {
    val type = resolveProviderType()
    val label = if (type == AuthProviderType.GOOGLE) "Google" else "Email"
    val resolvedEmail = email?.takeIf { it.isNotBlank() } ?: fallbackEmail.orEmpty()
    val resolvedName =
        displayName?.takeIf { it.isNotBlank() }
            ?: fallbackName?.takeIf { it.isNotBlank() }
            ?: resolvedEmail.substringBefore('@').ifBlank { "DecibelForge User" }
    return AccountState.SignedIn(
        uid = uid,
        displayName = resolvedName,
        email = resolvedEmail,
        provider = label,
        isPreviewSession = false,
        providerType = type,
    )
}

private fun mapAuthError(throwable: Throwable): String = when (throwable) {
    is GetCredentialCancellationException -> "Google sign-in was cancelled."
    is NoCredentialException -> "No Google account available on this device. Try Email sign-in."
    is GetCredentialException -> "Unable to complete Google sign-in right now. Please try again."
    is FirebaseAuthWeakPasswordException -> "Please choose a stronger password (at least 6 characters)."
    is FirebaseAuthInvalidCredentialsException -> "Incorrect email or password. Please verify and try again."
    is FirebaseAuthInvalidUserException -> "No DecibelForge account found for that email address."
    is FirebaseAuthUserCollisionException -> "An account already exists with this email. Try signing in."
    is FirebaseAuthRecentLoginRequiredException -> "Please re-authenticate to confirm account deletion."
    is FirebaseNetworkException -> "You appear to be offline. Check your connection or continue offline."
    else -> "Unable to complete authentication right now. Please try again."
}
