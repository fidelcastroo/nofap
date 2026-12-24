package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.UnknownHostException

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Interactive Google Sign-In using Credential Manager with Web Client ID (R.string.default_web_client_id).
 * Strictly one credential option per GetCredentialRequest (API 36 responsiveness).
 */
suspend fun signInWithGoogleInteractive(
    context: Context,
    credentialManager: CredentialManager
): Result<Unit> {
    val activity = context.findActivity()
        ?: return Result.failure(IllegalStateException("Giriş penceresi başlatılamadı (Activity bulunamadı)."))

    val webClientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        return Result.failure(
            IllegalStateException("Google Giriş yapılandırması eksik (default_web_client_id bulunamadı).")
        )
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    return try {
        val credential = credentialManager.getCredential(activity, request).credential
        if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Beklenmeyen kimlik doğrulama türü."))
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
        Result.failure(e)
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialException) {
        Log.e("Auth", "Google Sign-In credential error", e)
        Result.failure(e)
    } catch (e: Exception) {
        Log.e("Auth", "Google Sign-In failed", e)
        Result.failure(e)
    }
}

/**
 * Silent startup auto sign-in. Skipped immediately when Firebase.auth.currentUser != null
 * so offline launches enter the main app without blocking on network.
 */
suspend fun attemptSilentAutoSignIn(
    context: Context,
    credentialManager: CredentialManager
): Boolean {
    if (Firebase.auth.currentUser != null) return true
    val activity = context.findActivity() ?: return false
    val webClientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        return false
    }

    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(webClientId)
        .setAutoSelectEnabled(true)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    return try {
        val credential = credentialManager.getCredential(activity, request).credential
        if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
            true
        } else {
            false
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }
}

/**
 * Re-authenticates current Firebase user using Credential Manager Google Sign-In before destructive account deletion.
 */
suspend fun reauthenticateWithGoogle(
    context: Context,
    credentialManager: CredentialManager
): Result<Unit> {
    val user = Firebase.auth.currentUser
        ?: return Result.failure(IllegalStateException("Aktif oturum bulunamadı."))
    val activity = context.findActivity()
        ?: return Result.failure(IllegalStateException("Yeniden doğrulama penceresi açılamadı."))
    val webClientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        return Result.failure(IllegalStateException("default_web_client_id bulunamadı."))
    }

    val option = GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(option)
        .build()

    return try {
        val credential = credentialManager.getCredential(activity, request).credential
        if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            user.reauthenticate(GoogleAuthProvider.getCredential(idToken, null)).await()
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Beklenmeyen kimlik doğrulama türü."))
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w("Auth", "Reauthentication cancelled: ${e.message}", e)
        Result.failure(e)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e("Auth", "Reauthentication failed", e)
        Result.failure(e)
    }
}

suspend fun signOutUser(credentialManager: CredentialManager) {
    withContext(NonCancellable) {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w("Auth", "Failed to clear credential state: ${e.message}")
        } finally {
            Firebase.auth.signOut()
        }
    }
}

fun isLikelyOfflineError(throwable: Throwable): Boolean {
    return generateSequence(throwable) { it.cause }.any { err ->
        err is FirebaseNetworkException ||
            err is UnknownHostException ||
            err is IOException ||
            (err.message?.contains("network", ignoreCase = true) == true) ||
            (err.message?.contains("offline", ignoreCase = true) == true) ||
            (err.message?.contains("unavailable", ignoreCase = true) == true)
    }
}
