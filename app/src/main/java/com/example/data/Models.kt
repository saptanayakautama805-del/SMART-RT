package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class UserRole(val key: String, val label: String) {
  SUPER_ADMIN("super_admin", "Super Admin"),
  KETUA_RT("ketua_rt", "Ketua RT"),
  SEKRETARIS("sekretaris", "Sekretaris"),
  BENDAHARA("bendahara", "Bendahara"),
  PENGURUS("pengurus", "Pengurus"),
  WARGA("warga", "Warga");

  companion object {
    fun fromKey(key: String?): UserRole =
      entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: WARGA
  }
}

enum class RtModule(
  val key: String,
  val title: String,
  val shortDesc: String,
  val detail: String,
) {
  DEMOGRAFI(
    key = "demografi",
    title = "E-Demografi",
    shortDesc = "Data warga & keluarga",
    detail = "Pendataan warga, data keluarga, perubahan status kependudukan, dan rekapitulasi penduduk.",
  ),
  SERVICE(
    key = "service",
    title = "E-Service",
    shortDesc = "Administrasi & surat",
    detail = "Pengajuan surat pengantar, pemantauan status permohonan, dan arsip pelayanan.",
  ),
  FINANCE(
    key = "finance",
    title = "E-Finance",
    shortDesc = "Kas & transaksi",
    detail = "Pencatatan kas masuk, kas keluar, iuran warga, persetujuan Ketua RT, dan laporan keuangan transparan.",
  ),
  SECURITY(
    key = "security",
    title = "E-Security",
    shortDesc = "Keamanan & SOS",
    detail = "Laporan SOS, pencatatan kejadian keamanan, dan informasi darurat lingkungan.",
  ),
  ENVIRONMENT(
    key = "environment",
    title = "E-Environment",
    shortDesc = "Kebersihan lingkungan",
    detail = "Laporan kebersihan, drainase, penerangan jalan, fasilitas umum, dan kondisi lingkungan.",
  ),
  COMPLAINT(
    key = "complaint",
    title = "E-Complaint",
    shortDesc = "Aspirasi warga",
    detail = "Pengiriman aduan warga, tindak lanjut pengurus, tanggapan, dan status penyelesaian.",
  ),
  DEMOCRACY(
    key = "democracy",
    title = "E-Democracy",
    shortDesc = "Polling & pemilihan",
    detail = "Polling digital, musyawarah warga, pemungutan suara terverifikasi, dan rekapitulasi hasil.",
  ),
  COMMUNITY(
    key = "community",
    title = "E-Community",
    shortDesc = "Agenda & pengumuman",
    detail = "Pengumuman resmi warga, agenda kerja bakti, dan kalender kegiatan komunitas.",
  ),
  UMKM(
    key = "umkm",
    title = "E-UMKM",
    shortDesc = "Usaha warga",
    detail = "Direktori UMKM warga, kategori usaha, kontak pemilik, dan promosi ekonomi lokal.",
  ),
  MONITORING(
    key = "monitoring",
    title = "E-Monitoring",
    shortDesc = "Laporan & evaluasi",
    detail = "Rekap aktivitas sistem, audit jejak perubahan, dan evaluasi pelayanan pengurus.",
  );

  companion object {
    fun fromKey(key: String?): RtModule? =
      entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) }
  }
}

enum class UserAccessTier(val label: String) {
  ADMIN("Admin"),
  WARGA("Warga");
}

data class NavigationOptions(
  val accessTier: UserAccessTier,
  val effectiveRole: UserRole,
  val showDashboard: Boolean = true,
  val visibleModules: List<RtModule>,
  val showAccountSettings: Boolean = true,
  val showAdminManagement: Boolean,
  val showKasExportTools: Boolean,
  val showQuickManageShortcut: Boolean,
)

object RolePermissions {
  private val permissionsMap: Map<UserRole, Set<String>> = mapOf(
    UserRole.SUPER_ADMIN to setOf("*"),
    UserRole.KETUA_RT to setOf(
      "warga.read", "warga.write",
      "pengumuman.read", "pengumuman.write",
      "surat.read", "surat.create", "surat.approve", "surat.manage",
      "kas.read", "kas.approve", "laporan.read",
      "sos.read", "sos.create", "sos.manage",
      "pengaduan.read", "pengaduan.create", "pengaduan.manage",
      "polling.read", "polling.manage",
      "kegiatan.read", "kegiatan.manage",
      "umkm.read", "umkm.manage",
      "lingkungan.read", "lingkungan.create", "lingkungan.manage",
    ),
    UserRole.SEKRETARIS to setOf(
      "warga.read", "warga.write",
      "pengumuman.read", "pengumuman.write",
      "surat.read", "surat.create", "surat.manage",
      "pengaduan.read", "pengaduan.create", "pengaduan.manage",
      "kegiatan.read", "kegiatan.manage",
      "lingkungan.read", "lingkungan.create", "lingkungan.manage",
      "sos.read",
    ),
    UserRole.BENDAHARA to setOf(
      "warga.read", "kas.read", "kas.write", "laporan.read",
    ),
    UserRole.PENGURUS to setOf(
      "warga.read", "pengumuman.read", "surat.read", "pengaduan.read",
      "kegiatan.read", "lingkungan.read", "sos.read", "umkm.read", "polling.read",
    ),
    UserRole.WARGA to setOf(
      "warga.read", "warga.write_self",
      "kas.read",
      "pengumuman.read",
      "surat.read", "surat.create",
      "sos.read", "sos.create",
      "pengaduan.read", "pengaduan.create",
      "polling.read", "polling.vote",
      "kegiatan.read", "umkm.read",
      "lingkungan.read", "lingkungan.create",
    ),
  )

