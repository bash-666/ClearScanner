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
            val contours = mutableListOf<MatOfPoint>()
            val hierarchy = Mat()
            Imgproc.findContours(edges, contours, hierarchy, Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE)
            if (contours.isEmpty()) {
                mat.release(); gray.release(); blur.release(); edges.release(); hierarchy.release()
                return null
            }
            val largest = contours.maxByOrNull { Imgproc.contourArea(it) } ?: run {
                mat.release(); gray.release(); blur.release(); edges.release(); hierarchy.release()
                return null
            }
            val peri = Imgproc.arcLength(MatOfPoint2f(*largest.toArray()), true)
            val approx = MatOfPoint2f()
            Imgproc.approxPolyDP(MatOfPoint2f(*largest.toArray()), approx, 0.02 * peri, true)
            val points = approx.toArray()
            if (points.size != 4) {
                mat.release(); gray.release(); blur.release(); edges.release(); hierarchy.release()
                approx.release()
                return null
            }
            // Sanity checks: the quad must cover a real page, not a small patch
            // of the background (that is what cropped the top/bottom before).
            val imgArea = src.width.toDouble() * src.height.toDouble()
            val quadArea = Imgproc.contourArea(MatOfPoint(*points))
            if (quadArea < imgArea * 0.20) {
                mat.release(); gray.release(); blur.release(); edges.release(); hierarchy.release()
                approx.release()
                return null
            }
            val xs = points.map { it.x }
            val ys = points.map { it.y }
            val quadW = (xs.maxOrNull() ?: 0.0) - (xs.minOrNull() ?: 0.0)
            val quadH = (ys.maxOrNull() ?: 0.0) - (ys.minOrNull() ?: 0.0)
            if (quadW <= 0 || quadH <= 0) {
                mat.release(); gray.release(); blur.release(); edges.release(); hierarchy.release()
                approx.release()
                return null
            }
            val aspect = quadW / quadH
            if (aspect < 0.3 || aspect > 3.0) {
                mat.release(); gray.release(); blur.release(); edges.release(); hierarchy.release()
                approx.release()
                return null
            }
            val ordered = orderPoints(points)
            mat.release(); gray.release(); blur.release(); edges.release(); hierarchy.release()
            approx.release()
            ordered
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
