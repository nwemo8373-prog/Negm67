package com.example.data.model

import android.graphics.Bitmap
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val key: String, val labelAr: String, val labelEn: String) {
    USER("user", "مستخدم", "User"),
    MODERATOR("moderator", "مراجع محتوى", "Moderator"),
    PUBLISHER("publisher", "حساب تجاري / ناشر", "Verified Publisher"),
    ADMIN("admin", "مدير", "Admin"),
    OWNER("owner", "المالك الرئيسي", "Owner");

    companion object {
        fun fromKey(raw: String?): UserRole =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: USER
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val role: String = "user",
    val status: String = "active",
    val phoneNumber: String? = null,
    val businessVerified: Boolean = false,
    val favoriteAppIds: List<String> = emptyList(),
    val notificationsEnabled: Boolean = true,
    val notifyNewApps: Boolean = true,
    val notifyUpdates: Boolean = true,
    val notifyPromos: Boolean = true,
    val language: String = "ar",
    val fcmToken: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedRole(): UserRole = UserRole.fromKey(role)
}

@Keep
@IgnoreExtraProperties
data class StaffRole(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String? = null,
    val displayName: String = "",
    val role: String = "publisher",
    val grantedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreApp(
    @DocumentId val id: String = "",
    val packageName: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val shortDescription: String = "",
    val fullDescription: String = "",
    val iconUrl: String? = null,
    val bannerUrl: String? = null,
    val screenshots: List<String> = emptyList(),
    val categoryId: String = "tools",
    val developerName: String = "",
    val publisherUid: String = "",
    val latestVersionCode: Long = 1L,
    val latestVersionName: String = "1.0.0",
    val apkUrl: String? = null,
    val fileSizeBytes: Long = 0L,
    val sha256: String? = null,
    val signingCertificate: String? = null,
    val minSdk: Long = 24L,
    val languageSupport: String? = "العربية / English",
    val keywords: List<String> = emptyList(),
    val features: List<String> = emptyList(),
    val permissionsList: List<String> = emptyList(),
    val releaseNotes: String? = null,
    val websiteUrl: String? = null,
    val supportUrl: String? = null,
    val privacyUrl: String? = null,
    val ageRating: String? = "3+",
    val pricingType: String = "free",
    val priceDisplay: String? = null,
    val sectionTag: String = "standard",
    val pinnedHome: Boolean = false,
    val featuredApp: Boolean = false,
    val securityStatus: String = "verified_signature",
    val downloadCount: Long = 0L,
    val averageRating: Double = 0.0,
    val reviewCount: Long = 0L,
    val status: String = "published",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayTitle(isArabic: Boolean): String =
        if (isArabic) titleAr.ifBlank { titleEn } else titleEn.ifBlank { titleAr }

    fun toCreateMap(): Map<String, Any> = mapOf(
        "packageName" to packageName,
        "titleAr" to titleAr,
        "titleEn" to titleEn,
        "shortDescription" to shortDescription,
        "fullDescription" to fullDescription,
        "iconUrl" to iconUrl,
        "bannerUrl" to bannerUrl,
        "screenshots" to screenshots,
        "categoryId" to categoryId,
        "developerName" to developerName,
        "publisherUid" to publisherUid,
        "latestVersionCode" to latestVersionCode,
        "latestVersionName" to latestVersionName,
        "apkUrl" to apkUrl,
        "fileSizeBytes" to fileSizeBytes,
        "sha256" to sha256,
        "signingCertificate" to signingCertificate,
        "minSdk" to minSdk,
        "languageSupport" to languageSupport,
        "keywords" to keywords,
        "features" to features,
        "permissionsList" to permissionsList,
        "releaseNotes" to releaseNotes,
        "websiteUrl" to websiteUrl,
        "supportUrl" to supportUrl,
        "privacyUrl" to privacyUrl,
        "ageRating" to ageRating,
        "pricingType" to pricingType,
        "priceDisplay" to priceDisplay,
        "sectionTag" to sectionTag,
        "pinnedHome" to pinnedHome,
        "featuredApp" to featuredApp,
        "securityStatus" to securityStatus,
        "downloadCount" to downloadCount,
        "averageRating" to averageRating,
        "reviewCount" to reviewCount,
        "status" to status,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class AppVersion(
    @DocumentId val id: String = "",
    val appId: String = "",
    val publisherUid: String = "",
    val versionCode: Long = 1L,
    val versionName: String = "1.0.0",
    val apkUrl: String? = null,
    val fileSize: Long = 0L,
    val sha256: String = "",
    val signingCertificate: String = "",
    val releaseNotes: String? = null,
    val status: String = "published",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppReview(
    @DocumentId val id: String = "",
    val appId: String = "",
    val uid: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String? = null,
    val rating: Long = 5L,
    val comment: String = "",
    val moderationStatus: String = "approved",
    val reportCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DownloadRecord(
    @DocumentId val id: String = "",
    val appId: String = "",
    val uid: String = "",
    val appTitle: String = "",
    val versionCode: Long = 1L,
    val versionName: String = "1.0",
    val status: String = "completed",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreCategory(
    @DocumentId val id: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val iconKey: String = "apps",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

@Keep
@IgnoreExtraProperties
data class StoreConfig(
    @DocumentId val id: String = "",
    val active: Boolean = true,
    val sectionOrder: List<String> = listOf("featured", "top", "new", "updated", "recommended"),
    val heroTitleAr: String = "متجر نجم — جيل جديد من التطبيقات",
    val heroTitleEn: String = "NAJM STORE — Next-Gen App Marketplace",
    val heroSubtitleAr: String = "تطبيقات موثقة، فحص توقيع رقمي، وتحديثات فورية مباشرة.",
    val heroSubtitleEn: String = "Verified APKs, cryptographic signature checks, and instant updates.",
    val heroBannerUrl: String? = null,
    val promoBannerTitle: String? = null,
    val promoBannerUrl: String? = null,
    val promoTargetAppId: String? = null,
    val aboutText: String? = "NAJM STORE (متجر نجم) منصة متكاملة لاكتشاف ونشر وتحديث تطبيقات الأندرويد الموثقة.",
    val privacyText: String? = "نلتزم بحماية بيانات المستخدمين وعدم جمع ملفات الجهاز خارج ما يختاره المستخدم عبر SAF.",
    val termsText: String? = "تخضع التطبيقات المنشورة للتحقق من شهادة التوقيع وبصمة SHA-256 وسياسات الاستخدام الآمن.",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommercialRequest(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val emailConfirmed: Boolean = false,
    val phoneNumber: String = "",
    val businessName: String = "",
    val contactName: String = "",
    val photoUrl: String? = null,
    val businessBio: String = "",
    val status: String = "pending",
    val reviewedBy: String? = null,
    val reviewNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreNotification(
    @DocumentId val id: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val bodyAr: String = "",
    val bodyEn: String = "",
    val type: String = "new_app",
    val targetAudience: String = "all",
    val targetUid: String? = null,
    val appId: String? = null,
    val imageUrl: String? = null,
    val senderUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentReport(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val targetType: String = "app",
    val targetId: String = "",
    val reason: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String? = null,
    val action: String = "",
    val targetId: String = "",
    val details: String? = null,
    @ServerTimestamp val timestamp: Timestamp? = null
)

enum class DownloadPhase {
    QUEUED,
    DOWNLOADING,
    VERIFYING_SHA256,
    READY_TO_INSTALL,
    FAILED,
    CANCELLED
}

data class ActiveDownloadState(
    val appId: String,
    val appTitle: String,
    val packageName: String,
    val versionCode: Long,
    val versionName: String,
    val fileSizeBytes: Long,
    val downloadedBytes: Long = 0L,
    val progress: Float = 0f,
    val phase: DownloadPhase = DownloadPhase.QUEUED,
    val localFilePath: String? = null,
    val verifiedSha256: String? = null,
    val errorMessage: String? = null
)

enum class AppInstallStatus {
    NOT_INSTALLED,
    INSTALLED_UP_TO_DATE,
    UPDATE_AVAILABLE_COMPATIBLE,
    UPDATE_SIGNATURE_MISMATCH
}

data class ParsedApkMetadata(
    val isValidApk: Boolean,
    val isAabBundle: Boolean = false,
    val packageName: String = "",
    val appLabel: String = "",
    val versionCode: Long = 0L,
    val versionName: String = "",
    val minSdk: Int = 24,
    val targetSdk: Int = 36,
    val fileSizeBytes: Long = 0L,
    val sha256: String = "",
    val signingCertSha256: String = "",
    val permissions: List<String> = emptyList(),
    val iconBitmap: Bitmap? = null,
    val sourceDisplayName: String = "",
    val errorMessage: String? = null
)
