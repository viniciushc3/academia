package com.viniciushc3.treino.ha

import android.content.Context
import com.viniciushc3.treino.data.AppDatabase
import com.viniciushc3.treino.data.Run
import com.viniciushc3.treino.data.Workout
import com.viniciushc3.treino.data.durationSec
import com.viniciushc3.treino.util.startMillis
import com.viniciushc3.treino.util.startOfWeek
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

sealed interface HaStatus {
    data object Idle : HaStatus
    data object Sending : HaStatus
    data class Ok(val message: String, val at: Long) : HaStatus
    data class Failed(val message: String, val at: Long) : HaStatus
}

/**
 * Envia o estado dos treinos para o Home Assistant pela API REST
 * (URL da instância + token de acesso de longa duração, guardados só no celular).
 *
 * Cria/atualiza estas entidades:
 *  - binary_sensor.treino_em_andamento
 *  - sensor.treino_ultimo_treino   (data/hora; atributos com nome, duração, séries, volume, FC, kcal)
 *  - sensor.treino_ultima_corrida  (data/hora; atributos com distância, duração, ritmo, FC, kcal)
 *  - sensor.treino_treinos_semana  (treinos de academia desde segunda-feira)
 *  - sensor.treino_km_semana       (km corridos desde segunda-feira)
 *
 * E dispara os eventos treino_iniciado, treino_finalizado e treino_corrida_nova para automações.
 * Entidades criadas por /api/states somem quando o HA reinicia; o app reenvia ao ser aberto.
 */
class HomeAssistant(context: Context, private val db: AppDatabase, private val scope: CoroutineScope) {

    private val prefs = context.getSharedPreferences("home_assistant", Context.MODE_PRIVATE)
    private val mutex = Mutex()
    private val _status = MutableStateFlow<HaStatus>(HaStatus.Idle)
    val status: StateFlow<HaStatus> = _status.asStateFlow()

    val url: String get() = prefs.getString("url", "") ?: ""
    val token: String get() = prefs.getString("token", "") ?: ""
    val enabled: Boolean get() = prefs.getBoolean("enabled", false)
    val configured: Boolean get() = enabled && url.isNotBlank() && token.isNotBlank()

    fun save(url: String, token: String, enabled: Boolean) {
        prefs.edit()
            .putString("url", normalizeUrl(url))
            .putString("token", token.trim())
            .putBoolean("enabled", enabled)
            .apply()
    }

    /** Testa a conexão (GET /api/) com os dados informados, sem salvar. */
    suspend fun test(url: String, token: String): Result<String> = runCatching {
        val (code, body) = request("GET", normalizeUrl(url), token.trim(), "/api/", null)
        when (code) {
            200 -> {
                val msg = runCatching { Json.parseToJsonElement(body).jsonObject["message"]?.jsonPrimitive?.content }.getOrNull()
                msg ?: "Conectado"
            }
            401 -> error("Token recusado (401). Gere um novo token de longa duração no seu perfil do HA.")
            404 -> error("API não encontrada (404). Confira a URL.")
            else -> error("Resposta inesperada: HTTP $code")
        }
    }

    // ---------- Gatilhos chamados pelo app ----------

    fun onWorkoutStarted(workoutId: Long) = launchIfConfigured {
        val w = db.workoutDao().get(workoutId)
        fireEvent("treino_iniciado", buildJsonObject {
            put("nome", w?.name)
            put("inicio", w?.startedAt?.let(::iso))
        })
        pushStates()
    }

    fun onWorkoutFinished(workoutId: Long) = launchIfConfigured {
        val w = db.workoutDao().get(workoutId)
        if (w != null) fireEvent("treino_finalizado", workoutAttributes(w))
        pushStates()
    }

    fun onRunsImported(count: Int) = launchIfConfigured {
        if (count > 0) {
            val last = db.runDao().getAll().maxByOrNull { it.startTime }
            fireEvent("treino_corrida_nova", buildJsonObject {
                put("quantidade", count)
                last?.let { r -> runAttributes(r).forEach { (k, v) -> put(k, v) } }
            })
        }
        pushStates()
    }

    /** Reenvia todos os sensores (ao abrir o app, ou pelo botão em Ajustes). */
    fun refresh() = launchIfConfigured { pushStates() }

    // ---------- Montagem dos sensores ----------

