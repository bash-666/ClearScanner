package com.clearscanner.app.scanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint

object ImageFilters {

    fun grayscale(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint()
        val cm = ColorMatrix()
        cm.setSaturation(0f)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    fun blackWhite(src: Bitmap): Bitmap {
        val gray = grayscale(src)
        val out = Bitmap.createBitmap(gray.width, gray.height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(gray.width * gray.height)
        gray.getPixels(pixels, 0, gray.width, 0, 0, gray.width, gray.height)
        for (i in pixels.indices) {
            val p = pixels[i]
            val r = android.graphics.Color.red(p)
            val g = android.graphics.Color.green(p)
            val b = android.graphics.Color.blue(p)
            val lum = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
            val v = if (lum > 160) 255 else 0
            pixels[i] = android.graphics.Color.rgb(v, v, v)
        }
        out.setPixels(pixels, 0, gray.width, 0, 0, gray.width, gray.height)
        gray.recycle()
        return out
    }

    fun enhanceContrast(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint()
        val cm = ColorMatrix(
            floatArrayOf(
                1.25f, 0f, 0f, 0f, -20f,
                0f, 1.25f, 0f, 0f, -20f,
                0f, 0f, 1.25f, 0f, -20f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    fun colorEnhance(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint()
        val cm = ColorMatrix()
        cm.setSaturation(1.35f)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    fun docFilter(src: Bitmap): Bitmap {
        // Doc mode: boost contrast + slight sharpen via blackWhite threshold tuned
        val gray = grayscale(src)
        val out = Bitmap.createBitmap(gray.width, gray.height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(gray.width * gray.height)
        gray.getPixels(pixels, 0, gray.width, 0, 0, gray.width, gray.height)
        for (i in pixels.indices) {
            val p = pixels[i]
            val lum = android.graphics.Color.red(p)
            val v = if (lum > 140) 255 else 0
            pixels[i] = android.graphics.Color.rgb(v, v, v)
        }
        out.setPixels(pixels, 0, gray.width, 0, 0, gray.width, gray.height)
        gray.recycle()
        return out
    }

    fun magicFilter(src: Bitmap): Bitmap {
        // Claro / magic wand: brightness + contrast + saturation boost
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint()
        val cm = ColorMatrix(
            floatArrayOf(
                1.18f, 0f, 0f, 0f, 12f,
                0f, 1.18f, 0f, 0f, 12f,
                0f, 0f, 1.18f, 0f, 12f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.setSaturation(1.2f)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    fun adjust(src: Bitmap, brightness: Int, contrast: Int, saturation: Int): Bitmap {
        val b = brightness.toFloat()
        val c = 1f + contrast / 100f
        val s = 1f + saturation / 100f
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint()
        val cm = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, b,
                0f, c, 0f, 0f, b,
                0f, 0f, c, 0f, b,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.setSaturation(s)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }
}
