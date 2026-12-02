package com.example.data

object WorkspaceSyncMapper {

  private fun str(map: Map<String, Any?>, key: String, default: String = ""): String =
    map[key]?.toString() ?: default

  private fun numLong(map: Map<String, Any?>, key: String, default: Long = 0L): Long =
    (map[key] as? Number)?.toLong() ?: map[key]?.toString()?.toLongOrNull() ?: default

  private suspend fun mapWargaRows(dao: SmartRtDao): List<Map<String, Any?>> =
    dao.getWargaSnapshot().map { w ->
      mapOf<String, Any?>(
        "wargaId" to w.wargaId,
        "nama" to w.nama,
        "noHp" to w.noHp,
        "alamat" to w.alamat,
        "blok" to w.blok,
        "statusKependudukan" to w.statusKependudukan,
        "tanggalInput" to w.tanggalInput,
      )
    }

  private suspend fun mapSuratRows(dao: SmartRtDao): List<Map<String, Any?>> =
    dao.getSuratSnapshot().map { s ->
      mapOf<String, Any?>(
        "pengajuanId" to s.pengajuanId,
        "wargaId" to s.wargaId,
        "jenisSurat" to s.jenisSurat,
        "keperluan" to s.keperluan,
        "status" to s.status,
        "catatanPengurus" to s.catatanPengurus,
        "tanggalPengajuan" to s.tanggalPengajuan,
      )
    }

  private suspend fun mapSosRows(dao: SmartRtDao): List<Map<String, Any?>> =
    dao.getSosSnapshot().map { s ->
      mapOf<String, Any?>(
        "sosId" to s.sosId,
        "wargaId" to s.wargaId,
        "nama" to s.nama,
        "noHp" to s.noHp,
        "lokasi" to s.lokasi,
        "keterangan" to s.keterangan,
        "tanggal" to s.tanggal,
        "status" to s.status,
      )
    }

  private suspend fun mapComplaintRows(dao: SmartRtDao): List<Map<String, Any?>> =
    dao.getPengaduanSnapshot().map { p ->
      mapOf<String, Any?>(
        "aduanId" to p.aduanId,
        "wargaId" to p.wargaId,
        "judul" to p.judul,
        "isi" to p.isi,
        "tanggal" to p.tanggal,
        "status" to p.status,
        "tanggapan" to p.tanggapan,
      )
    }

  private suspend fun mapVoteRows(dao: SmartRtDao): List<Map<String, Any?>> =
    dao.getVotesSnapshot().map { v ->
      mapOf<String, Any?>(
        "voteId" to v.voteId,
        "pollingId" to v.pollingId,
        "wargaId" to v.wargaId,
        "pilihan" to v.pilihan,
        "tanggal" to v.tanggal,
      )
    }

  private suspend fun mapMemberAccountRows(dao: SmartRtDao): List<Map<String, Any?>> =
    dao.observeUsersSnapshot()
      .filter { UserRole.fromKey(it.role) != UserRole.SUPER_ADMIN }
      .map { u ->
        mapOf<String, Any?>(
          "userId" to u.userId,
          "username" to u.username,
          "nama" to u.nama,
          "noHp" to u.noHp,
          "wargaId" to u.wargaId,
          "role" to u.role,
          "status" to u.status,
          "tanggalDaftar" to u.tanggalDaftar,
          "passwordHash" to u.passwordHash,
          "passwordSalt" to u.passwordSalt,
        )
      }

