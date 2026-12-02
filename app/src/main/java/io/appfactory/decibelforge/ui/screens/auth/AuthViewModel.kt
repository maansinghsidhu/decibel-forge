package io.appfactory.decibelforge.ui.screens.auth

import android.app.Activity
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.decibelforge.AppContainer
import io.appfactory.decibelforge.platform.AccountAuthRepository
import io.appfactory.decibelforge.platform.AccountState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    SIGN_IN,
    CREATE_ACCOUNT,
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isBusy: Boolean = false,
    val isFirebaseConfigured: Boolean = false,
    val supportsCloudAuth: Boolean = true,
    val emailError: String? = null,
    val passwordError: String? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val authCompleted: Boolean = false,
)

class AuthViewModel(private val accountAuthRepository: AccountAuthRepository) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            AuthUiState(
                isFirebaseConfigured = accountAuthRepository.isFirebaseConfigured,
                supportsCloudAuth = accountAuthRepository.supportsCloudAuth,
                authCompleted = accountAuthRepository.accountState.value is AccountState.SignedIn,
            ),
        )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun setMode(mode: AuthMode) {
        if (_uiState.value.isBusy) return
        _uiState.update {
            it.copy(
                mode = mode,
                emailError = null,
                passwordError = null,
                errorMessage = null,
                infoMessage = null,
            )
        }
    }

    fun updateDisplayName(value: String) {
        _uiState.update { it.copy(displayName = value, errorMessage = null) }
    }

    fun updateEmail(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, errorMessage = null) }
    }

    fun updatePassword(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, errorMessage = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun continueWithGoogle(activity: Activity?) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
            val result = accountAuthRepository.signInWithGoogle(activity)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isBusy = false, authCompleted = true) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "Unable to complete Google sign-in.",
                        )
                    }
                },
            )
        }
    }

    fun submitEmailAuth() {
        val current = _uiState.value
        if (current.isBusy) return
        val email = current.email.trim()
        val password = current.password

        val emailErr =
            if (email.isBlank() || !isValidEmailAddress(email)) {
                "Enter a valid email address."
            } else {
                null
            }
        val passErr =
            if (password.length < MIN_PASSWORD_LEN) {
                "Password must be at least $MIN_PASSWORD_LEN characters."
            } else {
                null
            }
        if (emailErr != null || passErr != null) {
            _uiState.update { it.copy(emailError = emailErr, passwordError = passErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
            val result =
                when (current.mode) {
                    AuthMode.SIGN_IN -> accountAuthRepository.signInWithEmail(email, password)
                    AuthMode.CREATE_ACCOUNT ->
                        accountAuthRepository.signUpWithEmail(current.displayName, email, password)
                }
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isBusy = false, authCompleted = true) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "Authentication failed. Please try again.",
                        )
                    }
                },
            )
        }
    }

    fun sendPasswordReset(targetEmail: String) {
        if (_uiState.value.isBusy) return
        val trimmed = targetEmail.trim()
        if (trimmed.isBlank() || !isValidEmailAddress(trimmed)) {
            _uiState.update { it.copy(errorMessage = "Enter a valid email address to reset your password.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
            val result = accountAuthRepository.sendPasswordReset(trimmed)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            infoMessage = "Password reset link sent to $trimmed (check spam if needed).",
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "Could not send password reset email.",
                        )
                    }
                },
            )
        }
    }

    companion object {
        private const val MIN_PASSWORD_LEN = 6

        fun isValidEmailAddress(email: String): Boolean {
            val trimmed = email.trim()
            val androidMatcher = runCatching { Patterns.EMAIL_ADDRESS.matcher(trimmed).matches() }.getOrNull()
            return androidMatcher ?: Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(trimmed)
        }

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AuthViewModel(accountAuthRepository = container.accountAuthRepository) as T
        }
    }
}
