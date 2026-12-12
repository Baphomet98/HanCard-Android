package com.baphomet.aplicacionv2.controlador

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.baphomet.aplicacionv2.model.GestorImagenesLocal
import com.baphomet.aplicacionv2.model.Mazos
import com.baphomet.aplicacionv2.model.ResultadoImagenApi
import com.baphomet.aplicacionv2.model.Tarjeta
import com.baphomet.aplicacionv2.model.TarjetaDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

class ControladorTarjetas(
    private val tarjetaDao: TarjetaDao,
    private val gestorImagenes: GestorImagenesLocal
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // --- ESTADOS DE LISTA DE TARJETAS DEL MAZO ---
    var mazoSeleccionadoLista by mutableStateOf<Mazos?>(null)
        private set

    var idTarjetaMenuAbierto by mutableStateOf<Int?>(null)
        private set

    var tarjetaAEliminar by mutableStateOf<Tarjeta?>(null)
        private set

    // --- ESTADOS DE FORMULARIO (CREAR O EDITAR TARJETA) ---
    var mazoSeleccionadoCrear by mutableStateOf<Mazos?>(null)
        private set

    var tarjetaEnEdicion by mutableStateOf<Tarjeta?>(null)
        private set

    var anversoInput by mutableStateOf("")
        private set

    var reversoInput by mutableStateOf("")
        private set

    // Ruta local actual en img/mazo_{idMazo}/ (precargada en modo edición)
    var rutaImagenLocalActual by mutableStateOf<String?>(null)
        private set

    // URL remota seleccionada en Pixabay (pendiente de descargar al guardar)
    var urlImagenApiSeleccionada by mutableStateOf<String?>(null)
        private set

    var guardandoTarjeta by mutableStateOf(false)
        private set

    var errorFormulario by mutableStateOf<String?>(null)
        private set

    // --- ESTADOS DEL BUSCADOR DE IMÁGENES ---
    var usarImagenEnLadoA by mutableStateOf(false)
        private set

    var mostrarBuscadorImagenes by mutableStateOf(false)
        private set

    var queryBusquedaImagen by mutableStateOf("")
        private set

    var resultadosImagenes by mutableStateOf<List<ResultadoImagenApi>>(emptyList())
        private set

    var buscandoImagenes by mutableStateOf(false)
        private set

    var errorBusquedaImagen by mutableStateOf<String?>(null)
        private set

    fun obtenerTarjetasDeMazoActivo(): Flow<List<Tarjeta>> {
        val mazo = mazoSeleccionadoLista ?: return emptyFlow()
        return tarjetaDao.obtenerTarjetasPorMazoFlow(mazo.IdMazo)
    }

    // 1. NAVEGACIÓN VISTA MOSTRAR TARJETAS
    fun abrirMostrarTarjetas(mazo: Mazos) {
        mazoSeleccionadoLista = mazo
        idTarjetaMenuAbierto = null
    }

    fun cerrarMostrarTarjetas() {
        mazoSeleccionadoLista = null
        idTarjetaMenuAbierto = null
    }

    fun abrirSubmenuTarjeta(idTarjeta: Int) {
        idTarjetaMenuAbierto = idTarjeta
    }

    fun cerrarSubmenuTarjeta() {
        idTarjetaMenuAbierto = null
    }

    // 2. MODO CREAR TARJETA
    fun abrirCrearTarjeta(mazo: Mazos) {
        tarjetaEnEdicion = null
        mazoSeleccionadoCrear = mazo
        anversoInput = ""
        reversoInput = ""
        rutaImagenLocalActual = null
        urlImagenApiSeleccionada = null
        usarImagenEnLadoA = false
        mostrarBuscadorImagenes = false
        resultadosImagenes = emptyList()
        errorBusquedaImagen = null
        errorFormulario = null
    }

    // 3. MODO EDITAR TARJETA (Muestra la imagen actual de Room si existe y permite cambiarla)
    fun abrirEditarTarjeta(tarjeta: Tarjeta) {
        cerrarSubmenuTarjeta()
        tarjetaEnEdicion = tarjeta
        mazoSeleccionadoCrear = mazoSeleccionadoLista ?: Mazos(
            IdMazo = tarjeta.IdMazo,
            NombreMazo = "",
            LimiteRepasos = 100,
            LimiteNuevas = 15,
            IdUsuario = 1
        )
        anversoInput = tarjeta.LadoA
        reversoInput = tarjeta.LadoB
        rutaImagenLocalActual = tarjeta.UrlImg
        urlImagenApiSeleccionada = null
        usarImagenEnLadoA = !tarjeta.UrlImg.isNullOrBlank()
        mostrarBuscadorImagenes = false
        resultadosImagenes = emptyList()
        errorBusquedaImagen = null
        errorFormulario = null
    }

    fun cerrarCrearTarjeta() {
        mazoSeleccionadoCrear = null
        tarjetaEnEdicion = null
        errorFormulario = null
        mostrarBuscadorImagenes = false
    }

    // 4. CONTROLES DE IMAGEN Y BÚSQUEDA EN PIXABAY
    fun onToggleUsarImagen(habilitado: Boolean) {
        usarImagenEnLadoA = habilitado
        if (!habilitado) {
            rutaImagenLocalActual = null
            urlImagenApiSeleccionada = null
            mostrarBuscadorImagenes = false
        }
        if (errorFormulario != null) errorFormulario = null
    }

    fun abrirBuscadorImagenes() {
        queryBusquedaImagen = reversoInput.ifBlank { anversoInput }
        errorBusquedaImagen = null
        mostrarBuscadorImagenes = true
        if (queryBusquedaImagen.isNotBlank()) {
            ejecutarBusquedaImagenes()
        }
    }

    fun cerrarBuscadorImagenes() {
        mostrarBuscadorImagenes = false
    }

    fun onQueryBusquedaImagenChange(texto: String) {
        queryBusquedaImagen = texto
    }

    fun ejecutarBusquedaImagenes() {
        val consulta = queryBusquedaImagen.trim()
        if (consulta.isEmpty()) {
            errorBusquedaImagen = "Escribe una palabra para buscar"
            return
        }
        buscandoImagenes = true
        errorBusquedaImagen = null

        scope.launch {
            val resultado = gestorImagenes.buscarEnPixabay(consulta)
            buscandoImagenes = false
            resultado.onSuccess { lista ->
                resultadosImagenes = lista
                if (lista.isEmpty()) {
                    errorBusquedaImagen = "No se encontraron imágenes para \"$consulta\""
                }
            }.onFailure { err ->
                errorBusquedaImagen = "Error al conectar con Pixabay: ${err.message}"
            }
        }
    }

    fun seleccionarImagenDeResultados(item: ResultadoImagenApi) {
        urlImagenApiSeleccionada = item.urlDescarga
        mostrarBuscadorImagenes = false
        if (errorFormulario != null) errorFormulario = null
    }

    fun onAnversoChange(texto: String) {
        if (texto.length <= 140) {
            anversoInput = texto
            if (errorFormulario != null) errorFormulario = null
        }
    }

    fun onReversoChange(texto: String) {
        if (texto.length <= 140) {
            reversoInput = texto
            if (errorFormulario != null) errorFormulario = null
        }
    }

    // 5. GUARDAR EN ROOM + DESCARGAR WEBP EN img/mazo_{idMazo}/
    fun guardarTarjeta(mantenerAbierto: Boolean = false) {
        val mazo = mazoSeleccionadoCrear ?: return
        val anversoLimpio = anversoInput.trim()
        val reversoLimpio = reversoInput.trim()

        if (anversoLimpio.isEmpty() || reversoLimpio.isEmpty()) {
            errorFormulario = "El Lado A (coreano) y el Lado B (español) son obligatorios"
            return
        }
        if (anversoLimpio.length > 140 || reversoLimpio.length > 140) {
            errorFormulario = "Cada lado puede tener máximo 140 caracteres"
            return
        }
        if (usarImagenEnLadoA && rutaImagenLocalActual.isNullOrBlank() && urlImagenApiSeleccionada.isNullOrBlank()) {
            errorFormulario = "Selecciona una imagen o desactiva el interruptor"
            return
        }

        errorFormulario = null
        guardandoTarjeta = true
        val editando = tarjetaEnEdicion
        val nuevaUrlRemota = urlImagenApiSeleccionada

        scope.launch {
            var rutaFinalParaBD: String? = if (usarImagenEnLadoA) rutaImagenLocalActual else null

            if (usarImagenEnLadoA && !nuevaUrlRemota.isNullOrBlank()) {
                val descarga = gestorImagenes.descargarYGuardarEnCarpetaMazo(nuevaUrlRemota, mazo.IdMazo)
                if (descarga.isSuccess) {
                    val nuevaRutaLocal = descarga.getOrNull()
                    // Si estábamos editando y había una imagen anterior, borramos el archivo anterior
                    if (editando != null && !editando.UrlImg.isNullOrBlank() && editando.UrlImg != nuevaRutaLocal) {
                        gestorImagenes.eliminarArchivoLocal(editando.UrlImg)
                    }
                    rutaFinalParaBD = nuevaRutaLocal
                } else {
                    guardandoTarjeta = false
                    errorFormulario = "No se pudo descargar y guardar la imagen"
                    return@launch
                }
            } else if (!usarImagenEnLadoA && editando != null && !editando.UrlImg.isNullOrBlank()) {
                // Si editó la tarjeta y apagó el interruptor de imagen, borramos el archivo anterior
                gestorImagenes.eliminarArchivoLocal(editando.UrlImg)
                rutaFinalParaBD = null
            }

            if (editando != null) {
                val tarjetaActualizada = editando.copy(
                    LadoA = anversoLimpio,
                    LadoB = reversoLimpio,
                    UrlImg = rutaFinalParaBD
                )
                tarjetaDao.actualizarTarjeta(tarjetaActualizada)
                guardandoTarjeta = false
                tarjetaEnEdicion = null
                mazoSeleccionadoCrear = null
            } else {
                val nuevaTarjeta = Tarjeta(
                    LadoA = anversoLimpio,
                    LadoB = reversoLimpio,
                    UrlImg = rutaFinalParaBD,
                    ProximoRepaso = 0,
                    Intervalo = 0,
                    FactorFacilidad = 2.5f,
                    IdMazo = mazo.IdMazo
                )
                tarjetaDao.insertarTarjeta(nuevaTarjeta)
                guardandoTarjeta = false

                if (mantenerAbierto) {
                    anversoInput = ""
                    reversoInput = ""
                    rutaImagenLocalActual = null
                    urlImagenApiSeleccionada = null
                    usarImagenEnLadoA = false
                    mostrarBuscadorImagenes = false
                } else {
                    mazoSeleccionadoCrear = null
                }
            }
        }
    }

    // 6. ELIMINAR TARJETA Y SU IMAGEN EN img/mazo_{idMazo}/
    fun solicitarEliminarTarjeta(tarjeta: Tarjeta) {
        cerrarSubmenuTarjeta()
        tarjetaAEliminar = tarjeta
    }

    fun cancelarEliminarTarjeta() {
        tarjetaAEliminar = null
    }

    fun confirmarEliminarTarjeta() {
        val tarjeta = tarjetaAEliminar ?: return
        scope.launch {
            gestorImagenes.eliminarArchivoLocal(tarjeta.UrlImg)
            tarjetaDao.eliminarTarjeta(tarjeta)
            tarjetaAEliminar = null
        }
    }

    fun procesarTextoMasivo(textoBruto: String, idMazo: Int): List<Tarjeta> {
        return textoBruto.lines()
            .mapNotNull { linea ->
                val limpia = linea.trim()
                if (limpia.isBlank()) return@mapNotNull null

                // Acepta separadores comunes: " - ", " : ", " = " o tabulador (si copió 2 columnas de Excel/Sheets)
                val partes = when {
                    limpia.contains("\t") -> limpia.split("\t", limit = 2)
                    limpia.contains("-") -> limpia.split("-", limit = 2)
                    limpia.contains(":") -> limpia.split(":", limit = 2)
                    limpia.contains("=") -> limpia.split("=", limit = 2)
                    else -> return@mapNotNull null
                }

                if (partes.size < 2) return@mapNotNull null

                val ladoA = partes[0].trim()
                val ladoB = partes[1].trim()

                if (ladoA.isBlank() || ladoB.isBlank() || ladoA.length > 140 || ladoB.length > 140) {
                    null
                } else {
                    Tarjeta(
                        IdMazo = idMazo,
                        LadoA = ladoA,
                        LadoB = ladoB,
                        Intervalo = 0,
                        FactorFacilidad = 2.5f,
                        ProximoRepaso = System.currentTimeMillis()
                    )
                }
            }
    }

    fun guardarTarjetasImportadas(tarjetas: List<Tarjeta>) {
        if (tarjetas.isEmpty()) return
        scope.launch {
            tarjetas.forEach { tarjeta ->
                tarjetaDao.insertarTarjeta(tarjeta) // O tu método de inserción masiva en TarjetaDao
            }
        }
    }

}