  suspend fun buildLivePayloads(dao: SmartRtDao): Map<String, Pair<List<Map<String, Any?>>, Map<String, Any?>>> {
    val settings = dao.getSettings().map { s ->
      mapOf<String, Any?>(
        "kunci" to s.kunci,
        "nilai" to s.nilai,
        "keterangan" to s.keterangan,
      )
    }

    val approvedKas = dao.getKasSnapshot()
      .filter { KasRtMapper.isApprovedStatus(it.status) }
      .map { KasRtMapper.toLiveKasRow(it) }

    val pengumuman = dao.getPengumumanSnapshot().map { p ->
      mapOf<String, Any?>(
        "kind" to "pengumuman",
        "pengumumanId" to p.pengumumanId,
        "judul" to p.judul,
        "isi" to p.isi,
        "pembuat" to p.pembuat,
        "tanggal" to p.tanggal,
        "status" to p.status,
      )
    }
    val kegiatan = dao.getKegiatanSnapshot().map { k ->
      mapOf<String, Any?>(
        "kind" to "kegiatan",
        "kegiatanId" to k.kegiatanId,
        "namaKegiatan" to k.namaKegiatan,
        "deskripsi" to k.deskripsi,
        "tanggal" to k.tanggal,
        "lokasi" to k.lokasi,
        "status" to k.status,
      )
    }

    val polling = dao.getPollingSnapshot().map { p ->
      mapOf<String, Any?>(
        "pollingId" to p.pollingId,
        "judul" to p.judul,
        "pertanyaan" to p.pertanyaan,
        "tanggalMulai" to p.tanggalMulai,
        "tanggalSelesai" to p.tanggalSelesai,
        "status" to p.status,
        "opsiPipe" to p.opsiPipe,
      )
    }

    val umkm = dao.getUmkmSnapshot().map { u ->
      mapOf<String, Any?>(
        "umkmId" to u.umkmId,
        "namaUsaha" to u.namaUsaha,
        "pemilik" to u.pemilik,
        "kategori" to u.kategori,
        "kontak" to u.kontak,
        "deskripsi" to u.deskripsi,
        "status" to u.status,
      )
    }

    val lingkungan = dao.getLingkunganSnapshot().map { l ->
      mapOf<String, Any?>(
        "laporanId" to l.laporanId,
        "wargaId" to l.wargaId,
        "jenisLaporan" to l.jenisLaporan,
        "keterangan" to l.keterangan,
        "tanggal" to l.tanggal,
        "status" to l.status,
      )
    }

    val demografi = mapWargaRows(dao)
    val service = mapSuratRows(dao)
    val security = mapSosRows(dao)
    val complaints = mapComplaintRows(dao)
    val votes = mapVoteRows(dao)
    val accounts = mapMemberAccountRows(dao)

    return mapOf(
      "settings" to (settings to mapOf("count" to settings.size)),
      "kas" to (approvedKas to mapOf("approvedCount" to approvedKas.size)),
      "community" to ((pengumuman + kegiatan) to mapOf("pengumuman" to pengumuman.size, "kegiatan" to kegiatan.size)),
      "democracy" to (polling to mapOf("count" to polling.size)),
      "umkm" to (umkm to mapOf("count" to umkm.size)),
      "lingkungan" to (lingkungan to mapOf("count" to lingkungan.size)),
      "demografi" to (demografi to mapOf("count" to demografi.size)),
      "service" to (service to mapOf("count" to service.size)),
      "security" to (security to mapOf("count" to security.size)),
      "complaints" to (complaints to mapOf("count" to complaints.size)),
      "votes" to (votes to mapOf("count" to votes.size)),
      "accounts" to (accounts to mapOf("count" to accounts.size)),
    )
  }

  suspend fun buildStaffBundles(dao: SmartRtDao): Map<String, List<Map<String, Any?>>> {
    val warga = mapWargaRows(dao)
    val kasAll = dao.getKasSnapshot().map { KasRtMapper.toStaffKasRow(it) }
    val surat = mapSuratRows(dao)
    val sos = mapSosRows(dao)
    val complaints = mapComplaintRows(dao)
    val votes = mapVoteRows(dao)
    val membersAuth = mapMemberAccountRows(dao)

    val logs = dao.getLogsSnapshot().map { l ->
      mapOf<String, Any?>(
        "logId" to l.logId,
        "userId" to l.userId,
        "aktivitas" to l.aktivitas,
        "keterangan" to l.keterangan,
        "tanggal" to l.tanggal,
        "createdAtMillis" to l.createdAtMillis,
      )
    }

    return mapOf(
      "warga" to warga,
      "kas_all" to kasAll,
      "service" to surat,
      "security" to sos,
      "complaints" to complaints,
      "votes" to votes,
      "members_auth" to membersAuth,
      "logs" to logs,
    )
  }