  fun hasPermission(role: UserRole, permission: String): Boolean {
    val perms = permissionsMap[role].orEmpty()
    return role == UserRole.SUPER_ADMIN || "*" in perms || permission in perms
  }

  fun accessTier(role: UserRole): UserAccessTier =
    if (role == UserRole.WARGA) UserAccessTier.WARGA else UserAccessTier.ADMIN

  fun isAdminRole(role: UserRole): Boolean = accessTier(role) == UserAccessTier.ADMIN

  fun isAdminRoleKey(roleKey: String?): Boolean = isAdminRole(UserRole.fromKey(roleKey))

  fun resolveEffectiveRole(
    localUserRole: UserRole,
    firestoreRole: UserRole?,
    firestoreStatus: String?,
  ): UserRole {
    if (firestoreRole == null) return localUserRole
    if (!firestoreStatus.isNullOrBlank() && !firestoreStatus.equals("aktif", ignoreCase = true)) {
      return UserRole.WARGA
    }
    if (localUserRole == UserRole.WARGA) {
      return UserRole.WARGA
    }
    return if (firestoreRole == UserRole.WARGA) UserRole.WARGA else firestoreRole
  }

  fun navigationOptionsFor(
    role: UserRole,
    accessTier: UserAccessTier = accessTier(role),
  ): NavigationOptions {
    val isAdmin = accessTier == UserAccessTier.ADMIN && role != UserRole.WARGA
    val isSuperAdmin = isAdmin && role == UserRole.SUPER_ADMIN
    return NavigationOptions(
      accessTier = if (isAdmin) UserAccessTier.ADMIN else UserAccessTier.WARGA,
      effectiveRole = if (isAdmin) role else UserRole.WARGA,
      showDashboard = true,
      visibleModules = visibleModules(if (isAdmin) role else UserRole.WARGA),
      showAccountSettings = true,
      showAdminManagement = isSuperAdmin,
      showKasExportTools = isSuperAdmin,
      showQuickManageShortcut = isSuperAdmin,
    )
  }

  fun visibleModules(role: UserRole): List<RtModule> = when (role) {
    UserRole.SUPER_ADMIN -> RtModule.entries
    UserRole.KETUA_RT -> listOf(
      RtModule.DEMOGRAFI, RtModule.SERVICE, RtModule.FINANCE, RtModule.SECURITY,
      RtModule.ENVIRONMENT, RtModule.COMPLAINT, RtModule.DEMOCRACY,
      RtModule.COMMUNITY, RtModule.UMKM, RtModule.MONITORING,
    )
    UserRole.SEKRETARIS -> listOf(
      RtModule.DEMOGRAFI, RtModule.SERVICE, RtModule.SECURITY,
      RtModule.ENVIRONMENT, RtModule.COMPLAINT, RtModule.COMMUNITY,
    )
    UserRole.BENDAHARA -> listOf(RtModule.DEMOGRAFI, RtModule.FINANCE, RtModule.MONITORING)
    UserRole.PENGURUS -> listOf(
      RtModule.DEMOGRAFI, RtModule.SERVICE, RtModule.SECURITY, RtModule.ENVIRONMENT,
      RtModule.COMPLAINT, RtModule.DEMOCRACY, RtModule.COMMUNITY, RtModule.UMKM,
    )
    UserRole.WARGA -> listOf(
      RtModule.DEMOGRAFI, RtModule.FINANCE, RtModule.SERVICE, RtModule.SECURITY,
      RtModule.ENVIRONMENT, RtModule.COMPLAINT, RtModule.DEMOCRACY,
      RtModule.COMMUNITY, RtModule.UMKM,
    )
  }

