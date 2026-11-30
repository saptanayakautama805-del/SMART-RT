package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppUpdateInfo
import com.example.data.BrandingConfig
import com.example.data.KegiatanEntity
import com.example.data.PengumumanEntity
import com.example.data.PublicKasSummary
import com.example.data.RegionInfo
import com.example.data.SecurityUtils
import com.example.ui.components.AppUpdateBannerCard
import com.example.ui.components.AurumBrandEmblem
import com.example.ui.components.AurumCard
import com.example.ui.components.AurumGoldButton
import com.example.ui.components.AurumOutlinedButton
import com.example.ui.components.AurumStatusBadge
import com.example.ui.components.RealtimeKasDashboardCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDeep
import com.example.ui.theme.ChampagneGoldLight
import com.example.ui.theme.CoralRed
import com.example.ui.theme.CoralRedBg
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldGreenBg
import com.example.ui.theme.GoldBorderMedium
import com.example.ui.theme.GoldBorderStrong
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianInput
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.WarmMuted

@Composable
fun LoginScreen(
  region: RegionInfo,
  branding: BrandingConfig,
  publicKas: PublicKasSummary,
  publicPengumuman: List<PengumumanEntity>,
  publicKegiatan: List<KegiatanEntity>,
  availableUpdate: AppUpdateInfo?,
  isLiveSyncActive: Boolean,
  workspaceStatus: String?,
  liveSyncBusy: Boolean,
  isLoading: Boolean,
  errorMessage: String?,
  noticeMessage: String?,
  onConnectLiveWorkspace: () -> Unit,
  onDownloadUpdate: (AppUpdateInfo) -> Unit,
  onDismissUpdate: () -> Unit,
  onLogin: (username: String, password: String) -> Unit,
  onClearError: () -> Unit,
) {
  var username by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var showLoginDialog by remember { mutableStateOf(false) }
  var showCredentialsGuide by remember { mutableStateOf(false) }

  LaunchedEffect(errorMessage, isLoading) {
    if (!errorMessage.isNullOrBlank() || isLoading) {
      showLoginDialog = true
    }
  }

  val openLoginModal: () -> Unit = {
    onClearError()
    showLoginDialog = true
  }

  val scrollState = rememberScrollState()

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .drawBehind {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(ChampagneGold.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(size.width * 0.18f, size.height * 0.14f),
            radius = size.maxDimension * 0.45f,
          ),
          center = Offset(size.width * 0.18f, size.height * 0.14f),
          radius = size.maxDimension * 0.45f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(ChampagneGold.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.82f),
            radius = size.maxDimension * 0.40f,
          ),
          center = Offset(size.width * 0.85f, size.height * 0.82f),
          radius = size.maxDimension * 0.40f,
        )
      }
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    val isWide = maxWidth >= 860.dp

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(horizontal = if (isWide) 32.dp else 18.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      LandingTopHeader(
        branding = branding,
        onOpenLogin = openLoginModal,
        modifier = if (isWide) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().widthIn(max = 560.dp),
      )

      if (availableUpdate != null) {
        AppUpdateBannerCard(
          update = availableUpdate,
          onDownloadUpdate = { onDownloadUpdate(availableUpdate) },
          onDismiss = onDismissUpdate,
          modifier = if (isWide) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().widthIn(max = 560.dp),
        )
      }

      if (isWide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(24.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Column(
            modifier = Modifier.weight(1.05f),
            verticalArrangement = Arrangement.spacedBy(18.dp),
          ) {
            AurumLandingHero(region = region, branding = branding)
            RealtimeKasDashboardCard(
              summary = publicKas,
              kickerLabel = branding.kasKickerLabel,
              title = branding.kasPublicTitle,
              subtitle = branding.kasPublicSubtitle,
              maxRecentItems = 6,
            )
          }

          Column(
            modifier = Modifier.weight(0.95f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            LiveWorkspaceSyncBanner(
              isLiveSyncActive = isLiveSyncActive,
              workspaceStatus = workspaceStatus,
              isBusy = liveSyncBusy,
              onConnect = onConnectLiveWorkspace,
              modifier = Modifier.fillMaxWidth(),
            )
            InformasiPengumumanSection(
              region = region,
              branding = branding,
              pengumuman = publicPengumuman,
              kegiatan = publicKegiatan,
              onOpenLogin = openLoginModal,
            )
          }
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          AurumLandingHero(region = region, branding = branding)

          RealtimeKasDashboardCard(
            summary = publicKas,
            kickerLabel = branding.kasKickerLabel,
            title = branding.kasPublicTitle,
            subtitle = branding.kasPublicSubtitle,
            maxRecentItems = 5,
          )

          LiveWorkspaceSyncBanner(
            isLiveSyncActive = isLiveSyncActive,
            workspaceStatus = workspaceStatus,
            isBusy = liveSyncBusy,
            onConnect = onConnectLiveWorkspace,
            modifier = Modifier.fillMaxWidth(),
          )

          InformasiPengumumanSection(
            region = region,
            branding = branding,
            pengumuman = publicPengumuman,
            kegiatan = publicKegiatan,
            onOpenLogin = openLoginModal,
          )
        }
      }
    }
  }

  if (showLoginDialog) {
    AurumFloatingLoginDialog(
      region = region,
      branding = branding,
      username = username,
      password = password,
      passwordVisible = passwordVisible,
      isLoading = isLoading,
      isLiveSyncActive = isLiveSyncActive,
      liveSyncBusy = liveSyncBusy,
      errorMessage = errorMessage,
      noticeMessage = noticeMessage,
      onUsernameChange = {
        username = it
        onClearError()
      },
      onPasswordChange = {
        password = it
        onClearError()
      },
      onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
      onSubmit = { onLogin(username, password) },
      onConnectFirebaseAuth = onConnectLiveWorkspace,
      onOpenGuide = { showCredentialsGuide = true },
      onDismiss = {
        if (!isLoading) {
          onClearError()
          showLoginDialog = false
        }
      },
    )
  }

  if (showCredentialsGuide) {
    CredentialsGuideDialog(
      onPickDemo = { demoUser ->
        username = demoUser
        onClearError()
        showCredentialsGuide = false
        showLoginDialog = true
      },
      onDismiss = { showCredentialsGuide = false },
    )
  }
}

