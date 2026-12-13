package com.viniciushc3.treino.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseRouteResult
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.viniciushc3.treino.data.AppDatabase
import com.viniciushc3.treino.data.AppJson
import com.viniciushc3.treino.data.HrPoint
import com.viniciushc3.treino.data.RoutePoint
import com.viniciushc3.treino.data.Run
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.ListSerializer
import java.time.Duration
import java.time.Instant
import kotlin.math.roundToInt

data class SyncResult(val newRuns: Int, val updatedRuns: Int, val matchedWorkouts: Int, val sessionsSeen: Int)

sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Running : SyncStatus
    data class Done(val result: SyncResult, val at: Long) : SyncStatus
    data class Failed(val message: String) : SyncStatus
}

/**
 * Lê do Health Connect as sessões gravadas pelo Mi Fitness (Redmi Watch):
 * corridas viram registros de corrida; treinos de força são associados ao treino de academia do mesmo horário.
 */
class HealthConnectManager(
    private val context: Context,
    private val db: AppDatabase,
    private val onSynced: (SyncResult) -> Unit = {},
) {

    private val prefs = context.getSharedPreferences("health", Context.MODE_PRIVATE)
    private val mutex = Mutex()
    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    val permissions: Set<String> = setOf(
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        PERMISSION_READ_ROUTES,
        PERMISSION_READ_HISTORY,
    )

    val lastSyncAt: Long get() = prefs.getLong("last_sync", 0L)

    fun sdkStatus(): Int = HealthConnectClient.getSdkStatus(context)

    fun isAvailable(): Boolean = sdkStatus() == HealthConnectClient.SDK_AVAILABLE

    private val client: HealthConnectClient by lazy { HealthConnectClient.getOrCreate(context) }

    suspend fun grantedPermissions(): Set<String> =
        if (isAvailable()) runCatching { client.permissionController.getGrantedPermissions() }.getOrDefault(emptySet()) else emptySet()

    suspend fun hasCorePermissions(): Boolean =
        grantedPermissions().contains(HealthPermission.getReadPermission(ExerciseSessionRecord::class))

    /** Intent para instalar/atualizar o Health Connect (Android 13 ou anterior). */
    fun installIntent(): Intent = Intent(Intent.ACTION_VIEW).apply {
        data = Uri.parse("market://details?id=com.google.android.apps.healthdata&url=healthconnect%3A%2F%2Fonboarding")
        setPackage("com.android.vending")
        putExtra("overlay", true)
        putExtra("callerId", context.packageName)
    }

    fun settingsIntent(): Intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)

    /** Sincroniza. Na primeira vez busca até 1 ano (se houver permissão de histórico), depois só os últimos dias. */
    suspend fun sync(fullResync: Boolean = false): SyncResult? = mutex.withLock {
        if (!isAvailable()) return null
        val granted = grantedPermissions()
        if (!granted.contains(HealthPermission.getReadPermission(ExerciseSessionRecord::class))) return null
        _status.value = SyncStatus.Running
        try {
            val now = Instant.now()
            val last = lastSyncAt
            val start = when {
                last > 0 && !fullResync -> Instant.ofEpochMilli(last).minus(Duration.ofDays(3))
                granted.contains(PERMISSION_READ_HISTORY) -> now.minus(Duration.ofDays(365))
                else -> now.minus(Duration.ofDays(30))
            }
            val result = doSync(start, now, granted)
            prefs.edit().putLong("last_sync", now.toEpochMilli()).apply()
            _status.value = SyncStatus.Done(result, now.toEpochMilli())
            onSynced(result)
            result
        } catch (e: Exception) {
            _status.value = SyncStatus.Failed(e.message ?: e.javaClass.simpleName)
            null
        }
    }

    private suspend fun doSync(start: Instant, end: Instant, granted: Set<String>): SyncResult {
        val sessions = readAll(ExerciseSessionRecord::class, TimeRangeFilter.between(start, end))
        var newRuns = 0
        var updatedRuns = 0
        var matched = 0
        val runDao = db.runDao()
        val workoutDao = db.workoutDao()

        for (s in sessions) {
            val origin = DataOrigin(s.metadata.dataOrigin.packageName)
            val range = TimeRangeFilter.between(s.startTime, s.endTime)
            when (s.exerciseType) {
                in RUN_TYPES -> {
                    val stats = stats(range, origin, granted)
                    val hr = if (granted.contains(HealthPermission.getReadPermission(HeartRateRecord::class))) heartRate(range, s.startTime) else emptyList()
                    val route = (s.exerciseRouteResult as? ExerciseRouteResult.Data)?.exerciseRoute?.route
                        ?.map { RoutePoint(it.latitude, it.longitude, it.time.toEpochMilli()) }
                        ?.let { downsample(it, 600) }
                        .orEmpty()
                    val existing = runDao.getByHcId(s.metadata.id)
                    val run = Run(
                        id = existing?.id ?: 0,
                        hcId = s.metadata.id,
                        title = s.title?.takeIf { it.isNotBlank() }
                            ?: if (s.exerciseType == ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL) "Corrida na esteira" else "Corrida",
                        startTime = s.startTime.toEpochMilli(),
                        endTime = s.endTime.toEpochMilli(),
                        distanceMeters = stats.distance ?: 0.0,
                        calories = stats.calories,
                        avgHr = stats.avgHr ?: hr.takeIf { it.isNotEmpty() }?.map { it.bpm }?.average()?.roundToInt(),
                        maxHr = stats.maxHr ?: hr.maxOfOrNull { it.bpm },
                        source = Run.SOURCE_WATCH,
                        notes = existing?.notes ?: "",
                        routeJson = route.takeIf { it.isNotEmpty() }?.let { AppJson.encodeToString(ListSerializer(RoutePoint.serializer()), it) },
                        hrJson = hr.takeIf { it.isNotEmpty() }?.let { AppJson.encodeToString(ListSerializer(HrPoint.serializer()), downsample(it, 400)) },
                    )
                    if (existing == null) {
                        runDao.insert(run); newRuns++
                    } else {
                        runDao.update(run); updatedRuns++
                    }
                }
                in STRENGTH_TYPES -> {
                    val sStart = s.startTime.toEpochMilli()
                    val sEnd = s.endTime.toEpochMilli()
                    val candidates = workoutDao.finishedOverlapping(sStart - 15 * 60_000, sEnd + 15 * 60_000)
                    val best = candidates.maxByOrNull { w ->
                        val o = minOf(w.endedAt!!, sEnd) - maxOf(w.startedAt, sStart)
                        if (o > 0) o else -kotlin.math.abs(w.startedAt - sStart)
                    } ?: continue
                    if (best.hcSessionId != null && best.hcSessionId != s.metadata.id && best.avgHr != null) continue
                    val stats = stats(range, origin, granted)
                    val hr = if (stats.avgHr == null && granted.contains(HealthPermission.getReadPermission(HeartRateRecord::class))) heartRate(range, s.startTime) else emptyList()
                    workoutDao.update(
                        best.copy(
                            hcSessionId = s.metadata.id,
                            avgHr = stats.avgHr ?: hr.takeIf { it.isNotEmpty() }?.map { it.bpm }?.average()?.roundToInt(),
                            maxHr = stats.maxHr ?: hr.maxOfOrNull { it.bpm },
                            calories = stats.calories,
                        )
                    )
                    matched++
                }
            }
        }
        return SyncResult(newRuns, updatedRuns, matched, sessions.size)
    }

    private data class Stats(val distance: Double?, val calories: Int?, val avgHr: Int?, val maxHr: Int?)

    private suspend fun stats(range: TimeRangeFilter, origin: DataOrigin, granted: Set<String>): Stats {
        val metrics = mutableSetOf<AggregateMetric<*>>()
        if (granted.contains(HealthPermission.getReadPermission(DistanceRecord::class))) metrics += DistanceRecord.DISTANCE_TOTAL
        if (granted.contains(HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class))) metrics += TotalCaloriesBurnedRecord.ENERGY_TOTAL
        if (granted.contains(HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class))) metrics += ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL
        if (granted.contains(HealthPermission.getReadPermission(HeartRateRecord::class))) {
            metrics += HeartRateRecord.BPM_AVG
            metrics += HeartRateRecord.BPM_MAX
        }
        if (metrics.isEmpty()) return Stats(null, null, null, null)
        val r = runCatching {
            client.aggregate(AggregateRequest(metrics = metrics, timeRangeFilter = range, dataOriginFilter = setOf(origin)))
        }.getOrNull() ?: return Stats(null, null, null, null)
        val kcal = r[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories
            ?: r[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories
        return Stats(
            distance = r[DistanceRecord.DISTANCE_TOTAL]?.inMeters,
            calories = kcal?.roundToInt(),
            avgHr = r[HeartRateRecord.BPM_AVG]?.toInt(),
            maxHr = r[HeartRateRecord.BPM_MAX]?.toInt(),
        )
    }

    private suspend fun heartRate(range: TimeRangeFilter, sessionStart: Instant): List<HrPoint> =
        runCatching {
            readAll(HeartRateRecord::class, range)
                .flatMap { it.samples }
                .sortedBy { it.time }
                .map { HrPoint(Duration.between(sessionStart, it.time).seconds, it.beatsPerMinute.toInt()) }
        }.getOrDefault(emptyList())

    private suspend fun <T : androidx.health.connect.client.records.Record> readAll(
        type: kotlin.reflect.KClass<T>,
        range: TimeRangeFilter,
    ): List<T> {
        val out = mutableListOf<T>()
        var token: String? = null
        do {
            val resp = client.readRecords(
                ReadRecordsRequest(recordType = type, timeRangeFilter = range, pageSize = 1000, pageToken = token)
            )
            out += resp.records
            token = resp.pageToken
        } while (token != null)
        return out
    }

    private fun <T> downsample(list: List<T>, max: Int): List<T> {
        if (list.size <= max) return list
        val step = list.size.toDouble() / max
        return (0 until max).map { list[(it * step).toInt()] } + list.last()
    }

    companion object {
        const val PERMISSION_READ_ROUTES = "android.permission.health.READ_EXERCISE_ROUTES"
        const val PERMISSION_READ_HISTORY = "android.permission.health.READ_HEALTH_DATA_HISTORY"

        val RUN_TYPES = setOf(
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL,
        )
        val STRENGTH_TYPES = setOf(
            ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
            ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING,
            ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS,
            ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING,
            ExerciseSessionRecord.EXERCISE_TYPE_EXERCISE_CLASS,
        )
    }
}
