package com.example.apk

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.example.data.model.ParsedApkMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.zip.ZipFile

object ApkInspector {

    suspend fun inspectUri(context: Context, uri: Uri): ParsedApkMetadata = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val displayName = queryDisplayName(context, uri)
        val tempFile = File(context.cacheDir, "inspect_${System.currentTimeMillis()}.tmp")

        try {
            val input = resolver.openInputStream(uri)
                ?: return@withContext ParsedApkMetadata(
                    isValidApk = false,
                    sourceDisplayName = displayName,
                    errorMessage = "تعذر فتح الملف المختار / Cannot open selected file"
                )

            input.use { stream ->
                tempFile.outputStream().use { out ->
                    stream.copyTo(out)
                }
            }

            if (!tempFile.exists() || tempFile.length() < 1024L) {
                return@withContext ParsedApkMetadata(
                    isValidApk = false,
                    sourceDisplayName = displayName,
                    errorMessage = "الملف فارغ أو تالف / File is empty or corrupted"
                )
            }

            if (!hasZipMagicBytes(tempFile)) {
                return@withContext ParsedApkMetadata(
                    isValidApk = false,
                    sourceDisplayName = displayName,
                    errorMessage = "هذا الملف ليس حزمة تطبيق صالحة (APK/AAB) / Invalid archive format"
                )
            }

            // Inspect ZIP entries to verify AndroidManifest.xml (APK) vs base/manifest (AAB)
            var hasApkManifest = false
            var hasAabManifest = false
            ZipFile(tempFile).use { zip ->
                hasApkManifest = zip.getEntry("AndroidManifest.xml") != null
                hasAabManifest = zip.getEntry("base/manifest/AndroidManifest.xml") != null
            }

            val fileSize = tempFile.length()
            val fileSha256 = computeSha256(tempFile)

            if (hasAabManifest && !hasApkManifest) {
                return@withContext ParsedApkMetadata(
                    isValidApk = false,
                    isAabBundle = true,
                    fileSizeBytes = fileSize,
                    sha256 = fileSha256,
                    sourceDisplayName = displayName,
                    errorMessage = "تم اختيار حزمة AAB. تتطلب حزم AAB التحويل إلى APK على السيرفر قبل التثبيت المباشر على الهاتف."
                )
            }

            if (!hasApkManifest) {
                return@withContext ParsedApkMetadata(
                    isValidApk = false,
                    sourceDisplayName = displayName,
                    errorMessage = "الملف لا يحتوي على AndroidManifest.xml ولا يمكن تثبيته كتطبيق أندرويد."
                )
            }

            val pm = context.packageManager
            val pkgInfo = getArchivePackageInfo(pm, tempFile.absolutePath)
                ?: return@withContext ParsedApkMetadata(
                    isValidApk = false,
                    sourceDisplayName = displayName,
                    errorMessage = "تعذر تحليل بيانات حزمة APK؛ قد يكون الملف تالفاً."
                )

            val appInfo = pkgInfo.applicationInfo
            val pkgName = pkgInfo.packageName ?: ""
            if (pkgName.isBlank()) {
                return@withContext ParsedApkMetadata(
                    isValidApk = false,
                    sourceDisplayName = displayName,
                    errorMessage = "حزمة APK تفتقر إلى Package Name صالح."
                )
            }

            var appLabel = pkgName
            var iconBitmap: Bitmap? = null
            var minSdk = 24
            var targetSdk = 36

            if (appInfo != null) {
                appInfo.sourceDir = tempFile.absolutePath
                appInfo.publicSourceDir = tempFile.absolutePath
                appLabel = runCatching { appInfo.loadLabel(pm).toString() }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: pkgName
                iconBitmap = runCatching { drawableToBitmap(appInfo.loadIcon(pm)) }.getOrNull()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    minSdk = appInfo.minSdkVersion
                }
                targetSdk = appInfo.targetSdkVersion
            }

            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
            val versionName = pkgInfo.versionName ?: "1.0.0"
            val permissions = pkgInfo.requestedPermissions?.toList()?.distinct() ?: emptyList()
            val certSha256 = extractSigningCertSha256(pkgInfo)

            ParsedApkMetadata(
                isValidApk = true,
                isAabBundle = false,
                packageName = pkgName,
                appLabel = appLabel,
                versionCode = versionCode.coerceAtLeast(1L),
                versionName = versionName,
                minSdk = minSdk.coerceAtLeast(16),
                targetSdk = targetSdk,
                fileSizeBytes = fileSize,
                sha256 = fileSha256,
                signingCertSha256 = certSha256,
                permissions = permissions,
                iconBitmap = iconBitmap,
                sourceDisplayName = displayName
            )
        } catch (e: Exception) {
            ParsedApkMetadata(
                isValidApk = false,
                sourceDisplayName = displayName,
                errorMessage = "فشل فحص الملف: ${e.localizedMessage ?: "خطأ غير معروف"}"
            )
        } finally {
            tempFile.delete()
        }
    }

    @Suppress("DEPRECATION")
    private fun getArchivePackageInfo(pm: PackageManager, path: String): PackageInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val flags = PackageManager.GET_META_DATA.toLong() or
                PackageManager.GET_PERMISSIONS.toLong() or
                PackageManager.GET_SIGNING_CERTIFICATES.toLong()
            pm.getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(flags))
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.getPackageArchiveInfo(
                path,
                PackageManager.GET_META_DATA or PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNING_CERTIFICATES
            )
        } else {
            pm.getPackageArchiveInfo(
                path,
                PackageManager.GET_META_DATA or PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNATURES
            )
        }
    }

    @Suppress("DEPRECATION")
    fun extractSigningCertSha256(pkgInfo: PackageInfo): String {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = pkgInfo.signingInfo
            signingInfo?.apkContentsSigners ?: signingInfo?.signingCertificateHistory
        } else {
            pkgInfo.signatures
        }
        val firstBytes = signatures?.firstOrNull()?.toByteArray() ?: return "UNSIGNED"
        val digest = MessageDigest.getInstance("SHA-256").digest(firstBytes)
        return digest.joinToString(":") { "%02X".format(it) }
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        FileInputStream(file).use { fis ->
            var read = fis.read(buffer)
            while (read > 0) {
                digest.update(buffer, 0, read)
                read = fis.read(buffer)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun hasZipMagicBytes(file: File): Boolean {
        val header = ByteArray(4)
        FileInputStream(file).use { fis ->
            if (fis.read(header) < 4) return false
        }
        return header[0] == 0x50.toByte() &&
            header[1] == 0x4B.toByte() &&
            header[2] == 0x03.toByte() &&
            header[3] == 0x04.toByte()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment ?: "app.apk"
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val w = drawable.intrinsicWidth.coerceAtLeast(128)
        val h = drawable.intrinsicHeight.coerceAtLeast(128)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
