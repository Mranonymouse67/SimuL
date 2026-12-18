package com.labscript.ui

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import com.labscript.engine.render.FigureRenderer
import com.labscript.engine.render.Op
import com.labscript.engine.render.RichText

/** Replays the engine's drawing operations on an Android Canvas. Holds no plotting logic. */
class OpPainter {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private var clipDepth = 0

    /** True while replaying with the dark figure theme (see [theme]). */
    private var dark = false

    /**
     * Replays [ops]. With [darkTheme] the engine's light colours are swapped for a dark scheme (the engine itself always lays out
     * the MATLAB R2010a look). [tip] is the data-tip overlay: its yellow box and black text stay as they are, only its marker is themed.
     */
    fun draw(canvas: Canvas, ops: List<Op>, darkTheme: Boolean = false, tip: Boolean = false) {
        for (o in ops) {
            dark = darkTheme && !(tip && o.t != Op.T.MARKER)
            when (o.t) {
                Op.T.RECT -> rect(canvas, o)
                Op.T.LINE -> line(canvas, o)
                Op.T.MARKER -> marker(canvas, o)
                Op.T.TEXT -> text(canvas, o)
                Op.T.CLIP -> {
                    canvas.save()
                    canvas.clipRect(o.x, o.y, o.x + o.w, o.y + o.h)
                    clipDepth++
                }
                Op.T.UNCLIP -> if (clipDepth > 0) {
                    canvas.restore()
                    clipDepth--
                }
                else -> {}
            }
        }
        while (clipDepth > 0) {
            canvas.restore()
            clipDepth--
        }
    }

    private fun begin(style: Paint.Style, color: Int, width: Float) {
        paint.reset()
        paint.isAntiAlias = true
        paint.style = style
        paint.color = if (dark) theme(color) else color
        paint.strokeWidth = width
    }

    private fun rect(canvas: Canvas, o: Op) {
        if (o.fill != 0) {
            begin(Paint.Style.FILL, o.fill, 0f)
            canvas.drawRect(o.x, o.y, o.x + o.w, o.y + o.h, paint)
        }
        if (o.width > 0f) {
            begin(Paint.Style.STROKE, o.color, o.width)
            canvas.drawRect(o.x, o.y, o.x + o.w, o.y + o.h, paint)
        }
    }

    private fun line(canvas: Canvas, o: Op) {
        val p = o.pts
        if (p == null || p.size < 4) return
        path.reset()
        path.moveTo(p[0], p[1])
        var i = 2
        while (i + 1 < p.size) {
            path.lineTo(p[i], p[i + 1])
            i += 2
        }
        begin(Paint.Style.STROKE, o.color, o.width)
        paint.strokeJoin = Paint.Join.ROUND
        val dash = o.dash
        if (dash != null) paint.pathEffect = DashPathEffect(dash, 0f)
        canvas.drawPath(path, paint)
    }

    private fun marker(canvas: Canvas, o: Op) {
        val r = o.size / 2f
        val x = o.x
        val y = o.y
        begin(Paint.Style.STROKE, o.color, o.width)
        when (o.marker) {
            '.' -> {
                paint.style = Paint.Style.FILL
                canvas.drawCircle(x, y, r / 3f, paint)
            }
            'x' -> {
                canvas.drawLine(x - r, y - r, x + r, y + r, paint)
                canvas.drawLine(x - r, y + r, x + r, y - r, paint)
            }
            '+' -> {
                canvas.drawLine(x - r, y, x + r, y, paint)
                canvas.drawLine(x, y - r, x, y + r, paint)
            }
            '*' -> {
                canvas.drawLine(x - r, y, x + r, y, paint)
                canvas.drawLine(x, y - r, x, y + r, paint)
                canvas.drawLine(x - r * 0.7f, y - r * 0.7f, x + r * 0.7f, y + r * 0.7f, paint)
                canvas.drawLine(x - r * 0.7f, y + r * 0.7f, x + r * 0.7f, y - r * 0.7f, paint)
            }
            's' -> canvas.drawRect(x - r, y - r, x + r, y + r, paint)
            'd' -> poly(canvas, floatArrayOf(x, y - r, x + r, y, x, y + r, x - r, y))
            'v' -> poly(canvas, floatArrayOf(x - r, y - r, x + r, y - r, x, y + r))
            '^' -> poly(canvas, floatArrayOf(x - r, y + r, x + r, y + r, x, y - r))
            '<' -> poly(canvas, floatArrayOf(x + r, y - r, x + r, y + r, x - r, y))
            '>' -> poly(canvas, floatArrayOf(x - r, y - r, x - r, y + r, x + r, y))
            else -> canvas.drawCircle(x, y, r, paint)
        }
    }

    private fun poly(canvas: Canvas, p: FloatArray) {
        path.reset()
        path.moveTo(p[0], p[1])
        var i = 2
        while (i + 1 < p.size) {
            path.lineTo(p[i], p[i + 1])
            i += 2
        }
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun text(canvas: Canvas, o: Op) {
        val runs = RichText.parse(o.text)
        begin(Paint.Style.FILL, o.color, 0f)
        paint.typeface = if (o.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        var total = 0f
        for (r in runs) {
            paint.textSize = if (r.level == 0) o.size else o.size * 0.7f
            total += paint.measureText(r.text)
        }
        canvas.save()
        canvas.translate(o.x, o.y)
        if (o.rot != 0f) canvas.rotate(o.rot)
        var x = when (o.align) {
            1 -> -total / 2f
            2 -> -total
            else -> 0f
        }
        for (r in runs) {
            paint.textSize = if (r.level == 0) o.size else o.size * 0.7f
            val dy = if (r.level > 0) -o.size * 0.4f else if (r.level < 0) o.size * 0.25f else 0f
            canvas.drawText(r.text, x, dy, paint)
            x += paint.measureText(r.text)
        }
        canvas.restore()
    }

    companion object {
        const val DARK_BG = 0xFF1B1B1B.toInt()
        private const val DARK_AXES = 0xFF101010.toInt()
        private const val DARK_INK = 0xFFE4E4E4.toInt()
        private const val DARK_GRID = 0x66FFFFFF
        private const val DARK_BLUE = 0xFF5C9DFF.toInt()

        /** Maps the engine's light-theme colours to the dark theme; series colours that stay readable on dark are kept. */
        fun theme(c: Int): Int = when (c) {
            FigureRenderer.BG -> DARK_BG
            FigureRenderer.WHITE -> DARK_AXES
            FigureRenderer.BLACK -> DARK_INK
            FigureRenderer.GRID -> DARK_GRID
            0xFF0000FF.toInt() -> DARK_BLUE
            else -> c
        }

        private val measurePaint = Paint(Paint.ANTI_ALIAS_FLAG)

        /** Width in pixels of [text] (which may contain ^{} and _{}) at [size], measured exactly as [draw] paints it. */
        @Synchronized
        fun measure(text: String, size: Float): Float {
            var total = 0f
            for (r in RichText.parse(text)) {
                measurePaint.textSize = if (r.level == 0) size else size * 0.7f
                total += measurePaint.measureText(r.text)
            }
            return total
        }
    }
}
