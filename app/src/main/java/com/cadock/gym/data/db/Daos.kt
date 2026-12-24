package com.cadock.gym.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Query("SELECT COUNT(*) FROM exercises WHERE isCustom = 0")
    suspend fun countCatalog(): Int

    @Query("SELECT * FROM exercises")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises")
    suspend fun getAll(): List<ExerciseEntity>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun get(id: String): ExerciseEntity?

    @Query(
        """SELECT * FROM exercises
           WHERE (:group IS NULL OR muscleGroup = :group)
             AND (:equip IS NULL OR equipment = :equip)
             AND searchText LIKE '%' || :term || '%'"""
    )
    suspend fun search(group: String?, equip: String?, term: String): List<ExerciseEntity>

    @Upsert
    suspend fun upsert(e: ExerciseEntity)

    @Upsert
    suspend fun upsertAll(list: List<ExerciseEntity>)

    @Query("SELECT * FROM exercises WHERE isCustom = 1")
    suspend fun getCustom(): List<ExerciseEntity>

    @Query("DELETE FROM exercises WHERE isCustom = 1")
    suspend fun deleteAllCustom()

    @Query("DELETE FROM exercises WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustom(id: String)

    @Query("SELECT * FROM exercises WHERE userAliases != '' OR userImageCount > 0")
    suspend fun getWithUserData(): List<ExerciseEntity>
}

@Dao
interface RoutineDao {
    @Transaction
    @Query("SELECT * FROM routines ORDER BY position, id")
    fun observeAll(): Flow<List<RoutineWithItems>>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :id")
    fun observe(id: Long): Flow<RoutineWithItems?>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :id")
    suspend fun get(id: Long): RoutineWithItems?

    @Query("SELECT * FROM routines ORDER BY position")
    suspend fun getRoutines(): List<RoutineEntity>

    @Query("SELECT * FROM routine_items")
    suspend fun getAllItems(): List<RoutineItemEntity>

    @Query("SELECT * FROM routine_items WHERE id = :id")
    suspend fun getItem(id: Long): RoutineItemEntity?

    @Insert
    suspend fun insert(r: RoutineEntity): Long

    @Update
    suspend fun update(r: RoutineEntity)

    @Update
    suspend fun updateAll(r: List<RoutineEntity>)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun delete(id: Long)

    @Insert
    suspend fun insertItem(i: RoutineItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(i: List<RoutineItemEntity>)

    @Update
    suspend fun updateItem(i: RoutineItemEntity)

    @Update
    suspend fun updateItems(i: List<RoutineItemEntity>)

    @Delete
    suspend fun deleteItem(i: RoutineItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutines(r: List<RoutineEntity>)

    @Query("DELETE FROM routines")
    suspend fun deleteAll()
}

@Dao
interface SessionDao {
    @Transaction
    @Query("SELECT * FROM sessions WHERE status = 'ACTIVE' ORDER BY startedAt DESC LIMIT 1")
    fun observeActive(): Flow<SessionFull?>

    @Query("SELECT id FROM sessions WHERE status = 'ACTIVE' ORDER BY startedAt DESC LIMIT 1")
    suspend fun activeId(): Long?

    @Query("SELECT * FROM sets WHERE id = :id")
    suspend fun getSet(id: Long): SetEntity?

    @Transaction
    @Query("SELECT * FROM sessions WHERE status = 'DONE' ORDER BY finishedAt DESC")
    fun observeDone(): Flow<List<SessionFull>>

    @Transaction
    @Query("SELECT * FROM sessions WHERE status = 'DONE' ORDER BY finishedAt DESC")
    suspend fun getDone(): List<SessionFull>

    @Transaction
    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun getFull(id: Long): SessionFull?

    @Query("SELECT * FROM sessions")
    suspend fun getAllSessions(): List<SessionEntity>

    @Query("SELECT * FROM session_exercises")
    suspend fun getAllExercises(): List<SessionExerciseEntity>

    @Query("SELECT * FROM sets")
    suspend fun getAllSets(): List<SetEntity>

    @Insert
    suspend fun insert(s: SessionEntity): Long

    @Update
    suspend fun update(s: SessionEntity)

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun delete(id: Long)

    @Insert
    suspend fun insertExercise(e: SessionExerciseEntity): Long

    @Update
    suspend fun updateExercise(e: SessionExerciseEntity)

    @Query("SELECT * FROM session_exercises WHERE id = :id")
    suspend fun getExercise(id: Long): SessionExerciseEntity?

    @Insert
    suspend fun insertSet(s: SetEntity): Long

    @Insert
    suspend fun insertSets(s: List<SetEntity>)

    @Update
    suspend fun updateSet(s: SetEntity)

    @Update
    suspend fun updateSets(s: List<SetEntity>)

    @Delete
    suspend fun deleteSet(s: SetEntity)

    @Query("SELECT * FROM sets WHERE sessionExerciseId = :exId ORDER BY position")
    suspend fun getSets(exId: Long): List<SetEntity>

    @Query("DELETE FROM sets WHERE sessionExerciseId = :exId")
    suspend fun deleteSetsOf(exId: Long)

    /** Última execução concluída do exercício (o id é o mesmo para todos os apelidos). */
    @Transaction
    @Query(
        """SELECT se.*, s.finishedAt AS finishedAt FROM session_exercises se
           JOIN sessions s ON s.id = se.sessionId
           WHERE se.exerciseId = :exId AND s.status = 'DONE' AND s.id != :excludeSessionId
             AND EXISTS (SELECT 1 FROM sets st WHERE st.sessionExerciseId = se.id AND st.done = 1 AND st.warmup = 0)
           ORDER BY s.finishedAt DESC LIMIT :limit"""
    )
    suspend fun history(exId: String, excludeSessionId: Long, limit: Int): List<ExerciseHistory>

    @Query(
        """SELECT MAX((CASE se.loadMode WHEN 'PER_SIDE_BAR' THEN st.weight * 2 + se.barWeight WHEN 'PER_SIDE' THEN st.weight * 2 WHEN 'PER_DUMBBELL' THEN st.weight * 2 ELSE st.weight END)) FROM sets st
           JOIN session_exercises se ON se.id = st.sessionExerciseId
           JOIN sessions s ON s.id = se.sessionId
           WHERE se.exerciseId = :exId AND s.status = 'DONE' AND s.id != :excludeSessionId
             AND se.unit = 'reps' AND st.done = 1 AND st.warmup = 0 AND st.reps > 0"""
    )
    suspend fun bestWeight(exId: String, excludeSessionId: Long): Double?

    @Query(
        """SELECT MAX(v) FROM (
             SELECT SUM((CASE se.loadMode WHEN 'PER_SIDE_BAR' THEN st.weight * 2 + se.barWeight WHEN 'PER_SIDE' THEN st.weight * 2 WHEN 'PER_DUMBBELL' THEN st.weight * 2 ELSE st.weight END) * st.reps) AS v FROM sets st
             JOIN session_exercises se ON se.id = st.sessionExerciseId
             JOIN sessions s ON s.id = se.sessionId
             WHERE se.exerciseId = :exId AND s.status = 'DONE' AND s.id != :excludeSessionId
               AND se.unit = 'reps' AND st.done = 1 AND st.warmup = 0 AND st.reps > 0
             GROUP BY se.id)"""
    )
    suspend fun bestVolume(exId: String, excludeSessionId: Long): Double?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(s: List<SessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(s: List<SessionExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSets(s: List<SetEntity>)

    @Query("DELETE FROM sessions")
    suspend fun deleteAll()
}
