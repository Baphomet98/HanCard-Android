package com.baphomet.aplicacionv2.model

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.max
import com.baphomet.aplicacionv2.BuildConfig

data class ResultadoImagenApi(
    val id: String,
    val urlMiniatura: String, // previewURL para la cuadrícula
    val urlDescarga: String,  // webformatURL (640px) para guardar localmente
    val autor: String
)

class GestorImagenesLocal(private val context: Context) {

    // Pega aquí tu API Key de Pixabay
    private val PIXABAY_API_KEY = BuildConfig.PIXABAY_API_KEY

    // Subcarpeta aislada por ID de mazo: .../files/img/mazo_1
    private fun obtenerCarpetaMazo(idMazo: Int): File {
        val carpeta = File(context.filesDir, "img/mazo_$idMazo")
        if (!carpeta.exists()) {
            carpeta.mkdirs()
        }
        return carpeta
    }

    // 1. Buscar imágenes en Pixabay API (soporta búsqueda directa en español)
    suspend fun buscarEnPixabay(query: String): Result<List<ResultadoImagenApi>> =
        withContext(Dispatchers.IO) {
            try {
                val queryCodificada = URLEncoder.encode(query.trim(), "UTF-8")
                val endpoint =
                    "https://pixabay.com/api/?key=$PIXABAY_API_KEY&q=$queryCodificada&lang=es&image_type=all&per_page=12&safesearch=true"

                val conexion = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                }

                val code = conexion.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    conexion.disconnect()
                    return@withContext Result.failure(Exception("Error Pixabay HTTP $code"))
                }

                val respuestaTexto = conexion.inputStream.bufferedReader().use { it.readText() }
                conexion.disconnect()

                val jsonRoot = JSONObject(respuestaTexto)
                val hitsArray = jsonRoot.getJSONArray("hits")
                val lista = mutableListOf<ResultadoImagenApi>()

                for (i in 0 until hitsArray.length()) {
                    val item = hitsArray.getJSONObject(i)
                    lista.add(
                        ResultadoImagenApi(
                            id = item.getInt("id").toString(),
                            urlMiniatura = item.getString("previewURL"),
                            urlDescarga = item.getString("webformatURL"),
                            autor = item.getString("user")
                        )
                    )
                }
                Result.success(lista)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    // 2. Descargar, redimensionar a máx. 512px, comprimir a WebP (75%) y guardar en img/mazo_{idMazo}
    suspend fun descargarYGuardarEnCarpetaMazo(urlRemota: String, idMazo: Int): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val carpetaMazo = obtenerCarpetaMazo(idMazo)
                val archivoDestino = File(carpetaMazo, "img_${System.currentTimeMillis()}.webp")

                val conexion = (URL(urlRemota).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 15_000
                }

                val bitmapOriginal = conexion.inputStream.use { input ->
                    BitmapFactory.decodeStream(input)
                }
                conexion.disconnect()

                if (bitmapOriginal == null) {
                    return@withContext Result.failure(Exception("No se pudo decodificar la imagen"))
                }

                val bitmapFinal = redimensionarProporcional(bitmapOriginal, maxLado = 512)

                FileOutputStream(archivoDestino).use { output ->
                    val formatoWebp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Bitmap.CompressFormat.WEBP_LOSSY
                    } else {
                        @Suppress("DEPRECATION")
                        Bitmap.CompressFormat.WEBP
                    }
                    bitmapFinal.compress(formatoWebp, 75, output)
                }

                if (bitmapFinal !== bitmapOriginal) {
                    bitmapFinal.recycle()
                }
                bitmapOriginal.recycle()

                Result.success(archivoDestino.absolutePath)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun redimensionarProporcional(bitmap: Bitmap, maxLado: Int): Bitmap {
        val ancho = bitmap.width
        val alto = bitmap.height
        val ladoMayor = max(ancho, alto)
        if (ladoMayor <= maxLado) return bitmap

        val escala = maxLado.toFloat() / ladoMayor.toFloat()
        val nuevoAncho = (ancho * escala).toInt()
        val nuevoAlto = (alto * escala).toInt()
        return Bitmap.createScaledBitmap(bitmap, nuevoAncho, nuevoAlto, true)
    }

    // Borra un archivo individual al editar/reemplazar imagen o eliminar tarjeta
    fun eliminarArchivoLocal(rutaLocal: String?) {
        if (rutaLocal.isNullOrBlank()) return
        try {
            val archivo = File(rutaLocal)
            if (archivo.exists()) archivo.delete()
        } catch (_: Exception) {
        }
    }

    // Borra toda la subcarpeta img/mazo_{idMazo} si se elimina el mazo completo
    fun eliminarCarpetaDeMazo(idMazo: Int) {
        try {
            val carpeta = File(context.filesDir, "img/mazo_$idMazo")
            if (carpeta.exists()) carpeta.deleteRecursively()
        } catch (_: Exception) {
        }
    }
}