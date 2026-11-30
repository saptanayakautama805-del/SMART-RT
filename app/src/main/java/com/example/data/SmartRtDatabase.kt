package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    AppSettingEntity::class,
    UserEntity::class,
    WargaEntity::class,
    PengumumanEntity::class,
    PengajuanSuratEntity::class,
    KasTransaksiEntity::class,
    SosLaporanEntity::class,
    PengaduanEntity::class,
    PollingEntity::class,
    SuaraPollingEntity::class,
    KegiatanEntity::class,
    UmkmEntity::class,
    LingkunganEntity::class,
    LogAktivitasEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class SmartRtDatabase : RoomDatabase() {
  abstract fun dao(): SmartRtDao

  companion object {
    @Volatile
    private var INSTANCE: SmartRtDatabase? = null

    fun getInstance(context: Context): SmartRtDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          SmartRtDatabase::class.java,
          "smart_rt_aurum_32.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}
