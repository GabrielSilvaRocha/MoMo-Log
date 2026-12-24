package br.com.mo2log.mobile.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import kotlin.math.min

/** Icone vetorial em dois tons: a cor vem do tema e as partes claras vem da opacidade do desenho. */
internal class Mo2IconDrawable(
    context: Context,
    resource: Int,
    tint: Int,
) {
    private val drawable: Drawable = checkNotNull(context.getDrawable(resource)).mutate().apply { setTint(tint) }

    fun draw(canvas: Canvas, width: Int, height: Int) {
        val size = min(width, height)
        val left = (width - size) / 2
        val top = (height - size) / 2
        drawable.setBounds(left, top, left + size, top + size)
        drawable.draw(canvas)
    }
}
