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

    suspend fun extractText(imageFile: File): String {
        val bitmap = BitmapFactory.decodeFile(imageFile.absolutePath) ?: return ""
        return try {
            extractText(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun extractText(bitmap: Bitmap): String {
        return ocrMutex.withLock {
            val prepared = prepareForOcr(bitmap)
            try {
                try {
                    processOnce(recognizer, prepared)
                } catch (_: Throwable) {
                    // Reintento con la imagen más pequeña: en algunos equipos el
                    // modelo interno falla con imágenes grandes o poca memoria.
                    val small = prepareForOcr(bitmap, 1200)
                    try {
                        processOnce(recognizer, small)
                    } catch (_: Throwable) {
                        // Último intento: cliente nuevo. Si el compartido quedó
                        // en mal estado, uno recién creado puede funcionar.
                        val fresh = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                        try {
                            processOnce(fresh, small)
                        } catch (_: Throwable) {
                            // El modelo de Play Services se descarga en el
                            // primer uso: esperar a que termine y probar una
                            // vez más antes de rendirse.
                            delay(8000)
                            val fresh2 = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                            try {
                                processOnce(fresh2, small)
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
            } finally {
                if (prepared !== bitmap) prepared.recycle()
            }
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

    suspend fun extractAll(pages: List<File>, logFile: File? = null): String {
        val sb = StringBuilder()
        pages.forEachIndexed { i, f ->
            sb.append("--- Página ${i + 1} ---\n")
            try {
                val bitmap = BitmapFactory.decodeFile(f.absolutePath)
                if (bitmap == null) {
                    sb.append("[No se pudo leer la imagen]")
                } else {
                    try {
                        sb.append(extractText(bitmap))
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