    private suspend fun pushStates() {
        val workouts = db.workoutDao().getAll()
        val runs = db.runDao().getAll()
        val weekStart = LocalDate.now().startOfWeek().startMillis()

        val active = workouts.filter { it.endedAt == null }.maxByOrNull { it.startedAt }
        setState("binary_sensor.treino_em_andamento", if (active != null) "on" else "off", buildJsonObject {
            put("friendly_name", "Treino em andamento")
            put("icon", "mdi:dumbbell")
            put("nome", active?.name)
            put("inicio", active?.startedAt?.let(::iso))
        })

        val finished = workouts.filter { it.endedAt != null }
        val lastWorkout = finished.maxByOrNull { it.startedAt }
        setState("sensor.treino_ultimo_treino", lastWorkout?.endedAt?.let(::iso) ?: "unknown", buildJsonObject {
            put("friendly_name", "Último treino")
            put("icon", "mdi:weight-lifter")
            put("device_class", "timestamp")
            lastWorkout?.let { w -> workoutAttributes(w).forEach { (k, v) -> put(k, v) } }
        })

        setState("sensor.treino_treinos_semana", finished.count { it.startedAt >= weekStart }.toString(), buildJsonObject {
            put("friendly_name", "Treinos na semana")
            put("icon", "mdi:calendar-check")
            put("unit_of_measurement", "treinos")
            put("state_class", "measurement")
        })

        val lastRun = runs.maxByOrNull { it.startTime }
        setState("sensor.treino_ultima_corrida", lastRun?.endTime?.let(::iso) ?: "unknown", buildJsonObject {
            put("friendly_name", "Última corrida")
            put("icon", "mdi:run")
            put("device_class", "timestamp")
            lastRun?.let { r -> runAttributes(r).forEach { (k, v) -> put(k, v) } }
        })

        val kmWeek = runs.filter { it.startTime >= weekStart }.sumOf { it.distanceMeters } / 1000
        setState("sensor.treino_km_semana", "%.2f".format(java.util.Locale.US, kmWeek), buildJsonObject {
            put("friendly_name", "Km corridos na semana")
            put("icon", "mdi:run-fast")
            put("unit_of_measurement", "km")
            put("device_class", "distance")
            put("state_class", "measurement")
        })
    }

    private suspend fun workoutAttributes(w: Workout): JsonObject {
        val sets = db.workoutDao().getSets(w.id).filter { it.done }
        val volume = sets.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 0) }
        return buildJsonObject {
            put("nome", w.name)
            put("inicio", iso(w.startedAt))
            put("fim", w.endedAt?.let(::iso))
            put("duracao_min", w.endedAt?.let { ((it - w.startedAt) / 60_000.0).roundToInt() })
            put("exercicios", sets.map { it.exerciseOrder }.distinct().size)
            put("series", sets.size)
            put("volume_kg", volume.roundToInt())
            put("fc_media", w.avgHr)
            put("fc_max", w.maxHr)
            put("kcal", w.calories)
        }
    }

    private fun runAttributes(r: Run): JsonObject {
        val sec = r.durationSec()
        val km = r.distanceMeters / 1000
        return buildJsonObject {
            put("titulo", r.title)
            put("inicio", iso(r.startTime))
            put("distancia_km", (km * 100).roundToInt() / 100.0)
            put("duracao_min", (sec / 60.0 * 10).roundToInt() / 10.0)
            put("ritmo_min_km", if (km > 0) "%d:%02d".format((sec / km / 60).toInt(), (sec / km % 60).toInt()) else null)
            put("fc_media", r.avgHr)
            put("fc_max", r.maxHr)
            put("kcal", r.calories)
            put("origem", r.source)
        }
    }

    // ---------- HTTP ----------

    private fun launchIfConfigured(block: suspend () -> Unit) {
        if (!configured) return
        scope.launch {
            mutex.withLock {
                _status.value = HaStatus.Sending
                _status.value = try {
                    block()
                    HaStatus.Ok("Enviado", System.currentTimeMillis())
                } catch (e: Exception) {
                    HaStatus.Failed(e.message ?: e.javaClass.simpleName, System.currentTimeMillis())
                }
            }
        }
    }

    private suspend fun setState(entityId: String, state: String, attributes: JsonObject) {
        val body = buildJsonObject {
            put("state", JsonPrimitive(state))
            put("attributes", attributes)
        }
        val (code, _) = request("POST", url, token, "/api/states/$entityId", body.toString())
        if (code !in 200..299) error("HTTP $code ao atualizar $entityId")
    }

    private suspend fun fireEvent(type: String, data: JsonObject) {
        val (code, _) = request("POST", url, token, "/api/events/$type", data.toString())
        if (code !in 200..299) error("HTTP $code ao disparar $type")
    }

    private suspend fun request(method: String, base: String, token: String, path: String, body: String?): Pair<Int, String> =
        withContext(Dispatchers.IO) {
            val conn = URL(base + path).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = method
                conn.connectTimeout = 8_000
                conn.readTimeout = 10_000
                conn.setRequestProperty("Authorization", "Bearer $token")
                conn.setRequestProperty("Content-Type", "application/json")
                if (body != null) {
                    conn.doOutput = true
                    conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                }
                val code = conn.responseCode
                val text = (if (code < 400) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
                code to text
            } finally {
                conn.disconnect()
            }
        }

    companion object {
        fun normalizeUrl(raw: String): String {
            var u = raw.trim().trimEnd('/')
            if (u.isNotEmpty() && !u.startsWith("http://") && !u.startsWith("https://")) u = "http://$u"
            return u.removeSuffix("/api")
        }

        private fun iso(millis: Long): String = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toOffsetDateTime().toString()
    }
}
