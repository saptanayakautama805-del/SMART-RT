package com.example

import com.example.data.AppUpdateChecker
import com.example.data.KasRtMapper
import com.example.data.KasTransaksiEntity
import com.example.data.RolePermissions
import com.example.data.RtModule
import com.example.data.UserAccessTier
import com.example.data.UserRole
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun appUpdateChecker_normalizesGithubRepoSlugs() {
    assertEquals(
      "saptanayakautama805-del/SMART-RT",
      AppUpdateChecker.normalizeRepoSlug("https://github.com/saptanayakautama805-del/SMART-RT.git"),
    )
    assertEquals(
      "saptanayakautama805-del/SMART-RT",
      AppUpdateChecker.normalizeRepoSlug("saptanayakautama805-del/SMART-RT/"),
    )
    assertEquals("", AppUpdateChecker.normalizeRepoSlug("not a repo"))
  }

  @Test
  fun firestoreRoleResolution_distinguishesAdminAndWargaNavigationOptions() {
    assertEquals(UserAccessTier.ADMIN, RolePermissions.accessTier(UserRole.SUPER_ADMIN))
    assertEquals(UserAccessTier.ADMIN, RolePermissions.accessTier(UserRole.KETUA_RT))
    assertEquals(UserAccessTier.WARGA, RolePermissions.accessTier(UserRole.WARGA))

    // Firestore super_admin grants Admin navigation options
    val resolvedAdmin = RolePermissions.resolveEffectiveRole(
      localUserRole = UserRole.SUPER_ADMIN,
      firestoreRole = UserRole.SUPER_ADMIN,
      firestoreStatus = "aktif",
    )
    val adminNav = RolePermissions.navigationOptionsFor(resolvedAdmin)
    assertEquals(UserAccessTier.ADMIN, adminNav.accessTier)
    assertTrue(adminNav.showAdminManagement)
    assertTrue(adminNav.showKasExportTools)
    assertTrue(RtModule.MONITORING in adminNav.visibleModules)

    // Firestore warga or nonaktif status restricts navigation to Warga options
    val resolvedWarga = RolePermissions.resolveEffectiveRole(
      localUserRole = UserRole.SUPER_ADMIN,
      firestoreRole = UserRole.WARGA,
      firestoreStatus = "aktif",
    )
    val wargaNav = RolePermissions.navigationOptionsFor(resolvedWarga)
    assertEquals(UserAccessTier.WARGA, wargaNav.accessTier)
    assertFalse(wargaNav.showAdminManagement)
    assertFalse(wargaNav.showKasExportTools)
    assertFalse(RtModule.MONITORING in wargaNav.visibleModules)
  }

  @Test
  fun kasRtMapper_parsesRowsAndComputesPublicSummary() {
    val masuk = KasTransaksiEntity(
      transaksiId = "KAS-101",
      tanggal = "2026-11-10",
      jenis = "Masuk",
      kategori = "Iuran Warga",
      keterangan = "Detail internal Blok A",
      keteranganPublik = "Iuran Blok A",
      nominal = 500_000L,
      petugas = "Bendahara",
      status = "Disetujui",
      diperiksaOleh = "Ketua RT",
      diperiksaPada = "2026-11-11",
      createdAtMillis = 1000L,
    )
    val liveRow = KasRtMapper.toLiveKasRow(masuk)
    // Live row hides internal keterangan behind keteranganPublik
    assertEquals("Iuran Blok A", liveRow["keterangan"])
    val parsedLive = KasRtMapper.parseKasRow(liveRow)
    assertNotNull(parsedLive)
    assertEquals("KAS-101", parsedLive?.transaksiId)
    assertEquals(500_000L, parsedLive?.nominal)

    val pending = KasTransaksiEntity(
      transaksiId = "KAS-102",
      tanggal = "2026-11-12",
      jenis = "Keluar",
      kategori = "Kebersihan",
      keterangan = "Sapulidi",
      keteranganPublik = "Kebersihan",
      nominal = 150_000L,
      petugas = "Bendahara",
      status = "Menunggu",
      createdAtMillis = 2000L,
    )
    val summary = KasRtMapper.buildPublicKasSummary(
      allKas = listOf(masuk, pending),
      isPublic = true,
      updatedAtFormatted = "12:00",
    )
    assertEquals(500_000L, summary.totalMasuk)
    assertEquals(0L, summary.totalKeluar)
    assertEquals(500_000L, summary.saldo)
    assertEquals(1, summary.approvedCount)
    assertEquals(1, summary.pendingCount)
  }

  @Test
  fun rolePermissions_onlySuperAdminCanDeleteFinance() {
    assertTrue(RolePermissions.canDelete(UserRole.SUPER_ADMIN, RtModule.FINANCE))
    assertFalse(RolePermissions.canDelete(UserRole.SUPER_ADMIN, RtModule.MONITORING))
    assertFalse(RolePermissions.canDelete(UserRole.KETUA_RT, RtModule.FINANCE))
    assertFalse(RolePermissions.canDelete(UserRole.BENDAHARA, RtModule.FINANCE))
    assertFalse(RolePermissions.canDelete(UserRole.SEKRETARIS, RtModule.FINANCE))
    assertFalse(RolePermissions.canDelete(UserRole.PENGURUS, RtModule.FINANCE))
    assertFalse(RolePermissions.canDelete(UserRole.WARGA, RtModule.FINANCE))
  }
}
