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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppUpdateInfo
import com.example.data.BrandingConfig
import com.example.data.DashboardStats
import com.example.data.FirestoreUserRoleResult
import com.example.data.KasSnapshotUiState
import com.example.data.LogAktivitasEntity
import com.example.data.NavigationOptions
import com.example.data.PublicKasSummary
import com.example.data.RegionInfo
import com.example.data.RolePermissions
import com.example.data.RtAlertItem
import com.example.data.RtModule
import com.example.data.UserAccessTier
import com.example.data.UserEntity
import com.example.data.UserRole
import com.example.ui.AppDestination
import com.example.ui.FeedbackBanner
import com.example.ui.components.AppUpdateBannerCard
import com.example.ui.components.AurumBrandEmblem
import com.example.ui.components.AurumCard
import com.example.ui.components.RealtimeKasDashboardCard
import com.example.ui.components.SuperAdminKasExportCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldBg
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
import com.example.ui.theme.ObsidianBgElevated
import com.example.ui.theme.ObsidianInput
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.WarmMuted
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun moduleIcon(module: RtModule): ImageVector = when (module) {
  RtModule.DEMOGRAFI -> Icons.Rounded.Groups
  RtModule.SERVICE -> Icons.Rounded.Description
  RtModule.FINANCE -> Icons.Rounded.AccountBalance
  RtModule.SECURITY -> Icons.Rounded.Security
  RtModule.ENVIRONMENT -> Icons.Rounded.Eco
  RtModule.COMPLAINT -> Icons.Rounded.SupportAgent
  RtModule.DEMOCRACY -> Icons.Rounded.HowToVote
  RtModule.COMMUNITY -> Icons.Rounded.Campaign
  RtModule.UMKM -> Icons.Rounded.Storefront
  RtModule.MONITORING -> Icons.Rounded.Analytics
}

@Composable
fun AuthenticatedAppShell(
  user: UserEntity,
  navigationOptions: NavigationOptions,
  firestoreUserRole: FirestoreUserRoleResult?,
  region: RegionInfo,
  branding: BrandingConfig,
  alerts: List<RtAlertItem>,
  destination: AppDestination,
  feedback: FeedbackBanner?,
  availableUpdate: AppUpdateInfo?,
  onDownloadUpdate: (AppUpdateInfo) -> Unit,
  onDismissUpdate: () -> Unit,
  onDismissFeedback: () -> Unit,
  onNavigate: (AppDestination) -> Unit,
  onLogout: () -> Unit,
  content: @Composable () -> Unit,
) {
  val role = navigationOptions.effectiveRole
  val visibleModules = navigationOptions.visibleModules
  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val scope = rememberCoroutineScope()
  var showAlertsModal by remember { mutableStateOf(false) }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
    val isExpanded = maxWidth >= 900.dp

    if (isExpanded) {
      Row(modifier = Modifier.fillMaxSize()) {
        SidebarContent(
          user = user,
          role = role,
          navigationOptions = navigationOptions,
          firestoreUserRole = firestoreUserRole,
          branding = branding,
          visibleModules = visibleModules,
          destination = destination,
          onSelect = onNavigate,
          onLogout = onLogout,
          modifier = Modifier
            .width(265.dp)
            .fillMaxHeight()
            .background(ObsidianSurface)
            .statusBarsPadding()
            .navigationBarsPadding(),
        )
        Box(
          modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(GoldBorderSubtle),
        )
        MainScaffoldArea(
          region = region,
          branding = branding,
          alertCount = alerts.size,
          showMenuButton = false,
          onOpenMenu = {},
          onOpenAlerts = { showAlertsModal = true },
          feedback = feedback,
          availableUpdate = availableUpdate,
          onDownloadUpdate = onDownloadUpdate,
          onDismissUpdate = onDismissUpdate,
          onDismissFeedback = onDismissFeedback,
          modifier = Modifier.weight(1f),
          content = content,
        )
      }
    } else {
      ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
          ModalDrawerSheet(
            drawerContainerColor = ObsidianSurface,
            drawerContentColor = IvoryText,
            modifier = Modifier.width(280.dp),
          ) {
            SidebarContent(
              user = user,
              role = role,
              navigationOptions = navigationOptions,
              firestoreUserRole = firestoreUserRole,
              branding = branding,
              visibleModules = visibleModules,
              destination = destination,
              onSelect = { dest ->
                scope.launch { drawerState.close() }
                onNavigate(dest)
              },
              onLogout = {
                scope.launch { drawerState.close() }
                onLogout()
              },
              modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            )
          }
        },
      ) {
        MainScaffoldArea(
          region = region,
          branding = branding,
          alertCount = alerts.size,
          showMenuButton = true,
          onOpenMenu = { scope.launch { drawerState.open() } },
          onOpenAlerts = { showAlertsModal = true },
          feedback = feedback,
          availableUpdate = availableUpdate,
          onDownloadUpdate = onDownloadUpdate,
          onDismissUpdate = onDismissUpdate,
          onDismissFeedback = onDismissFeedback,
          modifier = Modifier.fillMaxSize(),
          content = content,
        )
      }
    }
  }

  if (showAlertsModal) {
    AlertCenterDialog(
      alerts = alerts,
      onOpenModule = { mod ->
        showAlertsModal = false
        onNavigate(AppDestination.Module(mod))
      },
      onDismiss = { showAlertsModal = false },
    )
  }
}