  private fun parseWargaList(items: List<Map<String, Any?>>): List<WargaEntity> =
    items.mapNotNull { row ->
      val id = str(row, "wargaId")
      val nama = str(row, "nama")
      if (id.isBlank() || nama.isBlank()) null
      else WargaEntity(
        wargaId = id,
        nama = nama,
        noHp = str(row, "noHp"),
        alamat = str(row, "alamat"),
        blok = str(row, "blok"),
        statusKependudukan = str(row, "statusKependudukan", "Tetap"),
        tanggalInput = str(row, "tanggalInput"),
      )
    }

  private fun parseSuratList(items: List<Map<String, Any?>>): List<PengajuanSuratEntity> =
    items.mapNotNull { row ->
      val id = str(row, "pengajuanId")
      if (id.isBlank()) null
      else PengajuanSuratEntity(
        pengajuanId = id,
        wargaId = str(row, "wargaId"),
        jenisSurat = str(row, "jenisSurat"),
        keperluan = str(row, "keperluan"),
        status = str(row, "status", "Menunggu"),
        catatanPengurus = str(row, "catatanPengurus"),
        tanggalPengajuan = str(row, "tanggalPengajuan"),
      )
    }

  private fun parseSosList(items: List<Map<String, Any?>>): List<SosLaporanEntity> =
    items.mapNotNull { row ->
      val id = str(row, "sosId")
      if (id.isBlank()) null
      else SosLaporanEntity(
        sosId = id,
        wargaId = str(row, "wargaId"),
        nama = str(row, "nama"),
        noHp = str(row, "noHp"),
        lokasi = str(row, "lokasi"),
        keterangan = str(row, "keterangan"),
        tanggal = str(row, "tanggal"),
        status = str(row, "status", "Menunggu"),
      )
    }

  private fun parsePengaduanList(items: List<Map<String, Any?>>): List<PengaduanEntity> =
    items.mapNotNull { row ->
      val id = str(row, "aduanId")
      if (id.isBlank()) null
      else PengaduanEntity(
        aduanId = id,
        wargaId = str(row, "wargaId"),
        judul = str(row, "judul"),
        isi = str(row, "isi"),
        tanggal = str(row, "tanggal"),
        status = str(row, "status", "Menunggu"),
        tanggapan = str(row, "tanggapan"),
      )
    }

  private fun parseVoteList(items: List<Map<String, Any?>>): List<SuaraPollingEntity> =
    items.mapNotNull { row ->
      val id = str(row, "voteId")
      if (id.isBlank()) null
      else SuaraPollingEntity(
        voteId = id,
        pollingId = str(row, "pollingId"),
        wargaId = str(row, "wargaId"),
        pilihan = str(row, "pilihan"),
        tanggal = str(row, "tanggal"),
      )
    }

  private fun parseNonAdminUsers(items: List<Map<String, Any?>>): List<UserEntity> =
    items.mapNotNull { row ->
      val userId = str(row, "userId")
      val username = str(row, "username")
      val role = str(row, "role", UserRole.WARGA.key)
      if (userId.isBlank() || username.isBlank() || UserRole.fromKey(role) == UserRole.SUPER_ADMIN) {
        null
      } else {
        UserEntity(
          userId = userId,
          email = "",
          username = username,
          nama = str(row, "nama", username),
          noHp = str(row, "noHp"),
          wargaId = str(row, "wargaId"),
          role = role,
          status = str(row, "status", "aktif"),
          tanggalDaftar = str(row, "tanggalDaftar"),
          passwordHash = str(row, "passwordHash"),
          passwordSalt = str(row, "passwordSalt"),
        )
      }
    }

