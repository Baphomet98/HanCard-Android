package com.baphomet.aplicacionv2.controlador

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.baphomet.aplicacionv2.model.MazoDao
import com.baphomet.aplicacionv2.model.Mazos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import  com.baphomet.aplicacionv2.model.GestorImagenesLocal

class ControladorMazos(private val mazoDao: MazoDao,private val gestorImagenes: GestorImagenesLocal) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val listaMazos: Flow<List<Mazos>> = mazoDao.obtenerTodosLosMazosFlow()

    // --- ESTADOS DE CREACIÓN ---
    var mostrarDialogoCrearMazo by mutableStateOf(false)
        private set

    var nombreMazoInput by mutableStateOf("")
        private set

    var limiteRepasosInput by mutableStateOf("100")
        private set

    var limiteNuevasInput by mutableStateOf("15")
        private set

    var errorFormularioMazo by mutableStateOf<String?>(null)
        private set

    // --- ESTADOS DEL SUBMENÚ POR MAZO ---
    var idMazoMenuAbierto by mutableStateOf<Int?>(null)
        private set

    // --- ESTADOS DE PANTALLA EDITAR MAZO ---
    var mazoEnEdicion by mutableStateOf<Mazos?>(null)
        private set

    var editarNombreInput by mutableStateOf("")
        private set

    var editarLimiteRepasosInput by mutableStateOf("")
        private set

    var editarLimiteNuevasInput by mutableStateOf("")
        private set

    var errorEdicionMazo by mutableStateOf<String?>(null)
        private set

    // --- ESTADOS DE CONFIRMACIÓN ELIMINAR MAZO ---
    var mazoAEliminar by mutableStateOf<Mazos?>(null)
        private set

    // 1. CREAR MAZO
    fun abrirDialogoCrearMazo() {
        nombreMazoInput = ""
        limiteRepasosInput = "100"
        limiteNuevasInput = "15"
        errorFormularioMazo = null
        mostrarDialogoCrearMazo = true
    }

    fun cerrarDialogoCrearMazo() {
        mostrarDialogoCrearMazo = false
        errorFormularioMazo = null
    }

    fun onNombreMazoChange(texto: String) {
        if (texto.length <= 25) {
            nombreMazoInput = texto
            if (errorFormularioMazo != null) errorFormularioMazo = null
        }
    }

    fun onLimiteRepasosChange(texto: String) {
        if (texto.all { it.isDigit() }) {
            limiteRepasosInput = texto
            if (errorFormularioMazo != null) errorFormularioMazo = null
        }
    }

    fun onLimiteNuevasChange(texto: String) {
        if (texto.all { it.isDigit() }) {
            limiteNuevasInput = texto
            if (errorFormularioMazo != null) errorFormularioMazo = null
        }
    }

    fun guardarNuevoMazo() {
        val nombreLimpio = nombreMazoInput.trim()
        if (nombreLimpio.isEmpty()) {
            errorFormularioMazo = "El nombre del mazo es obligatorio"
            return
        }

        val repasos = limiteRepasosInput.toIntOrNull()
        if (repasos == null || repasos !in 100..130) {
            errorFormularioMazo = "El límite de repasos debe estar entre 100 y 130"
            return
        }

        val nuevas = limiteNuevasInput.toIntOrNull()
        if (nuevas == null || nuevas !in 0..20) {
            errorFormularioMazo = "El límite de tarjetas nuevas debe estar entre 0 y 20"
            return
        }

        errorFormularioMazo = null
        scope.launch {
            mazoDao.insertarMazo(
                Mazos(
                    NombreMazo = nombreLimpio,
                    LimiteRepasos = repasos,
                    LimiteNuevas = nuevas,
                    IdUsuario = 1
                )
            )
            mostrarDialogoCrearMazo = false
        }
    }

    // 2. SUBMENÚ DE OPCIONES DEL MAZO
    fun abrirSubmenuMazo(idMazo: Int) {
        idMazoMenuAbierto = idMazo
    }

    fun cerrarSubmenuMazo() {
        idMazoMenuAbierto = null
    }

    // 3. EDITAR MAZO (PANTALLA DEDICADA)
    fun iniciarEdicionMazo(mazo: Mazos) {
        cerrarSubmenuMazo()
        mazoEnEdicion = mazo
        editarNombreInput = mazo.NombreMazo
        editarLimiteRepasosInput = mazo.LimiteRepasos.toString()
        editarLimiteNuevasInput = mazo.LimiteNuevas.toString()
        errorEdicionMazo = null
    }

    fun cancelarEdicionMazo() {
        mazoEnEdicion = null
        errorEdicionMazo = null
    }

    fun onEditarNombreChange(texto: String) {
        if (texto.length <= 25) {
            editarNombreInput = texto
            if (errorEdicionMazo != null) errorEdicionMazo = null
        }
    }

    fun onEditarLimiteRepasosChange(texto: String) {
        if (texto.all { it.isDigit() }) {
            editarLimiteRepasosInput = texto
            if (errorEdicionMazo != null) errorEdicionMazo = null
        }
    }

    fun onEditarLimiteNuevasChange(texto: String) {
        if (texto.all { it.isDigit() }) {
            editarLimiteNuevasInput = texto
            if (errorEdicionMazo != null) errorEdicionMazo = null
        }
    }

    fun guardarEdicionMazo() {
        val mazoOriginal = mazoEnEdicion ?: return
        val nombreLimpio = editarNombreInput.trim()

        if (nombreLimpio.isEmpty()) {
            errorEdicionMazo = "El nombre del mazo es obligatorio"
            return
        }

        val repasos = editarLimiteRepasosInput.toIntOrNull()
        if (repasos == null || repasos !in 100..130) {
            errorEdicionMazo = "El límite diario de repasos debe estar entre 100 y 130"
            return
        }

        val nuevas = editarLimiteNuevasInput.toIntOrNull()
        if (nuevas == null || nuevas !in 0..20) {
            errorEdicionMazo = "El límite de tarjetas nuevas debe estar entre 0 y 20"
            return
        }

        errorEdicionMazo = null
        scope.launch {
            val mazoActualizado = mazoOriginal.copy(
                NombreMazo = nombreLimpio,
                LimiteRepasos = repasos,
                LimiteNuevas = nuevas
            )
            mazoDao.actualizarMazo(mazoActualizado)
            mazoEnEdicion = null // Regresa automáticamente al Menú Principal
        }
    }

    // 4. ELIMINAR MAZO
    fun solicitarEliminarMazo(mazo: Mazos) {
        cerrarSubmenuMazo()
        mazoAEliminar = mazo
    }

    fun cancelarEliminarMazo() {
        mazoAEliminar = null
    }

    fun confirmarEliminarMazo() {
        val mazo = mazoAEliminar ?: return
        scope.launch {
            gestorImagenes.eliminarCarpetaDeMazo(mazo.IdMazo) // <-- Borra img/mazo_{IdMazo} del almacenamiento interno
            mazoDao.eliminarMazo(mazo)
            mazoAEliminar = null
        }
    }
}