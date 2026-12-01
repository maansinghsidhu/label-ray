package io.appfactory.labelray.platform

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import kotlinx.coroutines.CancellationException

private const val MIN_PASSWORD_LENGTH = 6
private const val RECENT_LOGIN_WINDOW_MS = 4 * 60 * 1000L

internal data class PlayCloudRuntimeConfig(
    val webClientId: String,
    val hasLiveFirebase: Boolean,
    val hasLiveGoogle: Boolean,
)

internal data class PlayEmailAuthRequest(
    val email: String,
    val password: String,
    val isCreate: Boolean,
    val cleanName: String,
)

internal fun validateEmailPassword(
    email: String,
    password: String,
    requireStrongLength: Boolean,
): String? = when {
    !PlayFirebaseEnv.EMAIL_PATTERN.matches(email) -> "Please enter a valid email address."
    password.isBlank() -> "Please enter your password."
    requireStrongLength && password.length < MIN_PASSWORD_LENGTH ->
        "Password must be at least $MIN_PASSWORD_LENGTH characters."
    else -> null
}

internal suspend fun requestGoogleTokenCredential(
    activity: Activity,
    webClientId: String,
): GoogleIdTokenCredential {
    val option =
        GetSignInWithGoogleOption
            .Builder(webClientId)
            .setNonce(PlayFirebaseEnv.hashedNonce())
            .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
    val response = CredentialManager.create(activity).getCredential(activity, request)
    val custom = response.credential as? CustomCredential
    if (custom?.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        throw IllegalStateException("Unsupported credential type returned.")
    }
    return GoogleIdTokenCredential.createFrom(custom.data)
}