  suspend fun applyLiveSection(dao: SmartRtDao, section: LiveWorkspaceSection) {
    when (section.sectionId) {
      "settings" -> {
        val entities = section.items.mapNotNull { row ->
          val key = str(row, "kunci")
          if (key.isBlank()) null
          else AppSettingEntity(key, str(row, "nilai"), str(row, "keterangan"))
        }
        if (entities.isNotEmpty()) {
          dao.replaceSettings(entities)
        }
      }

      "kas" -> {
        val entities = section.items.mapNotNull { row ->
          KasRtMapper.parseKasRow(row, defaultStatus = "Disetujui")
        }
        dao.replaceApprovedKas(entities)
      }

      "community" -> {
        val pengumuman = mutableListOf<PengumumanEntity>()
        val kegiatan = mutableListOf<KegiatanEntity>()
        section.items.forEach { row ->
          when (str(row, "kind")) {
            "pengumuman" -> {
              val id = str(row, "pengumumanId")
              if (id.isNotBlank()) {
                pengumuman += PengumumanEntity(
                  pengumumanId = id,
                  judul = str(row, "judul"),
                  isi = str(row, "isi"),
                  pembuat = str(row, "pembuat"),
                  tanggal = str(row, "tanggal"),
                  status = str(row, "status", "Terbit"),
                )
              }
            }
            "kegiatan" -> {
              val id = str(row, "kegiatanId")
              if (id.isNotBlank()) {
                kegiatan += KegiatanEntity(
                  kegiatanId = id,
                  namaKegiatan = str(row, "namaKegiatan"),
                  deskripsi = str(row, "deskripsi"),
                  tanggal = str(row, "tanggal"),
                  lokasi = str(row, "lokasi"),
                  status = str(row, "status", "Terjadwal"),
                )
              }
            }
          }
        }
        dao.replaceCommunity(pengumuman, kegiatan)
      }

      "democracy" -> {
        val entities = section.items.mapNotNull { row ->
          val id = str(row, "pollingId")
          if (id.isBlank()) null
          else PollingEntity(
            pollingId = id,
            judul = str(row, "judul"),
            pertanyaan = str(row, "pertanyaan"),
            tanggalMulai = str(row, "tanggalMulai"),
            tanggalSelesai = str(row, "tanggalSelesai"),
            status = str(row, "status", "Aktif"),
            opsiPipe = str(row, "opsiPipe"),
          )
        }
        dao.replacePolling(entities)
      }

      "umkm" -> {
        val entities = section.items.mapNotNull { row ->
          val id = str(row, "umkmId")
          if (id.isBlank()) null
          else UmkmEntity(
            umkmId = id,
            namaUsaha = str(row, "namaUsaha"),
            pemilik = str(row, "pemilik"),
            kategori = str(row, "kategori"),
            kontak = str(row, "kontak"),
            deskripsi = str(row, "deskripsi"),
            status = str(row, "status", "Aktif"),
          )
        }
        dao.replaceUmkm(entities)
      }

      "lingkungan" -> {
        val entities = section.items.mapNotNull { row ->
          val id = str(row, "laporanId")
          if (id.isBlank()) null
          else LingkunganEntity(
            laporanId = id,
            wargaId = str(row, "wargaId"),
            jenisLaporan = str(row, "jenisLaporan"),
            keterangan = str(row, "keterangan"),
            tanggal = str(row, "tanggal"),
            status = str(row, "status", "Menunggu"),
          )
        }
        dao.replaceLingkungan(entities)
      }

      "demografi" -> dao.replaceWarga(parseWargaList(section.items))
      "service" -> dao.replaceSurat(parseSuratList(section.items))
      "security" -> dao.replaceSos(parseSosList(section.items))
      "complaints" -> dao.replacePengaduan(parsePengaduanList(section.items))
      "votes" -> dao.replaceVotes(parseVoteList(section.items))
      "accounts" -> dao.syncNonAdminUsers(parseNonAdminUsers(section.items))
    }
  }

  suspend fun applyStaffBundle(dao: SmartRtDao, bundle: StaffSyncBundle) {
    when (bundle.bundleId) {
      "warga" -> dao.replaceWarga(parseWargaList(bundle.items))
      "kas_all" -> {
        val list = bundle.items.mapNotNull { row ->
          KasRtMapper.parseKasRow(row, defaultStatus = "Menunggu")
        }
        dao.replaceAllKas(list)
      }
      "service" -> dao.replaceSurat(parseSuratList(bundle.items))
      "security" -> dao.replaceSos(parseSosList(bundle.items))
      "complaints" -> dao.replacePengaduan(parsePengaduanList(bundle.items))
      "votes" -> dao.replaceVotes(parseVoteList(bundle.items))
      "members_auth" -> dao.syncNonAdminUsers(parseNonAdminUsers(bundle.items))
      "logs" -> {
        val list = bundle.items.mapNotNull { row ->
          val id = str(row, "logId")
          if (id.isBlank()) null
          else LogAktivitasEntity(
            logId = id,
            userId = str(row, "userId"),
            aktivitas = str(row, "aktivitas"),
            keterangan = str(row, "keterangan"),
            tanggal = str(row, "tanggal"),
            createdAtMillis = numLong(row, "createdAtMillis", System.currentTimeMillis()),
          )
        }
        if (list.isNotEmpty()) {
          dao.upsertLogs(list)
        }
      }
    }
  }

