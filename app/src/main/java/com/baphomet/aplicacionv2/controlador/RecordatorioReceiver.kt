package com.baphomet.aplicacionv2.controlador

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.baphomet.aplicacionv2.MainActivity
import com.baphomet.aplicacionv2.R
import com.baphomet.aplicacionv2.model.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class RecordatorioReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Si el teléfono se reinició, leer la base de datos y reprogramar
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDatabase.getDatabase(context) // Ajusta si tu método se llama distinto
                    val rec = db.recordatorio().obtenerRecordatorioUnico()

                    if (rec != null) {
                        val partes = rec.HoraRepeticion.split(":")
                        val h = partes.getOrNull(0)?.toIntOrNull() ?: 20
                        val m = partes.getOrNull(1)?.toIntOrNull() ?: 0
                        ProgramadorRecordatorio.programarRecordatorioDiario(
                            context, h, m, rec.DiasRepeticion
                        )
                    }
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        val hora = intent.getIntExtra("HORA", 20)
        val minuto = intent.getIntExtra("MINUTO", 0)
        val dias = intent.getStringExtra("DIAS") ?: "L,M,X,J,V,S,D"

        // Reprogramar inmediatamente para el día siguiente
        ProgramadorRecordatorio.programarRecordatorioDiario(context, hora, minuto, dias)

        // Verificar si hoy toca notificar según DiasRepeticion
        if (!esDiaActivo(dias)) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ProgramadorRecordatorio.crearCanalNotificacion(context)

        val abrirAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            abrirAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacion = NotificationCompat.Builder(context, ProgramadorRecordatorio.CANAL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("¡Hora de estudiar coreano! 🇰🇷")
            .setContentText("Mantén tu racha activa repasando tus tarjetas pendientes.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(2001, notificacion)
    }

    private fun esDiaActivo(dias: String): Boolean {
        val letraHoy = when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "L"
            Calendar.TUESDAY -> "M"
            Calendar.WEDNESDAY -> "X"
            Calendar.THURSDAY -> "J"
            Calendar.FRIDAY -> "V"
            Calendar.SATURDAY -> "S"
            Calendar.SUNDAY -> "D"
            else -> ""
        }
        return dias.split(",").map { it.trim() }.contains(letraHoy)
    }
}