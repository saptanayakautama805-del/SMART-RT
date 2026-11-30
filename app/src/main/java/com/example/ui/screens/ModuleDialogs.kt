package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.KasTransaksiEntity
import com.example.data.KegiatanEntity
import com.example.data.LingkunganEntity
import com.example.data.PengaduanEntity
import com.example.data.PengajuanSuratEntity
import com.example.data.PollingEntity
import com.example.data.SecurityUtils
import com.example.data.SosLaporanEntity
import com.example.data.UmkmEntity
import com.example.data.UserRole
import com.example.data.WargaEntity
import com.example.ui.components.AurumGoldButton
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldLight
import com.example.ui.theme.GoldBorderMedium
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianInput
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.WarmMuted

@Composable
fun aurumFieldColors() = OutlinedTextFieldDefaults.colors(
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

@Composable
fun AurumTextField(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
  placeholder: String = "",
  singleLine: Boolean = true,
  minLines: Int = 1,
  keyboardType: KeyboardType = KeyboardType.Text,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    placeholder = if (placeholder.isNotEmpty()) {
      { Text(placeholder, color = WarmMuted.copy(alpha = 0.6f)) }
    } else null,
    singleLine = singleLine,
    minLines = minLines,
    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
    colors = aurumFieldColors(),
    shape = RoundedCornerShape(12.dp),
    modifier = modifier.fillMaxWidth(),
  )
}

@Composable
fun AurumDropdownField(
  label: String,
  selected: String,
  options: List<String>,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var expanded by remember { mutableStateOf(false) }
  Box(modifier = modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(ObsidianInput)
        .border(1.dp, GoldBorderMedium, RoundedCornerShape(12.dp))
        .clickable { expanded = true }
        .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
      Text(text = label, style = MaterialTheme.typography.bodySmall, color = ChampagneGoldLight)
      Spacer(modifier = Modifier.height(3.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = selected.ifBlank { "Pilih $label" },
          style = MaterialTheme.typography.bodyMedium,
          color = if (selected.isBlank()) WarmMuted else IvoryText,
        )
        Icon(
          imageVector = Icons.Rounded.ArrowDropDown,
          contentDescription = null,
          tint = ChampagneGold,
        )
      }
    }
    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      modifier = Modifier.background(ObsidianSurfaceElevated),
    ) {
      options.forEach { option ->
        DropdownMenuItem(
          text = { Text(option, color = IvoryText) },
          onClick = {
            onSelect(option)
            expanded = false
          },
        )
      }
    }
  }
}

@Composable
fun AurumFormModal(
  title: String,
  subtitle: String,
  saveLabel: String = "Simpan Data",
  onDismiss: () -> Unit,
  onSave: () -> Unit,
  content: @Composable () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurfaceElevated,
    titleContentColor = ChampagneGoldBright,
    textContentColor = IvoryText,
    title = {
      Column {
        Text(text = title, style = MaterialTheme.typography.headlineMedium)
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = WarmMuted)
      }
    },
    text = {
      Column(
        modifier = Modifier
          .heightIn(max = 460.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        content()
      }
    },
    confirmButton = {
      AurumGoldButton(
        text = saveLabel,
        onClick = onSave,
        modifier = Modifier.fillMaxWidth(0.55f),
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Batal", color = WarmMuted)
      }
    },
  )
}

