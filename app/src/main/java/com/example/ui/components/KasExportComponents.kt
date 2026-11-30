package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.KasExportManager
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldLight
import com.example.ui.theme.GoldBorderMedium
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.WarmMuted

private enum class KasExportFormat(
  val label: String,
  val mimeType: String,
) {
  CSV("CSV", "text/csv"),
  PDF("PDF", "application/pdf"),
}

@Composable
fun SuperAdminKasExportCard(
  onGenerateCsv: () -> Pair<String, ByteArray>,
  onGeneratePdf: () -> Pair<String, ByteArray>,
  onFeedback: (message: String, isError: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var pendingDialogFormat by remember { mutableStateOf<KasExportFormat?>(null) }
  var pendingSaveBytes by remember { mutableStateOf<ByteArray?>(null) }
  var pendingSaveFormat by remember { mutableStateOf<KasExportFormat?>(null) }

  val createCsvLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/csv"),
  ) { uri ->
    val bytes = pendingSaveBytes
    pendingSaveBytes = null
    if (uri != null && bytes != null) {
      runCatching {
        KasExportManager.writeBytesToUri(context, uri, bytes)
      }.onSuccess {
        onFeedback("Arsip Realtime Kas RT (CSV) berhasil disimpan.", false)
      }.onFailure { err ->
        onFeedback(err.message ?: "Gagal menyimpan file CSV.", true)
      }
    }
    pendingSaveFormat = null
  }

  val createPdfLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/pdf"),
  ) { uri ->
    val bytes = pendingSaveBytes
    pendingSaveBytes = null
    if (uri != null && bytes != null) {
      runCatching {
        KasExportManager.writeBytesToUri(context, uri, bytes)
      }.onSuccess {
        onFeedback("Arsip Realtime Kas RT (PDF) berhasil disimpan.", false)
      }.onFailure { err ->
        onFeedback(err.message ?: "Gagal menyimpan file PDF.", true)
      }
    }
    pendingSaveFormat = null
  }

  fun shareExport(format: KasExportFormat) {
    runCatching {
      val (fileName, bytes) = when (format) {
        KasExportFormat.CSV -> onGenerateCsv()
        KasExportFormat.PDF -> onGeneratePdf()
      }
      val uri = KasExportManager.createShareFileUri(context, fileName, bytes)
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = format.mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Arsip Laporan Realtime Kas RT ($fileName)")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(Intent.createChooser(intent, "Bagikan Laporan Kas RT (${format.label})"))
    }.onSuccess {
      onFeedback("File ${format.label} siap dibagikan untuk laporan/arsip.", false)
    }.onFailure { err ->
      onFeedback(err.message ?: "Gagal membuat file ${format.label}.", true)
    }
  }

  fun saveToDevice(format: KasExportFormat) {
    runCatching {
      val (fileName, bytes) = when (format) {
        KasExportFormat.CSV -> onGenerateCsv()
        KasExportFormat.PDF -> onGeneratePdf()
      }
      pendingSaveBytes = bytes
      pendingSaveFormat = format
      when (format) {
        KasExportFormat.CSV -> createCsvLauncher.launch(fileName)
        KasExportFormat.PDF -> createPdfLauncher.launch(fileName)
      }
    }.onFailure { err ->
      pendingSaveBytes = null
      pendingSaveFormat = null
      onFeedback(err.message ?: "Gagal menyiapkan file ${format.label}.", true)
    }
  }

  AurumCard(
    modifier = modifier.fillMaxWidth(),
    cornerRadius = 18.dp,
    borderColor = GoldBorderMedium,
    contentPadding = PaddingValues(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(11.dp))
          .background(ChampagneGold.copy(alpha = 0.14f))
          .border(1.dp, GoldBorderSubtle, RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.SaveAlt,
          contentDescription = null,
          tint = ChampagneGoldBright,
          modifier = Modifier.size(20.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "ARSIP & LAPORAN SUPER ADMIN",
          style = MaterialTheme.typography.labelSmall,
          color = ChampagneGold,
        )
        Text(
          text = "Ekspor Realtime Kas RT",
          style = MaterialTheme.typography.titleMedium,
          color = ChampagneGoldBright,
        )
        Text(
          text = "Simpan ke perangkat atau bagikan rekap saldo & seluruh transaksi ke CSV atau PDF.",
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      AurumOutlinedButton(
        text = "Ekspor CSV",
        onClick = { pendingDialogFormat = KasExportFormat.CSV },
        modifier = Modifier
          .weight(1f)
          .testTag("export_kas_csv_button"),
      )
      AurumGoldButton(
        text = "Ekspor PDF",
        onClick = { pendingDialogFormat = KasExportFormat.PDF },
        modifier = Modifier
          .weight(1f)
          .testTag("export_kas_pdf_button"),
      )
    }
  }

  pendingDialogFormat?.let { format ->
    AlertDialog(
      onDismissRequest = { pendingDialogFormat = null },
      containerColor = ObsidianSurfaceElevated,
      titleContentColor = ChampagneGoldBright,
      textContentColor = IvoryText,
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = if (format == KasExportFormat.PDF) Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
            contentDescription = null,
            tint = ChampagneGoldBright,
          )
          Text(
            text = "Ekspor Kas RT (${format.label})",
            style = MaterialTheme.typography.headlineSmall,
          )
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Pilih cara penyimpanan atau pengiriman arsip Realtime Kas RT format ${format.label}:",
            style = MaterialTheme.typography.bodySmall,
            color = WarmMuted,
          )
          Surface(
            color = ChampagneGold.copy(alpha = 0.14f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, GoldBorderMedium),
            onClick = {
              pendingDialogFormat = null
              saveToDevice(format)
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("export_save_device_button"),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(Icons.Rounded.SaveAlt, contentDescription = null, tint = ChampagneGoldBright)
              Column {
                Text(
                  text = "Simpan File ke Perangkat",
                  style = MaterialTheme.typography.titleSmall,
                  color = ChampagneGoldBright,
                )
                Text(
                  text = "Simpan ke folder Downloads, Dokumen, atau Google Drive",
                  style = MaterialTheme.typography.bodySmall,
                  color = WarmMuted,
                )
              }
            }
          }

          Surface(
            color = ObsidianSurfaceElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, GoldBorderSubtle),
            onClick = {
              pendingDialogFormat = null
              shareExport(format)
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("export_share_button"),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(Icons.Rounded.Share, contentDescription = null, tint = ChampagneGoldLight)
              Column {
                Text(
                  text = "Bagikan / Kirim Arsip",
                  style = MaterialTheme.typography.titleSmall,
                  color = IvoryText,
                )
                Text(
                  text = "Kirim langsung via WhatsApp, Email, atau aplikasi lain",
                  style = MaterialTheme.typography.bodySmall,
                  color = WarmMuted,
                )
              }
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { pendingDialogFormat = null }) {
          Text("Batal", color = WarmMuted)
        }
      },
    )
  }
}