internal suspend fun clearRemoteGoogleAndFirebaseSessions(appContext: Context) {
    runCatching {
        if (PlayFirebaseEnv.isLiveFirebaseReady(appContext)) {
            PlayFirebaseEnv.tenantAuth().signOut()
        }
    }
    try {
        if (!PlayFirebaseEnv.isRobolectricHost()) {
            CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: ClearCredentialException) {
        // Non-fatal credential clear fallback
    } catch (_: SecurityException) {
        // Non-fatal on devices without Play Services credential provider
    }
}

internal suspend fun signInGoogleLive(
    activity: Activity,
    webClientId: String,
    store: PlayAccountStoreHelper,
    updateState: (AccountAuthState.() -> AccountAuthState) -> Unit,
): AuthResult = try {
    val googleCred = requestGoogleTokenCredential(activity, webClientId)
    val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
    val authResult = PlayFirebaseEnv.tenantAuth().signInWithCredential(firebaseCred).awaitTask()
    val fbUser = authResult.user ?: throw IllegalStateException("Missing signed-in Google user")
    val profile =
        completeFirebaseSignIn(
            user = fbUser,
            provider = AuthProvider.GOOGLE,
            store = store,
            fallbackName = googleCred.displayName,
            fallbackPhotoUrl = googleCred.profilePictureUri?.toString(),
        )
    updateState {
        copy(
            currentUser = profile,
            isSigningIn = false,
            statusMessage = "Signed in with Google for cloud backup.",
        )
    }
    AuthResult.Success(profile)
} catch (e: CancellationException) {
    throw e
} catch (_: GetCredentialCancellationException) {
    updateState { copy(isSigningIn = false, statusMessage = "Google Sign-In canceled.") }
    AuthResult.Cancelled
} catch (_: GoogleIdTokenParsingException) {
    val msg = "Google sign-in credential could not be verified. Please try again."
    updateState { copy(isSigningIn = false, statusMessage = msg) }
    AuthResult.Error(msg)
} catch (e: GetCredentialException) {
    val msg = PlayAuthErrorMapper.map(e)
    updateState { copy(isSigningIn = false, statusMessage = msg) }
    AuthResult.Error(msg)
} catch (e: FirebaseException) {
    val msg = PlayAuthErrorMapper.map(e)
    updateState { copy(isSigningIn = false, statusMessage = msg) }
    AuthResult.Error(msg)
} catch (e: IllegalStateException) {
    val msg = PlayAuthErrorMapper.map(e)
    updateState { copy(isSigningIn = false, statusMessage = msg) }
    AuthResult.Error(msg)
} catch (e: SecurityException) {
    val msg = PlayAuthErrorMapper.map(e)
    updateState { copy(isSigningIn = false, statusMessage = msg) }
    AuthResult.Error(msg)
}

internal suspend fun completeFirebaseSignIn(
    user: FirebaseUser,
    provider: AuthProvider,
    store: PlayAccountStoreHelper,
    fallbackName: String? = null,
    fallbackPhotoUrl: String? = null,
): AccountProfile {
    val resolvedName =
        fallbackName?.takeIf { it.isNotBlank() }
            ?: user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "LabelRay Member"
    val profile =
        AccountProfile(
            id = user.uid,
            displayName = resolvedName,
            email = user.email,
            avatarInitials = computeInitials(resolvedName),
            photoUrl = user.photoUrl?.toString() ?: fallbackPhotoUrl,
            provider = provider,
            isPreviewAccount = false,
        )
    store.saveSession(profile, System.currentTimeMillis())
    return profile
}

internal suspend fun activateLocalPreviewProfile(
    previewName: String,
    previewEmail: String,
    provider: AuthProvider,
    store: PlayAccountStoreHelper,
): AccountProfile {
    val cleanName = previewName.trim().ifEmpty { "Alex Rivera" }.take(64)
    val cleanEmail = previewEmail.trim().ifEmpty { "alex.rivera@gmail.com" }.take(120)
    val now = System.currentTimeMillis()
    val profile =
        AccountProfile(
            id = "play-preview-uid",
            displayName = cleanName,
            email = cleanEmail,
            avatarInitials = computeInitials(cleanName),
            provider = provider,
            isPreviewAccount = true,
            lastSyncedEpochMs = now,
        )
    store.saveSession(profile, now)
    return profile
}

internal suspend fun performFirebaseEmailAuth(
    request: PlayEmailAuthRequest,
    store: PlayAccountStoreHelper,
): Pair<AccountProfile, String> {
    val auth = PlayFirebaseEnv.tenantAuth()
    val res =
        if (request.isCreate) {
            auth.createUserWithEmailAndPassword(request.email, request.password).awaitTask()
        } else {
            auth.signInWithEmailAndPassword(request.email, request.password).awaitTask()
        }
    val user = res.user ?: throw IllegalStateException("Missing authenticated user")
    if (request.isCreate && request.cleanName.isNotBlank()) {
        val profileReq = UserProfileChangeRequest.Builder().setDisplayName(request.cleanName).build()
        runCatching { user.updateProfile(profileReq).awaitTask() }
    }
    val msg = if (request.isCreate) "Account created for cloud backup." else "Signed in to cloud backup."
    val profile =
        completeFirebaseSignIn(
            user = user,
            provider = AuthProvider.EMAIL,
            store = store,
            fallbackName = request.cleanName.ifBlank { null },
        )
    return profile to msg
}

internal suspend fun reauthenticatePlayAccount(
    method: ReauthMethod,
    config: PlayCloudRuntimeConfig,
    store: PlayAccountStoreHelper,
): Result<Unit> = when (method) {
    is ReauthMethod.Google -> {
        val activity = PlayFirebaseEnv.unwrapActivity(method.activityContext)
        if (!config.hasLiveGoogle || activity == null) {
            store.persistLastAuthTimestamp(System.currentTimeMillis())
            Result.success(Unit)
        } else {
            runCatchingReauth {
                val user = PlayFirebaseEnv.tenantAuth().currentUser
                if (user == null) {
                    Result.failure(IllegalStateException("Please sign in first."))
                } else {
                    val googleCred = requestGoogleTokenCredential(activity, config.webClientId)
                    user.reauthenticate(GoogleAuthProvider.getCredential(googleCred.idToken, null)).awaitTask()
                    store.persistLastAuthTimestamp(System.currentTimeMillis())
                    Result.success(Unit)
                }
            }
        }
    }
    is ReauthMethod.Password -> {
        if (method.password.isBlank()) {
            Result.failure(IllegalArgumentException("Please enter your password to confirm."))
        } else if (!config.hasLiveFirebase) {
            store.persistLastAuthTimestamp(System.currentTimeMillis())
            Result.success(Unit)
        } else {
            runCatchingReauth {
                val user = PlayFirebaseEnv.tenantAuth().currentUser
                val userEmail = user?.email?.takeIf { it.isNotBlank() }
                if (user == null) {
                    Result.failure(IllegalStateException("Please sign in first."))
                } else if (userEmail == null) {
                    Result.failure(IllegalStateException("No email address linked to this account."))
                } else {
                    user.reauthenticate(EmailAuthProvider.getCredential(userEmail, method.password)).awaitTask()
                    store.persistLastAuthTimestamp(System.currentTimeMillis())
                    Result.success(Unit)
                }
            }
        }
    }
}

private inline fun runCatchingReauth(block: () -> Result<Unit>): Result<Unit> = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (e: GetCredentialException) {
    Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
} catch (_: GoogleIdTokenParsingException) {
    Result.failure(IllegalStateException("Google verification could not be completed."))
} catch (e: FirebaseException) {
    Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
} catch (e: IllegalStateException) {
    Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
}

internal suspend fun deleteLiveFirebaseAccount(
    appContext: Context,
    store: PlayAccountStoreHelper,
    onDeleted: () -> Unit,
): DeleteAccountResult {
    val user =
        PlayFirebaseEnv.tenantAuth().currentUser
            ?: return DeleteAccountResult.Failure("No signed-in cloud account found.")
    val isGoogle = PlayFirebaseEnv.resolveProvider(user) == AuthProvider.GOOGLE
    val freshestAuthMs = maxOf(user.metadata?.lastSignInTimestamp ?: 0L, store.readLastAuthTimestamp())
    if (freshestAuthMs <= 0L || (System.currentTimeMillis() - freshestAuthMs) > RECENT_LOGIN_WINDOW_MS) {
        return DeleteAccountResult.RequiresRecentLogin(
            isGoogleProvider = isGoogle,
            email = user.email,
            message = "For your security, please verify your sign-in before deleting your account.",
        )
    }
    val firestoreResult = PlayFirestoreProfileSync.deleteAllUserProfiles(user.uid)
    if (firestoreResult.isFailure) {
        val friendly =
            firestoreResult.exceptionOrNull()?.let { PlayAuthErrorMapper.map(it) }
                ?: "Couldn't delete your synced cloud profiles right now. Please try again."
        return DeleteAccountResult.Failure(friendly)
    }
    return try {
        user.delete().awaitTask()
        val targetVersion = store.writeVersion.incrementAndGet()
        clearRemoteGoogleAndFirebaseSessions(appContext)
        store.clearAll()
        if (store.writeVersion.get() == targetVersion) {
            onDeleted()
        }
        DeleteAccountResult.Success
    } catch (e: CancellationException) {
        throw e
    } catch (_: FirebaseAuthRecentLoginRequiredException) {
        DeleteAccountResult.RequiresRecentLogin(
            isGoogleProvider = isGoogle,
            email = user.email,
            message = "Please verify your sign-in again to finish deleting your account.",
        )
    } catch (e: FirebaseException) {
        DeleteAccountResult.Failure(PlayAuthErrorMapper.map(e))
    }
}

internal suspend fun executeLiveProfileSync(
    current: AccountProfile,
    profiles: List<FamilyMemberProfile>,
    now: Long,
    store: PlayAccountStoreHelper,
): Result<Int> {
    val activeUid = PlayFirebaseEnv.tenantAuth().currentUser?.uid
    if (activeUid.isNullOrBlank() || activeUid != current.id) {
        return Result.failure(IllegalStateException("Please sign in again to sync your profiles."))
    }
    val syncRes = PlayFirestoreProfileSync.syncProfiles(activeUid, profiles, now)
    syncRes.onSuccess { count -> store.persistSyncedMetadata(now, count) }
    return syncRes
}