@Composable
private fun AlertCenterDialog(
  alerts: List<RtAlertItem>,
  onOpenModule: (RtModule) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurfaceElevated,
    titleContentColor = ChampagneGoldBright,
    textContentColor = IvoryText,
    title = {
      Text(
        text = "Pusat Notifikasi Wilayah",
        style = MaterialTheme.typography.headlineMedium,
      )
    },
    text = {
      if (alerts.isEmpty()) {
        Text(
          text = "Semua layanan RT dalam kondisi terpantau baik. Belum ada antrean mendesak.",
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
        )
      } else {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          alerts.forEach { item ->
            val accent = if (item.isUrgent) AmberGold else ChampagneGoldLight
            val bg = if (item.isUrgent) AmberGoldBg else ObsidianInput
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(bg)
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .clickable { onOpenModule(item.module) }
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = item.module.title,
                  style = MaterialTheme.typography.labelSmall,
                  color = accent,
                )
                if (item.timestampLabel.isNotBlank()) {
                  Text(
                    text = item.timestampLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmMuted,
                  )
                }
              }
              Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = IvoryText,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = item.message,
                style = MaterialTheme.typography.bodySmall,
                color = WarmMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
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
private fun MainScaffoldArea(
  region: RegionInfo,
  branding: BrandingConfig,
  alertCount: Int,
  showMenuButton: Boolean,
  onOpenMenu: () -> Unit,
  onOpenAlerts: () -> Unit,
  feedback: FeedbackBanner?,
  availableUpdate: AppUpdateInfo?,
  onDownloadUpdate: (AppUpdateInfo) -> Unit,
  onDismissUpdate: () -> Unit,
  onDismissFeedback: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Scaffold(
    modifier = modifier,
    containerColor = ObsidianBg,
    topBar = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(ObsidianBgElevated)
          .statusBarsPadding(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            if (showMenuButton) {
              IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.testTag("open_drawer_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Menu,
                  contentDescription = "Buka menu navigasi",
                  tint = IvoryText,
                )
              }
            }
            Column {
              Text(
                text = branding.dashboardPlatformTitle,
                style = MaterialTheme.typography.titleMedium,
                color = IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${region.namaRt} · ${region.kota}",
                style = MaterialTheme.typography.bodySmall,
                color = WarmMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            IconButton(
              onClick = onOpenAlerts,
              modifier = Modifier.testTag("notification_bell_button"),
            ) {
              BadgedBox(
                badge = {
                  if (alertCount > 0) {
                    Badge(containerColor = CoralRed, contentColor = IvoryText) {
                      Text(text = alertCount.coerceAtMost(9).toString())
                    }
                  }
                },
              ) {
                Icon(
                  imageVector = Icons.Rounded.Notifications,
                  contentDescription = "Pusat Notifikasi Wilayah",
                  tint = ChampagneGoldBright,
                )
              }
            }

            Surface(
              color = ChampagneGold.copy(alpha = 0.1f),
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.dp, GoldBorderMedium),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(EmeraldGreen),
                )
                Text(
                  text = branding.systemStatusBadge,
                  style = MaterialTheme.typography.labelSmall,
                  color = ChampagneGoldBright,
                )
              }
            }
          }
        }
        HorizontalDivider(color = GoldBorderSubtle)
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .navigationBarsPadding(),
    ) {
      AnimatedVisibility(visible = feedback != null) {
        feedback?.let { banner ->
          Surface(
            color = if (banner.isError) CoralRedBg else EmeraldGreenBg,
            border = BorderStroke(
              1.dp,
              (if (banner.isError) CoralRed else EmeraldGreen).copy(alpha = 0.35f),
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 8.dp)
              .clickable(onClick = onDismissFeedback),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = banner.message,
                style = MaterialTheme.typography.bodySmall,
                color = if (banner.isError) CoralRed else EmeraldGreen,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "Tutup",
                style = MaterialTheme.typography.labelSmall,
                color = IvoryText,
              )
            }
          }
        }
      }

      AnimatedVisibility(visible = availableUpdate != null) {
        availableUpdate?.let { update ->
          Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            AppUpdateBannerCard(
              update = update,
              onDownloadUpdate = { onDownloadUpdate(update) },
              onDismiss = onDismissUpdate,
            )
          }
        }
      }

      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        content()
      }
    }
  }
}

