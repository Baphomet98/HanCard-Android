package com.baphomet.aplicacionv2.vista

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private data class PasoTutorial(
    val titulo: String,
    val descripcion: String,
    val consejoRapido: String,
    val icono: ImageVector
)

@Composable
fun VistaTutorial(
    onFinalizarOSaltar: () -> Unit
) {
    val pasos = listOf(
        PasoTutorial(
            titulo = "1. Organiza tus Mazos",
            descripcion = "Crea mazos por tema y define cuántas tarjetas nuevas por día (0-20) quieres aprender y tu total de tarjetas de repaso diario (100-130). Agrega fichas una por una o pega varias de golpe con 'Lista rápida'.",
            consejoRapido = "Toca un mazo para estudiarlo, ver sus tarjetas, editar sus límites o eliminarlo.",
            icono = Icons.Default.Folder
        ),
        PasoTutorial(
            titulo = "2. Estudia y Sube de Nivel",
            descripcion = "Voltea cada tarjeta y califica qué tan fácil fue recordarla. La app calculará automáticamente cuándo volver a repasarla.",
            consejoRapido = "Cada sesión suma experiencia (XP) y mantiene activa tu racha diaria.",
            icono = Icons.Default.School
        ),
        PasoTutorial(
            titulo = "3. Desbloquea Premios",
            descripcion = "Al subir de nivel y mantener tu racha desbloquearás nuevos temas visuales, fondos de tarjeta y estilos de letra.",
            consejoRapido = "Entra a Premios desde el menú para equipar tus recompensas favoritas.",
            icono = Icons.Default.EmojiEvents
        ),
        PasoTutorial(
            titulo = "4. Imprime tus Tarjetas",
            descripcion = "Convierte cualquier mazo en un PDF listo para recortar y doblar (6 fichas por hoja) usando tus tipografías desbloqueadas.",
            consejoRapido = "El PDF se guarda directo en tu carpeta Documentos.",
            icono = Icons.Default.Print
        ),
        PasoTutorial(
            titulo = "5.Recordatorios y Respaldos",
            descripcion = "Programa recordatorios y crea e importa copias de seguridad.",
            consejoRapido = "Puedes editar el recodatorio desde configuración(⚙️) al igual que las opciones de copias de seguridad.",
            icono = Icons.Default.CloudDownload
        ),PasoTutorial(
            titulo = "5. Idiomas y Voz",
            descripcion = "Activa el teclado coreano (한글) y descarga las voces TTS en los ajustes de tu teléfono para escuchar la pronunciación.",
            consejoRapido = "Puedes abrir los ajustes de voz y teclado desde el menú configuración de la aplicación(⚙️) o desde ajustes del sistema.",
            icono = Icons.Default.Language
        )
    )
    val pagerState = rememberPagerState(pageCount = { pasos.size })
    val scope = rememberCoroutineScope()
    val esUltimaPagina = pagerState.currentPage == pasos.lastIndex
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Barra superior con botón Saltar siempre accesible
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Guía rápida",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onFinalizarOSaltar) {
                    Text(
                        text = "Saltar",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Carrusel deslizable de 5 pasos
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { indice ->
                val paso = pasos[indice]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = paso.icono,
                            contentDescription = paso.titulo,
                            modifier = Modifier.size(56.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    Text(
                        text = paso.titulo,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = paso.descripcion,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Tip: ${paso.consejoRapido}",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // Indicadores de página (puntos)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                repeat(pasos.size) { index ->
                    val activo = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .size(if (activo) 11.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (activo) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                }
            }

            // Botones inferiores de navegación
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (pagerState.currentPage > 0) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Anterior")
                    }
                }

                Button(
                    onClick = {
                        if (esUltimaPagina) {
                            onFinalizarOSaltar()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (esUltimaPagina) "¡Empezar!" else "Siguiente")
                }
            }
        }
    }
}