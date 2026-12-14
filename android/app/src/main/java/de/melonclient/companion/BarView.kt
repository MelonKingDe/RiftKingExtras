package de.melonclient.companion

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Play time per day as bars (green = played, grey = not), with hour lines. */
class BarView(ctx: Context) : View(ctx) {
    var days: List<Pair<Long, Long>> = emptyList()
        set(v) { field = v; invalidate() }

    private val d = resources.displayMetrics.density
    private val bar = Paint(Paint.ANTI_ALIAS_FLAG)
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF26302C.toInt(); strokeWidth = 1 * d }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8A968F.toInt(); textSize = 10 * d }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), (170 * d).toInt())
    }

    override fun onDraw(c: Canvas) {
        if (days.isEmpty()) return
        val left = 30 * d; val right = width - 4 * d; val top = 8 * d; val bottom = height - 22 * d
        val maxH = maxOf(2L, (days.maxOf { it.second } / 3_600_000L) + 1)
        for (h in 0..maxH) {
            if (maxH > 6 && h % 2 == 1L) continue
            val y = bottom - (bottom - top) * h / maxH
            c.drawLine(left, y, right, y, grid)
            c.drawText("${h}h", 2 * d, y + 4 * d, label)
        }
        val n = days.size
        val slot = (right - left) / n
        days.forEachIndexed { i, (_, ms) ->
            val x0 = left + i * slot + slot * 0.18f
            val x1 = left + (i + 1) * slot - slot * 0.18f
            val h = (bottom - top) * (ms.toFloat() / (maxH * 3_600_000L))
            bar.color = if (ms > 0) (if (i == n - 1) 0xFF7DFFB8.toInt() else 0xFF2BD67B.toInt()) else 0xFF26302C.toInt()
            c.drawRoundRect(RectF(x0, bottom - maxOf(h, 3 * d), x1, bottom), 3 * d, 3 * d, bar)
        }
        val fmt = SimpleDateFormat("dd.MM", Locale.getDefault())
        c.drawText(fmt.format(Date(days.first().first)), left, height - 6 * d, label)
        label.textAlign = Paint.Align.RIGHT
        c.drawText("today", right, height - 6 * d, label)
        label.textAlign = Paint.Align.LEFT
    }
}
