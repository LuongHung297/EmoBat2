package com.compose.emobat.data

import android.content.Context
import com.compose.emobat.data.db.BatterySampleEntity
import com.compose.emobat.data.db.ChargeEventEntity
import com.compose.emobat.data.db.EmoBatDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Lịch sử pin — nguồn cho chart TODAY, "+x% this hour" và ước tính thời gian đầy.
 *
 * Dữ liệu nằm trong Room. Ngoài ra giữ **một cửa sổ nhỏ trong RAM** (1 giờ gần nhất):
 * [readBatteryStatus] gọi [estimateMinutesToFull] đồng bộ ngay trong lúc đọc pin, mà Room
 * chỉ có API suspend — không có cache này thì phải `runBlocking` trên main thread.
 * Cache bị chặn cỡ nên không quay lại kiểu "giữ cả 4000 sample trong RAM" như bản CSV.
 *
 * [EmoBatteryService] là chỗ ghi; UI chỉ đọc.
 */
object BatteryHistory {

    /** 1 lần đọc pin. */
    data class Sample(
        val timestamp: Long,
        val percent: Int,
        val charging: Boolean,
        val temperatureC: Float,
    )

    /** 1 cột trong chart TODAY. */
    data class HourBucket(
        val hourOfDay: Int,
        val averagePercent: Int,
        val charged: Boolean,
        val hasData: Boolean,
    )

    /** 1 phiên sạc đã kết thúc. */
    data class ChargeEvent(
        val endedAt: Long,
        val gainedPercent: Int,
        val durationMinutes: Int,
        val plug: PlugType,
        val peakTemperatureC: Float,
    )

    const val RETENTION_HOURS = 24L

    private val MIN_SAMPLE_GAP_MS = TimeUnit.SECONDS.toMillis(30)
    private val HOUR_MS = TimeUnit.HOURS.toMillis(1)

    /** Đủ cho 1 giờ ở nhịp 30 giây, dùng cho 2 hàm đọc đồng bộ bên dưới. */
    private const val RECENT_WINDOW = 140

    private val recent = ArrayDeque<Sample>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var appContext: Context? = null
    private var sessionStart: Sample? = null
    private var sessionPlug: PlugType = PlugType.None
    private var sessionPeakTemp: Float = 0f

    /** Nạp cache + cắt dữ liệu quá hạn. Gọi 1 lần khi service/app khởi động. */
    suspend fun attach(context: Context, now: Long = System.currentTimeMillis()) {
        val app = context.applicationContext
        appContext = app
        val dao = EmoBatDatabase.get(app).batteryHistoryDao()

        migrateLegacyCsv(app)

        val cutoff = now - TimeUnit.HOURS.toMillis(RETENTION_HOURS)
        dao.pruneSamples(cutoff)
        dao.pruneEvents(cutoff)

        val window = dao.samplesSince(now - HOUR_MS).map(::toSample)
        synchronized(recent) {
            recent.clear()
            recent.addAll(window.takeLast(RECENT_WINDOW))
        }
    }

    /**
     * Ghi lại 1 snapshot. Gọi mỗi lần nhận ACTION_BATTERY_CHANGED (main thread của service),
     * nên phần đụng DB đẩy sang IO; cache trong RAM cập nhật ngay để đọc đồng bộ vẫn đúng.
     */
    fun record(status: BatteryStatus, now: Long = System.currentTimeMillis()) {
        if (status.percent <= 0) return
        val context = appContext ?: return

        // Không đổi gì và mới ghi cách đây chưa lâu -> bỏ qua, khỏi phình DB.
        val last = synchronized(recent) { recent.lastOrNull() }
        if (last != null &&
            last.percent == status.percent &&
            last.charging == status.isCharging &&
            now - last.timestamp < MIN_SAMPLE_GAP_MS
        ) {
            return
        }

        val sample = Sample(now, status.percent, status.isCharging, status.temperatureC)
        synchronized(recent) {
            recent.addLast(sample)
            // Cắt theo cả số lượng lẫn thời gian: máy sạc nhanh sinh sample dày hơn.
            while (recent.size > RECENT_WINDOW) recent.removeFirst()
            while (recent.size > 1 && now - recent.first().timestamp > HOUR_MS) recent.removeFirst()
        }

        val event = trackChargeSession(sample, status)
        val dao = EmoBatDatabase.get(context).batteryHistoryDao()
        scope.launch {
            dao.insertSample(
                BatterySampleEntity(
                    timestamp = sample.timestamp,
                    percent = sample.percent,
                    charging = sample.charging,
                    temperatureC = sample.temperatureC,
                ),
            )
            if (event != null) {
                dao.insertEvent(
                    ChargeEventEntity(
                        endedAt = event.endedAt,
                        gainedPercent = event.gainedPercent,
                        durationMinutes = event.durationMinutes,
                        plug = event.plug.name,
                        peakTemperatureC = event.peakTemperatureC,
                    ),
                )
            }
        }
    }

