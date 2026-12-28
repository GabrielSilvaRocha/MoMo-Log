package br.com.mo2log.mobile.wear

import android.Manifest
import android.annotation.SuppressLint
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.wear.ambient.AmbientLifecycleObserver
import br.com.mo2log.mobile.watch.Mo2WatchCommand
import br.com.mo2log.mobile.watch.Mo2WatchCommand.Type
import br.com.mo2log.mobile.watch.Mo2WatchExercise
import br.com.mo2log.mobile.watch.Mo2WatchState
import br.com.mo2log.mobile.watch.Mo2WatchWorkout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/** Espelho do treino. Cada toque vai ao celular, e a tela so muda com o estado que ele devolve. */
class WatchActivity : ComponentActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val store by lazy { WatchStore.get(this) }
    private val link by lazy { WatchLink(this, ::onReachable) }
    private lateinit var canvas: WatchCanvas

    private var page = WatchPage.Home
    private var reachable: Boolean? = null
    private var ambient = false
    private var slow = false
    private var pendingId = ""
    private var pageChosen = false

    private var adjusting = 0.0
    private var adjustText: TextView? = null
    private var clockText: TextView? = null
    private var restText: TextView? = null
    private var restRing: RestRingView? = null
    private var scroll: ScrollView? = null
    private var shown: List<Any?> = emptyList()

    private val tick = object : Runnable {
        override fun run() {
            onSecond()
            handler.postDelayed(this, 1_000L - System.currentTimeMillis() % 1_000L)
        }
    }
    private val timeout = Runnable {
        pendingId = ""
        slow = true
        if (store.state?.day == WatchStore.today()) Toast.makeText(this, "O celular não respondeu. Tente de novo.", Toast.LENGTH_SHORT).show()
        render()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        canvas = WatchCanvas(this, ::onSwipe)
        setContentView(canvas)
        lifecycle.addObserver(AmbientLifecycleObserver(this, object : AmbientLifecycleObserver.AmbientLifecycleCallback {
            override fun onEnterAmbient(ambientDetails: AmbientLifecycleObserver.AmbientDetails) = setAmbient(true)
            override fun onUpdateAmbient() = render(force = true)
            override fun onExitAmbient() = setAmbient(false)
        }))
    }

    override fun onStart() {
        super.onStart()
        store.listener = ::onState
        chooseFirstPage()
        link.start()
        if (!ambient) handler.post(tick)
        render(force = true)
    }

    override fun onStop() {
        handler.removeCallbacksAndMessages(null)
        pendingId = ""
        store.listener = null
        link.stop()
        reachable = null
        super.onStop()
    }

    /** Com um treino em andamento, abre direto nele. */
    private fun chooseFirstPage() {
        val state = store.state?.takeIf { it.day == WatchStore.today() } ?: return
        if (pageChosen) return
        pageChosen = true
        if (state.workout?.inProgress == true) page = WatchPage.Workout
    }

    private fun onReachable(value: Boolean) {
        if (isDestroyed) return
        val connected = value && reachable != true
        reachable = value
        if (connected) send(Type.Refresh)
        render()
    }

    private fun onState() {
        val state = store.state
        if (pendingId.isNotEmpty() && state?.ack == pendingId) {
            pendingId = ""
            handler.removeCallbacks(timeout)
        }
        slow = false
        chooseFirstPage()
        render()
    }

    private fun setAmbient(value: Boolean) {
        ambient = value
        handler.removeCallbacks(tick)
        if (!value) handler.post(tick)
        render(force = true)
    }

    private fun send(
        type: Type, exercise: Int = -1, set: Int = -1, load: String = "", reps: String = "", value: Int = 0, planId: String? = null,
    ) {
        if (pendingId.isNotEmpty() && type != Type.Refresh) return
        val state = store.state
        val command = Mo2WatchCommand(
            UUID.randomUUID().toString(), type, WatchStore.today(), planId ?: state?.workout?.planId.orEmpty(), exercise, set, load, reps, value,
        )
        pendingId = command.id
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, REPLY_TIMEOUT_MS)
        link.send(command) {
            if (pendingId == command.id) {
                handler.removeCallbacks(timeout)
                handler.post(timeout)
            }
        }
        render()
    }

    private fun go(next: WatchPage) {
        page = next
        render()
    }

    /** Direita volta; esquerda, na serie, abre os exercicios. */
    private fun onSwipe(toRight: Boolean) {
        if (toRight) back()
        else if (page == WatchPage.Workout && store.state?.workout != null) go(WatchPage.Exercises)
    }

    private fun back() {
        when (page) {
            WatchPage.Home -> finish()
            WatchPage.Workout -> go(WatchPage.Home)
            WatchPage.ConfirmFinish -> go(WatchPage.Exercises)
            else -> go(WatchPage.Workout)
        }
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    @SuppressLint("MissingSuperCall", "GestureBackNavigation")
    override fun onBackPressed() = back()

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_SCROLL || !event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) {
            return super.onGenericMotionEvent(event)
        }
        val delta = -event.getAxisValue(MotionEvent.AXIS_SCROLL)
        val list = scroll
        if (list != null) list.scrollBy(0, (delta * ViewConfiguration.get(this).scaledVerticalScrollFactor).toInt())
        else if (adjustText != null && delta != 0f) adjust(if (delta > 0f) 1 else -1, 0.5)
        return true
    }

    private fun now() = System.currentTimeMillis()

    private fun time(at: Long): String = SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date(at))

    private fun onSecond() {
        clockText?.text = time(now())
        val state = store.state
        if (restText != null && state != null) updateRest(state)
        render()
    }

    private fun updateRest(state: Mo2WatchState) {
        val left = (state.restEndAt - now()).coerceAtLeast(0L)
        restText?.text = WatchRules.countdown(left)
        restRing?.fraction = if (state.restSeconds <= 0) 0f else left / (state.restSeconds * 1000f)
    }

    /** Refaz a tela so quando algo que ela mostra mudou. */
    private fun render(force: Boolean = false) {
        val state = store.state
        val screen = WatchRules.screen(page, state, WatchStore.today(), reachable, now())
        val key = listOf(screen, page, state?.copy(ack = ""), pendingId.isNotEmpty(), reachable, ambient, slow)
        if (!force && key == shown) return
        val keepScroll = if (shown.firstOrNull() == screen) scroll?.scrollY ?: 0 else 0
        shown = key
        canvas.removeAllViews()
        adjustText = null
        clockText = null
        restText = null
        restRing = null
        scroll = null
        val workout = state?.workout
        when {
            ambient -> drawAmbient(state, screen)
            screen == WatchScreen.Loading || state == null && screen != WatchScreen.Offline -> drawLoading()
            screen == WatchScreen.Offline || state == null -> drawOffline()
            screen == WatchScreen.Summary -> drawSummary(state)
            screen == WatchScreen.Home || workout == null -> drawHome(state)
            screen == WatchScreen.Series -> drawSeries(workout)
            screen == WatchScreen.Adjust -> drawAdjust(workout)
            screen == WatchScreen.Rest -> drawRest(state, workout)
            screen == WatchScreen.Effort -> drawEffort(workout)
            screen == WatchScreen.Exercises -> drawExercises(workout)
            screen == WatchScreen.ConfirmFinish -> drawConfirm(workout)
        }
        if (keepScroll > 0) scroll?.let { list -> list.post { list.scrollTo(0, keepScroll) } }
        if (screen == WatchScreen.Series) askNotificationOnce()
    }

    private fun askNotificationOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || WorkoutNotice.allowed(this)) return
        val prefs = getPreferences(MODE_PRIVATE)
        if (prefs.getBoolean("notification_asked", false)) return
        prefs.edit().putBoolean("notification_asked", true).apply()
        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        store.state?.let { WorkoutNotice.sync(this, it) }
    }

    /** Os botoes param enquanto o celular nao responde ou esta longe. */
    private fun whenReady(action: () -> Unit): (() -> Unit)? =
        if (pendingId.isEmpty() && reachable == true) action else null

    private fun View.dimmedWhenBusy() = apply { if (pendingId.isNotEmpty() || reachable != true) alpha = 0.5f }

    private fun drawClock() {
        val clock = canvas.text(time(now()), 13f, WatchColors.Muted)
        clockText = clock
        canvas.line(clock, 21f, 18f)
    }

    private fun drawLoading() {
        drawClock()
        canvas.line(canvas.text(if (slow) "Sem resposta" else "Conectando", 17f, strong = true), 88f)
        canvas.line(canvas.text(if (slow) "Abra o Mo² LOG" else "Buscando o treino", 14f, WatchColors.Muted), 114f)
        canvas.line(canvas.text(if (slow) "no celular." else "no celular.", 14f, WatchColors.Muted), 133f)
        if (slow) canvas.place(
            canvas.button("Tentar de novo", 15f, WatchColors.SurfaceHigh, WatchColors.Text) {
                slow = false
                send(Type.Refresh)
            }, WatchCanvas.CENTER, 172f, 136f, 48f,
        )
    }

    private fun drawOffline() {
        drawClock()
        val badge = canvas.button("", 0f, WatchColors.WarningSoft, WatchColors.OnWarningSoft, 24f, R.drawable.ic_watch_phone_off, " ", null)
        badge.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        canvas.place(badge, WatchCanvas.CENTER, 64f, 48f, 48f)
        canvas.line(canvas.text("Celular fora", 17f, strong = true), 108f)
        canvas.line(canvas.text("de alcance", 17f, strong = true), 129f)
        canvas.line(canvas.text("O treino segue nele.", 14f, WatchColors.Muted), 156f)
        canvas.line(canvas.text("Aproxime para usar.", 14f, WatchColors.Muted), 175f)
    }

    private fun drawList(title: String?, rows: List<View>, footer: String?) {
        val column = LinearLayout(this)
        column.orientation = LinearLayout.VERTICAL
        column.setPadding(canvas.px(18f), canvas.px(12f), canvas.px(18f), canvas.px(44f))
        val clock = canvas.text(time(now()), 13f, WatchColors.Muted)
        clockText = clock
        column.addView(clock, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, canvas.px(18f)))
        if (title != null) column.addView(canvas.text(title, 20f, number = true), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, canvas.px(32f)))
        rows.forEach { row ->
            column.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, canvas.px(54f)).apply { topMargin = canvas.px(4f) })
        }
        if (footer != null) column.addView(canvas.text(footer, 13f, WatchColors.Muted), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, canvas.px(34f)))
        val list = ScrollView(this)
        list.isVerticalScrollBarEnabled = false
        list.addView(column)
        scroll = list
        canvas.place(list, WatchCanvas.CENTER, WatchCanvas.CENTER, WatchCanvas.GRID, WatchCanvas.GRID)
    }

    private fun drawHome(state: Mo2WatchState) {
        val rows = state.plans.map { plan ->
            canvas.row(
                plan.title,
                if (plan.done) "Concluído" else if (plan.exercises == 1) "1 exercício" else "${plan.exercises} exercícios",
                canvas.icon(if (plan.done) R.drawable.ic_watch_check else R.drawable.ic_mo2_strength, if (plan.done) WatchColors.OnPrimary else WatchColors.OnPrimarySoft),
                if (plan.done) WatchColors.Primary else WatchColors.PrimarySoft,
                action = whenReady {
                    page = WatchPage.Workout
                    if (state.workout?.planId == plan.id) render() else send(Type.Open, planId = plan.id)
                },
            ).dimmedWhenBusy()
        } + listOfNotNull(state.run?.let { run ->
            canvas.row(
                run.title, if (run.done) "Concluída" else "Faça pelo celular",
                canvas.icon(R.drawable.ic_mo2_running, WatchColors.OnRunningSoft), WatchColors.RunningSoft, action = null,
            )
        })
        drawList("Hoje", rows, if (state.plans.isEmpty()) "Sem musculação hoje" else state.dayName)
    }

    private fun drawSeries(workout: Mo2WatchWorkout) {
        val exercise = workout.exercises[workout.current]
        val index = exercise.nextSet
        drawClock()
        canvas.line(canvas.shrink(canvas.text(exercise.name, 17f, strong = true), 17f, 12f), 45f)
        canvas.line(canvas.text((workout.current + 1).toString() + " de " + workout.exercises.size, 13f, WatchColors.Muted), 207f, 18f)
        if (index < 0) {
            canvas.line(canvas.text("${exercise.doneSets} de ${exercise.sets.size} séries", 14f, WatchColors.Primary, strong = true), 66f)
            canvas.line(canvas.text("Exercício feito", 20f, number = true), 110f, 30f)
            canvas.place(canvas.button("Exercícios", 17f, WatchColors.Primary, WatchColors.OnPrimary) { go(WatchPage.Exercises) }, WatchCanvas.CENTER, 168f, 130f, 52f)
            return
        }
        val set = exercise.sets[index]
        val load = WatchRules.number(set.load)
        canvas.line(canvas.text("Série ${index + 1} de ${exercise.sets.size}", 14f, WatchColors.Primary, strong = true), 66f)
        canvas.place(valueButton(WatchRules.display(load), "kg", "Mudar carga", whenReady {
            adjusting = load
            go(WatchPage.AdjustLoad)
        }), 66f, 109f, 82f, 52f)
        canvas.place(valueButton(set.reps, "reps", "Mudar repetições", whenReady {
            adjusting = WatchRules.number(set.reps)
            go(WatchPage.AdjustReps)
        }), 159f, 109f, 82f, 52f)
        canvas.place(
            canvas.button("Feita", 17f, WatchColors.Primary, WatchColors.OnPrimary, icon = R.drawable.ic_watch_check, action = whenReady {
                send(Type.CompleteSet, workout.current, index, WatchRules.stored(load), set.reps)
            }).dimmedWhenBusy(),
            WatchCanvas.CENTER, 168f, 130f, 52f,
        )
    }

    private fun valueButton(value: String, unit: String, description: String, action: (() -> Unit)?) =
        canvas.button("", 0f, WatchColors.SurfaceHigh, WatchColors.Text, 20f, description = "$value $unit. $description", action = action).apply {
            addView(canvas.text(value, if (value.length > 4) 19f else 25f, strong = true))
            addView(canvas.text(unit, 13f, WatchColors.Muted), LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { marginStart = canvas.px(4f) })
        }

    private fun drawAdjust(workout: Mo2WatchWorkout) {
        val exercise = workout.exercises[workout.current]
        val index = exercise.nextSet
        val isLoad = page == WatchPage.AdjustLoad
        drawClock()
        canvas.line(canvas.text((if (isLoad) "Carga" else "Repetições") + " da série ${index + 1}", 14f, WatchColors.Muted, strong = true), 47f)
        val number = canvas.text("", 50f, number = true)
        adjustText = number
        canvas.place(canvas.shrink(number, 46f, 20f), WatchCanvas.CENTER, 98f, 100f, 56f)
        canvas.line(canvas.text(if (isLoad) "kg" else "reps", 14f, WatchColors.Muted), 131f, 18f)
        canvas.place(canvas.button("−", 26f, WatchColors.SurfaceHigh, WatchColors.Text, 20f, description = "Diminuir") { adjust(-1, 1.0) }, 36f, 103f, 48f, 56f)
        canvas.place(canvas.button("+", 26f, WatchColors.SurfaceHigh, WatchColors.Text, 20f, description = "Aumentar") { adjust(1, 1.0) }, 189f, 103f, 48f, 56f)
        canvas.place(
            canvas.button("Pronto", 17f, WatchColors.Primary, WatchColors.OnPrimary, action = whenReady {
                val set = exercise.sets[index]
                val load = if (isLoad) WatchRules.stored(adjusting) else set.load
                val reps = if (isLoad) set.reps else WatchRules.stored(adjusting)
                page = WatchPage.Workout
                if (load == set.load && reps == set.reps) render() else send(Type.SaveValues, workout.current, index, load, reps)
            }).dimmedWhenBusy(),
            WatchCanvas.CENTER, 170f, 120f, 52f,
        )
        number.text = WatchRules.display(adjusting)
    }

    private fun adjust(direction: Int, step: Double) {
        val exercise: Mo2WatchExercise = store.state?.workout?.let { it.exercises[it.current] } ?: return
        adjusting = if (page == WatchPage.AdjustLoad) WatchRules.nextLoad(exercise, adjusting, direction, step) else WatchRules.nextReps(adjusting, direction)
        adjustText?.text = WatchRules.display(adjusting)
        canvas.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    private fun drawRest(state: Mo2WatchState, workout: Mo2WatchWorkout) {
        val ring = RestRingView(this)
        restRing = ring
        canvas.place(ring, WatchCanvas.CENTER, WatchCanvas.CENTER, WatchCanvas.GRID, WatchCanvas.GRID)
        canvas.line(canvas.text(if (reachable == false) "Celular longe" else "Descanso", 15f, if (reachable == false) WatchColors.OnWarningSoft else WatchColors.Primary, strong = true), 38f)
        val time = canvas.text("", 50f, number = true)
        restText = time
        canvas.place(time, WatchCanvas.CENTER, 80f, 170f, 58f)
        val exercise = workout.exercises[workout.current]
        canvas.place(canvas.shrink(canvas.text(WatchRules.setLine(exercise), 14f, WatchColors.Muted), 14f, 11f), WatchCanvas.CENTER, 114f, 180f, 20f)
        canvas.place(
            canvas.button("+30", 17f, WatchColors.SurfaceHigh, WatchColors.Text, description = "Mais 30 segundos", action = whenReady { send(Type.AddRest, value = 30) }).dimmedWhenBusy(),
            70f, 157f, 72f, 52f,
        )
        canvas.place(
            canvas.button("Pular", 17f, WatchColors.PrimarySoft, WatchColors.OnPrimarySoft, description = "Pular descanso", action = whenReady { send(Type.SkipRest) }).dimmedWhenBusy(),
            153f, 157f, 72f, 52f,
        )
        updateRest(state)
    }

    private fun drawEffort(workout: Mo2WatchWorkout) {
        canvas.line(canvas.text("Quantas", 17f, strong = true), 34f)
        canvas.line(canvas.text("ainda dava?", 17f, strong = true), 55f)
        listOf(44f to 99f, 112.5f to 99f, 181f to 99f, 78f to 156f, 147f to 156f).forEachIndexed { reserve, (x, y) ->
            canvas.place(
                canvas.button(
                    if (reserve == 4) "4+" else reserve.toString(), 20f, WatchColors.SurfaceHigh, WatchColors.Text, 18f,
                    description = if (reserve == 1) "Mais 1 repetição" else "Mais $reserve repetições",
                    action = whenReady { send(Type.Effort, workout.current, value = reserve) },
                ).dimmedWhenBusy(), x, y, 62f, 52f,
            )
        }
        val skip = canvas.button("Pular", 14f, WatchColors.Background, WatchColors.Muted, 14f, description = "Não responder",
            action = whenReady { send(Type.Effort, workout.current, value = -1) })
        canvas.place(skip, WatchCanvas.CENTER, 201f, 80f, 32f)
    }

    private fun drawExercises(workout: Mo2WatchWorkout) {
        val rows = workout.exercises.mapIndexed { index, exercise ->
            val done = exercise.completed
            canvas.row(
                exercise.name, "${exercise.doneSets} de ${exercise.sets.size} séries",
                if (done) canvas.icon(R.drawable.ic_watch_check, WatchColors.OnPrimary) else canvas.text((index + 1).toString(), 15f, strong = true),
                if (done) WatchColors.Primary else if (index == workout.current) WatchColors.Surface else WatchColors.SurfaceHigh,
                if (done) WatchColors.PrimarySoft else if (index == workout.current) WatchColors.SurfaceHigh else WatchColors.Surface,
                if (done) WatchColors.OnPrimarySoft else WatchColors.Text,
                whenReady {
                    page = WatchPage.Workout
                    if (index == workout.current) render() else send(Type.SelectExercise, index)
                },
            ).dimmedWhenBusy()
        } + canvas.button("Concluir treino", 15f, WatchColors.Surface, WatchColors.Text, action = whenReady { go(WatchPage.ConfirmFinish) })
        drawList(null, rows, null)
    }

    private fun drawConfirm(workout: Mo2WatchWorkout) {
        val missing = workout.exercises.count { !it.completed }
        drawClock()
        canvas.line(canvas.text("Concluir agora?", 18f, strong = true), 60f)
        canvas.line(canvas.text(if (missing == 0) "Tudo feito." else if (missing == 1) "Falta 1 exercício." else "Faltam $missing exercícios.", 14f, WatchColors.Muted), 86f)
        canvas.place(canvas.button("Concluir", 17f, WatchColors.Primary, WatchColors.OnPrimary, action = whenReady {
            page = WatchPage.Workout
            send(Type.Finish)
        }), WatchCanvas.CENTER, 126f, 150f, 50f)
        canvas.place(canvas.button("Continuar", 15f, WatchColors.SurfaceHigh, WatchColors.Text) { go(WatchPage.Workout) }, WatchCanvas.CENTER, 178f, 120f, 44f)
    }

    private fun drawSummary(state: Mo2WatchState) {
        val summary = state.summary ?: return
        val badge = canvas.button("", 0f, WatchColors.Primary, WatchColors.OnPrimary, 25f, R.drawable.ic_watch_check, " ", null)
        badge.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        canvas.place(badge, WatchCanvas.CENTER, 44.5f, 49f, 49f)
        canvas.line(canvas.text("Treino salvo", 22f, number = true), 91f, 32f)
        canvas.place(tile(summary.sets.toString(), if (summary.sets == 1) "série" else "séries"), 66f, 132f, 86f, 46f)
        canvas.place(tile((summary.seconds / 60L).coerceAtLeast(1L).toString() + " min", "duração"), 159f, 132f, 86f, 46f)
        canvas.line(canvas.text("Salvo no celular", 14f, WatchColors.Muted), 174f)
        val clock = canvas.text(time(now()), 13f, WatchColors.Muted)
        clockText = clock
        canvas.line(clock, 196f, 18f)
    }

    private fun tile(value: String, name: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = android.view.Gravity.CENTER
        background = canvas.shape(WatchColors.Surface, 18f)
        addView(canvas.text(value, 16f, strong = true))
        addView(canvas.text(name, 13f, WatchColors.Muted))
    }

    /** Atualiza uma vez por minuto: mostra a hora em que o descanso acaba, e nao uma contagem parada. */
    private fun drawAmbient(state: Mo2WatchState?, screen: WatchScreen) {
        canvas.line(canvas.text(time(now()), 22f, WatchColors.Muted), 40f, 28f)
        val workout = state?.takeIf { it.day == WatchStore.today() }?.workout?.takeIf { it.inProgress }
        if (state == null || workout == null || screen == WatchScreen.Offline) {
            canvas.line(canvas.text("Mo² LOG", 15f, WatchColors.Dim), 112f)
            return
        }
        val exercise = workout.exercises[workout.current]
        if (state.restEndAt > now()) {
            canvas.line(canvas.text("Descanso até", 15f, WatchColors.Dim), 88f)
            canvas.line(canvas.text(time(state.restEndAt), 38f, number = true), 119f, 46f)
            canvas.line(canvas.text(WatchRules.setLine(exercise), 14f, WatchColors.Dim), 156f)
        } else {
            canvas.line(canvas.shrink(canvas.text(exercise.name, 17f), 17f, 12f), 100f)
            canvas.line(canvas.text(WatchRules.setLine(exercise), 14f, WatchColors.Dim), 128f)
        }
    }

    private companion object {
        const val REPLY_TIMEOUT_MS = 8_000L
    }
}
