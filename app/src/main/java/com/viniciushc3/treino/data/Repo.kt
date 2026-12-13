package com.viniciushc3.treino.data

import android.content.Context
import androidx.room.withTransaction
import com.viniciushc3.treino.ha.HomeAssistant
import com.viniciushc3.treino.timer.RestTimer
import com.viniciushc3.treino.util.firstNumber
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BackupData(
    val version: Int = 1,
    val exportedAt: Long,
    val exercises: List<Exercise>,
    val routines: List<Routine>,
    val routineExercises: List<RoutineExercise>,
    val workouts: List<Workout>,
    val sets: List<WorkoutSet>,
    val runs: List<Run>,
)

val AppJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

/** Regras de negócio. As escritas rodam no escopo do app para não serem canceladas ao sair da tela. */
class Repo(
    private val context: Context,
    val db: AppDatabase,
    private val scope: CoroutineScope,
    private val homeAssistant: HomeAssistant,
) {
    val exercises = db.exerciseDao()
    val routines = db.routineDao()
    val workouts = db.workoutDao()
    val runs = db.runDao()

    fun launch(block: suspend Repo.() -> Unit) {
        scope.launch { block() }
    }

    // ---------- Fichas ----------

    suspend fun createRoutine(name: String): Long {
        val pos = routines.getAll().maxOfOrNull { it.position + 1 } ?: 0
        return routines.insert(Routine(name = name.trim().ifBlank { "Nova ficha" }, position = pos))
    }

    suspend fun addExerciseToRoutine(routineId: Long, exerciseId: Long) {
        val items = routines.getItems(routineId)
        val ex = exercises.get(exerciseId) ?: return
        routines.insertItem(
            RoutineExercise(
                routineId = routineId,
                exerciseId = exerciseId,
                position = (items.maxOfOrNull { it.item.position } ?: -1) + 1,
                restSeconds = ex.restSeconds,
            )
        )
    }

    suspend fun moveRoutineItem(routineId: Long, itemId: Long, delta: Int) {
        val items = routines.getItems(routineId).map { it.item }.toMutableList()
        val idx = items.indexOfFirst { it.id == itemId }
        val target = idx + delta
        if (idx < 0 || target !in items.indices) return
        val moved = items.removeAt(idx)
        items.add(target, moved)
        routines.updateItems(items.mapIndexed { i, it -> it.copy(position = i) })
    }

    // ---------- Treino em andamento ----------

    /** Começa um treino (a partir de uma ficha ou livre). Se já houver um em andamento, devolve ele. */
    suspend fun startWorkout(routineId: Long?): Long {
        workouts.getActive()?.let { return it.id }
        val newId = db.withTransaction {
            val routine = routineId?.let { routines.get(it) }
            val workoutId = workouts.insert(
                Workout(routineId = routine?.id, name = routine?.name ?: "Treino livre", startedAt = System.currentTimeMillis())
            )
            if (routine != null) {
                routines.getItems(routine.id).forEachIndexed { order, ri ->
                    val count = ri.item.targetSets.coerceAtLeast(1)
                    repeat(count) { i ->
                        workouts.insertSet(
                            WorkoutSet(
                                workoutId = workoutId,
                                exerciseId = ri.item.exerciseId,
                                exerciseOrder = order,
                                setIndex = i,
                                restSeconds = ri.item.restSeconds,
                            )
                        )
                    }
                }
            }
            workoutId
        }
        homeAssistant.onWorkoutStarted(newId)
        return newId
    }

    suspend fun addExerciseToWorkout(workoutId: Long, exerciseId: Long) {
        val sets = workouts.getSets(workoutId)
        val ex = exercises.get(exerciseId) ?: return
        val order = (sets.maxOfOrNull { it.exerciseOrder } ?: -1) + 1
        val previous = workouts.previousSets(exerciseId, workoutId)
        val count = previous.size.takeIf { it > 0 } ?: 3
        repeat(count) { i ->
            workouts.insertSet(
                WorkoutSet(workoutId = workoutId, exerciseId = exerciseId, exerciseOrder = order, setIndex = i, restSeconds = ex.restSeconds)
            )
        }
    }

    suspend fun addSet(workoutId: Long, exerciseOrder: Int) {
        val group = workouts.getSets(workoutId).filter { it.exerciseOrder == exerciseOrder }
        val last = group.maxByOrNull { it.setIndex } ?: return
        workouts.insertSet(
            WorkoutSet(
                workoutId = workoutId,
                exerciseId = last.exerciseId,
                exerciseOrder = exerciseOrder,
                setIndex = last.setIndex + 1,
                restSeconds = last.restSeconds,
            )
        )
    }

    suspend fun deleteSet(set: WorkoutSet) {
        workouts.deleteSet(set)
        val rest = workouts.getSets(set.workoutId).filter { it.exerciseOrder == set.exerciseOrder }
        workouts.updateSets(rest.mapIndexed { i, s -> s.copy(setIndex = i) })
    }

    /** Marca/desmarca a série. Ao marcar, preenche campos vazios com o sugerido e dispara o descanso. */
    suspend fun toggleSetDone(set: WorkoutSet, suggestedWeight: Double?, suggestedReps: Int?) {
        if (set.done) {
            workouts.updateSet(set.copy(done = false, completedAt = null))
        } else {
            workouts.updateSet(
                set.copy(
                    done = true,
                    completedAt = System.currentTimeMillis(),
                    weightKg = set.weightKg ?: suggestedWeight,
                    reps = set.reps ?: suggestedReps,
                )
            )
            if (set.restSeconds > 0) RestTimer.start(context, set.restSeconds)
        }
    }

    suspend fun setRestForExercise(workoutId: Long, exerciseOrder: Int, seconds: Int) {
        val group = workouts.getSets(workoutId).filter { it.exerciseOrder == exerciseOrder }
        workouts.updateSets(group.map { it.copy(restSeconds = seconds) })
        group.firstOrNull()?.let { s -> exercises.get(s.exerciseId)?.let { exercises.update(it.copy(restSeconds = seconds)) } }
    }

    suspend fun finishWorkout(workoutId: Long) {
        val w = workouts.get(workoutId) ?: return
        workouts.deleteUndoneSets(workoutId)
        workouts.update(w.copy(endedAt = System.currentTimeMillis()))
        RestTimer.stop(context)
        homeAssistant.onWorkoutFinished(workoutId)
    }

    suspend fun discardWorkout(workoutId: Long) {
        workouts.get(workoutId)?.let { workouts.delete(it) }
        RestTimer.stop(context)
        homeAssistant.refresh()
    }

    /** Sugestão para cada série: o que foi feito na mesma série do último treino desse exercício. */
    suspend fun previousByExercise(workoutId: Long, exerciseIds: Collection<Long>): Map<Long, List<WorkoutSet>> =
        exerciseIds.associateWith { workouts.previousSets(it, workoutId) }

    suspend fun targetRepsFor(routineId: Long?): Map<Long, Int?> {
        if (routineId == null) return emptyMap()
        return routines.getItems(routineId).associate { it.item.exerciseId to firstNumber(it.item.targetReps) }
    }

    // ---------- Corridas ----------

    suspend fun addManualRun(run: Run) {
        runs.insert(run)
        homeAssistant.refresh()
    }

    // ---------- Backup ----------

    suspend fun exportBackup(): String {
        val data = BackupData(
            exportedAt = System.currentTimeMillis(),
            exercises = exercises.getAll(),
            routines = routines.getAll(),
            routineExercises = routines.getAllItems(),
            workouts = workouts.getAll(),
            sets = workouts.getAllSets(),
            runs = runs.getAll(),
        )
        return AppJson.encodeToString(BackupData.serializer(), data)
    }

    suspend fun importBackup(json: String) {
        val data = AppJson.decodeFromString(BackupData.serializer(), json)
        db.withTransaction {
            runs.deleteAll()
            workouts.deleteAll()
            routines.deleteAll()
            exercises.deleteAll()
            exercises.insertAll(data.exercises)
            routines.insertAll(data.routines)
            routines.insertAllItems(data.routineExercises)
            workouts.insertAll(data.workouts)
            workouts.insertAllSets(data.sets)
            runs.insertAll(data.runs)
        }
    }

    suspend fun exportSetsCsv(): String {
        val exById = exercises.getAll().associateBy { it.id }
        val ws = workouts.getAll().filter { it.endedAt != null }.associateBy { it.id }
        val sb = StringBuilder("data;treino;exercicio;serie;kg;repeticoes\n")
        workouts.getAllSets()
            .filter { it.done && ws.containsKey(it.workoutId) }
            .sortedWith(compareBy({ ws[it.workoutId]!!.startedAt }, { it.exerciseOrder }, { it.setIndex }))
            .forEach { s ->
                val w = ws[s.workoutId]!!
                val date = java.time.Instant.ofEpochMilli(w.startedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
                sb.append(date.toString().take(16)).append(';')
                    .append(csv(w.name)).append(';')
                    .append(csv(exById[s.exerciseId]?.name ?: "?")).append(';')
                    .append(s.setIndex + 1).append(';')
                    .append(s.weightKg?.toString()?.replace('.', ',') ?: "").append(';')
                    .append(s.reps ?: "").append('\n')
            }
        return sb.toString()
    }

    suspend fun exportRunsCsv(): String {
        val sb = StringBuilder("data;titulo;distancia_km;duracao_s;ritmo_s_por_km;fc_media;fc_max;kcal;origem\n")
        runs.getAll().sortedBy { it.startTime }.forEach { r ->
            val date = java.time.Instant.ofEpochMilli(r.startTime).atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
            val sec = r.durationSec()
            val pace = if (r.distanceMeters > 0) (sec / (r.distanceMeters / 1000)).toLong().toString() else ""
            sb.append(date.toString().take(16)).append(';')
                .append(csv(r.title)).append(';')
                .append("%.2f".format(r.distanceMeters / 1000).replace('.', ',')).append(';')
                .append(sec).append(';').append(pace).append(';')
                .append(r.avgHr ?: "").append(';').append(r.maxHr ?: "").append(';')
                .append(r.calories ?: "").append(';').append(r.source).append('\n')
        }
        return sb.toString()
    }

    private fun csv(s: String) = if (s.contains(';') || s.contains('"')) "\"" + s.replace("\"", "\"\"") + "\"" else s
}
