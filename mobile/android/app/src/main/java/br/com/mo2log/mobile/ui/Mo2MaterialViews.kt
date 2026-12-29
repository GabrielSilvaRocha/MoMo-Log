package br.com.mo2log.mobile.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.util.TypedValue
import android.view.View
import br.com.mo2log.mobile.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun Context.mo2Sp(value: Float): Float =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)

object Mo2Fonts {
    private var display: Typeface? = null
    val Medium: Typeface by lazy { Typeface.create("sans-serif-medium", Typeface.NORMAL) }

    fun display(context: Context): Typeface =
        display ?: context.resources.getFont(R.font.be_vietnam_pro_regular).also { display = it }
}

/** Anel de progresso. O trecho feito pode ser ondulado, como nos indicadores do Material atual. */
@SuppressLint("ViewConstructor")
class Mo2ProgressRingView(
    context: Context,
    private val activeColor: Int,
    private val trackColor: Int,
    strokeDp: Int,
    private val wavy: Boolean = false,
    memoryKey: String? = null,
) : Mo2ProgressMotionView(context, memoryKey, wavy) {
    private val stroke = context.mo2Dp(strokeDp).toFloat()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = stroke
    }
    private val path = Path()
    private val oval = RectF()

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val wave = if (wavy) context.mo2Dp(2).toFloat() else 0f
        val radius = min(width, height) / 2f - stroke / 2f - wave
        if (radius <= 0f) return
        val cx = width / 2f
        val cy = height / 2f
        oval.set(cx - radius, cy - radius, cx + radius, cy + radius)
        val gap = (stroke * 1.6f / radius) * 180f / PI.toFloat()
        val sweep = 360f * shown
        paint.color = trackColor
        when {
            shown <= 0f -> canvas.drawArc(oval, 0f, 360f, false, paint)
            360f - sweep - 2f * gap > 0f ->
                canvas.drawArc(oval, -90f + sweep + gap, 360f - sweep - 2f * gap, false, paint)
        }
        if (shown <= 0f) return
        paint.color = activeColor
        if (!wavy) {
            canvas.drawArc(oval, -90f, sweep, false, paint)
            return
        }
        val phase = phase
        val crest = wave * waveLevel
        val waves = (2f * PI.toFloat() * radius / context.mo2Dp(30)).roundToInt().coerceAtLeast(6)
        val steps = (240 * shown).roundToInt().coerceAtLeast(2)
        path.reset()
        for (step in 0..steps) {
            val angle = 2.0 * PI * shown * step / steps
            val r = radius + crest * sin(waves * angle - phase).toFloat()
            val x = cx + r * sin(angle).toFloat()
            val y = cy - r * cos(angle).toFloat()
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, paint)
    }
}

/** Linha de progresso: onda no trecho feito e trilha reta no restante. */
@SuppressLint("ViewConstructor")
class Mo2WaveProgressView(
    context: Context,
    percent: Int,
    private val activeColor: Int,
    private val trackColor: Int,
    memoryKey: String? = null,
) : Mo2ProgressMotionView(context, memoryKey, wavy = true) {
    private val stroke = context.mo2Dp(4).toFloat()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = stroke
    }
    private val path = Path()

    init {
        fraction = percent.coerceIn(0, 100) / 100f
        contentDescription = "${percent.coerceIn(0, 100)}% concluído"
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(
            resolveSize(suggestedMinimumWidth, widthMeasureSpec),
            resolveSize(context.mo2Dp(16), heightMeasureSpec),
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val start = stroke / 2f
        val end = width - stroke / 2f
        val y = height / 2f
        val split = start + (end - start) * shown
        val gap = if (shown <= 0f) 0f else stroke * 2f
        paint.color = trackColor
        if (split + gap < end) canvas.drawLine(split + gap, y, end, y, paint)
        paint.color = activeColor
        if (shown > 0f) {
            val amplitude = min(height / 2f - stroke / 2f, context.mo2Dp(3).toFloat()).coerceAtLeast(0f) * waveLevel
            val length = context.mo2Dp(22).toFloat()
            val phase = phase
            val step = context.mo2Dp(3) / 2f
            path.reset()
            path.moveTo(start, y - sin(phase) * amplitude)
            var x = start
            while (x < split) {
                x = min(x + step, split)
                path.lineTo(x, y + sin((x - start) / length * 2f * PI.toFloat() - phase) * amplitude)
            }
            canvas.drawPath(path, paint)
        }
        if (shown < 1f) canvas.drawPoint(end, y, paint)
    }
}

