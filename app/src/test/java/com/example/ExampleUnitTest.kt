package com.example

import com.example.data.AppUpdateChecker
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
}
