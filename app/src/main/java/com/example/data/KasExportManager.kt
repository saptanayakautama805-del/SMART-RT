package com.example.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object KasExportManager {

  fun defaultFileName(extension: String): String {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    return "Realtime_Kas_RT_$stamp.$extension"
  }

  fun buildRealtimeKasCsv(
    actor: UserEntity,
    region: RegionInfo,
    branding: BrandingConfig,
    summary: PublicKasSummary,
    allTransactions: List<KasTransaksiEntity>,
  ): String {
    val sb = StringBuilder()
    fun row(vararg cells: Any?) {
      sb.append(cells.joinToString(",") { SecurityUtils.sanitizeCsvCell(it) }).append("\n")
    }

    val exportedAt = SecurityUtils.nowDateTime()
    row("LAPORAN ARSIP REALTIME KAS RT")
    row("Identitas Portal", "${branding.brandTitle} (${branding.brandSubtitle})")
    row("Wilayah", "${region.namaRt}, Kel. ${region.kelurahan}, ${region.kota}")
    row("Diekspor Oleh", "${actor.nama} (@${actor.username})")
    row("Waktu Ekspor", exportedAt)
    row("Saldo Kas Terkini (Disetujui)", summary.saldo)
    row("Total Pemasukan (Disetujui)", summary.totalMasuk)
    row("Total Pengeluaran (Disetujui)", summary.totalKeluar)
    row("Jumlah Transaksi Disetujui", summary.approvedCount)
    row("Jumlah Transaksi Menunggu ACC", summary.pendingCount)
    sb.append("\n")

    if (summary.monthlyFlow.isNotEmpty()) {
      row("RINGKASAN ARUS KAS BULANAN (DISETUJUI)")
      row("Periode", "Pemasukan", "Pengeluaran", "Selisih")
      summary.monthlyFlow.forEach { m ->
        row(m.periodLabel, m.masuk, m.keluar, m.masuk - m.keluar)
      }
      sb.append("\n")
    }

    row("DAFTAR TRANSAKSI KAS RT")
    row(
      "TransaksiID",
      "Tanggal",
      "Jenis",
      "Kategori",
      "KeteranganPublik",
      "KeteranganInternal",
      "Nominal",
      "Status",
      "Petugas",
      "DiperiksaOleh",
    )
    allTransactions.forEach { tx ->
      row(
        tx.transaksiId,
        tx.tanggal,
        tx.jenis,
        tx.kategori,
        tx.keteranganPublik,
        tx.keterangan,
        tx.nominal,
        tx.status,
        tx.petugas,
        tx.diperiksaOleh,
      )
    }

    return sb.toString()
  }

  fun buildRealtimeKasPdfBytes(
    actor: UserEntity,
    region: RegionInfo,
    branding: BrandingConfig,
    summary: PublicKasSummary,
    allTransactions: List<KasTransaksiEntity>,
  ): ByteArray {
    val pageWidth = 595
    val pageHeight = 842
    val margin = 34f
    val contentWidth = pageWidth - (margin * 2)

    return try {
      val pdf = PdfDocument()
      try {
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        val darkHeaderPaint = Paint().apply { color = Color.rgb(20, 22, 31) }
        val goldPaint = Paint().apply {
          color = Color.rgb(184, 142, 48)
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          textSize = 11f
        }
        val titlePaint = Paint().apply {
          color = Color.WHITE
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          textSize = 16f
        }
        val headerSubPaint = Paint().apply {
          color = Color.rgb(225, 225, 232)
          textSize = 9.5f
        }
        val sectionPaint = Paint().apply {
          color = Color.rgb(30, 34, 48)
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          textSize = 11f
        }
        val bodyPaint = Paint().apply {
          color = Color.rgb(42, 45, 58)
          textSize = 8.8f
        }
        val boldBodyPaint = Paint().apply {
          color = Color.rgb(20, 22, 31)
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          textSize = 8.8f
        }
        val mutedPaint = Paint().apply {
          color = Color.rgb(110, 114, 128)
          textSize = 8f
        }
        val greenPaint = Paint().apply {
          color = Color.rgb(16, 138, 84)
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          textSize = 9f
        }
        val redPaint = Paint().apply {
          color = Color.rgb(198, 48, 48)
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          textSize = 9f
        }
        val amberPaint = Paint().apply {
          color = Color.rgb(180, 112, 14)
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          textSize = 8.5f
        }
        val boxFillPaint = Paint().apply { color = Color.rgb(246, 244, 238) }
        val rowAltPaint = Paint().apply { color = Color.rgb(248, 249, 252) }
        val tableHeaderBgPaint = Paint().apply { color = Color.rgb(34, 38, 52) }
        val borderPaint = Paint().apply {
          color = Color.rgb(212, 200, 170)
          style = Paint.Style.STROKE
          strokeWidth = 1f
        }

        fun drawPageFooter(c: Canvas, num: Int) {
          c.drawLine(margin, pageHeight - 30f, pageWidth - margin, pageHeight - 30f, borderPaint)
          c.drawText(
            "${branding.brandTitle} · Arsip Resmi Realtime Kas RT · ${region.namaRt}",
            margin,
            pageHeight - 16f,
            mutedPaint,
          )
          val pageLabel = "Halaman $num"
          c.drawText(pageLabel, pageWidth - margin - mutedPaint.measureText(pageLabel), pageHeight - 16f, mutedPaint)
        }

        fun drawTableHeader(c: Canvas, topY: Float): Float {
          val headerH = 22f
          c.drawRect(margin, topY, pageWidth - margin, topY + headerH, tableHeaderBgPaint)
          val whiteText = Paint(boldBodyPaint).apply { color = Color.WHITE; textSize = 8.5f }
          val baseY = topY + 14.5f
          c.drawText("Tanggal", margin + 6f, baseY, whiteText)
          c.drawText("Kategori & Keterangan", margin + 72f, baseY, whiteText)
          c.drawText("Status", margin + 332f, baseY, whiteText)
          c.drawText("Nominal", margin + 412f, baseY, whiteText)
          c.drawText("Petugas", margin + 482f, baseY, whiteText)
          return topY + headerH
        }

        fun startNewPage(): Float {
          drawPageFooter(canvas, pageNumber)
          pdf.finishPage(page)
          pageNumber++
          page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
          canvas = page.canvas
          canvas.drawText(
            "LAPORAN REALTIME KAS RT (${region.namaRt}) — Lanjutan",
            margin,
            36f,
            sectionPaint,
          )
          return drawTableHeader(canvas, 46f)
        }

        // Top Header Banner
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 96f, darkHeaderPaint)
        canvas.drawText("${branding.brandTitle.uppercase()} · ${branding.brandSubtitle}", margin, 26f, goldPaint)
        canvas.drawText("LAPORAN ARSIP REALTIME KAS RT", margin, 48f, titlePaint)
        canvas.drawText(
          "${region.namaRt} · Kel. ${region.kelurahan}, ${region.kota}",
          margin,
          66f,
          headerSubPaint,
        )
        canvas.drawText(
          "Diekspor: ${SecurityUtils.nowDateTime()} · Super Admin: ${actor.nama} (@${actor.username})",
          margin,
          82f,
          headerSubPaint,
        )

        var y = 114f

        // Summary Cards (3 columns)
        val boxGap = 10f
        val boxW = (contentWidth - boxGap * 2) / 3f
        val boxH = 54f
        val kpis = listOf(
          Triple("SALDO KAS TERKINI", SecurityUtils.formatRupiah(summary.saldo), goldPaint),
          Triple("TOTAL PEMASUKAN", SecurityUtils.formatRupiah(summary.totalMasuk), greenPaint),
          Triple("TOTAL PENGELUARAN", SecurityUtils.formatRupiah(summary.totalKeluar), redPaint),
        )
        kpis.forEachIndexed { idx, (label, amount, valuePaint) ->
          val left = margin + idx * (boxW + boxGap)
          canvas.drawRect(left, y, left + boxW, y + boxH, boxFillPaint)
          canvas.drawRect(left, y, left + boxW, y + boxH, borderPaint)
          canvas.drawText(label, left + 10f, y + 18f, mutedPaint)
          val valPaintSized = Paint(valuePaint).apply { textSize = 11.5f }
          canvas.drawText(truncateText(amount, valPaintSized, boxW - 20f), left + 10f, y + 38f, valPaintSized)
        }
        y += boxH + 14f

        canvas.drawText(
          "Ringkasan Verifikasi: ${summary.approvedCount} disetujui · ${summary.pendingCount} menunggu persetujuan · Total ${allTransactions.size} catatan",
          margin,
          y,
          bodyPaint,
        )
        y += 18f

        if (summary.monthlyFlow.isNotEmpty()) {
          canvas.drawText("Rekapitulasi Arus Kas Bulanan (Disetujui)", margin, y, sectionPaint)
          y += 8f
          summary.monthlyFlow.take(6).forEach { m ->
            val line = "${m.periodLabel}: Masuk ${SecurityUtils.formatRupiah(m.masuk)}  |  Keluar ${SecurityUtils.formatRupiah(m.keluar)}  |  Selisih ${SecurityUtils.formatRupiah(m.masuk - m.keluar)}"
            canvas.drawText(truncateText(line, bodyPaint, contentWidth), margin + 4f, y + 11f, bodyPaint)
            y += 15f
          }
          y += 10f
        }

        canvas.drawText("Buku Besar Transaksi Kas RT", margin, y, sectionPaint)
        y += 8f
        y = drawTableHeader(canvas, y)

        if (allTransactions.isEmpty()) {
          canvas.drawText("Belum ada data transaksi kas.", margin + 8f, y + 18f, mutedPaint)
        } else {
          allTransactions.forEachIndexed { idx, tx ->
            val rowH = 28f
            if (y + rowH > pageHeight - 44f) {
              y = startNewPage()
            }
            if (idx % 2 == 1) {
              canvas.drawRect(margin, y, pageWidth - margin, y + rowH, rowAltPaint)
            }
            val textY1 = y + 12f
            val textY2 = y + 22.5f

            canvas.drawText(truncateText(tx.tanggal, bodyPaint, 62f), margin + 6f, textY1, bodyPaint)
            canvas.drawText(truncateText(tx.transaksiId, mutedPaint, 62f), margin + 6f, textY2, mutedPaint)

            val desc = tx.keteranganPublik.ifBlank { tx.keterangan }.ifBlank { "-" }
            canvas.drawText(truncateText("${tx.jenis} · ${tx.kategori}", boldBodyPaint, 252f), margin + 72f, textY1, boldBodyPaint)
            canvas.drawText(truncateText(desc, mutedPaint, 252f), margin + 72f, textY2, mutedPaint)

            val statusLower = tx.status.lowercase()
            val stPaint = when {
              statusLower in setOf("disetujui", "approved") -> greenPaint
              statusLower in setOf("ditolak", "rejected") -> redPaint
              else -> amberPaint
            }
            canvas.drawText(truncateText(tx.status, stPaint, 72f), margin + 332f, textY1, stPaint)

            val isMasuk = tx.jenis.equals("Masuk", ignoreCase = true)
            val nomPaint = if (isMasuk) greenPaint else redPaint
            val nomText = (if (isMasuk) "+" else "-") + SecurityUtils.formatCompactRupiah(tx.nominal)
            canvas.drawText(truncateText(nomText, nomPaint, 66f), margin + 412f, textY1, nomPaint)

            canvas.drawText(truncateText(tx.petugas.ifBlank { "-" }, bodyPaint, 58f), margin + 482f, textY1, bodyPaint)

            canvas.drawLine(margin, y + rowH, pageWidth - margin, y + rowH, Paint(borderPaint).apply {
              color = Color.rgb(232, 234, 240)
            })
            y += rowH
          }
        }

        drawPageFooter(canvas, pageNumber)
        pdf.finishPage(page)

        ByteArrayOutputStream().use { out ->
          pdf.writeTo(out)
          out.toByteArray()
        }
      } finally {
        pdf.close()
      }
    } catch (_: Throwable) {
      buildFallbackPdfBytes(actor, region, branding, summary, allTransactions)
    }
  }

  private fun buildFallbackPdfBytes(
    actor: UserEntity,
    region: RegionInfo,
    branding: BrandingConfig,
    summary: PublicKasSummary,
    allTransactions: List<KasTransaksiEntity>,
  ): ByteArray {
    fun escapePdf(s: String): String = s
      .replace("\\", "\\\\")
      .replace("(", "\\(")
      .replace(")", "\\)")
      .replace(Regex("[^\\x20-\\x7E]"), " ")

    val lines = mutableListOf(
      "LAPORAN ARSIP REALTIME KAS RT - ${branding.brandTitle} (${branding.brandSubtitle})",
      "Wilayah: ${region.namaRt}, Kel. ${region.kelurahan}, ${region.kota}",
      "Diekspor: ${SecurityUtils.nowDateTime()} oleh ${actor.nama} (@${actor.username})",
      "--------------------------------------------------------------------------------",
      "Saldo Kas Terkini  : ${SecurityUtils.formatRupiah(summary.saldo)}",
      "Total Pemasukan    : ${SecurityUtils.formatRupiah(summary.totalMasuk)}",
      "Total Pengeluaran  : ${SecurityUtils.formatRupiah(summary.totalKeluar)}",
      "Status Verifikasi  : ${summary.approvedCount} disetujui | ${summary.pendingCount} menunggu ACC",
      "--------------------------------------------------------------------------------",
      "DAFTAR TRANSAKSI KAS RT:",
    )
    allTransactions.take(45).forEach { tx ->
      val sign = if (tx.jenis.equals("Masuk", ignoreCase = true)) "+" else "-"
      val desc = tx.keteranganPublik.ifBlank { tx.keterangan }.ifBlank { "-" }
      lines += "${tx.tanggal} | ${tx.transaksiId} | ${tx.jenis} | ${tx.kategori} | $sign${SecurityUtils.formatRupiah(tx.nominal)} | ${tx.status} | $desc"
    }

    val streamBuilder = StringBuilder("BT\n/F1 10 Tf\n36 800 Td\n13 TL\n")
    lines.forEachIndexed { idx, line ->
      if (idx > 0) streamBuilder.append("T*\n")
      streamBuilder.append("(${escapePdf(line.take(95))}) Tj\n")
    }
    streamBuilder.append("ET\n")
    val streamBytes = streamBuilder.toString().toByteArray(Charsets.US_ASCII)

    val objects = listOf(
      "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
      "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
      "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
      "4 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n${String(streamBytes, Charsets.US_ASCII)}endstream\nendobj\n",
      "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
    )

    val out = StringBuilder("%PDF-1.4\n")
    val offsets = mutableListOf<Int>()
    objects.forEach { obj ->
      offsets += out.length
      out.append(obj)
    }
    val xrefStart = out.length
    out.append("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
    offsets.forEach { off ->
      out.append(String.format(Locale.US, "%010d 00000 n \n", off))
    }
    out.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF\n")
    return out.toString().toByteArray(Charsets.US_ASCII)
  }

  private fun truncateText(text: String, paint: Paint, maxWidth: Float): String {
    if (paint.measureText(text) <= maxWidth) return text
    var end = text.length
    while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
      end--
    }
    return if (end <= 1) text.take(1) else text.substring(0, end) + "…"
  }

  fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray) {
    context.contentResolver.openOutputStream(uri)?.use { stream ->
      stream.write(bytes)
      stream.flush()
    } ?: throw IllegalStateException("Gagal membuka lokasi penyimpanan file.")
  }

  fun createShareFileUri(context: Context, fileName: String, bytes: ByteArray): Uri {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(exportDir, fileName)
    outFile.writeBytes(bytes)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
  }
}
