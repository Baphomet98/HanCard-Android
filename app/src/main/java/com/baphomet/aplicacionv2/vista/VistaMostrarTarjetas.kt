package com.baphomet.aplicacionv2.vista

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.baphomet.aplicacionv2.controlador.ControladorTarjetas
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VistaMostrarTarjetas(controladorTarjetas: ControladorTarjetas) {
    val mazo = controladorTarjetas.mazoSeleccionadoLista ?: return
    val tarjetas by controladorTarjetas.obtenerTarjetasDeMazoActivo().collectAsState(initial = emptyList())

    // Diálogo de confirmación para eliminar tarjeta
    controladorTarjetas.tarjetaAEliminar?.let { tarjetaBorrar ->
        AlertDialog(
            onDismissRequest = { controladorTarjetas.cancelarEliminarTarjeta() },
            title = { Text("Eliminar tarjeta", fontWeight = FontWeight.Bold) },
            text = {
                Text("¿Seguro que deseas eliminar la tarjeta \"${tarjetaBorrar.LadoA}\"?")
            },
            confirmButton = {
                Button(
                    onClick = { controladorTarjetas.confirmarEliminarTarjeta() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { controladorTarjetas.cancelarEliminarTarjeta() }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(mazo.NombreMazo, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${tarjetas.size} tarjetas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { controladorTarjetas.cerrarMostrarTarjetas() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { controladorTarjetas.abrirCrearTarjeta(mazo) },
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Agregar tarjeta",
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            if (tarjetas.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Este mazo aún no tiene tarjetas.\nPresiona + para agregar una.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(
                        items = tarjetas,
                        key = { _, tarjeta -> tarjeta.IdTarjeta }
                    ) { index, tarjeta ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        controladorTarjetas.abrirSubmenuTarjeta(tarjeta.IdTarjeta)
                                    }
                                    .padding(horizontal = 20.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = tarjeta.LadoA,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = tarjeta.LadoB,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (!tarjeta.UrlImg.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.width(12.dp))
                                    AsyncImage(
                                        model = File(tarjeta.UrlImg),
                                        contentDescription = "Miniatura",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                }
                            }

                            // SUBMENÚ AL PRESIONAR UNA TARJETA
                            DropdownMenu(
                                expanded = controladorTarjetas.idTarjetaMenuAbierto == tarjeta.IdTarjeta,
                                onDismissRequest = { controladorTarjetas.cerrarSubmenuTarjeta() }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Editar tarjeta") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Edit, contentDescription = null)
                                    },
                                    onClick = {
                                        controladorTarjetas.abrirEditarTarjeta(tarjeta)
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Eliminar tarjeta",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        controladorTarjetas.solicitarEliminarTarjeta(tarjeta)
                                    }
                                )
                            }
                        }

                        if (index < tarjetas.lastIndex) {
                            HorizontalDivider(thickness = 1.dp)
                        }
                    }
                }
            }
        }
    }
}