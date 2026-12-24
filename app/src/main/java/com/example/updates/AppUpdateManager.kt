package com.example.updates

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ApkDownloadProgress(
    val status: Status,
    val progressPercent: Int,
    val failureReason: Int? = null,
) {
    enum class Status { PENDING, RUNNING, PAUSED, SUCCESSFUL, FAILED }
}

object AppUpdateManager {
    private const val RELEASE_API =
        "https://api.github.com/repos/mehditofighi73/dorehami2/releases/latest"
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    suspend fun fetchLatestAndroidAsset(): AndroidReleaseAsset = withContext(Dispatchers.IO) {
        val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            useCaches = false
        }

        try {
            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("دریافت اطلاعات آخرین نسخه از گیت‌هاب ناموفق بود (HTTP $responseCode).")
            }

            val payload = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val release = JSONObject(payload)
            val assetsJson = release.optJSONArray("assets")
            val candidates = buildList {
                if (assetsJson != null) {
                    for (index in 0 until assetsJson.length()) {
                        val asset = assetsJson.optJSONObject(index) ?: continue
                        val name = asset.optString("name")
                        val url = asset.optString("browser_download_url")
                        if (name.isNotBlank() && url.isNotBlank()) {
                            add(ReleaseAssetCandidate(name = name, downloadUrl = url))
                        }
                    }
                }
            }

            ReleaseMetadata.findLatestAndroidAsset(
                tagName = release.optString("tag_name"),
                draft = release.optBoolean("draft", true),
                prerelease = release.optBoolean("prerelease", true),
                assets = candidates,
            ) ?: throw IOException("در آخرین انتشار پایدار، فایل APK معتبر پاتوق ۲ پیدا نشد.")
        } finally {
            connection.disconnect()
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        )
        if (context !is android.app.Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun enqueueApkDownload(context: Context, asset: AndroidReleaseAsset): Long {
        val expected = ReleaseMetadata.findLatestAndroidAsset(
            tagName = "v${asset.version}",
            draft = false,
            prerelease = false,
            assets = listOf(ReleaseAssetCandidate(asset.fileName, asset.downloadUrl)),
        ) ?: throw IOException("نشانی دانلود APK معتبر نیست.")

        val request = DownloadManager.Request(Uri.parse(expected.downloadUrl)).apply {
            setTitle("به‌روزرسانی پاتوق ۲")
            setDescription("در حال دریافت نسخه ${expected.version}")
            setMimeType(APK_MIME_TYPE)
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setAllowedOverMetered(true)
            setAllowedOverRoaming(false)
            setDestinationInExternalFilesDir(
                context,
                Environment.DIRECTORY_DOWNLOADS,
                expected.fileName,
            )
        }
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        return manager.enqueue(request)
    }

    fun getDownloadProgress(context: Context, downloadId: Long): ApkDownloadProgress {
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val cursor = manager.query(DownloadManager.Query().setFilterById(downloadId))
            ?: throw IOException("وضعیت دانلود قابل خواندن نیست.")
        cursor.use {
            if (!it.moveToFirst()) throw IOException("دانلود APK پیدا نشد.")
            val rawStatus = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            val downloaded = it.getLong(
                it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR),
            )
            val total = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
            val progress = if (total > 0L) {
                ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
            } else {
                0
            }
            val status = when (rawStatus) {
                DownloadManager.STATUS_PENDING -> ApkDownloadProgress.Status.PENDING
                DownloadManager.STATUS_RUNNING -> ApkDownloadProgress.Status.RUNNING
                DownloadManager.STATUS_PAUSED -> ApkDownloadProgress.Status.PAUSED
                DownloadManager.STATUS_SUCCESSFUL -> ApkDownloadProgress.Status.SUCCESSFUL
                DownloadManager.STATUS_FAILED -> ApkDownloadProgress.Status.FAILED
                else -> throw IOException("وضعیت ناشناخته‌ای برای دانلود APK دریافت شد.")
            }
            val reason = if (status == ApkDownloadProgress.Status.FAILED) {
                it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
            } else {
                null
            }
            return ApkDownloadProgress(status, progress, reason)
        }
    }

    fun openDownloadedInstaller(context: Context, downloadId: Long) {
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val apkUri = manager.getUriForDownloadedFile(downloadId)
            ?: throw IOException("فایل APK دانلودشده آماده نصب نیست.")
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
