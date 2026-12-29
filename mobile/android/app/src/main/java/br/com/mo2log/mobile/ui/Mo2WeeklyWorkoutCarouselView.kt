package br.com.mo2log.mobile.ui

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import android.view.animation.DecelerateInterpolator
import br.com.mo2log.mobile.R
import kotlin.math.abs
import kotlin.math.max

data class Mo2WeeklyWorkoutActivity(
    val title: String,
    val imageRes: Int,
    val destination: String,
    val planIndex: Int? = null,
    val workoutId: String? = null,
    val completed: Boolean = false,
    val details: String = "",
)

data class Mo2WeeklyWorkoutSlide(
    val day: String,
    val dayIndex: Int,
    val activities: List<Mo2WeeklyWorkoutActivity>,
    val isToday: Boolean = false,
)

object Mo2WeeklyCarouselState {
    const val ACTIVITY_SWITCH_MILLIS = 5000L

    fun normalized(index: Int, size: Int): Int {
        if (size <= 0) return 0
        return ((index % size) + size) % size
    }

    fun next(index: Int, size: Int): Int = normalized(index + 1, size)

    fun previous(index: Int, size: Int): Int = normalized(index - 1, size)

    fun fromIsoDay(day: Int, size: Int = 7): Int = normalized(day.coerceIn(1, 7) - 1, size)

    fun initialIndexForDay(day: Int, scheduledDays: List<Int>): Int {
        if (scheduledDays.isEmpty()) return 0
        val safeDay = day.coerceIn(1, 7)
        val exact = scheduledDays.indexOf(safeDay)
        if (exact >= 0) return exact
        val next = scheduledDays.indexOfFirst { scheduledDay -> scheduledDay > safeDay }
        return if (next >= 0) next else scheduledDays.lastIndex
    }

    fun nextActivity(index: Int, size: Int): Int = normalized(index + 1, size)
}