@Composable
private fun LandingTopHeader(
  branding: BrandingConfig,
  onOpenLogin: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier
        .weight(1f)
        .padding(end = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      AurumBrandEmblem(size = 44.dp)
      Column {
        Text(
          text = branding.brandTitle,
          style = MaterialTheme.typography.titleMedium,
          color = ChampagneGoldBright,
          fontWeight = FontWeight.ExtraBold,
        )
        Text(
          text = branding.brandSubtitle,
          style = MaterialTheme.typography.labelSmall,
          color = WarmMuted,
        )
      }
    }

    Surface(
      shape = RoundedCornerShape(999.dp),
      color = Color.Transparent,
      border = BorderStroke(1.dp, GoldBorderStrong),
      modifier = Modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(999.dp))
        .background(
          Brush.horizontalGradient(
            listOf(ChampagneGold, ChampagneGoldDeep),
          ),
        )
        .clickable(onClick = onOpenLogin)
        .testTag("open_login_dialog_button"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.Login,
          contentDescription = "Buka Jendela Login",
          tint = ObsidianBg,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Log In",
          style = MaterialTheme.typography.labelLarge,
          color = ObsidianBg,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun LiveWorkspaceSyncBanner(
  isLiveSyncActive: Boolean,
  workspaceStatus: String?,
  isBusy: Boolean,
  onConnect: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AurumCard(
    modifier = modifier,
    cornerRadius = 18.dp,
    borderColor = if (isLiveSyncActive) EmeraldGreen.copy(alpha = 0.45f) else GoldBorderMedium,
    contentPadding = PaddingValues(14.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (isLiveSyncActive) EmeraldGreenBg else ChampagneGold.copy(alpha = 0.14f),
          modifier = Modifier.size(42.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (isLiveSyncActive) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
              contentDescription = "Status Live Sync RT",
              tint = if (isLiveSyncActive) EmeraldGreen else ChampagneGoldBright,
            )
          }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = if (isLiveSyncActive) "Live Sync RT 32 Aktif" else "Sinkronisasi Data RT Otomatis",
            style = MaterialTheme.typography.titleSmall,
            color = if (isLiveSyncActive) EmeraldGreen else ChampagneGoldBright,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = workspaceStatus ?: if (isLiveSyncActive) {
              "Perubahan Kas, Pengumuman & Jadwal dari Pengurus terupdate otomatis."
            } else {
              "Hubungkan 1x dengan akun Google agar data warga, kas & jadwal selalu sinkron langsung."
            },
            style = MaterialTheme.typography.bodySmall,
            color = WarmMuted,
          )
        }
      }
      if (!isLiveSyncActive) {
        if (isBusy) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(
              color = ChampagneGold,
              modifier = Modifier.size(24.dp),
              strokeWidth = 2.5.dp,
            )
          }
        } else {
          AurumGoldButton(
            text = "Aktifkan Live Sync RT",
            onClick = onConnect,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("connect_live_sync_login_button"),
          )
        }
      }
    }
  }
}