  fun canCreate(role: UserRole, module: RtModule): Boolean = when (module) {
    RtModule.DEMOGRAFI -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT, UserRole.SEKRETARIS)
    RtModule.SERVICE -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT, UserRole.SEKRETARIS, UserRole.WARGA)
    RtModule.FINANCE -> role in setOf(UserRole.SUPER_ADMIN, UserRole.BENDAHARA)
    RtModule.SECURITY -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT, UserRole.WARGA)
    RtModule.ENVIRONMENT -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT, UserRole.SEKRETARIS, UserRole.WARGA)
    RtModule.COMPLAINT -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT, UserRole.SEKRETARIS, UserRole.WARGA)
    RtModule.DEMOCRACY -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT)
    RtModule.COMMUNITY -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT, UserRole.SEKRETARIS)
    RtModule.UMKM -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT)
    RtModule.MONITORING -> false
  }

  fun canEdit(role: UserRole, module: RtModule): Boolean = when (module) {
    RtModule.DEMOGRAFI -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT, UserRole.SEKRETARIS, UserRole.WARGA)
    RtModule.SERVICE -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT, UserRole.SEKRETARIS)
    RtModule.FINANCE -> role in setOf(UserRole.SUPER_ADMIN, UserRole.BENDAHARA)
    RtModule.SECURITY -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT)
    RtModule.ENVIRONMENT -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT, UserRole.SEKRETARIS)
    RtModule.COMPLAINT -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT, UserRole.SEKRETARIS)
    RtModule.DEMOCRACY -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT)
    RtModule.COMMUNITY -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT, UserRole.SEKRETARIS)
    RtModule.UMKM -> role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT)
    RtModule.MONITORING -> false
  }

  fun canDelete(role: UserRole, module: RtModule): Boolean =
    role == UserRole.SUPER_ADMIN && module != RtModule.MONITORING && module != RtModule.FINANCE

  fun canApproveFinance(role: UserRole): Boolean =
    role == UserRole.SUPER_ADMIN || role == UserRole.KETUA_RT

  fun canWriteAnnouncement(role: UserRole): Boolean =
    role in setOf(UserRole.SUPER_ADMIN, UserRole.KETUA_RT, UserRole.SEKRETARIS)
}

@Entity(tableName = "pengaturan")
data class AppSettingEntity(
  @PrimaryKey val kunci: String,
  val nilai: String,
  val keterangan: String = "",
)

@Entity(tableName = "pengguna")
data class UserEntity(
  @PrimaryKey val userId: String,
  val email: String = "", // Eksklusif untuk Super Admin
  val username: String = "", // Dibuat oleh Super Admin untuk Ketua RT, Bendahara, Sekretaris, Pengurus, Warga
  val nama: String,
  val noHp: String = "",
  val wargaId: String = "",
  val role: String,
  val status: String = "aktif",
  val tanggalDaftar: String,
  val passwordHash: String,
  val passwordSalt: String,
  val terakhirLogin: String = "",
)

@Entity(tableName = "warga")
data class WargaEntity(
  @PrimaryKey val wargaId: String,
  val nama: String,
  val noHp: String,
  val alamat: String,
  val blok: String,
  val statusKependudukan: String,
  val tanggalInput: String,
)

@Entity(tableName = "pengumuman")
data class PengumumanEntity(
  @PrimaryKey val pengumumanId: String,
  val judul: String,
  val isi: String,
  val pembuat: String,
  val tanggal: String,
  val status: String,
)

@Entity(tableName = "pengajuan_surat")
data class PengajuanSuratEntity(
  @PrimaryKey val pengajuanId: String,
  val wargaId: String,
  val jenisSurat: String,
  val keperluan: String,
  val status: String,
  val catatanPengurus: String,
  val tanggalPengajuan: String,
)

@Entity(tableName = "kas")
data class KasTransaksiEntity(
  @PrimaryKey val transaksiId: String,
  val tanggal: String, // YYYY-MM-DD
  val jenis: String, // Masuk | Keluar
  val kategori: String,
  val keterangan: String,
  val keteranganPublik: String,
  val nominal: Long,
  val petugas: String,
  val status: String, // Menunggu | Disetujui | Ditolak
  val diperiksaOleh: String = "",
  val diperiksaPada: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "sos")
data class SosLaporanEntity(
  @PrimaryKey val sosId: String,
  val wargaId: String,
  val nama: String,
  val noHp: String,
  val lokasi: String,
  val keterangan: String,
  val tanggal: String,
  val status: String,
)

@Entity(tableName = "pengaduan")
data class PengaduanEntity(
  @PrimaryKey val aduanId: String,
  val wargaId: String,
  val judul: String,
  val isi: String,
  val tanggal: String,
  val status: String,
  val tanggapan: String = "",
)

