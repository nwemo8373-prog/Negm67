package com.example.data.firebase

import android.annotation.SuppressLint
import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

object FirebaseConfigHelper {
    const val OWNER_EMAIL = "tiknegm@gmail.com"
    const val OFFICIAL_WEB_BASE_URL = "https://gen-lang-client-0776019211.web.app"

    fun appLinkFor(appId: String): String = "$OFFICIAL_WEB_BASE_URL/app/$appId"

    @SuppressLint("DiscouragedApi")
    fun ensureInitialized(context: Context): Boolean {
        val appCtx = context.applicationContext
        return try {
            if (FirebaseApp.getApps(appCtx).isNotEmpty()) return true
            val googleAppIdRes = appCtx.resources.getIdentifier("google_app_id", "string", appCtx.packageName)
            if (googleAppIdRes == 0) return false
            val appId = runCatching { appCtx.getString(googleAppIdRes) }.getOrNull()
            if (appId.isNullOrBlank()) return false
            FirebaseApp.initializeApp(appCtx) != null || FirebaseApp.getApps(appCtx).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    fun isFirebaseInitialized(context: Context): Boolean {
        return try {
            FirebaseApp.getApps(context.applicationContext).isNotEmpty() || ensureInitialized(context)
        } catch (_: Exception) {
            false
        }
    }

    @SuppressLint("DiscouragedApi")
    fun getWebClientId(context: Context): String? {
        val appCtx = context.applicationContext
        val resId = appCtx.resources.getIdentifier(
            "default_web_client_id",
            "string",
            appCtx.packageName
        )
        if (resId == 0) return null
        return runCatching { appCtx.getString(resId) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() && !it.startsWith("REPLACE") }
    }

    @SuppressLint("DiscouragedApi")
    fun getProjectId(context: Context): String? {
        val appCtx = context.applicationContext
        val resId = appCtx.resources.getIdentifier("project_id", "string", appCtx.packageName)
        if (resId == 0) return null
        return runCatching { appCtx.getString(resId) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    @SuppressLint("DiscouragedApi")
    fun getFirestoreDatabaseId(context: Context): String? {
        val appCtx = context.applicationContext
        val resId = appCtx.resources.getIdentifier(
            "firestore_database_id",
            "string",
            appCtx.packageName
        )
        if (resId == 0) return null
        return runCatching { appCtx.getString(resId) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    fun isGoogleSignInConfigured(context: Context): Boolean {
        return isFirebaseInitialized(context) && !getWebClientId(context).isNullOrBlank()
    }

    fun getFirestoreOrNull(context: Context): FirebaseFirestore? {
        if (!isFirebaseInitialized(context)) return null
        val databaseId = getFirestoreDatabaseId(context) ?: return null
        return runCatching { FirebaseFirestore.getInstance(databaseId) }.getOrNull()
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
