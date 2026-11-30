package com.example.data

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object SecurityUtils {
  private val secureRandom = SecureRandom()
  private val idLocale = Locale("id", "ID")
  private val rupiahFormat = NumberFormat.getNumberInstance(idLocale)

  fun generateId(prefix: String): String =
    "$prefix-${UUID.randomUUID().toString().substring(0, 8).uppercase(Locale.ROOT)}"

  fun generateSalt(): String {
    val bytes = ByteArray(16)
    secureRandom.nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
  }

  fun hashPassword(password: String, salt: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    var bytes = digest.digest("$salt|$password".toByteArray(Charsets.UTF_8))
    repeat(2000) {
      bytes = digest.digest(bytes)
    }
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
  }

  fun verifyPassword(password: String, salt: String, expectedHash: String): Boolean {
    if (salt.isBlank() || expectedHash.isBlank()) return false
    val actual = hashPassword(password, salt)
    return MessageDigest.isEqual(
      actual.toByteArray(Charsets.UTF_8),
      expectedHash.toByteArray(Charsets.UTF_8),
    )
  }

  fun formatRupiah(amount: Long): String {
    val absFormatted = rupiahFormat.format(kotlin.math.abs(amount))
    return if (amount < 0) "-Rp $absFormatted" else "Rp $absFormatted"
  }

  fun formatCompactRupiah(amount: Long): String {
    val abs = kotlin.math.abs(amount).toDouble()
    val sign = if (amount < 0) "-" else ""
    return when {
      abs >= 1_000_000_000.0 -> String.format(idLocale, "%s%.1f M", sign, abs / 1_000_000_000.0)
      abs >= 1_000_000.0 -> String.format(idLocale, "%s%.1f Jt", sign, abs / 1_000_000.0)
      abs >= 1_000.0 -> String.format(idLocale, "%s%.0f Rb", sign, abs / 1_000.0)
      else -> "${sign}Rp ${amount.toInt()}"
    }
  }

  fun todayIso(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  fun nowDateTime(): String =
    SimpleDateFormat("dd MMM yyyy, HH:mm", idLocale).format(Date())

  fun nowTime(): String =
    SimpleDateFormat("HH:mm:ss", idLocale).format(Date())

  fun formatDisplayDate(isoOrDate: String): String {
    val clean = isoOrDate.trim()
    if (clean.isEmpty()) return "-"
    return try {
      val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(clean)
      if (parsed != null) SimpleDateFormat("dd MMM yyyy", idLocale).format(parsed) else clean
    } catch (_: Exception) {
      clean
    }
  }

  fun monthShortLabel(yearMonth: String): String {
    return try {
      val parsed = SimpleDateFormat("yyyy-MM", Locale.US).parse(yearMonth)
      if (parsed != null) SimpleDateFormat("MMM yy", idLocale).format(parsed) else yearMonth
    } catch (_: Exception) {
      yearMonth
    }
  }

  fun isValidEmail(email: String): Boolean =
    Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(email.trim())

  fun isValidUsername(username: String): Boolean =
    Regex("^[a-zA-Z0-9._-]{3,32}$").matches(username.trim())

  fun sanitizeCsvCell(value: Any?): String {
    var text = value?.toString()?.trim().orEmpty()
    if (text.isNotEmpty() && text.first() in charArrayOf('=', '+', '-', '@')) {
      text = "'$text"
    }
    return "\"${text.replace("\"", "\"\"")}\""
  }
}
