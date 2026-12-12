package com.baphomet.aplicacionv2.controlador

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.baphomet.aplicacionv2.model.Usuario
import com.baphomet.aplicacionv2.model.UsuarioDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.util.Calendar
class ControladorUsuario(private val usuarioDao: UsuarioDao) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val usuarioActual: Flow<Usuario?> = usuarioDao.obtenerUsuarioFlow()

    // Estados de validación inicial / registro
    var verificandoUsuario by mutableStateOf(true)
        private set

    var mostrarDialogoRegistro by mutableStateOf(false)
        private set

    var nombreIngresado by mutableStateOf("")
        private set

    var errorNombre by mutableStateOf<String?>(null)
        private set

    // --- NUEVOS ESTADOS PARA CONFIGURACIÓN Y EDICIÓN DE NOMBRE ---
    var menuConfiguracionAbierto by mutableStateOf(false)
        private set

    var mostrarDialogoEditarNombre by mutableStateOf(false)
        private set

    var nombreEditado by mutableStateOf("")
        private set

    var errorNombreEditado by mutableStateOf<String?>(null)
        private set

    // Validación inicial al abrir la app
    fun validarExistenciaUsuario() {
        scope.launch {
            val existe = usuarioDao.existeUsuario()
            mostrarDialogoRegistro = !existe
            verificandoUsuario = false
        }
    }

    fun onNombreChange(nuevoTexto: String) {
        nombreIngresado = nuevoTexto
        if (errorNombre != null) errorNombre = null
    }

    fun guardarNuevoUsuario() {
        val nombreLimpio = nombreIngresado.trim()
        if (nombreLimpio.isEmpty()) {
            errorNombre = "Por favor ingresa tu nombre"
            return
        }
        scope.launch {
            usuarioDao.registrarUsuarioUnico(nombreLimpio)
            mostrarDialogoRegistro = false
            nombreIngresado = ""
        }
    }

    // --- NUEVAS ACCIONES DE CONFIGURACIÓN ---
    fun abrirMenuConfiguracion() {
        menuConfiguracionAbierto = true
    }

    fun cerrarMenuConfiguracion() {
        menuConfiguracionAbierto = false
    }

    fun abrirDialogoEditarNombre(nombreActual: String) {
        cerrarMenuConfiguracion()
        nombreEditado = nombreActual // Precarga el nombre actual en la caja de texto
        errorNombreEditado = null
        mostrarDialogoEditarNombre = true
    }

    fun cerrarDialogoEditarNombre() {
        mostrarDialogoEditarNombre = false
        errorNombreEditado = null
    }

    fun onNombreEditadoChange(nuevoTexto: String) {
        nombreEditado = nuevoTexto
        if (errorNombreEditado != null) errorNombreEditado = null
    }

    fun guardarNombreEditado() {
        val nombreLimpio = nombreEditado.trim()
        if (nombreLimpio.isEmpty()) {
            errorNombreEditado = "El nombre no puede estar vacío"
            return
        }
        scope.launch {
            usuarioDao.actualizarNombreUsuario(nombreLimpio)
            mostrarDialogoEditarNombre = false
        }
    }
    suspend fun verificarVigenciaRachaAlAbrir() {
        val usuario = usuarioDao.obtenerUsuario() ?: return
        if (usuario.Racha <= 0) return

        val inicioHoy = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val inicioAyer = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // Si el último estudio no fue ni hoy ni ayer, perdió la racha -> reinicia a 0 en SQLite
        if (usuario.UltimodiaRacha != inicioHoy && usuario.UltimodiaRacha != inicioAyer) {
            usuarioDao.actualizarUsuario(
                usuario.copy(Racha = 0)
            )
        }
    }
}