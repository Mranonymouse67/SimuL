package com.labscript.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import com.labscript.engine.render.FigureRenderer
import com.labscript.engine.render.Frame
import com.labscript.engine.render.Op
import com.labscript.engine.render.Scene
import com.labscript.engine.render.Viewport
import java.io.File
import java.io.FileOutputStream

/**
 * Draws one figure scene. One finger pans, two fingers zoom, double tap resets, a tap asks for a data tip,
 * a long press asks for the characteristics menu. All layout and hit testing is in the engine's render package.
 */
class FigureView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    interface Callbacks {
        fun onTip(axis: Int, line: Int, x: Double, y: Double)
        fun onLongPress(axis: Int, line: Int, x: Double, y: Double)
        fun onPoint(x: Double, y: Double)
    }

    var callbacks: Callbacks? = null
    /** While true a tap reports a data point (ginput) instead of asking for a data tip. */
    var pointMode: Boolean = false

    /**
     * What one finger does, like the figure toolbar: [BROWSE] drags to pan and taps for a data tip, [ZOOM_IN] and [ZOOM_OUT]
     * zoom at the tapped place, [PAN] only drags, [CURSOR] only taps for a data tip. Pinching works in every mode.
     */
    var mode: Int = BROWSE

    /** Dark figure theme; only the colours change, not the layout. */
    var dark: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    private var scene: Scene? = null
    private var sceneJson: String? = null
    private var figureId = -1
    private var frame: Frame? = null
    private val viewport = Viewport()
    private var overlay: List<Op> = emptyList()
    private val painter = OpPainter()
    private val density = resources.displayMetrics.density

    fun setScene(id: Int, json: String) {
        if (id == figureId && json == sceneJson) return
        figureId = id
        sceneJson = json
        scene = try { Scene.parse(json) } catch (e: Exception) { null }
        viewport.reset()
        overlay = emptyList()
        rebuild()
    }

    fun clear() {
        scene = null
        sceneJson = null
        figureId = -1
        frame = null
        overlay = emptyList()
        invalidate()
    }

    fun resetView() {
        viewport.reset()
        overlay = emptyList()
        rebuild()
    }

    fun axisKind(axis: Int): String? = scene?.axes?.getOrNull(axis)?.kind

    fun showTip(axis: Int, x: Double, y: Double, lines: List<String>) {
        val f = frame ?: return
        if (axis < 0 || axis >= f.boxes.size) return
        overlay = FigureRenderer.tipOps(f, axis, x, y, lines, density)
        invalidate()
    }

    fun clearTip() {
        if (overlay.isNotEmpty()) {
            overlay = emptyList()
            invalidate()
        }
    }

    private fun rebuild() {
        val sc = scene
        if (sc == null || width == 0 || height == 0) {
            invalidate()
            return
        }
        frame = FigureRenderer.render(sc, width, height, density, viewport)
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        overlay = emptyList()
        rebuild()
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(if (dark) OpPainter.DARK_BG else FigureRenderer.BG)
        val f = frame ?: return
        painter.draw(canvas, f.ops, dark)
        if (overlay.isNotEmpty()) painter.draw(canvas, overlay, dark, true)
    }

    /**
     * Writes the figure as a PNG, 1600 px wide with the same shape and the same zoom as on screen, always in the light
     * (MATLAB) colours so it can go into a lab report. Returns false when there is nothing to draw.
     */
    fun exportPng(file: File): Boolean {
        val sc = scene ?: return false
        if (width == 0 || height == 0) return false
        val scale = 1600f / width
        val w = 1600
        val h = (height * scale).toInt().coerceIn(600, 3200)
        val fr = FigureRenderer.render(sc, w, h, density * scale, viewport)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        try {
            val c = Canvas(bmp)
            c.drawColor(FigureRenderer.BG)
            OpPainter().draw(c, fr.ops, false)
            file.parentFile?.mkdirs()
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally {
            bmp.recycle()
        }
        return true
    }

    // ---- touch
    private val gestures = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean = true

        // in the zoom modes every tap zooms at once: the first tap on its release, the second one when it goes down
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            if (!zoomMode()) return false
            zoomStep(e.x, e.y)
            return true
        }

        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            if (!zoomMode()) tap(e.x, e.y)
            return true
        }

        override fun onDoubleTap(e: MotionEvent): Boolean {
            if (zoomMode()) {
                zoomStep(e.x, e.y)
                return true
            }
            val box = frame?.boxAt(e.x, e.y)
            if (box != null) {
                viewport.reset(box.index)
                overlay = emptyList()
                rebuild()
            }
            return true
        }

        override fun onLongPress(e: MotionEvent) {
            val f = frame ?: return
            val box = f.boxAt(e.x, e.y) ?: return
            val p = f.pick(e.x, e.y, 80f * density)
            if (p != null) callbacks?.onLongPress(p.axis, p.line, p.x, p.y)
            else if (box.axes.lines.isNotEmpty()) callbacks?.onLongPress(box.index, 0, 0.0, 0.0)
        }

        override fun onScroll(e1: MotionEvent?, e2: MotionEvent, distanceX: Float, distanceY: Float): Boolean {
            if (!pointMode && (mode == ZOOM_IN || mode == ZOOM_OUT || mode == CURSOR)) return false
            val box = frame?.boxAt(e2.x, e2.y) ?: return false
            viewport.pan(box, -distanceX, -distanceY)
            overlay = emptyList()
            rebuild()
            return true
        }
    })

    private val scaler = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val box = frame?.boxAt(detector.focusX, detector.focusY) ?: return false
            viewport.zoomAt(box, detector.focusX, detector.focusY, detector.scaleFactor.toDouble())
            overlay = emptyList()
            rebuild()
            return true
        }
    })

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaler.onTouchEvent(event)
        if (!scaler.isInProgress) gestures.onTouchEvent(event)
        return true
    }

    private fun zoomMode(): Boolean = !pointMode && (mode == ZOOM_IN || mode == ZOOM_OUT)

    private fun zoomStep(x: Float, y: Float) {
        val box = frame?.boxAt(x, y) ?: return
        viewport.zoomAt(box, x, y, if (mode == ZOOM_IN) 2.0 else 0.5)
        overlay = emptyList()
        rebuild()
    }

    private fun tap(x: Float, y: Float) {
        val f = frame ?: return
        val box = f.boxAt(x, y) ?: return
        if (pointMode) {
            callbacks?.onPoint(box.dataX(x), box.dataY(y))
            return
        }
        if (mode == PAN) return
        val p = f.pick(x, y, 44f * density)
        if (p == null) {
            clearTip()
            return
        }
        callbacks?.onTip(p.axis, p.line, p.x, p.y)
    }

    companion object {
        const val BROWSE = 0
        const val ZOOM_IN = 1
        const val ZOOM_OUT = 2
        const val PAN = 3
        const val CURSOR = 4
    }
}
