package com.example.data

import com.example.BuildConfig
import org.json.JSONArray
import org.json.JSONObject

object LocalDataBackupManager {
  private const val BACKUP_FORMAT_VERSION = 1

  fun defaultFileName(): String = "SMART-RT-Cadangan-${SecurityUtils.todayIso()}.json"

  fun encodeToJsonBytes(snapshot: RtWorkspaceSnapshot): ByteArray {
    val root = JSONObject().apply {
      put("formatVersion", BACKUP_FORMAT_VERSION)
      put("exportedAt", SecurityUtils.nowDateTime())
      put("appVersionName", BuildConfig.VERSION_NAME)
      put("appVersionCode", BuildConfig.VERSION_CODE)

      put("settings", JSONArray().apply {
        snapshot.settings.forEach { s ->
          put(JSONObject().apply {
            put("kunci", s.kunci)
            put("nilai", s.nilai)
            put("keterangan", s.keterangan)
          })
        }
      })

      put("members", JSONArray().apply {
        snapshot.members.forEach { u ->
          put(JSONObject().apply {
            put("userId", u.userId)
            put("email", u.email)
            put("username", u.username)
            put("nama", u.nama)
            put("noHp", u.noHp)
            put("wargaId", u.wargaId)
            put("role", u.role)
            put("status", u.status)
            put("tanggalDaftar", u.tanggalDaftar)
            put("passwordHash", u.passwordHash)
            put("passwordSalt", u.passwordSalt)
            put("terakhirLogin", u.terakhirLogin)
          })
        }
      })

      put("warga", JSONArray().apply {
        snapshot.warga.forEach { w ->
          put(JSONObject().apply {
            put("wargaId", w.wargaId)
            put("nama", w.nama)
            put("noHp", w.noHp)
            put("alamat", w.alamat)
            put("blok", w.blok)
            put("statusKependudukan", w.statusKependudukan)
            put("tanggalInput", w.tanggalInput)
          })
        }
      })

      put("kas", JSONArray().apply {
        snapshot.kas.forEach { k ->
          put(JSONObject().apply {
            put("transaksiId", k.transaksiId)
            put("tanggal", k.tanggal)
            put("jenis", k.jenis)
            put("kategori", k.kategori)
            put("keterangan", k.keterangan)
            put("keteranganPublik", k.keteranganPublik)
            put("nominal", k.nominal)
            put("petugas", k.petugas)
            put("status", k.status)
            put("diperiksaOleh", k.diperiksaOleh)
            put("diperiksaPada", k.diperiksaPada)
            put("createdAtMillis", k.createdAtMillis)
          })
        }
      })

      put("pengumuman", JSONArray().apply {
        snapshot.pengumuman.forEach { p ->
          put(JSONObject().apply {
            put("pengumumanId", p.pengumumanId)
            put("judul", p.judul)
            put("isi", p.isi)
            put("pembuat", p.pembuat)
            put("tanggal", p.tanggal)
            put("status", p.status)
          })
        }
      })

      put("surat", JSONArray().apply {
        snapshot.surat.forEach { s ->
          put(JSONObject().apply {
            put("pengajuanId", s.pengajuanId)
            put("wargaId", s.wargaId)
            put("jenisSurat", s.jenisSurat)
            put("keperluan", s.keperluan)
            put("status", s.status)
            put("catatanPengurus", s.catatanPengurus)
            put("tanggalPengajuan", s.tanggalPengajuan)
          })
        }
      })

      put("sos", JSONArray().apply {
        snapshot.sos.forEach { s ->
          put(JSONObject().apply {
            put("sosId", s.sosId)
            put("wargaId", s.wargaId)
            put("nama", s.nama)
            put("noHp", s.noHp)
            put("lokasi", s.lokasi)
            put("keterangan", s.keterangan)
            put("tanggal", s.tanggal)
            put("status", s.status)
          })
        }
      })

      put("lingkungan", JSONArray().apply {
        snapshot.lingkungan.forEach { l ->
          put(JSONObject().apply {
            put("laporanId", l.laporanId)
            put("wargaId", l.wargaId)
            put("jenisLaporan", l.jenisLaporan)
            put("keterangan", l.keterangan)
            put("tanggal", l.tanggal)
            put("status", l.status)
          })
        }
      })

      put("pengaduan", JSONArray().apply {
        snapshot.pengaduan.forEach { p ->
          put(JSONObject().apply {
            put("aduanId", p.aduanId)
            put("wargaId", p.wargaId)
            put("judul", p.judul)
            put("isi", p.isi)
            put("tanggal", p.tanggal)
            put("status", p.status)
            put("tanggapan", p.tanggapan)
          })
        }
      })

      put("polling", JSONArray().apply {
        snapshot.polling.forEach { p ->
          put(JSONObject().apply {
            put("pollingId", p.pollingId)
            put("judul", p.judul)
            put("pertanyaan", p.pertanyaan)
            put("tanggalMulai", p.tanggalMulai)
            put("tanggalSelesai", p.tanggalSelesai)
            put("status", p.status)
            put("opsiPipe", p.opsiPipe)
          })
        }
      })

      put("votes", JSONArray().apply {
        snapshot.votes.forEach { v ->
          put(JSONObject().apply {
            put("voteId", v.voteId)
            put("pollingId", v.pollingId)
            put("wargaId", v.wargaId)
            put("pilihan", v.pilihan)
            put("tanggal", v.tanggal)
          })
        }
      })

      put("kegiatan", JSONArray().apply {
        snapshot.kegiatan.forEach { k ->
          put(JSONObject().apply {
            put("kegiatanId", k.kegiatanId)
            put("namaKegiatan", k.namaKegiatan)
            put("deskripsi", k.deskripsi)
            put("tanggal", k.tanggal)
            put("lokasi", k.lokasi)
            put("status", k.status)
          })
        }
      })

      put("umkm", JSONArray().apply {
        snapshot.umkm.forEach { u ->
          put(JSONObject().apply {
            put("umkmId", u.umkmId)
            put("namaUsaha", u.namaUsaha)
            put("pemilik", u.pemilik)
            put("kategori", u.kategori)
            put("kontak", u.kontak)
            put("deskripsi", u.deskripsi)
            put("status", u.status)
          })
        }
      })

      put("logs", JSONArray().apply {
        snapshot.logs.forEach { l ->
          put(JSONObject().apply {
            put("logId", l.logId)
            put("userId", l.userId)
            put("aktivitas", l.aktivitas)
            put("keterangan", l.keterangan)
            put("tanggal", l.tanggal)
            put("createdAtMillis", l.createdAtMillis)
          })
        }
      })
    }
    return root.toString(2).toByteArray(Charsets.UTF_8)
  }

