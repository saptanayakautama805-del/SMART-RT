package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppUpdateInfo
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldLight
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GoldBorderMedium
import com.example.ui.theme.GoldBorderStrong
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianInput
import com.example.ui.theme.WarmMuted

@Composable
fun AppUpdateBannerCard(
  update: AppUpdateInfo,
  onDownloadUpdate: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AurumCard(
    modifier = modifier.fillMaxWidth(),
    borderColor = GoldBorderStrong,
    contentPadding = PaddingValues(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        color = ChampagneGold.copy(alpha = 0.16f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GoldBorderMedium),
      ) {
        Icon(
          imageVector = Icons.Rounded.SystemUpdate,
          contentDescription = "Pembaruan Aplikasi",
          tint = ChampagneGoldBright,
          modifier = Modifier.padding(10.dp).size(22.dp),
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "PEMBARUAN APK TERSEDIA · v${update.latestVersionName}",
          style = MaterialTheme.typography.labelSmall,
          color = ChampagneGoldBright,
        )
        Text(
          text = "Versi baru SMART RT (Build ${update.latestVersionCode}) telah dirilis di GitHub.",
          style = MaterialTheme.typography.titleSmall,
          color = IvoryText,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Versi terpasang saat ini: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}). Instalasi menimpa aplikasi langsung tanpa menghapus data.",
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
        )
      }
      IconButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("dismiss_update_banner"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = "Tutup pemberitahuan update",
          tint = WarmMuted,
        )
      }
    }
    Spacer(modifier = Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      AurumGoldButton(
        text = "Perbarui APK Sekarang",
        onClick = onDownloadUpdate,
        modifier = Modifier
          .weight(1f)
          .testTag("download_apk_update_button"),
      )
      AurumOutlinedButton(
        text = "Nanti",
        onClick = onDismiss,
      )
    }
  }
}

@Composable
fun AppUpdateSettingsCard(
  configuredRepo: String,
  availableUpdate: AppUpdateInfo?,
  isChecking: Boolean,
  statusMessage: String?,
  onSaveRepo: (String) -> Unit,
  onCheckNow: () -> Unit,
  onDownloadUpdate: (AppUpdateInfo) -> Unit,
  onBackupData: (() -> Unit)? = null,
  onRestoreData: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  var repoInput by remember(configuredRepo) { mutableStateOf(configuredRepo) }

  AurumCard(
    modifier = modifier.fillMaxWidth(),
    borderColor = GoldBorderMedium,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = ChampagneGoldLight)
      Text(
        text = "Pembaruan APK Otomatis (GitHub Push)",
        style = MaterialTheme.typography.titleMedium,
        color = ChampagneGoldBright,
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = "Setiap kali Anda push pembaruan ke GitHub, GitHub Actions otomatis merilis versi APK baru. Aplikasi warga akan memeriksa pembaruan secara otomatis saat dibuka dan lewat notifikasi latar belakang.",
      style = MaterialTheme.typography.bodySmall,
      color = WarmMuted,
    )
    Spacer(modifier = Modifier.height(10.dp))

    Surface(
      color = ObsidianInput,
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, GoldBorderSubtle),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = "Versi Terpasang: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
          fontFamily = JetBrainsMonoFontFamily,
          style = MaterialTheme.typography.bodySmall,
          color = ChampagneGoldLight,
        )
        Text(
          text = "Repo Terhubung: ${configuredRepo.ifBlank { "Belum diatur / otomatis saat build di GitHub" }}",
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
        )
      }
    }

    if (!statusMessage.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = statusMessage,
        style = MaterialTheme.typography.bodySmall,
        color = if (availableUpdate != null) ChampagneGoldBright else EmeraldGreen,
      )
    }

    Spacer(modifier = Modifier.height(10.dp))
    OutlinedTextField(
      value = repoInput,
      onValueChange = { repoInput = it },
      label = { Text("Repositori GitHub (contoh: namauser/SMART-RT)") },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("github_repo_input"),
      shape = RoundedCornerShape(12.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ChampagneGold,
        unfocusedBorderColor = GoldBorderSubtle,
        focusedTextColor = IvoryText,
        unfocusedTextColor = IvoryText,
        focusedLabelColor = ChampagneGoldLight,
        unfocusedLabelColor = WarmMuted,
        focusedContainerColor = ObsidianInput,
        unfocusedContainerColor = ObsidianInput,
      ),
    )

    Spacer(modifier = Modifier.height(12.dp))
    if (isChecking) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
      ) {
        CircularProgressIndicator(color = ChampagneGold, modifier = Modifier.size(28.dp))
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AurumGoldButton(
          text = "Simpan & Cek Update",
          onClick = { onSaveRepo(repoInput) },
          modifier = Modifier.weight(1f),
        )
        AurumOutlinedButton(
          text = "Cek Sekarang",
          onClick = onCheckNow,
          modifier = Modifier.weight(1f),
        )
      }
    }

    if (availableUpdate != null) {
      Spacer(modifier = Modifier.height(10.dp))
      AurumGoldButton(
        text = "Unduh APK v${availableUpdate.latestVersionName} (Build ${availableUpdate.latestVersionCode})",
        onClick = { onDownloadUpdate(availableUpdate) },
        modifier = Modifier.fillMaxWidth(),
      )
    }

    if (onBackupData != null && onRestoreData != null) {
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = "Pembaruan dengan tanda tangan sama otomatis menimpa aplikasi tanpa menghapus data. Simpan cadangan lokal sebelum beralih APK jika perangkat meminta uninstall.",
        style = MaterialTheme.typography.bodySmall,
        color = WarmMuted,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AurumOutlinedButton(
          text = "Cadangkan (.json)",
          onClick = onBackupData,
          modifier = Modifier
            .weight(1f)
            .testTag("backup_local_json_button"),
        )
        AurumOutlinedButton(
          text = "Pulihkan (.json)",
          onClick = onRestoreData,
          modifier = Modifier
            .weight(1f)
            .testTag("restore_local_json_button"),
        )
      }
    }
  }
}