@Composable
private fun AurumLandingHero(
  region: RegionInfo,
  branding: BrandingConfig,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Surface(
      color = ChampagneGold.copy(alpha = 0.12f),
      shape = RoundedCornerShape(999.dp),
      border = BorderStroke(1.dp, GoldBorderMedium),
    ) {
      Text(
        text = branding.platformBadge,
        style = MaterialTheme.typography.labelSmall,
        color = ChampagneGoldLight,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
      )
    }

    Text(
      text = buildAnnotatedString {
        append("${branding.heroHeadlineTop} ")
        withStyle(SpanStyle(color = ChampagneGold)) {
          append(branding.heroHeadlineAccent)
        }
      },
      style = MaterialTheme.typography.headlineLarge,
      color = IvoryText,
    )

    Text(
      text = "${branding.heroDescription} · ${region.namaRt}, Kel. ${region.kelurahan}, ${region.kota}",
      style = MaterialTheme.typography.bodySmall,
      color = WarmMuted,
    )
  }
}

@Composable
private fun InformasiPengumumanSection(
  region: RegionInfo,
  branding: BrandingConfig,
  pengumuman: List<PengumumanEntity>,
  kegiatan: List<KegiatanEntity>,
  onOpenLogin: () -> Unit,
) {
  AurumCard(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 22.dp,
    borderColor = GoldBorderMedium,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Icon(
          imageVector = Icons.Rounded.Campaign,
          contentDescription = null,
          tint = ChampagneGoldBright,
        )
        Column {
          Text(
            text = "INFORMASI & PENGUMUMAN",
            style = MaterialTheme.typography.labelMedium,
            color = ChampagneGoldLight,
          )
          Text(
            text = "Warta Resmi ${region.namaRt}",
            style = MaterialTheme.typography.titleMedium,
            color = IvoryText,
          )
        }
      }
      AurumStatusBadge(status = "${pengumuman.size} Terbit")
    }

    Spacer(modifier = Modifier.height(14.dp))

    if (pengumuman.isEmpty()) {
      Surface(
        color = ObsidianInput,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GoldBorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "Belum ada pengumuman aktif saat ini. Pantau pembaruan terbaru dari pengurus RT secara berkala.",
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
          modifier = Modifier.padding(12.dp),
        )
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        pengumuman.take(4).forEach { ann ->
          Surface(
            color = ObsidianInput,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, GoldBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(13.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = ann.judul,
                  style = MaterialTheme.typography.titleSmall,
                  color = ChampagneGoldBright,
                  modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                AurumStatusBadge(status = ann.status)
              }
              Text(
                text = ann.isi,
                style = MaterialTheme.typography.bodySmall,
                color = IvoryText,
              )
              Text(
                text = "${SecurityUtils.formatDisplayDate(ann.tanggal)} · ${ann.pembuat}",
                style = MaterialTheme.typography.labelSmall,
                color = WarmMuted,
              )
            }
          }
        }
      }
    }

    if (kegiatan.isNotEmpty()) {
      Spacer(modifier = Modifier.height(16.dp))
      HorizontalDivider(color = GoldBorderSubtle)
      Spacer(modifier = Modifier.height(14.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Event,
          contentDescription = null,
          tint = ChampagneGoldLight,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "AGENDA KEGIATAN WARGA",
          style = MaterialTheme.typography.labelMedium,
          color = ChampagneGoldLight,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        kegiatan.take(3).forEach { item ->
          Surface(
            color = ObsidianInput,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, GoldBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                  text = item.namaKegiatan,
                  style = MaterialTheme.typography.titleSmall,
                  color = IvoryText,
                )
                Text(
                  text = "${SecurityUtils.formatDisplayDate(item.tanggal)} · ${item.lokasi}",
                  style = MaterialTheme.typography.bodySmall,
                  color = WarmMuted,
                )
              }
              AurumStatusBadge(status = item.status)
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(16.dp))
    HorizontalDivider(color = GoldBorderSubtle)
    Spacer(modifier = Modifier.height(14.dp))

    AurumGoldButton(
      text = "Masuk Portal Warga & Pengurus →",
      onClick = onOpenLogin,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("open_login_cta_button"),
    )

    Spacer(modifier = Modifier.height(10.dp))
    Text(
      text = "${branding.brandTitle} · ${region.namaRt} · ${branding.loginFooterNote}",
      style = MaterialTheme.typography.bodySmall,
      color = WarmMuted,
    )
  }
}

