package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppUpdateInfo
import com.example.data.BrandingConfig
import com.example.data.LocalDataBackupManager
import com.example.data.RegionInfo
import com.example.data.SmartRtNotificationHelper
import com.example.data.UserEntity
import com.example.data.UserRole
import com.example.data.WargaEntity
import com.example.data.WorkspaceMemberRemote
import com.example.ui.components.AppUpdateSettingsCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.components.AurumCard
import com.example.ui.components.AurumGoldButton
import com.example.ui.components.AurumOutlinedButton
import com.example.ui.components.AurumStatusBadge
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldLight
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GoldBorderMedium
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.WarmMuted

@Composable
fun UsersAndSettingsScreen(
  users: List<UserEntity>,
  wargaList: List<WargaEntity>,
  region: RegionInfo,
  branding: BrandingConfig,
  publicKasEnabled: Boolean,
  pushNotifEnabled: Boolean,
  hasNotificationPermission: Boolean,
  cloudSyncConnected: Boolean,
  cloudSyncBusy: Boolean,
  cloudSyncStatus: String?,
  isLiveSyncActive: Boolean,
  workspaceStatus: String?,
  workspaceMembers: List<WorkspaceMemberRemote>,
  githubRepo: String,
  availableUpdate: AppUpdateInfo?,
  updateCheckBusy: Boolean,
  updateStatusMessage: String?,
  onSaveMemberAccount: (
    existingUserId: String?,
    username: String,
    nama: String,
    noHp: String,
    wargaId: String,
    role: UserRole,
    status: String,
    password: String,
    onDone: () -> Unit,
  ) -> Unit,
  onSaveSettings: (Boolean, String, String, String) -> Unit,
  onSaveBranding: (BrandingConfig) -> Unit,
  onResetBranding: () -> Unit,
  onSaveGithubRepo: (String) -> Unit,
  onCheckForUpdate: () -> Unit,
  onDownloadUpdate: (AppUpdateInfo) -> Unit,
  onBuildLocalJsonBackup: suspend () -> Pair<String, ByteArray>,
  onRestoreLocalJsonBackup: (ByteArray) -> Unit,
  onBackupFeedback: (String, Boolean) -> Unit,
  onTogglePushNotif: (Boolean) -> Unit,
  onRequestNotifPermission: () -> Unit,
  onTestBackgroundNotification: () -> Unit,
  onConnectAndSyncFirestore: () -> Unit,
  onUpdateWorkspaceMemberRole: (memberUid: String, newRole: String, newStatus: String) -> Unit,
  onRestoreFromFirestore: () -> Unit,
  onDisconnectFirestore: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var pendingBackupBytes by remember { mutableStateOf<ByteArray?>(null) }

  val createBackupLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    val bytes = pendingBackupBytes
    pendingBackupBytes = null
    if (uri == null || bytes == null) return@rememberLauncherForActivityResult
    scope.launch {
      runCatching {
        withContext(Dispatchers.IO) {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(bytes)
            out.flush()
          } ?: error("Gagal membuka lokasi penyimpanan.")
        }
      }.onSuccess {
        onBackupFeedback("Cadangan data lokal (.json) berhasil disimpan.", false)
      }.onFailure { err ->
        onBackupFeedback(err.localizedMessage ?: "Gagal menyimpan cadangan data.", true)
      }
    }
  }

  val openBackupLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    scope.launch {
      runCatching {
        withContext(Dispatchers.IO) {
          context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Gagal membaca file cadangan.")
        }
      }.onSuccess { bytes ->
        onRestoreLocalJsonBackup(bytes)
      }.onFailure { err ->
        onBackupFeedback(err.localizedMessage ?: "Gagal membuka file cadangan.", true)
      }
    }
  }

  var showUserDialog by remember { mutableStateOf(false) }
  var editingUser by remember { mutableStateOf<UserEntity?>(null) }

  var kasToggle by remember(publicKasEnabled) { mutableStateOf(publicKasEnabled) }
  var namaRt by remember(region) { mutableStateOf(region.namaRt) }
  var kelurahan by remember(region) { mutableStateOf(region.kelurahan) }
  var kota by remember(region) { mutableStateOf(region.kota) }

  var brandTitle by remember(branding) { mutableStateOf(branding.brandTitle) }
  var brandSubtitle by remember(branding) { mutableStateOf(branding.brandSubtitle) }
  var platformBadge by remember(branding) { mutableStateOf(branding.platformBadge) }
  var sidebarSubtitle by remember(branding) { mutableStateOf(branding.sidebarSubtitle) }
  var heroHeadlineTop by remember(branding) { mutableStateOf(branding.heroHeadlineTop) }
  var heroHeadlineAccent by remember(branding) { mutableStateOf(branding.heroHeadlineAccent) }
  var heroDescription by remember(branding) { mutableStateOf(branding.heroDescription) }
  var loginWelcomeTitle by remember(branding) { mutableStateOf(branding.loginWelcomeTitle) }
  var loginWelcomeSubtitle by remember(branding) { mutableStateOf(branding.loginWelcomeSubtitle) }
  var loginFooterNote by remember(branding) { mutableStateOf(branding.loginFooterNote) }
  var kasKickerLabel by remember(branding) { mutableStateOf(branding.kasKickerLabel) }
  var kasPublicTitle by remember(branding) { mutableStateOf(branding.kasPublicTitle) }
  var kasPublicSubtitle by remember(branding) { mutableStateOf(branding.kasPublicSubtitle) }
  var dashboardPlatformTitle by remember(branding) { mutableStateOf(branding.dashboardPlatformTitle) }
  var dashboardWelcomePrefix by remember(branding) { mutableStateOf(branding.dashboardWelcomePrefix) }
  var dashboardRegionSummary by remember(branding) { mutableStateOf(branding.dashboardRegionSummary) }
  var systemStatusBadge by remember(branding) { mutableStateOf(branding.systemStatusBadge) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 18.dp, vertical = 18.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      IconButton(onClick = onBack) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Kembali ke Dashboard",
          tint = ChampagneGoldBright,
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Kelola Akun, Teks & Sistem",
          style = MaterialTheme.typography.headlineMedium,
          color = ChampagneGoldBright,
        )
        Text(
          text = "Kelola username & kata sandi seluruh peran, edit seluruh tulisan aplikasi, notifikasi, serta backup Firestore.",
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
        )
      }
    }

    Surface(
      color = ChampagneGold.copy(alpha = 0.08f),
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, GoldBorderSubtle),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = ChampagneGoldLight)
        Text(
          text = "Aturan Login Terpadu: Super Admin, Ketua RT, Bendahara, Sekretaris, Pengurus, dan Warga seluruhnya masuk memakai Username & Kata Sandi tanpa email atau login Google.",
          style = MaterialTheme.typography.bodySmall,
          color = ChampagneGoldLight,
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "DAFTAR AKUN (${users.size})",
        style = MaterialTheme.typography.labelMedium,
        color = ChampagneGoldLight,
      )
      AurumGoldButton(
        text = "+ Buat Akun",
        onClick = {
          editingUser = null
          showUserDialog = true
        },
        modifier = Modifier.testTag("add_user_button"),
      )
    }

    users.forEach { item ->
      val role = UserRole.fromKey(item.role)
      AurumCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(15.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
              text = item.nama,
              style = MaterialTheme.typography.titleSmall,
              color = IvoryText,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = "Username: @${item.username}",
              fontFamily = JetBrainsMonoFontFamily,
              style = MaterialTheme.typography.bodySmall,
              color = ChampagneGoldLight,
            )
            if (item.wargaId.isNotBlank() || item.noHp.isNotBlank()) {
              Text(
                text = buildString {
                  if (item.wargaId.isNotBlank()) append("WargaID: ${item.wargaId}")
                  if (item.wargaId.isNotBlank() && item.noHp.isNotBlank()) append(" · ")
                  if (item.noHp.isNotBlank()) append("HP: ${item.noHp}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = WarmMuted,
              )
            }
          }
          Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AurumStatusBadge(status = role.label)
            AurumStatusBadge(status = item.status)
          }
        }

        if (role != UserRole.SUPER_ADMIN) {
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
          ) {
            AurumOutlinedButton(
              text = "Bagikan Akses",
              onClick = {
                val shareMsg = "Akses Aplikasi ${branding.brandTitle} (${branding.brandSubtitle}):\n" +
                  "Nama: ${item.nama}\n" +
                  "Peran: ${role.label}\n" +
                  "Username: ${item.username}\n" +
                  "Silakan masuk dengan kata sandi yang telah diberikan Super Admin."
                val intent = Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_TEXT, shareMsg)
                }
                context.startActivity(Intent.createChooser(intent, "Bagikan Username Akun"))
              },
            )
            AurumOutlinedButton(
              text = "Edit / Reset Sandi",
              onClick = {
                editingUser = item
                showUserDialog = true
              },
            )
          }
        }
      }
    }

    // Settings Panel: Realtime Kas RT visibility & Wilayah
    AurumCard(
      modifier = Modifier.fillMaxWidth(),
      borderColor = GoldBorderMedium,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Rounded.ManageAccounts, contentDescription = null, tint = ChampagneGoldLight)
        Text(
          text = "Pengaturan Transparansi & Wilayah",
          style = MaterialTheme.typography.titleMedium,
          color = ChampagneGoldBright,
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = "Tampilkan Realtime Kas RT di Halaman Login",
            style = MaterialTheme.typography.bodyMedium,
            color = IvoryText,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "Menampilkan saldo, grafik arus kas, dan transaksi berstatus Disetujui kepada seluruh warga sebelum login.",
            style = MaterialTheme.typography.bodySmall,
            color = WarmMuted,
          )
        }
        Switch(
          checked = kasToggle,
          onCheckedChange = { kasToggle = it },
          colors = SwitchDefaults.colors(
            checkedThumbColor = ObsidianBg,
            checkedTrackColor = ChampagneGoldBright,
            uncheckedThumbColor = WarmMuted,
            uncheckedTrackColor = ObsidianSurfaceHigh,
          ),
        )
      }

      Spacer(modifier = Modifier.height(12.dp))
      AurumTextField("Identitas RT / RW", namaRt, { namaRt = it })
      Spacer(modifier = Modifier.height(10.dp))
      AurumTextField("Kelurahan", kelurahan, { kelurahan = it })
      Spacer(modifier = Modifier.height(10.dp))
      AurumTextField("Kota", kota, { kota = it })
      Spacer(modifier = Modifier.height(14.dp))
      AurumGoldButton(
        text = "Simpan Pengaturan Wilayah",
        onClick = { onSaveSettings(kasToggle, namaRt, kelurahan, kota) },
        modifier = Modifier.fillMaxWidth(),
      )
    }

    // Editor Teks & Branding Aplikasi (Super Admin dapat mengubah seluruh tulisan UI)
    AurumCard(
      modifier = Modifier.fillMaxWidth(),
      borderColor = GoldBorderMedium,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Rounded.EditNote, contentDescription = null, tint = ChampagneGoldLight)
        Text(
          text = "Editor Seluruh Teks & Branding",
          style = MaterialTheme.typography.titleMedium,
          color = ChampagneGoldBright,
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Ubah seluruh judul, subjudul, slogan hero, teks kartu login, label Kas RT, dan teks dashboard secara langsung (misal: RT 32 RW 07).",
        style = MaterialTheme.typography.bodySmall,
        color = WarmMuted,
      )
      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AurumOutlinedButton(
          text = "Isi RT 32 RW 07",
          onClick = {
            brandTitle = "SMART RT"
            brandSubtitle = "RT 32 RW 07"
            platformBadge = "COMMUNITY PLATFORM · RT 32 RW 07"
            sidebarSubtitle = "PORTAL DIGITAL RT 32 RW 07"
            dashboardPlatformTitle = "SMART RT 32 RW 07"
          },
          modifier = Modifier.weight(1f),
        )
        AurumOutlinedButton(
          text = "Reset Default",
          onClick = onResetBranding,
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(12.dp))
      AurumTextField("Judul Brand Utama", brandTitle, { brandTitle = it })
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Subjudul Brand (misal: RT 32 RW 07)", brandSubtitle, { brandSubtitle = it })
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Label Badge Platform (Hero Login)", platformBadge, { platformBadge = it })
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Subjudul Sidebar Menu", sidebarSubtitle, { sidebarSubtitle = it })
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Headline Hero Baris 1", heroHeadlineTop, { heroHeadlineTop = it })
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Headline Hero Aksen Emas", heroHeadlineAccent, { heroHeadlineAccent = it })
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Deskripsi Pengantar Halaman Login", heroDescription, { heroDescription = it }, singleLine = false)
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Judul Kartu Login", loginWelcomeTitle, { loginWelcomeTitle = it })
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Subjudul Kartu Login", loginWelcomeSubtitle, { loginWelcomeSubtitle = it })
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Catatan Kaki Login", loginFooterNote, { loginFooterNote = it })
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Label Kicker Kas RT", kasKickerLabel, { kasKickerLabel = it })
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Judul Panel Realtime Kas RT", kasPublicTitle, { kasPublicTitle = it })
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Subjudul Panel Realtime Kas RT", kasPublicSubtitle, { kasPublicSubtitle = it }, singleLine = false)
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Judul Top Bar Dashboard", dashboardPlatformTitle, { dashboardPlatformTitle = it })
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Kata Sapaan Dashboard", dashboardWelcomePrefix, { dashboardWelcomePrefix = it })
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Ringkasan Info Wilayah Dashboard", dashboardRegionSummary, { dashboardRegionSummary = it }, singleLine = false)
      Spacer(modifier = Modifier.height(8.dp))
      AurumTextField("Label Status Sistem Top Bar", systemStatusBadge, { systemStatusBadge = it })

      Spacer(modifier = Modifier.height(14.dp))
      AurumGoldButton(
        text = "Simpan Seluruh Teks & Branding",
        onClick = {
          onSaveBranding(
            BrandingConfig(
              brandTitle = brandTitle.trim().ifBlank { "SMART RT" },
              brandSubtitle = brandSubtitle.trim().ifBlank { "RT 32 RW 07" },
              platformBadge = platformBadge.trim().ifBlank { "COMMUNITY PLATFORM · RT 32 RW 07" },
              sidebarSubtitle = sidebarSubtitle.trim().ifBlank { "PORTAL DIGITAL RT 32" },
              heroHeadlineTop = heroHeadlineTop.trim().ifBlank { "Smart Neighborhood," },
              heroHeadlineAccent = heroHeadlineAccent.trim().ifBlank { "Better Community." },
              heroDescription = heroDescription.trim(),
              loginWelcomeTitle = loginWelcomeTitle.trim().ifBlank { "Selamat Datang" },
              loginWelcomeSubtitle = loginWelcomeSubtitle.trim(),
              loginFooterNote = loginFooterNote.trim(),
              kasKickerLabel = kasKickerLabel.trim().ifBlank { "TRANSPARANSI WILAYAH" },
              kasPublicTitle = kasPublicTitle.trim().ifBlank { "Realtime Kas RT" },
              kasPublicSubtitle = kasPublicSubtitle.trim(),
              dashboardPlatformTitle = dashboardPlatformTitle.trim().ifBlank { "SMART RT Platform" },
              dashboardWelcomePrefix = dashboardWelcomePrefix.trim().ifBlank { "Selamat datang" },
              dashboardRegionSummary = dashboardRegionSummary.trim(),
              systemStatusBadge = systemStatusBadge.trim().ifBlank { "Sistem aktif" },
            ),
          )
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("save_branding_button"),
      )
    }

    // Push Notifications when App is Inactive
    NotificationSettingsCard(
      pushNotifEnabled = pushNotifEnabled,
      hasPermission = hasNotificationPermission,
      onToggle = onTogglePushNotif,
      onRequestPermission = onRequestNotifPermission,
      onTestBackgroundNotif = onTestBackgroundNotification,
    )

    // Automatic APK Update Settings via GitHub Releases
    AppUpdateSettingsCard(
      configuredRepo = githubRepo,
      availableUpdate = availableUpdate,
      isChecking = updateCheckBusy,
      statusMessage = updateStatusMessage,
      onSaveRepo = onSaveGithubRepo,
      onCheckNow = onCheckForUpdate,
      onDownloadUpdate = onDownloadUpdate,
      onBackupData = {
        scope.launch {
          runCatching { onBuildLocalJsonBackup() }
            .onSuccess { (fileName, bytes) ->
              pendingBackupBytes = bytes
              createBackupLauncher.launch(fileName.ifBlank { LocalDataBackupManager.defaultFileName() })
            }
            .onFailure { err ->
              onBackupFeedback(err.localizedMessage ?: "Gagal membuat cadangan data.", true)
            }
        }
      },
      onRestoreData = {
        openBackupLauncher.launch(arrayOf("application/json", "text/plain"))
      },
    )

    // Cloud Firestore Real-Time Shared RT Workspace & Backup
    AurumCard(
      modifier = Modifier.fillMaxWidth(),
      borderColor = if (isLiveSyncActive) EmeraldGreen.copy(alpha = 0.5f) else GoldBorderMedium,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = ChampagneGoldLight)
        Text(
          text = "Live Sync RT & Cloud Firestore",
          style = MaterialTheme.typography.titleMedium,
          color = ChampagneGoldBright,
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Aktifkan untuk menyebarkan perubahan Kas, Warga, Pengumuman, Surat, Polling, Akun, & Teks Branding ke seluruh HP warga secara otomatis & real-time.",
        style = MaterialTheme.typography.bodySmall,
        color = WarmMuted,
      )
      if (!workspaceStatus.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = workspaceStatus,
          style = MaterialTheme.typography.bodySmall,
          color = if (isLiveSyncActive) EmeraldGreen else ChampagneGoldLight,
          fontWeight = FontWeight.SemiBold,
        )
      }
      if (!cloudSyncStatus.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = cloudSyncStatus,
          style = MaterialTheme.typography.bodySmall,
          color = EmeraldGreen,
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      if (cloudSyncBusy) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
        ) {
          CircularProgressIndicator(color = ChampagneGold, modifier = Modifier.size(28.dp))
        }
      } else {
        AurumGoldButton(
          text = if (cloudSyncConnected && isLiveSyncActive) {
            "Sinkronkan Ulang Live RT & Backup"
          } else {
            "Aktifkan & Sinkronkan Live RT Bersama"
          },
          onClick = onConnectAndSyncFirestore,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("activate_live_sync_admin_button"),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AurumOutlinedButton(
            text = "Pulihkan Data",
            onClick = onRestoreFromFirestore,
            modifier = Modifier.weight(1f),
          )
          if (cloudSyncConnected) {
            AurumOutlinedButton(
              text = "Putus Cloud",
              onClick = onDisconnectFirestore,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      if (workspaceMembers.isNotEmpty()) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "PERANGKAT GOOGLE TERHUBUNG (${workspaceMembers.size})",
          style = MaterialTheme.typography.labelMedium,
          color = ChampagneGoldLight,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          workspaceMembers.forEach { member ->
            Surface(
              color = ObsidianSurfaceHigh.copy(alpha = 0.7f),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, GoldBorderSubtle),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                      text = member.displayName,
                      style = MaterialTheme.typography.titleSmall,
                      color = IvoryText,
                    )
                    Text(
                      text = "Peran Cloud: ${UserRole.fromKey(member.role).label}",
                      style = MaterialTheme.typography.bodySmall,
                      color = WarmMuted,
                    )
                  }
                  AurumStatusBadge(status = member.status)
                }
                if (member.role != UserRole.SUPER_ADMIN.key) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    AurumOutlinedButton(
                      text = "Ketua RT",
                      onClick = { onUpdateWorkspaceMemberRole(member.memberUid, UserRole.KETUA_RT.key, "aktif") },
                      modifier = Modifier.weight(1f),
                    )
                    AurumOutlinedButton(
                      text = "Bendahara",
                      onClick = { onUpdateWorkspaceMemberRole(member.memberUid, UserRole.BENDAHARA.key, "aktif") },
                      modifier = Modifier.weight(1f),
                    )
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    AurumOutlinedButton(
                      text = "Sekretaris",
                      onClick = { onUpdateWorkspaceMemberRole(member.memberUid, UserRole.SEKRETARIS.key, "aktif") },
                      modifier = Modifier.weight(1f),
                    )
                    AurumOutlinedButton(
                      text = "Pengurus",
                      onClick = { onUpdateWorkspaceMemberRole(member.memberUid, UserRole.PENGURUS.key, "aktif") },
                      modifier = Modifier.weight(1f),
                    )
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    AurumOutlinedButton(
                      text = "Jadikan Warga",
                      onClick = { onUpdateWorkspaceMemberRole(member.memberUid, UserRole.WARGA.key, "aktif") },
                      modifier = Modifier.weight(1f),
                    )
                    AurumOutlinedButton(
                      text = if (member.status == "aktif") "Nonaktifkan" else "Aktifkan",
                      onClick = {
                        val nextStatus = if (member.status == "aktif") "nonaktif" else "aktif"
                        onUpdateWorkspaceMemberRole(member.memberUid, member.role, nextStatus)
                      },
                      modifier = Modifier.weight(1f),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showUserDialog) {
    MemberAccountFormDialog(
      initial = editingUser,
      wargaOptions = wargaList,
      onDismiss = { showUserDialog = false },
      onSave = { username, nama, noHp, wargaId, role, status, password ->
        onSaveMemberAccount(
          editingUser?.userId,
          username,
          nama,
          noHp,
          wargaId,
          role,
          status,
          password,
        ) {
          showUserDialog = false
        }
      },
    )
  }
}

@Composable
private fun NotificationSettingsCard(
  pushNotifEnabled: Boolean,
  hasPermission: Boolean,
  onToggle: (Boolean) -> Unit,
  onRequestPermission: () -> Unit,
  onTestBackgroundNotif: () -> Unit,
) {
  AurumCard(
    modifier = Modifier.fillMaxWidth(),
    borderColor = GoldBorderMedium,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = ChampagneGoldLight)
      Text(
        text = "Push Notifikasi (Saat App Tidak Aktif)",
        style = MaterialTheme.typography.titleMedium,
        color = ChampagneGoldBright,
      )
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
        Text(
          text = "Aktifkan Peringatan Latar Belakang",
          style = MaterialTheme.typography.bodyMedium,
          color = IvoryText,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "Mengirim notifikasi ke bilah status Android ketika ada SOS aktif, persetujuan Kas RT, surat baru, atau pengumuman saat aplikasi ditutup/background.",
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
        )
      }
      Switch(
        checked = pushNotifEnabled,
        onCheckedChange = onToggle,
        colors = SwitchDefaults.colors(
          checkedThumbColor = ObsidianBg,
          checkedTrackColor = ChampagneGoldBright,
          uncheckedThumbColor = WarmMuted,
          uncheckedTrackColor = ObsidianSurfaceHigh,
        ),
      )
    }

    Spacer(modifier = Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (!hasPermission) {
        AurumOutlinedButton(
          text = "Izinkan Notifikasi",
          onClick = onRequestPermission,
          modifier = Modifier.weight(1f),
        )
      }
      AurumOutlinedButton(
        text = "Uji Push Notif (5 Detik)",
        onClick = onTestBackgroundNotif,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun MemberAccountFormDialog(
  initial: UserEntity?,
  wargaOptions: List<WargaEntity>,
  onDismiss: () -> Unit,
  onSave: (String, String, String, String, UserRole, String, String) -> Unit,
) {
  val isEdit = initial != null
  var username by remember { mutableStateOf(initial?.username ?: "") }
  var nama by remember { mutableStateOf(initial?.nama ?: "") }
  var noHp by remember { mutableStateOf(initial?.noHp ?: "") }
  var selectedRole by remember {
    mutableStateOf(
      UserRole.fromKey(initial?.role).takeIf { it != UserRole.SUPER_ADMIN } ?: UserRole.WARGA,
    )
  }
  var wargaId by remember { mutableStateOf(initial?.wargaId ?: "") }
  var status by remember { mutableStateOf(initial?.status ?: "aktif") }
  var password by remember { mutableStateOf("") }

  val memberRoles = listOf(
    UserRole.KETUA_RT,
    UserRole.SEKRETARIS,
    UserRole.BENDAHARA,
    UserRole.PENGURUS,
    UserRole.WARGA,
  )

  AurumFormModal(
    title = if (isEdit) "Perbarui Akun Pengguna" else "Buat Akun Username Baru",
    subtitle = "Super Admin membuat username & password untuk akses pengurus & warga.",
    saveLabel = if (isEdit) "Simpan Perubahan" else "Buat Akun",
    onDismiss = onDismiss,
    onSave = {
      onSave(username, nama, noHp, wargaId, selectedRole, status, password)
    },
  ) {
    AurumTextField(
      label = "Username Login",
      value = username,
      onValueChange = { username = it.replace(" ", "") },
      placeholder = "contoh: ketuart32 / warga.andi",
    )
    AurumTextField("Nama Lengkap", nama, { nama = it })
    AurumTextField("Nomor HP", noHp, { noHp = it }, keyboardType = KeyboardType.Phone)
    AurumDropdownField(
      label = "Role Akses",
      selected = selectedRole.label,
      options = memberRoles.map { it.label },
      onSelect = { label ->
        selectedRole = memberRoles.firstOrNull { it.label == label } ?: UserRole.WARGA
      },
    )
    if (wargaOptions.isNotEmpty()) {
      AurumDropdownField(
        label = if (selectedRole == UserRole.WARGA) "Tautkan ke Data Warga (Wajib)" else "Tautkan ke Data Warga (Opsional)",
        selected = wargaOptions.firstOrNull { it.wargaId == wargaId }?.let { "${it.nama} (${it.wargaId})" } ?: "Tidak ditautkan",
        options = listOf("Tidak ditautkan") + wargaOptions.map { "${it.nama} (${it.wargaId})" },
        onSelect = { sel ->
          wargaId = if (sel == "Tidak ditautkan") "" else sel.substringAfterLast("(").removeSuffix(")")
        },
      )
    }
    AurumDropdownField(
      label = "Status Akun",
      selected = status,
      options = listOf("aktif", "nonaktif"),
      onSelect = { status = it },
    )
    AurumTextField(
      label = if (isEdit) "Kata Sandi Baru (kosongkan jika tetap)" else "Kata Sandi Awal (min. 6 karakter)",
      value = password,
      onValueChange = { password = it },
      keyboardType = KeyboardType.Password,
    )
  }
}

@Composable
fun AccountScreen(
  user: UserEntity,
  isLiveSyncActive: Boolean,
  workspaceStatus: String?,
  cloudSyncBusy: Boolean,
  onConnectLiveWorkspace: () -> Unit,
  availableUpdate: AppUpdateInfo?,
  updateCheckBusy: Boolean,
  updateStatusMessage: String?,
  onCheckForUpdate: () -> Unit,
  onDownloadUpdate: (AppUpdateInfo) -> Unit,
  pushNotifEnabled: Boolean,
  hasNotificationPermission: Boolean,
  onTogglePushNotif: (Boolean) -> Unit,
  onRequestNotifPermission: () -> Unit,
  onTestBackgroundNotification: () -> Unit,
  onUpdateSuperAdminProfile: (newUsername: String, nama: String, noHp: String) -> Unit,
  onChangePassword: (oldPass: String, newPass: String, confirmPass: String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val role = UserRole.fromKey(user.role)
  var adminUsername by remember(user) { mutableStateOf(user.username) }
  var adminNama by remember(user) { mutableStateOf(user.nama) }
  var adminHp by remember(user) { mutableStateOf(user.noHp) }

  var oldPass by remember { mutableStateOf("") }
  var newPass by remember { mutableStateOf("") }
  var confirmPass by remember { mutableStateOf("") }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 18.dp, vertical = 18.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      IconButton(onClick = onBack) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Kembali ke Dashboard",
          tint = ChampagneGoldBright,
        )
      }
      Column {
        Text(
          text = "Akun Saya",
          style = MaterialTheme.typography.headlineMedium,
          color = ChampagneGoldBright,
        )
        Text(
          text = "Informasi profil, sinkronisasi realtime, notifikasi, dan kata sandi akun.",
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
        )
      }
    }

    AurumCard(modifier = Modifier.fillMaxWidth()) {
      Text(text = user.nama, style = MaterialTheme.typography.titleLarge, color = IvoryText)
      Spacer(modifier = Modifier.height(6.dp))
      AurumStatusBadge(status = role.label)
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = "Username Login: @${user.username}",
        fontFamily = JetBrainsMonoFontFamily,
        style = MaterialTheme.typography.bodySmall,
        color = ChampagneGoldLight,
      )
      if (user.wargaId.isNotBlank()) {
        Text(
          text = "Terhubung ke E-Demografi: ${user.wargaId}",
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
        )
      }
    }

    if (role == UserRole.SUPER_ADMIN) {
      AurumCard(modifier = Modifier.fillMaxWidth(), borderColor = GoldBorderMedium) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = ChampagneGoldLight)
          Text(
            text = "Profil & Username Super Admin",
            style = MaterialTheme.typography.titleMedium,
            color = ChampagneGoldBright,
          )
        }
        Spacer(modifier = Modifier.height(12.dp))
        AurumTextField("Username Super Admin", adminUsername, { adminUsername = it.replace(" ", "") })
        Spacer(modifier = Modifier.height(10.dp))
        AurumTextField("Nama Tampilan", adminNama, { adminNama = it })
        Spacer(modifier = Modifier.height(10.dp))
        AurumTextField("Nomor HP", adminHp, { adminHp = it }, keyboardType = KeyboardType.Phone)
        Spacer(modifier = Modifier.height(14.dp))
        AurumGoldButton(
          text = "Simpan Profil Super Admin",
          onClick = { onUpdateSuperAdminProfile(adminUsername, adminNama, adminHp) },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }

    AurumCard(
      modifier = Modifier.fillMaxWidth(),
      borderColor = if (isLiveSyncActive) EmeraldGreen.copy(alpha = 0.5f) else GoldBorderMedium,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.CloudSync,
            contentDescription = null,
            tint = if (isLiveSyncActive) EmeraldGreen else ChampagneGoldLight,
          )
          Text(
            text = "Live Sync RT (Realtime Cloud)",
            style = MaterialTheme.typography.titleMedium,
            color = if (isLiveSyncActive) EmeraldGreen else ChampagneGoldBright,
          )
        }
        AurumStatusBadge(status = if (isLiveSyncActive) "Aktif" else "Belum Aktif")
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = workspaceStatus ?: if (isLiveSyncActive) {
          "Perangkat tersambung ke Cloud Firebase. Pembaruan Kas, Pengumuman, dan Kegiatan dari pengurus langsung tampil otomatis."
        } else {
          "Hubungkan akun Google Anda sekali untuk menerima update Kas RT, Pengumuman, dan data lingkungan secara realtime antar perangkat."
        },
        style = MaterialTheme.typography.bodySmall,
        color = WarmMuted,
      )
      Spacer(modifier = Modifier.height(12.dp))
      if (cloudSyncBusy) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            color = ChampagneGoldBright,
            strokeWidth = 2.dp,
          )
          Text(
            text = "Menghubungkan perangkat ke Live Sync RT...",
            style = MaterialTheme.typography.bodySmall,
            color = ChampagneGoldLight,
          )
        }
      } else {
        AurumGoldButton(
          text = if (isLiveSyncActive) "Segarkan Koneksi Live Sync" else "Aktifkan Live Sync RT",
          onClick = onConnectLiveWorkspace,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("account_live_sync_button"),
        )
      }
    }

    NotificationSettingsCard(
      pushNotifEnabled = pushNotifEnabled,
      hasPermission = hasNotificationPermission,
      onToggle = onTogglePushNotif,
      onRequestPermission = onRequestNotifPermission,
      onTestBackgroundNotif = onTestBackgroundNotification,
    )

    AurumCard(modifier = Modifier.fillMaxWidth(), borderColor = GoldBorderMedium) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = ChampagneGoldLight)
        Text(
          text = "Versi & Pembaruan Aplikasi",
          style = MaterialTheme.typography.titleMedium,
          color = ChampagneGoldBright,
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "Terpasang: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
        fontFamily = JetBrainsMonoFontFamily,
        style = MaterialTheme.typography.bodySmall,
        color = ChampagneGoldLight,
      )
      if (!updateStatusMessage.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = updateStatusMessage,
          style = MaterialTheme.typography.bodySmall,
          color = if (availableUpdate != null) ChampagneGoldBright else WarmMuted,
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      if (updateCheckBusy) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            color = ChampagneGoldBright,
            strokeWidth = 2.dp,
          )
          Text(
            text = "Memeriksa pembaruan APK terbaru...",
            style = MaterialTheme.typography.bodySmall,
            color = ChampagneGoldLight,
          )
        }
      } else {
        AurumOutlinedButton(
          text = "Cek Pembaruan APK",
          onClick = onCheckForUpdate,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("account_check_update_button"),
        )
        if (availableUpdate != null) {
          Spacer(modifier = Modifier.height(10.dp))
          AurumGoldButton(
            text = "Unduh APK v${availableUpdate.latestVersionName} (Build ${availableUpdate.latestVersionCode})",
            onClick = { onDownloadUpdate(availableUpdate) },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("account_download_update_button"),
          )
        }
      }
    }

    AurumCard(modifier = Modifier.fillMaxWidth(), borderColor = GoldBorderMedium) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Rounded.Key, contentDescription = null, tint = ChampagneGoldLight)
        Text(
          text = "Ganti Kata Sandi",
          style = MaterialTheme.typography.titleMedium,
          color = ChampagneGoldBright,
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      OutlinedTextField(
        value = oldPass,
        onValueChange = { oldPass = it },
        label = { Text("Kata Sandi Lama") },
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        colors = aurumFieldColors(),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = newPass,
        onValueChange = { newPass = it },
        label = { Text("Kata Sandi Baru (min. 6 karakter)") },
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        colors = aurumFieldColors(),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = confirmPass,
        onValueChange = { confirmPass = it },
        label = { Text("Ulangi Kata Sandi Baru") },
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        colors = aurumFieldColors(),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(modifier = Modifier.height(14.dp))
      AurumGoldButton(
        text = "Perbarui Kata Sandi",
        onClick = { onChangePassword(oldPass, newPass, confirmPass) },
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}
