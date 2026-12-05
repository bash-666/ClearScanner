package com.clearscanner.app.scanner

import android.graphics.Bitmap
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

object EdgeDetector {

    fun autoCrop(src: Bitmap): Bitmap {
        val corners = detectCorners(src) ?: return src
        return try {
            val mat = Mat()
            Utils.bitmapToMat(src, mat)
            val ordered = corners
            val width = maxOf(
                distance(ordered[0], ordered[1]),
                distance(ordered[2], ordered[3])
            ).toInt().coerceAtLeast(100)
            val height = maxOf(
                distance(ordered[0], ordered[3]),
                distance(ordered[1], ordered[2])
            ).toInt().coerceAtLeast(100)
            val dst = MatOfPoint2f(
                Point(0.0, 0.0),
                Point(width.toDouble(), 0.0),
                Point(width.toDouble(), height.toDouble()),
                Point(0.0, height.toDouble())
            )
            val srcPts = MatOfPoint2f(*ordered)
            val transform = Imgproc.getPerspectiveTransform(srcPts, dst)
            val warped = Mat()
            Imgproc.warpPerspective(mat, warped, transform, Size(width.toDouble(), height.toDouble()))
            val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            Utils.matToBitmap(warped, result)
            mat.release(); warped.release(); transform.release(); srcPts.release(); dst.release()
            result
        } catch (e: Throwable) {
            src
        }
    }

    fun detectCorners(src: Bitmap): Array<Point>? {
        for ((low, high) in listOf(Pair(75.0, 200.0), Pair(50.0, 150.0), Pair(30.0, 100.0))) {
            val found = detectCornersWithThreshold(src, low, high)
            if (found != null) return found
        }
        // Last resort: adaptive threshold (works on low-contrast pages)
        return detectCornersAdaptive(src)
    }

    private fun detectCornersAdaptive(src: Bitmap): Array<Point>? {
        return try {
            val mat = Mat()
            Utils.bitmapToMat(src, mat)
            val gray = Mat()
            Imgproc.cvtColor(mat, gray, Imgproc.COLOR_RGBA2GRAY)
            val blur = Mat()
            Imgproc.GaussianBlur(gray, blur, Size(5.0, 5.0), 0.0)
            val th = Mat()
            Imgproc.adaptiveThreshold(blur, th, 255.0, Imgproc.ADAPTIVE_THRESH_GAUSSIAN_C, Imgproc.THRESH_BINARY_INV, 21, 10.0)
            val contours = mutableListOf<MatOfPoint>()
            val hierarchy = Mat()
            Imgproc.findContours(th, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)
            val result = findBestQuad(contours, src.width.toDouble() * src.height.toDouble())
            mat.release(); gray.release(); blur.release(); th.release(); hierarchy.release()
            result
        } catch (e: Throwable) {
            null
        }
    }

    // Try EVERY contour (biggest first), several approximation epsilons,
    // and keep the first quad that looks like a page. The old code only
    // tried the single largest contour, so an open book / patterned
    // background always failed and the frame stayed at its default.
    private fun findBestQuad(contours: List<MatOfPoint>, imgArea: Double): Array<Point>? {
        val sorted = contours.sortedByDescending { Imgproc.contourArea(it) }
        for (contour in sorted) {
            val area = Imgproc.contourArea(contour)
            if (area < imgArea * 0.15) break
            val peri = Imgproc.arcLength(MatOfPoint2f(*contour.toArray()), true)
            for (eps in listOf(0.02, 0.03, 0.015, 0.04)) {
                val approx = MatOfPoint2f()
                Imgproc.approxPolyDP(MatOfPoint2f(*contour.toArray()), approx, eps * peri, true)
                val points = approx.toArray()
                approx.release()
                if (points.size != 4) continue
                val quadArea = Imgproc.contourArea(MatOfPoint(*points))
                if (quadArea < imgArea * 0.15 || quadArea > imgArea * 0.98) continue
                val xs = points.map { it.x }
                val ys = points.map { it.y }
                val quadW = (xs.maxOrNull() ?: 0.0) - (xs.minOrNull() ?: 0.0)
                val quadH = (ys.maxOrNull() ?: 0.0) - (ys.minOrNull() ?: 0.0)
                if (quadW <= 0 || quadH <= 0) continue
                val aspect = quadW / quadH
                if (aspect < 0.3 || aspect > 3.0) continue
                return orderPoints(points)
            }
        }
        return null
    }

    private fun detectCornersWithThreshold(src: Bitmap, low: Double, high: Double): Array<Point>? {
        return try {
            val mat = Mat()
            Utils.bitmapToMat(src, mat)
            val gray = Mat()
            Imgproc.cvtColor(mat, gray, Imgproc.COLOR_RGBA2GRAY)
            val blur = Mat()
            Imgproc.GaussianBlur(gray, blur, Size(5.0, 5.0), 0.0)
            val edges = Mat()
            Imgproc.Canny(blur, edges, low, high)
            // Close small gaps in the page border so the contour is complete
            val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(5.0, 5.0))
            Imgproc.morphologyEx(edges, edges, Imgproc.MORPH_CLOSE, kernel)
            kernel.release()
            val contours = mutableListOf<MatOfPoint>()
            val hierarchy = Mat()
            Imgproc.findContours(edges, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)
            val imgArea = src.width.toDouble() * src.height.toDouble()
            val result = findBestQuad(contours, imgArea)
            mat.release(); gray.release(); blur.release(); edges.release(); hierarchy.release()
            result
        } catch (e: Throwable) {
            null
        }
    }

    private fun orderPoints(pts: Array<Point>): Array<Point> {
        val sortedByX = pts.sortedBy { it.x }
        val left = sortedByX.take(2).sortedBy { it.y }
        val right = sortedByX.takeLast(2).sortedBy { it.y }
        return arrayOf(left[0], right[0], right[1], left[1])
    }

    private fun distance(a: Point, b: Point): Double {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }
}
