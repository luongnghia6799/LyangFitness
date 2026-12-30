package com.lyang.fitness.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class ReleaseInfo(
    val tagName: String,
    val releaseName: String,
    val commitSha: String,
    val notes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
) {
    val shortSha: String get() = commitSha.take(7)
}

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentSha: String, val latestTag: String?) : UpdateCheckState
    data class UpdateAvailable(val currentSha: String, val release: ReleaseInfo) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

object AppUpdateChecker {
    private const val TIMEOUT_MS = 8_000

    suspend fun checkLatestRelease(
        localSha: String,
        githubRepo: String,
    ): UpdateCheckState = withContext(Dispatchers.IO) {
        try {
            val releaseUrl = "https://api.github.com/repos/$githubRepo/releases/latest"
            val (code, body) = httpGet(releaseUrl)
            if (code == 404) {
                return@withContext UpdateCheckState.UpToDate(
                    currentSha = localSha,
                    latestTag = null,
                )
            }
            if (code !in 200..299 || body.isNullOrBlank()) {
                return@withContext UpdateCheckState.Error("Không thể kết nối GitHub (HTTP $code)")
            }

            val json = JSONObject(body)
            val tagName = json.optString("tag_name").trim()
            val releaseName = json.optString("name").trim().ifEmpty { tagName }
            val notes = json.optString("body").trim()
            val htmlUrl = json.optString("html_url").trim()
                .ifEmpty { "https://github.com/$githubRepo/releases" }
            val targetCommitish = json.optString("target_commitish").trim()

            // Prefer direct .apk asset download link if attached to the release
            var apkDownloadUrl: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkDownloadUrl = asset.optString("browser_download_url").takeIf { it.isNotBlank() }
                        break
                    }
                }
            }

            // Resolve the exact commit SHA that the release tag points to
            val remoteSha = resolveTagCommitSha(githubRepo, tagName)
                ?: targetCommitish.takeIf { it.matches(Regex("[0-9a-fA-F]{7,40}")) }
                ?: ""

            val normalizedLocal = localSha.trim().lowercase()
            val normalizedRemote = remoteSha.trim().lowercase()

            val isDifferentSha = normalizedRemote.isNotEmpty() &&
                normalizedLocal.isNotEmpty() &&
                normalizedLocal != "dev" &&
                !normalizedRemote.equals(normalizedLocal, ignoreCase = true) &&
                !normalizedRemote.startsWith(normalizedLocal) &&
                !normalizedLocal.startsWith(normalizedRemote)

            if (isDifferentSha) {
                UpdateCheckState.UpdateAvailable(
                    currentSha = localSha,
                    release = ReleaseInfo(
                        tagName = tagName,
                        releaseName = releaseName,
                        commitSha = remoteSha,
                        notes = notes,
                        htmlUrl = htmlUrl,
                        apkDownloadUrl = apkDownloadUrl,
                    ),
                )
            } else {
                UpdateCheckState.UpToDate(
                    currentSha = localSha,
                    latestTag = tagName.takeIf { it.isNotBlank() },
                )
            }
        } catch (e: Exception) {
            UpdateCheckState.Error("Lỗi kiểm tra cập nhật: ${e.localizedMessage ?: "Mất kết nối mạng"}")
        }
    }

    private fun resolveTagCommitSha(githubRepo: String, tagName: String): String? {
        if (tagName.isBlank()) return null
        val encodedTag = URLEncoder.encode(tagName, "UTF-8")
        val commitUrl = "https://api.github.com/repos/$githubRepo/commits/$encodedTag"
        val (code, body) = httpGet(commitUrl)
        if (code !in 200..299 || body.isNullOrBlank()) return null
        return runCatching {
            JSONObject(body).optString("sha").trim().takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun httpGet(urlString: String): Pair<Int, String?> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "LyangFitness-Android")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }
            code to text
        } finally {
            conn.disconnect()
        }
    }
}