@Composable
private fun AurumFloatingLoginDialog(
  region: RegionInfo,
  branding: BrandingConfig,
  username: String,
  password: String,
  passwordVisible: Boolean,
  isLoading: Boolean,
  isLiveSyncActive: Boolean,
  liveSyncBusy: Boolean,
  errorMessage: String?,
  noticeMessage: String?,
  onUsernameChange: (String) -> Unit,
  onPasswordChange: (String) -> Unit,
  onTogglePasswordVisibility: () -> Unit,
  onSubmit: () -> Unit,
  onConnectFirebaseAuth: () -> Unit,
  onOpenGuide: () -> Unit,
  onDismiss: () -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    AurumCard(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp, vertical = 20.dp)
        .widthIn(max = 480.dp)
        .testTag("floating_login_dialog"),
      cornerRadius = 24.dp,
      borderColor = GoldBorderStrong,
      showDecorativeRings = true,
      contentPadding = PaddingValues(20.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            AurumBrandEmblem(size = 40.dp)
            Column {
              Text(
                text = "AURUM ANALITIK",
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGoldLight,
              )
              Text(
                text = branding.loginWelcomeTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = ChampagneGoldBright,
              )
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onOpenGuide,
              modifier = Modifier.testTag("credentials_guide_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "Panduan Akun Awal",
                tint = ChampagneGoldLight,
              )
            }
            IconButton(
              onClick = onDismiss,
              enabled = !isLoading,
              modifier = Modifier.testTag("close_login_dialog_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Tutup Jendela Login",
                tint = WarmMuted,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = branding.loginWelcomeSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
          color = ChampagneGold.copy(alpha = 0.08f),
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, GoldBorderSubtle),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Shield,
              contentDescription = null,
              tint = ChampagneGoldLight,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Masuk untuk Super Admin, Ketua RT, Bendahara, Sekretaris, Pengurus & Warga menggunakan Username & Kata Sandi.",
              style = MaterialTheme.typography.bodySmall,
              color = ChampagneGoldLight,
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val fieldColors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = ChampagneGold,
          unfocusedBorderColor = GoldBorderMedium,
          focusedContainerColor = ObsidianInput,
          unfocusedContainerColor = ObsidianInput,
          focusedTextColor = IvoryText,
          unfocusedTextColor = IvoryText,
          focusedLabelColor = ChampagneGoldLight,
          unfocusedLabelColor = WarmMuted,
          cursorColor = ChampagneGoldBright,
        )

        OutlinedTextField(
          value = username,
          onValueChange = onUsernameChange,
          label = { Text("Username / Email") },
          placeholder = {
            Text(
              text = "contoh: superadmin, ketuart32, warga.budi",
              color = WarmMuted.copy(alpha = 0.6f),
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Badge,
              contentDescription = null,
              tint = ChampagneGold,
            )
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
          ),
          colors = fieldColors,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("login_identifier_input"),
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
          value = password,
          onValueChange = onPasswordChange,
          label = { Text("Kata Sandi") },
          placeholder = { Text("Masukkan kata sandi", color = WarmMuted.copy(alpha = 0.6f)) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Key,
              contentDescription = null,
              tint = ChampagneGold,
            )
          },
          trailingIcon = {
            IconButton(onClick = onTogglePasswordVisibility) {
              Icon(
                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = if (passwordVisible) "Sembunyikan sandi" else "Tampilkan sandi",
                tint = WarmMuted,
              )
            }
          },
          visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          singleLine = true,
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
          ),
          keyboardActions = KeyboardActions(onDone = { if (!isLoading) onSubmit() }),
          colors = fieldColors,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("login_password_input"),
        )

        AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
          Surface(
            color = CoralRedBg,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, CoralRed.copy(alpha = 0.35f)),
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 12.dp),
          ) {
            Text(
              text = errorMessage.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = CoralRed,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        AnimatedVisibility(visible = !noticeMessage.isNullOrBlank() && errorMessage.isNullOrBlank()) {
          Surface(
            color = ChampagneGold.copy(alpha = 0.12f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, GoldBorderStrong),
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 12.dp),
          ) {
            Text(
              text = noticeMessage.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = ChampagneGoldBright,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(color = ChampagneGold, modifier = Modifier.size(28.dp))
          }
        } else {
          AurumGoldButton(
            text = "Login",
            onClick = onSubmit,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("login_submit_button"),
          )
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = GoldBorderSubtle)
        Spacer(modifier = Modifier.height(12.dp))

        if (liveSyncBusy) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(46.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(color = ChampagneGold, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
          }
        } else {
          AurumOutlinedButton(
            text = if (isLiveSyncActive) "Firebase Auth & Live Sync Terhubung" else "Hubungkan Firebase Auth (Google)",
            onClick = onConnectFirebaseAuth,
            tint = if (isLiveSyncActive) EmeraldGreen else ChampagneGoldLight,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("dialog_firebase_auth_button"),
          )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "${branding.brandTitle} · ${region.namaRt} · Kel. ${region.kelurahan} · ${region.kota}",
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
        )
      }
    }
  }
}