    /** Mở phiên khi bắt đầu cắm sạc, chốt phiên khi rút. Trả về phiên vừa chốt (nếu có). */
    private fun trackChargeSession(sample: Sample, status: BatteryStatus): ChargeEvent? {
        val start = sessionStart
        when {
            sample.charging && start == null -> {
                sessionStart = sample
                sessionPlug = status.plug
                sessionPeakTemp = status.temperatureC
            }

            sample.charging && start != null -> {
                sessionPeakTemp = maxOf(sessionPeakTemp, status.temperatureC)
                if (status.plug != PlugType.None) sessionPlug = status.plug
            }

            !sample.charging && start != null -> {
                val gained = sample.percent - start.percent
                val minutes = ((sample.timestamp - start.timestamp) / 60_000L).toInt()
                val event = if (gained > 0 && minutes > 0) {
                    ChargeEvent(
                        endedAt = sample.timestamp,
                        gainedPercent = gained,
                        durationMinutes = minutes,
                        plug = sessionPlug,
                        peakTemperatureC = sessionPeakTemp,
                    )
                } else {
                    null
                }
                sessionStart = null
                sessionPlug = PlugType.None
                sessionPeakTemp = 0f
                return event
            }
        }
        return null
    }

    /** % thay đổi trong 1 giờ gần nhất. null nếu chưa đủ dữ liệu. Đọc từ cache RAM. */
    fun percentChangeLastHour(now: Long = System.currentTimeMillis()): Int? =
        synchronized(recent) {
            val cutoff = now - HOUR_MS
            val newest = recent.lastOrNull() ?: return null
            val oldest = recent.firstOrNull { it.timestamp >= cutoff } ?: return null
            if (oldest.timestamp == newest.timestamp) return null
            newest.percent - oldest.percent
        }

    /**
     * Ước tính phút còn lại tới 100% dựa trên tốc độ sạc gần đây.
     * Chỉ dùng khi framework không trả computeChargeTimeRemaining(). Đọc từ cache RAM.
     */
    fun estimateMinutesToFull(
        currentPercent: Int,
        now: Long = System.currentTimeMillis(),
    ): Int? = synchronized(recent) {
        if (currentPercent >= 100) return null
        val newest = recent.lastOrNull()?.takeIf { it.charging } ?: return null
        val cutoff = now - TimeUnit.MINUTES.toMillis(20)
        val reference = recent.firstOrNull { it.timestamp >= cutoff && it.charging } ?: return null

        val gained = newest.percent - reference.percent
        val elapsedMinutes = (newest.timestamp - reference.timestamp) / 60_000f
        if (gained <= 0 || elapsedMinutes < 1f) return null

        val percentPerMinute = gained / elapsedMinutes
        ((100 - currentPercent) / percentPerMinute).toInt().takeIf { it > 0 }
    }

