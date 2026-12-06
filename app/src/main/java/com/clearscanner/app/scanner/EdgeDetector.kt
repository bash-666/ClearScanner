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
            val gray = Mat()
            Imgproc.cvtColor(mat, gray, Imgproc.COLOR_RGBA2GRAY)
            val contours = mutableListOf<MatOfPoint>()
            val hierarchy = Mat()
            Imgproc.findContours(edges, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)
            val imgArea = src.width.toDouble() * src.height.toDouble()
            val result = findBestQuad(contours, edges, gray, src.width.toDouble(), src.height.toDouble(), imgArea)
            mat.release(); edges.release(); gray.release(); hierarchy.release()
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
            val edges = Mat()
            Imgproc.Canny(blur, edges, 50.0, 150.0)
            val result = findBestQuad(contours, edges, gray, src.width.toDouble(), src.height.toDouble(), src.width.toDouble() * src.height.toDouble())
            mat.release(); gray.release(); blur.release(); th.release(); edges.release(); hierarchy.release()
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
                val rect = arrayOf(
                    Point((r.x + ix).toDouble(), (r.y + iy).toDouble()),
                    Point((r.x + r.width - ix).toDouble(), (r.y + iy).toDouble()),
                    Point((r.x + r.width - ix).toDouble(), (r.y + r.height - iy).toDouble()),
                    Point((r.x + ix).toDouble(), (r.y + r.height - iy).toDouble())
                )
                // The biggest contour is often the bed/table, not the page:
                // only keep its rect if it really looks like a page.
                if (scoreQuad(rect, edges, gray, src.width.toDouble(), src.height.toDouble(), src.width.toDouble() * src.height.toDouble()) >= MIN_SCORE) rect else null
            } else {
                null
            }
            mat.release(); gray.release(); blur.release(); edges.release(); hierarchy.release()
            result
        } catch (e: Throwable) {
            null
        }
    }

    private const val MIN_SCORE = 0.5

    // Try EVERY contour (biggest first), several approximation epsilons,
    // score every 4-point candidate and keep the best one. Returning the
    // first passing quad was the bug: the biggest contour is often the
    // bed/table, and its quad (corners on the image border) beat the
    // real page border.
    private fun findBestQuad(
        contours: List<MatOfPoint>,
        edges: Mat,
        gray: Mat,
        imgW: Double,
        imgH: Double,
        imgArea: Double
    ): Array<Point>? {
        val sorted = contours.sortedByDescending { Imgproc.contourArea(it) }
        var best: Array<Point>? = null
        var bestScore = MIN_SCORE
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
                val quad = orderPoints(points)
                val score = scoreQuad(quad, edges, gray, imgW, imgH, imgArea)
                if (score > bestScore) {
                    bestScore = score
                    best = quad
                }
            }
        }
        return best
    }

    // Score how much a quad looks like a page. Returns -1 for quads that
    // cannot be a page; otherwise 0..1 (higher is better).
    private fun scoreQuad(
        quad: Array<Point>,
        edges: Mat,
        gray: Mat,
        imgW: Double,
        imgH: Double,
        imgArea: Double
    ): Double {
        val xs = quad.map { it.x }
        val ys = quad.map { it.y }
        // Corners outside the image: impossible for a page in view.
        if (xs.any { it < -0.01 * imgW || it > 1.01 * imgW } ||
            ys.any { it < -0.01 * imgH || it > 1.01 * imgH }) return -1.0
        // A fully visible page does not touch the image border on 2 corners.
        // The bed/table quad always does (its corners sit on the frame edge).
        val tolX = 0.02 * imgW
        val tolY = 0.02 * imgH
        val touching = quad.count { it.x < tolX || it.x > imgW - tolX || it.y < tolY || it.y > imgH - tolY }
        if (touching >= 2) return -1.0
        val area = kotlin.math.abs(Imgproc.contourArea(MatOfPoint(*quad)))
        if (area < imgArea * 0.15 || area > imgArea * 0.95) return -1.0
        val quadW = (xs.maxOrNull() ?: 0.0) - (xs.minOrNull() ?: 0.0)
        val quadH = (ys.maxOrNull() ?: 0.0) - (ys.minOrNull() ?: 0.0)
        if (quadW <= 0 || quadH <= 0) return -1.0
        val aspect = quadW / quadH
        if (aspect < 0.3 || aspect > 3.0) return -1.0
        // Perimeter support: how much of each side lies on a real edge in
        // the edge map. A page border scores high on ALL four sides; an
        // arbitrary big contour crossing fabric/furniture can average well
        // while one side (e.g. its top edge running through featureless
        // clothing above the page) has almost no edge under it. Reject
        // quads whose weakest side is nearly unsupported.
        val sideSupport = DoubleArray(4)
        for (i in 0..3) {
            val a = quad[i]
            val b = quad[(i + 1) % 4]
            var hit = 0
            for (k in 0 until 20) {
                val f = k / 19.0
                val x = (a.x + (b.x - a.x) * f).toInt().coerceIn(0, edges.cols() - 1)
                val y = (a.y + (b.y - a.y) * f).toInt().coerceIn(0, edges.rows() - 1)
                var found = false
                val x0 = maxOf(0, x - 2); val x1 = minOf(edges.cols() - 1, x + 2)
                val y0 = maxOf(0, y - 2); val y1 = minOf(edges.rows() - 1, y + 2)
                for (yy in y0..y1) {
                    for (xx in x0..x1) {
                        if (edges.get(yy, xx)[0] > 0) { found = true; break }
                    }
                    if (found) break
                }
                if (found) hit++
            }
            sideSupport[i] = hit / 20.0
        }
        if ((sideSupport.minOrNull() ?: 0.0) < 0.15) return -1.0
        val support = sideSupport.average()
        // Paper is usually brighter than its surroundings (bonus only, so a
        // dark book cover can still win on its edge support).
        var brightBonus = 0.0
        try {
            val mask = Mat.zeros(gray.rows(), gray.cols(), CvType.CV_8UC1)
            val pts = MatOfPoint(*quad)
            Imgproc.fillPoly(mask, listOf(pts), org.opencv.core.Scalar(255.0))
            val inside = Core.mean(gray, mask).`val`[0]
            val inv = Mat()
            Core.bitwise_not(mask, inv)
            val outside = Core.mean(gray, inv).`val`[0]
            if (inside > outside + 8) brightBonus = 0.15
            mask.release(); inv.release(); pts.release()
        } catch (_: Throwable) { }
        // Area preference: best around 55% of the image.
        val areaPref = (1.0 - kotlin.math.abs(area / imgArea - 0.55) / 0.55).coerceIn(0.0, 1.0)
        return 0.65 * support + 0.20 * areaPref + brightBonus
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
