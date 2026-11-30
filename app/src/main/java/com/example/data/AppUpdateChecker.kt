package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
  val latestVersionCode: Int,
  val latestVersionName: String,
  val downloadUrl: String,
  val releasePageUrl: String,
  val releaseNotes: String,
  val publishedAt: String,
  val repoSlug: String,
)

object AppUpdateChecker {
  private const val TAG = "AppUpdateChecker"
  private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
  private val BUILD_CODE_REGEX = Regex("(?:Build|versionCode)[:\\s]+(\\d+)", RegexOption.IGNORE_CASE)
  private val VERSION_NAME_REGEX = Regex("v(\\d+\\.\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE)

  fun normalizeRepoSlug(raw: String): String {
    val trimmed = raw.trim()
      .removeSuffix("/")
      .removeSuffix(".git")
    if (trimmed.isBlank()) return ""
    val fromUrl = if (trimmed.contains("github.com/", ignoreCase = true)) {
      trimmed.substringAfter("github.com/", "")
        .split("/")
        .take(2)
        .joinToString("/")
    } else {
      trimmed
    }
    return if (REPO_SLUG_REGEX.matches(fromUrl)) fromUrl else ""
  }

  fun resolveConfiguredRepo(context: Context, overrideRepo: String = ""): String {
    val fromOverride = normalizeRepoSlug(overrideRepo)
    if (fromOverride.isNotEmpty()) return fromOverride
    val fromPrefs = normalizeRepoSlug(AuthSessionManager.getGithubRepo(context))
    if (fromPrefs.isNotEmpty()) return fromPrefs
    return normalizeRepoSlug(BuildConfig.GITHUB_REPO)
  }

  fun parseReleaseJson(
    jsonText: String,
    repoSlug: String,
    currentVersionCode: Int = BuildConfig.VERSION_CODE,
  ): AppUpdateInfo? {
    val root = JSONObject(jsonText)
    val releaseName = root.optString("name", "")
    val body = root.optString("body", "")
    val htmlUrl = root.optString("html_url", "https://github.com/$repoSlug/releases/tag/latest-apk")
    val publishedAt = root.optString("published_at", "")

    val combinedMeta = "$releaseName\n$body"
    val remoteVersionCode = BUILD_CODE_REGEX.find(combinedMeta)
      ?.groupValues?.getOrNull(1)
      ?.toIntOrNull()
      ?: return null

    if (remoteVersionCode <= currentVersionCode) {
      return null
    }

    val remoteVersionName = VERSION_NAME_REGEX.find(combinedMeta)
      ?.groupValues?.getOrNull(1)
      ?: "1.0.$remoteVersionCode"

    var apkDownloadUrl = ""
    val assets = root.optJSONArray("assets")
    if (assets != null) {
      for (i in 0 until assets.length()) {
        val asset = assets.optJSONObject(i) ?: continue
        val assetName = asset.optString("name", "")
        val browserUrl = asset.optString("browser_download_url", "")
        if (assetName.endsWith(".apk", ignoreCase = true) && browserUrl.isNotBlank()) {
          apkDownloadUrl = browserUrl
          break
        }
      }
    }

    return AppUpdateInfo(
      latestVersionCode = remoteVersionCode,
      latestVersionName = remoteVersionName,
      downloadUrl = apkDownloadUrl.ifBlank { htmlUrl },
      releasePageUrl = htmlUrl,
      releaseNotes = body.trim().ifBlank { releaseName },
      publishedAt = publishedAt,
      repoSlug = repoSlug,
    )
  }

  suspend fun checkForUpdate(
    context: Context,
    overrideRepo: String = "",
  ): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
    val repoSlug = resolveConfiguredRepo(context, overrideRepo)
    if (repoSlug.isBlank()) {
      return@withContext Result.success(null)
    }

    val endpoint = "https://api.github.com/repos/$repoSlug/releases/tags/latest-apk"
    var conn: HttpURLConnection? = null
    try {
      conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 8_000
        readTimeout = 8_000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "SMART-RT-Android/${BuildConfig.VERSION_NAME}")
      }
      val code = conn.responseCode
      if (code == HttpURLConnection.HTTP_NOT_FOUND) {
        return@withContext Result.success(null)
      }
      if (code !in 200..299) {
        return@withContext Result.failure(IllegalStateException("GitHub API mengembalikan HTTP $code"))
      }
      val body = conn.inputStream.bufferedReader().use { it.readText() }
      val parsed = parseReleaseJson(body, repoSlug, BuildConfig.VERSION_CODE)
      Result.success(parsed)
    } catch (e: Exception) {
      Log.w(TAG, "Gagal memeriksa pembaruan dari GitHub Releases", e)
      Result.failure(e)
    } finally {
      conn?.disconnect()
    }
  }

  fun openUpdateDownload(context: Context, update: AppUpdateInfo): Boolean {
    val targetUrl = update.downloadUrl.ifBlank { update.releasePageUrl }
    if (targetUrl.isBlank()) return false
    return try {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      true
    } catch (e: Exception) {
      Log.e(TAG, "Gagal membuka tautan pembaruan APK", e)
      false
    }
  }
}
