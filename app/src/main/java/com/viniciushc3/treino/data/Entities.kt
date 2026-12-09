package com.viniciushc3.treino.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "exercises")
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val muscle: String,
    val equipment: String,
    val instructions: String = "",
    val custom: Boolean = false,
    val restSeconds: Int = 90,
)

@Serializable
@Entity(tableName = "routines")
data class Routine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val notes: String = "",
    val position: Int = 0,
)

@Serializable
@Entity(
    tableName = "routine_exercises",
    foreignKeys = [
        ForeignKey(entity = Routine::class, parentColumns = ["id"], childColumns = ["routineId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Exercise::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("routineId"), Index("exerciseId")],
)
data class RoutineExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val exerciseId: Long,
    val position: Int,
    val targetSets: Int = 3,
    val targetReps: String = "10",
    val restSeconds: Int = 90,
)

/** Um treino de academia. endedAt == null significa treino em andamento. */
@Serializable
@Entity(tableName = "workouts")
data class Workout(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long? = null,
    val name: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val notes: String = "",
    // Dados do relógio (Health Connect), quando houver uma sessão no mesmo horário
    val hcSessionId: String? = null,
    val avgHr: Int? = null,
    val maxHr: Int? = null,
    val calories: Int? = null,
)

@Serializable
@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(entity = Workout::class, parentColumns = ["id"], childColumns = ["workoutId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Exercise::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("workoutId"), Index("exerciseId")],
)
data class WorkoutSet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val exerciseId: Long,
    val exerciseOrder: Int,
    val setIndex: Int,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val done: Boolean = false,
    val completedAt: Long? = null,
    val restSeconds: Int = 90,
)

@Serializable
@Entity(tableName = "runs", indices = [Index(value = ["hcId"], unique = true)])
data class Run(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hcId: String? = null,
    val title: String = "Corrida",
    val startTime: Long,
    val endTime: Long,
    val distanceMeters: Double,
    val calories: Int? = null,
    val avgHr: Int? = null,
    val maxHr: Int? = null,
    val source: String = SOURCE_MANUAL,
    val notes: String = "",
    /** JSON de List<RoutePoint> */
    val routeJson: String? = null,
    /** JSON de List<HrPoint> */
    val hrJson: String? = null,
) {
    companion object {
        const val SOURCE_MANUAL = "manual"
        const val SOURCE_WATCH = "relogio"
    }
}

fun Run.durationSec(): Long = (endTime - startTime) / 1000

@Serializable
data class RoutePoint(val lat: Double, val lon: Double, val t: Long)

/** t = segundos desde o início da sessão */
@Serializable
data class HrPoint(val t: Long, val bpm: Int)