@SuppressLint("ViewConstructor")
class Mo2WeeklyWorkoutCarouselView(
    context: Context,
    private val slides: List<Mo2WeeklyWorkoutSlide>,
    initialIndex: Int,
    private val reduceMotion: Boolean,
    private val onSlideChanged: (Int) -> Unit,
    private val onSlideClick: (Mo2WeeklyWorkoutSlide, Mo2WeeklyWorkoutActivity) -> Unit,
) : View(context) {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val displayTypeface = Mo2Fonts.display(context)
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val bitmaps: Map<Int, Bitmap?> = slides
        .flatMap { slide -> slide.activities }
        .map { activity -> activity.imageRes }
        .distinct()
        .associateWith { imageRes -> BitmapFactory.decodeResource(resources, imageRes) }
    private val autoSwitchHandler = Handler(Looper.getMainLooper())

    private var currentIndex = Mo2WeeklyCarouselState.normalized(initialIndex, slides.size)
    private var previousIndex = currentIndex
    private var currentActivityIndex = 0
    private var previousActivityIndex = 0
    private var transitionProgress = 1f
    private var animator: ValueAnimator? = null
    private var downX = 0f
    private var downY = 0f
    private val autoSwitchRunnable = object : Runnable {
        override fun run() {
            val activities = slides.getOrNull(currentIndex)?.activities.orEmpty()
            if (activities.size > 1) {
                changeActivity(Mo2WeeklyCarouselState.nextActivity(currentActivityIndex, activities.size))
            }
        }
    }

    init {
        isClickable = true
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        updateContentDescription()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val measuredWidth = resolveSize(suggestedMinimumWidth, widthMeasureSpec)
        val desiredHeight = max(context.mo2Dp(372), sp(330f).toInt())
        setMeasuredDimension(measuredWidth, resolveSize(desiredHeight, heightMeasureSpec))
    }

    private fun peekWidth(): Float =
        if (slides.size > 1) minOf(context.mo2Dp(77).toFloat(), width * 0.2f) else context.mo2Dp(Mo2Spacing.Lg).toFloat()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (slides.isEmpty() || width <= 0 || height <= 0) return
        val gap = context.mo2Dp(Mo2Spacing.Sm).toFloat()
        val split = width - peekWidth()
        val hero = RectF(0f, 0f, if (slides.size > 1) split - gap else split, height.toFloat())
        val fading = transitionProgress < 1f &&
            (previousIndex != currentIndex || previousActivityIndex != currentActivityIndex)
        drawClipped(canvas, hero) {
            if (fading) drawHero(canvas, hero, previousIndex, previousActivityIndex)
            val checkpoint = canvas.saveLayerAlpha(hero, if (fading) (transitionProgress * 255f).toInt() else 255)
            drawHero(canvas, hero, currentIndex, currentActivityIndex)
            canvas.restoreToCount(checkpoint)
        }
        if (slides.size > 1) {
            // A largura real passa da borda para mostrar que ha mais dias ao lado.
            val peek = RectF(split, 0f, split + context.mo2Dp(110), height.toFloat())
            drawClipped(canvas, peek) { drawPeek(canvas, peek, Mo2WeeklyCarouselState.next(currentIndex, slides.size)) }
        }
    }

    private fun drawClipped(canvas: Canvas, area: RectF, draw: () -> Unit) {
        val radius = context.mo2Dp(32).toFloat()
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(area, radius, radius, Path.Direction.CW) })
        draw()
        canvas.restore()
    }

    private fun drawPhoto(canvas: Canvas, area: RectF, imageRes: Int, from: Float, to: Float, shade: Int) {
        val bitmap = bitmaps[imageRes]
        if (bitmap != null) {
            canvas.drawBitmap(bitmap, sourceRect(bitmap, area), area, imagePaint)
        } else {
            fillPaint.color = Mo2Colors.SurfaceAlt
            canvas.drawRect(area, fillPaint)
        }
        fillPaint.shader = LinearGradient(
            0f, area.height() * from, 0f, area.height() * to, 0x00040E08, shade, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(area, fillPaint)
        fillPaint.shader = null
    }

    private fun drawPeek(canvas: Canvas, area: RectF, index: Int) {
        val slide = slides[index]
        drawPhoto(canvas, area, slide.activities.first().imageRes, 0.35f, 1f, 0xE0040E08.toInt())
        drawText(
            canvas, slide.day.take(3), area.left + context.mo2Dp(14), area.bottom - context.mo2Dp(22),
            16f, OnPhoto, Mo2Fonts.Medium, Paint.Align.LEFT,
        )
    }

    private fun drawHero(canvas: Canvas, area: RectF, index: Int, activityIndex: Int) {
        val slide = slides[index]
        val activity = slide.activities[Mo2WeeklyCarouselState.normalized(activityIndex, slide.activities.size)]
        val running = activity.destination == "running"
        drawPhoto(canvas, area, activity.imageRes, 0.28f, 0.66f, 0xE6040E08.toInt())

        val pad = context.mo2Dp(20).toFloat()
        val room = area.width() - pad * 2f
        val button = RectF(area.left + pad, area.bottom - pad - context.mo2Dp(56), area.right - pad, area.bottom - pad)
        fillPaint.color = if (activity.completed) photoNeutral else photoPrimary
        canvas.drawRoundRect(button, button.height() / 2f, button.height() / 2f, fillPaint)
        val action = when {
            activity.completed -> "Ver treino"
            running -> "Abrir corrida"
            else -> "Abrir treino"
        }
        drawText(
            canvas, action, button.centerX(), button.centerY() + sp(6f), 16f,
            if (activity.completed) OnPhoto else onPhotoPrimary, Mo2Fonts.Medium, Paint.Align.CENTER,
        )

        var baseline = button.top - context.mo2Dp(18)
        if (activity.details.isNotBlank()) {
            drawFittedText(canvas, activity.details, area.left + pad, baseline, room, 15f, 12f, Typeface.DEFAULT)
            baseline -= sp(26f)
        }
        val title = titleLines(activity.title, room)
        title.asReversed().forEach { line ->
            drawFittedText(canvas, line, area.left + pad, baseline, room, 26f, 18f, displayTypeface)
            baseline -= sp(31f)
        }

        val chipText = buildString {
            append(if (slide.isToday) "Hoje, " + slide.day.lowercase().substringBefore("-") else slide.day)
            if (activity.completed) append(" · feito")
            if (slide.activities.size > 1) {
                append(" · ").append(Mo2WeeklyCarouselState.normalized(activityIndex, slide.activities.size) + 1)
                    .append(" de ").append(slide.activities.size)
            }
        }
        textPaint.typeface = Mo2Fonts.Medium
        textPaint.textSize = sp(13f)
        val chipHeight = max(context.mo2Dp(32).toFloat(), sp(26f))
        val chipBottom = baseline + sp(2f)
        val chip = RectF(
            area.left + pad, chipBottom - chipHeight,
            minOf(area.left + pad + textPaint.measureText(chipText) + context.mo2Dp(24), area.right - pad), chipBottom,
        )
        fillPaint.color = if (running) photoRunning else photoStrength
        canvas.drawRoundRect(chip, context.mo2Dp(10).toFloat(), context.mo2Dp(10).toFloat(), fillPaint)
        drawText(
            canvas, chipText, chip.left + context.mo2Dp(12), chip.centerY() + sp(4.5f), 13f,
            if (running) onPhotoRunning else onPhotoStrength, Mo2Fonts.Medium, Paint.Align.LEFT,
        )
    }

    /** Divide o titulo em ate duas linhas, sem cortar palavras. */
    private fun titleLines(title: String, room: Float): List<String> {
        textPaint.typeface = displayTypeface
        textPaint.textSize = sp(26f)
        if (textPaint.measureText(title) <= room) return listOf(title)
        val words = title.split(' ')
        var count = 1
        while (count < words.size && textPaint.measureText(words.take(count + 1).joinToString(" ")) <= room) count++
        if (count >= words.size) return listOf(title)
        return listOf(words.take(count).joinToString(" "), words.drop(count).joinToString(" "))
    }

    private fun sourceRect(bitmap: Bitmap, target: RectF): android.graphics.Rect {
        val targetRatio = target.width() / target.height()
        val bitmapRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        return if (bitmapRatio > targetRatio) {
            val sourceWidth = (bitmap.height * targetRatio).toInt()
            val left = (bitmap.width - sourceWidth) / 2
            android.graphics.Rect(left, 0, left + sourceWidth, bitmap.height)
        } else {
            val sourceHeight = (bitmap.width / targetRatio).toInt()
            val top = (bitmap.height - sourceHeight) / 2
            android.graphics.Rect(0, top, bitmap.width, top + sourceHeight)
        }
    }

    private fun drawFittedText(
        canvas: Canvas,
        text: String,
        x: Float,
        baseline: Float,
        maxWidth: Float,
        sizeSp: Float,
        minSp: Float,
        typeface: Typeface,
    ) {
        textPaint.typeface = typeface
        textPaint.textSize = sp(sizeSp)
        textPaint.letterSpacing = 0f
        while (textPaint.measureText(text) > maxWidth && textPaint.textSize > sp(minSp)) {
            textPaint.textSize -= sp(0.5f)
        }
        val fittedText = if (textPaint.measureText(text) <= maxWidth) {
            text
        } else {
            val suffix = "…"
            val availableWidth = (maxWidth - textPaint.measureText(suffix)).coerceAtLeast(0f)
            val count = textPaint.breakText(text, true, availableWidth, null)
            text.take(count).trimEnd() + suffix
        }
        textPaint.color = OnPhoto
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(fittedText, x, baseline, textPaint)
    }

    private fun drawText(
        canvas: Canvas,
        text: String,
        x: Float,
        baseline: Float,
        sizeSp: Float,
        color: Int,
        typeface: Typeface,
        align: Paint.Align,
    ) {
        textPaint.color = color
        textPaint.textSize = sp(sizeSp)
        textPaint.typeface = typeface
        textPaint.textAlign = align
        textPaint.letterSpacing = 0f
        canvas.drawText(text, x, baseline, textPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (slides.isEmpty()) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val horizontal = abs(event.x - downX)
                val vertical = abs(event.y - downY)
                if (horizontal > touchSlop && horizontal > vertical) {
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                val deltaX = event.x - downX
                val deltaY = event.y - downY
                val swipeThreshold = max(touchSlop * 3f, width * 0.12f)
                if (abs(deltaX) >= swipeThreshold && abs(deltaX) > abs(deltaY)) {
                    if (deltaX < 0f) showNext() else showPrevious()
                } else if (abs(deltaX) < touchSlop * 2f && abs(deltaY) < touchSlop * 2f) {
                    if (slides.size > 1 && event.x >= width - peekWidth()) showNext() else performClick()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        slides.getOrNull(currentIndex)?.let { slide ->
            currentActivity()?.let { activity -> onSlideClick(slide, activity) }
        }
        return true
    }

    private fun showNext() = changeSlide(Mo2WeeklyCarouselState.next(currentIndex, slides.size))

    private fun showPrevious() = changeSlide(Mo2WeeklyCarouselState.previous(currentIndex, slides.size))

    private fun changeSlide(targetIndex: Int) {
        val target = Mo2WeeklyCarouselState.normalized(targetIndex, slides.size)
        if (target == currentIndex) return
        animator?.cancel()
        previousIndex = currentIndex
        previousActivityIndex = currentActivityIndex
        currentIndex = target
        currentActivityIndex = 0
        onSlideChanged(currentIndex)
        updateContentDescription()
        scheduleAutoSwitch()
        if (reduceMotion) {
            transitionProgress = 1f
            invalidate()
            announceForAccessibility(contentDescription)
            return
        }

        transitionProgress = 0f
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 150L
            interpolator = DecelerateInterpolator()
            addUpdateListener { animation ->
                transitionProgress = animation.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun changeActivity(targetIndex: Int) {
        val activities = slides.getOrNull(currentIndex)?.activities.orEmpty()
        if (activities.size <= 1) return
        val target = Mo2WeeklyCarouselState.normalized(targetIndex, activities.size)
        if (target == currentActivityIndex) return
        animator?.cancel()
        previousIndex = currentIndex
        previousActivityIndex = currentActivityIndex
        currentActivityIndex = target
        updateContentDescription()
        scheduleAutoSwitch()
        if (reduceMotion) {
            transitionProgress = 1f
            invalidate()
            return
        }
        transitionProgress = 0f
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 150L
            interpolator = DecelerateInterpolator()
            addUpdateListener { animation ->
                transitionProgress = animation.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun currentActivity(): Mo2WeeklyWorkoutActivity? {
        val activities = slides.getOrNull(currentIndex)?.activities.orEmpty()
        if (activities.isEmpty()) return null
        return activities[Mo2WeeklyCarouselState.normalized(currentActivityIndex, activities.size)]
    }

    private fun scheduleAutoSwitch() {
        autoSwitchHandler.removeCallbacks(autoSwitchRunnable)
        if (isAttachedToWindow && slides.getOrNull(currentIndex)?.activities.orEmpty().size > 1) {
            autoSwitchHandler.postDelayed(autoSwitchRunnable, Mo2WeeklyCarouselState.ACTIVITY_SWITCH_MILLIS)
        }
    }

    private fun updateContentDescription() {
        contentDescription = slides.getOrNull(currentIndex)?.let { slide ->
            val activity = currentActivity()
            slide.day + ", " + activity?.title.orEmpty() +
                (if (activity?.completed == true) ", concluído" else ", pendente") +
                ". Dia " + (currentIndex + 1) + " de " + slides.size + ". Deslize para trocar."
        }.orEmpty()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        scheduleAutoSwitch()
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        autoSwitchHandler.removeCallbacks(autoSwitchRunnable)
        super.onDetachedFromWindow()
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        if (slides.size > 1) {
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
        }
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean = when (action) {
        AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> { showNext(); true }
        AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> { showPrevious(); true }
        else -> super.performAccessibilityAction(action, arguments)
    }

    private fun sp(value: Float): Float = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_SP,
        value,
        resources.displayMetrics,
    )

    /** Cores sobre foto: iguais no claro e no escuro, porque a foto e sempre escurecida. */
    private val accent = Mo2Theme.accent(context)
    private val onDark = Mo2Palettes.of(accent, dark = true)
    private val chips = Mo2Palettes.of(accent, dark = false)
    private val photoPrimary = onDark.primary
    private val onPhotoPrimary = onDark.onPrimary
    private val photoNeutral = if (accent == Mo2Accent.Green) 0xFF3A4A3E.toInt() else onDark.border
    private val photoRunning = if (chips.running == Mo2Palettes.Light.running) 0xFFCBE6FF.toInt() else chips.runningContainer
    private val onPhotoRunning = chips.onRunningContainer
    private val photoStrength = chips.primaryContainer
    private val onPhotoStrength = chips.onPrimaryContainer

    private companion object {
        const val OnPhoto = -0x1
    }
}
