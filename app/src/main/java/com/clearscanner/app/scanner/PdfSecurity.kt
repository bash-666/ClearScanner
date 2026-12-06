package com.clearscanner.app.scanner

import com.itextpdf.text.pdf.PdfReader
import com.itextpdf.text.pdf.PdfStamper
import com.itextpdf.text.pdf.PdfWriter
import java.io.File
import java.io.OutputStream

object PdfSecurity {

    // Cifra un PDF con contraseña (la misma para abrirlo y como
    // propietario). El stamper cierra el OutputStream al cerrarse.
    fun encryptPdf(input: File, output: OutputStream, password: String) {
        val reader = PdfReader(input.absolutePath)
        val stamper = PdfStamper(reader, output)
        val bytes = password.toByteArray(Charsets.UTF_8)
        stamper.setEncryption(bytes, bytes, PdfWriter.ALLOW_PRINTING, PdfWriter.ENCRYPTION_AES_128)
        stamper.close()
        reader.close()
    }
}
