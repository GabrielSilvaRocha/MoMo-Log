package br.com.mo2log.mobile.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Rect
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Contas do movimento das barras, separadas da tela para poderem ser testadas. */
object Mo2ProgressMotionRules {
    const val FILL_MILLIS = 900L
    const val WAVE_PERIOD_MILLIS = 1200L
    private const val WAVE_FADE_MILLIS = 450f

    /** Preenchimento no instante pedido: sai rapido e desacelera, ou segue constante quando acompanha o relogio. */
    fun fill(from: Float, to: Float, elapsedMillis: Long, durationMillis: Long, steady: Boolean): Float {
        if (durationMillis <= 0L || elapsedMillis >= durationMillis) return to
        val time = elapsedMillis.coerceAtLeast(0L) / durationMillis.toFloat()
        val rest = 1f - time
        val eased = if (steady) time else 1f - rest * rest * rest
        return from + (to - from) * eased
    }

    /** A fase vem do relogio do aparelho: refazer a tela nao faz a onda pular. */
    fun phase(uptimeMillis: Long): Float =
        (uptimeMillis % WAVE_PERIOD_MILLIS) / WAVE_PERIOD_MILLIS.toFloat() * 2f * PI.toFloat()

    /** Altura da onda, de 0 (reta) a 1, indo aos poucos para o estado pedido. */
    fun waveLevel(current: Float, waving: Boolean, frameMillis: Long): Float {
        val step = frameMillis.coerceAtLeast(0L) / WAVE_FADE_MILLIS
        return if (waving) min(1f, current + step) else max(0f, current - step)
    }
}

/**
 * Ultimo ponto mostrado por cada barra. As telas sao refeitas a cada registro; com isto a barra nova
 * continua de onde a anterior parou. Trocar de tela limpa a memoria, e as barras enchem de novo.
 */
object Mo2ProgressMemory {
    var reduceMotion = false
    private var screen = ""
    private val fills = mutableMapOf<String, Float>()
    private val waves = mutableMapOf<String, Float>()

    fun enterScreen(name: String) {
        if (name == screen) return
        screen = name
        fills.clear()
        waves.clear()
    }

    fun fill(key: String?): Float = key?.let(fills::get) ?: 0f
    fun wave(key: String?): Float = key?.let(waves::get) ?: 1f

    fun keep(key: String?, fill: Float, wave: Float) {
        if (key == null) return
        fills[key] = fill
        waves[key] = wave
    }
}

/** Base das barras e dos aneis: anima o preenchimento e faz a onda correr so enquanto aparecem na tela. */
abstract class Mo2ProgressMotionView(
    context: Context,
    private val memoryKey: String?,
    private val wavy: Boolean,
) : View(context) {
    /** Valor em uso no desenho, que persegue [fraction]. */
    protected var shown = Mo2ProgressMemory.fill(memoryKey)
        private set
    protected var waveLevel = if (wavy) Mo2ProgressMemory.wave(memoryKey) else 0f
        private set
    protected val phase: Float
        get() = if (still()) 0f else Mo2ProgressMotionRules.phase(if (lastFrameAt == 0L) SystemClock.uptimeMillis() else lastFrameAt)

    private var from = shown
    private var startedAt = 0L
    private var lastFrameAt = 0L
    private var shownToUser = false
    private var scheduled = false
    private val visibleArea = Rect()
    private val frame = Runnable {
        scheduled = false
        advance()
    }

    /** Duracao fixa em velocidade constante, para valores que mudam a cada segundo. */
    var steadyMillis = 0L

    var fraction: Float = 0f
        set(value) {
            val next = value.coerceIn(0f, 1f)
            if (next == field) return
            field = next
            from = shown
            startedAt = 0L
            wake()
        }

    /** Desligada, a onda se achata e para, como numa corrida pausada. */
    var waving: Boolean = true
        set(value) {
            if (value == field) return
            field = value
            wake()
        }

    private fun still() = Mo2ProgressMemory.reduceMotion || !ValueAnimator.areAnimatorsEnabled()

    private fun wake() {
        if (!isAttachedToWindow || !shownToUser) return
        removeCallbacks(frame)
        scheduled = true
        postOnAnimation(frame)
    }

    private fun advance() {
        if (!isAttachedToWindow || !shownToUser) return
        // Fora da area rolada a barra espera, para encher quando a pessoa chegar nela.
        if (width == 0 || height == 0 || !getGlobalVisibleRect(visibleArea)) {
            scheduleAfter(OFFSCREEN_CHECK_MILLIS)
            return
        }
        val now = SystemClock.uptimeMillis()
        val still = still()
        if (startedAt == 0L) startedAt = now
        val steady = steadyMillis > 0L && abs(fraction - from) < STEADY_LIMIT
        val duration = when {
            still -> 0L
            steady -> steadyMillis
            else -> Mo2ProgressMotionRules.FILL_MILLIS
        }
        shown = Mo2ProgressMotionRules.fill(from, fraction, now - startedAt, duration, steady)
        if (wavy) {
            val elapsed = if (still) Long.MAX_VALUE / 2 else if (lastFrameAt == 0L) 0L else min(now - lastFrameAt, 64L)
            waveLevel = Mo2ProgressMotionRules.waveLevel(waveLevel, waving, elapsed)
        }
        lastFrameAt = now
        Mo2ProgressMemory.keep(memoryKey, shown, waveLevel)
        invalidate()
        val flowing = wavy && !still && fraction > 0f && (waving || waveLevel > 0f)
        // So a transicao curta usa todos os quadros; a onda corre o tempo todo e gasta metade ou menos.
        if (shown != fraction && !steady) scheduleAfter(0L) else if (shown != fraction || flowing) scheduleAfter(WAVE_FRAME_MILLIS)
    }

    private fun scheduleAfter(delay: Long) {
        if (scheduled) return
        scheduled = true
        if (delay == 0L) postOnAnimation(frame) else postOnAnimationDelayed(frame, delay)
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        shownToUser = isVisible
        if (isVisible) wake() else stop()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        wake()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    private fun stop() {
        removeCallbacks(frame)
        scheduled = false
        lastFrameAt = 0L
    }

    private companion object {
        /** Com a espera pelo quadro seguinte da tela, cerca de 30 por segundo. */
        const val WAVE_FRAME_MILLIS = 28L
        const val OFFSCREEN_CHECK_MILLIS = 150L
        /** Saltos maiores, como a troca de etapa, usam a transicao normal. */
        const val STEADY_LIMIT = 0.25f
    }
}
