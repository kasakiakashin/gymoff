package com.cadock.gym.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ExerciseEntity::class, RoutineEntity::class, RoutineItemEntity::class,
        SessionEntity::class, SessionExerciseEntity::class, SetEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class GymDatabase : RoomDatabase() {
    abstract fun exercises(): ExerciseDao
    abstract fun routines(): RoutineDao
    abstract fun sessions(): SessionDao

    companion object {
        fun create(context: Context): GymDatabase =
            Room.databaseBuilder(context, GymDatabase::class.java, "gym.db").addMigrations(MIGRATION_1_2).build()

        /** v2: coluna "mechanic" (composto/isolado) usada na troca inteligente de exercício. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN mechanic TEXT NOT NULL DEFAULT ''")
            }
        }
    }
}
