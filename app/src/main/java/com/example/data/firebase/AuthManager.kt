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
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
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
        if (auth == null || !FirebaseConfigHelper.isFirebaseInitialized(context)) {
            onUnauthenticated()
            return
        }
        val existing = auth.currentUser
        if (existing != null) {
            onAuthSuccess(existing)
            return
        }

        // Check for any pending Firebase OAuth redirect result first
        val pendingTask = auth.pendingAuthResult
        if (pendingTask != null) {
            scope.launch {
                val res = runCatching { pendingTask.await() }.getOrNull()
                val pendingUser = res?.user
                if (pendingUser != null) {
                    onAuthSuccess(pendingUser)
                    return@launch
                }
                trySilentCredentialManager(context, auth, scope, onAuthSuccess, onUnauthenticated)
            }
        } else {
            trySilentCredentialManager(context, auth, scope, onAuthSuccess, onUnauthenticated)
        }
    }

    private fun trySilentCredentialManager(
        context: Context,
        auth: FirebaseAuth,
        scope: CoroutineScope,
        onAuthSuccess: (FirebaseUser) -> Unit,
        onUnauthenticated: () -> Unit
    ) {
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
        createNewAccountPrompt: Boolean = false,
        isArabic: Boolean = true,
        onAuthSuccess: (FirebaseUser) -> Unit,
        onAuthCancelled: () -> Unit,
        onAuthError: (String) -> Unit
    ) {
        val resolvedAuth = auth ?: FirebaseConfigHelper.getAuthOrNull(activity)
        if (resolvedAuth == null || !FirebaseConfigHelper.isFirebaseInitialized(activity)) {
            onAuthError(
                if (isArabic) "تعذر تهيئة خدمة المصادقة السحابية" else "Firebase Authentication is not initialized"
            )
            return
        }

        val clientId = FirebaseConfigHelper.getWebClientId(activity)
        val credentialManager = CredentialManager.create(activity)

        scope.launch {
            // Tier 1: Credential Manager "Sign In With Google" button flow
            if (!clientId.isNullOrBlank() && !createNewAccountPrompt) {
                try {
                    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                    val request = GetCredentialRequest.Builder()
                        .addCredentialOption(signInOption)
                        .build()
                    val result = credentialManager.getCredential(activity, request)
                    val cred = result.credential
                    if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                        val authResult = resolvedAuth.signInWithCredential(
                            GoogleAuthProvider.getCredential(token, null)
                        ).await()
                        val user = authResult.user
                        if (user != null) {
                            onAuthSuccess(user)
                            return@launch
                        }
                    }
                } catch (e: GetCredentialCancellationException) {
                    Log.w(TAG, "Google Sign-In cancelled at Tier 1: ${e.message}")
                    onAuthCancelled()
                    return@launch
                } catch (e: Exception) {
                    Log.w(TAG, "Tier 1 CredentialManager SiWG fallback triggered: ${e.message}")
                }
            }

            // Tier 2: Credential Manager GetGoogleIdOption (supports new & authorized Google accounts)
            if (!clientId.isNullOrBlank()) {
                try {
                    val googleIdOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(clientId)
                        .setAutoSelectEnabled(false)
                        .build()
                    val request = GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build()
                    val result = credentialManager.getCredential(activity, request)
                    val cred = result.credential
                    if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                        val authResult = resolvedAuth.signInWithCredential(
                            GoogleAuthProvider.getCredential(token, null)
                        ).await()
                        val user = authResult.user
                        if (user != null) {
                            onAuthSuccess(user)
                            return@launch
                        }
                    }
                } catch (e: GetCredentialCancellationException) {
                    Log.w(TAG, "Google Sign-In cancelled at Tier 2: ${e.message}")
                    onAuthCancelled()
                    return@launch
                } catch (e: Exception) {
                    Log.w(TAG, "Tier 2 CredentialManager fallback to Firebase Web OAuth: ${e.message}")
                }
            }

            // Tier 3: Official Firebase OAuthProvider ("google.com") Chrome Custom Tabs flow.
            // Works universally across Android devices, custom ROMs, and GitHub APK builds without Play Services Credential quirks.
            try {
                val provider = OAuthProvider.newBuilder("google.com")
                    .setScopes(listOf("email", "profile"))
                    .addCustomParameter(
                        "prompt",
                        if (createNewAccountPrompt) "select_account consent" else "select_account"
                    )
                    .build()

                val pending = resolvedAuth.pendingAuthResult
                val authResult = if (pending != null) {
                    pending.await()
                } else {
                    resolvedAuth.startActivityForSignInWithProvider(activity, provider).await()
                }
                val user = authResult.user
                if (user != null) {
                    onAuthSuccess(user)
                } else {
                    onAuthError(if (isArabic) "لم تُرجع مصادقة Google بيانات الحساب" else "Google authentication returned no user")
                }
            } catch (e: Exception) {
                val msg = e.message.orEmpty()
                if (msg.contains("cancel", ignoreCase = true) || msg.contains("WEB_CONTEXT_CANCELED", ignoreCase = true)) {
                    onAuthCancelled()
                } else {
                    Log.e(TAG, "Google OAuth fallback failed", e)
                    onAuthError(formatAuthError(e, isArabic))
                }
            }
        }
    }

    fun signInWithEmail(
        auth: FirebaseAuth?,
        email: String,
        password: String,
        scope: CoroutineScope,
        isArabic: Boolean = true,
        onSuccess: (FirebaseUser) -> Unit,
        onError: (String) -> Unit
    ) {
        if (auth == null) {
            onError(if (isArabic) "خدمة المصادقة غير مهيأة" else "Firebase Auth is not initialized")
            return
        }
        scope.launch {
            try {
                val res = auth.signInWithEmailAndPassword(email.trim(), password).await()
                val user = res.user
                if (user != null) onSuccess(user)
                else onError(if (isArabic) "فشل تسجيل الدخول" else "Authentication failed")
            } catch (e: Exception) {
                Log.e(TAG, "Email sign-in failed", e)
                onError(formatAuthError(e, isArabic))
            }
        }
    }

    fun registerWithEmail(
        auth: FirebaseAuth?,
        displayName: String,
        email: String,
        password: String,
        scope: CoroutineScope,
        isArabic: Boolean = true,
        onSuccess: (FirebaseUser) -> Unit,
        onError: (String) -> Unit
    ) {
        if (auth == null) {
            onError(if (isArabic) "خدمة المصادقة غير مهيأة" else "Firebase Auth is not initialized")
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
                    onError(if (isArabic) "تعذر إنشاء الحساب" else "Account creation failed")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Email registration failed", e)
                onError(formatAuthError(e, isArabic))
            }
        }
    }

    fun sendPasswordReset(
        auth: FirebaseAuth?,
        email: String,
        scope: CoroutineScope,
        isArabic: Boolean = true,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (auth == null) {
            onError(if (isArabic) "خدمة المصادقة غير مهيأة" else "Firebase Auth is not initialized")
            return
        }
        scope.launch {
            try {
                auth.sendPasswordResetEmail(email.trim()).await()
                onSuccess()
            } catch (e: Exception) {
                onError(formatAuthError(e, isArabic))
            }
        }
    }

    fun sendVerificationEmail(
        auth: FirebaseAuth?,
        scope: CoroutineScope,
        isArabic: Boolean = true,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val user = auth?.currentUser
        if (user == null) {
            onError(if (isArabic) "يرجى تسجيل الدخول أولاً" else "Not signed in")
            return
        }
        scope.launch {
            try {
                user.sendEmailVerification().await()
                onSuccess()
            } catch (e: Exception) {
                onError(formatAuthError(e, isArabic))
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

    private fun formatAuthError(error: Exception, isArabic: Boolean): String {
        val code = (error as? FirebaseAuthException)?.errorCode.orEmpty()
        return when (code) {
            "ERROR_INVALID_EMAIL" -> if (isArabic) "صيغة البريد الإلكتروني غير صحيحة" else "Invalid email address format"
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
                if (isArabic) "البريد أو كلمة المرور غير صحيحة" else "Invalid email or password"
            "ERROR_USER_NOT_FOUND" -> if (isArabic) "لا يوجد حساب مسجل بهذا البريد" else "No account found for this email"
            "ERROR_EMAIL_ALREADY_IN_USE", "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
                if (isArabic) "هذا البريد مسجّل بالفعل — استخدم تسجيل الدخول" else "Account already exists; please sign in"
            "ERROR_WEAK_PASSWORD" -> if (isArabic) "كلمة المرور ضعيفة (استخدم 6 أحرف على الأقل)" else "Password is too weak (6+ characters required)"
            "ERROR_NETWORK_REQUEST_FAILED" ->
                if (isArabic) "تحقق من اتصال الإنترنت ثم أعد المحاولة" else "Network error — please check your connection"
            "ERROR_TOO_MANY_REQUESTS" ->
                if (isArabic) "محاولات كثيرة متتالية؛ انتظر لحظات وحاول مجدداً" else "Too many requests; please wait a moment"
            else -> error.localizedMessage ?: (if (isArabic) "تعذر إتمام المصادقة عبر Google" else "Authentication failed")
        }
    }
}
