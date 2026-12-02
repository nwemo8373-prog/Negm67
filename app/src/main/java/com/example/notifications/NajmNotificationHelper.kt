package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.StoreNotification
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object NajmNotificationHelper {
    const val CHANNEL_NEW_APPS = "najm_new_apps"
    const val CHANNEL_UPDATES = "najm_updates"
    const val CHANNEL_OWNER = "najm_owner_alerts"
    const val CHANNEL_DOWNLOADS = "najm_downloads"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channels = listOf(
            NotificationChannel(
                CHANNEL_NEW_APPS,
                context.getString(R.string.notif_channel_new_apps),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات التطبيقات الجديدة والمميزة في متجر نجم"
                enableLights(true)
                lightColor = 0xFF7C3AED.toInt()
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_UPDATES,
                context.getString(R.string.notif_channel_updates),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات توفر تحديثات جديدة لتطبيقاتك"
                enableLights(true)
                lightColor = 0xFF00E5FF.toInt()
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_OWNER,
                context.getString(R.string.notif_channel_owner),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات المالك وطلبات توثيق الحساب التجاري"
                enableLights(true)
                lightColor = 0xFFFBBF24.toInt()
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_DOWNLOADS,
                context.getString(R.string.notif_channel_downloads),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "تقدم التنزيل والتحقق من التوقيع الرقمي SHA-256"
            }
        )
        manager.createNotificationChannels(channels)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    suspend fun showRichStoreNotification(
        context: Context,
        notification: StoreNotification,
        isArabic: Boolean = true
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val channelId = when (notification.type) {
            "app_update" -> CHANNEL_UPDATES
            "commercial_request", "commercial_approved", "admin_notice" -> CHANNEL_OWNER
            else -> CHANNEL_NEW_APPS
        }

        val title = if (isArabic) notification.titleAr.ifBlank { notification.titleEn }
        else notification.titleEn.ifBlank { notification.titleAr }
        val body = if (isArabic) notification.bodyAr.ifBlank { notification.bodyEn }
        else notification.bodyEn.ifBlank { notification.bodyAr }

        val targetUri = when {
            !notification.appId.isNullOrBlank() -> Uri.parse("najmstore://app/${notification.appId}")
            notification.type == "commercial_request" -> Uri.parse("najmstore://app/__owner_dashboard__")
            else -> Uri.parse("najmstore://app/__home__")
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = targetUri
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notification.id.hashCode(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val fetchedPicture = loadBitmapSafely(context, notification.imageUrl)
        val largeIcon = fetchedPicture
            ?: BitmapFactory.decodeResource(context.resources, R.drawable.ic_najm_foreground)

        val accentColor = when (notification.type) {
            "app_update" -> 0xFF00E5FF.toInt()
            "commercial_request" -> 0xFFFBBF24.toInt()
            else -> 0xFF7C3AED.toInt()
        }

        val actionLabel = when {
            !notification.appId.isNullOrBlank() -> if (isArabic) "فتح صفحة التطبيق" else "Open App Page"
            notification.type == "commercial_request" -> if (isArabic) "مراجعة الطلب" else "Review Request"
            else -> if (isArabic) "فتح متجر نجم" else "Open Najm Store"
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setContentTitle(title)
            .setContentText(body)
            .setSubText("NAJM STORE • متجر نجم")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .addAction(0, actionLabel, pendingIntent)

        if (fetchedPicture != null) {
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(fetchedPicture)
                    .bigLargeIcon(null as Bitmap?)
                    .setBigContentTitle(title)
                    .setSummaryText(body)
            )
        } else {
            builder.setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(body)
                    .setBigContentTitle(title)
                    .setSummaryText("NAJM STORE")
            )
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(
                notification.id.ifBlank { title }.hashCode(),
                builder.build()
            )
        }
    }

    private suspend fun loadBitmapSafely(context: Context, imageUrl: String?): Bitmap? =
        withContext(Dispatchers.IO) {
            if (imageUrl.isNullOrBlank()) return@withContext null
            runCatching {
                val conn = URL(imageUrl).openConnection() as HttpURLConnection
                conn.connectTimeout = 4000
                conn.readTimeout = 4000
                conn.doInput = true
                conn.connect()
                conn.inputStream.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
}
