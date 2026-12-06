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
        // Foto: oscurece un poco y sube el contraste para resaltar los detalles
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint()
        val cm = ColorMatrix(
            floatArrayOf(
                1.25f, 0f, 0f, 0f, -12f,
                0f, 1.25f, 0f, 0f, -12f,
                0f, 0f, 1.25f, 0f, -12f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val sat = ColorMatrix()
        sat.setSaturation(1.15f)
        cm.postConcat(sat)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    fun colorEnhance(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint()
        val cm = ColorMatrix()
        cm.setSaturation(1.4f)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    // Iguala la luz de TODA la hoja: estima el fondo (la iluminación) con
    // un desenfoque grande sobre una copia pequeña y divide la imagen entre
    // ese fondo. Así el filtro no solo aclara donde ya había luz, sino que
    // toda la hoja queda pareja. Si OpenCV falla, devuelve la imagen tal cual.
    private fun flattenLight(src: Bitmap): Bitmap {
        return try {
            val mat = org.opencv.core.Mat()
            org.opencv.android.Utils.bitmapToMat(src, mat)
            val gray = org.opencv.core.Mat()
            org.opencv.imgproc.Imgproc.cvtColor(mat, gray, org.opencv.imgproc.Imgproc.COLOR_RGBA2GRAY)
            val scale = 400.0 / maxOf(gray.cols(), gray.rows())
            val small = org.opencv.core.Mat()
            org.opencv.imgproc.Imgproc.resize(gray, small, org.opencv.core.Size(gray.cols() * scale, gray.rows() * scale))
            val blurred = org.opencv.core.Mat()
            org.opencv.imgproc.Imgproc.GaussianBlur(small, blurred, org.opencv.core.Size(0.0, 0.0), 15.0)
            val bg = org.opencv.core.Mat()
            org.opencv.imgproc.Imgproc.resize(blurred, bg, org.opencv.core.Size(gray.cols().toDouble(), gray.rows().toDouble()))
            // No dividir entre valores muy bajos: amplificaría el ruido
            val bgMin = org.opencv.core.Mat(bg.size(), bg.type(), org.opencv.core.Scalar(60.0))
            org.opencv.core.Core.max(bg, bgMin, bgMin)
            val srcF = org.opencv.core.Mat()
            mat.convertTo(srcF, org.opencv.core.CvType.CV_32FC4)
            val bgF = org.opencv.core.Mat()
            bgMin.convertTo(bgF, org.opencv.core.CvType.CV_32FC1)
            val bg4 = org.opencv.core.Mat()
            org.opencv.core.Core.merge(listOf(bgF, bgF, bgF, bgF), bg4)
            val divided = org.opencv.core.Mat()
            org.opencv.core.Core.divide(srcF, bg4, divided, 220.0)
            val out8 = org.opencv.core.Mat()
            divided.convertTo(out8, org.opencv.core.CvType.CV_8UC4)
            val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
            org.opencv.android.Utils.matToBitmap(out8, out)
            mat.release(); gray.release(); small.release(); blurred.release(); bg.release()
            bgMin.release(); srcF.release(); bgF.release(); bg4.release(); divided.release(); out8.release()
            out
        } catch (_: Throwable) {
            src
        }
    }

    // Curva de documento: el papel queda blanco y la tinta oscura. La
    // tinta de bolígrafo es clara (150-200), así que un estirado lineal
    // la mandaba a blanco y la "quemaba". Esta curva deja el papel arriba
    // (casi no se mueve) y oscurece los tonos medios donde vive la tinta.
    // Se aplica por luminancia para no cambiar los colores de la tinta.
    private fun docCurveLut(black: Double, white: Double, gamma: Double): IntArray {
        val lut = IntArray(256)
        for (v in 0..255) {
            lut[v] = when {
                v <= black -> 0
                v >= white -> 255
                else -> {
                    val tt = (v - black) / (white - black)
                    (255.0 * Math.pow(tt, gamma)).toInt().coerceIn(0, 255)
                }
            }
        }
        return lut
    }

    private fun applyCurve(src: Bitmap, lut: IntArray): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val px = pixels[i]
            val r = android.graphics.Color.red(px)
            val g = android.graphics.Color.green(px)
            val b = android.graphics.Color.blue(px)
            val lum = 0.299 * r + 0.587 * g + 0.114 * b
            val newLum = lut[lum.toInt().coerceIn(0, 255)]
            val f = if (lum > 1.0) newLum / lum else 0.0
            pixels[i] = android.graphics.Color.rgb(
                (r * f).toInt().coerceIn(0, 255),
                (g * f).toInt().coerceIn(0, 255),
                (b * f).toInt().coerceIn(0, 255)
            )
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    fun docFilter(src: Bitmap): Bitmap {
        // Doc: primero iguala la luz de toda la hoja y luego aplica la
        // curva (negro 60, blanco 225, gamma 1.5). El papel queda blanco
        // y la tinta clara de bolígrafo se oscurece en vez de quemarse.
        val flat = flattenLight(src)
        val out = applyCurve(flat, docCurveLut(60.0, 225.0, 1.5))
        if (flat !== src) flat.recycle()
        return out
    }

    fun magicFilter(src: Bitmap): Bitmap {
        // Claro: igual que Doc pero más fuerte (negro 80, blanco 220,
        // gamma 1.8). El papel queda blanco puro y la tinta aún más oscura.
        val flat = flattenLight(src)
        val out = applyCurve(flat, docCurveLut(80.0, 220.0, 1.8))
        if (flat !== src) flat.recycle()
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
        // setSaturation() replaces the whole matrix, so concat instead of overwriting
        val sat = ColorMatrix()
        sat.setSaturation(s)
        cm.postConcat(sat)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }
}
