package com.aero.so2aim

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

class OverlayView(ctx: Context) : View(ctx) {
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.RED; style = Paint.Style.STROKE; strokeWidth = 4f
    }
    private val cross = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.GREEN; style = Paint.Style.STROKE; strokeWidth = 3f
    }
    @Volatile private var target: Target? = null
    private var iw = 0; private var ih = 0

    fun setTarget(t: Target?, w: Int, h: Int) {
        target = t; iw = w; ih = h
        postInvalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cw = width.toFloat(); val ch = height.toFloat()
        canvas.drawLine(cw/2 - 20, ch/2, cw/2 + 20, ch/2, cross)
        canvas.drawLine(cw/2, ch/2 - 20, cw/2, ch/2 + 20, cross)
        val t = target ?: return
        if (iw == 0 || ih == 0) return
        val sx = cw / iw; val sy = ch / ih
        canvas.drawCircle(t.cx * sx, t.cy * sy, 30f, ring)
    }
}
