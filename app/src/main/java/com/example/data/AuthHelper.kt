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
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

private tailrec fun Context?.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

/**
 * Resolves the Firebase-generated default_web_client_id at runtime so builds
 * succeed even when google-services.json is absent (such as on fresh CI runners).
 */
internal fun isFirebaseInitialized(context: Context): Boolean {
  val appContext = context.applicationContext
  return runCatching {
    if (FirebaseApp.getApps(appContext).isNotEmpty()) {
      true
    } else {
      FirebaseApp.initializeApp(appContext) != null
    }
  }.getOrDefault(false)
}

private fun hasGoogleAppIdResource(context: Context): Boolean {
  val resId = context.resources.getIdentifier(
    "google_app_id",
    "string",
    context.packageName,
  )
  return resId != 0 && runCatching { context.getString(resId) }.getOrNull().isNullOrBlank().not()
}

private fun resolveDefaultWebClientId(context: Context): String? {
  val resId = context.resources.getIdentifier(
    "default_web_client_id",
    "string",
    context.packageName,
  )
  if (resId == 0) return null
  return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { auth ->
    trySend(auth.currentUser)
  }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

/**
 * Silent startup Google auto sign-in using exactly one GetGoogleIdOption per request.
 */
fun attemptAutoSignIn(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: (FirebaseUser) -> Unit,
  onUnauthenticated: () -> Unit,
  scope: CoroutineScope,
) {
  if (!isFirebaseInitialized(context)) {
    onUnauthenticated()
    return
  }
  val existing = runCatching { Firebase.auth.currentUser }.getOrNull()
  if (existing != null) {
    onAuthSuccess(existing)
    return
  }
  val activity = context.findActivity() ?: run {
    onUnauthenticated()
    return
  }
  val clientId = resolveDefaultWebClientId(context) ?: run {
    onUnauthenticated()
    return
  }
  val googleIdOption = GetGoogleIdOption.Builder()
    .setFilterByAuthorizedAccounts(true)
    .setServerClientId(clientId)
    .setAutoSelectEnabled(true)
    .build()
  val request = GetCredentialRequest.Builder()
    .addCredentialOption(googleIdOption)
    .build()
  scope.launch {
    try {
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        val result = Firebase.auth
          .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
          .await()
        val user = result.user
        if (user != null) onAuthSuccess(user) else onUnauthenticated()
      } else {
        onUnauthenticated()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      onUnauthenticated()
    }
  }
}

/**
 * Interactive Google Sign-In using exactly one GetSignInWithGoogleOption per request.
 */
fun onGoogleSignInClicked(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: (FirebaseUser) -> Unit,
  onAuthError: (String) -> Unit,
  scope: CoroutineScope,
  onAuthCancelled: () -> Unit = {},
) {
  val activity = context.findActivity() ?: run {
    onAuthError("Unable to launch Google Sign-In without an Activity context")
    return
  }
  if (!isFirebaseInitialized(context)) {
    val msg = if (!hasGoogleAppIdResource(context)) {
      "এই APK-তে google-services.json নেই (GitHub বিল্ডে ফাইলটি যুক্ত হয়নি)।"
    } else {
      "Firebase চালু হতে পারেনি। অনুগ্রহ করে অ্যাপটি আবার ইনস্টল করুন।"
    }
    onAuthError(msg)
    return
  }
  val clientId = resolveDefaultWebClientId(context) ?: run {
    onAuthError("Google Sign-In কনফিগারেশন পাওয়া যায়নি (default_web_client_id নেই)।")
    return
  }
  val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
  val request = GetCredentialRequest.Builder()
    .addCredentialOption(signInOption)
    .build()
  scope.launch {
    try {
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        val result = Firebase.auth
          .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
          .await()
        val user = result.user
        if (user != null) {
          onAuthSuccess(user)
        } else {
          onAuthError("Sign-in succeeded without user profile")
        }
      } else {
        onAuthError("Unexpected credential type")
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
      onAuthCancelled()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(AUTH_TAG, "Google Sign-In failed", e)
      onAuthError(e.localizedMessage ?: "Sign in failed")
    }
  }
}

/**
 * Signs out of Firebase Auth and clears Credential Manager state cleanly inside NonCancellable.
 */
fun signOutUser(
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onSignOutComplete: () -> Unit = {},
) {
  scope.launch {
    withContext(NonCancellable) {
      try {
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
      } finally {
        runCatching { Firebase.auth.signOut() }
        onSignOutComplete()
      }
    }
  }
}
