package com.example

import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppUpdateChecker
import com.example.data.AppUpdateInfo
import com.example.data.AppVisibilityTracker
import com.example.data.RtBackgroundSyncWorker
import com.example.data.SmartRtNotificationHelper
import com.example.ui.AppDestination
import com.example.ui.SmartRtViewModel
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AuthenticatedAppShell
import com.example.ui.screens.DashboardHomeContent
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ModuleScreen
import com.example.ui.screens.UsersAndSettingsScreen
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SmartRtTheme

class MainActivity : ComponentActivity() {
  private val viewModel: SmartRtViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    viewModel.handleNotificationIntentModule(
      intent?.getStringExtra(SmartRtNotificationHelper.EXTRA_TARGET_MODULE),
    )
    if (intent?.getBooleanExtra(SmartRtNotificationHelper.EXTRA_OPEN_UPDATE_CHECK, false) == true) {
      viewModel.checkForAppUpdate(manual = true)
    }
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )
    setContent {
      SmartRtTheme {
        SmartRtApp(viewModel = viewModel)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    viewModel.handleNotificationIntentModule(
      intent.getStringExtra(SmartRtNotificationHelper.EXTRA_TARGET_MODULE),
    )
    if (intent.getBooleanExtra(SmartRtNotificationHelper.EXTRA_OPEN_UPDATE_CHECK, false)) {
      viewModel.checkForAppUpdate(manual = true)
    }
  }

  override fun onResume() {
    super.onResume()
    AppVisibilityTracker.setForeground(true)
    viewModel.checkForAppUpdateIfStale()
  }

  override fun onPause() {
    AppVisibilityTracker.setForeground(false)
    super.onPause()
  }

  override fun onStop() {
    super.onStop()
    AppVisibilityTracker.setForeground(false)
    RtBackgroundSyncWorker.scheduleDelayedBackgroundCheck(this, delaySeconds = 10L, forceTest = false)
  }
}

