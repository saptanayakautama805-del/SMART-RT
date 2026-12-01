package com.example.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class RtBackgroundSyncWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val ctx = applicationContext
    val forceTest = inputData.getBoolean(KEY_FORCE_TEST, false)

    if (!AuthSessionManager.isPushNotifEnabled(ctx) && !forceTest) {
      return Result.success()
    }

    // Only deliver push alerts when the app is inactive / closed / backgrounded
    if (!forceTest && AppVisibilityTracker.isForeground) {
      return Result.success()
    }

    val dao = SmartRtDatabase.getInstance(ctx).dao()
    val repo = SmartRtRepository(dao)
    repo.ensureSeeded()

    // Pull all latest live sections and permitted staff bundles from Cloud Firestore if connected
    if (FirebaseApp.getApps(ctx).isNotEmpty() && FirebaseAuthHelper.currentFirebaseUser() != null) {
      runCatching {
        val syncRepo = FirebaseAdminSyncRepository.create(ctx)
        val sections = syncRepo.fetchLiveSectionsOnce(
          listOf("settings", "kas", "community", "democracy", "umkm", "lingkungan"),
        ).getOrNull().orEmpty()
        sections.forEach { section ->
          repo.applyLiveWorkspaceSection(section)
        }
        val staffBundles = syncRepo.fetchStaffBundlesOnce(
          listOf("kas_all", "service", "security", "complaints"),
        ).getOrNull().orEmpty()
        staffBundles.forEach { bundle ->
          repo.applyStaffWorkspaceBundle(bundle)
        }
      }
    }

    val userId = AuthSessionManager.getLoggedInUserId(ctx)
    val user = userId?.let { dao.findUserById(it) }
    val role = user?.let { UserRole.fromKey(it.role) }

    val settingsMap = dao.getSettings().associate { it.kunci to it.nilai }
    val brandTitle = settingsMap["BRAND_TITLE"] ?: "SMART RT"
    val namaRt = settingsMap["NAMA_RT"] ?: "RT 32 / RW 07"
    val configuredRepo = settingsMap["GITHUB_REPO"].orEmpty()

    val updateInfo = AppUpdateChecker.checkForUpdate(ctx, configuredRepo).getOrNull()
    if (updateInfo != null && updateInfo.latestVersionCode > AuthSessionManager.getLastNotifiedUpdateVersion(ctx)) {
      val postedUpdate = SmartRtNotificationHelper.postAlertNotification(
        context = ctx,
        notificationId = 32002,
        title = "$brandTitle · Pembaruan APK v${updateInfo.latestVersionName}",
        message = "Versi baru (Build ${updateInfo.latestVersionCode}) telah dirilis di GitHub. Ketuk untuk mengunduh & memperbarui aplikasi.",
        targetModuleKey = null,
        openUpdateCheck = true,
      )
      if (postedUpdate) {
        AuthSessionManager.setLastNotifiedUpdateVersion(ctx, updateInfo.latestVersionCode)
      }
    }

    val kasList = dao.observeKas().first()
    val pendingKas = kasList.count { it.status.lowercase() in setOf("", "menunggu", "pending") }
    val approvedKas = kasList.count {
      it.status.equals("Disetujui", ignoreCase = true) || it.status.equals("Approved", ignoreCase = true)
    }
    val sosList = dao.observeSos().first()
    val activeSos = sosList.count { it.status.lowercase() in setOf("menunggu", "pending", "diproses") }
    val suratList = dao.observePengajuanSurat().first()
    val pendingSurat = suratList.count { it.status.lowercase() in setOf("menunggu", "pending") }
    val pengumumanList = dao.observePengumuman().first()
    val latestAnnouncement = pengumumanList.firstOrNull {
      it.status.equals("Terbit", ignoreCase = true) || it.status.equals("Aktif", ignoreCase = true)
    }

    val digest = "kas=$pendingKas|approved=$approvedKas|sos=$activeSos|surat=$pendingSurat|ann=${latestAnnouncement?.pengumumanId.orEmpty()}|role=${role?.key ?: "guest"}"
    val prevDigest = AuthSessionManager.getLastNotifiedDigest(ctx)
    if (!forceTest && digest == prevDigest) {
      return Result.success()
    }

    val (title, body, targetModule) = when {
      activeSos > 0 -> Triple(
        "$brandTitle · Peringatan Keamanan ($namaRt)",
        "Terdapat $activeSos laporan E-Security aktif yang memerlukan perhatian segera.",
        RtModule.SECURITY.key,
      )
      (role == UserRole.KETUA_RT || role == UserRole.SUPER_ADMIN) && pendingKas > 0 -> Triple(
        "$brandTitle · Persetujuan Kas RT",
        "Ada $pendingKas transaksi E-Finance menunggu persetujuan Anda agar tampil di Realtime Kas RT.",
        RtModule.FINANCE.key,
      )
      (role == UserRole.SUPER_ADMIN || role == UserRole.KETUA_RT || role == UserRole.SEKRETARIS) && pendingSurat > 0 -> Triple(
        "$brandTitle · Pengajuan Surat Warga",
        "Ada $pendingSurat permohonan administrasi E-Service menunggu tindak lanjut pengurus.",
        RtModule.SERVICE.key,
      )
      latestAnnouncement != null -> Triple(
        "$brandTitle · ${latestAnnouncement.judul}",
        latestAnnouncement.isi.take(140),
        RtModule.COMMUNITY.key,
      )
      else -> Triple(
        "$brandTitle · $namaRt",
        "Pembaruan data dan transparansi Realtime Kas RT tersedia. Ketuk untuk membuka.",
        RtModule.FINANCE.key,
      )
    }

    val posted = SmartRtNotificationHelper.postAlertNotification(
      context = ctx,
      notificationId = if (forceTest) 32099 else 32001,
      title = title,
      message = body,
      targetModuleKey = targetModule,
    )
    if (posted && !forceTest) {
      AuthSessionManager.setLastNotifiedDigest(ctx, digest)
    }

    return Result.success()
  }

  companion object {
    private const val PERIODIC_WORK_NAME = "smart_rt_periodic_bg_sync"
    private const val ONE_TIME_WORK_NAME = "smart_rt_background_check"
    private const val KEY_FORCE_TEST = "force_test"

    fun ensurePeriodicScheduled(context: Context) {
      val request = PeriodicWorkRequestBuilder<RtBackgroundSyncWorker>(
        15,
        TimeUnit.MINUTES,
      ).build()
      WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
        PERIODIC_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request,
      )
    }

    fun scheduleDelayedBackgroundCheck(
      context: Context,
      delaySeconds: Long = 5L,
      forceTest: Boolean = false,
    ) {
      val request = OneTimeWorkRequestBuilder<RtBackgroundSyncWorker>()
        .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
        .setInputData(workDataOf(KEY_FORCE_TEST to forceTest))
        .build()
      WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
        ONE_TIME_WORK_NAME,
        ExistingWorkPolicy.REPLACE,
        request,
      )
    }
  }
}
