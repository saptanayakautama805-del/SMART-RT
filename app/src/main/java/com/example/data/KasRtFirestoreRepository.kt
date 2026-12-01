package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class KasTransaksiRemote(
  @DocumentId val id: String = "",
  val ownerId: String = "",
  val transaksiId: String = "",
  val tanggal: String = "",
  val jenis: String = "Masuk",
  val kategori: String = "Umum",
  val keterangan: String = "",
  val keteranganPublik: String = "",
  val nominal: Long = 0L,
  val petugas: String = "",
  val status: String = "Menunggu",
  val diperiksaOleh: String = "",
  val diperiksaPada: String = "",
  val createdAtMillis: Long = 0L,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toEntity(): KasTransaksiEntity {
    val resolvedId = transaksiId.ifBlank { id }
    val fallbackCreated = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    return KasTransaksiEntity(
      transaksiId = resolvedId,
      tanggal = tanggal,
      jenis = if (jenis.equals("Keluar", ignoreCase = true)) "Keluar" else "Masuk",
      kategori = kategori.ifBlank { "Umum" },
      keterangan = keterangan,
      keteranganPublik = keteranganPublik,
      nominal = nominal,
      petugas = petugas,
      status = status.ifBlank { "Menunggu" },
      diperiksaOleh = diperiksaOleh,
      diperiksaPada = diperiksaPada,
      createdAtMillis = if (createdAtMillis > 0L) createdAtMillis else fallbackCreated,
    )
  }
}

data class KasRtLiveSnapshot(
  val workspaceId: String = KasRtFirestoreRepository.DEFAULT_WORKSPACE_ID,
  val ownerId: String = "",
  val updatedByName: String = "",
  val transactions: List<KasTransaksiEntity> = emptyList(),
  val summary: PublicKasSummary = PublicKasSummary(),
  val updatedAtMillis: Long? = null,
)

sealed interface KasSnapshotUiState {
  data object Idle : KasSnapshotUiState
  data object Loading : KasSnapshotUiState
  data class Ready(val snapshot: KasRtLiveSnapshot) : KasSnapshotUiState
  data class Error(val message: String) : KasSnapshotUiState
}

object KasRtMapper {
  private fun str(map: Map<String, Any?>, key: String, default: String = ""): String =
    map[key]?.toString() ?: default

  private fun numLong(map: Map<String, Any?>, key: String, default: Long = 0L): Long =
    (map[key] as? Number)?.toLong() ?: map[key]?.toString()?.toLongOrNull() ?: default

  fun isApprovedStatus(status: String): Boolean =
    status.equals("Disetujui", ignoreCase = true) ||
      status.equals("Approved", ignoreCase = true)

  fun isPendingStatus(status: String): Boolean =
    status.equals("Menunggu", ignoreCase = true) ||
      status.equals("Pending", ignoreCase = true) ||
      status.isBlank()

  fun parseKasRow(
    row: Map<String, Any?>,
    defaultStatus: String = "Disetujui",
  ): KasTransaksiEntity? {
    val id = str(row, "transaksiId").trim()
    val tanggal = str(row, "tanggal").trim()
    if (id.isBlank() || tanggal.isBlank()) return null
    val rawJenis = str(row, "jenis", "Masuk")
    return KasTransaksiEntity(
      transaksiId = id,
      tanggal = tanggal,
      jenis = if (rawJenis.equals("Keluar", ignoreCase = true)) "Keluar" else "Masuk",
      kategori = str(row, "kategori", "Umum").ifBlank { "Umum" },
      keterangan = str(row, "keterangan"),
      keteranganPublik = str(row, "keteranganPublik"),
      nominal = numLong(row, "nominal", 0L).coerceAtLeast(0L),
      petugas = str(row, "petugas"),
      status = str(row, "status", defaultStatus).ifBlank { defaultStatus },
      diperiksaOleh = str(row, "diperiksaOleh"),
      diperiksaPada = str(row, "diperiksaPada"),
      createdAtMillis = numLong(row, "createdAtMillis", System.currentTimeMillis()),
    )
  }

