package com.clearscanner.app.scanner

import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// Descarga de archivos de modelos de IA (U²-Net-p, datos de Tesseract)
// con progreso, para que el menú de Herramientas IA muestre el avance.
// Sin progreso (onProgress = null) se usa igual desde OCR.
object ModelDownloader {

    // Descarga url en dest. onProgress(downloaded, total) se llama por
    // cada bloque; total es -1 si el servidor no lo informa.
    fun download(url: String, dest: File, onProgress: ((downloaded: Long, total: Long) -> Unit)? = null) {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 120000
        conn.connect()
        if (conn.responseCode != 200) throw Exception("Descarga falló (${conn.responseCode})")
        val total = conn.contentLengthLong
        var downloaded = 0L
        conn.inputStream.use { input ->
            dest.outputStream().use { output ->
                val buf = ByteArray(8192)
                var n: Int
                while (input.read(buf).also { n = it } != -1) {
                    output.write(buf, 0, n)
                    downloaded += n
                    onProgress?.invoke(downloaded, total)
                }
            }
        }
    }
}
