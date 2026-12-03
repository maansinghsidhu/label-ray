package io.appfactory.labelray.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.labelray.R
import io.appfactory.labelray.ui.screens.settings.SettingsAction
import io.appfactory.labelray.ui.screens.settings.SettingsUiState
import io.appfactory.labelray.ui.screens.settings.SettingsViewModel
import io.appfactory.labelray.ui.theme.LabelRayTheme
import io.appfactory.labelray.ui.theme.MonoCodeStyle

@Composable
fun AuthScreen(
    viewModel: SettingsViewModel,
    onContinueOffline: () -> Unit,
    onAuthCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier =
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp),
    ) {
        AuthTopHeader(onBack = onContinueOffline)
        Column(
            modifier =
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AuthBrandHeroCard(supportsCloud = state.authState.supportsGoogleSignIn)

            state.authState.statusMessage?.let { status ->
                AuthStatusBanner(
                    status = status,
                    onClear = { viewModel.dispatch(SettingsAction.ClearAuthStatus) },
                )
            }

            if (state.authState.supportsGoogleSignIn) {
                PlayAuthFormsCard(
                    state = state,
                    onGoogleSignIn = {
                        viewModel.dispatch(
                            SettingsAction.SignInWithGoogle(activityContext = context, onSuccess = onAuthCompleted),
                        )
                    },
                    onEmailSignIn = { email, password ->
                        viewModel.dispatch(
                            SettingsAction.SignInWithEmail(email, password, onSuccess = onAuthCompleted),
                        )
                    },
                    onEmailSignUp = { name, email, password ->
                        viewModel.dispatch(
                            SettingsAction.CreateAccountWithEmail(name, email, password, onSuccess = onAuthCompleted),
                        )
                    },
                    onSendReset = { email -> viewModel.dispatch(SettingsAction.SendPasswordReset(email)) },
                )
            } else {
                FossOfflineVaultCard(
                    onSaveLocalProfile = { name, note ->
                        viewModel.dispatch(
                            SettingsAction.SignInLocalProfile(name, note.ifBlank { null }, onSuccess = onAuthCompleted),
                        )
                    },
                )
            }

            OutlinedButton(
                onClick = onContinueOffline,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            ) {
                Text(stringResource(R.string.auth_continue_offline))
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AuthStatusBanner(
    status: String,
    onClear: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(status, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            TextButton(
                onClick = onClear,
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.action_ok)) }
        }
    }
}

