package com.baphomet.aplicacionv2.vista

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.baphomet.aplicacionv2.controlador.AsistenteIdiomasSistema
import com.baphomet.aplicacionv2.controlador.ControladorMazos
import com.baphomet.aplicacionv2.controlador.ControladorUsuario
import com.baphomet.aplicacionv2.model.Mazos
import com.baphomet.aplicacionv2.controlador.ControladorTarjetas
import com.baphomet.aplicacionv2.controlador.ControladorEstudio
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Print
import android.widget.Toast
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistAdd


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VistaMenuPrincipal(
    controladorUsuario: ControladorUsuario,
    controladorMazos: ControladorMazos,
    controladorEstudio: ControladorEstudio,
    controladorTarjetas: ControladorTarjetas,
    onIrAPremios: () -> Unit = {},
    onCrearCopiaSeguridad: () -> Unit = {},
    onImportarCopiaSeguridad: () -> Unit = {},
    onIniciarModoEstudio: (Mazos) -> Unit = {},
    onCrearTarjeta: (Mazos) -> Unit = {},
    onMostrarTarjetas: (Mazos) -> Unit = {} ,
    onEditarRecordatorio: () -> Unit,
    onImprimirMazo: (Mazos) -> Unit = {}
) {
    val context = LocalContext.current
    val asistenteIdiomas = remember { AsistenteIdiomasSistema(context) }
    var mostrarDialogoIdiomas by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        controladorUsuario.validarExistenciaUsuario()
        withContext(Dispatchers.IO) {
            controladorUsuario.verificarVigenciaRachaAlAbrir()
        }
        asistenteIdiomas.verificarPaquetesTTS { faltaKo, faltaEs ->
            if (faltaKo || faltaEs) {
                mostrarDialogoIdiomas = true
            }
        }
    }

    val usuario by controladorUsuario.usuarioActual.collectAsState(initial = null)
    val mazos by controladorMazos.listaMazos.collectAsState(initial = emptyList())

    var mazoParaListaRapida by remember { mutableStateOf<Mazos?>(null) }
    var textoLista by remember { mutableStateOf("") }
    // 1. Diálogo de registro inicial de usuario
    if (controladorUsuario.mostrarDialogoRegistro) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("¡Bienvenido!", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Para comenzar, ingresa tu nombre de usuario:")
                    OutlinedTextField(
                        value = controladorUsuario.nombreIngresado,
                        onValueChange = { controladorUsuario.onNombreChange(it) },
                        label = { Text("Nombre") },
                        singleLine = true,
                        isError = controladorUsuario.errorNombre != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (controladorUsuario.errorNombre != null) {
                        Text(
                            text = controladorUsuario.errorNombre!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { controladorUsuario.guardarNuevoUsuario() }) {
                    Text("Guardar")
                }
            }
        )
    }

    // 2. Diálogo para editar el nombre de usuario
    if (controladorUsuario.mostrarDialogoEditarNombre) {
        AlertDialog(
            onDismissRequest = { controladorUsuario.cerrarDialogoEditarNombre() },
            title = { Text("Editar nombre", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ingresa tu nuevo nombre de usuario:")
                    OutlinedTextField(
                        value = controladorUsuario.nombreEditado,
                        onValueChange = { controladorUsuario.onNombreEditadoChange(it) },
                        label = { Text("Nombre de usuario") },
                        singleLine = true,
                        isError = controladorUsuario.errorNombreEditado != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (controladorUsuario.errorNombreEditado != null) {
                        Text(
                            text = controladorUsuario.errorNombreEditado!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { controladorUsuario.guardarNombreEditado() }) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { controladorUsuario.cerrarDialogoEditarNombre() }) {
                    Text("Cancelar")
                }
            }
        )
    }
//    DropdownMenuItem(
//        text = { Text("Idiomas y voz (TTS)") },
//        leadingIcon = {
//            Icon(Icons.Default.RecordVoiceOver, contentDescription = null)
//        },
//        onClick = {
//            controladorUsuario.cerrarMenuConfiguracion()
//            mostrarDialogoIdiomas = true
//        }
//    )

    // 3. Diálogo para CREAR MAZO
    if (controladorMazos.mostrarDialogoCrearMazo) {
        AlertDialog(
            onDismissRequest = { controladorMazos.cerrarDialogoCrearMazo() },
            title = { Text("Crear nuevo mazo", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = controladorMazos.nombreMazoInput,
                        onValueChange = { controladorMazos.onNombreMazoChange(it) },
                        label = { Text("Nombre del mazo") },
                        supportingText = { Text("Máximo 25 caracteres") },
                        singleLine = true,
                        isError = controladorMazos.errorFormularioMazo != null,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = controladorMazos.limiteNuevasInput,
                        onValueChange = { controladorMazos.onLimiteNuevasChange(it) },
                        label = { Text("Tarjetas nuevas por día") },
                        supportingText = { Text("Rango permitido: 0 a 20") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = controladorMazos.limiteRepasosInput,
                        onValueChange = { controladorMazos.onLimiteRepasosChange(it) },
                        label = { Text("Total de tarjetas de repaso") },
                        supportingText = { Text("Rango permitido: 100 a 130") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (controladorMazos.errorFormularioMazo != null) {
                        Text(
                            text = controladorMazos.errorFormularioMazo!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { controladorMazos.guardarNuevoMazo() }) {
                    Text("Crear")
                }
            },
            dismissButton = {
                TextButton(onClick = { controladorMazos.cerrarDialogoCrearMazo() }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // 4. Diálogo de confirmación para ELIMINAR MAZO
    controladorMazos.mazoAEliminar?.let { mazoBorrar ->
        AlertDialog(
            onDismissRequest = { controladorMazos.cancelarEliminarMazo() },
            title = { Text("Eliminar mazo", fontWeight = FontWeight.Bold) },
            text = {
                Text("¿Seguro que deseas eliminar \"${mazoBorrar.NombreMazo}\"? Se borrarán también todas sus tarjetas.")
            },
            confirmButton = {
                Button(
                    onClick = { controladorMazos.confirmarEliminarMazo() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { controladorMazos.cancelarEliminarMazo() }) {
                    Text("Cancelar")
                }
            }
        )
    }
    // Diálogo para agregar lista rápida de tarjetas
    mazoParaListaRapida?.let { mazo ->
        val tarjetasDetectadas = remember(textoLista) {
            controladorTarjetas.procesarTextoMasivo(textoLista, mazo.IdMazo)
        }

        AlertDialog(
            onDismissRequest = {
                mazoParaListaRapida = null
                textoLista = ""
            },
            title = {
                Text(
                    text = "Lista rápida: ${mazo.NombreMazo}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Escribe o pega una tarjeta por línea separada por guion (-):",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = textoLista,
                        onValueChange = { textoLista = it },
                        placeholder = { Text("안녕하세요 - Hola\n감사합니다 - Gracias") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        maxLines = 10
                    )
                    Text(
                        text = "${tarjetasDetectadas.size} tarjetas listas para guardar",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = tarjetasDetectadas.isNotEmpty(),
                    onClick = {
                        controladorTarjetas.guardarTarjetasImportadas(tarjetasDetectadas)
                        Toast.makeText(
                            context,
                            "Se agregaron ${tarjetasDetectadas.size} tarjetas",
                            Toast.LENGTH_SHORT
                        ).show()
                        mazoParaListaRapida = null
                        textoLista = ""
                    }
                ) {
                    Text("Guardar (${tarjetasDetectadas.size})")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    mazoParaListaRapida = null
                    textoLista = ""
                }) {
                    Text("Cancelar")
                }
            }
        )
    }


    // 5. Diálogo para descargar paquetes de voz TTS y configurar teclado coreano
    if (mostrarDialogoIdiomas) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoIdiomas = false },
            title = { Text("Idiomas y voz (TTS)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Para escuchar la pronunciación en coreano y español sin conexión, y escribir en 한글, verifica estos ajustes en tu dispositivo:"
                    )
                    Button(
                        onClick = { asistenteIdiomas.abrirDescargaVocesTTS() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Descargar voces (Coreano / Español)")
                    }
                    OutlinedButton(
                        onClick = { asistenteIdiomas.abrirAjustesTeclado() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Configurar teclado coreano")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarDialogoIdiomas = false }) {
                    Text("Listo")
                }
            }
        )
    }
    //Panel previo para preguntar si usar audio TTS al iniciar estudio y pregunta por invertir tarjetas
    controladorEstudio.mazoPendienteConfiguracion?.let { mazo ->
        var activarAudio by remember { mutableStateOf(true) }
        var invertirCaras by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { controladorEstudio.cancelarConfiguracionEstudio() },
            title = { Text("Configurar sesión: ${mazo.NombreMazo}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Opción de audio TTS
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Pronunciación (TTS)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Reproducir audio en coreano durante el repaso",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = activarAudio,
                            onCheckedChange = { activarAudio = it }
                        )
                    }

                    HorizontalDivider()

                    // Opción RF15: Inversión automática de contenido
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Inversión automática",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Alternar aleatoriamente entre coreano y español",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = invertirCaras,
                            onCheckedChange = { invertirCaras = it }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        controladorEstudio.iniciarSesionEstudio(
                            conAudio = activarAudio,
                            conInversionAutomatica = invertirCaras
                        )
                    }
                ) {
                    Text("Comenzar")
                }
            },
            dismissButton = {
                TextButton(onClick = { controladorEstudio.cancelarConfiguracionEstudio() }) {
                    Text("Cancelar")
                }
            }
        )
    }
    // 5. Estructura principal
    Scaffold(
        topBar = {
            val rachaDias = usuario?.Racha ?: 0
            val tieneRachaActiva = rachaDias > 0
            val colorSaludo = if (tieneRachaActiva) {
                Color(0xFFE53935) // Rojo intenso cuando hay racha activa
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant // Neutro cuando racha == 0
            }

            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Izquierda: Saludo en coreano arriba + nombre abajo, ambos con el color dinámico
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = "안녕하세요!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colorSaludo
                        )
                        Text(
                            text = usuario?.NombreUsuario ?: "...",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorSaludo,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Derecha: Píldora de racha pegada al botón de Premios (trofeo) y Configuración
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (tieneRachaActiva) {
                                Color(0xFFE53935).copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (tieneRachaActiva) "🔥" else "❄️",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "$rachaDias",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (tieneRachaActiva) {
                                        Color(0xFFC62828)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        IconButton(onClick = onIrAPremios) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Premios",
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Box {
                            IconButton(onClick = { controladorUsuario.abrirMenuConfiguracion() }) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Configuración",
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = controladorUsuario.menuConfiguracionAbierto,
                                onDismissRequest = { controladorUsuario.cerrarMenuConfiguracion() }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Editar nombre") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Edit, contentDescription = null)
                                    },
                                    onClick = {
                                        controladorUsuario.abrirDialogoEditarNombre(
                                            usuario?.NombreUsuario ?: ""
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Recordatorio de estudio") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Notifications, contentDescription = null)
                                    },
                                    onClick = {
                                        controladorUsuario.cerrarMenuConfiguracion()
                                        onEditarRecordatorio()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Idiomas y voz (TTS)") },
                                    leadingIcon = {
                                        Icon(Icons.Default.RecordVoiceOver, contentDescription = null)
                                    },
                                    onClick = {
                                        controladorUsuario.cerrarMenuConfiguracion()
                                        mostrarDialogoIdiomas = true
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Crear copia de seguridad") },
                                    leadingIcon = {
                                        Icon(Icons.Default.UploadFile, contentDescription = null)
                                    },
                                    onClick = {
                                        controladorUsuario.cerrarMenuConfiguracion()
                                        onCrearCopiaSeguridad()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Importar copia de seguridad") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Download, contentDescription = null)
                                    },
                                    onClick = {
                                        controladorUsuario.cerrarMenuConfiguracion()
                                        onImportarCopiaSeguridad()
                                    }
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp)
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { controladorMazos.abrirDialogoCrearMazo() },
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Crear Mazo",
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
            if (mazos.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No tienes mazos aún.\nPresiona + para crear el primero.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(
                        items = mazos,
                        key = { _, mazo -> mazo.IdMazo }
                    ) { index, mazo ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { controladorMazos.abrirSubmenuMazo(mazo.IdMazo) }
                                    .padding(horizontal = 20.dp, vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = mazo.NombreMazo,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Text(
                                    text = "Nuevas: ${mazo.LimiteNuevas} | Repasos: ${mazo.LimiteRepasos}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // SUBMENÚ AL PRESIONAR UN MAZO
                            DropdownMenu(
                                expanded = controladorMazos.idMazoMenuAbierto == mazo.IdMazo,
                                onDismissRequest = { controladorMazos.cerrarSubmenuMazo() }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Estudiar") },
                                    leadingIcon = { Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null) },
                                    onClick = {
                                        controladorMazos.cerrarSubmenuMazo()
                                        controladorEstudio.solicitarInicioEstudio(mazo)

                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Crear tarjeta") },
                                    leadingIcon = {
                                        Icon(Icons.Default.AddCircle, contentDescription = null)

                                    },
                                    onClick = {
                                        controladorMazos.cerrarSubmenuMazo()
                                        onCrearTarjeta(mazo)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Agregar lista rápida") },
                                    leadingIcon = {
                                        Icon(Icons.Default.PlaylistAdd, contentDescription = null)
                                    },
                                    onClick = {
                                        controladorMazos.cerrarSubmenuMazo()
                                        mazoParaListaRapida = mazo
                                    }
                                )

                                DropdownMenuItem(
                                    text = { Text("Mostrar tarjetas") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Style, contentDescription = null)
                                    },
                                    onClick = {
                                        controladorMazos.cerrarSubmenuMazo()
                                        onMostrarTarjetas(mazo)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Editar mazo") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Edit, contentDescription = null)
                                    },
                                    onClick = {
                                        controladorMazos.iniciarEdicionMazo(mazo)
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Eliminar mazo",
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
                                        controladorMazos.solicitarEliminarMazo(mazo)
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Imprimir mazo") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Print, contentDescription = null)
                                    },
                                    onClick = {
                                        controladorMazos.cerrarSubmenuMazo()
                                        onImprimirMazo(mazo)
                                    }
                                )
                            }
                        }

                        if (index < mazos.lastIndex) {
                            HorizontalDivider(thickness = 1.dp)
                        }
                    }
                }
            }
        }
    }
}