@Composable
fun WargaFormDialog(
  initial: WargaEntity?,
  isCitizenSelfEdit: Boolean = false,
  onDismiss: () -> Unit,
  onSave: (WargaEntity, Boolean) -> Unit,
) {
  var nama by remember { mutableStateOf(initial?.nama ?: "") }
  var noHp by remember { mutableStateOf(initial?.noHp ?: "") }
  var alamat by remember { mutableStateOf(initial?.alamat ?: "") }
  var blok by remember { mutableStateOf(initial?.blok ?: "") }
  var status by remember { mutableStateOf(initial?.statusKependudukan ?: "Tetap") }

  AurumFormModal(
    title = when {
      isCitizenSelfEdit -> "Perbarui Profil Warga Saya"
      initial == null -> "Tambah Data Warga"
      else -> "Perbarui Data Warga"
    },
    subtitle = if (isCitizenSelfEdit) {
      "Data inti dikelola pengurus RT · Perbarui kontak & alamat Anda"
    } else {
      "E-Demografi · Database RT 32"
    },
    onDismiss = onDismiss,
    onSave = {
      onSave(
        WargaEntity(
          wargaId = initial?.wargaId ?: "",
          nama = if (isCitizenSelfEdit) initial?.nama.orEmpty() else nama.trim(),
          noHp = noHp.trim(),
          alamat = alamat.trim(),
          blok = if (isCitizenSelfEdit) initial?.blok.orEmpty() else blok.trim(),
          statusKependudukan = if (isCitizenSelfEdit) initial?.statusKependudukan.orEmpty() else status,
          tanggalInput = initial?.tanggalInput ?: SecurityUtils.todayIso(),
        ),
        !isCitizenSelfEdit && initial == null,
      )
    },
  ) {
    if (isCitizenSelfEdit && initial != null) {
      Surface(
        color = ObsidianInput,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GoldBorderMedium),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "${initial.nama} (${initial.wargaId})",
            style = MaterialTheme.typography.titleSmall,
            color = ChampagneGoldBright,
          )
          Text(
            text = "${initial.blok} · Status: ${initial.statusKependudukan}",
            style = MaterialTheme.typography.bodySmall,
            color = WarmMuted,
          )
        }
      }
      AurumTextField("Nomor HP Aktif", noHp, { noHp = it }, keyboardType = KeyboardType.Phone)
      AurumTextField("Alamat Lengkap", alamat, { alamat = it }, singleLine = false, minLines = 2)
    } else {
      AurumTextField("Nama Lengkap", nama, { nama = it })
      AurumTextField("Nomor HP", noHp, { noHp = it }, keyboardType = KeyboardType.Phone)
      AurumTextField("Blok / Rumah", blok, { blok = it }, placeholder = "Contoh: Blok A-01")
      AurumTextField("Alamat Lengkap", alamat, { alamat = it }, singleLine = false, minLines = 2)
      AurumDropdownField(
        label = "Status Kependudukan",
        selected = status,
        options = listOf("Tetap", "Kontrak", "Pindah", "Meninggal"),
        onSelect = { status = it },
      )
    }
  }
}

