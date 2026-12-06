package io.appfactory.decibelforge.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.decibelforge.R
import io.appfactory.decibelforge.ui.components.InstrumentCard
import io.appfactory.decibelforge.ui.components.findActivity
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onContinueOffline: () -> Unit,
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.authCompleted) {
        if (state.authCompleted) {
            onAuthSuccess()
        }
    }

    if (showResetDialog) {
        ForgotPasswordDialog(
            initialEmail = state.email,
            onConfirm = { email ->
                showResetDialog = false
                viewModel.sendPasswordReset(email)
            },
            onDismiss = { showResetDialog = false },
        )
    }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        AuthTopBar(onBack = onContinueOffline)
        Spacer(modifier = Modifier.height(8.dp))
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AcousticVaultHeroCard()

            if (!state.supportsCloudAuth) {
                FossOfflineNoticeCard(onContinueOffline = onContinueOffline)
            } else {
                val resolvedError = state.errorMessageRes?.let { stringResource(it) } ?: state.errorMessage
                val resolvedInfo =
                    state.infoMessageRes?.let { res ->
                        val arg = state.infoMessageArg
                        if (arg != null) stringResource(res, arg) else stringResource(res)
                    } ?: state.infoMessage
                AuthFeedbackBanners(
                    errorMessage = resolvedError,
                    infoMessage = resolvedInfo,
                )

                AuthFormCard(
                    state = state,
                    onGoogleSignIn = { viewModel.continueWithGoogle(activity) },
                    onModeSelected = viewModel::setMode,
                    onNameChange = viewModel::updateDisplayName,
                    onEmailChange = viewModel::updateEmail,
                    onPasswordChange = viewModel::updatePassword,
                    onTogglePasswordVisibility = viewModel::togglePasswordVisibility,
                    onForgotPassword = { showResetDialog = true },
                    onSubmitEmail = viewModel::submitEmailAuth,
                )

                OutlinedButton(
                    onClick = onContinueOffline,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("auth_continue_offline_btn"),
                ) {
                    Icon(Icons.Outlined.CloudOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.auth_continue_offline),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("auth_back_btn")) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.auth_header_title),
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.auth_header_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AcousticVaultHeroCard() {
    val primary = MaterialTheme.colorScheme.primary
    val amber = MaterialTheme.colorScheme.secondary
    val emerald = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    InstrumentCard(borderColor = primary.copy(alpha = 0.65f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AcousticCrestEmblem(
                primary = primary,
                amber = amber,
                emerald = emerald,
                gridColor = gridColor,
                modifier = Modifier.size(74.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.auth_hero_eyebrow),
                    style = MaterialTheme.typography.labelMedium,
                    color = primary,
                )
                Text(
                    text = stringResource(R.string.auth_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(R.string.auth_hero_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AcousticCrestEmblem(
    primary: Color,
    amber: Color,
    emerald: Color,
    gridColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.44f

        val step = size.minDimension / 4f
        for (i in 1..3) {
            val pos = i * step
            drawLine(gridColor.copy(alpha = 0.35f), Offset(pos, 0f), Offset(pos, size.height), strokeWidth = 1f)
            drawLine(gridColor.copy(alpha = 0.35f), Offset(0f, pos), Offset(size.width, pos), strokeWidth = 1f)
        }

        drawCircle(color = gridColor, radius = radius, center = center, style = Stroke(width = 2.dp.toPx()))
        drawArc(
            color = emerald.copy(alpha = 0.85f),
            startAngle = 150f,
            sweepAngle = 100f,
            useCenter = false,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
        drawArc(
            color = amber.copy(alpha = 0.9f),
            startAngle = 255f,
            sweepAngle = 70f,
            useCenter = false,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
        drawArc(
            color = primary,
            startAngle = 330f,
            sweepAngle = 55f,
            useCenter = false,
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
        )

        val angleRad = Math.toRadians(312.0)
        val tip =
            Offset(
                x = center.x + (radius * 0.8f * cos(angleRad)).toFloat(),
                y = center.y + (radius * 0.8f * sin(angleRad)).toFloat(),
            )
        drawLine(color = primary, start = center, end = tip, strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(color = primary, radius = 4.dp.toPx(), center = center)
    }
}

@Composable
private fun AuthFeedbackBanners(errorMessage: String?, infoMessage: String?) {
    if (!errorMessage.isNullOrBlank()) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().testTag("auth_error_banner"),
        ) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
    if (!infoMessage.isNullOrBlank()) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.tertiaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
            modifier = Modifier.fillMaxWidth().testTag("auth_info_banner"),
        ) {
            Text(
                text = infoMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

@Composable
private fun AuthFormCard(
    state: AuthUiState,
    onGoogleSignIn: () -> Unit,
    onModeSelected: (AuthMode) -> Unit,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onForgotPassword: () -> Unit,
    onSubmitEmail: () -> Unit,
) {
    InstrumentCard {
        GoogleSignInButton(isBusy = state.isBusy, onClick = onGoogleSignIn)

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f))
            Text(
                text = stringResource(R.string.auth_or_email),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(14.dp))

        AuthModeToggle(selectedMode = state.mode, enabled = !state.isBusy, onModeSelected = onModeSelected)

        Spacer(modifier = Modifier.height(12.dp))
        EmailAuthInputs(
            state = state,
            onNameChange = onNameChange,
            onEmailChange = onEmailChange,
            onPasswordChange = onPasswordChange,
            onTogglePasswordVisibility = onTogglePasswordVisibility,
            onForgotPassword = onForgotPassword,
            onSubmitEmail = onSubmitEmail,
        )
    }
}

@Composable
private fun GoogleSignInButton(isBusy: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().testTag("auth_google_btn"),
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.auth_continue_google), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AuthModeToggle(selectedMode: AuthMode, enabled: Boolean, onModeSelected: (AuthMode) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        AuthMode.entries.forEachIndexed { index, mode ->
            val label =
                stringResource(
                    if (mode == AuthMode.SIGN_IN) R.string.auth_mode_sign_in else R.string.auth_mode_create_account,
                )
            SegmentedButton(
                selected = selectedMode == mode,
                enabled = enabled,
                onClick = { onModeSelected(mode) },
                shape = SegmentedButtonDefaults.itemShape(index, AuthMode.entries.size),
                icon = {},
                modifier = Modifier.testTag("auth_mode_${mode.name}"),
            ) {
                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun EmailAuthInputs(
    state: AuthUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onForgotPassword: () -> Unit,
    onSubmitEmail: () -> Unit,
) {
    val resolvedEmailError = state.emailErrorRes?.let { stringResource(it) } ?: state.emailError
    val resolvedPasswordError =
        state.passwordErrorRes?.let { res ->
            val minLen = state.passwordMinLenArg
            if (minLen != null) stringResource(res, minLen) else stringResource(res)
        } ?: state.passwordError

    if (state.mode == AuthMode.CREATE_ACCOUNT) {
        OutlinedTextField(
            value = state.displayName,
            onValueChange = onNameChange,
            enabled = !state.isBusy,
            label = { Text(stringResource(R.string.auth_display_name_label)) },
            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag("auth_name_input"),
        )
        Spacer(modifier = Modifier.height(8.dp))
    }

    OutlinedTextField(
        value = state.email,
        onValueChange = onEmailChange,
        enabled = !state.isBusy,
        label = { Text(stringResource(R.string.auth_email_label)) },
        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
        isError = resolvedEmailError != null,
        supportingText = resolvedEmailError?.let { err -> { Text(err) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth().testTag("auth_email_input"),
    )

    Spacer(modifier = Modifier.height(8.dp))
    AuthPasswordField(
        password = state.password,
        isPasswordVisible = state.isPasswordVisible,
        passwordError = resolvedPasswordError,
        enabled = !state.isBusy,
        onPasswordChange = onPasswordChange,
        onToggleVisibility = onTogglePasswordVisibility,
        onSubmit = onSubmitEmail,
    )

    if (state.mode == AuthMode.SIGN_IN) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(
                onClick = onForgotPassword,
                enabled = !state.isBusy,
                modifier = Modifier.testTag("auth_forgot_password_btn"),
            ) {
                Text(stringResource(R.string.auth_forgot_password), style = MaterialTheme.typography.labelMedium)
            }
        }
    } else {
        Spacer(modifier = Modifier.height(10.dp))
    }

    EmailAuthSubmitButton(mode = state.mode, isBusy = state.isBusy, onClick = onSubmitEmail)
}

@Composable
private fun EmailAuthSubmitButton(mode: AuthMode, isBusy: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().testTag("auth_submit_btn"),
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text =
            stringResource(
                if (mode == AuthMode.SIGN_IN) R.string.auth_submit_sign_in else R.string.auth_mode_create_account,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AuthPasswordField(
    password: String,
    isPasswordVisible: Boolean,
    passwordError: String?,
    enabled: Boolean,
    onPasswordChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onSubmit: () -> Unit,
) {
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        enabled = enabled,
        label = { Text(stringResource(R.string.auth_password_label)) },
        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(
                onClick = onToggleVisibility,
                enabled = enabled,
                modifier = Modifier.testTag("auth_toggle_password_visibility"),
            ) {
                Icon(
                    imageVector =
                    if (isPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription =
                    stringResource(
                        if (isPasswordVisible) R.string.cd_hide_password else R.string.cd_show_password,
                    ),
                )
            }
        },
        visualTransformation =
        if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        isError = passwordError != null,
        supportingText = passwordError?.let { err -> { Text(err) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
    )
}

@Composable
private fun FossOfflineNoticeCard(onContinueOffline: () -> Unit) {
    InstrumentCard {
        Text(stringResource(R.string.auth_foss_header), style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.auth_foss_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(onClick = onContinueOffline, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.auth_return_setup))
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ForgotPasswordDialog(initialEmail: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var emailInput by rememberSaveable { mutableStateOf(initialEmail) }
    var hasValidationError by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.auth_reset_title), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.auth_reset_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = {
                        emailInput = it
                        hasValidationError = false
                    },
                    label = { Text(stringResource(R.string.auth_email_label)) },
                    isError = hasValidationError,
                    supportingText =
                    if (hasValidationError) {
                        { Text(stringResource(R.string.auth_error_invalid_email)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().testTag("reset_password_email_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = emailInput.trim()
                    if (!AuthViewModel.isValidEmailAddress(trimmed)) {
                        hasValidationError = true
                    } else {
                        onConfirm(trimmed)
                    }
                },
                modifier = Modifier.testTag("reset_password_confirm_btn"),
            ) {
                Text(stringResource(R.string.auth_reset_send))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