@Entity(tableName = "demokrasi")
data class PollingEntity(
  @PrimaryKey val pollingId: String,
  val judul: String,
  val pertanyaan: String,
  val tanggalMulai: String, // YYYY-MM-DD
  val tanggalSelesai: String, // YYYY-MM-DD
  val status: String, // Aktif | Selesai | Batal
  val opsiPipe: String, // Option A | Option B
)

@Entity(tableName = "suara_polling")
data class SuaraPollingEntity(
  @PrimaryKey val voteId: String,
  val pollingId: String,
  val wargaId: String,
  val pilihan: String,
  val tanggal: String,
)

@Entity(tableName = "kegiatan")
data class KegiatanEntity(
  @PrimaryKey val kegiatanId: String,
  val namaKegiatan: String,
  val deskripsi: String,
  val tanggal: String,
  val lokasi: String,
  val status: String,
)

@Entity(tableName = "umkm")
data class UmkmEntity(
  @PrimaryKey val umkmId: String,
  val namaUsaha: String,
  val pemilik: String,
  val kategori: String,
  val kontak: String,
  val deskripsi: String,
  val status: String,
)

@Entity(tableName = "lingkungan")
data class LingkunganEntity(
  @PrimaryKey val laporanId: String,
  val wargaId: String,
  val jenisLaporan: String,
  val keterangan: String,
  val tanggal: String,
  val status: String,
)

@Entity(tableName = "log_aktivitas")
data class LogAktivitasEntity(
  @PrimaryKey val logId: String,
  val userId: String,
  val aktivitas: String,
  val keterangan: String,
  val tanggal: String,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class MonthlyCashPoint(
  val periodLabel: String, // e.g., "Sep", "Okt", "Nov"
  val monthKey: String, // YYYY-MM
  val masuk: Long,
  val keluar: Long,
)

data class CategoryCashBreakdown(
  val kategori: String,
  val total: Long,
  val isMasuk: Boolean,
)

data class PublicKasSummary(
  val publik: Boolean = true,
  val saldo: Long = 0L,
  val totalMasuk: Long = 0L,
  val totalKeluar: Long = 0L,
  val approvedCount: Int = 0,
  val pendingCount: Int = 0,
  val transaksi: List<KasTransaksiEntity> = emptyList(),
  val monthlyFlow: List<MonthlyCashPoint> = emptyList(),
  val topCategories: List<CategoryCashBreakdown> = emptyList(),
  val updatedAtFormatted: String = "",
)

data class RegionInfo(
  val namaRt: String = "RT 32 / RW 07",
  val kelurahan: String = "Kricak",
  val kota: String = "Yogyakarta",
)

data class DashboardStats(
  val totalWarga: Int = 0,
  val pengajuanAktif: Int = 0,
  val aduanAktif: Int = 0,
  val totalKegiatan: Int = 0,
)

data class PollPresentation(
  val poll: PollingEntity,
  val options: List<String>,
  val counts: Map<String, Int>,
  val totalVotes: Int?,
  val hasVoted: Boolean,
  val canVote: Boolean,
  val isOpen: Boolean,
)

data class BrandingConfig(
  val brandTitle: String = "SMART RT",
  val brandSubtitle: String = "RT 32 RW 07",
  val platformBadge: String = "COMMUNITY PLATFORM · RT 32 RW 07",
  val sidebarSubtitle: String = "PORTAL DIGITAL RT 32",
  val heroHeadlineTop: String = "Smart Neighborhood,",
  val heroHeadlineAccent: String = "Better Community.",
  val heroDescription: String = "Platform digital terintegrasi untuk administrasi, keuangan transparan, pelayanan surat, keamanan, demokrasi, dan pemberdayaan UMKM RT 32 / RW 07.",
  val loginWelcomeTitle: String = "Selamat Datang",
  val loginWelcomeSubtitle: String = "Masuk menggunakan Username & Kata Sandi dari Super Admin.",
  val loginFooterNote: String = "Gunakan akun pribadi dan jangan membagikan kata sandi.",
  val kasKickerLabel: String = "TRANSPARANSI WILAYAH",
  val kasPublicTitle: String = "Realtime Kas RT",
  val kasPublicSubtitle: String = "Transparansi pemasukan & pengeluaran dana wilayah yang telah diverifikasi Ketua RT.",
  val dashboardPlatformTitle: String = "SMART RT Platform",
  val dashboardWelcomePrefix: String = "Selamat datang",
  val dashboardRegionSummary: String = "SMART RT Platform membantu pengurus dan warga mengelola administrasi, keuangan, keamanan, dan aspirasi lingkungan secara transparan.",
  val systemStatusBadge: String = "Sistem aktif",
)

data class RtAlertItem(
  val id: String,
  val title: String,
  val message: String,
  val module: RtModule,
  val isUrgent: Boolean = false,
  val timestampLabel: String = "",
)