@Composable
fun SuratFormDialog(
  initial: PengajuanSuratEntity?,
  role: UserRole,
  wargaOptions: List<WargaEntity>,
  onDismiss: () -> Unit,
  onSave: (PengajuanSuratEntity, Boolean) -> Unit,
) {
  val isCitizen = role == UserRole.WARGA
  var wargaId by remember { mutableStateOf(initial?.wargaId ?: wargaOptions.firstOrNull()?.wargaId.orEmpty()) }
  var jenisSurat by remember { mutableStateOf(initial?.jenisSurat ?: "Surat Pengantar") }
  var keperluan by remember { mutableStateOf(initial?.keperluan ?: "") }
  var status by remember { mutableStateOf(initial?.status ?: "Menunggu") }
  var catatan by remember { mutableStateOf(initial?.catatanPengurus ?: "") }

  AurumFormModal(
    title = if (initial == null) "Ajukan Surat Layanan" else "Perbarui Pengajuan Surat",
    subtitle = "E-Service · Pelayanan Administrasi",
    onDismiss = onDismiss,
    onSave = {
      onSave(
        PengajuanSuratEntity(
          pengajuanId = initial?.pengajuanId ?: "",
          wargaId = wargaId,
          jenisSurat = jenisSurat,
          keperluan = keperluan.trim(),
          status = status,
          catatanPengurus = catatan.trim(),
          tanggalPengajuan = initial?.tanggalPengajuan ?: SecurityUtils.todayIso(),
        ),
        initial == null,
      )
    },
  ) {
    if (!isCitizen && initial == null && wargaOptions.isNotEmpty()) {
      AurumDropdownField(
        label = "Warga Pemohon",
        selected = wargaOptions.firstOrNull { it.wargaId == wargaId }?.let { "${it.nama} (${it.wargaId})" } ?: wargaId,
        options = wargaOptions.map { "${it.nama} (${it.wargaId})" },
        onSelect = { sel ->
          val extracted = sel.substringAfterLast("(").removeSuffix(")")
          wargaId = extracted
        },
      )
    }
    AurumDropdownField(
      label = "Jenis Surat",
      selected = jenisSurat,
      options = listOf(
        "Surat Pengantar",
        "Surat Keterangan Domisili",
        "Surat Keterangan Usaha",
        "Surat Keterangan Tidak Mampu",
        "Lainnya",
      ),
      onSelect = { jenisSurat = it },
    )
    AurumTextField("Keperluan", keperluan, { keperluan = it }, singleLine = false, minLines = 3)
    if (!isCitizen) {
      AurumDropdownField(
        label = "Status",
        selected = status,
        options = listOf("Menunggu", "Diproses", "Disetujui", "Selesai", "Ditolak"),
        onSelect = { status = it },
      )
      AurumTextField("Catatan Pengurus", catatan, { catatan = it }, singleLine = false, minLines = 2)
    }
  }
}

@Composable
fun KasFormDialog(
  initial: KasTransaksiEntity?,
  defaultPetugas: String,
  onDismiss: () -> Unit,
  onSave: (KasTransaksiEntity, Boolean) -> Unit,
) {
  var tanggal by remember { mutableStateOf(initial?.tanggal ?: SecurityUtils.todayIso()) }
  var jenis by remember { mutableStateOf(initial?.jenis ?: "Masuk") }
  var kategori by remember { mutableStateOf(initial?.kategori ?: "") }
  var nominalText by remember { mutableStateOf(initial?.nominal?.toString() ?: "") }
  var keteranganPublik by remember { mutableStateOf(initial?.keteranganPublik ?: "") }
  var keterangan by remember { mutableStateOf(initial?.keterangan ?: "") }

  AurumFormModal(
    title = if (initial == null) "Catat Transaksi Kas" else "Koreksi Transaksi Kas",
    subtitle = "E-Finance · Akan diperiksa Ketua RT sebelum masuk kas publik",
    onDismiss = onDismiss,
    onSave = {
      val nominal = nominalText.filter { it.isDigit() }.toLongOrNull() ?: 0L
      onSave(
        KasTransaksiEntity(
          transaksiId = initial?.transaksiId ?: "",
          tanggal = tanggal.trim(),
          jenis = jenis,
          kategori = kategori.trim(),
          keterangan = keterangan.trim(),
          keteranganPublik = keteranganPublik.trim(),
          nominal = nominal,
          petugas = initial?.petugas ?: defaultPetugas,
          status = "Menunggu",
        ),
        initial == null,
      )
    },
  ) {
    AurumTextField("Tanggal (YYYY-MM-DD)", tanggal, { tanggal = it }, placeholder = "2026-11-30")
    AurumDropdownField("Jenis Transaksi", jenis, listOf("Masuk", "Keluar"), { jenis = it })
    AurumTextField("Kategori", kategori, { kategori = it }, placeholder = "Iuran Warga / Kebersihan / Keamanan")
    AurumTextField("Nominal (Rp)", nominalText, { nominalText = it.filter { c -> c.isDigit() } }, keyboardType = KeyboardType.Number)
    AurumTextField("Keterangan Publik (Tampil di Login)", keteranganPublik, { keteranganPublik = it })
    AurumTextField("Keterangan Internal", keterangan, { keterangan = it }, singleLine = false, minLines = 2)
  }
}

