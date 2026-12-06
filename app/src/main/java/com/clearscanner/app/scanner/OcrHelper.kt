package com.clearscanner.app.scanner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object OcrHelper {

    // Un solo reconocedor para toda la sesión, nunca se cierra, y todas
    // las lecturas pasan por el mismo Mutex. El error interno de ML Kit
    // ("Attempt to read from field ... on a null object reference") salía
    // al crear un cliente por página, al cerrar el cliente mientras una
    // lectura seguía en curso y al llamar process() dos veces a la vez.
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
                processOnce(recognizer, prepared)
            } catch (_: Throwable) {
                // Reintento con la imagen más pequeña: en algunos equipos el
                // modelo interno falla con imágenes grandes o poca memoria.
                val small = prepareForOcr(bitmap, 1200)
                try {
                    processOnce(recognizer, small)
                } finally {
                    if (small !== bitmap && small !== prepared) small.recycle()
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

    suspend fun extractAll(pages: List<File>): String {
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
                sb.append("[No se pudo leer el texto de esta página. Inténtalo de nuevo.]")
            }
            sb.append("\n\n")
        }
        return sb.toString()
    }
}
