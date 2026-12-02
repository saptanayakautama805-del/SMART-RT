package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppUpdateChecker
import com.example.data.AppUpdateInfo
import com.example.data.AuthCancelledException
import com.example.data.AuthSessionManager
import com.example.data.BrandingConfig
import com.example.data.CitizenRequestRemote
import com.example.data.DashboardStats
import com.example.data.FirebaseAdminSyncRepository
import com.example.data.FirebaseAuthHelper
import com.example.data.FirestoreUserRoleResult
import com.example.data.KasExportManager
import com.example.data.KasRtFirestoreRepository
import com.example.data.KasRtMapper
import com.example.data.KasSnapshotUiState
import com.example.data.KasTransaksiEntity
import com.example.data.KegiatanEntity
import com.example.data.LingkunganEntity
import com.example.data.LocalDataBackupManager
import com.example.data.LogAktivitasEntity
import com.example.data.NavigationOptions
import com.example.data.PengaduanEntity
import com.example.data.PengajuanSuratEntity
import com.example.data.PengumumanEntity
import com.example.data.PollPresentation
import com.example.data.PollingEntity
import com.example.data.PublicKasSummary
import com.example.data.RegionInfo
import com.example.data.RolePermissions
import com.example.data.RtAlertItem
import com.example.data.RtBackgroundSyncWorker
import com.example.data.RtModule
import com.example.data.SecurityUtils
import com.example.data.SmartRtDatabase
import com.example.data.SmartRtNotificationHelper
import com.example.data.SmartRtRepository
import com.example.data.SosLaporanEntity
import com.example.data.UmkmEntity
import com.example.data.UserEntity
import com.example.data.UserRole
import com.example.data.WargaEntity
import com.example.data.WorkspaceJoinStatus
import com.example.data.WorkspaceMemberRemote
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppDestination {
  data object Dashboard : AppDestination
  data class Module(val module: RtModule) : AppDestination
  data object UsersAndSettings : AppDestination
  data object Account : AppDestination
}

data class FeedbackBanner(
  val message: String,
  val isError: Boolean = false,
)

class SmartRtViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = SmartRtRepository(SmartRtDatabase.getInstance(application).dao())
  private val firebaseSyncRepository: FirebaseAdminSyncRepository? by lazy {
    if (FirebaseApp.getApps(getApplication()).isNotEmpty()) {
      FirebaseAdminSyncRepository.create(getApplication())
    } else {
      null
    }
  }
  private val kasRtFirestoreRepository: KasRtFirestoreRepository? by lazy {
    if (FirebaseApp.getApps(getApplication()).isNotEmpty()) {
      KasRtFirestoreRepository(getApplication())
    } else {
      null
    }
  }

  private var firestoreSyncJob: Job? = null
  private val liveSyncJobs = mutableListOf<Job>()
  private val hasStaffKasSynced = MutableStateFlow(false)
  private val myPendingCitizenRequests = MutableStateFlow<List<CitizenRequestRemote>>(emptyList())
  private var activeListenerUid: String? = null
  private var activeListenerOwnerId: String? = null
  private var activeListenerIsStaff: Boolean? = null
  private var pendingTargetModule: RtModule? = null

  private val _isSeedReady = MutableStateFlow(false)
  val isSeedReady: StateFlow<Boolean> = _isSeedReady.asStateFlow()

  private val _currentUser = MutableStateFlow<UserEntity?>(null)
  val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

  private val _firebaseAuthUid = MutableStateFlow<String?>(null)
  val firebaseAuthUid: StateFlow<String?> = _firebaseAuthUid.asStateFlow()

  private val _cloudSyncBusy = MutableStateFlow(false)
  val cloudSyncBusy: StateFlow<Boolean> = _cloudSyncBusy.asStateFlow()

  private val _cloudSyncStatus = MutableStateFlow<String?>(null)
  val cloudSyncStatus: StateFlow<String?> = _cloudSyncStatus.asStateFlow()

  private val _workspaceStatus = MutableStateFlow<String?>(null)
  val workspaceStatus: StateFlow<String?> = _workspaceStatus.asStateFlow()

  private val _workspaceOwnerId = MutableStateFlow<String?>(null)
  val workspaceOwnerId: StateFlow<String?> = _workspaceOwnerId.asStateFlow()

  private val _workspaceRole = MutableStateFlow<String?>(null)
  val workspaceRole: StateFlow<String?> = _workspaceRole.asStateFlow()

  private val _firestoreUserRole = MutableStateFlow<FirestoreUserRoleResult?>(null)
  val firestoreUserRole: StateFlow<FirestoreUserRoleResult?> = _firestoreUserRole.asStateFlow()

  val navigationOptions: StateFlow<NavigationOptions> = combine(
    _currentUser,
    _firestoreUserRole,
  ) { localUser, fsRole ->
    val localRole = UserRole.fromKey(localUser?.role)
    val effectiveRole = RolePermissions.resolveEffectiveRole(
      localUserRole = localRole,
      firestoreRole = fsRole?.role,
      firestoreStatus = fsRole?.status,
    )
    RolePermissions.navigationOptionsFor(effectiveRole)
  }.stateIn(
    viewModelScope,
    SharingStarted.WhileSubscribed(5000),
    RolePermissions.navigationOptionsFor(UserRole.WARGA),
  )

  private val _workspaceMembers = MutableStateFlow<List<WorkspaceMemberRemote>>(emptyList())
  val workspaceMembers: StateFlow<List<WorkspaceMemberRemote>> = _workspaceMembers.asStateFlow()

  private val _isLiveSyncActive = MutableStateFlow(false)
  val isLiveSyncActive: StateFlow<Boolean> = _isLiveSyncActive.asStateFlow()

  private val _kasSnapshotState = MutableStateFlow<KasSnapshotUiState>(KasSnapshotUiState.Idle)
  val kasSnapshotState: StateFlow<KasSnapshotUiState> = _kasSnapshotState.asStateFlow()

  private val _destination = MutableStateFlow<AppDestination>(AppDestination.Dashboard)
  val destination: StateFlow<AppDestination> = _destination.asStateFlow()

  private val _loginLoading = MutableStateFlow(false)
  val loginLoading: StateFlow<Boolean> = _loginLoading.asStateFlow()

  private val _loginError = MutableStateFlow<String?>(null)
  val loginError: StateFlow<String?> = _loginError.asStateFlow()

  private val _feedback = MutableStateFlow<FeedbackBanner?>(null)
  val feedback: StateFlow<FeedbackBanner?> = _feedback.asStateFlow()

  private val _pushNotifEnabled = MutableStateFlow(AuthSessionManager.isPushNotifEnabled(application))
  val pushNotifEnabled: StateFlow<Boolean> = _pushNotifEnabled.asStateFlow()

  private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
  val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate.asStateFlow()

  private val _updateCheckBusy = MutableStateFlow(false)
  val updateCheckBusy: StateFlow<Boolean> = _updateCheckBusy.asStateFlow()

  private val _updateStatusMessage = MutableStateFlow<String?>(null)
  val updateStatusMessage: StateFlow<String?> = _updateStatusMessage.asStateFlow()

  private var lastUpdateCheckAtMillis: Long = 0L

  val githubRepoSetting: StateFlow<String> = repository.observeGithubRepo()
    .map { saved ->
      val normalized = AppUpdateChecker.normalizeRepoSlug(saved)
      if (normalized.isNotEmpty()) {
        AuthSessionManager.setGithubRepo(getApplication(), normalized)
        normalized
      } else {
        AppUpdateChecker.resolveConfiguredRepo(getApplication())
      }
    }
    .stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      AppUpdateChecker.resolveConfiguredRepo(application),
    )

  val brandingConfig: StateFlow<BrandingConfig> = repository.observeBrandingConfig()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BrandingConfig())

  val regionInfo: StateFlow<RegionInfo> = repository.observeRegionInfo()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RegionInfo())

  val publicKasEnabled: StateFlow<Boolean> = repository.observePublicKasEnabled()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

  val publicKas: StateFlow<PublicKasSummary> = repository.observePublicKas()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PublicKasSummary())

  val dashboardStats: StateFlow<DashboardStats> = repository.observeDashboardStats()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

  val publicPengumuman: StateFlow<List<PengumumanEntity>> = repository.observePengumuman()
    .map { list ->
      list.filter { it.status.lowercase() in setOf("terbit", "aktif", "published") }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val publicKegiatan: StateFlow<List<KegiatanEntity>> = repository.observeKegiatan()
    .map { list ->
      list.filter { it.status.lowercase() !in setOf("draft", "batal", "ditolak", "nonaktif") }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val wargaList: StateFlow<List<WargaEntity>> = combine(
    _currentUser,
    navigationOptions,
    repository.observeWarga(),
  ) { user, navOpts, list ->
    if (user == null) emptyList()
    else if (navOpts.effectiveRole == UserRole.WARGA) {
      list.filter { it.wargaId == user.wargaId }
    } else list
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val suratList: StateFlow<List<PengajuanSuratEntity>> = combine(
    _currentUser,
    navigationOptions,
    repository.observePengajuanSurat(),
  ) { user, navOpts, list ->
    if (user == null) emptyList()
    else if (navOpts.effectiveRole == UserRole.WARGA) {
      list.filter { it.wargaId == user.wargaId }
    } else list
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val kasList: StateFlow<List<KasTransaksiEntity>> = combine(
    _currentUser,
    navigationOptions,
    repository.observeKas(),
  ) { user, navOpts, list ->
    if (user == null) emptyList()
    else if (navOpts.effectiveRole == UserRole.WARGA) {
      list.filter {
        it.status.equals("Disetujui", ignoreCase = true) ||
          it.status.equals("Approved", ignoreCase = true)
      }
    } else list
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val sosList: StateFlow<List<SosLaporanEntity>> = combine(
    _currentUser,
    navigationOptions,
    repository.observeSos(),
  ) { user, navOpts, list ->
    if (user == null) emptyList()
    else if (navOpts.effectiveRole == UserRole.WARGA) {
      list.filter { it.wargaId == user.wargaId }
    } else list
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val lingkunganList: StateFlow<List<LingkunganEntity>> = combine(
    _currentUser,
    navigationOptions,
    repository.observeLingkungan(),
  ) { user, navOpts, list ->
    if (user == null) emptyList()
    else if (navOpts.effectiveRole == UserRole.WARGA) {
      list.filter { it.wargaId == user.wargaId }
    } else list
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val pengaduanList: StateFlow<List<PengaduanEntity>> = combine(
    _currentUser,
    navigationOptions,
    repository.observePengaduan(),
  ) { user, navOpts, list ->
    if (user == null) emptyList()
    else if (navOpts.effectiveRole == UserRole.WARGA) {
      list.filter { it.wargaId == user.wargaId }
    } else list
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val pengumumanList: StateFlow<List<PengumumanEntity>> = combine(
    _currentUser,
    navigationOptions,
    repository.observePengumuman(),
  ) { user, navOpts, list ->
    if (user == null) emptyList()
    else if (navOpts.effectiveRole == UserRole.WARGA) {
      list.filter { it.status.lowercase() in setOf("terbit", "aktif", "published") }
    } else list
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val kegiatanList: StateFlow<List<KegiatanEntity>> = combine(
    _currentUser,
    navigationOptions,
    repository.observeKegiatan(),
  ) { user, navOpts, list ->
    if (user == null) emptyList()
    else if (navOpts.effectiveRole == UserRole.WARGA) {
      list.filter { it.status.lowercase() !in setOf("draft", "batal", "ditolak", "nonaktif") }
    } else list
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val umkmList: StateFlow<List<UmkmEntity>> = combine(
    _currentUser,
    navigationOptions,
    repository.observeUmkm(),
  ) { user, navOpts, list ->
    if (user == null) emptyList()
    else if (navOpts.effectiveRole == UserRole.WARGA) {
      list.filter { it.status.lowercase() !in setOf("draft", "batal", "ditolak", "nonaktif") }
    } else list
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val pollPresentations: StateFlow<List<PollPresentation>> = combine(
    _currentUser,
    navigationOptions,
    repository.observePolling(),
    repository.observeVotes(),
  ) { user, navOpts, polls, votes ->
    if (user == null) return@combine emptyList()
    val role = navOpts.effectiveRole
    val today = SecurityUtils.todayIso()
    polls.filter { poll ->
      role != UserRole.WARGA ||
        poll.status.lowercase() in setOf("aktif", "terbit", "published", "selesai", "closed")
    }.map { poll ->
      val opts = poll.opsiPipe.split("|").map { it.trim() }.filter { it.isNotEmpty() }
      val counts = opts.associateWith { 0 }.toMutableMap()
      var total = 0
      var hasVoted = false
      votes.forEach { vote ->
        if (vote.pollingId == poll.pollingId) {
          if (counts.containsKey(vote.pilihan)) {
            counts[vote.pilihan] = (counts[vote.pilihan] ?: 0) + 1
          }
          total++
          if (user.wargaId.isNotBlank() && vote.wargaId == user.wargaId) {
            hasVoted = true
          }
        }
      }
      val statusLower = poll.status.lowercase()
      val isOpen = (poll.tanggalMulai.isBlank() || today >= poll.tanggalMulai) &&
        (poll.tanggalSelesai.isBlank() || today <= poll.tanggalSelesai) &&
        statusLower in setOf("aktif", "terbit", "published", "")
      val revealResults = role != UserRole.WARGA || !isOpen
      PollPresentation(
        poll = poll,
        options = opts,
        counts = if (revealResults) counts else emptyMap(),
        totalVotes = if (revealResults) total else null,
        hasVoted = hasVoted,
        canVote = role == UserRole.WARGA && user.wargaId.isNotBlank(),
        isOpen = isOpen,
      )
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val logsList: StateFlow<List<LogAktivitasEntity>> = combine(
    _currentUser,
    navigationOptions,
    repository.observeLogs(),
  ) { user, navOpts, logs ->
    if (user == null) emptyList()
    else {
      val role = navOpts.effectiveRole
      if (!RolePermissions.hasPermission(role, "laporan.read")) emptyList()
      else if (role == UserRole.SUPER_ADMIN) logs
      else logs.map { it.copy(keterangan = "") }
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val usersList: StateFlow<List<UserEntity>> = combine(
    _currentUser,
    navigationOptions,
    repository.observeUsers(),
  ) { user, navOpts, users ->
    if (user != null && navOpts.effectiveRole == UserRole.SUPER_ADMIN) users
    else emptyList()
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val alerts: StateFlow<List<RtAlertItem>> = combine(
    _currentUser,
    navigationOptions,
    kasList,
    sosList,
    suratList,
    pengaduanList,
    pengumumanList,
  ) { args ->
    val user = args[0] as? UserEntity ?: return@combine emptyList()
    val navOpts = args[1] as NavigationOptions
    @Suppress("UNCHECKED_CAST")
    val kas = args[2] as List<KasTransaksiEntity>
    @Suppress("UNCHECKED_CAST")
    val sos = args[3] as List<SosLaporanEntity>
    @Suppress("UNCHECKED_CAST")
    val surat = args[4] as List<PengajuanSuratEntity>
    @Suppress("UNCHECKED_CAST")
    val aduan = args[5] as List<PengaduanEntity>
    @Suppress("UNCHECKED_CAST")
    val pengumuman = args[6] as List<PengumumanEntity>

    val role = navOpts.effectiveRole
    val items = mutableListOf<RtAlertItem>()

    val activeSos = sos.filter { it.status.lowercase() in setOf("menunggu", "pending", "diproses") }
    if (activeSos.isNotEmpty() && RolePermissions.hasPermission(role, "sos.read")) {
      items += RtAlertItem(
        id = "alert-sos",
        title = "${activeSos.size} Laporan SOS Aktif",
        message = activeSos.first().let { "${it.lokasi} · ${it.keterangan}" },
        module = RtModule.SECURITY,
        isUrgent = true,
        timestampLabel = activeSos.first().tanggal,
      )
    }

    val pendingKas = kas.filter { it.status.lowercase() in setOf("", "menunggu", "pending") }
    if (pendingKas.isNotEmpty() && RolePermissions.canApproveFinance(role)) {
      items += RtAlertItem(
        id = "alert-kas",
        title = "${pendingKas.size} Transaksi Kas Menunggu Persetujuan",
        message = "Ketuk untuk menyetujui agar masuk ke Realtime Kas RT.",
        module = RtModule.FINANCE,
        isUrgent = true,
        timestampLabel = pendingKas.first().tanggal,
      )
    }

    val pendingSurat = surat.filter { it.status.lowercase() in setOf("menunggu", "pending") }
    if (pendingSurat.isNotEmpty() && RolePermissions.hasPermission(role, "surat.read")) {
      items += RtAlertItem(
        id = "alert-surat",
        title = "${pendingSurat.size} Permohonan Surat Berstatus Menunggu",
        message = pendingSurat.first().jenisSurat,
        module = RtModule.SERVICE,
        isUrgent = false,
        timestampLabel = pendingSurat.first().tanggalPengajuan,
      )
    }

    val activeAduan = aduan.filter { it.status.lowercase() in setOf("menunggu", "pending", "diproses") }
    if (activeAduan.isNotEmpty() && RolePermissions.hasPermission(role, "pengaduan.read")) {
      items += RtAlertItem(
        id = "alert-aduan",
        title = "${activeAduan.size} Aspirasi / Aduan Aktif",
        message = activeAduan.first().judul,
        module = RtModule.COMPLAINT,
        isUrgent = false,
        timestampLabel = activeAduan.first().tanggal,
      )
    }

    pengumuman.firstOrNull {
      it.status.equals("Terbit", ignoreCase = true) || it.status.equals("Aktif", ignoreCase = true)
    }?.let { ann ->
      items += RtAlertItem(
        id = "alert-ann-${ann.pengumumanId}",
        title = ann.judul,
        message = ann.isi,
        module = RtModule.COMMUNITY,
        isUrgent = false,
        timestampLabel = ann.tanggal,
      )
    }

    items
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  init {
    viewModelScope.launch {
      repository.ensureSeeded()
      val ctx = getApplication<Application>()
      SmartRtNotificationHelper.ensureChannel(ctx)
      RtBackgroundSyncWorker.ensurePeriodicScheduled(ctx)

      // Restore previous active session cleanly (without requiring Google Sign-In)
      val savedUserId = AuthSessionManager.getLoggedInUserId(ctx)
      if (!savedUserId.isNullOrBlank()) {
        val restored = repository.restoreSessionUser(savedUserId)
        if (restored != null) {
          _currentUser.value = restored
          pendingTargetModule?.let { mod ->
            if (mod in RolePermissions.visibleModules(UserRole.fromKey(restored.role))) {
              _destination.value = AppDestination.Module(mod)
            }
            pendingTargetModule = null
          }
        } else {
          AuthSessionManager.clearSession(ctx)
        }
      }

      _isSeedReady.value = true

      // Keep active session profile, role, and status synced with Cloud Live Sync updates
      viewModelScope.launch {
        repository.observeUsers().collect { users ->
          val active = _currentUser.value ?: return@collect
          val latest = users.firstOrNull { it.userId == active.userId } ?: return@collect
          if (!latest.status.equals("aktif", ignoreCase = true)) {
            AuthSessionManager.clearSession(ctx)
            _currentUser.value = null
            _destination.value = AppDestination.Dashboard
            _loginError.value = "Akun Anda dinonaktifkan oleh Super Admin."
            return@collect
          }
          val merged = latest.copy(
            terakhirLogin = latest.terakhirLogin.ifBlank { active.terakhirLogin },
          )
          if (merged != active) {
            val identityChanged = merged.nama != active.nama ||
              merged.username != active.username ||
              merged.role != active.role
            _currentUser.value = merged
            if (identityChanged) {
              syncCurrentMemberDisplayName(merged)
            }
          }
        }
      }

      if (FirebaseApp.getApps(ctx).isNotEmpty()) {
        val fbUser = FirebaseAuthHelper.currentFirebaseUser()
          ?: FirebaseAuthHelper.attemptAutoSignIn(ctx).getOrNull()
        if (fbUser != null) {
          _firebaseAuthUid.value = fbUser.uid
          refreshUserRoleFromFirestore(fbUser.uid)
          val isSa = UserRole.fromKey(_currentUser.value?.role) == UserRole.SUPER_ADMIN
          joinAndStartLiveWorkspace(fbUser, createIfAdmin = isSa, silent = true)
        }
      } else {
        _workspaceStatus.value =
          "Mode lokal: google-services.json belum terpasang di build APK ini. Untuk Live Sync Cloud di APK GitHub, tambahkan secret GOOGLE_SERVICES_JSON_BASE64 di GitHub Actions."
      }

      // Automatically check GitHub Releases for a newer APK when repository is configured
      val repoSlug = AppUpdateChecker.resolveConfiguredRepo(ctx)
      if (repoSlug.isNotBlank()) {
        checkForAppUpdate(manual = false)
      }
    }
  }

  fun clearLoginError() {
    _loginError.value = null
  }

  fun clearFeedback() {
    _feedback.value = null
  }

  fun reportFeedback(message: String, isError: Boolean = false) {
    _feedback.value = FeedbackBanner(message = message, isError = isError)
  }

  fun handleNotificationIntentModule(moduleKey: String?) {
    val module = RtModule.fromKey(moduleKey) ?: return
    val user = _currentUser.value
    if (user != null) {
      val visible = RolePermissions.visibleModules(UserRole.fromKey(user.role))
      if (module in visible) {
        _destination.value = AppDestination.Module(module)
      }
    } else {
      pendingTargetModule = module
    }
  }

  fun loginWithUsername(username: String, password: String) {
    viewModelScope.launch {
      _loginLoading.value = true
      _loginError.value = null
      try {
        val user = repository.loginByUsername(username, password)
        AuthSessionManager.saveLoggedInUser(getApplication(), user.userId)
        _currentUser.value = user
        val target = pendingTargetModule
        pendingTargetModule = null
        _destination.value = if (target != null && target in RolePermissions.visibleModules(UserRole.fromKey(user.role))) {
          AppDestination.Module(target)
        } else {
          AppDestination.Dashboard
        }
        if (FirebaseApp.getApps(getApplication()).isNotEmpty()) {
          val fbUser = FirebaseAuthHelper.currentFirebaseUser()
          if (fbUser != null) {
            _firebaseAuthUid.value = fbUser.uid
            refreshUserRoleFromFirestore(fbUser.uid)
            joinAndStartLiveWorkspace(
              fbUser = fbUser,
              createIfAdmin = UserRole.fromKey(user.role) == UserRole.SUPER_ADMIN,
              silent = true,
            )
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _loginError.value = e.message ?: "Gagal masuk ke aplikasi."
      } finally {
        _loginLoading.value = false
      }
    }
  }

  private fun formatMemberDisplayName(user: UserEntity?): String? {
    val u = user ?: return null
    val roleLabel = UserRole.fromKey(u.role).label
    return "${u.nama} · $roleLabel".trim().take(100)
  }

  private fun syncCurrentMemberDisplayName(user: UserEntity?) {
    val uid = _firebaseAuthUid.value ?: return
    val syncRepo = firebaseSyncRepository ?: return
    val formatted = formatMemberDisplayName(user) ?: return
    viewModelScope.launch {
      syncRepo.syncWorkspaceMemberDisplayName(uid = uid, displayName = formatted)
    }
  }

  private fun cancelLiveSyncJobs() {
    liveSyncJobs.forEach { it.cancel() }
    liveSyncJobs.clear()
    hasStaffKasSynced.value = false
    myPendingCitizenRequests.value = emptyList()
    activeListenerUid = null
    activeListenerOwnerId = null
    activeListenerIsStaff = null
  }

  fun connectLiveWorkspace(activityContext: Context) {
    val syncRepo = firebaseSyncRepository ?: run {
      _feedback.value = FeedbackBanner("Firebase belum terkonfigurasi pada build APK ini.", isError = true)
      return
    }
    viewModelScope.launch {
      _cloudSyncBusy.value = true
      try {
        val existingFb = FirebaseAuthHelper.currentFirebaseUser()
        val fbUser = existingFb ?: FirebaseAuthHelper.signInWithGoogle(activityContext).getOrElse { err ->
          if (err !is AuthCancelledException) {
            _feedback.value = FeedbackBanner(err.message ?: "Gagal menghubungkan Live Sync RT.", isError = true)
          }
          return@launch
        }
        _firebaseAuthUid.value = fbUser.uid
        val isSa = UserRole.fromKey(_currentUser.value?.role) == UserRole.SUPER_ADMIN
        joinAndStartLiveWorkspace(fbUser, createIfAdmin = isSa, silent = false)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _feedback.value = FeedbackBanner(e.message ?: "Gagal mengaktifkan Live Sync RT.", isError = true)
      } finally {
        _cloudSyncBusy.value = false
      }
    }
  }

  private suspend fun joinAndStartLiveWorkspace(
    fbUser: FirebaseUser,
    createIfAdmin: Boolean,
    silent: Boolean,
  ) {
    val syncRepo = firebaseSyncRepository ?: return
    val displayName = formatMemberDisplayName(_currentUser.value)
      ?: fbUser.displayName
      ?: fbUser.email
      ?: "Warga RT 32"
    val joinResult = syncRepo.ensureWorkspaceJoinedOrOwned(
      uid = fbUser.uid,
      displayName = displayName,
      namaRt = regionInfo.value.namaRt,
      createIfMissingAsAdmin = createIfAdmin,
    )
    joinResult.onFailure { err ->
      _isLiveSyncActive.value = false
      _workspaceStatus.value = err.message ?: "Gagal terhubung ke Live Sync RT."
      if (!silent) {
        _feedback.value = FeedbackBanner(_workspaceStatus.value!!, isError = true)
      }
      return
    }

    when (val status = joinResult.getOrNull()) {
      is WorkspaceJoinStatus.NotInitializedYet, null -> {
        _isLiveSyncActive.value = false
        _workspaceOwnerId.value = null
        _workspaceRole.value = null
        _workspaceStatus.value = "Workspace Live RT 32 belum diinisialisasi Super Admin."
        if (!silent) {
          _feedback.value = FeedbackBanner(
            "Super Admin RT 32 belum mengaktifkan Live Sync RT di Cloud Firestore.",
            isError = true,
          )
        }
      }

      is WorkspaceJoinStatus.Connected -> {
        if (!status.status.equals("aktif", ignoreCase = true)) {
          _isLiveSyncActive.value = false
          _workspaceOwnerId.value = status.ownerId
          _workspaceRole.value = status.memberRole
          _workspaceStatus.value = "Akses Live Sync akun Google ini dinonaktifkan Super Admin."
          if (!silent) {
            _feedback.value = FeedbackBanner(_workspaceStatus.value!!, isError = true)
          }
          return
        }

        _workspaceOwnerId.value = status.ownerId
        val verifiedRole = refreshUserRoleFromFirestore(fbUser.uid)
        val resolvedRoleKey = verifiedRole?.role?.key ?: status.memberRole
        _workspaceRole.value = resolvedRoleKey
        _isLiveSyncActive.value = true
        val localRole = UserRole.fromKey(_currentUser.value?.role)
        val effectiveRole = verifiedRole?.let {
          RolePermissions.resolveEffectiveRole(
            localUserRole = localRole,
            firestoreRole = it.role,
            firestoreStatus = it.status,
          )
        } ?: UserRole.fromKey(resolvedRoleKey)
        val roleLabel = UserRole.fromKey(resolvedRoleKey).label
        _workspaceStatus.value = if (localRole != UserRole.WARGA && effectiveRole == UserRole.WARGA) {
          "Live Sync RT Aktif (Peran Cloud: Warga) · Minta Super Admin memilih peran ${localRole.label} di Kelola Akun -> Perangkat Google Terhubung."
        } else {
          "Live Sync RT Aktif · Peran Cloud: $roleLabel"
        }

        if (status.ownerId == fbUser.uid && createIfAdmin) {
          if (status.justCreated) {
            publishWorkspaceChangesInternal()
          } else {
            val requiredNewSections = listOf("demografi", "service", "security", "complaints", "votes", "accounts")
            val existingSections = syncRepo.fetchLiveSectionsOnce(requiredNewSections)
              .getOrDefault(emptyList())
              .map { it.sectionId }
              .toSet()
            val missingSections = requiredNewSections.filter { it !in existingSections }.toSet()
            if (missingSections.isNotEmpty()) {
              publishWorkspaceChangesInternal(
                onlyLiveSections = missingSections,
                onlyStaffBundles = emptySet(),
              )
            }
          }
        }
        startLiveWorkspaceListeners(
          uid = fbUser.uid,
          ownerId = status.ownerId,
          memberRole = resolvedRoleKey,
        )
        if (!silent) {
          _feedback.value = FeedbackBanner(
            "Live Sync RT aktif ($roleLabel). Semua pembaruan data RT otomatis sinkron!",
            isError = false,
          )
        }
      }
    }
  }

  suspend fun refreshUserRoleFromFirestore(uid: String): FirestoreUserRoleResult? {
    val syncRepo = firebaseSyncRepository ?: return null
    if (uid.isBlank()) return null
    val roleResult = syncRepo.checkUserRoleFromFirestore(uid).getOrNull() ?: return null
    applyResolvedFirestoreRole(roleResult)
    return roleResult
  }

  private fun applyResolvedFirestoreRole(roleResult: FirestoreUserRoleResult) {
    _firestoreUserRole.value = roleResult
    _workspaceRole.value = roleResult.role.key
    val localRole = UserRole.fromKey(_currentUser.value?.role)
    val effectiveRole = RolePermissions.resolveEffectiveRole(
      localUserRole = localRole,
      firestoreRole = roleResult.role,
      firestoreStatus = roleResult.status,
    )
    if (_isLiveSyncActive.value) {
      val roleLabel = roleResult.role.label
      _workspaceStatus.value = if (localRole != UserRole.WARGA && effectiveRole == UserRole.WARGA) {
        "Live Sync RT Aktif (Peran Cloud: Warga) · Minta Super Admin memilih peran ${localRole.label} di Kelola Akun -> Perangkat Google Terhubung."
      } else {
        "Live Sync RT Aktif · Peran Cloud: $roleLabel"
      }
    }
    val options = RolePermissions.navigationOptionsFor(effectiveRole)
    when (val currentDest = _destination.value) {
      AppDestination.UsersAndSettings -> {
        if (!options.showAdminManagement) {
          _destination.value = AppDestination.Dashboard
        }
      }
      is AppDestination.Module -> {
        if (currentDest.module !in options.visibleModules) {
          _destination.value = AppDestination.Dashboard
        }
      }
      else -> Unit
    }
  }

  private fun startLiveWorkspaceListeners(
    uid: String,
    ownerId: String,
    memberRole: String,
  ) {
    val syncRepo = firebaseSyncRepository ?: return
    cancelLiveSyncJobs()

    val isStaffOrOwner = ownerId == uid || memberRole in setOf(
      "super_admin", "ketua_rt", "sekretaris", "bendahara", "pengurus",
    )
    activeListenerUid = uid
    activeListenerOwnerId = ownerId
    activeListenerIsStaff = isStaffOrOwner

    liveSyncJobs += viewModelScope.launch {
      syncRepo.observeUserRoleFromFirestore(uid)
        .catch { err ->
          if (err is CancellationException) throw err
        }
        .collect { roleResult ->
          applyResolvedFirestoreRole(roleResult)
          val nextIsStaff = ownerId == uid || roleResult.role.key in setOf(
            "super_admin", "ketua_rt", "sekretaris", "bendahara", "pengurus",
          )
          if (activeListenerUid == uid && activeListenerOwnerId == ownerId && activeListenerIsStaff != nextIsStaff) {
            startLiveWorkspaceListeners(
              uid = uid,
              ownerId = ownerId,
              memberRole = roleResult.role.key,
            )
          }
        }
    }

    val kasRepo = kasRtFirestoreRepository
    if (kasRepo != null) {
      _kasSnapshotState.value = KasSnapshotUiState.Loading
      liveSyncJobs += viewModelScope.launch {
        combine(
          kasRepo.observeLiveKasSnapshot(publicKasEnabled = true),
          publicKasEnabled,
        ) { snapshot, isPublic -> snapshot to isPublic }
          .catch { err ->
            if (err is CancellationException) throw err
            val msg = err.message ?: "Sinkronisasi Kas RT terhenti"
            _kasSnapshotState.value = KasSnapshotUiState.Error(msg)
            _workspaceStatus.value = msg
          }
          .collect { (snapshot, isPublic) ->
            if (snapshot != null) {
              val syncedSummary = KasRtMapper.buildPublicKasSummary(
                allKas = snapshot.transactions,
                isPublic = isPublic,
              )
              _kasSnapshotState.value = KasSnapshotUiState.Ready(
                snapshot.copy(summary = syncedSummary),
              )
              if (!isStaffOrOwner || !hasStaffKasSynced.value) {
                repository.applyLiveKasTransactions(snapshot.transactions)
              }
            }
          }
      }
    }

    val baseLiveSections = listOf("settings", "community", "democracy", "umkm", "lingkungan")
    val liveSectionIds = if (isStaffOrOwner) {
      baseLiveSections
    } else {
      baseLiveSections + listOf("demografi", "service", "security", "complaints", "votes", "accounts")
    }
    liveSectionIds.forEach { sectionId ->
      liveSyncJobs += viewModelScope.launch {
        syncRepo.observeLiveSection(sectionId)
          .catch { err ->
            if (err is CancellationException) throw err
            _workspaceStatus.value = err.message ?: "Sinkronisasi $sectionId terhenti"
          }
          .collect { section ->
            if (section != null) {
              repository.applyLiveWorkspaceSection(section)
              val matchingRequestType = when (section.sectionId) {
                "demografi" -> "self_profile"
                "service" -> "surat"
                "security" -> "sos"
                "complaints" -> "pengaduan"
                "votes" -> "vote"
                "lingkungan" -> "lingkungan"
                else -> null
              }
              if (!isStaffOrOwner && matchingRequestType != null) {
                myPendingCitizenRequests.value
                  .filter { it.requestType == matchingRequestType }
                  .forEach { req -> repository.reapplyPendingCitizenRequestIfMissing(req) }
              }
              if (section.sectionId == "settings") {
                val repoSlug = section.items
                  .firstOrNull { it["kunci"] == "GITHUB_REPO" }
                  ?.get("nilai")
                  ?.toString()
                  .orEmpty()
                val normalized = AppUpdateChecker.normalizeRepoSlug(repoSlug)
                val previous = AuthSessionManager.getGithubRepo(getApplication())
                if (normalized.isNotBlank() && normalized != previous) {
                  AuthSessionManager.setGithubRepo(getApplication(), normalized)
                  checkForAppUpdate(manual = false)
                }
              }
            }
          }
      }
    }

    if (isStaffOrOwner) {
      if (kasRepo != null) {
        liveSyncJobs += viewModelScope.launch {
          kasRepo.observeStaffKasTransactions()
            .catch { err ->
              if (err is CancellationException) throw err
              _workspaceStatus.value = err.message ?: "Sinkronisasi staf kas_all terhenti"
            }
            .collect { staffKas ->
              if (staffKas != null) {
                hasStaffKasSynced.value = true
                repository.applyStaffKasTransactions(staffKas)
              }
            }
        }
      }

      val staffBundles = listOf("warga", "service", "security", "complaints", "votes", "members_auth", "logs")
      staffBundles.forEach { bundleId ->
        liveSyncJobs += viewModelScope.launch {
          syncRepo.observeStaffBundle(bundleId)
            .catch { err ->
              if (err is CancellationException) throw err
              _workspaceStatus.value = err.message ?: "Sinkronisasi staf $bundleId terhenti"
            }
            .collect { bundle ->
              if (bundle != null) {
                repository.applyStaffWorkspaceBundle(bundle)
              }
            }
        }
      }

      liveSyncJobs += viewModelScope.launch {
        syncRepo.observeOwnerCitizenRequests(ownerId)
          .catch { err ->
            if (err is CancellationException) throw err
          }
          .collect { requests ->
            val pending = requests.filter { it.status.equals("pending", ignoreCase = true) }
            if (pending.isNotEmpty()) {
              var appliedAny = false
              pending.forEach { req ->
                if (repository.applyIncomingCitizenRequest(req)) {
                  appliedAny = true
                }
                syncRepo.markCitizenRequestProcessed(req.requestId)
              }
              if (appliedAny) {
                publishWorkspaceChangesInternal(
                  onlyLiveSections = setOf("demografi", "service", "security", "complaints", "votes", "lingkungan"),
                  onlyStaffBundles = setOf("warga", "service", "security", "complaints", "votes", "logs"),
                )
              }
            }
          }
      }
    }

    liveSyncJobs += viewModelScope.launch {
      syncRepo.observeMyCitizenRequests(uid)
        .catch { err ->
          if (err is CancellationException) throw err
        }
        .collect { myRequests ->
          myPendingCitizenRequests.value = myRequests.filter { it.status.equals("pending", ignoreCase = true) }
          myRequests.forEach { req ->
            if (req.status.equals("pending", ignoreCase = true)) {
              repository.reapplyPendingCitizenRequestIfMissing(req)
            }
            if (req.recordStatus.isNotBlank() || req.staffNote.isNotBlank()) {
              repository.applyIncomingCitizenRequestResolution(req)
            }
          }
        }
    }

    if (ownerId == uid) {
      liveSyncJobs += viewModelScope.launch {
        syncRepo.observeWorkspaceMembers(ownerId)
          .catch { err ->
            if (err is CancellationException) throw err
          }
          .collect { members ->
            _workspaceMembers.value = members
          }
      }
    }
  }

  private fun canPublishToWorkspace(): Boolean {
    val uid = _firebaseAuthUid.value ?: return false
    val ownerId = _workspaceOwnerId.value ?: return false
    if (ownerId == uid) return true
    return _workspaceRole.value in setOf("super_admin", "ketua_rt", "sekretaris", "bendahara", "pengurus")
  }

  private fun triggerWorkspacePublish(
    onlyLiveSections: Set<String>? = null,
    onlyStaffBundles: Set<String>? = null,
  ) {
    if (!canPublishToWorkspace()) {
      val actorRole = UserRole.fromKey(_currentUser.value?.role)
      if (firebaseSyncRepository != null && actorRole != UserRole.WARGA) {
        _workspaceStatus.value =
          "Perubahan tersimpan lokal. Hubungkan Firebase Auth (Google) & pastikan peran staf aktif agar langsung sinkron ke semua warga."
      }
      return
    }
    viewModelScope.launch {
      publishWorkspaceChangesInternal(
        onlyLiveSections = onlyLiveSections,
        onlyStaffBundles = onlyStaffBundles,
      )
    }
  }

  private suspend fun publishWorkspaceChangesInternal(
    onlyLiveSections: Set<String>? = null,
    onlyStaffBundles: Set<String>? = null,
  ) {
    val uid = _firebaseAuthUid.value ?: return
    val ownerId = _workspaceOwnerId.value ?: return
    val syncRepo = firebaseSyncRepository ?: return
    if (ownerId != uid && _workspaceRole.value !in setOf(
        "super_admin", "ketua_rt", "sekretaris", "bendahara", "pengurus",
      )
    ) {
      return
    }
    val actorName = _currentUser.value?.nama ?: "Pengurus RT 32"
    var firstError: Throwable? = null
    val kasRepo = kasRtFirestoreRepository
    val shouldPublishLiveKas = onlyLiveSections == null || KasRtFirestoreRepository.LIVE_KAS_SECTION_ID in onlyLiveSections
    val shouldPublishStaffKas = onlyStaffBundles == null || KasRtFirestoreRepository.STAFF_KAS_BUNDLE_ID in onlyStaffBundles
    val allKasSnapshot = if (kasRepo != null && (shouldPublishLiveKas || shouldPublishStaffKas)) {
      repository.getKasSnapshot()
    } else {
      emptyList()
    }

    if (kasRepo != null && shouldPublishLiveKas) {
      kasRepo.publishLiveKasSnapshot(
        ownerId = ownerId,
        updatedByUid = uid,
        updatedByName = actorName,
        allTransactions = allKasSnapshot,
      ).onFailure { err ->
        if (firstError == null) firstError = err
      }
    }

    val livePayloads = repository.buildLiveWorkspacePayloads()
    livePayloads.forEach { (sectionId, pair) ->
      val skipGenericKas = kasRepo != null && sectionId == KasRtFirestoreRepository.LIVE_KAS_SECTION_ID
      if (!skipGenericKas && (onlyLiveSections == null || sectionId in onlyLiveSections)) {
        syncRepo.publishLiveSection(
          ownerId = ownerId,
          updatedByUid = uid,
          updatedByName = actorName,
          sectionId = sectionId,
          items = pair.first,
          meta = pair.second,
        ).onFailure { err ->
          if (firstError == null) firstError = err
        }
      }
    }

    if (kasRepo != null && shouldPublishStaffKas) {
      kasRepo.publishStaffKasTransactions(
        ownerId = ownerId,
        updatedByUid = uid,
        allTransactions = allKasSnapshot,
      ).onFailure { err ->
        if (firstError == null) firstError = err
      }
    }

    val staffBundles = repository.buildStaffWorkspaceBundles()
    staffBundles.forEach { (bundleId, items) ->
      val skipGenericKasAll = kasRepo != null && bundleId == KasRtFirestoreRepository.STAFF_KAS_BUNDLE_ID
      if (!skipGenericKasAll && (onlyStaffBundles == null || bundleId in onlyStaffBundles)) {
        syncRepo.publishStaffBundle(
          ownerId = ownerId,
          updatedByUid = uid,
          bundleId = bundleId,
          items = items,
        ).onFailure { err ->
          if (firstError == null) firstError = err
        }
      }
    }
    val err = firstError
    if (err != null) {
      val msg = "Gagal sinkron ke Cloud Live RT: ${err.localizedMessage ?: "Periksa koneksi atau izin peran Cloud."}"
      _workspaceStatus.value = msg
      _feedback.value = FeedbackBanner(message = msg, isError = true)
    } else {
      _workspaceStatus.value = "Data terbaru telah dipublikasikan ke Live Sync RT."
    }
  }

  private suspend fun submitCitizenMutationRequest(
    requestType: String,
    recordId: String,
    payload: Map<String, Any?>,
  ) {
    val uid = _firebaseAuthUid.value
    val ownerId = _workspaceOwnerId.value
    val syncRepo = firebaseSyncRepository
    if (uid.isNullOrBlank() || ownerId.isNullOrBlank() || syncRepo == null) {
      if (syncRepo != null) {
        _workspaceStatus.value =
          "Tersimpan lokal. Aktifkan Live Sync RT (Google) di Akun Saya agar pengajuan langsung terkirim ke pengurus."
      }
      return
    }
    syncRepo.submitCitizenRequest(
      ownerId = ownerId,
      uid = uid,
      requestId = SecurityUtils.generateId("REQ"),
      requestType = requestType,
      recordId = recordId,
      payload = payload,
    ).onFailure { err ->
      val msg = "Tersimpan lokal, gagal mengirim ke Cloud Live RT: ${err.localizedMessage ?: "Periksa koneksi internet."}"
      _workspaceStatus.value = msg
      _feedback.value = FeedbackBanner(message = msg, isError = true)
    }
  }

  fun updateWorkspaceMemberRole(memberUid: String, newRole: String, newStatus: String) {
    val actor = _currentUser.value ?: return
    if (UserRole.fromKey(actor.role) != UserRole.SUPER_ADMIN) {
      reportFeedback("Hanya Super Admin yang dapat mengubah peran Cloud Sync.", isError = true)
      return
    }
    val syncRepo = firebaseSyncRepository ?: return
    viewModelScope.launch {
      syncRepo.updateWorkspaceMemberRole(memberUid, newRole, newStatus)
        .onSuccess {
          val roleLabel = UserRole.fromKey(newRole).label
          reportFeedback("Peran Cloud Sync anggota diperbarui menjadi $roleLabel ($newStatus).")
        }
        .onFailure { err ->
          reportFeedback(err.message ?: "Gagal mengubah peran anggota Cloud.", isError = true)
        }
    }
  }

  fun connectAndSyncFirestore(activityContext: Context) {
    val actor = _currentUser.value ?: return
    if (UserRole.fromKey(actor.role) != UserRole.SUPER_ADMIN) {
      _feedback.value = FeedbackBanner("Sinkronisasi Cloud Firestore hanya tersedia untuk Super Admin.", isError = true)
      return
    }
    val syncRepo = firebaseSyncRepository ?: run {
      _feedback.value = FeedbackBanner("Firebase belum terkonfigurasi pada project ini.", isError = true)
      return
    }

    viewModelScope.launch {
      _cloudSyncBusy.value = true
      try {
        val existingFb = FirebaseAuthHelper.currentFirebaseUser()
        val fbUser = existingFb ?: FirebaseAuthHelper.signInWithGoogle(activityContext).getOrElse { err ->
          if (err !is AuthCancelledException) {
            _feedback.value = FeedbackBanner(err.message ?: "Gagal menghubungkan Cloud Firestore.", isError = true)
          }
          return@launch
        }

        _firebaseAuthUid.value = fbUser.uid
        syncRepo.upsertAdminProfile(fbUser.uid, fbUser.email.orEmpty(), actor.nama).getOrThrow()

        val snapshot = repository.buildWorkspaceSnapshot()
        val count = syncRepo.syncFullWorkspace(fbUser.uid, snapshot).getOrThrow()
        _cloudSyncStatus.value = "Tersinkron ke Firestore (${SecurityUtils.nowDateTime()}) · $count dokumen"
        startMemberListener(fbUser.uid)
        joinAndStartLiveWorkspace(fbUser, createIfAdmin = true, silent = true)
        publishWorkspaceChangesInternal()
        _feedback.value = FeedbackBanner("Live Sync RT aktif & $count dokumen berhasil disinkronkan ke Firestore.", isError = false)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _feedback.value = FeedbackBanner(e.message ?: "Gagal menyinkronkan data ke Firestore.", isError = true)
      } finally {
        _cloudSyncBusy.value = false
      }
    }
  }

  fun restoreFromFirestore(activityContext: Context) {
    val actor = _currentUser.value ?: return
    if (UserRole.fromKey(actor.role) != UserRole.SUPER_ADMIN) return
    val syncRepo = firebaseSyncRepository ?: return

    viewModelScope.launch {
      _cloudSyncBusy.value = true
      try {
        val existingFb = FirebaseAuthHelper.currentFirebaseUser()
        val fbUser = existingFb ?: FirebaseAuthHelper.signInWithGoogle(activityContext).getOrElse { err ->
          if (err !is AuthCancelledException) {
            _feedback.value = FeedbackBanner(err.message ?: "Gagal menghubungkan Cloud Firestore.", isError = true)
          }
          return@launch
        }
        _firebaseAuthUid.value = fbUser.uid
        val restored = syncRepo.restoreWorkspace(fbUser.uid).getOrThrow()
        repository.applyRestoredWorkspace(actor, restored)
        _cloudSyncStatus.value = "Dipulihkan dari Firestore (${SecurityUtils.nowDateTime()})"
        joinAndStartLiveWorkspace(fbUser, createIfAdmin = true, silent = true)
        _feedback.value = FeedbackBanner(
          "Berhasil memulihkan ${restored.warga.size} data warga & ${restored.kas.size} transaksi kas dari Firestore.",
          isError = false,
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _feedback.value = FeedbackBanner(e.message ?: "Gagal memulihkan data dari Firestore.", isError = true)
      } finally {
        _cloudSyncBusy.value = false
      }
    }
  }

  fun disconnectFirestoreSync(activityContext: Context) {
    firestoreSyncJob?.cancel()
    firestoreSyncJob = null
    cancelLiveSyncJobs()
    viewModelScope.launch {
      if (FirebaseApp.getApps(activityContext).isNotEmpty()) {
        FirebaseAuthHelper.signOut(activityContext)
      }
      _firebaseAuthUid.value = null
      _workspaceOwnerId.value = null
      _workspaceRole.value = null
      _firestoreUserRole.value = null
      _workspaceMembers.value = emptyList()
      _isLiveSyncActive.value = false
      _kasSnapshotState.value = KasSnapshotUiState.Idle
      _workspaceStatus.value = "Live Sync RT diputus."
      _cloudSyncStatus.value = "Koneksi Cloud Firestore diputus (mode lokal tetap aktif)."
      _feedback.value = FeedbackBanner("Koneksi Cloud Firestore diputus.", isError = false)
    }
  }

  private fun startMemberListener(uid: String) {
    val syncRepo = firebaseSyncRepository ?: return
    firestoreSyncJob?.cancel()
    firestoreSyncJob = viewModelScope.launch {
      syncRepo.observeMemberAccounts(uid)
        .catch { err ->
          _cloudSyncStatus.value = err.message
        }
        .collect { remoteList ->
          if (remoteList.isNotEmpty()) {
            repository.mergeRemoteMemberAccounts(remoteList)
          }
        }
    }
  }

  fun setPushNotifEnabled(enabled: Boolean) {
    AuthSessionManager.setPushNotifEnabled(getApplication(), enabled)
    _pushNotifEnabled.value = enabled
    if (enabled) {
      RtBackgroundSyncWorker.ensurePeriodicScheduled(getApplication())
      _feedback.value = FeedbackBanner("Notifikasi latar belakang diaktifkan saat aplikasi ditutup/tidak aktif.", isError = false)
    } else {
      _feedback.value = FeedbackBanner("Notifikasi latar belakang dinonaktifkan.", isError = false)
    }
  }

  fun triggerBackgroundTestNotification() {
    val ctx = getApplication<Application>()
    if (!SmartRtNotificationHelper.hasNotificationPermission(ctx)) {
      _feedback.value = FeedbackBanner("Izinkan notifikasi Android terlebih dahulu agar notifikasi dapat tampil.", isError = true)
      return
    }
    RtBackgroundSyncWorker.scheduleDelayedBackgroundCheck(ctx, delaySeconds = 5L, forceTest = true)
    _feedback.value = FeedbackBanner(
      "Notifikasi latar belakang dijadwalkan 5 detik lagi. Coba tutup/minimize aplikasi sekarang untuk melihat notifikasi.",
      isError = false,
    )
  }

  fun logout() {
    val actor = _currentUser.value
    firestoreSyncJob?.cancel()
    firestoreSyncJob = null
    viewModelScope.launch {
      if (actor != null) {
        repository.logActivity(actor, "Logout", "Pengguna keluar dari aplikasi")
      }
      AuthSessionManager.clearSession(getApplication())
      _currentUser.value = null
      _destination.value = AppDestination.Dashboard
      _loginError.value = null
      _feedback.value = null
    }
  }

  fun navigateTo(dest: AppDestination) {
    val options = navigationOptions.value
    when (dest) {
      AppDestination.UsersAndSettings -> {
        if (!options.showAdminManagement) {
          _feedback.value = FeedbackBanner("Menu ini hanya tersedia untuk peran Admin.", isError = true)
          return
        }
      }
      is AppDestination.Module -> {
        if (dest.module !in options.visibleModules) {
          _feedback.value = FeedbackBanner("Modul tidak tersedia untuk peran Anda saat ini.", isError = true)
          return
        }
      }
      else -> Unit
    }
    _destination.value = dest
  }

  fun navigateBackToDashboard() {
    _destination.value = AppDestination.Dashboard
  }

  private fun runAction(successMessage: String? = null, block: suspend (UserEntity) -> Unit) {
    val actor = _currentUser.value ?: return
    viewModelScope.launch {
      try {
        block(actor)
        if (successMessage != null) {
          _feedback.value = FeedbackBanner(successMessage, isError = false)
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _feedback.value = FeedbackBanner(e.message ?: "Terjadi kesalahan.", isError = true)
      }
    }
  }

  fun changeOwnPassword(oldPass: String, newPass: String, confirmPass: String, onSuccessReauth: () -> Unit) {
    val actor = _currentUser.value ?: return
    if (newPass != confirmPass) {
      _feedback.value = FeedbackBanner("Konfirmasi kata sandi baru tidak cocok.", isError = true)
      return
    }
    viewModelScope.launch {
      try {
        repository.changeOwnPassword(actor.userId, oldPass, newPass)
        AuthSessionManager.clearSession(getApplication())
        firestoreSyncJob?.cancel()
        firestoreSyncJob = null
        _currentUser.value = null
        _destination.value = AppDestination.Dashboard
        _loginError.value = null
        onSuccessReauth()
      } catch (e: Exception) {
        _feedback.value = FeedbackBanner(e.message ?: "Gagal memperbarui kata sandi.", isError = true)
      }
    }
  }

  fun updateSuperAdminProfile(newUsername: String, nama: String, noHp: String) {
    runAction("Profil & Username Super Admin berhasil diperbarui.") { actor ->
      val updated = repository.updateSuperAdminUsernameAndProfile(actor, newUsername, nama, noHp)
      _currentUser.value = updated
      val uid = _firebaseAuthUid.value
      val syncRepo = firebaseSyncRepository
      if (!uid.isNullOrBlank() && syncRepo != null) {
        val fbUser = FirebaseAuthHelper.currentFirebaseUser()
        syncRepo.upsertAdminProfile(uid, fbUser?.email.orEmpty(), updated.nama)
        formatMemberDisplayName(updated)?.let { formatted ->
          syncRepo.syncWorkspaceMemberDisplayName(uid = uid, displayName = formatted)
        }
      }
      triggerWorkspacePublish(onlyLiveSections = emptySet(), onlyStaffBundles = setOf("logs"))
    }
  }

  fun saveMemberAccount(
    existingUserId: String?,
    username: String,
    nama: String,
    noHp: String,
    wargaId: String,
    role: UserRole,
    status: String,
    password: String,
    onDone: () -> Unit,
  ) {
    runAction(if (existingUserId.isNullOrBlank()) "Akun baru berhasil dibuat." else "Akun berhasil diperbarui.") { actor ->
      val savedEntity = repository.saveMemberAccount(
        actor = actor,
        existingUserId = existingUserId,
        username = username,
        nama = nama,
        noHp = noHp,
        wargaId = wargaId,
        role = role,
        status = status,
        rawPassword = password,
      )
      val uid = _firebaseAuthUid.value
      if (uid != null && firebaseSyncRepository != null) {
        val syncResult = firebaseSyncRepository!!.syncMemberAccount(uid, savedEntity)
        if (syncResult.isFailure) {
          throw IllegalStateException(
            syncResult.exceptionOrNull()?.message ?: "Akun tersimpan lokal, tetapi gagal sinkron ke Firestore.",
          )
        }
      }
      triggerWorkspacePublish(onlyLiveSections = setOf("accounts"), onlyStaffBundles = setOf("members_auth", "logs"))
      onDone()
    }
  }

  fun saveSettings(
    publicKas: Boolean,
    namaRt: String,
    kelurahan: String,
    kota: String,
  ) {
    runAction("Pengaturan wilayah & publikasi Realtime Kas RT berhasil disimpan.") { actor ->
      repository.saveSettings(actor, publicKas, namaRt, kelurahan, kota)
      triggerWorkspacePublish(onlyLiveSections = setOf("settings"), onlyStaffBundles = setOf("logs"))
    }
  }

  fun saveBrandingConfig(branding: BrandingConfig) {
    runAction("Seluruh teks & identitas aplikasi berhasil diperbarui.") { actor ->
      repository.saveBrandingConfig(actor, branding)
      triggerWorkspacePublish(onlyLiveSections = setOf("settings"), onlyStaffBundles = setOf("logs"))
    }
  }

  fun resetBrandingConfig() {
    runAction("Teks aplikasi dikembalikan ke setelan awal RT 32 RW 07.") { actor ->
      repository.resetBrandingConfig(actor)
      triggerWorkspacePublish(onlyLiveSections = setOf("settings"), onlyStaffBundles = setOf("logs"))
    }
  }

  fun saveGithubRepo(rawRepo: String) {
    val trimmed = rawRepo.trim()
    val normalized = AppUpdateChecker.normalizeRepoSlug(trimmed)
    if (trimmed.isNotEmpty() && normalized.isEmpty()) {
      reportFeedback("Format repo tidak valid. Gunakan owner/nama-repo atau tautan GitHub.", isError = true)
      return
    }
    runAction(
      if (normalized.isNotEmpty()) {
        "Repo update GitHub ($normalized) disimpan."
      } else {
        "Repo update dikembalikan ke setelan otomatis build GitHub."
      },
    ) { actor ->
      repository.saveGithubRepo(actor, normalized)
      AuthSessionManager.setGithubRepo(getApplication(), normalized)
      triggerWorkspacePublish(onlyLiveSections = setOf("settings"), onlyStaffBundles = setOf("logs"))
      checkForAppUpdate(manual = true)
    }
  }

  fun checkForAppUpdateIfStale(minIntervalMillis: Long = 5 * 60_000L) {
    if (_updateCheckBusy.value) return
    val now = System.currentTimeMillis()
    if (now - lastUpdateCheckAtMillis >= minIntervalMillis) {
      checkForAppUpdate(manual = false)
    }
  }

  fun checkForAppUpdate(manual: Boolean = false) {
    viewModelScope.launch {
      val ctx = getApplication<Application>()
      val repoSlug = githubRepoSetting.value.ifBlank { AppUpdateChecker.resolveConfiguredRepo(ctx) }
      if (repoSlug.isBlank()) {
        if (manual) {
          _updateStatusMessage.value = "Isi nama repositori GitHub (owner/repo) atau build APK melalui GitHub Actions terlebih dahulu."
          reportFeedback(_updateStatusMessage.value!!, isError = true)
        }
        return@launch
      }
      lastUpdateCheckAtMillis = System.currentTimeMillis()
      _updateCheckBusy.value = true
      if (manual) {
        _updateStatusMessage.value = "Memeriksa rilis terbaru di GitHub ($repoSlug)..."
      }
      val result = AppUpdateChecker.checkForUpdate(ctx, repoSlug)
      _updateCheckBusy.value = false
      result.onSuccess { info ->
        _availableUpdate.value = info
        if (info != null) {
          _updateStatusMessage.value =
            "Pembaruan tersedia: v${info.latestVersionName} (Build ${info.latestVersionCode})."
          if (manual) {
            reportFeedback("Versi baru v${info.latestVersionName} tersedia untuk diunduh.")
          }
        } else {
          _updateStatusMessage.value =
            "Aplikasi sudah versi terbaru (v${BuildConfig.VERSION_NAME}, Build ${BuildConfig.VERSION_CODE})."
          if (manual) {
            reportFeedback(_updateStatusMessage.value!!)
          }
        }
      }.onFailure { err ->
        if (manual) {
          val msg = "Gagal mengecek update GitHub: ${err.localizedMessage ?: "Periksa koneksi internet."}"
          _updateStatusMessage.value = msg
          reportFeedback(msg, isError = true)
        }
      }
    }
  }

  fun dismissUpdateBanner() {
    _availableUpdate.value = null
  }

  // Module Actions
  fun saveWarga(item: WargaEntity, isNew: Boolean, onDone: () -> Unit) {
    runAction(if (isNew) "Data warga ditambahkan." else "Data warga diperbarui.") { actor ->
      val saved = repository.saveWarga(actor, item, isNew)
      if (UserRole.fromKey(actor.role) == UserRole.WARGA) {
        submitCitizenMutationRequest(
          requestType = "self_profile",
          recordId = saved.wargaId,
          payload = mapOf(
            "wargaId" to saved.wargaId,
            "noHp" to saved.noHp,
            "alamat" to saved.alamat,
          ),
        )
      } else {
        triggerWorkspacePublish(onlyLiveSections = setOf("demografi"), onlyStaffBundles = setOf("warga", "logs"))
      }
      onDone()
    }
  }

  fun deleteWarga(wargaId: String) {
    runAction("Data warga dihapus.") { actor ->
      repository.deleteWarga(actor, wargaId)
      triggerWorkspacePublish(onlyLiveSections = setOf("demografi"), onlyStaffBundles = setOf("warga", "logs"))
    }
  }

  fun saveSurat(item: PengajuanSuratEntity, isNew: Boolean, onDone: () -> Unit) {
    runAction(if (isNew) "Pengajuan surat dikirim." else "Pengajuan surat diperbarui.") { actor ->
      val saved = repository.savePengajuanSurat(actor, item, isNew)
      if (UserRole.fromKey(actor.role) == UserRole.WARGA) {
        submitCitizenMutationRequest(
          requestType = "surat",
          recordId = saved.pengajuanId,
          payload = mapOf(
            "pengajuanId" to saved.pengajuanId,
            "wargaId" to saved.wargaId,
            "jenisSurat" to saved.jenisSurat,
            "keperluan" to saved.keperluan,
            "catatanPengurus" to saved.catatanPengurus,
            "tanggalPengajuan" to saved.tanggalPengajuan,
          ),
        )
      } else {
        val ownerId = _workspaceOwnerId.value
        if (!ownerId.isNullOrBlank()) {
          firebaseSyncRepository?.updateCitizenRequestResolution(
            ownerId = ownerId,
            recordId = saved.pengajuanId,
            recordStatus = saved.status,
            staffNote = saved.catatanPengurus,
          )
        }
        triggerWorkspacePublish(onlyLiveSections = setOf("service"), onlyStaffBundles = setOf("service", "logs"))
      }
      onDone()
    }
  }

  fun deleteSurat(id: String) {
    runAction("Pengajuan surat dihapus.") { actor ->
      repository.deletePengajuanSurat(actor, id)
      triggerWorkspacePublish(onlyLiveSections = setOf("service"), onlyStaffBundles = setOf("service", "logs"))
    }
  }

  fun saveKas(item: KasTransaksiEntity, isNew: Boolean, onDone: () -> Unit) {
    runAction("Transaksi kas disimpan dengan status Menunggu persetujuan.") { actor ->
      val savedTx = repository.saveKas(actor, item, isNew)
      val uid = _firebaseAuthUid.value
      val ownerId = _workspaceOwnerId.value
      if (!uid.isNullOrBlank() && uid == ownerId) {
        kasRtFirestoreRepository?.upsertPersonalKasTransaction(uid, savedTx)
      }
      triggerWorkspacePublish(onlyLiveSections = setOf("kas"), onlyStaffBundles = setOf("kas_all", "logs"))
      onDone()
    }
  }

  fun approveOrRejectKas(id: String, approve: Boolean) {
    runAction(if (approve) "Transaksi disetujui dan masuk ke Realtime Kas RT." else "Transaksi ditolak.") { actor ->
      val updatedTx = repository.approveOrRejectKas(actor, id, approve)
      val uid = _firebaseAuthUid.value
      val ownerId = _workspaceOwnerId.value
      if (!uid.isNullOrBlank() && uid == ownerId) {
        kasRtFirestoreRepository?.upsertPersonalKasTransaction(uid, updatedTx)
      }
      triggerWorkspacePublish(onlyLiveSections = setOf("kas"), onlyStaffBundles = setOf("kas_all", "logs"))
    }
  }

  fun deleteKas(id: String) {
    runAction("Catatan kas berhasil dihapus.") { actor ->
      repository.deleteKas(actor, id)
      val uid = _firebaseAuthUid.value
      val ownerId = _workspaceOwnerId.value
      if (!uid.isNullOrBlank() && uid == ownerId) {
        kasRtFirestoreRepository?.deletePersonalKasTransaction(uid, id)
      }
      triggerWorkspacePublish(onlyLiveSections = setOf("kas"), onlyStaffBundles = setOf("kas_all", "logs"))
    }
  }

  fun saveSos(item: SosLaporanEntity, isNew: Boolean, onDone: () -> Unit) {
    runAction(if (isNew) "Laporan SOS dicatat." else "Laporan SOS diperbarui.") { actor ->
      val saved = repository.saveSos(actor, item, isNew)
      if (UserRole.fromKey(actor.role) == UserRole.WARGA) {
        submitCitizenMutationRequest(
          requestType = "sos",
          recordId = saved.sosId,
          payload = mapOf(
            "sosId" to saved.sosId,
            "wargaId" to saved.wargaId,
            "nama" to saved.nama,
            "noHp" to saved.noHp,
            "lokasi" to saved.lokasi,
            "keterangan" to saved.keterangan,
            "tanggal" to saved.tanggal,
          ),
        )
      } else {
        val ownerId = _workspaceOwnerId.value
        if (!ownerId.isNullOrBlank()) {
          firebaseSyncRepository?.updateCitizenRequestResolution(
            ownerId = ownerId,
            recordId = saved.sosId,
            recordStatus = saved.status,
            staffNote = "",
          )
        }
        triggerWorkspacePublish(onlyLiveSections = setOf("security"), onlyStaffBundles = setOf("security", "logs"))
      }
      onDone()
    }
  }

  fun deleteSos(id: String) {
    runAction("Laporan SOS dihapus.") { actor ->
      repository.deleteSos(actor, id)
      triggerWorkspacePublish(onlyLiveSections = setOf("security"), onlyStaffBundles = setOf("security", "logs"))
    }
  }

  fun saveLingkungan(item: LingkunganEntity, isNew: Boolean, onDone: () -> Unit) {
    runAction(if (isNew) "Laporan lingkungan dikirim." else "Laporan lingkungan diperbarui.") { actor ->
      val saved = repository.saveLingkungan(actor, item, isNew)
      if (UserRole.fromKey(actor.role) == UserRole.WARGA) {
        submitCitizenMutationRequest(
          requestType = "lingkungan",
          recordId = saved.laporanId,
          payload = mapOf(
            "laporanId" to saved.laporanId,
            "wargaId" to saved.wargaId,
            "jenisLaporan" to saved.jenisLaporan,
            "keterangan" to saved.keterangan,
            "tanggal" to saved.tanggal,
          ),
        )
      } else {
        val ownerId = _workspaceOwnerId.value
        if (!ownerId.isNullOrBlank()) {
          firebaseSyncRepository?.updateCitizenRequestResolution(
            ownerId = ownerId,
            recordId = saved.laporanId,
            recordStatus = saved.status,
            staffNote = "",
          )
        }
        triggerWorkspacePublish(onlyLiveSections = setOf("lingkungan"), onlyStaffBundles = setOf("logs"))
      }
      onDone()
    }
  }

  fun deleteLingkungan(id: String) {
    runAction("Laporan lingkungan dihapus.") { actor ->
      repository.deleteLingkungan(actor, id)
      triggerWorkspacePublish(onlyLiveSections = setOf("lingkungan"), onlyStaffBundles = setOf("logs"))
    }
  }

  fun savePengaduan(item: PengaduanEntity, isNew: Boolean, onDone: () -> Unit) {
    runAction(if (isNew) "Pengaduan dikirim." else "Pengaduan diperbarui.") { actor ->
      val saved = repository.savePengaduan(actor, item, isNew)
      if (UserRole.fromKey(actor.role) == UserRole.WARGA) {
        submitCitizenMutationRequest(
          requestType = "pengaduan",
          recordId = saved.aduanId,
          payload = mapOf(
            "aduanId" to saved.aduanId,
            "wargaId" to saved.wargaId,
            "judul" to saved.judul,
            "isi" to saved.isi,
            "tanggal" to saved.tanggal,
          ),
        )
      } else {
        val ownerId = _workspaceOwnerId.value
        if (!ownerId.isNullOrBlank()) {
          firebaseSyncRepository?.updateCitizenRequestResolution(
            ownerId = ownerId,
            recordId = saved.aduanId,
            recordStatus = saved.status,
            staffNote = saved.tanggapan,
          )
        }
        triggerWorkspacePublish(onlyLiveSections = setOf("complaints"), onlyStaffBundles = setOf("complaints", "logs"))
      }
      onDone()
    }
  }

  fun deletePengaduan(id: String) {
    runAction("Pengaduan dihapus.") { actor ->
      repository.deletePengaduan(actor, id)
      triggerWorkspacePublish(onlyLiveSections = setOf("complaints"), onlyStaffBundles = setOf("complaints", "logs"))
    }
  }

  fun savePolling(item: PollingEntity, isNew: Boolean, onDone: () -> Unit) {
    runAction(if (isNew) "Polling baru dibuat." else "Polling diperbarui.") { actor ->
      repository.savePolling(actor, item, isNew)
      triggerWorkspacePublish(onlyLiveSections = setOf("democracy"), onlyStaffBundles = setOf("logs"))
      onDone()
    }
  }

  fun deletePolling(id: String) {
    runAction("Polling dihapus.") { actor ->
      repository.deletePolling(actor, id)
      triggerWorkspacePublish(onlyLiveSections = setOf("democracy", "votes"), onlyStaffBundles = setOf("votes", "logs"))
    }
  }

  fun castVote(pollingId: String, choice: String) {
    runAction("Suara Anda berhasil dicatat.") { actor ->
      val vote = repository.castVote(actor, pollingId, choice)
      if (UserRole.fromKey(actor.role) == UserRole.WARGA) {
        submitCitizenMutationRequest(
          requestType = "vote",
          recordId = vote.voteId,
          payload = mapOf(
            "voteId" to vote.voteId,
            "pollingId" to vote.pollingId,
            "wargaId" to vote.wargaId,
            "pilihan" to vote.pilihan,
            "tanggal" to vote.tanggal,
          ),
        )
      } else {
        triggerWorkspacePublish(onlyLiveSections = setOf("votes"), onlyStaffBundles = setOf("votes", "logs"))
      }
    }
  }

  fun savePengumuman(judul: String, isi: String, status: String, onDone: () -> Unit) {
    runAction("Pengumuman berhasil disimpan.") { actor ->
      repository.savePengumuman(actor, judul, isi, status)
      triggerWorkspacePublish(onlyLiveSections = setOf("community"), onlyStaffBundles = setOf("logs"))
      onDone()
    }
  }

  fun saveKegiatan(item: KegiatanEntity, isNew: Boolean, onDone: () -> Unit) {
    runAction(if (isNew) "Kegiatan baru ditambahkan." else "Kegiatan diperbarui.") { actor ->
      repository.saveKegiatan(actor, item, isNew)
      triggerWorkspacePublish(onlyLiveSections = setOf("community"), onlyStaffBundles = setOf("logs"))
      onDone()
    }
  }

  fun deleteKegiatan(id: String) {
    runAction("Kegiatan dihapus.") { actor ->
      repository.deleteKegiatan(actor, id)
      triggerWorkspacePublish(onlyLiveSections = setOf("community"), onlyStaffBundles = setOf("logs"))
    }
  }

  fun saveUmkm(item: UmkmEntity, isNew: Boolean, onDone: () -> Unit) {
    runAction(if (isNew) "Usaha UMKM ditambahkan." else "Data UMKM diperbarui.") { actor ->
      repository.saveUmkm(actor, item, isNew)
      triggerWorkspacePublish(onlyLiveSections = setOf("umkm"), onlyStaffBundles = setOf("logs"))
      onDone()
    }
  }

  fun deleteUmkm(id: String) {
    runAction("Data UMKM dihapus.") { actor ->
      repository.deleteUmkm(actor, id)
      triggerWorkspacePublish(onlyLiveSections = setOf("umkm"), onlyStaffBundles = setOf("logs"))
    }
  }

  fun buildCsvReport(module: RtModule): String {
    val sb = StringBuilder()
    fun row(vararg cells: Any?) {
      sb.append(cells.joinToString(",") { SecurityUtils.sanitizeCsvCell(it) }).append("\n")
    }
    when (module) {
      RtModule.DEMOGRAFI -> {
        row("WargaID", "Nama", "NoHP", "Alamat", "Blok", "StatusKependudukan", "TanggalInput")
        wargaList.value.forEach { row(it.wargaId, it.nama, it.noHp, it.alamat, it.blok, it.statusKependudukan, it.tanggalInput) }
      }
      RtModule.SERVICE -> {
        row("PengajuanID", "WargaID", "JenisSurat", "Keperluan", "Status", "CatatanPengurus", "TanggalPengajuan")
        suratList.value.forEach { row(it.pengajuanId, it.wargaId, it.jenisSurat, it.keperluan, it.status, it.catatanPengurus, it.tanggalPengajuan) }
      }
      RtModule.FINANCE -> {
        row("TransaksiID", "Tanggal", "Jenis", "Kategori", "Keterangan", "KeteranganPublik", "Nominal", "Petugas", "Status", "DiperiksaOleh")
        kasList.value.forEach { row(it.transaksiId, it.tanggal, it.jenis, it.kategori, it.keterangan, it.keteranganPublik, it.nominal, it.petugas, it.status, it.diperiksaOleh) }
      }
      RtModule.SECURITY -> {
        row("SOS_ID", "WargaID", "Nama", "NoHP", "Lokasi", "Keterangan", "Tanggal", "Status")
        sosList.value.forEach { row(it.sosId, it.wargaId, it.nama, it.noHp, it.lokasi, it.keterangan, it.tanggal, it.status) }
      }
      RtModule.ENVIRONMENT -> {
        row("LaporanID", "WargaID", "JenisLaporan", "Keterangan", "Tanggal", "Status")
        lingkunganList.value.forEach { row(it.laporanId, it.wargaId, it.jenisLaporan, it.keterangan, it.tanggal, it.status) }
      }
      RtModule.COMPLAINT -> {
        row("AduanID", "WargaID", "Judul", "Isi", "Tanggal", "Status", "Tanggapan")
        pengaduanList.value.forEach { row(it.aduanId, it.wargaId, it.judul, it.isi, it.tanggal, it.status, it.tanggapan) }
      }
      RtModule.DEMOCRACY -> {
        row("PollingID", "Judul", "Pertanyaan", "TanggalMulai", "TanggalSelesai", "Status", "Opsi")
        pollPresentations.value.forEach { val p = it.poll; row(p.pollingId, p.judul, p.pertanyaan, p.tanggalMulai, p.tanggalSelesai, p.status, p.opsiPipe) }
      }
      RtModule.COMMUNITY -> {
        row("KegiatanID", "NamaKegiatan", "Deskripsi", "Tanggal", "Lokasi", "Status")
        kegiatanList.value.forEach { row(it.kegiatanId, it.namaKegiatan, it.deskripsi, it.tanggal, it.lokasi, it.status) }
      }
      RtModule.UMKM -> {
        row("UMKM_ID", "NamaUsaha", "Pemilik", "Kategori", "Kontak", "Deskripsi", "Status")
        umkmList.value.forEach { row(it.umkmId, it.namaUsaha, it.pemilik, it.kategori, it.kontak, it.deskripsi, it.status) }
      }
      RtModule.MONITORING -> {
        row("LogID", "UserID", "Aktivitas", "Keterangan", "Tanggal")
        logsList.value.forEach { row(it.logId, it.userId, it.aktivitas, it.keterangan, it.tanggal) }
      }
    }
    return sb.toString()
  }

  fun buildSuperAdminKasCsvReport(): Pair<String, ByteArray> {
    val actor = _currentUser.value
      ?: throw IllegalStateException("Sesi pengguna tidak ditemukan.")
    if (UserRole.fromKey(actor.role) != UserRole.SUPER_ADMIN) {
      throw IllegalStateException("Ekspor Arsip Realtime Kas RT hanya diizinkan untuk Super Admin.")
    }
    val csv = KasExportManager.buildRealtimeKasCsv(
      actor = actor,
      region = regionInfo.value,
      branding = brandingConfig.value,
      summary = publicKas.value,
      allTransactions = kasList.value,
    )
    val bytes = ("\uFEFF" + csv).toByteArray(Charsets.UTF_8)
    viewModelScope.launch {
      repository.logActivity(actor, "Ekspor Arsip Kas RT (CSV)", "${kasList.value.size} transaksi kas")
    }
    return KasExportManager.defaultFileName("csv") to bytes
  }

  fun buildSuperAdminKasPdfReport(): Pair<String, ByteArray> {
    val actor = _currentUser.value
      ?: throw IllegalStateException("Sesi pengguna tidak ditemukan.")
    if (UserRole.fromKey(actor.role) != UserRole.SUPER_ADMIN) {
      throw IllegalStateException("Ekspor Arsip Realtime Kas RT hanya diizinkan untuk Super Admin.")
    }
    val bytes = KasExportManager.buildRealtimeKasPdfBytes(
      actor = actor,
      region = regionInfo.value,
      branding = brandingConfig.value,
      summary = publicKas.value,
      allTransactions = kasList.value,
    )
    viewModelScope.launch {
      repository.logActivity(actor, "Ekspor Arsip Kas RT (PDF)", "${kasList.value.size} transaksi kas")
    }
    return KasExportManager.defaultFileName("pdf") to bytes
  }

  suspend fun buildLocalJsonBackup(): Pair<String, ByteArray> {
    val actor = _currentUser.value
      ?: throw IllegalStateException("Sesi pengguna tidak ditemukan.")
    if (UserRole.fromKey(actor.role) != UserRole.SUPER_ADMIN) {
      throw IllegalStateException("Cadangan data lokal hanya diizinkan untuk Super Admin.")
    }
    val snapshot = repository.buildWorkspaceSnapshot()
    val bytes = LocalDataBackupManager.encodeToJsonBytes(snapshot)
    repository.logActivity(
      actor,
      "Cadangkan Data Lokal (JSON)",
      "${snapshot.warga.size} warga · ${snapshot.kas.size} transaksi kas",
    )
    return LocalDataBackupManager.defaultFileName() to bytes
  }

  fun restoreLocalJsonBackup(bytes: ByteArray) {
    val actor = _currentUser.value ?: return
    if (UserRole.fromKey(actor.role) != UserRole.SUPER_ADMIN) {
      reportFeedback("Pemulihan cadangan hanya diizinkan untuk Super Admin.", isError = true)
      return
    }
    viewModelScope.launch {
      try {
        val snapshot = LocalDataBackupManager.decodeFromJsonBytes(bytes)
        repository.applyRestoredWorkspace(actor, snapshot)
        triggerWorkspacePublish()
        reportFeedback(
          "Cadangan dipulihkan (${snapshot.warga.size} warga, ${snapshot.kas.size} transaksi kas) tanpa menghapus data.",
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        reportFeedback(e.message ?: "Gagal membaca file cadangan JSON.", isError = true)
      }
    }
  }
}
