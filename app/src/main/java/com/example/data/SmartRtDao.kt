package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SmartRtDao {
  // Pengaturan
  @Query("SELECT * FROM pengaturan")
  fun observeSettings(): Flow<List<AppSettingEntity>>

  @Query("SELECT * FROM pengaturan")
  suspend fun getSettings(): List<AppSettingEntity>

  @Query("SELECT nilai FROM pengaturan WHERE kunci = :key LIMIT 1")
  suspend fun getSettingValue(key: String): String?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSetting(setting: AppSettingEntity)

  // Pengguna
  @Query("SELECT * FROM pengguna ORDER BY role ASC, nama ASC")
  fun observeUsers(): Flow<List<UserEntity>>

  @Query("SELECT * FROM pengguna ORDER BY role ASC, nama ASC")
  suspend fun observeUsersSnapshot(): List<UserEntity>

  @Query("SELECT COUNT(*) FROM pengguna")
  suspend fun countUsers(): Int

  @Query("SELECT * FROM pengguna WHERE LOWER(email) = LOWER(:email) AND role = 'super_admin' LIMIT 1")
  suspend fun findSuperAdminByEmail(email: String): UserEntity?

  @Query("SELECT * FROM pengguna WHERE LOWER(username) = LOWER(:username) LIMIT 1")
  suspend fun findUserByUsername(username: String): UserEntity?

  @Query("SELECT * FROM pengguna WHERE LOWER(username) = LOWER(:username) AND role != 'super_admin' LIMIT 1")
  suspend fun findMemberByUsername(username: String): UserEntity?

  @Query("SELECT * FROM pengguna WHERE userId = :userId LIMIT 1")
  suspend fun findUserById(userId: String): UserEntity?

  @Query("SELECT * FROM pengguna WHERE LOWER(username) = LOWER(:username) AND userId != :excludeUserId LIMIT 1")
  suspend fun findOtherUserByUsername(username: String, excludeUserId: String): UserEntity?

  @Query("SELECT * FROM pengguna WHERE LOWER(email) = LOWER(:email) AND userId != :excludeUserId LIMIT 1")
  suspend fun findOtherUserByEmail(email: String, excludeUserId: String): UserEntity?

  @Query("SELECT * FROM pengguna WHERE wargaId = :wargaId AND role = 'warga' AND LOWER(status) = 'aktif' AND userId != :excludeUserId LIMIT 1")
  suspend fun findActiveCitizenAccountByWargaId(wargaId: String, excludeUserId: String): UserEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertUser(user: UserEntity)

  @Transaction
  suspend fun syncNonAdminUsers(items: List<UserEntity>) {
    val nonAdmins = items.filter {
      it.userId.isNotBlank() &&
        it.username.isNotBlank() &&
        UserRole.fromKey(it.role) != UserRole.SUPER_ADMIN
    }
    if (nonAdmins.isEmpty()) return
    val existingById = observeUsersSnapshot().associateBy { it.userId }
    nonAdmins.forEach { incoming ->
      val existing = existingById[incoming.userId]
      upsertUser(
        incoming.copy(
          terakhirLogin = incoming.terakhirLogin.ifBlank { existing?.terakhirLogin ?: "" },
        ),
      )
    }
  }

  // Warga (E-Demografi)
  @Query("SELECT * FROM warga ORDER BY nama ASC")
  fun observeWarga(): Flow<List<WargaEntity>>

  @Query("SELECT * FROM warga WHERE wargaId = :wargaId LIMIT 1")
  suspend fun findWargaById(wargaId: String): WargaEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWarga(item: WargaEntity)

  @Query("DELETE FROM warga WHERE wargaId = :wargaId")
  suspend fun deleteWarga(wargaId: String)

  // Pengumuman
  @Query("SELECT * FROM pengumuman ORDER BY tanggal DESC")
  fun observePengumuman(): Flow<List<PengumumanEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPengumuman(item: PengumumanEntity)

  @Query("DELETE FROM pengumuman WHERE pengumumanId = :id")
  suspend fun deletePengumuman(id: String)

  // Pengajuan Surat (E-Service)
  @Query("SELECT * FROM pengajuan_surat ORDER BY tanggalPengajuan DESC")
  fun observePengajuanSurat(): Flow<List<PengajuanSuratEntity>>

  @Query("SELECT * FROM pengajuan_surat WHERE pengajuanId = :id LIMIT 1")
  suspend fun findPengajuanSuratById(id: String): PengajuanSuratEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPengajuanSurat(item: PengajuanSuratEntity)

  @Query("DELETE FROM pengajuan_surat WHERE pengajuanId = :id")
  suspend fun deletePengajuanSurat(id: String)

  // Kas (E-Finance)
  @Query("SELECT * FROM kas ORDER BY tanggal DESC, createdAtMillis DESC")
  fun observeKas(): Flow<List<KasTransaksiEntity>>

  @Query("SELECT * FROM kas WHERE transaksiId = :id LIMIT 1")
  suspend fun findKasById(id: String): KasTransaksiEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertKas(item: KasTransaksiEntity)

  @Query("DELETE FROM kas WHERE transaksiId = :id")
  suspend fun deleteKas(id: String)

  // SOS (E-Security)
  @Query("SELECT * FROM sos ORDER BY tanggal DESC")
  fun observeSos(): Flow<List<SosLaporanEntity>>

  @Query("SELECT * FROM sos WHERE sosId = :id LIMIT 1")
  suspend fun findSosById(id: String): SosLaporanEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSos(item: SosLaporanEntity)

  @Query("DELETE FROM sos WHERE sosId = :id")
  suspend fun deleteSos(id: String)

  // Pengaduan (E-Complaint)
  @Query("SELECT * FROM pengaduan ORDER BY tanggal DESC")
  fun observePengaduan(): Flow<List<PengaduanEntity>>

  @Query("SELECT * FROM pengaduan WHERE aduanId = :id LIMIT 1")
  suspend fun findPengaduanById(id: String): PengaduanEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPengaduan(item: PengaduanEntity)

  @Query("DELETE FROM pengaduan WHERE aduanId = :id")
  suspend fun deletePengaduan(id: String)

  // Demokrasi (E-Democracy)
  @Query("SELECT * FROM demokrasi ORDER BY tanggalMulai DESC")
  fun observePolling(): Flow<List<PollingEntity>>

  @Query("SELECT * FROM demokrasi WHERE pollingId = :id LIMIT 1")
  suspend fun findPollingById(id: String): PollingEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPolling(item: PollingEntity)

  @Query("DELETE FROM demokrasi WHERE pollingId = :id")
  suspend fun deletePolling(id: String)

  @Query("SELECT * FROM suara_polling")
  fun observeVotes(): Flow<List<SuaraPollingEntity>>

  @Query("SELECT COUNT(*) FROM suara_polling WHERE pollingId = :pollingId AND wargaId = :wargaId")
  suspend fun countCitizenVote(pollingId: String, wargaId: String): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertVote(vote: SuaraPollingEntity)

  // Kegiatan (E-Community)
  @Query("SELECT * FROM kegiatan ORDER BY tanggal DESC")
  fun observeKegiatan(): Flow<List<KegiatanEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertKegiatan(item: KegiatanEntity)

  @Query("DELETE FROM kegiatan WHERE kegiatanId = :id")
  suspend fun deleteKegiatan(id: String)

  // UMKM (E-UMKM)
  @Query("SELECT * FROM umkm ORDER BY namaUsaha ASC")
  fun observeUmkm(): Flow<List<UmkmEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertUmkm(item: UmkmEntity)

  @Query("DELETE FROM umkm WHERE umkmId = :id")
  suspend fun deleteUmkm(id: String)

  // Lingkungan (E-Environment)
  @Query("SELECT * FROM lingkungan ORDER BY tanggal DESC")
  fun observeLingkungan(): Flow<List<LingkunganEntity>>

  @Query("SELECT * FROM lingkungan WHERE laporanId = :id LIMIT 1")
  suspend fun findLingkunganById(id: String): LingkunganEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLingkungan(item: LingkunganEntity)

  @Query("DELETE FROM lingkungan WHERE laporanId = :id")
  suspend fun deleteLingkungan(id: String)

  // Log Aktivitas (E-Monitoring)
  @Query("SELECT * FROM log_aktivitas ORDER BY createdAtMillis DESC")
  fun observeLogs(): Flow<List<LogAktivitasEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLog(log: LogAktivitasEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLogs(items: List<LogAktivitasEntity>)

  // Snapshot helpers for full Firestore sync
  @Query("SELECT * FROM warga")
  suspend fun getWargaSnapshot(): List<WargaEntity>

  @Query("SELECT * FROM pengumuman")
  suspend fun getPengumumanSnapshot(): List<PengumumanEntity>

  @Query("SELECT * FROM pengajuan_surat")
  suspend fun getSuratSnapshot(): List<PengajuanSuratEntity>

  @Query("SELECT * FROM kas")
  suspend fun getKasSnapshot(): List<KasTransaksiEntity>

  @Query("SELECT * FROM sos")
  suspend fun getSosSnapshot(): List<SosLaporanEntity>

  @Query("SELECT * FROM pengaduan")
  suspend fun getPengaduanSnapshot(): List<PengaduanEntity>

  @Query("SELECT * FROM demokrasi")
  suspend fun getPollingSnapshot(): List<PollingEntity>

  @Query("SELECT * FROM suara_polling")
  suspend fun getVotesSnapshot(): List<SuaraPollingEntity>

  @Query("SELECT * FROM kegiatan")
  suspend fun getKegiatanSnapshot(): List<KegiatanEntity>

  @Query("SELECT * FROM umkm")
  suspend fun getUmkmSnapshot(): List<UmkmEntity>

  @Query("SELECT * FROM lingkungan")
  suspend fun getLingkunganSnapshot(): List<LingkunganEntity>

  @Query("SELECT * FROM log_aktivitas ORDER BY createdAtMillis DESC LIMIT 100")
  suspend fun getLogsSnapshot(): List<LogAktivitasEntity>

  @Query("DELETE FROM warga")
  suspend fun clearWarga()

  @Query("DELETE FROM pengumuman")
  suspend fun clearPengumuman()

  @Query("DELETE FROM pengajuan_surat")
  suspend fun clearSurat()

  @Query("DELETE FROM kas")
  suspend fun clearKas()

  @Query("DELETE FROM kas WHERE LOWER(status) IN ('disetujui', 'approved')")
  suspend fun clearApprovedKas()

  @Query("DELETE FROM sos")
  suspend fun clearSos()

  @Query("DELETE FROM pengaduan")
  suspend fun clearPengaduan()

  @Query("DELETE FROM demokrasi")
  suspend fun clearPolling()

  @Query("DELETE FROM suara_polling")
  suspend fun clearVotes()

  @Query("DELETE FROM kegiatan")
  suspend fun clearKegiatan()

  @Query("DELETE FROM umkm")
  suspend fun clearUmkm()

  @Query("DELETE FROM lingkungan")
  suspend fun clearLingkungan()

  @Transaction
  suspend fun replaceSettings(items: List<AppSettingEntity>) {
    items.forEach { upsertSetting(it) }
  }

  @Transaction
  suspend fun replaceApprovedKas(items: List<KasTransaksiEntity>) {
    clearApprovedKas()
    items.forEach { upsertKas(it) }
  }

  @Transaction
  suspend fun replaceAllKas(items: List<KasTransaksiEntity>) {
    clearKas()
    items.forEach { upsertKas(it) }
  }

  @Transaction
  suspend fun replaceWarga(items: List<WargaEntity>) {
    clearWarga()
    items.forEach { upsertWarga(it) }
  }

  @Transaction
  suspend fun replaceCommunity(pengumuman: List<PengumumanEntity>, kegiatan: List<KegiatanEntity>) {
    clearPengumuman()
    pengumuman.forEach { upsertPengumuman(it) }
    clearKegiatan()
    kegiatan.forEach { upsertKegiatan(it) }
  }

  @Transaction
  suspend fun replacePolling(items: List<PollingEntity>) {
    clearPolling()
    items.forEach { upsertPolling(it) }
  }

  @Transaction
  suspend fun replaceVotes(items: List<SuaraPollingEntity>) {
    clearVotes()
    items.forEach { insertVote(it) }
  }

  @Transaction
  suspend fun replaceSurat(items: List<PengajuanSuratEntity>) {
    clearSurat()
    items.forEach { upsertPengajuanSurat(it) }
  }

  @Transaction
  suspend fun replaceSos(items: List<SosLaporanEntity>) {
    clearSos()
    items.forEach { upsertSos(it) }
  }

  @Transaction
  suspend fun replacePengaduan(items: List<PengaduanEntity>) {
    clearPengaduan()
    items.forEach { upsertPengaduan(it) }
  }

  @Transaction
  suspend fun replaceUmkm(items: List<UmkmEntity>) {
    clearUmkm()
    items.forEach { upsertUmkm(it) }
  }

  @Transaction
  suspend fun replaceLingkungan(items: List<LingkunganEntity>) {
    clearLingkungan()
    items.forEach { upsertLingkungan(it) }
  }
}
