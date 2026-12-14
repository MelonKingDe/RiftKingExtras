package de.melonclient.companion

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** A line chart for collection history: one line per player, value labels left, times below. */
class GraphView(ctx: Context) : View(ctx) {
    data class Series(val name: String, val color: Int, val points: List<Pair<Long, Double>>)

    var series: List<Series> = emptyList()
        set(v) { field = v; invalidate() }

    private val d = resources.displayMetrics.density
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF26302C.toInt(); strokeWidth = 1 * d }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8A968F.toInt(); textSize = 11 * d }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f * d; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, (200 * d).toInt())
    }

    override fun onDraw(c: Canvas) {
        val all = series.flatMap { it.points }
        val left = 54 * d; val right = width - 10 * d; val top = 10 * d; val bottom = height - 26 * d
        if (all.size < 2) {
            label.textAlign = Paint.Align.CENTER
            c.drawText("Collecting data... a point is added at every check", width / 2f, height / 2f, label)
            label.textAlign = Paint.Align.LEFT
            return
        }
        val t0 = all.minOf { it.first }; val t1 = maxOf(all.maxOf { it.first }, t0 + 1)
        var v0 = all.minOf { it.second }; var v1 = all.maxOf { it.second }
        if (v1 - v0 < 1) { v0 -= 1; v1 += 1 }
        val pad = (v1 - v0) * 0.08; v0 -= pad; v1 += pad
        fun x(t: Long) = left + (right - left) * ((t - t0).toFloat() / (t1 - t0))
        fun y(v: Double) = bottom - (bottom - top) * ((v - v0) / (v1 - v0)).toFloat()

        for (i in 0..4) {
            val v = v0 + (v1 - v0) * i / 4
            val yy = y(v)
            c.drawLine(left, yy, right, yy, grid)
            c.drawText(compact(v), 4 * d, yy + 4 * d, label)
        }
        val fmt = SimpleDateFormat(if (t1 - t0 > 2 * 86_400_000L) "dd.MM" else "HH:mm", Locale.getDefault())
        c.drawText(fmt.format(Date(t0)), left, height - 6 * d, label)
        label.textAlign = Paint.Align.RIGHT
        c.drawText(fmt.format(Date(t1)), right, height - 6 * d, label)
        label.textAlign = Paint.Align.LEFT

        for (s in series) {
            if (s.points.isEmpty()) continue
            val path = Path()
            s.points.forEachIndexed { i, (t, v) -> if (i == 0) path.moveTo(x(t), y(v)) else path.lineTo(x(t), y(v)) }
            // soft area below the line
            val area = Path(path)
            area.lineTo(x(s.points.last().first), bottom); area.lineTo(x(s.points.first().first), bottom); area.close()
            fill.color = (s.color and 0x00FFFFFF) or 0x22000000
            c.drawPath(area, fill)
            line.color = s.color
            c.drawPath(path, line)
            val (lt, lv) = s.points.last()
            dot.color = s.color
            c.drawCircle(x(lt), y(lv), 4 * d, dot)
        }
    }

    companion object {
        fun compact(v: Double): String = when {
            v >= 1e9 -> String.format(Locale.US, "%.2fB", v / 1e9)
            v >= 1e6 -> String.format(Locale.US, "%.2fM", v / 1e6)
            v >= 1e3 -> String.format(Locale.US, "%.1fk", v / 1e3)
            else -> String.format(Locale.US, "%.0f", v)
        }
    }
}
