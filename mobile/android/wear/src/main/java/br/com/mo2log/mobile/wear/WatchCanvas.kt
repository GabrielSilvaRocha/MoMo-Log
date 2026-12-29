package br.com.mo2log.mobile.wear

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object WatchColors {
    const val Background = 0xFF000000.toInt()
    const val Surface = 0xFF1C231C.toInt()
    const val SurfaceHigh = 0xFF313831.toInt()
    const val Text = 0xFFDFE6DA.toInt()
    const val Muted = 0xFFBFC9BB.toInt()
    const val Dim = 0xFF8A9587.toInt()
    const val Primary = 0xFF4BE277.toInt()
    const val OnPrimary = 0xFF003915.toInt()
    const val PrimarySoft = 0xFF1E4A2B.toInt()
    const val OnPrimarySoft = 0xFFBDF3C6.toInt()
    const val Running = 0xFF89CEFF.toInt()
    const val OnRunning = 0xFF003F5C.toInt()
    const val RunningSoft = 0xFF1D4259.toInt()
    const val OnRunningSoft = 0xFFCDE7FD.toInt()
    const val Warning = 0xFFF2BF48.toInt()
    const val WarningSoft = 0xFF4F401A.toInt()
    const val OnWarningSoft = 0xFFFFE09F.toInt()
    const val ErrorSoft = 0xFF5E1F1D.toInt()
    const val OnErrorSoft = 0xFFFFDAD6.toInt()
}

/**
 * Tela redonda desenhada em uma grade de 225 unidades, como nas imagens aprovadas.
 * A grade acompanha o tamanho do relogio, entao 40 e 44 mm mostram a mesma tela.
 */
@SuppressLint("ViewConstructor")
class WatchCanvas(context: Context, private val onSwipe: (toRight: Boolean) -> Unit) : FrameLayout(context) {
    private val unit = resources.displayMetrics.run { minOf(widthPixels, heightPixels) } / GRID
    private val displayFont: Typeface = resources.getFont(R.font.be_vietnam_pro_regular)
    private val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f

    init {
        setBackgroundColor(WatchColors.Background)
    }

    fun px(value: Float): Int = (value * unit).roundToInt()

    /** [x] e [y] sao o centro. */
    fun place(view: View, x: Float, y: Float, width: Float, height: Float) {
        addView(view, LayoutParams(px(width), px(height)).apply {
            leftMargin = px(x - width / 2f)
            topMargin = px(y - height / 2f)
        })
    }