@Composable
fun SmartRtApp(viewModel: SmartRtViewModel) {
  val context = LocalContext.current
  val isSeedReady by viewModel.isSeedReady.collectAsStateWithLifecycle()
  val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
  val firebaseAuthUid by viewModel.firebaseAuthUid.collectAsStateWithLifecycle()
  val cloudSyncBusy by viewModel.cloudSyncBusy.collectAsStateWithLifecycle()
  val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
  val isLiveSyncActive by viewModel.isLiveSyncActive.collectAsStateWithLifecycle()
  val workspaceStatus by viewModel.workspaceStatus.collectAsStateWithLifecycle()
  val workspaceMembers by viewModel.workspaceMembers.collectAsStateWithLifecycle()
  val firestoreUserRole by viewModel.firestoreUserRole.collectAsStateWithLifecycle()
  val navigationOptions by viewModel.navigationOptions.collectAsStateWithLifecycle()
  val pushNotifEnabled by viewModel.pushNotifEnabled.collectAsStateWithLifecycle()
  val destination by viewModel.destination.collectAsStateWithLifecycle()
  val region by viewModel.regionInfo.collectAsStateWithLifecycle()
  val branding by viewModel.brandingConfig.collectAsStateWithLifecycle()
  val alerts by viewModel.alerts.collectAsStateWithLifecycle()
  val publicKas by viewModel.publicKas.collectAsStateWithLifecycle()
  val kasSnapshotState by viewModel.kasSnapshotState.collectAsStateWithLifecycle()
  val publicKasEnabled by viewModel.publicKasEnabled.collectAsStateWithLifecycle()
  val publicPengumuman by viewModel.publicPengumuman.collectAsStateWithLifecycle()
  val publicKegiatan by viewModel.publicKegiatan.collectAsStateWithLifecycle()
  val loginLoading by viewModel.loginLoading.collectAsStateWithLifecycle()
  val loginError by viewModel.loginError.collectAsStateWithLifecycle()
  val feedback by viewModel.feedback.collectAsStateWithLifecycle()
  val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
  val updateCheckBusy by viewModel.updateCheckBusy.collectAsStateWithLifecycle()
  val updateStatusMessage by viewModel.updateStatusMessage.collectAsStateWithLifecycle()
  val githubRepoSetting by viewModel.githubRepoSetting.collectAsStateWithLifecycle()

  val dashboardStats by viewModel.dashboardStats.collectAsStateWithLifecycle()
  val wargaList by viewModel.wargaList.collectAsStateWithLifecycle()
  val suratList by viewModel.suratList.collectAsStateWithLifecycle()
  val kasList by viewModel.kasList.collectAsStateWithLifecycle()
  val sosList by viewModel.sosList.collectAsStateWithLifecycle()
  val lingkunganList by viewModel.lingkunganList.collectAsStateWithLifecycle()
  val pengaduanList by viewModel.pengaduanList.collectAsStateWithLifecycle()
  val pollList by viewModel.pollPresentations.collectAsStateWithLifecycle()
  val pengumumanList by viewModel.pengumumanList.collectAsStateWithLifecycle()
  val kegiatanList by viewModel.kegiatanList.collectAsStateWithLifecycle()
  val umkmList by viewModel.umkmList.collectAsStateWithLifecycle()
  val logsList by viewModel.logsList.collectAsStateWithLifecycle()
  val usersList by viewModel.usersList.collectAsStateWithLifecycle()

  var loginNotice by remember { mutableStateOf<String?>(null) }
  var hasNotifPermission by remember {
    mutableStateOf(SmartRtNotificationHelper.hasNotificationPermission(context))
  }
  var permissionPromptedOnce by remember { mutableStateOf(false) }

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasNotifPermission = granted || SmartRtNotificationHelper.hasNotificationPermission(context)
  }

  val requestNotifPermission: () -> Unit = {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      hasNotifPermission = true
    }
  }

  LaunchedEffect(currentUser?.userId) {
    if (currentUser != null &&
      !permissionPromptedOnce &&
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      !SmartRtNotificationHelper.hasNotificationPermission(context)
    ) {
      permissionPromptedOnce = true
      notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  if (!isSeedReady) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(ObsidianBg),
      contentAlignment = Alignment.Center,
    ) {
      CircularProgressIndicator(color = ChampagneGold)
    }
    return
  }

  val openUpdateInBrowser: (AppUpdateInfo) -> Unit = { update ->
    val opened = AppUpdateChecker.openUpdateDownload(context, update)
    if (!opened) {
      viewModel.reportFeedback("Tidak dapat membuka browser untuk mengunduh pembaruan.", isError = true)
    }
  }

  val activeUser = currentUser
  if (activeUser == null) {
    LoginScreen(
      region = region,
      branding = branding,
      publicKas = publicKas,
      publicPengumuman = publicPengumuman,
      publicKegiatan = publicKegiatan,
      availableUpdate = availableUpdate,
      isLiveSyncActive = isLiveSyncActive,
      workspaceStatus = workspaceStatus,
      liveSyncBusy = cloudSyncBusy,
      isLoading = loginLoading,
      errorMessage = loginError,
      noticeMessage = loginNotice,
      onConnectLiveWorkspace = { viewModel.connectLiveWorkspace(context) },
      onDownloadUpdate = openUpdateInBrowser,
      onDismissUpdate = viewModel::dismissUpdateBanner,
      onLogin = { username, pass ->
        loginNotice = null
        viewModel.loginWithUsername(username, pass)
      },
      onClearError = { viewModel.clearLoginError() },
    )
  } else {
    key(activeUser.userId) {
      AuthenticatedAppShell(
        user = activeUser,
        navigationOptions = navigationOptions,
        firestoreUserRole = firestoreUserRole,
        region = region,
        branding = branding,
        alerts = alerts,
        destination = destination,
        feedback = feedback,
        availableUpdate = availableUpdate,
        onDownloadUpdate = openUpdateInBrowser,
        onDismissUpdate = viewModel::dismissUpdateBanner,
        onDismissFeedback = { viewModel.clearFeedback() },
        onNavigate = { viewModel.navigateTo(it) },
        onLogout = {
          loginNotice = null
          viewModel.logout()
        },
      ) {
        when (val dest = destination) {
          AppDestination.Dashboard -> DashboardHomeContent(
            user = activeUser,
            navigationOptions = navigationOptions,
            firestoreUserRole = firestoreUserRole,
            isLiveSyncActive = isLiveSyncActive,
            region = region,
            branding = branding,
            stats = dashboardStats,
            publicKas = publicKas,
            recentLogs = logsList,
            kasSnapshotState = kasSnapshotState,
            onOpenModule = { viewModel.navigateTo(AppDestination.Module(it)) },
            onOpenUsersSettings = { viewModel.navigateTo(AppDestination.UsersAndSettings) },
            onExportKasCsv = viewModel::buildSuperAdminKasCsvReport,
            onExportKasPdf = viewModel::buildSuperAdminKasPdfReport,
            onExportFeedback = viewModel::reportFeedback,
          )

          is AppDestination.Module -> ModuleScreen(
            module = dest.module,
            user = activeUser,
            effectiveRole = navigationOptions.effectiveRole,
            publicKas = publicKas,
            wargaList = wargaList,
            suratList = suratList,
            kasList = kasList,
            sosList = sosList,
            lingkunganList = lingkunganList,
            pengaduanList = pengaduanList,
            pollList = pollList,
            pengumumanList = pengumumanList,
            kegiatanList = kegiatanList,
            umkmList = umkmList,
            logsList = logsList,
            onSaveWarga = viewModel::saveWarga,
            onDeleteWarga = viewModel::deleteWarga,
            onSaveSurat = viewModel::saveSurat,
            onDeleteSurat = viewModel::deleteSurat,
            onSaveKas = viewModel::saveKas,
            onApproveKas = viewModel::approveOrRejectKas,
            onDeleteKas = viewModel::deleteKas,
            onSaveSos = viewModel::saveSos,
            onDeleteSos = viewModel::deleteSos,
            onSaveLingkungan = viewModel::saveLingkungan,
            onDeleteLingkungan = viewModel::deleteLingkungan,
            onSavePengaduan = viewModel::savePengaduan,
            onDeletePengaduan = viewModel::deletePengaduan,
            onSavePolling = viewModel::savePolling,
            onDeletePolling = viewModel::deletePolling,
            onCastVote = viewModel::castVote,
            onSavePengumuman = viewModel::savePengumuman,
            onSaveKegiatan = viewModel::saveKegiatan,
            onDeleteKegiatan = viewModel::deleteKegiatan,
            onSaveUmkm = viewModel::saveUmkm,
            onDeleteUmkm = viewModel::deleteUmkm,
            onBuildCsv = viewModel::buildCsvReport,
            onExportKasCsv = viewModel::buildSuperAdminKasCsvReport,
            onExportKasPdf = viewModel::buildSuperAdminKasPdfReport,
            onExportFeedback = viewModel::reportFeedback,
            onBack = { viewModel.navigateBackToDashboard() },
          )

          AppDestination.UsersAndSettings -> if (navigationOptions.showAdminManagement) {
            UsersAndSettingsScreen(
            users = usersList,
            wargaList = wargaList,
            region = region,
            branding = branding,
            publicKasEnabled = publicKasEnabled,
            pushNotifEnabled = pushNotifEnabled,
            hasNotificationPermission = hasNotifPermission,
            cloudSyncConnected = firebaseAuthUid != null,
            cloudSyncBusy = cloudSyncBusy,
            cloudSyncStatus = cloudSyncStatus,
            isLiveSyncActive = isLiveSyncActive,
            workspaceStatus = workspaceStatus,
            workspaceMembers = workspaceMembers,
            githubRepo = githubRepoSetting,
            availableUpdate = availableUpdate,
            updateCheckBusy = updateCheckBusy,
            updateStatusMessage = updateStatusMessage,
            onSaveMemberAccount = viewModel::saveMemberAccount,
            onSaveSettings = viewModel::saveSettings,
            onSaveBranding = viewModel::saveBrandingConfig,
            onResetBranding = viewModel::resetBrandingConfig,
            onSaveGithubRepo = viewModel::saveGithubRepo,
            onCheckForUpdate = { viewModel.checkForAppUpdate(manual = true) },
            onDownloadUpdate = openUpdateInBrowser,
            onBuildLocalJsonBackup = viewModel::buildLocalJsonBackup,
            onRestoreLocalJsonBackup = viewModel::restoreLocalJsonBackup,
            onBackupFeedback = viewModel::reportFeedback,
            onTogglePushNotif = viewModel::setPushNotifEnabled,
            onRequestNotifPermission = requestNotifPermission,
            onTestBackgroundNotification = viewModel::triggerBackgroundTestNotification,
            onConnectAndSyncFirestore = { viewModel.connectAndSyncFirestore(context) },
            onUpdateWorkspaceMemberRole = viewModel::updateWorkspaceMemberRole,
            onRestoreFromFirestore = { viewModel.restoreFromFirestore(context) },
            onDisconnectFirestore = { viewModel.disconnectFirestoreSync(context) },
            onBack = { viewModel.navigateBackToDashboard() },
          )
          } else {
            DashboardHomeContent(
              user = activeUser,
              navigationOptions = navigationOptions,
              firestoreUserRole = firestoreUserRole,
              isLiveSyncActive = isLiveSyncActive,
              region = region,
              branding = branding,
              stats = dashboardStats,
              publicKas = publicKas,
              recentLogs = logsList,
              kasSnapshotState = kasSnapshotState,
              onOpenModule = { viewModel.navigateTo(AppDestination.Module(it)) },
              onOpenUsersSettings = { viewModel.navigateTo(AppDestination.UsersAndSettings) },
              onExportKasCsv = viewModel::buildSuperAdminKasCsvReport,
              onExportKasPdf = viewModel::buildSuperAdminKasPdfReport,
              onExportFeedback = viewModel::reportFeedback,
            )
          }

          AppDestination.Account -> AccountScreen(
            user = activeUser,
            isLiveSyncActive = isLiveSyncActive,
            workspaceStatus = workspaceStatus,
            cloudSyncBusy = cloudSyncBusy,
            onConnectLiveWorkspace = { viewModel.connectLiveWorkspace(context) },
            availableUpdate = availableUpdate,
            updateCheckBusy = updateCheckBusy,
            updateStatusMessage = updateStatusMessage,
            onCheckForUpdate = { viewModel.checkForAppUpdate(manual = true) },
            onDownloadUpdate = openUpdateInBrowser,
            pushNotifEnabled = pushNotifEnabled,
            hasNotificationPermission = hasNotifPermission,
            onTogglePushNotif = viewModel::setPushNotifEnabled,
            onRequestNotifPermission = requestNotifPermission,
            onTestBackgroundNotification = viewModel::triggerBackgroundTestNotification,
            onUpdateSuperAdminProfile = viewModel::updateSuperAdminProfile,
            onChangePassword = { oldPass, newPass, confirmPass ->
              viewModel.changeOwnPassword(oldPass, newPass, confirmPass) {
                loginNotice = "Kata sandi berhasil diperbarui. Silakan masuk kembali dengan kata sandi baru."
              }
            },
            onBack = { viewModel.navigateBackToDashboard() },
          )
        }
      }
    }
  }
}