    /** [hours] cột gần nhất cho chart TODAY, cũ -> mới. Gom nhóm bằng SQL. */
    suspend fun hourlyBuckets(
        context: Context,
        hours: Int = 8,
        now: Long = System.currentTimeMillis(),
    ): List<HourBucket> {
        val tzOffset = TimeZone.getDefault().getOffset(now).toLong()
        val rows = EmoBatDatabase.get(context).batteryHistoryDao()
            .bucketsSince(
                since = now - TimeUnit.HOURS.toMillis(hours.toLong()),
                slotMs = HOUR_MS,
                tzOffsetMs = tzOffset,
            )
            .associateBy { it.slot }

        val currentSlot = (now + tzOffset) / HOUR_MS
        val calendar = Calendar.getInstance()
        // Giờ không có sample thì SQL không trả dòng nào -> tự bù ô rỗng.
        return (hours - 1 downTo 0).map { back ->
            val slot = currentSlot - back
            val row = rows[slot]
            calendar.timeInMillis = slot * HOUR_MS - tzOffset
            HourBucket(
                hourOfDay = calendar.get(Calendar.HOUR_OF_DAY),
                averagePercent = row?.averagePercent ?: 0,
                charged = (row?.charged ?: 0) == 1,
                hasData = (row?.sampleCount ?: 0) > 0,
            )
        }
    }

    /** Phiên sạc gần nhất đã chốt. */
    suspend fun latestChargeEvent(context: Context): ChargeEvent? =
        EmoBatDatabase.get(context).batteryHistoryDao().latestEvent()?.let { row ->
            ChargeEvent(
                endedAt = row.endedAt,
                gainedPercent = row.gainedPercent,
                durationMinutes = row.durationMinutes,
                plug = runCatching { PlugType.valueOf(row.plug) }.getOrDefault(PlugType.None),
                peakTemperatureC = row.peakTemperatureC,
            )
        }

    suspend fun clear(context: Context) {
        val dao = EmoBatDatabase.get(context).batteryHistoryDao()
        dao.clearSamples()
        dao.clearEvents()
        synchronized(recent) { recent.clear() }
        sessionStart = null
    }

    private fun toSample(row: BatterySampleEntity) = Sample(
        timestamp = row.timestamp,
        percent = row.percent,
        charging = row.charging,
        temperatureC = row.temperatureC,
    )

    // ---- Chuyển dữ liệu từ bản CSV cũ ----

    private const val LEGACY_SAMPLES = "battery_samples.csv"
    private const val LEGACY_EVENTS = "battery_events.csv"

    /** Nạp CSV của bản trước vào Room rồi xoá file. Không có file thì không làm gì. */
    private suspend fun migrateLegacyCsv(context: Context) {
        val dao = EmoBatDatabase.get(context).batteryHistoryDao()

        val samplesFile = File(context.filesDir, LEGACY_SAMPLES)
        if (samplesFile.exists()) {
            samplesFile.readLinesSafely().forEach { line ->
                val parts = line.split(',')
                if (parts.size < 4) return@forEach
                val timestamp = parts[0].toLongOrNull() ?: return@forEach
                dao.insertSample(
                    BatterySampleEntity(
                        timestamp = timestamp,
                        percent = parts[1].toIntOrNull() ?: return@forEach,
                        charging = parts[2] == "1",
                        temperatureC = parts[3].toFloatOrNull() ?: 0f,
                    ),
                )
            }
            samplesFile.delete()
        }

        val eventsFile = File(context.filesDir, LEGACY_EVENTS)
        if (eventsFile.exists()) {
            eventsFile.readLinesSafely().forEach { line ->
                val parts = line.split(',')
                if (parts.size < 5) return@forEach
                val endedAt = parts[0].toLongOrNull() ?: return@forEach
                dao.insertEvent(
                    ChargeEventEntity(
                        endedAt = endedAt,
                        gainedPercent = parts[1].toIntOrNull() ?: return@forEach,
                        durationMinutes = parts[2].toIntOrNull() ?: return@forEach,
                        plug = parts[3],
                        peakTemperatureC = parts[4].toFloatOrNull() ?: 0f,
                    ),
                )
            }
            eventsFile.delete()
        }
    }

    private fun File.readLinesSafely(): List<String> =
        runCatching { if (exists()) readLines() else emptyList() }.getOrDefault(emptyList())
}
