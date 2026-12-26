package br.com.mo2log.mobile.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import br.com.mo2log.mobile.R
import kotlin.math.min

/** Sem [resource], o icone e um sinal simples (seta, mais, x) desenhado em traco. */
enum class Mo2ActionIcon(internal val resource: Int? = null) {
    Back,
    Search(R.drawable.ic_mo2_search),
    Filter(R.drawable.ic_mo2_filter),
    Clear,
    Heart(R.drawable.ic_mo2_heart),
    HeartFilled(R.drawable.ic_mo2_heart_filled),
    More,
    Edit(R.drawable.ic_mo2_edit),
    Pause(R.drawable.ic_mo2_pause),
    Play(R.drawable.ic_mo2_play),
    Plus,
    Register(R.drawable.ic_mo2_register),
    Warning(R.drawable.ic_mo2_warning),
    ChevronRight,
    Star(R.drawable.ic_mo2_star),
    StarFilled(R.drawable.ic_mo2_star_filled),
    Dumbbell(R.drawable.ic_mo2_strength),
    Calendar(R.drawable.ic_mo2_calendar),
    Target(R.drawable.ic_mo2_target),
    History(R.drawable.ic_mo2_history),
    Chart(R.drawable.ic_mo2_chart),
    Coach(R.drawable.ic_mo2_coach),
    Person(R.drawable.ic_mo2_person),
    Backup(R.drawable.ic_mo2_backup),
    Import(R.drawable.ic_mo2_import_file),
    Image(R.drawable.ic_mo2_image),
    Accessibility(R.drawable.ic_mo2_accessibility),
    Voice(R.drawable.ic_mo2_voice),
    Diagnostics(R.drawable.ic_mo2_diagnostics),
    Trash(R.drawable.ic_mo2_trash),
    Check,
    Stop(R.drawable.ic_mo2_stop),
    Skip(R.drawable.ic_mo2_skip),
    Swap(R.drawable.ic_mo2_swap),
    Info(R.drawable.ic_mo2_info),
    ChevronLeft,
    Palette(R.drawable.ic_mo2_palette),
    Earbuds(R.drawable.ic_mo2_earbuds),
    EarbudCase(R.drawable.ic_mo2_earbud_case),
    Charging(R.drawable.ic_mo2_charging),
}

@SuppressLint("ViewConstructor")
class Mo2ActionIconView(
    context: Context,
    icon: Mo2ActionIcon,
    tint: Int,
) : View(context) {
    private var currentIcon = icon
    private val iconTint = tint
    private var drawable = loadDrawable(icon)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tint
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun updateIcon(icon: Mo2ActionIcon) {
        currentIcon = icon
        drawable = loadDrawable(icon)
        invalidate()
    }

    private fun loadDrawable(icon: Mo2ActionIcon): Mo2IconDrawable? =
        icon.resource?.let { Mo2IconDrawable(context, it, iconTint) }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = context.mo2Dp(24)
        setMeasuredDimension(resolveSize(size, widthMeasureSpec), resolveSize(size, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawable?.let {
            it.draw(canvas, width, height)
            return
        }
        val size = min(width, height).toFloat()
        val scale = size / 24f
        canvas.save()
        canvas.translate((width - size) / 2f, (height - size) / 2f)
        canvas.scale(scale, scale)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f

        when (currentIcon) {
            Mo2ActionIcon.Back -> drawBack(canvas)
            Mo2ActionIcon.Clear -> drawClear(canvas)
            Mo2ActionIcon.More -> drawMore(canvas)
            Mo2ActionIcon.Plus -> drawPlus(canvas)
            Mo2ActionIcon.ChevronLeft -> drawPolyline(canvas, 15f, 5f, 8f, 12f, 15f, 19f)
            Mo2ActionIcon.ChevronRight -> drawPolyline(canvas, 9f, 5f, 16f, 12f, 9f, 19f)
            Mo2ActionIcon.Check -> drawPolyline(canvas, 5f, 12.5f, 10f, 17.5f, 19.5f, 7f)
            else -> Unit
        }
        canvas.restore()
    }

    private fun drawPolyline(canvas: Canvas, vararg points: Float) {
        for (index in 0..points.size - 4 step 2) {
            canvas.drawLine(points[index], points[index + 1], points[index + 2], points[index + 3], paint)
        }
    }

    private fun drawBack(canvas: Canvas) {
        canvas.drawLine(20f, 12f, 4f, 12f, paint)
        canvas.drawLine(4f, 12f, 10f, 6f, paint)
        canvas.drawLine(4f, 12f, 10f, 18f, paint)
    }

    private fun drawClear(canvas: Canvas) {
        canvas.drawLine(6f, 6f, 18f, 18f, paint)
        canvas.drawLine(18f, 6f, 6f, 18f, paint)
    }

    private fun drawMore(canvas: Canvas) {
        paint.style = Paint.Style.FILL
        canvas.drawCircle(12f, 5f, 1.6f, paint)
        canvas.drawCircle(12f, 12f, 1.6f, paint)
        canvas.drawCircle(12f, 19f, 1.6f, paint)
    }

    private fun drawPlus(canvas: Canvas) {
        canvas.drawLine(12f, 5f, 12f, 19f, paint)
        canvas.drawLine(5f, 12f, 19f, 12f, paint)
    }
}
