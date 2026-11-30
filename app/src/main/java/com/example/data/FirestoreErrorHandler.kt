package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

enum class OperationType(val label: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  GET("get"),
  LIST("list"),
  WRITE("write"),
}

fun handleFirestoreError(
  error: Exception,
  operationType: OperationType,
  path: String?,
): Nothing {
  if (error is CancellationException) throw error

  val user = try {
    Firebase.auth.currentUser
  } catch (_: Exception) {
    null
  }

  val json = JSONObject().apply {
    put("error", error.message ?: "Unknown Firestore error")
    put("operationType", operationType.label)
    put("path", path ?: "")
    put("authInfo", JSONObject().apply {
      put("userId", user?.uid ?: JSONObject.NULL)
      put("email", user?.email ?: JSONObject.NULL)
      put("emailVerified", user?.isEmailVerified ?: false)
      put("isAnonymous", user?.isAnonymous ?: false)
    })
  }
  Log.e("FirestoreError", json.toString(), error)
  throw IllegalStateException(
    "Sinkronisasi Firestore gagal (${operationType.label}): ${error.localizedMessage ?: "Periksa koneksi & izin akses."}",
    error,
  )
}