/** Barra reta de comparacao: o preenchimento cresce ate o valor. */
@SuppressLint("ViewConstructor")
class Mo2BarProgressView(
    context: Context,
    percent: Int,
    private val activeColor: Int,
    private val trackColor: Int,
    memoryKey: String? = null,
) : Mo2ProgressMotionView(context, memoryKey, wavy = false) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        fraction = percent.coerceIn(0, 100) / 100f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val radius = height / 2f
        paint.color = trackColor
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, paint)
        if (shown <= 0f) return
        paint.color = activeColor
        val end = (width * shown).coerceAtLeast(min(height, width).toFloat())
        canvas.drawRoundRect(0f, 0f, end, height.toFloat(), radius, radius, paint)
    }
}

/** Forma ondulada com a inicial do perfil. */
@SuppressLint("ViewConstructor")
class Mo2AvatarView(
    context: Context,
    private val initial: String,
    shapeColor: Int,
    textColor: Int,
) : View(context) {
    private val shapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shapeColor }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textAlign = Paint.Align.CENTER
        typeface = Mo2Fonts.display(context)
    }
    private val path = Path()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val outer = min(width, height) / 2f
        val wave = outer * 0.07f
        path.reset()
        for (step in 0..180) {
            val angle = 2.0 * PI * step / 180
            val r = outer - wave + wave * cos(9 * angle).toFloat()
            val x = width / 2f + r * cos(angle).toFloat()
            val y = height / 2f + r * sin(angle).toFloat()
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, shapePaint)
        textPaint.textSize = outer * 0.8f
        canvas.drawText(initial, width / 2f, height / 2f - (textPaint.ascent() + textPaint.descent()) / 2f, textPaint)
    }
}

/** Miniatura do app usada para escolher o tema. */
@SuppressLint("ViewConstructor")
class Mo2ThemePreviewView(
    context: Context,
    private val mode: Mo2ThemeMode,
    private val active: Boolean,
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clip = Path()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val radius = context.mo2Dp(20).toFloat()
        val inset = context.mo2Dp(2).toFloat()
        val area = RectF(inset, inset, width - inset, height - inset)
        clip.reset()
        clip.addRoundRect(area, radius, radius, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        drawApp(canvas, Mo2Theme.brandPalette(context, dark = mode == Mo2ThemeMode.Dark))
        if (mode == Mo2ThemeMode.System) {
            val half = Path().apply {
                moveTo(width.toFloat(), 0f)
                lineTo(width.toFloat(), height.toFloat())
                lineTo(0f, height.toFloat())
                close()
            }
            canvas.clipPath(half)
            drawApp(canvas, Mo2Theme.brandPalette(context, dark = true))
        }
        canvas.restore()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = context.mo2Dp(if (active) 3 else 1).toFloat()
        paint.color = if (active) Mo2Colors.Primary else Mo2Colors.Outline
        canvas.drawRoundRect(area, radius, radius, paint)
        paint.style = Paint.Style.FILL
        if (active) {
            val r = context.mo2Dp(13).toFloat()
            val cx = width - r - context.mo2Dp(8)
            val cy = height - r - context.mo2Dp(8)
            canvas.drawCircle(cx, cy, r, paint)
            paint.color = Mo2Colors.OnPrimary
            paint.style = Paint.Style.STROKE
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeWidth = context.mo2Dp(2).toFloat()
            canvas.drawLine(cx - r * 0.4f, cy, cx - r * 0.08f, cy + r * 0.32f, paint)
            canvas.drawLine(cx - r * 0.08f, cy + r * 0.32f, cx + r * 0.42f, cy - r * 0.3f, paint)
            paint.style = Paint.Style.FILL
        }
    }

    private fun drawApp(canvas: Canvas, palette: Mo2Palette) {
        val left = context.mo2Dp(12).toFloat()
        val right = width - left
        var top = context.mo2Dp(12).toFloat()
        fun block(end: Float, heightDp: Int, color: Int) {
            paint.color = color
            val bottom = top + context.mo2Dp(heightDp)
            val r = context.mo2Dp(if (heightDp > 20) 9 else 5).toFloat()
            canvas.drawRoundRect(left, top, end, bottom, r, r, paint)
            top = bottom + context.mo2Dp(6)
        }
        paint.color = palette.background
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        block(left + (right - left) * 0.55f, 7, palette.primary)
        block(right, 30, palette.primaryContainer)
        block(right, 14, palette.surfaceAlt)
        block(right, 14, palette.surfaceAlt)
    }
}