  fun toLiveKasRow(tx: KasTransaksiEntity): Map<String, Any?> = mapOf(
    "transaksiId" to tx.transaksiId,
    "tanggal" to tx.tanggal,
    "jenis" to if (tx.jenis.equals("Keluar", ignoreCase = true)) "Keluar" else "Masuk",
    "kategori" to tx.kategori.ifBlank { "Umum" },
    "keterangan" to tx.keteranganPublik.ifBlank { tx.keterangan },
    "keteranganPublik" to tx.keteranganPublik,
    "nominal" to tx.nominal,
    "petugas" to tx.petugas,
    "status" to tx.status,
    "diperiksaOleh" to tx.diperiksaOleh,
    "diperiksaPada" to tx.diperiksaPada,
    "createdAtMillis" to tx.createdAtMillis,
  )

  fun toStaffKasRow(tx: KasTransaksiEntity): Map<String, Any?> = mapOf(
    "transaksiId" to tx.transaksiId,
    "tanggal" to tx.tanggal,
    "jenis" to if (tx.jenis.equals("Keluar", ignoreCase = true)) "Keluar" else "Masuk",
    "kategori" to tx.kategori.ifBlank { "Umum" },
    "keterangan" to tx.keterangan,
    "keteranganPublik" to tx.keteranganPublik,
    "nominal" to tx.nominal,
    "petugas" to tx.petugas,
    "status" to tx.status,
    "diperiksaOleh" to tx.diperiksaOleh,
    "diperiksaPada" to tx.diperiksaPada,
    "createdAtMillis" to tx.createdAtMillis,
  )

  fun buildPublicKasSummary(
    allKas: List<KasTransaksiEntity>,
    isPublic: Boolean,
    updatedAtFormatted: String = SecurityUtils.nowTime(),
  ): PublicKasSummary {
    if (!isPublic) {
      return PublicKasSummary(
        publik = false,
        updatedAtFormatted = updatedAtFormatted,
      )
    }

    val approved = allKas.filter { isApprovedStatus(it.status) }
    val pendingCount = allKas.count { isPendingStatus(it.status) }
    var masuk = 0L
    var keluar = 0L
    approved.forEach { tx ->
      when {
        tx.jenis.contains("masuk", ignoreCase = true) -> masuk += tx.nominal
        tx.jenis.contains("keluar", ignoreCase = true) -> keluar += tx.nominal
      }
    }

    val monthlyMap = linkedMapOf<String, Pair<Long, Long>>()
    approved.sortedBy { it.tanggal }.forEach { tx ->
      val ym = if (tx.tanggal.length >= 7) tx.tanggal.substring(0, 7) else "Lainnya"
      val prev = monthlyMap[ym] ?: (0L to 0L)
      val updated = if (tx.jenis.contains("masuk", ignoreCase = true)) {
        (prev.first + tx.nominal) to prev.second
      } else {
        prev.first to (prev.second + tx.nominal)
      }
      monthlyMap[ym] = updated
    }
    val monthlyPoints = monthlyMap.entries.toList().takeLast(6).map { (ym, pair) ->
      MonthlyCashPoint(
        periodLabel = SecurityUtils.monthShortLabel(ym),
        monthKey = ym,
        masuk = pair.first,
        keluar = pair.second,
      )
    }

    val catTotals = approved
      .groupBy { it.kategori to it.jenis.contains("masuk", ignoreCase = true) }
      .map { (key, list) ->
        CategoryCashBreakdown(
          kategori = key.first.ifBlank { "Umum" },
          total = list.sumOf { it.nominal },
          isMasuk = key.second,
        )
      }
      .sortedByDescending { it.total }
      .take(5)

    return PublicKasSummary(
      publik = true,
      saldo = masuk - keluar,
      totalMasuk = masuk,
      totalKeluar = keluar,
      approvedCount = approved.size,
      pendingCount = pendingCount,
      transaksi = approved.sortedByDescending { it.tanggal }.take(8),
      monthlyFlow = monthlyPoints,
      topCategories = catTotals,
      updatedAtFormatted = updatedAtFormatted,
    )
  }
}