  fun decodeFromJsonBytes(bytes: ByteArray): RtWorkspaceSnapshot {
    val text = bytes.toString(Charsets.UTF_8).trim()
    require(text.isNotEmpty()) { "File cadangan kosong." }
    val root = JSONObject(text)
    require(root.has("formatVersion")) { "Format file cadangan SMART RT tidak valid." }

    fun <T> readArray(key: String, mapper: (JSONObject) -> T?): List<T> {
      val arr = root.optJSONArray(key) ?: return emptyList()
      val list = ArrayList<T>(arr.length())
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        mapper(obj)?.let(list::add)
      }
      return list
    }

    return RtWorkspaceSnapshot(
      settings = readArray("settings") { o ->
        val key = o.optString("kunci", "")
        if (key.isBlank()) null
        else AppSettingEntity(
          kunci = key,
          nilai = o.optString("nilai", ""),
          keterangan = o.optString("keterangan", ""),
        )
      },
      members = readArray("members") { o ->
        val id = o.optString("userId", "")
        val username = o.optString("username", "")
        if (id.isBlank() || username.isBlank()) null
        else UserEntity(
          userId = id,
          email = o.optString("email", ""),
          username = username,
          nama = o.optString("nama", username),
          noHp = o.optString("noHp", ""),
          wargaId = o.optString("wargaId", ""),
          role = o.optString("role", UserRole.WARGA.key),
          status = o.optString("status", "aktif"),
          tanggalDaftar = o.optString("tanggalDaftar", SecurityUtils.todayIso()),
          passwordHash = o.optString("passwordHash", ""),
          passwordSalt = o.optString("passwordSalt", ""),
          terakhirLogin = o.optString("terakhirLogin", ""),
        )
      },
      warga = readArray("warga") { o ->
        val id = o.optString("wargaId", "")
        if (id.isBlank()) null
        else WargaEntity(
          wargaId = id,
          nama = o.optString("nama", ""),
          noHp = o.optString("noHp", ""),
          alamat = o.optString("alamat", ""),
          blok = o.optString("blok", ""),
          statusKependudukan = o.optString("statusKependudukan", "Tetap"),
          tanggalInput = o.optString("tanggalInput", SecurityUtils.todayIso()),
        )
      },
      kas = readArray("kas") { o ->
        val id = o.optString("transaksiId", "")
        if (id.isBlank()) null
        else KasTransaksiEntity(
          transaksiId = id,
          tanggal = o.optString("tanggal", SecurityUtils.todayIso()),
          jenis = o.optString("jenis", "Masuk"),
          kategori = o.optString("kategori", ""),
          keterangan = o.optString("keterangan", ""),
          keteranganPublik = o.optString("keteranganPublik", ""),
          nominal = o.optLong("nominal", 0L),
          petugas = o.optString("petugas", ""),
          status = o.optString("status", "Menunggu"),
          diperiksaOleh = o.optString("diperiksaOleh", ""),
          diperiksaPada = o.optString("diperiksaPada", ""),
          createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
        )
      },
      pengumuman = readArray("pengumuman") { o ->
        val id = o.optString("pengumumanId", "")
        if (id.isBlank()) null
        else PengumumanEntity(
          pengumumanId = id,
          judul = o.optString("judul", ""),
          isi = o.optString("isi", ""),
          pembuat = o.optString("pembuat", ""),
          tanggal = o.optString("tanggal", SecurityUtils.todayIso()),
          status = o.optString("status", "Terbit"),
        )
      },
      surat = readArray("surat") { o ->
        val id = o.optString("pengajuanId", "")
        if (id.isBlank()) null
        else PengajuanSuratEntity(
          pengajuanId = id,
          wargaId = o.optString("wargaId", ""),
          jenisSurat = o.optString("jenisSurat", ""),
          keperluan = o.optString("keperluan", ""),
          status = o.optString("status", "Menunggu"),
          catatanPengurus = o.optString("catatanPengurus", ""),
          tanggalPengajuan = o.optString("tanggalPengajuan", SecurityUtils.todayIso()),
        )
      },
      sos = readArray("sos") { o ->
        val id = o.optString("sosId", "")
        if (id.isBlank()) null
        else SosLaporanEntity(
          sosId = id,
          wargaId = o.optString("wargaId", ""),
          nama = o.optString("nama", ""),
          noHp = o.optString("noHp", ""),
          lokasi = o.optString("lokasi", ""),
          keterangan = o.optString("keterangan", ""),
          tanggal = o.optString("tanggal", SecurityUtils.todayIso()),
          status = o.optString("status", "Menunggu"),
        )
      },
      lingkungan = readArray("lingkungan") { o ->
        val id = o.optString("laporanId", "")
        if (id.isBlank()) null
        else LingkunganEntity(
          laporanId = id,
          wargaId = o.optString("wargaId", ""),
          jenisLaporan = o.optString("jenisLaporan", ""),
          keterangan = o.optString("keterangan", ""),
          tanggal = o.optString("tanggal", SecurityUtils.todayIso()),
          status = o.optString("status", "Menunggu"),
        )
      },
      pengaduan = readArray("pengaduan") { o ->
        val id = o.optString("aduanId", "")
        if (id.isBlank()) null
        else PengaduanEntity(
          aduanId = id,
          wargaId = o.optString("wargaId", ""),
          judul = o.optString("judul", ""),
          isi = o.optString("isi", ""),
          tanggal = o.optString("tanggal", SecurityUtils.todayIso()),
          status = o.optString("status", "Menunggu"),
          tanggapan = o.optString("tanggapan", ""),
        )
      },
      polling = readArray("polling") { o ->
        val id = o.optString("pollingId", "")
        if (id.isBlank()) null
        else PollingEntity(
          pollingId = id,
          judul = o.optString("judul", ""),
          pertanyaan = o.optString("pertanyaan", ""),
          tanggalMulai = o.optString("tanggalMulai", SecurityUtils.todayIso()),
          tanggalSelesai = o.optString("tanggalSelesai", SecurityUtils.todayIso()),
          status = o.optString("status", "Aktif"),
          opsiPipe = o.optString("opsiPipe", ""),
        )
      },
      votes = readArray("votes") { o ->
        val id = o.optString("voteId", "")
        if (id.isBlank()) null
        else SuaraPollingEntity(
          voteId = id,
          pollingId = o.optString("pollingId", ""),
          wargaId = o.optString("wargaId", ""),
          pilihan = o.optString("pilihan", ""),
          tanggal = o.optString("tanggal", SecurityUtils.todayIso()),
        )
      },
      kegiatan = readArray("kegiatan") { o ->
        val id = o.optString("kegiatanId", "")
        if (id.isBlank()) null
        else KegiatanEntity(
          kegiatanId = id,
          namaKegiatan = o.optString("namaKegiatan", ""),
          deskripsi = o.optString("deskripsi", ""),
          tanggal = o.optString("tanggal", SecurityUtils.todayIso()),
          lokasi = o.optString("lokasi", ""),
          status = o.optString("status", "Terjadwal"),
        )
      },
      umkm = readArray("umkm") { o ->
        val id = o.optString("umkmId", "")
        if (id.isBlank()) null
        else UmkmEntity(
          umkmId = id,
          namaUsaha = o.optString("namaUsaha", ""),
          pemilik = o.optString("pemilik", ""),
          kategori = o.optString("kategori", ""),
          kontak = o.optString("kontak", ""),
          deskripsi = o.optString("deskripsi", ""),
          status = o.optString("status", "Aktif"),
        )
      },
      logs = readArray("logs") { o ->
        val id = o.optString("logId", "")
        if (id.isBlank()) null
        else LogAktivitasEntity(
          logId = id,
          userId = o.optString("userId", ""),
          aktivitas = o.optString("aktivitas", ""),
          keterangan = o.optString("keterangan", ""),
          tanggal = o.optString("tanggal", SecurityUtils.nowDateTime()),
          createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
        )
      },
    )
  }
}
