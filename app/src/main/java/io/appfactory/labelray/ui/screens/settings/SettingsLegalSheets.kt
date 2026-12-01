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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.labelray.BuildConfig
import io.appfactory.labelray.platform.DistributionInfo

@Composable
fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    LegalInfoDialog(
        title = "Privacy Policy",
        paragraphs =
        listOf(
            "On-Device Scanning First: Camera OCR, barcode decoding, ingredient matching, and the " +
                "4,550+ term catalog run 100% on your device. Camera frames never leave your phone.",
            "Zero Ads & Zero Trackers: LabelRay contains no advertising SDKs, no behavioral analytics, " +
                "and no third-party tracking libraries.",
            if (DistributionInfo.IS_FOSS) {
                "Open-Source Offline Mode: This FOSS build declares zero internet permission. Saved scans, " +
                    "family profiles, and JSON backups stay exclusively in local device storage."
            } else {
                "Optional Cloud Sync (Play Build): Account sign-in is strictly optional. If you sign in with " +
                    "Google or Email, only your dietary family profiles are synced to your isolated LabelRay " +
                    "cloud workspace (database: label-ray). You can log out or permanently delete your cloud " +
                    "account and synced profile data anytime from Settings."
            },
            "Local Storage Control: You can export your local profiles and scan history as JSON, clear cached " +
                "scan history, or delete your account directly from Settings.",
        ),
        onDismiss = onDismiss,
    )
}

@Composable
fun TermsOfServiceDialog(onDismiss: () -> Unit) {
    LegalInfoDialog(
        title = "Terms of Service",
        paragraphs =
        listOf(
            "Informational Use Only: LabelRay provides ingredient highlighting, E-number explanations, and " +
                "dietary organization as convenience aids only. It is NOT a medical device, clinical allergy " +
                "test, or religious certification service.",
            "Verification Responsibility: OCR recognition can be affected by lighting, glare, curved " +
                "packaging, or print quality, and manufacturers can change formulations at any time. Always " +
                "inspect the physical product label before purchasing or consuming.",
            "Plans & Licensing: Core scanning, glossary search, and presets are free to use without sign-in. " +
                "Pro features unlock optional convenience tools. LabelRay's source code is licensed under " +
                "Apache License 2.0.",
        ),
        onDismiss = onDismiss,
    )
}

@Composable
fun OpenSourceLicensesDialog(onDismiss: () -> Unit) {
    LegalInfoDialog(
        title = "Open-Source Licenses",
        paragraphs =
        listOf(
            "LabelRay — Apache License 2.0",
            "Jetpack Compose, Material 3, CameraX, Room, DataStore & Navigation — Apache License 2.0",
            "Plus Jakarta Sans & JetBrains Mono Fonts — SIL Open Font License 1.1",
            if (DistributionInfo.IS_FOSS) {
                "Tesseract4Android & tessdata_fast (eng) & ZXing Core — Apache License 2.0"
            } else {
                "Kotlinx Serialization & Coroutines — Apache License 2.0"
            },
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
                Text("Close")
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
        title = { Text("Log Out of Account?") },
        text = {
            Text(
                "Your saved scans, local barcode memory, and dietary profiles stay safely on this device. " +
                    "Cloud profile sync will pause until you sign back in.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onConfirmLogout, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Log Out")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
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
            Text(if (step == 1) "Delete Account?" else "Confirm Permanent Deletion")
        },
        text = {
            Text(
                text =
                if (step == 1) {
                    "Deleting your account permanently removes your LabelRay login and all synced " +
                        "cloud family profiles. Local on-device scans remain on your phone unless you clear them."
                } else {
                    "This action cannot be undone. Your cloud profile backup and authentication credentials " +
                        "will be permanently erased right now."
                },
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
                    Text("Continue")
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
                    Text(if (isDeleting) "Deleting..." else "Delete Permanently")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Cancel")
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
        title = { Text("Verify Your Sign-In") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(reauth.message, style = MaterialTheme.typography.bodySmall)
                reauth.email?.let { email ->
                    Text(
                        text = "Account: $email",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (!reauth.isGoogleProvider) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Current Password") },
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
                    when {
                        reauth.isWorking -> "Verifying..."
                        reauth.isGoogleProvider -> "Verify with Google"
                        else -> "Verify & Delete"
                    },
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !reauth.isWorking,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Cancel")
            }
        },
    )
}

internal object SettingsExternalActions {
    fun shareApp(context: Context): Boolean {
        val shareText =
            "Check food & cosmetic ingredient labels offline with LabelRay: " +
                "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "LabelRay Ingredient Scanner")
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
        return launchSafely(context, Intent.createChooser(intent, "Share LabelRay"))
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
                putExtra(Intent.EXTRA_EMAIL, arrayOf("support@appfactory.io"))
                putExtra(Intent.EXTRA_SUBJECT, "LabelRay Feedback (v${BuildConfig.VERSION_NAME})")
            }
        return launchSafely(context, Intent.createChooser(intent, "Send Feedback"))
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
