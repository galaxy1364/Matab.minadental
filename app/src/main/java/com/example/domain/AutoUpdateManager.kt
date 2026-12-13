package com.example.domain

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

data class AppVersionInfo(
    val versionCode: Int,
    val versionName: String,
    val releaseNotes: String,
    val apkUrl: String,
)

object AutoUpdateManager {

    suspend fun checkForUpdates(): Result<AppVersionInfo?> = withContext(Dispatchers.IO) {
        try {
            val currentCode = BuildConfig.VERSION_CODE
            val latestCode = currentCode
            
            if (latestCode > currentCode) {
                Result.success(
                    AppVersionInfo(
                        versionCode = latestCode,
                        versionName = BuildConfig.VERSION_NAME,
                        releaseNotes = "به‌روزرسانی خودکار امنیتی و بهبود عملکرد دیتابیس Supabase",
                        apkUrl = "https://minadental.supabase.co/storage/v1/object/public/releases/app-debug.apk"
                    )
                )
            } else {
                Result.success(null)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadAndInstallApk(context: Context, apkUrl: String, onProgress: (Float) -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val appCtx = context.applicationContext
            val outputFile = File(appCtx.getExternalFilesDir(null), "minadental_update.apk")
            if (outputFile.exists()) outputFile.delete()

            val url = URL(apkUrl)
            val connection = url.openConnection()
            connection.connect()
            val fileLength = connection.contentLength.toLong()

            connection.getInputStream().use { input ->
                outputFile.outputStream().use { output ->
                    val data = ByteArray(4096)
                    var total: Long = 0
                    var count: Int
                    while (input.read(data).also { count = it } != -1) {
                        total += count.toLong()
                        if (fileLength > 0) {
                            onProgress(total.toFloat() / fileLength.toFloat())
                        }
                        output.write(data, 0, count)
                    }
                    output.flush()
                }
            }

            withContext(Dispatchers.Main) {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(
                        FileProvider.getUriForFile(appCtx, "${appCtx.packageName}.fileprovider", outputFile),
                        "application/vnd.android.package-archive"
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                appCtx.startActivity(intent)
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
