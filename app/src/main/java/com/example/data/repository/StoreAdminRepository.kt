package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AdminLog
import com.example.data.model.CommercialRequest
import com.example.data.model.ContentReport
import com.example.data.model.StaffRole
import com.example.data.model.StoreApp
import com.example.data.model.StoreCategory
import com.example.data.model.StoreConfig
import com.example.data.model.StoreNotification
import com.example.data.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import java.util.UUID

class StoreAdminRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth?,
    private val storage: FirebaseStorage?
) {
    private fun requireDb(): FirebaseFirestore =
        db ?: throw IllegalStateException("Firebase is not initialized")

    private fun requireUid(): String =
        auth?.currentUser?.uid ?: throw IllegalStateException("Authentication required")

    fun observeManageableApps(uid: String, isBootstrappedOwner: Boolean): Flow<List<StoreApp>> {
        val firestore = db ?: return flowOf(emptyList())
        if (uid.isBlank()) return flowOf(emptyList())
        val query = if (isBootstrappedOwner) {
            firestore.collection("apps")
        } else {
            firestore.collection("apps").whereEqualTo("publisherUid", uid)
        }
        return query.snapshots()
            .map { it.toObjects(StoreApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.LIST, "apps")
                emit(emptyList())
            }
    }

    fun observeCommercialRequests(uid: String, isBootstrappedOwner: Boolean): Flow<List<CommercialRequest>> {
        val firestore = db ?: return flowOf(emptyList())
        if (uid.isBlank()) return flowOf(emptyList())
        val query = if (isBootstrappedOwner) {
            firestore.collection("commercialRequests")
        } else {
            firestore.collection("commercialRequests").whereEqualTo("uid", uid)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(CommercialRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.LIST, "commercialRequests")
                emit(emptyList())
            }
    }

    fun observeAllUsers(isBootstrappedOwner: Boolean): Flow<List<UserProfile>> {
        val firestore = db ?: return flowOf(emptyList())
        if (!isBootstrappedOwner) return flowOf(emptyList())
        return firestore.collection("users")
            .snapshots()
            .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.LIST, "users")
                emit(emptyList())
            }
    }

    fun observeStaffRoles(isBootstrappedOwner: Boolean): Flow<List<StaffRole>> {
        val firestore = db ?: return flowOf(emptyList())
        if (!isBootstrappedOwner) return flowOf(emptyList())
        return firestore.collection("staff")
            .snapshots()
            .map { it.toObjects(StaffRole::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.LIST, "staff")
                emit(emptyList())
            }
    }

    fun observeAdminLogs(uid: String, isBootstrappedOwner: Boolean): Flow<List<AdminLog>> {
        val firestore = db ?: return flowOf(emptyList())
        if (uid.isBlank()) return flowOf(emptyList())
        val query = if (isBootstrappedOwner) {
            firestore.collection("adminLogs")
        } else {
            firestore.collection("adminLogs").whereEqualTo("adminUid", uid)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(AdminLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.timestamp?.seconds ?: 0L }
            }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.LIST, "adminLogs")
                emit(emptyList())
            }
    }

    fun observeReports(uid: String, isBootstrappedOwner: Boolean): Flow<List<ContentReport>> {
        val firestore = db ?: return flowOf(emptyList())
        if (uid.isBlank()) return flowOf(emptyList())
        val query = if (isBootstrappedOwner) {
            firestore.collection("reports")
        } else {
            firestore.collection("reports").whereEqualTo("reporterUid", uid)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(ContentReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { err ->
                rethrowIfPureCancellation(err, OperationType.LIST, "reports")
                emit(emptyList())
            }
    }

    suspend fun uploadApkAndPublishApp(
        context: Context,
        appDraft: StoreApp,
        apkUri: Uri?,
        extractedIcon: Bitmap?,
        customIconUri: Uri?,
        bannerUri: Uri?,
        screenshotUris: List<Uri>,
        isUpdateExistingAppId: String?,
        sendLaunchNotification: Boolean,
        onUploadProgress: (Float) -> Unit
    ): Result<String> {
        return try {
            val firestore = requireDb()
            val uid = requireUid()
            val appDocRef = if (!isUpdateExistingAppId.isNullOrBlank()) {
                firestore.collection("apps").document(isUpdateExistingAppId)
            } else {
                firestore.collection("apps").document()
            }
            val appId = appDocRef.id

            var apkDownloadUrl = appDraft.apkUrl
            if (apkUri != null && storage != null) {
                val apkRef = storage.reference.child("apps/$appId/v${appDraft.latestVersionCode}.apk")
                val uploadTask = apkRef.putFile(apkUri)
                uploadTask.addOnProgressListener { snap ->
                    if (snap.totalByteCount > 0) {
                        onUploadProgress((snap.bytesTransferred.toFloat() / snap.totalByteCount).coerceIn(0f, 0.75f))
                    }
                }.await()
                apkDownloadUrl = apkRef.downloadUrl.await().toString()
            }
            onUploadProgress(0.8f)

            var iconUrl = appDraft.iconUrl
            if (customIconUri != null && storage != null) {
                val iconRef = storage.reference.child("apps/$appId/icon_${UUID.randomUUID()}.png")
                iconRef.putFile(customIconUri).await()
                iconUrl = iconRef.downloadUrl.await().toString()
            } else if (iconUrl.isNullOrBlank() && extractedIcon != null && storage != null) {
                val baos = ByteArrayOutputStream()
                extractedIcon.compress(Bitmap.CompressFormat.PNG, 95, baos)
                val iconRef = storage.reference.child("apps/$appId/icon_extracted.png")
                iconRef.putBytes(baos.toByteArray()).await()
                iconUrl = iconRef.downloadUrl.await().toString()
            }

            var bannerUrl = appDraft.bannerUrl
            if (bannerUri != null && storage != null) {
                val bannerRef = storage.reference.child("apps/$appId/banner_${UUID.randomUUID()}.jpg")
                bannerRef.putFile(bannerUri).await()
                bannerUrl = bannerRef.downloadUrl.await().toString()
            }

            val uploadedScreenshots = appDraft.screenshots.toMutableList()
            if (storage != null) {
                screenshotUris.forEachIndexed { idx, uri ->
                    val ref = storage.reference.child("apps/$appId/shot_${idx}_${UUID.randomUUID()}.jpg")
                    ref.putFile(uri).await()
                    uploadedScreenshots.add(ref.downloadUrl.await().toString())
                }
            }
            onUploadProgress(0.95f)

            val finalApp = appDraft.copy(
                publisherUid = uid,
                apkUrl = apkDownloadUrl,
                iconUrl = iconUrl,
                bannerUrl = bannerUrl,
                screenshots = uploadedScreenshots.take(15),
                securityStatus = if (!appDraft.sha256.isNullOrBlank()) "verified_signature" else "pending_scan"
            )

            if (!isUpdateExistingAppId.isNullOrBlank()) {
                val updateMap = finalApp.toCreateMap().toMutableMap()
                updateMap.remove("createdAt")
                updateMap.remove("downloadCount")
                updateMap.remove("averageRating")
                updateMap.remove("reviewCount")
                appDocRef.update(updateMap).await()
            } else {
                appDocRef.set(finalApp.toCreateMap()).await()
            }

            // Record AppVersion entry
            firestore.collection("appVersions").document().set(
                mapOf(
                    "appId" to appId,
                    "publisherUid" to uid,
                    "versionCode" to finalApp.latestVersionCode,
                    "versionName" to finalApp.latestVersionName,
                    "apkUrl" to apkDownloadUrl,
                    "fileSize" to finalApp.fileSizeBytes,
                    "sha256" to (finalApp.sha256 ?: ""),
                    "signingCertificate" to (finalApp.signingCertificate ?: "UNSIGNED"),
                    "releaseNotes" to (finalApp.releaseNotes ?: ""),
                    "status" to if (finalApp.status == "published") "published" else "draft",
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
            ).await()

            logAdminAction(
                action = if (!isUpdateExistingAppId.isNullOrBlank()) "update_app" else "publish_app",
                targetId = appId,
                details = "${finalApp.packageName} v${finalApp.latestVersionName} (${finalApp.status})"
            )

            if (sendLaunchNotification && finalApp.status == "published") {
                val isUpdate = !isUpdateExistingAppId.isNullOrBlank()
                sendNotification(
                    titleAr = if (isUpdate) "تحديث جديد: ${finalApp.titleAr}" else "تطبيق جديد في متجر نجم: ${finalApp.titleAr}",
                    titleEn = if (isUpdate) "New Update: ${finalApp.titleEn}" else "New App on Najm Store: ${finalApp.titleEn}",
                    bodyAr = if (isUpdate) {
                        "تتوفر الآن النسخة ${finalApp.latestVersionName}. ${finalApp.releaseNotes ?: finalApp.shortDescription}"
                    } else {
                        "${finalApp.shortDescription} — متاح الآن للتنزيل المباشر والموثق."
                    },
                    bodyEn = if (isUpdate) {
                        "Version ${finalApp.latestVersionName} is now available. ${finalApp.releaseNotes ?: finalApp.shortDescription}"
                    } else {
                        "${finalApp.shortDescription} — Now available with verified signature."
                    },
                    type = if (isUpdate) "app_update" else "new_app",
                    targetAudience = "all",
                    targetUid = null,
                    appId = appId,
                    imageUrl = finalApp.bannerUrl ?: finalApp.iconUrl
                )
            }

            onUploadProgress(1f)
            Result.success(appId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "apps", auth)
            Result.failure(e)
        }
    }

    suspend fun updateAppStatusOrSection(
        appId: String,
        status: String? = null,
        sectionTag: String? = null,
        pinnedHome: Boolean? = null,
        featuredApp: Boolean? = null
    ): Result<Unit> {
        return try {
            requireUid()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            status?.let { updates["status"] = it }
            sectionTag?.let { updates["sectionTag"] = it }
            pinnedHome?.let { updates["pinnedHome"] = it }
            featuredApp?.let { updates["featuredApp"] = it }
            requireDb().collection("apps").document(appId).update(updates).await()
            logAdminAction("modify_app_visibility", appId, updates.keys.joinToString(","))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "apps/$appId", auth)
            Result.failure(e)
        }
    }

    suspend fun deleteApp(appId: String): Result<Unit> {
        return try {
            requireUid()
            requireDb().collection("apps").document(appId).delete().await()
            logAdminAction("delete_app", appId, "Deleted application from catalog")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "apps/$appId", auth)
            Result.failure(e)
        }
    }

    // Commercial Account Application (حساب تجاري) from Settings
    suspend fun submitCommercialAccountRequest(
        email: String,
        emailConfirmed: Boolean,
        phoneNumber: String,
        businessName: String,
        contactName: String,
        businessBio: String,
        avatarUri: Uri?
    ): Result<Unit> {
        return try {
            val firestore = requireDb()
            val uid = requireUid()
            require(emailConfirmed) { "يجب تأكيد البريد الإلكتروني أولاً" }
            require(phoneNumber.trim().length >= 6) { "رقم الهاتف إجباري للتواصل مع فريق العمل" }

            var photoUrl = auth?.currentUser?.photoUrl?.toString()
            if (avatarUri != null && storage != null) {
                val avatarRef = storage.reference.child("users/$uid/business_avatar_${UUID.randomUUID()}.jpg")
                avatarRef.putFile(avatarUri).await()
                photoUrl = avatarRef.downloadUrl.await().toString()
            }

            val reqRef = firestore.collection("commercialRequests").document()
            reqRef.set(
                mapOf(
                    "uid" to uid,
                    "email" to email.trim(),
                    "emailConfirmed" to true,
                    "phoneNumber" to phoneNumber.trim(),
                    "businessName" to businessName.trim(),
                    "contactName" to contactName.trim(),
                    "photoUrl" to photoUrl,
                    "businessBio" to businessBio.trim(),
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
            ).await()

            // Update user's contact phone number on profile
            firestore.collection("users").document(uid).update(
                mapOf(
                    "phoneNumber" to phoneNumber.trim(),
                    "displayName" to contactName.trim(),
                    "photoUrl" to photoUrl,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
            ).await()

            // Dispatch real rich notification to Owner Dashboard & device status bar
            sendNotification(
                titleAr = "طلب حساب تجاري جديد: ${businessName.trim()}",
                titleEn = "New Commercial Account Request: ${businessName.trim()}",
                bodyAr = "تقدّم ${contactName.trim()} (${email.trim()}) بطلب توثيق حساب تجاري للنشر. رقم الهاتف للتواصل: ${phoneNumber.trim()}",
                bodyEn = "${contactName.trim()} (${email.trim()}) applied for a verified Publisher account. Phone: ${phoneNumber.trim()}",
                type = "commercial_request",
                targetAudience = "owners",
                targetUid = null,
                appId = null,
                imageUrl = photoUrl
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "commercialRequests", auth)
            Result.failure(e)
        }
    }

    suspend fun reviewCommercialRequest(
        request: CommercialRequest,
        approve: Boolean,
        note: String
    ): Result<Unit> {
        return try {
            val firestore = requireDb()
            val reviewerUid = requireUid()
            val newStatus = if (approve) "approved" else "rejected"

            firestore.collection("commercialRequests").document(request.id).update(
                mapOf(
                    "status" to newStatus,
                    "reviewedBy" to reviewerUid,
                    "reviewNote" to note.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (approve) {
                firestore.collection("staff").document(request.uid).set(
                    mapOf(
                        "uid" to request.uid,
                        "email" to request.email,
                        "displayName" to request.businessName,
                        "role" to "publisher",
                        "grantedBy" to reviewerUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                firestore.collection("users").document(request.uid).update(
                    mapOf(
                        "role" to "publisher",
                        "businessVerified" to true,
                        "displayName" to request.contactName,
                        "phoneNumber" to request.phoneNumber,
                        "photoUrl" to request.photoUrl,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null } as Map<String, Any>
                ).await()

                sendNotification(
                    titleAr = "تم توثيق حسابك التجاري بنجاح!",
                    titleEn = "Your Commercial Account is Verified!",
                    bodyAr = "وافق المالك على طلب توثيق '${request.businessName}'. يمكنك الآن نشر وإدارة تطبيقاتك على متجر نجم.",
                    bodyEn = "The store owner verified '${request.businessName}'. You can now publish apps on Najm Store.",
                    type = "commercial_approved",
                    targetAudience = "user",
                    targetUid = request.uid,
                    appId = null,
                    imageUrl = request.photoUrl
                )
            }

            logAdminAction(
                action = if (approve) "approve_commercial_account" else "reject_commercial_account",
                targetId = request.uid,
                details = "${request.businessName} (${request.phoneNumber})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "commercialRequests/${request.id}", auth)
            Result.failure(e)
        }
    }

    suspend fun assignStaffRole(targetUid: String, email: String, displayName: String, role: String): Result<Unit> {
        return try {
            val firestore = requireDb()
            val ownerUid = requireUid()
            if (role == "user") {
                firestore.collection("staff").document(targetUid).delete().await()
            } else {
                firestore.collection("staff").document(targetUid).set(
                    mapOf(
                        "uid" to targetUid,
                        "email" to email,
                        "displayName" to displayName.ifBlank { "Staff Member" },
                        "role" to role,
                        "grantedBy" to ownerUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            firestore.collection("users").document(targetUid).update(
                mapOf(
                    "role" to role,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("assign_role", targetUid, "Assigned role=$role")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "staff/$targetUid", auth)
            Result.failure(e)
        }
    }

    suspend fun updateUserAccountStatus(targetUid: String, status: String): Result<Unit> {
        return try {
            requireUid()
            requireDb().collection("users").document(targetUid).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("user_status_$status", targetUid, "Updated account status to $status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid", auth)
            Result.failure(e)
        }
    }

    suspend fun sendNotification(
        titleAr: String,
        titleEn: String,
        bodyAr: String,
        bodyEn: String,
        type: String,
        targetAudience: String,
        targetUid: String?,
        appId: String?,
        imageUrl: String?
    ): Result<Unit> {
        return try {
            val firestore = requireDb()
            val uid = requireUid()
            val payload = mapOf(
                "titleAr" to titleAr.take(140),
                "titleEn" to titleEn.take(140),
                "bodyAr" to bodyAr.take(600),
                "bodyEn" to bodyEn.take(600),
                "type" to type,
                "targetAudience" to targetAudience,
                "targetUid" to targetUid,
                "appId" to appId,
                "imageUrl" to imageUrl,
                "senderUid" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            firestore.collection("notifications").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications", auth)
            Result.failure(e)
        }
    }

    suspend fun saveCategory(category: StoreCategory): Result<Unit> {
        return try {
            requireUid()
            val firestore = requireDb()
            val docRef = if (category.id.isBlank()) firestore.collection("categories").document()
            else firestore.collection("categories").document(category.id)
            docRef.set(
                mapOf(
                    "nameAr" to category.nameAr,
                    "nameEn" to category.nameEn,
                    "iconKey" to category.iconKey,
                    "sortOrder" to category.sortOrder,
                    "active" to category.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("save_category", docRef.id, category.nameEn)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "categories", auth)
            Result.failure(e)
        }
    }

    suspend fun saveStoreConfig(config: StoreConfig): Result<Unit> {
        return try {
            requireUid()
            val firestore = requireDb()
            firestore.collection("storeConfig").document("main").set(
                mapOf(
                    "active" to true,
                    "sectionOrder" to config.sectionOrder,
                    "heroTitleAr" to config.heroTitleAr,
                    "heroTitleEn" to config.heroTitleEn,
                    "heroSubtitleAr" to config.heroSubtitleAr,
                    "heroSubtitleEn" to config.heroSubtitleEn,
                    "heroBannerUrl" to config.heroBannerUrl,
                    "promoBannerTitle" to config.promoBannerTitle,
                    "promoBannerUrl" to config.promoBannerUrl,
                    "promoTargetAppId" to config.promoTargetAppId,
                    "aboutText" to config.aboutText,
                    "privacyText" to config.privacyText,
                    "termsText" to config.termsText,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
            ).await()
            logAdminAction("update_store_config", "main", "Updated home sections & storefront")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "storeConfig/main", auth)
            Result.failure(e)
        }
    }

    suspend fun seedDefaultCategories(): Result<Unit> {
        return try {
            requireUid()
            val firestore = requireDb()
            for (cat in StoreCatalogRepository.defaultCategoriesFallback()) {
                firestore.collection("categories").document(cat.id).set(
                    mapOf(
                        "nameAr" to cat.nameAr,
                        "nameEn" to cat.nameEn,
                        "iconKey" to cat.iconKey,
                        "sortOrder" to cat.sortOrder,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            saveStoreConfig(StoreConfig())
            logAdminAction("seed_store_defaults", "categories", "Initialized 8 default categories and StoreConfig")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "categories", auth)
            Result.failure(e)
        }
    }

    suspend fun moderateReview(reviewId: String, status: String): Result<Unit> {
        return try {
            requireUid()
            requireDb().collection("reviews").document(reviewId).update(
                mapOf(
                    "moderationStatus" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("moderate_review", reviewId, "status=$status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reviews/$reviewId", auth)
            Result.failure(e)
        }
    }

    suspend fun resolveReport(reportId: String, status: String): Result<Unit> {
        return try {
            requireUid()
            requireDb().collection("reports").document(reportId).update("status", status).await()
            logAdminAction("resolve_report", reportId, status)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId", auth)
            Result.failure(e)
        }
    }

    private suspend fun logAdminAction(action: String, targetId: String, details: String) {
        val firestore = db ?: return
        val user = auth?.currentUser ?: return
        runCatching {
            firestore.collection("adminLogs").document().set(
                mapOf(
                    "adminUid" to user.uid,
                    "adminEmail" to user.email,
                    "action" to action.take(80),
                    "targetId" to targetId.take(128),
                    "details" to details.take(500),
                    "timestamp" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
            ).await()
        }
    }

    private fun rethrowIfPureCancellation(error: Throwable, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        handleFirestoreError(firestoreError ?: error, op, path, auth)
    }
}