  suspend fun reapplyPendingCitizenRequestIfMissing(dao: SmartRtDao, req: CitizenRequestRemote): Boolean {
    if (!req.status.equals("pending", ignoreCase = true)) return false
    val p = req.payload
    return when (req.requestType) {
      "surat" -> {
        val id = str(p, "pengajuanId", req.recordId)
        if (id.isBlank() || dao.findPengajuanSuratById(id) != null) return false
        applyCitizenRequest(dao, req)
      }
      "pengaduan" -> {
        val id = str(p, "aduanId", req.recordId)
        if (id.isBlank() || dao.findPengaduanById(id) != null) return false
        applyCitizenRequest(dao, req)
      }
      "sos" -> {
        val id = str(p, "sosId", req.recordId)
        if (id.isBlank() || dao.findSosById(id) != null) return false
        applyCitizenRequest(dao, req)
      }
      "lingkungan" -> {
        val id = str(p, "laporanId", req.recordId)
        if (id.isBlank() || dao.findLingkunganById(id) != null) return false
        applyCitizenRequest(dao, req)
      }
      "vote", "self_profile" -> applyCitizenRequest(dao, req)
      else -> false
    }
  }

  suspend fun applyCitizenRequest(dao: SmartRtDao, req: CitizenRequestRemote): Boolean {
    val p = req.payload
    return when (req.requestType) {
      "surat" -> {
        val id = str(p, "pengajuanId", req.recordId)
        if (id.isBlank()) return false
        dao.upsertPengajuanSurat(
          PengajuanSuratEntity(
            pengajuanId = id,
            wargaId = str(p, "wargaId"),
            jenisSurat = str(p, "jenisSurat"),
            keperluan = str(p, "keperluan"),
            status = "Menunggu",
            catatanPengurus = str(p, "catatanPengurus"),
            tanggalPengajuan = str(p, "tanggalPengajuan", SecurityUtils.todayIso()),
          ),
        )
        true
      }
      "pengaduan" -> {
        val id = str(p, "aduanId", req.recordId)
        if (id.isBlank()) return false
        dao.upsertPengaduan(
          PengaduanEntity(
            aduanId = id,
            wargaId = str(p, "wargaId"),
            judul = str(p, "judul"),
            isi = str(p, "isi"),
            tanggal = str(p, "tanggal", SecurityUtils.todayIso()),
            status = "Menunggu",
            tanggapan = "",
          ),
        )
        true
      }
      "sos" -> {
        val id = str(p, "sosId", req.recordId)
        if (id.isBlank()) return false
        dao.upsertSos(
          SosLaporanEntity(
            sosId = id,
            wargaId = str(p, "wargaId"),
            nama = str(p, "nama"),
            noHp = str(p, "noHp"),
            lokasi = str(p, "lokasi"),
            keterangan = str(p, "keterangan"),
            tanggal = str(p, "tanggal", SecurityUtils.todayIso()),
            status = "Menunggu",
          ),
        )
        true
      }
      "lingkungan" -> {
        val id = str(p, "laporanId", req.recordId)
        if (id.isBlank()) return false
        dao.upsertLingkungan(
          LingkunganEntity(
            laporanId = id,
            wargaId = str(p, "wargaId"),
            jenisLaporan = str(p, "jenisLaporan"),
            keterangan = str(p, "keterangan"),
            tanggal = str(p, "tanggal", SecurityUtils.todayIso()),
            status = "Menunggu",
          ),
        )
        true
      }
      "vote" -> {
        val voteId = str(p, "voteId", req.recordId)
        val pollingId = str(p, "pollingId")
        val wargaId = str(p, "wargaId")
        val pilihan = str(p, "pilihan")
        if (voteId.isBlank() || pollingId.isBlank() || wargaId.isBlank() || pilihan.isBlank()) return false
        if (dao.countCitizenVote(pollingId, wargaId) == 0) {
          dao.insertVote(
            SuaraPollingEntity(
              voteId = voteId,
              pollingId = pollingId,
              wargaId = wargaId,
              pilihan = pilihan,
              tanggal = str(p, "tanggal", SecurityUtils.todayIso()),
            ),
          )
        }
        true
      }
      "self_profile" -> {
        val wargaId = str(p, "wargaId", req.recordId)
        val existing = dao.findWargaById(wargaId) ?: return false
        val noHp = str(p, "noHp").trim()
        val alamat = str(p, "alamat").trim()
        if (noHp.isNotBlank() && alamat.isNotBlank()) {
          dao.upsertWarga(existing.copy(noHp = noHp, alamat = alamat))
        }
        true
      }
      else -> false
    }
  }

