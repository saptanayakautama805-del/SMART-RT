package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AuthCancelledException : Exception("Proses masuk dengan Google dibatalkan.")

object FirebaseAuthHelper {
  private const val TAG = "Auth"

  fun currentFirebaseUser(): FirebaseUser? = Firebase.auth.currentUser

  @SuppressLint("DiscouragedApi")
  private fun resolveWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
  }

  suspend fun attemptAutoSignIn(context: Context): Result<FirebaseUser?> {
    val existing = Firebase.auth.currentUser
    if (existing != null) {
      return Result.success(existing)
    }
    return try {
      val webClientId = resolveWebClientId(context)
      if (webClientId == null) {
        Log.w(TAG, "default_web_client_id tidak tersedia (google-services.json belum terpasang)")
        return Result.success(null)
      }
      val credentialManager = CredentialManager.create(context)
      val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(webClientId)
        .setAutoSelectEnabled(true)
        .build()

      val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

      val result = credentialManager.getCredential(context, request)
      val firebaseUser = exchangeGoogleCredentialForFirebaseUser(result.credential)
      Result.success(firebaseUser)
    } catch (e: CancellationException) {
      throw e
    } catch (e: NoCredentialException) {
      Log.d(TAG, "Tidak ada akun Google tersimpan untuk auto sign-in", e)
      Result.success(null)
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "Auto sign-in dibatalkan pengguna", e)
      Result.success(null)
    } catch (e: Exception) {
      Log.w(TAG, "Auto sign-in tidak tersedia", e)
      Result.success(null)
    }
  }

  suspend fun signInWithGoogle(context: Context): Result<FirebaseUser> {
    return try {
      val webClientId = resolveWebClientId(context)
        ?: return Result.failure(
          IllegalStateException("Konfigurasi Firebase (google-services.json) belum tersedia pada build ini.")
        )
      val credentialManager = CredentialManager.create(context)
      val signInOption = GetSignInWithGoogleOption.Builder(webClientId)
        .build()

      val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

      val result = credentialManager.getCredential(context, request)
      val firebaseUser = exchangeGoogleCredentialForFirebaseUser(result.credential)
        ?: return Result.failure(IllegalStateException("Gagal memverifikasi kredensial Google."))
      Result.success(firebaseUser)
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "Sign-in cancelled by user", e)
      Result.failure(AuthCancelledException())
    } catch (e: NoCredentialException) {
      Log.w(TAG, "Tidak ada akun Google di perangkat", e)
      Result.failure(IllegalStateException("Tidak ditemukan akun Google di perangkat. Tambahkan akun Google terlebih dahulu."))
    } catch (e: Exception) {
      Log.e(TAG, "Gagal masuk dengan Google", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Gagal terhubung ke Firebase Authentication."))
    }
  }

  private suspend fun exchangeGoogleCredentialForFirebaseUser(
    credential: androidx.credentials.Credential,
  ): FirebaseUser? {
    if (credential is CustomCredential &&
      credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
      val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
      val authCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
      val authResult = Firebase.auth.signInWithCredential(authCredential).await()
      return authResult.user
    }
    return null
  }

  suspend fun signOut(context: Context) {
    withContext(NonCancellable) {
      try {
        val credentialManager = CredentialManager.create(context)
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w(TAG, "Gagal membersihkan credential state", e)
      }
      try {
        Firebase.auth.signOut()
      } catch (e: Exception) {
        Log.w(TAG, "Gagal signOut Firebase Auth", e)
      }
    }
  }
}
