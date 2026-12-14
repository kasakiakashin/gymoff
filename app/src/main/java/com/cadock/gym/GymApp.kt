package com.cadock.gym

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.cadock.gym.data.BackupManager
import com.cadock.gym.data.GymRepository
import com.cadock.gym.data.SettingsRepository
import com.cadock.gym.data.db.GymDatabase
import com.cadock.gym.data.images.ImageStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Injeção de dependências manual (um único container para o app inteiro). */
class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val settings = SettingsRepository(context)
    val db = GymDatabase.create(context)
    val images = ImageStore(context, appScope)
    val repo = GymRepository(context, db, images, settings, appScope)
    val backup = BackupManager(context, repo)

    private val _catalogReady = MutableStateFlow(false)
    val catalogReady = _catalogReady.asStateFlow()

    fun init() {
        appScope.launch {
            repo.ensureCatalog()
            _catalogReady.value = true
            val all = db.exercises().getAll()
            images.refreshCount(all)
            maybeAutoDownload()
        }
    }

    /** Baixa o pacote de imagens quando houver internet (respeitando "somente Wi-Fi"). */
    fun maybeAutoDownload(force: Boolean = false) {
        appScope.launch {
            val s = settings.current
            if (!force && !s.autoDownload) return@launch
            if (!images.isOnline(requireUnmetered = !force && s.wifiOnly)) return@launch
            val all = db.exercises().getAll()
            val (done, total) = images.countDownloaded(all)
            if (done >= total) return@launch
            val priority = db.routines().getAllItems().map { it.exerciseId }.toSet()
            images.downloadAll(all, priority, requireUnmetered = !force && s.wifiOnly)
        }
    }
}

class GymApp : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.init()
        // Retoma o download quando a internet voltar
        getSystemService(ConnectivityManager::class.java)?.registerDefaultNetworkCallback(
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = container.maybeAutoDownload()
            }
        )
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .crossfade(false)
        .respectCacheHeaders(false)
        .build()
}
