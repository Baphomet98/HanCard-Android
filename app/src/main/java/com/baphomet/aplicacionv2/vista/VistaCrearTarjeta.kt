package com.baphomet.aplicacionv2.vista

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.baphomet.aplicacionv2.controlador.ControladorTarjetas
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VistaCrearTarjeta(controladorTarjetas: ControladorTarjetas) {
    val nombreMazo = controladorTarjetas.mazoSeleccionadoCrear?.NombreMazo ?: ""
    val esEdicion = controladorTarjetas.tarjetaEnEdicion != null
    val tituloBarra = if (esEdicion) "Editar tarjeta" else "Nueva tarjeta ($nombreMazo)"

    // DIÁLOGO DE BÚSQUEDA DE IMÁGENES EN PIXABAY
    if (controladorTarjetas.mostrarBuscadorImagenes) {
        AlertDialog(
            onDismissRequest = { controladorTarjetas.cerrarBuscadorImagenes() },
            title = {
                Text("Buscar imagen (Pixabay)", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = controladorTarjetas.queryBusquedaImagen,
                        onValueChange = { controladorTarjetas.onQueryBusquedaImagenChange(it) },
                        label = { Text("Término de búsqueda") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = { controladorTarjetas.ejecutarBusquedaImagenes() }) {
                                Icon(Icons.Default.Search, contentDescription = "Buscar")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (controladorTarjetas.buscandoImagenes) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else if (controladorTarjetas.errorBusquedaImagen != null) {
                        Text(
                            text = controladorTarjetas.errorBusquedaImagen!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                        ) {
                            items(
                                items = controladorTarjetas.resultadosImagenes,
                                key = { it.id }
                            ) { item ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp)
                                        .clickable {
                                            controladorTarjetas.seleccionarImagenDeResultados(item)
                                        }
                                ) {
                                    AsyncImage(
                                        model = item.urlMiniatura,
                                        contentDescription = "Imagen de ${item.autor}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { controladorTarjetas.cerrarBuscadorImagenes() }) {
                    Text("Cerrar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tituloBarra, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { controladorTarjetas.cerrarCrearTarjeta() }) {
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
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = controladorTarjetas.anversoInput,
                onValueChange = { controladorTarjetas.onAnversoChange(it) },
                label = { Text("Lado A: Palabra o frase en coreano (한글)") },
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Desliza la barra espaciadora o toca 🌐 para cambiar a coreano",
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "${controladorTarjetas.anversoInput.length} / 140",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(hintLocales = LocaleList("ko-KR")),
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            OutlinedTextField(
                value = controladorTarjetas.reversoInput,
                onValueChange = { controladorTarjetas.onReversoChange(it) },
                label = { Text("Lado B: Término o significado en español") },
                supportingText = { Text("${controladorTarjetas.reversoInput.length} / 140") },
                keyboardOptions = KeyboardOptions(hintLocales = LocaleList("es-MX")),
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Agregar imagen de apoyo",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Se guarda comprimida en img/mazo_${controladorTarjetas.mazoSeleccionadoCrear?.IdMazo ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = controladorTarjetas.usarImagenEnLadoA,
                    onCheckedChange = { controladorTarjetas.onToggleUsarImagen(it) }
                )
            }

            if (controladorTarjetas.usarImagenEnLadoA) {
                // Muestra la nueva imagen seleccionada o la imagen local ya guardada al editar
                val modeloImagenPreview: Any? = when {
                    !controladorTarjetas.urlImagenApiSeleccionada.isNullOrBlank() ->
                        controladorTarjetas.urlImagenApiSeleccionada
                    !controladorTarjetas.rutaImagenLocalActual.isNullOrBlank() ->
                        File(controladorTarjetas.rutaImagenLocalActual!!)
                    else -> null
                }

                if (modeloImagenPreview != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                    ) {
                        AsyncImage(
                            model = modeloImagenPreview,
                            contentDescription = "Imagen de la tarjeta",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                }

                OutlinedButton(
                    onClick = { controladorTarjetas.abrirBuscadorImagenes() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (modeloImagenPreview != null) "Cambiar imagen"
                        else "Buscar imagen"
                    )
                }
            }

            if (controladorTarjetas.errorFormulario != null) {
                Text(
                    text = controladorTarjetas.errorFormulario!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!esEdicion) {
                    OutlinedButton(
                        onClick = { controladorTarjetas.guardarTarjeta(mantenerAbierto = true) },
                        enabled = !controladorTarjetas.guardandoTarjeta,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Guardar y otra")
                    }
                }

                Button(
                    onClick = { controladorTarjetas.guardarTarjeta(mantenerAbierto = false) },
                    enabled = !controladorTarjetas.guardandoTarjeta,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (controladorTarjetas.guardandoTarjeta) "Guardando..." else "Guardar")
                }
            }
        }
    }
}