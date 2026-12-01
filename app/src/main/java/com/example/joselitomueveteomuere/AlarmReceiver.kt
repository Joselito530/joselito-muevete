package com.example.joselitomueveteomuere

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.core.app.NotificationCompat

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ID = "joselito_alarma"
        const val NOTIFICATION_ID = 2001
        const val EXTRA_TEST = "prueba"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            if (AlarmScheduler.isActive(context)) AlarmScheduler.scheduleNext(context)
            return
        }
        val esPrueba = intent.getBooleanExtra(EXTRA_TEST, false)

        if (!esPrueba) ExerciseManager.advanceToNext(context)
        if (AlarmScheduler.isSoundEnabled(context)) AlarmSound.play(context)
        if (AlarmScheduler.isVibrationEnabled(context)) vibrate(context)
        if (AlarmScheduler.isOverlayEnabled(context)) showAlert(context)
        if (!esPrueba) AlarmScheduler.scheduleNext(context)
    }

    /** Notificación con pantalla completa (fiable) + apertura directa si hay permiso de superposición. */
    private fun showAlert(context: Context) {
        val overlayIntent = Intent(context, OverlayActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        createChannel(context)
        val pi = PendingIntent.getActivity(
            context, 0, overlayIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("¡Hora de moverse!")
            .setContentText(ExerciseManager.getCurrentExercise(context))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        try {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .notify(NOTIFICATION_ID, n)
        } catch (e: SecurityException) { e.printStackTrace() }  // sin permiso de notificaciones

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || Settings.canDrawOverlays(context)) {
            try { context.startActivity(overlayIntent) } catch (e: Exception) { e.printStackTrace() }
        }
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        // El sonido lo reproduce AlarmSound, así que el canal es silencioso para no duplicarlo.
        val ch = NotificationChannel(CHANNEL_ID, "Avisos de ejercicio", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Aviso periódico para moverse"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(ch)
    }

    private fun vibrate(context: Context) {
        try {
            val pattern = longArrayOf(0, 800, 300, 800, 300, 800)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager)
                    .defaultVibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    v.vibrate(VibrationEffect.createWaveform(pattern, -1))
                else @Suppress("DEPRECATION") v.vibrate(pattern, -1)
            }
        } catch (e: Exception) { e.printStackTrace() }
    }
}
