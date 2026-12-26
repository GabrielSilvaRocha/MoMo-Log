package br.com.mo2log.mobile.ui

import android.annotation.SuppressLint
import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import br.com.mo2log.mobile.bluetooth.EarbudBatteryDisplay
import kotlin.math.ceil

/** Pilula com a bateria do fone. Fica acima do menu ou dos botoes da corrida; tocar pede nova leitura. */
@SuppressLint("ViewConstructor")
class Mo2EarbudBatteryView(
    context: Context,
    private val textScale: Float,
    onRefresh: () -> Unit,
) : LinearLayout(context) {
    private var shown: EarbudBatteryDisplay? = null
    private var fittedWidth = -1

    init {
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = context.mo2Dp(HEIGHT_DP)
        setPadding(context.mo2Dp(8), 0, context.mo2Dp(18), 0)
        foreground = Mo2Drawables.rippleForeground(context, Mo2Colors.Ripple, HEIGHT_DP / 2)
        isFocusable = true
        visibility = View.GONE
        setOnClickListener {
            animate().cancel()
            alpha = 0.5f
            animate().alpha(1f).setDuration(600L).start()
            onRefresh()
        }
    }

    fun show(display: EarbudBatteryDisplay?) {
        visibility = if (display == null) View.GONE else View.VISIBLE
        if (display == null || display == shown) return
        shown = display
        removeAllViews()
        fittedWidth = -1
        val strong = if (display.low) Mo2Colors.OnWarningSoft else Mo2Colors.TextPrimary
        val soft = if (display.low) Mo2Colors.OnWarningSoft else Mo2Colors.TextSecondary
        background = Mo2Drawables.rounded(
            context,
            if (display.low) Mo2Colors.WarningSoft else Mo2Colors.SurfaceAlt,
            HEIGHT_DP / 2,
        )
        contentDescription = display.description()

        val badge = FrameLayout(context)
        badge.background = Mo2Drawables.rounded(context, if (display.low) Mo2Colors.Background else Mo2Colors.PrimarySoft, 16)
        badge.addView(
            Mo2ActionIconView(context, Mo2ActionIcon.Earbuds, if (display.low) Mo2Colors.Warning else Mo2Colors.OnPrimarySoft),
            FrameLayout.LayoutParams(context.mo2Dp(22), context.mo2Dp(22), Gravity.CENTER),
        )
        addView(badge, LayoutParams(context.mo2Dp(32), context.mo2Dp(32)).apply { marginEnd = context.mo2Dp(10) })

        if (display.single != null) {
            text(display.single, strong, bold = true)
        } else {
            side("E", display.left, display.leftCharging, strong, soft)
            gap(14)
            side("D", display.right, display.rightCharging, strong, soft)
        }
        display.case?.let { value ->
            gap(12)
            addView(View(context).apply { setBackgroundColor(Mo2Colors.Outline) }, LayoutParams(context.mo2Dp(1), context.mo2Dp(18)))
            gap(12)
            icon(Mo2ActionIcon.EarbudCase, soft, 20)
            gap(6)
            text(value, strong, bold = true)
        }
    }

    /** Em tela estreita com letra grande, reduz o texto ate caber, em vez de cortar o ultimo numero. */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val available = MeasureSpec.getSize(widthMeasureSpec)
        if (MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED && available != fittedWidth) {
            fittedWidth = available
            fitTexts(available)
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private fun fitTexts(available: Int) {
        val texts = (0 until childCount).mapNotNull { getChildAt(it) as? TextView }
        val fullSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, TEXT_SP * textScale, resources.displayMetrics)
        val fixed = paddingLeft + paddingRight + (0 until childCount).map { getChildAt(it) }.filter { it !is TextView }
            .sumOf { child -> child.layoutParams.width + (child.layoutParams as LayoutParams).let { it.marginStart + it.marginEnd } }
        var scale = 1f
        while (true) {
            texts.forEach { it.setTextSize(TypedValue.COMPLEX_UNIT_PX, fullSize * scale) }
            val needed = fixed + texts.sumOf { ceil(it.paint.measureText(it.text.toString())).toInt() }
            if (needed <= available || scale <= 0.6f) return
            scale -= 0.05f
        }
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = "android.widget.Button"
        info.addAction(AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK, "atualizar"))
    }

    private fun side(name: String, value: String, charging: Boolean, strong: Int, soft: Int) {
        text(name, soft, bold = false)
        gap(5)
        text(value, strong, bold = true)
        if (charging) {
            gap(2)
            icon(Mo2ActionIcon.Charging, strong, 14)
        }
    }

    private fun text(value: String, color: Int, bold: Boolean) {
        addView(Mo2Components.label(context, value, color, TEXT_SP * textScale, bold).apply {
            maxLines = 1
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        })
    }

    private fun icon(icon: Mo2ActionIcon, color: Int, sizeDp: Int) {
        addView(Mo2ActionIconView(context, icon, color), LayoutParams(context.mo2Dp(sizeDp), context.mo2Dp(sizeDp)))
    }

    private fun gap(sizeDp: Int) = addView(View(context), LayoutParams(context.mo2Dp(sizeDp), 1))

    companion object {
        const val HEIGHT_DP = 48
        private const val TEXT_SP = 15f
    }
}
