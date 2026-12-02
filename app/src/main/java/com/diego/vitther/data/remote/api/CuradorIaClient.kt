package com.diego.vitther.data.remote.api

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.diego.vitther.data.repository.CatalogoRemotoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class SugerenciaCuradorIa(
    val nombre: String,
    val franquicia: String,
    val linea: String? = null,
    val edicionLimitada: Boolean = false,
    val valorEstimadoMxn: Int? = null,
    val notaCuratorial: String = "",
    val confianza: String = "alta",
    val fuente: String = "Gemini Vision"
)

object CuradorIaPrefs {
    private const val PREFS_IA = "vitther_ia_prefs"
    private const val KEY_API = "gemini_api_key"

    fun obtenerApiKey(context: Context): String? =
        context.getSharedPreferences(PREFS_IA, Context.MODE_PRIVATE)
            .getString(KEY_API, null)
            ?.trim()
            ?.takeIf { it.isNotBlank() }

    fun guardarApiKey(context: Context, key: String?) {
        val limpia = key?.trim().orEmpty()
        context.getSharedPreferences(PREFS_IA, Context.MODE_PRIVATE)
            .edit()
            .apply {
                if (limpia.isBlank()) remove(KEY_API) else putString(KEY_API, limpia)
            }
            .apply()
    }

    fun tieneApiKey(context: Context): Boolean = obtenerApiKey(context) != null
}

private val jsonIa = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}

/**
 * Extrae y decodifica la respuesta JSON del curador IA soportando bloques ```json ... ```
 * y texto envolvente opcional. Pure Kotlin (sin dependencias Android) para pruebas unitarias.
 */
fun parsearSugerenciaIaJson(raw: String, fuente: String = "Gemini Vision"): SugerenciaCuradorIa {
    var limpio = raw.trim()
    if (limpio.contains("```")) {
        limpio = limpio
            .replace(Regex("^```(?:json)?\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*```$"), "")
            .trim()
    }
    val ini = limpio.indexOf('{')
    val fin = limpio.lastIndexOf('}')
    val soloJson = if (ini >= 0 && fin > ini) limpio.substring(ini, fin + 1) else limpio
    return jsonIa.decodeFromString<SugerenciaCuradorIa>(soloJson).copy(fuente = fuente)
}

object CuradorIaClient {

    private const val GEMINI_ENDPOINT =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"

    suspend fun analizarFotoFigura(
        context: Context,
        fotoFile: File,
        pistaOpcional: String? = null,
        catalogoRemoto: CatalogoRemotoRepository? = null
    ): Result<SugerenciaCuradorIa> = withContext(Dispatchers.IO) {
        val apiKey = CuradorIaPrefs.obtenerApiKey(context)
        if (!apiKey.isNullOrBlank() && fotoFile.exists()) {
            consultarGeminiVision(apiKey, fotoFile, pistaOpcional)
        } else if (!pistaOpcional.isNullOrBlank() && catalogoRemoto != null) {
            consultarRespaldoCatalogo(pistaOpcional, catalogoRemoto)
        } else if (!apiKey.isNullOrBlank() && !fotoFile.exists()) {
            Result.failure(IllegalStateException("Agrega una foto o escribe una pista de búsqueda."))
        } else {
            Result.failure(IllegalStateException("SIN_API_KEY"))
        }
    }

    private fun consultarGeminiVision(
        apiKey: String,
        fotoFile: File,
        pistaOpcional: String?
    ): Result<SugerenciaCuradorIa> = runCatching {
        check(fotoFile.exists()) { "La fotografía seleccionada no está disponible." }
        val base64Jpeg = codificarJpegEscalado(fotoFile, maxLado = 768)

        val prompt = buildString {
            append(
                "Eres un curador experto de museo de figuras coleccionables, estatuas, anime, videojuegos y cómics. " +
                    "Analiza la imagen de esta pieza o caja"
            )
            if (!pistaOpcional.isNullOrBlank()) {
                append(" (pista del coleccionista: \"${pistaOpcional.trim()}\")")
            }
            append(
                " y responde únicamente con un JSON válido con estas claves exactas:\n" +
                    "{\n" +
                    "  \"nombre\": \"nombre completo del personaje o figura\",\n" +
                    "  \"franquicia\": \"serie, anime, videojuego o universo\",\n" +
                    "  \"linea\": \"fabricante o línea probable ej. S.H.Figuarts, Hot Toys, Figma, Funko, Nendoroid, Bandai o null\",\n" +
                    "  \"edicionLimitada\": true/false,\n" +
                    "  \"valorEstimadoMxn\": numero entero estimado en pesos mexicanos MXN o null,\n" +
                    "  \"notaCuratorial\": \"breve ficha elegante de museo en español (1 o 2 oraciones, lista para audioguía)\",\n" +
                    "  \"confianza\": \"alta\" | \"media\" | \"baja\"\n" +
                    "}"
            )
        }

        val partTexto = JSONObject().put("text", prompt)
        val partImagen = JSONObject().put(
            "inline_data",
            JSONObject()
                .put("mime_type", "image/jpeg")
                .put("data", base64Jpeg)
        )
        val payload = JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(partTexto).put(partImagen))
                )
            )
            .put(
                "generationConfig",
                JSONObject()
                    .put("responseMimeType", "application/json")
                    .put("temperature", 0.25)
            )

        val conn = (URL("$GEMINI_ENDPOINT?key=$apiKey").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 8_000
            readTimeout = 20_000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }

        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                it.write(payload.toString())
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            check(code in 200..299) {
                val msg = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                }.getOrNull()
                msg?.takeIf { it.isNotBlank() }
                    ?: "Gemini Vision respondió con código $code."
            }

            val textoModelo = JSONObject(body)
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            parsearSugerenciaIaJson(textoModelo, fuente = "Gemini Vision")
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun consultarRespaldoCatalogo(
        pista: String,
        catalogoRemoto: CatalogoRemotoRepository
    ): Result<SugerenciaCuradorIa> = runCatching {
        val fichas = catalogoRemoto.buscarEnCatalogoOnline(pista).getOrThrow()
        val mejor = fichas.firstOrNull()
            ?: error("No encontramos coincidencias para \"$pista\" en el catálogo.")
        SugerenciaCuradorIa(
            nombre = mejor.nombre,
            franquicia = mejor.franquicia,
            linea = mejor.lineaSugerida,
            edicionLimitada = false,
            valorEstimadoMxn = null,
            notaCuratorial = mejor.notaSugerida,
            confianza = "media",
            fuente = "Catálogo Jikan + Curador Local"
        )
    }

    private fun codificarJpegEscalado(file: File, maxLado: Int): String {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxLado) {
            sample *= 2
        }
        val orig = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: error("No pudimos leer la fotografía.")

        val w = orig.width.coerceAtLeast(1)
        val h = orig.height.coerceAtLeast(1)
        val scale = minOf(maxLado.toFloat() / w, maxLado.toFloat() / h, 1f)
        val escalado = if (scale < 1f) {
            Bitmap.createScaledBitmap(orig, (w * scale).toInt(), (h * scale).toInt(), true)
        } else {
            orig
        }
        val baos = ByteArrayOutputStream()
        try {
            escalado.compress(Bitmap.CompressFormat.JPEG, 82, baos)
            return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        } finally {
            if (escalado !== orig) escalado.recycle()
            orig.recycle()
        }
    }
}
