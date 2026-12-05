package com.clearscanner.app.scanner

import android.graphics.Bitmap
import android.graphics.Matrix
import org.opencv.android.Utils
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

object PerspectiveCropper {

    fun warp(src: Bitmap, corners: Array<Point>): Bitmap {
        return try {
            val mat = Mat()
            Utils.bitmapToMat(src, mat)
            val ordered = orderPoints(corners)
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
        } catch (e: Exception) {
            src
        }
    }

    fun rotate(src: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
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
