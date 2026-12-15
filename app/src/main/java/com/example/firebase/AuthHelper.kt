package com.example.firebase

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
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "PokeMetaAuth"

fun Context?.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

// The Google Services plugin only generates this resource in configured builds.
private fun googleClientId(activity: Activity): String {
    val id = activity.resources.getIdentifier("default_web_client_id", "string", activity.packageName)
    return if (id == 0) "" else activity.getString(id).trim()
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

/**
 * Silent returning-user sign-in via GetGoogleIdOption (one credential option per request for API 36).
 * Returns null quietly if no returning account is cached so the user can tap the Google button.
 */
suspend fun attemptAutoSignIn(activity: Activity): FirebaseUser? {
    val webClientId = googleClientId(activity)
    if (webClientId.isBlank()) return null

    return try {
        val credentialManager = CredentialManager.create(activity)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val response = credentialManager.getCredential(
            context = activity,
            request = request
        )
        exchangeGoogleCredential(response.credential)
    } catch (e: CancellationException) {
        throw e
    } catch (e: NoCredentialException) {
        Log.d(AUTH_TAG, "No returning Google credential cached for silent sign-in.")
        null
    } catch (e: GetCredentialCancellationException) {
        Log.d(AUTH_TAG, "Silent sign-in dismissed.")
        null
    } catch (t: Throwable) {
        Log.w(AUTH_TAG, "Silent Google sign-in skipped (${t.javaClass.simpleName})")
        null
    }
}

/**
 * Explicit interactive "Continuer avec Google" flow using GetSignInWithGoogleOption.
 */
suspend fun onGoogleSignInClicked(activity: Activity): Result<FirebaseUser> {
    val webClientId = googleClientId(activity)
    if (webClientId.isBlank()) {
        return Result.failure(
            IllegalStateException("Configuration OAuth Google manquante (default_web_client_id).")
        )
    }

    return try {
        val credentialManager = CredentialManager.create(activity)
        val signInOption = GetSignInWithGoogleOption.Builder(webClientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        val response = credentialManager.getCredential(
            context = activity,
            request = request
        )
        val user = exchangeGoogleCredential(response.credential)
            ?: return Result.failure(IllegalStateException("Identifiant Google introuvable."))
        Result.success(user)
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialCancellationException) {
        Result.failure(IllegalStateException("Connexion Google annulée."))
    } catch (e: GetCredentialException) {
        Log.e(AUTH_TAG, "CredentialManager Google Sign-In failed")
        Result.failure(
            IllegalStateException(
                "Impossible de se connecter avec Google. Vérifiez qu'un compte Google est configuré sur l'appareil."
            )
        )
    } catch (t: Throwable) {
        Log.e(AUTH_TAG, "Firebase Google Sign-In failed (${t.javaClass.simpleName})")
        Result.failure(IllegalStateException("Connexion Google impossible. Réessaie plus tard."))
    }
}

private suspend fun exchangeGoogleCredential(credential: androidx.credentials.Credential): FirebaseUser? {
    if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCred = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
        val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
        return authResult.user
    }
    return null
}

/**
 * Safe sign-out wrapped in NonCancellable so credential clearing always completes even if UI unmounts.
 */
suspend fun signOutUser(context: Context) {
    withContext(NonCancellable) {
        runCatching {
            Firebase.auth.signOut()
        }.onFailure { Log.w(AUTH_TAG, "Firebase signOut error") }

        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }.onFailure { Log.w(AUTH_TAG, "ClearCredentialState error") }
    }
}
