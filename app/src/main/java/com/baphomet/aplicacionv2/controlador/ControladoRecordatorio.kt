package com.baphomet.aplicacionv2.controlador

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.baphomet.aplicacionv2.model.Recordatorio
import com.baphomet.aplicacionv2.model.RecordatorioDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class ControladorRecordatorio(
    private val context: Context,
    private val recordatorioDao: RecordatorioDao,
    private val scope: CoroutineScope
) {
    var mostrarDialogo by mutableStateOf(false)
        private set

    var esObligatorio by mutableStateOf(false)
        private set

    var recordatorioActual by mutableStateOf<Recordatorio?>(null)
        private set

    init {
        scope.launch {
            recordatorioActual = recordatorioDao.obtenerRecordatorioUnico()
        }
    }

    // Llamar al terminar una sesión de estudio: solo abre si aún NO existe ningún recordatorio
    fun verificarPrimerRecordatorio() {
        scope.launch {
            val existente = recordatorioDao.obtenerRecordatorioUnico()
            withContext(Dispatchers.Main) {
                recordatorioActual = existente
                if (existente == null) {
                    esObligatorio = true
                    mostrarDialogo = true
                }
            }
        }
    }

    // Llamar desde el botón de recordatorios del menú principal
    fun abrirEdicionDesdeMenu() {
        scope.launch {
            val existente = recordatorioDao.obtenerRecordatorioUnico()
            withContext(Dispatchers.Main) {
                recordatorioActual = existente
                esObligatorio = false
                mostrarDialogo = true
            }
        }
    }

    fun cerrarDialogo() {
        if (!esObligatorio) {
            mostrarDialogo = false
        }
    }

    fun guardarRecordatorio(hora: Int, minuto: Int, diasRepeticion: String = "L,M,X,J,V,S,D") {
        val horaFormateada = String.format(Locale.US, "%02d:%02d", hora, minuto)
        scope.launch {
            val existente = recordatorioDao.obtenerRecordatorioUnico()
            val guardado = if (existente == null) {
                val nuevo = Recordatorio(
                    DiasRepeticion = diasRepeticion,
                    HoraRepeticion = horaFormateada
                )
                val idGenerado = recordatorioDao.insertar(nuevo).toInt()
                nuevo.copy(IdRecordatorio = idGenerado)
            } else {
                val actualizado = existente.copy(
                    DiasRepeticion = diasRepeticion,
                    HoraRepeticion = horaFormateada
                )
                recordatorioDao.actualizar(actualizado)
                actualizado
            }

            ProgramadorRecordatorio.programarRecordatorioDiario(
                context = context,
                hora = hora,
                minuto = minuto,
                diasRepeticion = diasRepeticion
            )

            withContext(Dispatchers.Main) {
                recordatorioActual = guardado
                esObligatorio = false
                mostrarDialogo = false
            }
        }
    }
}