package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppUpdateChecker
import com.example.data.BrandingConfig
import com.example.data.CitizenRequestRemote
import com.example.data.KasExportManager
import com.example.data.KasTransaksiEntity
import com.example.data.LocalDataBackupManager
import com.example.data.PengaduanEntity
import com.example.data.PengajuanSuratEntity
import com.example.data.RegionInfo
import com.example.data.RolePermissions
import com.example.data.RtModule
import com.example.data.SmartRtDatabase
import com.example.data.SmartRtRepository
import com.example.data.StaffSyncBundle
import com.example.data.UserRole
import com.example.data.WargaEntity
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.ui.screens.LoginScreen
import com.example.ui.theme.SmartRtTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var db: SmartRtDatabase
  private lateinit var repo: SmartRtRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, SmartRtDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repo = SmartRtRepository(db.dao())
    runBlocking { repo.ensureSeeded() }
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `app name matches SMART RT`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("SMART RT", appName)
  }

  @Test
  fun `all roles including super admin log in via username and password without email`() = runBlocking {
    val superAdmin = repo.loginByUsername("superadmin", "AurumAdmin#32")
    assertEquals(UserRole.SUPER_ADMIN.key, superAdmin.role)

    // Email entry must be rejected
    var rejectedEmail = false
    try {
      repo.loginByUsername("admin@smartrt32.id", "AurumAdmin#32")
    } catch (_: IllegalArgumentException) {
      rejectedEmail = true
    }
    assertTrue(rejectedEmail)

    val ketuaRt = repo.loginByUsername("ketuart32", "KetuaRT#32")
    assertEquals(UserRole.KETUA_RT.key, ketuaRt.role)

    // Super Admin creates a new Warga username & password
    repo.saveMemberAccount(
      actor = superAdmin,
      existingUserId = null,
      username = "warga.dewi",
      nama = "Dewi Kartika",
      noHp = "08122701004",
      wargaId = "WRG-004",
      role = UserRole.WARGA,
      status = "aktif",
      rawPassword = "DewiPass#32",
    )

    val newWarga = repo.loginByUsername("warga.dewi", "DewiPass#32")
    assertEquals(UserRole.WARGA.key, newWarga.role)
    assertEquals("WRG-004", newWarga.wargaId)

    // Session restore works for active users
    val restored = repo.restoreSessionUser(superAdmin.userId)
    assertEquals("superadmin", restored?.username)
    assertNull(repo.restoreSessionUser("NON_EXISTENT_ID"))
  }

  @Test
  fun `super admin can customize all branding texts including replacing aurum analitik with RT 32 RW 07`() = runBlocking {
    val initialBranding = repo.observeBrandingConfig().first()
    assertEquals("RT 32 RW 07", initialBranding.brandSubtitle)

    val superAdmin = repo.loginByUsername("superadmin", "AurumAdmin#32")
    repo.saveBrandingConfig(
      actor = superAdmin,
      branding = initialBranding.copy(
        brandTitle = "PORTAL RT 32",
        brandSubtitle = "RT 32 RW 07 · Kricak",
        dashboardPlatformTitle = "SMART RT 32 RW 07",
      ),
    )

    val updatedBranding = repo.observeBrandingConfig().first()
    assertEquals("PORTAL RT 32", updatedBranding.brandTitle)
    assertEquals("RT 32 RW 07 · Kricak", updatedBranding.brandSubtitle)
    assertEquals("SMART RT 32 RW 07", updatedBranding.dashboardPlatformTitle)

    // Non-super-admin cannot alter branding
    val ketuaRt = repo.loginByUsername("ketuart32", "KetuaRT#32")
    var rejectedNonAdmin = false
    try {
      repo.saveBrandingConfig(ketuaRt, BrandingConfig(brandTitle = "Illegal"))
    } catch (_: IllegalStateException) {
      rejectedNonAdmin = true
    }
    assertTrue(rejectedNonAdmin)
  }

  @Test
  fun `realtime kas rt updates live when ketua rt approves pending transaction`() = runBlocking {
    val before = repo.observePublicKas().first()
    assertTrue(before.publik)
    assertEquals(2, before.pendingCount)

    val ketuaRt = repo.loginByUsername("ketuart32", "KetuaRT#32")
    // KAS-011 is Masuk Rp 750.000 (Menunggu)
    repo.approveOrRejectKas(ketuaRt, "KAS-011", approve = true)

    val after = repo.observePublicKas().first()
    assertEquals(before.totalMasuk + 750_000L, after.totalMasuk)
    assertEquals(before.saldo + 750_000L, after.saldo)
    assertEquals(1, after.pendingCount)
  }

  @Test
  fun `applying firestore live kas snapshot updates public kas summary automatically`() = runBlocking {
    val snapshotRows = listOf(
      KasTransaksiEntity(
        transaksiId = "KAS-LIVE-1",
        tanggal = "2026-11-30",
        jenis = "Masuk",
        kategori = "Iuran Warga",
        keterangan = "Iuran live",
        keteranganPublik = "Iuran Live Warga",
        nominal = 3_000_000L,
        petugas = "Bendahara",
        status = "Disetujui",
      ),
      KasTransaksiEntity(
        transaksiId = "KAS-LIVE-2",
        tanggal = "2026-11-30",
        jenis = "Keluar",
        kategori = "Keamanan",
        keterangan = "Honor ronda",
        keteranganPublik = "Honor Ronda",
        nominal = 500_000L,
        petugas = "Bendahara",
        status = "Disetujui",
      ),
    )

    repo.applyLiveKasTransactions(snapshotRows)
    val summary = repo.observePublicKas().first()
    assertEquals(3_000_000L, summary.totalMasuk)
    assertEquals(500_000L, summary.totalKeluar)
    assertEquals(2_500_000L, summary.saldo)
    assertEquals(2, summary.approvedCount)
  }

  @Test
  fun `only super admin can delete e-finance record`() = runBlocking {
    val superAdmin = repo.loginByUsername("superadmin", "AurumAdmin#32")
    val bendahara = repo.loginByUsername("bendahara32", "Bendahara#32")
    val ketuaRt = repo.loginByUsername("ketuart32", "KetuaRT#32")

    // Bendahara & Ketua RT cannot delete Kas record
    var rejectedBendahara = false
    try {
      repo.deleteKas(bendahara, "KAS-010")
    } catch (_: IllegalStateException) {
      rejectedBendahara = true
    }
    assertTrue(rejectedBendahara)

    var rejectedKetua = false
    try {
      repo.deleteKas(ketuaRt, "KAS-010")
    } catch (_: IllegalStateException) {
      rejectedKetua = true
    }
    assertTrue(rejectedKetua)

    // Super Admin can delete Kas record (e.g., typo correction)
    repo.deleteKas(superAdmin, "KAS-010")
    assertNull(db.dao().findKasById("KAS-010"))
  }

  @Test
  fun `warga can view demografi and kas modules and update only own contact profile`() = runBlocking {
    val visible = RolePermissions.visibleModules(UserRole.WARGA)
    assertTrue(RtModule.DEMOGRAFI in visible)
    assertTrue(RtModule.FINANCE in visible)
    assertTrue(RolePermissions.canEdit(UserRole.WARGA, RtModule.DEMOGRAFI))

    val budi = repo.loginByUsername("warga.budi", "WargaBudi#32")
    val budiData = db.dao().findWargaById("WRG-001")!!

    // Budi updates his own phone & address (attempting to alter statusKependudukan must be ignored)
    repo.saveWarga(
      actor = budi,
      item = budiData.copy(
        noHp = "081299990001",
        alamat = "Jl. Aurum Blok A No. 01 Baru",
        statusKependudukan = "Pindah",
      ),
      isNew = false,
    )
    val updated = db.dao().findWargaById("WRG-001")!!
    assertEquals("081299990001", updated.noHp)
    assertEquals("Jl. Aurum Blok A No. 01 Baru", updated.alamat)
    assertEquals(budiData.statusKependudukan, updated.statusKependudukan)

    // Budi cannot edit another citizen's record
    var rejectedOther = false
    try {
      repo.saveWarga(
        actor = budi,
        item = WargaEntity("WRG-002", "Lain", "0812", "Alamat", "Blok B", "Tetap", "2026-01-01"),
        isNew = false,
      )
    } catch (_: IllegalStateException) {
      rejectedOther = true
    }
    assertTrue(rejectedOther)
  }

  @Test
  fun `super admin can export realtime kas rt to valid csv and pdf archive`() = runBlocking {
    val superAdmin = repo.loginByUsername("superadmin", "AurumAdmin#32")
    val summary = repo.observePublicKas().first()
    val transactions = repo.observeKas().first()
    val region = RegionInfo()
    val branding = BrandingConfig()

    val csv = KasExportManager.buildRealtimeKasCsv(
      actor = superAdmin,
      region = region,
      branding = branding,
      summary = summary,
      allTransactions = transactions,
    )
    assertTrue(csv.contains("LAPORAN ARSIP REALTIME KAS RT"))
    assertTrue(csv.contains("Saldo Kas Terkini"))
    assertTrue(csv.contains("KAS-001"))

    val pdfBytes = KasExportManager.buildRealtimeKasPdfBytes(
      actor = superAdmin,
      region = region,
      branding = branding,
      summary = summary,
      allTransactions = transactions,
    )
    assertTrue(pdfBytes.size > 500)
    assertEquals("%PDF", String(pdfBytes.copyOfRange(0, 4), Charsets.US_ASCII))
  }

  @Test
  fun `github release parser detects newer apk build and normalizes repo url`() {
    assertEquals("rt32/smart-rt", AppUpdateChecker.normalizeRepoSlug("https://github.com/rt32/smart-rt.git"))
    assertEquals("rt32/smart-rt", AppUpdateChecker.normalizeRepoSlug("rt32/smart-rt"))
    assertEquals("", AppUpdateChecker.normalizeRepoSlug("invalid repo"))

    val sampleRelease = """
      {
        "name": "SMART RT 32 v1.0.12 (Build 112)",
        "body": "Pembaruan otomatis.\nVersion: 1.0.12\nBuild: 112",
        "html_url": "https://github.com/rt32/smart-rt/releases/tag/latest-apk",
        "published_at": "2026-11-30T09:00:00Z",
        "assets": [
          {
            "name": "SMART-RT-32.apk",
            "browser_download_url": "https://github.com/rt32/smart-rt/releases/download/latest-apk/SMART-RT-32.apk"
          }
        ]
      }
    """.trimIndent()

    val update = AppUpdateChecker.parseReleaseJson(
      jsonText = sampleRelease,
      repoSlug = "rt32/smart-rt",
      currentVersionCode = 105,
    )
    assertEquals(112, update?.latestVersionCode)
    assertEquals("1.0.12", update?.latestVersionName)
    assertEquals(
      "https://github.com/rt32/smart-rt/releases/download/latest-apk/SMART-RT-32.apk",
      update?.downloadUrl,
    )

    val noUpdate = AppUpdateChecker.parseReleaseJson(
      jsonText = sampleRelease,
      repoSlug = "rt32/smart-rt",
      currentVersionCode = 112,
    )
    assertNull(noUpdate)

    val semverOnlyJson = """
      {
        "name": "Rilis v1.2.0",
        "tag_name": "v1.2.0",
        "html_url": "https://github.com/rt32/smart-rt/releases/tag/v1.2.0",
        "body": "Perbaikan sinkronisasi kas"
      }
    """.trimIndent()
    val semverUpdate = AppUpdateChecker.parseReleaseJson(
      jsonText = semverOnlyJson,
      repoSlug = "rt32/smart-rt",
      currentVersionCode = 105,
      currentVersionName = "1.0.5",
    )
    assertEquals("1.2.0", semverUpdate?.latestVersionName)

    val multiAssetRelease = """
      {
        "name": "SMART RT 32 v1.0.18 (Build 118)",
        "body": "Version: 1.0.18\nBuild: 118",
        "html_url": "https://github.com/rt32/smart-rt/releases/tag/latest-apk",
        "assets": [
          {
            "name": "SMART-RT-32.apk",
            "browser_download_url": "https://github.com/rt32/smart-rt/releases/download/latest-apk/SMART-RT-32.apk"
          },
          {
            "name": "SMART-RT-32-v1.0.18-b118.apk",
            "browser_download_url": "https://github.com/rt32/smart-rt/releases/download/latest-apk/SMART-RT-32-v1.0.18-b118.apk"
          }
        ]
      }
    """.trimIndent()
    val preferredVersioned = AppUpdateChecker.parseReleaseJson(
      jsonText = multiAssetRelease,
      repoSlug = "rt32/smart-rt",
      currentVersionCode = 115,
    )
    assertEquals(
      "https://github.com/rt32/smart-rt/releases/download/latest-apk/SMART-RT-32-v1.0.18-b118.apk",
      preferredVersioned?.downloadUrl,
    )
  }

  @Test
  fun `local json backup round trip preserves all citizen and kas data without loss`() = runBlocking {
    val superAdmin = repo.loginByUsername("superadmin", "AurumAdmin#32")
    repo.saveWarga(
      actor = superAdmin,
      item = WargaEntity("", "Surya Pratama", "081234567890", "Jl. Mawar No. 9", "Blok D-02", "Tetap", "2026-11-30"),
      isNew = true,
    )
    repo.saveKas(
      actor = superAdmin,
      item = KasTransaksiEntity(
        transaksiId = "",
        tanggal = "2026-11-30",
        jenis = "Masuk",
        kategori = "Iuran Warga",
        keterangan = "Iuran Blok D",
        keteranganPublik = "Iuran Blok D",
        nominal = 350_000L,
        petugas = "Super Admin",
        status = "Menunggu",
      ),
      isNew = true,
    )

    val originalSnapshot = repo.buildWorkspaceSnapshot()
    val jsonBytes = LocalDataBackupManager.encodeToJsonBytes(originalSnapshot)
    val decoded = LocalDataBackupManager.decodeFromJsonBytes(jsonBytes)

    assertEquals(originalSnapshot.warga.size, decoded.warga.size)
    assertEquals(originalSnapshot.kas.size, decoded.kas.size)
    assertTrue(decoded.warga.any { it.nama == "Surya Pratama" })
    assertTrue(decoded.kas.any { it.keteranganPublik == "Iuran Blok D" && it.nominal == 350_000L })

    // Simulate clean Room DB after reinstall and verify restore restores all records
    db.dao().clearWarga()
    db.dao().clearKas()
    assertTrue(db.dao().getWargaSnapshot().isEmpty())

    repo.applyRestoredWorkspace(superAdmin, decoded)
    assertEquals(originalSnapshot.warga.size, db.dao().getWargaSnapshot().size)
    assertEquals(originalSnapshot.kas.size, db.dao().getKasSnapshot().size)
    assertTrue(db.dao().getWargaSnapshot().any { it.nama == "Surya Pratama" })
  }

  @Test
  fun `login screen displays realtime kas rt first and opens floating aurum login dialog on click`() {
    val branding = runBlocking { repo.observeBrandingConfig().first() }
    val kas = runBlocking { repo.observePublicKas().first() }
    val pengumuman = runBlocking { repo.observePengumuman().first() }
    val kegiatan = runBlocking { repo.observeKegiatan().first() }

    composeTestRule.setContent {
      SmartRtTheme {
        LoginScreen(
          region = RegionInfo(),
          branding = branding,
          publicKas = kas,
          publicPengumuman = pengumuman,
          publicKegiatan = kegiatan,
          availableUpdate = null,
          isLiveSyncActive = false,
          workspaceStatus = null,
          liveSyncBusy = false,
          isLoading = false,
          errorMessage = null,
          noticeMessage = null,
          onConnectLiveWorkspace = {},
          onDownloadUpdate = {},
          onDismissUpdate = {},
          onLogin = { _, _ -> },
          onClearError = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    // Landing shows Kas RT, Live Sync, Pengumuman, and Log In button without inline login inputs
    composeTestRule.onNodeWithText("SMART RT").assertExists()
    composeTestRule.onNodeWithText(branding.kasPublicTitle).assertExists()
    composeTestRule.onNodeWithText("Sinkronisasi Data RT Otomatis").assertExists()
    composeTestRule.onNodeWithTag("connect_live_sync_login_button").assertExists().assertWidthIsAtLeast(180.dp)
    composeTestRule.onNodeWithText("INFORMASI & PENGUMUMAN").assertExists()
    composeTestRule.onNodeWithTag("floating_login_dialog").assertDoesNotExist()
    composeTestRule.onNodeWithTag("login_identifier_input").assertDoesNotExist()

    // Clicking Log In opens floating Aurum Analitik dialog
    composeTestRule.onNodeWithTag("open_login_dialog_button").assertExists().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("floating_login_dialog").assertExists()
    composeTestRule.onNodeWithText("AURUM ANALITIK").assertExists()
    composeTestRule.onNodeWithTag("login_identifier_input").assertExists().assertWidthIsAtLeast(180.dp)
    composeTestRule.onNodeWithTag("login_password_input").assertExists().assertWidthIsAtLeast(180.dp)
    composeTestRule.onNodeWithTag("login_submit_button").assertExists().assertWidthIsAtLeast(180.dp)
    composeTestRule.onNodeWithTag("dialog_firebase_auth_button").assertExists().assertWidthIsAtLeast(180.dp)
    composeTestRule.onNodeWithTag("credentials_guide_button").assertExists()
  }

  @Test
  fun `staff logs bundle and citizen request resolution sync round-trip updates local room tables`() = runBlocking {
    val superAdmin = repo.loginByUsername("superadmin", "AurumAdmin#32")
    repo.saveWarga(
      actor = superAdmin,
      item = WargaEntity("", "Realtime Test Warga", "08111122233", "Jl. RT 32", "Blok A", "Tetap", "2026-12-01"),
      isNew = true,
    )

    val bundles = repo.buildStaffWorkspaceBundles()
    val logsItems = bundles["logs"].orEmpty()
    assertTrue(logsItems.any { it["aktivitas"] == "Tambah E-Demografi" })

    db.dao().insertLog(
      com.example.data.LogAktivitasEntity("LOG-PRE", "USR-001", "Pre", "Local", "2026-12-01", 10L),
    )
    repo.applyStaffWorkspaceBundle(
      StaffSyncBundle(
        bundleId = "logs",
        ownerId = "admin-uid",
        items = listOf(
          mapOf(
            "logId" to "LOG-REMOTE-1",
            "userId" to "USR-002",
            "aktivitas" to "Setujui Transaksi Kas",
            "keterangan" to "Synced live",
            "tanggal" to "2026-12-01 10:00",
            "createdAtMillis" to 999999L,
          ),
        ),
      ),
    )
    val logs = db.dao().getLogsSnapshot()
    assertTrue(logs.any { it.logId == "LOG-REMOTE-1" && it.keterangan == "Synced live" })

    db.dao().upsertPengajuanSurat(
      PengajuanSuratEntity("SRT-900", "WRG-001", "Domisili", "Keperluan kerja", "Menunggu", "", "2026-12-01"),
    )
    db.dao().upsertPengaduan(
      PengaduanEntity("ADU-900", "WRG-001", "Lampu Mati", "Gang A gelap", "2026-12-01", "Menunggu", ""),
    )

    val suratApplied = repo.applyIncomingCitizenRequestResolution(
      CitizenRequestRemote(
        requestId = "REQ-1",
        ownerId = "admin-uid",
        submittedByUid = "warga-uid",
        requestType = "surat",
        recordId = "SRT-900",
        status = "processed",
        recordStatus = "Disetujui",
        staffNote = "Silakan ambil di Sekretariat",
      ),
    )
    assertTrue(suratApplied)
    val updatedSurat = db.dao().findPengajuanSuratById("SRT-900")!!
    assertEquals("Disetujui", updatedSurat.status)
    assertEquals("Silakan ambil di Sekretariat", updatedSurat.catatanPengurus)

    val aduanApplied = repo.applyIncomingCitizenRequestResolution(
      CitizenRequestRemote(
        requestId = "REQ-2",
        ownerId = "admin-uid",
        submittedByUid = "warga-uid",
        requestType = "pengaduan",
        recordId = "ADU-900",
        status = "processed",
        recordStatus = "Selesai",
        staffNote = "Lampu LED baru telah dipasang",
      ),
    )
    assertTrue(aduanApplied)
    val updatedAduan = db.dao().findPengaduanById("ADU-900")!!
    assertEquals("Selesai", updatedAduan.status)
    assertEquals("Lampu LED baru telah dipasang", updatedAduan.tanggapan)
  }

  @Test
  fun `live payloads and applyLiveSection sync demografi service security complaints votes and accounts excluding super admin`() = runBlocking {
    val superAdmin = repo.loginByUsername("superadmin", "AurumAdmin#32")
    val payloads = repo.buildLiveWorkspacePayloads()

    // All new live channels are produced by buildLiveWorkspacePayloads
    assertTrue(payloads.containsKey("demografi"))
    assertTrue(payloads.containsKey("service"))
    assertTrue(payloads.containsKey("security"))
    assertTrue(payloads.containsKey("complaints"))
    assertTrue(payloads.containsKey("votes"))
    assertTrue(payloads.containsKey("accounts"))

    // Super Admin account must NEVER be leaked or overwritten via live/accounts
    val accountRows = payloads["accounts"]!!.first
    assertTrue(accountRows.none { it["role"] == UserRole.SUPER_ADMIN.key })
    assertTrue(accountRows.any { it["username"] == "ketuart32" })

    // Simulate editing Ketua RT's name, username, and role from another admin phone via live/accounts
    val ketuaBefore = repo.loginByUsername("ketuart32", "KetuaRT#32")
    val editedRows = accountRows.map { row ->
      if (row["userId"] == ketuaBefore.userId) {
        row.toMutableMap().apply {
          this["username"] = "sekretaris.baru"
          this["nama"] = "Bapak Bambang"
          this["role"] = UserRole.SEKRETARIS.key
          this["noHp"] = "081900001122"
        }
      } else row
    }
    repo.applyLiveWorkspaceSection(
      com.example.data.LiveWorkspaceSection(
        sectionId = "accounts",
        ownerId = "admin-uid",
        items = editedRows + listOf(
          mapOf(
            "userId" to superAdmin.userId,
            "username" to "rogue",
            "nama" to "Fake SA",
            "role" to UserRole.SUPER_ADMIN.key,
          ),
        ),
      ),
    )

    // Existing Super Admin stays untouched while edited Pengurus updates & preserves terakhirLogin
    assertEquals("superadmin", db.dao().findUserById(superAdmin.userId)?.username)
    val syncedPengurus = db.dao().findUserById(ketuaBefore.userId)!!
    assertEquals("sekretaris.baru", syncedPengurus.username)
    assertEquals("Bapak Bambang", syncedPengurus.nama)
    assertEquals(UserRole.SEKRETARIS.key, syncedPengurus.role)
    assertEquals(ketuaBefore.terakhirLogin, syncedPengurus.terakhirLogin)

    // Login on citizen/pengurus phone immediately works with updated username
    val loggedIn = repo.loginByUsername("sekretaris.baru", "KetuaRT#32")
    assertEquals("Bapak Bambang", loggedIn.nama)
    assertEquals(UserRole.SEKRETARIS.key, loggedIn.role)

    // E-Demografi, E-Service, E-Security, E-Complaint, Votes live sections update citizen Room state
    repo.applyLiveWorkspaceSection(
      com.example.data.LiveWorkspaceSection(
        sectionId = "demografi",
        ownerId = "admin-uid",
        items = listOf(
          mapOf(
            "wargaId" to "WRG-LIVE-1",
            "nama" to "Warga Live Baru",
            "noHp" to "081234000999",
            "alamat" to "Blok C No. 9",
            "blok" to "Blok C",
            "statusKependudukan" to "Tetap",
            "tanggalInput" to "2026-12-02",
          ),
        ),
      ),
    )
    repo.applyLiveWorkspaceSection(
      com.example.data.LiveWorkspaceSection(
        sectionId = "service",
        ownerId = "admin-uid",
        items = listOf(
          mapOf(
            "pengajuanId" to "SRT-LIVE-1",
            "wargaId" to "WRG-LIVE-1",
            "jenisSurat" to "Surat Pengantar",
            "keperluan" to "Urus KTP",
            "status" to "Disetujui",
            "catatanPengurus" to "Siap diambil",
            "tanggalPengajuan" to "2026-12-02",
          ),
        ),
      ),
    )
    repo.applyLiveWorkspaceSection(
      com.example.data.LiveWorkspaceSection(
        sectionId = "security",
        ownerId = "admin-uid",
        items = listOf(
          mapOf(
            "sosId" to "SOS-LIVE-1",
            "wargaId" to "WRG-LIVE-1",
            "nama" to "Warga Live Baru",
            "noHp" to "081234000999",
            "lokasi" to "Pos Ronda",
            "keterangan" to "Pagar terbuka",
            "tanggal" to "2026-12-02",
            "status" to "Diproses",
          ),
        ),
      ),
    )
    repo.applyLiveWorkspaceSection(
      com.example.data.LiveWorkspaceSection(
        sectionId = "complaints",
        ownerId = "admin-uid",
        items = listOf(
          mapOf(
            "aduanId" to "ADU-LIVE-1",
            "wargaId" to "WRG-LIVE-1",
            "judul" to "Jalan Berlubang",
            "isi" to "Mohon ditambal",
            "tanggal" to "2026-12-02",
            "status" to "Diproses",
            "tanggapan" to "Segera diperbaiki",
          ),
        ),
      ),
    )
    repo.applyLiveWorkspaceSection(
      com.example.data.LiveWorkspaceSection(
        sectionId = "votes",
        ownerId = "admin-uid",
        items = listOf(
          mapOf(
            "voteId" to "VOT-LIVE-1",
            "pollingId" to "POL-001",
            "wargaId" to "WRG-LIVE-1",
            "pilihan" to "Tambah 2 CCTV Gerbang",
            "tanggal" to "2026-12-02",
          ),
        ),
      ),
    )

    assertEquals("Warga Live Baru", db.dao().findWargaById("WRG-LIVE-1")?.nama)
    assertEquals("Disetujui", db.dao().findPengajuanSuratById("SRT-LIVE-1")?.status)
    assertEquals("Diproses", db.dao().findSosById("SOS-LIVE-1")?.status)
    assertEquals("Segera diperbaiki", db.dao().findPengaduanById("ADU-LIVE-1")?.tanggapan)
    assertEquals(1, db.dao().countCitizenVote("POL-001", "WRG-LIVE-1"))

    // Pending citizen request is preserved if not yet reflected in live/service snapshot,
    // without overwriting records already present & updated by staff.
    val pendingReq = CitizenRequestRemote(
      requestId = "REQ-PEND-1",
      ownerId = "admin-uid",
      submittedByUid = "warga-uid",
      requestType = "surat",
      recordId = "SRT-PEND-99",
      status = "pending",
      payload = mapOf(
        "pengajuanId" to "SRT-PEND-99",
        "wargaId" to "WRG-LIVE-1",
        "jenisSurat" to "Surat Domisili",
        "keperluan" to "Pindah alamat",
        "tanggalPengajuan" to "2026-12-02",
      ),
    )
    assertTrue(repo.reapplyPendingCitizenRequestIfMissing(pendingReq))
    assertEquals("Menunggu", db.dao().findPengajuanSuratById("SRT-PEND-99")?.status)

    // Calling reapply when record is already in Room must return false and leave status untouched
    val alreadyExistsReq = pendingReq.copy(recordId = "SRT-LIVE-1", payload = mapOf("pengajuanId" to "SRT-LIVE-1"))
    assertTrue(!repo.reapplyPendingCitizenRequestIfMissing(alreadyExistsReq))
    assertEquals("Disetujui", db.dao().findPengajuanSuratById("SRT-LIVE-1")?.status)
  }
}
