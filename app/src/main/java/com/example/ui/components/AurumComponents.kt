package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MonthlyCashPoint
import com.example.data.PublicKasSummary
import com.example.data.SecurityUtils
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
import com.example.ui.theme.ObsidianInput
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.SkyInfoBg
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.WarmMuted

@Composable
fun AurumBrandEmblem(
  size: Dp = 48.dp,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(14.dp))
      .border(1.dp, GoldBorderStrong, RoundedCornerShape(14.dp))
      .background(
        Brush.linearGradient(
          colors = listOf(ObsidianSurfaceHigh, ObsidianSurface),
        ),
      ),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.smart_rt_icon_1796021426801),
      contentDescription = "Logo SMART RT",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
  }
}

@Composable
fun AurumCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 16.dp,
  borderColor: Color = GoldBorderSubtle,
  showDecorativeRings: Boolean = false,
  onClick: (() -> Unit)? = null,
  contentPadding: PaddingValues = PaddingValues(18.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  val cardModifier = modifier
    .clip(shape)
    .background(
      brush = Brush.linearGradient(
        colors = listOf(ObsidianSurfaceElevated, ObsidianSurface),
      ),
    )
    .border(1.dp, borderColor, shape)
    .then(
      if (showDecorativeRings) {
        Modifier.drawBehind {
          val ringCenter = Offset(size.width - 12.dp.toPx(), 10.dp.toPx())
          drawCircle(
            color = ChampagneGold.copy(alpha = 0.12f),
            radius = 44.dp.toPx(),
            center = ringCenter,
            style = Stroke(width = 1.dp.toPx()),
          )
          drawCircle(
            color = ChampagneGold.copy(alpha = 0.06f),
            radius = 64.dp.toPx(),
            center = ringCenter,
            style = Stroke(width = 1.dp.toPx()),
          )
        }
      } else Modifier,
    )
    .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

  Column(
    modifier = cardModifier.padding(contentPadding),
    content = content,
  )
}

