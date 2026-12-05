package com.clearscanner.app.scanner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

object PdfGenerator {

    // A4 at 72dpi
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MAX_DIM = 2000

    fun createPdf(pages: List<File>, outFile: File): File {
        val document = PdfDocument()
        val paint = Paint().apply { color = Color.WHITE }

        pages.forEachIndexed { index, file ->
            val bitmap = decodeScaled(file) ?: return@forEachIndexed
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, index + 1).create()
            val page = document.startPage(pageInfo)
            val canvas: Canvas = page.canvas
            canvas.drawRect(0f, 0f, PAGE_W.toFloat(), PAGE_H.toFloat(), paint)

            // Fit bitmap inside page keeping aspect ratio, centered
            val scale = minOf(
                PAGE_W.toFloat() / bitmap.width,
                PAGE_H.toFloat() / bitmap.height
            )
            val w = bitmap.width * scale
            val h = bitmap.height * scale
            val left = (PAGE_W - w) / 2f
            val top = (PAGE_H - h) / 2f
            val dest = android.graphics.RectF(left, top, left + w, top + h)
            canvas.drawBitmap(bitmap, null, dest, null)
            document.finishPage(page)
            bitmap.recycle()
        }

        FileOutputStream(outFile).use { document.writeTo(it) }
        document.close()
        return outFile
    }

    private fun decodeScaled(file: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_DIM) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }
}
