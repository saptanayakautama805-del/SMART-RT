package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class AdminProfileRemote(
  @DocumentId val userId: String = "",
  val email: String = "",
  val displayName: String = "",
  val role: String = "super_admin",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MemberAccountRemote(
  @DocumentId val accountId: String = "",
  val ownerId: String = "",
  val username: String = "",
  val nama: String = "",
  val noHp: String = "",
  val wargaId: String = "",
  val role: String = UserRole.WARGA.key,
  val status: String = "aktif",
  val passwordHash: String = "",
  val passwordSalt: String = "",
  val tanggalDaftar: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class RtWorkspaceSnapshot(
  val settings: List<AppSettingEntity> = emptyList(),
  val members: List<UserEntity> = emptyList(),
  val warga: List<WargaEntity> = emptyList(),
  val kas: List<KasTransaksiEntity> = emptyList(),
  val pengumuman: List<PengumumanEntity> = emptyList(),
  val surat: List<PengajuanSuratEntity> = emptyList(),
  val sos: List<SosLaporanEntity> = emptyList(),
  val lingkungan: List<LingkunganEntity> = emptyList(),
  val pengaduan: List<PengaduanEntity> = emptyList(),
  val polling: List<PollingEntity> = emptyList(),
  val votes: List<SuaraPollingEntity> = emptyList(),
  val kegiatan: List<KegiatanEntity> = emptyList(),
  val umkm: List<UmkmEntity> = emptyList(),
  val logs: List<LogAktivitasEntity> = emptyList(),
)

@Keep
@IgnoreExtraProperties
data class WorkspaceMemberRemote(
  @DocumentId val id: String = "",
  val ownerId: String = "",
  val memberUid: String = "",
  val displayName: String = "",
  val role: String = "warga",
  val status: String = "aktif",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class LiveWorkspaceSection(
  val sectionId: String = "",
  val ownerId: String = "",
  val updatedByName: String = "",
  val items: List<Map<String, Any?>> = emptyList(),
  val meta: Map<String, Any?> = emptyMap(),
)

data class StaffSyncBundle(
  val bundleId: String = "",
  val ownerId: String = "",
  val items: List<Map<String, Any?>> = emptyList(),
)

data class CitizenRequestRemote(
  val requestId: String = "",
  val ownerId: String = "",
  val submittedByUid: String = "",
  val requestType: String = "",
  val recordId: String = "",
  val payload: Map<String, Any?> = emptyMap(),
  val status: String = "pending",
  val recordStatus: String = "",
  val staffNote: String = "",
)

sealed interface WorkspaceJoinStatus {
  data object NotInitializedYet : WorkspaceJoinStatus
  data class Connected(
    val workspaceId: String,
    val ownerId: String,
    val memberRole: String,
    val status: String,
    val justCreated: Boolean = false,
  ) : WorkspaceJoinStatus
}

data class FirestoreUserRoleResult(
  val uid: String,
  val role: UserRole,
  val accessTier: UserAccessTier,
  val status: String,
  val sourcePath: String,
) {
  val isAdmin: Boolean get() = accessTier == UserAccessTier.ADMIN
}

class FirebaseAdminSyncRepository(
  private val db: FirebaseFirestore,
) {
  companion object {
    const val DEFAULT_WORKSPACE_ID = "rt32_rw07"

    fun create(context: Context): FirebaseAdminSyncRepository {
      val databaseId = context.getString(R.string.firestore_database_id)
      return FirebaseAdminSyncRepository(FirebaseFirestore.getInstance(databaseId))
    }
  }

  suspend fun checkUserRoleFromFirestore(
    uid: String,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Result<FirestoreUserRoleResult> {
    if (uid.isBlank()) {
      return Result.failure(IllegalStateException("User belum terautentikasi di Firebase."))
    }
    val memberPath = "workspaces/$workspaceId/members/$uid"
    return try {
      val memberSnap = db.collection("workspaces")
        .document(workspaceId)
        .collection("members")
        .document(uid)
        .get()
        .await()

      if (memberSnap.exists()) {
        val status = memberSnap.getString("status")?.takeIf { it.isNotBlank() } ?: "aktif"
        val rawRole = memberSnap.getString("role")
        val resolvedRole = if (status.equals("aktif", ignoreCase = true)) {
          UserRole.fromKey(rawRole)
        } else {
          UserRole.WARGA
        }
        return Result.success(
          FirestoreUserRoleResult(
            uid = uid,
            role = resolvedRole,
            accessTier = RolePermissions.accessTier(resolvedRole),
            status = status,
            sourcePath = memberPath,
          ),
        )
      }

      val adminSnap = db.collection("admins").document(uid).get().await()
      if (adminSnap.exists() && adminSnap.getString("role").equals(UserRole.SUPER_ADMIN.key, ignoreCase = true)) {
        return Result.success(
          FirestoreUserRoleResult(
            uid = uid,
            role = UserRole.SUPER_ADMIN,
            accessTier = UserAccessTier.ADMIN,
            status = "aktif",
            sourcePath = "admins/$uid",
          ),
        )
      }

      val wsSnap = db.collection("workspaces").document(workspaceId).get().await()
      if (wsSnap.exists() && wsSnap.getString("ownerId") == uid) {
        return Result.success(
          FirestoreUserRoleResult(
            uid = uid,
            role = UserRole.SUPER_ADMIN,
            accessTier = UserAccessTier.ADMIN,
            status = "aktif",
            sourcePath = "workspaces/$workspaceId",
          ),
        )
      }

      Result.success(
        FirestoreUserRoleResult(
          uid = uid,
          role = UserRole.WARGA,
          accessTier = UserAccessTier.WARGA,
          status = "aktif",
          sourcePath = memberPath,
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.GET, memberPath)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  fun observeUserRoleFromFirestore(
    uid: String,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Flow<FirestoreUserRoleResult> = callbackFlow {
    require(uid.isNotBlank()) { "User belum terautentikasi di Firebase." }
    val memberPath = "workspaces/$workspaceId/members/$uid"
    val reg = db.collection("workspaces")
      .document(workspaceId)
      .collection("members")
      .document(uid)
      .addSnapshotListener(MetadataChanges.EXCLUDE) { snap, err ->
        if (err != null) {
          try {
            handleFirestoreError(err, OperationType.GET, memberPath)
          } catch (wrapped: Exception) {
            close(wrapped)
          }
          return@addSnapshotListener
        }
        if (snap != null && snap.exists()) {
          val status = snap.getString("status")?.takeIf { it.isNotBlank() } ?: "aktif"
          val resolvedRole = if (status.equals("aktif", ignoreCase = true)) {
            UserRole.fromKey(snap.getString("role"))
          } else {
            UserRole.WARGA
          }
          trySend(
            FirestoreUserRoleResult(
              uid = uid,
              role = resolvedRole,
              accessTier = RolePermissions.accessTier(resolvedRole),
              status = status,
              sourcePath = memberPath,
            ),
          )
        }
      }
    awaitClose { reg.remove() }
  }

  suspend fun upsertAdminProfile(
    uid: String,
    email: String,
    displayName: String,
  ): Result<Unit> {
    val path = "admins/$uid"
    return try {
      val docRef = db.collection("admins").document(uid)
      val snap = docRef.get().await()
      if (!snap.exists()) {
        val data = mapOf<String, Any?>(
          "email" to email.trim().lowercase(),
          "displayName" to displayName.trim().ifBlank { "Super Admin RT 32" }.take(100),
          "role" to UserRole.SUPER_ADMIN.key,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        docRef.set(data).await()
      } else {
        val updates = mapOf<String, Any?>(
          "email" to email.trim().lowercase(),
          "displayName" to displayName.trim().ifBlank { "Super Admin RT 32" }.take(100),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        docRef.update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.WRITE, path)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  fun observeMemberAccounts(uid: String): Flow<List<MemberAccountRemote>> = callbackFlow {
    val path = "users/$uid/member_accounts"
    val registration = db.collection("users")
      .document(uid)
      .collection("member_accounts")
      .orderBy("username", Query.Direction.ASCENDING)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          try {
            handleFirestoreError(error, OperationType.LIST, path)
          } catch (wrapped: Exception) {
            close(wrapped)
          }
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(MemberAccountRemote::class.java)
            ?.copy(
              createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
              updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            )
        }.orEmpty()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }

  suspend fun syncMemberAccount(uid: String, user: UserEntity): Result<Unit> {
    if (UserRole.fromKey(user.role) == UserRole.SUPER_ADMIN) {
      return Result.success(Unit)
    }
    val path = "users/$uid/member_accounts/${user.userId}"
    return try {
      val docRef = db.collection("users")
        .document(uid)
        .collection("member_accounts")
        .document(user.userId)
      val snap = docRef.get().await()
      if (!snap.exists()) {
        val data = mapOf<String, Any?>(
          "ownerId" to uid,
          "username" to user.username.trim().lowercase(),
          "nama" to user.nama.trim().take(100),
          "noHp" to user.noHp.trim().take(30),
          "wargaId" to user.wargaId.trim().take(40),
          "role" to user.role,
          "status" to user.status.lowercase(),
          "passwordHash" to user.passwordHash,
          "passwordSalt" to user.passwordSalt,
          "tanggalDaftar" to user.tanggalDaftar.ifBlank { SecurityUtils.todayIso() },
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        docRef.set(data).await()
      } else {
        val updates = mapOf<String, Any?>(
          "username" to user.username.trim().lowercase(),
          "nama" to user.nama.trim().take(100),
          "noHp" to user.noHp.trim().take(30),
          "wargaId" to user.wargaId.trim().take(40),
          "role" to user.role,
          "status" to user.status.lowercase(),
          "passwordHash" to user.passwordHash,
          "passwordSalt" to user.passwordSalt,
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        docRef.update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.WRITE, path)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  suspend fun syncFullWorkspace(uid: String, snapshot: RtWorkspaceSnapshot): Result<Int> {
    val rootRef = db.collection("users").document(uid)
    var syncedCount = 0
    return try {
      // 1. Settings & editable branding
      for (setting in snapshot.settings) {
        val docId = setting.kunci.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val data = mapOf<String, Any?>(
          "ownerId" to uid,
          "kunci" to setting.kunci.take(64),
          "nilai" to setting.nilai.take(1000),
          "keterangan" to setting.keterangan.take(200),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        rootRef.collection("rt_settings").document(docId).set(data).await()
        syncedCount++
      }

      // 2. Member accounts
      for (member in snapshot.members) {
        if (UserRole.fromKey(member.role) != UserRole.SUPER_ADMIN) {
          val res = syncMemberAccount(uid, member)
          if (res.isFailure) throw res.exceptionOrNull()!!
          syncedCount++
        }
      }

      // 3. Warga (E-Demografi)
      for (w in snapshot.warga) {
        val data = mapOf<String, Any?>(
          "ownerId" to uid,
          "wargaId" to w.wargaId,
          "nama" to w.nama.take(120),
          "noHp" to w.noHp.take(30),
          "alamat" to w.alamat.take(300),
          "blok" to w.blok.take(40),
          "statusKependudukan" to w.statusKependudukan.take(40),
          "tanggalInput" to w.tanggalInput.take(30),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        rootRef.collection("warga").document(w.wargaId).set(data).await()
        syncedCount++
      }

      // 4. Kas Transaksi (E-Finance)
      for (tx in snapshot.kas) {
        val data = mapOf<String, Any?>(
          "ownerId" to uid,
          "transaksiId" to tx.transaksiId,
          "tanggal" to tx.tanggal.take(30),
          "jenis" to if (tx.jenis.equals("Keluar", ignoreCase = true)) "Keluar" else "Masuk",
          "kategori" to tx.kategori.ifBlank { "Umum" }.take(80),
          "keterangan" to tx.keterangan.take(500),
          "keteranganPublik" to tx.keteranganPublik.take(200),
          "nominal" to tx.nominal.coerceAtLeast(1L),
          "petugas" to tx.petugas.take(100),
          "status" to tx.status.ifBlank { "Menunggu" },
          "diperiksaOleh" to tx.diperiksaOleh.take(100),
          "diperiksaPada" to tx.diperiksaPada.take(30),
          "createdAtMillis" to tx.createdAtMillis,
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        rootRef.collection("kas_transaksi").document(tx.transaksiId).set(data).await()
        syncedCount++
      }

      // 5. All other RT operational modules
      suspend fun putModuleDoc(type: String, id: String, payload: Map<String, Any>) {
        val docKey = "${type}_${id}".replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val body = mapOf<String, Any>(
          "ownerId" to uid,
          "moduleType" to type,
          "recordId" to id.take(64),
          "payload" to payload,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        rootRef.collection("rt_modules").document(docKey).set(body).await()
        syncedCount++
      }

      snapshot.pengumuman.forEach {
        putModuleDoc("pengumuman", it.pengumumanId, mapOf(
          "pengumumanId" to it.pengumumanId, "judul" to it.judul, "isi" to it.isi,
          "pembuat" to it.pembuat, "tanggal" to it.tanggal, "status" to it.status,
        ))
      }
      snapshot.surat.forEach {
        putModuleDoc("surat", it.pengajuanId, mapOf(
          "pengajuanId" to it.pengajuanId, "wargaId" to it.wargaId, "jenisSurat" to it.jenisSurat,
          "keperluan" to it.keperluan, "status" to it.status,
          "catatanPengurus" to it.catatanPengurus, "tanggalPengajuan" to it.tanggalPengajuan,
        ))
      }
      snapshot.sos.forEach {
        putModuleDoc("sos", it.sosId, mapOf(
          "sosId" to it.sosId, "wargaId" to it.wargaId, "nama" to it.nama,
          "noHp" to it.noHp, "lokasi" to it.lokasi, "keterangan" to it.keterangan,
          "tanggal" to it.tanggal, "status" to it.status,
        ))
      }
      snapshot.lingkungan.forEach {
        putModuleDoc("lingkungan", it.laporanId, mapOf(
          "laporanId" to it.laporanId, "wargaId" to it.wargaId, "jenisLaporan" to it.jenisLaporan,
          "keterangan" to it.keterangan, "tanggal" to it.tanggal, "status" to it.status,
        ))
      }
      snapshot.pengaduan.forEach {
        putModuleDoc("pengaduan", it.aduanId, mapOf(
          "aduanId" to it.aduanId, "wargaId" to it.wargaId, "judul" to it.judul,
          "isi" to it.isi, "tanggal" to it.tanggal, "status" to it.status, "tanggapan" to it.tanggapan,
        ))
      }
      snapshot.polling.forEach {
        putModuleDoc("polling", it.pollingId, mapOf(
          "pollingId" to it.pollingId, "judul" to it.judul, "pertanyaan" to it.pertanyaan,
          "tanggalMulai" to it.tanggalMulai, "tanggalSelesai" to it.tanggalSelesai,
          "status" to it.status, "opsiPipe" to it.opsiPipe,
        ))
      }
      snapshot.votes.forEach {
        putModuleDoc("vote", it.voteId, mapOf(
          "voteId" to it.voteId, "pollingId" to it.pollingId, "wargaId" to it.wargaId,
          "pilihan" to it.pilihan, "tanggal" to it.tanggal,
        ))
      }
      snapshot.kegiatan.forEach {
        putModuleDoc("kegiatan", it.kegiatanId, mapOf(
          "kegiatanId" to it.kegiatanId, "namaKegiatan" to it.namaKegiatan,
          "deskripsi" to it.deskripsi, "tanggal" to it.tanggal,
          "lokasi" to it.lokasi, "status" to it.status,
        ))
      }
      snapshot.umkm.forEach {
        putModuleDoc("umkm", it.umkmId, mapOf(
          "umkmId" to it.umkmId, "namaUsaha" to it.namaUsaha, "pemilik" to it.pemilik,
          "kategori" to it.kategori, "kontak" to it.kontak, "deskripsi" to it.deskripsi, "status" to it.status,
        ))
      }
      snapshot.logs.forEach {
        putModuleDoc("log", it.logId, mapOf(
          "logId" to it.logId, "userId" to it.userId, "aktivitas" to it.aktivitas,
          "keterangan" to it.keterangan, "tanggal" to it.tanggal, "createdAtMillis" to it.createdAtMillis,
        ))
      }

      Result.success(syncedCount)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid")
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  suspend fun restoreWorkspace(uid: String): Result<RtWorkspaceSnapshot> {
    val rootRef = db.collection("users").document(uid)
    return try {
      val settingsSnap = rootRef.collection("rt_settings").get().await()
      val settings = settingsSnap.documents.mapNotNull { doc ->
        val kunci = doc.getString("kunci") ?: return@mapNotNull null
        val nilai = doc.getString("nilai") ?: ""
        val ket = doc.getString("keterangan") ?: ""
        AppSettingEntity(kunci, nilai, ket)
      }

      val wargaSnap = rootRef.collection("warga").get().await()
      val warga = wargaSnap.documents.mapNotNull { doc ->
        val id = doc.getString("wargaId") ?: doc.id
        val nama = doc.getString("nama") ?: return@mapNotNull null
        WargaEntity(
          wargaId = id,
          nama = nama,
          noHp = doc.getString("noHp") ?: "",
          alamat = doc.getString("alamat") ?: "",
          blok = doc.getString("blok") ?: "",
          statusKependudukan = doc.getString("statusKependudukan") ?: "Tetap",
          tanggalInput = doc.getString("tanggalInput") ?: SecurityUtils.todayIso(),
        )
      }

      val kasSnap = rootRef.collection("kas_transaksi").get().await()
      val kas = kasSnap.documents.mapNotNull { doc ->
        val id = doc.getString("transaksiId") ?: doc.id
        val tanggal = doc.getString("tanggal") ?: return@mapNotNull null
        KasTransaksiEntity(
          transaksiId = id,
          tanggal = tanggal,
          jenis = doc.getString("jenis") ?: "Masuk",
          kategori = doc.getString("kategori") ?: "Umum",
          keterangan = doc.getString("keterangan") ?: "",
          keteranganPublik = doc.getString("keteranganPublik") ?: "",
          nominal = doc.getLong("nominal") ?: 0L,
          petugas = doc.getString("petugas") ?: "",
          status = doc.getString("status") ?: "Menunggu",
          diperiksaOleh = doc.getString("diperiksaOleh") ?: "",
          diperiksaPada = doc.getString("diperiksaPada") ?: "",
          createdAtMillis = doc.getLong("createdAtMillis") ?: System.currentTimeMillis(),
        )
      }

      val membersResult = fetchMemberAccountsOnce(uid).getOrDefault(emptyList()).map {
        UserEntity(
          userId = it.accountId,
          email = "",
          username = it.username,
          nama = it.nama,
          noHp = it.noHp,
          wargaId = it.wargaId,
          role = it.role,
          status = it.status,
          tanggalDaftar = it.tanggalDaftar,
          passwordHash = it.passwordHash,
          passwordSalt = it.passwordSalt,
          terakhirLogin = "",
        )
      }

      val modulesSnap = rootRef.collection("rt_modules").get().await()
      val pengumuman = mutableListOf<PengumumanEntity>()
      val surat = mutableListOf<PengajuanSuratEntity>()
      val sos = mutableListOf<SosLaporanEntity>()
      val lingkungan = mutableListOf<LingkunganEntity>()
      val pengaduan = mutableListOf<PengaduanEntity>()
      val polling = mutableListOf<PollingEntity>()
      val votes = mutableListOf<SuaraPollingEntity>()
      val kegiatan = mutableListOf<KegiatanEntity>()
      val umkm = mutableListOf<UmkmEntity>()
      val logs = mutableListOf<LogAktivitasEntity>()

      modulesSnap.documents.forEach { doc ->
        val type = doc.getString("moduleType") ?: return@forEach
        @Suppress("UNCHECKED_CAST")
        val p = doc.get("payload") as? Map<String, Any?> ?: return@forEach
        fun str(k: String) = p[k]?.toString() ?: ""
        when (type) {
          "pengumuman" -> pengumuman += PengumumanEntity(
            str("pengumumanId"), str("judul"), str("isi"), str("pembuat"), str("tanggal"), str("status"),
          )
          "surat" -> surat += PengajuanSuratEntity(
            str("pengajuanId"), str("wargaId"), str("jenisSurat"), str("keperluan"),
            str("status"), str("catatanPengurus"), str("tanggalPengajuan"),
          )
          "sos" -> sos += SosLaporanEntity(
            str("sosId"), str("wargaId"), str("nama"), str("noHp"), str("lokasi"),
            str("keterangan"), str("tanggal"), str("status"),
          )
          "lingkungan" -> lingkungan += LingkunganEntity(
            str("laporanId"), str("wargaId"), str("jenisLaporan"), str("keterangan"),
            str("tanggal"), str("status"),
          )
          "pengaduan" -> pengaduan += PengaduanEntity(
            str("aduanId"), str("wargaId"), str("judul"), str("isi"),
            str("tanggal"), str("status"), str("tanggapan"),
          )
          "polling" -> polling += PollingEntity(
            str("pollingId"), str("judul"), str("pertanyaan"), str("tanggalMulai"),
            str("tanggalSelesai"), str("status"), str("opsiPipe"),
          )
          "vote" -> votes += SuaraPollingEntity(
            str("voteId"), str("pollingId"), str("wargaId"), str("pilihan"), str("tanggal"),
          )
          "kegiatan" -> kegiatan += KegiatanEntity(
            str("kegiatanId"), str("namaKegiatan"), str("deskripsi"), str("tanggal"),
            str("lokasi"), str("status"),
          )
          "umkm" -> umkm += UmkmEntity(
            str("umkmId"), str("namaUsaha"), str("pemilik"), str("kategori"),
            str("kontak"), str("deskripsi"), str("status"),
          )
          "log" -> logs += LogAktivitasEntity(
            str("logId"), str("userId"), str("aktivitas"), str("keterangan"),
            str("tanggal"), (p["createdAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
          )
        }
      }

      Result.success(
        RtWorkspaceSnapshot(
          settings = settings,
          members = membersResult,
          warga = warga,
          kas = kas,
          pengumuman = pengumuman,
          surat = surat,
          sos = sos,
          lingkungan = lingkungan,
          pengaduan = pengaduan,
          polling = polling,
          votes = votes,
          kegiatan = kegiatan,
          umkm = umkm,
          logs = logs,
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.LIST, "users/$uid")
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  suspend fun fetchMemberAccountsOnce(uid: String): Result<List<MemberAccountRemote>> {
    val path = "users/$uid/member_accounts"
    return try {
      val snap = db.collection("users")
        .document(uid)
        .collection("member_accounts")
        .orderBy("username", Query.Direction.ASCENDING)
        .get()
        .await()
      val items = snap.documents.mapNotNull { doc ->
        doc.toObject(MemberAccountRemote::class.java)
          ?.copy(
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
          )
      }
      Result.success(items)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.LIST, path)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  // ==================== SHARED RT WORKSPACE (REAL-TIME CROSS-DEVICE SYNC) ====================
  suspend fun ensureWorkspaceJoinedOrOwned(
    uid: String,
    displayName: String,
    namaRt: String,
    createIfMissingAsAdmin: Boolean,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Result<WorkspaceJoinStatus> {
    val wsPath = "workspaces/$workspaceId"
    return try {
      val wsRef = db.collection("workspaces").document(workspaceId)
      val wsSnap = wsRef.get().await()
      val cleanDisplay = displayName.trim().ifBlank { "Warga RT 32" }.take(100)
      val cleanNamaRt = namaRt.trim().ifBlank { "RT 32 / RW 07" }.take(80)

      val wasCreated = !wsSnap.exists()
      val ownerId = if (wasCreated) {
        if (!createIfMissingAsAdmin) {
          return Result.success(WorkspaceJoinStatus.NotInitializedYet)
        }
        val wsData = mapOf<String, Any>(
          "ownerId" to uid,
          "namaRt" to cleanNamaRt,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        wsRef.set(wsData).await()
        uid
      } else {
        wsSnap.getString("ownerId")?.takeIf { it.isNotBlank() }
          ?: return Result.success(WorkspaceJoinStatus.NotInitializedYet)
      }

      val memberRef = wsRef.collection("members").document(uid)
      val memberSnap = memberRef.get().await()
      val assignedRole: String
      val assignedStatus: String
      if (!memberSnap.exists()) {
        assignedRole = if (ownerId == uid) UserRole.SUPER_ADMIN.key else UserRole.WARGA.key
        assignedStatus = "aktif"
        val memberData = mapOf<String, Any>(
          "ownerId" to ownerId,
          "memberUid" to uid,
          "displayName" to cleanDisplay,
          "role" to assignedRole,
          "status" to assignedStatus,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        memberRef.set(memberData).await()
      } else {
        assignedRole = memberSnap.getString("role") ?: UserRole.WARGA.key
        assignedStatus = memberSnap.getString("status") ?: "aktif"
        if (cleanDisplay != memberSnap.getString("displayName")) {
          memberRef.update(
            mapOf(
              "displayName" to cleanDisplay,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          ).await()
        }
      }

      Result.success(
        WorkspaceJoinStatus.Connected(
          workspaceId = workspaceId,
          ownerId = ownerId,
          memberRole = assignedRole,
          status = assignedStatus,
          justCreated = wasCreated,
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.WRITE, wsPath)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  fun observeWorkspaceMembers(
    ownerId: String,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Flow<List<WorkspaceMemberRemote>> = callbackFlow {
    val path = "workspaces/$workspaceId/members"
    val reg = db.collection("workspaces")
      .document(workspaceId)
      .collection("members")
      .whereEqualTo("ownerId", ownerId)
      .addSnapshotListener { snap, err ->
        if (err != null) {
          try {
            handleFirestoreError(err, OperationType.LIST, path)
          } catch (wrapped: Exception) {
            close(wrapped)
          }
          return@addSnapshotListener
        }
        val list = snap?.documents?.mapNotNull { doc ->
          doc.toObject(WorkspaceMemberRemote::class.java)?.copy(
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
          )
        }.orEmpty()
        trySend(list)
      }
    awaitClose { reg.remove() }
  }

  suspend fun updateWorkspaceMemberRole(
    memberUid: String,
    newRole: String,
    newStatus: String,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Result<Unit> {
    val path = "workspaces/$workspaceId/members/$memberUid"
    return try {
      db.collection("workspaces")
        .document(workspaceId)
        .collection("members")
        .document(memberUid)
        .update(
          mapOf(
            "role" to newRole,
            "status" to newStatus,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.UPDATE, path)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  suspend fun syncWorkspaceMemberDisplayName(
    uid: String,
    displayName: String,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Result<Unit> {
    if (uid.isBlank()) return Result.success(Unit)
    val cleanDisplay = displayName.trim().take(100)
    if (cleanDisplay.isBlank()) return Result.success(Unit)
    val path = "workspaces/$workspaceId/members/$uid"
    return try {
      val docRef = db.collection("workspaces")
        .document(workspaceId)
        .collection("members")
        .document(uid)
      val snap = docRef.get().await()
      if (snap.exists() && snap.getString("displayName") != cleanDisplay) {
        docRef.update(
          mapOf(
            "displayName" to cleanDisplay,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.UPDATE, path)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  suspend fun publishLiveSection(
    ownerId: String,
    updatedByUid: String,
    updatedByName: String,
    sectionId: String,
    items: List<Map<String, Any?>>,
    meta: Map<String, Any?> = emptyMap(),
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Result<Unit> {
    val path = "workspaces/$workspaceId/live/$sectionId"
    return try {
      val docRef = db.collection("workspaces")
        .document(workspaceId)
        .collection("live")
        .document(sectionId)
      val sanitizedItems = items.take(500).map { row -> row.filterValues { it != null } }
      val sanitizedMeta = meta.filterValues { it != null }
      val cleanActor = updatedByName.trim().ifBlank { "Pengurus RT" }.take(100)
      val existing = docRef.get().await()
      if (!existing.exists()) {
        docRef.set(
          mapOf(
            "ownerId" to ownerId,
            "sectionId" to sectionId,
            "updatedByUid" to updatedByUid,
            "updatedByName" to cleanActor,
            "items" to sanitizedItems,
            "meta" to sanitizedMeta,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.update(
          mapOf(
            "updatedByUid" to updatedByUid,
            "updatedByName" to cleanActor,
            "items" to sanitizedItems,
            "meta" to sanitizedMeta,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.WRITE, path)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  fun observeLiveSection(
    sectionId: String,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Flow<LiveWorkspaceSection?> = callbackFlow {
    val path = "workspaces/$workspaceId/live/$sectionId"
    val reg = db.collection("workspaces")
      .document(workspaceId)
      .collection("live")
      .document(sectionId)
      .addSnapshotListener(MetadataChanges.EXCLUDE) { snap, err ->
        if (err != null) {
          try {
            handleFirestoreError(err, OperationType.GET, path)
          } catch (wrapped: Exception) {
            close(wrapped)
          }
          return@addSnapshotListener
        }
        if (snap == null || !snap.exists()) {
          trySend(null)
          return@addSnapshotListener
        }
        @Suppress("UNCHECKED_CAST")
        val rawItems = (snap.get("items") as? List<Map<String, Any?>>).orEmpty()
        @Suppress("UNCHECKED_CAST")
        val rawMeta = (snap.get("meta") as? Map<String, Any?>).orEmpty()
        trySend(
          LiveWorkspaceSection(
            sectionId = snap.getString("sectionId") ?: sectionId,
            ownerId = snap.getString("ownerId") ?: "",
            updatedByName = snap.getString("updatedByName") ?: "",
            items = rawItems,
            meta = rawMeta,
          ),
        )
      }
    awaitClose { reg.remove() }
  }

  suspend fun fetchLiveSectionsOnce(
    sectionIds: List<String>,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Result<List<LiveWorkspaceSection>> {
    return try {
      val sections = mutableListOf<LiveWorkspaceSection>()
      for (sectionId in sectionIds) {
        val snap = db.collection("workspaces")
          .document(workspaceId)
          .collection("live")
          .document(sectionId)
          .get()
          .await()
        if (snap.exists()) {
          @Suppress("UNCHECKED_CAST")
          val rawItems = (snap.get("items") as? List<Map<String, Any?>>).orEmpty()
          @Suppress("UNCHECKED_CAST")
          val rawMeta = (snap.get("meta") as? Map<String, Any?>).orEmpty()
          sections += LiveWorkspaceSection(
            sectionId = snap.getString("sectionId") ?: sectionId,
            ownerId = snap.getString("ownerId") ?: "",
            updatedByName = snap.getString("updatedByName") ?: "",
            items = rawItems,
            meta = rawMeta,
          )
        }
      }
      Result.success(sections)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun publishStaffBundle(
    ownerId: String,
    updatedByUid: String,
    bundleId: String,
    items: List<Map<String, Any?>>,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Result<Unit> {
    val path = "workspaces/$workspaceId/staff_sync/$bundleId"
    return try {
      val docRef = db.collection("workspaces")
        .document(workspaceId)
        .collection("staff_sync")
        .document(bundleId)
      val sanitizedItems = items.take(500).map { row -> row.filterValues { it != null } }
      val existing = docRef.get().await()
      if (!existing.exists()) {
        docRef.set(
          mapOf(
            "ownerId" to ownerId,
            "bundleId" to bundleId,
            "updatedByUid" to updatedByUid,
            "items" to sanitizedItems,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.update(
          mapOf(
            "updatedByUid" to updatedByUid,
            "items" to sanitizedItems,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.WRITE, path)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  fun observeStaffBundle(
    bundleId: String,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Flow<StaffSyncBundle?> = callbackFlow {
    val path = "workspaces/$workspaceId/staff_sync/$bundleId"
    val reg = db.collection("workspaces")
      .document(workspaceId)
      .collection("staff_sync")
      .document(bundleId)
      .addSnapshotListener(MetadataChanges.EXCLUDE) { snap, err ->
        if (err != null) {
          try {
            handleFirestoreError(err, OperationType.GET, path)
          } catch (wrapped: Exception) {
            close(wrapped)
          }
          return@addSnapshotListener
        }
        if (snap == null || !snap.exists()) {
          trySend(null)
          return@addSnapshotListener
        }
        @Suppress("UNCHECKED_CAST")
        val rawItems = (snap.get("items") as? List<Map<String, Any?>>).orEmpty()
        trySend(
          StaffSyncBundle(
            bundleId = snap.getString("bundleId") ?: bundleId,
            ownerId = snap.getString("ownerId") ?: "",
            items = rawItems,
          ),
        )
      }
    awaitClose { reg.remove() }
  }

  suspend fun fetchStaffBundlesOnce(
    bundleIds: List<String>,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Result<List<StaffSyncBundle>> {
    return try {
      val bundles = mutableListOf<StaffSyncBundle>()
      for (bundleId in bundleIds) {
        val snap = db.collection("workspaces")
          .document(workspaceId)
          .collection("staff_sync")
          .document(bundleId)
          .get()
          .await()
        if (snap.exists()) {
          @Suppress("UNCHECKED_CAST")
          val rawItems = (snap.get("items") as? List<Map<String, Any?>>).orEmpty()
          bundles += StaffSyncBundle(
            bundleId = snap.getString("bundleId") ?: bundleId,
            ownerId = snap.getString("ownerId") ?: "",
            items = rawItems,
          )
        }
      }
      Result.success(bundles)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun submitCitizenRequest(
    ownerId: String,
    uid: String,
    requestId: String,
    requestType: String,
    recordId: String,
    payload: Map<String, Any?>,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Result<Unit> {
    val path = "workspaces/$workspaceId/citizen_requests/$requestId"
    return try {
      val docRef = db.collection("workspaces")
        .document(workspaceId)
        .collection("citizen_requests")
        .document(requestId)
      docRef.set(
        mapOf(
          "ownerId" to ownerId,
          "submittedByUid" to uid,
          "requestType" to requestType,
          "recordId" to recordId.take(64),
          "payload" to payload.filterValues { it != null },
          "status" to "pending",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.CREATE, path)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  fun observeOwnerCitizenRequests(
    ownerId: String,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Flow<List<CitizenRequestRemote>> = callbackFlow {
    val path = "workspaces/$workspaceId/citizen_requests"
    val reg = db.collection("workspaces")
      .document(workspaceId)
      .collection("citizen_requests")
      .whereEqualTo("ownerId", ownerId)
      .addSnapshotListener { snap, err ->
        if (err != null) {
          try {
            handleFirestoreError(err, OperationType.LIST, path)
          } catch (wrapped: Exception) {
            close(wrapped)
          }
          return@addSnapshotListener
        }
        val list = snap?.documents?.mapNotNull { doc ->
          @Suppress("UNCHECKED_CAST")
          val payload = (doc.get("payload") as? Map<String, Any?>).orEmpty()
          CitizenRequestRemote(
            requestId = doc.id,
            ownerId = doc.getString("ownerId") ?: "",
            submittedByUid = doc.getString("submittedByUid") ?: "",
            requestType = doc.getString("requestType") ?: "",
            recordId = doc.getString("recordId") ?: "",
            payload = payload,
            status = doc.getString("status") ?: "pending",
            recordStatus = doc.getString("recordStatus") ?: "",
            staffNote = doc.getString("staffNote") ?: "",
          )
        }.orEmpty()
        trySend(list)
      }
    awaitClose { reg.remove() }
  }

  fun observeMyCitizenRequests(
    uid: String,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Flow<List<CitizenRequestRemote>> = callbackFlow {
    val path = "workspaces/$workspaceId/citizen_requests"
    val reg = db.collection("workspaces")
      .document(workspaceId)
      .collection("citizen_requests")
      .whereEqualTo("submittedByUid", uid)
      .addSnapshotListener { snap, err ->
        if (err != null) {
          try {
            handleFirestoreError(err, OperationType.LIST, path)
          } catch (wrapped: Exception) {
            close(wrapped)
          }
          return@addSnapshotListener
        }
        val list = snap?.documents?.mapNotNull { doc ->
          @Suppress("UNCHECKED_CAST")
          val payload = (doc.get("payload") as? Map<String, Any?>).orEmpty()
          CitizenRequestRemote(
            requestId = doc.id,
            ownerId = doc.getString("ownerId") ?: "",
            submittedByUid = doc.getString("submittedByUid") ?: "",
            requestType = doc.getString("requestType") ?: "",
            recordId = doc.getString("recordId") ?: "",
            payload = payload,
            status = doc.getString("status") ?: "pending",
            recordStatus = doc.getString("recordStatus") ?: "",
            staffNote = doc.getString("staffNote") ?: "",
          )
        }.orEmpty()
        trySend(list)
      }
    awaitClose { reg.remove() }
  }

  suspend fun markCitizenRequestProcessed(
    requestId: String,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Result<Unit> {
    val path = "workspaces/$workspaceId/citizen_requests/$requestId"
    return try {
      db.collection("workspaces")
        .document(workspaceId)
        .collection("citizen_requests")
        .document(requestId)
        .update(
          mapOf(
            "status" to "processed",
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.UPDATE, path)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  suspend fun updateCitizenRequestResolution(
    ownerId: String,
    recordId: String,
    recordStatus: String,
    staffNote: String,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Result<Unit> {
    if (ownerId.isBlank() || recordId.isBlank()) return Result.success(Unit)
    val path = "workspaces/$workspaceId/citizen_requests"
    return try {
      val snap = db.collection("workspaces")
        .document(workspaceId)
        .collection("citizen_requests")
        .whereEqualTo("ownerId", ownerId)
        .get()
        .await()
      val matching = snap.documents.filter { it.getString("recordId") == recordId }
      for (doc in matching) {
        doc.reference.update(
          mapOf(
            "status" to "processed",
            "recordStatus" to recordStatus.trim().take(40),
            "staffNote" to staffNote.trim().take(500),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.UPDATE, path)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }
}
