package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.concurrent.ConcurrentHashMap

class SmartRtRepository(
  private val dao: SmartRtDao,
) {
  private val loginFailures = ConcurrentHashMap<String, Pair<Int, Long>>()

  suspend fun ensureSeeded() {
    seedBrandingDefaultsIfMissing()

    if (dao.countUsers() > 0) {
      // Migrasi aman dari versi lama: pastikan USR-001 memiliki username "superadmin" tanpa email wajib
      val existingSa = dao.findUserById("USR-001")
      if (existingSa != null && existingSa.username.isBlank()) {
        dao.upsertUser(existingSa.copy(username = "superadmin", email = ""))
      }
      return
    }

    // Pengaturan Wilayah & Publikasi Kas (aktif secara default agar transparansi tampil di halaman login)
    dao.upsertSetting(AppSettingEntity("NAMA_RT", "RT 32 / RW 07", "Identitas lingkungan"))
    dao.upsertSetting(AppSettingEntity("KELURAHAN", "Kricak", "Kelurahan"))
    dao.upsertSetting(AppSettingEntity("KOTA", "Yogyakarta", "Kota"))
    dao.upsertSetting(AppSettingEntity("PUBLIC_KAS", "true", "Tampilkan Realtime Kas RT di halaman login"))

    // Data Warga (E-Demografi)
    val initialWarga = listOf(
      WargaEntity("WRG-001", "Budi Santoso", "08122701001", "Jl. Kricak Kidul No. 12", "Blok A-01", "Tetap", "2026-01-10"),
      WargaEntity("WRG-002", "Siti Aminah", "08122701002", "Jl. Kricak Kidul No. 14", "Blok A-02", "Tetap", "2026-01-12"),
      WargaEntity("WRG-003", "Hendra Wijaya", "08122701003", "Jl. Kricak Kidul No. 18", "Blok A-04", "Tetap", "2026-02-04"),
      WargaEntity("WRG-004", "Dewi Kartika", "08122701004", "Jl. Kricak Kidul No. 21", "Blok B-01", "Kontrak", "2026-03-15"),
      WargaEntity("WRG-005", "Agus Prasetyo", "08122701005", "Jl. Kricak Kidul No. 25", "Blok B-03", "Tetap", "2026-04-02"),
      WargaEntity("WRG-006", "Rina Kusumawati", "08122701006", "Jl. Kricak Kidul No. 28", "Blok B-05", "Tetap", "2026-05-19"),
      WargaEntity("WRG-007", "Darmawan Putra", "08122701007", "Jl. Kricak Kidul No. 33", "Blok C-02", "Tetap", "2026-06-08"),
      WargaEntity("WRG-008", "Nadia Permata", "08122701008", "Jl. Kricak Kidul No. 37", "Blok C-04", "Kontrak", "2026-07-21"),
    )
    initialWarga.forEach { dao.upsertWarga(it) }

    // Akun Awal: seluruh role (termasuk Super Admin) login terpadu menggunakan Username & Kata Sandi
    fun makeUser(
      id: String,
      username: String,
      nama: String,
      noHp: String,
      wargaId: String,
      role: UserRole,
      rawPassword: String,
    ): UserEntity {
      val salt = SecurityUtils.generateSalt()
      return UserEntity(
        userId = id,
        email = "",
        username = username,
        nama = nama,
        noHp = noHp,
        wargaId = wargaId,
        role = role.key,
        status = "aktif",
        tanggalDaftar = "2026-01-05",
        passwordHash = SecurityUtils.hashPassword(rawPassword, salt),
        passwordSalt = salt,
        terakhirLogin = "",
      )
    }

    listOf(
      makeUser("USR-001", "superadmin", "Raden Mahendra (Super Admin)", "08112500001", "", UserRole.SUPER_ADMIN, "AurumAdmin#32"),
      makeUser("USR-002", "ketuart32", "Hendra Wijaya", "08122701003", "WRG-003", UserRole.KETUA_RT, "KetuaRT#32"),
      makeUser("USR-003", "sekretaris32", "Siti Aminah", "08122701002", "WRG-002", UserRole.SEKRETARIS, "Sekretaris#32"),
      makeUser("USR-004", "bendahara32", "Rina Kusumawati", "08122701006", "WRG-006", UserRole.BENDAHARA, "Bendahara#32"),
      makeUser("USR-005", "pengurus32", "Agus Prasetyo", "08122701005", "WRG-005", UserRole.PENGURUS, "Pengurus#32"),
      makeUser("USR-006", "warga.budi", "Budi Santoso", "08122701001", "WRG-001", UserRole.WARGA, "WargaBudi#32"),
    ).forEach { dao.upsertUser(it) }

    // Transaksi Kas (E-Finance) - mencakup data lintas bulan untuk grafik visual transparan
    val now = System.currentTimeMillis()
    val initialKas = listOf(
      KasTransaksiEntity(
        transaksiId = "KAS-001",
        tanggal = "2026-08-05",
        jenis = "Masuk",
        kategori = "Iuran Warga",
        keterangan = "Iuran wajib & kebersihan RT 32 periode Agustus",
        keteranganPublik = "Iuran Warga Agustus",
        nominal = 4_250_000L,
        petugas = "Rina Kusumawati",
        status = "Disetujui",
        diperiksaOleh = "Hendra Wijaya",
        diperiksaPada = "2026-08-06",
        createdAtMillis = now - 90_000_000L,
      ),
      KasTransaksiEntity(
        transaksiId = "KAS-002",
        tanggal = "2026-08-18",
        jenis = "Keluar",
        kategori = "Kebersihan",
        keterangan = "Retribusi angkut sampah & alat kebersihan gang",
        keteranganPublik = "Operasional Kebersihan Gang",
        nominal = 1_350_000L,
        petugas = "Rina Kusumawati",
        status = "Disetujui",
        diperiksaOleh = "Hendra Wijaya",
        diperiksaPada = "2026-08-19",
        createdAtMillis = now - 80_000_000L,
      ),
      KasTransaksiEntity(
        transaksiId = "KAS-003",
        tanggal = "2026-09-05",
        jenis = "Masuk",
        kategori = "Iuran Warga",
        keterangan = "Iuran bulanan warga Blok A-C periode September",
        keteranganPublik = "Iuran Warga September",
        nominal = 4_600_000L,
        petugas = "Rina Kusumawati",
        status = "Disetujui",
        diperiksaOleh = "Hendra Wijaya",
        diperiksaPada = "2026-09-06",
        createdAtMillis = now - 70_000_000L,
      ),
      KasTransaksiEntity(
        transaksiId = "KAS-004",
        tanggal = "2026-09-21",
        jenis = "Keluar",
        kategori = "Keamanan",
        keterangan = "Honor penjagaan malam & pemeliharaan CCTV pos ronda",
        keteranganPublik = "Keamanan & Pos Ronda",
        nominal = 1_900_000L,
        petugas = "Rina Kusumawati",
        status = "Disetujui",
        diperiksaOleh = "Hendra Wijaya",
        diperiksaPada = "2026-09-22",
        createdAtMillis = now - 60_000_000L,
      ),
      KasTransaksiEntity(
        transaksiId = "KAS-005",
        tanggal = "2026-10-06",
        jenis = "Masuk",
        kategori = "Iuran Warga",
        keterangan = "Iuran bulanan warga periode Oktober",
        keteranganPublik = "Iuran Warga Oktober",
        nominal = 4_800_000L,
        petugas = "Rina Kusumawati",
        status = "Disetujui",
        diperiksaOleh = "Hendra Wijaya",
        diperiksaPada = "2026-10-07",
        createdAtMillis = now - 50_000_000L,
      ),
      KasTransaksiEntity(
        transaksiId = "KAS-006",
        tanggal = "2026-10-14",
        jenis = "Masuk",
        kategori = "Donasi Wilayah",
        keterangan = "Swadaya donatur untuk peremajaan lampu PJU gang",
        keteranganPublik = "Swadaya Lampu PJU",
        nominal = 2_500_000L,
        petugas = "Rina Kusumawati",
        status = "Disetujui",
        diperiksaOleh = "Hendra Wijaya",
        diperiksaPada = "2026-10-15",
        createdAtMillis = now - 40_000_000L,
      ),
      KasTransaksiEntity(
        transaksiId = "KAS-007",
        tanggal = "2026-10-24",
        jenis = "Keluar",
        kategori = "Infrastruktur",
        keterangan = "Pengadaan 8 unit lampu LED PJU hemat energi",
        keteranganPublik = "Pengadaan Lampu PJU LED",
        nominal = 2_450_000L,
        petugas = "Rina Kusumawati",
        status = "Disetujui",
        diperiksaOleh = "Hendra Wijaya",
        diperiksaPada = "2026-10-25",
        createdAtMillis = now - 30_000_000L,
      ),
      KasTransaksiEntity(
        transaksiId = "KAS-008",
        tanggal = "2026-11-05",
        jenis = "Masuk",
        kategori = "Iuran Warga",
        keterangan = "Iuran kas RT 32 periode November tahap 1",
        keteranganPublik = "Iuran Warga November",
        nominal = 4_950_000L,
        petugas = "Rina Kusumawati",
        status = "Disetujui",
        diperiksaOleh = "Hendra Wijaya",
        diperiksaPada = "2026-11-06",
        createdAtMillis = now - 20_000_000L,
      ),
      KasTransaksiEntity(
        transaksiId = "KAS-009",
        tanggal = "2026-11-18",
        jenis = "Keluar",
        kategori = "Sosial Warga",
        keterangan = "Santunan duka & bingkisan lansia RT 32",
        keteranganPublik = "Program Sosial Lansia",
        nominal = 1_200_000L,
        petugas = "Rina Kusumawati",
        status = "Disetujui",
        diperiksaOleh = "Hendra Wijaya",
        diperiksaPada = "2026-11-19",
        createdAtMillis = now - 10_000_000L,
      ),
      KasTransaksiEntity(
        transaksiId = "KAS-010",
        tanggal = "2026-11-28",
        jenis = "Keluar",
        kategori = "Pemeliharaan",
        keterangan = "Pembelian cat marka jalan & perbaikan gerbang pos",
        keteranganPublik = "Perbaikan Gerbang Pos",
        nominal = 850_000L,
        petugas = "Rina Kusumawati",
        status = "Menunggu",
        createdAtMillis = now - 2_000_000L,
      ),
      KasTransaksiEntity(
        transaksiId = "KAS-011",
        tanggal = "2026-11-29",
        jenis = "Masuk",
        kategori = "Kas UMKM",
        keterangan = "Kontribusi paguyuban bazar UMKM akhir pekan",
        keteranganPublik = "Kontribusi Bazar UMKM",
        nominal = 750_000L,
        petugas = "Rina Kusumawati",
        status = "Menunggu",
        createdAtMillis = now - 1_000_000L,
      ),
    )
    initialKas.forEach { dao.upsertKas(it) }

    // Pengumuman
    dao.upsertPengumuman(
      PengumumanEntity(
        pengumumanId = "PNG-001",
        judul = "Kerja Bakti & Pembersihan Drainase Awal Bulan",
        isi = "Dimohon kehadiran seluruh warga RT 32 pada hari Minggu pukul 07.00 WIB di area Balai RT untuk pembersihan saluran air sebelum puncak musim penghujan.",
        pembuat = "Siti Aminah",
        tanggal = "2026-11-24",
        status = "Terbit",
      ),
    )
    dao.upsertPengumuman(
      PengumumanEntity(
        pengumumanId = "PNG-002",
        judul = "Transparansi Laporan Kas RT November 2026",
        isi = "Seluruh transaksi pemasukan dan pengeluaran yang telah disetujui Ketua RT kini dapat dipantau secara langsung melalui dashboard Realtime Kas RT.",
        pembuat = "Hendra Wijaya",
        tanggal = "2026-11-27",
        status = "Terbit",
      ),
    )

    // Pengajuan Surat
    dao.upsertPengajuanSurat(
      PengajuanSuratEntity("SRT-001", "WRG-001", "Surat Pengantar", "Perpanjangan KTP elektronik di Kelurahan Kricak", "Disetujui", "Berkas siap diambil di rumah Ketua RT", "2026-11-22"),
    )
    dao.upsertPengajuanSurat(
      PengajuanSuratEntity("SRT-002", "WRG-004", "Surat Keterangan Domisili", "Administrasi pendaftaran sekolah anak", "Menunggu", "", "2026-11-28"),
    )

    // SOS
    dao.upsertSos(
      SosLaporanEntity("SOS-001", "WRG-005", "Agus Prasetyo", "08122701005", "Gerbang Selatan Blok B", "Lampu jalan padam dan gerbang perlu pemeriksaan kunci", "2026-11-25", "Selesai"),
    )

    // Pengaduan
    dao.upsertPengaduan(
      PengaduanEntity("ADU-001", "WRG-001", "Saluran Air Blok A Tersumbat", "Mohon pemeriksaan got di depan rumah No. 12 karena air meluap saat hujan deras.", "2026-11-26", "Diproses", "Tim lingkungan dijadwalkan survei besok pagi."),
    )

    // Lingkungan
    dao.upsertLingkungan(
      LingkunganEntity("LNG-001", "WRG-002", "Lampu", "PJU di pertigaan Blok B-03 berkedip pada malam hari", "2026-11-23", "Diproses"),
    )

    // Demokrasi & Suara
    dao.upsertPolling(
      PollingEntity(
        pollingId = "POL-001",
        judul = "Jadwal Ronda & Penambahan Kamera CCTV Gang",
        pertanyaan = "Pilih prioritas peningkatan keamanan RT 32 untuk triwulan berikutnya:",
        tanggalMulai = "2026-11-01",
        tanggalSelesai = "2026-12-31",
        status = "Aktif",
        opsiPipe = "Tambah 2 CCTV Gerbang | Perbaiki Portal Otomatis | Lampu Sorot Gang",
      ),
    )
    dao.upsertPolling(
      PollingEntity(
        pollingId = "POL-002",
        judul = "Lokasi Bazar Kuliner Akhir Tahun",
        pertanyaan = "Di mana lokasi terbaik penyelenggaraan bazar warga RT 32?",
        tanggalMulai = "2026-10-01",
        tanggalSelesai = "2026-10-25",
        status = "Selesai",
        opsiPipe = "Halaman Balai RT | Sepanjang Jalan Blok A",
      ),
    )
    dao.insertVote(SuaraPollingEntity("VOT-001", "POL-001", "WRG-002", "Tambah 2 CCTV Gerbang", "2026-11-12"))
    dao.insertVote(SuaraPollingEntity("VOT-002", "POL-001", "WRG-003", "Tambah 2 CCTV Gerbang", "2026-11-13"))
    dao.insertVote(SuaraPollingEntity("VOT-003", "POL-001", "WRG-005", "Perbaiki Portal Otomatis", "2026-11-15"))
    dao.insertVote(SuaraPollingEntity("VOT-004", "POL-002", "WRG-001", "Halaman Balai RT", "2026-10-10"))
    dao.insertVote(SuaraPollingEntity("VOT-005", "POL-002", "WRG-002", "Halaman Balai RT", "2026-10-11"))
    dao.insertVote(SuaraPollingEntity("VOT-006", "POL-002", "WRG-003", "Sepanjang Jalan Blok A", "2026-10-12"))

    // Kegiatan
    dao.upsertKegiatan(
      KegiatanEntity("KEG-001", "Kerja Bakti Gotong Royong", "Pembersihan drainase, pemangkasan dahan, dan pengecatan pos ronda.", "2026-12-06", "Balai RT 32", "Terjadwal"),
    )
    dao.upsertKegiatan(
      KegiatanEntity("KEG-002", "Pertemuan Rutin Pengurus & Warga", "Evaluasi keuangan triwulan dan pembahasan program tahun 2027.", "2026-12-15", "Balai RT 32", "Terjadwal"),
    )

    // UMKM
    dao.upsertUmkm(
      UmkmEntity("UMKM-001", "Gudeg Yu Sari Kricak", "Siti Aminah", "Kuliner", "08122701002", "Paket sarapan gudeg jogja hangat setiap pagi mulai pukul 06.00.", "Aktif"),
    )
    dao.upsertUmkm(
      UmkmEntity("UMKM-002", "Aurum Jahit & Permak", "Dewi Kartika", "Jasa", "08122701004", "Jasa permak pakaian rapi, seragam sekolah, dan kebaya.", "Aktif"),
    )

    // Log Aktivitas
    dao.insertLog(LogAktivitasEntity("LOG-001", "USR-001", "Inisialisasi Sistem", "Platform SMART RT 32 / RW 07 aktif", "2026-11-28 08:00", now - 5_000_000L))
    dao.insertLog(LogAktivitasEntity("LOG-002", "USR-002", "Setujui Transaksi Kas", "Persetujuan KAS-009 Program Sosial Lansia", "2026-11-28 19:15", now - 3_000_000L))
  }

  private suspend fun seedBrandingDefaultsIfMissing() {
    val existing = dao.getSettings().associate { it.kunci to it.nilai }
    val defaults = brandingToSettingsList(BrandingConfig())
    defaults.forEach { item ->
      if (!existing.containsKey(item.kunci)) {
        dao.upsertSetting(item)
      } else if (item.kunci == "BRAND_SUBTITLE" && existing[item.kunci]?.contains("AURUM ANALITIK", ignoreCase = true) == true) {
        dao.upsertSetting(item.copy(nilai = "RT 32 RW 07"))
      }
    }
  }

  private fun brandingToSettingsList(b: BrandingConfig): List<AppSettingEntity> = listOf(
    AppSettingEntity("BRAND_TITLE", b.brandTitle, "Judul utama aplikasi"),
    AppSettingEntity("BRAND_SUBTITLE", b.brandSubtitle, "Subjudul branding (contoh: RT 32 RW 07)"),
    AppSettingEntity("BRAND_PLATFORM_BADGE", b.platformBadge, "Label badge platform di halaman login"),
    AppSettingEntity("BRAND_SIDEBAR_SUBTITLE", b.sidebarSubtitle, "Subjudul menu samping"),
    AppSettingEntity("BRAND_HERO_TOP", b.heroHeadlineTop, "Headline baris atas halaman login"),
    AppSettingEntity("BRAND_HERO_ACCENT", b.heroHeadlineAccent, "Headline aksen emas halaman login"),
    AppSettingEntity("BRAND_HERO_DESC", b.heroDescription, "Deskripsi pengantar halaman login"),
    AppSettingEntity("BRAND_LOGIN_TITLE", b.loginWelcomeTitle, "Judul kartu login"),
    AppSettingEntity("BRAND_LOGIN_SUBTITLE", b.loginWelcomeSubtitle, "Subjudul kartu login"),
    AppSettingEntity("BRAND_LOGIN_FOOTER", b.loginFooterNote, "Catatan kaki kartu login"),
    AppSettingEntity("BRAND_KAS_KICKER", b.kasKickerLabel, "Label kicker Realtime Kas RT"),
    AppSettingEntity("BRAND_KAS_TITLE", b.kasPublicTitle, "Judul panel Realtime Kas RT"),
    AppSettingEntity("BRAND_KAS_SUBTITLE", b.kasPublicSubtitle, "Subjudul panel Realtime Kas RT"),
    AppSettingEntity("BRAND_DASHBOARD_TITLE", b.dashboardPlatformTitle, "Judul top bar dashboard"),
    AppSettingEntity("BRAND_DASHBOARD_WELCOME", b.dashboardWelcomePrefix, "Sapaan dashboard"),
    AppSettingEntity("BRAND_DASHBOARD_SUMMARY", b.dashboardRegionSummary, "Ringkasan wilayah di dashboard"),
    AppSettingEntity("BRAND_SYSTEM_STATUS", b.systemStatusBadge, "Badge status sistem"),
  )

  // ==================== OBSERVABLES ====================
  fun observeBrandingConfig(): Flow<BrandingConfig> = dao.observeSettings().map { settings ->
    val map = settings.associate { it.kunci to it.nilai }
    val d = BrandingConfig()
    BrandingConfig(
      brandTitle = map["BRAND_TITLE"]?.ifBlank { null } ?: d.brandTitle,
      brandSubtitle = map["BRAND_SUBTITLE"]?.ifBlank { null } ?: d.brandSubtitle,
      platformBadge = map["BRAND_PLATFORM_BADGE"]?.ifBlank { null } ?: d.platformBadge,
      sidebarSubtitle = map["BRAND_SIDEBAR_SUBTITLE"]?.ifBlank { null } ?: d.sidebarSubtitle,
      heroHeadlineTop = map["BRAND_HERO_TOP"]?.ifBlank { null } ?: d.heroHeadlineTop,
      heroHeadlineAccent = map["BRAND_HERO_ACCENT"]?.ifBlank { null } ?: d.heroHeadlineAccent,
      heroDescription = map["BRAND_HERO_DESC"]?.ifBlank { null } ?: d.heroDescription,
      loginWelcomeTitle = map["BRAND_LOGIN_TITLE"]?.ifBlank { null } ?: d.loginWelcomeTitle,
      loginWelcomeSubtitle = map["BRAND_LOGIN_SUBTITLE"]?.ifBlank { null } ?: d.loginWelcomeSubtitle,
      loginFooterNote = map["BRAND_LOGIN_FOOTER"]?.ifBlank { null } ?: d.loginFooterNote,
      kasKickerLabel = map["BRAND_KAS_KICKER"]?.ifBlank { null } ?: d.kasKickerLabel,
      kasPublicTitle = map["BRAND_KAS_TITLE"]?.ifBlank { null } ?: d.kasPublicTitle,
      kasPublicSubtitle = map["BRAND_KAS_SUBTITLE"]?.ifBlank { null } ?: d.kasPublicSubtitle,
      dashboardPlatformTitle = map["BRAND_DASHBOARD_TITLE"]?.ifBlank { null } ?: d.dashboardPlatformTitle,
      dashboardWelcomePrefix = map["BRAND_DASHBOARD_WELCOME"]?.ifBlank { null } ?: d.dashboardWelcomePrefix,
      dashboardRegionSummary = map["BRAND_DASHBOARD_SUMMARY"]?.ifBlank { null } ?: d.dashboardRegionSummary,
      systemStatusBadge = map["BRAND_SYSTEM_STATUS"]?.ifBlank { null } ?: d.systemStatusBadge,
    )
  }

  fun observeRegionInfo(): Flow<RegionInfo> = dao.observeSettings().map { settings ->
    val map = settings.associate { it.kunci to it.nilai }
    RegionInfo(
      namaRt = map["NAMA_RT"] ?: "RT 32 / RW 07",
      kelurahan = map["KELURAHAN"] ?: "Kricak",
      kota = map["KOTA"] ?: "Yogyakarta",
    )
  }

  fun observePublicKasEnabled(): Flow<Boolean> = dao.observeSettings().map { settings ->
    settings.firstOrNull { it.kunci == "PUBLIC_KAS" }?.nilai?.equals("true", ignoreCase = true) ?: true
  }

  fun observeGithubRepo(): Flow<String> = dao.observeSettings().map { settings ->
    settings.firstOrNull { it.kunci == "GITHUB_REPO" }?.nilai?.trim().orEmpty()
  }

  fun observePublicKas(): Flow<PublicKasSummary> = combine(
    observePublicKasEnabled(),
    dao.observeKas(),
  ) { isPublic, allKas ->
    if (!isPublic) {
      return@combine PublicKasSummary(
        publik = false,
        updatedAtFormatted = SecurityUtils.nowTime(),
      )
    }
    val approved = allKas.filter {
      it.status.equals("Disetujui", ignoreCase = true) ||
        it.status.equals("Approved", ignoreCase = true)
    }
    val pendingCount = allKas.count {
      it.status.equals("Menunggu", ignoreCase = true) ||
        it.status.equals("Pending", ignoreCase = true) ||
        it.status.isBlank()
    }
    var masuk = 0L
    var keluar = 0L
    approved.forEach { tx ->
      when {
        tx.jenis.contains("masuk", ignoreCase = true) -> masuk += tx.nominal
        tx.jenis.contains("keluar", ignoreCase = true) -> keluar += tx.nominal
      }
    }

    val monthlyMap = linkedMapOf<String, Pair<Long, Long>>()
    approved.sortedBy { it.tanggal }.forEach { tx ->
      val ym = if (tx.tanggal.length >= 7) tx.tanggal.substring(0, 7) else "Lainnya"
      val prev = monthlyMap[ym] ?: (0L to 0L)
      val updated = if (tx.jenis.contains("masuk", ignoreCase = true)) {
        (prev.first + tx.nominal) to prev.second
      } else {
        prev.first to (prev.second + tx.nominal)
      }
      monthlyMap[ym] = updated
    }
    val monthlyPoints = monthlyMap.entries.toList().takeLast(6).map { (ym, pair) ->
      MonthlyCashPoint(
        periodLabel = SecurityUtils.monthShortLabel(ym),
        monthKey = ym,
        masuk = pair.first,
        keluar = pair.second,
      )
    }

    val catTotals = approved
      .groupBy { it.kategori to it.jenis.contains("masuk", ignoreCase = true) }
      .map { (key, list) ->
        CategoryCashBreakdown(
          kategori = key.first.ifBlank { "Umum" },
          total = list.sumOf { it.nominal },
          isMasuk = key.second,
        )
      }
      .sortedByDescending { it.total }
      .take(5)

    PublicKasSummary(
      publik = true,
      saldo = masuk - keluar,
      totalMasuk = masuk,
      totalKeluar = keluar,
      approvedCount = approved.size,
      pendingCount = pendingCount,
      transaksi = approved.sortedByDescending { it.tanggal }.take(8),
      monthlyFlow = monthlyPoints,
      topCategories = catTotals,
      updatedAtFormatted = SecurityUtils.nowTime(),
    )
  }

  fun observeDashboardStats(): Flow<DashboardStats> = combine(
    dao.observeWarga(),
    dao.observePengajuanSurat(),
    dao.observePengaduan(),
    dao.observeKegiatan(),
  ) { warga, surat, aduan, kegiatan ->
    val closedStatuses = setOf("selesai", "ditolak", "batal")
    DashboardStats(
      totalWarga = warga.size,
      pengajuanAktif = surat.count { it.status.lowercase() !in closedStatuses },
      aduanAktif = aduan.count { it.status.lowercase() !in closedStatuses },
      totalKegiatan = kegiatan.size,
    )
  }

  fun observeUsers(): Flow<List<UserEntity>> = dao.observeUsers()
  fun observeWarga(): Flow<List<WargaEntity>> = dao.observeWarga()
  fun observePengumuman(): Flow<List<PengumumanEntity>> = dao.observePengumuman()
  fun observePengajuanSurat(): Flow<List<PengajuanSuratEntity>> = dao.observePengajuanSurat()
  fun observeKas(): Flow<List<KasTransaksiEntity>> = dao.observeKas()
  fun observeSos(): Flow<List<SosLaporanEntity>> = dao.observeSos()
  fun observePengaduan(): Flow<List<PengaduanEntity>> = dao.observePengaduan()
  fun observePolling(): Flow<List<PollingEntity>> = dao.observePolling()
  fun observeVotes(): Flow<List<SuaraPollingEntity>> = dao.observeVotes()
  fun observeKegiatan(): Flow<List<KegiatanEntity>> = dao.observeKegiatan()
  fun observeUmkm(): Flow<List<UmkmEntity>> = dao.observeUmkm()
  fun observeLingkungan(): Flow<List<LingkunganEntity>> = dao.observeLingkungan()
  fun observeLogs(): Flow<List<LogAktivitasEntity>> = dao.observeLogs()

  // ==================== AUTHENTICATION ====================
  private fun checkRateLimit(identifierKey: String) {
    val entry = loginFailures[identifierKey] ?: return
    val (count, lastTime) = entry
    val elapsed = System.currentTimeMillis() - lastTime
    if (count >= 8 && elapsed < 15 * 60 * 1000L) {
      throw IllegalStateException("Terlalu banyak percobaan login. Coba lagi dalam 15 menit.")
    }
    if (elapsed >= 15 * 60 * 1000L) {
      loginFailures.remove(identifierKey)
    }
  }

  private fun recordLoginFailure(identifierKey: String) {
    val prev = loginFailures[identifierKey]?.first ?: 0
    loginFailures[identifierKey] = (prev + 1) to System.currentTimeMillis()
  }

  suspend fun loginByUsername(username: String, password: String): UserEntity {
    val cleanUsername = username.trim().lowercase()
    if (cleanUsername.isEmpty() || password.isEmpty()) {
      throw IllegalArgumentException("Username dan kata sandi wajib diisi.")
    }
    if (cleanUsername.contains("@")) {
      throw IllegalArgumentException("Login semua peran (termasuk Super Admin) menggunakan Username, bukan alamat email.")
    }
    val key = "USR:$cleanUsername"
    checkRateLimit(key)

    val user = dao.findUserByUsername(cleanUsername)
    if (user == null || !SecurityUtils.verifyPassword(password, user.passwordSalt, user.passwordHash)) {
      recordLoginFailure(key)
      throw IllegalArgumentException("Username atau kata sandi tidak sesuai.")
    }
    if (!user.status.equals("aktif", ignoreCase = true)) {
      throw IllegalStateException("Akun tidak aktif. Hubungi Super Admin atau Ketua RT.")
    }
    loginFailures.remove(key)
    val updated = user.copy(terakhirLogin = SecurityUtils.nowDateTime())
    dao.upsertUser(updated)
    logActivity(updated, "Login", "Pengguna ${UserRole.fromKey(updated.role).label} masuk via username (@$cleanUsername)")
    return updated
  }

  suspend fun restoreSessionUser(userId: String): UserEntity? {
    val user = dao.findUserById(userId) ?: return null
    return if (user.status.equals("aktif", ignoreCase = true)) user else null
  }

  suspend fun getLocalMemberAccounts(): List<UserEntity> =
    dao.observeUsersSnapshot().filter { UserRole.fromKey(it.role) != UserRole.SUPER_ADMIN }

  suspend fun mergeRemoteMemberAccounts(remoteList: List<MemberAccountRemote>) {
    remoteList.forEach { remote ->
      val role = UserRole.fromKey(remote.role)
      if (role == UserRole.SUPER_ADMIN) return@forEach
      val accountId = remote.accountId.trim()
      val username = remote.username.trim().lowercase()
      if (accountId.isBlank() || username.isBlank()) return@forEach
      val existing = dao.findUserById(accountId)
      val merged = UserEntity(
        userId = accountId,
        email = "",
        username = username,
        nama = remote.nama.trim().ifBlank { username },
        noHp = remote.noHp.trim(),
        wargaId = remote.wargaId.trim(),
        role = role.key,
        status = if (remote.status.equals("nonaktif", ignoreCase = true)) "nonaktif" else "aktif",
        tanggalDaftar = remote.tanggalDaftar.ifBlank { existing?.tanggalDaftar ?: SecurityUtils.todayIso() },
        passwordHash = remote.passwordHash.ifBlank { existing?.passwordHash ?: "" },
        passwordSalt = remote.passwordSalt.ifBlank { existing?.passwordSalt ?: "" },
        terakhirLogin = existing?.terakhirLogin ?: "",
      )
      dao.upsertUser(merged)
    }
  }

  suspend fun changeOwnPassword(userId: String, oldPassword: String, newPassword: String) {
    if (newPassword.length < 6) {
      throw IllegalArgumentException("Kata sandi baru minimal 6 karakter.")
    }
    if (newPassword == oldPassword) {
      throw IllegalArgumentException("Kata sandi baru harus berbeda dari kata sandi lama.")
    }
    val user = dao.findUserById(userId) ?: throw IllegalStateException("Akun tidak ditemukan.")
    if (!SecurityUtils.verifyPassword(oldPassword, user.passwordSalt, user.passwordHash)) {
      throw IllegalArgumentException("Kata sandi lama tidak sesuai.")
    }
    val newSalt = SecurityUtils.generateSalt()
    val updated = user.copy(
      passwordSalt = newSalt,
      passwordHash = SecurityUtils.hashPassword(newPassword, newSalt),
    )
    dao.upsertUser(updated)
    logActivity(updated, "Ubah Kata Sandi", "Kata sandi akun diperbarui")
  }

  suspend fun updateSuperAdminUsernameAndProfile(
    actor: UserEntity,
    newUsername: String,
    nama: String,
    noHp: String,
  ): UserEntity {
    requireAdmin(actor)
    val cleanUsername = newUsername.trim().lowercase()
    val cleanNama = nama.trim()
    if (!SecurityUtils.isValidUsername(cleanUsername)) {
      throw IllegalArgumentException("Username harus 3-32 karakter (huruf, angka, titik, garis bawah, atau hubung).")
    }
    if (cleanNama.isBlank()) {
      throw IllegalArgumentException("Nama tampilan wajib diisi.")
    }
    if (dao.findOtherUserByUsername(cleanUsername, actor.userId) != null) {
      throw IllegalArgumentException("Username \"$cleanUsername\" sudah digunakan akun lain.")
    }
    val updated = actor.copy(
      username = cleanUsername,
      nama = cleanNama,
      noHp = noHp.trim(),
    )
    dao.upsertUser(updated)
    logActivity(updated, "Perbarui Profil Admin", "Username: @$cleanUsername")
    return updated
  }

  // ==================== USER MANAGEMENT (SUPER ADMIN) ====================
  suspend fun saveMemberAccount(
    actor: UserEntity,
    existingUserId: String?,
    username: String,
    nama: String,
    noHp: String,
    wargaId: String,
    role: UserRole,
    status: String,
    rawPassword: String,
  ): UserEntity {
    if (UserRole.fromKey(actor.role) != UserRole.SUPER_ADMIN) {
      throw IllegalStateException("Hanya Super Admin yang dapat mengelola akun pengguna.")
    }
    if (role == UserRole.SUPER_ADMIN) {
      throw IllegalArgumentException("Akun Super Admin tambahan tidak dapat dibuat dari menu ini.")
    }
    val cleanUsername = username.trim().lowercase()
    val cleanNama = nama.trim()
    val cleanWargaId = wargaId.trim()
    if (!SecurityUtils.isValidUsername(cleanUsername)) {
      throw IllegalArgumentException("Username harus 3-32 karakter (huruf, angka, titik, garis bawah, atau hubung).")
    }
    if (cleanNama.isBlank()) {
      throw IllegalArgumentException("Nama lengkap wajib diisi.")
    }
    if (role == UserRole.WARGA && (cleanWargaId.isBlank() || dao.findWargaById(cleanWargaId) == null)) {
      throw IllegalArgumentException("Akun Warga wajib ditautkan ke satu data E-Demografi yang valid.")
    }
    val targetId = existingUserId?.takeIf { it.isNotBlank() } ?: SecurityUtils.generateId("USR")
    if (dao.findOtherUserByUsername(cleanUsername, targetId) != null) {
      throw IllegalArgumentException("Username \"$cleanUsername\" sudah digunakan akun lain.")
    }
    val cleanStatus = if (status.equals("nonaktif", ignoreCase = true)) "nonaktif" else "aktif"
    if (role == UserRole.WARGA && cleanStatus == "aktif") {
      if (dao.findActiveCitizenAccountByWargaId(cleanWargaId, targetId) != null) {
        throw IllegalArgumentException("Data warga ini sudah memiliki akun aktif.")
      }
    }

    val existing = existingUserId?.takeIf { it.isNotBlank() }?.let { dao.findUserById(it) }
    if (existing == null && rawPassword.length < 6) {
      throw IllegalArgumentException("Kata sandi awal minimal 6 karakter.")
    }
    if (rawPassword.isNotEmpty() && rawPassword.length < 6) {
      throw IllegalArgumentException("Kata sandi baru minimal 6 karakter.")
    }

    val salt: String
    val hash: String
    if (rawPassword.isNotEmpty()) {
      salt = SecurityUtils.generateSalt()
      hash = SecurityUtils.hashPassword(rawPassword, salt)
    } else if (existing != null) {
      salt = existing.passwordSalt
      hash = existing.passwordHash
    } else {
      throw IllegalArgumentException("Kata sandi wajib diisi.")
    }

    val entity = UserEntity(
      userId = targetId,
      email = "",
      username = cleanUsername,
      nama = cleanNama,
      noHp = noHp.trim(),
      wargaId = cleanWargaId,
      role = role.key,
      status = cleanStatus,
      tanggalDaftar = existing?.tanggalDaftar ?: SecurityUtils.todayIso(),
      passwordHash = hash,
      passwordSalt = salt,
      terakhirLogin = existing?.terakhirLogin ?: "",
    )
    dao.upsertUser(entity)
    logActivity(
      actor,
      if (existing != null) "Perbarui Akun" else "Buat Akun",
      "Username: $cleanUsername · Role: ${role.label} · Status: $cleanStatus",
    )
    return entity
  }

  suspend fun saveSettings(
    actor: UserEntity,
    publicKas: Boolean,
    namaRt: String,
    kelurahan: String,
    kota: String,
  ) {
    requireAdmin(actor)
    dao.upsertSetting(AppSettingEntity("PUBLIC_KAS", publicKas.toString(), "Publikasi Realtime Kas RT di halaman login"))
    dao.upsertSetting(AppSettingEntity("NAMA_RT", namaRt.trim().ifBlank { "RT 32 / RW 07" }, "Identitas RT/RW"))
    dao.upsertSetting(AppSettingEntity("KELURAHAN", kelurahan.trim().ifBlank { "Kricak" }, "Kelurahan"))
    dao.upsertSetting(AppSettingEntity("KOTA", kota.trim().ifBlank { "Yogyakarta" }, "Kota"))
    logActivity(actor, "Ubah Pengaturan", "PUBLIC_KAS=$publicKas, Wilayah=$namaRt")
  }

  suspend fun saveBrandingConfig(actor: UserEntity, branding: BrandingConfig) {
    requireAdmin(actor)
    brandingToSettingsList(branding).forEach { dao.upsertSetting(it) }
    logActivity(actor, "Ubah Teks & Branding", "${branding.brandTitle} · ${branding.brandSubtitle}")
  }

  suspend fun resetBrandingConfig(actor: UserEntity) {
    requireAdmin(actor)
    brandingToSettingsList(BrandingConfig()).forEach { dao.upsertSetting(it) }
    logActivity(actor, "Reset Teks & Branding", "Kembalikan teks default RT 32 RW 07")
  }

  suspend fun saveGithubRepo(actor: UserEntity, repoSlug: String) {
    requireAdmin(actor)
    dao.upsertSetting(
      AppSettingEntity(
        kunci = "GITHUB_REPO",
        nilai = repoSlug,
        keterangan = "Repositori GitHub untuk pembaruan APK otomatis (owner/repo)",
      ),
    )
    logActivity(actor, "Atur Repo Update APK", repoSlug.ifBlank { "Otomatis dari build GitHub" })
  }

  suspend fun buildWorkspaceSnapshot(): RtWorkspaceSnapshot = RtWorkspaceSnapshot(
    settings = dao.getSettings(),
    members = getLocalMemberAccounts(),
    warga = dao.getWargaSnapshot(),
    kas = dao.getKasSnapshot(),
    pengumuman = dao.getPengumumanSnapshot(),
    surat = dao.getSuratSnapshot(),
    sos = dao.getSosSnapshot(),
    lingkungan = dao.getLingkunganSnapshot(),
    pengaduan = dao.getPengaduanSnapshot(),
    polling = dao.getPollingSnapshot(),
    votes = dao.getVotesSnapshot(),
    kegiatan = dao.getKegiatanSnapshot(),
    umkm = dao.getUmkmSnapshot(),
    logs = dao.getLogsSnapshot(),
  )

  suspend fun applyRestoredWorkspace(actor: UserEntity, snapshot: RtWorkspaceSnapshot) {
    requireAdmin(actor)
    snapshot.settings.forEach { dao.upsertSetting(it) }
    snapshot.warga.forEach { dao.upsertWarga(it) }
    snapshot.members.forEach { m ->
      if (UserRole.fromKey(m.role) != UserRole.SUPER_ADMIN) {
        dao.upsertUser(m)
      }
    }
    snapshot.kas.forEach { dao.upsertKas(it) }
    snapshot.pengumuman.forEach { dao.upsertPengumuman(it) }
    snapshot.surat.forEach { dao.upsertPengajuanSurat(it) }
    snapshot.sos.forEach { dao.upsertSos(it) }
    snapshot.lingkungan.forEach { dao.upsertLingkungan(it) }
    snapshot.pengaduan.forEach { dao.upsertPengaduan(it) }
    snapshot.polling.forEach { dao.upsertPolling(it) }
    snapshot.votes.forEach { dao.insertVote(it) }
    snapshot.kegiatan.forEach { dao.upsertKegiatan(it) }
    snapshot.umkm.forEach { dao.upsertUmkm(it) }
    snapshot.logs.forEach { dao.insertLog(it) }
    logActivity(actor, "Restore Cloud Firestore", "Memulihkan ${snapshot.warga.size} warga & ${snapshot.kas.size} transaksi kas")
  }

  suspend fun buildLiveWorkspacePayloads(): Map<String, Pair<List<Map<String, Any?>>, Map<String, Any?>>> =
    WorkspaceSyncMapper.buildLivePayloads(dao)

  suspend fun buildStaffWorkspaceBundles(): Map<String, List<Map<String, Any?>>> =
    WorkspaceSyncMapper.buildStaffBundles(dao)

  suspend fun applyLiveWorkspaceSection(section: LiveWorkspaceSection) =
    WorkspaceSyncMapper.applyLiveSection(dao, section)

  suspend fun applyStaffWorkspaceBundle(bundle: StaffSyncBundle) =
    WorkspaceSyncMapper.applyStaffBundle(dao, bundle)

  suspend fun applyIncomingCitizenRequest(req: CitizenRequestRemote): Boolean =
    WorkspaceSyncMapper.applyCitizenRequest(dao, req)

  // ==================== MODULE MUTATIONS ====================
  suspend fun saveWarga(actor: UserEntity, item: WargaEntity, isNew: Boolean): WargaEntity {
    val role = UserRole.fromKey(actor.role)
    if (role == UserRole.WARGA) {
      requirePermission(actor, "warga.write_self")
      if (isNew || actor.wargaId.isBlank() || item.wargaId != actor.wargaId) {
        throw IllegalStateException("Warga hanya dapat memperbarui profil milik sendiri.")
      }
      val existing = dao.findWargaById(actor.wargaId)
        ?: throw IllegalStateException("Data profil warga tidak ditemukan.")
      if (item.noHp.isBlank() || item.alamat.isBlank()) {
        throw IllegalArgumentException("Nomor HP dan alamat wajib diisi.")
      }
      val selfUpdated = existing.copy(
        noHp = item.noHp.trim(),
        alamat = item.alamat.trim(),
      )
      dao.upsertWarga(selfUpdated)
      logActivity(actor, "Update Profil Warga Mandiri", "WargaID: ${selfUpdated.wargaId}")
      return selfUpdated
    }

    requirePermission(actor, "warga.write")
    if (item.nama.isBlank()) throw IllegalArgumentException("Nama warga wajib diisi.")
    val finalItem = if (isNew) {
      item.copy(
        wargaId = SecurityUtils.generateId("WRG"),
        tanggalInput = item.tanggalInput.ifBlank { SecurityUtils.todayIso() },
      )
    } else item
    dao.upsertWarga(finalItem)
    logActivity(actor, if (isNew) "Tambah E-Demografi" else "Edit E-Demografi", "WargaID: ${finalItem.wargaId}")
    return finalItem
  }

  suspend fun deleteWarga(actor: UserEntity, wargaId: String) {
    requireAdmin(actor)
    dao.deleteWarga(wargaId)
    logActivity(actor, "Hapus E-Demografi", "WargaID: $wargaId")
  }

  suspend fun savePengajuanSurat(actor: UserEntity, item: PengajuanSuratEntity, isNew: Boolean): PengajuanSuratEntity {
    val role = UserRole.fromKey(actor.role)
    requirePermission(actor, if (isNew) "surat.create" else "surat.manage")
    if (item.jenisSurat.isBlank() || item.keperluan.isBlank()) {
      throw IllegalArgumentException("Jenis surat dan keperluan wajib diisi.")
    }
    if (role == UserRole.WARGA && !isNew) {
      throw IllegalStateException("Warga hanya dapat membuat pengajuan baru.")
    }
    val wargaId = if (role == UserRole.WARGA) {
      actor.wargaId.ifBlank { throw IllegalStateException("Akun belum ditautkan ke data warga.") }
    } else item.wargaId
    val finalItem = if (isNew) {
      item.copy(
        pengajuanId = SecurityUtils.generateId("SRT"),
        wargaId = wargaId,
        status = if (role == UserRole.WARGA) "Menunggu" else item.status.ifBlank { "Menunggu" },
        tanggalPengajuan = SecurityUtils.todayIso(),
      )
    } else item
    dao.upsertPengajuanSurat(finalItem)
    logActivity(actor, if (isNew) "Tambah E-Service" else "Edit E-Service", "PengajuanID: ${finalItem.pengajuanId}")
    return finalItem
  }

  suspend fun deletePengajuanSurat(actor: UserEntity, id: String) {
    requireAdmin(actor)
    dao.deletePengajuanSurat(id)
    logActivity(actor, "Hapus E-Service", "PengajuanID: $id")
  }

  suspend fun saveKas(actor: UserEntity, item: KasTransaksiEntity, isNew: Boolean) {
    val role = UserRole.fromKey(actor.role)
    requirePermission(actor, "kas.write")
    if (item.nominal <= 0L) throw IllegalArgumentException("Nominal harus lebih besar dari nol.")
    if (item.kategori.isBlank()) throw IllegalArgumentException("Kategori transaksi wajib diisi.")
    if (!item.jenis.equals("Masuk", ignoreCase = true) && !item.jenis.equals("Keluar", ignoreCase = true)) {
      throw IllegalArgumentException("Jenis transaksi harus Masuk atau Keluar.")
    }

    if (!isNew) {
      val old = dao.findKasById(item.transaksiId)
        ?: throw IllegalStateException("Transaksi tidak ditemukan.")
      if (role != UserRole.SUPER_ADMIN &&
        old.status.lowercase() !in setOf("", "menunggu", "pending")
      ) {
        throw IllegalStateException("Transaksi yang sudah diperiksa tidak dapat diubah Bendahara.")
      }
    }

    // Setiap transaksi baru/koreksi kembali ke antrean pemeriksaan Ketua RT / Super Admin
    val finalItem = item.copy(
      transaksiId = if (isNew) SecurityUtils.generateId("KAS") else item.transaksiId,
      tanggal = item.tanggal.ifBlank { SecurityUtils.todayIso() },
      jenis = if (item.jenis.equals("Masuk", ignoreCase = true)) "Masuk" else "Keluar",
      keteranganPublik = item.keteranganPublik.ifBlank { item.kategori },
      petugas = item.petugas.ifBlank { actor.nama },
      status = "Menunggu",
      diperiksaOleh = "",
      diperiksaPada = "",
    )
    dao.upsertKas(finalItem)
    logActivity(actor, if (isNew) "Tambah E-Finance" else "Koreksi E-Finance", "TransaksiID: ${finalItem.transaksiId}")
  }

  suspend fun approveOrRejectKas(actor: UserEntity, transaksiId: String, approve: Boolean) {
    val role = UserRole.fromKey(actor.role)
    if (role != UserRole.SUPER_ADMIN && role != UserRole.KETUA_RT) {
      throw IllegalStateException("Persetujuan kas hanya dapat dilakukan Ketua RT atau Super Admin.")
    }
    val tx = dao.findKasById(transaksiId) ?: throw IllegalStateException("Transaksi tidak ditemukan.")
    if (tx.status.lowercase() !in setOf("", "menunggu", "pending")) {
      throw IllegalStateException("Transaksi ini sudah pernah diperiksa.")
    }
    val nextStatus = if (approve) "Disetujui" else "Ditolak"
    dao.upsertKas(
      tx.copy(
        status = nextStatus,
        diperiksaOleh = actor.nama,
        diperiksaPada = SecurityUtils.todayIso(),
      ),
    )
    logActivity(actor, "$nextStatus Transaksi Kas", "TransaksiID: $transaksiId (${SecurityUtils.formatRupiah(tx.nominal)})")
  }

  suspend fun saveSos(actor: UserEntity, item: SosLaporanEntity, isNew: Boolean): SosLaporanEntity {
    val role = UserRole.fromKey(actor.role)
    requirePermission(actor, if (isNew) "sos.create" else "sos.manage")
    if (item.lokasi.isBlank()) throw IllegalArgumentException("Lokasi kejadian wajib diisi.")
    val warga = if (role == UserRole.WARGA && actor.wargaId.isNotBlank()) dao.findWargaById(actor.wargaId) else null
    val finalItem = if (isNew) {
      item.copy(
        sosId = SecurityUtils.generateId("SOS"),
        wargaId = if (role == UserRole.WARGA) actor.wargaId else item.wargaId,
        nama = warga?.nama ?: item.nama.ifBlank { actor.nama },
        noHp = warga?.noHp ?: item.noHp.ifBlank { actor.noHp },
        tanggal = SecurityUtils.todayIso(),
        status = if (role == UserRole.WARGA) "Menunggu" else item.status.ifBlank { "Menunggu" },
      )
    } else item
    dao.upsertSos(finalItem)
    logActivity(actor, if (isNew) "Tambah E-Security" else "Edit E-Security", "SOS_ID: ${finalItem.sosId}")
    return finalItem
  }

  suspend fun deleteSos(actor: UserEntity, id: String) {
    requireAdmin(actor)
    dao.deleteSos(id)
    logActivity(actor, "Hapus E-Security", "SOS_ID: $id")
  }

  suspend fun saveLingkungan(actor: UserEntity, item: LingkunganEntity, isNew: Boolean): LingkunganEntity {
    val role = UserRole.fromKey(actor.role)
    requirePermission(actor, if (isNew) "lingkungan.create" else "lingkungan.manage")
    if (item.jenisLaporan.isBlank() || item.keterangan.isBlank()) {
      throw IllegalArgumentException("Jenis laporan dan keterangan wajib diisi.")
    }
    val finalItem = if (isNew) {
      item.copy(
        laporanId = SecurityUtils.generateId("LNG"),
        wargaId = if (role == UserRole.WARGA) actor.wargaId else item.wargaId,
        tanggal = SecurityUtils.todayIso(),
        status = if (role == UserRole.WARGA) "Menunggu" else item.status.ifBlank { "Menunggu" },
      )
    } else item
    dao.upsertLingkungan(finalItem)
    logActivity(actor, if (isNew) "Tambah E-Environment" else "Edit E-Environment", "LaporanID: ${finalItem.laporanId}")
    return finalItem
  }

  suspend fun deleteLingkungan(actor: UserEntity, id: String) {
    requireAdmin(actor)
    dao.deleteLingkungan(id)
    logActivity(actor, "Hapus E-Environment", "LaporanID: $id")
  }

  suspend fun savePengaduan(actor: UserEntity, item: PengaduanEntity, isNew: Boolean): PengaduanEntity {
    val role = UserRole.fromKey(actor.role)
    requirePermission(actor, if (isNew) "pengaduan.create" else "pengaduan.manage")
    if (item.judul.isBlank() || item.isi.isBlank()) {
      throw IllegalArgumentException("Judul dan isi pengaduan wajib diisi.")
    }
    val finalItem = if (isNew) {
      item.copy(
        aduanId = SecurityUtils.generateId("ADU"),
        wargaId = if (role == UserRole.WARGA) actor.wargaId else item.wargaId,
        tanggal = SecurityUtils.todayIso(),
        status = if (role == UserRole.WARGA) "Menunggu" else item.status.ifBlank { "Menunggu" },
      )
    } else item
    dao.upsertPengaduan(finalItem)
    logActivity(actor, if (isNew) "Tambah E-Complaint" else "Edit E-Complaint", "AduanID: ${finalItem.aduanId}")
    return finalItem
  }

  suspend fun deletePengaduan(actor: UserEntity, id: String) {
    requireAdmin(actor)
    dao.deletePengaduan(id)
    logActivity(actor, "Hapus E-Complaint", "AduanID: $id")
  }

  suspend fun savePolling(actor: UserEntity, item: PollingEntity, isNew: Boolean) {
    requirePermission(actor, "polling.manage")
    if (item.judul.isBlank() || item.pertanyaan.isBlank()) {
      throw IllegalArgumentException("Judul dan pertanyaan polling wajib diisi.")
    }
    val choices = item.opsiPipe.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    if (choices.size !in 2..8) {
      throw IllegalArgumentException("Polling harus memiliki 2 sampai 8 pilihan (pisahkan dengan tanda |).")
    }
    if (choices.map { it.lowercase() }.toSet().size != choices.size) {
      throw IllegalArgumentException("Pilihan polling tidak boleh duplikat.")
    }
    if (item.tanggalMulai.isBlank() || item.tanggalSelesai.isBlank()) {
      throw IllegalArgumentException("Tanggal mulai dan tanggal selesai wajib diisi.")
    }
    if (item.tanggalMulai > item.tanggalSelesai) {
      throw IllegalArgumentException("Tanggal selesai harus sama atau setelah tanggal mulai.")
    }
    val finalItem = item.copy(
      pollingId = if (isNew) SecurityUtils.generateId("POL") else item.pollingId,
      opsiPipe = choices.joinToString(" | "),
      status = item.status.ifBlank { "Aktif" },
    )
    dao.upsertPolling(finalItem)
    logActivity(actor, if (isNew) "Buat Polling" else "Edit Polling", "PollingID: ${finalItem.pollingId}")
  }

  suspend fun deletePolling(actor: UserEntity, id: String) {
    requireAdmin(actor)
    dao.deletePolling(id)
    logActivity(actor, "Hapus E-Democracy", "PollingID: $id")
  }

  suspend fun castVote(actor: UserEntity, pollingId: String, choice: String): SuaraPollingEntity {
    requirePermission(actor, "polling.vote")
    if (actor.wargaId.isBlank()) {
      throw IllegalStateException("Akun belum ditautkan ke data E-Demografi. Hubungi pengurus RT.")
    }
    val poll = dao.findPollingById(pollingId) ?: throw IllegalStateException("Polling tidak ditemukan.")
    val today = SecurityUtils.todayIso()
    val statusLower = poll.status.lowercase()
    if (statusLower !in setOf("aktif", "terbit", "published", "")) {
      throw IllegalStateException("Polling sedang tidak dibuka.")
    }
    if (today < poll.tanggalMulai || today > poll.tanggalSelesai) {
      throw IllegalStateException("Masa polling tidak aktif ($poll.tanggalMulai s.d. $poll.tanggalSelesai).")
    }
    val validChoices = poll.opsiPipe.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    if (choice !in validChoices) {
      throw IllegalArgumentException("Pilihan tidak valid.")
    }
    if (dao.countCitizenVote(pollingId, actor.wargaId) > 0) {
      throw IllegalStateException("Satu akun warga hanya dapat memberikan satu suara untuk polling ini.")
    }
    val vote = SuaraPollingEntity(
      voteId = SecurityUtils.generateId("VOT"),
      pollingId = pollingId,
      wargaId = actor.wargaId,
      pilihan = choice,
      tanggal = today,
    )
    dao.insertVote(vote)
    logActivity(actor, "Vote Polling", poll.judul)
    return vote
  }

  suspend fun savePengumuman(actor: UserEntity, judul: String, isi: String, status: String) {
    requirePermission(actor, "pengumuman.write")
    if (judul.isBlank() || isi.isBlank()) throw IllegalArgumentException("Judul dan isi pengumuman wajib diisi.")
    val entity = PengumumanEntity(
      pengumumanId = SecurityUtils.generateId("PNG"),
      judul = judul.trim(),
      isi = isi.trim(),
      pembuat = actor.nama,
      tanggal = SecurityUtils.todayIso(),
      status = if (status.equals("Draft", ignoreCase = true)) "Draft" else "Terbit",
    )
    dao.upsertPengumuman(entity)
    logActivity(actor, "Terbitkan Pengumuman", entity.judul)
  }

  suspend fun saveKegiatan(actor: UserEntity, item: KegiatanEntity, isNew: Boolean) {
    requirePermission(actor, "kegiatan.manage")
    if (item.namaKegiatan.isBlank()) throw IllegalArgumentException("Nama kegiatan wajib diisi.")
    val finalItem = item.copy(
      kegiatanId = if (isNew) SecurityUtils.generateId("KEG") else item.kegiatanId,
      tanggal = item.tanggal.ifBlank { SecurityUtils.todayIso() },
      status = item.status.ifBlank { "Terjadwal" },
    )
    dao.upsertKegiatan(finalItem)
    logActivity(actor, if (isNew) "Tambah E-Community" else "Edit E-Community", "KegiatanID: ${finalItem.kegiatanId}")
  }

  suspend fun deleteKegiatan(actor: UserEntity, id: String) {
    requireAdmin(actor)
    dao.deleteKegiatan(id)
    logActivity(actor, "Hapus E-Community", "KegiatanID: $id")
  }

  suspend fun saveUmkm(actor: UserEntity, item: UmkmEntity, isNew: Boolean) {
    requirePermission(actor, "umkm.manage")
    if (item.namaUsaha.isBlank() || item.pemilik.isBlank()) {
      throw IllegalArgumentException("Nama usaha dan pemilik wajib diisi.")
    }
    val finalItem = item.copy(
      umkmId = if (isNew) SecurityUtils.generateId("UMKM") else item.umkmId,
      status = item.status.ifBlank { "Aktif" },
    )
    dao.upsertUmkm(finalItem)
    logActivity(actor, if (isNew) "Tambah E-UMKM" else "Edit E-UMKM", "UMKM_ID: ${finalItem.umkmId}")
  }

  suspend fun deleteUmkm(actor: UserEntity, id: String) {
    requireAdmin(actor)
    dao.deleteUmkm(id)
    logActivity(actor, "Hapus E-UMKM", "UMKM_ID: $id")
  }

  suspend fun logActivity(user: UserEntity?, activity: String, detail: String) {
    dao.insertLog(
      LogAktivitasEntity(
        logId = SecurityUtils.generateId("LOG"),
        userId = user?.userId ?: "",
        aktivitas = activity.take(100),
        keterangan = detail.take(500),
        tanggal = SecurityUtils.nowDateTime(),
        createdAtMillis = System.currentTimeMillis(),
      ),
    )
  }

  private fun requirePermission(actor: UserEntity, permission: String) {
    val role = UserRole.fromKey(actor.role)
    if (!RolePermissions.hasPermission(role, permission)) {
      throw IllegalStateException("Anda tidak memiliki izin untuk tindakan ini.")
    }
  }

  private fun requireAdmin(actor: UserEntity) {
    if (UserRole.fromKey(actor.role) != UserRole.SUPER_ADMIN) {
      throw IllegalStateException("Fitur ini khusus Super Admin.")
    }
  }
}
