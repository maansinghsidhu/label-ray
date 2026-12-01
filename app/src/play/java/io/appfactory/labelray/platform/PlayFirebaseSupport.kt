package io.appfactory.labelray.platform

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import io.appfactory.labelray.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import java.security.MessageDigest
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal object PlayFirebaseEnv {
    val EMAIL_PATTERN = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    fun isRobolectricHost(): Boolean = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    fun configuredTenantId(): String = BuildConfig.FIREBASE_TENANT_ID.trim()

    fun configuredFirestoreDatabaseId(): String = BuildConfig.FIRESTORE_DATABASE_ID.trim()

    fun resolveWebClientId(context: Context): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) {
            return BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        }
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId).trim() else ""
    }

    fun ensureFirebaseInitialized(context: Context): Boolean {
        if (isRobolectricHost()) return false
        if (FirebaseApp.getApps(context).isNotEmpty()) return true
        return try {
            FirebaseApp.initializeApp(context) != null
        } catch (_: IllegalStateException) {
            false
        }
    }

    fun isLiveFirebaseReady(context: Context): Boolean {
        val configured = configuredTenantId().isNotEmpty() && configuredFirestoreDatabaseId().isNotEmpty()
        return configured && ensureFirebaseInitialized(context)
    }

    fun tenantAuth(): FirebaseAuth {
        val tenantId = configuredTenantId()
        check(tenantId.isNotEmpty()) { "FIREBASE_TENANT_ID must be configured for Play flavor." }
        return FirebaseAuth.getInstance().apply {
            if (this.tenantId != tenantId) {
                setTenantId(tenantId)
            }
        }
    }

    fun namedFirestore(): FirebaseFirestore {
        val dbId = configuredFirestoreDatabaseId()
        check(dbId.isNotEmpty()) { "FIRESTORE_DATABASE_ID must be configured for Play flavor." }
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
    }

    fun resolveProvider(user: FirebaseUser?): AuthProvider = when {
        user == null -> AuthProvider.NONE
        user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID } -> AuthProvider.GOOGLE
        user.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID } -> AuthProvider.EMAIL
        else -> AuthProvider.EMAIL
    }

    fun hashedNonce(): String {
        val raw = UUID.randomUUID().toString()
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    tailrec fun unwrapActivity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> unwrapActivity(context.baseContext)
        else -> null
    }
}

internal object PlayAuthErrorMapper {
    fun map(error: Throwable): String = when (error) {
        is GetCredentialCancellationException -> "Google Sign-In was canceled."
        is NoCredentialException ->
            "No Google account is saved on this device yet. Try Email Sign-In or continue offline."
        is GetCredentialException ->
            "Unable to sign in with Google right now. Try Email Sign-In or continue offline."
        is FirebaseAuthWeakPasswordException ->
            "Choose a stronger password with at least 6 characters."
        is FirebaseAuthUserCollisionException ->
            "An account with this email already exists. Try signing in instead."
        is FirebaseAuthInvalidUserException ->
            "No LabelRay account was found for that email address."
        is FirebaseAuthInvalidCredentialsException ->
            "That email or password didn't match. Please check and try again."
        is FirebaseAuthRecentLoginRequiredException ->
            "For your security, please verify your sign-in before deleting your account."
        is FirebaseAuthException -> mapAuthCode(error.errorCode)
        is FirebaseNetworkException ->
            "You appear to be offline. Connect to the internet or continue scanning offline."
        is FirebaseTooManyRequestsException ->
            "Too many attempts right now. Please wait a minute and try again."
        is FirebaseFirestoreException -> mapFirestoreCode(error.code)
        is FirebaseException ->
            "Cloud service is temporarily unavailable. Your on-device scans and profiles remain safe."
        is IllegalArgumentException -> error.message ?: "Please check the entered fields and try again."
        is SecurityException ->
            "Google sign-in services are unavailable on this device. Try Email Sign-In or continue offline."
        else -> "Something went wrong while contacting cloud sync. Please try again."
    }

    private fun mapAuthCode(code: String): String = when (code) {
        "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
        "ERROR_USER_DISABLED" -> "This account has been disabled."
        "ERROR_OPERATION_NOT_ALLOWED" -> "This sign-in option is currently unavailable."
        "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a moment and try again."
        else -> "Unable to complete sign-in. Please check your connection and try again."
    }

    private fun mapFirestoreCode(code: FirebaseFirestoreException.Code): String = when (code) {
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Cloud sync is offline right now. Your on-device profiles remain saved locally."
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Please sign in again to refresh your cloud sync session."
        else -> "Cloud sync couldn't complete right now. Please try again shortly."
    }
}

internal suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exc ->
        if (cont.isActive) cont.resumeWithException(exc)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}
