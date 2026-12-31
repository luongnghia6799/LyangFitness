package com.lyang.fitness.data.workout

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.VibratorManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lyang.fitness.MainActivity
import com.lyang.fitness.R
import java.util.Locale

/**
 * Manages Android 16 Live Updates (Promoted Ongoing Notifications / Lockscreen Live Pill)
 * and Android 12–15 Lockscreen Ongoing Workout / Rest Timer notifications + haptic alerts.
 */
object RestTimerNotifier {
    private const val CHANNEL_LIVE = "lyang_live_workout_pill"
    private const val CHANNEL_DONE = "lyang_rest_done"
    const val NOTIF_ID_LIVE = 4001
    private const val NOTIF_ID_DONE = 4002

    private fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        if (nm.getNotificationChannel(CHANNEL_LIVE) == null) {
            // IMPORTANCE_DEFAULT (with null sound) is required for Android 16 Promoted Live Updates
            val liveChannel = NotificationChannel(
                CHANNEL_LIVE,
                "Live Pill tập luyện & nghỉ",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Hiển thị Live Pill trên màn hình khoá và thanh trạng thái khi đang tập"
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(liveChannel)
        }

        if (nm.getNotificationChannel(CHANNEL_DONE) == null) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val done = NotificationChannel(
                CHANNEL_DONE,
                "Hết giờ nghỉ",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Báo rung & chuông khi hết giờ nghỉ giữa set"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 180, 100, 260)
                setSound(soundUri, attrs)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(done)
        }
    }

    private fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canPostPromotedLiveUpdates(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return canPostNotifications(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return nm.canPostPromotedNotifications()
    }

    fun openLiveUpdatesSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= 36) {
            Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    private fun contentIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun buildLiveWorkoutNotification(
        context: Context,
        workoutTitle: String,
        startedAtMs: Long,
        completedSets: Int,
        totalSets: Int,
        currentExercise: String?,
        accentArgb: Int,
    ): Notification {
        ensureChannels(context)
        val safeTotal = totalSets.coerceAtLeast(1)
        val progressPct = ((completedSets * 100) / safeTotal).coerceIn(0, 100)
        val elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).coerceAtLeast(0L)
        val mins = elapsedSec / 60
        val secs = elapsedSec % 60
        val shortChip = String.format(Locale.US, "%d:%02d", mins, secs)
        val title = if (!currentExercise.isNullOrBlank()) {
            currentExercise
        } else {
            workoutTitle.ifBlank { "Đang tập luyện" }
        }
        val subtitle = buildString {
            append(workoutTitle.ifBlank { "Đang tập" })
            if (totalSets > 0) append(" • $completedSets/$totalSets set")
        }

        return buildLiveNotification(
            context = context,
            title = title,
            text = subtitle,
            shortCriticalText = shortChip,
            chronometerBaseMs = startedAtMs,
            isCountDown = false,
            progress = progressPct,
            maxProgress = 100,
            accentArgb = accentArgb,
        )
    }

    fun buildRestCountdownNotification(
        context: Context,
        remainingSeconds: Int,
        totalSeconds: Int,
        workoutTitle: String?,
        currentExercise: String?,
        accentArgb: Int,
    ): Notification {
        ensureChannels(context)
        val endTimeMs = System.currentTimeMillis() + remainingSeconds * 1000L
        val mins = remainingSeconds / 60
        val secs = remainingSeconds % 60
        val shortChip = String.format(Locale.US, "%d:%02d", mins, secs)
        val safeTotal = totalSeconds.coerceAtLeast(1)
        val elapsed = (safeTotal - remainingSeconds).coerceIn(0, safeTotal)
        val progressPct = ((elapsed * 100) / safeTotal).coerceIn(0, 100)

        val title = if (!currentExercise.isNullOrBlank()) {
            "Nghỉ • $currentExercise"
        } else if (!workoutTitle.isNullOrBlank()) {
            "Nghỉ • $workoutTitle"
        } else {
            "Đang nghỉ giữa set"
        }
        val text = if (!currentExercise.isNullOrBlank()) {
            "Tiếp theo: $currentExercise"
        } else {
            "Chuẩn bị vào set tiếp theo"
        }

        return buildLiveNotification(
            context = context,
            title = title,
            text = text,
            shortCriticalText = shortChip,
            chronometerBaseMs = endTimeMs,
            isCountDown = true,
            progress = progressPct,
            maxProgress = 100,
            accentArgb = accentArgb,
        )
    }

