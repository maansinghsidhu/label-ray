package io.appfactory.labelray.platform

import android.content.Context
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import kotlinx.coroutines.flow.StateFlow

enum class AuthProviderMode(val badgeLabel: String) {
    FOSS_LOCAL_ONLY("100% FOSS Local Vault"),
    PLAY_CREDENTIAL_MANAGER_LIVE("Google + Firebase Auth (Live)"),
    PLAY_LOCAL_PREVIEW("Google + Firebase Auth (Preview)"),
}

data class AccountProfile(
    val id: String,
    val displayName: String,
    val email: String?,
    val avatarInitials: String,
    val photoUrl: String? = null,
    val isPreviewAccount: Boolean = false,
    val lastSyncedEpochMs: Long? = null,
)

sealed interface AuthResult {
    data class Success(val profile: AccountProfile) : AuthResult

    data object Cancelled : AuthResult

    data class Error(val message: String) : AuthResult
}

data class AccountAuthState(
    val currentUser: AccountProfile? = null,
    val isSigningIn: Boolean = false,
    val isSyncing: Boolean = false,
    val providerMode: AuthProviderMode,
    val supportsGoogleSignIn: Boolean,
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

    suspend fun signInLocalProfile(
        displayName: String,
        email: String? = null,
    ): AuthResult

    suspend fun syncProfiles(profiles: List<FamilyMemberProfile>): Result<Int>

    suspend fun signOut()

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
