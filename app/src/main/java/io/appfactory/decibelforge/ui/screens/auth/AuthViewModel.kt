package io.appfactory.decibelforge.ui.screens.auth

import android.app.Activity
import android.util.Patterns
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.decibelforge.AppContainer
import io.appfactory.decibelforge.R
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
    @StringRes val emailErrorRes: Int? = null,
    @StringRes val passwordErrorRes: Int? = null,
    val passwordMinLenArg: Int? = null,
    @StringRes val errorMessageRes: Int? = null,
    @StringRes val infoMessageRes: Int? = null,
    val infoMessageArg: String? = null,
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
                emailErrorRes = null,
                passwordErrorRes = null,
                passwordMinLenArg = null,
                errorMessageRes = null,
                infoMessageRes = null,
                infoMessageArg = null,
            )
        }
    }

    fun updateDisplayName(value: String) {
        _uiState.update { it.copy(displayName = value, errorMessage = null, errorMessageRes = null) }
    }

    fun updateEmail(value: String) {
        _uiState.update {
            it.copy(email = value, emailError = null, emailErrorRes = null, errorMessage = null, errorMessageRes = null)
        }
    }

    fun updatePassword(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                passwordError = null,
                passwordErrorRes = null,
                passwordMinLenArg = null,
                errorMessage = null,
                errorMessageRes = null,
            )
        }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun continueWithGoogle(activity: Activity?) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    errorMessage = null,
                    infoMessage = null,
                    errorMessageRes = null,
                    infoMessageRes = null,
                    infoMessageArg = null,
                )
            }
            val result = accountAuthRepository.signInWithGoogle(activity)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isBusy = false, authCompleted = true) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message,
                            errorMessageRes = if (err.message == null) R.string.auth_error_google_signin else null,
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

        val emailInvalid = email.isBlank() || !isValidEmailAddress(email)
        val passInvalid = password.length < MIN_PASSWORD_LEN
        if (emailInvalid || passInvalid) {
            _uiState.update {
                it.copy(
                    emailError = if (emailInvalid) "Enter a valid email address." else null,
                    emailErrorRes = if (emailInvalid) R.string.auth_error_invalid_email else null,
                    passwordError =
                    if (passInvalid) "Password must be at least $MIN_PASSWORD_LEN characters." else null,
                    passwordErrorRes = if (passInvalid) R.string.auth_error_short_password else null,
                    passwordMinLenArg = if (passInvalid) MIN_PASSWORD_LEN else null,
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    errorMessage = null,
                    infoMessage = null,
                    errorMessageRes = null,
                    infoMessageRes = null,
                    infoMessageArg = null,
                )
            }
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
                            errorMessage = err.message,
                            errorMessageRes = if (err.message == null) R.string.auth_error_auth_failed else null,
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
            _uiState.update {
                it.copy(
                    errorMessage = "Enter a valid email address to reset your password.",
                    errorMessageRes = R.string.auth_error_reset_email,
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    errorMessage = null,
                    infoMessage = null,
                    errorMessageRes = null,
                    infoMessageRes = null,
                    infoMessageArg = null,
                )
            }
            val result = accountAuthRepository.sendPasswordReset(trimmed)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            infoMessage = "Password reset link sent to $trimmed (check spam if needed).",
                            infoMessageRes = R.string.auth_info_reset_sent,
                            infoMessageArg = trimmed,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message,
                            errorMessageRes = if (err.message == null) R.string.auth_error_reset_send else null,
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
