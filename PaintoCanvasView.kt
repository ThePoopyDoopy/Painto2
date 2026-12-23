package com.painto.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.min
import kotlin.math.hypot

/** A full-resolution document bitmap with a fit-to-view display transform. */
class PaintoCanvasView(context: Context) : View(context) {
    enum class Tool { PENCIL, ERASER, LINE, RECT, OVAL }
    private data class Operation(
        val tool: Tool, val path: Path, val startX: Float, val startY: Float,
        val endX: Float, val endY: Float, val color: Int, val width: Float
    )

    var tool = Tool.PENCIL
    var brushColor = Color.BLACK
    var brushSize = 10f
    var onDocumentChanged: ((Int, Int) -> Unit)? = null

    private var document = Bitmap.createBitmap(1600, 1200, Bitmap.Config.ARGB_8888)
    private val operations = mutableListOf<Operation>()
    private val undone = mutableListOf<Operation>()
    private var activePath: Path? = null
    private var startX = 0f
    private var startY = 0f
    private var currentX = 0f
    private var currentY = 0f
    // Display transform only: the underlying document bitmap is never resized.
    private var fitScale = 1f
    private var scale = 1f
    private var offsetX = 0f
    private var offsetY = 0f
    private var zoomFactor = 1f
    private var panX = 0f
    private var panY = 0f
    private var pinching = false
    private var pinchStartDistance = 0f
    private var pinchStartZoom = 1f
    private var pinchDocumentX = 0f
    private var pinchDocumentY = 0f

    init { document.eraseColor(Color.TRANSPARENT); isFocusable = true }

    fun loadBitmap(bitmap: Bitmap) {
        // Keep the decoded bitmap at its native dimensions; no sampling or resizing occurs here.
        document = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        operations.clear(); undone.clear(); activePath = null
        zoomFactor = 1f; panX = 0f; panY = 0f; pinching = false
        onDocumentChanged?.invoke(document.width, document.height)
        invalidate()
    }

    fun exportBitmap(): Bitmap = renderDocument()

    fun undo() {
        if (operations.isNotEmpty()) { undone.add(operations.removeAt(operations.lastIndex)); invalidate() }
    }
    fun redo() {
        if (undone.isNotEmpty()) { operations.add(undone.removeAt(undone.lastIndex)); invalidate() }
    }

    private fun renderDocument(): Bitmap {
        val result = document.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        operations.forEach { drawOperation(canvas, it) }
        return result
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val availableW = width.toFloat().coerceAtLeast(1f)
        val availableH = height.toFloat().coerceAtLeast(1f)
        fitScale = min(availableW / document.width, availableH / document.height)
        scale = fitScale * zoomFactor
        offsetX = (availableW - document.width * fitScale) / 2f + panX
        offsetY = (availableH - document.height * fitScale) / 2f + panY
        canvas.drawColor(Color.rgb(210, 215, 224))
        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(scale, scale)
        canvas.drawBitmap(document, 0f, 0f, null)
        operations.forEach { drawOperation(canvas, it) }
        activePath?.let { path ->
            val preview = Operation(tool, path, startX, startY, currentX, currentY, brushColor, brushSize)
            drawOperation(canvas, preview)
        }
        canvas.restore()
    }

    private fun drawOperation(canvas: Canvas, op: Operation) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = op.color
            strokeWidth = op.width
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            if (op.tool == Tool.ERASER) xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        }
        when (op.tool) {
            Tool.PENCIL, Tool.ERASER -> canvas.drawPath(op.path, paint)
            Tool.LINE -> canvas.drawLine(op.startX, op.startY, op.endX, op.endY, paint)
            Tool.RECT -> canvas.drawRect(RectF(op.startX, op.startY, op.endX, op.endY), paint)
            Tool.OVAL -> canvas.drawOval(RectF(op.startX, op.startY, op.endX, op.endY), paint)
        }
    }

    private fun documentPoint(x: Float, y: Float): Pair<Float, Float> =
        ((x - offsetX) / scale).coerceIn(0f, document.width.toFloat()) to
            ((y - offsetY) / scale).coerceIn(0f, document.height.toFloat())

    private fun updatePinch(event: MotionEvent) {
        if (event.pointerCount < 2 || pinchStartDistance <= 0f) return
        val x0 = event.getX(0)
        val y0 = event.getY(0)
        val x1 = event.getX(1)
        val y1 = event.getY(1)
        val focusX = (x0 + x1) / 2f
        val focusY = (y0 + y1) / 2f
        val distance = hypot((x1 - x0).toDouble(), (y1 - y0).toDouble()).toFloat()
        zoomFactor = (pinchStartZoom * (distance / pinchStartDistance)).coerceIn(0.25f, 128f)
        scale = fitScale * zoomFactor
        val centeredX = (width.toFloat() - document.width * fitScale) / 2f
        val centeredY = (height.toFloat() - document.height * fitScale) / 2f
        // Keep the same document pixel beneath the moving two-finger midpoint.
        panX = focusX - centeredX - pinchDocumentX * scale
        panY = focusY - centeredY - pinchDocumentY * scale
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                pinching = false
                val (x, y) = documentPoint(event.x, event.y)
                startX = x; startY = y; currentX = x; currentY = y
                activePath = Path().apply { moveTo(x, y) }
                invalidate()
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (event.pointerCount >= 2) {
                    // A second finger switches from drawing to pinch-zoom and pan.
                    activePath = null
                    pinching = true
                    val x0 = event.getX(0)
                    val y0 = event.getY(0)
                    val x1 = event.getX(1)
                    val y1 = event.getY(1)
                    val focusX = (x0 + x1) / 2f
                    val focusY = (y0 + y1) / 2f
                    pinchStartDistance = hypot((x1 - x0).toDouble(), (y1 - y0).toDouble()).toFloat().coerceAtLeast(1f)
                    pinchStartZoom = zoomFactor
                    pinchDocumentX = (focusX - offsetX) / scale
                    pinchDocumentY = (focusY - offsetY) / scale
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (pinching && event.pointerCount >= 2) {
                    updatePinch(event)
                } else if (!pinching && event.pointerCount == 1) {
                    val (x, y) = documentPoint(event.x, event.y)
                    currentX = x; currentY = y
                    if (tool == Tool.PENCIL || tool == Tool.ERASER) activePath?.lineTo(x, y)
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                // Do not turn the remaining finger into a drawing stroke.
                activePath = null
                pinching = false
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (pinching || activePath == null) {
                    pinching = false
                    activePath = null
                    performClick()
                    invalidate()
                    return true
                }
                val (x, y) = documentPoint(event.x, event.y)
                currentX = x; currentY = y
                val path = activePath ?: Path()
                if (tool == Tool.PENCIL || tool == Tool.ERASER) path.lineTo(x, y)
                operations.add(Operation(tool, Path(path), startX, startY, x, y, brushColor, brushSize))
                undone.clear(); activePath = null
                performClick(); invalidate()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                activePath = null
                pinching = false
                invalidate()
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }
}
