package com.clearscanner.app.scanner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object OcrHelper {

    suspend fun extractText(imageFile: File): String {
        val bitmap = BitmapFactory.decodeFile(imageFile.absolutePath) ?: return ""
        return try {
            extractText(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    // One recognizer per call, closed afterwards. Creating a new client
    // for every page (and never closing it) crashed ML Kit internally
    // with a NullPointerException ("Attempt to read from field ... on a
    // null object reference").
    suspend fun extractText(bitmap: Bitmap): String {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            return runWithRetry(recognizer, bitmap)
        } finally {
            recognizer.close()
        }
    }

    private suspend fun runWithRetry(recognizer: TextRecognizer, bitmap: Bitmap): String {
        val prepared = prepareForOcr(bitmap)
        return try {
            processOnce(recognizer, prepared)
        } catch (e: Exception) {
            // One retry with a fresh client: the model may not have been ready
            val retryRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                processOnce(retryRecognizer, prepared)
            } finally {
                retryRecognizer.close()
            }
        } finally {
            if (prepared !== bitmap) prepared.recycle()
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
    private fun prepareForOcr(src: Bitmap): Bitmap {
        val maxDim = 2000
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
        // Reuse ONE recognizer for all pages instead of one per page
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            pages.forEachIndexed { i, f ->
                sb.append("--- Página ${i + 1} ---\n")
                try {
                    val bitmap = BitmapFactory.decodeFile(f.absolutePath)
                    if (bitmap == null) {
                        sb.append("[No se pudo leer la imagen]")
                    } else {
                        try {
                            sb.append(runWithRetry(recognizer, bitmap))
                        } finally {
                            bitmap.recycle()
                        }
                    }
                } catch (e: Exception) {
                    sb.append("[No se pudo leer el texto de esta página. Revisa tu conexión a internet e inténtalo de nuevo.]")
                }
                sb.append("\n\n")
            }
        } finally {
            recognizer.close()
        }
        return sb.toString()
    }
}