/** Amostra redonda de uma cor de destaque: botao e cartao lado a lado, com anel e marca quando esta em uso. */
@SuppressLint("ViewConstructor")
class Mo2AccentSwatchView(
    context: Context,
    private val palette: Mo2Palette,
    private val active: Boolean,
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val outer = min(width, height) / 2f
        val ring = context.mo2Dp(3).toFloat()
        val r = outer - ring * 2f
        paint.style = Paint.Style.FILL
        paint.color = palette.primaryContainer
        canvas.drawCircle(cx, cy, r, paint)
        paint.color = palette.primary
        canvas.drawArc(cx - r, cy - r, cx + r, cy + r, 135f, 180f, true, paint)
        if (!active) return
        canvas.drawCircle(cx, cy, r * 0.62f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = ring
        canvas.drawCircle(cx, cy, outer - ring / 2f, paint)
        paint.color = palette.onPrimary
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(cx - r * 0.28f, cy, cx - r * 0.06f, cy + r * 0.22f, paint)
        canvas.drawLine(cx - r * 0.06f, cy + r * 0.22f, cx + r * 0.3f, cy - r * 0.2f, paint)
    }
}

/** Fundo de campo com o nome sempre visivel acima do valor digitado. */
class Mo2FieldBackground(context: Context, private val caption: String) : Drawable() {
    private val radius = context.mo2Dp(16).toFloat()
    private val startPadding = context.mo2Dp(16).toFloat()
    private val captionTop = context.mo2Dp(8).toFloat()
    private val focusStroke = context.mo2Dp(2).toFloat()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = context.mo2Sp(12f)
        typeface = Mo2Fonts.Medium
    }

    override fun draw(canvas: Canvas) {
        val focused = state.contains(android.R.attr.state_focused)
        val box = RectF(bounds)
        fill.style = Paint.Style.FILL
        fill.color = Mo2Colors.SurfaceAlt
        canvas.drawRoundRect(box, radius, radius, fill)
        if (focused) {
            fill.style = Paint.Style.STROKE
            fill.strokeWidth = focusStroke
            fill.color = Mo2Colors.Primary
            box.inset(focusStroke / 2f, focusStroke / 2f)
            canvas.drawRoundRect(box, radius, radius, fill)
        }
        text.color = Mo2Colors.TextSecondary
        val room = bounds.width() - startPadding * 2f
        val count = text.breakText(caption, true, room, null)
        val shown = if (count < caption.length) caption.take((count - 1).coerceAtLeast(0)).trim() + "…" else caption
        canvas.drawText(shown, bounds.left + startPadding, bounds.top + captionTop - text.ascent(), text)
    }

    override fun isStateful(): Boolean = true

    override fun onStateChange(state: IntArray): Boolean {
        invalidateSelf()
        return true
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