  suspend fun applyCitizenRequestResolution(dao: SmartRtDao, req: CitizenRequestRemote): Boolean {
    val resolvedStatus = req.recordStatus.trim()
    val resolvedNote = req.staffNote.trim()
    if (resolvedStatus.isBlank() && resolvedNote.isBlank()) return false
    val p = req.payload
    return when (req.requestType) {
      "surat" -> {
        val id = str(p, "pengajuanId", req.recordId)
        if (id.isBlank()) return false
        val existing = dao.findPengajuanSuratById(id)
        val next = if (existing != null) {
          existing.copy(
            status = resolvedStatus.ifBlank { existing.status },
            catatanPengurus = resolvedNote.ifBlank { existing.catatanPengurus },
          )
        } else {
          PengajuanSuratEntity(
            pengajuanId = id,
            wargaId = str(p, "wargaId"),
            jenisSurat = str(p, "jenisSurat"),
            keperluan = str(p, "keperluan"),
            status = resolvedStatus.ifBlank { "Diproses" },
            catatanPengurus = resolvedNote.ifBlank { str(p, "catatanPengurus") },
            tanggalPengajuan = str(p, "tanggalPengajuan", SecurityUtils.todayIso()),
          )
        }
        if (next != existing) {
          dao.upsertPengajuanSurat(next)
          true
        } else false
      }
      "pengaduan" -> {
        val id = str(p, "aduanId", req.recordId)
        if (id.isBlank()) return false
        val existing = dao.findPengaduanById(id)
        val next = if (existing != null) {
          existing.copy(
            status = resolvedStatus.ifBlank { existing.status },
            tanggapan = resolvedNote.ifBlank { existing.tanggapan },
          )
        } else {
          PengaduanEntity(
            aduanId = id,
            wargaId = str(p, "wargaId"),
            judul = str(p, "judul"),
            isi = str(p, "isi"),
            tanggal = str(p, "tanggal", SecurityUtils.todayIso()),
            status = resolvedStatus.ifBlank { "Diproses" },
            tanggapan = resolvedNote,
          )
        }
        if (next != existing) {
          dao.upsertPengaduan(next)
          true
        } else false
      }
      "sos" -> {
        val id = str(p, "sosId", req.recordId)
        if (id.isBlank()) return false
        val existing = dao.findSosById(id)
        val next = if (existing != null) {
          existing.copy(status = resolvedStatus.ifBlank { existing.status })
        } else {
          SosLaporanEntity(
            sosId = id,
            wargaId = str(p, "wargaId"),
            nama = str(p, "nama"),
            noHp = str(p, "noHp"),
            lokasi = str(p, "lokasi"),
            keterangan = str(p, "keterangan"),
            tanggal = str(p, "tanggal", SecurityUtils.todayIso()),
            status = resolvedStatus.ifBlank { "Diproses" },
          )
        }
        if (next != existing) {
          dao.upsertSos(next)
          true
        } else false
      }
      "lingkungan" -> {
        val id = str(p, "laporanId", req.recordId)
        if (id.isBlank()) return false
        val existing = dao.findLingkunganById(id)
        val next = if (existing != null) {
          existing.copy(status = resolvedStatus.ifBlank { existing.status })
        } else {
          LingkunganEntity(
            laporanId = id,
            wargaId = str(p, "wargaId"),
            jenisLaporan = str(p, "jenisLaporan"),
            keterangan = str(p, "keterangan"),
            tanggal = str(p, "tanggal", SecurityUtils.todayIso()),
            status = resolvedStatus.ifBlank { "Diproses" },
          )
        }
        if (next != existing) {
          dao.upsertLingkungan(next)
          true
        } else false
      }
      else -> false
    }
  }
}
