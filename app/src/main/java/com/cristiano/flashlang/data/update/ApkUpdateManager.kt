package com.cristiano.flashlang.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.time.Clock
import java.util.Locale
import java.util.concurrent.TimeUnit

internal const val APK_CACHE_MAX_AGE_MILLIS = 6L * 60L * 60L * 1000L

internal fun shouldDeleteCachedApk(
    fileAgeMillis: Long,
    currentVersion: String,
    cachedReleaseVersion: String?,
    maxAgeMillis: Long = APK_CACHE_MAX_AGE_MILLIS,
): Boolean {
    if (fileAgeMillis >= maxAgeMillis) return true
    if (cachedReleaseVersion.isNullOrBlank()) return true
    return !SemVerComparator.isNewer(cachedReleaseVersion, currentVersion)
}

fun formatFileSizeMb(bytes: Long): String {
    if (bytes <= 0L) return "Tamanho indisponível"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(Locale.forLanguageTag("pt-BR"), "%.1f MB", mb)
}

sealed interface ApkDownloadState {
    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progress: Float?,
    ) : ApkDownloadState

    data class Completed(val file: File) : ApkDownloadState
    data class Failed(val message: String) : ApkDownloadState
}

class ApkUpdateManager(
    private val context: Context,
    private val preferences: UpdatePreferences,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build(),
    private val clock: Clock = Clock.systemUTC(),
) {
    private val updatesDir: File
        get() = File(context.cacheDir, UPDATES_DIR_NAME)

    private val apkFile: File
        get() = File(updatesDir, APK_FILE_NAME)

    private val partialApkFile: File
        get() = File(updatesDir, PARTIAL_APK_FILE_NAME)

    fun cleanupOldApks(currentVersion: String) {
        val dir = updatesDir
        if (!dir.exists()) return
        val cachedVersion = preferences.readCachedRelease()?.version
        val now = clock.millis()
        dir.listFiles().orEmpty().forEach { file ->
            if (!file.isFile) return@forEach
            val isPartial = file.name.endsWith(".part", ignoreCase = true)
            val isApk = file.name.endsWith(".apk", ignoreCase = true)
            when {
                isPartial -> runCatching { file.delete() }
                isApk -> {
                    val ageMillis = (now - file.lastModified()).coerceAtLeast(0L)
                    if (shouldDeleteCachedApk(ageMillis, currentVersion, cachedVersion)) {
                        runCatching { file.delete() }
                    }
                }
            }
        }
    }

    fun getValidDownloadedApk(release: UpdateReleaseInfo): File? {
        val file = apkFile
        if (!file.exists() || !file.isFile || file.length() <= 0L) return null
        val cachedVersion = preferences.readCachedRelease()?.version
        if (cachedVersion.isNullOrBlank()) return null
        val isSameRelease = SemVerComparator.compare(cachedVersion, release.version) == 0
        if (!isSameRelease) return null
        if (release.apkSizeBytes > 0L && file.length() != release.apkSizeBytes) return null
        return file
    }

    fun downloadApk(url: String, expectedSizeBytes: Long): Flow<ApkDownloadState> = flow {
        val dir = updatesDir
        if (!dir.exists() && !dir.mkdirs()) {
            emit(ApkDownloadState.Failed("Não foi possível preparar a pasta de download."))
            return@flow
        }

        val target = apkFile
        val part = partialApkFile
        runCatching { if (part.exists()) part.delete() }

        var completed = false
        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", GitHubUpdateClient.USER_AGENT)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    emit(ApkDownloadState.Failed("Falha no download (HTTP ${response.code})."))
                    return@flow
                }
                val body = response.body
                    ?: run {
                        emit(ApkDownloadState.Failed("Arquivo de atualização vazio."))
                        return@flow
                    }

                val contentLength = body.contentLength()
                val totalBytes = when {
                    contentLength > 0L -> contentLength
                    expectedSizeBytes > 0L -> expectedSizeBytes
                    else -> -1L
                }

                emit(
                    ApkDownloadState.Downloading(
                        downloadedBytes = 0L,
                        totalBytes = totalBytes,
                        progress = if (totalBytes > 0L) 0f else null,
                    ),
                )

                var downloaded = 0L
                var lastEmittedBytes = 0L
                val buffer = ByteArray(16 * 1024)

                body.byteStream().use { input ->
                    FileOutputStream(part).use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val shouldEmit = downloaded - lastEmittedBytes >= 64 * 1024 ||
                                (totalBytes > 0L && downloaded >= totalBytes)
                            if (shouldEmit) {
                                lastEmittedBytes = downloaded
                                val progress = if (totalBytes > 0L) {
                                    (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    null
                                }
                                emit(
                                    ApkDownloadState.Downloading(
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes,
                                        progress = progress,
                                    ),
                                )
                            }
                        }
                        output.flush()
                    }
                }
            }

            currentCoroutineContext().ensureActive()
            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
            target.setLastModified(clock.millis())
            completed = true
            emit(ApkDownloadState.Completed(target))
        } catch (_: IOException) {
            emit(ApkDownloadState.Failed("Falha de conexão durante o download. Tente novamente."))
        } catch (exception: kotlinx.coroutines.CancellationException) {
            throw exception
        } catch (_: Exception) {
            emit(ApkDownloadState.Failed("Não foi possível baixar a atualização."))
        } finally {
            if (!completed) {
                runCatching { if (part.exists()) part.delete() }
            }
        }
    }.flowOn(Dispatchers.IO)

    fun canInstallPackages(): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun createUnknownSourcesSettingsIntent(): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun createInstallApkIntent(file: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    companion object {
        const val UPDATES_DIR_NAME = "updates"
        const val APK_FILE_NAME = "FlashLang-update.apk"
        const val PARTIAL_APK_FILE_NAME = "FlashLang-update.apk.part"
    }
}
