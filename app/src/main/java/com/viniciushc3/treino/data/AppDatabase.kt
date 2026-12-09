package com.viniciushc3.treino.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction

@Database(
    entities = [Exercise::class, Routine::class, RoutineExercise::class, Workout::class, WorkoutSet::class, Run::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun routineDao(): RoutineDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun runDao(): RunDao

    /** Preenche a biblioteca de exercícios na primeira abertura. */
    suspend fun seedIfEmpty() {
        if (exerciseDao().count() == 0) {
            withTransaction { exerciseDao().insertAll(SeedExercises.list) }
        }
    }

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "treino.db").build()
    }
}
