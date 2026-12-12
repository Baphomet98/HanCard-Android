package com.baphomet.aplicacionv2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.baphomet.aplicacionv2.controlador.ControladorEstudio
import com.baphomet.aplicacionv2.controlador.ControladorImpresionPdf
import com.baphomet.aplicacionv2.controlador.ControladorMazos
import com.baphomet.aplicacionv2.controlador.ControladorPremios
import com.baphomet.aplicacionv2.controlador.ControladorRecordatorio
import com.baphomet.aplicacionv2.controlador.ControladorRespaldo
import com.baphomet.aplicacionv2.controlador.ControladorTarjetas
import com.baphomet.aplicacionv2.controlador.ControladorUsuario
import com.baphomet.aplicacionv2.model.AppDatabase
import com.baphomet.aplicacionv2.model.GestorImagenesLocal
import com.baphomet.aplicacionv2.model.Premios
import com.baphomet.aplicacionv2.ui.theme.Aplicacionv2Theme
import com.baphomet.aplicacionv2.vista.DialogoRecordatorio
import com.baphomet.aplicacionv2.vista.VistaCrearTarjeta
import com.baphomet.aplicacionv2.vista.VistaEditarMazo
import com.baphomet.aplicacionv2.vista.VistaMenuPrincipal
import com.baphomet.aplicacionv2.vista.VistaModoEstudio
import com.baphomet.aplicacionv2.vista.VistaMostrarTarjetas
import com.baphomet.aplicacionv2.vista.VistaPremios
import com.baphomet.aplicacionv2.vista.VistaTutorial
import com.baphomet.aplicacionv2.controlador.RecordatorioRespaldoWorker
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val db = AppDatabase.getDatabase(applicationContext)
        //recordatorios semanales
        RecordatorioRespaldoWorker.programarRecordatorioSemanal(applicationContext)
        setContent {
            val scope = rememberCoroutineScope()

            val controladorUsuario = remember {
                ControladorUsuario(db.usuarioDao())
            }
            val gestorImagenes = remember {
                GestorImagenesLocal(applicationContext)
            }
            val controladorMazos = remember {
                ControladorMazos(mazoDao = db.mazoDao(), gestorImagenes = gestorImagenes)
            }
            val controladorTarjetas = remember {
                ControladorTarjetas(db.tarjetaDao(), gestorImagenes)
            }
            val controladorEstudio = remember {
                ControladorEstudio(applicationContext, db.tarjetaDao(), db.usuarioDao())
            }
            val controladorRecordatorio = remember {
                ControladorRecordatorio(
                    context = applicationContext,
                    recordatorioDao = db.recordatorio(),
                    scope = scope
                )
            }
            val controladorPremios = remember {
                ControladorPremios(
                    premioDao = db.premioDao(),
                    usuarioDao = db.usuarioDao(),
                    scope = scope
                )
            }
            val prefsTutorial = remember {
                getSharedPreferences("prefs_app_tutorial", MODE_PRIVATE)
            }
            var mostrandoTutorial by remember {
                mutableStateOf(!prefsTutorial.getBoolean("tutorial_visto", false))
            }

            // Observa al usuario activo y sus premios equipados en tiempo real
            val usuario by controladorUsuario.usuarioActual.collectAsState(initial = null)
            val idUsuarioActual = usuario?.IdUsuario ?: 0

            val premiosEquipados by remember(idUsuarioActual) {
                db.premioDao().obtenerPremiosEquipados(idUsuarioActual)
            }.collectAsState(initial = emptyList())

            val claveTemaApp = premiosEquipados
                .firstOrNull { it.Categoria == Premios.CAT_TEMA_APP }
                ?.ClaveRecurso

            val claveFondoTarjeta = premiosEquipados
                .firstOrNull { it.Categoria == Premios.CAT_FONDO_TARJETA }
                ?.ClaveRecurso

            val claveTipografiaTarjeta = premiosEquipados
                .firstOrNull { it.Categoria == Premios.CAT_TIPOGRAFIA_TARJETA }
                ?.ClaveRecurso

            val controladorRespaldo = remember {
                ControladorRespaldo(context = this, db = db, scope = scope)
            }

            val controladorImpresionPdf = remember {
                ControladorImpresionPdf(context = this, db = db, scope = scope)
            }

            // Launcher 1: Guardar copia de seguridad (.zip)
            val launcherGuardarZip = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { resultado ->
                val uri = if (resultado.resultCode == android.app.Activity.RESULT_OK) {
                    resultado.data?.data
                } else {
                    null
                }
                controladorRespaldo.guardarZipEnUriSeleccionada(uri)
            }
            val launcherPermisoNotificaciones = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { /* El usuario aceptó o rechazó las notificaciones */ }

            LaunchedEffect(Unit) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    val tienePermiso = androidx.core.content.ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                    if (!tienePermiso) {
                        launcherPermisoNotificaciones.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
            LaunchedEffect(Unit) {
                if (intent?.getBooleanExtra("abrir_respaldo", false) == true) {
                    intent?.removeExtra("abrir_respaldo")
                    controladorRespaldo.iniciarFlujoCopiaSeguridad()
                }
            }

            // Launcher 2: Abrir copia de seguridad (.zip) desde Documentos
            val launcherAbrirZip = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { resultado ->
                val uri = if (resultado.resultCode == android.app.Activity.RESULT_OK) {
                    resultado.data?.data
                } else {
                    null
                }
                controladorRespaldo.extraerYValidarArchivoZip(uri)
            }

            // Launcher 3: Guardar PDF de tarjetas en Documentos
            val launcherGuardarPdf = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { resultado ->
                val uri = if (resultado.resultCode == android.app.Activity.RESULT_OK) {
                    resultado.data?.data
                } else {
                    null
                }
                controladorImpresionPdf.guardarPdfEnUriSeleccionada(uri)
            }

            var mostrandoPremios by remember { mutableStateOf(false) }

            // Siembra premios iniciales y evalúa desbloqueos cuando cambie nivel o racha
            LaunchedEffect(usuario?.IdUsuario, usuario?.Nivel, usuario?.Racha) {
                usuario?.let { usr ->
                    controladorPremios.inicializarYEvaluarPremios(usr)
                }
            }

            // Enlaza el fin de la sesión de estudio con la verificación del primer recordatorio
            LaunchedEffect(controladorEstudio, controladorRecordatorio) {
                controladorEstudio.onSesionFinalizada = {
                    controladorRecordatorio.verificarPrimerRecordatorio()
                }
            }

            Aplicacionv2Theme(claveTema = claveTemaApp) {
                if (mostrandoTutorial) {
                    VistaTutorial(
                        onFinalizarOSaltar = {
                            prefsTutorial.edit().putBoolean("tutorial_visto", true).apply()
                            mostrandoTutorial = false
                        }
                    )
                } else if (controladorEstudio.mazoEnEstudio != null) {
                    VistaModoEstudio(
                        controladorEstudio = controladorEstudio,
                        claveFondoTarjeta = claveFondoTarjeta,
                        claveTipografiaTarjeta = claveTipografiaTarjeta
                    )
                } else if (controladorMazos.mazoEnEdicion != null) {
                    VistaEditarMazo(controladorMazos = controladorMazos)
                } else if (controladorTarjetas.mazoSeleccionadoCrear != null) {
                    VistaCrearTarjeta(controladorTarjetas = controladorTarjetas)
                } else if (controladorTarjetas.mazoSeleccionadoLista != null) {
                    VistaMostrarTarjetas(controladorTarjetas = controladorTarjetas)
                } else if (mostrandoPremios) {
                    VistaPremios(
                        idUsuario = idUsuarioActual,
                        nivelUsuario = usuario?.Nivel ?: 1,
                        xpUsuario = usuario?.ExperienciaObtenida ?: 0,
                        controladorPremios = controladorPremios,
                        onVolver = { mostrandoPremios = false }
                    )
                } else {
                    VistaMenuPrincipal(controladorTarjetas=controladorTarjetas,
                        controladorUsuario = controladorUsuario,
                        controladorMazos = controladorMazos,
                        controladorEstudio = controladorEstudio,
                        onCrearTarjeta = { mazo ->
                            controladorTarjetas.abrirCrearTarjeta(mazo)
                        },
                        onMostrarTarjetas = { mazo ->
                            controladorTarjetas.abrirMostrarTarjetas(mazo)
                        },
                        onEditarRecordatorio = {
                            controladorRecordatorio.abrirEdicionDesdeMenu()
                        },
                        onIrAPremios = {
                            mostrandoPremios = true
                        },
                        onCrearCopiaSeguridad = {
                            controladorRespaldo.iniciarFlujoCopiaSeguridad()
                        },
                        onImportarCopiaSeguridad = {
                            val intent = controladorRespaldo.crearIntentAbrirDesdeDocumentos()
                            launcherAbrirZip.launch(intent)
                        },
                        onImprimirMazo = { mazo ->
                            controladorImpresionPdf.iniciarFlujoImpresion(mazo, idUsuarioActual)
                        }
                    )
                }

                // Diálogo global: obligatorio al terminar el 1er estudio y editable desde el menú
                DialogoRecordatorio(controladorRecordatorio = controladorRecordatorio)

                // --- DIÁLOGOS DE COPIA DE SEGURIDAD ---
                if (controladorRespaldo.mostrarDialogoConfirmacion) {
                    AlertDialog(
                        onDismissRequest = { controladorRespaldo.cancelarConfirmacion() },
                        title = { Text("Crear copia de seguridad") },
                        text = {
                            Text(
                                "¿Deseas incluir también las imágenes de tus tarjetas en el archivo .zip?\n\n" +
                                        "Se abrirá el explorador en la carpeta Documentos para que lo guardes fácilmente."
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    controladorRespaldo.prepararArchivoZip(
                                        idUsuario = idUsuarioActual,
                                        conImagenes = true,
                                        onZipListoParaGuardar = { nombreArchivo ->
                                            val intent = controladorRespaldo.crearIntentGuardarEnDocumentos(nombreArchivo)
                                            launcherGuardarZip.launch(intent)
                                        }
                                    )
                                }
                            ) {
                                Text("Sí, con imágenes")
                            }
                        },
                        dismissButton = {
                            OutlinedButton(
                                onClick = {
                                    controladorRespaldo.prepararArchivoZip(
                                        idUsuario = idUsuarioActual,
                                        conImagenes = false,
                                        onZipListoParaGuardar = { nombreArchivo ->
                                            val intent = controladorRespaldo.crearIntentGuardarEnDocumentos(nombreArchivo)
                                            launcherGuardarZip.launch(intent)
                                        }
                                    )
                                }
                            ) {
                                Text("No, solo datos")
                            }
                        }
                    )
                }

                controladorRespaldo.respaldoListoParaConfirmar?.let { validado ->
                    AlertDialog(
                        onDismissRequest = { controladorRespaldo.cancelarRestablecimiento() },
                        title = { Text("Restablecer copia de seguridad") },
                        text = {
                            Text(
                                "Archivo válido encontrado:\n\n${validado.resumenTexto}\n\n" +
                                        "Se limpiarán los datos actuales y se insertará esta información. ¿Seguir con el proceso?"
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    controladorRespaldo.confirmarRestablecimiento(
                                        onMazosActualizados = {
                                            controladorUsuario.validarExistenciaUsuario()
                                        }
                                    )
                                }
                            ) {
                                Text("Sí, restablecer")
                            }
                        },
                        dismissButton = {
                            OutlinedButton(
                                onClick = { controladorRespaldo.cancelarRestablecimiento() }
                            ) {
                                Text("No, cancelar")
                            }
                        }
                    )
                }

                controladorRespaldo.mensajeNotificacion?.let { mensaje ->
                    AlertDialog(
                        onDismissRequest = { controladorRespaldo.mensajeNotificacion = null },
                        title = { Text("Respaldo") },
                        text = { Text(mensaje) },
                        confirmButton = {
                            TextButton(
                                onClick = { controladorRespaldo.mensajeNotificacion = null }
                            ) {
                                Text("Aceptar")
                            }
                        }
                    )
                }

                // --- DIÁLOGOS DE IMPRESIÓN PDF ---
                // 1. Selección de tipografía desbloqueada (sin imágenes)
                controladorImpresionPdf.mazoParaConfigurar?.let { mazo ->
                    AlertDialog(
                        onDismissRequest = { controladorImpresionPdf.cancelarConfiguracion() },
                        title = { Text("Imprimir: ${mazo.NombreMazo}") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Tarjetas listas: ${controladorImpresionPdf.totalTarjetasValidas} (solo texto Lado A y Lado B)."
                                )
                                HorizontalDivider()
                                Text(
                                    text = "Elige el estilo de letra:",
                                    fontWeight = FontWeight.Bold
                                )
                                controladorImpresionPdf.tipografiasDisponibles.forEach { opcion ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                controladorImpresionPdf.claveTipografiaSeleccionada = opcion.claveRecurso
                                            },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = controladorImpresionPdf.claveTipografiaSeleccionada == opcion.claveRecurso,
                                            onClick = {
                                                controladorImpresionPdf.claveTipografiaSeleccionada = opcion.claveRecurso
                                            }
                                        )
                                        Text(text = opcion.nombreVisible)
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = { controladorImpresionPdf.generarYMostrarVistaPreviaPdf() }
                            ) {
                                Text("Generar vista previa")
                            }
                        },
                        dismissButton = {
                            OutlinedButton(
                                onClick = { controladorImpresionPdf.cancelarConfiguracion() }
                            ) {
                                Text("Cancelar")
                            }
                        }
                    )
                }

                // 2. Vista previa del PDF antes de confirmar guardado
                controladorImpresionPdf.vistaPreviaPdf?.let { preview ->
                    AlertDialog(
                        onDismissRequest = { controladorImpresionPdf.cancelarVistaPrevia() },
                        title = { Text("Vista previa del PDF") },
                        text = {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 380.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(preview.paginasPreview.size) { index ->
                                    val bmp = preview.paginasPreview[index]
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Página ${index + 1}",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, Color.LightGray)
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    controladorImpresionPdf.confirmarPdfParaGuardar { intent ->
                                        launcherGuardarPdf.launch(intent)
                                    }
                                }
                            ) {
                                Text("Confirmar y guardar")
                            }
                        },
                        dismissButton = {
                            OutlinedButton(
                                onClick = { controladorImpresionPdf.cancelarVistaPrevia() }
                            ) {
                                Text("Cancelar")
                            }
                        }
                    )
                }

                // 3. Confirmación final con ruta de guardado en Documentos
                controladorImpresionPdf.mensajeNotificacionPdf?.let { mensaje ->
                    AlertDialog(
                        onDismissRequest = { controladorImpresionPdf.mensajeNotificacionPdf = null },
                        title = { Text("Imprimir mazo") },
                        text = { Text(mensaje) },
                        confirmButton = {
                            TextButton(
                                onClick = { controladorImpresionPdf.mensajeNotificacionPdf = null }
                            ) {
                                Text("Aceptar")
                            }
                        }
                    )
                }
            }
        }
    }
}