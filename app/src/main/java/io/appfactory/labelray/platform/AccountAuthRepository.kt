package io.appfactory.labelray.platform

import android.content.Context
import androidx.annotation.StringRes
import io.appfactory.labelray.R
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import kotlinx.coroutines.flow.StateFlow

enum class AuthProvider(
    val label: String,
    @StringRes val labelRes: Int,
) {
    NONE("Offline", R.string.auth_provider_none),
    LOCAL_VAULT("On-Device Vault", R.string.auth_provider_local_vault),
    LOCAL_PREVIEW("Offline Preview", R.string.auth_provider_local_preview),
    GOOGLE("Google", R.string.auth_provider_google),
    EMAIL("Email & Password", R.string.auth_provider_email),
}

enum class AuthProviderMode(
    val badgeLabel: String,
    @StringRes val badgeLabelRes: Int,
) {
    FOSS_LOCAL_ONLY("On-Device Vault", R.string.auth_mode_foss_local_only),
    PLAY_CREDENTIAL_MANAGER_LIVE("Cloud Sync", R.string.auth_mode_play_cloud_sync),
    PLAY_LOCAL_PREVIEW("Offline Preview", R.string.auth_mode_play_local_preview),
}

data class AccountProfile(
    val id: String,
    val displayName: String,
    val email: String?,
    val avatarInitials: String,
    val photoUrl: String? = null,
    val provider: AuthProvider = AuthProvider.LOCAL_VAULT,
    val isPreviewAccount: Boolean = false,
    val lastSyncedEpochMs: Long? = null,
    val lastSyncedProfileCount: Int? = null,
)

sealed interface AuthResult {
    data class Success(val profile: AccountProfile) : AuthResult

    data object Cancelled : AuthResult

    data class Error(val message: String) : AuthResult
}

sealed interface DeleteAccountResult {
    data object Success : DeleteAccountResult

    data class RequiresRecentLogin(
        val isGoogleProvider: Boolean,
        val email: String?,
        val message: String,
    ) : DeleteAccountResult

    data class Failure(val message: String) : DeleteAccountResult
}

sealed interface ReauthMethod {
    data class Google(val activityContext: Context) : ReauthMethod

    data class Password(val password: String) : ReauthMethod
}

data class AccountAuthState(
    val currentUser: AccountProfile? = null,
    val isSigningIn: Boolean = false,
    val isSyncing: Boolean = false,
    val isDeletingAccount: Boolean = false,
    val providerMode: AuthProviderMode,
    val supportsGoogleSignIn: Boolean,
    val supportsEmailAuth: Boolean = false,
    val isLiveCloudConfigured: Boolean = false,
    val statusMessage: String? = null,
)

/**
 * Optional account & profile-sync abstraction in `src/main/`.
 * Never blocks instant offline scanning.
 * - `src/foss/`: [FossLocalAccountRepository] (zero Google Play Services / zero Firebase).
 * - `src/play/`: [PlayGoogleAccountAuthRepository] (Credential Manager + Firebase Auth/Firestore,
 *   with automatic Local Preview fallback when `GOOGLE_WEB_CLIENT_ID` or `google-services.json` is absent).
 */
interface AccountAuthRepository {
    val state: StateFlow<AccountAuthState>

    suspend fun signInWithGoogle(
        activityContext: Context,
        previewName: String = "Alex Rivera",
        previewEmail: String = "alex.rivera@gmail.com",
    ): AuthResult

    suspend fun signInWithEmail(
        email: String,
        password: String,
    ): AuthResult

    suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): AuthResult

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun signInLocalProfile(
        displayName: String,
        email: String? = null,
    ): AuthResult

    suspend fun reauthenticate(method: ReauthMethod): Result<Unit>

    suspend fun syncProfiles(profiles: List<FamilyMemberProfile>): Result<Int>

    suspend fun signOut()

    suspend fun deleteAccount(): DeleteAccountResult

    fun clearStatusMessage()
}

internal fun computeInitials(name: String): String {
    val parts = name.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "LR"
        parts.size == 1 -> parts.first().take(2).uppercase()
        else -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
    }
}
