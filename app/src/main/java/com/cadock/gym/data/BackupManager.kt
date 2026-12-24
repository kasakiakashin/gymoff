package com.cadock.gym.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.room.withTransaction
import com.cadock.gym.data.catalog.AppJson
import com.cadock.gym.data.catalog.buildSearchText
import com.cadock.gym.data.db.ExerciseEntity
import com.cadock.gym.data.db.LoadMode
import com.cadock.gym.data.db.RoutineEntity
import com.cadock.gym.data.db.RoutineItemEntity
import com.cadock.gym.data.db.SessionEntity
import com.cadock.gym.data.db.SessionExerciseEntity
import com.cadock.gym.data.db.SetEntity
import com.cadock.gym.data.db.Units
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
data class BackupFile(
    val app: String = APP_ID,
    val version: Int = 1,
    val exportedAt: Long = 0,
    val routines: List<RoutineEntity> = emptyList(),
    val routineItems: List<RoutineItemEntity> = emptyList(),
    val sessions: List<SessionEntity> = emptyList(),
    val sessionExercises: List<SessionExerciseEntity> = emptyList(),
    val sets: List<SetEntity> = emptyList(),
    val customExercises: List<ExerciseEntity> = emptyList(),
    /** Apelidos extras adicionados pelo usuário em exercícios do catálogo. */
    val userAliases: Map<String, String> = emptyMap(),
    /** Fotos próprias (JPEG em Base64) por exercício. */
    val userImages: Map<String, List<String>> = emptyMap(),
) {
    companion object { const val APP_ID = "com.cadock.gym" }
}

data class ImportResult(val routines: Int, val sessions: Int)

class BackupManager(private val context: Context, private val repo: GymRepository) {
    private val db = repo.db

    suspend fun exportJson(uri: Uri) = withContext(Dispatchers.IO) {
        val custom = db.exercises().getCustom()
        val userData = db.exercises().getWithUserData()
        val images = userData.filter { it.userImageCount > 0 }.associate { e ->
            e.id to (0 until e.userImageCount).mapNotNull { i ->
                repo.images.readUserImageBytes(e.id, i)?.let { Base64.encodeToString(it, Base64.NO_WRAP) }
            }
        }
        val backup = BackupFile(
            exportedAt = System.currentTimeMillis(),
            routines = db.routines().getRoutines(),
            routineItems = db.routines().getAllItems(),
            sessions = db.sessions().getAllSessions(),
            sessionExercises = db.sessions().getAllExercises(),
            sets = db.sessions().getAllSets(),
            customExercises = custom,
            userAliases = userData.filter { !it.isCustom && it.userAliases.isNotBlank() }.associate { it.id to it.userAliases },
            userImages = images,
        )
        context.contentResolver.openOutputStream(uri, "wt")?.use {
            it.write(AppJson.encodeToString(backup).toByteArray(Charsets.UTF_8))
        } ?: error("Não foi possível abrir o arquivo")
    }

