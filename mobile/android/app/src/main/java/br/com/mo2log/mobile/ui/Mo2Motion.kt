package br.com.mo2log.mobile.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import kotlin.math.sign

/**
 * Onde a pessoa esta no app. [key] muda quando o conteudo e outro; [tab] e a posicao na barra de baixo;
 * [depth] cresce a cada tela interna.
 */
data class Mo2Page(val key: String, val tab: Int, val depth: Int)

/** Movimento entre duas telas. [direction] e 1 quando a nova entra pela direita, -1 pela esquerda e 0 quando so aparece. */
data class Mo2PageMove(val stays: Boolean, val direction: Int = 0, val inner: Boolean = false, val returns: Boolean = false)

object Mo2PageMotion {
    fun between(from: Mo2Page?, to: Mo2Page): Mo2PageMove = when {
        from == null -> Mo2PageMove(stays = false)
        from.key == to.key -> Mo2PageMove(stays = true)
        from.tab != to.tab -> Mo2PageMove(stays = false, direction = (to.tab - from.tab).sign)
        else -> Mo2PageMove(
            stays = false,
            direction = (to.depth - from.depth).sign,
            inner = from.depth != to.depth,
            returns = to.depth < from.depth,
        )
    }
}

/** Animacoes curtas do app. Com movimento reduzido, tudo ja aparece no estado final. */
object Mo2Motion {
    private const val PAGE_MILLIS = 220L
    private const val GROW_MILLIS = 260L
    private const val SET_MILLIS = 320L

    val enabled: Boolean
        get() = !Mo2ProgressMemory.reduceMotion && ValueAnimator.areAnimatorsEnabled()

    /** A tela nova entra deslizando de leve; so ela se move, para nao pesar na troca de aba. */
    fun enterPage(page: View, move: Mo2PageMove) {
        if (!enabled || move.stays) return
        page.alpha = 0f
        page.translationX = move.direction * page.context.mo2Dp(if (move.inner) 64 else 32).toFloat()
        page.animate().alpha(1f).translationX(0f).setDuration(PAGE_MILLIS)
            .setInterpolator(DecelerateInterpolator(1.6f)).withLayer().start()
    }

    /** Barra que aparece na base da tela. */
    fun riseIn(view: View) {
        if (!enabled) return
        view.alpha = 0f
        view.translationY = view.context.mo2Dp(48).toFloat()
        view.animate().alpha(1f).translationY(0f).setDuration(PAGE_MILLIS)
            .setInterpolator(DecelerateInterpolator(1.6f)).start()
    }

    /** O bloco cresce ou encolhe a partir da altura que tinha antes de a tela ser refeita. */
    fun resizeFrom(view: View, oldHeight: Int): Boolean {
        val target = view.height
        val params = view.layoutParams
        if (!enabled || params == null || oldHeight <= 0 || oldHeight == target) return false
        params.height = oldHeight
        view.layoutParams = params
        ValueAnimator.ofInt(oldHeight, target).apply {
            duration = GROW_MILLIS
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener {
                params.height = it.animatedValue as Int
                view.layoutParams = params
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    params.height = ViewGroup.LayoutParams.WRAP_CONTENT
                    view.layoutParams = params
                }
            })
            start()
        }
        return true
    }

    /** Serie recem-concluida: a linha muda de cor, o circulo salta e o visto e desenhado da esquerda para a direita. */
    fun completeSet(row: GradientDrawable, from: Int, to: Int, circle: View, check: View) {
        if (!enabled) return
        row.setColor(from)
        circle.scaleX = 0.6f
        circle.scaleY = 0.6f
        circle.animate().scaleX(1f).scaleY(1f).setDuration(SET_MILLIS).setInterpolator(OvershootInterpolator(2.2f)).start()
        val visible = Rect()
        check.clipBounds = visible
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = SET_MILLIS
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                val amount = it.animatedValue as Float
                row.setColor(Mo2Palettes.blend(from, to, amount))
                visible.set(0, 0, (check.width * amount).toInt(), check.height)
                check.clipBounds = visible
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    row.setColor(to)
                    check.clipBounds = null
                }
            })
            start()
        }
    }
}

/** Fundo de botao: ao toque, a pilula fica mais quadrada e volta ao soltar. */
class Mo2MorphDrawable(context: Context, private val restRadius: Float) : GradientDrawable() {
    private val pressedRadius = context.mo2Dp(14).toFloat()
    private var pressed = false
    private var animator: ValueAnimator? = null

    init {
        cornerRadius = restRadius
    }

    override fun isStateful() = true

    override fun onStateChange(stateSet: IntArray): Boolean {
        val colorChanged = super.onStateChange(stateSet)
        val now = android.R.attr.state_pressed in stateSet && android.R.attr.state_enabled in stateSet
        if (now == pressed) return colorChanged
        pressed = now
        morph()
        return true
    }

    private fun morph() {
        animator?.cancel()
        // Sem isto a animacao comecaria em 999dp e so apareceria no fim.
        val full = minOf(restRadius, minOf(bounds.width(), bounds.height()) / 2f)
        val target = if (pressed) minOf(pressedRadius, full) else full
        if (!Mo2Motion.enabled || full <= 0f) {
            cornerRadius = if (pressed) target else restRadius
            return
        }
        animator = ValueAnimator.ofFloat(minOf(cornerRadius, full), target).apply {
            duration = if (pressed) 90L else 200L
            addUpdateListener { cornerRadius = it.animatedValue as Float }
            start()
        }
    }
}