@Composable
private fun SidebarContent(
  user: UserEntity,
  role: UserRole,
  navigationOptions: NavigationOptions,
  firestoreUserRole: FirestoreUserRoleResult?,
  branding: BrandingConfig,
  visibleModules: List<RtModule>,
  destination: AppDestination,
  onSelect: (AppDestination) -> Unit,
  onLogout: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 14.dp, vertical = 18.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
    ) {
      AurumBrandEmblem(size = 42.dp)
      Column {
        Text(
          text = branding.brandTitle,
          style = MaterialTheme.typography.titleMedium,
          color = ChampagneGoldBright,
        )
        Text(
          text = branding.sidebarSubtitle,
          style = MaterialTheme.typography.labelSmall,
          color = WarmMuted,
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))
    if (navigationOptions.showDashboard) {
      SidebarSectionLabel("MENU UTAMA")
      SidebarNavItem(
        label = "Dashboard",
        icon = Icons.Rounded.Dashboard,
        selected = destination is AppDestination.Dashboard,
        onClick = { onSelect(AppDestination.Dashboard) },
      )
    }

    Spacer(modifier = Modifier.height(10.dp))
    SidebarSectionLabel(
      if (navigationOptions.accessTier == UserAccessTier.ADMIN) {
        "LAYANAN DIGITAL (ADMIN)"
      } else {
        "LAYANAN WARGA"
      },
    )
    visibleModules.forEach { module ->
      SidebarNavItem(
        label = module.title,
        icon = moduleIcon(module),
        selected = destination is AppDestination.Module && destination.module == module,
        onClick = { onSelect(AppDestination.Module(module)) },
      )
    }

    Spacer(modifier = Modifier.height(10.dp))
    SidebarSectionLabel("AKUN & PENGELOLAAN")
    if (navigationOptions.showAccountSettings) {
      SidebarNavItem(
        label = "Akun Saya",
        icon = Icons.Rounded.Settings,
        selected = destination is AppDestination.Account,
        onClick = { onSelect(AppDestination.Account) },
      )
    }
    if (navigationOptions.showAdminManagement) {
      SidebarNavItem(
        label = "Kelola Akun & Teks",
        icon = Icons.Rounded.ManageAccounts,
        selected = destination is AppDestination.UsersAndSettings,
        onClick = { onSelect(AppDestination.UsersAndSettings) },
      )
    }

    Spacer(modifier = Modifier.height(18.dp))

    // Mini Profile Card
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(ChampagneGold.copy(alpha = 0.08f))
        .border(1.dp, GoldBorderSubtle, RoundedCornerShape(14.dp))
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(CircleShape)
          .background(Brush.linearGradient(listOf(ChampagneGoldBright, ChampagneGoldDeep))),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = user.nama.take(1).uppercase(),
          style = MaterialTheme.typography.titleSmall,
          color = ObsidianBg,
          fontWeight = FontWeight.Bold,
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = user.nama,
          style = MaterialTheme.typography.labelLarge,
          color = IvoryText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val cloudSuffix = if (firestoreUserRole != null) " · Cloud" else ""
        Text(
          text = "${role.label} (${navigationOptions.accessTier.label}$cloudSuffix)",
          style = MaterialTheme.typography.bodySmall,
          color = ChampagneGoldLight,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Surface(
      color = CoralRedBg,
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, CoralRed.copy(alpha = 0.28f)),
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onLogout)
        .testTag("logout_button"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.Logout,
          contentDescription = null,
          tint = CoralRed,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Keluar dari aplikasi",
          style = MaterialTheme.typography.labelLarge,
          color = CoralRed,
        )
      }
    }
  }
}