    /**
     * Shows the Live Active Workout Pill on the Lockscreen & Status Bar.
     */
    fun showLiveWorkout(
        context: Context,
        workoutTitle: String,
        startedAtMs: Long,
        completedSets: Int,
        totalSets: Int,
        currentExercise: String?,
        accentArgb: Int,
    ) {
        if (!canPostNotifications(context)) return
        val notification = buildLiveWorkoutNotification(
            context = context,
            workoutTitle = workoutTitle,
            startedAtMs = startedAtMs,
            completedSets = completedSets,
            totalSets = totalSets,
            currentExercise = currentExercise,
            accentArgb = accentArgb,
        )
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_LIVE, notification)
        }
    }

    /**
     * Shows the Live Rest Timer Countdown Pill on the Lockscreen & Status Bar.
     */
    fun showOngoing(
        context: Context,
        remainingSeconds: Int,
        totalSeconds: Int,
        workoutTitle: String?,
        currentExercise: String?,
        accentArgb: Int,
    ) {
        if (!canPostNotifications(context)) return
        val notification = buildRestCountdownNotification(
            context = context,
            remainingSeconds = remainingSeconds,
            totalSeconds = totalSeconds,
            workoutTitle = workoutTitle,
            currentExercise = currentExercise,
            accentArgb = accentArgb,
        )
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_LIVE, notification)
        }
    }

    private fun buildLiveNotification(
        context: Context,
        title: String,
        text: String,
        shortCriticalText: String,
        chronometerBaseMs: Long,
        isCountDown: Boolean,
        progress: Int,
        maxProgress: Int,
        accentArgb: Int,
    ): Notification {
        if (Build.VERSION.SDK_INT >= 36) {
            // Native Android 16 / ColorOS 17 Promoted Live Update Pill:
            // Must include ProgressStyle.Segment(max), FLAG_PROMOTED_ONGOING, shortCriticalText,
            // ongoing=true, and MUST NOT set setColorized(true) (which disqualifies promotion).
            val segment = Notification.ProgressStyle.Segment(maxProgress.coerceAtLeast(1))
                .setColor(accentArgb)
            val progressStyle = Notification.ProgressStyle()
                .addProgressSegment(segment)
                .setProgress(progress.coerceIn(0, maxProgress.coerceAtLeast(1)))
                .setProgressTrackerIcon(Icon.createWithResource(context, R.drawable.ic_live_progress_arrow))
                .setStyledByProgress(true)

            val extras = Bundle().apply {
                putBoolean("android.requestPromotedOngoing", true)
            }

            val notif = Notification.Builder(context, CHANNEL_LIVE)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(text)
                .setShortCriticalText(shortCriticalText.take(7))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setCategory(if (isCountDown) Notification.CATEGORY_STOPWATCH else Notification.CATEGORY_WORKOUT)
                .setColor(accentArgb)
                .setUsesChronometer(true)
                .setChronometerCountDown(isCountDown)
                .setWhen(chronometerBaseMs)
                .setShowWhen(true)
                .setStyle(progressStyle)
                .addExtras(extras)
                .setContentIntent(contentIntent(context))
                .build()
            notif.flags = notif.flags or Notification.FLAG_PROMOTED_ONGOING
            return notif
        }

        // Android 12–15 Lockscreen Ongoing Live Card (works on One UI Now Bar, HyperOS, ColorOS, AOSP)
        return NotificationCompat.Builder(context, CHANNEL_LIVE)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(if (isCountDown) NotificationCompat.CATEGORY_STOPWATCH else NotificationCompat.CATEGORY_WORKOUT)
            .setColor(accentArgb)
            .setUsesChronometer(true)
            .setChronometerCountDown(isCountDown)
            .setWhen(chronometerBaseMs)
            .setProgress(maxProgress, progress, false)
            .setContentIntent(contentIntent(context))
            .build()
    }

    fun notifyFinished(context: Context, workoutTitle: String?) {
        vibrateFinishPattern(context)

        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val title = "Hết giờ nghỉ! Vào set tiếp theo 💪"
        val body = if (!workoutTitle.isNullOrBlank()) {
            "Quay lại buổi tập $workoutTitle ngay thôi!"
        } else {
            "Đã hết giờ nghỉ giữa set."
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_DONE)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent(context))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_DONE, notif)
        }
    }

    fun cancelOngoing(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIF_ID_LIVE)
        }
    }

    fun cancelAll(context: Context) {
        runCatching {
            val nm = NotificationManagerCompat.from(context)
            nm.cancel(NOTIF_ID_LIVE)
            nm.cancel(NOTIF_ID_DONE)
        }
    }

    private fun vibrateFinishPattern(context: Context) {
        runCatching {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            val vibrator = vm?.defaultVibrator ?: return
            val effect = VibrationEffect.createWaveform(
                longArrayOf(0, 160, 90, 240),
                intArrayOf(0, 200, 0, 255),
                -1,
            )
            vibrator.vibrate(effect)
        }
    }
}
