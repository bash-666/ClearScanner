package com.clearscanner.app.scanner

import android.graphics.Bitmap
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Rect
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
        // 1) Color-aware edges at full preview size
        for ((low, high) in listOf(Pair(75.0, 200.0), Pair(50.0, 150.0), Pair(30.0, 100.0))) {
            val found = detectCornersColorEdges(src, low, high)
            if (found != null) return found
        }
        // 2) Same, on a smaller image: the patterned background blurs out
        // and the page border dominates
        val small = Bitmap.createScaledBitmap(src, 600, (600.0 * src.height / src.width).toInt().coerceAtLeast(1), true)
        try {
            for ((low, high) in listOf(Pair(50.0, 150.0), Pair(30.0, 100.0))) {
                val found = detectCornersColorEdges(small, low, high)
                if (found != null) {
                    val sx = src.width.toDouble() / small.width
                    val sy = src.height.toDouble() / small.height
                    return found.map { Point(it.x * sx, it.y * sy) }.toTypedArray()
                }
            }
        } finally {
            small.recycle()
        }
        // 3) Adaptive threshold fallback
        val adaptive = detectCornersAdaptive(src)
        if (adaptive != null) return adaptive
        // 4) Last resort: bounding box of the biggest contour (better than
        // the default inset frame, it at least hugs the book/page)
        return largestContourRect(src)
    }

    // Grayscale Canny misses page borders where the colors differ but the
    // brightness is similar (blue cover on pink fabric, pink band on pink
    // fabric). Running Canny on every color channel and OR-ing the edge
    // maps catches those borders.
    private fun detectCornersColorEdges(src: Bitmap, low: Double, high: Double): Array<Point>? {
        return try {
            val mat = Mat()
            Utils.bitmapToMat(src, mat)
            val channels = mutableListOf<Mat>()
            Core.split(mat, channels)
            val edges = Mat.zeros(mat.rows(), mat.cols(), CvType.CV_8UC1)
            for (ch in channels) {
                val blur = Mat()
                Imgproc.GaussianBlur(ch, blur, Size(5.0, 5.0), 0.0)
                val chEdges = Mat()
                Imgproc.Canny(blur, chEdges, low, high)
                Core.bitwise_or(edges, chEdges, edges)
                blur.release(); chEdges.release(); ch.release()
            }
            val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(5.0, 5.0))
            Imgproc.morphologyEx(edges, edges, Imgproc.MORPH_CLOSE, kernel)
            kernel.release()
            val contours = mutableListOf<MatOfPoint>()
            val hierarchy = Mat()
            Imgproc.findContours(edges, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)
            val imgArea = src.width.toDouble() * src.height.toDouble()
            val result = findBestQuad(contours, imgArea)
            mat.release(); edges.release(); hierarchy.release()
            result
        } catch (e: Throwable) {
            null
        }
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

    private fun largestContourRect(src: Bitmap): Array<Point>? {
        return try {
            val mat = Mat()
            Utils.bitmapToMat(src, mat)
            val gray = Mat()
            Imgproc.cvtColor(mat, gray, Imgproc.COLOR_RGBA2GRAY)
            val blur = Mat()
            Imgproc.GaussianBlur(gray, blur, Size(5.0, 5.0), 0.0)
            val edges = Mat()
            Imgproc.Canny(blur, edges, 50.0, 150.0)
            val contours = mutableListOf<MatOfPoint>()
            val hierarchy = Mat()
            Imgproc.findContours(edges, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)
            val largest = contours.maxByOrNull { Imgproc.contourArea(it) }
            val result = if (largest != null && Imgproc.contourArea(largest) > src.width * src.height * 0.10) {
                val r: Rect = Imgproc.boundingRect(largest)
                val ix = (r.width * 0.01).toInt()
                val iy = (r.height * 0.01).toInt()
                arrayOf(
                    Point((r.x + ix).toDouble(), (r.y + iy).toDouble()),
                    Point((r.x + r.width - ix).toDouble(), (r.y + iy).toDouble()),
                    Point((r.x + r.width - ix).toDouble(), (r.y + r.height - iy).toDouble()),
                    Point((r.x + ix).toDouble(), (r.y + r.height - iy).toDouble())
                )
            } else {
                null
            }
            mat.release(); gray.release(); blur.release(); edges.release(); hierarchy.release()
            result
        } catch (e: Throwable) {
            null
        }
    }

    // Try EVERY contour (biggest first), several approximation epsilons,
    // and keep the first quad that looks like a page.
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
