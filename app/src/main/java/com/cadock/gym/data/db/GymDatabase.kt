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
    version = 3,
    exportSchema = true,
)
abstract class GymDatabase : RoomDatabase() {
    abstract fun exercises(): ExerciseDao
    abstract fun routines(): RoutineDao
    abstract fun sessions(): SessionDao

    companion object {
        fun create(context: Context): GymDatabase =
            Room.databaseBuilder(context, GymDatabase::class.java, "gym.db").addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()

        /** v2: coluna "mechanic" (composto/isolado) usada na troca inteligente de exercício. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN mechanic TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * v3: faixa de carga (piso/teto) e drop-set. Só adiciona colunas; nenhum dado existente é apagado.
         * A carga inicial antiga vira o piso, e o teto começa igual a ela.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE routine_items ADD COLUMN maxWeight REAL NOT NULL DEFAULT 0")
                db.execSQL("UPDATE routine_items SET maxWeight = startWeight")
                db.execSQL("ALTER TABLE session_exercises ADD COLUMN minWeight REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE session_exercises ADD COLUMN maxWeight REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE sets ADD COLUMN dropSet INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
