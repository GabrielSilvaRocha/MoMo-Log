package br.com.mo2log.mobile.ui

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.ColorDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import br.com.mo2log.mobile.R
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Cria um texto ja com o tamanho ajustado as preferencias de acessibilidade da tela. */
typealias Mo2Text = (text: String, color: Int, size: Float, bold: Boolean) -> TextView

private val PtBr = Locale("pt", "BR")

private fun wrap(top: Int = 0) = LinearLayout.LayoutParams(
    LinearLayout.LayoutParams.MATCH_PARENT,
    LinearLayout.LayoutParams.WRAP_CONTENT,
).apply { topMargin = top }

/** Papel do painel: define o par de cores do icone e dos controles. */
enum class Mo2Tone {
    Primary, Running, Warning, Danger;

    val accent: Int
        get() = when (this) {
            Primary -> Mo2Colors.Primary
            Running -> Mo2Colors.Running
            Warning -> Mo2Colors.Warning
            Danger -> Mo2Colors.Error
        }
    val soft: Int
        get() = when (this) {
            Primary -> Mo2Colors.PrimarySoft
            Running -> Mo2Colors.RunningSoft
            Warning -> Mo2Colors.WarningSoft
            Danger -> Mo2Colors.ErrorSoft
        }
    val onSoft: Int
        get() = when (this) {
            Primary -> Mo2Colors.OnPrimarySoft
            Running -> Mo2Colors.OnRunningSoft
            Warning -> Mo2Colors.OnWarningSoft
            Danger -> Mo2Colors.OnErrorSoft
        }
}

/** Limita a altura para o painel nunca cobrir a tela inteira. */
@SuppressLint("ViewConstructor")
private class Mo2SheetLayout(context: Context, private val fill: Boolean) : LinearLayout(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val limit = (resources.displayMetrics.heightPixels * 0.9f).roundToInt()
        val offered = MeasureSpec.getSize(heightMeasureSpec)
        val height = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED || offered == 0) limit else minOf(limit, offered)
        super.onMeasure(
            widthMeasureSpec,
            MeasureSpec.makeMeasureSpec(height, if (fill) MeasureSpec.EXACTLY else MeasureSpec.AT_MOST),
        )
    }
}