@Composable
private fun AuthTopHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.auth_cd_back))
        }
        Text(
            text = stringResource(R.string.auth_top_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun AuthBrandHeroCard(supportsCloud: Boolean) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LabelRayAuthHeroVisual(modifier = Modifier.size(72.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text =
                    stringResource(
                        if (supportsCloud) R.string.auth_hero_cloud_title else R.string.auth_hero_vault_title,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text =
                    stringResource(
                        if (supportsCloud) R.string.auth_hero_cloud_desc else R.string.auth_hero_vault_desc,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun LabelRayAuthHeroVisual(modifier: Modifier = Modifier) {
    val semantic = LabelRayTheme.semantic
    val surfaceColor = MaterialTheme.colorScheme.primaryContainer
    val leafFill = MaterialTheme.colorScheme.surfaceContainerLowest
    val leafVein = MaterialTheme.colorScheme.primary
    val rayAmber = semantic.ambiguous

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = surfaceColor,
            topLeft = Offset(0f, 0f),
            size = size,
            cornerRadius = CornerRadius(w * 0.24f, w * 0.24f),
        )
        val stroke = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val pad = w * 0.16f
        val arm = w * 0.16f
        val bracketPath =
            Path().apply {
                moveTo(pad, pad + arm)
                lineTo(pad, pad)
                lineTo(pad + arm, pad)
                moveTo(w - pad - arm, pad)
                lineTo(w - pad, pad)
                lineTo(w - pad, pad + arm)
                moveTo(pad, h - pad - arm)
                lineTo(pad, h - pad)
                lineTo(pad + arm, h - pad)
                moveTo(w - pad - arm, h - pad)
                lineTo(w - pad, h - pad)
                lineTo(w - pad, h - pad - arm)
            }
        drawPath(path = bracketPath, color = semantic.safe, style = stroke)

        val leafPath =
            Path().apply {
                moveTo(w * 0.54f, h * 0.24f)
                cubicTo(w * 0.72f, h * 0.28f, w * 0.78f, h * 0.48f, w * 0.68f, h * 0.68f)
                cubicTo(w * 0.61f, h * 0.78f, w * 0.45f, h * 0.80f, w * 0.34f, h * 0.73f)
                cubicTo(w * 0.28f, h * 0.56f, w * 0.36f, h * 0.35f, w * 0.54f, h * 0.24f)
                close()
            }
        drawPath(path = leafPath, color = leafFill)
        drawLine(
            color = leafVein,
            start = Offset(w * 0.37f, h * 0.71f),
            end = Offset(w * 0.61f, h * 0.38f),
            strokeWidth = w * 0.04f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = rayAmber,
            start = Offset(w * 0.13f, h * 0.51f),
            end = Offset(w * 0.87f, h * 0.51f),
            strokeWidth = w * 0.042f,
            cap = StrokeCap.Round,
        )
        drawRect(
            color = semantic.safe.copy(alpha = 0.25f),
            topLeft = Offset(pad * 0.6f, h * 0.49f),
            size = Size(w - pad * 1.2f, h * 0.04f),
        )
    }
}

@Composable
private fun PlayAuthFormsCard(
    state: SettingsUiState,
    onGoogleSignIn: () -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onEmailSignUp: (String, String, String) -> Unit,
    onSendReset: (String) -> Unit,
) {
    var isCreateMode by rememberSaveable { mutableStateOf(false) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showForgotDialog by rememberSaveable { mutableStateOf(false) }
    var inlineError by rememberSaveable { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val isBusy = state.authState.isSigningIn

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GoogleSignInButton(isBusy = isBusy, onClick = onGoogleSignIn)

            AuthModeChipsAndDivider(
                isCreateMode = isCreateMode,
                onSelectMode = { create ->
                    isCreateMode = create
                    inlineError = null
                },
            )

            EmailAuthInputFields(
                isCreateMode = isCreateMode,
                displayName = displayName,
                email = email,
                password = password,
                showPassword = showPassword,
                onDisplayNameChange = {
                    displayName = it
                    inlineError = null
                },
                onEmailChange = {
                    email = it
                    inlineError = null
                },
                onPasswordChange = {
                    password = it
                    inlineError = null
                },
                onToggleShowPassword = { showPassword = !showPassword },
            )

            AuthSubmitSection(
                isCreateMode = isCreateMode,
                isBusy = isBusy,
                inlineError = inlineError,
                onSubmit = {
                    val trimmedEmail = email.trim()
                    val errorRes = validateAuthInputs(isCreateMode, displayName, trimmedEmail, password)
                    if (errorRes != null) {
                        inlineError = context.getString(errorRes)
                    } else if (isCreateMode) {
                        onEmailSignUp(displayName.trim(), trimmedEmail, password)
                    } else {
                        onEmailSignIn(trimmedEmail, password)
                    }
                },
                onForgotClick = { showForgotDialog = true },
            )
        }
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onDismiss = { showForgotDialog = false },
            onSubmit = { targetEmail ->
                showForgotDialog = false
                onSendReset(targetEmail)
            },
        )
    }
}

@Composable
private fun GoogleSignInButton(
    isBusy: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
    ) {
        Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(if (isBusy) R.string.auth_signing_in else R.string.auth_continue_google))
    }
}

@Composable
private fun ColumnScope.AuthSubmitSection(
    isCreateMode: Boolean,
    isBusy: Boolean,
    inlineError: String?,
    onSubmit: () -> Unit,
    onForgotClick: () -> Unit,
) {
    inlineError?.let { msg ->
        Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }

    Button(
        onClick = onSubmit,
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(if (isCreateMode) R.string.auth_create_account else R.string.auth_sign_in_email))
    }

    if (!isCreateMode) {
        TextButton(
            onClick = onForgotClick,
            modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.auth_forgot_password))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuthModeChipsAndDivider(
    isCreateMode: Boolean,
    onSelectMode: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            stringResource(R.string.auth_or_with_email),
            style = MonoCodeStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilterChip(
            selected = !isCreateMode,
            onClick = { onSelectMode(false) },
            label = { Text(stringResource(R.string.auth_sign_in)) },
            modifier = Modifier.heightIn(min = 48.dp),
        )
        FilterChip(
            selected = isCreateMode,
            onClick = { onSelectMode(true) },
            label = { Text(stringResource(R.string.auth_create_account)) },
            modifier = Modifier.heightIn(min = 48.dp),
        )
    }
}

@Composable
private fun EmailAuthInputFields(
    isCreateMode: Boolean,
    displayName: String,
    email: String,
    password: String,
    showPassword: Boolean,
    onDisplayNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onToggleShowPassword: () -> Unit,
) {
    if (isCreateMode) {
        OutlinedTextField(
            value = displayName,
            onValueChange = onDisplayNameChange,
            label = { Text(stringResource(R.string.auth_label_display_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = { Text(stringResource(R.string.auth_label_email)) },
        singleLine = true,
        keyboardOptions =
        KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
        ),
        modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.auth_label_password)) },
        singleLine = true,
        visualTransformation =
        if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions =
        KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
        ),
        trailingIcon = {
            IconButton(onClick = onToggleShowPassword, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector =
                    if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription =
                    stringResource(
                        if (showPassword) R.string.auth_cd_hide_password else R.string.auth_cd_show_password,
                    ),
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var resetEmail by rememberSaveable { mutableStateOf(initialEmail) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.auth_reset_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.auth_reset_dialog_desc),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text(stringResource(R.string.auth_label_email)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(resetEmail.trim()) },
                enabled = resetEmail.trim().contains("@"),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.auth_btn_send_reset))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun FossOfflineVaultCard(
    onSaveLocalProfile: (String, String) -> Unit,
) {
    val defaultVaultName = stringResource(R.string.auth_default_vault_name)
    var name by rememberSaveable { mutableStateOf(defaultVaultName) }
    var note by rememberSaveable { mutableStateOf("") }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.auth_vault_card_title), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                stringResource(R.string.auth_vault_card_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.auth_label_local_profile_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.auth_label_household_note)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onSaveLocalProfile(name, note) },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            ) {
                Text(stringResource(R.string.auth_btn_save_local_vault))
            }
        }
    }
}

private fun validateAuthInputs(
    isCreateMode: Boolean,
    displayName: String,
    email: String,
    password: String,
): Int? = when {
    isCreateMode && displayName.trim().length < 2 -> R.string.auth_error_display_name_short
    !email.contains("@") || !email.contains(".") -> R.string.auth_error_invalid_email
    password.isBlank() -> R.string.auth_error_empty_password
    isCreateMode && password.length < 6 -> R.string.auth_error_password_short
    else -> null
}
