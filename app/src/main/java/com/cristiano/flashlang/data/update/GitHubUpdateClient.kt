package com.cristiano.flashlang.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.time.Clock
import java.util.concurrent.TimeUnit

data class UpdateHttpResponse(
    val code: Int,
    val body: String,
    val eTag: String?,
)

interface UpdateHttpTransport {
    suspend fun get(url: String, headers: Map<String, String>): UpdateHttpResponse
}

class OkHttpUpdateHttpTransport(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
) : UpdateHttpTransport {
    override suspend fun get(url: String, headers: Map<String, String>): UpdateHttpResponse =
        withContext(Dispatchers.IO) {
            val requestBuilder = Request.Builder().url(url).get()
            headers.forEach { (key, value) -> requestBuilder.header(key, value) }
            client.newCall(requestBuilder.build()).execute().use { response ->
                UpdateHttpResponse(
                    code = response.code,
                    body = response.body?.string().orEmpty(),
                    eTag = response.header("ETag"),
                )
            }
        }
}

class GitHubUpdateClient(
    private val preferences: UpdatePreferences,
    private val transport: UpdateHttpTransport = OkHttpUpdateHttpTransport(),
    private val clock: Clock = Clock.systemUTC(),
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    suspend fun checkForUpdate(currentVersion: String): UpdateCheckResult {
        val cachedRelease = preferences.readCachedRelease()
        val cachedETag = preferences.cachedETag
        val headers = buildMap {
            put("Accept", "application/vnd.github+json")
            put("User-Agent", USER_AGENT)
            if (cachedRelease != null && !cachedETag.isNullOrBlank()) {
                put("If-None-Match", cachedETag)
            }
        }

        val response = try {
            transport.get(LATEST_RELEASE_URL, headers)
        } catch (_: IOException) {
            return UpdateCheckResult.Error(
                message = "Sem conexão com a internet. Verifique sua rede e tente novamente.",
                isNetworkError = true,
            )
        } catch (_: Exception) {
            return UpdateCheckResult.Error(
                message = "Não foi possível verificar atualizações agora.",
                isNetworkError = false,
            )
        }

        val now = clock.millis()
        return when (response.code) {
            304 -> {
                preferences.lastCheckAtMillis = now
                if (cachedRelease != null) {
                    evaluateRelease(cachedRelease, currentVersion)
                } else {
                    UpdateCheckResult.UpToDate(currentVersion)
                }
            }

            200 -> {
                val dto = try {
                    json.decodeFromString<GitHubReleaseDto>(response.body)
                } catch (_: Exception) {
                    return UpdateCheckResult.Error(
                        message = "Resposta inválida do GitHub ao verificar atualizações.",
                        isNetworkError = false,
                    )
                }

                if (dto.draft || dto.prerelease) {
                    preferences.lastCheckAtMillis = now
                    return UpdateCheckResult.UpToDate(currentVersion)
                }

                val release = mapRelease(dto)
                    ?: return UpdateCheckResult.Error(
                        message = "Não foi possível identificar a versão publicada.",
                        isNetworkError = false,
                    )

                preferences.saveCachedRelease(
                    release = release,
                    eTag = response.eTag,
                    checkedAtMillis = now,
                )
                evaluateRelease(release, currentVersion)
            }

            404 -> {
                preferences.lastCheckAtMillis = now
                UpdateCheckResult.UpToDate(currentVersion)
            }

            403, 429 -> UpdateCheckResult.Error(
                message = "Limite de consultas ao GitHub atingido. Tente novamente mais tarde.",
                isNetworkError = false,
            )

            else -> UpdateCheckResult.Error(
                message = "Não foi possível verificar atualizações (HTTP ${response.code}).",
                isNetworkError = false,
            )
        }
    }

    private fun evaluateRelease(
        release: UpdateReleaseInfo,
        currentVersion: String,
    ): UpdateCheckResult {
        return if (SemVerComparator.isNewer(release.version, currentVersion)) {
            UpdateCheckResult.UpdateAvailable(
                release = release,
                isIgnored = preferences.isVersionIgnored(release.version),
            )
        } else {
            UpdateCheckResult.UpToDate(currentVersion)
        }
    }

    private fun mapRelease(dto: GitHubReleaseDto): UpdateReleaseInfo? {
        val version = SemVerComparator.normalize(dto.tagName) ?: return null
        val apkAssets = dto.assets.filter { asset ->
            asset.name.endsWith(".apk", ignoreCase = true) &&
                asset.browserDownloadUrl.isNotBlank()
        }
        val selectedApk = apkAssets.firstOrNull { it.name.contains("flashlang", ignoreCase = true) }
            ?: apkAssets.firstOrNull()

        return UpdateReleaseInfo(
            version = version,
            title = dto.name.trim().ifEmpty { "FlashLang v$version" },
            releaseNotes = dto.body.trim(),
            htmlUrl = dto.htmlUrl.trim().ifEmpty { RELEASES_FALLBACK_URL },
            apkDownloadUrl = selectedApk?.browserDownloadUrl,
            apkSizeBytes = selectedApk?.size ?: 0L,
            apkFileName = selectedApk?.name,
        )
    }

    companion object {
        const val LATEST_RELEASE_URL = "https://api.github.com/repos/crisgdo/FlashLang/releases/latest"
        const val RELEASES_FALLBACK_URL = "https://github.com/crisgdo/FlashLang/releases"
        const val USER_AGENT = "FlashLang-Android"
    }
}
