package com.cadock.gym.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.cadock.gym.GymApp
import com.cadock.gym.MainActivity
import com.cadock.gym.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TimerState(val endAt: Long, val totalSec: Int, val label: String, val finished: Boolean = false)

/** Estado do cronômetro observado pela UI; comandos vão para o Foreground Service. */
object RestTimer {
    private val _state = MutableStateFlow<TimerState?>(null)
    val state: StateFlow<TimerState?> = _state.asStateFlow()
    internal fun set(s: TimerState?) { _state.value = s }

    fun start(context: Context, seconds: Int, label: String) {
        // Já publica o estado: "desmarcar" logo em seguida precisa encontrar o cronômetro para poder pará-lo
        _state.value = TimerState(System.currentTimeMillis() + seconds * 1000L, seconds, label)
        val i = Intent(context, RestTimerService::class.java).setAction(RestTimerService.ACTION_START)
            .putExtra("sec", seconds).putExtra("label", label)
        ContextCompat.startForegroundService(context, i)
    }

    fun add(context: Context, seconds: Int = 15) = send(context, RestTimerService.ACTION_ADD, seconds)
    fun skip(context: Context) = send(context, RestTimerService.ACTION_SKIP)

    private fun send(context: Context, action: String, sec: Int = 0) {
        if (_state.value == null) return
        if (_state.value?.finished == true) { _state.value = null; return }
        context.startService(Intent(context, RestTimerService::class.java).setAction(action).putExtra("sec", sec))
    }
}

/**
 * Cronômetro de descanso blindado: Foreground Service + wake lock parcial.
 * Continua contando com a tela apagada/bloqueada e dispara vibração + som ao zerar.
 */
class RestTimerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val sec = intent.getIntExtra("sec", 60)
                val label = intent.getStringExtra("label") ?: ""
                val st = TimerState(System.currentTimeMillis() + sec * 1000L, sec, label)
                // Novo descanso durante o aviso de "concluído" do anterior: some com o aviso antigo
                getSystemService(NotificationManager::class.java).cancel(NOTIF_DONE)
                RestTimer.set(st)
                goForeground(st)
                startTicking()
            }
            ACTION_ADD -> {
                val cur = RestTimer.state.value
                if (cur != null && !cur.finished) {
                    val add = intent.getIntExtra("sec", 15)
                    val st = cur.copy(endAt = cur.endAt + add * 1000L, totalSec = cur.totalSec + add)
                    RestTimer.set(st)
                    goForeground(st)
                    startTicking()
                } else stopEverything()
            }
            ACTION_SKIP -> {
                RestTimer.set(null)
                stopEverything()
            }
            else -> if (RestTimer.state.value == null) stopEverything()
        }
        return START_NOT_STICKY
    }

    private fun goForeground(st: TimerState) {
        val n = buildRunningNotification(st)
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, NOTIF_RUNNING, n, type)
        acquireWakeLock(st)
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                val st = RestTimer.state.value ?: return@launch
                val remaining = st.endAt - System.currentTimeMillis()
                if (remaining <= 0) {
                    onFinished(st)
                    return@launch
                }
                delay(minOf(remaining, 500L))
            }
        }
    }

    private suspend fun onFinished(st: TimerState) {
        RestTimer.set(st.copy(finished = true))
        alert()
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_DONE, buildDoneNotification(st.label))
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        releaseWakeLock()
        delay(3500)
        if (RestTimer.state.value?.finished == true) RestTimer.set(null)
        nm.cancel(NOTIF_DONE)
        stopSelf()
    }

    private fun alert() {
        val settings = (application as GymApp).container.settings.current
        if (settings.vibrate) vibrate()
        if (settings.sound) {
            try {
                val tg = ToneGenerator(AudioManager.STREAM_ALARM, 90)
                tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 1200)
                scope.launch { delay(1500); tg.release() }
            } catch (_: Throwable) { }
        }
    }

    private fun vibrate() {
        val pattern = longArrayOf(0, 300, 150, 300, 150, 600)
        val v: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION") getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        v?.vibrate(VibrationEffect.createWaveform(pattern, -1))
    }

    private fun acquireWakeLock(st: TimerState) {
        releaseWakeLock()
        val pm = getSystemService(PowerManager::class.java)
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "gym:rest-timer").apply {
            setReferenceCounted(false)
            acquire(st.endAt - System.currentTimeMillis() + 10_000)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun stopEverything() {
        tickJob?.cancel()
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releaseWakeLock()
        scope.cancel()
        super.onDestroy()
    }

    private fun openAppIntent() = PendingIntent.getActivity(
        this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun actionIntent(action: String, code: Int) = PendingIntent.getService(
        this, code, Intent(this, RestTimerService::class.java).setAction(action).putExtra("sec", 15),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun buildRunningNotification(st: TimerState): Notification =
        NotificationCompat.Builder(this, CH_RUNNING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Descanso")
            .setContentText(st.label)
            .setWhen(st.endAt)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent())
            .addAction(0, "+15s", actionIntent(ACTION_ADD, 1))
            .addAction(0, "Pular", actionIntent(ACTION_SKIP, 2))
            .build()

    private fun buildDoneNotification(label: String): Notification =
        NotificationCompat.Builder(this, CH_DONE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Descanso concluído — bora!")
            .setContentText(label)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .build()

    companion object {
        const val ACTION_START = "com.cadock.gym.timer.START"
        const val ACTION_ADD = "com.cadock.gym.timer.ADD"
        const val ACTION_SKIP = "com.cadock.gym.timer.SKIP"
        private const val CH_RUNNING = "rest_timer"
        private const val CH_DONE = "rest_done"
        private const val NOTIF_RUNNING = 1001
        private const val NOTIF_DONE = 1002

        fun createChannels(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CH_RUNNING, "Cronômetro de descanso", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Contagem regressiva entre séries"
                    setShowBadge(false)
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(CH_DONE, "Fim do descanso", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Aviso quando o descanso termina"
                    setSound(null, null) // o som/vibração são disparados pelo próprio serviço
                    enableVibration(false)
                }
            )
        }
    }
}
