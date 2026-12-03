package com.example.data.firebase

import android.app.Activity
import android.content.Context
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object AuthManager {
    private const val TAG = "Auth"

    fun authStateFlow(auth: FirebaseAuth?): Flow<FirebaseUser?> {
        if (auth == null) return flowOf(null)
        return callbackFlow {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                trySend(firebaseAuth.currentUser)
            }
            auth.addAuthStateListener(listener)
            awaitClose { auth.removeAuthStateListener(listener) }
        }
    }

    fun attemptAutoSignIn(
        context: Context,
        auth: FirebaseAuth?,
        scope: CoroutineScope,
        onAuthSuccess: (FirebaseUser) -> Unit,
        onUnauthenticated: () -> Unit
    ) {
        if (auth == null || !FirebaseConfigHelper.isGoogleSignInConfigured(context)) {
            onUnauthenticated()
            return
        }
        val existing = auth.currentUser
        if (existing != null) {
            onAuthSuccess(existing)
            return
        }
        val clientId = FirebaseConfigHelper.getWebClientId(context)
        if (clientId.isNullOrBlank()) {
            onUnauthenticated()
            return
        }
        val credentialManager = CredentialManager.create(context)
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
                val result = credentialManager.getCredential(context, request)
                val cred = result.credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val authResult = auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    val user = authResult.user
                    if (user != null) onAuthSuccess(user) else onUnauthenticated()
                } else {
                    onUnauthenticated()
                }
            } catch (e: Exception) {
                Log.d(TAG, "Silent auto sign-in skipped: ${e.message}")
                onUnauthenticated()
            }
        }
    }

    fun signInWithGoogleInteractive(
        activity: Activity,
        auth: FirebaseAuth?,
        scope: CoroutineScope,
        onAuthSuccess: (FirebaseUser) -> Unit,
        onAuthCancelled: () -> Unit,
        onAuthError: (String) -> Unit
    ) {
        if (auth == null || !FirebaseConfigHelper.isFirebaseInitialized(activity)) {
            onAuthError("Firebase is not initialized yet. Add google-services.json first.")
            return
        }
        val clientId = FirebaseConfigHelper.getWebClientId(activity)
        if (clientId.isNullOrBlank()) {
            onAuthError("Google Sign-In OAuth client ID is missing in configuration.")
            return
        }
        val credentialManager = CredentialManager.create(activity)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val result = credentialManager.getCredential(activity, request)
                val cred = result.credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val authResult = auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    val user = authResult.user
                    if (user != null) {
                        onAuthSuccess(user)
                    } else {
                        onAuthError("Google authentication returned no user")
                    }
                } else {
                    onAuthError("Unexpected credential type received")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Google Sign-In failed")
            }
        }
    }

    fun signInWithEmail(
        auth: FirebaseAuth?,
        email: String,
        password: String,
        scope: CoroutineScope,
        onSuccess: (FirebaseUser) -> Unit,
        onError: (String) -> Unit
    ) {
        if (auth == null) {
            onError("Firebase Auth is not initialized")
            return
        }
        scope.launch {
            try {
                val res = auth.signInWithEmailAndPassword(email.trim(), password).await()
                val user = res.user
                if (user != null) onSuccess(user) else onError("Authentication failed")
            } catch (e: Exception) {
                Log.e(TAG, "Email sign-in failed", e)
                onError(e.localizedMessage ?: "Sign-in failed")
            }
        }
    }

    fun registerWithEmail(
        auth: FirebaseAuth?,
        displayName: String,
        email: String,
        password: String,
        scope: CoroutineScope,
        onSuccess: (FirebaseUser) -> Unit,
        onError: (String) -> Unit
    ) {
        if (auth == null) {
            onError("Firebase Auth is not initialized")
            return
        }
        scope.launch {
            try {
                val res = auth.createUserWithEmailAndPassword(email.trim(), password).await()
                val user = res.user
                if (user != null) {
                    if (displayName.isNotBlank()) {
                        val updateReq = UserProfileChangeRequest.Builder()
                            .setDisplayName(displayName.trim())
                            .build()
                        runCatching { user.updateProfile(updateReq).await() }
                    }
                    runCatching { user.sendEmailVerification().await() }
                    onSuccess(user)
                } else {
                    onError("Account creation failed")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Email registration failed", e)
                onError(e.localizedMessage ?: "Registration failed")
            }
        }
    }

    fun sendPasswordReset(
        auth: FirebaseAuth?,
        email: String,
        scope: CoroutineScope,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (auth == null) {
            onError("Firebase Auth is not initialized")
            return
        }
        scope.launch {
            try {
                auth.sendPasswordResetEmail(email.trim()).await()
                onSuccess()
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Password reset failed")
            }
        }
    }

    fun sendVerificationEmail(
        auth: FirebaseAuth?,
        scope: CoroutineScope,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val user = auth?.currentUser
        if (user == null) {
            onError("Not signed in")
            return
        }
        scope.launch {
            try {
                user.sendEmailVerification().await()
                onSuccess()
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Failed to send verification email")
            }
        }
    }

    fun reloadUser(
        auth: FirebaseAuth?,
        scope: CoroutineScope,
        onComplete: (FirebaseUser?) -> Unit
    ) {
        val user = auth?.currentUser
        if (user == null) {
            onComplete(null)
            return
        }
        scope.launch {
            runCatching { user.reload().await() }
            onComplete(auth.currentUser)
        }
    }

    fun signOut(
        context: Context,
        auth: FirebaseAuth?,
        scope: CoroutineScope,
        onComplete: () -> Unit = {}
    ) {
        val credentialManager = CredentialManager.create(context)
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    auth?.signOut()
                    onComplete()
                }
            }
        }
    }
}
