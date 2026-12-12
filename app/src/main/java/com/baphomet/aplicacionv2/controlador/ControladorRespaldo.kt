package com.baphomet.aplicacionv2.controlador

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.baphomet.aplicacionv2.model.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import android.content.Intent
import android.os.Build
import android.provider.DocumentsContract
import androidx.room.withTransaction
import com.baphomet.aplicacionv2.model.Mazos
import com.baphomet.aplicacionv2.model.Premios
import com.baphomet.aplicacionv2.model.Recordatorio
import com.baphomet.aplicacionv2.model.Tarjeta
import com.baphomet.aplicacionv2.model.Usuario
import java.util.zip.ZipInputStream


data class RespaldoValidado(
    val jsonRoot: JSONObject,
    val carpetaTemporal: File,
    val tieneImagenes: Boolean,
    val rutasImagenesTemp: Map<String, File>,
    val resumenTexto: String
)

class ControladorRespaldo(
    private val context: Context,
    private val db: AppDatabase,
    private val scope: CoroutineScope
) {
    var mostrarDialogoConfirmacion by mutableStateOf(false)
    var procesandoRespaldo by mutableStateOf(false)
    var archivoZipTemporal by mutableStateOf<File?>(null)
    var mensajeNotificacion by mutableStateOf<String?>(null)

    var respaldoListoParaConfirmar by mutableStateOf<RespaldoValidado?>(null)

    // 1. Menú de selección de archivos apuntando a Documentos
    fun crearIntentAbrirDesdeDocumentos(): Intent {
        return Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/zip"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val uriDocumentos = DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents",
                    "primary:Documents"
                )
                putExtra(DocumentsContract.EXTRA_INITIAL_URI, uriDocumentos)
            }
        }
    }

    // 2. Extraer archivos -> Validar archivo -> Desplegar confirmación
    fun extraerYValidarArchivoZip(uri: Uri?) {
        if (uri == null) return
        procesandoRespaldo = true
        mensajeNotificacion = null

        scope.launch {
            try {
                val validado = withContext(Dispatchers.IO) {
                    val carpetaTemp = File(context.cacheDir, "import_temp_${System.currentTimeMillis()}").apply {
                        mkdirs()
                    }
                    var contenidoJson: String? = null
                    val mapaImagenes = mutableMapOf<String, File>()

                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        ZipInputStream(inputStream).use { zis ->
                            var entrada = zis.nextEntry
                            while (entrada != null) {
                                if (!entrada.isDirectory) {
                                    if (entrada.name == "respaldo.json") {
                                        contenidoJson = zis.bufferedReader(Charsets.UTF_8).readText()
                                    } else if (entrada.name.startsWith("imagenes/")) {
                                        val archivoImgTemp = File(carpetaTemp, File(entrada.name).name)
                                        FileOutputStream(archivoImgTemp).use { fos ->
                                            zis.copyTo(fos)
                                        }
                                        mapaImagenes[entrada.name] = archivoImgTemp
                                    }
                                }
                                zis.closeEntry()
                                entrada = zis.nextEntry
                            }
                        }
                    } ?: throw IllegalStateException("No se pudo leer el archivo seleccionado.")

                    val jsonTexto = contenidoJson ?: run {
                        carpetaTemp.deleteRecursively()
                        throw IllegalArgumentException("Archivo inválido: no contiene respaldo.json.")
                    }

                    val root = try {
                        JSONObject(jsonTexto)
                    } catch (_: Exception) {
                        carpetaTemp.deleteRecursively()
                        throw IllegalArgumentException("El archivo respaldo.json está dañado.")
                    }

                    if (!root.has("usuario") || !root.has("mazos") || !root.has("tarjetas")) {
                        carpetaTemp.deleteRecursively()
                        throw IllegalArgumentException("La estructura del respaldo no es compatible.")
                    }

                    val nombreUsr = root.optJSONObject("usuario")?.optString("NombreUsuario", "Usuario") ?: "Usuario"
                    val totalMazos = root.optJSONArray("mazos")?.length() ?: 0
                    val totalTarjetas = root.optJSONArray("tarjetas")?.length() ?: 0
                    val totalImgs = mapaImagenes.size

                    RespaldoValidado(
                        jsonRoot = root,
                        carpetaTemporal = carpetaTemp,
                        tieneImagenes = totalImgs > 0,
                        rutasImagenesTemp = mapaImagenes,
                        resumenTexto = "Usuario: $nombreUsr\nMazos: $totalMazos | Tarjetas: $totalTarjetas | Imágenes: $totalImgs"
                    )
                }

                procesandoRespaldo = false
                respaldoListoParaConfirmar = validado
            } catch (e: Exception) {
                procesandoRespaldo = false
                mensajeNotificacion = "No se pudo validar la copia de seguridad:\n${e.localizedMessage}"
            }
        }
    }

    // 3. Decisión "¿Seguir con el proceso?" -> No -> Cancelar proceso
    fun cancelarRestablecimiento() {
        respaldoListoParaConfirmar?.carpetaTemporal?.deleteRecursively()
        respaldoListoParaConfirmar = null
    }

    // 4. Decisión "¿Seguir con el proceso?" -> Sí -> Imágenes -> Limpiar e insertar en BD -> Notificar
    fun confirmarRestablecimiento(onMazosActualizados: () -> Unit = {}) {
        val datosValidados = respaldoListoParaConfirmar ?: return
        respaldoListoParaConfirmar = null
        procesandoRespaldo = true

        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val rutasFinalesImagenes = mutableMapOf<String, String>()
                    val carpetaImagenesApp = File(context.filesDir, "imagenes_tarjetas")

                    if (carpetaImagenesApp.exists()) {
                        carpetaImagenesApp.deleteRecursively()
                    }

                    if (datosValidados.tieneImagenes) {
                        carpetaImagenesApp.mkdirs()
                        datosValidados.rutasImagenesTemp.forEach { (claveZip, archivoTemp) ->
                            if (archivoTemp.exists()) {
                                val destinoFinal = File(carpetaImagenesApp, archivoTemp.name)
                                archivoTemp.copyTo(destinoFinal, overwrite = true)
                                rutasFinalesImagenes[claveZip] = destinoFinal.absolutePath
                            }
                        }
                    }

                    val root = datosValidados.jsonRoot
                    db.withTransaction {
                        db.clearAllTables()

                        // 1. Recordatorios
                        val arrRecordatorios = root.optJSONArray("recordatorios") ?: JSONArray()
                        for (i in 0 until arrRecordatorios.length()) {
                            val obj = arrRecordatorios.getJSONObject(i)
                            db.recordatorio().insertarOReemplazarRecordatorio(
                                Recordatorio(
                                    IdRecordatorio = obj.getInt("IdRecordatorio"),
                                    DiasRepeticion = obj.getString("DiasRepeticion"),
                                    HoraRepeticion = obj.getString("HoraRepeticion")
                                )
                            )
                        }

                        // 2. Usuario
                        val objUsuario = root.getJSONObject("usuario")
                        val idUsuarioRestaurado = objUsuario.getInt("IdUsuario")
                        val idRec = if (objUsuario.isNull("IdRecordatorio")) null else objUsuario.getInt("IdRecordatorio")
                        db.usuarioDao().insertarOReemplazarUsuario(
                            Usuario(
                                IdUsuario = idUsuarioRestaurado,
                                NombreUsuario = objUsuario.getString("NombreUsuario"),
                                ExperienciaObtenida = objUsuario.optInt("ExperienciaObtenida", 0),
                                Nivel = objUsuario.optInt("Nivel", 1),
                                Racha = objUsuario.optInt("Racha", 0),
                                UltimodiaRacha = objUsuario.optLong("UltimodiaRacha", 0L),
                                IdRecordatorio = idRec
                            )
                        )

                        // 3. Mazos
                        val arrMazos = root.optJSONArray("mazos") ?: JSONArray()
                        for (i in 0 until arrMazos.length()) {
                            val obj = arrMazos.getJSONObject(i)
                            db.mazoDao().insertarOReemplazarMazo(
                                Mazos(
                                    IdMazo = obj.getInt("IdMazo"),
                                    NombreMazo = obj.getString("NombreMazo"),
                                    LimiteRepasos = obj.optInt("LimiteRepasos", 100),
                                    LimiteNuevas = obj.optInt("LimiteNuevas", 20),
                                    IdUsuario = obj.optInt("IdUsuario", idUsuarioRestaurado)
                                )
                            )
                        }

                        // 4. Tarjetas
                        val arrTarjetas = root.optJSONArray("tarjetas") ?: JSONArray()
                        for (i in 0 until arrTarjetas.length()) {
                            val obj = arrTarjetas.getJSONObject(i)
                            val claveImgZip = if (obj.isNull("UrlImg")) null else obj.optString("UrlImg", "")
                            val rutaLocalImg = if (!claveImgZip.isNullOrBlank()) rutasFinalesImagenes[claveImgZip] else null

                            db.tarjetaDao().insertarOReemplazarTarjeta(
                                Tarjeta(
                                    IdTarjeta = obj.getInt("IdTarjeta"),
                                    LadoA = obj.getString("LadoA"),
                                    LadoB = obj.getString("LadoB"),
                                    FactorFacilidad = obj.optDouble("FactorFacilidad", 2.5).toFloat(),
                                    Intervalo = obj.optInt("Intervalo", 0),
                                    ProximoRepaso = obj.optLong("ProximoRepaso", 0L),
                                    UrlImg = rutaLocalImg,
                                    IdMazo = obj.getInt("IdMazo")
                                )
                            )
                        }

                        // 5. Premios
                        val arrPremios = root.optJSONArray("premios") ?: JSONArray()
                        for (i in 0 until arrPremios.length()) {
                            val obj = arrPremios.getJSONObject(i)
                            db.premioDao().insertarOReemplazarPremio(
                                Premios(
                                    IdPremio = obj.getInt("IdPremio"),
                                    Nombre = obj.getString("Nombre"),
                                    Descripcion = obj.getString("Descripcion"),
                                    ExperienciaObtenida = obj.optInt("ExperienciaObtenida", 0),
                                    UrlIcono = obj.optString("UrlIcono", ""),
                                    PremioDesbloqueado = obj.optBoolean("PremioDesbloqueado", false),
                                    Categoria = obj.getString("Categoria"),
                                    ClaveRecurso = obj.getString("ClaveRecurso"),
                                    Equipado = obj.optBoolean("Equipado", false),
                                    IdUsuario = obj.optInt("IdUsuario", idUsuarioRestaurado)
                                )
                            )
                        }
                    }

                    datosValidados.carpetaTemporal.deleteRecursively()
                }

                procesandoRespaldo = false
                mensajeNotificacion = "La copia de seguridad se restableció correctamente."
                onMazosActualizados()
            } catch (e: Exception) {
                datosValidados.carpetaTemporal.deleteRecursively()
                procesandoRespaldo = false
                mensajeNotificacion = "Error al restablecer la copia de seguridad:\n${e.localizedMessage}"
            }
        }
    }
    fun iniciarFlujoCopiaSeguridad() {
        mensajeNotificacion = null
        mostrarDialogoConfirmacion = true
    }

    fun cancelarConfirmacion() {
        mostrarDialogoConfirmacion = false
    }

    fun prepararArchivoZip(
        idUsuario: Int,
        conImagenes: Boolean,
        onZipListoParaGuardar: (nombreSugerido: String) -> Unit
    ) {
        mostrarDialogoConfirmacion = false
        procesandoRespaldo = true

        scope.launch {
            try {
                val zipFile = withContext(Dispatchers.IO) {
                    construirZipEnCache(idUsuario = idUsuario, conImagenes = conImagenes)
                }
                archivoZipTemporal = zipFile
                procesandoRespaldo = false

                val fecha = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                val sufijo = if (conImagenes) "completo" else "datos"
                onZipListoParaGuardar("respaldo_flashcards_${sufijo}_$fecha.zip")
            } catch (e: Exception) {
                procesandoRespaldo = false
                mensajeNotificacion = "Error al preparar el respaldo: ${e.localizedMessage}"
            }
        }
    }

    fun crearIntentGuardarEnDocumentos(nombreArchivo: String): Intent {
        return Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/zip"
            putExtra(Intent.EXTRA_TITLE, nombreArchivo)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val uriDocumentos = DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents",
                    "primary:Documents"
                )
                putExtra(DocumentsContract.EXTRA_INITIAL_URI, uriDocumentos)
            }
        }
    }
    fun guardarZipEnUriSeleccionada(uriDestino: Uri?) {
        val zipOrigen = archivoZipTemporal
        if (uriDestino == null || zipOrigen == null || !zipOrigen.exists()) {
            zipOrigen?.delete()
            archivoZipTemporal = null
            return
        }

        procesandoRespaldo = true
        scope.launch {
            try {
                val nombreArchivoGuardado = withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uriDestino)?.use { output ->
                        FileInputStream(zipOrigen).use { input ->
                            input.copyTo(output)
                        }
                    } ?: throw IllegalStateException("No se pudo abrir la ruta de destino")

                    val nombre = obtenerNombreDesdeUri(uriDestino) ?: zipOrigen.name
                    zipOrigen.delete()
                    nombre
                }

                archivoZipTemporal = null
                procesandoRespaldo = false

                mensajeNotificacion = "Copia de seguridad creada correctamente.\n\n" +
                        "Archivo: $nombreArchivoGuardado\n" +
                        "Ubicación: Abre tu app 'Archivos' o 'Mis archivos' y búscala en la carpeta donde la guardaste (recomendado: Documentos)."
            } catch (e: Exception) {
                procesandoRespaldo = false
                mensajeNotificacion = "Error al guardar el archivo .zip: ${e.localizedMessage}"
            }
        }
    }

    private fun obtenerNombreDesdeUri(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index != -1 && cursor.moveToFirst()) cursor.getString(index) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun construirZipEnCache(idUsuario: Int, conImagenes: Boolean): File {
        val usuario = db.usuarioDao().obtenerUsuarioPorIdSync(idUsuario)
        val recordatorios = db.recordatorio().obtenerTodosSync()
        val mazos = db.mazoDao().obtenerMazosUsuarioSync(idUsuario)
        val idsMazos = mazos.map { it.IdMazo }.toSet()
        val tarjetas = db.tarjetaDao().obtenerTodasSync().filter { it.IdMazo in idsMazos }
        val premios = db.premioDao().obtenerPremiosUsuarioSync(idUsuario)

        val rootJson = JSONObject().apply {
            put("versionRespaldo", 1)
            put("fechaCreacion", System.currentTimeMillis())
            put("conImagenes", conImagenes)

            // 1. Usuario
            if (usuario != null) {
                put("usuario", JSONObject().apply {
                    put("IdUsuario", usuario.IdUsuario)
                    put("NombreUsuario", usuario.NombreUsuario)
                    put("ExperienciaObtenida", usuario.ExperienciaObtenida)
                    put("Nivel", usuario.Nivel)
                    put("Racha", usuario.Racha)
                    put("UltimodiaRacha", usuario.UltimodiaRacha)
                    put("IdRecordatorio", usuario.IdRecordatorio ?: JSONObject.NULL)
                })
            }

            // 2. Recordatorio (DiasRepeticion, HoraRepeticion)
            val arrRecordatorios = JSONArray()
            recordatorios.forEach { rec ->
                arrRecordatorios.put(JSONObject().apply {
                    put("IdRecordatorio", rec.IdRecordatorio)
                    put("DiasRepeticion", rec.DiasRepeticion)
                    put("HoraRepeticion", rec.HoraRepeticion)
                })
            }
            put("recordatorios", arrRecordatorios)

            // 3. Mazos (IdMazo, NombreMazo, LimiteRepasos, LimiteNuevas, IdUsuario)
            val arrMazos = JSONArray()
            mazos.forEach { mazo ->
                arrMazos.put(JSONObject().apply {
                    put("IdMazo", mazo.IdMazo)
                    put("NombreMazo", mazo.NombreMazo)
                    put("LimiteRepasos", mazo.LimiteRepasos)
                    put("LimiteNuevas", mazo.LimiteNuevas)
                    put("IdUsuario", mazo.IdUsuario)
                })
            }
            put("mazos", arrMazos)

            // 4. Tarjeta (FactorFacilidad, Intervalo, ProximoRepaso, UrlImg)
            val arrTarjetas = JSONArray()
            tarjetas.forEach { tarjeta ->
                val archivoImg = if (conImagenes && !tarjeta.UrlImg.isNullOrBlank()) {
                    File(tarjeta.UrlImg!!).takeIf { it.exists() }
                } else {
                    null
                }
                val nombreEnZip = archivoImg?.let { "imagenes/${tarjeta.IdTarjeta}_${it.name}" }

                arrTarjetas.put(JSONObject().apply {
                    put("IdTarjeta", tarjeta.IdTarjeta)
                    put("LadoA", tarjeta.LadoA)
                    put("LadoB", tarjeta.LadoB)
                    put("FactorFacilidad", tarjeta.FactorFacilidad.toDouble())
                    put("Intervalo", tarjeta.Intervalo)
                    put("ProximoRepaso", tarjeta.ProximoRepaso)
                    put("UrlImg", nombreEnZip ?: JSONObject.NULL)
                    put("IdMazo", tarjeta.IdMazo)
                })
            }
            put("tarjetas", arrTarjetas)

            // 5. Premios
            val arrPremios = JSONArray()
            premios.forEach { premio ->
                arrPremios.put(JSONObject().apply {
                    put("IdPremio", premio.IdPremio)
                    put("Nombre", premio.Nombre)
                    put("Descripcion", premio.Descripcion)
                    put("ExperienciaObtenida", premio.ExperienciaObtenida)
                    put("UrlIcono", premio.UrlIcono)
                    put("PremioDesbloqueado", premio.PremioDesbloqueado)
                    put("Categoria", premio.Categoria)
                    put("ClaveRecurso", premio.ClaveRecurso)
                    put("Equipado", premio.Equipado)
                    put("IdUsuario", premio.IdUsuario)
                })
            }
            put("premios", arrPremios)
        }

        val zipTemp = File(context.cacheDir, "temp_backup_${System.currentTimeMillis()}.zip")
        ZipOutputStream(FileOutputStream(zipTemp)).use { zos ->
            zos.putNextEntry(ZipEntry("respaldo.json"))
            zos.write(rootJson.toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            if (conImagenes) {
                tarjetas.forEach { tarjeta ->
                    val rutaOriginal = tarjeta.UrlImg
                    if (!rutaOriginal.isNullOrBlank()) {
                        val fileImg = File(rutaOriginal)
                        if (fileImg.exists()) {
                            val entryName = "imagenes/${tarjeta.IdTarjeta}_${fileImg.name}"
                            zos.putNextEntry(ZipEntry(entryName))
                            FileInputStream(fileImg).use { fis ->
                                fis.copyTo(zos)
                            }
                            zos.closeEntry()
                        }
                    }
                }
            }
        }

        return zipTemp
    }
}