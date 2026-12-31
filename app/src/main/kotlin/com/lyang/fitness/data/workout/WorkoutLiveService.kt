package com.lyang.fitness.data.workout

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground Service keeping the Live Pill (Status Bar + Lockscreen) ticking smoothly
 * every second even when the app is minimized, locked, or under ColorOS/MIUI battery limits.
 */
class WorkoutLiveService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null

    private var workoutTitle: String = "Đang tập luyện"
    private var startedAtMs: Long = 0L
    private var completedSets: Int = 0
    private var totalSets: Int = 0
    private var currentExercise: String? = null
    private var restEndTimeMs: Long = 0L
    private var restTotalSeconds: Int = 0
    private var accentArgb: Int = 0xFFFF6B00.toInt()
    private var restFinishedNotified: Boolean = true

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            tickJob?.cancel()
            stopForeground(STOP_FOREGROUND_REMOVE)
            RestTimerNotifier.cancelAll(this)
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent != null) {
            workoutTitle = intent.getStringExtra(EXTRA_TITLE) ?: workoutTitle
            startedAtMs = intent.getLongExtra(EXTRA_STARTED_AT, startedAtMs)
            completedSets = intent.getIntExtra(EXTRA_COMPLETED_SETS, completedSets)
            totalSets = intent.getIntExtra(EXTRA_TOTAL_SETS, totalSets)
            currentExercise = intent.getStringExtra(EXTRA_CURRENT_EXERCISE)
            restEndTimeMs = intent.getLongExtra(EXTRA_REST_END_MS, 0L)
            restTotalSeconds = intent.getIntExtra(EXTRA_REST_TOTAL_SEC, 0)
            accentArgb = intent.getIntExtra(EXTRA_ACCENT_ARGB, accentArgb)
            restFinishedNotified = restEndTimeMs <= System.currentTimeMillis()
        }

        val initialNotif = buildCurrentNotification()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    RestTimerNotifier.NOTIF_ID_LIVE,
                    initialNotif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
                )
            } else {
                startForeground(RestTimerNotifier.NOTIF_ID_LIVE, initialNotif)
            }
        }

        startTickLoop()
        return START_STICKY
    }

    private fun buildCurrentNotification() = run {
        val now = System.currentTimeMillis()
        val remainingSec = ((restEndTimeMs - now + 999L) / 1000L).toInt().coerceAtLeast(0)
        if (remainingSec > 0 && restTotalSeconds > 0) {
            RestTimerNotifier.buildRestCountdownNotification(
                context = this,
                remainingSeconds = remainingSec,
                totalSeconds = restTotalSeconds,
                workoutTitle = workoutTitle,
                currentExercise = currentExercise,
                accentArgb = accentArgb,
            )
        } else {
            RestTimerNotifier.buildLiveWorkoutNotification(
                context = this,
                workoutTitle = workoutTitle,
                startedAtMs = if (startedAtMs > 0L) startedAtMs else now,
                completedSets = completedSets,
                totalSets = totalSets,
                currentExercise = currentExercise,
                accentArgb = accentArgb,
            )
        }
    }

    private fun startTickLoop() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val remainingSec = ((restEndTimeMs - now + 999L) / 1000L).toInt().coerceAtLeast(0)

                if (remainingSec > 0 && restTotalSeconds > 0) {
                    // Live 1Hz countdown update so both the status pill chip & progress bar move smoothly!
                    RestTimerNotifier.showOngoing(
                        context = this@WorkoutLiveService,
                        remainingSeconds = remainingSec,
                        totalSeconds = restTotalSeconds,
                        workoutTitle = workoutTitle,
                        currentExercise = currentExercise,
                        accentArgb = accentArgb,
                    )
                    delay(1000L)
                } else {
                    if (!restFinishedNotified) {
                        restFinishedNotified = true
                        restEndTimeMs = 0L
                        RestTimerNotifier.notifyFinished(this@WorkoutLiveService, workoutTitle)
                    }
                    // Update active workout live pill every 5s (chronometer ticks 1Hz natively!)
                    RestTimerNotifier.showLiveWorkout(
                        context = this@WorkoutLiveService,
                        workoutTitle = workoutTitle,
                        startedAtMs = if (startedAtMs > 0L) startedAtMs else now,
                        completedSets = completedSets,
                        totalSets = totalSets,
                        currentExercise = currentExercise,
                        accentArgb = accentArgb,
                    )
                    delay(5000L)
                }
            }
        }
    }

    override fun onDestroy() {
        tickJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_UPDATE = "com.lyang.fitness.action.LIVE_UPDATE"
        private const val ACTION_STOP = "com.lyang.fitness.action.LIVE_STOP"

        private const val EXTRA_TITLE = "title"
        private const val EXTRA_STARTED_AT = "started_at"
        private const val EXTRA_COMPLETED_SETS = "completed_sets"
        private const val EXTRA_TOTAL_SETS = "total_sets"
        private const val EXTRA_CURRENT_EXERCISE = "current_exercise"
        private const val EXTRA_REST_END_MS = "rest_end_ms"
        private const val EXTRA_REST_TOTAL_SEC = "rest_total_sec"
        private const val EXTRA_ACCENT_ARGB = "accent_argb"

        fun update(
            context: Context,
            workoutTitle: String,
            startedAtMs: Long,
            completedSets: Int,
            totalSets: Int,
            currentExercise: String?,
            restEndTimeMs: Long,
            restTotalSeconds: Int,
            accentArgb: Int,
        ) {
            val intent = Intent(context, WorkoutLiveService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_TITLE, workoutTitle)
                putExtra(EXTRA_STARTED_AT, startedAtMs)
                putExtra(EXTRA_COMPLETED_SETS, completedSets)
                putExtra(EXTRA_TOTAL_SETS, totalSets)
                putExtra(EXTRA_CURRENT_EXERCISE, currentExercise)
                putExtra(EXTRA_REST_END_MS, restEndTimeMs)
                putExtra(EXTRA_REST_TOTAL_SEC, restTotalSeconds)
                putExtra(EXTRA_ACCENT_ARGB, accentArgb)
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, WorkoutLiveService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
            RestTimerNotifier.cancelAll(context)
        }
    }
}
