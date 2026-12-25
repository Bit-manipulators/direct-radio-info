package com.directradioinfo.bitmanipulators.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val version: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val downloadUrl: String,
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String, val latestVersion: String?) : UpdateCheckResult
    data class Error(val message: String, val cause: Throwable? = null) : UpdateCheckResult
}

object UpdateChecker {

    private const val TIMEOUT_MS = 10_000

    private fun latestReleaseApiUrl(): String =
        "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest"

    fun checkLatestRelease(
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): UpdateCheckResult {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(latestReleaseApiUrl())
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "DirectRadioInfo-Android/$currentVersion")
            }

            val status = connection.responseCode
            if (status == HttpURLConnection.HTTP_NOT_FOUND) {
                return UpdateCheckResult.UpToDate(currentVersion = currentVersion, latestVersion = null)
            }
            if (status !in 200..299) {
                return UpdateCheckResult.Error("GitHub returned HTTP $status")
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)

            if (json.optBoolean("draft", false) || json.optBoolean("prerelease", false)) {
                return UpdateCheckResult.UpToDate(currentVersion = currentVersion, latestVersion = null)
            }

            val rawTag = json.optString("tag_name", "")
            val normalizedLatest = VersionComparator.normalize(rawTag)
            if (normalizedLatest.isEmpty()) {
                return UpdateCheckResult.UpToDate(currentVersion = currentVersion, latestVersion = null)
            }

            val htmlUrl = json.optString(
                "html_url",
                "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases",
            )
            var apkDownloadUrl: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        val candidate = asset.optString("browser_download_url", "")
                        if (candidate.isNotBlank()) {
                            apkDownloadUrl = candidate
                            break
                        }
                    }
                }
            }

            if (VersionComparator.isNewerVersion(normalizedLatest, currentVersion)) {
                val release = ReleaseInfo(
                    version = normalizedLatest,
                    title = json.optString("name", "v$normalizedLatest").ifBlank { "v$normalizedLatest" },
                    notes = json.optString("body", "").trim(),
                    htmlUrl = htmlUrl,
                    downloadUrl = apkDownloadUrl ?: htmlUrl,
                )
                UpdateCheckResult.UpdateAvailable(release)
            } else {
                UpdateCheckResult.UpToDate(
                    currentVersion = currentVersion,
                    latestVersion = normalizedLatest,
                )
            }
        } catch (t: Throwable) {
            UpdateCheckResult.Error(t.message ?: "Network error", t)
        } finally {
            connection?.disconnect()
        }
    }
}