@Composable
fun SosFormDialog(
  initial: SosLaporanEntity?,
  role: UserRole,
  onDismiss: () -> Unit,
  onSave: (SosLaporanEntity, Boolean) -> Unit,
) {
  val isCitizen = role == UserRole.WARGA
  var lokasi by remember { mutableStateOf(initial?.lokasi ?: "") }
  var keterangan by remember { mutableStateOf(initial?.keterangan ?: "") }
  var status by remember { mutableStateOf(initial?.status ?: "Menunggu") }

  AurumFormModal(
    title = if (initial == null) "Laporkan Kejadian / SOS" else "Perbarui Laporan Keamanan",
    subtitle = "E-Security · Pemberitahuan keamanan wilayah",
    onDismiss = onDismiss,
    onSave = {
      onSave(
        SosLaporanEntity(
          sosId = initial?.sosId ?: "",
          wargaId = initial?.wargaId ?: "",
          nama = initial?.nama ?: "",
          noHp = initial?.noHp ?: "",
          lokasi = lokasi.trim(),
          keterangan = keterangan.trim(),
          tanggal = initial?.tanggal ?: SecurityUtils.todayIso(),
          status = status,
        ),
        initial == null,
      )
    },
  ) {
    AurumTextField("Lokasi Kejadian", lokasi, { lokasi = it }, placeholder = "Contoh: Gerbang Blok B")
    AurumTextField("Keterangan", keterangan, { keterangan = it }, singleLine = false, minLines = 3)
    if (!isCitizen) {
      AurumDropdownField("Status", status, listOf("Menunggu", "Diproses", "Selesai"), { status = it })
    }
  }
}

@Composable
fun LingkunganFormDialog(
  initial: LingkunganEntity?,
  role: UserRole,
  onDismiss: () -> Unit,
  onSave: (LingkunganEntity, Boolean) -> Unit,
) {
  val isCitizen = role == UserRole.WARGA
  var jenisLaporan by remember { mutableStateOf(initial?.jenisLaporan ?: "Sampah") }
  var keterangan by remember { mutableStateOf(initial?.keterangan ?: "") }
  var status by remember { mutableStateOf(initial?.status ?: "Menunggu") }

  AurumFormModal(
    title = if (initial == null) "Buat Laporan Lingkungan" else "Perbarui Laporan Lingkungan",
    subtitle = "E-Environment · Kebersihan & fasilitas umum",
    onDismiss = onDismiss,
    onSave = {
      onSave(
        LingkunganEntity(
          laporanId = initial?.laporanId ?: "",
          wargaId = initial?.wargaId ?: "",
          jenisLaporan = jenisLaporan,
          keterangan = keterangan.trim(),
          tanggal = initial?.tanggal ?: SecurityUtils.todayIso(),
          status = status,
        ),
        initial == null,
      )
    },
  ) {
    AurumDropdownField(
      label = "Jenis Laporan",
      selected = jenisLaporan,
      options = listOf("Sampah", "Drainase", "Jalan", "Lampu", "Fasilitas umum", "Lainnya"),
      onSelect = { jenisLaporan = it },
    )
    AurumTextField("Keterangan Lokasi & Kondisi", keterangan, { keterangan = it }, singleLine = false, minLines = 3)
    if (!isCitizen) {
      AurumDropdownField("Status", status, listOf("Menunggu", "Diproses", "Selesai", "Ditolak"), { status = it })
    }
  }
}