    suspend fun importJson(uri: Uri): ImportResult = withContext(Dispatchers.IO + kotlinx.coroutines.NonCancellable) {
        val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: error("Não foi possível ler o arquivo")
        val b = try {
            AppJson.decodeFromString<BackupFile>(text)
        } catch (t: Throwable) {
            error("Arquivo de backup inválido")
        }
        if (b.app != BackupFile.APP_ID) error("Este arquivo não é um backup deste app")
        val exDao = db.exercises()

        // 1) Valida e decodifica tudo ANTES de apagar qualquer coisa: um arquivo corrompido não pode custar os dados atuais
        val newImages: Map<String, List<ByteArray>> = try {
            b.userImages.mapValues { (_, list) -> list.map { Base64.decode(it, Base64.DEFAULT) } }
        } catch (t: Throwable) {
            error("Arquivo de backup inválido (fotos corrompidas)")
        }
        val routineIds = b.routines.map { it.id }.toSet()
        val sessionIds = b.sessions.map { it.id }.toSet()
        val sessionExIds = b.sessionExercises.map { it.id }.toSet()
        if (b.routineItems.any { it.routineId !in routineIds } ||
            b.sessionExercises.any { it.sessionId !in sessionIds } ||
            b.sets.any { it.sessionExerciseId !in sessionExIds }
        ) error("Arquivo de backup inválido (registros sem vínculo)")

        // Fotos atuais (apagadas só depois que o banco for gravado com sucesso)
        val oldImageIds = (exDao.getCustom() + exDao.getWithUserData()).filter { it.userImageCount > 0 }.map { it.id }.toSet()

        // 2) Banco: tudo ou nada
        db.withTransaction {
            db.sessions().deleteAll()
            db.routines().deleteAll()
            exDao.deleteAllCustom()
            // limpa dados do usuário no catálogo
            exDao.getWithUserData().forEach { e ->
                exDao.upsert(
                    e.copy(userAliases = "", userImageCount = 0, searchText = buildSearchText(e.name, e.nameEn, ExerciseEntity.split(e.aliases)))
                )
            }
            exDao.upsertAll(b.customExercises.map { it.copy(isCustom = true, userImageCount = 0) })
            b.userAliases.forEach { (id, aliases) ->
                exDao.get(id)?.let { e ->
                    exDao.upsert(e.copy(userAliases = aliases, searchText = buildSearchText(e.name, e.nameEn, ExerciseEntity.split(e.aliases) + ExerciseEntity.split(aliases))))
                }
            }
            newImages.forEach { (id, list) ->
                exDao.get(id)?.let { exDao.upsert(it.copy(userImageCount = list.size, updatedAt = System.currentTimeMillis())) }
            }
            db.routines().insertRoutines(b.routines)
            db.routines().insertItems(b.routineItems)
            db.sessions().insertSessions(b.sessions)
            db.sessions().insertExercises(b.sessionExercises)
            db.sessions().insertAllSets(b.sets)
        }

        // 3) Arquivos de foto: troca as antigas pelas do backup
        (oldImageIds + newImages.keys).forEach { repo.images.clearUserImages(it) }
        newImages.forEach { (id, list) -> list.forEachIndexed { i, bytes -> repo.images.writeUserImageBytes(id, i, bytes) } }

        ImportResult(b.routines.size, b.sessions.count { it.status == SessionEntity.STATUS_DONE })
    }

    /** Planilha: UTF-8 com BOM e separador ";" — abre direto no Excel e Google Planilhas. */
    suspend fun exportCsv(uri: Uri): Int = withContext(Dispatchers.IO) {
        val sessions = db.sessions().getDone().sortedBy { it.session.startedAt }
        val dFmt = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
        val tFmt = SimpleDateFormat("HH:mm", Locale("pt", "BR"))
        val sb = StringBuilder("﻿")
        val header = listOf(
            "Data", "Início", "Duração treino (min)", "Ficha", "Treino", "Ordem", "Exercício", "ID exercício", "Substituiu",
            "Série", "Tipo", "Carga (kg)", "Modo de carga", "Carga total (kg)", "Reps/Tempo", "Unidade", "Volume (kg)", "Nota",
        )
        sb.append(header.joinToString(";")).append("\r\n")
        var rows = 0
        for (s in sessions) {
            val start = Date(s.session.startedAt)
            for ((ei, sx) in s.sortedExercises.withIndex()) {
                var n = 0
                val mode = LoadMode.of(sx.ex.loadMode)
                val isReps = sx.ex.unit == Units.REPS
                val withW = isReps && mode != LoadMode.BODYWEIGHT
                for (st in sx.sortedSets) {
                    if (!st.done) continue
                    if (!st.warmup && !st.dropSet) n++
                    val row = listOf(
                        dFmt.format(start), tFmt.format(start), (s.session.durationSec / 60).toString(),
                        s.session.letter, s.session.title, (ei + 1).toString(), sx.ex.name, sx.ex.exerciseId,
                        if (sx.ex.substituted) repo.exercise(sx.ex.originalExerciseId).name else "",
                        when {
                            st.warmup -> "AQ"
                            st.dropSet -> "$n-DROP"
                            else -> n.toString()
                        },
                        when {
                            st.warmup -> "Aquecimento"
                            st.dropSet -> "Drop-set"
                            else -> "Válida"
                        },
                        if (withW) num(st.weight) else "", mode.label,
                        if (withW) num(mode.total(st.weight, sx.ex.barWeight)) else "",
                        st.reps.toString(), Units.label(sx.ex.unit),
                        if (isReps) num(mode.total(st.weight, sx.ex.barWeight) * st.reps) else "", sx.ex.note,
                    )
                    sb.append(row.joinToString(";") { cell(it) }).append("\r\n")
                    rows++
                }
            }
        }
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
            ?: error("Não foi possível abrir o arquivo")
        rows
    }

    private fun num(v: Double) = GymRepository.round2(v).toString().removeSuffix(".0").replace('.', ',')
    private fun cell(s: String) =
        if (s.contains(';') || s.contains('"') || s.contains('\n')) "\"" + s.replace("\"", "\"\"") + "\"" else s
}