/** Painel de baixo: cabecalho com icone, corpo que rola e acoes sempre visiveis no rodape. */
class Mo2Sheet(
    private val context: Context,
    private val text: Mo2Text,
    private val reduceMotion: Boolean,
    icon: Mo2ActionIcon,
    title: String,
    subtitle: String = "",
    val tone: Mo2Tone = Mo2Tone.Primary,
    private val stackActions: Boolean = false,
    fill: Boolean = false,
) {
    val dialog: Dialog = object : Dialog(context) {
        override fun onStop() {
            super.onStop()
            opened.remove(this@Mo2Sheet)
        }
    }
    val body = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val panel: LinearLayout = Mo2SheetLayout(context, fill)
    private val fixed = fill
    private var footer: View? = null
    private var notice: TextView? = null
    private val hideNotice = Runnable { notice?.visibility = View.GONE }

    init {
        panel.orientation = LinearLayout.VERTICAL
        panel.background = Mo2Drawables.rounded(context, Mo2Colors.Surface, 32)
        panel.clipToOutline = true
        // Evita que o primeiro campo abra o teclado sozinho.
        panel.isFocusableInTouchMode = true

        val top = LinearLayout(context)
        top.orientation = LinearLayout.VERTICAL
        top.setPadding(dp(20), dp(12), dp(12), dp(8))
        val handle = View(context)
        handle.background = Mo2Drawables.rounded(context, Mo2Colors.Outline, Mo2Radius.Pill)
        top.addView(handle, LinearLayout.LayoutParams(dp(36), dp(4)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            bottomMargin = dp(12)
        })
        val header = LinearLayout(context)
        header.gravity = Gravity.CENTER_VERTICAL
        val circle = FrameLayout(context)
        circle.background = Mo2Drawables.rounded(context, tone.soft, 16)
        circle.addView(Mo2ActionIconView(context, icon, tone.onSoft), FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
        header.addView(circle, LinearLayout.LayoutParams(dp(48), dp(48)))
        val texts = LinearLayout(context)
        texts.orientation = LinearLayout.VERTICAL
        texts.addView(text(title, Mo2Colors.TextPrimary, 22f, true))
        if (subtitle.isNotBlank()) texts.addView(text(subtitle, Mo2Colors.TextSecondary, 14f, false).apply {
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        header.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(14)
            marginEnd = dp(8)
        })
        val close = FrameLayout(context)
        close.foreground = Mo2Drawables.rippleForeground(context, Mo2Colors.Ripple, Mo2Radius.Pill)
        close.contentDescription = "Fechar"
        close.isFocusable = true
        close.addView(Mo2ActionIconView(context, Mo2ActionIcon.Clear, Mo2Colors.TextSecondary), FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
        close.setOnClickListener { dialog.dismiss() }
        header.addView(close, LinearLayout.LayoutParams(dp(48), dp(48)))
        top.addView(header)
        dragToDismiss(top)
        panel.addView(top)

        body.setPadding(dp(20), dp(4), dp(20), dp(12))
        if (fill) {
            panel.addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        } else {
            val scroll = ScrollView(context)
            scroll.isVerticalScrollBarEnabled = false
            scroll.addView(body)
            panel.addView(scroll, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT, 1f,
            ))
        }
    }

    fun add(view: View, top: Int = 12): Mo2Sheet {
        // Campos de texto trazem altura propria; o resto se ajusta ao conteudo.
        val fixedHeight = view.layoutParams?.height?.takeIf { it > 0 }
        body.addView(view, wrap(if (body.childCount == 0) 0 else dp(top)).apply { if (fixedHeight != null) height = fixedHeight })
        return this
    }

    fun section(title: String): Mo2Sheet = add(
        text(title, Mo2Colors.TextSecondary, 14f, true).apply { setPadding(dp(4), 0, 0, 0) }, 20,
    )

    /** Acao principal em destaque; a secundaria fica ao lado ou abaixo em telas apertadas. */
    fun actions(primary: View, secondary: View? = null): Mo2Sheet {
        val footer = LinearLayout(context)
        footer.setPadding(dp(20), dp(8), dp(20), dp(20))
        if (secondary == null) {
            footer.addView(primary, LinearLayout.LayoutParams(0, dp(56), 1f))
        } else if (stackActions) {
            footer.orientation = LinearLayout.VERTICAL
            footer.addView(primary, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)))
            footer.addView(secondary, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { topMargin = dp(8) })
        } else {
            footer.addView(secondary, LinearLayout.LayoutParams(0, dp(56), 1f))
            footer.addView(primary, LinearLayout.LayoutParams(0, dp(56), 1.3f).apply { marginStart = dp(8) })
        }
        panel.addView(footer)
        this.footer = footer
        return this
    }

    fun dismiss() = dialog.dismiss()

    /** Aviso dentro do painel, acima das acoes: fora dele ficaria escondido. */
    fun message(message: String) {
        val view = notice ?: text("", Mo2Colors.OnWarningSoft, 14f, true).also { created ->
            created.setPadding(dp(16), dp(12), dp(16), dp(12))
            created.background = Mo2Drawables.rounded(context, Mo2Colors.WarningSoft, 16)
            created.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            val index = footer?.let(panel::indexOfChild) ?: panel.childCount
            panel.addView(created, index, wrap().apply { setMargins(dp(20), dp(4), dp(20), dp(8)) })
            notice = created
        }
        view.text = message
        view.visibility = View.VISIBLE
        view.removeCallbacks(hideNotice)
        view.postDelayed(hideNotice, 6_000L)
    }

    fun show() {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(panel, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        dialog.setCanceledOnTouchOutside(true)
        dialog.window?.let { window ->
            window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window.setGravity(Gravity.BOTTOM)
            window.setWindowAnimations(if (reduceMotion) R.style.Mo2_NoMotion else R.style.Mo2_SheetMotion)
            window.decorView.setPadding(dp(8), 0, dp(8), dp(8))
            window.setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN,
            )
        }
        dialog.show()
        opened.add(this)
        dialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            if (fixed) WindowManager.LayoutParams.MATCH_PARENT else WindowManager.LayoutParams.WRAP_CONTENT,
        )
        if (fixed) (panel.layoutParams as? FrameLayout.LayoutParams)?.let {
            it.gravity = Gravity.BOTTOM
            panel.layoutParams = it
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun dragToDismiss(area: View) {
        var start = 0f
        area.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> start = event.rawY
                MotionEvent.ACTION_MOVE -> panel.translationY = max(0f, event.rawY - start)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    if (panel.translationY > dp(96)) dialog.dismiss() else settle()
            }
            true
        }
    }

    companion object {
        private val opened = mutableListOf<Mo2Sheet>()

        /** O painel de cima, se houver algum aberto. */
        val current: Mo2Sheet?
            get() = opened.lastOrNull { it.dialog.isShowing }
    }

    private fun settle() {
        if (reduceMotion) panel.translationY = 0f else panel.animate().translationY(0f).setDuration(160L).start()
    }

    private fun dp(value: Int) = context.mo2Dp(value)
}

