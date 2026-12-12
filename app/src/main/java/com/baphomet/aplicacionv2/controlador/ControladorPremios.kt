package com.baphomet.aplicacionv2.controlador

import com.baphomet.aplicacionv2.model.PremioDao
import com.baphomet.aplicacionv2.model.Premios
import com.baphomet.aplicacionv2.model.Usuario
import com.baphomet.aplicacionv2.model.UsuarioDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ControladorPremios(
    private val premioDao: PremioDao,
    private val usuarioDao: UsuarioDao,
    private val scope: CoroutineScope
) {
    fun observarPremios(idUsuario: Int): Flow<List<Premios>> {
        return premioDao.obtenerPremiosUsuario(idUsuario)
    }

    fun inicializarYEvaluarPremios(usuario: Usuario) {
        if (usuario.IdUsuario == 0) return

        scope.launch(Dispatchers.IO) {
            if (premioDao.contarPremiosUsuario(usuario.IdUsuario) == 0) {
                premioDao.insertarTodos(crearCatalogoInicial(usuario.IdUsuario))
            }

            val listaActual = premioDao.obtenerPremiosUsuario(usuario.IdUsuario).first()
            var xpBonoTotal = 0

            listaActual.forEach { premio ->
                if (!premio.PremioDesbloqueado && cumpleCondicion(premio.ClaveRecurso, usuario)) {
                    premioDao.actualizar(premio.copy(PremioDesbloqueado = true))
                    xpBonoTotal += premio.ExperienciaObtenida
                }
            }

            if (xpBonoTotal > 0) {
                val sumaXp = usuario.ExperienciaObtenida + xpBonoTotal
                val nivelesGanados = sumaXp / 100
                val xpRestante = sumaXp % 100

                usuarioDao.actualizarUsuario(
                    usuario.copy(
                        ExperienciaObtenida = xpRestante,
                        Nivel = usuario.Nivel + nivelesGanados
                    )
                )
            }
        }
    }

    fun alPresionarPremio(premio: Premios) {
        if (!premio.PremioDesbloqueado) return
        scope.launch(Dispatchers.IO) {
            premioDao.alternarEquipamiento(premio)
        }
    }

    private fun cumpleCondicion(claveRecurso: String, usuario: Usuario): Boolean {
        return when (claveRecurso) {
            "FONT_DO_HYEON" -> usuario.Nivel >= 5
            "CARD_HANJI_CREMA" -> usuario.Nivel >= 10
            "FONT_HI_MELODY" -> usuario.Nivel >= 15
            "CARD_BRISA_JEJU" -> usuario.Nivel >= 20
            "APP_JADE" -> usuario.Nivel >= 25
            "FONT_NANUM_BRUSH" -> usuario.Nivel >= 30
            "APP_SAKURA" -> usuario.Nivel >= 35
            "FONT_EAST_SEA_DOKDO" -> usuario.Nivel >= 40
            "CARD_NOCHE_HANOK" -> usuario.Nivel >= 45
            "FONT_NANUM_PEN" -> usuario.Nivel >= 50
            else -> false
        }
    }

    private fun crearCatalogoInicial(idUsuario: Int): List<Premios> = listOf(
        Premios(
            Nombre = "Fuente Do Hyeon",
            Descripcion = "Nivel 5: Tipografía geométrica moderna para las palabras en coreano.",
            ExperienciaObtenida = 50,
            UrlIcono = "nivel_5",
            Categoria = Premios.CAT_TIPOGRAFIA_TARJETA,
            ClaveRecurso = "FONT_DO_HYEON",
            IdUsuario = idUsuario
        ),
        Premios(
            Nombre = "Tarjeta Papel Hanji",
            Descripcion = "Nivel 10: Fondo degradado crema tradicional para tus tarjetas de estudio.",
            ExperienciaObtenida = 75,
            UrlIcono = "nivel_10",
            Categoria = Premios.CAT_FONDO_TARJETA,
            ClaveRecurso = "CARD_HANJI_CREMA",
            IdUsuario = idUsuario
        ),
        Premios(
            Nombre = "Fuente Hi Melody",
            Descripcion = "Nivel 15: Tipografía manuscrita amigable para practicar lectura en Hangul.",
            ExperienciaObtenida = 100,
            UrlIcono = "nivel_15",
            Categoria = Premios.CAT_TIPOGRAFIA_TARJETA,
            ClaveRecurso = "FONT_HI_MELODY",
            IdUsuario = idUsuario
        ),
        Premios(
            Nombre = "Tarjeta Brisa de Jeju",
            Descripcion = "Nivel 20: Fondo degradado azul hielo sereno para sesiones largas.",
            ExperienciaObtenida = 125,
            UrlIcono = "nivel_20",
            Categoria = Premios.CAT_FONDO_TARJETA,
            ClaveRecurso = "CARD_BRISA_JEJU",
            IdUsuario = idUsuario
        ),
        Premios(
            Nombre = "Tema Jade Dinastía",
            Descripcion = "Nivel 25: Paleta global verde jade imperial para toda la aplicación.",
            ExperienciaObtenida = 150,
            UrlIcono = "nivel_25",
            Categoria = Premios.CAT_TEMA_APP,
            ClaveRecurso = "APP_JADE",
            IdUsuario = idUsuario
        ),
        Premios(
            Nombre = "Fuente Nanum Brush",
            Descripcion = "Nivel 30: Caligrafía tradicional coreana con trazo de pincel.",
            ExperienciaObtenida = 175,
            UrlIcono = "nivel_30",
            Categoria = Premios.CAT_TIPOGRAFIA_TARJETA,
            ClaveRecurso = "FONT_NANUM_BRUSH",
            IdUsuario = idUsuario
        ),
        Premios(
            Nombre = "Tema Flor de Cerezo",
            Descripcion = "Nivel 35: Paleta suave en tonos rosa cerezo para toda la aplicación.",
            ExperienciaObtenida = 200,
            UrlIcono = "nivel_35",
            Categoria = Premios.CAT_TEMA_APP,
            ClaveRecurso = "APP_SAKURA",
            IdUsuario = idUsuario
        ),
        Premios(
            Nombre = "Fuente East Sea Dokdo",
            Descripcion = "Nivel 40: Tipografía artística expresiva de pincel grueso.",
            ExperienciaObtenida = 225,
            UrlIcono = "nivel_40",
            Categoria = Premios.CAT_TIPOGRAFIA_TARJETA,
            ClaveRecurso = "FONT_EAST_SEA_DOKDO",
            IdUsuario = idUsuario
        ),
        Premios(
            Nombre = "Tarjeta Noche en Hanok",
            Descripcion = "Nivel 45: Diseño oscuro pizarra con borde dorado de alto contraste.",
            ExperienciaObtenida = 250,
            UrlIcono = "nivel_45",
            Categoria = Premios.CAT_FONDO_TARJETA,
            ClaveRecurso = "CARD_NOCHE_HANOK",
            IdUsuario = idUsuario
        ),
        Premios(
            Nombre = "Fuente Nanum Pen Script",
            Descripcion = "Nivel 50: Recompensa maestra de escritura cotidiana con pluma.",
            ExperienciaObtenida = 300,
            UrlIcono = "nivel_50",
            Categoria = Premios.CAT_TIPOGRAFIA_TARJETA,
            ClaveRecurso = "FONT_NANUM_PEN",
            IdUsuario = idUsuario
        )
    )
}