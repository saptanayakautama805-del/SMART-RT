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
  const val DEFAULT_GITHUB_REPO = "saptanayakautama805-del/SMART-RT"
  private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
  private val BUILD_CODE_REGEX = Regex("(?:Build|versionCode)[:\\s]+(\\d+)", RegexOption.IGNORE_CASE)
  private val VERSION_NAME_REGEX = Regex("v?(\\d+\\.\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE)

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
    val fromBuild = normalizeRepoSlug(BuildConfig.GITHUB_REPO)
    if (fromBuild.isNotEmpty()) return fromBuild
    return DEFAULT_GITHUB_REPO
  }

  private fun compareSemver(remote: String, current: String): Int {
    val rParts = remote.trim().removePrefix("v").removePrefix("V").split(".").map { it.toIntOrNull() ?: 0 }
    val cParts = current.trim().removePrefix("v").removePrefix("V").split(".").map { it.toIntOrNull() ?: 0 }
    val maxLen = maxOf(rParts.size, cParts.size)
    for (i in 0 until maxLen) {
      val r = rParts.getOrElse(i) { 0 }
      val c = cParts.getOrElse(i) { 0 }
      if (r != c) return r.compareTo(c)
    }
    return 0
  }

  fun parseReleaseJson(
    jsonText: String,
    repoSlug: String,
    currentVersionCode: Int = BuildConfig.VERSION_CODE,
    currentVersionName: String = BuildConfig.VERSION_NAME,
  ): AppUpdateInfo? {
    val root = JSONObject(jsonText)
    val releaseName = root.optString("name", "")
    val tagName = root.optString("tag_name", "")
    val body = root.optString("body", "")
    val htmlUrl = root.optString("html_url", "https://github.com/$repoSlug/releases/tag/latest-apk")
    val publishedAt = root.optString("published_at", "")

    val combinedMeta = "$releaseName\n$tagName\n$body"
    val parsedBuildCode = BUILD_CODE_REGEX.find(combinedMeta)
      ?.groupValues?.getOrNull(1)
      ?.toIntOrNull()
    val parsedVersionName = VERSION_NAME_REGEX.find("$releaseName\n$tagName")
      ?.groupValues?.getOrNull(1)
      ?: VERSION_NAME_REGEX.find(body)?.groupValues?.getOrNull(1)

    val isNewerByBuild = parsedBuildCode != null && parsedBuildCode > currentVersionCode
    val isNewerBySemver = parsedBuildCode == null &&
      parsedVersionName != null &&
      compareSemver(parsedVersionName, currentVersionName) > 0

    if (!isNewerByBuild && !isNewerBySemver) {
      return null
    }

    val remoteVersionCode = parsedBuildCode ?: (currentVersionCode + 1)
    val remoteVersionName = parsedVersionName ?: "1.0.$remoteVersionCode"

    var fallbackApkUrl = ""
    var versionedApkUrl = ""
    val buildMarker = "-b$remoteVersionCode"
    val assets = root.optJSONArray("assets")
    if (assets != null) {
      for (i in 0 until assets.length()) {
        val asset = assets.optJSONObject(i) ?: continue
        val assetName = asset.optString("name", "")
        val browserUrl = asset.optString("browser_download_url", "")
        if (assetName.endsWith(".apk", ignoreCase = true) && browserUrl.isNotBlank()) {
          if (assetName.contains(buildMarker, ignoreCase = true) ||
            assetName.contains("v$remoteVersionName", ignoreCase = true)
          ) {
            versionedApkUrl = browserUrl
            break
          }
          if (!assetName.equals("SMART-RT-32.apk", ignoreCase = true) && versionedApkUrl.isBlank()) {
            versionedApkUrl = browserUrl
          }
          if (fallbackApkUrl.isBlank()) {
            fallbackApkUrl = browserUrl
          }
        }
      }
    }
    val apkDownloadUrl = versionedApkUrl.ifBlank { fallbackApkUrl }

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

  private fun fetchReleaseFromEndpoint(
    endpoint: String,
    repoSlug: String,
  ): Result<AppUpdateInfo?> {
    var conn: HttpURLConnection? = null
    return try {
      conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        useCaches = false
        connectTimeout = 8_000
        readTimeout = 8_000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate")
        setRequestProperty("Pragma", "no-cache")
        setRequestProperty("User-Agent", "SMART-RT-Android/${BuildConfig.VERSION_NAME}")
      }
      val code = conn.responseCode
      if (code == HttpURLConnection.HTTP_NOT_FOUND) {
        return Result.success(null)
      }
      if (code !in 200..299) {
        return Result.failure(IllegalStateException("GitHub API mengembalikan HTTP $code"))
      }
      val body = conn.inputStream.bufferedReader().use { it.readText() }
      val parsed = parseReleaseJson(body, repoSlug, BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME)
      Result.success(parsed)
    } catch (e: Exception) {
      Log.w(TAG, "Gagal memeriksa pembaruan dari $endpoint", e)
      Result.failure(e)
    } finally {
      conn?.disconnect()
    }
  }

  private fun pickNewerUpdate(
    first: AppUpdateInfo?,
    second: AppUpdateInfo?,
  ): AppUpdateInfo? {
    if (first == null) return second
    if (second == null) return first
    val semverCmp = compareSemver(second.latestVersionName, first.latestVersionName)
    if (semverCmp != 0) {
      return if (semverCmp > 0) second else first
    }
    return if (second.latestVersionCode >= first.latestVersionCode) second else first
  }

  suspend fun checkForUpdate(
    context: Context,
    overrideRepo: String = "",
  ): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
    val repoSlug = resolveConfiguredRepo(context, overrideRepo)
    if (repoSlug.isBlank()) {
      return@withContext Result.success(null)
    }

    val tagResult = fetchReleaseFromEndpoint(
      "https://api.github.com/repos/$repoSlug/releases/tags/latest-apk",
      repoSlug,
    )
    val latestResult = fetchReleaseFromEndpoint(
      "https://api.github.com/repos/$repoSlug/releases/latest",
      repoSlug,
    )

    if (tagResult.isFailure && latestResult.isFailure) {
      return@withContext tagResult
    }

    val bestUpdate = pickNewerUpdate(
      tagResult.getOrNull(),
      latestResult.getOrNull(),
    )
    Result.success(bestUpdate)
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
