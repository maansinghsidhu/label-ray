package io.appfactory.labelray.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.labelray.BuildConfig
import io.appfactory.labelray.R
import io.appfactory.labelray.platform.DistributionInfo

@Composable
fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    LegalInfoDialog(
        title = stringResource(R.string.legal_privacy_title),
        paragraphs =
        listOf(
            stringResource(R.string.legal_privacy_p1),
            stringResource(R.string.legal_privacy_p2),
            stringResource(
                if (DistributionInfo.IS_FOSS) R.string.legal_privacy_p3_foss else R.string.legal_privacy_p3_play,
            ),
            stringResource(R.string.legal_privacy_p4),
        ),
        onDismiss = onDismiss,
    )
}

@Composable
fun TermsOfServiceDialog(onDismiss: () -> Unit) {
    LegalInfoDialog(
        title = stringResource(R.string.legal_terms_title),
        paragraphs =
        listOf(
            stringResource(R.string.legal_terms_p1),
            stringResource(R.string.legal_terms_p2),
            stringResource(R.string.legal_terms_p3),
        ),
        onDismiss = onDismiss,
    )
}

@Composable
fun OpenSourceLicensesDialog(onDismiss: () -> Unit) {
    LegalInfoDialog(
        title = stringResource(R.string.legal_licenses_title),
        paragraphs =
        listOf(
            stringResource(R.string.legal_licenses_p1),
            stringResource(R.string.legal_licenses_p2),
            stringResource(R.string.legal_licenses_p3),
            stringResource(
                if (DistributionInfo.IS_FOSS) R.string.legal_licenses_p4_foss else R.string.legal_licenses_p4_play,
            ),
        ),
        onDismiss = onDismiss,
    )
}

@Composable
private fun LegalInfoDialog(
    title: String,
    paragraphs: List<String>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (paragraph in paragraphs) {
                    Text(paragraph, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@Composable
fun LogoutConfirmationDialog(
    onConfirmLogout: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_logout_title)) },
        text = {
            Text(
                stringResource(R.string.settings_logout_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onConfirmLogout, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_btn_log_out))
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
fun DeleteAccountStepDialog(
    step: Int,
    isDeleting: Boolean,
    onAdvanceToFinalConfirm: () -> Unit,
    onConfirmPermanentDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = {
            Text(
                stringResource(
                    if (step == 1) {
                        R.string.settings_delete_account_title_step1
                    } else {
                        R.string.settings_delete_account_title_step2
                    },
                ),
            )
        },
        text = {
            Text(
                text =
                stringResource(
                    if (step == 1) {
                        R.string.settings_delete_account_body_step1
                    } else {
                        R.string.settings_delete_account_body_step2
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            if (step == 1) {
                Button(
                    onClick = onAdvanceToFinalConfirm,
                    colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_continue))
                }
            } else {
                Button(
                    onClick = onConfirmPermanentDelete,
                    enabled = !isDeleting,
                    colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        stringResource(
                            if (isDeleting) R.string.settings_deleting else R.string.settings_delete_permanently,
                        ),
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
fun ReauthBeforeDeleteDialog(
    reauth: PendingReauthState,
    onReauthGoogle: () -> Unit,
    onReauthPassword: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!reauth.isWorking) onDismiss() },
        title = { Text(stringResource(R.string.settings_reauth_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(reauth.message, style = MaterialTheme.typography.bodySmall)
                reauth.email?.let { email ->
                    Text(
                        text = stringResource(R.string.settings_reauth_account_format, email),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (!reauth.isGoogleProvider) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.settings_reauth_current_password)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                reauth.errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (reauth.isGoogleProvider) onReauthGoogle() else onReauthPassword(password)
                },
                enabled = !reauth.isWorking && (reauth.isGoogleProvider || password.isNotBlank()),
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    stringResource(
                        when {
                            reauth.isWorking -> R.string.settings_reauth_verifying
                            reauth.isGoogleProvider -> R.string.settings_reauth_verify_google
                            else -> R.string.settings_reauth_verify_delete
                        },
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !reauth.isWorking,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

internal object SettingsExternalActions {
    fun shareApp(context: Context): Boolean {
        val storeUrl = "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
        val shareText = context.getString(R.string.share_app_text, storeUrl)
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_app_subject))
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
        return launchSafely(context, Intent.createChooser(intent, context.getString(R.string.share_app_chooser)))
    }

    fun openRateApp(context: Context): Boolean {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${BuildConfig.APPLICATION_ID}"))
        if (launchSafely(context, marketIntent)) return true
        return openUrl(context, "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}")
    }

    fun sendFeedback(context: Context): Boolean {
        val intent =
            Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf("maanindersinghsidhu@gmail.com"))
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    context.getString(R.string.feedback_email_subject, BuildConfig.VERSION_NAME),
                )
            }
        return launchSafely(
            context,
            Intent.createChooser(intent, context.getString(R.string.settings_btn_send_feedback)),
        )
    }

    fun openManageSubscriptions(context: Context): Boolean = openUrl(
        context = context,
        url = "https://play.google.com/store/account/subscriptions",
    )

    fun openUrl(
        context: Context,
        url: String,
    ): Boolean = launchSafely(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    private fun launchSafely(
        context: Context,
        intent: Intent,
    ): Boolean {
        val prepared = intent.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return try {
            context.startActivity(prepared)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
