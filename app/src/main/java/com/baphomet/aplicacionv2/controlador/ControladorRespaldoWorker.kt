package com.baphomet.aplicacionv2.controlador

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.baphomet.aplicacionv2.MainActivity
import com.baphomet.aplicacionv2.R
import java.util.concurrent.TimeUnit

class RecordatorioRespaldoWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        mostrarNotificacionRespaldo()
        return Result.success()
    }

    private fun mostrarNotificacionRespaldo() {
        val channelId = "canal_recordatorio_respaldo"
        val notificationId = 2002

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Recordatorios de copia de seguridad",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Te recuerda crear una copia de seguridad de tus mazos cada semana."
            }
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intentAbrirApp = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("abrir_respaldo", true)
        }

        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            notificationId,
            intentAbrirApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacion = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Protege tu progreso")
            .setContentText("Ha pasado una semana. Crea una copia de seguridad de tus mazos en Documentos.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Recuerda respaldar tus mazos y tarjetas. Entra a Configuración -> Crear copia de seguridad para guardar un archivo .zip en Documentos."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(notificationId, notificacion)
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "recordatorio_semanal_respaldo"

        fun programarRecordatorioSemanal(context: Context) {
            val request = PeriodicWorkRequestBuilder<RecordatorioRespaldoWorker>(
                7, TimeUnit.DAYS
            )
                .setInitialDelay(7, TimeUnit.DAYS)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}