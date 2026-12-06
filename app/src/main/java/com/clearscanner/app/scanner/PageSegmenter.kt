package com.clearscanner.app.scanner

import android.graphics.Bitmap
import com.microsoft.onnxruntime.OnnxTensor
import com.microsoft.onnxruntime.OrtEnvironment
import com.microsoft.onnxruntime.OrtSession
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import java.io.File

// U²-Net-p: modelo local que encuentra LA HOJA como un objeto (no sus
// líneas internas), así el marco verde ya no se confunde con las tablas
// ni con los dibujos de la tela. Modelo ONNX de 4.7 MB, se descarga una
// vez y luego corre 100% en el teléfono (ONNX Runtime).
object PageSegmenter {

    const val MODEL_URL = "https://github.com/danielgatis/rembg/releases/download/v0.0.0/u2netp.onnx"
    const val MODEL_MIN_SIZE = 4_000_000L

    fun modelFile(modelsDir: File): File = File(modelsDir, "u2netp.onnx")

    fun isModelReady(modelsDir: File): Boolean {
        val f = modelFile(modelsDir)
        return f.exists() && f.length() >= MODEL_MIN_SIZE
    }

    // Devuelve las 4 esquinas de la hoja (TL, TR, BR, BL) en píxeles del
    // bitmap original, o null si no se encontró una hoja clara.
    fun detectPageCorners(bitmap: Bitmap, modelFile: File): Array<Point>? {
        if (!modelFile.exists()) return null
        val env = OrtEnvironment.getEnvironment()
        var session: OrtSession? = null
        try {
            session = env.createSession(modelFile.absolutePath)
            // Entrada 320x320 RGB normalizada (media/desv. ImageNet), NCHW
            val input = FloatArray(1 * 3 * 320 * 320)
            val small = Bitmap.createScaledBitmap(bitmap, 320, 320, true)
            val pixels = IntArray(320 * 320)
            small.getPixels(pixels, 0, 320, 0, 0, 320, 320)
            small.recycle()
            val mean = floatArrayOf(0.485f, 0.456f, 0.406f)
            val std = floatArrayOf(0.229f, 0.224f, 0.225f)
            for (i in pixels.indices) {
                val p = pixels[i]
                val r = ((p shr 16) and 0xFF) / 255f
                val g = ((p shr 8) and 0xFF) / 255f
                val b = (p and 0xFF) / 255f
                input[i] = (r - mean[0]) / std[0]
                input[320 * 320 + i] = (g - mean[1]) / std[1]
                input[2 * 320 * 320 + i] = (b - mean[2]) / std[2]
            }
            val tensor = OnnxTensor.createTensor(env, input, longArrayOf(1, 3, 320, 320))
            val result = session.run(mapOf("input" to tensor))
            tensor.close()
            val out = result.get(0).value
            result.close()
            // La salida d0 es [1,1,320,320]: aplanar a 320x320
            val flat = flattenFloatArray(out) ?: return null
            if (flat.size != 320 * 320) return null
            var min = Float.MAX_VALUE
            var max = -Float.MAX_VALUE
            for (v in flat) {
                if (v < min) min = v
                if (v > max) max = v
            }
            if (max - min < 1e-6f) return null
            // Máscara binaria (umbral 0.5) y escalar al tamaño original
            val maskBytes = ByteArray(320 * 320)
            for (i in flat.indices) {
                val n = (flat[i] - min) / (max - min)
                maskBytes[i] = if (n > 0.5f) 255.toByte() else 0.toByte()
            }
            val maskSmall = Mat(320, 320, CvType.CV_8UC1)
            maskSmall.put(0, 0, maskBytes)
            val mask = Mat()
            Imgproc.resize(maskSmall, mask, Size(bitmap.width.toDouble(), bitmap.height.toDouble()), 0.0, 0.0, Imgproc.INTER_NEAREST)
            maskSmall.release()
            // Contorno mayor -> aproximar a 4 puntos
            val contours = mutableListOf<MatOfPoint>()
            Imgproc.findContours(mask, contours, Mat(), Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE)
            mask.release()
            var best: MatOfPoint? = null
            var bestArea = 0.0
            for (c in contours) {
                val a = Imgproc.contourArea(c)
                if (a > bestArea) {
                    bestArea = a
                    best = c
                }
            }
            val contour = best ?: return null
            val peri = Imgproc.arcLength(MatOfPoint2f(*contour.toArray()), true)
            val approx = MatOfPoint2f()
            Imgproc.approxPolyDP(MatOfPoint2f(*contour.toArray()), approx, 0.02 * peri, true)
            val pts = approx.toArray()
            if (pts.size != 4) return null
            // Rechazar si cubre casi toda la imagen (no es una hoja, es el fondo)
            val area = kotlin.math.abs(Imgproc.contourArea(MatOfPoint(*pts)))
            val imgArea = bitmap.width.toDouble() * bitmap.height.toDouble()
            if (area < 0.10 * imgArea || area > 0.98 * imgArea) return null
            return orderCorners(pts)
        } catch (_: Exception) {
            return null
        } finally {
            try {
                session?.close()
            } catch (_: Exception) {
            }
        }
    }

    // Aplana el valor de salida de ONNX (arrays anidados) a un FloatArray
    private fun flattenFloatArray(v: Any?): FloatArray? {
        val out = mutableListOf<Float>()
        fun walk(x: Any?) {
            when (x) {
                is FloatArray -> for (f in x) out.add(f)
                is Array<*> -> for (e in x) walk(e)
                is Float -> out.add(x)
                is Number -> out.add(x.toFloat())
                else -> return
            }
        }
        walk(v)
        return if (out.isEmpty()) null else out.toFloatArray()
    }

    // Ordena 4 puntos a TL, TR, BR, BL (suma/diferencia de coordenadas)
    private fun orderCorners(pts: Array<Point>): Array<Point> {
        val tl = pts.minByOrNull { it.x + it.y }!!
        val br = pts.maxByOrNull { it.x + it.y }!!
        val tr = pts.maxByOrNull { it.x - it.y }!!
        val bl = pts.minByOrNull { it.x - it.y }!!
        return arrayOf(tl, tr, br, bl)
    }
}
