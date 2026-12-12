package com.baphomet.aplicacionv2.controlador

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.res.ResourcesCompat
import com.baphomet.aplicacionv2.R
import com.baphomet.aplicacionv2.model.AppDatabase
import com.baphomet.aplicacionv2.model.Mazos
import com.baphomet.aplicacionv2.model.Premios
import com.baphomet.aplicacionv2.model.Tarjeta
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class OpcionTipografiaPdf(
    val claveRecurso: String,
    val nombreVisible: String
)

data class VistaPreviaPdf(
    val mazo: Mazos,
    val archivoPdfTemp: File,
    val nombreSugerido: String,
    val paginasPreview: List<Bitmap>,
    val totalTarjetas: Int
)

class ControladorImpresionPdf(
    private val context: Context,
    private val db: AppDatabase,
    private val scope: CoroutineScope
) {
    var mazoParaConfigurar by mutableStateOf<Mazos?>(null)
    var totalTarjetasValidas by mutableStateOf(0)
    var tipografiasDisponibles by mutableStateOf<List<OpcionTipografiaPdf>>(emptyList())
    var claveTipografiaSeleccionada by mutableStateOf("DEFAULT")

    var vistaPreviaPdf by mutableStateOf<VistaPreviaPdf?>(null)
    var archivoPdfPendienteGuardar by mutableStateOf<File?>(null)

    var procesandoPdf by mutableStateOf(false)
    var mensajeNotificacionPdf by mutableStateOf<String?>(null)

    fun iniciarFlujoImpresion(mazoSeleccionado: Mazos, idUsuario: Int) {
        mensajeNotificacionPdf = null
        procesandoPdf = true

        scope.launch {
            try {
                val resultado = withContext(Dispatchers.IO) {
                    val mazoBd = db.mazoDao().obtenerMazoPorIdSync(mazoSeleccionado.IdMazo)
                        ?: throw IllegalStateException("El mazo seleccionado ya no existe en la base de datos.")

                    val tarjetasValidas = db.tarjetaDao()
                        .obtenerTarjetasPorMazoSync(mazoBd.IdMazo)
                        .filter { it.LadoA.isNotBlank() && it.LadoB.isNotBlank() }

                    if (tarjetasValidas.isEmpty()) {
                        throw IllegalStateException("El mazo \"${mazoBd.NombreMazo}\" no tiene tarjetas con Lado A y Lado B válidos para imprimir.")
                    }

                    val premiosUsuario = db.premioDao().obtenerPremiosUsuarioSync(idUsuario)
                    val desbloqueadas = premiosUsuario
                        .filter { it.Categoria == Premios.CAT_TIPOGRAFIA_TARJETA && it.PremioDesbloqueado }
                        .map { premio ->
                            OpcionTipografiaPdf(
                                claveRecurso = premio.ClaveRecurso,
                                nombreVisible = premio.Nombre
                            )
                        }

                    val opciones = listOf(
                        OpcionTipografiaPdf(claveRecurso = "DEFAULT", nombreVisible = "Estándar (Por defecto)")
                    ) + desbloqueadas

                    Triple(mazoBd, tarjetasValidas.size, opciones)
                }

                procesandoPdf = false
                mazoParaConfigurar = resultado.first
                totalTarjetasValidas = resultado.second
                tipografiasDisponibles = resultado.third
                claveTipografiaSeleccionada = "DEFAULT"
            } catch (e: Exception) {
                procesandoPdf = false
                mensajeNotificacionPdf = e.localizedMessage ?: "No se pudo validar el mazo."
            }
        }
    }

    fun cancelarConfiguracion() {
        mazoParaConfigurar = null
    }

    fun generarYMostrarVistaPreviaPdf() {
        val mazo = mazoParaConfigurar ?: return
        val claveFuente = claveTipografiaSeleccionada
        mazoParaConfigurar = null
        procesandoPdf = true

        scope.launch {
            try {
                val preview = withContext(Dispatchers.IO) {
                    val tarjetasValidas = db.tarjetaDao()
                        .obtenerTarjetasPorMazoSync(mazo.IdMazo)
                        .filter { it.LadoA.isNotBlank() && it.LadoB.isNotBlank() }

                    val pdfFile = construirDocumentoPdf(
                        tarjetas = tarjetasValidas,
                        claveFuente = claveFuente
                    )

                    val bitmaps = renderizarPaginasPdf(pdfFile)
                    val fecha = SimpleDateFormat("ddMMyyyy", Locale.getDefault()).format(Date())
                    val nombreMazoLimpio = mazo.NombreMazo.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                    val nombreArchivo = "${fecha}_${nombreMazoLimpio}.pdf"

                    VistaPreviaPdf(
                        mazo = mazo,
                        archivoPdfTemp = pdfFile,
                        nombreSugerido = nombreArchivo,
                        paginasPreview = bitmaps,
                        totalTarjetas = tarjetasValidas.size
                    )
                }

                procesandoPdf = false
                vistaPreviaPdf = preview
            } catch (e: Exception) {
                procesandoPdf = false
                mensajeNotificacionPdf = "Error al generar el PDF: ${e.localizedMessage}"
            }
        }
    }
    fun cancelarVistaPrevia() {
        vistaPreviaPdf?.let { preview ->
            preview.paginasPreview.forEach { it.recycle() }
            preview.archivoPdfTemp.delete()
        }
        vistaPreviaPdf = null
    }

    fun confirmarPdfParaGuardar(onAbrirSelectorDocumentos: (Intent) -> Unit) {
        val preview = vistaPreviaPdf ?: return
        archivoPdfPendienteGuardar = preview.archivoPdfTemp
        preview.paginasPreview.forEach { it.recycle() }
        vistaPreviaPdf = null

        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/pdf"
            putExtra(Intent.EXTRA_TITLE, preview.nombreSugerido)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val uriDocumentos = DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents",
                    "primary:Documents"
                )
                putExtra(DocumentsContract.EXTRA_INITIAL_URI, uriDocumentos)
            }
        }
        onAbrirSelectorDocumentos(intent)
    }

    fun guardarPdfEnUriSeleccionada(uriDestino: Uri?) {
        val pdfOrigen = archivoPdfPendienteGuardar
        if (uriDestino == null || pdfOrigen == null || !pdfOrigen.exists()) {
            pdfOrigen?.delete()
            archivoPdfPendienteGuardar = null
            return
        }

        procesandoPdf = true
        scope.launch {
            try {
                val nombreFinal = withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uriDestino)?.use { output ->
                        FileInputStream(pdfOrigen).use { input ->
                            input.copyTo(output)
                        }
                    } ?: throw IllegalStateException("No se pudo guardar el archivo PDF en la ruta elegida.")

                    val nombre = obtenerNombreDesdeUri(uriDestino) ?: pdfOrigen.name
                    pdfOrigen.delete()
                    nombre
                }

                archivoPdfPendienteGuardar = null
                procesandoPdf = false
                mensajeNotificacionPdf = "PDF guardado correctamente.\n\n" +
                        "Archivo: $nombreFinal\n" +
                        "Ruta de guardado: Carpeta Documentos (abre tu app 'Archivos' o 'Mis archivos' -> Documentos)."
            } catch (e: Exception) {
                procesandoPdf = false
                mensajeNotificacionPdf = "Error al guardar el PDF: ${e.localizedMessage}"
            }
        }
    }

    private fun obtenerNombreDesdeUri(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index != -1 && cursor.moveToFirst()) cursor.getString(index) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun renderizarPaginasPdf(pdfFile: File): List<Bitmap> {
        val listaBitmaps = mutableListOf<Bitmap>()
        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        val bitmap = Bitmap.createBitmap(
                            page.width * 2,
                            page.height * 2,
                            Bitmap.Config.ARGB_8888
                        )
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        listaBitmaps.add(bitmap)
                    }
                }
            }
        }
        return listaBitmaps
    }

    private fun obtenerTypefacePorClave(clave: String): Typeface {
        val resId = when {
            clave.contains("DO_HYEON", ignoreCase = true) -> R.font.do_hyeon
            clave.contains("EAST_SEA", ignoreCase = true) || clave.contains("DOKDO", ignoreCase = true) -> R.font.east_sea_dokdo
            clave.contains("HI_MELODY", ignoreCase = true) -> R.font.hi_melody
            clave.contains("BRUSH", ignoreCase = true) -> R.font.nanum_brush_script
            clave.contains("PEN", ignoreCase = true) -> R.font.nanum_pen_script
            else -> 0
        }
        return if (resId != 0) {
            try {
                ResourcesCompat.getFont(context, resId) ?: Typeface.DEFAULT
            } catch (_: Exception) {
                Typeface.DEFAULT
            }
        } else {
            Typeface.DEFAULT
        }
    }

    private fun construirDocumentoPdf(
        tarjetas: List<Tarjeta>,
        claveFuente: String
    ): File {
        val documento = PdfDocument()
        val typefaceElegida = obtenerTypefacePorClave(claveFuente)

        val anchoPagina = 612
        val altoPagina = 792
        val margenLateral = 48f
        val espacioEntreColumnas = 17f
        val espacioEntreFilas = 18f

        val columnas = 2
        val filasPorPagina = 3
        val tarjetasPorPagina = columnas * filasPorPagina

        val anchoTarjeta = (anchoPagina - (margenLateral * 2) - espacioEntreColumnas) / columnas
        val inicioYGrid = 66f
        val altoTarjeta = 216f

        val paintPaginacion = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 10.5f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.DEFAULT
        }
        val paintPerimetroCorte = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(90, 90, 90)
            style = Paint.Style.STROKE
            strokeWidth = 1.1f
        }
        val paintLineaDoblez = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(130, 130, 130)
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
            pathEffect = DashPathEffect(floatArrayOf(6f, 5f), 0f)
        }
        val paintEtiqueta = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.GRAY
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        // Tamaño grande por defecto para palabras cortas (se auto-reduce si es una frase larga)
        val paintTextoFrente = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 28f
            typeface = typefaceElegida
        }
        val paintTextoReverso = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 22f
            typeface = typefaceElegida
        }

        val totalPaginas = (tarjetas.size + tarjetasPorPagina - 1) / tarjetasPorPagina

        for (numPagina in 0 until totalPaginas) {
            val pageInfo = PdfDocument.PageInfo.Builder(anchoPagina, altoPagina, numPagina + 1).create()
            val page = documento.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            canvas.drawText(
                "Pág. ${numPagina + 1} / $totalPaginas",
                anchoPagina - margenLateral,
                42f,
                paintPaginacion
            )

            val inicioIdx = numPagina * tarjetasPorPagina
            val finIdx = minOf(inicioIdx + tarjetasPorPagina, tarjetas.size)

            for (i in inicioIdx until finIdx) {
                val posEnPagina = i - inicioIdx
                val fila = posEnPagina / columnas
                val col = posEnPagina % columnas

                val left = margenLateral + col * (anchoTarjeta + espacioEntreColumnas)
                val top = inicioYGrid + fila * (altoTarjeta + espacioEntreFilas)
                val right = left + anchoTarjeta
                val bottom = top + altoTarjeta
                val midY = top + (altoTarjeta / 2f)

                canvas.drawRect(left, top, right, bottom, paintPerimetroCorte)
                canvas.drawLine(left, midY, right, midY, paintLineaDoblez)

                val tarjeta = tarjetas[i]
                val paddingX = 12f
                val anchoTexto = (anchoTarjeta - paddingX * 2).toInt().coerceAtLeast(40)
                val altoMitad = (altoTarjeta / 2f)

                canvas.drawText("FRENTE", left + paddingX, top + 15f, paintEtiqueta)
                dibujarTextoCentradoEnCaja(
                    canvas = canvas,
                    texto = tarjeta.LadoA,
                    paint = paintTextoFrente,
                    x = left + paddingX,
                    yInicioCaja = top + 18f,
                    anchoMax = anchoTexto,
                    altoCaja = altoMitad - 22f
                )

                canvas.drawText("REVERSO", left + paddingX, midY + 15f, paintEtiqueta)
                dibujarTextoCentradoEnCaja(
                    canvas = canvas,
                    texto = tarjeta.LadoB,
                    paint = paintTextoReverso,
                    x = left + paddingX,
                    yInicioCaja = midY + 18f,
                    anchoMax = anchoTexto,
                    altoCaja = altoMitad - 22f
                )
            }

            documento.finishPage(page)
        }

        val archivoSalida = File(context.cacheDir, "temp_print_${System.currentTimeMillis()}.pdf")
        FileOutputStream(archivoSalida).use { fos ->
            documento.writeTo(fos)
        }
        documento.close()

        return archivoSalida
    }

    private fun dibujarTextoCentradoEnCaja(
        canvas: Canvas,
        texto: String,
        paint: TextPaint,
        x: Float,
        yInicioCaja: Float,
        anchoMax: Int,
        altoCaja: Float
    ) {
        val paintAjustado = TextPaint(paint)
        var layout = StaticLayout.Builder
            .obtain(texto, 0, texto.length, paintAjustado, anchoMax)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.1f)
            .setIncludePad(false)
            .build()

        // Reduce progresivamente el tamaño de fuente solo si el texto desborda la altura o el ancho de una palabra larga
        while ((layout.height > altoCaja || hayLineaDesbordada(layout, anchoMax)) && paintAjustado.textSize > 10f) {
            paintAjustado.textSize -= 1f
            layout = StaticLayout.Builder
                .obtain(texto, 0, texto.length, paintAjustado, anchoMax)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0f, 1.1f)
                .setIncludePad(false)
                .build()
        }

        val offsetY = ((altoCaja - layout.height) / 2f).coerceAtLeast(0f)

        canvas.save()
        canvas.translate(x, yInicioCaja + offsetY)
        canvas.clipRect(0f, 0f, anchoMax.toFloat(), altoCaja)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun hayLineaDesbordada(layout: StaticLayout, anchoMax: Int): Boolean {
        for (i in 0 until layout.lineCount) {
            if (layout.getLineWidth(i) > anchoMax) return true
        }
        return false
    }
}