/** Numero com botoes de menos e mais. O valor tambem pode ser digitado. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class Mo2StepperField(
    context: Context,
    textFactory: Mo2Text,
    private val caption: String,
    initial: String,
    private val step: Double,
    private val min: Double,
    private val max: Double,
    private val decimals: Int = 0,
    private val tone: Mo2Tone = Mo2Tone.Primary,
    private val large: Boolean = false,
    private val blankStart: Double = min,
) : LinearLayout(context) {
    private val editor = EditText(context)
    var onChange: (() -> Unit)? = null

    val text: String
        get() = editor.text.toString().trim()
    val value: Double?
        get() = text.replace(',', '.').toDoubleOrNull()

    init {
        orientation = VERTICAL
        background = Mo2Drawables.rounded(context, Mo2Colors.SurfaceAlt, 24)
        setPadding(dp(8), dp(12), dp(8), dp(8))
        addView(textFactory(caption, Mo2Colors.TextSecondary, 14f, true).apply {
            gravity = Gravity.CENTER
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }, wrap())
        val size = if (large) 44f else 26f
        editor.setText(initial.replace(',', '.').toDoubleOrNull()?.let(::format) ?: initial)
        editor.textSize = size
        editor.typeface = if (large) Mo2Fonts.Medium else Mo2Fonts.display(context)
        editor.fontFeatureSettings = "tnum"
        editor.setTextColor(Mo2Colors.TextPrimary)
        editor.setHintTextColor(Mo2Colors.TextSecondary)
        editor.hint = "–"
        editor.contentDescription = caption
        editor.gravity = Gravity.CENTER
        editor.background = null
        editor.setPadding(0, 0, 0, 0)
        editor.setSingleLine(true)
        editor.setSelectAllOnFocus(true)
        editor.inputType = InputType.TYPE_CLASS_NUMBER or if (decimals > 0) InputType.TYPE_NUMBER_FLAG_DECIMAL else 0
        if (decimals > 0) editor.keyListener = android.text.method.DigitsKeyListener.getInstance(if (min < 0.0) "0123456789,.-" else "0123456789,.")
        editor.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(value: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(value: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(value: Editable?) { onChange?.invoke() }
        })
        addView(editor, LayoutParams(LayoutParams.MATCH_PARENT, dp(if (large) 64 else 44)))
        val row = LinearLayout(context)
        row.addView(button(-1), LayoutParams(0, dp(48), 1f))
        row.addView(button(1), LayoutParams(0, dp(48), 1f).apply { marginStart = dp(4) })
        addView(row, wrap(dp(4)))
    }

    fun set(next: Double) = editor.setText(format(next))

    private fun button(direction: Int): View {
        val button = FrameLayout(context)
        val first = direction < 0
        button.background = Mo2Drawables.connected(context, tone.soft, first, !first, false)
        button.foreground = Mo2Drawables.rippleForeground(context, Mo2Colors.Ripple, 20)
        button.contentDescription = (if (first) "Diminuir " else "Aumentar ") + caption.lowercase(PtBr)
        button.isFocusable = true
        button.addView(SignView(context, tone.onSoft, !first), FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
        button.setOnClickListener { move(direction) }
        val repeat = object : Runnable {
            override fun run() {
                if (!button.isPressed) return
                move(direction)
                button.postDelayed(this, 90L)
            }
        }
        button.setOnLongClickListener {
            button.post(repeat)
            true
        }
        return button
    }

    private fun move(direction: Int) {
        val current = value
        val next = if (current == null) blankStart else current + direction * step
        val factor = 10.0.pow(decimals)
        set(((next.coerceIn(min, max)) * factor).roundToLong() / factor)
        editor.clearFocus()
        editor.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED)
    }

    private fun format(number: Double): String {
        if (decimals == 0 && number % 1.0 == 0.0) return number.toLong().toString()
        val full = String.format(PtBr, "%.${max(decimals, 1)}f", number)
        return if (decimals > 1 && full.endsWith("0")) full.dropLast(1) else full
    }

    private fun dp(value: Int) = context.mo2Dp(value)

    private class SignView(context: Context, color: Int, private val plus: Boolean) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = context.mo2Dp(2).toFloat() * 1.2f
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val inset = width * 0.18f
            canvas.drawLine(inset, height / 2f, width - inset, height / 2f, paint)
            if (plus) canvas.drawLine(width / 2f, inset, width / 2f, height - inset, paint)
        }
    }
}

/** Calendario de um mes, em portugues, com o dia escolhido em destaque. */
@SuppressLint("ViewConstructor")
class Mo2MonthPickerView(
    context: Context,
    private val text: Mo2Text,
    initialDay: String,
    private val tone: Mo2Tone,
    private val onSelect: (String) -> Unit,
) : LinearLayout(context) {
    private val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    private val today = parser.format(Date())
    private val month = Calendar.getInstance()
    var day: String = initialDay
        private set

    init {
        orientation = VERTICAL
        background = Mo2Drawables.rounded(context, Mo2Colors.SurfaceAlt, 28)
        setPadding(dp(8), dp(8), dp(8), dp(12))
        runCatching { parser.parse(initialDay) }.getOrNull()?.let { month.time = it }
        month.set(Calendar.DAY_OF_MONTH, 1)
        render()
    }

    fun select(value: String) {
        day = value
        runCatching { parser.parse(value) }.getOrNull()?.let { month.time = it }
        month.set(Calendar.DAY_OF_MONTH, 1)
        render()
        onSelect(value)
    }

    private fun render() {
        removeAllViews()
        val header = LinearLayout(context)
        header.gravity = Gravity.CENTER_VERTICAL
        val name = SimpleDateFormat("MMMM 'de' yyyy", PtBr).format(month.time).replaceFirstChar { it.uppercase() }
        header.addView(text(name, Mo2Colors.TextPrimary, 16f, true).apply { setPadding(dp(12), 0, 0, 0) },
            LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        header.addView(arrow(Mo2ActionIcon.ChevronLeft, "Mês anterior", -1), LayoutParams(dp(48), dp(48)))
        header.addView(arrow(Mo2ActionIcon.ChevronRight, "Próximo mês", 1), LayoutParams(dp(48), dp(48)))
        addView(header, wrap())
        val week = LinearLayout(context)
        listOf("S", "T", "Q", "Q", "S", "S", "D").forEach { letter ->
            week.addView(text(letter, Mo2Colors.TextSecondary, 13f, true).apply {
                gravity = Gravity.CENTER
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LayoutParams(0, dp(28), 1f))
        }
        addView(week, wrap())
        val offset = (month.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val days = month.getActualMaximum(Calendar.DAY_OF_MONTH)
        repeat((offset + days + 6) / 7) { line ->
            val row = LinearLayout(context)
            repeat(7) { column ->
                val number = line * 7 + column - offset + 1
                val params = LayoutParams(0, dp(44), 1f)
                row.addView(if (number in 1..days) dayCell(number) else View(context), params)
            }
            addView(row, wrap())
        }
    }

    private fun dayCell(number: Int): View {
        val date = month.clone() as Calendar
        date.set(Calendar.DAY_OF_MONTH, number)
        val key = parser.format(date.time)
        val selected = key == day
        val cell = FrameLayout(context)
        val color = when {
            selected -> tone.onSoft
            key == today -> tone.accent
            else -> Mo2Colors.TextPrimary
        }
        val label = text(number.toString(), color, 16f, selected || key == today)
        label.gravity = Gravity.CENTER
        label.includeFontPadding = false
        if (selected) label.background = Mo2Drawables.rounded(context, tone.soft, Mo2Radius.Pill, tone.accent, 2)
        else if (key == today) label.background = Mo2Drawables.rounded(context, Color.TRANSPARENT, Mo2Radius.Pill, tone.accent)
        cell.addView(label, FrameLayout.LayoutParams(dp(40), dp(40), Gravity.CENTER))
        cell.isFocusable = true
        cell.isSelected = selected
        cell.contentDescription = SimpleDateFormat("EEEE, d 'de' MMMM", PtBr).format(date.time) + if (selected) ", selecionado" else ""
        cell.setOnClickListener { select(key) }
        return cell
    }

    private fun arrow(icon: Mo2ActionIcon, description: String, delta: Int): View {
        val button = FrameLayout(context)
        button.foreground = Mo2Drawables.rippleForeground(context, Mo2Colors.Ripple, Mo2Radius.Pill)
        button.contentDescription = description
        button.isFocusable = true
        button.addView(Mo2ActionIconView(context, icon, Mo2Colors.TextPrimary), FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
        button.setOnClickListener {
            month.add(Calendar.MONTH, delta)
            render()
        }
        return button
    }

    private fun dp(value: Int) = context.mo2Dp(value)
}

/** Etapas da corrida em barras: largura pela distancia, altura pela velocidade. */
@SuppressLint("ViewConstructor")
class Mo2StageStripView(
    context: Context,
    private val stages: List<Pair<Double, Double>>,
    private val color: Int,
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = this@Mo2StageStripView.color }
    private val box = RectF()

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (stages.isEmpty() || width == 0) return
        val gap = context.mo2Dp(3).toFloat()
        val slot = (width - gap * (stages.size - 1)) / stages.size
        val minimum = minOf(context.mo2Dp(8).toFloat(), slot)
        val total = stages.sumOf { it.first }.coerceAtLeast(0.001)
        val free = (width - gap * (stages.size - 1) - minimum * stages.size).coerceAtLeast(0f)
        val slow = stages.minOf { it.second }
        val fast = stages.maxOf { it.second }
        var x = 0f
        stages.forEach { (distance, speed) ->
            val size = minimum + (free * (distance / total)).toFloat()
            val level = if (fast - slow < 0.05) 0.5f else ((speed - slow) / (fast - slow)).toFloat()
            val tall = height * (0.4f + 0.6f * level)
            box.set(x, height - tall, x + size, height.toFloat())
            paint.alpha = (110 + 145 * level).roundToInt()
            val radius = minOf(context.mo2Dp(8).toFloat(), size / 2f)
            canvas.drawRoundRect(box, radius, radius, paint)
            x += size + gap
        }
    }
}

/** Esforco de 1 a 10 em duas linhas de botoes. Tocar de novo limpa a escolha. */
@SuppressLint("ViewConstructor")
class Mo2EffortPicker(
    context: Context,
    private val text: Mo2Text,
    initial: String,
    private val tone: Mo2Tone,
) : LinearLayout(context) {
    var value: String = initial.trim()
        private set
    private val summary = text("", Mo2Colors.TextPrimary, 14f, true)
    private val buttons = mutableListOf<TextView>()

    init {
        orientation = VERTICAL
        background = Mo2Drawables.rounded(context, Mo2Colors.SurfaceAlt, 24)
        setPadding(dp(8), dp(12), dp(8), dp(8))
        val head = LinearLayout(context)
        head.setPadding(dp(8), 0, dp(8), dp(8))
        head.addView(text("Esforço (RPE)", Mo2Colors.TextSecondary, 14f, true), LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        head.addView(summary)
        addView(head, wrap())
        repeat(2) { line ->
            val row = LinearLayout(context)
            repeat(5) { column ->
                val number = line * 5 + column + 1
                val button = text(number.toString(), Mo2Colors.TextPrimary, 16f, true)
                button.gravity = Gravity.CENTER
                button.isFocusable = true
                button.setOnClickListener {
                    value = if (value == number.toString()) "" else number.toString()
                    refresh()
                }
                buttons += button
                row.addView(button, LayoutParams(0, dp(48), 1f).apply { marginStart = if (column == 0) 0 else dp(3) })
            }
            addView(row, wrap(if (line == 0) 0 else dp(3)))
        }
        refresh()
    }

    private fun refresh() {
        val current = value.replace(',', '.').toDoubleOrNull()
        summary.text = when {
            current == null -> "Opcional"
            current <= 3 -> "Leve"
            current <= 6 -> "Moderado"
            current <= 8 -> "Difícil"
            else -> "Máximo"
        }.let { if (current != null && current % 1.0 != 0.0) value.replace('.', ',') + " · " + it else it }
        buttons.forEachIndexed { index, button ->
            val active = current == index + 1.0
            button.setTextColor(if (active) tone.onSoft else Mo2Colors.TextPrimary)
            button.background = Mo2Drawables.connected(
                context, if (active) tone.soft else Mo2Colors.Surface, index % 5 == 0, index % 5 == 4, active,
            )
            button.isSelected = active
            button.contentDescription = "Esforço ${index + 1} de 10" + if (active) ", selecionado" else ""
        }
    }

    private fun dp(value: Int) = context.mo2Dp(value)
}
