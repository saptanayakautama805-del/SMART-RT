package com.example.data

import android.content.Context
import java.util.concurrent.atomic.AtomicBoolean

object AppVisibilityTracker {
  private val foreground = AtomicBoolean(false)

  val isForeground: Boolean
    get() = foreground.get()

  fun setForeground(active: Boolean) {
    foreground.set(active)
  }
}

object AuthSessionManager {
  private const val PREFS_NAME = "smart_rt_session_prefs"
  private const val KEY_USER_ID = "logged_in_user_id"
  private const val KEY_NOTIF_ENABLED = "push_notif_enabled"
  private const val KEY_LAST_DIGEST = "last_notified_digest"
  private const val KEY_GITHUB_REPO = "github_update_repo"
  private const val KEY_LAST_UPDATE_VERSION = "last_notified_update_version"

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun saveLoggedInUser(context: Context, userId: String) {
    prefs(context).edit().putString(KEY_USER_ID, userId).apply()
  }

  fun getLoggedInUserId(context: Context): String? =
    prefs(context).getString(KEY_USER_ID, null)?.takeIf { it.isNotBlank() }

  fun clearSession(context: Context) {
    prefs(context).edit().remove(KEY_USER_ID).apply()
  }

  fun isPushNotifEnabled(context: Context): Boolean =
    prefs(context).getBoolean(KEY_NOTIF_ENABLED, true)

  fun setPushNotifEnabled(context: Context, enabled: Boolean) {
    prefs(context).edit().putBoolean(KEY_NOTIF_ENABLED, enabled).apply()
  }

  fun getLastNotifiedDigest(context: Context): String =
    prefs(context).getString(KEY_LAST_DIGEST, "") ?: ""

  fun setLastNotifiedDigest(context: Context, digest: String) {
    prefs(context).edit().putString(KEY_LAST_DIGEST, digest).apply()
  }

  fun getGithubRepo(context: Context): String =
    prefs(context).getString(KEY_GITHUB_REPO, "") ?: ""

  fun setGithubRepo(context: Context, repoSlug: String) {
    prefs(context).edit().putString(KEY_GITHUB_REPO, repoSlug).apply()
  }

  fun getLastNotifiedUpdateVersion(context: Context): Int =
    prefs(context).getInt(KEY_LAST_UPDATE_VERSION, 0)

  fun setLastNotifiedUpdateVersion(context: Context, versionCode: Int) {
    prefs(context).edit().putInt(KEY_LAST_UPDATE_VERSION, versionCode).apply()
  }
}
