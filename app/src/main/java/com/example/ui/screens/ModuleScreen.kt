package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KasTransaksiEntity
import com.example.data.KegiatanEntity
import com.example.data.LingkunganEntity
import com.example.data.LogAktivitasEntity
import com.example.data.PengaduanEntity
import com.example.data.PengajuanSuratEntity
import com.example.data.PengumumanEntity
import com.example.data.PollPresentation
import com.example.data.PollingEntity
import com.example.data.PublicKasSummary
import com.example.data.RolePermissions
import com.example.data.RtModule
import com.example.data.SecurityUtils
import com.example.data.SosLaporanEntity
import com.example.data.UmkmEntity
import com.example.data.UserEntity
import com.example.data.UserRole
import com.example.data.WargaEntity
import com.example.ui.components.AurumCard
import com.example.ui.components.AurumGoldButton
import com.example.ui.components.AurumOutlinedButton
import com.example.ui.components.AurumStatusBadge
import com.example.ui.components.RealtimeKasDashboardCard
import com.example.ui.components.SuperAdminKasExportCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldLight
import com.example.ui.theme.CoralRed
import com.example.ui.theme.CoralRedBg
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldGreenBg
import com.example.ui.theme.GoldBorderMedium
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianInput
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.WarmMuted

@Composable
fun ModuleScreen(
  module: RtModule,
  user: UserEntity,
  effectiveRole: UserRole = UserRole.fromKey(user.role),
  publicKas: PublicKasSummary,
  wargaList: List<WargaEntity>,
  suratList: List<PengajuanSuratEntity>,
  kasList: List<KasTransaksiEntity>,
  sosList: List<SosLaporanEntity>,
  lingkunganList: List<LingkunganEntity>,
  pengaduanList: List<PengaduanEntity>,
  pollList: List<PollPresentation>,
  pengumumanList: List<PengumumanEntity>,
  kegiatanList: List<KegiatanEntity>,
  umkmList: List<UmkmEntity>,
  logsList: List<LogAktivitasEntity>,
  onSaveWarga: (WargaEntity, Boolean, () -> Unit) -> Unit,
  onDeleteWarga: (String) -> Unit,
  onSaveSurat: (PengajuanSuratEntity, Boolean, () -> Unit) -> Unit,
  onDeleteSurat: (String) -> Unit,
  onSaveKas: (KasTransaksiEntity, Boolean, () -> Unit) -> Unit,
  onApproveKas: (String, Boolean) -> Unit,
  onDeleteKas: (String) -> Unit = {},
  onSaveSos: (SosLaporanEntity, Boolean, () -> Unit) -> Unit,
  onDeleteSos: (String) -> Unit,
  onSaveLingkungan: (LingkunganEntity, Boolean, () -> Unit) -> Unit,
  onDeleteLingkungan: (String) -> Unit,
  onSavePengaduan: (PengaduanEntity, Boolean, () -> Unit) -> Unit,
  onDeletePengaduan: (String) -> Unit,
  onSavePolling: (PollingEntity, Boolean, () -> Unit) -> Unit,
  onDeletePolling: (String) -> Unit,
  onCastVote: (String, String) -> Unit,
  onSavePengumuman: (String, String, String, () -> Unit) -> Unit,
  onSaveKegiatan: (KegiatanEntity, Boolean, () -> Unit) -> Unit,
  onDeleteKegiatan: (String) -> Unit,
  onSaveUmkm: (UmkmEntity, Boolean, () -> Unit) -> Unit,
  onDeleteUmkm: (String) -> Unit,
  onBuildCsv: (RtModule) -> String,
  onExportKasCsv: () -> Pair<String, ByteArray>,
  onExportKasPdf: () -> Pair<String, ByteArray>,
  onExportFeedback: (String, Boolean) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val role = effectiveRole
  val canCreate = RolePermissions.canCreate(role, module)
  val canEdit = RolePermissions.canEdit(role, module)
  val canDelete = RolePermissions.canDelete(role, module)
  val canApproveFinance = module == RtModule.FINANCE && RolePermissions.canApproveFinance(role)

  var searchQuery by remember(module) { mutableStateOf("") }
  var financeFilter by remember(module) { mutableStateOf("Semua") }
  var demografiFilter by remember(module) { mutableStateOf("Semua") }

  // Active modal states
  var showAddEditDialog by remember(module) { mutableStateOf(false) }
  var showAnnouncementDialog by remember(module) { mutableStateOf(false) }
  var editWarga by remember { mutableStateOf<WargaEntity?>(null) }
  var editSurat by remember { mutableStateOf<PengajuanSuratEntity?>(null) }
  var editKas by remember { mutableStateOf<KasTransaksiEntity?>(null) }
  var editSos by remember { mutableStateOf<SosLaporanEntity?>(null) }
  var editLingkungan by remember { mutableStateOf<LingkunganEntity?>(null) }
  var editPengaduan by remember { mutableStateOf<PengaduanEntity?>(null) }
  var editPolling by remember { mutableStateOf<PollingEntity?>(null) }
  var editKegiatan by remember { mutableStateOf<KegiatanEntity?>(null) }
  var editUmkm by remember { mutableStateOf<UmkmEntity?>(null) }
  var pendingDeleteConfirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

  fun openNewForm() {
    editWarga = null
    editSurat = null
    editKas = null
    editSos = null
    editLingkungan = null
    editPengaduan = null
    editPolling = null
    editKegiatan = null
    editUmkm = null
    showAddEditDialog = true
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 18.dp, vertical = 18.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Module Header
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("module_back_button")) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Kembali ke Dashboard",
          tint = ChampagneGoldBright,
        )
      }
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(ChampagneGold.copy(alpha = 0.14f))
          .border(1.dp, GoldBorderMedium, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = moduleIcon(module),
          contentDescription = null,
          tint = ChampagneGoldBright,
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = module.title,
          style = MaterialTheme.typography.headlineMedium,
          color = ChampagneGoldBright,
        )
        Text(
          text = module.shortDesc,
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
        )
      }
    }

    // Special module notices (matching Code.gs / HTML)
    val noticeText = when (module) {
      RtModule.DEMOGRAFI -> if (role == UserRole.WARGA) {
        "Profil Warga Mandiri · Anda dapat memeriksa data kependudukan Anda dan memperbarui nomor HP serta alamat domisili aktif."
      } else null
      RtModule.FINANCE -> if (role == UserRole.WARGA) {
        "Transparansi Kas RT · Menampilkan seluruh pemasukan dan pengeluaran yang telah diperiksa serta disetujui Ketua RT / Super Admin."
      } else {
        "Transaksi baru berstatus Menunggu. Ketua RT atau Super Admin harus memeriksa dan menyetujuinya sebelum masuk ke Realtime Kas RT. Hanya Super Admin yang dapat menghapus catatan kas jika terjadi kesalahan penulisan."
      }
      RtModule.SECURITY ->
        "Laporan E-Security tersimpan dan diteruskan ke pengurus. Untuk keadaan darurat mendesak, segera hubungi pengurus atau layanan darurat setempat."
      RtModule.SERVICE ->
        "Modul ini mencatat pengajuan layanan dan status pemrosesan administrasi surat warga."
      RtModule.MONITORING ->
        "E-Monitoring bersifat baca-saja. Seluruh aktivitas pengguna dicatat otomatis sebagai jejak audit."
      else -> null
    }
    if (noticeText != null) {
      Surface(
        color = ChampagneGold.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GoldBorderSubtle),
      ) {
        Text(
          text = noticeText,
          style = MaterialTheme.typography.bodySmall,
          color = ChampagneGoldLight,
          modifier = Modifier.padding(12.dp),
        )
      }
    }

    // E-Demografi Summary / Warga Self-Profile Card
    if (module == RtModule.DEMOGRAFI) {
      if (role == UserRole.WARGA) {
        val myWarga = wargaList.firstOrNull()
        AurumCard(modifier = Modifier.fillMaxWidth(), borderColor = GoldBorderMedium) {
          Text(
            text = "PROFIL WARGA SAYA",
            style = MaterialTheme.typography.labelMedium,
            color = ChampagneGoldLight,
          )
          Spacer(modifier = Modifier.height(8.dp))
          if (myWarga == null) {
            Text(
              text = "Akun Anda belum ditautkan ke data WargaID oleh Super Admin. Hubungi pengurus RT untuk penautan data.",
              style = MaterialTheme.typography.bodySmall,
              color = WarmMuted,
            )
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                  text = myWarga.nama,
                  style = MaterialTheme.typography.titleMedium,
                  color = ChampagneGoldBright,
                )
                Text(
                  text = "${myWarga.wargaId} · ${myWarga.blok}",
                  fontFamily = JetBrainsMonoFontFamily,
                  style = MaterialTheme.typography.bodySmall,
                  color = WarmMuted,
                )
              }
              AurumStatusBadge(status = myWarga.statusKependudukan)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "No. HP: ${myWarga.noHp}",
              style = MaterialTheme.typography.bodySmall,
              color = IvoryText,
            )
            Text(
              text = "Alamat: ${myWarga.alamat}",
              style = MaterialTheme.typography.bodySmall,
              color = IvoryText,
            )
            Spacer(modifier = Modifier.height(10.dp))
            AurumOutlinedButton(
              text = "Perbarui No. HP / Alamat",
              onClick = {
                editWarga = myWarga
                showAddEditDialog = true
              },
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      } else {
        val total = wargaList.size
        val tetap = wargaList.count { it.statusKependudukan.equals("Tetap", ignoreCase = true) }
        val kontrak = wargaList.count { it.statusKependudukan.equals("Kontrak", ignoreCase = true) }
        val blokCount = wargaList.map { it.blok.trim().uppercase() }.filter { it.isNotEmpty() }.distinct().size
        AurumCard(modifier = Modifier.fillMaxWidth(), borderColor = GoldBorderMedium) {
          Text(
            text = "RINGKASAN E-DEMOGRAFI",
            style = MaterialTheme.typography.labelMedium,
            color = ChampagneGoldLight,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            DemografiMiniStat("Total Warga", total.toString(), Modifier.weight(1f))
            DemografiMiniStat("Tetap", tetap.toString(), Modifier.weight(1f))
            DemografiMiniStat("Kontrak", kontrak.toString(), Modifier.weight(1f))
            DemografiMiniStat("Blok", blokCount.toString(), Modifier.weight(1f))
          }
        }
      }
    }

    // E-Finance Visual Summary Card
    if (module == RtModule.FINANCE) {
      RealtimeKasDashboardCard(
        summary = publicKas,
        title = "Dashboard Kas RT",
        subtitle = "Grafik dana disetujui & riwayat arus kas terkini.",
        maxRecentItems = 4,
      )
      if (role == UserRole.SUPER_ADMIN) {
        SuperAdminKasExportCard(
          onGenerateCsv = onExportKasCsv,
          onGeneratePdf = onExportKasPdf,
          onFeedback = onExportFeedback,
        )
      }
    }

    // E-Community Pengumuman Section
    if (module == RtModule.COMMUNITY) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "PENGUMUMAN WARGA",
          style = MaterialTheme.typography.labelMedium,
          color = ChampagneGoldLight,
        )
        if (RolePermissions.canWriteAnnouncement(role)) {
          AurumOutlinedButton(
            text = "+ Pengumuman",
            onClick = { showAnnouncementDialog = true },
          )
        }
      }
      if (pengumumanList.isEmpty()) {
        AurumCard(modifier = Modifier.fillMaxWidth()) {
          Text("Belum ada pengumuman yang diterbitkan.", style = MaterialTheme.typography.bodySmall, color = WarmMuted)
        }
      } else {
        pengumumanList.forEach { ann ->
          AurumCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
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
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = ann.isi, style = MaterialTheme.typography.bodySmall, color = IvoryText)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "${SecurityUtils.formatDisplayDate(ann.tanggal)} · ${ann.pembuat}",
              style = MaterialTheme.typography.labelSmall,
              color = WarmMuted,
            )
          }
        }
      }
    }

    // E-Democracy Interactive Polling Cards
    if (module == RtModule.DEMOCRACY) {
      Text(
        text = "POLLING & PARTISIPASI WARGA",
        style = MaterialTheme.typography.labelMedium,
        color = ChampagneGoldLight,
      )
      if (pollList.isEmpty()) {
        AurumCard(modifier = Modifier.fillMaxWidth()) {
          Text("Belum ada polling warga.", style = MaterialTheme.typography.bodySmall, color = WarmMuted)
        }
      } else {
        pollList.forEach { presentation ->
          PollInteractiveCard(
            presentation = presentation,
            role = role,
            onVote = { option -> onCastVote(presentation.poll.pollingId, option) },
            onEdit = if (canEdit) {
              {
                editPolling = presentation.poll
                showAddEditDialog = true
              }
            } else null,
            onDelete = if (canDelete) {
              {
                pendingDeleteConfirm = presentation.poll.judul to {
                  onDeletePolling(presentation.poll.pollingId)
                }
              }
            } else null,
          )
        }
      }
    }

    // Toolbar: Search + CSV Export + Add Data
    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      label = { Text("Cari data dalam ${module.title}…") },
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ChampagneGold) },
      singleLine = true,
      colors = aurumFieldColors(),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("module_search_input"),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AurumOutlinedButton(
        text = "Ekspor CSV",
        onClick = {
          val csv = onBuildCsv(module)
          val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "Laporan ${module.title} - SMART RT")
            putExtra(Intent.EXTRA_TEXT, csv)
          }
          context.startActivity(Intent.createChooser(sendIntent, "Bagikan Laporan ${module.title}"))
        },
        modifier = Modifier.weight(1f),
      )
      if (canCreate) {
        AurumGoldButton(
          text = if (module == RtModule.DEMOCRACY) "+ Buat Polling" else "+ Tambah Data",
          onClick = { openNewForm() },
          modifier = Modifier
            .weight(1f)
            .testTag("module_add_button"),
        )
      }
    }

    if (module == RtModule.DEMOGRAFI && role != UserRole.WARGA) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf("Semua", "Tetap", "Kontrak", "Pindah").forEach { filter ->
          FilterChip(
            selected = demografiFilter == filter,
            onClick = { demografiFilter = filter },
            label = { Text(filter) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = ChampagneGold.copy(alpha = 0.22f),
              selectedLabelColor = ChampagneGoldBright,
              containerColor = ObsidianSurfaceElevated,
              labelColor = WarmMuted,
            ),
          )
        }
      }
    }

    if (module == RtModule.FINANCE && role != UserRole.WARGA) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf("Semua", "Menunggu", "Disetujui", "Ditolak").forEach { filter ->
          FilterChip(
            selected = financeFilter == filter,
            onClick = { financeFilter = filter },
            label = { Text(filter) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = ChampagneGold.copy(alpha = 0.22f),
              selectedLabelColor = ChampagneGoldBright,
              containerColor = ObsidianSurfaceElevated,
              labelColor = WarmMuted,
            ),
          )
        }
      }
    }

    // Module Items List
    val q = searchQuery.trim().lowercase()
    when (module) {
      RtModule.DEMOGRAFI -> {
        val items = wargaList.filter {
          val matchesQuery = q.isEmpty() || it.nama.lowercase().contains(q) || it.blok.lowercase().contains(q) ||
            it.alamat.lowercase().contains(q) || it.wargaId.lowercase().contains(q)
          val matchesFilter = role == UserRole.WARGA || demografiFilter == "Semua" ||
            it.statusKependudukan.equals(demografiFilter, ignoreCase = true)
          matchesQuery && matchesFilter
        }
        ModuleEmptyCheck(items.isEmpty())
        items.forEach { item ->
          ModuleDataCard(
            title = item.nama,
            subtitle = "${item.wargaId} · ${item.blok} · ${item.noHp}",
            body = item.alamat,
            status = item.statusKependudukan,
            footer = "Input: ${SecurityUtils.formatDisplayDate(item.tanggalInput)}",
            canEdit = canEdit,
            canDelete = canDelete,
            onEdit = { editWarga = item; showAddEditDialog = true },
            onDelete = { pendingDeleteConfirm = item.nama to { onDeleteWarga(item.wargaId) } },
          )
        }
      }

      RtModule.SERVICE -> {
        val items = suratList.filter {
          q.isEmpty() || it.jenisSurat.lowercase().contains(q) || it.keperluan.lowercase().contains(q) ||
            it.wargaId.lowercase().contains(q) || it.status.lowercase().contains(q)
        }
        ModuleEmptyCheck(items.isEmpty())
        items.forEach { item ->
          ModuleDataCard(
            title = item.jenisSurat,
            subtitle = "${item.pengajuanId} · Warga: ${item.wargaId}",
            body = item.keperluan + if (item.catatanPengurus.isNotBlank()) "\nCatatan: ${item.catatanPengurus}" else "",
            status = item.status,
            footer = "Diajukan: ${SecurityUtils.formatDisplayDate(item.tanggalPengajuan)}",
            canEdit = canEdit,
            canDelete = canDelete,
            onEdit = { editSurat = item; showAddEditDialog = true },
            onDelete = { pendingDeleteConfirm = item.jenisSurat to { onDeleteSurat(item.pengajuanId) } },
          )
        }
      }

      RtModule.FINANCE -> {
        val items = kasList.filter { tx ->
          val matchesQuery = q.isEmpty() || tx.kategori.lowercase().contains(q) ||
            tx.keterangan.lowercase().contains(q) || tx.keteranganPublik.lowercase().contains(q)
          val matchesFilter = financeFilter == "Semua" || tx.status.equals(financeFilter, ignoreCase = true)
          matchesQuery && matchesFilter
        }
        ModuleEmptyCheck(items.isEmpty())
        items.forEach { tx ->
          val isMasuk = tx.jenis.equals("Masuk", ignoreCase = true)
          val isPending = tx.status.lowercase() in setOf("", "menunggu", "pending")
          val canEditThis = canEdit && (role == UserRole.SUPER_ADMIN || isPending)
          AurumCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(15.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Top,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                  text = tx.kategori,
                  style = MaterialTheme.typography.titleSmall,
                  color = IvoryText,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${tx.transaksiId} · ${SecurityUtils.formatDisplayDate(tx.tanggal)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = WarmMuted,
                )
              }
              AurumStatusBadge(status = tx.status)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = (if (isMasuk) "+ " else "− ") + SecurityUtils.formatRupiah(tx.nominal),
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 18.sp,
              color = if (isMasuk) EmeraldGreen else CoralRed,
            )
            if (tx.keterangan.isNotBlank()) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(text = tx.keterangan, style = MaterialTheme.typography.bodySmall, color = IvoryText)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Publik: ${tx.keteranganPublik} · Petugas: ${tx.petugas}" +
                if (tx.diperiksaOleh.isNotBlank()) " · Diperiksa: ${tx.diperiksaOleh}" else "",
              style = MaterialTheme.typography.bodySmall,
              color = WarmMuted,
            )
            if (canEditThis || canDelete || (canApproveFinance && isPending)) {
              Spacer(modifier = Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (canEditThis) {
                  AurumOutlinedButton(
                    text = "Edit",
                    onClick = { editKas = tx; showAddEditDialog = true },
                  )
                }
                if (canDelete) {
                  IconButton(
                    onClick = {
                      pendingDeleteConfirm = "${tx.kategori} (${tx.transaksiId})" to {
                        onDeleteKas(tx.transaksiId)
                      }
                    },
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("delete_kas_button_${tx.transaksiId}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Delete,
                      contentDescription = "Hapus Catatan Kas",
                      tint = CoralRed,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
                if (canApproveFinance && isPending) {
                  Surface(
                    color = CoralRedBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CoralRed.copy(alpha = 0.35f)),
                    modifier = Modifier
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { onApproveKas(tx.transaksiId, false) },
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(Icons.Rounded.Close, contentDescription = null, tint = CoralRed, modifier = Modifier.size(16.dp))
                      Text("Tolak", style = MaterialTheme.typography.labelLarge, color = CoralRed)
                    }
                  }
                  Surface(
                    color = EmeraldGreenBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.35f)),
                    modifier = Modifier
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { onApproveKas(tx.transaksiId, true) },
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(Icons.Rounded.Check, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(16.dp))
                      Text("Setujui", style = MaterialTheme.typography.labelLarge, color = EmeraldGreen)
                    }
                  }
                }
              }
            }
          }
        }
      }

      RtModule.SECURITY -> {
        val items = sosList.filter {
          q.isEmpty() || it.lokasi.lowercase().contains(q) || it.keterangan.lowercase().contains(q) ||
            it.nama.lowercase().contains(q)
        }
        ModuleEmptyCheck(items.isEmpty())
        items.forEach { item ->
          ModuleDataCard(
            title = item.lokasi,
            subtitle = "${item.sosId} · ${item.nama.ifBlank { item.wargaId }} · ${item.noHp}",
            body = item.keterangan,
            status = item.status,
            footer = "Tanggal: ${SecurityUtils.formatDisplayDate(item.tanggal)}",
            canEdit = canEdit,
            canDelete = canDelete,
            onEdit = { editSos = item; showAddEditDialog = true },
            onDelete = { pendingDeleteConfirm = item.lokasi to { onDeleteSos(item.sosId) } },
          )
        }
      }

      RtModule.ENVIRONMENT -> {
        val items = lingkunganList.filter {
          q.isEmpty() || it.jenisLaporan.lowercase().contains(q) || it.keterangan.lowercase().contains(q)
        }
        ModuleEmptyCheck(items.isEmpty())
        items.forEach { item ->
          ModuleDataCard(
            title = item.jenisLaporan,
            subtitle = "${item.laporanId} · Warga: ${item.wargaId.ifBlank { "-" }}",
            body = item.keterangan,
            status = item.status,
            footer = "Tanggal: ${SecurityUtils.formatDisplayDate(item.tanggal)}",
            canEdit = canEdit,
            canDelete = canDelete,
            onEdit = { editLingkungan = item; showAddEditDialog = true },
            onDelete = { pendingDeleteConfirm = item.jenisLaporan to { onDeleteLingkungan(item.laporanId) } },
          )
        }
      }

      RtModule.COMPLAINT -> {
        val items = pengaduanList.filter {
          q.isEmpty() || it.judul.lowercase().contains(q) || it.isi.lowercase().contains(q) ||
            it.tanggapan.lowercase().contains(q)
        }
        ModuleEmptyCheck(items.isEmpty())
        items.forEach { item ->
          ModuleDataCard(
            title = item.judul,
            subtitle = "${item.aduanId} · Warga: ${item.wargaId.ifBlank { "-" }}",
            body = item.isi + if (item.tanggapan.isNotBlank()) "\nTanggapan: ${item.tanggapan}" else "",
            status = item.status,
            footer = "Tanggal: ${SecurityUtils.formatDisplayDate(item.tanggal)}",
            canEdit = canEdit,
            canDelete = canDelete,
            onEdit = { editPengaduan = item; showAddEditDialog = true },
            onDelete = { pendingDeleteConfirm = item.judul to { onDeletePengaduan(item.aduanId) } },
          )
        }
      }

      RtModule.DEMOCRACY -> {
        // Rendered interactively above via PollInteractiveCard
      }

      RtModule.COMMUNITY -> {
        Text(
          text = "AGENDA & KEGIATAN",
          style = MaterialTheme.typography.labelMedium,
          color = ChampagneGoldLight,
        )
        val items = kegiatanList.filter {
          q.isEmpty() || it.namaKegiatan.lowercase().contains(q) || it.deskripsi.lowercase().contains(q) ||
            it.lokasi.lowercase().contains(q)
        }
        ModuleEmptyCheck(items.isEmpty())
        items.forEach { item ->
          ModuleDataCard(
            title = item.namaKegiatan,
            subtitle = "${item.kegiatanId} · ${item.lokasi}",
            body = item.deskripsi,
            status = item.status,
            footer = "Jadwal: ${SecurityUtils.formatDisplayDate(item.tanggal)}",
            canEdit = canEdit,
            canDelete = canDelete,
            onEdit = { editKegiatan = item; showAddEditDialog = true },
            onDelete = { pendingDeleteConfirm = item.namaKegiatan to { onDeleteKegiatan(item.kegiatanId) } },
          )
        }
      }

      RtModule.UMKM -> {
        val items = umkmList.filter {
          q.isEmpty() || it.namaUsaha.lowercase().contains(q) || it.pemilik.lowercase().contains(q) ||
            it.kategori.lowercase().contains(q) || it.deskripsi.lowercase().contains(q)
        }
        ModuleEmptyCheck(items.isEmpty())
        items.forEach { item ->
          ModuleDataCard(
            title = item.namaUsaha,
            subtitle = "${item.kategori} · Pemilik: ${item.pemilik} · ${item.kontak}",
            body = item.deskripsi,
            status = item.status,
            footer = item.umkmId,
            canEdit = canEdit,
            canDelete = canDelete,
            onEdit = { editUmkm = item; showAddEditDialog = true },
            onDelete = { pendingDeleteConfirm = item.namaUsaha to { onDeleteUmkm(item.umkmId) } },
          )
        }
      }

      RtModule.MONITORING -> {
        val items = logsList.filter {
          q.isEmpty() || it.aktivitas.lowercase().contains(q) || it.keterangan.lowercase().contains(q)
        }
        ModuleEmptyCheck(items.isEmpty())
        items.forEach { log ->
          AurumCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = log.aktivitas,
                style = MaterialTheme.typography.titleSmall,
                color = ChampagneGoldBright,
              )
              Text(
                text = log.tanggal,
                style = MaterialTheme.typography.labelSmall,
                color = WarmMuted,
              )
            }
            if (log.keterangan.isNotBlank()) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(text = log.keterangan, style = MaterialTheme.typography.bodySmall, color = IvoryText)
            }
            Text(
              text = "${log.logId} · UserID: ${log.userId.ifBlank { "-" }}",
              fontFamily = JetBrainsMonoFontFamily,
              style = MaterialTheme.typography.bodySmall,
              color = WarmMuted,
            )
          }
        }
      }
    }
  }

  // Modal Forms
  if (showAddEditDialog) {
    when (module) {
      RtModule.DEMOGRAFI -> WargaFormDialog(
        initial = editWarga,
        isCitizenSelfEdit = role == UserRole.WARGA,
        onDismiss = { showAddEditDialog = false },
        onSave = { item, isNew -> onSaveWarga(item, isNew) { showAddEditDialog = false } },
      )
      RtModule.SERVICE -> SuratFormDialog(
        initial = editSurat,
        role = role,
        wargaOptions = wargaList,
        onDismiss = { showAddEditDialog = false },
        onSave = { item, isNew -> onSaveSurat(item, isNew) { showAddEditDialog = false } },
      )
      RtModule.FINANCE -> KasFormDialog(
        initial = editKas,
        defaultPetugas = user.nama,
        onDismiss = { showAddEditDialog = false },
        onSave = { item, isNew -> onSaveKas(item, isNew) { showAddEditDialog = false } },
      )
      RtModule.SECURITY -> SosFormDialog(
        initial = editSos,
        role = role,
        onDismiss = { showAddEditDialog = false },
        onSave = { item, isNew -> onSaveSos(item, isNew) { showAddEditDialog = false } },
      )
      RtModule.ENVIRONMENT -> LingkunganFormDialog(
        initial = editLingkungan,
        role = role,
        onDismiss = { showAddEditDialog = false },
        onSave = { item, isNew -> onSaveLingkungan(item, isNew) { showAddEditDialog = false } },
      )
      RtModule.COMPLAINT -> PengaduanFormDialog(
        initial = editPengaduan,
        role = role,
        onDismiss = { showAddEditDialog = false },
        onSave = { item, isNew -> onSavePengaduan(item, isNew) { showAddEditDialog = false } },
      )
      RtModule.DEMOCRACY -> PollingFormDialog(
        initial = editPolling,
        onDismiss = { showAddEditDialog = false },
        onSave = { item, isNew -> onSavePolling(item, isNew) { showAddEditDialog = false } },
      )
      RtModule.COMMUNITY -> KegiatanFormDialog(
        initial = editKegiatan,
        onDismiss = { showAddEditDialog = false },
        onSave = { item, isNew -> onSaveKegiatan(item, isNew) { showAddEditDialog = false } },
      )
      RtModule.UMKM -> UmkmFormDialog(
        initial = editUmkm,
        onDismiss = { showAddEditDialog = false },
        onSave = { item, isNew -> onSaveUmkm(item, isNew) { showAddEditDialog = false } },
      )
      RtModule.MONITORING -> Unit
    }
  }

  if (showAnnouncementDialog) {
    PengumumanFormDialog(
      onDismiss = { showAnnouncementDialog = false },
      onSave = { judul, isi, status ->
        onSavePengumuman(judul, isi, status) { showAnnouncementDialog = false }
      },
    )
  }

  pendingDeleteConfirm?.let { (label, action) ->
    AlertDialog(
      onDismissRequest = { pendingDeleteConfirm = null },
      containerColor = ObsidianSurfaceElevated,
      titleContentColor = ChampagneGoldBright,
      textContentColor = IvoryText,
      title = { Text("Hapus Data?") },
      text = { Text("Yakin ingin menghapus \"$label\"? Tindakan ini tidak dapat dibatalkan.") },
      confirmButton = {
        TextButton(onClick = {
          action()
          pendingDeleteConfirm = null
        }) {
          Text("Hapus", color = CoralRed)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteConfirm = null }) {
          Text("Batal", color = WarmMuted)
        }
      },
    )
  }
}