@Composable
private fun SidebarSectionLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall,
    color = ChampagneGoldDeep,
    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
  )
}

@Composable
private fun SidebarNavItem(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 2.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(
        if (selected) ChampagneGold.copy(alpha = 0.16f) else Color.Transparent,
      )
      .then(
        if (selected) Modifier.border(1.dp, GoldBorderMedium, RoundedCornerShape(10.dp)) else Modifier,
      )
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 11.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (selected) ChampagneGoldBright else ChampagneGold,
      modifier = Modifier.size(19.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      color = if (selected) ChampagneGoldBright else IvoryText.copy(alpha = 0.85f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardHomeContent(
  user: UserEntity,
  navigationOptions: NavigationOptions,
  firestoreUserRole: FirestoreUserRoleResult? = null,
  isLiveSyncActive: Boolean = false,
  region: RegionInfo,
  branding: BrandingConfig,
  stats: DashboardStats,
  publicKas: PublicKasSummary,
  recentLogs: List<LogAktivitasEntity>,
  kasSnapshotState: KasSnapshotUiState = KasSnapshotUiState.Idle,
  onOpenModule: (RtModule) -> Unit,
  onOpenUsersSettings: () -> Unit,
  onExportKasCsv: () -> Pair<String, ByteArray>,
  onExportKasPdf: () -> Pair<String, ByteArray>,
  onExportFeedback: (String, Boolean) -> Unit,
) {
  val role = navigationOptions.effectiveRole
  val localRole = UserRole.fromKey(user.role)
  val visibleModules = navigationOptions.visibleModules
  val todayText = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID")).format(Date())

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 18.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    // Welcome Banner
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = ChampagneGold.copy(alpha = 0.12f),
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, GoldBorderMedium),
        ) {
          Text(
            text = role.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = ChampagneGoldBright,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
        Text(
          text = todayText,
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
        )
      }

      Text(
        text = "${branding.dashboardWelcomePrefix}, ${user.nama}",
        style = MaterialTheme.typography.displaySmall,
        color = IvoryText,
      )
      Text(
        text = "Kelola lingkungan ${region.namaRt} melalui ${branding.dashboardPlatformTitle}.",
        style = MaterialTheme.typography.bodyMedium,
        color = WarmMuted,
      )
    }

    if (localRole != UserRole.WARGA && isLiveSyncActive && firestoreUserRole?.role == UserRole.WARGA) {
      Surface(
        color = AmberGoldBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("pending_cloud_role_banner"),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "Menunggu Konfirmasi Peran Cloud (${localRole.label})",
            style = MaterialTheme.typography.titleSmall,
            color = AmberGold,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "Perangkat Google ini masih tercatat sebagai Warga di Cloud Live RT. Minta Super Admin memilih peran ${localRole.label} pada perangkat Anda di menu Kelola Akun → Perangkat Google Terhubung agar menu dan sinkronisasi pengurus aktif real-time.",
            style = MaterialTheme.typography.bodySmall,
            color = IvoryText,
          )
        }
      }
    }

    // 4 Stat Cards (2x2 on compact, 4x1 on wide)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val cols = if (maxWidth >= 720.dp) 4 else 2
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (cols == 4) {
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Total Warga", stats.totalWarga, "Terdata di E-Demografi", Icons.Rounded.Groups, Modifier.weight(1f))
            StatCard("Pengajuan Surat", stats.pengajuanAktif, "Permohonan aktif", Icons.Rounded.Description, Modifier.weight(1f))
            StatCard("Pengaduan", stats.aduanAktif, "Perlu tindak lanjut", Icons.Rounded.ReportProblem, Modifier.weight(1f))
            StatCard("Kegiatan", stats.totalKegiatan, "Agenda komunitas", Icons.Rounded.Campaign, Modifier.weight(1f))
          }
        } else {
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Total Warga", stats.totalWarga, "Terdata di E-Demografi", Icons.Rounded.Groups, Modifier.weight(1f))
            StatCard("Pengajuan Surat", stats.pengajuanAktif, "Permohonan aktif", Icons.Rounded.Description, Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Pengaduan", stats.aduanAktif, "Perlu tindak lanjut", Icons.Rounded.ReportProblem, Modifier.weight(1f))
            StatCard("Kegiatan", stats.totalKegiatan, "Agenda komunitas", Icons.Rounded.Campaign, Modifier.weight(1f))
          }
        }
      }
    }

    // Visual Cash Summary on Dashboard if permitted
    if (RolePermissions.hasPermission(role, "kas.read")) {
      val kasSubtitle = when {
        publicKas.pendingCount > 0 && RolePermissions.canApproveFinance(role) ->
          "Ada ${publicKas.pendingCount} transaksi menunggu persetujuan Anda di modul E-Finance."
        kasSnapshotState is KasSnapshotUiState.Ready && kasSnapshotState.snapshot.updatedByName.isNotBlank() ->
          "${branding.kasPublicSubtitle} · Snapshot Firestore oleh ${kasSnapshotState.snapshot.updatedByName}."
        kasSnapshotState is KasSnapshotUiState.Error ->
          "${branding.kasPublicSubtitle} · Mode lokal (${kasSnapshotState.message})."
        else -> branding.kasPublicSubtitle
      }
      RealtimeKasDashboardCard(
        summary = publicKas,
        kickerLabel = branding.kasKickerLabel,
        title = branding.kasPublicTitle,
        subtitle = kasSubtitle,
        maxRecentItems = 3,
      )
    }

    if (navigationOptions.showKasExportTools) {
      SuperAdminKasExportCard(
        onGenerateCsv = onExportKasCsv,
        onGeneratePdf = onExportKasPdf,
        onFeedback = onExportFeedback,
      )
    }

    // Layanan Digital Grid
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "LAYANAN DIGITAL (${visibleModules.size} MODUL)",
        style = MaterialTheme.typography.labelMedium,
        color = ChampagneGoldLight,
      )
      if (navigationOptions.showQuickManageShortcut) {
        Text(
          text = "Kelola Akun →",
          style = MaterialTheme.typography.labelMedium,
          color = ChampagneGoldBright,
          modifier = Modifier.clickable(onClick = onOpenUsersSettings),
        )
      }
    }

    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      maxItemsInEachRow = 3,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      visibleModules.forEach { module ->
        AurumCard(
          modifier = Modifier
            .weight(1f, fill = true)
            .width(150.dp)
            .testTag("module_card_${module.key}"),
          cornerRadius = 14.dp,
          onClick = { onOpenModule(module) },
          contentPadding = PaddingValues(14.dp),
        ) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(ChampagneGold.copy(alpha = 0.14f))
              .border(1.dp, GoldBorderSubtle, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = moduleIcon(module),
              contentDescription = module.title,
              tint = ChampagneGoldLight,
              modifier = Modifier.size(20.dp),
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = module.title,
            style = MaterialTheme.typography.titleSmall,
            color = IvoryText,
            maxLines = 1,
          )
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text = module.shortDesc,
            style = MaterialTheme.typography.bodySmall,
            color = WarmMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    // Aktivitas Terbaru + Info Wilayah
    AurumCard(modifier = Modifier.fillMaxWidth()) {
      Text(
        text = "Aktivitas Terbaru",
        style = MaterialTheme.typography.titleMedium,
        color = ChampagneGoldBright,
      )
      Spacer(modifier = Modifier.height(10.dp))
      if (recentLogs.isEmpty()) {
        Text(
          text = "Belum ada log aktivitas yang dapat ditampilkan untuk peran Anda.",
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
        )
      } else {
        recentLogs.take(5).forEachIndexed { idx, log ->
          Column(modifier = Modifier.padding(vertical = 6.dp)) {
            Text(
              text = log.aktivitas,
              style = MaterialTheme.typography.bodyMedium,
              color = IvoryText,
              fontWeight = FontWeight.SemiBold,
            )
            val sub = buildString {
              if (log.keterangan.isNotBlank()) append("${log.keterangan} · ")
              append(log.tanggal)
            }
            Text(
              text = sub,
              style = MaterialTheme.typography.bodySmall,
              color = WarmMuted,
            )
          }
          if (idx < recentLogs.take(5).lastIndex) {
            HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
          }
        }
      }
    }

    AurumCard(modifier = Modifier.fillMaxWidth()) {
      Text(
        text = "Informasi Wilayah",
        style = MaterialTheme.typography.titleMedium,
        color = ChampagneGoldBright,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = region.namaRt,
        style = MaterialTheme.typography.titleSmall,
        color = IvoryText,
      )
      Text(
        text = "Kelurahan ${region.kelurahan} · ${region.kota}",
        style = MaterialTheme.typography.bodySmall,
        color = WarmMuted,
      )
      Spacer(modifier = Modifier.height(10.dp))
      Surface(
        color = ChampagneGold.copy(alpha = 0.08f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, GoldBorderSubtle),
      ) {
        Text(
          text = branding.dashboardRegionSummary,
          style = MaterialTheme.typography.bodySmall,
          color = ChampagneGoldLight,
          modifier = Modifier.padding(12.dp),
        )
      }
    }
  }
}

@Composable
private fun StatCard(
  label: String,
  value: Int,
  note: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
) {
  AurumCard(
    modifier = modifier,
    cornerRadius = 15.dp,
    showDecorativeRings = true,
    contentPadding = PaddingValues(15.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = WarmMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Box(
        modifier = Modifier
          .size(32.dp)
          .clip(RoundedCornerShape(9.dp))
          .background(ChampagneGold.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = ChampagneGoldLight,
          modifier = Modifier.size(17.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(10.dp))
    Text(
      text = value.toString(),
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.Bold,
      style = MaterialTheme.typography.displaySmall,
      color = IvoryText,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = note,
      style = MaterialTheme.typography.bodySmall,
      color = WarmMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
