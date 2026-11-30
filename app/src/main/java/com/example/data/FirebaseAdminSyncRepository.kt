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

class FirebaseAdminSyncRepository(
  private val db: FirebaseFirestore,
) {
  companion object {
    fun create(context: Context): FirebaseAdminSyncRepository {
      val databaseId = context.getString(R.string.firestore_database_id)
      return FirebaseAdminSyncRepository(FirebaseFirestore.getInstance(databaseId))
    }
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
}
