package com.example.data.firebase

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.storage.FirebaseStorage

object FirebaseConfigHelper {
    private const val TAG = "FirebaseConfigHelper"
    const val OWNER_EMAIL = "tiknegm@gmail.com"
    const val OFFICIAL_WEB_BASE_URL = "https://gen-lang-client-0776019211.web.app"
    const val OFFICIAL_GITHUB_PAGES_URL = "https://nwemo8373-prog.github.io/"

    fun appLinkFor(appId: String): String = "$OFFICIAL_WEB_BASE_URL/app/$appId"

    fun githubAppLinkFor(appId: String): String = "${OFFICIAL_GITHUB_PAGES_URL}#/app/$appId"

    @SuppressLint("DiscouragedApi")
    private fun readStringResource(context: Context, name: String): String? {
        val appCtx = context.applicationContext
        val resId = appCtx.resources.getIdentifier(name, "string", appCtx.packageName)
        if (resId == 0) return null
        return runCatching { appCtx.getString(resId) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() && !it.startsWith("REPLACE") }
    }

    @SuppressLint("DiscouragedApi")
    fun ensureInitialized(context: Context): Boolean {
        val appCtx = context.applicationContext
        return try {
            if (FirebaseApp.getApps(appCtx).isNotEmpty()) return true

            val gsAppId = readStringResource(appCtx, "google_app_id")
            if (!gsAppId.isNullOrBlank()) {
                val app = FirebaseApp.initializeApp(appCtx)
                if (app != null || FirebaseApp.getApps(appCtx).isNotEmpty()) return true
            }

            // Programmatic FirebaseOptions initialization from XML config resources
            // ensures live cloud connectivity even when google-services.json is absent in CI.
            val fallbackAppId = readStringResource(appCtx, "najm_firebase_app_id") ?: return false
            val fallbackApiKey = readStringResource(appCtx, "najm_firebase_api_key") ?: return false
            val fallbackProjectId = readStringResource(appCtx, "najm_firebase_project_id") ?: return false
            val fallbackSenderId = readStringResource(appCtx, "najm_firebase_sender_id")
            val fallbackBucket = readStringResource(appCtx, "najm_firebase_storage_bucket")

            val options = FirebaseOptions.Builder()
                .setApplicationId(fallbackAppId)
                .setApiKey(fallbackApiKey)
                .setProjectId(fallbackProjectId)
                .apply {
                    if (!fallbackSenderId.isNullOrBlank()) setGcmSenderId(fallbackSenderId)
                    if (!fallbackBucket.isNullOrBlank()) setStorageBucket(fallbackBucket)
                }
                .build()

            FirebaseApp.initializeApp(appCtx, options) != null || FirebaseApp.getApps(appCtx).isNotEmpty()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Firebase", e)
            false
        }
    }

    fun isFirebaseInitialized(context: Context): Boolean {
        return try {
            val appCtx = context.applicationContext
            FirebaseApp.getApps(appCtx).isNotEmpty() || ensureInitialized(appCtx)
        } catch (_: Exception) {
            false
        }
    }

    @SuppressLint("DiscouragedApi")
    fun getWebClientId(context: Context): String? {
        return readStringResource(context, "default_web_client_id")
            ?: readStringResource(context, "najm_firebase_web_client_id")
    }

    @SuppressLint("DiscouragedApi")
    fun getProjectId(context: Context): String? {
        return readStringResource(context, "project_id")
            ?: readStringResource(context, "najm_firebase_project_id")
    }

    @SuppressLint("DiscouragedApi")
    fun getFirestoreDatabaseId(context: Context): String? {
        return readStringResource(context, "firestore_database_id")
    }

    fun isGoogleSignInConfigured(context: Context): Boolean {
        return isFirebaseInitialized(context) && !getWebClientId(context).isNullOrBlank()
    }

    fun getFirestoreOrNull(context: Context): FirebaseFirestore? {
        if (!isFirebaseInitialized(context)) return null
        val databaseId = getFirestoreDatabaseId(context) ?: return null
        return runCatching {
            val app = FirebaseApp.getInstance()
            val firestore = FirebaseFirestore.getInstance(app, databaseId)
            runCatching {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
                firestore.firestoreSettings = settings
            }
            firestore
        }.getOrNull()
    }

    fun getAuthOrNull(context: Context): FirebaseAuth? {
        if (!isFirebaseInitialized(context)) return null
        return runCatching { FirebaseAuth.getInstance() }.getOrNull()
    }

    fun getStorageOrNull(context: Context): FirebaseStorage? {
        if (!isFirebaseInitialized(context)) return null
        return runCatching { FirebaseStorage.getInstance() }.getOrNull()
    }
}
