package com.compose.emobat.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedShowDao {

    /** Flow: lưu xong màn Profile tự cập nhật, không phải đọc lại tay ở ON_RESUME. */
    @Query("SELECT * FROM saved_shows ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<SavedShowEntity>>

    @Query("SELECT * FROM saved_shows ORDER BY savedAt DESC")
    suspend fun all(): List<SavedShowEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(show: SavedShowEntity)

    @Query("DELETE FROM saved_shows WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface BatteryHistoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSample(sample: BatterySampleEntity)

    @Query("SELECT * FROM battery_samples WHERE timestamp >= :since ORDER BY timestamp ASC")
    suspend fun samplesSince(since: Long): List<BatterySampleEntity>

    @Query("SELECT * FROM battery_samples ORDER BY timestamp DESC LIMIT 1")
    suspend fun newestSample(): BatterySampleEntity?

    /**
     * Gom nhóm ngay trong SQL thay vì kéo hết sample lên RAM rồi filter bằng Kotlin.
     *
     * [slotMs] là độ dài 1 cột chart. [tzOffsetMs] cộng vào trước khi chia để ô trùng
     * mốc giờ địa phương — chia thẳng timestamp là ra mốc giờ UTC, lệch nhãn.
     */
    @Query(
        """
        SELECT ((timestamp + :tzOffsetMs) / :slotMs) AS slot,
               CAST(AVG(percent) AS INTEGER) AS averagePercent,
               MAX(CASE WHEN charging THEN 1 ELSE 0 END) AS charged,
               COUNT(*) AS sampleCount
        FROM battery_samples
        WHERE timestamp >= :since
        GROUP BY slot
        ORDER BY slot ASC
        """,
    )
    suspend fun bucketsSince(since: Long, slotMs: Long, tzOffsetMs: Long): List<HourBucketRow>

    @Query("DELETE FROM battery_samples WHERE timestamp < :cutoff")
    suspend fun pruneSamples(cutoff: Long)

    @Query("DELETE FROM battery_samples")
    suspend fun clearSamples()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: ChargeEventEntity)

    @Query("SELECT * FROM charge_events ORDER BY endedAt DESC LIMIT 1")
    suspend fun latestEvent(): ChargeEventEntity?

    @Query("DELETE FROM charge_events WHERE endedAt < :cutoff")
    suspend fun pruneEvents(cutoff: Long)

    @Query("DELETE FROM charge_events")
    suspend fun clearEvents()
}

/** Kết quả GROUP BY của [BatteryHistoryDao.bucketsSince]. */
data class HourBucketRow(
    val slot: Long,
    val averagePercent: Int,
    val charged: Int,
    val sampleCount: Int,
)
