package com.contoh.pantauwifi

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class SignalGraph(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private val values = ArrayDeque<Int?>()
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(25, 118, 210)
        strokeWidth = 5f
    }
    private val grid = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }

    /** null berarti tidak terhubung (garis terputus). */
    fun add(rssi: Int?) {
        values.addLast(rssi)
        if (values.size > 60) values.removeFirst()
        invalidate()
    }

    private fun y(v: Int) = height * (1f - (v.coerceIn(-100, -30) + 100) / 70f)

    override fun onDraw(canvas: Canvas) {
        for (i in 0..4) {
            val gy = (height - 1) * i / 4f
            canvas.drawLine(0f, gy, width.toFloat(), gy, grid)
        }
        val step = width / 59f
        for (i in 1 until values.size) {
            val a = values[i - 1] ?: continue
            val b = values[i] ?: continue
            canvas.drawLine((i - 1) * step, y(a), i * step, y(b), line)
        }
    }
}
