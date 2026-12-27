package com.aero.so2aim

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class AimAccessibilityService : AccessibilityService() {
    companion object { @Volatile var instance: AimAccessibilityService? = null }

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            try { step() } catch (_: Throwable) {}
            handler.postDelayed(this, 20)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        handler.post(tick)
    }

    override fun onDestroy() {
        instance = null
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    private fun step() {
        val cfg = HsvConfig.load(this)
        if (!cfg.aimEnabled) return
        val svc = ScreenCaptureServiceHolder.service ?: return
        val t = svc.currentTarget() ?: return
        val dm = resources.displayMetrics
        val cx = dm.widthPixels / 2f
        val cy = dm.heightPixels / 2f
        val dx = t.cx - cx
        val dy = t.cy - cy
        val dist = Math.hypot(dx.toDouble(), dy.toDouble())
        if (dist < 8.0) return
        val frac = cfg.smooth.coerceIn(0.05f, 0.9f)
        val endX = (cx + dx * frac).coerceIn(0f, dm.widthPixels.toFloat())
        val endY = (cy + dy * frac).coerceIn(0f, dm.heightPixels.toFloat())
        val path = Path().apply { moveTo(cx, cy); lineTo(endX, endY) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 60L))
            .build()
        dispatchGesture(gesture, null, null)
    }
}
