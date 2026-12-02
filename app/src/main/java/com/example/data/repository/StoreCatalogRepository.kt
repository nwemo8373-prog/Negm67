package com.example.data.repository

import com.example.data.firebase.FirebaseConfigHelper
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AppReview
import com.example.data.model.AppVersion
import com.example.data.model.DownloadRecord
import com.example.data.model.StaffRole
import com.example.data.model.StoreApp
import com.example.data.model.StoreCategory
import com.example.data.model.StoreConfig
import com.example.data.model.StoreNotification
import com.example.data.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StoreCatalogRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth?
) {
    private fun requireDb(): FirebaseFirestore =
        db ?: throw IllegalStateException("Firebase is not initialized")

    private fun requireUserId(): String =
        auth?.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google first")

    fun observePublishedApps(): Flow<List<StoreApp>> {
        val firestore = db ?: return flowOf(emptyList())
        return firestore.collection("apps")
            .whereEqualTo("status", "published")
            .snapshots()
            .map { snap ->
                snap.toObjects(StoreApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.LIST, "apps")
                emit(emptyList())
            }
    }

    fun observeCategories(): Flow<List<StoreCategory>> {
        val firestore = db ?: return flowOf(defaultCategoriesFallback())
        return firestore.collection("categories")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(StoreCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (list.isEmpty()) defaultCategoriesFallback() else list.sortedBy { it.sortOrder }
            }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.LIST, "categories")
                emit(defaultCategoriesFallback())
            }
    }

    fun observeStoreConfig(): Flow<StoreConfig> {
        val firestore = db ?: return flowOf(StoreConfig())
        return firestore.collection("storeConfig")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(StoreConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .firstOrNull() ?: StoreConfig()
            }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.LIST, "storeConfig")
                emit(StoreConfig())
            }
    }

    fun observeReviews(appId: String): Flow<List<AppReview>> {
        val firestore = db ?: return flowOf(emptyList())
        if (appId.isBlank()) return flowOf(emptyList())
        return firestore.collection("reviews")
            .whereEqualTo("appId", appId)
            .whereEqualTo("moderationStatus", "approved")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.LIST, "reviews")
                emit(emptyList())
            }
    }

    fun observeAppVersions(appId: String): Flow<List<AppVersion>> {
        val firestore = db ?: return flowOf(emptyList())
        if (appId.isBlank()) return flowOf(emptyList())
        return firestore.collection("appVersions")
            .whereEqualTo("appId", appId)
            .whereEqualTo("status", "published")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppVersion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.versionCode }
            }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.LIST, "appVersions")
                emit(emptyList())
            }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> {
        val firestore = db ?: return flowOf(null)
        if (uid.isBlank()) return flowOf(null)
        return firestore.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.GET, "users/$uid")
                emit(null)
            }
    }

    fun observeStaffRole(uid: String): Flow<StaffRole?> {
        val firestore = db ?: return flowOf(null)
        if (uid.isBlank()) return flowOf(null)
        return firestore.collection("staff").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(StaffRole::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.GET, "staff/$uid")
                emit(null)
            }
    }

    fun observeUserDownloads(uid: String): Flow<List<DownloadRecord>> {
        val firestore = db ?: return flowOf(emptyList())
        if (uid.isBlank()) return flowOf(emptyList())
        return firestore.collection("downloads")
            .whereEqualTo("uid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(DownloadRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.LIST, "downloads")
                emit(emptyList())
            }
    }

    fun observeNotificationsForUser(uid: String, isBootstrappedOwner: Boolean): Flow<List<StoreNotification>> {
        val firestore = db ?: return flowOf(emptyList())
        if (uid.isBlank()) return flowOf(emptyList())

        val allFlow = firestore.collection("notifications")
            .whereEqualTo("targetAudience", "all")
            .snapshots()
            .map { it.toObjects(StoreNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.LIST, "notifications")
                emit(emptyList())
            }

        val personalFlow = firestore.collection("notifications")
            .whereEqualTo("targetAudience", "user")
            .whereEqualTo("targetUid", uid)
            .snapshots()
            .map { it.toObjects(StoreNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.LIST, "notifications")
                emit(emptyList())
            }

        val ownerFlow = if (isBootstrappedOwner) {
            firestore.collection("notifications")
                .whereEqualTo("targetAudience", "owners")
                .snapshots()
                .map { it.toObjects(StoreNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { err ->
                    rethrowIfPureCancellation(err, OperationType.LIST, "notifications")
                    emit(emptyList())
                }
        } else {
            flowOf(emptyList())
        }

        return combine(allFlow, personalFlow, ownerFlow) { a, b, c ->
            (a + b + c).distinctBy { it.id }.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val firestore = requireDb()
            val docRef = firestore.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "uid" to user.uid,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Najm Member"),
                    "email" to (user.email ?: ""),
                    "photoUrl" to user.photoUrl?.toString(),
                    "role" to "user",
                    "status" to "active",
                    "businessVerified" to false,
                    "favoriteAppIds" to emptyList<String>(),
                    "notificationsEnabled" to true,
                    "notifyNewApps" to true,
                    "notifyUpdates" to true,
                    "notifyPromos" to true,
                    "language" to "ar",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(appId: String, currentFavorites: List<String>): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val path = "users/$uid"
        return try {
            val firestore = requireDb()
            val updated = if (appId in currentFavorites) {
                currentFavorites - appId
            } else {
                (listOf(appId) + currentFavorites).distinct().take(100)
            }
            firestore.collection("users").document(uid)
                .update(
                    mapOf(
                        "favoriteAppIds" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun syncUserPreferences(
        language: String,
        notifyEnabled: Boolean,
        notifyNewApps: Boolean,
        notifyUpdates: Boolean,
        notifyPromos: Boolean
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.success(Unit)
        val path = "users/$uid"
        return try {
            val firestore = requireDb()
            firestore.collection("users").document(uid)
                .update(
                    mapOf(
                        "language" to language,
                        "notificationsEnabled" to notifyEnabled,
                        "notifyNewApps" to notifyNewApps,
                        "notifyUpdates" to notifyUpdates,
                        "notifyPromos" to notifyPromos,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun syncFcmToken(token: String): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.success(Unit)
        if (token.isBlank()) return Result.success(Unit)
        return try {
            val firestore = requireDb()
            firestore.collection("users").document(uid)
                .update(
                    mapOf(
                        "fcmToken" to token,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitReview(
        app: StoreApp,
        rating: Int,
        comment: String
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val reviewId = "${app.id}_$uid"
        val path = "reviews/$reviewId"
        return try {
            val firestore = requireDb()
            val user = auth.currentUser!!
            val cleanComment = comment.trim()
            require(cleanComment.isNotEmpty() && cleanComment.length <= 1500) {
                "Comment must be 1 to 1500 characters"
            }
            val reviewRef = firestore.collection("reviews").document(reviewId)
            val existing = reviewRef.get().await()
            if (existing.exists()) {
                reviewRef.update(
                    mapOf(
                        "rating" to rating.coerceIn(1, 5).toLong(),
                        "comment" to cleanComment,
                        "authorName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "User"),
                        "authorPhotoUrl" to user.photoUrl?.toString(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null } as Map<String, Any>
                ).await()
            } else {
                val payload = mapOf(
                    "appId" to app.id,
                    "uid" to uid,
                    "authorName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "User"),
                    "authorPhotoUrl" to user.photoUrl?.toString(),
                    "rating" to rating.coerceIn(1, 5).toLong(),
                    "comment" to cleanComment,
                    "moderationStatus" to "approved",
                    "reportCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                reviewRef.set(payload).await()
            }

            // Recompute average rating safely
            val allApproved = firestore.collection("reviews")
                .whereEqualTo("appId", app.id)
                .whereEqualTo("moderationStatus", "approved")
                .get()
                .await()
            val ratings = allApproved.documents.mapNotNull { it.getLong("rating") }
            val avg = if (ratings.isEmpty()) 0.0 else ratings.average()
            firestore.collection("apps").document(app.id)
                .update(
                    mapOf(
                        "averageRating" to avg,
                        "reviewCount" to ratings.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteOwnReview(appId: String): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val reviewId = "${appId}_$uid"
        return try {
            val firestore = requireDb()
            firestore.collection("reviews").document(reviewId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "reviews/$reviewId", auth)
            Result.failure(e)
        }
    }

    suspend fun reportContent(targetType: String, targetId: String, reason: String): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        return try {
            val firestore = requireDb()
            val cleanReason = reason.trim()
            require(cleanReason.length >= 3) { "Reason is too short" }
            firestore.collection("reports").document().set(
                mapOf(
                    "reporterUid" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "reason" to cleanReason.take(500),
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports", auth)
            Result.failure(e)
        }
    }

    suspend fun recordDownloadAndIncrement(app: StoreApp, status: String): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val firestore = requireDb()
            firestore.collection("downloads").document().set(
                mapOf(
                    "appId" to app.id,
                    "uid" to uid,
                    "appTitle" to app.titleEn.ifBlank { app.titleAr }.take(100),
                    "versionCode" to app.latestVersionCode,
                    "versionName" to app.latestVersionName,
                    "status" to status,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (status == "completed") {
                firestore.collection("apps").document(app.id)
                    .update(
                        mapOf(
                            "downloadCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "downloads", auth)
            Result.failure(e)
        }
    }

    suspend fun deleteDownloadRecord(downloadId: String): Result<Unit> {
        return try {
            requireUserId()
            requireDb().collection("downloads").document(downloadId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "downloads/$downloadId", auth)
            Result.failure(e)
        }
    }

    private fun rethrowIfPureCancellation(error: Throwable, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        handleFirestoreError(firestoreError ?: error, op, path, auth)
    }

    companion object {
        fun isBootstrappedOwnerEmail(email: String?, isVerified: Boolean): Boolean =
            isVerified && email.equals(FirebaseConfigHelper.OWNER_EMAIL, ignoreCase = true)

        fun defaultCategoriesFallback(): List<StoreCategory> = listOf(
            StoreCategory(id = "games", nameAr = "ألعاب", nameEn = "Games", iconKey = "sports_esports", sortOrder = 1),
            StoreCategory(id = "tools", nameAr = "أدوات", nameEn = "Tools", iconKey = "build", sortOrder = 2),
            StoreCategory(id = "productivity", nameAr = "إنتاجية", nameEn = "Productivity", iconKey = "bolt", sortOrder = 3),
            StoreCategory(id = "education", nameAr = "تعليم", nameEn = "Education", iconKey = "school", sortOrder = 4),
            StoreCategory(id = "photo_video", nameAr = "تصوير وفيديو", nameEn = "Photo & Video", iconKey = "photo_camera", sortOrder = 5),
            StoreCategory(id = "social", nameAr = "تواصل اجتماعي", nameEn = "Social", iconKey = "forum", sortOrder = 6),
            StoreCategory(id = "personalization", nameAr = "تخصيص الهاتف", nameEn = "Personalization", iconKey = "palette", sortOrder = 7),
            StoreCategory(id = "music_audio", nameAr = "موسيقى وصوت", nameEn = "Music & Audio", iconKey = "music_note", sortOrder = 8)
        )
    }
}
