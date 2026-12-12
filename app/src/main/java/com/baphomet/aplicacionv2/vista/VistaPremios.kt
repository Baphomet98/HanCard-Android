package com.baphomet.aplicacionv2.vista

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.baphomet.aplicacionv2.controlador.ControladorPremios
import com.baphomet.aplicacionv2.model.Premios
import com.baphomet.aplicacionv2.ui.theme.EstilosPremios

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VistaPremios(
    idUsuario: Int,
    nivelUsuario: Int,
    xpUsuario: Int,
    controladorPremios: ControladorPremios,
    onVolver: () -> Unit
) {
    val premios by remember(idUsuario) {
        controladorPremios.observarPremios(idUsuario)
    }.collectAsState(initial = emptyList())

    // Cálculo del progreso de XP dentro del nivel actual (100 XP por nivel)
    val xpEnNivelActual = xpUsuario.coerceIn(0, 99)
    val progresoBarra = (xpEnNivelActual / 100f).coerceIn(0f, 1f)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Premios",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Nivel: $nivelUsuario",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp)
        ) {
            // --- SECCIÓN SUPERIOR: XP TOTAL OBTENIDA + BARRA ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Progreso al Nivel ${nivelUsuario + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$xpEnNivelActual / 100 XP",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LinearProgressIndicator(
                    progress = { progresoBarra },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // --- CUADRÍCULA DE 2 COLUMNAS (5 FILAS x 2 COLUMNAS = 10 PREMIOS) ---
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(premios, key = { it.IdPremio }) { premio ->
                    TarjetaPremioCuadricula(
                        premio = premio,
                        onClick = { controladorPremios.alPresionarPremio(premio) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaPremioCuadricula(
    premio: Premios,
    onClick: () -> Unit
) {
    val desbloqueado = premio.PremioDesbloqueado
    val equipado = premio.Equipado

    val bordeColor = when {
        equipado -> MaterialTheme.colorScheme.primary
        desbloqueado -> MaterialTheme.colorScheme.outlineVariant
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (equipado) 2.5.dp else 1.dp, bordeColor),
        color = if (desbloqueado) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(215.dp)
            .clickable(enabled = desbloqueado, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. NOMBRE (Arriba)
            Text(
                text = premio.Nombre,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = if (desbloqueado) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            // 2. ICONO / MUESTRA VISUAL AMPLIADA (Centro)
            Box(contentAlignment = Alignment.Center) {
                VistaPreviaPremio(premio = premio)

                if (!desbloqueado) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Bloqueado",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (equipado) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-4).dp)
                            .size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Equipado",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // 3. DESCRIPCIÓN (Abajo)
            Text(
                text = premio.Descripcion,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun VistaPreviaPremio(premio: Premios) {
    when (premio.Categoria) {
        Premios.CAT_TIPOGRAFIA_TARJETA -> {
            val fuente = EstilosPremios.obtenerTipografiaCoreano(premio.ClaveRecurso)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .width(105.dp)
                    .height(74.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "한글",
                        fontFamily = fuente,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
        Premios.CAT_FONDO_TARJETA -> {
            val diseno = EstilosPremios.obtenerDisenoTarjeta(
                clave = premio.ClaveRecurso,
                fondoDefault = MaterialTheme.colorScheme.surface,
                textoDefault = MaterialTheme.colorScheme.onSurface,
                subtextoDefault = MaterialTheme.colorScheme.onSurfaceVariant,
                bordeDefault = MaterialTheme.colorScheme.outlineVariant
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, diseno.colorBorde),
                color = Color.Transparent,
                modifier = Modifier
                    .width(105.dp)
                    .height(74.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(diseno.fondoBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "가나다",
                        style = MaterialTheme.typography.titleMedium,
                        color = diseno.colorTexto,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Premios.CAT_TEMA_APP -> {
            val esquema = when (premio.ClaveRecurso) {
                "APP_JADE" -> EstilosPremios.EsquemaJadeDinastia
                "APP_SAKURA" -> EstilosPremios.EsquemaFlorCerezo
                else -> MaterialTheme.colorScheme
            }
            // Muestra doble: círculo grande del color primario + anillo/fondo del color de pantalla
            Surface(
                shape = CircleShape,
                color = esquema.background,
                border = BorderStroke(2.dp, esquema.primary),
                modifier = Modifier.size(76.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(esquema.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "App",
                            style = MaterialTheme.typography.titleSmall,
                            color = esquema.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}