@Composable
fun AurumGoldButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  Button(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(12.dp),
    colors = ButtonDefaults.buttonColors(
      containerColor = Color.Transparent,
      contentColor = ObsidianBg,
      disabledContainerColor = ObsidianSurfaceHigh,
      disabledContentColor = WarmMuted,
    ),
    contentPadding = PaddingValues(0.dp),
    modifier = modifier.height(48.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          brush = if (enabled) {
            Brush.linearGradient(
              colors = listOf(ChampagneGoldBright, ChampagneGold, ChampagneGoldDeep),
            )
          } else {
            Brush.linearGradient(listOf(ObsidianSurfaceHigh, ObsidianSurfaceHigh))
          },
          shape = RoundedCornerShape(12.dp),
        )
        .padding(horizontal = 18.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = if (enabled) ObsidianBg else WarmMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun AurumOutlinedButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  tint: Color = ChampagneGoldLight,
) {
  OutlinedButton(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
    colors = ButtonDefaults.outlinedButtonColors(
      containerColor = ObsidianSurfaceElevated.copy(alpha = 0.5f),
      contentColor = tint,
    ),
    modifier = modifier.height(46.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun AurumStatusBadge(
  status: String,
  modifier: Modifier = Modifier,
) {
  val lower = status.trim().lowercase()
  val (fg, bg) = when {
    lower in setOf("disetujui", "selesai", "aktif", "terbit", "published", "approved") ->
      EmeraldGreen to EmeraldGreenBg
    lower in setOf("menunggu", "pending", "terjadwal", "diproses") ->
      AmberGold to AmberGoldBg
    lower in setOf("ditolak", "batal", "nonaktif", "pindah", "meninggal") ->
      CoralRed to CoralRedBg
    else -> SkyInfo to SkyInfoBg
  }
  Surface(
    modifier = modifier,
    color = bg,
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, fg.copy(alpha = 0.28f)),
  ) {
    Text(
      text = status.ifBlank { "-" },
      style = MaterialTheme.typography.labelMedium,
      color = fg,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      maxLines = 1,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RealtimeKasDashboardCard(
  summary: PublicKasSummary,
  modifier: Modifier = Modifier,
  kickerLabel: String = "TRANSPARANSI WILAYAH",
  title: String = "Realtime Kas RT",
  subtitle: String = "Transparansi pemasukan & pengeluaran dana wilayah yang telah diverifikasi Ketua RT.",
  maxRecentItems: Int = 5,
) {
  AurumCard(
    modifier = modifier.fillMaxWidth(),
    cornerRadius = 20.dp,
    borderColor = GoldBorderMedium,
    showDecorativeRings = true,
  ) {
    // Kicker row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(if (summary.publik) EmeraldGreen else AmberGold),
        )
        Text(
          text = if (summary.publik) "$kickerLabel · LIVE" else kickerLabel,
          style = MaterialTheme.typography.labelSmall,
          color = ChampagneGold,
        )
      }
      if (summary.publik && summary.pendingCount > 0) {
        Surface(
          color = AmberGoldBg,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.28f)),
        ) {
          Text(
            text = "${summary.pendingCount} Menunggu ACC",
            style = MaterialTheme.typography.labelSmall,
            color = AmberGold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Text(
      text = title,
      style = MaterialTheme.typography.headlineMedium,
      color = ChampagneGoldBright,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodySmall,
      color = WarmMuted,
    )

    if (!summary.publik) {
      Spacer(modifier = Modifier.height(18.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(ObsidianInput)
          .border(1.dp, GoldBorderSubtle, RoundedCornerShape(14.dp))
          .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Lock,
          contentDescription = "Kas disembunyikan",
          tint = ChampagneGold,
        )
        Text(
          text = "Ringkasan kas publik saat ini dinonaktifkan oleh Super Admin. Silakan masuk untuk mengakses laporan internal.",
          style = MaterialTheme.typography.bodySmall,
          color = WarmMuted,
        )
      }
      return@AurumCard
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Hero Saldo Card
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(
          Brush.linearGradient(
            colors = listOf(
              ChampagneGold.copy(alpha = 0.18f),
              ChampagneGold.copy(alpha = 0.05f),
            ),
          ),
        )
        .border(1.dp, GoldBorderMedium, RoundedCornerShape(16.dp))
        .padding(16.dp),
    ) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "SALDO KAS TERKINI",
            style = MaterialTheme.typography.labelSmall,
            color = ChampagneGoldLight,
          )
          Icon(
            imageVector = Icons.Rounded.AccountBalanceWallet,
            contentDescription = null,
            tint = ChampagneGoldLight,
            modifier = Modifier.size(18.dp),
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = SecurityUtils.formatRupiah(summary.saldo),
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 26.sp,
          color = ChampagneGoldBright,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = null,
            tint = EmeraldGreen,
            modifier = Modifier.size(13.dp),
          )
          Text(
            text = "${summary.approvedCount} transaksi terverifikasi",
            style = MaterialTheme.typography.bodySmall,
            color = WarmMuted,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Total Masuk & Total Keluar cards
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      MetricTile(
        label = "Total Pemasukan",
        amount = summary.totalMasuk,
        accentColor = EmeraldGreen,
        isMasuk = true,
        modifier = Modifier.weight(1f),
      )
      MetricTile(
        label = "Total Pengeluaran",
        amount = summary.totalKeluar,
        accentColor = CoralRed,
        isMasuk = false,
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Visual Analytics Dashboard: Donut Ratio + Monthly Cash Flow Bar Chart
    Text(
      text = "DASHBOARD VISUAL DANA",
      style = MaterialTheme.typography.labelSmall,
      color = ChampagneGold,
    )
    Spacer(modifier = Modifier.height(10.dp))

    // 1. Donut Chart + Allocation summary
    CashRatioDonutSection(
      totalMasuk = summary.totalMasuk,
      totalKeluar = summary.totalKeluar,
    )

    if (summary.monthlyFlow.isNotEmpty()) {
      Spacer(modifier = Modifier.height(14.dp))
      // 2. Monthly Bar Chart
      MonthlyCashBarChart(points = summary.monthlyFlow)
    }

    if (summary.topCategories.isNotEmpty()) {
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = "ALOKASI KATEGORI UTAMA",
        style = MaterialTheme.typography.labelSmall,
        color = ChampagneGold,
      )
      Spacer(modifier = Modifier.height(8.dp))
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        summary.topCategories.forEach { cat ->
          val accent = if (cat.isMasuk) EmeraldGreen else CoralRed
          val bg = if (cat.isMasuk) EmeraldGreenBg else CoralRedBg
          Surface(
            color = bg,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(6.dp)
                  .clip(CircleShape)
                  .background(accent),
              )
              Text(
                text = cat.kategori,
                style = MaterialTheme.typography.labelSmall,
                color = IvoryText,
              )
              Text(
                text = SecurityUtils.formatCompactRupiah(cat.total),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent,
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(16.dp))
    HorizontalDivider(color = GoldBorderSubtle)
    Spacer(modifier = Modifier.height(12.dp))

    // Latest Approved Transactions
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Transaksi Publik Terbaru",
        style = MaterialTheme.typography.titleSmall,
        color = IvoryText,
      )
      Text(
        text = "${summary.transaksi.take(maxRecentItems).size} item",
        style = MaterialTheme.typography.labelSmall,
        color = WarmMuted,
      )
    }

    Spacer(modifier = Modifier.height(8.dp))

    val visibleTx = summary.transaksi.take(maxRecentItems)
    if (visibleTx.isEmpty()) {
      Text(
        text = "Belum ada transaksi yang disetujui untuk ditampilkan.",
        style = MaterialTheme.typography.bodySmall,
        color = WarmMuted,
        modifier = Modifier.padding(vertical = 8.dp),
      )
    } else {
      visibleTx.forEachIndexed { index, tx ->
        val isMasuk = tx.jenis.contains("masuk", ignoreCase = true)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
              text = tx.keteranganPublik.ifBlank { tx.kategori },
              style = MaterialTheme.typography.bodyMedium,
              color = IvoryText,
              fontWeight = FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${SecurityUtils.formatDisplayDate(tx.tanggal)} · ${tx.kategori}",
              style = MaterialTheme.typography.bodySmall,
              color = WarmMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = (if (isMasuk) "+ " else "− ") + SecurityUtils.formatRupiah(tx.nominal),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = if (isMasuk) EmeraldGreen else CoralRed,
          )
        }
        if (index < visibleTx.lastIndex) {
          HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
        }
      }
    }

    if (summary.updatedAtFormatted.isNotBlank()) {
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "Sinkronisasi real-time · diperbarui ${summary.updatedAtFormatted}",
        style = MaterialTheme.typography.labelSmall,
        color = SlateMuted,
      )
    }
  }
}

@Composable
private fun MetricTile(
  label: String,
  amount: Long,
  accentColor: Color,
  isMasuk: Boolean,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(ObsidianInput.copy(alpha = 0.85f))
      .border(1.dp, GoldBorderSubtle, RoundedCornerShape(14.dp))
      .padding(12.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = if (isMasuk) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
        contentDescription = null,
        tint = accentColor,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = WarmMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = SecurityUtils.formatRupiah(amount),
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 14.sp,
      color = IvoryText,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun CashRatioDonutSection(
  totalMasuk: Long,
  totalKeluar: Long,
) {
  val totalVolume = (totalMasuk + totalKeluar).coerceAtLeast(1L)
  val masukFraction = totalMasuk.toFloat() / totalVolume.toFloat()
  val keluarFraction = totalKeluar.toFloat() / totalVolume.toFloat()
  val reserveRatio = if (totalMasuk > 0) ((totalMasuk - totalKeluar).coerceAtLeast(0L) * 100 / totalMasuk).toInt() else 0

  var animatedReady by remember { mutableStateOf(false) }
  LaunchedEffect(totalMasuk, totalKeluar) { animatedReady = true }
  val sweepProgress by animateFloatAsState(
    targetValue = if (animatedReady) 1f else 0f,
    animationSpec = tween(durationMillis = 700),
    label = "donutSweep",
  )

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(ObsidianInput.copy(alpha = 0.72f))
      .border(1.dp, GoldBorderSubtle, RoundedCornerShape(14.dp))
      .padding(14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Box(
      modifier = Modifier.size(86.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 11.dp.toPx()
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        drawArc(
          color = ObsidianSurfaceHigh,
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )

        val masukSweep = (360f * masukFraction) * sweepProgress
        val keluarSweep = (360f * keluarFraction) * sweepProgress

        if (masukSweep > 0f) {
          drawArc(
            color = EmeraldGreen,
            startAngle = -90f,
            sweepAngle = masukSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
          )
        }
        if (keluarSweep > 0f) {
          drawArc(
            color = CoralRed,
            startAngle = -90f + masukSweep,
            sweepAngle = keluarSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
          )
        }
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "$reserveRatio%",
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
          color = ChampagneGoldBright,
        )
        Text(
          text = "Sisa Kas",
          style = MaterialTheme.typography.bodySmall,
          fontSize = 9.sp,
          color = WarmMuted,
        )
      }
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "Rasio Pemasukan vs Pengeluaran",
        style = MaterialTheme.typography.labelMedium,
        color = IvoryText,
      )
      LegendBarRow(
        label = "Pemasukan",
        percent = (masukFraction * 100).toInt(),
        color = EmeraldGreen,
        fraction = masukFraction,
      )
      LegendBarRow(
        label = "Pengeluaran",
        percent = (keluarFraction * 100).toInt(),
        color = CoralRed,
        fraction = keluarFraction,
      )
    }
  }
}

@Composable
private fun LegendBarRow(
  label: String,
  percent: Int,
  color: Color,
  fraction: Float,
) {
  Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(color),
        )
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = WarmMuted)
      }
      Text(
        text = "$percent%",
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = IvoryText,
      )
    }
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(5.dp)
        .clip(RoundedCornerShape(999.dp))
        .background(ObsidianSurfaceHigh),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth(fraction.coerceIn(0f, 1f))
          .height(5.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(color),
      )
    }
  }
}

