package br.com.mo2log.mobile.ui

import android.annotation.SuppressLint
import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout

/** Barra de baixo. A marca da aba fica atras dos itens e corre da aba anterior ate a atual. */
@SuppressLint("ViewConstructor")
class Mo2NavigationBar(
    context: Context,
    items: List<View>,
    private val selected: Int,
    private val previous: Int,
) : FrameLayout(context) {
    private val row = LinearLayout(context)
    private val marker = View(context)
    private var placedWidth = 0

    init {
        marker.background = Mo2Drawables.rounded(context, Mo2Colors.PrimarySoft, Mo2Radius.Pill)
        addView(marker, LayoutParams(context.mo2Dp(Mo2Components.NAV_MARKER_WIDTH), context.mo2Dp(Mo2Components.NAV_MARKER_HEIGHT)))
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(context.mo2Dp(Mo2Spacing.Sm), context.mo2Dp(Mo2Spacing.Xs), context.mo2Dp(Mo2Spacing.Sm), context.mo2Dp(Mo2Spacing.Xs))
        items.forEach { item ->
            row.addView(item, LinearLayout.LayoutParams(0, context.mo2Dp(64), 1f).apply {
                marginStart = context.mo2Dp(2)
                marginEnd = context.mo2Dp(2)
            })
        }
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val item = row.getChildAt(selected) as? LinearLayout ?: return
        val slot = item.getChildAt(0) ?: return
        marker.translationY = (item.top + slot.top).toFloat()
        // Outras medidas nao interrompem a marca no meio do caminho.
        if (placedWidth == width) return
        val first = placedWidth == 0
        placedWidth = width
        val target = (item.left + slot.left).toFloat()
        val origin = row.getChildAt(previous)
        if (!first || origin == null || previous == selected || !Mo2Motion.enabled) {
            marker.translationX = target
            return
        }
        marker.translationX = target + (origin.left - item.left)
        marker.animate().translationX(target).setDuration(MARKER_MILLIS).setInterpolator(DecelerateInterpolator(1.6f)).start()
    }

    private companion object {
        const val MARKER_MILLIS = 260L
    }
}