@Composable
fun PengaduanFormDialog(
  initial: PengaduanEntity?,
  role: UserRole,
  onDismiss: () -> Unit,
  onSave: (PengaduanEntity, Boolean) -> Unit,
) {
  val isCitizen = role == UserRole.WARGA
  var judul by remember { mutableStateOf(initial?.judul ?: "") }
  var isi by remember { mutableStateOf(initial?.isi ?: "") }
  var status by remember { mutableStateOf(initial?.status ?: "Menunggu") }
  var tanggapan by remember { mutableStateOf(initial?.tanggapan ?: "") }

  AurumFormModal(
    title = if (initial == null) "Kirim Aspirasi / Pengaduan" else "Tindak Lanjut Pengaduan",
    subtitle = "E-Complaint · Layanan aspirasi warga",
    onDismiss = onDismiss,
    onSave = {
      onSave(
        PengaduanEntity(
          aduanId = initial?.aduanId ?: "",
          wargaId = initial?.wargaId ?: "",
          judul = judul.trim(),
          isi = isi.trim(),
          tanggal = initial?.tanggal ?: SecurityUtils.todayIso(),
          status = status,
          tanggapan = tanggapan.trim(),
        ),
        initial == null,
      )
    },
  ) {
    AurumTextField("Judul Pengaduan", judul, { judul = it })
    AurumTextField("Isi Aduan", isi, { isi = it }, singleLine = false, minLines = 3)
    if (!isCitizen) {
      AurumDropdownField("Status", status, listOf("Menunggu", "Diproses", "Selesai", "Ditolak"), { status = it })
      AurumTextField("Tanggapan Pengurus", tanggapan, { tanggapan = it }, singleLine = false, minLines = 2)
    }
  }
}

@Composable
fun PollingFormDialog(
  initial: PollingEntity?,
  onDismiss: () -> Unit,
  onSave: (PollingEntity, Boolean) -> Unit,
) {
  var judul by remember { mutableStateOf(initial?.judul ?: "") }
  var pertanyaan by remember { mutableStateOf(initial?.pertanyaan ?: "") }
  var opsiPipe by remember { mutableStateOf(initial?.opsiPipe ?: "") }
  var mulai by remember { mutableStateOf(initial?.tanggalMulai ?: SecurityUtils.todayIso()) }
  var selesai by remember { mutableStateOf(initial?.tanggalSelesai ?: SecurityUtils.todayIso()) }
  var status by remember { mutableStateOf(initial?.status ?: "Aktif") }

  AurumFormModal(
    title = if (initial == null) "Buat Polling Warga" else "Perbarui Polling",
    subtitle = "E-Democracy · Pisahkan opsi dengan tanda |",
    onDismiss = onDismiss,
    onSave = {
      onSave(
        PollingEntity(
          pollingId = initial?.pollingId ?: "",
          judul = judul.trim(),
          pertanyaan = pertanyaan.trim(),
          tanggalMulai = mulai.trim(),
          tanggalSelesai = selesai.trim(),
          status = status,
          opsiPipe = opsiPipe.trim(),
        ),
        initial == null,
      )
    },
  ) {
    AurumTextField("Judul Polling", judul, { judul = it })
    AurumTextField("Pertanyaan", pertanyaan, { pertanyaan = it }, singleLine = false, minLines = 2)
    AurumTextField("Pilihan (pisahkan dengan |)", opsiPipe, { opsiPipe = it }, placeholder = "Setuju | Tidak Setuju")
    AurumTextField("Tanggal Mulai (YYYY-MM-DD)", mulai, { mulai = it })
    AurumTextField("Tanggal Selesai (YYYY-MM-DD)", selesai, { selesai = it })
    AurumDropdownField("Status", status, listOf("Aktif", "Selesai", "Batal"), { status = it })
  }
}

@Composable
fun PengumumanFormDialog(
  onDismiss: () -> Unit,
  onSave: (String, String, String) -> Unit,
) {
  var judul by remember { mutableStateOf("") }
  var isi by remember { mutableStateOf("") }
  var status by remember { mutableStateOf("Terbit") }

  AurumFormModal(
    title = "Buat Pengumuman Resmi",
    subtitle = "E-Community · Informasi resmi pengurus RT",
    saveLabel = "Terbitkan",
    onDismiss = onDismiss,
    onSave = { onSave(judul, isi, status) },
  ) {
    AurumTextField("Judul Pengumuman", judul, { judul = it })
    AurumDropdownField("Status", status, listOf("Terbit", "Draft"), { status = it })
    AurumTextField("Isi Pengumuman", isi, { isi = it }, singleLine = false, minLines = 4)
  }
}

