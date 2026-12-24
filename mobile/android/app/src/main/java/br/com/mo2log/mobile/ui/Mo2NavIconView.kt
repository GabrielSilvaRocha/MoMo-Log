package br.com.mo2log.mobile.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.View
import br.com.mo2log.mobile.R

enum class Mo2NavIcon(internal val resource: Int) {
    Home(R.drawable.ic_mo2_home),
    Strength(R.drawable.ic_mo2_strength),
    Running(R.drawable.ic_mo2_running),
    More(R.drawable.ic_mo2_more_grid),
}

@SuppressLint("ViewConstructor")
class Mo2NavIconView(
    context: Context,
    icon: Mo2NavIcon,
    tint: Int,
) : View(context) {
    private val drawable = Mo2IconDrawable(context, icon.resource, tint)

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = context.mo2Dp(24)
        setMeasuredDimension(resolveSize(size, widthMeasureSpec), resolveSize(size, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawable.draw(canvas, width, height)
    }
}
