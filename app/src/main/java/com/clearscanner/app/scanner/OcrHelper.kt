package com.clearscanner.app.scanner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object OcrHelper {

    // Un solo reconocedor para toda la sesión, nunca se cierra, y todas
    // las lecturas pasan por el mismo Mutex.
    // 2026-12-06: el ocr_log mostró que el modelo EMPAQUETADO no carga en
    // este equipo (NPE interno de ML Kit: 'o04 rz3.a' en null, incluso con
    // cliente nuevo). Por eso ahora se usa la variante de Play Services,
    // que descarga el modelo una vez y luego reconoce en el equipo.
    private val ocrMutex = Mutex()
    private val recognizer: TextRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun extractText(imageFile: File, tessDir: File? = null, language: String = "spa+eng"): String {
        val bitmap = BitmapFactory.decodeFile(imageFile.absolutePath) ?: return ""
        return try {
            extractText(bitmap, tessDir, language)
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun extractText(bitmap: Bitmap, tessDir: File? = null, language: String = "spa+eng"): String {
        return ocrMutex.withLock {
            val prepared = prepareForOcr(bitmap)
            try {
                try {
                    extractTextMlKit(bitmap, prepared)
                } catch (_: Throwable) {
                    // ML Kit falló en este equipo (su modelo nunca carga,
                    // ni el empaquetado ni el de Play Services): Tesseract
                    // es 100% offline y no depende de Play Services.
                    if (tessDir == null) throw Exception("OCR no disponible")
                    extractTextTesseract(prepared, tessDir, language)
                }
            } finally {
                if (prepared !== bitmap) prepared.recycle()
            }
        }
    }

    // Intentos con ML Kit (compartido -> más pequeño -> cliente nuevo ->
    // esperar descarga -> cliente nuevo). Lanza si todos fallan.
    private suspend fun extractTextMlKit(bitmap: Bitmap, prepared: Bitmap): String {
        try {
            return processOnce(recognizer, prepared)
        } catch (_: Throwable) {
            // Reintento con la imagen más pequeña: en algunos equipos el
            // modelo interno falla con imágenes grandes o poca memoria.
            val small = prepareForOcr(bitmap, 1200)
            try {
                return processOnce(recognizer, small)
            } catch (_: Throwable) {
                // Último intento: cliente nuevo. Si el compartido quedó
                // en mal estado, uno recién creado puede funcionar.
                val fresh = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                try {
                    return processOnce(fresh, small)
                } catch (_: Throwable) {
                    // El modelo de Play Services se descarga en el
                    // primer uso: esperar a que termine y probar una
                    // vez más antes de rendirse.
                    delay(8000)
                    val fresh2 = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    try {
                        return processOnce(fresh2, small)
                    } finally {
                        try { fresh2.close() } catch (_: Exception) { }
                    }
                } finally {
                    try { fresh.close() } catch (_: Exception) { }
                }
            } finally {
                if (small !== bitmap && small !== prepared) small.recycle()
            }
        }
    }

    // ---- Tesseract (respaldo offline) ----
    private var tessApi: com.googlecode.tesseract.android.TessBaseAPI? = null
    private var tessLang: String? = null

    private fun extractTextTesseract(bitmap: Bitmap, tessDir: File, language: String): String {
        val api = ensureTesseract(tessDir, language)
        api.setImage(bitmap)
        val text = api.utF8Text ?: ""
        api.clear()
        return text.trim()
    }

    private fun ensureTesseract(tessDir: File, language: String): com.googlecode.tesseract.android.TessBaseAPI {
        if (tessApi != null && tessLang == language) return tessApi!!
        // Cambió el idioma: cerrar el anterior y arrancar de nuevo
        try { tessApi?.end() } catch (_: Exception) { }
        tessApi = null
        val tessdataDir = File(tessDir, "tessdata").apply { mkdirs() }
        val langs = language.split("+").filter { it.isNotBlank() }
        downloadLanguages(tessdataDir, langs)
        val api = com.googlecode.tesseract.android.TessBaseAPI()
        if (api.init(tessDir.absolutePath, language)) {
            tessApi = api
            tessLang = language
            return api
        }
        // init() falló: los datos pueden estar corruptos o incompletos
        // (una descarga cortada pasa el filtro de tamaño). Borrarlos,
        // descargarlos de nuevo y reintentar una sola vez.
        try { api.end() } catch (_: Exception) { }
        for (lang in langs) File(tessdataDir, "$lang.traineddata").delete()
        downloadLanguages(tessdataDir, langs)
        val api2 = com.googlecode.tesseract.android.TessBaseAPI()
        if (api2.init(tessDir.absolutePath, language)) {
            tessApi = api2
            tessLang = language
            return api2
        }
        try { api2.end() } catch (_: Exception) { }
        // Los datos "fast" pueden no ser compatibles con el Tesseract de
        // tess-two: probar los datos normales (tessdata) y reintentar.
        for (lang in langs) File(tessdataDir, "$lang.traineddata").delete()
        downloadLanguages(tessdataDir, langs, repo = "tessdata")
        val api3 = com.googlecode.tesseract.android.TessBaseAPI()
        if (api3.init(tessDir.absolutePath, language)) {
            tessApi = api3
            tessLang = language
            return api3
        }
        try { api3.end() } catch (_: Exception) { }
        // Último intento: un solo idioma.
        if (language != "spa") {
            val api4 = com.googlecode.tesseract.android.TessBaseAPI()
            if (api4.init(tessDir.absolutePath, "spa")) {
                tessApi = api4
                tessLang = "spa"
                return api4
            }
            try { api4.end() } catch (_: Exception) { }
        }
        val sizes = langs.joinToString(", ") { lang ->
            "$lang=${File(tessdataDir, "$lang.traineddata").length()}"
        }
        throw Exception("Tesseract no se pudo iniciar (tessdata: $sizes)")
    }

    private fun downloadLanguages(tessdataDir: File, langs: List<String>, repo: String = "tessdata_fast") {
        for (lang in langs) {
            val f = File(tessdataDir, "$lang.traineddata")
            if (!f.exists() || f.length() < 500_000) downloadTraineddata(lang, f, repo)
        }
    }

    private fun downloadTraineddata(lang: String, dest: File, repo: String = "tessdata_fast") {
        ModelDownloader.download(
            "https://raw.githubusercontent.com/tesseract-ocr/$repo/main/$lang.traineddata",
            dest
        )
        if (dest.length() < 500_000) {
            dest.delete()
            throw Exception("Descarga de $lang.traineddata incompleta")
        }
    }

    private suspend fun processOnce(recognizer: TextRecognizer, bitmap: Bitmap): String =
        suspendCancellableCoroutine { cont ->
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    cont.resume(visionText.text)
                }
                .addOnFailureListener { e ->
                    cont.resumeWithException(e)
                }
        }

    // ML Kit works best with ARGB_8888 images no larger than ~2000px
    // on the longest side; huge captures made it fail.
    private fun prepareForOcr(src: Bitmap, maxDim: Int = 2000): Bitmap {
        val longest = maxOf(src.width, src.height)
        val scaled = if (longest > maxDim) {
            val scale = maxDim.toFloat() / longest
            Bitmap.createScaledBitmap(
                src,
                (src.width * scale).toInt().coerceAtLeast(1),
                (src.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            src
        }
        return if (scaled.config == Bitmap.Config.ARGB_8888) {
            scaled
        } else {
            val copy = scaled.copy(Bitmap.Config.ARGB_8888, false)
            if (scaled !== src) scaled.recycle()
            copy ?: scaled
        }
    }

    suspend fun extractAll(pages: List<File>, logFile: File? = null, tessDir: File? = null, language: String = "spa+eng", onProgress: ((done: Int, total: Int) -> Unit)? = null): String {
        val sb = StringBuilder()
        pages.forEachIndexed { i, f ->
            sb.append("--- Página ${i + 1} ---\n")
            try {
                val bitmap = BitmapFactory.decodeFile(f.absolutePath)
                if (bitmap == null) {
                    sb.append("[No se pudo leer la imagen]")
                } else {
                    try {
                        sb.append(extractText(bitmap, tessDir, language))
                    } finally {
                        bitmap.recycle()
                    }
                }
            } catch (e: Exception) {
                // Si el modelo aún se está descargando, decírselo claro en
                // vez del mensaje genérico.
                val downloading = e is com.google.mlkit.common.MlKitException ||
                    (e.message?.contains("model", ignoreCase = true) == true)
                sb.append(
                    if (downloading) "[El modelo de texto se está descargando. Conéctate a internet e inténtalo de nuevo en un momento.]"
                    else "[No se pudo leer el texto de esta página. Inténtalo de nuevo.]"
                )
                // Guardar el error REAL en el log para poder diagnosticarlo
                // (el diálogo solo muestra el mensaje amable).
                if (logFile != null) logOcrError(logFile, f.name, e)
            }
            sb.append("\n\n")
            onProgress?.invoke(i + 1, pages.size)
        }
        return sb.toString()
    }

    private fun logOcrError(logFile: File, pageName: String, e: Exception) {
        try {
            val stamp = java.text.SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss", java.util.Locale.US
            ).format(java.util.Date())
            val trace = e.stackTrace.take(6).joinToString("\n") {
                "    at ${it.className}.${it.methodName}(${it.fileName}:${it.lineNumber})"
            }
            logFile.appendText("$stamp $pageName: ${e::class.java.name}: ${e.message}\n$trace\n")
        } catch (_: Exception) { }
    }
}