    fun text(value: CharSequence, size: Float, color: Int = WatchColors.Text, strong: Boolean = false, number: Boolean = false) =
        TextView(context).apply {
            text = value
            gravity = Gravity.CENTER
            includeFontPadding = false
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(color)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, size * unit)
            setTypeface(if (number) displayFont else if (strong) medium else Typeface.DEFAULT)
            fontFeatureSettings = "tnum"
        }

    /** Largura que cabe no circulo nessa altura. */
    fun line(view: TextView, y: Float, height: Float = 24f) {
        val edge = maxOf(abs(y - height / 3f - CENTER), abs(y + height / 3f - CENTER))
        val half = kotlin.math.sqrt((104f * 104f - edge * edge).coerceAtLeast(30f * 30f))
        place(view, CENTER, y, half * 2f, height)
    }

    /** Reduz a letra ate um limite antes de cortar um nome comprido. */
    fun shrink(view: TextView, max: Float, min: Float): TextView {
        view.setAutoSizeTextTypeUniformWithConfiguration(px(min).coerceAtLeast(1), px(max), 1, TypedValue.COMPLEX_UNIT_PX)
        return view
    }

    fun button(
        value: CharSequence, size: Float, background: Int, color: Int, radius: Float = 26f,
        icon: Int = 0, description: String = "", action: (() -> Unit)?,
    ): LinearLayout = LinearLayout(context).apply {
        gravity = Gravity.CENTER
        this.background = shape(background, radius, action != null)
        if (icon != 0) addView(icon(icon, color), LinearLayout.LayoutParams(px(24f), px(24f)).apply { if (value.isNotEmpty()) marginEnd = px(6f) })
        if (value.isNotEmpty()) addView(text(value, size, color, strong = true))
        contentDescription = description.ifBlank { value }
        onTap(action)
    }

    fun shape(color: Int, radius: Float, ripple: Boolean = false) = GradientDrawable().run {
        setColor(color)
        cornerRadius = radius * unit
        if (ripple) RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), this, null) else this
    }

    fun icon(resource: Int, color: Int) = ImageView(context).apply {
        setImageResource(resource)
        imageTintList = ColorStateList.valueOf(color)
    }

    fun View.onTap(action: (() -> Unit)?) {
        isClickable = action != null
        isFocusable = action != null
        if (action != null) setOnClickListener { action() }
    }

    /** Linha com circulo a esquerda, titulo e detalhe. */
    fun row(
        title: String, detail: String, badge: View, badgeColor: Int, background: Int = WatchColors.Surface,
        color: Int = WatchColors.Text, action: (() -> Unit)?,
    ): LinearLayout = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        this.background = shape(background, 26f, action != null)
        setPadding(px(10f), 0, px(12f), 0)
        val circle = FrameLayout(context)
        circle.background = shape(badgeColor, 17f)
        circle.addView(badge, LayoutParams(px(22f), px(22f), Gravity.CENTER))
        addView(circle, LinearLayout.LayoutParams(px(34f), px(34f)))
        val texts = LinearLayout(context)
        texts.orientation = LinearLayout.VERTICAL
        val name = text(title, 15f, color, strong = true)
        name.gravity = Gravity.START
        // Um nome comprido usa duas linhas menores.
        if (name.paint.measureText(title) > px(ROW_TEXT)) {
            name.setTextSize(TypedValue.COMPLEX_UNIT_PX, 12.5f * unit)
            name.maxLines = 2
        }
        texts.addView(name)
        texts.addView(text(detail, 13f, WatchColors.Muted).apply { gravity = Gravity.START })
        addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = px(10f) })
        contentDescription = "$title, $detail"
        onTap(action)
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            downX = event.x
            downY = event.y
        }
        return event.actionMasked == MotionEvent.ACTION_MOVE && isSwipe(event)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_UP && isSwipe(event) && abs(event.x - downX) > width / 6f) {
            onSwipe(event.x > downX)
        }
        return true
    }

    private fun isSwipe(event: MotionEvent): Boolean {
        val dx = abs(event.x - downX)
        return dx > slop * 2 && dx > abs(event.y - downY) * 1.5f
    }

    companion object {
        const val GRID = 225f
        const val CENTER = 112.5f

        /** Largura do texto de uma linha da lista. */
        private const val ROW_TEXT = 121f
    }
}

/** Anel do tempo: a parte que falta e ondulada, como no app do celular. */
@SuppressLint("ViewConstructor")
class TimeRingView(
    context: Context,
    private val color: Int = WatchColors.Primary,
    private val track: Int = WatchColors.PrimarySoft,
    private val wave: Float = 1.7f,
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val oval = RectF()

    var fraction = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onDraw(canvas: Canvas) {
        val unit = width / WatchCanvas.GRID
        val radius = 106f * unit
        val center = width / 2f
        paint.strokeWidth = 6f * unit
        oval.set(center - radius, center - radius, center + radius, center + radius)
        paint.color = track
        val sweep = 360f * fraction
        if (fraction <= 0f) canvas.drawArc(oval, 0f, 360f, false, paint)
        else if (sweep < 350f) canvas.drawArc(oval, -90f + sweep + 5f, 350f - sweep, false, paint)
        if (fraction <= 0f) return
        paint.color = color
        path.reset()
        val steps = (240 * fraction).roundToInt().coerceAtLeast(2)
        for (step in 0..steps) {
            val angle = 2.0 * PI * fraction * step / steps
            val r = radius + wave * unit * sin(34.0 * angle).toFloat()
            val x = center + r * sin(angle).toFloat()
            val y = center - r * cos(angle).toFloat()
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, paint)
    }
}
