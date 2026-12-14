package com.cadock.gym.data.images

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.cadock.gym.data.db.ExerciseEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class DownloadProgress(val done: Int = 0, val total: Int = 0, val running: Boolean = false, val failed: Int = 0)

/**
 * Imagens 100% locais: filesDir/exercise_images/{id}/0.jpg e 1.jpg (do free-exercise-db)
 * e user_0.jpg / user_1.jpg (fotos tiradas pelo usuário).
 */
class ImageStore(private val context: Context, private val scope: CoroutineScope) {
    private val root = File(context.filesDir, "exercise_images").apply { mkdirs() }
    private val inFlight = ConcurrentHashMap<String, Job>()
    private val _progress = MutableStateFlow(DownloadProgress())
    val progress: StateFlow<DownloadProgress> = _progress.asStateFlow()
    private var bulkJob: Job? = null

    fun dir(id: String) = File(root, safe(id))
    private fun safe(id: String) = id.replace(Regex("[^A-Za-z0-9_\\-.]"), "_")

    /** Arquivos locais (podem ainda não existir) das imagens padrão do banco open-source. */
    fun remoteFiles(e: ExerciseEntity): List<File> =
        e.remoteImageList.map { path -> File(dir(e.id), path.substringAfterLast('/')) }

    fun userFiles(e: ExerciseEntity): List<File> =
        (0 until e.userImageCount).map { File(dir(e.id), "user_$it.jpg") }.filter { it.exists() }

    /** Quadros da animação: fotos do usuário têm prioridade. */
    fun frames(e: ExerciseEntity): List<File> = userFiles(e).ifEmpty { remoteFiles(e) }

    fun isOnline(requireUnmetered: Boolean = false): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false
        return !requireUnmetered || caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    /** Download sob demanda (ex.: abriu um exercício antes do pacote completo terminar). */
    suspend fun ensure(e: ExerciseEntity): Boolean = withContext(Dispatchers.IO) {
        val missing = e.remoteImageList.filter { !File(dir(e.id), it.substringAfterLast('/')).exists() }
        if (missing.isEmpty()) return@withContext true
        if (!isOnline()) return@withContext false
        val job = inFlight.getOrPut(e.id) {
            scope.launch(Dispatchers.IO) {
                try { missing.forEach { downloadOne(e.id, it) } } finally { inFlight.remove(e.id) }
            }
        }
        job.join()
        e.remoteImageList.all { File(dir(e.id), it.substringAfterLast('/')).exists() }
    }

    private fun downloadOne(id: String, path: String): Boolean {
        val target = File(dir(id), path.substringAfterLast('/'))
        if (target.exists() && target.length() > 0) return true
        target.parentFile?.mkdirs()
        // Nome temporário único: o pacote em segundo plano e o download sob demanda podem buscar o mesmo arquivo ao mesmo tempo
        val tmp = File(target.parentFile, "${target.name}.${Thread.currentThread().id}.${System.nanoTime()}.part")
        return try {
            val conn = (URL(BASE_URL + path).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 20_000
            }
            try {
                if (conn.responseCode != 200) return false
                conn.inputStream.use { input -> FileOutputStream(tmp).use { input.copyTo(it) } }
            } finally {
                conn.disconnect()
            }
            if (target.exists() && target.length() > 0) { tmp.delete(); true } else tmp.renameTo(target)
        } catch (t: Throwable) {
            tmp.delete()
            false
        }
    }

    fun countDownloaded(all: List<ExerciseEntity>): Pair<Int, Int> {
        var done = 0
        var total = 0
        for (e in all) for (f in remoteFiles(e)) {
            total++
            if (f.exists()) done++
        }
        return done to total
    }

    fun refreshCount(all: List<ExerciseEntity>) {
        if (_progress.value.running) return
        val (d, t) = countDownloaded(all)
        _progress.value = DownloadProgress(d, t, false)
    }

    /** Pacote completo em segundo plano, com prioridade para os exercícios das fichas e traduzidos. */
    fun downloadAll(all: List<ExerciseEntity>, priorityIds: Set<String>, requireUnmetered: Boolean = false) {
        if (bulkJob?.isActive == true) return
        bulkJob = scope.launch(Dispatchers.IO) {
            val ordered = all.sortedByDescending { (if (it.id in priorityIds) 2 else 0) + (if (it.translated) 1 else 0) }
            val tasks = ordered.flatMap { e -> e.remoteImageList.map { e.id to it } }
            val done = AtomicInteger(tasks.count { (id, p) -> File(dir(id), p.substringAfterLast('/')).exists() })
            val failed = AtomicInteger(0)
            _progress.value = DownloadProgress(done.get(), tasks.size, true)
            val sem = Semaphore(6)
            tasks.filter { (id, p) -> !File(dir(id), p.substringAfterLast('/')).exists() }
                .chunked(60)
                .forEach { chunk ->
                    // Para se cair a internet ou se sair do Wi-Fi com "Somente Wi-Fi" ligado
                    if (!isActive || !isOnline(requireUnmetered)) return@forEach
                    chunk.map { (id, p) ->
                        async { sem.withPermit { if (downloadOne(id, p)) done.incrementAndGet() else failed.incrementAndGet() } }
                    }.awaitAll()
                    _progress.value = DownloadProgress(done.get(), tasks.size, true, failed.get())
                }
            _progress.value = DownloadProgress(done.get(), tasks.size, false, failed.get())
        }
    }

    /** Salva fotos do usuário (galeria/câmera) redimensionadas, substituindo as anteriores. */
    suspend fun saveUserImages(id: String, uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        val d = dir(id).apply { mkdirs() }
        // Decodifica antes de apagar: se nenhuma foto nova abrir, as atuais ficam
        val bitmaps = uris.take(2).mapNotNull { decodeScaled(it, 900) }
        val existing = d.listFiles { f -> f.name.startsWith("user_") }.orEmpty()
        if (bitmaps.isEmpty()) return@withContext existing.size
        existing.forEach { it.delete() }
        bitmaps.forEachIndexed { n, bmp ->
            FileOutputStream(File(d, "user_$n.jpg")).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        }
        bitmaps.size
    }

    fun clearUserImages(id: String) {
        dir(id).listFiles { f -> f.name.startsWith("user_") }?.forEach { it.delete() }
    }

    fun writeUserImageBytes(id: String, index: Int, bytes: ByteArray) {
        val d = dir(id).apply { mkdirs() }
        File(d, "user_$index.jpg").writeBytes(bytes)
    }

    fun readUserImageBytes(id: String, index: Int): ByteArray? =
        File(dir(id), "user_$index.jpg").takeIf { it.exists() }?.readBytes()

    private fun decodeScaled(uri: Uri, max: Int): Bitmap? = try {
        val cr = context.contentResolver
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (opts.outWidth / (sample * 2) >= max || opts.outHeight / (sample * 2) >= max) sample *= 2
        val bmp = cr.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val rotation = cr.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        val scale = minOf(1f, max.toFloat() / maxOf(bmp.width, bmp.height))
        val m = Matrix().apply { postScale(scale, scale); postRotate(rotation) }
        Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    } catch (t: Throwable) {
        null
    }

    companion object {
        const val BASE_URL = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/"
    }
}
