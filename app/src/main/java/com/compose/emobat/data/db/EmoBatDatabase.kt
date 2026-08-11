package com.compose.emobat.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * DB duy nhất của app: thư viện show + lịch sử pin.
 *
 * Settings/flag vẫn nằm ở SharedPreferences — [com.compose.emobat.service.EmoBatteryService]
 * đọc chúng **đồng bộ** mỗi lần nhận broadcast pin, mà Room chỉ có API suspend/Flow.
 */
@Database(
    entities = [
        SavedShowEntity::class,
        BatterySampleEntity::class,
        ChargeEventEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class EmoBatDatabase : RoomDatabase() {

    abstract fun savedShowDao(): SavedShowDao

    abstract fun batteryHistoryDao(): BatteryHistoryDao

    companion object {
        private const val NAME = "emobat.db"

        @Volatile
        private var instance: EmoBatDatabase? = null

        fun get(context: Context): EmoBatDatabase = instance ?: synchronized(this) {
            instance ?: Room
                .databaseBuilder(context.applicationContext, EmoBatDatabase::class.java, NAME)
                // Bản 1 chưa có gì để giữ: dữ liệu cũ nằm ở file JSON/CSV, đã có migrate riêng.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                .also { instance = it }
        }
    }
}