@Composable
private fun MonthlyCashBarChart(points: List<MonthlyCashPoint>) {
  val maxAmount = points.maxOfOrNull { maxOf(it.masuk, it.keluar) }?.coerceAtLeast(1L) ?: 1L

  var animateBars by remember { mutableStateOf(false) }
  LaunchedEffect(points) { animateBars = true }
  val animFactor by animateFloatAsState(
    targetValue = if (animateBars) 1f else 0f,
    animationSpec = tween(durationMillis = 650),
    label = "barRise",
  )

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(ObsidianInput.copy(alpha = 0.72f))
      .border(1.dp, GoldBorderSubtle, RoundedCornerShape(14.dp))
      .padding(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Tren Arus Kas Bulanan",
        style = MaterialTheme.typography.labelMedium,
        color = IvoryText,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ChartDotLabel("Masuk", EmeraldGreen)
        ChartDotLabel("Keluar", CoralRed)
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(110.dp),
    ) {
      val groupCount = points.size.coerceAtLeast(1)
      val groupWidth = size.width / groupCount
      val barWidth = (groupWidth * 0.24f).coerceIn(8.dp.toPx(), 18.dp.toPx())
      val gap = 4.dp.toPx()

      // 3 subtle horizontal gridlines
      for (i in 0..2) {
        val y = size.height * (i / 2f)
        drawLine(
          color = Color.White.copy(alpha = 0.06f),
          start = Offset(0f, y),
          end = Offset(size.width, y),
          strokeWidth = 1.dp.toPx(),
        )
      }

      points.forEachIndexed { idx, point ->
        val centerX = groupWidth * idx + groupWidth / 2f
        val masukHeight = (point.masuk.toFloat() / maxAmount.toFloat()) * (size.height - 6.dp.toPx()) * animFactor
        val keluarHeight = (point.keluar.toFloat() / maxAmount.toFloat()) * (size.height - 6.dp.toPx()) * animFactor

        if (masukHeight > 0f) {
          drawRoundRect(
            color = EmeraldGreen,
            topLeft = Offset(centerX - barWidth - gap / 2f, size.height - masukHeight),
            size = Size(barWidth, masukHeight),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          )
        }
        if (keluarHeight > 0f) {
          drawRoundRect(
            color = CoralRed,
            topLeft = Offset(centerX + gap / 2f, size.height - keluarHeight),
            size = Size(barWidth, keluarHeight),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    Row(modifier = Modifier.fillMaxWidth()) {
      points.forEach { point ->
        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = point.periodLabel,
            style = MaterialTheme.typography.labelSmall,
            color = WarmMuted,
            maxLines = 1,
          )
          Text(
            text = SecurityUtils.formatCompactRupiah(point.masuk - point.keluar),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.sp,
            color = ChampagneGoldLight,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun ChartDotLabel(label: String, color: Color) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(
      modifier = Modifier
        .size(6.dp)
        .clip(CircleShape)
        .background(color),
    )
    Text(text = label, style = MaterialTheme.typography.bodySmall, color = WarmMuted)
  }
}