class KasRtFirestoreRepository(
  private val db: FirebaseFirestore,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id),
    ),
  )

  companion object {
    const val DEFAULT_WORKSPACE_ID = FirebaseAdminSyncRepository.DEFAULT_WORKSPACE_ID
    const val LIVE_KAS_SECTION_ID = "kas"
    const val STAFF_KAS_BUNDLE_ID = "kas_all"
    private const val MAX_ITEMS_PER_SNAPSHOT = 500
  }

  /**
   * Real-time Firestore snapshot listener for shared approved Kas RT transactions
   * (`workspaces/{workspaceId}/live/kas`). Emits updates immediately whenever pengurus or
   * Super Admin publish changes.
   */
  fun observeLiveKasSnapshot(
    workspaceId: String = DEFAULT_WORKSPACE_ID,
    publicKasEnabled: Boolean = true,
  ): Flow<KasRtLiveSnapshot?> = callbackFlow {
    require(workspaceId.isNotBlank()) { "Workspace ID wajib diisi." }
    val docRef = db.collection("workspaces")
      .document(workspaceId)
      .collection("live")
      .document(LIVE_KAS_SECTION_ID)

    val registration = docRef.addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
      if (error != null) {
        try {
          handleFirestoreError(error, OperationType.GET, docRef.path)
        } catch (wrapped: Exception) {
          close(wrapped)
        }
        return@addSnapshotListener
      }

      if (snapshot == null || !snapshot.exists()) {
        trySend(null)
        return@addSnapshotListener
      }

      @Suppress("UNCHECKED_CAST")
      val rawItems = (snapshot.get("items") as? List<Map<String, Any?>>).orEmpty()
      val transactions = rawItems
        .mapNotNull { row -> KasRtMapper.parseKasRow(row, defaultStatus = "Disetujui") }
        .sortedWith(compareByDescending<KasTransaksiEntity> { it.tanggal }.thenByDescending { it.createdAtMillis })

      val updatedAtMillis = snapshot
        .getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        ?.toDate()
        ?.time

      val summary = KasRtMapper.buildPublicKasSummary(
        allKas = transactions,
        isPublic = publicKasEnabled,
      )

      trySend(
        KasRtLiveSnapshot(
          workspaceId = workspaceId,
          ownerId = snapshot.getString("ownerId") ?: "",
          updatedByName = snapshot.getString("updatedByName") ?: "",
          transactions = transactions,
          summary = summary,
          updatedAtMillis = updatedAtMillis,
        ),
      )
    }

    awaitClose { registration.remove() }
  }

  /**
   * Real-time Firestore snapshot listener for full staff Kas RT bundle
   * (`workspaces/{workspaceId}/staff_sync/kas_all`), including pending and rejected entries.
   */
  fun observeStaffKasTransactions(
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Flow<List<KasTransaksiEntity>?> = callbackFlow {
    require(workspaceId.isNotBlank()) { "Workspace ID wajib diisi." }
    val docRef = db.collection("workspaces")
      .document(workspaceId)
      .collection("staff_sync")
      .document(STAFF_KAS_BUNDLE_ID)

    val registration = docRef.addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
      if (error != null) {
        try {
          handleFirestoreError(error, OperationType.GET, docRef.path)
        } catch (wrapped: Exception) {
          close(wrapped)
        }
        return@addSnapshotListener
      }

      if (snapshot == null || !snapshot.exists()) {
        trySend(null)
        return@addSnapshotListener
      }

      @Suppress("UNCHECKED_CAST")
      val rawItems = (snapshot.get("items") as? List<Map<String, Any?>>).orEmpty()
      val transactions = rawItems
        .mapNotNull { row -> KasRtMapper.parseKasRow(row, defaultStatus = "Menunggu") }
        .sortedWith(compareByDescending<KasTransaksiEntity> { it.tanggal }.thenByDescending { it.createdAtMillis })

      trySend(transactions)
    }

    awaitClose { registration.remove() }
  }

  /**
   * Real-time Firestore snapshot listener for an owner's personal `kas_transaksi` subcollection
   * (`users/{ownerUid}/kas_transaksi`).
   */
  fun observePersonalKasTransactions(ownerUid: String): Flow<List<KasTransaksiEntity>> = callbackFlow {
    require(ownerUid.isNotBlank()) { "User belum terautentikasi di Firebase." }
    val collectionRef = db.collection("users")
      .document(ownerUid)
      .collection("kas_transaksi")

    val registration = collectionRef
      .orderBy("createdAtMillis", Query.Direction.DESCENDING)
      .addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
        if (error != null) {
          try {
            handleFirestoreError(error, OperationType.LIST, collectionRef.path)
          } catch (wrapped: Exception) {
            close(wrapped)
          }
          return@addSnapshotListener
        }

        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(KasTransaksiRemote::class.java)
            ?.copy(
              updatedAt = doc.getTimestamp(
                "updatedAt",
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              ),
            )
            ?.toEntity()
        }.orEmpty()

        trySend(items)
      }

    awaitClose { registration.remove() }
  }

  suspend fun publishLiveKasSnapshot(
    ownerId: String,
    updatedByUid: String,
    updatedByName: String,
    allTransactions: List<KasTransaksiEntity>,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Result<Unit> {
    val docRef = db.collection("workspaces")
      .document(workspaceId)
      .collection("live")
      .document(LIVE_KAS_SECTION_ID)

    return try {
      val approvedItems = allTransactions
        .filter { KasRtMapper.isApprovedStatus(it.status) }
        .take(MAX_ITEMS_PER_SNAPSHOT)
        .map { KasRtMapper.toLiveKasRow(it).filterValues { value -> value != null } }

      val meta = mapOf<String, Any>("approvedCount" to approvedItems.size)
      val cleanActor = updatedByName.trim().ifBlank { "Pengurus RT" }.take(100)
      val existing = docRef.get().await()

      if (!existing.exists()) {
        docRef.set(
          mapOf(
            "ownerId" to ownerId,
            "sectionId" to LIVE_KAS_SECTION_ID,
            "updatedByUid" to updatedByUid,
            "updatedByName" to cleanActor,
            "items" to approvedItems,
            "meta" to meta,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.update(
          mapOf(
            "updatedByUid" to updatedByUid,
            "updatedByName" to cleanActor,
            "items" to approvedItems,
            "meta" to meta,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.WRITE, docRef.path)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  suspend fun publishStaffKasTransactions(
    ownerId: String,
    updatedByUid: String,
    allTransactions: List<KasTransaksiEntity>,
    workspaceId: String = DEFAULT_WORKSPACE_ID,
  ): Result<Unit> {
    val docRef = db.collection("workspaces")
      .document(workspaceId)
      .collection("staff_sync")
      .document(STAFF_KAS_BUNDLE_ID)

    return try {
      val staffItems = allTransactions
        .take(MAX_ITEMS_PER_SNAPSHOT)
        .map { KasRtMapper.toStaffKasRow(it).filterValues { value -> value != null } }

      val existing = docRef.get().await()
      if (!existing.exists()) {
        docRef.set(
          mapOf(
            "ownerId" to ownerId,
            "bundleId" to STAFF_KAS_BUNDLE_ID,
            "updatedByUid" to updatedByUid,
            "items" to staffItems,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.update(
          mapOf(
            "updatedByUid" to updatedByUid,
            "items" to staffItems,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.WRITE, docRef.path)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  suspend fun upsertPersonalKasTransaction(
    ownerUid: String,
    tx: KasTransaksiEntity,
  ): Result<Unit> {
    if (ownerUid.isBlank()) {
      return Result.failure(IllegalStateException("User belum terautentikasi di Firebase."))
    }
    val docRef = db.collection("users")
      .document(ownerUid)
      .collection("kas_transaksi")
      .document(tx.transaksiId)

    return try {
      val data = mapOf<String, Any?>(
        "ownerId" to ownerUid,
        "transaksiId" to tx.transaksiId,
        "tanggal" to tx.tanggal.take(30),
        "jenis" to if (tx.jenis.equals("Keluar", ignoreCase = true)) "Keluar" else "Masuk",
        "kategori" to tx.kategori.ifBlank { "Umum" }.take(80),
        "keterangan" to tx.keterangan.take(500),
        "keteranganPublik" to tx.keteranganPublik.take(200),
        "nominal" to tx.nominal.coerceAtLeast(1L),
        "petugas" to tx.petugas.take(100),
        "status" to tx.status.ifBlank { "Menunggu" },
        "diperiksaOleh" to tx.diperiksaOleh.take(100),
        "diperiksaPada" to tx.diperiksaPada.take(30),
        "createdAtMillis" to tx.createdAtMillis,
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }
      docRef.set(data).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.WRITE, docRef.path)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }

  suspend fun deletePersonalKasTransaction(
    ownerUid: String,
    transaksiId: String,
  ): Result<Unit> {
    if (ownerUid.isBlank() || transaksiId.isBlank()) {
      return Result.success(Unit)
    }
    val docRef = db.collection("users")
      .document(ownerUid)
      .collection("kas_transaksi")
      .document(transaksiId)

    return try {
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        handleFirestoreError(e, OperationType.DELETE, docRef.path)
      } catch (wrapped: Exception) {
        Result.failure(wrapped)
      }
    }
  }
}
