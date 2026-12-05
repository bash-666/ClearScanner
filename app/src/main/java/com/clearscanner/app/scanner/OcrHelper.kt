package com.clearscanner.app.scanner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object OcrHelper {

    suspend fun extractText(imageFile: File): String {
        val bitmap = BitmapFactory.decodeFile(imageFile.absolutePath) ?: return ""
        return extractText(bitmap).also { bitmap.recycle() }
    }

    suspend fun extractText(bitmap: Bitmap): String = suspendCancellableCoroutine { cont ->
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val image = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                cont.resume(visionText.text)
            }
            .addOnFailureListener { e ->
                cont.resumeWithException(e)
            }
    }

    suspend fun extractAll(pages: List<File>): String {
        val sb = StringBuilder()
        pages.forEachIndexed { i, f ->
            sb.append("--- Página ${i + 1} ---\n")
            try {
                sb.append(extractText(f))
            } catch (e: Exception) {
                sb.append("[Error OCR: ${e.message}]")
            }
            sb.append("\n\n")
        }
        return sb.toString()
    }
}
