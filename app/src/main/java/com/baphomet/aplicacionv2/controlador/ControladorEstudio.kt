package com.baphomet.aplicacionv2.controlador

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.baphomet.aplicacionv2.model.Mazos
import com.baphomet.aplicacionv2.model.Tarjeta
import com.baphomet.aplicacionv2.model.TarjetaDao
import com.baphomet.aplicacionv2.model.UsuarioDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import java.util.Calendar

enum class OpcionEvaluacion(val calidadSM2: Int, val factorQ: Float) {
    DIFICIL(calidadSM2 = 2, factorQ = 0.2f),
    MEDIO(calidadSM2 = 4, factorQ = 0.6f),   // "Normal" en el diagrama
    FACIL(calidadSM2 = 5, factorQ = 1.0f)
}

data class ResultadoExperiencia(
    val experienciaObtenida: Int,
    val nivelesSubidos: Int,
    val nivelFinal: Int,
    val experienciaRestanteNivel: Int
)

class ControladorEstudio(
    private val context: Context,
    private val tarjetaDao: TarjetaDao,
    private val usuarioDao: UsuarioDao
) {
    companion object {
        const val NIVEL_MAXIMO = 50
        const val XP_PARA_SUBIR_NIVEL = 100 // Denominador para el 100% de barra de nivel
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val MILIS_POR_DIA = 86_400_000L
    var onSesionFinalizada: (() -> Unit)? = null

    // --- PANEL PREVIO: PREGUNTAR SI USAR AUDIO TTS ---
    var mazoPendienteConfiguracion by mutableStateOf<Mazos?>(null)
        private set

    // --- ESTADOS DE LA SESIÓN DE ESTUDIO ACTIVA ---
    var mazoEnEstudio by mutableStateOf<Mazos?>(null)
        private set

    var audioHabilitado by mutableStateOf(false)
        private set

    var listaTarjetasSesion by mutableStateOf<List<Tarjeta>>(emptyList())
        private set

    var indiceActual by mutableIntStateOf(0)
        private set

    var mostrarReverso by mutableStateOf(false)
        private set

    var sesionFinalizada by mutableStateOf(false)
        private set

    var cargandoSesion by mutableStateOf(false)
        private set

    // --- ESTADOS DE GAMIFICACIÓN EN SESIÓN ---
    var xpGanadaEnSesion by mutableIntStateOf(0)
        private set

    var nivelActualUsuario by mutableIntStateOf(1)
        private set

    var nivelesSubidosEnSesion by mutableIntStateOf(0)
        private set

    var subioDeNivelEnSesion by mutableStateOf(false)
        private set
    var rachaActualUsuario by mutableIntStateOf(0)
        private set

    var rachaAumentoHoy by mutableStateOf(false)
        private set

    // Estado RF15: Inversión automática de caras (activada por defecto)
    var inversionAutomaticaActiva by mutableStateOf(true)
        private set

    // Indica si la tarjeta actual se muestra invertida (Reverso -> Anverso)
    var tarjetaActualInvertida by mutableStateOf(false)
        private set

    fun alternarInversionAutomatica(activa: Boolean) {
        inversionAutomaticaActiva = activa
        // Si el usuario la desactiva en medio de la sesión, restaura la cara normal de inmediato
        if (!activa) {
            tarjetaActualInvertida = false
        } else {
            sortearOrientacionTarjetaActual()
        }
    }

    private fun sortearOrientacionTarjetaActual() {
        tarjetaActualInvertida = if (inversionAutomaticaActiva) {
            kotlin.random.Random.nextBoolean()
        } else {
            false
        }
    }
    // --- MOTOR TTS COREANO ---
    private var tts: TextToSpeech? = null
    private var ttsListo by mutableStateOf(false)

    val tarjetaActual: Tarjeta?
        get() = listaTarjetasSesion.getOrNull(indiceActual)

    // 1. Abrir panel previo antes de entrar al estudio
    fun solicitarInicioEstudio(mazo: Mazos) {
        mazoPendienteConfiguracion = mazo
    }

    fun cancelarConfiguracionEstudio() {
        mazoPendienteConfiguracion = null
    }

    // 2. Confirmar opción de audio y cargar tarjetas pendientes (repasos + nuevas del día)
    fun iniciarSesionEstudio(
        conAudio: Boolean,
        conInversionAutomatica: Boolean = true
    ) {
        val mazo = mazoPendienteConfiguracion ?: return
        mazoPendienteConfiguracion = null
        audioHabilitado = conAudio
        inversionAutomaticaActiva = conInversionAutomatica
        cargandoSesion = true
        indiceActual = 0
        mostrarReverso = false
        sesionFinalizada = false
        xpGanadaEnSesion = 0
        nivelesSubidosEnSesion = 0
        subioDeNivelEnSesion = false
        rachaAumentoHoy = false

        if (conAudio) {
            inicializarTts()
        }

        scope.launch {
            val ahora = System.currentTimeMillis()
            val todasDelMazo = tarjetaDao.obtenerTarjetasPorMazoFlow(mazo.IdMazo).first()

            val nuevas = todasDelMazo
                .filter { it.Intervalo == 0 }
                .take(mazo.LimiteNuevas)

            val repasosPendientes = todasDelMazo
                .filter { it.Intervalo > 0 && it.ProximoRepaso <= ahora }
                .sortedBy { it.ProximoRepaso }
                .take(mazo.LimiteRepasos)

            val colaFinal = repasosPendientes + nuevas

            withContext(Dispatchers.Main) {
                listaTarjetasSesion = colaFinal
                mazoEnEstudio = mazo
                cargandoSesion = false
                if (colaFinal.isEmpty()) {
                    sesionFinalizada = true
                } else {
                    sortearOrientacionTarjetaActual()
                }
            }
        }
    }

    private fun inicializarTts() {
        if (tts != null) return
        val motorGoogle = "com.google.android.tts"

        tts = TextToSpeech(context.applicationContext, { status ->
            if (status == TextToSpeech.SUCCESS) {
                configurarIdiomaCoreano()
            } else {
                // Fallback: si el dispositivo no tiene Google TTS, usa el predeterminado del sistema
                tts = TextToSpeech(context.applicationContext) { fallbackStatus ->
                    if (fallbackStatus == TextToSpeech.SUCCESS) {
                        configurarIdiomaCoreano()
                    }
                }
            }
        }, motorGoogle)
    }

    private fun configurarIdiomaCoreano() {
        val res = tts?.setLanguage(Locale.KOREAN)
        ttsListo = res != TextToSpeech.LANG_MISSING_DATA &&
                res != TextToSpeech.LANG_NOT_SUPPORTED
    }

    // 3. Reproducir Lado A en coreano (solo si el usuario activó la bocina)
    fun reproducirLadoA(velocidad: Float = 1f) {
        if (!audioHabilitado || !ttsListo) return
        val textoCoreano = tarjetaActual?.LadoA ?: return
        tts?.setSpeechRate(velocidad)
        tts?.speak(textoCoreano, TextToSpeech.QUEUE_FLUSH, null, "estudio_lado_a")
    }
    // 4. Voltear tarjeta (mostrar Lado B y las 3 opciones)
    fun voltearTarjeta() {
        mostrarReverso = true
    }

    // 5. Evaluar con una de las 3 opciones (Difícil / Medio / Fácil) y avanzar
    // 5. Evaluar con una de las 3 opciones (Difícil / Medio / Fácil) y avanzar
    fun responderTarjeta(opcion: OpcionEvaluacion) {
        val tarjeta = tarjetaActual ?: return
        val esUltimaTarjeta = (indiceActual + 1 >= listaTarjetasSesion.size)

        val tarjetaActualizada = calcularSuperMemo2(tarjeta, opcion)
        val xpObtenida = calcularExperienciaObtenida(opcion)
        xpGanadaEnSesion += xpObtenida

        scope.launch {
            tarjetaDao.actualizarTarjeta(tarjetaActualizada)
            val resultadoXp = procesarExperienciaYNivelUsuario(
                xpObtenida = xpObtenida,
                sesionCompletadaHoy = esUltimaTarjeta
            )
            withContext(Dispatchers.Main) {
                if (resultadoXp != null) {
                    nivelActualUsuario = resultadoXp.nivelFinal
                    if (resultadoXp.nivelesSubidos > 0) {
                        nivelesSubidosEnSesion += resultadoXp.nivelesSubidos
                        subioDeNivelEnSesion = true
                    }
                }
                if (esUltimaTarjeta) {
                    sesionFinalizada = true
                    onSesionFinalizada?.invoke()
                    sortearOrientacionTarjetaActual()
                }
            }
        }

        if (!esUltimaTarjeta) {
            indiceActual += 1
            mostrarReverso = false
        }
    }

    // 6. Salir del Modo Estudio y liberar TTS
    fun cerrarModoEstudio() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ttsListo = false
        mazoEnEstudio = null
        listaTarjetasSesion = emptyList()
        indiceActual = 0
        mostrarReverso = false
        sesionFinalizada = false
    }

    // --- ALGORITMO SUPERMEMO-2 ADAPTADO A 3 NIVELES ---
    // Cambia a false para usar los intervalos clásicos largos de SM-2 (1 -> 6 -> I*EF)
    private val modoIntensivoUnaSemana = true

    private fun calcularSuperMemo2(tarjeta: Tarjeta, opcion: OpcionEvaluacion): Tarjeta {
        val q = opcion.calidadSM2
        val efAnterior = tarjeta.FactorFacilidad
        val intervaloAnterior = tarjeta.Intervalo

        val deltaEf = 0.1f - (5 - q) * (0.08f + (5 - q) * 0.02f)
        val efSinRedondear = max(1.3f, efAnterior + deltaEf)
        val nuevoEf = (efSinRedondear * 100f).roundToInt() / 100f


        val nuevoIntervalo: Int = if (q < 3) {
            1
        } else if (modoIntensivoUnaSemana) {
            // Progresión ajustada para estudio/validación de 1 semana (máx. 4 días)
            when (intervaloAnterior) {
                0 -> if (opcion == OpcionEvaluacion.FACIL) 2 else 1
                1 -> if (opcion == OpcionEvaluacion.FACIL) 3 else 2
                else -> (intervaloAnterior * (nuevoEf * 0.65f))
                    .roundToInt()
                    .coerceIn(2, 4)
            }
        } else {
            // Progresión clásica de SuperMemo-2 por defecto
            when (intervaloAnterior) {
                0 -> if (opcion == OpcionEvaluacion.FACIL) 3 else 1
                1 -> 6
                else -> (intervaloAnterior * nuevoEf).roundToInt().coerceAtLeast(1)
            }
        }

        val nuevoProximoRepaso = calcularInicioDelDiaEnDias(nuevoIntervalo)

        return tarjeta.copy(
            Intervalo = nuevoIntervalo,
            FactorFacilidad = nuevoEf,
            ProximoRepaso = nuevoProximoRepaso
        )
    }
    // Devuelve el timestamp en milisegundos de las 00:00:00.000 AM dentro de [dias] días
    private fun calcularInicioDelDiaEnDias(dias: Int): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, dias)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    // --- BLOQUE 1 DEL DIAGRAMA: Recibir factor q y multiplicar por 10 ---
    private fun calcularExperienciaObtenida(opcion: OpcionEvaluacion): Int {
        // Fácil: 1.0 * 10 = 10 | Normal: 0.6 * 10 = 6 | Difícil: 0.2 * 10 = 2
        return (opcion.factorQ * 10f).roundToInt()
    }

    // --- BLOQUE 2 DEL DIAGRAMA: Ponderación (%), subida de nivel (máx. 50) y reinicio de conteo ---
    // --- BLOQUE 2 DEL DIAGRAMA: Ponderación (%), subida de nivel (máx. 50), reinicio y racha diaria ---
    private suspend fun procesarExperienciaYNivelUsuario(
        xpObtenida: Int,
        sesionCompletadaHoy: Boolean
    ): ResultadoExperiencia? {
        val usuario = usuarioDao.obtenerUsuario() ?: return null

        var nivelActual = usuario.Nivel.coerceIn(1, NIVEL_MAXIMO)
        var xpAcumulada = usuario.ExperienciaObtenida + xpObtenida
        var nivelesSubidos = 0

        // Experiencia ponderada = (xp total / umbral de nivel) * 100
        var porcentajeNivel = (xpAcumulada.toFloat() / XP_PARA_SUBIR_NIVEL.toFloat()) * 100f

        // Mientras alcance/supere el 100% y no haya llegado al nivel máximo (50)
        while (porcentajeNivel >= 100f && nivelActual < NIVEL_MAXIMO) {
            nivelActual += 1
            nivelesSubidos += 1
            xpAcumulada -= XP_PARA_SUBIR_NIVEL
            porcentajeNivel = (xpAcumulada.toFloat() / XP_PARA_SUBIR_NIVEL.toFloat()) * 100f
        }

        // Si ya está en Nivel 50, topamos la barra en 100 XP (100%)
        if (nivelActual >= NIVEL_MAXIMO) {
            nivelActual = NIVEL_MAXIMO
            xpAcumulada = xpAcumulada.coerceAtMost(XP_PARA_SUBIR_NIVEL)
        }

        // --- CÁLCULO DE RACHA DIARIA (SOLO AL TERMINAR LA PRIMERA SESIÓN DEL DÍA) ---
        var nuevaRacha = usuario.Racha
        var nuevoUltimoDiaRacha = usuario.UltimodiaRacha
        var incrementoRachaHoy = false

        if (sesionCompletadaHoy) {
            val inicioHoy = calcularInicioDelDiaEnDias(0)
            val inicioAyer = calcularInicioDelDiaEnDias(-1)

            when {
                usuario.UltimodiaRacha == inicioHoy -> {
                    // Ya completó una sesión hoy en este u otro mazo; la racha no sube hasta mañana
                }
                usuario.UltimodiaRacha == inicioAyer -> {
                    nuevaRacha += 1
                    nuevoUltimoDiaRacha = inicioHoy
                    incrementoRachaHoy = true
                }
                else -> {
                    // Primer estudio o racha perdida por pasar más de un día: inicia en 1
                    nuevaRacha = 1
                    nuevoUltimoDiaRacha = inicioHoy
                    incrementoRachaHoy = true
                }
            }
        }

        usuarioDao.actualizarUsuario(
            usuario.copy(
                ExperienciaObtenida = xpAcumulada,
                Nivel = nivelActual,
                Racha = nuevaRacha,
                UltimodiaRacha = nuevoUltimoDiaRacha
            )
        )

        withContext(Dispatchers.Main) {
            rachaActualUsuario = nuevaRacha
            if (incrementoRachaHoy) {
                rachaAumentoHoy = true
            }
        }

        return ResultadoExperiencia(
            experienciaObtenida = xpObtenida,
            nivelesSubidos = nivelesSubidos,
            nivelFinal = nivelActual,
            experienciaRestanteNivel = xpAcumulada
        )
    }
}