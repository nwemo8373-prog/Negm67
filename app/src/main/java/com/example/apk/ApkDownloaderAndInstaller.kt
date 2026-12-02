package com.example.apk

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.data.model.AppInstallStatus
import com.example.data.model.StoreApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

object ApkDownloaderAndInstaller {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    fun getApksDirectory(context: Context): File {
        val dir = File(context.filesDir, "apks")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getLocalApkFile(context: Context, appId: String, versionCode: Long): File {
        return File(getApksDirectory(context), "${appId}_v${versionCode}.apk")
    }

    @Suppress("DEPRECATION")
    fun inspectInstalledStatus(context: Context, app: StoreApp): AppInstallStatus {
        val pm = context.packageManager
        val pkgInfo: PackageInfo = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    app.packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(app.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                pm.getPackageInfo(app.packageName, PackageManager.GET_SIGNATURES)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            return AppInstallStatus.NOT_INSTALLED
        } catch (_: Exception) {
            return AppInstallStatus.NOT_INSTALLED
        }

        val installedVersion = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            pkgInfo.versionCode.toLong()
        }

        if (app.latestVersionCode <= installedVersion) {
            return AppInstallStatus.INSTALLED_UP_TO_DATE
        }

        val installedSig = ApkInspector.extractSigningCertSha256(pkgInfo)
        val incomingSig = app.signingCertificate.orEmpty()
        return if (incomingSig.isNotBlank() &&
            installedSig != "UNSIGNED" &&
            !installedSig.equals(incomingSig, ignoreCase = true)
        ) {
            AppInstallStatus.UPDATE_SIGNATURE_MISMATCH
        } else {
            AppInstallStatus.UPDATE_AVAILABLE_COMPATIBLE
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createUnknownSourcesSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun launchSystemInstaller(context: Context, apkFile: File): Result<Unit> {
        return runCatching {
            require(apkFile.exists()) { "APK file missing" }
            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        }
    }

    fun launchInstalledApp(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        appId: String,
        versionCode: Long,
        downloadUrl: String,
        expectedSha256: String?,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<Pair<File, String>> = withContext(Dispatchers.IO) {
        val targetFile = getLocalApkFile(context, appId, versionCode)
        val tempFile = File(getApksDirectory(context), "${appId}_v${versionCode}.part")

        try {
            require(downloadUrl.startsWith("https://") || downloadUrl.startsWith("http://")) {
                "رابط التنزيل غير صالح / Invalid APK URL"
            }

            val request = Request.Builder().url(downloadUrl).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("فشل التنزيل (HTTP ${response.code})")
                    )
                }
                val body = response.body ?: return@withContext Result.failure(
                    IllegalStateException("استجابة التنزيل فارغة")
                )
                val totalBytes = body.contentLength()
                val digest = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(16 * 1024)
                var downloaded = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        var read = input.read(buffer)
                        while (read >= 0) {
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read
                            onProgress(downloaded, totalBytes)
                            read = input.read(buffer)
                        }
                    }
                }

                val computedSha256 = digest.digest().joinToString("") { "%02x".format(it) }
                if (!expectedSha256.isNullOrBlank() &&
                    !computedSha256.equals(expectedSha256.trim(), ignoreCase = true)
                ) {
                    tempFile.delete()
                    return@withContext Result.failure(
                        SecurityException("فشل التحقق من سلامة الملف (SHA-256 mismatch)")
                    )
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                Result.success(targetFile to computedSha256)
            }
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(e)
        }
    }
}
