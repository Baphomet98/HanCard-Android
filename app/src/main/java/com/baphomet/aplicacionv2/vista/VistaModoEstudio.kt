package com.baphomet.aplicacionv2.vista

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.baphomet.aplicacionv2.controlador.ControladorEstudio
import com.baphomet.aplicacionv2.controlador.OpcionEvaluacion
import com.baphomet.aplicacionv2.ui.theme.EstilosPremios
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VistaModoEstudio(
    controladorEstudio: ControladorEstudio,
    claveFondoTarjeta: String? = null,
    claveTipografiaTarjeta: String? = null
) {
    val mazo = controladorEstudio.mazoEnEstudio ?: return
    val total = controladorEstudio.listaTarjetasSesion.size
    val actualNum = (controladorEstudio.indiceActual + 1).coerceAtMost(total)
    val tarjeta = controladorEstudio.tarjetaActual

    val fuenteCoreano = EstilosPremios.obtenerTipografiaCoreano(claveTipografiaTarjeta)
    val disenoTarjeta = EstilosPremios.obtenerDisenoTarjeta(
        clave = claveFondoTarjeta,
        fondoDefault = MaterialTheme.colorScheme.surface,
        textoDefault = MaterialTheme.colorScheme.onSurface,
        subtextoDefault = MaterialTheme.colorScheme.onSurfaceVariant,
        bordeDefault = MaterialTheme.colorScheme.outlineVariant
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Detecta si es una pantalla muy pequeña (ej. pantalla externa del Galaxy Z Flip 5)
        val esPantallaCompacta = maxHeight < 450.dp
        val paddingExterno = if (esPantallaCompacta) 8.dp else 16.dp
        val paddingTarjeta = if (esPantallaCompacta) 10.dp else 16.dp
        val alturaBoton = if (esPantallaCompacta) 40.dp else 52.dp

        Scaffold(
            topBar = {
                if (!esPantallaCompacta) {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = mazo.NombreMazo,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (total > 0 && !controladorEstudio.sesionFinalizada) {
                                    Text(
                                        text = "Tarjeta $actualNum de $total",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { controladorEstudio.cerrarModoEstudio() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Salir del estudio"
                                )
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(paddingExterno)
            ) {
                when {
                    controladorEstudio.cargandoSesion -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }

                    total == 0 -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Este mazo aún no tiene tarjetas",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Button(onClick = { controladorEstudio.cerrarModoEstudio() }) {
                                Text("Volver")
                            }
                        }
                    }

                    controladorEstudio.sesionFinalizada -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (esPantallaCompacta) 8.dp else 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(if (esPantallaCompacta) 40.dp else 64.dp)
                            )
                            Text(
                                text = "¡Sesión completada!",
                                style = if (esPantallaCompacta) MaterialTheme.typography.titleMedium
                                else MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Has repasado las $total tarjetas de este mazo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            // TARJETA DE RESUMEN: XP GANADA EN ESTA SESIÓN + RACHA
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(if (esPantallaCompacta) 10.dp else 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "+${controladorEstudio.xpGanadaEnSesion} XP ganados en esta sesión",
                                        style = if (esPantallaCompacta) MaterialTheme.typography.titleSmall
                                        else MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )

                                    if (controladorEstudio.subioDeNivelEnSesion) {
                                        Text(
                                            text = "¡Subiste al Nivel ${controladorEstudio.nivelActualUsuario}!",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    if (controladorEstudio.rachaActualUsuario > 0) {
                                        val textoRacha = if (controladorEstudio.rachaAumentoHoy) {
                                            "🔥 Racha aumentada: ${controladorEstudio.rachaActualUsuario} día(s)"
                                        } else {
                                            "🔥 Racha actual: ${controladorEstudio.rachaActualUsuario} día(s) (vuelve mañana para sumar +1)"
                                        }
                                        Text(
                                            text = textoRacha,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            Button(onClick = { controladorEstudio.cerrarModoEstudio() }) {
                                Text("Regresar al menú")
                            }
                        }
                    }

                    tarjeta != null -> {
                        val estaInvertida = controladorEstudio.tarjetaActualInvertida
                        val mostrarImagenAhora = !tarjeta.UrlImg.isNullOrBlank() &&
                                (!estaInvertida || controladorEstudio.mostrarReverso)

                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Barra superior compacta (incluye botón salir si no hay TopAppBar en Flip cubierta)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (esPantallaCompacta) {
                                    IconButton(
                                        onClick = { controladorEstudio.cerrarModoEstudio() },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Salir",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                LinearProgressIndicator(
                                    progress = { actualNum.toFloat() / total.toFloat() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (esPantallaCompacta) 4.dp else 6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                            }

                            Spacer(modifier = Modifier.height(if (esPantallaCompacta) 6.dp else 12.dp))

                            // TARJETA PRINCIPAL CON DISEÑO EQUIPADO
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.5.dp, disenoTarjeta.colorBorde),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(disenoTarjeta.fondoBrush)
                                        .padding(paddingTarjeta),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    val textoSuperior = if (estaInvertida) tarjeta.LadoB else tarjeta.LadoA
                                    val textoInferior = if (estaInvertida) tarjeta.LadoA else tarjeta.LadoB
                                    val etiquetaSuperior = if (estaInvertida) "ESPAÑOL" else "COREANO"
                                    val etiquetaInferior = if (estaInvertida) "COREANO" else "ESPAÑOL"

                                    // 1. Imagen arriba en modo normal (sin contorno blanco y con altura limitada)
                                    if (!estaInvertida && mostrarImagenAhora) {
                                        AsyncImage(
                                            model = File(tarjeta.UrlImg!!),
                                            contentDescription = "Imagen de apoyo",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = if (esPantallaCompacta) 100.dp else 200.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                        Spacer(modifier = Modifier.height(if (esPantallaCompacta) 12.dp else 24.dp))
                                    }

                                    // 2. Bloque de texto superior (Lado A o Lado B) con mayor espacio vertical
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = if (esPantallaCompacta) 4.dp else 12.dp)
                                    ) {
                                        Text(
                                            text = etiquetaSuperior,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = disenoTarjeta.colorSubtexto,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(if (esPantallaCompacta) 4.dp else 10.dp))

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = textoSuperior,
                                                fontFamily = if (!estaInvertida) fuenteCoreano else FontFamily.Default,
                                                color = disenoTarjeta.colorTexto,
                                                style = if (esPantallaCompacta) MaterialTheme.typography.titleLarge
                                                else MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                            if (!estaInvertida && controladorEstudio.audioHabilitado) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                IconButton(
                                                    onClick = { controladorEstudio.reproducirLadoA() }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                        contentDescription = "Escuchar pronunciación",
                                                        tint = disenoTarjeta.colorTexto
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 3. SEGUNDA CARA AL PRESIONAR "MOSTRAR RESPUESTA"
                                    if (controladorEstudio.mostrarReverso) {
                                        Spacer(modifier = Modifier.height(if (esPantallaCompacta) 10.dp else 20.dp))
                                        HorizontalDivider(color = disenoTarjeta.colorBorde)
                                        Spacer(modifier = Modifier.height(if (esPantallaCompacta) 10.dp else 20.dp))

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(vertical = if (esPantallaCompacta) 4.dp else 12.dp)
                                        ) {
                                            Text(
                                                text = etiquetaInferior,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = disenoTarjeta.colorSubtexto,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(if (esPantallaCompacta) 4.dp else 10.dp))

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = textoInferior,
                                                    fontFamily = if (estaInvertida) fuenteCoreano else FontFamily.Default,
                                                    color = disenoTarjeta.colorTexto,
                                                    style = if (esPantallaCompacta) MaterialTheme.typography.titleMedium
                                                    else MaterialTheme.typography.titleLarge,
                                                    textAlign = TextAlign.Center
                                                )
                                                if (estaInvertida && controladorEstudio.audioHabilitado) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    IconButton(
                                                        onClick = { controladorEstudio.reproducirLadoA() }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                            contentDescription = "Escuchar pronunciación",
                                                            tint = disenoTarjeta.colorTexto
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // 4. Imagen abajo en modo invertido (sin contorno blanco y con altura limitada)
                                        if (estaInvertida && mostrarImagenAhora) {
                                            Spacer(modifier = Modifier.height(if (esPantallaCompacta) 12.dp else 24.dp))
                                            AsyncImage(
                                                model = File(tarjeta.UrlImg!!),
                                                contentDescription = "Imagen de apoyo",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = if (esPantallaCompacta) 100.dp else 200.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(if (esPantallaCompacta) 8.dp else 14.dp))

                            // BOTONES DE ACCIÓN
                            if (!controladorEstudio.mostrarReverso) {
                                Button(
                                    onClick = { controladorEstudio.voltearTarjeta() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(alturaBoton)
                                ) {
                                    Text(
                                        text = "Mostrar respuesta",
                                        style = if (esPantallaCompacta) MaterialTheme.typography.bodyMedium
                                        else MaterialTheme.typography.titleMedium
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { controladorEstudio.responderTarjeta(OpcionEvaluacion.DIFICIL) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFD32F2F),
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(alturaBoton)
                                    ) {
                                        Text("Difícil", fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = { controladorEstudio.responderTarjeta(OpcionEvaluacion.MEDIO) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFF57C00),
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(alturaBoton)
                                    ) {
                                        Text("Medio", fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = { controladorEstudio.responderTarjeta(OpcionEvaluacion.FACIL) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF388E3C),
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(alturaBoton)
                                    ) {
                                        Text("Fácil", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}