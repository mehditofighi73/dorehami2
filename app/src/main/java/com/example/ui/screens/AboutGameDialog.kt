package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.updates.ApkDownloadProgress
import com.example.updates.AppUpdateManager
import com.example.updates.ReleaseMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AboutGameDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var isUpdating by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf("برای دریافت آخرین نسخه، دکمهٔ زیر را بزن.") }

    AlertDialog(
        onDismissRequest = { if (!isUpdating) onDismiss() },
        title = { Text("دربارهٔ پاتوق ۲") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "پاتوق ۲؛ شب‌نشینیِ توی گوشی. مجموعه‌ای از بازی‌های گروهی ایرانی برای ساختن لحظه‌های به‌یادماندنی کنار دوستان و خانواده.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("سازنده", style = MaterialTheme.typography.labelMedium)
                    Text(
                        "مهدی توفیقی نعیم",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = { uriHandler.openUri("https://github.com/mehditofighi73") },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("پروفایل گیت‌هاب سازنده")
                    }
                    TextButton(
                        onClick = { uriHandler.openUri("https://github.com/mehditofighi73/dorehami2") },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("مخزن سورس پاتوق ۲")
                    }
                }
                Text(
                    text = "نسخهٔ نصب‌شده: ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelLarge,
                )
                Button(
                    onClick = {
                        if (isUpdating) return@Button
                        scope.launch {
                            isUpdating = true
                            updateStatus = "در حال بررسی آخرین انتشار پایدار گیت‌هاب…"
                            try {
                                val latest = AppUpdateManager.fetchLatestAndroidAsset()
                                if (ReleaseMetadata.compareVersions(BuildConfig.VERSION_NAME, latest.version) >= 0) {
                                    updateStatus = "نسخهٔ نصب‌شده از آخرین انتشار پایدار قدیمی‌تر نیست (${latest.version})."
                                    return@launch
                                }

                                updateStatus = "نسخهٔ ${latest.version} پیدا شد؛ آماده‌سازی دانلود…"
                                if (!AppUpdateManager.canInstallPackages(context)) {
                                    AppUpdateManager.openInstallPermissionSettings(context)
                                    updateStatus = "اجازهٔ نصب برنامه از این منبع را در تنظیمات اندروید فعال کن و سپس دوباره دکمهٔ بروزرسانی را بزن."
                                    return@launch
                                }

                                val downloadId = withContext(Dispatchers.IO) {
                                    AppUpdateManager.enqueueApkDownload(context, latest)
                                }
                                var installedPromptOpened = false
                                repeat(600) {
                                    delay(1_000)
                                    val progress = withContext(Dispatchers.IO) {
                                        AppUpdateManager.getDownloadProgress(context, downloadId)
                                    }
                                    when (progress.status) {
                                        ApkDownloadProgress.Status.SUCCESSFUL -> {
                                            updateStatus = "دانلود کامل شد؛ در حال باز کردن نصب‌کنندهٔ اندروید…"
                                            AppUpdateManager.openDownloadedInstaller(context, downloadId)
                                            installedPromptOpened = true
                                            return@repeat
                                        }
                                        ApkDownloadProgress.Status.FAILED -> {
                                            throw IllegalStateException(
                                                "دانلود APK ناموفق بود (کد ${progress.failureReason ?: "نامشخص"}).",
                                            )
                                        }
                                        else -> {
                                            updateStatus = "در حال دانلود نسخهٔ ${latest.version}: ${progress.progressPercent}٪"
                                        }
                                    }
                                    if (installedPromptOpened) return@launch
                                }
                                if (!installedPromptOpened) {
                                    throw IllegalStateException("دانلود بیش از حد طول کشید؛ اتصال اینترنت را بررسی و دوباره تلاش کن.")
                                }
                            } catch (error: Exception) {
                                updateStatus = error.message ?: "بررسی یا نصب بروزرسانی ناموفق بود."
                            } finally {
                                isUpdating = false
                            }
                        }
                    },
                    enabled = !isUpdating,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isUpdating) "در حال بررسی و بروزرسانی…" else "بررسی و نصب آخرین نسخه")
                }
                Text(
                    text = updateStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "پس از دانلود، نصب‌کنندهٔ اندروید باز می‌شود. برای حفظ امنیت دستگاه، تأیید نهایی نصب با خودت است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !isUpdating) { Text("بستن") }
        },
    )
}
