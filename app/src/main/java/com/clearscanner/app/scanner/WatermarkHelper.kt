package com.clearscanner.app.scanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface

object WatermarkHelper {

    fun applyTextWatermark(
        src: Bitmap,
        text: String,
        typeface: Typeface,
        sizePx: Float,
        color: Int,
        opacity: Int,
        rotationDeg: Float,
        cols: Int,
        rows: Int
    ): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val paint = Paint().apply {
            this.typeface = typeface
            textSize = sizePx
            this.color = color
            alpha = (opacity * 255 / 100).coerceIn(0, 255)
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        val cellW = out.width / cols.toFloat()
        val cellH = out.height / rows.toFloat()
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cx = cellW * (c + 0.5f)
                val cy = cellH * (r + 0.5f)
                canvas.save()
                canvas.rotate(rotationDeg, cx, cy)
                canvas.drawText(text, cx, cy, paint)
                canvas.restore()
            }
        }
        return out
    }

    fun applyImageWatermark(
        src: Bitmap,
        watermark: Bitmap,
        opacity: Int,
        rotationDeg: Float,
        cols: Int,
        rows: Int
    ): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val paint = Paint().apply {
            alpha = (opacity * 255 / 100).coerceIn(0, 255)
            isAntiAlias = true
        }
        val cellW = out.width / cols.toFloat()
        val cellH = out.height / rows.toFloat()
        val wmW = (cellW * 0.6f).toInt()
        val wmH = (watermark.height * wmW / watermark.width).toInt()
        val scaled = Bitmap.createScaledBitmap(watermark, wmW, wmH, true)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cx = cellW * (c + 0.5f)
                val cy = cellH * (r + 0.5f)
                canvas.save()
                canvas.rotate(rotationDeg, cx, cy)
                canvas.drawBitmap(scaled, cx - wmW / 2f, cy - wmH / 2f, paint)
                canvas.restore()
            }
        }
        scaled.recycle()
        return out
    }

    fun typefaceFor(name: String): Typeface {
        return when (name) {
            "Monospace" -> Typeface.MONOSPACE
            "Monospace - Bold" -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            "Monospace - Bold Italic" -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD_ITALIC)
            "Monospace - Italic" -> Typeface.create(Typeface.MONOSPACE, Typeface.ITALIC)
            "Sans Serif" -> Typeface.SANS_SERIF
            "Sans Serif - Bold" -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            "Sans Serif - Bold, Italic" -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
            "Sans Serif - Italic" -> Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            "Serif" -> Typeface.SERIF
            "Serif - Bold" -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            "Serif - Bold Italic" -> Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            "Serif - Italic" -> Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            else -> Typeface.SANS_SERIF
        }
    }

    val FONT_NAMES = listOf(
        "Monospace",
        "Monospace - Bold",
        "Monospace - Bold Italic",
        "Monospace - Italic",
        "Sans Serif",
        "Sans Serif - Bold",
        "Sans Serif - Bold, Italic",
        "Sans Serif - Italic",
        "Serif",
        "Serif - Bold",
        "Serif - Bold Italic",
        "Serif - Italic"
    )
}
