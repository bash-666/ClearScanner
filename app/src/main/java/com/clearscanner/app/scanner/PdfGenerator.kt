package com.clearscanner.app.scanner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

data class PdfPageSize(val name: String, val widthPt: Int, val heightPt: Int)

object PdfGenerator {

    // A4 at 72dpi
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MAX_DIM = 2000

    val PAGE_SIZES = listOf(
        PdfPageSize("A3", 842, 1191),
        PdfPageSize("A4", 595, 842),
        PdfPageSize("A5", 420, 595),
        PdfPageSize("B4", 729, 1032),
        PdfPageSize("B5", 516, 729),
        PdfPageSize("Letter", 612, 792),
        PdfPageSize("Legal", 612, 1008),
        PdfPageSize("Ledger", 1224, 792),
        PdfPageSize("Tabloid", 792, 1224),
        PdfPageSize("Executive", 522, 756),
        PdfPageSize("ANSI C", 1224, 1584),
        PdfPageSize("ANSI D", 1584, 2448),
        PdfPageSize("ANSI E", 2448, 3168),
        PdfPageSize("Business Card", 252, 144),
        PdfPageSize("Folio", 612, 936)
    )

    enum class Orientation { Auto, Vertical, Horizontal }
    enum class ScaleMode { FitPage, FitWidthOrHeight }

    // Quality levels for "Tamaño del archivo": max dimension + JPEG quality proxy
    enum class Quality(val label: String, val maxDim: Int) {
        Actual("Actual", 3000),
        Media("Media", 1400),
        Pequeno("Pequeño", 1100),
        MasPequeno("Más pequeño", 850)
    }

    fun createPdf(pages: List<File>, outFile: File): File {
        return createPdf(pages, outFile, PAGE_SIZES[1], Orientation.Auto, ScaleMode.FitPage, Quality.Actual)
    }

    fun createPdf(
        pages: List<File>,
        outFile: File,
        pageSize: PdfPageSize,
        orientation: Orientation,
        scaleMode: ScaleMode,
        quality: Quality
    ): File {
        val document = PdfDocument()
        val paint = Paint().apply { color = Color.WHITE }

        val isLandscape = when (orientation) {
            Orientation.Vertical -> false
            Orientation.Horizontal -> true
            Orientation.Auto -> pageSize.widthPt > pageSize.heightPt
        }
        val pageW = if (isLandscape) maxOf(pageSize.widthPt, pageSize.heightPt) else minOf(pageSize.widthPt, pageSize.heightPt)
        val pageH = if (isLandscape) minOf(pageSize.widthPt, pageSize.heightPt) else maxOf(pageSize.widthPt, pageSize.heightPt)

        pages.forEachIndexed { index, file ->
            val bitmap = decodeScaled(file, quality.maxDim) ?: return@forEachIndexed
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create()
            val page = document.startPage(pageInfo)
            val canvas: Canvas = page.canvas
            canvas.drawRect(0f, 0f, pageW.toFloat(), pageH.toFloat(), paint)

            val dest = when (scaleMode) {
                ScaleMode.FitPage -> {
                    val scale = minOf(
                        pageW.toFloat() / bitmap.width,
                        pageH.toFloat() / bitmap.height
                    )
                    val w = bitmap.width * scale
                    val h = bitmap.height * scale
                    val left = (pageW - w) / 2f
                    val top = (pageH - h) / 2f
                    android.graphics.RectF(left, top, left + w, top + h)
                }
                ScaleMode.FitWidthOrHeight -> {
                    val scale = maxOf(
                        pageW.toFloat() / bitmap.width,
                        pageH.toFloat() / bitmap.height
                    )
                    val w = bitmap.width * scale
                    val h = bitmap.height * scale
                    val left = (pageW - w) / 2f
                    val top = (pageH - h) / 2f
                    android.graphics.RectF(left, top, left + w, top + h)
                }
            }
            canvas.drawBitmap(bitmap, null, dest, null)
            document.finishPage(page)
            bitmap.recycle()
        }

        FileOutputStream(outFile).use { document.writeTo(it) }
        document.close()
        return outFile
    }

    private fun decodeScaled(file: File, maxDim: Int = MAX_DIM): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }
}
