package br.com.mo2log.mobile.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import kotlin.math.abs

/** Decide o que acontece ao soltar uma linha arrastada para a esquerda. */
internal object Mo2SwipeRules {
    const val DeleteFraction = 0.38f
    private const val FlingFraction = 0.15f

    fun isPastThreshold(offset: Float, width: Int): Boolean = width > 0 && -offset >= width * DeleteFraction

    /** [velocityX] negativa significa movimento para a esquerda. */
    fun shouldDelete(offset: Float, width: Int, velocityX: Float, flingVelocity: Float): Boolean {
        if (width <= 0 || velocityX >= flingVelocity) return false
        return isPastThreshold(offset, width) ||
            (velocityX <= -flingVelocity && -offset >= width * FlingFraction)
    }

    /** Sem permissao para excluir, a linha oferece resistencia e cede pouco. */
    fun offsetFor(drag: Float, width: Int, canDelete: Boolean): Float {
        val left = drag.coerceIn(-width.toFloat(), 0f)
        return if (canDelete) left else (left * 0.3f).coerceAtLeast(-width * 0.2f)
    }
}

/** Linha que revela um fundo vermelho com lixeira ao ser arrastada para a esquerda. */
@SuppressLint("ViewConstructor")
class Mo2SwipeToDeleteLayout(
    context: Context,
    private val content: View,
    first: Boolean,
    last: Boolean,
    private val canDelete: Boolean,
    private val onBlocked: () -> Unit,
    private val onDelete: () -> Unit,
) : FrameLayout(context) {
    private val icon = Mo2ActionIconView(context, Mo2ActionIcon.Trash, Mo2Colors.OnErrorSoft)
    private val iconActive = Mo2ActionIconView(context, Mo2ActionIcon.Trash, Color.WHITE)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rect = RectF()
    private val gap = context.mo2Dp(3).toFloat()
    private val innerRadius = context.mo2Dp(14).toFloat()
    private val topRadius = context.mo2Dp(if (first) 24 else 6).toFloat()
    private val bottomRadius = context.mo2Dp(if (last) 24 else 6).toFloat()
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val flingVelocity = context.mo2Dp(700).toFloat()
    private var velocity: VelocityTracker? = null
    private var downX = 0f
    private var downY = 0f
    private var dragStartX = 0f
    private var dragging = false
    private var armed = false
    private var removing = false
    private var emphasis = 0f
    private var emphasisAnimator: ValueAnimator? = null

    init {
        setWillNotDraw(false)
        val size = context.mo2Dp(28)
        listOf(icon, iconActive).forEach { view ->
            view.alpha = 0f
            view.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            addView(view, LayoutParams(size, size, android.view.Gravity.END or android.view.Gravity.CENTER_VERTICAL).apply {
                marginEnd = context.mo2Dp(24)
            })
        }
        addView(content, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    // Os campos de texto pedem exclusividade do toque ao mover o cursor; aqui o arraste lateral tem prioridade.
    override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
        parent?.requestDisallowInterceptTouchEvent(disallowIntercept)
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        if (removing) return true
        track(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> begin(event)
            MotionEvent.ACTION_MOVE -> return startDragIfNeeded(event)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> releaseTracker()
        }
        return false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (removing) return true
        track(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> begin(event)
            MotionEvent.ACTION_MOVE -> if (startDragIfNeeded(event)) {
                moveTo(Mo2SwipeRules.offsetFor(event.rawX - dragStartX, width, canDelete))
            }
            MotionEvent.ACTION_UP -> finish(cancelled = false)
            MotionEvent.ACTION_CANCEL -> finish(cancelled = true)
        }
        return true
    }

    private fun begin(event: MotionEvent) {
        content.animate().cancel()
        downX = event.rawX
        downY = event.rawY
        dragging = false
    }

    private fun startDragIfNeeded(event: MotionEvent): Boolean {
        if (dragging) return true
        val dx = event.rawX - downX
        val dy = event.rawY - downY
        if (dx < -slop && abs(dx) > abs(dy) * 1.3f) {
            dragging = true
            dragStartX = event.rawX - content.translationX
            parent?.requestDisallowInterceptTouchEvent(true)
        }
        return dragging
    }

    private fun track(event: MotionEvent) {
        val tracker = velocity ?: VelocityTracker.obtain().also { velocity = it }
        if (event.actionMasked == MotionEvent.ACTION_DOWN) tracker.clear()
        tracker.addMovement(event)
    }

    private fun releaseTracker() {
        velocity?.recycle()
        velocity = null
    }

    private fun moveTo(offset: Float) {
        content.translationX = offset
        val nowArmed = canDelete && Mo2SwipeRules.isPastThreshold(offset, width)
        if (nowArmed != armed) {
            armed = nowArmed
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            animateEmphasis(if (armed) 1f else 0f)
        }
        updateBackdrop()
    }

    private fun animateEmphasis(target: Float) {
        emphasisAnimator?.cancel()
        emphasisAnimator = ValueAnimator.ofFloat(emphasis, target).apply {
            duration = 160L
            addUpdateListener {
                emphasis = it.animatedValue as Float
                updateBackdrop()
            }
            start()
        }
    }

    private fun updateBackdrop() {
        val reveal = (-content.translationX / context.mo2Dp(64)).coerceIn(0f, 1f)
        val scale = 0.7f + 0.3f * reveal + 0.2f * emphasis
        listOf(icon to 1f - emphasis, iconActive to emphasis).forEach { (view, alpha) ->
            view.alpha = reveal * alpha
            view.scaleX = scale
            view.scaleY = scale
        }
        invalidate()
    }

    private fun finish(cancelled: Boolean) {
        val velocityX = velocity?.let { it.computeCurrentVelocity(1000); it.xVelocity } ?: 0f
        releaseTracker()
        if (!dragging) return
        dragging = false
        parent?.requestDisallowInterceptTouchEvent(false)
        val offset = content.translationX
        when {
            cancelled -> settle()
            !canDelete -> {
                settle()
                if (offset < -context.mo2Dp(16)) onBlocked()
            }
            Mo2SwipeRules.shouldDelete(offset, width, velocityX, flingVelocity) -> remove()
            else -> settle()
        }
    }

    private fun settle() {
        if (armed) {
            armed = false
            animateEmphasis(0f)
        }
        content.animate().translationX(0f).setDuration(220L).setInterpolator(DecelerateInterpolator())
            .setUpdateListener { updateBackdrop() }
            .start()
    }

    private fun remove() {
        removing = true
        animateEmphasis(1f)
        content.animate().translationX(-width.toFloat()).setDuration(180L).setInterpolator(DecelerateInterpolator())
            .setUpdateListener { updateBackdrop() }
            .withEndAction(::collapse)
            .start()
    }

    private fun collapse() {
        val params = layoutParams as? ViewGroup.MarginLayoutParams
        if (!isAttachedToWindow || params == null) return
        val margin = params.topMargin
        val fullHeight = height
        ValueAnimator.ofFloat(1f, 0f).apply {
            duration = 180L
            startDelay = 60L
            addUpdateListener {
                val fraction = it.animatedValue as Float
                params.height = (fullHeight * fraction).toInt()
                params.topMargin = (margin * fraction).toInt()
                alpha = fraction
                layoutParams = params
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (isAttachedToWindow) onDelete()
                }
            })
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val left = width + content.translationX + gap
        if (content.translationX >= 0f || left >= width) return
        rect.set(left.coerceAtLeast(0f), 0f, width.toFloat(), height.toFloat())
        val inner = minOf(innerRadius, rect.width() / 2f)
        val top = minOf(topRadius, rect.width() / 2f)
        val bottom = minOf(bottomRadius, rect.width() / 2f)
        path.rewind()
        path.addRoundRect(rect, floatArrayOf(inner, inner, top, top, bottom, bottom, inner, inner), Path.Direction.CW)
        paint.color = Mo2Palettes.blend(Mo2Colors.ErrorSoft, DeleteRed, emphasis)
        canvas.drawPath(path, paint)
    }

    override fun onDetachedFromWindow() {
        emphasisAnimator?.cancel()
        releaseTracker()
        super.onDetachedFromWindow()
    }

    private companion object {
        /** Vermelho cheio nos dois temas; a lixeira branca sobre ele tem contraste acima de 6:1. */
        const val DeleteRed = 0xFFB3261E.toInt()
    }
}
