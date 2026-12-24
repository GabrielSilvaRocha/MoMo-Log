package br.com.mo2log.mobile.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View

data class Mo2HistoryPoint(
    val label: String,
    val strengthVolume: Double,
    val runningDistance: Double,
)

/** Barras semanais de uma única série; a última barra é a semana atual. */
@SuppressLint("ViewConstructor")
class Mo2HistoryChartView(
    context: Context,
    private val labels: List<String>,
    private val values: List<Double>,
    private val pastColor: Int,
    private val currentColor: Int,
    description: String,
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Mo2Colors.TextSecondary
        textAlign = Paint.Align.CENTER
        textSize = context.mo2Sp(12f)
        typeface = Typeface.DEFAULT
    }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        isFocusable = true
        contentDescription = description
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desired = context.mo2Dp(92) + (labelPaint.textSize * 1.4f).toInt()
        setMeasuredDimension(resolveSize(suggestedMinimumWidth, widthMeasureSpec), resolveSize(desired, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (values.isEmpty()) return
        val gap = context.mo2Dp(6).toFloat()
        val barWidth = (width - gap * (values.size - 1)) / values.size
        val bottom = height - labelPaint.textSize * 1.5f
        val top = context.mo2Dp(4).toFloat()
        val radius = context.mo2Dp(8).toFloat()
        val maximum = values.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
        // Em telas estreitas os rótulos alternam para não se sobrepor.
        val step = if (labels.any { labelPaint.measureText(it) > barWidth + gap - context.mo2Dp(4) }) 2 else 1
        values.forEachIndexed { index, value ->
            val left = index * (barWidth + gap)
            val empty = value <= 0.0
            val barHeight = if (empty) context.mo2Dp(6).toFloat() else
                ((bottom - top) * (value / maximum)).toFloat().coerceAtLeast(context.mo2Dp(10).toFloat())
            paint.color = when {
                empty -> Mo2Colors.SurfaceAlt
                index == values.lastIndex -> currentColor
                else -> pastColor
            }
            rect.set(left, bottom - barHeight, left + barWidth, bottom)
            canvas.drawRoundRect(rect, minOf(radius, barHeight / 2f), minOf(radius, barHeight / 2f), paint)
            if ((values.lastIndex - index) % step == 0) {
                val half = labelPaint.measureText(labels[index]) / 2f
                val x = (left + barWidth / 2f).coerceIn(half, (width - half).coerceAtLeast(half))
                canvas.drawText(labels[index], x, height - labelPaint.textSize * 0.25f, labelPaint)
            }
        }
    }
}

/** Dia do calendário: quadrado verde para musculação, círculo azul para corrida, dividido para os dois. */
@SuppressLint("ViewConstructor")
class Mo2CalendarDayView(
    context: Context,
    private val day: Int,
    private val strength: Boolean,
    private val run: Boolean,
    private val selected: Boolean,
    private val today: Boolean,
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val path = Path()

    init {
        isFocusable = true
        foreground = Mo2Drawables.rippleForeground(context, Mo2Colors.Ripple, Mo2Radius.Pill)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = minOf(width, height) - context.mo2Dp(4)
        val cx = width / 2f
        val cy = height / 2f
        rect.set(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f)
        val round = size / 2f
        val square = minOf(context.mo2Dp(14).toFloat(), round)
        path.reset()
        val radii = when {
            strength && run -> floatArrayOf(square, square, round, round, round, round, round, round)
            strength -> FloatArray(8) { square }
            else -> FloatArray(8) { round }
        }
        path.addRoundRect(rect, radii, Path.Direction.CW)
        if (strength || run) {
            paint.style = Paint.Style.FILL
            paint.shader = null
            if (strength && run) {
                paint.shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    intArrayOf(Mo2Colors.PrimarySoft, Mo2Colors.PrimarySoft, Mo2Colors.RunningSoft, Mo2Colors.RunningSoft),
                    floatArrayOf(0f, 0.5f, 0.5f, 1f), Shader.TileMode.CLAMP,
                )
            } else {
                paint.color = if (strength) Mo2Colors.PrimarySoft else Mo2Colors.RunningSoft
            }
            canvas.drawPath(path, paint)
            paint.shader = null
        }
        if (today || selected) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = context.mo2Dp(if (selected) 3 else 2).toFloat()
            paint.color = if (selected) Mo2Colors.Primary else Mo2Colors.Outline
            canvas.drawPath(path, paint)
        }
        paint.style = Paint.Style.FILL
        paint.color = when {
            strength && run -> Mo2Colors.TextPrimary
            strength -> Mo2Colors.OnPrimarySoft
            run -> Mo2Colors.OnRunningSoft
            else -> Mo2Colors.TextPrimary
        }
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = context.mo2Sp(15f)
        paint.typeface = Mo2Fonts.Medium
        canvas.drawText(day.toString(), cx, cy - (paint.ascent() + paint.descent()) / 2f, paint)
    }
}
