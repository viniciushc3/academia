package com.viniciushc3.treino.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class RoutineItem(
    @Embedded val item: RoutineExercise,
    @Relation(parentColumn = "exerciseId", entityColumn = "id")
    val exercise: Exercise,
)

data class WorkoutSummary(
    @Embedded val workout: Workout,
    val setCount: Int,
    val volume: Double,
    val exerciseCount: Int,
)

data class ExerciseHistoryRow(
    @Embedded val set: WorkoutSet,
    val startedAt: Long,
)

data class RoutineWithCount(
    @Embedded val routine: Routine,
    val exerciseCount: Int,
)

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Exercise>>

    @Query("SELECT * FROM exercises")
    suspend fun getAll(): List<Exercise>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun get(id: Long): Exercise?

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun count(): Int

    @Insert
    suspend fun insert(exercise: Exercise): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Exercise>)

    @Update
    suspend fun update(exercise: Exercise)

    @Delete
    suspend fun delete(exercise: Exercise)

    @Query("DELETE FROM exercises")
    suspend fun deleteAll()
}

@Dao
interface RoutineDao {
    @Query(
        "SELECT r.*, (SELECT COUNT(*) FROM routine_exercises re WHERE re.routineId = r.id) AS exerciseCount " +
            "FROM routines r ORDER BY r.position, r.name COLLATE NOCASE"
    )
    fun observeRoutines(): Flow<List<RoutineWithCount>>

    @Query("SELECT * FROM routines")
    suspend fun getAll(): List<Routine>

    @Query("SELECT * FROM routines WHERE id = :id")
    suspend fun get(id: Long): Routine?

    @Query("SELECT * FROM routines WHERE id = :id")
    fun observe(id: Long): Flow<Routine?>

    @Insert
    suspend fun insert(routine: Routine): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Routine>)

    @Update
    suspend fun update(routine: Routine)

    @Delete
    suspend fun delete(routine: Routine)

    @Transaction
    @Query("SELECT * FROM routine_exercises WHERE routineId = :routineId ORDER BY position")
    fun observeItems(routineId: Long): Flow<List<RoutineItem>>

    @Transaction
    @Query("SELECT * FROM routine_exercises WHERE routineId = :routineId ORDER BY position")
    suspend fun getItems(routineId: Long): List<RoutineItem>

    @Query("SELECT * FROM routine_exercises")
    suspend fun getAllItems(): List<RoutineExercise>

    @Insert
    suspend fun insertItem(item: RoutineExercise): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllItems(list: List<RoutineExercise>)

    @Update
    suspend fun updateItem(item: RoutineExercise)

    @Update
    suspend fun updateItems(items: List<RoutineExercise>)

    @Delete
    suspend fun deleteItem(item: RoutineExercise)

    @Query("DELETE FROM routines")
    suspend fun deleteAll()
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workouts WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun observeActive(): Flow<Workout?>

    @Query("SELECT * FROM workouts WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun getActive(): Workout?

    @Query(
        "SELECT w.*, " +
            "(SELECT COUNT(*) FROM workout_sets s WHERE s.workoutId = w.id AND s.done = 1) AS setCount, " +
            "(SELECT COALESCE(SUM(COALESCE(s.weightKg, 0) * COALESCE(s.reps, 0)), 0) FROM workout_sets s WHERE s.workoutId = w.id AND s.done = 1) AS volume, " +
            "(SELECT COUNT(DISTINCT s.exerciseId) FROM workout_sets s WHERE s.workoutId = w.id AND s.done = 1) AS exerciseCount " +
            "FROM workouts w WHERE w.endedAt IS NOT NULL ORDER BY w.startedAt DESC"
    )
    fun observeFinished(): Flow<List<WorkoutSummary>>

    @Query("SELECT * FROM workouts")
    suspend fun getAll(): List<Workout>

    @Query("SELECT * FROM workouts WHERE id = :id")
    suspend fun get(id: Long): Workout?

    @Query("SELECT * FROM workouts WHERE id = :id")
    fun observe(id: Long): Flow<Workout?>

    @Query("SELECT * FROM workouts WHERE endedAt IS NOT NULL AND startedAt < :end AND endedAt > :start")
    suspend fun finishedOverlapping(start: Long, end: Long): List<Workout>

    @Insert
    suspend fun insert(workout: Workout): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Workout>)

    @Update
    suspend fun update(workout: Workout)

    @Delete
    suspend fun delete(workout: Workout)

    @Query("SELECT * FROM workout_sets WHERE workoutId = :workoutId ORDER BY exerciseOrder, setIndex")
    fun observeSets(workoutId: Long): Flow<List<WorkoutSet>>

    @Query("SELECT * FROM workout_sets WHERE workoutId = :workoutId ORDER BY exerciseOrder, setIndex")
    suspend fun getSets(workoutId: Long): List<WorkoutSet>

    @Query("SELECT * FROM workout_sets")
    suspend fun getAllSets(): List<WorkoutSet>

    @Query(
        "SELECT * FROM workout_sets WHERE exerciseId = :exerciseId AND done = 1 AND workoutId = (" +
            "SELECT w.id FROM workouts w JOIN workout_sets s ON s.workoutId = w.id " +
            "WHERE s.exerciseId = :exerciseId AND s.done = 1 AND w.endedAt IS NOT NULL AND w.id != :excludeWorkoutId " +
            "ORDER BY w.startedAt DESC LIMIT 1) ORDER BY setIndex"
    )
    suspend fun previousSets(exerciseId: Long, excludeWorkoutId: Long): List<WorkoutSet>

    @Query(
        "SELECT s.*, w.startedAt AS startedAt FROM workout_sets s JOIN workouts w ON w.id = s.workoutId " +
            "WHERE s.exerciseId = :exerciseId AND s.done = 1 AND w.endedAt IS NOT NULL ORDER BY w.startedAt DESC, s.setIndex"
    )
    fun observeHistory(exerciseId: Long): Flow<List<ExerciseHistoryRow>>

    @Insert
    suspend fun insertSet(set: WorkoutSet): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSets(list: List<WorkoutSet>)

    @Update
    suspend fun updateSet(set: WorkoutSet)

    @Update
    suspend fun updateSets(sets: List<WorkoutSet>)

    @Delete
    suspend fun deleteSet(set: WorkoutSet)

    @Query("DELETE FROM workout_sets WHERE workoutId = :workoutId AND exerciseOrder = :exerciseOrder")
    suspend fun deleteExerciseFromWorkout(workoutId: Long, exerciseOrder: Int)

    @Query("DELETE FROM workout_sets WHERE workoutId = :workoutId AND done = 0")
    suspend fun deleteUndoneSets(workoutId: Long)

    @Query("DELETE FROM workouts")
    suspend fun deleteAll()
}

@Dao
interface RunDao {
    @Query("SELECT * FROM runs ORDER BY startTime DESC")
    fun observeAll(): Flow<List<Run>>

    @Query("SELECT * FROM runs")
    suspend fun getAll(): List<Run>

    @Query("SELECT * FROM runs WHERE id = :id")
    fun observe(id: Long): Flow<Run?>

    @Query("SELECT * FROM runs WHERE hcId = :hcId")
    suspend fun getByHcId(hcId: String): Run?

    @Insert
    suspend fun insert(run: Run): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Run>)

    @Update
    suspend fun update(run: Run)

    @Delete
    suspend fun delete(run: Run)

    @Query("DELETE FROM runs")
    suspend fun deleteAll()
}
