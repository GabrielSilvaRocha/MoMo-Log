package br.com.mo2log.mobile.ui

import android.annotation.SuppressLint
import android.content.Context
import android.view.ViewGroup
import kotlin.math.max

/** Botoes lado a lado que passam para a linha de baixo quando nao cabem. */
@SuppressLint("ViewConstructor")
class Mo2FlowLayout(context: Context, gapDp: Int = Mo2Spacing.Sm) : ViewGroup(context) {
    private val gap = context.mo2Dp(gapDp)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            child.measure(
                MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST),
                getChildMeasureSpec(heightMeasureSpec, 0, child.layoutParams.height),
            )
        }
        setMeasuredDimension(width, resolveSize(place(width) { _, _, _ -> }, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        place(right - left) { index, x, y ->
            val child = getChildAt(index)
            child.layout(x, y, x + child.measuredWidth, y + child.measuredHeight)
        }
    }

    private fun place(width: Int, put: (Int, Int, Int) -> Unit): Int {
        var x = 0
        var y = 0
        var line = 0
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (x > 0 && x + child.measuredWidth > width) {
                x = 0
                y += line + gap
                line = 0
            }
            put(index, x, y)
            x += child.measuredWidth + gap
            line = max(line, child.measuredHeight)
        }
        return y + line
    }
}
