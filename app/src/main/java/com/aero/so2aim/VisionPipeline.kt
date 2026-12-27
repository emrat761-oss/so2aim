package com.aero.so2aim

import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

data class Target(val cx: Float, val cy: Float, val area: Double)

object VisionPipeline {
    fun detect(src: Mat, cfg: HsvConfig): Target? {
        val hsv = Mat()
        Imgproc.cvtColor(src, hsv, Imgproc.COLOR_RGB2HSV)
        val lower = Mat(1, 1, hsv.type(), Scalar(cfg.hMin.toDouble(), cfg.sMin.toDouble(), cfg.vMin.toDouble()))
        val upper = Mat(1, 1, hsv.type(), Scalar(cfg.hMax.toDouble(), cfg.sMax.toDouble(), cfg.vMax.toDouble()))
        val mask = Mat()
        Core.inRange(hsv, lower, upper, mask)
        val k = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(5.0, 5.0))
        Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_OPEN, k)
        Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_CLOSE, k)
        val contours = ArrayList<MatOfPoint>()
        val hierarchy = Mat()
        Imgproc.findContours(mask, contours, hierarchy, Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE)
        val cxS = src.cols() / 2f
        val cyS = src.rows() / 2f
        val maxDist = src.rows() * cfg.fovFraction
        var best: Target? = null
        var bestScore = Double.MAX_VALUE
        for (c in contours) {
            val area = Imgproc.contourArea(c)
            if (area < cfg.minArea) continue
            val r = Imgproc.boundingRect(c)
            val cx = r.x + r.width / 2f
            val cy = r.y + r.height / 2f
            val dist = Math.hypot((cx - cxS).toDouble(), (cy - cyS).toDouble())
            if (dist > maxDist) continue
            val aspect = r.width.toDouble() / r.height.toDouble()
            if (aspect < 0.15 || aspect > 6.0) continue
            if (dist < bestScore) { bestScore = dist; best = Target(cx, cy, area) }
        }
        hsv.release(); lower.release(); upper.release(); mask.release(); hierarchy.release()
        contours.forEach { it.release() }
        return best
    }
}