@Composable
fun KegiatanFormDialog(
  initial: KegiatanEntity?,
  onDismiss: () -> Unit,
  onSave: (KegiatanEntity, Boolean) -> Unit,
) {
  var nama by remember { mutableStateOf(initial?.namaKegiatan ?: "") }
  var deskripsi by remember { mutableStateOf(initial?.deskripsi ?: "") }
  var tanggal by remember { mutableStateOf(initial?.tanggal ?: SecurityUtils.todayIso()) }
  var lokasi by remember { mutableStateOf(initial?.lokasi ?: "") }
  var status by remember { mutableStateOf(initial?.status ?: "Terjadwal") }

  AurumFormModal(
    title = if (initial == null) "Tambah Agenda Kegiatan" else "Perbarui Agenda Kegiatan",
    subtitle = "E-Community · Jadwal kegiatan warga",
    onDismiss = onDismiss,
    onSave = {
      onSave(
        KegiatanEntity(
          kegiatanId = initial?.kegiatanId ?: "",
          namaKegiatan = nama.trim(),
          deskripsi = deskripsi.trim(),
          tanggal = tanggal.trim(),
          lokasi = lokasi.trim(),
          status = status,
        ),
        initial == null,
      )
    },
  ) {
    AurumTextField("Nama Kegiatan", nama, { nama = it })
    AurumTextField("Tanggal (YYYY-MM-DD)", tanggal, { tanggal = it })
    AurumTextField("Lokasi", lokasi, { lokasi = it })
    AurumDropdownField("Status", status, listOf("Terjadwal", "Berlangsung", "Selesai", "Batal"), { status = it })
    AurumTextField("Deskripsi", deskripsi, { deskripsi = it }, singleLine = false, minLines = 3)
  }
}

@Composable
fun UmkmFormDialog(
  initial: UmkmEntity?,
  onDismiss: () -> Unit,
  onSave: (UmkmEntity, Boolean) -> Unit,
) {
  var namaUsaha by remember { mutableStateOf(initial?.namaUsaha ?: "") }
  var pemilik by remember { mutableStateOf(initial?.pemilik ?: "") }
  var kategori by remember { mutableStateOf(initial?.kategori ?: "Kuliner") }
  var kontak by remember { mutableStateOf(initial?.kontak ?: "") }
  var deskripsi by remember { mutableStateOf(initial?.deskripsi ?: "") }
  var status by remember { mutableStateOf(initial?.status ?: "Aktif") }

  AurumFormModal(
    title = if (initial == null) "Tambah Usaha UMKM" else "Perbarui Usaha UMKM",
    subtitle = "E-UMKM · Direktori ekonomi warga",
    onDismiss = onDismiss,
    onSave = {
      onSave(
        UmkmEntity(
          umkmId = initial?.umkmId ?: "",
          namaUsaha = namaUsaha.trim(),
          pemilik = pemilik.trim(),
          kategori = kategori.trim(),
          kontak = kontak.trim(),
          deskripsi = deskripsi.trim(),
          status = status,
        ),
        initial == null,
      )
    },
  ) {
    AurumTextField("Nama Usaha", namaUsaha, { namaUsaha = it })
    AurumTextField("Nama Pemilik", pemilik, { pemilik = it })
    AurumTextField("Kategori Usaha", kategori, { kategori = it })
    AurumTextField("Kontak / WhatsApp", kontak, { kontak = it }, keyboardType = KeyboardType.Phone)
    AurumDropdownField("Status", status, listOf("Aktif", "Nonaktif"), { status = it })
    AurumTextField("Deskripsi Produk / Jasa", deskripsi, { deskripsi = it }, singleLine = false, minLines = 3)
  }
}
