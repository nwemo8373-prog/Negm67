package com.example.notifications

import android.content.Context
import android.util.Log
import com.example.data.firebase.FirebaseConfigHelper
import com.example.data.model.StoreNotification
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.StoreCatalogRepository
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class NajmMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        Log.d(TAG, "FCM token refreshed")
        val auth = FirebaseConfigHelper.getAuthOrNull(applicationContext) ?: return
        val db = FirebaseConfigHelper.getFirestoreOrNull(applicationContext) ?: return
        val uid = auth.currentUser?.uid ?: return
        db.collection("users").document(uid)
            .update("fcmToken", token)
            .addOnFailureListener { e -> Log.w(TAG, "Token sync skipped: ${e.message}") }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val titleAr = data["titleAr"] ?: message.notification?.title ?: "NAJM STORE"
        val titleEn = data["titleEn"] ?: message.notification?.title ?: "NAJM STORE"
        val bodyAr = data["bodyAr"] ?: message.notification?.body ?: ""
        val bodyEn = data["bodyEn"] ?: message.notification?.body ?: ""
        val type = data["type"] ?: "new_app"
        val appId = data["appId"]?.takeIf { it.isNotBlank() }
        val imageUrl = data["imageUrl"]?.takeIf { it.isNotBlank() }
            ?: message.notification?.imageUrl?.toString()

        val notif = StoreNotification(
            id = message.messageId ?: System.currentTimeMillis().toString(),
            titleAr = titleAr,
            titleEn = titleEn,
            bodyAr = bodyAr,
            bodyEn = bodyEn,
            type = type,
            appId = appId,
            imageUrl = imageUrl
        )
        serviceScope.launch {
            val lang = runCatching {
                PreferencesRepository(applicationContext).languageFlow.first()
            }.getOrDefault("ar")
            NajmNotificationHelper.showRichStoreNotification(
                context = applicationContext,
                notification = notif,
                isArabic = (lang == "ar")
            )
        }
    }

    companion object {
        private const val TAG = "NajmFCM"
        const val TOPIC_STORE_UPDATES = "najm_store_updates"
        const val TOPIC_OWNER_ALERTS = "najm_owner_alerts"

        suspend fun syncTokenAndSubscriptions(
            context: Context,
            catalogRepo: StoreCatalogRepository,
            isOwner: Boolean
        ) {
            if (!FirebaseConfigHelper.isFirebaseInitialized(context)) return
            runCatching {
                val messaging = FirebaseMessaging.getInstance()
                messaging.subscribeToTopic(TOPIC_STORE_UPDATES).await()
                if (isOwner) {
                    messaging.subscribeToTopic(TOPIC_OWNER_ALERTS).await()
                }
                val token = messaging.token.await()
                if (!token.isNullOrBlank()) {
                    catalogRepo.syncFcmToken(token)
                }
            }.onFailure { err ->
                Log.w(TAG, "FCM topic/token sync deferred: ${err.message}")
            }
        }
    }
}