@Composable
private fun DemografiMiniStat(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(ObsidianInput)
      .border(1.dp, GoldBorderSubtle, RoundedCornerShape(10.dp))
      .padding(horizontal = 10.dp, vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = value,
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 18.sp,
      color = ChampagneGoldBright,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = WarmMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun ModuleEmptyCheck(isEmpty: Boolean) {
  if (isEmpty) {
    AurumCard(modifier = Modifier.fillMaxWidth()) {
      Text(
        text = "Belum ada data atau tidak ditemukan hasil yang cocok.",
        style = MaterialTheme.typography.bodySmall,
        color = WarmMuted,
      )
    }
  }
}

@Composable
private fun ModuleDataCard(
  title: String,
  subtitle: String,
  body: String,
  status: String,
  footer: String,
  canEdit: Boolean,
  canDelete: Boolean,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  AurumCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(15.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = IvoryText,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = ChampagneGoldLight,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      AurumStatusBadge(status = status)
    }
    if (body.isNotBlank()) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(text = body, style = MaterialTheme.typography.bodySmall, color = IvoryText.copy(alpha = 0.9f))
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = footer,
        style = MaterialTheme.typography.labelSmall,
        color = WarmMuted,
      )
      if (canEdit || canDelete) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          if (canEdit) {
            IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
              Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = ChampagneGoldLight, modifier = Modifier.size(18.dp))
            }
          }
          if (canDelete) {
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
              Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = CoralRed, modifier = Modifier.size(18.dp))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PollInteractiveCard(
  presentation: PollPresentation,
  role: UserRole,
  onVote: (String) -> Unit,
  onEdit: (() -> Unit)?,
  onDelete: (() -> Unit)?,
) {
  val poll = presentation.poll
  var selectedOption by remember(poll.pollingId) { mutableStateOf("") }

  AurumCard(modifier = Modifier.fillMaxWidth(), borderColor = GoldBorderMedium) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
        Text(
          text = poll.judul,
          style = MaterialTheme.typography.titleMedium,
          color = ChampagneGoldBright,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = poll.pertanyaan, style = MaterialTheme.typography.bodySmall, color = IvoryText)
      }
      AurumStatusBadge(status = poll.status)
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = "${SecurityUtils.formatDisplayDate(poll.tanggalMulai)} s.d. ${SecurityUtils.formatDisplayDate(poll.tanggalSelesai)}",
      style = MaterialTheme.typography.labelSmall,
      color = WarmMuted,
    )

    if (role == UserRole.WARGA) {
      Spacer(modifier = Modifier.height(10.dp))
      when {
        presentation.isOpen && presentation.canVote && !presentation.hasVoted -> {
          presentation.options.forEach { opt ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianInput)
                .border(
                  1.dp,
                  if (selectedOption == opt) ChampagneGold else GoldBorderSubtle,
                  RoundedCornerShape(10.dp),
                )
                .clickable { selectedOption = opt }
                .padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = selectedOption == opt,
                onClick = { selectedOption = opt },
                colors = RadioButtonDefaults.colors(selectedColor = ChampagneGoldBright, unselectedColor = WarmMuted),
              )
              Text(text = opt, style = MaterialTheme.typography.bodyMedium, color = IvoryText)
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          AurumGoldButton(
            text = "Kirim Suara",
            enabled = selectedOption.isNotEmpty(),
            onClick = { onVote(selectedOption) },
            modifier = Modifier.fillMaxWidth(),
          )
        }
        presentation.hasVoted -> AurumStatusBadge(status = "Suara sudah tercatat")
        !presentation.canVote && presentation.isOpen -> AurumStatusBadge(status = "Akun belum ditautkan ke WargaID")
        else -> AurumStatusBadge(status = "Polling ditutup")
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
    HorizontalDivider(color = GoldBorderSubtle)
    Spacer(modifier = Modifier.height(8.dp))

    val totalVotes = presentation.totalVotes
    if (totalVotes == null) {
      Text(
        text = "Hasil suara akan dibuka setelah masa polling selesai.",
        style = MaterialTheme.typography.bodySmall,
        color = WarmMuted,
      )
    } else {
      Text(
        text = "Rekapitulasi · $totalVotes suara",
        style = MaterialTheme.typography.labelSmall,
        color = ChampagneGold,
      )
      Spacer(modifier = Modifier.height(8.dp))
      presentation.options.forEach { opt ->
        val count = presentation.counts[opt] ?: 0
        val pct = if (totalVotes > 0) (count * 100 / totalVotes) else 0
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(text = opt, style = MaterialTheme.typography.bodySmall, color = IvoryText)
            Text(
              text = "$count · $pct%",
              fontFamily = JetBrainsMonoFontFamily,
              style = MaterialTheme.typography.bodySmall,
              color = ChampagneGoldLight,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(ObsidianSurfaceHigh),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(ChampagneGold),
            )
          }
        }
      }
    }

    if (onEdit != null || onDelete != null) {
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
      ) {
        onEdit?.let { AurumOutlinedButton(text = "Edit Polling", onClick = it) }
        onDelete?.let {
          IconButton(onClick = it) {
            Icon(Icons.Rounded.Delete, contentDescription = "Hapus Polling", tint = CoralRed)
          }
        }
      }
    }
  }
}