@Composable
private fun CredentialsGuideDialog(
  onPickDemo: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurfaceElevated,
    titleContentColor = ChampagneGoldBright,
    textContentColor = IvoryText,
    title = {
      Text(
        text = "Panduan Akses Role Awal",
        style = MaterialTheme.typography.headlineMedium,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Seluruh role termasuk Super Admin masuk menggunakan Username & Kata Sandi. Ketuk salah satu baris untuk mengisi username.",
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
        )
        CredentialRow("Super Admin", "superadmin", "AurumAdmin#32") { onPickDemo("superadmin") }
        CredentialRow("Ketua RT", "ketuart32", "KetuaRT#32") { onPickDemo("ketuart32") }
        CredentialRow("Bendahara", "bendahara32", "Bendahara#32") { onPickDemo("bendahara32") }
        CredentialRow("Sekretaris", "sekretaris32", "Sekretaris#32") { onPickDemo("sekretaris32") }
        CredentialRow("Pengurus", "pengurus32", "Pengurus#32") { onPickDemo("pengurus32") }
        CredentialRow("Warga", "warga.budi", "WargaBudi#32") { onPickDemo("warga.budi") }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Tutup", color = ChampagneGoldBright)
      }
    },
  )
}

@Composable
private fun CredentialRow(
  roleLabel: String,
  id: String,
  pass: String,
  onClick: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(ObsidianInput)
      .border(1.dp, GoldBorderSubtle, RoundedCornerShape(10.dp))
      .clickable(onClick = onClick)
      .padding(10.dp),
  ) {
    Text(
      text = roleLabel,
      style = MaterialTheme.typography.labelMedium,
      color = ChampagneGoldLight,
    )
    Text(
      text = "$id  ·  $pass",
      fontFamily = JetBrainsMonoFontFamily,
      style = MaterialTheme.typography.bodySmall,
      color = IvoryText,
    )
  }
}
