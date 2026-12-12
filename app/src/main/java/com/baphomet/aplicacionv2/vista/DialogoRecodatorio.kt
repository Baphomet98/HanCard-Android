package com.baphomet.aplicacionv2.vista

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.baphomet.aplicacionv2.controlador.ControladorRecordatorio

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogoRecordatorio(controladorRecordatorio: ControladorRecordatorio) {
    if (!controladorRecordatorio.mostrarDialogo) return

    val context = LocalContext.current
    val existente = controladorRecordatorio.recordatorioActual
    val partesHora = existente?.HoraRepeticion?.split(":")
    val horaInicial = partesHora?.getOrNull(0)?.toIntOrNull() ?: 20
    val minutoInicial = partesHora?.getOrNull(1)?.toIntOrNull() ?: 0

    val timePickerState = rememberTimePickerState(
        initialHour = horaInicial,
        initialMinute = minutoInicial,
        is24Hour = false
    )

    val launcherPermiso = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        controladorRecordatorio.guardarRecordatorio(
            hora = timePickerState.hour,
            minuto = timePickerState.minute
        )
    }

    AlertDialog(
        onDismissRequest = {
            if (!controladorRecordatorio.esObligatorio) {
                controladorRecordatorio.cerrarDialogo()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !controladorRecordatorio.esObligatorio,
            dismissOnClickOutside = !controladorRecordatorio.esObligatorio
        ),
        icon = {
            Icon(
                imageVector = Icons.Default.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (controladorRecordatorio.esObligatorio) {
                    "Configura tu recordatorio diario"
                } else {
                    "Editar recordatorio de estudio"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (controladorRecordatorio.esObligatorio) {
                        "Para ayudarte a mantener tu racha, elige a qué hora quieres recibir tu notificación diaria de estudio:"
                    } else {
                        "Selecciona la hora a la que deseas recibir tu recordatorio diario:"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )

                TimeInput(state = timePickerState)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        launcherPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        controladorRecordatorio.guardarRecordatorio(
                            hora = timePickerState.hour,
                            minuto = timePickerState.minute
                        )
                    }
                }
            ) {
                Text("Guardar hora")
            }
        },
        dismissButton = {
            if (!controladorRecordatorio.esObligatorio) {
                TextButton(onClick = { controladorRecordatorio.cerrarDialogo() }) {
                    Text("Cancelar")
                }
            }
        }
    )
}