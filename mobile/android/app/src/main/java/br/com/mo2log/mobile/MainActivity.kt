package br.com.mo2log.mobile

import android.app.Activity
import android.app.AlertDialog
import android.annotation.SuppressLint
import android.annotation.TargetApi
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.net.Uri
import android.graphics.Typeface
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.util.Log
import android.util.TypedValue
import android.view.DragEvent
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.AnimationSet
import android.view.animation.AlphaAnimation
import android.view.animation.TranslateAnimation
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.DatePicker
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.PopupMenu
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import br.com.mo2log.mobile.bluetooth.BluetoothCallbackDispatcher
import br.com.mo2log.mobile.bluetooth.BluetoothPermissionController
import br.com.mo2log.mobile.bluetooth.SportX20BatteryState
import br.com.mo2log.mobile.bluetooth.SportX20Monitor
import br.com.mo2log.mobile.bluetooth.SportX20StateListener
import br.com.mo2log.mobile.bluetooth.shouldShowSoundcoreDiagnostics
import br.com.mo2log.mobile.ui.Mo2ActionIcon
import br.com.mo2log.mobile.ui.Mo2ActionIconView
import br.com.mo2log.mobile.ui.Mo2Colors
import br.com.mo2log.mobile.ui.Mo2Components
import br.com.mo2log.mobile.ui.Mo2DragHandleView
import br.com.mo2log.mobile.ui.Mo2Drawables
import br.com.mo2log.mobile.ui.Mo2AvatarView
import br.com.mo2log.mobile.ui.Mo2FieldBackground
import br.com.mo2log.mobile.ui.Mo2HistoryChartView
import br.com.mo2log.mobile.ui.Mo2ProgressRingView
import br.com.mo2log.mobile.ui.Mo2ThemePreviewView
import br.com.mo2log.mobile.ui.Mo2WaveProgressView
import br.com.mo2log.mobile.ui.Mo2HistoryPoint
import br.com.mo2log.mobile.ui.Mo2NavIcon
import br.com.mo2log.mobile.ui.Mo2NavIconView
import br.com.mo2log.mobile.ui.Mo2Radius
import br.com.mo2log.mobile.ui.Mo2Spacing
import br.com.mo2log.mobile.ui.Mo2Theme
import br.com.mo2log.mobile.ui.Mo2ThemeMode
import br.com.mo2log.mobile.ui.Mo2WeeklyDashboardData
import br.com.mo2log.mobile.ui.Mo2WeeklyDashboardView
import br.com.mo2log.mobile.ui.Mo2WeeklyAgendaDay
import br.com.mo2log.mobile.ui.Mo2WeeklyAgendaState
import br.com.mo2log.mobile.ui.Mo2WeeklyAgendaView
import br.com.mo2log.mobile.ui.Mo2WeeklyCarouselState
import br.com.mo2log.mobile.ui.Mo2WeeklyWorkoutActivity
import br.com.mo2log.mobile.ui.Mo2WeeklyWorkoutCarouselView
import br.com.mo2log.mobile.ui.Mo2WeeklyWorkoutSlide
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.text.Normalizer
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.net.URL
import kotlin.math.max
import kotlin.math.roundToInt

private const val SPORT_X20_LOG_TAG = "Mo2SportX20"
private const val SOUNDCORE_DIAGNOSTICS_ID = "soundcore_diagnostics"
private const val SOUNDCORE_DIAGNOSTICS_ACTIVITY =
    "br.com.mo2log.mobile.bluetooth.diagnostics.SportX20DiagnosticsActivity"

data class ExercisePlan(
    val name: String,
    val target: String,
    val rest: String,
    val notes: String,
    val catalogExerciseId: String? = null,
)

data class WorkoutPlan(
    val id: String,
    val title: String,
    val focus: String,
    val exercises: List<ExercisePlan>,
    val dayIndex: Int = 0,
    val homeCardKey: String = "",
)

private data class WorkoutHomeCardOption(
    val key: String,
    val title: String,
    val subtitle: String,
    val imageRes: Int,
)

data class RunningStage(
    val title: String,
    val distanceKm: Double,
    val speedKmh: Double,
    val note: String,
)

data class RunningWorkout(
    val id: String,
    val week: Int,
    val dayName: String,
    val dayIndex: Int,
    val title: String,
    val focus: String,
    val description: String,
    val stages: List<RunningStage>,
    val scheduledDate: String = "",
    val cycleId: String = "",
    val isRace: Boolean = false,
)

data class NavItem(
    val id: String,
    val title: String,
)

data class MoreMenuItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: Mo2ActionIcon,
)

data class CatalogExercise(
    val id: String,
    val name: String,
    val slug: String,
    val muscle: String,
    val subgroup: String,
    val movement: String,
    val type: String,
    val level: String,
    val primary: String,
    val secondary: String,
    val equipment: String,
    val alternatives: String,
    val description: String,
    val technicalCare: String,
    val source: String,
    val sourceId: String,
    val status: String,
    val review: String,
    val links: List<String>,
)

data class StrengthAdjustment(
    val nextLoad: Double,
    val suggestedSetCount: Int,
    val loadReason: String,
    val volumeReason: String,
)

data class RunningAdjustment(
    val speedOffset: Double,
    val distanceScale: Double,
    val headline: String,
    val reason: String,
)

data class RunningForecast(
    val predictedSeconds: Long,
    val goalSeconds: Long,
    val sampleCount: Int,
    val confidence: String,
    val source: String,
    val trendSeconds: Long?,
    val usesMeasuredRuns: Boolean,
)

data class HistoryActivity(
    val type: String,
    val item: JSONObject,
    val strengthSets: List<JSONObject> = emptyList(),
    val completion: JSONObject? = null,
)

data class HistoryCalendarSummary(
    var strengthWorkouts: Int = 0,
    var strengthSets: Int = 0,
    var runs: Int = 0,
    var runningDistance: Double = 0.0,
)

@SuppressLint("ViewConstructor")
class RemoteExerciseMediaView(
    context: Context,
    private val links: List<String>,
    private val showSourceLabel: Boolean = true,
) : LinearLayout(context) {
    private companion object {
        const val BundledMediaPrefix = "asset://"
    }

    private val handler = Handler(Looper.getMainLooper())
    private val image = ImageView(context)
    private val status = TextView(context)
    private val frames = mutableListOf<Bitmap>()
    private var frameIndex = 0
    private var framePlaybackPaused = false

    private val frameLoop = object : Runnable {
        override fun run() {
            if (frames.isNotEmpty() && !framePlaybackPaused) {
                image.setImageBitmap(frames[frameIndex % frames.size])
                frameIndex += 1
                handler.postDelayed(this, 700L)
            }
        }
    }

    init {
        orientation = VERTICAL
        setPadding(0, 10, 0, 10)
        setBackgroundColor(Mo2Colors.Surface)

        image.scaleType = ImageView.ScaleType.FIT_CENTER
        image.adjustViewBounds = true
        image.minimumHeight = 0
        addView(image, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        status.text = "Carregando midia de execucao..."
        status.setTextColor(Mo2Colors.TextSecondary)
        status.textSize = 12f
        status.gravity = Gravity.CENTER
        addView(status, LayoutParams(LayoutParams.MATCH_PARENT, 34))

        if (links.isEmpty()) {
            status.text = "Midia indisponivel para este exercicio"
        } else if (links.size == 1 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            loadSingleMedia(links.first())
        } else {
            loadFrames()
        }
    }

    @TargetApi(Build.VERSION_CODES.P)
    private fun loadSingleMedia(link: String) {
        Thread {
            val cachedFile = mediaFileWithCache(link)
            val drawable = try {
                cachedFile?.let { (file, _) -> ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) }
            } catch (_: Exception) {
                null
            }
            if (drawable == null) {
                loadFrames()
                return@Thread
            }
            post {
                frames.clear()
                handler.removeCallbacks(frameLoop)
                image.setImageDrawable(drawable)
                image.requestLayout()
                requestLayout()
                if (drawable is AnimatedImageDrawable) {
                    if (framePlaybackPaused) drawable.stop() else drawable.start()
                }
                status.text = when {
                    link.startsWith(BundledMediaPrefix) -> "Fonte: arquivo do app"
                    cachedFile?.second == true -> "Fonte: cache local"
                    else -> "Fonte: link personalizado"
                }
                if (!showSourceLabel) status.visibility = GONE
            }
        }.start()
    }

    private fun loadFrames() {
        Thread {
            val loaded = links.mapNotNull { link -> loadFrameWithCache(link) }
            val cachedCount = loaded.count { it.second }

            post {
                frames.clear()
                frames.addAll(loaded.map { it.first })
                if (frames.isNotEmpty()) {
                    image.setImageBitmap(frames.first())
                    image.requestLayout()
                    requestLayout()
                    handler.removeCallbacks(frameLoop)
                    if (isAttachedToWindow && !framePlaybackPaused) handler.post(frameLoop)
                    status.text = when {
                        cachedCount == frames.size -> "Fonte: cache local"
                        cachedCount > 0 -> "Fonte: Free Exercise DB + cache"
                        else -> "Fonte: Free Exercise DB"
                    }
                    if (!showSourceLabel) status.visibility = GONE
                } else {
                    status.visibility = VISIBLE
                    status.text = "Nao foi possivel carregar a midia agora"
                }
            }
        }.start()
    }

    private fun loadFrameWithCache(link: String): Pair<Bitmap, Boolean>? {
        return try {
            val cachedFile = mediaFileWithCache(link) ?: return null
            val decoded = BitmapFactory.decodeFile(cachedFile.first.absolutePath) ?: return null
            Pair(decoded, cachedFile.second)
        } catch (_: Exception) {
            null
        }
    }

    private fun mediaFileWithCache(link: String): Pair<File, Boolean>? {
        return try {
            val dir = File(context.cacheDir, "exercise_media")
            dir.mkdirs()
            val file = File(dir, Integer.toHexString(link.hashCode()) + ".img")
            if (file.exists() && file.length() > 0L) return Pair(file, true)
            if (link.startsWith(BundledMediaPrefix)) {
                val assetPath = link.removePrefix(BundledMediaPrefix)
                if (assetPath.isBlank() || assetPath.startsWith("/") || assetPath.contains("..")) return null
                context.assets.open(assetPath).use { input ->
                    file.outputStream().use(input::copyTo)
                }
                return file.takeIf { it.length() > 0L }?.let { Pair(it, true) }
            }
            val connection = URL(link).openConnection()
            connection.connectTimeout = 7000
            connection.readTimeout = 9000
            connection.getInputStream().use { input -> file.outputStream().use(input::copyTo) }
            file.takeIf { it.length() > 0L }?.let { Pair(it, false) }
        } catch (_: Exception) {
            null
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!framePlaybackPaused && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) startAnimatedMedia()
        if (frames.isNotEmpty() && !framePlaybackPaused) handler.post(frameLoop)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(frameLoop)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) stopAnimatedMedia()
        super.onDetachedFromWindow()
    }

    @TargetApi(Build.VERSION_CODES.P)
    private fun startAnimatedMedia() {
        (image.drawable as? AnimatedImageDrawable)?.start()
    }

    @TargetApi(Build.VERSION_CODES.P)
    private fun stopAnimatedMedia() {
        (image.drawable as? AnimatedImageDrawable)?.stop()
    }

    fun togglePlayback(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val animated = image.drawable as? AnimatedImageDrawable
            if (animated != null) {
                if (animated.isRunning) {
                    animated.stop()
                    framePlaybackPaused = true
                } else {
                    animated.start()
                    framePlaybackPaused = false
                }
                return animated.isRunning
            }
        }
        if (frames.isEmpty()) {
            framePlaybackPaused = !framePlaybackPaused
            return !framePlaybackPaused
        }
        framePlaybackPaused = !framePlaybackPaused
        handler.removeCallbacks(frameLoop)
        if (!framePlaybackPaused && isAttachedToWindow) handler.post(frameLoop)
        return !framePlaybackPaused
    }
}

class MainActivity : Activity() {
    private companion object {
        const val BACKUP_FILE_REQUEST_CODE = 2401
        const val MAX_BACKUP_FILE_BYTES = 8L * 1024L * 1024L
    }
    @Suppress("DEPRECATION")
    private val versionName: String by lazy {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "0.0.0"
    }
    // Change only when the bundled plan changes so visual releases never reset an active workout.
    private val trainingPlanVersion = "12.4.8"
    private val backupSource = "mo2log_native_android"
    private val backupSchema = "personal_backup_v2"
    private val supportedBackupSchemas = setOf("personal_backup_v1", backupSchema)
    private val preImportBackupKey = "pre_import_backup_snapshot"
    private val onGreen: Int get() = Mo2Colors.OnPrimary
    private val bg: Int get() = Mo2Colors.Background
    private val surface: Int get() = Mo2Colors.Surface
    private val surface2: Int get() = Mo2Colors.SurfaceAlt
    private val surface3: Int get() = Mo2Colors.SurfaceElevated
    private val border: Int get() = Mo2Colors.Border
    private val green: Int get() = Mo2Colors.Primary
    private val muted: Int get() = Mo2Colors.TextSecondary
    private val white: Int get() = Mo2Colors.TextPrimary
    private val danger: Int get() = Mo2Colors.Error
    private val amber: Int get() = Mo2Colors.Warning
    private val combiningMarksRegex = "\\p{Mn}+".toRegex()
    private val nonAlphaNumericRegex = "[^a-z0-9]+".toRegex()

    private val prefs by lazy { getSharedPreferences("mo2log_native", Context.MODE_PRIVATE) }
    private val plans: List<WorkoutPlan>
        get() = resolveWorkoutPlanCatalogLinks(buildWorkoutPlans())
    @Volatile
    private var catalogCache: List<CatalogExercise>? = null
    @Volatile
    private var catalogLoading = false
    private val catalogQueryTokensCache = ConcurrentHashMap<String, List<String>>()
    private val catalogSearchIndexCache = ConcurrentHashMap<String, String>()
    private val catalogNameIndexCache = ConcurrentHashMap<String, String>()
    private val catalogMatchCache = ConcurrentHashMap<String, CatalogExercise>()
    private val catalogMatchMissCache = ConcurrentHashMap.newKeySet<String>()
    private val catalog: List<CatalogExercise>
        get() = catalogCache ?: loadExerciseCatalog().also { loaded ->
            catalogCache = loaded
            resetCatalogDerivedCaches()
        }
    private val runningPlan: List<RunningWorkout>
        get() = buildRunningPlan()
    private val primaryNavItems = listOf(
        NavItem("home", "Inicio"),
        NavItem("workout", "Treino"),
        NavItem("running", "Corrida"),
        NavItem("more", "Mais"),
    )
    private val secondaryNavItems = listOf(
        NavItem("plan_editor", "Plano"),
        NavItem("exercises", "Exercicios"),
        NavItem("history", "Historico"),
        NavItem("stats", "Evolucao"),
        NavItem("goals", "Metas"),
        NavItem("coach", "Coach"),
        NavItem("profile", "Perfil e dados"),
    )
    private val navItems = primaryNavItems + secondaryNavItems

    private var currentTab = "home"
    private var selectedPlanIndex = 0
    private var selectedExerciseIndex = 0
    private var selectedRunId = ""
    private var exerciseRenderGeneration = 0
    private var voiceCoach: TextToSpeech? = null
    private var voiceCoachReady = false
    private val restTimerHandler = Handler(Looper.getMainLooper())
    private val runningSessionHandler = Handler(Looper.getMainLooper())
    private val bluetoothCallbackHandler = Handler(Looper.getMainLooper())
    private val audioManager by lazy { getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    private val cueAudioFocusListener = AudioManager.OnAudioFocusChangeListener { }
    private var restToneGenerator: ToneGenerator? = null
    private var cueAudioFocusRequest: AudioFocusRequest? = null
    private var activeRestUtteranceId: String? = null
    private val duckedUtteranceIds = mutableSetOf<String>()
    private var restTimerText: TextView? = null
    private var runningCountdownText: TextView? = null
    private var runningCountdownCueText: TextView? = null
    private var runningSessionTitleText: TextView? = null
    private var runningSessionSubtitleText: TextView? = null
    private var runningStageText: TextView? = null
    private var runningRemainingText: TextView? = null
    private var runningDistanceText: TextView? = null
    private var runningPaceText: TextView? = null
    private var runningTargetText: TextView? = null
    private var runningElapsedText: TextView? = null
    private var runningSpeedText: TextView? = null
    private var runningStageProgressText: TextView? = null
    private var runningNextText: TextView? = null
    private var runningTreadmillText: TextView? = null
    private var runningStageProgressBar: ProgressBar? = null
    private var runningCountdownPanel: View? = null
    private var runningActiveContent: View? = null
    private var runningPauseButton: Button? = null
    private var pendingRunSummary: JSONObject? = null
    private var requestedSection = ""
    private var pageScrollTarget: View? = null
    private var pageScrollView: ScrollView? = null
    private val workoutSwapExecutor = Executors.newSingleThreadExecutor()
    private var workoutSwapTask: Future<*>? = null
    private var workoutSwapRequestGeneration = 0
    private var workoutSwapLoadingDialog: AlertDialog? = null
    private var sportX20Monitor: SportX20Monitor? = null
    private var sportX20BatteryState: SportX20BatteryState? = null
    private val sportX20StateListener = SportX20StateListener { state ->
        sportX20BatteryState = state
        if (BuildConfig.DEBUG) {
            Log.d(
                SPORT_X20_LOG_TAG,
                "Sport X20: ${state.connectionStatus} | combined=${state.combinedBatteryPercent} | " +
                    "left=${state.leftBatteryPercent} | right=${state.rightBatteryPercent} | " +
                    "case=${state.caseBatteryPercent}",
            )
        }
    }
    private val restTimerRunnable = object : Runnable {
        override fun run() {
            restTimerText?.let { view ->
                view.text = restTimerDisplay()
                val remaining = restTimerRemainingSeconds()
                if (remaining > 0L) {
                    restTimerHandler.postDelayed(this, 1000L)
                } else {
                    notifyRestTimerFinishedIfNeeded()
                    if (currentTab == "workout") view.post { renderWorkoutInPlace() }
                }
            }
        }
    }
    private val runningSessionRunnable = object : Runnable {
        override fun run() {
            val completed = updateActiveRunProgress()
            if (completed) {
                render()
                return
            }
            refreshRunningSessionViews()
            if (activeRunningWorkout() != null) runningSessionHandler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        Mo2Theme.apply(this)
        super.onCreate(savedInstanceState)
        sportX20Monitor = SportX20Monitor.create(
            applicationContext = applicationContext,
            preferences = prefs,
            dispatcher = BluetoothCallbackDispatcher { action ->
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    action()
                } else {
                    bluetoothCallbackHandler.post(action)
                }
            },
        ).also { monitor -> sportX20BatteryState = monitor.currentState() }
        syncTrainingPlanVersion()
        migrateWorkoutPlanCatalogLinks()
        ensureWorkoutHomeCards()
        restorePersistedState(intent.getStringExtra("tab"))
        requestedSection = intent.getStringExtra("section").orEmpty()
        render()
        window.decorView.post { initVoiceCoach() }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyVisualTheme()
    }

    /** Troca as cores no lugar: abas, cronometros, corrida ativa e rolagem continuam como estavam. */
    private fun applyVisualTheme(force: Boolean = false) {
        val before = Mo2Colors.palette
        Mo2Theme.apply(this)
        if (before == Mo2Colors.palette && !force) return
        val scrollY = pageScrollView?.scrollY ?: 0
        render()
        pageScrollView?.let { scroll -> scroll.post { scroll.scrollTo(0, scrollY) } }
    }

    override fun onStart() {
        super.onStart()
        applyVisualTheme()
        sportX20Monitor?.addListener(sportX20StateListener)
        sportX20Monitor?.start()
    }

    override fun onStop() {
        sportX20Monitor?.removeListener(sportX20StateListener)
        sportX20Monitor?.stop()
        super.onStop()
    }

    override fun onDestroy() {
        cancelWorkoutSwapRequest()
        workoutSwapExecutor.shutdownNow()
        sportX20Monitor?.removeListener(sportX20StateListener)
        sportX20Monitor?.close()
        sportX20Monitor = null
        bluetoothCallbackHandler.removeCallbacksAndMessages(null)
        restTimerHandler.removeCallbacksAndMessages(null)
        runningSessionHandler.removeCallbacks(runningSessionRunnable)
        stopRestCompletionAlert()
        duckedUtteranceIds.clear()
        releaseCueAudioFocus()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        voiceCoach?.stop()
        voiceCoach?.shutdown()
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == BluetoothPermissionController.REQUEST_CODE) {
            sportX20Monitor?.onPermissionResult()
        }
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        if (currentTab == "running" && activeRunningWorkout() != null) {
            showCancelRunningWorkoutDialog()
            return
        }
        when {
            secondaryNavItems.any { it.id == currentTab } -> switchTab("more")
            currentTab != "home" -> switchTab("home")
            else -> super.onBackPressed()
        }
    }

    private fun syncTrainingPlanVersion() {
        if (prefs.getString("training_plan_version", "") == trainingPlanVersion) return
        val hasCustomStrengthPlan = prefs.contains("custom_workout_plans")
        val hasCustomRunningPlan = prefs.contains("custom_running_plan")
        migrateCombinedWorkoutExercises()
        migrateRenamedWorkoutExercises()
        resetSmithSquatCatalogOverrideForBundledMedia()
        val editor = prefs.edit()
            .putString("training_plan_version", trainingPlanVersion)
            .putInt("selected_plan", todayPlanIndex())
            .putInt("selected_exercise", 0)
            .putString("selected_run_id", todayRunningWorkout()?.id ?: Mo2FiveKmPlan.runningWorkouts().first().id)
        if (!prefs.contains("run_distance")) editor.putString("run_distance", "5.0")
        if (!prefs.contains("run_speed")) editor.putString("run_speed", "8.0")
        if (!hasCustomRunningPlan) {
            editor
                .putString("running_plan_start_day", Mo2FiveKmPlan.StartDay)
                .putString("running_plan_race_day", Mo2FiveKmPlan.RaceDay)
                .putString("running_plan_cycle_id", Mo2FiveKmPlan.CycleId)
                .putString("running_plan_cycle_name", Mo2FiveKmPlan.CycleName)
                .putString("running_plan_target_distance_km", Mo2FiveKmPlan.TargetDistanceKm.toString())
                .putLong("running_goal_5k_seconds", Mo2FiveKmPlan.TargetSeconds)
                .putString("running_speed_offset", "0.0")
                .putString("running_distance_scale", "1.0")
        } else if (!prefs.contains("running_plan_start_day")) {
            editor.putString("running_plan_start_day", dayKey())
        }
        if (!hasCustomStrengthPlan && !hasCustomRunningPlan) {
            editor.putString("active_plan_preset", Mo2FiveKmPlan.PresetId)
        }
        editor.apply()
    }

    private fun migrateRenamedWorkoutExercises() {
        val raw = prefs.getString("custom_workout_plans", null) ?: return
        try {
            val plansArray = JSONArray(raw)
            var changed = false
            for (planIndex in 0 until plansArray.length()) {
                val exercises = plansArray.getJSONObject(planIndex).optJSONArray("exercises") ?: continue
                for (exerciseIndex in 0 until exercises.length()) {
                    val exercise = exercises.getJSONObject(exerciseIndex)
                    val currentName = exercise.optString("name")
                    val canonicalName = Mo2PersonalPlanRules.canonicalWorkoutExerciseName(currentName)
                    if (canonicalName != currentName) {
                        exercise.put("name", canonicalName)
                        changed = true
                    }
                }
            }
            if (changed) prefs.edit().putString("custom_workout_plans", plansArray.toString()).apply()
        } catch (_: Exception) {
            // Invalid custom JSON already falls back to the bundled plan.
        }
    }

    private fun resetSmithSquatCatalogOverrideForBundledMedia() {
        val overrides = safeObject("catalog_exercise_overrides")
        val smithOverride = overrides.optJSONObject("EX0266") ?: return
        smithOverride.remove("name")
        smithOverride.remove("links")
        if (smithOverride.length() == 0) overrides.remove("EX0266")
        val editor = prefs.edit()
        if (overrides.length() == 0) {
            editor.remove("catalog_exercise_overrides")
        } else {
            editor.putString("catalog_exercise_overrides", overrides.toString())
        }
        editor.apply()
    }

    private fun ensureWorkoutHomeCards() {
        val raw = prefs.getString("custom_workout_plans", null) ?: return
        try {
            val array = JSONArray(raw)
            var changed = false
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val current = item.optString("homeCard")
                val normalized = Mo2WorkoutHomeCard.normalize(current, index)
                if (current != normalized) {
                    item.put("homeCard", normalized)
                    changed = true
                }
            }
            if (changed) prefs.edit().putString("custom_workout_plans", array.toString()).apply()
        } catch (_: Exception) {
            // Invalid custom JSON already falls back to the bundled plan.
        }
    }

    private fun migrateCombinedWorkoutExercises() {
        val customPlans = customWorkoutPlans()
        val legacyNamesByPlan = if (customPlans != null) {
            customPlans.associate { plan -> plan.id to plan.exercises.map { exercise -> exercise.name } }
        } else {
            mapOf(
                "a" to listOf(
                    "Supino reto ou maquina peitoral",
                    "Supino inclinado com halteres",
                    "Desenvolvimento de ombros",
                    "Elevacao lateral",
                    "Triceps corda",
                    "Prancha",
                ),
                "b" to listOf(
                    "Leg press",
                    "Agachamento livre ou guiado",
                    "Cadeira extensora",
                    "Mesa flexora",
                    "Stiff",
                    "Panturrilha",
                    "Abdominal ou prancha",
                ),
                "c" to listOf(
                    "Puxada frente",
                    "Remada baixa",
                    "Remada unilateral",
                    "Face pull",
                    "Rosca direta",
                    "Rosca martelo",
                ),
            )
        }
        val hasCombinedExercise = legacyNamesByPlan.values.flatten().any { name -> splitCombinedExerciseNames(name).size > 1 }
        if (!hasCombinedExercise) return

        val editor = prefs.edit()
        legacyNamesByPlan.forEach { (planId, names) -> migratePlannedSetIndexesForSplit(planId, names, editor) }
        if (customPlans != null) {
            val migrated = customPlans.map { plan ->
                plan.copy(exercises = plan.exercises.flatMap { exercise -> splitCombinedExercise(exercise) })
            }
            editor.putString("custom_workout_plans", workoutPlansToJson(migrated).toString())
        }
        editor.apply()
    }

    private fun migratePlannedSetIndexesForSplit(planId: String, exerciseNames: List<String>, editor: SharedPreferences.Editor) {
        val newIndexByOldIndex = mutableMapOf<Int, Int>()
        var nextIndex = 0
        exerciseNames.forEachIndexed { oldIndex, name ->
            newIndexByOldIndex[oldIndex] = nextIndex
            nextIndex += splitCombinedExerciseNames(name).size
        }
        if (nextIndex == exerciseNames.size) return

        val groups = prefs.all.keys
            .filter { key ->
                key.startsWith("planned_sets_") &&
                    key.substringAfterLast('_').toIntOrNull() != null &&
                    key.substringBeforeLast('_').endsWith("_" + planId)
            }
            .groupBy { key -> key.substringBeforeLast('_') }
        groups.forEach { (baseKey, keys) ->
            val valuesByOldIndex = keys.associate { key ->
                Pair(key.substringAfterLast('_').toInt(), prefs.getString(key, "[]") ?: "[]")
            }
            keys.forEach { key -> editor.remove(key) }
            valuesByOldIndex.forEach { (oldIndex, raw) ->
                newIndexByOldIndex[oldIndex]?.let { newIndex -> editor.putString(baseKey + "_" + newIndex, raw) }
            }
        }
    }

    private fun splitCombinedExercise(exercise: ExercisePlan): List<ExercisePlan> {
        return splitCombinedExerciseNames(exercise.name).map { name ->
            exercise.copy(name = name, catalogExerciseId = null)
        }
    }

    private fun splitCombinedExerciseNames(name: String): List<String> {
        return when (normalized(name)) {
            normalized("Supino reto ou maquina peitoral") -> listOf("Supino reto", "Maquina peitoral")
            normalized("Agachamento livre ou guiado") -> listOf("Agachamento livre", "Agachamento no Smith")
            normalized("Abdominal ou prancha") -> listOf("Abdominal", "Prancha")
            else -> {
                val parts = Regex("\\s+ou\\s+", RegexOption.IGNORE_CASE)
                    .split(name)
                    .map { part -> part.trim() }
                    .filter { part -> part.isNotBlank() }
                if (parts.size <= 1) listOf(name) else parts.map { part ->
                    part.replaceFirstChar { first -> if (first.isLowerCase()) first.titlecase(Locale("pt", "BR")) else first.toString() }
                }
            }
        }
    }

    private fun restorePersistedState(preferredTab: String? = null) {
        val persistedTab = prefs.getString("current_tab", "home").orEmpty()
        currentTab = listOfNotNull(preferredTab, persistedTab, "home")
            .first { candidate -> navItems.any { it.id == candidate } }

        val availablePlans = plans
        selectedPlanIndex = prefs.getInt("selected_plan", todayPlanIndex())
            .coerceIn(availablePlans.indices)
        selectedExerciseIndex = prefs.getInt("selected_exercise", 0)
            .coerceIn(availablePlans[selectedPlanIndex].exercises.indices)

        val selectedRun = prefs.getString("selected_run_id", "").orEmpty()
        val fallbackRun = todayRunningWorkout()?.id
            ?: currentRunningWeekWorkouts().firstOrNull()?.id
            ?: runningPlan.firstOrNull()?.id
            ?: ""
        selectedRunId = selectedRun.takeIf { runningWorkoutById(it) != null } ?: fallbackRun

        val editor = prefs.edit()
            .putString("current_tab", currentTab)
            .putInt("selected_plan", selectedPlanIndex)
            .putInt("selected_exercise", selectedExerciseIndex)
            .putString("selected_run_id", selectedRunId)
        val activeRunId = prefs.getString("running_active_id", "").orEmpty()
        if (activeRunId.isNotBlank() && runningWorkoutById(activeRunId) == null) {
            clearActiveRunState(editor)
        }
        editor.apply()
    }

    private fun render(preserveWorkoutScroll: Boolean = false) {
        val previousWorkoutScroll = if (preserveWorkoutScroll && currentTab == "workout") {
            pageScrollView?.scrollY
        } else {
            null
        }
        restTimerHandler.removeCallbacks(restTimerRunnable)
        runningSessionHandler.removeCallbacks(runningSessionRunnable)
        restTimerText = null
        runningCountdownText = null
        runningCountdownCueText = null
        runningSessionTitleText = null
        runningSessionSubtitleText = null
        runningStageText = null
        runningRemainingText = null
        runningDistanceText = null
        runningPaceText = null
        runningTargetText = null
        runningElapsedText = null
        runningSpeedText = null
        runningNextText = null
        runningTreadmillText = null
        runningStageProgressBar = null
        runningCountdownPanel = null
        runningActiveContent = null
        runningPauseButton = null
        pageScrollTarget = null
        updateSessionWakeLock()

        val page = LinearLayout(this)
        page.orientation = LinearLayout.VERTICAL
        page.setBackgroundColor(bg)

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(bg)
        pageScrollView = scroll

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        val pagePadding = if (currentTab == "exercises") Mo2Spacing.Lg else Mo2Spacing.Xxl
        root.setPadding(dp(pagePadding), dp(pagePadding), dp(pagePadding), dp(Mo2Spacing.Xxl))
        scroll.addView(root)

        val focusedRunningSession = currentTab == "running" && activeRunningWorkout() != null
        val focusedRunningSubpage = currentTab == "running" &&
            (prefs.getBoolean("running_detail_open", false) ||
                prefs.getBoolean("running_full_plan_open", false) ||
                prefs.getBoolean("running_settings_open", false))
        val focusedStrengthSession = currentTab == "workout"
        val customPageChrome = currentTab == "exercises"
        val moreSubpage = secondaryNavItems.any { it.id == currentTab }
        if (!focusedRunningSession && !focusedRunningSubpage && !focusedStrengthSession && !customPageChrome) {
            if (moreSubpage) root.addView(moreSubpageHeader()) else root.addView(pageIntro())
        }

        when (currentTab) {
            "home" -> renderHome(root)
            "workout" -> renderWorkout(root)
            "running" -> renderRunning(root)
            "more" -> renderMore(root)
            "plan_editor" -> renderPlanEditor(root)
            "history" -> renderHistory(root)
            "stats" -> renderStats(root)
            "exercises" -> renderExercises(root)
            "goals" -> renderGoals(root)
            "coach" -> renderCoach(root)
            "profile" -> renderProfile(root)
            else -> renderHome(root)
        }

        root.isFocusableInTouchMode = true
        root.requestFocus()

        page.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        val navigation = if (focusedRunningSession) null else bottomNav()
        if (navigation != null) page.addView(navigation)
        applySystemBarInsets(page, root, navigation)
        setContentView(page)

        pageScrollTarget?.let { target ->
            scrollPageToTarget(root, target)
        } ?: previousWorkoutScroll?.let { scrollY ->
            scroll.post {
                val maxScroll = (root.height - scroll.height).coerceAtLeast(0)
                scroll.scrollTo(0, scrollY.coerceIn(0, maxScroll))
            }
        }

        pendingRunSummary?.let { summary ->
            pendingRunSummary = null
            page.post { showRunningWorkoutSummary(summary) }
        }
    }

    private fun renderWorkoutInPlace() {
        render(preserveWorkoutScroll = true)
    }

    private fun scrollPageToTarget(root: LinearLayout, target: View) {
        val scroll = pageScrollView ?: return
        scroll.post {
            var targetTop = target.top
            var parent = target.parent
            while (parent is View && parent !== root) {
                targetTop += parent.top
                parent = parent.parent
            }
            scroll.scrollTo(0, (targetTop - dp(Mo2Spacing.Md)).coerceAtLeast(0))
            requestedSection = ""
        }
    }

    private fun updateSessionWakeLock() {
        val keepScreenOn = currentTab == "workout" || activeRunningWorkout() != null || restTimerRemainingSeconds() > 0L
        if (keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun header(): View {
        val stats = computeStats(allLogs())
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL

        val top = LinearLayout(this)
        top.gravity = Gravity.CENTER_VERTICAL
        top.orientation = LinearLayout.HORIZONTAL

        val logo = TextView(this)
        logo.text = "M2"
        logo.gravity = Gravity.CENTER
        logo.setTextColor(onGreen)
        logo.textSize = 18f
        logo.typeface = Typeface.DEFAULT_BOLD
        logo.background = rounded(green, dp(8))
        top.addView(logo, LinearLayout.LayoutParams(dp(50), dp(50)))

        val titleBox = LinearLayout(this)
        titleBox.orientation = LinearLayout.VERTICAL
        titleBox.setPadding(dp(14), 0, 0, 0)
        titleBox.addView(label("MO2 LOG", green, 13f, true))
        titleBox.addView(label("Treino pessoal", white, 25f, true))
        titleBox.addView(label("Android nativo | v" + versionName, muted, 14f, false))
        top.addView(titleBox, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(statusChip("Local"))
        box.addView(top)

        val summary = LinearLayout(this)
        summary.orientation = LinearLayout.HORIZONTAL
        summary.setPadding(0, dp(14), 0, 0)
        summary.addView(compactMetric("Hoje", todayLogs().length().toString() + " series"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        summary.addView(compactMetric("Semana", stats.optInt("week_sets").toString() + " series"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        summary.addView(compactMetric("Volume", stats.optInt("today_volume").toString() + " kg"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(summary)

        return box
    }

    private fun pageIntro(): View {
        val wrap = LinearLayout(this)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.setPadding(0, if (currentTab == "home") dp(12) else dp(18), 0, if (currentTab == "home") dp(10) else dp(6))

        if (currentTab == "home") {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val name = prefs.getString("profile_name", "Gabriel").orEmpty()
            val greeting = Mo2HomeGreeting.forHour(hour).text(name)
            val greetingView = label(greeting, muted, 16f, false)
            greetingView.typeface = resources.getFont(R.font.be_vietnam_pro_regular)
            greetingView.includeFontPadding = false
            wrap.addView(
                greetingView,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply {
                    setMargins(0, 0, 0, dp(Mo2Spacing.Xs))
                },
            )
        }

        val title = label(
            currentSectionTitle(),
            white,
            if (currentTab == "home") 36f else 26f,
            currentTab != "home",
        )
        if (currentTab == "home") {
            title.typeface = resources.getFont(R.font.be_vietnam_pro_regular)
            title.includeFontPadding = false
            title.setLineSpacing(0f, 1f)
            title.setAutoSizeTextTypeUniformWithConfiguration(30, 36, 1, TypedValue.COMPLEX_UNIT_SP)
        }
        wrap.addView(title)
        val subtitle = currentSectionSubtitle()
        if (subtitle.isNotBlank()) wrap.addView(label(subtitle, muted, 14f, false))
        return wrap
    }

    private fun moreSubpageHeader(): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, 0, 0, dp(Mo2Spacing.Lg))
        val back = exerciseIconButton(
            Mo2ActionIcon.Back,
            white,
            "Voltar para Mais",
            sizeDp = 48,
            surfaceColor = surface,
            strokeColor = border,
        )
        back.setOnClickListener { switchTab("more") }
        row.addView(back, LinearLayout.LayoutParams(dp(48), dp(48)))
        val title = label(currentSectionTitle(), white, 24f, true)
        title.includeFontPadding = false
        title.maxLines = 1
        title.ellipsize = TextUtils.TruncateAt.END
        row.addView(title, LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ).apply {
            marginStart = dp(Mo2Spacing.Md)
        })
        return row
    }

    private fun bottomNav(): View {
        val wrap = LinearLayout(this)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.setBackgroundColor(surface)

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(Mo2Spacing.Sm), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Xs))
        primaryNavItems.forEach { item ->
            val active = isBottomNavActive(item.id)
            val icon = when (item.id) {
                "home" -> Mo2NavIcon.Home
                "workout" -> Mo2NavIcon.Strength
                "running" -> Mo2NavIcon.Running
                else -> Mo2NavIcon.More
            }
            val button = Mo2Components.bottomNavigationItem(
                context = this,
                title = item.title,
                icon = icon,
                active = active,
                onClick = { switchTab(item.id) },
            )
            val params = LinearLayout.LayoutParams(0, dp(64), 1f)
            params.setMargins(dp(2), 0, dp(2), 0)
            row.addView(button, params)
        }
        wrap.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(76)))
        return wrap
    }

    @Suppress("DEPRECATION")
    private fun applySystemBarInsets(page: View, content: LinearLayout, navigation: View?) {
        page.setOnApplyWindowInsetsListener { _, insets ->
            val topInset = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                insets.getInsets(WindowInsets.Type.statusBars()).top
            } else {
                insets.systemWindowInsetTop
            }
            val bottomInset = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                insets.getInsets(WindowInsets.Type.navigationBars()).bottom
            } else {
                insets.systemWindowInsetBottom
            }
            val enforcedEdgeToEdge = Build.VERSION.SDK_INT >= 35
            page.setPadding(0, if (enforcedEdgeToEdge) topInset else 0, 0, 0)
            val horizontalPadding = Mo2Spacing.Lg
            content.setPadding(
                dp(horizontalPadding),
                dp(Mo2Spacing.Xxl) + if (enforcedEdgeToEdge) 0 else topInset,
                dp(horizontalPadding),
                dp(Mo2Spacing.Xxl) + if (navigation == null) bottomInset else 0,
            )
            navigation?.setPadding(0, 0, 0, bottomInset)
            insets
        }
        page.requestApplyInsets()
    }

    private fun isBottomNavActive(id: String): Boolean {
        return if (id == "more") {
            currentTab == "more" || secondaryNavItems.any { it.id == currentTab }
        } else {
            currentTab == id
        }
    }

    private fun renderMore(root: LinearLayout) {
        root.addView(moreMenuSection(
            "PLANEJAMENTO",
            listOf(
                MoreMenuItem("plan_editor", "Plano", "Treinos, corrida e agenda", Mo2ActionIcon.Calendar),
                MoreMenuItem("goals", "Metas", "Objetivos e progresso semanal", Mo2ActionIcon.Target),
            ),
        ))
        root.addView(moreMenuSection(
            "ACOMPANHAMENTO",
            listOf(
                MoreMenuItem("history", "Historico", "Atividades e registros", Mo2ActionIcon.History),
                MoreMenuItem("stats", "Evolucao", "Volume, cargas e marcas", Mo2ActionIcon.Chart),
                MoreMenuItem("coach", "Coach", "Ajustes para a rotina", Mo2ActionIcon.Coach),
            ),
        ))
        root.addView(moreMenuSection(
            "BIBLIOTECA",
            listOf(
                MoreMenuItem("exercises", "Exercicios", "GIFs, tecnica e alternativas", Mo2ActionIcon.Dumbbell),
            ),
        ))
        val accountItems = mutableListOf(
            MoreMenuItem("profile", "Perfil e dados", "Backup, preferencias e acessibilidade", Mo2ActionIcon.Person),
        )
        if (shouldShowSoundcoreDiagnostics(BuildConfig.DEBUG)) {
            accountItems.add(MoreMenuItem(
                SOUNDCORE_DIAGNOSTICS_ID,
                "Diagnostico Soundcore",
                "Inspecao Bluetooth e GATT somente leitura",
                Mo2ActionIcon.Diagnostics,
            ))
        }
        root.addView(moreMenuSection("CONTA E APP", accountItems))
    }

    private fun moreMenuSection(title: String, items: List<MoreMenuItem>): View {
        val section = LinearLayout(this)
        section.orientation = LinearLayout.VERTICAL
        val heading = label(title, muted, 12f, true)
        heading.letterSpacing = 0f
        section.addView(heading, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(Mo2Spacing.Xl)
            bottomMargin = dp(Mo2Spacing.Sm)
            marginStart = dp(Mo2Spacing.Xs)
        })

        val group = LinearLayout(this)
        group.orientation = LinearLayout.VERTICAL
        group.setPadding(dp(Mo2Spacing.Sm), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Xs))
        group.background = rounded(surface, dp(Mo2Radius.Md), border)
        items.forEachIndexed { index, item ->
            if (index > 0) {
                val divider = View(this)
                divider.setBackgroundColor(border)
                group.addView(divider, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(1),
                ).apply {
                    marginStart = dp(60)
                    marginEnd = dp(Mo2Spacing.Sm)
                })
            }
            group.addView(moreMenuRow(item))
        }
        section.addView(styleSegments(group))
        return section
    }

    private fun moreMenuRow(item: MoreMenuItem, tint: Int = green): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm))
        row.minimumHeight = dp(72)
        row.background = Mo2Drawables.pressed(
            context = this,
            color = android.graphics.Color.TRANSPARENT,
            pressedColor = surface2,
            radiusDp = Mo2Radius.Sm,
        )
        row.foreground = Mo2Drawables.rippleForeground(
            this,
            Mo2Colors.Ripple,
            Mo2Radius.Sm,
        )
        row.isClickable = true
        row.isFocusable = true
        row.contentDescription = item.title + ". " + item.subtitle
        row.setOnClickListener {
            if (item.id == SOUNDCORE_DIAGNOSTICS_ID) openSoundcoreDiagnostics() else switchTab(item.id)
        }

        val tones = when (tint) {
            green -> Mo2Colors.PrimarySoft to Mo2Colors.OnPrimarySoft
            Mo2Colors.Running -> Mo2Colors.RunningSoft to Mo2Colors.OnRunningSoft
            amber -> Mo2Colors.WarningSoft to Mo2Colors.OnWarningSoft
            danger -> Mo2Colors.ErrorSoft to Mo2Colors.OnErrorSoft
            else -> surface2 to muted
        }
        val iconBox = FrameLayout(this)
        iconBox.background = rounded(
            tones.first,
            dp(Mo2Radius.Pill),
        )
        iconBox.addView(
            Mo2ActionIconView(this, item.icon, tones.second),
            FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER),
        )
        row.addView(iconBox, LinearLayout.LayoutParams(dp(48), dp(48)))

        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        val title = label(item.title, white, 16f, true)
        title.maxLines = 1
        title.ellipsize = TextUtils.TruncateAt.END
        text.addView(title)
        val subtitle = label(item.subtitle, muted, 14f, false)
        subtitle.maxLines = 2
        text.addView(subtitle)
        row.addView(text, LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ).apply {
            marginStart = dp(Mo2Spacing.Md)
            marginEnd = dp(Mo2Spacing.Sm)
        })
        row.addView(
            Mo2ActionIconView(this, Mo2ActionIcon.ChevronRight, muted),
            LinearLayout.LayoutParams(dp(20), dp(20)),
        )
        return row
    }

    /** Troca divisores por uma lista agrupada: cada item vira um bloco, com 3dp entre eles. */
    private fun styleSegments(group: LinearLayout, color: Int = surface): LinearLayout {
        for (index in group.childCount - 1 downTo 0) {
            if (group.getChildAt(index).javaClass == View::class.java) group.removeViewAt(index)
        }
        group.background = null
        group.setPadding(0, 0, 0, 0)
        for (index in 0 until group.childCount) {
            val row = group.getChildAt(index)
            row.background = Mo2Drawables.segment(this, color, index == 0, index == group.childCount - 1)
            row.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md))
            row.minimumHeight = dp(72)
            (row.layoutParams as LinearLayout.LayoutParams).topMargin = if (index == 0) 0 else dp(3)
        }
        return group
    }

    private fun openSoundcoreDiagnostics() {
        if (!shouldShowSoundcoreDiagnostics(BuildConfig.DEBUG)) return
        startActivity(Intent().setClassName(this, SOUNDCORE_DIAGNOSTICS_ACTIVITY))
    }

    private fun renderHome(root: LinearLayout) {
        root.addView(weeklyWorkoutCarouselPanel())
        if (hasRaceCycle()) root.addView(raceStatusPanel())
        root.addView(weeklyDashboardPanel())
        root.addView(weeklyAgendaDashboardPanel())
    }

    private fun raceStatusPanel(): View {
        val days = goalDaysUntilRace()
        val completed = days != null && days < 0L
        val next = todayRunningWorkout()
            ?: runningPlan.firstOrNull { !isRunWorkoutCompleted(it) && scheduledDayFor(it) >= dayKey() }
        val goalSeconds = goalTargetSeconds()
        val goalPace = formatPaceSeconds((goalSeconds.toDouble() / goalTargetDistanceKm()).roundToInt().toLong())
        val cycleTotalDays = signedDaysBetween(goalStartDay(), goalRaceDay())?.coerceAtLeast(1L) ?: 1L
        val elapsedDays = when {
            completed -> cycleTotalDays
            days == null -> 0
            else -> (cycleTotalDays - days).coerceIn(0L, cycleTotalDays)
        }
        val cycleProgress = ((elapsedDays.toDouble() / cycleTotalDays.toDouble()) * 100.0).roundToInt()
        val box = card(surface)
        box.orientation = LinearLayout.VERTICAL
        box.background = rounded(surface, dp(Mo2Radius.Lg), border)
        box.setOnClickListener { switchTab("running") }

        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        val icon = FrameLayout(this)
        icon.background = rounded(surface2, dp(Mo2Radius.Md), null)
        icon.addView(
            br.com.mo2log.mobile.ui.Mo2NavIconView(this, Mo2NavIcon.Running, Mo2Colors.Running),
            FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER),
        )
        header.addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)))
        val title = LinearLayout(this)
        title.orientation = LinearLayout.VERTICAL
        title.setPadding(dp(Mo2Spacing.Md), 0, 0, 0)
        title.addView(label(if (completed) "CICLO CONCLUIDO" else "PROXIMA PROVA", green, 11f, true))
        title.addView(label(if (completed) goalDistanceLabel() + " finalizados" else "Sua meta de " + goalDistanceLabel(), white, 19f, true))
        header.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val date = label(if (completed) "ENCERRADA" else goalRaceShortLabel(), Mo2Colors.Running, 12f, true)
        date.gravity = Gravity.CENTER
        date.background = rounded(surface2, dp(Mo2Radius.Pill), null)
        date.setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Md), 0)
        header.addView(date, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(32)))
        header.addView(Mo2ActionIconView(this, Mo2ActionIcon.ChevronRight, muted), LinearLayout.LayoutParams(dp(22), dp(22)).apply {
            marginStart = dp(Mo2Spacing.Sm)
        })
        box.addView(header)

        val countdown = when {
            days == null -> goalRaceShortLabel()
            days < 0L -> "Finalizada"
            days == 0L -> "Hoje"
            days == 1L -> "1 dia"
            else -> "$days dias"
        }
        val hero = LinearLayout(this)
        hero.orientation = LinearLayout.HORIZONTAL
        hero.gravity = Gravity.BOTTOM
        val countdownBox = LinearLayout(this)
        countdownBox.orientation = LinearLayout.VERTICAL
        countdownBox.addView(label(if (completed) "STATUS" else "ATE A LARGADA", muted, 10f, true))
        countdownBox.addView(label(countdown, white, if (completed) 25f else 30f, true))
        hero.addView(countdownBox, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        hero.addView(homeRaceMetric("META", formatDuration(goalSeconds)), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            marginStart = dp(Mo2Spacing.Lg)
        })
        hero.addView(homeRaceMetric("PACE", goalPace), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            marginStart = dp(Mo2Spacing.Lg)
        })
        box.addView(hero, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(Mo2Spacing.Lg)
        })

        val progressHeader = LinearLayout(this)
        progressHeader.orientation = LinearLayout.HORIZONTAL
        progressHeader.gravity = Gravity.CENTER_VERTICAL
        progressHeader.addView(label("CICLO " + formatDayForDisplay(goalStartDay()), muted, 10f, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        progressHeader.addView(label(cycleProgress.toString() + "%", green, 10f, true))
        progressHeader.addView(label(goalRaceShortLabel(), muted, 10f, true).apply {
            setPadding(dp(Mo2Spacing.Sm), 0, 0, 0)
        })
        box.addView(progressHeader, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(Mo2Spacing.Lg)
        })
        box.addView(Mo2Components.progressBar(this, cycleProgress, green), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(6),
        ).apply {
            topMargin = dp(Mo2Spacing.Xs)
        })

        val nextLine = when {
            completed -> "Toque para revisar o ciclo no historico."
            next != null -> formatDayForDisplay(scheduledDayFor(next)) + "  |  " + next.title
            else -> "Todos os treinos anteriores a prova foram concluidos."
        }
        val nextRow = LinearLayout(this)
        nextRow.orientation = LinearLayout.HORIZONTAL
        nextRow.gravity = Gravity.CENTER_VERTICAL
        nextRow.addView(label(if (completed) "RESUMO" else "PROXIMO", if (completed) muted else green, 10f, true))
        val nextView = label(nextLine, if (completed) muted else white, 12f, !completed)
        nextView.maxLines = 2
        nextView.ellipsize = TextUtils.TruncateAt.END
        nextRow.addView(nextView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(Mo2Spacing.Md)
        })
        box.addView(nextRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(Mo2Spacing.Md)
        })
        return box
    }

    private fun homeRaceMetric(title: String, value: String): View {
        val metric = LinearLayout(this)
        metric.orientation = LinearLayout.VERTICAL
        metric.gravity = Gravity.END
        metric.addView(label(title, muted, 10f, true).apply { gravity = Gravity.END })
        metric.addView(label(value, white, 16f, true).apply { gravity = Gravity.END })
        return metric
    }

    private fun quickActionsPanel(): View {
        val box = card(surface2)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("ACOES RAPIDAS", green, 13f, true))
        box.addView(label("Comece pelo que voce vai usar agora.", white, 20f, true))

        val firstRow = LinearLayout(this)
        firstRow.orientation = LinearLayout.HORIZONTAL
        val workout = actionButton("Iniciar treino", green, onGreen)
        workout.setOnClickListener { switchTab("workout") }
        firstRow.addView(workout, LinearLayout.LayoutParams(0, dp(56), 1f))
        val running = actionButton("Iniciar corrida", surface3, Mo2Colors.Running)
        running.setOnClickListener { switchTab("running") }
        firstRow.addView(running, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(firstRow))

        val secondRow = LinearLayout(this)
        secondRow.orientation = LinearLayout.HORIZONTAL
        val history = actionButton("Historico", surface3, white)
        history.setOnClickListener { switchTab("history") }
        secondRow.addView(history, LinearLayout.LayoutParams(0, dp(56), 1f))
        val backup = actionButton("Backup", surface3, green)
        backup.setOnClickListener { exportToClipboard() }
        secondRow.addView(backup, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(secondRow))
        return box
    }

    private fun weeklyWorkoutCarouselPanel(): View {
        val dayNames = weekdayNames()
        val strengthByDay = currentWeekStrengthPlans()
            .groupBy { (index, plan) -> workoutPlanDayIndex(plan, index) }
        val runningByDay = currentRunningWeekWorkouts().groupBy { workout ->
            dayIndexFor(scheduledDayFor(workout)) ?: workout.dayIndex.coerceIn(1, 7)
        }
        val slides = (1..7).mapNotNull { dayIndex ->
            val activities = mutableListOf<Mo2WeeklyWorkoutActivity>()
            strengthByDay[dayIndex].orEmpty().forEach { (planIndex, plan) ->
                activities.add(
                    Mo2WeeklyWorkoutActivity(
                        title = strengthCarouselTitle(plan),
                        imageRes = homeActivityImage(dayIndex, "workout", plan.homeCardKey),
                        destination = "workout",
                        planIndex = planIndex,
                        completed = isStrengthPlanCompletedThisWeek(plan, dayIndex),
                    ),
                )
            }
            runningByDay[dayIndex].orEmpty().forEach { workout ->
                activities.add(
                    Mo2WeeklyWorkoutActivity(
                        title = workout.title,
                        imageRes = homeActivityImage(dayIndex, "running", null),
                        destination = "running",
                        workoutId = workout.id,
                        completed = isRunWorkoutCompleted(workout),
                    ),
                )
            }
            if (activities.isEmpty()) return@mapNotNull null
            Mo2WeeklyWorkoutSlide(
                day = dayNames[dayIndex - 1],
                dayIndex = dayIndex,
                activities = activities,
            )
        }
        val todayIso = SimpleDateFormat("u", Locale.US).format(Date()).toIntOrNull() ?: 1
        val initialIndex = Mo2WeeklyCarouselState.initialIndexForDay(
            todayIso,
            slides.map(Mo2WeeklyWorkoutSlide::dayIndex),
        )
        return Mo2WeeklyWorkoutCarouselView(
            context = this,
            slides = slides,
            initialIndex = initialIndex,
            reduceMotion = prefs.getBoolean("accessibility_reduce_motion", false),
            onSlideChanged = { index -> prefs.edit().putInt("home_week_slide", index).apply() },
            onSlideClick = ::openWeeklyWorkoutSlide,
        ).apply {
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            params.setMargins(0, 0, 0, dp(Mo2Spacing.Sm))
            layoutParams = params
        }
    }

    private fun strengthCarouselTitle(plan: WorkoutPlan): String {
        val focus = workoutFocusText(plan.focus).substringBefore('+').trim()
        return if (focus.isBlank() || focus.equals("Dia e foco", true)) plan.title else plan.title + " - " + focus
    }

    private fun workoutFocusText(focus: String): String {
        val prefix = focus.substringBefore(" - ", "")
        val isLegacyDay = weekdayNames().any { day -> normalized(day) == normalized(prefix) }
        return if (isLegacyDay) focus.substringAfter(" - ").trim() else focus.trim()
    }

    private fun workoutPlanSubtitle(plan: WorkoutPlan, planIndex: Int): String {
        val focus = workoutFocusText(plan.focus).ifBlank { "Foco do treino" }
        return weekdayNames()[workoutPlanDayIndex(plan, planIndex) - 1] + " - " + focus
    }

    private fun homeActivityImage(dayIndex: Int, destination: String, homeCardKey: String?): Int {
        return when (destination) {
            "running" -> if (dayIndex == 7) R.drawable.home_sunday_long_run else R.drawable.home_monday_running
            "workout" -> when (Mo2WorkoutHomeCard.normalize(homeCardKey, 0)) {
                Mo2WorkoutHomeCard.Legs -> R.drawable.home_thursday_legs
                Mo2WorkoutHomeCard.Pull -> R.drawable.home_saturday_pull
                else -> R.drawable.home_tuesday_push
            }
            else -> R.drawable.home_tuesday_push
        }
    }

    private fun openWeeklyWorkoutSlide(slide: Mo2WeeklyWorkoutSlide, activity: Mo2WeeklyWorkoutActivity) {
        when (activity.destination) {
            "workout" -> openWeeklyStrengthDay(slide.dayIndex, activity.planIndex)
            "running" -> openWeeklyRunningDay(slide.dayIndex, activity.workoutId)
            else -> Toast.makeText(this, slide.day + ": " + activity.title, Toast.LENGTH_SHORT).show()
        }
    }

    private fun openWeeklyStrengthDay(dayIndex: Int, preferredPlanIndex: Int? = null) {
        val planIndex = preferredPlanIndex
            ?: plans.indices.firstOrNull { index -> workoutPlanDayIndex(plans[index], index) == dayIndex }
            ?: todayPlanIndex()
        selectedPlanIndex = planIndex.coerceIn(plans.indices)
        selectedExerciseIndex = 0
        prefs.edit()
            .putInt("selected_plan", selectedPlanIndex)
            .putInt("selected_exercise", selectedExerciseIndex)
            .apply()
        switchTab("workout")
    }

    private fun openWeeklyRunningDay(dayIndex: Int, preferredWorkoutId: String? = null) {
        val workouts = currentRunningWeekWorkouts()
        val selected = workouts.firstOrNull { workout -> workout.id == preferredWorkoutId }
            ?: workouts.firstOrNull { workout ->
                (dayIndexFor(scheduledDayFor(workout)) ?: workout.dayIndex) == dayIndex
            }
        selected?.let { workout ->
                selectedRunId = workout.id
                prefs.edit().putString("selected_run_id", workout.id).apply()
            }
        switchTab("running")
    }

    private fun weeklyDashboardPanel(): View {
        val stats = computeStats(allLogs())
        val weekTarget = prefs.getString("goal_week_sets", "60")?.toIntOrNull() ?: 60
        val weekRuns = currentRunningWeekWorkouts()
        val runningDone = weekRuns.count { isRunWorkoutCompleted(it) }
        return Mo2WeeklyDashboardView(
            this,
            Mo2WeeklyDashboardData(
                strengthWorkouts = currentWeekStrengthWorkoutCount(),
                strengthWorkoutTarget = currentWeekStrengthPlans().size.coerceAtLeast(1),
                runningWorkouts = runningDone,
                runningWorkoutTarget = weekRuns.size,
                completedSets = stats.optInt("week_sets"),
                setTarget = weekTarget.coerceAtLeast(1),
                volumeKg = stats.optInt("week_volume"),
                distanceKm = currentWeekRunDistance(),
                activitySeconds = currentWeekActivitySeconds(),
            ),
        ).apply {
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(278),
            )
            params.setMargins(0, dp(Mo2Spacing.Sm), 0, dp(Mo2Spacing.Sm))
            layoutParams = params
        }
    }

    private fun weeklyAgendaDashboardPanel(): View {
        val runningByDay = currentRunningWeekWorkouts().groupBy { workout ->
            dayIndexFor(scheduledDayFor(workout)) ?: workout.dayIndex.coerceIn(1, 7)
        }
        val strengthByDay = currentWeekStrengthPlans()
            .groupBy { (index, plan) -> workoutPlanDayIndex(plan, index) }
        val todayIndex = SimpleDateFormat("u", Locale.US).format(Date()).toIntOrNull()?.coerceIn(1, 7) ?: 1
        val dayNames = weekdayNames()
        val shortNames = weekdayShortNames()

        val days = (1..7).map { dayIndex ->
            val strengthEntries = strengthByDay[dayIndex].orEmpty()
            val runningEntries = runningByDay[dayIndex].orEmpty()
            val strengthPlan = strengthEntries.firstOrNull()?.second
            val running = runningEntries.firstOrNull()
            val hasStrength = strengthEntries.isNotEmpty()
            val strengthCompleted = hasStrength && strengthEntries.all { (_, plan) ->
                isStrengthPlanCompletedThisWeek(plan, dayIndex)
            }
            val hasRunning = runningEntries.isNotEmpty()
            val runningCompleted = hasRunning && runningEntries.all(::isRunWorkoutCompleted)
            val calendarDay = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(currentWeekDay(dayIndex).time)
            val isRaceEve = isRaceEve(calendarDay)
            val title = when {
                strengthPlan != null && running != null -> strengthPlan.title + " + " + running.title
                strengthPlan != null -> strengthCarouselTitle(strengthPlan)
                running != null -> running.title
                isRaceEve -> "Descanso total"
                else -> "Descanso"
            }
            val description = when {
                strengthPlan != null && running != null -> "Musculacao primeiro; depois, " + running.description.lowercase(Locale("pt", "BR"))
                strengthPlan != null -> strengthPlan.focus
                running != null -> running.description
                isRaceEve -> "Hidrate-se, prepare o material da prova e nao compense treino perdido."
                else -> "Dia livre para sono, alimentacao e recuperacao."
            }
            val meta = when {
                hasStrength && hasRunning -> {
                    strengthEntries.sumOf { it.second.exercises.size }.toString() + " exercicios | " +
                        formatKm(runningEntries.sumOf(::totalRunDistance))
                }
                hasStrength -> strengthEntries.sumOf { it.second.exercises.size }.toString() + " exercicios"
                hasRunning -> formatKm(runningEntries.sumOf(::totalRunDistance)) + " | " +
                    formatDuration(runningEntries.sumOf(::estimatedWorkoutSeconds))
                isRaceEve -> "Hidratacao | material | sono"
                else -> "Sono | alimentacao | recuperacao"
            }
            Mo2WeeklyAgendaDay(
                dayIndex = dayIndex,
                dayName = dayNames[dayIndex - 1],
                shortName = shortNames[dayIndex - 1],
                dateLabel = currentWeekDayNumber(dayIndex),
                title = title,
                description = description,
                meta = meta,
                hasStrength = hasStrength,
                strengthCompleted = strengthCompleted,
                hasRunning = hasRunning,
                runningCompleted = runningCompleted,
                status = Mo2WeeklyAgendaState.status(
                    hasStrength,
                    strengthCompleted,
                    hasRunning,
                    runningCompleted,
                ),
                isToday = dayIndex == todayIndex,
            )
        }
        val completedActivities = days.sumOf { day ->
            listOf(
                day.hasStrength && day.strengthCompleted,
                day.hasRunning && day.runningCompleted,
            ).count { it }
        }
        val totalActivities = days.sumOf { day -> listOf(day.hasStrength, day.hasRunning).count { it } }
        val initialIndex = prefs.getInt("home_week_agenda_day", todayIndex - 1)

        return Mo2WeeklyAgendaView(
            context = this,
            days = days,
            initialIndex = initialIndex,
            weekLabel = currentWeekRangeLabel(),
            completedActivities = completedActivities,
            totalActivities = totalActivities,
            reduceMotion = prefs.getBoolean("accessibility_reduce_motion", false),
            onDayChanged = { index -> prefs.edit().putInt("home_week_agenda_day", index).apply() },
            onOpenStrength = { day -> openWeeklyStrengthDay(day.dayIndex) },
            onOpenRunning = { day -> openWeeklyRunningDay(day.dayIndex) },
            onOpenRecovery = { switchTab("coach") },
            onOpenFullPlan = { switchTab("running") },
        )
    }

    private fun currentWeekDay(dayIndex: Int): Calendar {
        val calendar = Calendar.getInstance()
        if (hasFiveKmCycle() && Mo2FiveKmPlan.cyclePosition(dayKey()).phase == Mo2FiveKmCyclePhase.BEFORE_START) {
            try {
                calendar.time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(Mo2FiveKmPlan.StartDay) ?: calendar.time
            } catch (_: Exception) {
                // Keep the current calendar when the bundled date cannot be parsed.
            }
        }
        val currentIndex = SimpleDateFormat("u", Locale.US).format(calendar.time).toIntOrNull() ?: 1
        calendar.add(Calendar.DAY_OF_YEAR, dayIndex.coerceIn(1, 7) - currentIndex)
        return calendar
    }

    private fun currentWeekDayNumber(dayIndex: Int): String {
        return SimpleDateFormat("dd", Locale("pt", "BR")).format(currentWeekDay(dayIndex).time)
    }

    private fun currentWeekRangeLabel(): String {
        val locale = Locale("pt", "BR")
        val first = currentWeekDay(1).time
        val last = currentWeekDay(7).time
        val firstMonth = SimpleDateFormat("MMM", locale).format(first).replace(".", "")
        val lastMonth = SimpleDateFormat("MMM", locale).format(last).replace(".", "")
        val firstDay = SimpleDateFormat("dd", locale).format(first)
        val lastDay = SimpleDateFormat("dd", locale).format(last)
        return if (firstMonth == lastMonth) {
            "$firstDay - $lastDay ${lastMonth.uppercase(locale)}"
        } else {
            "$firstDay ${firstMonth.uppercase(locale)} - $lastDay ${lastMonth.uppercase(locale)}"
        }
    }

    private fun dashboardProgressLine(title: String, detail: String, percent: Int, color: Int): View {
        val wrap = LinearLayout(this)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.setPadding(0, dp(14), 0, 0)

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.addView(label(title, white, 15f, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(label(percent.coerceAtMost(999).toString() + "%", color, 15f, true))
        wrap.addView(row)
        wrap.addView(label(detail, muted, 13f, false))

        val bar = Mo2Components.progressBar(this, percent.coerceIn(0, 100), color)
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(10))
        params.setMargins(0, dp(8), 0, 0)
        wrap.addView(bar, params)
        return wrap
    }

    private fun currentWeekRunDistance(): Double {
        val runs = runLogs()
        var total = 0.0
        for (i in 0 until runs.length()) {
            val item = runs.getJSONObject(i)
            if (item.optString("week") == weekKey()) total += item.optDouble("distance")
        }
        return roundKm(total)
    }

    private fun currentWeekStrengthWorkoutCount(): Int {
        val completed = linkedSetOf<String>()
        val sessions = strengthSessionLogs()
        for (index in 0 until sessions.length()) {
            val item = sessions.getJSONObject(index)
            val day = item.optString("day")
            if (isValidDayKey(day) && item.optString("status", "completed") == "completed" && weekKeyForDay(day) == weekKey()) {
                completed.add(day + "::" + item.optString("plan_id", item.optString("plan_title", "Treino")))
            }
        }
        return completed.size
    }

    private fun currentWeekActivitySeconds(): Long {
        var total = 0L
        val runs = runLogs()
        for (index in 0 until runs.length()) {
            val item = runs.getJSONObject(index)
            if (!isValidDayKey(item.optString("day")) || weekKeyForDay(item.optString("day")) != weekKey()) continue
            total += item.optLong("duration_seconds", parseHistoryDurationSeconds(item.optString("duration"))).coerceAtLeast(0L)
        }

        val sessions = strengthSessionLogs()
        for (index in 0 until sessions.length()) {
            val item = sessions.getJSONObject(index)
            if (!isValidDayKey(item.optString("day")) || item.optString("status", "completed") != "completed" || weekKeyForDay(item.optString("day")) != weekKey()) continue
            total += item.optLong("duration_seconds", 0L)
                .takeIf { it > 0L }
                ?: estimateStrengthSessionSeconds(item.optString("day"), item.optString("plan_title", "Treino"))
        }
        return total
    }

    private fun estimateStrengthSessionSeconds(day: String, planTitle: String): Long {
        val times = mutableListOf<Int>()
        var setCount = 0
        val logs = allLogs()
        for (index in 0 until logs.length()) {
            val item = logs.getJSONObject(index)
            if (item.optString("day") != day || item.optString("plan", "Treino") != planTitle) continue
            setCount += 1
            val parts = item.optString("time").split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()
            val minute = parts.getOrNull(1)?.toIntOrNull()
            if (hour != null && minute != null && hour in 0..23 && minute in 0..59) times.add(hour * 60 + minute)
        }
        if (setCount <= 0) return 0L
        val measured = if (times.size >= 2) ((times.maxOrNull()!! - times.minOrNull()!!).coerceAtLeast(0) * 60L) else 0L
        val estimated = setCount * 120L
        return max(measured + 60L, estimated).coerceAtMost(4L * 3600L)
    }

    private fun isStrengthWeekDayCompleted(dayIndex: Int): Boolean {
        val sessions = strengthSessionLogs()
        for (i in 0 until sessions.length()) {
            val item = sessions.getJSONObject(i)
            if (item.optString("week") == weekKey() &&
                item.optString("status", "completed") == "completed" &&
                dayIndexFor(item.optString("day")) == dayIndex) return true
        }
        val logs = allLogs()
        for (i in 0 until logs.length()) {
            val item = logs.getJSONObject(i)
            if (item.optString("week") == weekKey() && dayIndexFor(item.optString("day")) == dayIndex) return true
        }
        return false
    }

    private fun isStrengthPlanCompletedThisWeek(plan: WorkoutPlan, dayIndex: Int): Boolean {
        val sessions = strengthSessionLogs()
        for (index in 0 until sessions.length()) {
            val item = sessions.getJSONObject(index)
            if (item.optString("week") != weekKey() || item.optString("status", "completed") != "completed") continue
            if (item.optString("plan_id") == plan.id || item.optString("plan_title") == plan.title) return true
        }
        val logs = allLogs()
        for (index in 0 until logs.length()) {
            val item = logs.getJSONObject(index)
            if (item.optString("week") == weekKey() && item.optString("plan") == plan.title) return true
        }
        val plansOnDay = plans.indices.count { index -> workoutPlanDayIndex(plans[index], index) == dayIndex }
        return plansOnDay == 1 && isStrengthWeekDayCompleted(dayIndex)
    }

    private fun weekdayNames(): List<String> = listOf(
        "Segunda", "Terca", "Quarta", "Quinta", "Sexta", "Sabado", "Domingo",
    )

    private fun weekdayShortNames(): List<String> = listOf("SEG", "TER", "QUA", "QUI", "SEX", "SAB", "DOM")

    /** Treinos de musculacao da semana atual. A vespera da prova e sempre descanso. */
    private fun currentWeekStrengthPlans(): List<Pair<Int, WorkoutPlan>> {
        val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return plans.mapIndexed { index, plan -> Pair(index, plan) }
            .filterNot { (index, plan) -> isRaceEve(dayFormat.format(currentWeekDay(workoutPlanDayIndex(plan, index)).time)) }
    }

    private fun isRaceEve(day: String): Boolean =
        hasRaceCycle() && Mo2PersonalPlanRules.isRaceEve(day, goalRaceDay())

    private fun raceEveRestPanel(): View {
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("VESPERA DA PROVA", green, 13f, true))
        box.addView(label("Descanso total", white, 22f, true))
        box.addView(label("A musculacao de hoje foi trocada por descanso. Hidrate-se, separe o material e durma cedo.", muted, 14f, false))
        return box
    }

    private fun workoutPlanDayIndex(plan: WorkoutPlan, planIndex: Int): Int {
        return Mo2PersonalPlanRules.resolveWorkoutDay(plan.dayIndex, plan.focus, planIndex)
    }

    private fun dayIndexFor(day: String): Int? {
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day) ?: return null
            SimpleDateFormat("u", Locale.US).format(parsed).toIntOrNull()
        } catch (_: Exception) {
            null
        }
    }

    private fun dailyCommandPanel(): View {
        val stats = computeStats(allLogs())
        val weekTarget = prefs.getString("goal_week_sets", "60")?.toIntOrNull() ?: 60
        val weekSets = stats.optInt("week_sets")
        val weekPercent = progressPercent(weekSets, weekTarget)
        val runningDone = currentRunningWeekWorkouts().count { isRunWorkoutCompleted(it) }
        val runningTotal = currentRunningWeekWorkouts().size
        val mission = todayMission()

        val box = card(surface2)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("COCKPIT V12", green, 13f, true))
        box.addView(label(mission.first, white, 24f, true))
        box.addView(label(mission.second, muted, 14f, false))
        box.addView(label("Semana: " + weekSets + "/" + weekTarget + " series (" + weekPercent + "%) | Corridas " + runningDone + "/" + runningTotal, white, 15f, true))
        box.addView(label(readinessLine(stats), muted, 14f, false))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val primary = actionButton(missionButtonLabel(), green, onGreen)
        primary.setOnClickListener {
            val dayIndex = SimpleDateFormat("u", Locale.US).format(Date()).toIntOrNull()?.coerceIn(1, 7) ?: 1
            when (missionButtonTab()) {
                "workout" -> openWeeklyStrengthDay(dayIndex)
                "running" -> openWeeklyRunningDay(dayIndex)
                else -> switchTab("coach")
            }
        }
        row.addView(primary, LinearLayout.LayoutParams(0, dp(56), 1f))

        val backup = actionButton("Backup", surface2, green)
        backup.setOnClickListener { exportToClipboard() }
        row.addView(backup, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(row))
        return box
    }

    private fun consistencyChecklistPanel(): View {
        val strengthDone = todayLogs().length() > 0 || hasCompletedStrengthSession(dayKey())
        val runDone = todayRunCount() > 0
        val backupDone = prefs.getString("last_backup_day", "") == dayKey()
        val checkInDone = readinessStatus().isNotBlank()
        val weekTarget = prefs.getString("goal_week_sets", "60")?.toIntOrNull() ?: 60
        val weekSets = computeStats(allLogs()).optInt("week_sets")

        val box = card(surface2)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("CHECKLIST DE CONTINUIDADE", green, 13f, true))
        listOf(
            checklistLine(strengthDone, "Musculacao registrada hoje"),
            checklistLine(runDone, "Corrida registrada hoje"),
            checklistLine(checkInDone, "Check-in de prontidao feito"),
            checklistLine(backupDone, "Backup copiado hoje"),
            checklistLine(weekSets >= weekTarget, "Meta semanal de series em dia"),
        ).forEach { line -> box.addView(label(line, white, 15f, false)) }
        box.addView(label("Use o checklist como manutencao do app pessoal: registrar, correr, proteger dados e fechar semana.", muted, 13f, false))
        return box
    }

    private fun readinessCheckInPanel(): View {
        val status = readinessStatus()
        val box = card(surface)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("CHECK-IN RAPIDO", green, 13f, true))
        box.addView(label(if (status.isBlank()) "Como voce esta hoje?" else "Hoje: " + readinessTitle(status), white, 22f, true))
        box.addView(label(readinessGuidance(status), muted, 14f, false))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        listOf(
            Pair("green", "Verde"),
            Pair("yellow", "Amarelo"),
            Pair("red", "Vermelho"),
        ).forEach { item ->
            val active = status == item.first
            val button = actionButton(item.second, if (active) green else surface2, if (active) onGreen else white)
            button.setOnClickListener { saveReadinessStatus(item.first) }
            row.addView(button, LinearLayout.LayoutParams(0, dp(56), 1f))
        }
        box.addView(spacedRow(row))
        return box
    }

    private fun todayMission(): Pair<String, String> {
        val day = SimpleDateFormat("u", Locale.US).format(Date()).toIntOrNull() ?: 1
        val strength = currentWeekStrengthPlans()
            .firstOrNull { (index, plan) -> workoutPlanDayIndex(plan, index) == day }
            ?.second
        val running = currentRunningWeekWorkouts().firstOrNull { workout -> scheduledDayFor(workout) == dayKey() }
        return when {
            strength != null && running != null -> Pair(
                strength.title + " + " + running.title,
                "Musculacao primeiro; depois siga as etapas planejadas da corrida.",
            )
            strength != null -> Pair(strength.title, strength.focus)
            running != null -> Pair(running.title, running.description)
            isRaceEve(dayKey()) -> Pair("Descanso total", "Vespera da prova. Hidrate-se, separe o material e durma cedo.")
            else -> Pair("Recuperacao", "Nenhuma atividade planejada hoje. Priorize sono, mobilidade ou descanso.")
        }
    }

    private fun missionButtonLabel(): String {
        return when (missionButtonTab()) {
            "running" -> "Abrir corrida"
            "coach" -> "Abrir coach"
            else -> "Abrir treino"
        }
    }

    private fun missionButtonTab(): String {
        val day = SimpleDateFormat("u", Locale.US).format(Date()).toIntOrNull() ?: 1
        val strength = currentWeekStrengthPlans()
            .firstOrNull { (index, plan) -> workoutPlanDayIndex(plan, index) == day }
            ?.second
        val running = currentRunningWeekWorkouts().firstOrNull { workout -> scheduledDayFor(workout) == dayKey() }
        if (strength != null && !isStrengthPlanCompletedThisWeek(strength, day)) return "workout"
        if (running != null && !isRunWorkoutCompleted(running)) return "running"
        return "coach"
    }

    private fun readinessLine(stats: JSONObject): String {
        val status = readinessStatus()
        val avgRpe = stats.optString("avg_rpe").replace(',', '.').toDoubleOrNull()
        val strengthFinished = hasCompletedStrengthSession(dayKey())
        return when {
            status == "red" -> "Prontidao: vermelha. Reduza carga, corte extras e priorize recuperar."
            status == "yellow" -> "Prontidao: amarela. Mantenha o plano, mas sem buscar recorde hoje."
            status == "green" -> "Prontidao: verde. Pode seguir o plano com progressao controlada."
            restTimerRemainingSeconds() > 0L -> "Prontidao: em intervalo. Respire e volte quando o descanso terminar."
            avgRpe != null && avgRpe >= 9.0 -> "Prontidao: cautela. RPE recente alto, mantenha tecnica e evite extras."
            strengthFinished && todayRunCount() > 0 -> "Prontidao: dia completo registrado. Agora a prioridade e recuperar."
            strengthFinished -> "Prontidao: musculacao encerrada. O app preservou feitos, parciais e pulados."
            todayLogs().length() > 0 -> "Prontidao: musculacao ja entrou. Corrida leve so se combinar com o dia."
            todayRunCount() > 0 -> "Prontidao: corrida registrada. Musculacao so se estiver no plano do dia."
            else -> "Prontidao: comece pelo bloco principal do dia e registre tudo no app."
        }
    }

    private fun progressPercent(value: Int, target: Int): Int {
        if (target <= 0) return 0
        return ((value.toDouble() / target.toDouble()) * 100.0).roundToInt().coerceIn(0, 999)
    }

    private fun todayRunCount(): Int {
        val runs = runLogs()
        var count = 0
        for (i in 0 until runs.length()) {
            if (runs.getJSONObject(i).optString("day") == dayKey()) count += 1
        }
        return count
    }

    private fun checklistLine(done: Boolean, text: String): String {
        return (if (done) "[x] " else "[ ] ") + text
    }

    private fun readinessStatus(): String {
        if (prefs.getString("readiness_day", "") != dayKey()) return ""
        return prefs.getString("readiness_status", "") ?: ""
    }

    private fun saveReadinessStatus(status: String) {
        prefs.edit()
            .putString("readiness_day", dayKey())
            .putString("readiness_status", status)
            .apply()
        Toast.makeText(this, "Check-in salvo: " + readinessTitle(status), Toast.LENGTH_SHORT).show()
        render()
    }

    private fun readinessTitle(status: String): String {
        return when (status) {
            "green" -> "Verde - pronto para treinar"
            "yellow" -> "Amarelo - moderar"
            "red" -> "Vermelho - recuperar"
            else -> "Sem check-in"
        }
    }

    private fun readinessGuidance(status: String): String {
        return when (status) {
            "green" -> "Siga o plano e use as sugestoes de carga com progressao limpa."
            "yellow" -> "Treine conservador: mantenha carga, controle descanso e evite volume extra."
            "red" -> "Use o dia para recuperar ou fazer leve. Se treinar, reduza intensidade."
            else -> "Toque em uma cor antes do treino. Isso ajusta a leitura de prontidao do Cockpit."
        }
    }

    private fun weeklyHybridPlanPanel(): View {
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("PLANO HIBRIDO DA SEMANA", green, 13f, true))
        box.addView(label("Musculacao 3x/semana + corrida para " + goalDistanceLabel(), white, 22f, true))
        hybridWeekLines().forEach { line -> box.addView(label(line, white, 14f, false)) }
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val workout = actionButton("Treino", green, onGreen)
        workout.setOnClickListener { switchTab("workout") }
        row.addView(workout, LinearLayout.LayoutParams(0, dp(56), 1f))
        val running = actionButton("Corrida " + goalDistanceLabel(), surface2, white)
        running.setOnClickListener { switchTab("running") }
        row.addView(running, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(row))
        return box
    }

    private fun hybridWeekLines(): List<String> {
        val strengthByDay = currentWeekStrengthPlans()
            .groupBy { (index, plan) -> workoutPlanDayIndex(plan, index) }
        val runsByDay = currentRunningWeekWorkouts().groupBy { workout ->
            dayIndexFor(scheduledDayFor(workout)) ?: workout.dayIndex
        }
        return (1..7).map { dayIndex ->
            val activities = strengthByDay[dayIndex].orEmpty().map { it.second.title } +
                runsByDay[dayIndex].orEmpty().map { it.title }
            weekdayNames()[dayIndex - 1] + ": " + activities.ifEmpty { listOf("Descanso") }.joinToString(" + ") + "."
        }
    }

    private fun runningWeekLines(): List<String> {
        return currentRunningWeekWorkouts()
            .sortedBy(::scheduledDayFor)
            .map { workout ->
                weekdayNames()[(dayIndexFor(scheduledDayFor(workout)) ?: workout.dayIndex).coerceIn(1, 7) - 1] +
                    ": " + workout.title + " | " + runningStageSummary(workout) + "."
            }
    }

    private fun renderWorkout(root: LinearLayout) {
        val plan = currentPlan()
        if (isRaceEve(dayKey())) root.addView(raceEveRestPanel())
        root.addView(workoutHeader(plan))
        root.addView(planSelector())
        val completion = currentStrengthSessionCompletion()
        if (completion != null) {
            root.addView(completedStrengthWorkoutPanel(completion))
            root.addView(sectionTitle("Exercicios do treino"))
            val completedList = exerciseList()
            if (requestedSection == "workout_exercises") pageScrollTarget = completedList
            root.addView(completedList)
            return
        }
        ensureStrengthSessionStarted()
        root.addView(workoutProgressPanel())
        val register = registerPanel()
        if (requestedSection == "workout_current") pageScrollTarget = register
        root.addView(register)
        root.addView(smartStrengthCoachPanel())
        root.addView(sectionTitle("Exercicios do treino"))
        val list = exerciseList()
        root.addView(list)
        when (requestedSection) {
            "workout_media" -> pageScrollTarget = register
            "workout_exercises", "workout_support" -> pageScrollTarget = list
        }
    }

    private fun workoutHeader(plan: WorkoutPlan): View {
        val completed = completedExerciseCount()
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(0, dp(Mo2Spacing.Sm), 0, dp(Mo2Spacing.Md))

        val appRow = LinearLayout(this)
        appRow.orientation = LinearLayout.HORIZONTAL
        appRow.gravity = Gravity.CENTER_VERTICAL
        appRow.addView(label("Treino", white, 28f, true), LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ))
        val more = workoutIconButton(Mo2ActionIcon.More, white, surface2, "Opcoes do treino")
        more.setOnClickListener { anchor -> showWorkoutMenu(anchor) }
        appRow.addView(more, LinearLayout.LayoutParams(dp(48), dp(48)))
        box.addView(appRow)

        val planRow = LinearLayout(this)
        planRow.orientation = LinearLayout.HORIZONTAL
        planRow.gravity = Gravity.CENTER_VERTICAL
        val planText = LinearLayout(this)
        planText.orientation = LinearLayout.VERTICAL
        planText.addView(label(plan.title, white, 21f, true))
        val focus = workoutPlanSubtitle(plan, plans.indexOfFirst { it.id == plan.id }.coerceAtLeast(0))
        val focusLabel = label(focus, muted, 13f, false)
        focusLabel.maxLines = 1
        focusLabel.ellipsize = TextUtils.TruncateAt.END
        planText.addView(focusLabel)
        planRow.addView(planText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        planRow.addView(statusChip(if (completed >= plan.exercises.size) "CONCLUIDO" else "EM ANDAMENTO"))
        val planParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        planParams.setMargins(0, dp(Mo2Spacing.Sm), 0, 0)
        box.addView(planRow, planParams)
        return box
    }

    private fun showWorkoutMenu(anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menu.add("Editar plano de treinos")
        popup.menu.add("Ver historico")
        popup.menu.add("Abrir exercicios")
        popup.setOnMenuItemClickListener { item ->
            when (item.title.toString()) {
                "Editar plano de treinos" -> switchTab("plan_editor")
                "Ver historico" -> switchTab("history")
                "Abrir exercicios" -> switchTab("exercises")
            }
            true
        }
        popup.show()
    }

    private fun completedStrengthWorkoutPanel(completion: JSONObject): View {
        val completed = jsonStringList(completion.optJSONArray("completed_exercises"))
        val partial = jsonStringList(completion.optJSONArray("partial_exercises"))
        val skipped = jsonStringList(completion.optJSONArray("skipped_exercises"))
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("TREINO CONCLUIDO", green, 13f, true))
        box.addView(label(completion.optString("plan_title", currentPlan().title), white, 24f, true))
        box.addView(label(
            completion.optInt("completed_sets").toString() + " series registradas | " +
                completed.size + " completos | " + partial.size + " parciais | " + skipped.size + " pulados",
            muted,
            14f,
            false,
        ))
        if (partial.isNotEmpty()) box.addView(label("Parciais: " + partial.joinToString(", "), amber, 14f, true))
        if (skipped.isNotEmpty()) box.addView(label("Pulados: " + skipped.joinToString(", "), muted, 14f, false))
        if (partial.isEmpty() && skipped.isEmpty()) {
            box.addView(label("Todos os exercicios planejados foram concluidos.", green, 14f, true))
        }
        val totalExercises = (completed.size + partial.size + skipped.size).coerceAtLeast(1)
        box.addView(dashboardProgressLine(
            "Exercicios realizados",
            completed.size.toString() + " completos de " + totalExercises,
            progressPercent(completed.size, totalExercises),
            green,
        ))

        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        val history = actionButton("Ver historico", green, onGreen)
        history.setOnClickListener { switchTab("history") }
        actions.addView(history, LinearLayout.LayoutParams(0, dp(56), 1f))
        val reopen = actionButton("Reabrir treino", surface2, white)
        reopen.setOnClickListener { reopenCurrentStrengthWorkout() }
        actions.addView(reopen, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(actions))
        return box
    }

    private fun workoutProgressPanel(): View {
        val plan = currentPlan()
        val logs = allLogs()
        var planSetsToday = 0
        var planVolumeToday = 0.0
        for (i in 0 until logs.length()) {
            val item = logs.getJSONObject(i)
            if (item.optString("day") == dayKey() && item.optString("plan") == plan.title) {
                planSetsToday += 1
                planVolumeToday += item.optDouble("load") * item.optInt("reps")
            }
        }

        val completedExercises = completedExerciseCount()
        val planPercent = progressPercent(completedExercises, plan.exercises.size)
        val startedAt = prefs.getLong("strength_session_started_at_ms", 0L)
        val elapsedMinutes = if (startedAt > 0L) {
            ((System.currentTimeMillis() - startedAt) / 60000L).coerceAtLeast(0L)
        } else {
            0L
        }

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md))
        box.background = rounded(surface, dp(Mo2Radius.Md), border)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        params.setMargins(0, dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Sm))
        box.layoutParams = params

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.addView(label(
            completedExercises.toString() + " de " + plan.exercises.size + " concluidos",
            white,
            14f,
            true,
        ), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(label(elapsedMinutes.toString() + " min", muted, 12f, false))
        val volume = label(planVolumeToday.roundToInt().toString() + " kg", muted, 12f, false)
        volume.setPadding(dp(Mo2Spacing.Md), 0, 0, 0)
        row.addView(volume)
        val setCount = label(planSetsToday.toString() + " series", muted, 12f, false)
        setCount.setPadding(dp(Mo2Spacing.Md), 0, 0, 0)
        row.addView(setCount)
        box.addView(row)
        val progress = Mo2Components.progressBar(this, planPercent, green)
        val progressParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6))
        progressParams.setMargins(0, dp(Mo2Spacing.Sm), 0, 0)
        box.addView(progress, progressParams)
        return box
    }

    private fun workoutMetricStrip(metrics: List<Pair<String, String>>): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.setPadding(0, dp(Mo2Spacing.Md), 0, 0)
        metrics.forEachIndexed { index, metric ->
            val item = LinearLayout(this)
            item.orientation = LinearLayout.VERTICAL
            item.setPadding(if (index == 0) 0 else dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Sm), 0)
            item.addView(label(metric.first, muted, 11f, true))
            item.addView(label(metric.second, white, 17f, true))
            row.addView(item, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        return row
    }

    private fun gymModePanel(): View {
        val exercise = currentExercise()
        val matched = catalogMatchForWorkoutExercise(exercise)
        val sets = plannedSetsForCurrentExercise()
        val doneCount = countDonePlannedSets(sets)
        val pendingLine = nextPendingSetLine(sets)
        val nextExercise = nextExerciseName()
        val restLine = if (restTimerRemainingSeconds() > 0L) {
            "Descanso ativo: " + restTimerDisplay()
        } else {
            "Descanso pronto: " + formatDuration(restSecondsFor(exercise.name).toLong())
        }
        val equipmentLine = matched?.equipment
            ?.takeIf { it.isNotBlank() }
            ?.let { equipment -> if (isEquipmentUnavailable(equipment)) "Equipamento indisponivel: " + equipment else "Equipamento: " + equipment }
            ?: "Equipamento: variavel"

        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("MODO ACADEMIA", green, 13f, true))
        box.addView(label("Agora: " + exercise.name, white, 21f, true))
        box.addView(label(doneCount.toString() + "/" + sets.length() + " series | " + pendingLine, white, 15f, true))
        box.addView(label(restLine + " | Proximo: " + nextExercise, muted, 14f, false))
        box.addView(label(equipmentLine, if (matched?.equipment?.let { isEquipmentUnavailable(it) } == true) danger else muted, 13f, false))
        box.addView(label("Tela mantida ativa enquanto voce estiver na aba Treino.", muted, 13f, false))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val load = actionButton("Carga", green, onGreen)
        load.setOnClickListener { applySmartLoadToPendingSets() }
        row.addView(load, LinearLayout.LayoutParams(0, dp(56), 1f))

        val rest = actionButton("Descanso", surface2, green)
        rest.setOnClickListener { startRestTimerForCurrentExercise() }
        row.addView(rest, LinearLayout.LayoutParams(0, dp(56), 1f))
        val swap = actionButton("Trocar", surface2, amber)
        swap.setOnClickListener { matched?.let { showEquipmentUnavailableDialog(it) } ?: swapCurrentExerciseForRecommended() }
        row.addView(swap, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(row))
        return box
    }

    private fun smartStrengthCoachPanel(): View {
        val exercise = currentExercise()
        val adjustment = strengthAdjustmentFor(exercise)
        val sets = plannedSetsForCurrentExercise()
        val doneCount = countDonePlannedSets(sets)

        val box = card(surface)
        box.orientation = LinearLayout.VERTICAL
        val availableWeights = availableWeightsFor(exercise, adjustment.nextLoad)
        val weightMode = if (customAvailableWeightsFor(exercise) == null) "Sugestoes padrao" else "Pesos personalizados"

        val heading = LinearLayout(this)
        heading.orientation = LinearLayout.HORIZONTAL
        heading.gravity = Gravity.CENTER_VERTICAL
        val icon = workoutIconButton(Mo2ActionIcon.Star, Mo2Colors.Running, surface2, "Ajuste inteligente")
        icon.isClickable = false
        heading.addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)))
        val headingText = LinearLayout(this)
        headingText.orientation = LinearLayout.VERTICAL
        headingText.setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Sm), 0)
        headingText.addView(label("Ajuste inteligente", white, 14f, true))
        headingText.addView(label(
            doneCount.toString() + "/" + sets.length() + " series feitas",
            muted,
            11f,
            false,
        ))
        heading.addView(headingText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        heading.addView(label(formatLoad(adjustment.nextLoad), green, 19f, true))
        box.addView(heading)

        val reason = label(adjustment.loadReason + " " + adjustment.volumeReason, muted, 12f, false)
        reason.maxLines = 2
        reason.ellipsize = TextUtils.TruncateAt.END
        val reasonParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        reasonParams.setMargins(0, dp(Mo2Spacing.Sm), 0, 0)
        box.addView(reason, reasonParams)
        val weights = label(weightMode + ": " + availableWeightSummary(availableWeights), Mo2Colors.TextMuted, 11f, false)
        weights.maxLines = 1
        weights.ellipsize = TextUtils.TruncateAt.END
        box.addView(weights)

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val applyLoad = actionButton("Aplicar carga", green, onGreen)
        applyLoad.setOnClickListener { applySmartLoadToPendingSets() }
        row.addView(applyLoad, LinearLayout.LayoutParams(0, dp(56), 1f))

        val applyVolume = actionButton(adjustment.suggestedSetCount.toString() + " series", surface2, green)
        applyVolume.setOnClickListener { applySmartVolumeToCurrentExercise() }
        row.addView(applyVolume, LinearLayout.LayoutParams(0, dp(56), 0.72f))
        val available = workoutIconButton(Mo2ActionIcon.Dumbbell, white, surface2, "Pesos disponiveis")
        available.setOnClickListener { showAvailableWeightsDialog(exercise) }
        row.addView(available, LinearLayout.LayoutParams(dp(48), dp(48)))
        box.addView(spacedRow(row))
        return box
    }

    private fun showAvailableWeightsDialog(exercise: ExercisePlan) {
        val adjustment = strengthAdjustmentFor(exercise)
        val weights = availableWeightsFor(exercise, adjustment.nextLoad)
        val candidates = (defaultAvailableWeightsFor(exercise, adjustment.nextLoad) + weights)
            .filter { value -> value > 0.0 }
            .distinctBy { value -> (value * 100.0).roundToInt() }
            .sorted()
        val selectedWeights = weights.toMutableList()
        val customized = customAvailableWeightsFor(exercise) != null
        lateinit var dialog: AlertDialog

        val sheet = LinearLayout(this)
        sheet.orientation = LinearLayout.VERTICAL
        sheet.setPadding(dp(18), dp(12), dp(18), dp(18))
        sheet.background = rounded(surface, dp(Mo2Radius.Modal), border)

        val handle = View(this)
        handle.background = rounded(Mo2Colors.Outline, dp(Mo2Radius.Pill), null)
        val handleParams = LinearLayout.LayoutParams(dp(42), dp(4))
        handleParams.gravity = Gravity.CENTER_HORIZONTAL
        handleParams.setMargins(0, 0, 0, dp(Mo2Spacing.Md))
        sheet.addView(handle, handleParams)

        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        val headerText = LinearLayout(this)
        headerText.orientation = LinearLayout.VERTICAL
        headerText.addView(label("Pesos disponiveis", white, 21f, true))
        headerText.addView(label(exercise.name, muted, 12f, false))
        header.addView(headerText, LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ))
        val close = workoutIconButton(Mo2ActionIcon.Clear, white, surface2, "Fechar")
        close.setOnClickListener { dialog.dismiss() }
        header.addView(close, LinearLayout.LayoutParams(dp(48), dp(48)))
        sheet.addView(header)

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(0, dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Md))
        content.addView(label(
            if (customized) "VALORES PERSONALIZADOS" else "SUGESTOES PADRAO",
            if (customized) green else muted,
            10f,
            true,
        ))
        content.addView(label(
            "Toque para incluir ou remover um valor das sugestoes deste exercicio.",
            muted,
            11f,
            false,
        ))

        val grid = GridLayout(this)
        grid.columnCount = 4
        grid.alignmentMode = GridLayout.ALIGN_BOUNDS
        grid.useDefaultMargins = false
        val gridParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        gridParams.setMargins(0, dp(Mo2Spacing.Md), 0, 0)
        content.addView(grid, gridParams)

        fun containsWeight(weight: Double): Boolean {
            return selectedWeights.any { selected -> kotlin.math.abs(selected - weight) < 0.001 }
        }

        fun styleChip(chip: TextView, weight: Double) {
            val active = containsWeight(weight)
            chip.setTextColor(if (active) green else muted)
            chip.background = rounded(
                if (active) Mo2Colors.PrimarySoft else surface2,
                dp(Mo2Radius.Sm),
                if (active) green else border,
            )
        }

        candidates.forEach { weight ->
            val chip = label(formatLoad(weight).removeSuffix(" kg"), muted, 12f, true)
            chip.gravity = Gravity.CENTER
            chip.isClickable = true
            chip.isFocusable = true
            chip.contentDescription = formatLoad(weight) + if (containsWeight(weight)) ", selecionado" else ", nao selecionado"
            styleChip(chip, weight)
            chip.setOnClickListener {
                val existing = selectedWeights.indexOfFirst { selected -> kotlin.math.abs(selected - weight) < 0.001 }
                if (existing >= 0) selectedWeights.removeAt(existing) else selectedWeights.add(weight)
                chip.contentDescription = formatLoad(weight) + if (containsWeight(weight)) ", selecionado" else ", nao selecionado"
                styleChip(chip, weight)
            }
            val chipParams = GridLayout.LayoutParams().apply {
                width = 0
                height = dp(44)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }
            grid.addView(chip, chipParams)
        }

        content.addView(label("ADICIONAR VALOR PERSONALIZADO", muted, 10f, true).also { view ->
            view.setPadding(0, dp(Mo2Spacing.Lg), 0, 0)
        })
        val customRow = LinearLayout(this)
        customRow.orientation = LinearLayout.HORIZONTAL
        customRow.gravity = Gravity.CENTER_VERTICAL
        val newWeight = input("Ex.: 17,5 kg", "")
        newWeight.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        customRow.addView(newWeight, LinearLayout.LayoutParams(0, dp(56), 1f))
        val add = workoutIconButton(Mo2ActionIcon.Plus, green, surface2, "Adicionar peso")
        add.setOnClickListener {
            val value = newWeight.textValue().replace(',', '.').toDoubleOrNull()
            if (value == null || value <= 0.0) {
                Toast.makeText(this, "Informe um peso maior que zero.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            saveAvailableWeights(exercise, selectedWeights + value)
            dialog.dismiss()
            showAvailableWeightsDialog(exercise)
        }
        val addParams = LinearLayout.LayoutParams(dp(48), dp(48))
        addParams.setMargins(dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), 0, 0)
        customRow.addView(add, addParams)
        content.addView(customRow)

        val restore = actionButton("Restaurar valores padrao", surface2, green)
        restore.setOnClickListener {
            clearAvailableWeights(exercise)
            dialog.dismiss()
            showAvailableWeightsDialog(exercise)
        }
        val restoreParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(44),
        )
        restoreParams.setMargins(0, dp(Mo2Spacing.Md), 0, 0)
        content.addView(restore, restoreParams)

        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.isVerticalScrollBarEnabled = true
        scroll.addView(content)
        sheet.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f,
        ))

        val save = actionButton("Salvar pesos", green, onGreen)
        save.setOnClickListener {
            saveAvailableWeights(exercise, selectedWeights.sorted())
            dialog.dismiss()
        }
        val saveParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(50),
        )
        saveParams.setMargins(0, dp(Mo2Spacing.Sm), 0, 0)
        sheet.addView(save, saveParams)

        dialog = AlertDialog.Builder(this)
            .setView(sheet)
            .create()
        dialog.setOnDismissListener {
            if (currentTab == "workout") renderWorkoutInPlace()
        }
        showWorkoutBottomSheet(dialog, sheet, 0.82f)
    }

    private fun restTimerPanel(): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(0, dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Xs))
        val active = restTimerRemainingSeconds() > 0L
        val controls = LinearLayout(this)
        controls.orientation = LinearLayout.HORIZONTAL
        controls.gravity = Gravity.CENTER_VERTICAL
        val reduce = actionButton("-30", surface2, white)
        reduce.textSize = accessibleTextSize(13f)
        reduce.maxLines = 1
        reduce.contentDescription = "Reduzir descanso em 30 segundos"
        reduce.isEnabled = active
        reduce.setOnClickListener { adjustRestTime(-30) }
        controls.addView(reduce, LinearLayout.LayoutParams(dp(66), dp(44)))

        val timerBox = LinearLayout(this)
        timerBox.orientation = LinearLayout.VERTICAL
        timerBox.gravity = Gravity.CENTER
        val timerCaption = label("DESCANSO", if (active) green else muted, 10f, true)
        timerCaption.gravity = Gravity.CENTER
        timerBox.addView(timerCaption)
        val timer = label(restTimerDisplay(), white, 28f, true)
        timer.gravity = Gravity.CENTER
        restTimerText = timer
        timerBox.addView(timer)
        val timerParams = LinearLayout.LayoutParams(0, dp(56), 1f)
        timerParams.setMargins(dp(Mo2Spacing.Sm), 0, dp(Mo2Spacing.Sm), 0)
        controls.addView(timerBox, timerParams)

        val add = actionButton("+30", surface2, white)
        add.textSize = accessibleTextSize(13f)
        add.maxLines = 1
        add.contentDescription = "Adicionar 30 segundos ao descanso"
        add.setOnClickListener { adjustRestTime(30) }
        controls.addView(add, LinearLayout.LayoutParams(dp(66), dp(44)))
        val toggle = workoutIconButton(
            if (active) Mo2ActionIcon.Pause else Mo2ActionIcon.Play,
            if (active) danger else green,
            surface2,
            if (active) "Parar descanso" else "Iniciar descanso",
        )
        toggle.setOnClickListener {
            if (active) clearRestTimer() else startRestTimerForCurrentExercise()
        }
        val toggleParams = LinearLayout.LayoutParams(dp(48), dp(48))
        toggleParams.setMargins(dp(Mo2Spacing.Sm), 0, 0, 0)
        controls.addView(toggle, toggleParams)
        box.addView(controls)
        val subtitle = label(restTimerSubtitle(), muted, 11f, false)
        subtitle.gravity = Gravity.CENTER
        subtitle.maxLines = 1
        subtitle.ellipsize = TextUtils.TruncateAt.END
        box.addView(subtitle)
        if (active) restTimerHandler.post(restTimerRunnable)
        else notifyRestTimerFinishedIfNeeded()
        return box
    }

    private fun renderRunning(root: LinearLayout) {
        updateActiveRunProgress()
        activeRunningWorkout()?.let { workout ->
            root.addView(activeRunPanel(workout))
            return
        }

        if (requestedSection in setOf("forecast", "coach", "voice")) {
            prefs.edit().putBoolean("running_settings_open", true).apply()
        }
        if (prefs.getBoolean("running_detail_open", false)) {
            val detail = runningWorkoutById(selectedRunId)
            if (detail != null) {
                root.addView(runningWorkoutDetailScreen(detail))
                return
            }
            prefs.edit().putBoolean("running_detail_open", false).apply()
        }
        if (prefs.getBoolean("running_full_plan_open", false)) {
            root.addView(runningFullPlanPanel())
            return
        }
        if (prefs.getBoolean("running_settings_open", false)) {
            root.addView(runningSettingsScreen())
            return
        }

        root.addView(runningCycleHeaderPanel())
        if (isRaceCycleCompleted()) {
            root.addView(runningCycleCompletedPanel())
            root.addView(runningFullPlanButton())
            return
        }
        root.addView(runningThisWeekPanel())
    }

    private fun runningCycleHeaderPanel(): View {
        val days = goalDaysUntilRace()
        val box = card(surface)
        box.orientation = LinearLayout.HORIZONTAL
        box.gravity = Gravity.CENTER_VERTICAL
        val title = LinearLayout(this)
        title.orientation = LinearLayout.VERTICAL
        title.addView(label(goalDistanceLabel() + " | " + goalRaceShortLabel(), white, 17f, true))
        val goal = goalTargetSeconds()
        title.addView(label("Meta " + formatDuration(goal) + " | pace " + formatPaceSeconds((goal.toDouble() / goalTargetDistanceKm()).roundToInt().toLong().coerceAtLeast(1L)), muted, 12f, false))
        box.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val timing = when {
            days == null -> "CICLO"
            days < 0L -> "CONCLUIDO"
            days == 0L -> "HOJE"
            else -> "D-$days"
        }
        box.addView(Mo2Components.badge(this, timing, days != null && days >= 0L))
        return box
    }

    private fun runningCycleCompletedPanel(): View {
        val completed = runningPlan.count(::isRunWorkoutCompleted)
        val raceCompleted = runningPlan.firstOrNull { it.isRace }?.let(::isRunWorkoutCompleted) == true
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("CICLO CONCLUIDO", green, 13f, true))
        box.addView(label(if (raceCompleted) "Prova registrada" else "Planejamento encerrado", white, 24f, true))
        box.addView(label(
            "$completed/${runningPlan.size} sessoes registradas. O app nao reiniciara a semana ${runningPlanWeekCount()}.",
            muted,
            14f,
            false,
        ))
        val history = actionButton("Abrir historico", surface2, green)
        history.setOnClickListener { switchTab("history") }
        box.addView(buttonParams(history))
        return box
    }

    private fun runningSmartCoachPanel(): View {
        val adjustment = smartRunningAdjustment()
        val currentSpeedOffset = prefs.getString("running_speed_offset", "0.0")?.toDoubleOrNull() ?: 0.0
        val currentDistanceScale = prefs.getString("running_distance_scale", "1.0")?.toDoubleOrNull() ?: 1.0
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("COACH DE RITMO", Mo2Colors.Running, 13f, true))
        box.addView(label(adjustment.headline, white, 22f, true))
        box.addView(label(adjustment.reason, muted, 14f, false))
        box.addView(label("Ajuste atual", muted, 12f, true))
        box.addView(label(signedSpeedOffset(currentSpeedOffset) + " | distancia x" + String.format(Locale.US, "%.2f", currentDistanceScale), white, 15f, true))
        box.addView(label("Sugestao: " + signedSpeedOffset(adjustment.speedOffset) + " | distancia x" + String.format(Locale.US, "%.2f", adjustment.distanceScale), Mo2Colors.Running, 15f, true))

        val apply = actionButton("Aplicar ajuste sugerido", green, onGreen)
        apply.setOnClickListener { applySmartRunningAdjustment(adjustment) }
        box.addView(buttonParams(apply))
        return box
    }

    private fun runningRaceForecastPanel(): View {
        val forecast = runningRaceForecast()
        val paceSeconds = Mo2RaceForecastRules.paceSeconds(forecast.predictedSeconds, goalTargetDistanceKm())
        val predictedSpeed = 3600.0 / paceSeconds.coerceAtLeast(1L).toDouble()
        val goalDelta = forecast.predictedSeconds - forecast.goalSeconds
        val tolerance = Mo2RaceForecastRules.scaledTolerance(10L, goalTargetDistanceKm())
        val comparison = when {
            kotlin.math.abs(goalDelta) <= tolerance -> Pair("Projecao alinhada com a meta", green)
            goalDelta > 0L -> Pair("Faltam " + formatDuration(goalDelta) + " para a meta", amber)
            else -> Pair("Projecao " + formatDuration(-goalDelta) + " mais rapida que a meta", green)
        }
        val trend = forecast.trendSeconds?.let { seconds ->
            when {
                seconds <= -tolerance -> "Tendencia: melhora de " + formatDuration(-seconds)
                seconds >= tolerance -> "Tendencia: piora de " + formatDuration(seconds)
                else -> "Tendencia: estavel"
            }
        } ?: "Tendencia: aguardando mais corridas validas"

        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("PREVISAO " + goalDistanceLabel(), Mo2Colors.Running, 13f, true))
        box.addView(label(formatDuration(forecast.predictedSeconds), white, 34f, true))
        box.addView(label(forecast.source, muted, 13f, false))

        val metrics = LinearLayout(this)
        metrics.orientation = LinearLayout.HORIZONTAL
        metrics.addView(compactMetric("Pace", formatPaceSeconds(paceSeconds)), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(compactMetric("Velocidade", String.format(Locale("pt", "BR"), "%.1f", predictedSpeed)), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(compactMetric("Confianca", forecast.confidence), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(spacedRow(metrics))

        box.addView(label("Meta: " + formatDuration(forecast.goalSeconds), white, 14f, true))
        box.addView(label(comparison.first, comparison.second, 14f, true))
        box.addView(label(trend, if ((forecast.trendSeconds ?: 0L) <= 0L) green else amber, 13f, false))

        val goal = actionButton("Ajustar tempo alvo", surface2, Mo2Colors.Running)
        goal.setOnClickListener { showRunningGoalDialog() }
        box.addView(buttonParams(goal))
        return box
    }

    private fun showRunningGoalDialog() {
        val currentGoal = goalTargetSeconds()
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(14), dp(14), dp(14), dp(8))
        content.addView(label("TEMPO ALVO | " + goalDistanceLabel(), Mo2Colors.Running, 13f, true))
        content.addView(label("Tempo alvo", white, 23f, true))
        val target = input("mm:ss ou hh:mm:ss", formatDuration(currentGoal))
        content.addView(target)

        val dialog = AlertDialog.Builder(this)
            .setView(content)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar", null)
            .create()
        dialog.setOnShowListener {
            styleHistoryDialog(dialog, content)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val seconds = parseHistoryDurationSeconds(target.textValue())
                if (seconds !in 900L..21600L) {
                    Toast.makeText(this, "Defina uma meta entre 15 minutos e 6 horas.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                prefs.edit().putLong("running_goal_5k_seconds", seconds).apply()
                dialog.dismiss()
                render()
            }
        }
        dialog.show()
    }

    private fun runningVoiceSettingsPanel(): View {
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("COMANDOS DE VOZ", Mo2Colors.Running, 13f, true))
        box.addView(label("Coach na esteira", white, 22f, true))

        val tenSecondCue = runningVoiceCheckBox(
            "Aviso adicional aos 10 segundos",
            prefs.getBoolean("running_voice_10_seconds", true),
        ) { checked ->
            prefs.edit().putBoolean("running_voice_10_seconds", checked).apply()
        }
        val enabled = runningVoiceCheckBox(
            "Avisos de voz durante a corrida",
            isRunningVoiceEnabled(),
        ) { checked ->
            prefs.edit().putBoolean("running_voice_enabled", checked).apply()
            tenSecondCue.isEnabled = checked
            tenSecondCue.alpha = if (checked) 1f else 0.45f
            if (!checked) voiceCoach?.stop()
        }
        tenSecondCue.isEnabled = enabled.isChecked
        tenSecondCue.alpha = if (enabled.isChecked) 1f else 0.45f
        box.addView(enabled)
        box.addView(tenSecondCue)

        val test = actionButton("Testar voz", surface2, Mo2Colors.Running)
        test.setOnClickListener {
            when {
                !isRunningVoiceEnabled() -> Toast.makeText(this, "Ative os avisos de voz primeiro.", Toast.LENGTH_SHORT).show()
                !voiceCoachReady -> Toast.makeText(this, "A voz do Android ainda nao esta pronta.", Toast.LENGTH_SHORT).show()
                else -> speakRunCue("Comandos de voz ativos. Bom treino.", flush = true)
            }
        }
        box.addView(buttonParams(test))
        return box
    }

    private fun runningVoiceCheckBox(
        text: String,
        checked: Boolean,
        onChanged: (Boolean) -> Unit,
    ): CheckBox {
        val checkBox = CheckBox(this)
        checkBox.text = text
        checkBox.isChecked = checked
        checkBox.setTextColor(white)
        checkBox.textSize = 15f
        checkBox.gravity = Gravity.CENTER_VERTICAL
        checkBox.minHeight = dp(48)
        checkBox.buttonTintList = ColorStateList(
            arrayOf(
                intArrayOf(-android.R.attr.state_enabled),
                intArrayOf(android.R.attr.state_checked),
                intArrayOf(),
            ),
            intArrayOf(muted, Mo2Colors.Running, border),
        )
        checkBox.setOnCheckedChangeListener { _, isChecked -> onChanged(isChecked) }
        return checkBox
    }

    private fun treadmillModePanel(): View {
        val workouts = currentRunningWeekWorkouts()
        val workout = activeRunningWorkout()
            ?: workouts.firstOrNull { it.id == selectedRunId }
            ?: todayRunningWorkout()
            ?: workouts.firstOrNull { !isRunWorkoutCompleted(it) }
            ?: workouts.first()
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label(if (workout.isRace) "PRONTO PARA A PROVA" else "PRONTO PARA A ESTEIRA", Mo2Colors.Running, 13f, true))
        box.addView(label(workout.dayName + " | " + workout.title, white, 22f, true))
        box.addView(label(formatKm(totalRunDistance(workout)) + " | " + formatDuration(estimatedWorkoutSeconds(workout)), muted, 14f, false))
        box.addView(label("Plano de velocidade", muted, 12f, true))
        box.addView(label(treadmillSpeedPlan(workout), white, 15f, true))
        box.addView(label(
            if (workout.isRace) "Na rua, use o pace como referencia principal. A tela fica ligada durante toda a prova." else
                "Use inclinacao de 1% se estiver confortavel. A tela fica ligada durante toda a sessao.",
            muted,
            13f,
            false,
        ))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val select = actionButton("Ver detalhes", surface2, Mo2Colors.Running)
        select.setOnClickListener {
            selectedRunId = workout.id
            prefs.edit().putString("selected_run_id", workout.id).apply()
            render()
        }
        row.addView(select, LinearLayout.LayoutParams(0, dp(56), 1f))

        val runningNow = activeRunningWorkout()?.id == workout.id
        val completed = isRunWorkoutCompleted(workout)
        val start = actionButton(
            if (completed) "Concluido" else if (runningNow) "Em andamento" else "Iniciar corrida",
            green,
            onGreen,
        )
        start.isEnabled = !completed
        start.alpha = if (completed) 0.55f else 1f
        start.setOnClickListener {
            if (completed) Toast.makeText(this, "Corrida ja concluida.", Toast.LENGTH_SHORT).show()
            else if (runningNow) Toast.makeText(this, "Corrida ja esta em andamento.", Toast.LENGTH_SHORT).show()
            else startRunningWorkout(workout)
        }
        row.addView(start, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(row))
        return box
    }

    private fun runningThisWeekPanel(): View {
        val workouts = currentRunningWeekWorkouts()
        val selected = todayRunningWorkout()
            ?: workouts.firstOrNull { !isRunWorkoutCompleted(it) }
            ?: workouts.last()
        selectedRunId = selected.id
        val completed = workouts.count { isRunWorkoutCompleted(it) }
        val distanceDone = completedRunningDistance(workouts)
        val distancePlanned = workouts.sumOf(::totalRunDistance)

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL

        box.addView(runningNextWorkoutCard(selected))

        val overview = card(surface3)
        overview.orientation = LinearLayout.VERTICAL
        val overviewHeader = LinearLayout(this)
        overviewHeader.orientation = LinearLayout.HORIZONTAL
        overviewHeader.gravity = Gravity.CENTER_VERTICAL
        overviewHeader.addView(label("ESSA SEMANA", green, 13f, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        overviewHeader.addView(label("$completed/${workouts.size}", white, 19f, true))
        overview.addView(overviewHeader)

        val daysRow = LinearLayout(this)
        daysRow.orientation = LinearLayout.HORIZONTAL
        workouts.forEachIndexed { index, workout ->
            val done = isRunWorkoutCompleted(workout)
            val active = workout.id == selected.id
            val day = LinearLayout(this)
            day.orientation = LinearLayout.VERTICAL
            day.gravity = Gravity.CENTER
            day.setPadding(dp(4), dp(9), dp(4), dp(9))
            day.background = rounded(
                if (active) surface else surface2,
                dp(Mo2Radius.Md),
                if (done) green else if (active) Mo2Colors.Running else border,
            )
            day.addView(label(runningWeekdayShort(workout), if (done) green else Mo2Colors.Running, 10f, true).apply { gravity = Gravity.CENTER })
            day.addView(label(runningScheduledDayNumber(workout), white, 17f, true).apply { gravity = Gravity.CENTER })
            day.addView(label(runningWorkoutShortLabel(workout), if (done) green else muted, 10f, false).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            day.setOnClickListener { openRunningWorkoutDetail(workout) }
            val params = LinearLayout.LayoutParams(0, dp(66), 1f)
            params.setMargins(if (index == 0) 0 else dp(6), 0, 0, 0)
            daysRow.addView(day, params)
        }
        val daysParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        daysParams.setMargins(0, dp(Mo2Spacing.Md), 0, 0)
        overview.addView(daysRow, daysParams)

        val progress = Mo2Components.progressBar(this, progressPercent(completed, workouts.size), Mo2Colors.Running)
        val progressParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(7))
        progressParams.setMargins(0, dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Sm))
        overview.addView(progress, progressParams)
        val distanceLine = LinearLayout(this)
        distanceLine.orientation = LinearLayout.HORIZONTAL
        distanceLine.addView(label(formatKm(distanceDone) + " realizados", muted, 12f, false), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        distanceLine.addView(label(formatKm(distancePlanned) + " planejados", muted, 12f, false))
        overview.addView(distanceLine)
        box.addView(overview)

        box.addView(runningCompactForecastPanel())

        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        val plan = actionButton("Planejamento", surface2, Mo2Colors.Running)
        plan.setOnClickListener {
            prefs.edit().putBoolean("running_full_plan_open", true).apply()
            render()
        }
        actions.addView(plan, LinearLayout.LayoutParams(0, dp(56), 1f))
        val settings = actionButton("Ajustes", surface2, white)
        settings.setOnClickListener {
            prefs.edit().putBoolean("running_settings_open", true).apply()
            render()
        }
        actions.addView(settings, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(actions))
        return box
    }

    private fun runningNextWorkoutCard(workout: RunningWorkout): View {
        val completed = isRunWorkoutCompleted(workout)
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.background = rounded(surface3, dp(Mo2Radius.Lg), if (completed) green else Mo2Colors.Running)
        box.addView(label(
            if (completed) "ULTIMO TREINO DA SEMANA" else "PROXIMO TREINO | " + runningWeekdayShort(workout) + ", " + formatDayForDisplay(scheduledDayFor(workout)),
            if (completed) green else Mo2Colors.Running,
            12f,
            true,
        ))
        box.addView(label(workout.title, white, 22f, true))
        box.addView(label(workout.focus + ". " + workout.description, muted, 13f, false))

        val metrics = LinearLayout(this)
        metrics.orientation = LinearLayout.HORIZONTAL
        metrics.addView(compactMetric("Distancia", formatKm(totalRunDistance(workout))), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(compactMetric("Tempo", formatDuration(estimatedWorkoutSeconds(workout))), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(compactMetric("Estrutura", runningWorkoutEffortLabel(workout)), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(spacedRow(metrics))

        val start = actionButton(if (completed) "Ver treino concluido" else "Iniciar treino", if (completed) surface2 else green, if (completed) white else onGreen)
        start.setOnClickListener {
            if (completed) openRunningWorkoutDetail(workout) else startRunningWorkout(workout)
        }
        box.addView(buttonParams(start))
        box.setOnClickListener { openRunningWorkoutDetail(workout) }
        return box
    }

    private fun runningCompactForecastPanel(): View {
        val forecast = runningRaceForecast()
        val box = card(surface3)
        box.orientation = LinearLayout.HORIZONTAL
        box.gravity = Gravity.CENTER_VERTICAL
        val prediction = LinearLayout(this)
        prediction.orientation = LinearLayout.VERTICAL
        prediction.addView(label("PROJECAO " + goalDistanceLabel().uppercase(Locale("pt", "BR")), muted, 11f, true))
        prediction.addView(label(formatDuration(forecast.predictedSeconds), white, 20f, true))
        box.addView(prediction, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val target = LinearLayout(this)
        target.orientation = LinearLayout.VERTICAL
        target.addView(label("META", muted, 11f, true))
        target.addView(label(formatDuration(forecast.goalSeconds), white, 20f, true))
        box.addView(target, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val open = workoutIconButton(Mo2ActionIcon.ChevronRight, Mo2Colors.Running, surface2, "Abrir previsao de " + goalDistanceLabel())
        open.setOnClickListener {
            prefs.edit().putBoolean("running_settings_open", true).apply()
            requestedSection = "forecast"
            render()
        }
        box.addView(open, LinearLayout.LayoutParams(dp(48), dp(48)))
        return box
    }

    private fun runningWorkoutDetailScreen(workout: RunningWorkout): View {
        val screen = LinearLayout(this)
        screen.orientation = LinearLayout.VERTICAL
        screen.addView(runningSubpageHeader(
            title = "Detalhe do treino",
            subtitle = formatDayForDisplay(scheduledDayFor(workout)) + " | " + workout.dayName,
        ) {
            prefs.edit().putBoolean("running_detail_open", false).apply()
            render()
        })

        val heading = LinearLayout(this)
        heading.orientation = LinearLayout.HORIZONTAL
        heading.gravity = Gravity.TOP
        val title = LinearLayout(this)
        title.orientation = LinearLayout.VERTICAL
        title.addView(label(workout.title, white, 27f, true))
        title.addView(label(workout.focus, Mo2Colors.Running, 13f, true))
        title.addView(label(workout.description, muted, 14f, false))
        heading.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val more = workoutIconButton(Mo2ActionIcon.More, white, surface2, "Mais opcoes do treino")
        more.setOnClickListener { showRunningWorkoutMenu(more, workout) }
        heading.addView(more, LinearLayout.LayoutParams(dp(48), dp(48)))
        screen.addView(heading)

        val metrics = LinearLayout(this)
        metrics.orientation = LinearLayout.HORIZONTAL
        metrics.addView(compactMetric("Distancia", formatKm(totalRunDistance(workout))), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(compactMetric("Tempo", formatDuration(estimatedWorkoutSeconds(workout))), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(compactMetric("Etapas", workout.stages.size.toString()), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        screen.addView(spacedRow(metrics))

        screen.addView(runningStructuredStagesPanel(workout))

        val schedule = card(surface3)
        schedule.orientation = LinearLayout.HORIZONTAL
        schedule.gravity = Gravity.CENTER_VERTICAL
        val scheduleText = LinearLayout(this)
        scheduleText.orientation = LinearLayout.VERTICAL
        scheduleText.addView(label("AGENDADO", Mo2Colors.Running, 11f, true))
        scheduleText.addView(label(formatDayForDisplay(scheduledDayFor(workout)), white, 17f, true))
        scheduleText.addView(label(workout.dayName, muted, 12f, false))
        schedule.addView(scheduleText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val calendar = workoutIconButton(Mo2ActionIcon.Edit, white, surface2, "Reagendar corrida")
        calendar.setOnClickListener { showRescheduleRunningWorkoutDialog(workout) }
        schedule.addView(calendar, LinearLayout.LayoutParams(dp(48), dp(48)))
        screen.addView(schedule)

        val completed = isRunWorkoutCompleted(workout)
        val start = actionButton(if (completed) "Treino concluido" else "Iniciar treino", if (completed) surface2 else green, if (completed) green else onGreen)
        start.isEnabled = !completed
        start.alpha = if (completed) 0.72f else 1f
        start.setOnClickListener { if (!completed) startRunningWorkout(workout) }
        screen.addView(buttonParams(start))
        if (!completed) {
            val done = actionButton("Marcar como concluido", surface2, white)
            done.setOnClickListener { saveRunCompletion(workout, true) }
            screen.addView(buttonParams(done))
        }
        return screen
    }

    private fun runningStructuredStagesPanel(workout: RunningWorkout): View {
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("ESTRUTURA DO TREINO", green, 12f, true))

        val hardIndices = workout.stages.indices.filter { index ->
            val title = workout.stages[index].title
            title.startsWith("Tiro", true) ||
                title.startsWith("Aceleracao", true) ||
                title.startsWith("Bloco", true)
        }
        val canGroup = hardIndices.size >= 2 &&
            hardIndices.map { workout.stages[it].distanceKm }.distinct().size == 1 &&
            hardIndices.map { workout.stages[it].speedKmh }.distinct().size == 1
        if (!canGroup) {
            workout.stages.forEachIndexed { index, stage ->
                box.addView(runningStagePresentationRow((index + 1).toString(), stage.title, stage, stage.note))
            }
            return box
        }

        val firstHard = hardIndices.first()
        val lastHard = hardIndices.last()
        workout.stages.take(firstHard).forEachIndexed { index, stage ->
            box.addView(runningStagePresentationRow((index + 1).toString(), stage.title, stage, stage.note))
        }

        val hard = workout.stages[firstHard]
        val recoveries = workout.stages.subList(firstHard, lastHard + 1)
            .filter { it.title.startsWith("Recuperacao", true) }
        val intervalNote = buildString {
            append(formatKm(hard.distanceKm))
            append(" | ")
            append(formatSpeed(hard.speedKmh))
            append(" | ")
            append(formatPaceForSpeed(hard.speedKmh))
            if (recoveries.isNotEmpty()) {
                val recovery = recoveries.first()
                append("\nRecuperacao entre repeticoes: ")
                append(formatKm(recovery.distanceKm))
                append(" a ")
                append(formatSpeed(recovery.speedKmh))
                append(" | ")
                append(recoveries.size)
                append(if (recoveries.size == 1) " intervalo" else " intervalos")
            }
        }
        box.addView(runningStagePresentationRow(
            "x" + hardIndices.size,
            if (hard.title.startsWith("Aceleracao", true)) "Bloco de aceleracoes" else "Bloco intervalado",
            hard,
            intervalNote,
            showStageMetrics = false,
        ))

        workout.stages.drop(lastHard + 1)
            .filterNot { it.title.startsWith("Recuperacao", true) }
            .forEachIndexed { index, stage ->
                box.addView(runningStagePresentationRow((firstHard + index + 2).toString(), stage.title, stage, stage.note))
            }

        val allStages = actionButton("Ver todas as " + workout.stages.size + " etapas", surface3, Mo2Colors.Running)
        allStages.setOnClickListener { showAllRunningStagesDialog(workout) }
        box.addView(buttonParams(allStages))
        return box
    }

    private fun runningStagePresentationRow(
        marker: String,
        title: String,
        stage: RunningStage,
        detail: String,
        showStageMetrics: Boolean = true,
    ): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.TOP
        row.setPadding(0, dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Sm))
        val markerView = label(marker, Mo2Colors.Running, 12f, true)
        markerView.gravity = Gravity.CENTER
        markerView.background = rounded(surface, dp(Mo2Radius.Pill), Mo2Colors.Running)
        row.addView(markerView, LinearLayout.LayoutParams(dp(34), dp(34)))
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(Mo2Spacing.Md), 0, 0, 0)
        content.addView(label(title, white, 15f, true))
        if (showStageMetrics) {
            content.addView(label(
                formatKm(stage.distanceKm) + " | " + formatSpeed(stage.speedKmh) + " | " + formatPaceForSpeed(stage.speedKmh),
                muted,
                12f,
                false,
            ))
        }
        content.addView(label(detail, muted, 12f, false))
        row.addView(content, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        return row
    }

    private fun showAllRunningStagesDialog(workout: RunningWorkout) {
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Md))
        content.addView(label("TODAS AS ETAPAS", Mo2Colors.Running, 12f, true))
        content.addView(label(workout.title, white, 22f, true))
        workout.stages.forEachIndexed { index, stage ->
            content.addView(runningStagePresentationRow((index + 1).toString(), stage.title, stage, stage.note))
        }
        val scroll = ScrollView(this)
        scroll.addView(content)
        val dialog = AlertDialog.Builder(this)
            .setView(scroll)
            .setPositiveButton("Fechar", null)
            .create()
        dialog.setOnShowListener { styleHistoryDialog(dialog, content) }
        dialog.show()
    }

    private fun showRunningWorkoutMenu(anchor: View, workout: RunningWorkout) {
        val menu = PopupMenu(this, anchor)
        menu.menu.add("Reagendar")
        if (scheduledDayFor(workout) != dayKey()) menu.menu.add("Mover para hoje")
        menu.menu.add("Editar planejamento")
        menu.setOnMenuItemClickListener { item ->
            when (item.title.toString()) {
                "Reagendar" -> showRescheduleRunningWorkoutDialog(workout)
                "Mover para hoje" -> rescheduleRunningWorkout(workout, dayKey())
                else -> switchTab("plan_editor")
            }
            true
        }
        menu.show()
    }

    private fun runningSettingsScreen(): View {
        val screen = LinearLayout(this)
        screen.orientation = LinearLayout.VERTICAL
        screen.addView(runningSubpageHeader("Ajustes da corrida", "Meta, ritmo e comandos de voz") {
            prefs.edit().putBoolean("running_settings_open", false).apply()
            requestedSection = ""
            render()
        })
        val forecast = runningRaceForecastPanel()
        screen.addView(forecast)
        if (requestedSection == "forecast") pageScrollTarget = forecast
        val coach = runningSmartCoachPanel()
        screen.addView(coach)
        if (requestedSection == "coach") pageScrollTarget = coach
        val voice = runningVoiceSettingsPanel()
        screen.addView(voice)
        if (requestedSection == "voice") pageScrollTarget = voice
        val history = actionButton("Abrir historico de corridas", surface2, white)
        history.setOnClickListener { switchTab("history") }
        screen.addView(buttonParams(history))
        return screen
    }

    private fun runningSubpageHeader(title: String, subtitle: String, onBack: () -> Unit): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(Mo2Spacing.Sm), 0, dp(Mo2Spacing.Lg))
        val back = workoutIconButton(Mo2ActionIcon.Back, white, surface2, "Voltar para Corrida")
        back.setOnClickListener { onBack() }
        row.addView(back, LinearLayout.LayoutParams(dp(48), dp(48)))
        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        text.setPadding(dp(Mo2Spacing.Md), 0, 0, 0)
        text.addView(label(title, white, 23f, true))
        text.addView(label(subtitle, muted, 12f, false))
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        return row
    }

    private fun openRunningWorkoutDetail(workout: RunningWorkout) {
        selectedRunId = workout.id
        prefs.edit()
            .putString("selected_run_id", workout.id)
            .putBoolean("running_detail_open", true)
            .putBoolean("running_full_plan_open", false)
            .putBoolean("running_settings_open", false)
            .apply()
        render()
    }

    private fun runningWeekdayShort(workout: RunningWorkout): String {
        return workout.dayName.take(3).uppercase(Locale("pt", "BR"))
    }

    private fun runningScheduledDayNumber(workout: RunningWorkout): String {
        return scheduledDayFor(workout).takeLast(2).trimStart('0').ifBlank { scheduledDayFor(workout).takeLast(2) }
    }

    private fun runningWorkoutShortLabel(workout: RunningWorkout): String {
        return when {
            workout.isRace -> "Prova"
            workout.title.contains("interval", true) || workout.title.contains("afiamento", true) ->
                workout.stages.firstOrNull { it.title.startsWith("Tiro", true) }?.let { String.format(Locale("pt", "BR"), "%.0f m", it.distanceKm * 1000.0) } ?: "Tiros"
            workout.title.contains("ritmo", true) -> "Ritmo"
            workout.title.contains("longo", true) -> "Longo"
            workout.title.contains("leve", true) || workout.title.contains("soltura", true) -> "Leve"
            else -> "Corrida"
        }
    }

    private fun runningWorkoutEffortLabel(workout: RunningWorkout): String {
        return when {
            workout.isRace -> "Prova"
            workout.stages.count { it.title.startsWith("Tiro", true) || it.title.startsWith("Aceleracao", true) } >= 2 -> "Qualidade"
            workout.title.contains("ritmo", true) -> "Ritmo"
            else -> "Leve"
        }
    }

    private fun runningWeekWorkoutItem(workout: RunningWorkout, expanded: Boolean): View {
        val completed = isRunWorkoutCompleted(workout)
        val active = activeRunningWorkout()?.id == workout.id
        val scheduledDay = scheduledDayFor(workout)
        val overdue = !completed && scheduledDay < dayKey()
        val item = card(if (expanded) surface3 else surface)
        item.orientation = LinearLayout.VERTICAL
        item.setOnClickListener {
            selectedRunId = workout.id
            prefs.edit().putString("selected_run_id", workout.id).apply()
            render()
        }

        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        top.addView(runningWorkoutCheck(completed, active), LinearLayout.LayoutParams(dp(48), dp(48)))
        val titleBox = LinearLayout(this)
        titleBox.orientation = LinearLayout.VERTICAL
        titleBox.addView(label(workout.dayName + " | " + workout.title, if (completed) green else white, 17f, true))
        titleBox.addView(label(formatKm(totalRunDistance(workout)) + " | " + formatDuration(estimatedWorkoutSeconds(workout)) + " | " + runningStageSummary(workout), muted, 13f, false))
        titleBox.addView(label("Agendado: " + formatDayForDisplay(scheduledDay) + if (overdue) " | atrasado" else "", if (overdue) amber else muted, 12f, overdue))
        top.addView(titleBox, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(Mo2Components.badge(
            this,
            if (workout.isRace) "PROVA" else if (completed) "Feito" else if (active) "Rodando" else if (expanded) "Aberto" else "Pendente",
            workout.isRace || completed || active,
        ))
        item.addView(top)

        if (expanded) {
            item.addView(label(workout.focus, Mo2Colors.Running, 14f, true))
            item.addView(label(workout.description, white, 14f, false))
            workout.stages.forEachIndexed { index, stage ->
                val stageRow = LinearLayout(this)
                stageRow.orientation = LinearLayout.VERTICAL
                stageRow.setPadding(dp(12), dp(10), dp(12), dp(10))
                stageRow.background = rounded(surface2, dp(Mo2Radius.Md), border)
                stageRow.addView(label("ETAPA " + (index + 1) + " | " + stage.title, white, 13f, true))
                stageRow.addView(label(
                    formatKm(stage.distanceKm) + " | " + formatSpeed(stage.speedKmh) + " | " +
                        formatPaceForSpeed(stage.speedKmh) + " | " + stage.note,
                    muted,
                    12f,
                    false,
                ))
                stageRow.addView(label(
                    "Proxima: " + (workout.stages.getOrNull(index + 1)?.let(::stageCue) ?: "fim do treino"),
                    muted,
                    11f,
                    false,
                ))
                val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                params.setMargins(0, dp(8), 0, 0)
                item.addView(stageRow, params)
            }

            val scheduleRow = LinearLayout(this)
            scheduleRow.orientation = LinearLayout.HORIZONTAL
            val reschedule = actionButton("Reagendar", surface2, Mo2Colors.Running)
            reschedule.setOnClickListener { showRescheduleRunningWorkoutDialog(workout) }
            scheduleRow.addView(reschedule, LinearLayout.LayoutParams(0, dp(56), 1f))
            val recover = actionButton(if (scheduledDay == dayKey()) "Agendado hoje" else "Recuperar hoje", surface2, if (overdue) amber else white)
            recover.isEnabled = !completed && scheduledDay != dayKey()
            recover.alpha = if (recover.isEnabled) 1f else 0.55f
            recover.setOnClickListener { rescheduleRunningWorkout(workout, dayKey()) }
            scheduleRow.addView(recover, LinearLayout.LayoutParams(0, dp(56), 1f))
            item.addView(spacedRow(scheduleRow))

            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            val start = actionButton(if (active) "Em andamento" else "Iniciar", green, onGreen)
            start.isEnabled = !completed
            start.alpha = if (completed) 0.45f else 1f
            start.setOnClickListener { if (!completed) startRunningWorkout(workout) }
            row.addView(start, LinearLayout.LayoutParams(0, dp(56), 1f))

            val done = actionButton(if (completed) "Concluido" else "Marcar concluido", surface2, if (completed) green else white)
            done.isEnabled = !completed
            done.alpha = if (completed) 0.65f else 1f
            done.setOnClickListener { if (!completed) saveRunCompletion(workout, true) }
            row.addView(done, LinearLayout.LayoutParams(0, dp(56), 1f))
            item.addView(spacedRow(row))
        }
        return item
    }

    private fun showRescheduleRunningWorkoutDialog(workout: RunningWorkout) {
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Sm))
        content.addView(label("REAGENDAR CORRIDA", Mo2Colors.Running, 13f, true))
        content.addView(label("Escolha uma nova data", white, 23f, true))
        content.addView(label(workout.title, muted, 14f, false))

        val selected = Calendar.getInstance()
        runCatching {
            selected.time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(scheduledDayFor(workout)) ?: Date()
        }
        val picker = DatePicker(this)
        picker.calendarViewShown = true
        picker.spinnersShown = false
        picker.init(
            selected.get(Calendar.YEAR),
            selected.get(Calendar.MONTH),
            selected.get(Calendar.DAY_OF_MONTH),
            null,
        )
        val pickerParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        pickerParams.setMargins(0, dp(Mo2Spacing.Md), 0, 0)
        content.addView(picker, pickerParams)

        val dialog = AlertDialog.Builder(this)
            .setView(content)
            .setNegativeButton("Cancelar", null)
            .setNeutralButton("Data original", null)
            .setPositiveButton("Salvar nova data", null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(green)
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(Mo2Colors.Running)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val chosen = Calendar.getInstance()
                chosen.set(picker.year, picker.month, picker.dayOfMonth)
                val value = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(chosen.time)
                rescheduleRunningWorkout(workout, value)
                dialog.dismiss()
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                clearRunningWorkoutSchedule(workout)
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun rescheduleRunningWorkout(workout: RunningWorkout, day: String) {
        val overrides = safeObject("running_schedule_overrides")
        overrides.put(workout.id, day)
        selectedRunId = workout.id
        prefs.edit()
            .putString("running_schedule_overrides", overrides.toString())
            .putString("selected_run_id", workout.id)
            .apply()
        Toast.makeText(this, "Corrida reagendada para " + formatDayForDisplay(day) + ".", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun clearRunningWorkoutSchedule(workout: RunningWorkout) {
        val overrides = safeObject("running_schedule_overrides")
        overrides.remove(workout.id)
        prefs.edit().putString("running_schedule_overrides", overrides.toString()).apply()
        Toast.makeText(this, "Data original do plano restaurada.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun runningWorkoutCheck(completed: Boolean, active: Boolean): CheckBox {
        val check = CheckBox(this)
        check.isChecked = completed
        check.isEnabled = false
        check.alpha = if (completed || active) 1f else 0.72f
        check.contentDescription = if (completed) "Treino de corrida concluido" else "Treino de corrida pendente"
        check.buttonTintList = ColorStateList(
            arrayOf(
                intArrayOf(-android.R.attr.state_enabled, android.R.attr.state_checked),
                intArrayOf(-android.R.attr.state_enabled),
                intArrayOf(),
            ),
            intArrayOf(green, if (active) Mo2Colors.Running else border, border),
        )
        return check
    }

    private fun runningStageSummary(workout: RunningWorkout): String {
        val hardStages = workout.stages.count { stage ->
            stage.title.contains("Tiro", true) || stage.title.contains("Ritmo", true)
        }
        return workout.stages.size.toString() + " etapas" + if (hardStages > 0) " | " + hardStages + " fortes" else ""
    }

    private fun runningFullPlanButton(): View {
        val button = actionButton("Planejamento completo", surface2, green)
        button.setOnClickListener {
            prefs.edit().putBoolean("running_full_plan_open", true).apply()
            render()
        }
        return buttonParams(button)
    }

    private fun runningFullPlanPanel(): View {
        val screen = LinearLayout(this)
        screen.orientation = LinearLayout.VERTICAL
        screen.addView(runningSubpageHeader(
            "Planejamento",
            runningPlanWeekCount().toString() + " semanas + prova de " + goalDistanceLabel(),
        ) {
            prefs.edit().putBoolean("running_full_plan_open", false).apply()
            render()
        })

        val summary = card(surface3)
        summary.orientation = LinearLayout.HORIZONTAL
        summary.gravity = Gravity.CENTER_VERTICAL
        val summaryText = LinearLayout(this)
        summaryText.orientation = LinearLayout.VERTICAL
        summaryText.addView(label(formatDayForDisplay(goalStartDay()) + " - " + goalRaceShortLabel(), white, 17f, true))
        summaryText.addView(label(runningPlan.size.toString() + " sessoes planejadas", muted, 12f, false))
        summary.addView(summaryText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        summary.addView(Mo2Components.badge(this, goalDistanceLabel(), true))
        screen.addView(summary)

        val expandedWeek = prefs.getInt("running_plan_expanded_week", currentRunningPlanWeek())
        runningPlan.groupBy { it.week }.forEach { entry ->
            val week = entry.key
            val weekWorkouts = entry.value.filterNot { it.isRace }
            val expanded = week == expandedWeek
            val weekCard = card(surface3)
            weekCard.orientation = LinearLayout.VERTICAL
            val header = LinearLayout(this)
            header.orientation = LinearLayout.HORIZONTAL
            header.gravity = Gravity.CENTER_VERTICAL
            val headerText = LinearLayout(this)
            headerText.orientation = LinearLayout.VERTICAL
            headerText.addView(label("Semana $week", white, 16f, true))
            val firstDay = weekWorkouts.minOfOrNull { scheduledDayFor(it) }.orEmpty()
            val lastDay = weekWorkouts.maxOfOrNull { scheduledDayFor(it) }.orEmpty()
            headerText.addView(label(
                formatDayForDisplay(firstDay) + " a " + formatDayForDisplay(lastDay) + " | " + weekWorkouts.size + " treinos",
                muted,
                11f,
                false,
            ))
            header.addView(headerText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            header.addView(label(if (expanded) "−" else "+", Mo2Colors.Running, 22f, true))
            header.setOnClickListener {
                prefs.edit().putInt("running_plan_expanded_week", if (expanded) 0 else week).apply()
                render()
            }
            weekCard.addView(header)
            if (expanded) {
                weekWorkouts.forEach { workout ->
                    weekCard.addView(runningPlanWorkoutRow(workout))
                }
            }
            screen.addView(weekCard)
        }

        val race = runningPlan.firstOrNull { it.isRace }
        if (race != null) {
            val raceCard = card(surface3)
            raceCard.orientation = LinearLayout.HORIZONTAL
            raceCard.gravity = Gravity.CENTER_VERTICAL
            raceCard.background = rounded(surface3, dp(Mo2Radius.Lg), green)
            val raceText = LinearLayout(this)
            raceText.orientation = LinearLayout.VERTICAL
            raceText.addView(label(weekdayNameForDay(goalRaceDay()) + " | " + goalRaceShortLabel(), green, 11f, true))
            raceText.addView(label("PROVA " + goalDistanceLabel(), white, 19f, true))
            raceText.addView(label("Meta " + formatDuration(goalTargetSeconds()), muted, 12f, false))
            raceCard.addView(raceText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            raceCard.addView(Mo2Components.badge(this, "PROVA", true))
            raceCard.setOnClickListener { openRunningWorkoutDetail(race) }
            screen.addView(raceCard)
        }

        val edit = actionButton("Editar planejamento", surface2, white)
        edit.setOnClickListener { switchTab("plan_editor") }
        screen.addView(buttonParams(edit))
        return screen
    }

    private fun runningPlanWorkoutRow(workout: RunningWorkout): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Sm))
        val date = LinearLayout(this)
        date.orientation = LinearLayout.VERTICAL
        date.gravity = Gravity.CENTER
        date.background = rounded(surface, dp(Mo2Radius.Md))
        date.addView(label(runningScheduledDayNumber(workout), Mo2Colors.Running, 16f, true).apply { gravity = Gravity.CENTER })
        date.addView(label(scheduledDayFor(workout).substring(5, 7), muted, 9f, true).apply { gravity = Gravity.CENTER })
        row.addView(date, LinearLayout.LayoutParams(dp(44), dp(50)))
        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        text.setPadding(dp(Mo2Spacing.Md), 0, 0, 0)
        text.addView(label(workout.title, if (isRunWorkoutCompleted(workout)) green else white, 14f, true))
        text.addView(label(
            formatKm(totalRunDistance(workout)) + " | " + formatDuration(estimatedWorkoutSeconds(workout)),
            muted,
            11f,
            false,
        ))
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(Mo2ActionIconView(this, Mo2ActionIcon.ChevronRight, Mo2Colors.Running), LinearLayout.LayoutParams(dp(22), dp(22)))
        row.setOnClickListener { openRunningWorkoutDetail(workout) }
        return row
    }

    private fun runningHistoryPanel(): View {
        val history = card()
        history.orientation = LinearLayout.VERTICAL
        history.addView(label("CORRIDAS RECENTES", green, 13f, true))
        val runs = runLogs()
        if (runs.length() == 0) history.addView(label("Nenhuma corrida salva ainda.", muted, 15f, false))
        for (i in runs.length() - 1 downTo max(0, runs.length() - 6)) {
            val item = runs.getJSONObject(i)
            val title = item.optString("workout_title", "Corrida")
            val source = if (item.optBoolean("manual", false)) "manual" else "app"
            history.addView(label(item.optString("day") + " " + item.optString("time") + " | " + title + " | " + item.optDouble("distance") + " km | " + item.optString("duration") + " | " + source, white, 14f, false))
        }
        return history
    }

    private fun activeRunPanel(workout: RunningWorkout): View {
        val screen = LinearLayout(this)
        screen.orientation = LinearLayout.VERTICAL

        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        header.setPadding(0, dp(Mo2Spacing.Sm), 0, dp(Mo2Spacing.Md))
        val headerText = LinearLayout(this)
        headerText.orientation = LinearLayout.VERTICAL
        runningSessionTitleText = label(workout.title, white, 23f, true)
        runningSessionSubtitleText = label("", Mo2Colors.Running, 12f, true)
        headerText.addView(runningSessionTitleText)
        headerText.addView(runningSessionSubtitleText)
        header.addView(headerText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val voice = actionButton("Voz", surface2, if (isRunningVoiceEnabled()) Mo2Colors.Running else muted)
        voice.textSize = 12f
        voice.setOnClickListener { showActiveRunVoiceMenu(voice, workout) }
        header.addView(voice, LinearLayout.LayoutParams(dp(56), dp(42)))
        screen.addView(header)

        val countdownGroup = LinearLayout(this)
        countdownGroup.orientation = LinearLayout.VERTICAL
        val countdownCard = card(surface2)
        countdownCard.orientation = LinearLayout.VERTICAL
        countdownCard.gravity = Gravity.CENTER
        countdownCard.setPadding(dp(18), dp(36), dp(18), dp(36))
        countdownCard.addView(label("INICIANDO EM", muted, 13f, true))
        runningCountdownText = label("", green, 92f, true)
        runningCountdownText?.gravity = Gravity.CENTER
        countdownCard.addView(runningCountdownText)
        runningCountdownCueText = label("", muted, 14f, false)
        runningCountdownCueText?.gravity = Gravity.CENTER
        countdownCard.addView(runningCountdownCueText)
        countdownGroup.addView(countdownCard)

        val tips = card(surface3)
        tips.orientation = LinearLayout.VERTICAL
        tips.addView(label("DICAS ANTES DE INICIAR", muted, 12f, true))
        tips.addView(label("- Ajuste a esteira na velocidade inicial", white, 14f, false))
        tips.addView(label("- Confira velocidade, timer e inclinacao", white, 14f, false))
        countdownGroup.addView(tips)

        val cancel = actionButton("Cancelar treino", bg, white)
        cancel.setOnClickListener { showCancelRunningWorkoutDialog() }
        countdownGroup.addView(buttonParams(cancel))
        runningCountdownPanel = countdownGroup
        screen.addView(countdownGroup)

        val activeContent = LinearLayout(this)
        activeContent.orientation = LinearLayout.VERTICAL

        runningStageText = label("", Mo2Colors.Running, 15f, true)
        activeContent.addView(runningStageText)

        val timeCard = card(surface2)
        timeCard.orientation = LinearLayout.VERTICAL
        timeCard.gravity = Gravity.CENTER
        timeCard.addView(label("TEMPO RESTANTE DA ETAPA", muted, 11f, true).apply { gravity = Gravity.CENTER })
        runningRemainingText = label("", white, 58f, true)
        runningRemainingText?.gravity = Gravity.CENTER
        timeCard.addView(runningRemainingText)
        runningStageProgressText = label("", muted, 13f, false)
        runningStageProgressText?.gravity = Gravity.CENTER
        timeCard.addView(runningStageProgressText)
        runningStageProgressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        runningStageProgressBar?.max = 100
        runningStageProgressBar?.progressTintList = ColorStateList.valueOf(Mo2Colors.Running)
        runningStageProgressBar?.progressBackgroundTintList = ColorStateList.valueOf(surface)
        val stageProgressParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8))
        stageProgressParams.setMargins(0, dp(Mo2Spacing.Md), 0, 0)
        timeCard.addView(runningStageProgressBar, stageProgressParams)
        activeContent.addView(timeCard)

        val guidance = LinearLayout(this)
        guidance.orientation = LinearLayout.HORIZONTAL
        val targetCard = card(surface3)
        targetCard.orientation = LinearLayout.VERTICAL
        targetCard.addView(label("ALVO ATUAL", muted, 10f, true))
        runningTargetText = label("", Mo2Colors.Running, 16f, true)
        targetCard.addView(runningTargetText)
        guidance.addView(targetCard, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val nextCard = card(surface3)
        nextCard.orientation = LinearLayout.VERTICAL
        nextCard.addView(label("PROXIMA", muted, 10f, true))
        runningNextText = label("", white, 14f, true)
        runningNextText?.maxLines = 2
        runningNextText?.ellipsize = TextUtils.TruncateAt.END
        nextCard.addView(runningNextText)
        guidance.addView(nextCard, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        activeContent.addView(spacedRow(guidance))

        val speedCard = card(surface2)
        speedCard.orientation = LinearLayout.VERTICAL
        val speedHeader = LinearLayout(this)
        speedHeader.orientation = LinearLayout.HORIZONTAL
        speedHeader.gravity = Gravity.CENTER_VERTICAL
        speedHeader.addView(label("VELOCIDADE DA ESTEIRA", muted, 11f, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        speedHeader.addView(label("ajuste instantaneo", white, 12f, true))
        speedCard.addView(speedHeader)
        val speedRow = LinearLayout(this)
        speedRow.orientation = LinearLayout.HORIZONTAL
        speedRow.gravity = Gravity.CENTER_VERTICAL
        speedRow.setPadding(0, dp(Mo2Spacing.Md), 0, 0)

        val minusOne = runningSpeedAdjustmentButton("-1,0", -1.0, true)
        speedRow.addView(minusOne, LinearLayout.LayoutParams(dp(54), dp(56)))
        val minusFine = runningSpeedAdjustmentButton("-0,1", -0.1, false)
        speedRow.addView(minusFine, LinearLayout.LayoutParams(dp(44), dp(48)).apply { setMargins(dp(6), 0, 0, 0) })

        val speedValue = LinearLayout(this)
        speedValue.orientation = LinearLayout.VERTICAL
        speedValue.gravity = Gravity.CENTER
        runningSpeedText = label("", white, 30f, true)
        runningSpeedText?.gravity = Gravity.CENTER
        speedValue.addView(runningSpeedText)
        val unit = label("km/h", muted, 12f, false)
        unit.gravity = Gravity.CENTER
        speedValue.addView(unit)
        speedRow.addView(speedValue, LinearLayout.LayoutParams(0, dp(62), 1f))

        val plusFine = runningSpeedAdjustmentButton("+0,1", 0.1, false)
        speedRow.addView(plusFine, LinearLayout.LayoutParams(dp(44), dp(48)))
        val plusOne = runningSpeedAdjustmentButton("+1,0", 1.0, true)
        speedRow.addView(plusOne, LinearLayout.LayoutParams(dp(54), dp(56)).apply { setMargins(dp(6), 0, 0, 0) })
        speedCard.addView(speedRow)
        activeContent.addView(speedCard)

        val progressCard = card(surface3)
        progressCard.orientation = LinearLayout.HORIZONTAL
        progressCard.gravity = Gravity.CENTER_VERTICAL
        val progressText = LinearLayout(this)
        progressText.orientation = LinearLayout.VERTICAL
        progressText.addView(label("PROGRESSO", Mo2Colors.Running, 11f, true))
        runningDistanceText = label("", white, 15f, true)
        progressText.addView(runningDistanceText)
        runningElapsedText = label("", muted, 11f, false)
        progressText.addView(runningElapsedText)
        progressCard.addView(progressText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        runningPaceText = label("", Mo2Colors.Running, 18f, true)
        progressCard.addView(runningPaceText)
        activeContent.addView(progressCard)

        runningTreadmillText = label("", green, 11f, true)
        runningTreadmillText?.gravity = Gravity.CENTER
        val statusParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        statusParams.setMargins(0, dp(Mo2Spacing.Sm), 0, 0)
        activeContent.addView(runningTreadmillText, statusParams)

        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        val pause = actionButton("Pausar", bg, white)
        pause.setOnClickListener { toggleActiveRunPause() }
        runningPauseButton = pause
        actions.addView(pause, LinearLayout.LayoutParams(0, dp(56), 1f))
        val finishStage = actionButton("Finalizar etapa", green, onGreen)
        finishStage.setOnClickListener { finishCurrentRunStage() }
        actions.addView(finishStage, LinearLayout.LayoutParams(0, dp(56), 1f))
        activeContent.addView(spacedRow(actions))

        val finishWorkout = actionButton("Encerrar treino", bg, danger)
        finishWorkout.setOnClickListener { showEndRunningWorkoutDialog(workout) }
        val finishParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42))
        finishParams.setMargins(0, dp(4), 0, 0)
        activeContent.addView(finishWorkout, finishParams)

        runningActiveContent = activeContent
        screen.addView(activeContent)

        refreshRunningSessionViews()
        runningSessionHandler.post(runningSessionRunnable)
        return screen
    }

    private fun runningSpeedAdjustmentButton(text: String, delta: Double, quick: Boolean): Button {
        val button = actionButton(text, if (quick) surface else surface3, if (quick) Mo2Colors.Running else white)
        button.textSize = 12f
        button.setPadding(dp(2), 0, dp(2), 0)
        val direction = if (delta < 0) "Diminuir" else "Aumentar"
        button.contentDescription = "$direction velocidade em " +
            String.format(Locale("pt", "BR"), "%.1f quilometro por hora", kotlin.math.abs(delta))
        button.setOnClickListener { adjustActiveRunSpeed(delta) }
        return button
    }

    private fun showActiveRunVoiceMenu(anchor: View, workout: RunningWorkout) {
        val menu = PopupMenu(this, anchor)
        menu.menu.add(if (isRunningVoiceEnabled()) "Desativar voz" else "Ativar voz")
        menu.menu.add("Repetir instrucao")
        menu.setOnMenuItemClickListener { item ->
            if (item.title.toString() == "Repetir instrucao") {
                repeatCurrentRunCue(workout)
            } else {
                val enabled = !isRunningVoiceEnabled()
                prefs.edit().putBoolean("running_voice_enabled", enabled).apply()
                if (!enabled) voiceCoach?.stop()
                render()
            }
            true
        }
        menu.show()
    }

    private fun activeRunVoiceControls(workout: RunningWorkout): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val enabled = runningVoiceCheckBox("Voz", isRunningVoiceEnabled()) { checked ->
            prefs.edit().putBoolean("running_voice_enabled", checked).apply()
            if (!checked) voiceCoach?.stop()
        }
        row.addView(enabled, LinearLayout.LayoutParams(0, dp(56), 1f))
        val repeat = actionButton("Repetir instrucao", surface2, Mo2Colors.Running)
        repeat.textSize = 14f
        repeat.isSingleLine = true
        repeat.setPadding(dp(4), 0, dp(4), 0)
        repeat.setOnClickListener { repeatCurrentRunCue(workout) }
        row.addView(repeat, LinearLayout.LayoutParams(0, dp(56), 1f))
        return spacedRow(row)
    }

    private fun refreshRunningSessionViews() {
        val workout = activeRunningWorkout() ?: return
        val countdown = activeRunCountdownSeconds()
        if (countdown > 0L) {
            runningCountdownPanel?.visibility = View.VISIBLE
            runningActiveContent?.visibility = View.GONE
            runningSessionTitleText?.text = "Preparar corrida"
            runningSessionSubtitleText?.text = workout.title
            runningCountdownText?.text = countdown.toString()
            runningCountdownCueText?.text = "Primeira etapa: " + stageCue(workout.stages.firstOrNull())
            return
        }

        val stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        val stage = workout.stages[stageIndex]
        val remainingKm = activeRunStageRemainingKm(workout)
        val completedKm = (stage.distanceKm - remainingKm).coerceIn(0.0, stage.distanceKm)
        val stagePercent = if (stage.distanceKm <= 0.0) 0 else ((completedKm / stage.distanceKm) * 100.0).roundToInt().coerceIn(0, 100)
        val speed = currentActiveRunSpeed(workout)
        val remainingSeconds = if (speed <= 0.0) 0L else ((remainingKm / speed) * 3600.0).roundToInt().toLong()
        val paused = isActiveRunPaused()

        runningCountdownPanel?.visibility = View.GONE
        runningActiveContent?.visibility = View.VISIBLE
        runningSessionTitleText?.text = workout.title
        runningSessionSubtitleText?.text = "Etapa " + (stageIndex + 1) + " de " + workout.stages.size +
            (if (workout.isRace) " | Prova" else " | Esteira")
        runningStageText?.text = (if (paused) "PAUSADO | " else "ETAPA ATUAL | ") + stage.title
        runningStageProgressText?.text = formatKm(remainingKm) + " restantes | pace " + formatPaceForSpeed(speed)
        runningStageProgressBar?.progress = stagePercent
        runningRemainingText?.text = formatDuration(remainingSeconds)
        runningDistanceText?.text = formatKm(completedKm) + " de " + formatKm(stage.distanceKm)
        runningPaceText?.text = "$stagePercent%"
        runningTargetText?.text = formatSpeed(stage.speedKmh) + "\n" + formatPaceForSpeed(stage.speedKmh)
        runningElapsedText?.text = "Tempo de treino " + formatDuration(activeRunElapsedSeconds())
        runningSpeedText?.text = String.format(Locale("pt", "BR"), "%.1f", speed)
        runningTreadmillText?.text = if (paused) {
            "Sessao pausada | distancia congelada"
        } else if (workout.isRace) {
            "Tela ativa | voz " + if (isRunningVoiceEnabled()) "ligada" else "desligada"
        } else {
            "Tela ativa | voz " + if (isRunningVoiceEnabled()) "ligada" else "desligada"
        }
        runningPauseButton?.text = if (paused) "Continuar" else "Pausar"
        runningPauseButton?.setTextColor(if (paused) onGreen else white)
        runningPauseButton?.background = Mo2Drawables.pressed(
            this,
            if (paused) green else bg,
            surface2,
            Mo2Radius.Md,
            if (paused) green else border,
        )
        runningNextText?.text = if (stageIndex < workout.stages.lastIndex) {
            workout.stages[stageIndex + 1].title + "\n" + formatSpeed(workout.stages[stageIndex + 1].speedKmh)
        } else {
            "Ultima etapa do treino."
        }
        if (!paused) announceRunTransitionIfNeeded(workout, stageIndex, remainingSeconds)
    }

    private fun renderPlanEditor(root: LinearLayout) {
        root.addView(planEditorModeSelector())
        when (prefs.getString("plan_editor_mode", "overview")) {
            "strength" -> renderPlanStrengthRedesign(root)
            "running" -> renderPlanRunningRedesign(root)
            else -> renderPlanOverviewRedesign(root)
        }
    }

    @Deprecated("Use Activity Result APIs when this screen is migrated to a component Activity")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != BACKUP_FILE_REQUEST_CODE || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        importBackupFile(uri)
    }

    private fun planEditorModeSelector(): View {
        val selected = prefs.getString("plan_editor_mode", "overview") ?: "overview"
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.setPadding(dp(Mo2Spacing.Xs), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Xs))
        row.background = rounded(surface, dp(Mo2Radius.Md), border)
        listOf(
            "overview" to "Visao geral",
            "strength" to "Musculacao",
            "running" to "Corrida",
        ).forEachIndexed { index, item ->
            val active = selected == item.first
            val tab = label(item.second, if (active) white else muted, 14f, true)
            tab.gravity = Gravity.CENTER
            tab.background = rounded(
                if (active) Mo2Colors.PrimarySoft else android.graphics.Color.TRANSPARENT,
                dp(Mo2Radius.Sm),
                if (active) green else null,
            )
            tab.isClickable = true
            tab.isFocusable = true
            tab.contentDescription = item.second + if (active) ", selecionado" else ""
            tab.setOnClickListener {
                if (!active) {
                    prefs.edit().putString("plan_editor_mode", item.first).apply()
                    render()
                }
            }
            row.addView(tab, LinearLayout.LayoutParams(0, dp(56), 1f).apply {
                marginStart = if (index == 0) 0 else dp(Mo2Spacing.Xs)
            })
        }
        return row
    }

    private fun renderPlanOverviewRedesign(root: LinearLayout) {
        root.addView(planCycleOverviewCard())
        root.addView(planWeekOverviewCard())
        root.addView(planPresetCompactCard())
    }

    private fun planCycleOverviewCard(): View {
        val activePreset = prefs.getString("active_plan_preset", "") == Mo2FiveKmPlan.PresetId
        val custom = prefs.contains("custom_workout_plans") || prefs.contains("custom_running_plan")
        val elapsed = signedDaysBetween(goalStartDay(), dayKey())?.coerceAtLeast(0L) ?: 0L
        val duration = signedDaysBetween(goalStartDay(), goalRaceDay())?.coerceAtLeast(1L) ?: 1L
        val progress = ((elapsed.toDouble() / duration.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        val remaining = goalDaysUntilRace()?.coerceAtLeast(0L)

        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        val title = LinearLayout(this)
        title.orientation = LinearLayout.VERTICAL
        title.addView(label("CICLO ATUAL", Mo2Colors.Running, 12f, true))
        title.addView(label(
            if (activePreset) goalDistanceLabel() + " | " + goalRaceLongLabel() else if (custom) "Plano personalizado" else "Plano padrao",
            white,
            23f,
            true,
        ))
        title.addView(label("Semana " + currentRunningPlanWeek() + " de " + runningPlanWeekCount(), muted, 13f, false))
        header.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(statusChip(if (custom) "Personalizado" else "Ativo"))
        box.addView(header)

        val progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        progressBar.max = 100
        progressBar.progress = progress
        progressBar.progressTintList = ColorStateList.valueOf(green)
        progressBar.progressBackgroundTintList = ColorStateList.valueOf(border)
        box.addView(progressBar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(7),
        ).apply {
            topMargin = dp(Mo2Spacing.Lg)
        })
        val dates = LinearLayout(this)
        dates.orientation = LinearLayout.HORIZONTAL
        dates.addView(label(formatDayForDisplay(goalStartDay()), muted, 10f, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val end = label(goalRaceShortLabel(), muted, 10f, true)
        end.gravity = Gravity.END
        dates.addView(end, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(dates)

        val metrics = LinearLayout(this)
        metrics.orientation = LinearLayout.HORIZONTAL
        metrics.addView(planOverviewMetric(plans.size.toString(), "Treinos"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(planOverviewMetric(runningPlan.size.toString(), "Corridas"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(planOverviewMetric(remaining?.toString() ?: "-", "Dias"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(spacedRow(metrics))
        return box
    }

    private fun planOverviewMetric(value: String, title: String): View {
        val column = LinearLayout(this)
        column.orientation = LinearLayout.VERTICAL
        column.gravity = Gravity.CENTER
        column.setPadding(dp(Mo2Spacing.Sm), dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Md))
        column.background = rounded(surface2, dp(Mo2Radius.Sm), border)
        column.addView(label(value, white, 20f, true).apply { gravity = Gravity.CENTER })
        column.addView(label(title, muted, 11f, false).apply { gravity = Gravity.CENTER })
        return column
    }

    private fun planWeekOverviewCard(): View {
        data class PlannedActivity(val day: Int, val title: String, val subtitle: String, val running: Boolean)
        val week = currentRunningPlanWeek()
        val activities = mutableListOf<PlannedActivity>()
        runningPlan.filter { it.week == week }.forEach { workout ->
            activities.add(PlannedActivity(
                workout.dayIndex,
                workout.title,
                formatKm(totalRunDistance(workout)) + " | " + workout.stages.size + " etapas",
                true,
            ))
        }
        plans.forEachIndexed { index, plan ->
            activities.add(PlannedActivity(
                workoutPlanDayIndex(plan, index),
                plan.title,
                workoutFocusText(plan.focus) + " | " + plan.exercises.size + " exercicios",
                false,
            ))
        }

        val section = LinearLayout(this)
        section.orientation = LinearLayout.VERTICAL
        val heading = LinearLayout(this)
        heading.orientation = LinearLayout.HORIZONTAL
        heading.gravity = Gravity.CENTER_VERTICAL
        heading.addView(label("Esta semana", white, 19f, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val calendar = label("Abrir corrida", Mo2Colors.Running, 13f, true)
        calendar.gravity = Gravity.CENTER
        calendar.setPadding(dp(Mo2Spacing.Sm), 0, 0, 0)
        calendar.isClickable = true
        calendar.setOnClickListener { switchTab("running") }
        heading.addView(calendar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)))
        section.addView(heading, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(Mo2Spacing.Xl)
            bottomMargin = dp(Mo2Spacing.Sm)
        })

        val group = LinearLayout(this)
        group.orientation = LinearLayout.VERTICAL
        group.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Md), dp(Mo2Spacing.Xs))
        group.background = rounded(surface, dp(Mo2Radius.Md), border)
        activities.sortedWith(compareBy<PlannedActivity> { it.day }.thenBy { it.running }).forEachIndexed { index, activity ->
            if (index > 0) group.addView(View(this).apply { setBackgroundColor(border) }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1),
            ).apply { marginStart = dp(56) })
            group.addView(planWeekActivityRow(activity.day, activity.title, activity.subtitle, activity.running))
        }
        section.addView(styleSegments(group))
        return section
    }

    private fun planWeekActivityRow(day: Int, title: String, subtitle: String, running: Boolean): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(Mo2Spacing.Sm), 0, dp(Mo2Spacing.Sm))
        row.minimumHeight = dp(62)
        val dayLabel = label(weekdayShortNames()[day.coerceIn(1, 7) - 1], if (running) Mo2Colors.Running else green, 11f, true)
        dayLabel.gravity = Gravity.CENTER
        dayLabel.background = rounded(if (running) Mo2Colors.RunningSoft else Mo2Colors.PrimarySoft, dp(Mo2Radius.Sm))
        row.addView(dayLabel, LinearLayout.LayoutParams(dp(44), dp(42)))
        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        text.addView(label(title, white, 15f, true).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        text.addView(label(subtitle, muted, 12f, false).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(Mo2Spacing.Md)
        })
        row.addView(Mo2ActionIconView(this, Mo2ActionIcon.ChevronRight, muted), LinearLayout.LayoutParams(dp(20), dp(20)))
        row.setOnClickListener {
            prefs.edit().putString("plan_editor_mode", if (running) "running" else "strength").apply()
            render()
        }
        return row
    }

    private fun planPresetCompactCard(): View {
        val active = prefs.getString("active_plan_preset", "") == Mo2FiveKmPlan.PresetId
        val section = LinearLayout(this)
        section.orientation = LinearLayout.VERTICAL
        val heading = label("Configuracao", white, 19f, true)
        section.addView(heading, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(Mo2Spacing.Xl)
            bottomMargin = dp(Mo2Spacing.Sm)
        })
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md))
        row.background = rounded(surface, dp(Mo2Radius.Md), border)
        row.addView(statusChip(if (active) "Ativo" else "Disponivel"))
        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        text.addView(label("Plano 5 km | 16/08/2026", white, 15f, true))
        text.addView(label(if (active) "Toque para reaplicar ou restaurar" else "Toque para aplicar o ciclo", muted, 12f, false))
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(Mo2Spacing.Md)
        })
        row.addView(Mo2ActionIconView(this, Mo2ActionIcon.ChevronRight, muted), LinearLayout.LayoutParams(dp(20), dp(20)))
        row.setOnClickListener { showPlanPresetOptionsSheet() }
        section.addView(row)
        return section
    }

    private fun showPlanPresetOptionsSheet() {
        lateinit var dialog: AlertDialog
        val sheet = moreSheetContent("Plano para a prova", "Ciclo de 27/07 a 16/08/2026")
        sheet.addView(label("Musculacao ter/qua/sex | corrida seg/ter/qui/sex | prova no domingo.", muted, 14f, false))
        val apply = actionButton("Aplicar plano de 5 km", green, onGreen)
        apply.setOnClickListener {
            dialog.dismiss()
            showApplyFiveKmPlanConfirmation()
        }
        sheet.addView(buttonParams(apply))
        val restore = actionButton("Restaurar plano padrao", surface2, danger)
        restore.setOnClickListener {
            dialog.dismiss()
            showResetPlanConfirmation()
        }
        sheet.addView(buttonParams(restore))
        val cancel = actionButton("Cancelar", surface2, white)
        cancel.setOnClickListener { dialog.dismiss() }
        sheet.addView(buttonParams(cancel))
        dialog = AlertDialog.Builder(this).setView(sheet).create()
        showWorkoutBottomSheet(dialog, sheet, 0.62f)
    }

    private fun showResetPlanConfirmation() {
        val dialog = AlertDialog.Builder(this)
            .setTitle("Restaurar plano padrao?")
            .setMessage("O plano editado sera substituido. Seu historico, favoritos e registros serao mantidos.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Restaurar") { _, _ -> resetPlanEditorToDefault() }
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(danger)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
        }
        dialog.show()
    }

    private fun resetPlanEditorToDefault() {
        val editor = prefs.edit()
            .remove("custom_workout_plans")
            .remove("custom_running_plan")
            .remove("running_schedule_overrides")
            .remove("editor_running_workout_id")
            .remove("editor_running_week")
            .remove("editor_running_stage")
            .putString("active_plan_preset", Mo2FiveKmPlan.PresetId)
            .putString("running_plan_start_day", Mo2FiveKmPlan.StartDay)
            .putString("running_plan_race_day", Mo2FiveKmPlan.RaceDay)
            .putString("running_plan_cycle_id", Mo2FiveKmPlan.CycleId)
            .putString("running_plan_cycle_name", Mo2FiveKmPlan.CycleName)
            .putString("running_plan_target_distance_km", Mo2FiveKmPlan.TargetDistanceKm.toString())
            .putLong("running_goal_5k_seconds", Mo2FiveKmPlan.TargetSeconds)
            .putString("running_speed_offset", "0.0")
            .putString("running_distance_scale", "1.0")
            .putInt("editor_plan", 0)
            .putInt("editor_exercise", 0)
            .putInt("selected_plan", 0)
            .putInt("selected_exercise", 0)
            .putString("selected_run_id", Mo2FiveKmPlan.runningWorkouts().first().id)
        clearActiveRunState(editor)
        editor.apply()
        Toast.makeText(this, "Plano padrao restaurado.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun renderPlanStrengthRedesign(root: LinearLayout) {
        root.addView(planStrengthTabs())
        val planIndex = editorPlanIndex()
        val plan = plans[planIndex]
        root.addView(planStrengthHeader(planIndex, plan))
        root.addView(planStrengthExerciseList(planIndex, plan))
        val add = actionButton("Adicionar exercicio", surface2, green)
        add.setOnClickListener {
            val excluded = plan.exercises.mapNotNull(ExercisePlan::catalogExerciseId).toSet()
            showCatalogExercisePicker("Adicionar ao treino", excluded) { selected ->
                val exercises = plan.exercises + planExerciseFromCatalog(selected)
                replacePlanExercises(planIndex, exercises)
                prefs.edit().putInt("editor_exercise", exercises.lastIndex).apply()
                Toast.makeText(this, "Exercicio adicionado.", Toast.LENGTH_SHORT).show()
                render()
            }
        }
        root.addView(buttonParams(add))

        val summary = card(surface)
        summary.orientation = LinearLayout.HORIZONTAL
        summary.gravity = Gravity.CENTER_VERTICAL
        val totalSets = plan.exercises.sumOf { exercise ->
            exercise.target.substringBefore("x", "3").trim().toIntOrNull() ?: 3
        }
        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        text.addView(label("Resumo do treino", white, 16f, true))
        text.addView(label(totalSets.toString() + " series | " + plan.exercises.size + " exercicios", muted, 12f, false))
        summary.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val cardOption = workoutHomeCardOption(plan.homeCardKey, planIndex)
        val homeCard = label(cardOption.title, green, 12f, true)
        homeCard.gravity = Gravity.CENTER
        homeCard.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm))
        homeCard.background = rounded(Mo2Colors.PrimarySoft, dp(Mo2Radius.Sm))
        homeCard.setOnClickListener { showWorkoutHomeCardDialog(planIndex) }
        summary.addView(homeCard)
        root.addView(summary)
    }

    private fun planStrengthTabs(): View {
        val selected = editorPlanIndex()
        val scroll = HorizontalScrollView(this)
        scroll.isHorizontalScrollBarEnabled = false
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        plans.forEachIndexed { index, plan ->
            val active = index == selected
            val title = plan.title.removePrefix("Treino ").ifBlank { (index + 1).toString() }
            val tab = label(title, if (active) green else white, 14f, true)
            tab.gravity = Gravity.CENTER
            tab.setPadding(dp(Mo2Spacing.Lg), 0, dp(Mo2Spacing.Lg), 0)
            tab.background = rounded(if (active) Mo2Colors.PrimarySoft else surface, dp(Mo2Radius.Sm), if (active) green else border)
            tab.isClickable = true
            tab.setOnClickListener {
                prefs.edit().putInt("editor_plan", index).putInt("editor_exercise", 0).apply()
                render()
            }
            row.addView(tab, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)).apply {
                marginEnd = dp(Mo2Spacing.Sm)
            })
        }
        val add = exerciseIconButton(Mo2ActionIcon.Plus, green, "Adicionar treino", sizeDp = 48, surfaceColor = surface, strokeColor = border)
        add.setOnClickListener { addPlanStrengthWorkout() }
        row.addView(add, LinearLayout.LayoutParams(dp(48), dp(48)))
        scroll.addView(row)
        return scroll.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(Mo2Spacing.Lg) }
        }
    }

    private fun addPlanStrengthWorkout() {
        showCatalogExercisePicker("Primeiro exercicio do treino", emptySet()) { selectedExercise ->
            val updated = plans.toMutableList()
            val todayIndex = SimpleDateFormat("u", Locale.US).format(Date()).toIntOrNull()?.coerceIn(1, 7) ?: 1
            updated.add(WorkoutPlan(
                id = "custom-" + System.currentTimeMillis(),
                title = "Novo treino",
                focus = "Foco do treino",
                exercises = listOf(planExerciseFromCatalog(selectedExercise)),
                dayIndex = todayIndex,
                homeCardKey = Mo2WorkoutHomeCard.defaultForPlanIndex(updated.size),
            ))
            saveWorkoutPlans(updated)
            prefs.edit().putInt("editor_plan", updated.lastIndex).putInt("editor_exercise", 0).apply()
            Toast.makeText(this, "Treino adicionado.", Toast.LENGTH_SHORT).show()
            render()
        }
    }

    private fun planStrengthHeader(planIndex: Int, plan: WorkoutPlan): View {
        val box = card(surface3)
        box.orientation = LinearLayout.HORIZONTAL
        box.gravity = Gravity.CENTER_VERTICAL
        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        text.addView(label(plan.title, white, 23f, true))
        text.addView(label(
            weekdayNames()[workoutPlanDayIndex(plan, planIndex) - 1] + " | " + plan.exercises.size + " exercicios",
            muted,
            13f,
            false,
        ))
        val focus = label(workoutFocusText(plan.focus), muted, 12f, false)
        focus.maxLines = 2
        focus.ellipsize = TextUtils.TruncateAt.END
        text.addView(focus)
        box.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val edit = exerciseIconButton(Mo2ActionIcon.Edit, green, "Editar treino", sizeDp = 48, surfaceColor = surface2, strokeColor = border)
        edit.setOnClickListener { showPlanWorkoutEditorSheet(planIndex) }
        box.addView(edit, LinearLayout.LayoutParams(dp(48), dp(48)))
        return box
    }

    private fun planStrengthExerciseList(planIndex: Int, plan: WorkoutPlan): View {
        val selected = editorExerciseIndex(plan)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Md), dp(Mo2Spacing.Xs))
        box.background = rounded(surface, dp(Mo2Radius.Md), border)
        plan.exercises.forEachIndexed { index, exercise ->
            if (index > 0) box.addView(View(this).apply { setBackgroundColor(border) }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1),
            ).apply { marginStart = dp(56) })
            val active = index == selected
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(dp(Mo2Spacing.Xs), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Sm))
            row.minimumHeight = dp(68)
            row.background = rounded(android.graphics.Color.TRANSPARENT, dp(Mo2Radius.Sm), if (active) green else null)
            row.addView(Mo2DragHandleView(this), LinearLayout.LayoutParams(dp(32), dp(42)))
            val number = label((index + 1).toString(), if (active) white else muted, 12f, true)
            number.gravity = Gravity.CENTER
            number.background = rounded(if (active) Mo2Colors.PrimarySoft else surface2, dp(Mo2Radius.Sm))
            row.addView(number, LinearLayout.LayoutParams(dp(34), dp(34)))
            val text = LinearLayout(this)
            text.orientation = LinearLayout.VERTICAL
            text.addView(label(exercise.name, if (active) green else white, 15f, true).apply {
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            })
            text.addView(label(exercise.target + " | descanso " + exercise.rest, muted, 12f, false))
            row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(Mo2Spacing.Md)
            })
            row.addView(Mo2ActionIconView(this, Mo2ActionIcon.ChevronRight, muted), LinearLayout.LayoutParams(dp(20), dp(20)))
            row.setOnClickListener {
                prefs.edit().putInt("editor_exercise", index).apply()
                showPlanExerciseEditorSheet(planIndex, index)
            }
            row.setOnLongClickListener {
                val started = row.startDragAndDrop(
                    ClipData.newPlainText("plan_exercise_index", index.toString()),
                    View.DragShadowBuilder(row),
                    index,
                    0,
                )
                if (started) row.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                started
            }
            row.setOnDragListener { view, event ->
                when (event.action) {
                    DragEvent.ACTION_DRAG_STARTED -> event.localState is Int
                    DragEvent.ACTION_DRAG_ENTERED -> {
                        view.alpha = 0.55f
                        true
                    }
                    DragEvent.ACTION_DRAG_EXITED -> {
                        view.alpha = 1f
                        true
                    }
                    DragEvent.ACTION_DROP -> {
                        val from = event.localState as? Int ?: return@setOnDragListener false
                        reorderPlanEditorExercise(planIndex, from, index)
                        true
                    }
                    DragEvent.ACTION_DRAG_ENDED -> {
                        view.alpha = 1f
                        true
                    }
                    else -> true
                }
            }
            box.addView(row)
        }
        return styleSegments(box)
    }

    private fun reorderPlanEditorExercise(planIndex: Int, from: Int, to: Int) {
        val exercises = plans[planIndex].exercises.toMutableList()
        if (from !in exercises.indices || to !in exercises.indices || from == to) return
        val moved = exercises.removeAt(from)
        exercises.add(to, moved)
        replacePlanExercises(planIndex, exercises)
        prefs.edit().putInt("editor_exercise", to).apply()
        render()
    }

    private fun showPlanWorkoutEditorSheet(planIndex: Int) {
        val plan = plans[planIndex.coerceIn(plans.indices)]
        lateinit var dialog: AlertDialog
        val sheet = moreSheetContent("Editar treino", plan.title)
        val title = input("Nome do treino", plan.title)
        val focus = textArea("Foco e observacoes", workoutFocusText(plan.focus))
        var selectedDay = workoutPlanDayIndex(plan, planIndex)
        sheet.addView(title)
        sheet.addView(focus)
        sheet.addView(label("DIA DA SEMANA", muted, 12f, true).apply {
            setPadding(0, dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Sm))
        })
        sheet.addView(weekdaySelector(selectedDay) { day -> selectedDay = day })

        val currentCard = workoutHomeCardOption(plan.homeCardKey, planIndex)
        val cardRow = sheetActionRow("Imagem da Home", currentCard.title, Mo2ActionIcon.Image) {
            dialog.dismiss()
            showWorkoutHomeCardDialog(planIndex)
        }
        sheet.addView(cardRow)
        val save = actionButton("Salvar treino", green, onGreen)
        save.setOnClickListener {
            dialog.dismiss()
            saveWorkoutPlanDetails(planIndex, title.textValue(), focus.textValue(), selectedDay)
        }
        sheet.addView(buttonParams(save))
        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        val duplicate = actionButton("Duplicar", surface2, white)
        duplicate.setOnClickListener {
            dialog.dismiss()
            duplicatePlanStrengthWorkout(planIndex)
        }
        actions.addView(duplicate, LinearLayout.LayoutParams(0, dp(56), 1f))
        val remove = actionButton("Remover", surface2, danger)
        remove.setOnClickListener {
            dialog.dismiss()
            showRemovePlanStrengthWorkoutConfirmation(planIndex)
        }
        actions.addView(remove, LinearLayout.LayoutParams(0, dp(56), 1f))
        sheet.addView(spacedRow(actions))
        dialog = AlertDialog.Builder(this).setView(sheet).create()
        showWorkoutBottomSheet(dialog, sheet, 0.90f)
    }

    private fun duplicatePlanStrengthWorkout(planIndex: Int) {
        val updated = plans.toMutableList()
        val plan = updated[planIndex.coerceIn(updated.indices)]
        updated.add(plan.copy(id = "custom-" + System.currentTimeMillis(), title = plan.title + " copia"))
        saveWorkoutPlans(updated)
        prefs.edit().putInt("editor_plan", updated.lastIndex).putInt("editor_exercise", 0).apply()
        Toast.makeText(this, "Treino duplicado.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun showRemovePlanStrengthWorkoutConfirmation(planIndex: Int) {
        if (plans.size <= 1) {
            Toast.makeText(this, "Mantenha pelo menos um treino.", Toast.LENGTH_SHORT).show()
            return
        }
        val plan = plans[planIndex.coerceIn(plans.indices)]
        val dialog = AlertDialog.Builder(this)
            .setTitle("Remover " + plan.title + "?")
            .setMessage("O treino sai do planejamento. Seu historico permanece salvo.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Remover") { _, _ ->
                val updated = plans.toMutableList()
                updated.removeAt(planIndex)
                saveWorkoutPlans(updated)
                prefs.edit().putInt("editor_plan", 0).putInt("editor_exercise", 0).putInt("selected_plan", 0).apply()
                Toast.makeText(this, "Treino removido.", Toast.LENGTH_SHORT).show()
                render()
            }
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(danger)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
        }
        dialog.show()
    }

    private fun showPlanExerciseEditorSheet(planIndex: Int, exerciseIndex: Int) {
        val plan = plans[planIndex.coerceIn(plans.indices)]
        val exercise = plan.exercises[exerciseIndex.coerceIn(plan.exercises.indices)]
        lateinit var dialog: AlertDialog
        val sheet = moreSheetContent("Editar exercicio", exercise.name)
        sheet.addView(label("Titulo, descricao e GIF sao sincronizados com a biblioteca de Exercicios.", muted, 13f, false))
        val target = input("Series e repeticoes", exercise.target)
        val rest = input("Descanso", exercise.rest)
        val notes = textArea("Orientacoes do treino", exercise.notes)
        sheet.addView(target)
        sheet.addView(rest)
        sheet.addView(notes)

        val swapActions = LinearLayout(this)
        swapActions.orientation = LinearLayout.HORIZONTAL
        val catalogButton = actionButton("Catalogo", surface2, green)
        catalogButton.setOnClickListener {
            dialog.dismiss()
            val excluded = plan.exercises.mapNotNull(ExercisePlan::catalogExerciseId).toMutableSet()
            exercise.catalogExerciseId?.let(excluded::remove)
            showCatalogExercisePicker("Trocar exercicio", excluded) { selected ->
                replacePlanExerciseIdentity(planIndex, exerciseIndex, selected, "Exercicio vinculado ao catalogo.")
            }
        }
        swapActions.addView(catalogButton, LinearLayout.LayoutParams(0, dp(56), 1f))
        val recommended = actionButton("Recomendados", surface2, green)
        recommended.setOnClickListener {
            val current = catalogMatchForWorkoutExercise(exercise)
            if (current == null) {
                Toast.makeText(this, "Vincule este item ao catalogo primeiro.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            dialog.dismiss()
            val excluded = plan.exercises.mapNotNull(ExercisePlan::catalogExerciseId).toMutableSet()
            exercise.catalogExerciseId?.let(excluded::remove)
            showPlanRecommendedExercisePicker(current, excluded) { selected ->
                replacePlanExerciseIdentity(planIndex, exerciseIndex, selected, "Exercicio recomendado aplicado.")
            }
        }
        swapActions.addView(recommended, LinearLayout.LayoutParams(0, dp(56), 1f))
        sheet.addView(spacedRow(swapActions))

        val save = actionButton("Salvar exercicio", green, onGreen)
        save.setOnClickListener {
            dialog.dismiss()
            saveExerciseDetails(planIndex, exerciseIndex, target.textValue(), rest.textValue(), notes.textValue())
        }
        sheet.addView(buttonParams(save))
        val remove = actionButton("Remover do treino", surface2, danger)
        remove.setOnClickListener {
            if (plan.exercises.size <= 1) {
                Toast.makeText(this, "Mantenha pelo menos um exercicio.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            dialog.dismiss()
            showRemovePlanExerciseConfirmation(planIndex, exerciseIndex)
        }
        sheet.addView(buttonParams(remove))
        dialog = AlertDialog.Builder(this).setView(sheet).create()
        showWorkoutBottomSheet(dialog, sheet, 0.90f)
    }

    private fun replacePlanExerciseIdentity(
        planIndex: Int,
        exerciseIndex: Int,
        selected: CatalogExercise,
        message: String,
    ) {
        val exercises = plans[planIndex].exercises.toMutableList()
        val current = exercises[exerciseIndex]
        exercises[exerciseIndex] = current.copy(name = selected.name, catalogExerciseId = selected.id)
        replacePlanExercises(planIndex, exercises)
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        render()
    }

    private fun showRemovePlanExerciseConfirmation(planIndex: Int, exerciseIndex: Int) {
        val exercise = plans[planIndex].exercises[exerciseIndex]
        val dialog = AlertDialog.Builder(this)
            .setTitle("Remover exercicio?")
            .setMessage(exercise.name + " sera removido deste treino.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Remover") { _, _ ->
                val exercises = plans[planIndex].exercises.toMutableList()
                exercises.removeAt(exerciseIndex)
                replacePlanExercises(planIndex, exercises)
                prefs.edit().putInt("editor_exercise", exerciseIndex.coerceAtMost(exercises.lastIndex)).apply()
                Toast.makeText(this, "Exercicio removido.", Toast.LENGTH_SHORT).show()
                render()
            }
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(danger)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
        }
        dialog.show()
    }

    private fun renderPlanRunningRedesign(root: LinearLayout) {
        root.addView(planRunningGlobalAdjustmentRow())
        val availableWeeks = runningPlan.map { it.week }.distinct().sorted().ifEmpty { listOf(1) }
        val requestedWeek = prefs.getInt("editor_running_week", currentRunningPlanWeek())
        val selectedWeek = availableWeeks.minByOrNull { week -> kotlin.math.abs(week - requestedWeek) } ?: 1
        root.addView(planRunningWeekTabs(availableWeeks, selectedWeek))

        val weekWorkouts = runningPlan.filter { it.week == selectedWeek }
        val savedId = prefs.getString("editor_running_workout_id", null)
        val selectedWorkout = weekWorkouts.firstOrNull { it.id == savedId } ?: weekWorkouts.firstOrNull()
        root.addView(planRunningSessionList(selectedWeek, weekWorkouts, selectedWorkout))
        if (selectedWorkout != null) {
            root.addView(planRunningSelectedSummary(selectedWorkout))
            root.addView(planRunningStageList(selectedWorkout))
            val addStage = actionButton("Adicionar etapa", surface2, Mo2Colors.Running)
            addStage.setOnClickListener {
                val selectedStage = prefs.getInt("editor_running_stage", 0).coerceIn(selectedWorkout.stages.indices)
                addRunningPlanStage(selectedWorkout, selectedStage)
            }
            root.addView(buttonParams(addStage))
        }
    }

    private fun planRunningGlobalAdjustmentRow(): View {
        val speed = prefs.getString("running_speed_offset", "0.0") ?: "0.0"
        val distance = ((prefs.getString("running_distance_scale", "1.0")?.toDoubleOrNull() ?: 1.0) * 100.0).roundToInt()
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md))
        row.background = rounded(surface, dp(Mo2Radius.Md), border)
        val icon = FrameLayout(this)
        icon.background = rounded(Mo2Colors.RunningSoft, dp(Mo2Radius.Sm))
        icon.addView(Mo2NavIconView(this, Mo2NavIcon.Running, Mo2Colors.Running), FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
        row.addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)))
        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        text.addView(label("Ajuste global", white, 15f, true))
        text.addView(label("Velocidade " + speed + " km/h | distancia " + distance + "%", muted, 12f, false))
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(Mo2Spacing.Md)
        })
        row.addView(Mo2ActionIconView(this, Mo2ActionIcon.ChevronRight, muted), LinearLayout.LayoutParams(dp(20), dp(20)))
        row.setOnClickListener { showPlanRunningGlobalAdjustmentSheet() }
        return row.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(Mo2Spacing.Lg) }
        }
    }

    private fun planRunningWeekTabs(weeks: List<Int>, selectedWeek: Int): View {
        val scroll = HorizontalScrollView(this)
        scroll.isHorizontalScrollBarEnabled = false
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        weeks.forEach { week ->
            val active = week == selectedWeek
            val tab = label("Semana " + week, if (active) Mo2Colors.Running else white, 13f, true)
            tab.gravity = Gravity.CENTER
            tab.setPadding(dp(Mo2Spacing.Lg), 0, dp(Mo2Spacing.Lg), 0)
            tab.background = rounded(
                if (active) Mo2Colors.RunningSoft else surface,
                dp(Mo2Radius.Sm),
                if (active) Mo2Colors.Running else border,
            )
            tab.setOnClickListener {
                prefs.edit().putInt("editor_running_week", week).remove("editor_running_workout_id").putInt("editor_running_stage", 0).apply()
                render()
            }
            row.addView(tab, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)).apply {
                marginEnd = dp(Mo2Spacing.Sm)
            })
        }
        scroll.addView(row)
        return scroll.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(Mo2Spacing.Lg) }
        }
    }

    private fun planRunningSessionList(
        selectedWeek: Int,
        workouts: List<RunningWorkout>,
        selectedWorkout: RunningWorkout?,
    ): View {
        val section = LinearLayout(this)
        section.orientation = LinearLayout.VERTICAL
        val heading = LinearLayout(this)
        heading.orientation = LinearLayout.HORIZONTAL
        heading.gravity = Gravity.CENTER_VERTICAL
        heading.addView(label("Sessoes", white, 19f, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val add = LinearLayout(this)
        add.orientation = LinearLayout.HORIZONTAL
        add.gravity = Gravity.CENTER
        add.addView(Mo2ActionIconView(this, Mo2ActionIcon.Plus, green), LinearLayout.LayoutParams(dp(18), dp(18)))
        add.addView(label("Adicionar", green, 13f, true))
        add.setOnClickListener { addRunningPlanWorkout(selectedWeek) }
        heading.addView(add, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)))
        section.addView(heading, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(Mo2Spacing.Xl)
            bottomMargin = dp(Mo2Spacing.Sm)
        })

        workouts.forEach { workout ->
            val active = workout.id == selectedWorkout?.id
            val row = LinearLayout(this)
            row.orientation = LinearLayout.VERTICAL
            row.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md))
            row.background = rounded(
                if (active) Mo2Colors.RunningFaint else surface,
                dp(Mo2Radius.Md),
                if (active) Mo2Colors.Running else border,
            )
            val top = LinearLayout(this)
            top.orientation = LinearLayout.HORIZONTAL
            top.gravity = Gravity.CENTER_VERTICAL
            top.addView(label(workout.title, white, 15f, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            top.addView(label(weekdayShortNames()[workout.dayIndex - 1] + " | " + formatDayForDisplay(scheduledDayFor(workout)), Mo2Colors.Running, 11f, true))
            row.addView(top)
            row.addView(label(
                workout.stages.size.toString() + " etapas | " + formatKm(totalRunDistance(workout)) + " | " + estimatedWorkoutDurationLabel(workout),
                muted,
                12f,
                false,
            ))
            row.setOnClickListener {
                prefs.edit().putString("editor_running_workout_id", workout.id).putInt("editor_running_stage", 0).apply()
                render()
            }
            section.addView(row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(Mo2Spacing.Sm) })
        }
        return section
    }

    private fun estimatedWorkoutDurationLabel(workout: RunningWorkout): String {
        val seconds = estimatedWorkoutSeconds(workout)
        return (seconds / 60L).coerceAtLeast(1L).toString() + " min"
    }

    private fun planRunningSelectedSummary(workout: RunningWorkout): View {
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        text.addView(label("SESSAO SELECIONADA", Mo2Colors.Running, 12f, true))
        text.addView(label(workout.title, white, 22f, true))
        text.addView(label(workout.focus, muted, 12f, false))
        header.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val edit = exerciseIconButton(Mo2ActionIcon.Edit, Mo2Colors.Running, "Editar sessao", sizeDp = 48, surfaceColor = surface, strokeColor = border)
        edit.setOnClickListener { showPlanRunningWorkoutEditorSheet(workout) }
        header.addView(edit, LinearLayout.LayoutParams(dp(48), dp(48)))
        box.addView(header)
        val metrics = LinearLayout(this)
        metrics.orientation = LinearLayout.HORIZONTAL
        metrics.addView(planOverviewMetric(formatKm(totalRunDistance(workout)), "Distancia"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(planOverviewMetric(estimatedWorkoutDurationLabel(workout), "Tempo"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(planOverviewMetric(workout.stages.size.toString(), "Etapas"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(spacedRow(metrics))
        return box
    }

    private fun planRunningStageList(workout: RunningWorkout): View {
        val selected = prefs.getInt("editor_running_stage", 0).coerceIn(workout.stages.indices)
        val section = LinearLayout(this)
        section.orientation = LinearLayout.VERTICAL
        section.addView(label("Etapas", white, 19f, true), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(Mo2Spacing.Xl)
            bottomMargin = dp(Mo2Spacing.Sm)
        })
        val group = LinearLayout(this)
        group.orientation = LinearLayout.VERTICAL
        group.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Md), dp(Mo2Spacing.Xs))
        group.background = rounded(surface, dp(Mo2Radius.Md), border)
        workout.stages.forEachIndexed { index, stage ->
            if (index > 0) group.addView(View(this).apply { setBackgroundColor(border) }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1),
            ).apply { marginStart = dp(56) })
            val active = index == selected
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(dp(Mo2Spacing.Xs), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Sm))
            row.minimumHeight = dp(64)
            row.background = rounded(android.graphics.Color.TRANSPARENT, dp(Mo2Radius.Sm), if (active) Mo2Colors.Running else null)
            row.addView(Mo2DragHandleView(this), LinearLayout.LayoutParams(dp(32), dp(42)))
            val number = label((index + 1).toString(), Mo2Colors.Running, 11f, true)
            number.gravity = Gravity.CENTER
            number.background = rounded(Mo2Colors.RunningSoft, dp(Mo2Radius.Pill))
            row.addView(number, LinearLayout.LayoutParams(dp(32), dp(32)))
            val text = LinearLayout(this)
            text.orientation = LinearLayout.VERTICAL
            text.addView(label(stage.title, white, 14f, true))
            text.addView(label(formatKm(stage.distanceKm) + " | " + formatSpeed(stage.speedKmh), muted, 11f, false))
            row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(Mo2Spacing.Md)
            })
            val pace = label(formatPaceForSpeed(stage.speedKmh), Mo2Colors.Running, 11f, true)
            pace.gravity = Gravity.CENTER
            pace.setPadding(dp(Mo2Spacing.Sm), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Xs))
            pace.background = rounded(Mo2Colors.RunningSoft, dp(Mo2Radius.Sm))
            row.addView(pace)
            row.setOnClickListener {
                prefs.edit().putInt("editor_running_stage", index).apply()
                showPlanRunningStageEditorSheet(workout, index)
            }
            row.setOnLongClickListener {
                val started = row.startDragAndDrop(
                    ClipData.newPlainText("running_stage_index", index.toString()),
                    View.DragShadowBuilder(row),
                    index,
                    0,
                )
                if (started) row.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                started
            }
            row.setOnDragListener { view, event ->
                when (event.action) {
                    DragEvent.ACTION_DRAG_STARTED -> event.localState is Int
                    DragEvent.ACTION_DRAG_ENTERED -> {
                        view.alpha = 0.55f
                        true
                    }
                    DragEvent.ACTION_DRAG_EXITED -> {
                        view.alpha = 1f
                        true
                    }
                    DragEvent.ACTION_DROP -> {
                        val from = event.localState as? Int ?: return@setOnDragListener false
                        reorderPlanRunningStage(workout, from, index)
                        true
                    }
                    DragEvent.ACTION_DRAG_ENDED -> {
                        view.alpha = 1f
                        true
                    }
                    else -> true
                }
            }
            group.addView(row)
        }
        section.addView(styleSegments(group))
        return section
    }

    private fun reorderPlanRunningStage(workout: RunningWorkout, from: Int, to: Int) {
        val stages = workout.stages.toMutableList()
        if (from !in stages.indices || to !in stages.indices || from == to) return
        val moved = stages.removeAt(from)
        stages.add(to, moved)
        replaceRunningPlanWorkout(workout.copy(stages = stages))
        prefs.edit().putInt("editor_running_stage", to).apply()
        render()
    }

    private fun showPlanRunningGlobalAdjustmentSheet() {
        lateinit var dialog: AlertDialog
        val sheet = moreSheetContent("Ajuste global", "Aplicado a todo o ciclo de corrida")
        val speed = input("Ajuste de velocidade km/h", prefs.getString("running_speed_offset", "0.0") ?: "0.0")
        val scale = input("Multiplicador de distancia", prefs.getString("running_distance_scale", "1.00") ?: "1.00")
        val start = input("Inicio do ciclo yyyy-mm-dd", prefs.getString("running_plan_start_day", dayKey()) ?: dayKey())
        sheet.addView(speed)
        sheet.addView(scale)
        sheet.addView(start)
        sheet.addView(label("Velocidade aceita de -2,0 a +2,0 km/h; distancia de 60% a 140%.", muted, 12f, false))
        val save = actionButton("Salvar ajustes", green, onGreen)
        save.setOnClickListener {
            val speedValue = speed.textValue().replace(',', '.').toDoubleOrNull() ?: 0.0
            val scaleValue = (scale.textValue().replace(',', '.').toDoubleOrNull() ?: 1.0).coerceIn(0.60, 1.40)
            val startDay = start.textValue().trim()
            if (!isValidDayKey(startDay)) {
                Toast.makeText(this, "Use uma data valida no formato yyyy-mm-dd.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            prefs.edit()
                .putString("running_speed_offset", speedValue.coerceIn(-2.0, 2.0).toString())
                .putString("running_distance_scale", scaleValue.toString())
                .putString("running_plan_start_day", startDay)
                .remove("selected_run_id")
                .apply()
            clearActiveRun()
            dialog.dismiss()
            Toast.makeText(this, "Corrida ajustada.", Toast.LENGTH_SHORT).show()
            render()
        }
        sheet.addView(buttonParams(save))
        dialog = AlertDialog.Builder(this).setView(sheet).create()
        showWorkoutBottomSheet(dialog, sheet, 0.72f)
    }

    private fun showPlanRunningWorkoutEditorSheet(workout: RunningWorkout) {
        lateinit var dialog: AlertDialog
        val sheet = moreSheetContent("Editar sessao", workout.title)
        var selectedDay = workout.dayIndex.coerceIn(1, 7)
        val title = input("Nome da corrida", workout.title)
        val focus = input("Objetivo", workout.focus)
        val description = textArea("Descricao", workout.description)
        val week = input("Semana do ciclo", workout.week.toString())
        week.inputType = InputType.TYPE_CLASS_NUMBER
        sheet.addView(title)
        sheet.addView(focus)
        sheet.addView(description)
        sheet.addView(week)
        sheet.addView(label("DIA DA SEMANA", muted, 12f, true).apply {
            setPadding(0, dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Sm))
        })
        sheet.addView(weekdaySelector(selectedDay) { day -> selectedDay = day })
        val save = actionButton("Salvar sessao", green, onGreen)
        save.setOnClickListener {
            dialog.dismiss()
            saveRunningWorkoutDetails(workout, week.textValue(), selectedDay, title.textValue(), focus.textValue(), description.textValue())
        }
        sheet.addView(buttonParams(save))
        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        val duplicate = actionButton("Duplicar", surface2, white)
        duplicate.setOnClickListener {
            dialog.dismiss()
            duplicateRunningPlanWorkout(workout)
        }
        actions.addView(duplicate, LinearLayout.LayoutParams(0, dp(56), 1f))
        val remove = actionButton("Remover", surface2, danger)
        remove.setOnClickListener {
            dialog.dismiss()
            showRemovePlanRunningWorkoutConfirmation(workout)
        }
        actions.addView(remove, LinearLayout.LayoutParams(0, dp(56), 1f))
        sheet.addView(spacedRow(actions))
        dialog = AlertDialog.Builder(this).setView(sheet).create()
        showWorkoutBottomSheet(dialog, sheet, 0.92f)
    }

    private fun showRemovePlanRunningWorkoutConfirmation(workout: RunningWorkout) {
        if (runningPlan.size <= 1) {
            Toast.makeText(this, "Mantenha pelo menos uma corrida no plano.", Toast.LENGTH_SHORT).show()
            return
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Remover sessao?")
            .setMessage(workout.title + " sai do planejamento. O historico permanece salvo.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Remover") { _, _ -> removeRunningPlanWorkout(workout) }
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(danger)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
        }
        dialog.show()
    }

    private fun showPlanRunningStageEditorSheet(workout: RunningWorkout, stageIndex: Int) {
        val safeIndex = stageIndex.coerceIn(workout.stages.indices)
        val stage = workout.stages[safeIndex]
        lateinit var dialog: AlertDialog
        val sheet = moreSheetContent("Editar etapa", stage.title)
        val title = input("Nome da etapa", stage.title)
        val distance = input("Distancia km", stage.distanceKm.toString())
        val speed = input("Velocidade km/h", stage.speedKmh.toString())
        val note = textArea("Orientacao da etapa", stage.note)
        distance.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        speed.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        sheet.addView(title)
        sheet.addView(distance)
        sheet.addView(speed)
        sheet.addView(note)
        val save = actionButton("Salvar etapa", green, onGreen)
        save.setOnClickListener {
            dialog.dismiss()
            saveRunningPlanStage(workout, safeIndex, title.textValue(), distance.textValue(), speed.textValue(), note.textValue())
        }
        sheet.addView(buttonParams(save))
        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        val add = actionButton("Duplicar etapa", surface2, Mo2Colors.Running)
        add.setOnClickListener {
            dialog.dismiss()
            addRunningPlanStage(workout, safeIndex)
        }
        actions.addView(add, LinearLayout.LayoutParams(0, dp(56), 1f))
        val remove = actionButton("Remover", surface2, danger)
        remove.isEnabled = workout.stages.size > 1
        remove.alpha = if (remove.isEnabled) 1f else 0.45f
        remove.setOnClickListener {
            dialog.dismiss()
            showRemovePlanRunningStageConfirmation(workout, safeIndex)
        }
        actions.addView(remove, LinearLayout.LayoutParams(0, dp(56), 1f))
        sheet.addView(spacedRow(actions))
        dialog = AlertDialog.Builder(this).setView(sheet).create()
        showWorkoutBottomSheet(dialog, sheet, 0.84f)
    }

    private fun showRemovePlanRunningStageConfirmation(workout: RunningWorkout, stageIndex: Int) {
        if (workout.stages.size <= 1) return
        val stage = workout.stages[stageIndex]
        val dialog = AlertDialog.Builder(this)
            .setTitle("Remover etapa?")
            .setMessage(stage.title + " sera removida desta sessao.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Remover") { _, _ -> removeRunningPlanStage(workout, stageIndex) }
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(danger)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
        }
        dialog.show()
    }

    private fun planEditorSummary(): View {
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        val custom = prefs.contains("custom_workout_plans") || prefs.contains("custom_running_plan")
        val presetActive = prefs.getString("active_plan_preset", "") == Mo2FiveKmPlan.PresetId
        box.addView(label("STATUS DO PLANO", green, 13f, true))
        box.addView(label(
            if (presetActive) Mo2FiveKmPlan.CycleName else if (custom) "Plano personalizado ativo" else "Plano padrao ativo",
            white,
            23f,
            true,
        ))
        box.addView(label(plans.size.toString() + " treinos de musculacao | " + runningPlan.size + " corridas planejadas", muted, 15f, false))
        box.addView(label("Edicoes feitas aqui aparecem imediatamente na aba Treino e nos atalhos da Home.", muted, 14f, false))
        return box
    }

    private fun fiveKmPresetPanel(): View {
        val active = prefs.getString("active_plan_preset", "") == Mo2FiveKmPlan.PresetId
        val box = card()
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("PLANO PARA A PROVA", Mo2Colors.Running, 13f, true))
        box.addView(label("5 km - 16/08/2026", white, 22f, true))
        box.addView(label(
            "Inicio em 27/07 | musculacao ter/qua/sex | corrida seg/ter/qui/sex | prova no domingo.",
            muted,
            14f,
            false,
        ))
        box.addView(label(
            if (active) "Preset ativo. Reaplicar restaura o desenho oficial do ciclo." else
                "Seu plano atual so sera substituido depois da confirmacao.",
            if (active) green else amber,
            13f,
            active,
        ))
        val apply = actionButton("Aplicar plano 5 km - 16/08/2026", if (active) surface2 else green, if (active) green else onGreen)
        apply.setOnClickListener { showApplyFiveKmPlanConfirmation() }
        box.addView(buttonParams(apply))
        return box
    }

    private fun showApplyFiveKmPlanConfirmation() {
        val hasCustomPlan = prefs.contains("custom_workout_plans") || prefs.contains("custom_running_plan")
        val message = buildString {
            append("O plano de musculacao e o planejamento de corrida serao substituidos pelo ciclo de 27/07 a 16/08/2026.")
            if (hasCustomPlan) append("\n\nAs personalizacoes atuais do plano serao trocadas.")
            append("\n\nHistorico, series, corridas, favoritos, equipamentos, metas e backups nao serao apagados.")
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Aplicar plano de 5 km?")
            .setMessage(message)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Aplicar") { _, _ -> applyFiveKmPlanPreset() }
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(green)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
        }
        dialog.show()
    }

    private fun applyFiveKmPlanPreset() {
        val strengthPlans = Mo2FiveKmPlan.strengthPlans()
        val runningWorkouts = Mo2FiveKmPlan.runningWorkouts()
        val editor = prefs.edit()
            .putString("custom_workout_plans", workoutPlansToJson(strengthPlans).toString())
            .putString("custom_running_plan", runningPlanToJson(runningWorkouts, 0.0, 1.0).toString())
            .putString("active_plan_preset", Mo2FiveKmPlan.PresetId)
            .putString("running_plan_start_day", Mo2FiveKmPlan.StartDay)
            .putString("running_plan_race_day", Mo2FiveKmPlan.RaceDay)
            .putString("running_plan_cycle_id", Mo2FiveKmPlan.CycleId)
            .putString("running_plan_cycle_name", Mo2FiveKmPlan.CycleName)
            .putString("running_plan_target_distance_km", Mo2FiveKmPlan.TargetDistanceKm.toString())
            .putLong("running_goal_5k_seconds", Mo2FiveKmPlan.TargetSeconds)
            .putString("running_speed_offset", "0.0")
            .putString("running_distance_scale", "1.0")
            .putInt("selected_plan", 0)
            .putInt("selected_exercise", 0)
            .putInt("editor_plan", 0)
            .putInt("editor_exercise", 0)
            .putInt("editor_running_week", 1)
            .putString("selected_run_id", runningWorkouts.first().id)
            .putString("editor_running_workout_id", runningWorkouts.first().id)
            .putInt("editor_running_stage", 0)
            .remove("running_schedule_overrides")
            .remove("strength_session_started_at_ms")
            .remove("strength_session_identity")
            .remove("rest_timer_end_at")
            .remove("rest_timer_duration_secs")
            .remove("rest_timer_exercise")
            .remove("rest_timer_notified")
        clearActiveRunState(editor)
        if (!editor.commit()) {
            Toast.makeText(this, "Nao foi possivel aplicar o plano neste aparelho.", Toast.LENGTH_LONG).show()
            return
        }
        selectedPlanIndex = 0
        selectedExerciseIndex = 0
        selectedRunId = runningWorkouts.first().id
        Toast.makeText(this, "Plano de 5 km aplicado sem apagar o historico.", Toast.LENGTH_LONG).show()
        render()
    }

    private fun planEditorSelector(): View {
        val box = card()
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("TREINOS", green, 13f, true))
        val selected = editorPlanIndex()
        plans.forEachIndexed { index, plan ->
            val item = card(if (index == selected) surface3 else surface)
            item.orientation = LinearLayout.VERTICAL
            item.setOnClickListener {
                prefs.edit().putInt("editor_plan", index).putInt("editor_exercise", 0).apply()
                render()
            }
            item.addView(label(plan.title + " - " + workoutFocusText(plan.focus), white, 17f, true))
            item.addView(label(
                weekdayNames()[workoutPlanDayIndex(plan, index) - 1] + " | " + plan.exercises.size + " exercicios",
                muted,
                13f,
                false,
            ))
            box.addView(item)
        }

        val add = actionButton("Adicionar treino", surface2, green)
        add.setOnClickListener {
            showCatalogExercisePicker("Primeiro exercicio do treino", emptySet()) { selectedExercise ->
                val updated = plans.toMutableList()
                val todayIndex = SimpleDateFormat("u", Locale.US).format(Date()).toIntOrNull()?.coerceIn(1, 7) ?: 1
                updated.add(WorkoutPlan(
                    id = "custom-" + System.currentTimeMillis(),
                    title = "Novo treino",
                    focus = "Foco do treino",
                    exercises = listOf(planExerciseFromCatalog(selectedExercise)),
                    dayIndex = todayIndex,
                    homeCardKey = Mo2WorkoutHomeCard.defaultForPlanIndex(updated.size),
                ))
                saveWorkoutPlans(updated)
                prefs.edit().putInt("editor_plan", updated.lastIndex).putInt("editor_exercise", 0).apply()
                Toast.makeText(this, "Treino adicionado.", Toast.LENGTH_SHORT).show()
                render()
            }
        }
        box.addView(buttonParams(add))
        return box
    }

    private fun weekdaySelector(initialDayIndex: Int, onSelected: (Int) -> Unit): View {
        val scroll = HorizontalScrollView(this)
        scroll.isHorizontalScrollBarEnabled = false
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        var selected = initialDayIndex.coerceIn(1, 7)
        val buttons = mutableListOf<TextView>()
        weekdayShortNames().forEachIndexed { index, day ->
            val button = pill(day, selected == index + 1, 76, 46)
            buttons.add(button)
            row.addView(button)
            button.setOnClickListener {
                selected = index + 1
                buttons.forEachIndexed { buttonIndex, item ->
                    val active = buttonIndex + 1 == selected
                    item.setTextColor(if (active) onGreen else white)
                    item.background = rounded(if (active) green else surface2, dp(Mo2Radius.Pill), if (active) green else border)
                }
                onSelected(selected)
            }
        }
        scroll.addView(row)
        return scroll
    }

    private fun planDetailsEditor(): View {
        val planIndex = editorPlanIndex()
        val plan = plans[planIndex]
        val box = card()
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("EDITAR TREINO", green, 13f, true))
        var selectedDayIndex = workoutPlanDayIndex(plan, planIndex)
        val title = input("Nome do treino", plan.title)
        val focus = input("Foco e observacoes", workoutFocusText(plan.focus))
        box.addView(title)
        box.addView(focus)
        box.addView(label("DIA DA SEMANA", muted, 12f, true))
        box.addView(weekdaySelector(selectedDayIndex) { dayIndex -> selectedDayIndex = dayIndex })
        box.addView(label("CARD DA TELA INICIAL", muted, 12f, true))
        val currentCard = workoutHomeCardOption(plan.homeCardKey, planIndex)
        val cardPreview = ImageView(this)
        cardPreview.setImageResource(currentCard.imageRes)
        cardPreview.scaleType = ImageView.ScaleType.CENTER_CROP
        cardPreview.contentDescription = "Card da Home: " + currentCard.title
        cardPreview.background = rounded(surface2, dp(Mo2Radius.Md), border)
        cardPreview.clipToOutline = true
        box.addView(
            cardPreview,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(138),
            ).apply {
                setMargins(0, dp(Mo2Spacing.Sm), 0, dp(Mo2Spacing.Sm))
            },
        )
        val chooseCard = actionButton("Trocar card da Home: " + currentCard.title, surface2, green)
        chooseCard.maxLines = 1
        chooseCard.setAutoSizeTextTypeUniformWithConfiguration(12, 16, 1, TypedValue.COMPLEX_UNIT_SP)
        chooseCard.setOnClickListener { showWorkoutHomeCardDialog(planIndex) }
        box.addView(buttonParams(chooseCard))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val save = actionButton("Salvar treino", green, onGreen)
        save.setOnClickListener {
            saveWorkoutPlanDetails(planIndex, title.textValue(), focus.textValue(), selectedDayIndex)
        }
        row.addView(save, LinearLayout.LayoutParams(0, dp(56), 1f))
        val duplicate = actionButton("Duplicar", surface2, white)
        duplicate.setOnClickListener {
            val updated = plans.toMutableList()
            val copy = plan.copy(id = "custom-" + System.currentTimeMillis(), title = plan.title + " copia")
            updated.add(copy)
            saveWorkoutPlans(updated)
            prefs.edit().putInt("editor_plan", updated.lastIndex).putInt("editor_exercise", 0).apply()
            Toast.makeText(this, "Treino duplicado.", Toast.LENGTH_SHORT).show()
            render()
        }
        row.addView(duplicate, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(row))

        val remove = actionButton("Remover treino", surface2, danger)
        remove.setOnClickListener {
            if (plans.size <= 1) {
                Toast.makeText(this, "Mantenha pelo menos um treino.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val updated = plans.toMutableList()
            updated.removeAt(planIndex)
            saveWorkoutPlans(updated)
            prefs.edit().putInt("editor_plan", 0).putInt("editor_exercise", 0).putInt("selected_plan", 0).apply()
            Toast.makeText(this, "Treino removido.", Toast.LENGTH_SHORT).show()
            render()
        }
        box.addView(buttonParams(remove))
        return box
    }

    private fun exerciseDetailsEditor(): View {
        val planIndex = editorPlanIndex()
        val plan = plans[planIndex]
        val exerciseIndex = editorExerciseIndex(plan)
        val exercise = plan.exercises[exerciseIndex]
        val box = card()
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("EXERCICIOS DO TREINO", green, 13f, true))

        plan.exercises.forEachIndexed { index, item ->
            val active = index == exerciseIndex
            val row = card(if (active) surface3 else surface)
            row.orientation = LinearLayout.VERTICAL
            row.setOnClickListener {
                prefs.edit().putInt("editor_exercise", index).apply()
                render()
            }
            row.addView(label((index + 1).toString() + ". " + item.name, white, 16f, true))
            row.addView(label(item.target + " | descanso " + item.rest, muted, 13f, false))
            box.addView(row)
        }

        val identity = card(surface2)
        identity.orientation = LinearLayout.VERTICAL
        identity.addView(label("EXERCICIO VINCULADO", muted, 11f, true))
        identity.addView(label(exercise.name, white, 18f, true))
        identity.addView(label("Titulo, descricao e GIF vem da aba Exercicios.", muted, 12f, false))
        val replaceActions = LinearLayout(this)
        replaceActions.orientation = LinearLayout.HORIZONTAL
        val replace = actionButton("Trocar pelo catalogo", surface3, green)
        replace.setOnClickListener {
            val excluded = plan.exercises.mapNotNull(ExercisePlan::catalogExerciseId).toMutableSet()
            exercise.catalogExerciseId?.let(excluded::remove)
            showCatalogExercisePicker("Trocar exercicio", excluded) { selected ->
                val exercises = plan.exercises.toMutableList()
                exercises[exerciseIndex] = exercise.copy(
                    name = selected.name,
                    catalogExerciseId = selected.id,
                )
                replacePlanExercises(planIndex, exercises)
                Toast.makeText(this, "Exercicio vinculado ao catalogo.", Toast.LENGTH_SHORT).show()
                render()
            }
        }
        replaceActions.addView(replace, LinearLayout.LayoutParams(0, dp(56), 1f))
        val recommended = actionButton("Troca recomendada", surface3, green)
        recommended.setOnClickListener {
            val currentCatalogExercise = catalogMatchForWorkoutExercise(exercise)
            if (currentCatalogExercise == null) {
                Toast.makeText(this, "Vincule este item ao catalogo primeiro.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val excluded = plan.exercises.mapNotNull(ExercisePlan::catalogExerciseId).toMutableSet()
            exercise.catalogExerciseId?.let(excluded::remove)
            showPlanRecommendedExercisePicker(currentCatalogExercise, excluded) { selected ->
                val exercises = plan.exercises.toMutableList()
                exercises[exerciseIndex] = exercise.copy(
                    name = selected.name,
                    catalogExerciseId = selected.id,
                )
                replacePlanExercises(planIndex, exercises)
                Toast.makeText(this, "Exercicio recomendado aplicado.", Toast.LENGTH_SHORT).show()
                render()
            }
        }
        replaceActions.addView(recommended, LinearLayout.LayoutParams(0, dp(56), 1f).apply {
            marginStart = dp(Mo2Spacing.Sm)
        })
        identity.addView(replaceActions, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(Mo2Spacing.Md)
        })
        box.addView(identity)
        val target = input("Series/reps", exercise.target)
        val rest = input("Descanso", exercise.rest)
        val notes = input("Notas", exercise.notes)
        box.addView(target)
        box.addView(rest)
        box.addView(notes)

        val save = actionButton("Salvar exercicio", green, onGreen)
        save.setOnClickListener {
            saveExerciseDetails(planIndex, exerciseIndex, target.textValue(), rest.textValue(), notes.textValue())
        }
        box.addView(buttonParams(save))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val add = actionButton("Adicionar", surface2, green)
        add.setOnClickListener {
            val excluded = plan.exercises.mapNotNull(ExercisePlan::catalogExerciseId).toSet()
            showCatalogExercisePicker("Adicionar ao treino", excluded) { selected ->
                val exercises = plan.exercises + planExerciseFromCatalog(selected)
                replacePlanExercises(planIndex, exercises)
                prefs.edit().putInt("editor_exercise", exercises.lastIndex).apply()
                Toast.makeText(this, "Exercicio adicionado.", Toast.LENGTH_SHORT).show()
                render()
            }
        }
        row.addView(add, LinearLayout.LayoutParams(0, dp(56), 1f))
        val remove = actionButton("Remover", surface2, danger)
        remove.setOnClickListener {
            if (plan.exercises.size <= 1) {
                Toast.makeText(this, "Mantenha pelo menos um exercicio.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val exercises = plan.exercises.toMutableList()
            exercises.removeAt(exerciseIndex)
            replacePlanExercises(planIndex, exercises)
            prefs.edit().putInt("editor_exercise", exerciseIndex.coerceAtMost(exercises.lastIndex)).apply()
            Toast.makeText(this, "Exercicio removido.", Toast.LENGTH_SHORT).show()
            render()
        }
        row.addView(remove, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(row))
        return box
    }

    private fun showCatalogExercisePicker(
        title: String,
        excludedIds: Set<String>,
        onSelected: (CatalogExercise) -> Unit,
    ) {
        val available = catalog
            .filterNot { it.id in hiddenCatalogIds() || it.id in excludedIds }
            .sortedWith(compareBy<CatalogExercise> { it.muscle }.thenBy { it.name })
        if (available.isEmpty()) {
            Toast.makeText(this, "Nao ha outro exercicio disponivel no catalogo.", Toast.LENGTH_SHORT).show()
            return
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Lg), 0)
        }
        val search = EditText(this).apply {
            hint = "Buscar exercicio ou grupo muscular"
            setTextColor(white)
            setHintTextColor(muted)
            setSingleLine(true)
            background = rounded(surface2, dp(Mo2Radius.Sm), border)
            setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Md), 0)
        }
        val list = ListView(this).apply {
            divider = null
            dividerHeight = dp(Mo2Spacing.Xs)
        }
        var filtered = available
        var adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            filtered.map { it.name + "  |  " + it.muscle },
        )
        list.adapter = adapter
        content.addView(search, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)))
        content.addView(list, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(420)))

        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setView(content)
            .setNegativeButton("Cancelar", null)
            .create()
        list.setOnItemClickListener { _, _, position, _ ->
            filtered.getOrNull(position)?.let(onSelected)
            dialog.dismiss()
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) {
                val query = text?.toString().orEmpty()
                filtered = available.filter { matchesCatalogQuery(it, query) }
                adapter = ArrayAdapter(
                    this@MainActivity,
                    android.R.layout.simple_list_item_1,
                    filtered.map { it.name + "  |  " + it.muscle },
                )
                list.adapter = adapter
            }
            override fun afterTextChanged(text: Editable?) = Unit
        })
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
        }
        dialog.show()
    }

    private fun planExerciseFromCatalog(exercise: CatalogExercise): ExercisePlan {
        return ExercisePlan(
            name = exercise.name,
            target = "3 x 10",
            rest = "60s",
            notes = exercise.technicalCare
                .ifBlank { exercise.description }
                .ifBlank { "Mantenha a execucao controlada." },
            catalogExerciseId = exercise.id,
        )
    }

    private fun showPlanRecommendedExercisePicker(
        exercise: CatalogExercise,
        excludedIds: Set<String>,
        onSelected: (CatalogExercise) -> Unit,
    ) {
        val alternatives = alternativesFor(exercise)
            .filterNot { it.id in excludedIds }
        val preferredId = preferredAlternativeFor(exercise)?.id
        val ordered = (
            alternatives.filter { it.id == preferredId } +
                alternatives.filterNot { it.id == preferredId }
            ).distinctBy(CatalogExercise::id)
        if (ordered.isEmpty()) {
            Toast.makeText(this, "Nenhuma alternativa recomendada disponivel.", Toast.LENGTH_SHORT).show()
            return
        }

        val sheet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Md))
            background = rounded(surface, dp(Mo2Radius.Modal), border)
        }
        sheet.addView(label("TROCA RECOMENDADA", green, 12f, true))
        sheet.addView(label(exercise.name, white, 22f, true))
        sheet.addView(label(
            "Alternativas definidas na biblioteca de Exercicios.",
            muted,
            13f,
            false,
        ))

        val options = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        lateinit var dialog: AlertDialog
        var selectedAlternative = ordered.firstOrNull { it.id == preferredId } ?: ordered.first()
        val optionRows = mutableListOf<Pair<CatalogExercise, LinearLayout>>()

        fun refreshSelection() {
            optionRows.forEach { (alternative, row) ->
                val selected = alternative.id == selectedAlternative.id
                row.background = rounded(
                    if (selected) Mo2Colors.PrimarySoft else surface2,
                    dp(Mo2Radius.Sm),
                    if (selected) green else border,
                )
                row.alpha = if (selected) 1f else 0.84f
            }
        }

        ordered.forEach { alternative ->
            val isPreferred = alternative.id == preferredId
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md))
            row.background = rounded(surface2, dp(Mo2Radius.Sm), if (isPreferred) amber else border)
            row.isClickable = true
            row.isFocusable = true
            row.contentDescription = "Trocar por " + alternative.name
            val text = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            text.addView(label(alternative.name, white, 16f, true))
            val compatibility = Mo2ExerciseAlternativeEngine.compatibilityLabel(
                exercise.toAlternativeProfile(),
                alternative.toAlternativeProfile(),
            )
            text.addView(label(
                compatibility + " | " +
                    Mo2ExerciseCatalogUiRules.equipmentLabel(alternative.name, alternative.equipment),
                if (isPreferred) amber else muted,
                12f,
                isPreferred,
            ))
            row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            if (isPreferred) row.addView(Mo2ActionIconView(this, Mo2ActionIcon.StarFilled, amber), LinearLayout.LayoutParams(dp(22), dp(22)))
            row.addView(Mo2ActionIconView(this, Mo2ActionIcon.ChevronRight, muted), LinearLayout.LayoutParams(dp(22), dp(22)).apply {
                marginStart = dp(Mo2Spacing.Sm)
            })
            row.setOnClickListener {
                selectedAlternative = alternative
                refreshSelection()
                row.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
            optionRows += alternative to row
            options.addView(row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dp(Mo2Spacing.Sm)
            })
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(options)
        }
        sheet.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f,
        ).apply {
            topMargin = dp(Mo2Spacing.Sm)
        })
        refreshSelection()
        val apply = actionButton("Aplicar troca", green, onGreen)
        apply.setOnClickListener {
            dialog.dismiss()
            onSelected(selectedAlternative)
        }
        sheet.addView(apply, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(50),
        ).apply {
            topMargin = dp(Mo2Spacing.Md)
        })
        val cancel = actionButton("Cancelar", surface2, muted)
        cancel.setOnClickListener { dialog.dismiss() }
        sheet.addView(cancel, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(50),
        ).apply {
            topMargin = dp(Mo2Spacing.Sm)
        })

        dialog = AlertDialog.Builder(this).setView(sheet).create()
        showWorkoutBottomSheet(dialog, sheet, 0.78f)
    }

    private fun runningPlanEditor(): View {
        val section = LinearLayout(this)
        section.orientation = LinearLayout.VERTICAL

        val calibration = card()
        calibration.orientation = LinearLayout.VERTICAL
        calibration.addView(label("AJUSTES DA CORRIDA", green, 13f, true))
        calibration.addView(label("Calibre o ciclo inteiro; as edicoes individuais abaixo continuam preservadas.", muted, 14f, false))
        val speed = input("Ajuste de velocidade km/h", prefs.getString("running_speed_offset", "0.0") ?: "0.0")
        val scale = input("Multiplicador de distancia", prefs.getString("running_distance_scale", "1.00") ?: "1.00")
        val start = input("Inicio do ciclo yyyy-mm-dd", prefs.getString("running_plan_start_day", dayKey()) ?: dayKey())
        calibration.addView(speed)
        calibration.addView(scale)
        calibration.addView(start)
        calibration.addView(label("Exemplo: velocidade 0.3 soma 0,3 km/h; distancia 0.90 usa 90% de cada etapa.", muted, 13f, false))

        val save = actionButton("Salvar ajustes da corrida", green, onGreen)
        save.setOnClickListener {
            val speedValue = speed.textValue().replace(',', '.').toDoubleOrNull() ?: 0.0
            val scaleValue = (scale.textValue().replace(',', '.').toDoubleOrNull() ?: 1.0).coerceIn(0.60, 1.40)
            val startDay = start.textValue().trim()
            if (!isValidDayKey(startDay)) {
                Toast.makeText(this, "Use uma data valida no formato yyyy-mm-dd.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            prefs.edit()
                .putString("running_speed_offset", speedValue.coerceIn(-2.0, 2.0).toString())
                .putString("running_distance_scale", scaleValue.toString())
                .putString("running_plan_start_day", startDay)
                .remove("selected_run_id")
                .apply()
            clearActiveRun()
            Toast.makeText(this, "Corrida ajustada.", Toast.LENGTH_SHORT).show()
            render()
        }
        calibration.addView(buttonParams(save))
        section.addView(calibration)

        val effectivePlan = runningPlan
        val availableWeeks = effectivePlan.map { it.week }.distinct().sorted().ifEmpty { listOf(1) }
        val requestedWeek = prefs.getInt("editor_running_week", currentRunningPlanWeek())
        val selectedWeek = availableWeeks.minByOrNull { week -> kotlin.math.abs(week - requestedWeek) } ?: 1
        val weekWorkouts = effectivePlan.filter { it.week == selectedWeek }
        val savedWorkoutId = prefs.getString("editor_running_workout_id", null)
        val selectedWorkout = weekWorkouts.firstOrNull { it.id == savedWorkoutId } ?: weekWorkouts.firstOrNull()

        val selector = card()
        selector.orientation = LinearLayout.VERTICAL
        selector.addView(label("PLANEJAMENTO DE CORRIDA", Mo2Colors.Running, 13f, true))
        selector.addView(label("Escolha a semana e a sessao que deseja alterar.", white, 19f, true))
        val weekScroll = HorizontalScrollView(this)
        weekScroll.isHorizontalScrollBarEnabled = false
        val weekRow = LinearLayout(this)
        weekRow.orientation = LinearLayout.HORIZONTAL
        availableWeeks.forEach { week ->
            val button = pill("Semana " + week, week == selectedWeek, 112, 46)
            button.setOnClickListener {
                prefs.edit()
                    .putInt("editor_running_week", week)
                    .remove("editor_running_workout_id")
                    .putInt("editor_running_stage", 0)
                    .apply()
                render()
            }
            weekRow.addView(button)
        }
        weekScroll.addView(weekRow)
        selector.addView(weekScroll)
        weekWorkouts.forEach { workout ->
            val active = workout.id == selectedWorkout?.id
            val row = LinearLayout(this)
            row.orientation = LinearLayout.VERTICAL
            row.setPadding(dp(14), dp(12), dp(14), dp(12))
            row.background = rounded(if (active) surface3 else surface, dp(Mo2Radius.Md), if (active) Mo2Colors.Running else border)
            row.addView(label(
                weekdayNames()[workout.dayIndex - 1] + " | " + workout.title +
                    (if (workout.isRace) " | PROVA" else ""),
                if (workout.isRace) green else white,
                16f,
                true,
            ))
            row.addView(label(
                formatDayForDisplay(scheduledDayFor(workout)) + " | " + workout.stages.size + " etapas | " +
                    formatKm(totalRunDistance(workout)),
                muted,
                13f,
                false,
            ))
            row.setOnClickListener {
                prefs.edit()
                    .putString("editor_running_workout_id", workout.id)
                    .putInt("editor_running_stage", 0)
                    .apply()
                render()
            }
            val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            params.setMargins(0, dp(8), 0, 0)
            selector.addView(row, params)
        }
        val addWorkout = actionButton("Adicionar corrida nesta semana", surface2, Mo2Colors.Running)
        addWorkout.setOnClickListener { addRunningPlanWorkout(selectedWeek) }
        selector.addView(buttonParams(addWorkout))
        section.addView(selector)

        if (selectedWorkout == null) return section

        val details = card()
        details.orientation = LinearLayout.VERTICAL
        details.addView(label("EDITAR SESSAO", Mo2Colors.Running, 13f, true))
        var selectedDayIndex = selectedWorkout.dayIndex.coerceIn(1, 7)
        val title = input("Nome da corrida", selectedWorkout.title)
        val focus = input("Objetivo", selectedWorkout.focus)
        val description = textArea("Descricao", selectedWorkout.description)
        val week = input("Semana do ciclo", selectedWorkout.week.toString())
        week.inputType = InputType.TYPE_CLASS_NUMBER
        details.addView(title)
        details.addView(focus)
        details.addView(description)
        details.addView(week)
        details.addView(label("DIA DA SEMANA", muted, 12f, true))
        details.addView(weekdaySelector(selectedDayIndex) { dayIndex -> selectedDayIndex = dayIndex })
        val saveWorkout = actionButton("Salvar sessao", green, onGreen)
        saveWorkout.setOnClickListener {
            saveRunningWorkoutDetails(
                selectedWorkout,
                week.textValue(),
                selectedDayIndex,
                title.textValue(),
                focus.textValue(),
                description.textValue(),
            )
        }
        details.addView(buttonParams(saveWorkout))
        val workoutActions = LinearLayout(this)
        workoutActions.orientation = LinearLayout.HORIZONTAL
        val duplicate = actionButton("Duplicar", surface2, white)
        duplicate.setOnClickListener { duplicateRunningPlanWorkout(selectedWorkout) }
        workoutActions.addView(duplicate, LinearLayout.LayoutParams(0, dp(56), 1f))
        val removeWorkout = actionButton("Remover", surface2, danger)
        removeWorkout.setOnClickListener { removeRunningPlanWorkout(selectedWorkout) }
        workoutActions.addView(removeWorkout, LinearLayout.LayoutParams(0, dp(56), 1f))
        details.addView(spacedRow(workoutActions))
        section.addView(details)

        val stages = card()
        stages.orientation = LinearLayout.VERTICAL
        stages.addView(label("ETAPAS", Mo2Colors.Running, 13f, true))
        val selectedStageIndex = prefs.getInt("editor_running_stage", 0).coerceIn(selectedWorkout.stages.indices)
        selectedWorkout.stages.forEachIndexed { index, stage ->
            val active = index == selectedStageIndex
            val stageButton = actionButton(
                (index + 1).toString() + ". " + stage.title + " | " + formatKm(stage.distanceKm) +
                    " | " + formatSpeed(stage.speedKmh) + " | " + formatPaceForSpeed(stage.speedKmh),
                if (active) surface3 else surface,
                if (active) Mo2Colors.Running else white,
            )
            stageButton.gravity = Gravity.START or Gravity.CENTER_VERTICAL
            stageButton.setOnClickListener {
                prefs.edit().putInt("editor_running_stage", index).apply()
                render()
            }
            stages.addView(buttonParams(stageButton))
        }
        val selectedStage = selectedWorkout.stages[selectedStageIndex]
        val stageTitle = input("Nome da etapa", selectedStage.title)
        val distance = input("Distancia km", selectedStage.distanceKm.toString())
        val stageSpeed = input("Velocidade km/h", selectedStage.speedKmh.toString())
        val note = textArea("Orientacao da etapa", selectedStage.note)
        distance.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        stageSpeed.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        stages.addView(stageTitle)
        stages.addView(distance)
        stages.addView(stageSpeed)
        stages.addView(note)
        val saveStage = actionButton("Salvar etapa", green, onGreen)
        saveStage.setOnClickListener {
            saveRunningPlanStage(
                selectedWorkout,
                selectedStageIndex,
                stageTitle.textValue(),
                distance.textValue(),
                stageSpeed.textValue(),
                note.textValue(),
            )
        }
        stages.addView(buttonParams(saveStage))
        val moveRow = LinearLayout(this)
        moveRow.orientation = LinearLayout.HORIZONTAL
        val up = actionButton("Subir", surface2, white)
        up.isEnabled = selectedStageIndex > 0
        up.alpha = if (up.isEnabled) 1f else 0.45f
        up.setOnClickListener { moveRunningPlanStage(selectedWorkout, selectedStageIndex, -1) }
        moveRow.addView(up, LinearLayout.LayoutParams(0, dp(56), 1f))
        val down = actionButton("Descer", surface2, white)
        down.isEnabled = selectedStageIndex < selectedWorkout.stages.lastIndex
        down.alpha = if (down.isEnabled) 1f else 0.45f
        down.setOnClickListener { moveRunningPlanStage(selectedWorkout, selectedStageIndex, 1) }
        moveRow.addView(down, LinearLayout.LayoutParams(0, dp(56), 1f))
        stages.addView(spacedRow(moveRow))
        val stageActions = LinearLayout(this)
        stageActions.orientation = LinearLayout.HORIZONTAL
        val addStage = actionButton("Adicionar etapa", surface2, Mo2Colors.Running)
        addStage.setOnClickListener { addRunningPlanStage(selectedWorkout, selectedStageIndex) }
        stageActions.addView(addStage, LinearLayout.LayoutParams(0, dp(56), 1f))
        val removeStage = actionButton("Remover etapa", surface2, danger)
        removeStage.setOnClickListener { removeRunningPlanStage(selectedWorkout, selectedStageIndex) }
        stageActions.addView(removeStage, LinearLayout.LayoutParams(0, dp(56), 1f))
        stages.addView(spacedRow(stageActions))
        section.addView(stages)
        return section
    }

    private fun addRunningPlanWorkout(week: Int) {
        val workout = RunningWorkout(
            id = "custom-run-" + System.currentTimeMillis(),
            week = week.coerceIn(1, Mo2PersonalPlanRules.MaxRunningPlanWeeks),
            dayName = "Segunda",
            dayIndex = 1,
            title = "Nova corrida",
            focus = "Objetivo da sessao",
            description = "Edite o dia e as etapas antes de iniciar.",
            stages = listOf(RunningStage("Etapa 1", 1.0, 7.0, "Ritmo confortavel.")),
            scheduledDate = scheduledDateForWeekAndDay(week, 1),
            cycleId = prefs.getString("running_plan_cycle_id", "").orEmpty(),
        )
        saveRunningPlan(runningPlan + workout)
        prefs.edit()
            .putInt("editor_running_week", workout.week)
            .putString("editor_running_workout_id", workout.id)
            .putInt("editor_running_stage", 0)
            .apply()
        Toast.makeText(this, "Corrida adicionada ao plano.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun saveRunningWorkoutDetails(
        workout: RunningWorkout,
        weekRaw: String,
        dayIndex: Int,
        titleRaw: String,
        focusRaw: String,
        descriptionRaw: String,
    ) {
        val week = weekRaw.toIntOrNull()?.coerceIn(1, Mo2PersonalPlanRules.MaxRunningPlanWeeks)
        if (week == null || titleRaw.isBlank()) {
            Toast.makeText(this, "Informe semana e nome validos.", Toast.LENGTH_SHORT).show()
            return
        }
        val updatedWorkout = workout.copy(
            week = week,
            dayIndex = dayIndex.coerceIn(1, 7),
            dayName = weekdayNames()[dayIndex.coerceIn(1, 7) - 1],
            title = titleRaw.trim(),
            focus = focusRaw.trim().ifBlank { "Treino de corrida" },
            description = descriptionRaw.trim(),
            scheduledDate = scheduledDateForWeekAndDay(week, dayIndex),
        )
        replaceRunningPlanWorkout(updatedWorkout)
        clearRunningScheduleOverrideSilently(workout.id)
        prefs.edit().putInt("editor_running_week", week).putString("editor_running_workout_id", workout.id).apply()
        Toast.makeText(this, "Sessao de corrida salva.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun duplicateRunningPlanWorkout(workout: RunningWorkout) {
        val copy = workout.copy(id = "custom-run-" + System.currentTimeMillis(), title = workout.title + " copia")
        saveRunningPlan(runningPlan + copy)
        prefs.edit().putString("editor_running_workout_id", copy.id).putInt("editor_running_stage", 0).apply()
        Toast.makeText(this, "Sessao duplicada.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun removeRunningPlanWorkout(workout: RunningWorkout) {
        if (runningPlan.size <= 1) {
            Toast.makeText(this, "Mantenha pelo menos uma corrida no plano.", Toast.LENGTH_SHORT).show()
            return
        }
        val wasActive = prefs.getString("running_active_id", "") == workout.id
        val updated = runningPlan.filterNot { it.id == workout.id }
        saveRunningPlan(updated)
        clearRunningScheduleOverrideSilently(workout.id)
        if (wasActive) clearActiveRun()
        prefs.edit().remove("editor_running_workout_id").putInt("editor_running_stage", 0).apply()
        Toast.makeText(this, "Sessao removida; o historico foi preservado.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun saveRunningPlanStage(
        workout: RunningWorkout,
        stageIndex: Int,
        titleRaw: String,
        distanceRaw: String,
        speedRaw: String,
        noteRaw: String,
    ) {
        val distance = distanceRaw.replace(',', '.').toDoubleOrNull()
        val speed = speedRaw.replace(',', '.').toDoubleOrNull()
        if (titleRaw.isBlank() || distance == null || distance <= 0.0 || speed == null || speed !in 1.0..30.0) {
            Toast.makeText(this, "Revise nome, distancia e velocidade da etapa.", Toast.LENGTH_SHORT).show()
            return
        }
        val stages = workout.stages.toMutableList()
        stages[stageIndex] = RunningStage(titleRaw.trim(), roundKm(distance), roundSpeed(speed), noteRaw.trim())
        replaceRunningPlanWorkout(workout.copy(stages = stages))
        Toast.makeText(this, "Etapa salva.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun addRunningPlanStage(workout: RunningWorkout, afterIndex: Int) {
        val stages = workout.stages.toMutableList()
        val source = stages.getOrNull(afterIndex) ?: RunningStage("Etapa", 1.0, 7.0, "")
        val insertAt = (afterIndex + 1).coerceIn(0, stages.size)
        stages.add(insertAt, source.copy(title = "Nova etapa"))
        replaceRunningPlanWorkout(workout.copy(stages = stages))
        prefs.edit().putInt("editor_running_stage", insertAt).apply()
        Toast.makeText(this, "Etapa adicionada.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun removeRunningPlanStage(workout: RunningWorkout, stageIndex: Int) {
        if (workout.stages.size <= 1) {
            Toast.makeText(this, "Mantenha pelo menos uma etapa.", Toast.LENGTH_SHORT).show()
            return
        }
        val stages = workout.stages.toMutableList()
        stages.removeAt(stageIndex)
        replaceRunningPlanWorkout(workout.copy(stages = stages))
        prefs.edit().putInt("editor_running_stage", stageIndex.coerceAtMost(stages.lastIndex)).apply()
        Toast.makeText(this, "Etapa removida.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun moveRunningPlanStage(workout: RunningWorkout, stageIndex: Int, direction: Int) {
        val target = stageIndex + direction
        if (target !in workout.stages.indices) return
        val stages = workout.stages.toMutableList()
        val moved = stages.removeAt(stageIndex)
        stages.add(target, moved)
        replaceRunningPlanWorkout(workout.copy(stages = stages))
        prefs.edit().putInt("editor_running_stage", target).apply()
        render()
    }

    private fun replaceRunningPlanWorkout(updatedWorkout: RunningWorkout) {
        val updated = runningPlan.toMutableList()
        val index = updated.indexOfFirst { it.id == updatedWorkout.id }
        if (index < 0) return
        updated[index] = updatedWorkout
        saveRunningPlan(updated)
        if (activeRunningWorkout()?.id == updatedWorkout.id) clearActiveRun()
        selectedRunId = updatedWorkout.id
        prefs.edit().putString("selected_run_id", updatedWorkout.id).apply()
    }

    private fun clearRunningScheduleOverrideSilently(workoutId: String) {
        val overrides = safeObject("running_schedule_overrides")
        if (!overrides.has(workoutId)) return
        overrides.remove(workoutId)
        prefs.edit().putString("running_schedule_overrides", overrides.toString()).apply()
    }

    private fun planEditorResetPanel(): View {
        val box = card()
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("RESTAURAR PADRAO", green, 13f, true))
        box.addView(label("Volta ao preset da prova de 5 km. O historico nao e apagado.", muted, 14f, false))
        val reset = actionButton("Restaurar plano padrao", surface2, danger)
        reset.setOnClickListener {
            val editor = prefs.edit()
                .remove("custom_workout_plans")
                .remove("custom_running_plan")
                .remove("running_schedule_overrides")
                .remove("editor_running_workout_id")
                .remove("editor_running_week")
                .remove("editor_running_stage")
                .putString("active_plan_preset", Mo2FiveKmPlan.PresetId)
                .putString("running_plan_start_day", Mo2FiveKmPlan.StartDay)
                .putString("running_plan_race_day", Mo2FiveKmPlan.RaceDay)
                .putString("running_plan_cycle_id", Mo2FiveKmPlan.CycleId)
                .putString("running_plan_cycle_name", Mo2FiveKmPlan.CycleName)
                .putString("running_plan_target_distance_km", Mo2FiveKmPlan.TargetDistanceKm.toString())
                .putLong("running_goal_5k_seconds", Mo2FiveKmPlan.TargetSeconds)
                .putString("running_speed_offset", "0.0")
                .putString("running_distance_scale", "1.0")
                .putInt("editor_plan", 0)
                .putInt("editor_exercise", 0)
                .putInt("selected_plan", 0)
                .putInt("selected_exercise", 0)
                .putString("selected_run_id", Mo2FiveKmPlan.runningWorkouts().first().id)
            clearActiveRunState(editor)
            editor.apply()
            Toast.makeText(this, "Plano padrao restaurado.", Toast.LENGTH_SHORT).show()
            render()
        }
        box.addView(buttonParams(reset))
        return box
    }

    private fun renderHistory(root: LinearLayout) {
        val strengthLogs = filteredStrengthHistory()
        val strengthSessions = filteredStrengthSessionHistory()
        val strengthActivities = strengthHistoryActivities(strengthLogs, strengthSessions)
        val runs = filteredRunHistory()
        root.addView(historyStableSummaryPanel(strengthLogs, strengthActivities, runs))
        root.addView(historyTypeSelectorPanel())
        root.addView(historyCalendarPanel())
        root.addView(historyAdvancedFiltersButton())
        if (prefs.getBoolean("history_filters_open", false)) root.addView(historyFilterPanel())
        root.addView(historyMetricsPanel(strengthLogs, strengthActivities, runs))
        val trendPanel = historyTrendPanel(strengthLogs, runs)
        root.addView(trendPanel)
        if (requestedSection == "trend") pageScrollTarget = trendPanel
        val recordsPanel = historyPersonalRecordsPanel()
        root.addView(recordsPanel)
        if (requestedSection == "records") pageScrollTarget = recordsPanel
        val activityPanel = historyActivityPanel(strengthActivities, runs)
        root.addView(activityPanel)
        if (requestedSection == "activity") pageScrollTarget = activityPanel
        if (strengthLogs.isNotEmpty()) root.addView(exerciseEvolutionPanel(strengthLogs))

        val export = actionButton("Copiar exportacao completa", green, onGreen)
        export.setOnClickListener { exportToClipboard() }
        root.addView(buttonParams(export))
    }

    private fun historyStableSummaryPanel(
        strengthLogs: List<JSONObject>,
        strengthActivities: List<HistoryActivity>,
        runs: List<JSONObject>,
    ): View {
        val volume = strengthLogs.sumOf { it.optDouble("load") * it.optInt("reps") }.roundToInt()
        val distance = roundKm(runs.sumOf { it.optDouble("distance") })
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("HISTORICO V12", green, 13f, true))
        box.addView(label("Registros locais editaveis", white, 24f, true))
        box.addView(label("Use esta tela para revisar, corrigir ou excluir o que ficou salvo no celular.", muted, 14f, false))

        val metrics = LinearLayout(this)
        metrics.orientation = LinearLayout.HORIZONTAL
        metrics.addView(compactMetric("Treinos", strengthActivities.size.toString()), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(compactMetric("Volume", volume.toString() + " kg"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(compactMetric("Corrida", formatKm(distance)), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(spacedRow(metrics))
        box.addView(label("Filtro atual: " + historyFilterSummary(), muted, 13f, false))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val activity = actionButton("Atividades", surface2, white)
        activity.setOnClickListener {
            requestedSection = "activity"
            render()
        }
        row.addView(activity, LinearLayout.LayoutParams(0, dp(56), 1f))
        val export = actionButton("Backup", surface2, green)
        export.setOnClickListener { exportToClipboard() }
        row.addView(export, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(row))
        return box
    }

    private fun historyFilterSummary(): String {
        val type = when (prefs.getString("history_type", "all") ?: "all") {
            "run" -> "corrida"
            "strength" -> "musculacao"
            else -> "todos"
        }
        val from = prefs.getString("history_from", "").orEmpty()
        val to = prefs.getString("history_to", "").orEmpty()
        val query = prefs.getString("history_query", "").orEmpty()
        val period = when {
            from.isNotBlank() && to.isNotBlank() -> from + " ate " + to
            from.isNotBlank() -> "desde " + from
            to.isNotBlank() -> "ate " + to
            else -> "sem periodo fixo"
        }
        return type + " | " + period + if (query.isNotBlank()) " | busca: " + query else ""
    }

    private fun historyTypeSelectorPanel(): View {
        val selected = prefs.getString("history_type", "all") ?: "all"
        val box = card(surface2)
        box.orientation = LinearLayout.HORIZONTAL
        listOf(
            Pair("all", "Todos"),
            Pair("run", "Corrida"),
            Pair("strength", "Musculacao"),
        ).forEachIndexed { index, item ->
            val active = selected == item.first
            val button = actionButton(item.second, if (active) green else surface2, if (active) onGreen else white)
            button.textSize = 14f
            button.isSingleLine = true
            button.setPadding(dp(4), 0, dp(4), 0)
            button.setOnClickListener {
                prefs.edit().putString("history_type", item.first).apply()
                render()
            }
            val params = LinearLayout.LayoutParams(0, dp(56), 1f)
            params.setMargins(if (index == 0) 0 else dp(6), 0, 0, 0)
            box.addView(button, params)
        }
        return box
    }

    private fun historyCalendarPanel(): View {
        val month = historyCalendarMonth()
        val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(month.time)
        val locale = Locale("pt", "BR")
        val rawTitle = SimpleDateFormat("MMMM yyyy", locale).format(month.time)
        val monthTitle = rawTitle.substring(0, 1).uppercase(locale) + rawTitle.substring(1)
        val selectedDay = prefs.getString("history_calendar_day", "").orEmpty()
        val today = dayKey()
        val activities = historyCalendarActivities()

        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("CALENDARIO DE ATIVIDADES", green, 13f, true))

        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        val previous = actionButton("<", surface, white)
        previous.contentDescription = "Mes anterior"
        previous.setOnClickListener { shiftHistoryCalendarMonth(-1) }
        header.addView(previous, LinearLayout.LayoutParams(dp(48), dp(48)))
        val title = label(monthTitle, white, 20f, true)
        title.gravity = Gravity.CENTER
        header.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val next = actionButton(">", surface, white)
        next.contentDescription = "Proximo mes"
        next.setOnClickListener { shiftHistoryCalendarMonth(1) }
        header.addView(next, LinearLayout.LayoutParams(dp(48), dp(48)))
        box.addView(spacedRow(header))

        val weekdays = LinearLayout(this)
        weekdays.orientation = LinearLayout.HORIZONTAL
        listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sab", "Dom").forEach { weekday ->
            val view = label(weekday, muted, 11f, true)
            view.gravity = Gravity.CENTER
            weekdays.addView(view, LinearLayout.LayoutParams(0, dp(30), 1f))
        }
        box.addView(weekdays)

        val firstDayOffset = (month.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val daysInMonth = month.getActualMaximum(Calendar.DAY_OF_MONTH)
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        repeat(6) { rowIndex ->
            val week = LinearLayout(this)
            week.orientation = LinearLayout.HORIZONTAL
            repeat(7) { columnIndex ->
                val dayNumber = rowIndex * 7 + columnIndex - firstDayOffset + 1
                if (dayNumber in 1..daysInMonth) {
                    val dayCalendar = month.clone() as Calendar
                    dayCalendar.set(Calendar.DAY_OF_MONTH, dayNumber)
                    val dateKey = formatter.format(dayCalendar.time)
                    val cell = historyCalendarDayCell(
                        dayNumber = dayNumber,
                        dateKey = dateKey,
                        summary = activities[dateKey] ?: HistoryCalendarSummary(),
                        selected = selectedDay == dateKey,
                        today = today == dateKey,
                    )
                    week.addView(cell, LinearLayout.LayoutParams(0, dp(56), 1f))
                } else {
                    week.addView(View(this), LinearLayout.LayoutParams(0, dp(56), 1f))
                }
            }
            box.addView(week)
        }

        val monthActivities = activities.filterKeys { it.startsWith(monthKey) }.values
        val monthMetrics = LinearLayout(this)
        monthMetrics.orientation = LinearLayout.HORIZONTAL
        monthMetrics.addView(
            compactMetric("Treinos", monthActivities.sumOf { it.strengthWorkouts }.toString()),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        monthMetrics.addView(
            compactMetric("Corridas", monthActivities.sumOf { it.runs }.toString()),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        monthMetrics.addView(
            compactMetric("Distancia", formatKm(monthActivities.sumOf { it.runningDistance })),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        box.addView(spacedRow(monthMetrics))

        box.addView(label("PERIODO RAPIDO", muted, 12f, true))
        val periods = LinearLayout(this)
        periods.orientation = LinearLayout.HORIZONTAL
        listOf(Pair(30, "30 dias"), Pair(90, "90 dias"), Pair(0, "Tudo")).forEachIndexed { index, period ->
            val days = period.first.takeIf { it > 0 }
            val active = historyQuickPeriodActive(days)
            val button = actionButton(period.second, if (active) green else surface, if (active) onGreen else white)
            button.setOnClickListener { applyHistoryQuickPeriod(days) }
            val params = LinearLayout.LayoutParams(0, dp(56), 1f)
            params.setMargins(if (index == 0) 0 else dp(6), dp(8), 0, 0)
            periods.addView(button, params)
        }
        box.addView(periods)

        val calendarActions = LinearLayout(this)
        calendarActions.orientation = LinearLayout.HORIZONTAL
        val currentMonth = actionButton("Mes atual", surface, white)
        currentMonth.setOnClickListener { showCurrentHistoryMonth() }
        calendarActions.addView(currentMonth, LinearLayout.LayoutParams(0, dp(56), 1f))
        if (selectedDay.isNotBlank()) {
            val clearDay = actionButton("Limpar dia", surface, muted)
            clearDay.setOnClickListener { clearHistoryCalendarDay() }
            calendarActions.addView(clearDay, LinearLayout.LayoutParams(0, dp(56), 1f))
            box.addView(label("Dia selecionado: " + selectedDay, green, 13f, true))
        }
        box.addView(spacedRow(calendarActions))
        box.addView(label("Verde indica musculacao; azul indica corrida. Toque em um dia para filtrar.", muted, 12f, false))
        return box
    }

    private fun historyCalendarDayCell(
        dayNumber: Int,
        dateKey: String,
        summary: HistoryCalendarSummary,
        selected: Boolean,
        today: Boolean,
    ): View {
        val cell = LinearLayout(this)
        cell.orientation = LinearLayout.VERTICAL
        cell.gravity = Gravity.CENTER
        cell.setPadding(dp(2), dp(3), dp(2), dp(3))
        cell.background = rounded(
            if (selected) surface else if (today) surface2 else surface3,
            dp(Mo2Radius.Sm),
            if (selected) green else if (today) border else null,
        )
        cell.isClickable = true
        cell.isFocusable = true

        val number = label(dayNumber.toString(), if (selected || today) green else white, 13f, selected || today)
        number.gravity = Gravity.CENTER
        cell.addView(number, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        val markers = LinearLayout(this)
        markers.orientation = LinearLayout.HORIZONTAL
        markers.gravity = Gravity.CENTER
        if (summary.strengthWorkouts > 0) {
            val marker = View(this)
            marker.background = rounded(green, dp(Mo2Radius.Pill))
            markers.addView(marker, LinearLayout.LayoutParams(dp(6), dp(6)))
        }
        if (summary.runs > 0) {
            val marker = View(this)
            marker.background = rounded(Mo2Colors.Running, dp(Mo2Radius.Pill))
            val params = LinearLayout.LayoutParams(dp(6), dp(6))
            params.setMargins(if (summary.strengthWorkouts > 0) dp(3) else 0, 0, 0, 0)
            markers.addView(marker, params)
        }
        cell.addView(markers, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(9)))

        cell.contentDescription = dateKey + ", " + summary.strengthWorkouts + " treinos de musculacao, " +
            summary.runs + " corridas"
        cell.setOnClickListener { selectHistoryCalendarDay(dateKey) }
        return cell
    }

    private fun historyCalendarActivities(): Map<String, HistoryCalendarSummary> {
        val selectedType = prefs.getString("history_type", "all") ?: "all"
        val result = linkedMapOf<String, HistoryCalendarSummary>()
        if (selectedType != "run") {
            val workoutKeys = linkedSetOf<String>()
            val sets = allLogs()
            for (index in 0 until sets.length()) {
                val item = sets.getJSONObject(index)
                val day = item.optString("day")
                if (!isValidHistoryDay(day)) continue
                val summary = result.getOrPut(day) { HistoryCalendarSummary() }
                summary.strengthSets += 1
                workoutKeys.add(strengthHistoryKey(day, item.optString("plan", "Treino")))
            }
            val sessions = strengthSessionLogs()
            for (index in 0 until sessions.length()) {
                val item = sessions.getJSONObject(index)
                val day = item.optString("day")
                if (!isValidHistoryDay(day)) continue
                workoutKeys.add(strengthHistoryKey(day, item.optString("plan_title", "Treino")))
            }
            workoutKeys.forEach { key ->
                val day = key.substringBefore("::")
                result.getOrPut(day) { HistoryCalendarSummary() }.strengthWorkouts += 1
            }
        }
        if (selectedType != "strength") {
            val runs = runLogs()
            for (index in 0 until runs.length()) {
                val item = runs.getJSONObject(index)
                val day = item.optString("day")
                if (!isValidHistoryDay(day)) continue
                val summary = result.getOrPut(day) { HistoryCalendarSummary() }
                summary.runs += 1
                summary.runningDistance += item.optDouble("distance")
            }
        }
        return result
    }

    private fun historyCalendarMonth(): Calendar {
        val stored = prefs.getString("history_calendar_month", "").orEmpty()
        val parser = SimpleDateFormat("yyyy-MM", Locale.US)
        parser.isLenient = false
        val calendar = Calendar.getInstance()
        val parsed = try {
            if (stored.isBlank()) null else parser.parse(stored)
        } catch (_: Exception) {
            null
        }
        if (parsed != null) calendar.time = parsed
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar
    }

    private fun shiftHistoryCalendarMonth(delta: Int) {
        val month = historyCalendarMonth()
        month.add(Calendar.MONTH, delta)
        prefs.edit()
            .putString("history_calendar_month", SimpleDateFormat("yyyy-MM", Locale.US).format(month.time))
            .apply()
        render()
    }

    private fun showCurrentHistoryMonth() {
        prefs.edit()
            .putString("history_calendar_month", SimpleDateFormat("yyyy-MM", Locale.US).format(Date()))
            .apply()
        render()
    }

    private fun selectHistoryCalendarDay(day: String) {
        prefs.edit()
            .putString("history_calendar_day", day)
            .putString("history_calendar_month", day.take(7))
            .putString("history_from", day)
            .putString("history_to", day)
            .apply()
        render()
    }

    private fun clearHistoryCalendarDay() {
        val selected = prefs.getString("history_calendar_day", "").orEmpty()
        val editor = prefs.edit().remove("history_calendar_day")
        if (prefs.getString("history_from", "") == selected && prefs.getString("history_to", "") == selected) {
            editor.remove("history_from").remove("history_to")
        }
        editor.apply()
        render()
    }

    private fun historyQuickPeriodActive(days: Int?): Boolean {
        if (prefs.getString("history_calendar_day", "").orEmpty().isNotBlank()) return false
        val from = prefs.getString("history_from", "").orEmpty()
        val to = prefs.getString("history_to", "").orEmpty()
        if (days == null) return from.isBlank() && to.isBlank()
        return from == historyDateOffset(-(days - 1)) && to == dayKey()
    }

    private fun applyHistoryQuickPeriod(days: Int?) {
        val editor = prefs.edit().remove("history_calendar_day")
        if (days == null) {
            editor.remove("history_from").remove("history_to")
        } else {
            editor.putString("history_from", historyDateOffset(-(days - 1))).putString("history_to", dayKey())
        }
        editor.apply()
        render()
    }

    private fun historyDateOffset(days: Int): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, days)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
    }

    private fun historyAdvancedFiltersButton(): View {
        val open = prefs.getBoolean("history_filters_open", false)
        val button = actionButton(if (open) "Ocultar filtros avancados" else "Filtros avancados", surface, muted)
        button.setOnClickListener {
            prefs.edit().putBoolean("history_filters_open", !open).apply()
            render()
        }
        return buttonParams(button)
    }

    private fun historyFilterPanel(): View {
        val box = card(surface)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("FILTROS AVANCADOS", green, 13f, true))
        val from = input("De yyyy-mm-dd", prefs.getString("history_from", "") ?: "")
        val to = input("Ate yyyy-mm-dd", prefs.getString("history_to", "") ?: "")
        val query = input("Buscar exercicio, treino ou observacao", prefs.getString("history_query", "") ?: "")
        box.addView(from)
        box.addView(to)
        box.addView(query)

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val apply = actionButton("Aplicar", green, onGreen)
        apply.setOnClickListener {
            hideKeyboard()
            val fromValue = from.textValue().trim()
            val toValue = to.textValue().trim()
            if ((fromValue.isNotBlank() && !isValidHistoryDay(fromValue)) ||
                (toValue.isNotBlank() && !isValidHistoryDay(toValue))) {
                Toast.makeText(this, "Use datas validas no formato yyyy-mm-dd.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (fromValue.isNotBlank() && toValue.isNotBlank() && fromValue > toValue) {
                Toast.makeText(this, "A data inicial deve vir antes da data final.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            prefs.edit()
                .putString("history_from", fromValue)
                .putString("history_to", toValue)
                .putString("history_query", query.textValue().trim())
                .remove("history_calendar_day")
                .apply()
            render()
        }
        row.addView(apply, LinearLayout.LayoutParams(0, dp(56), 1f))
        val clear = actionButton("Limpar", surface2, white)
        clear.setOnClickListener {
            hideKeyboard()
            prefs.edit()
                .remove("history_from")
                .remove("history_to")
                .remove("history_query")
                .remove("history_calendar_day")
                .putString("history_type", "all")
                .apply()
            render()
        }
        row.addView(clear, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(row))
        return box
    }

    private fun historyMetricsPanel(
        strengthLogs: List<JSONObject>,
        strengthActivities: List<HistoryActivity>,
        runs: List<JSONObject>,
    ): View {
        val volume = strengthLogs.sumOf { it.optDouble("load") * it.optInt("reps") }.roundToInt()
        val runDistance = runs.sumOf { it.optDouble("distance") }
        val bestLoad = strengthLogs.maxOfOrNull { it.optDouble("load") } ?: 0.0
        val activities = strengthActivities.size + runs.size
        val activeDays = (strengthActivities.map { it.item.optString("day") } + runs.map { it.optString("day") })
            .filter { it.isNotBlank() }
            .toSet()
            .size
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("RESUMO DO FILTRO", green, 13f, true))
        box.addView(label(activities.toString() + " atividades", white, 26f, true))
        box.addView(label(activeDays.toString() + " dias com registro", muted, 14f, false))

        val metrics = LinearLayout(this)
        metrics.orientation = LinearLayout.HORIZONTAL
        metrics.addView(compactMetric("Series", strengthLogs.size.toString()), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(compactMetric("Volume", volume.toString() + " kg"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(compactMetric("Corrida", formatKm(runDistance)), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(spacedRow(metrics))
        if (bestLoad > 0.0) box.addView(label("Maior carga no filtro: " + formatLoad(bestLoad), muted, 13f, false))
        return box
    }

    private fun historyTrendPanel(
        strengthLogs: List<JSONObject>,
        runs: List<JSONObject>,
    ): View {
        val points = historyWeekPoints(strengthLogs, runs)
        val selectedType = prefs.getString("history_type", "all") ?: "all"
        val box = card(surface2)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("EVOLUCAO EM 8 SEMANAS", green, 13f, true))
        box.addView(label("Volume e distancia acompanham os filtros ativos.", muted, 13f, false))

        val legend = LinearLayout(this)
        legend.orientation = LinearLayout.HORIZONTAL
        if (selectedType != "run") {
            legend.addView(
                historyLegendItem("Volume de musculacao", green),
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
            )
        }
        if (selectedType != "strength") {
            legend.addView(
                historyLegendItem("Distancia corrida", Mo2Colors.Running),
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
            )
        }
        box.addView(spacedRow(legend))

        val chart = Mo2HistoryChartView(this, points)
        val chartParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(210))
        chartParams.setMargins(0, dp(8), 0, dp(8))
        box.addView(chart, chartParams)

        val maxVolume = points.maxOfOrNull { it.strengthVolume } ?: 0.0
        val maxDistance = points.maxOfOrNull { it.runningDistance } ?: 0.0
        val scaleParts = mutableListOf<String>()
        if (selectedType != "run") scaleParts.add("volume ate " + maxVolume.roundToInt() + " kg")
        if (selectedType != "strength") scaleParts.add("corrida ate " + formatKm(maxDistance))
        box.addView(label("Escalas independentes: " + scaleParts.joinToString(" | "), muted, 12f, false))

        val current = points.lastOrNull()
        val previous = points.getOrNull(points.lastIndex - 1)
        if (current != null && previous != null) {
            if (selectedType != "run") {
                box.addView(historyTrendComparison("Musculacao", current.strengthVolume, previous.strengthVolume, true, green))
            }
            if (selectedType != "strength") {
                box.addView(historyTrendComparison("Corrida", current.runningDistance, previous.runningDistance, false, Mo2Colors.Running))
            }
        }
        return box
    }

    private fun historyLegendItem(text: String, color: Int): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val swatch = View(this)
        swatch.background = rounded(color, dp(Mo2Radius.Pill))
        row.addView(swatch, LinearLayout.LayoutParams(dp(10), dp(10)))
        val title = label(text, white, 12f, true)
        title.setPadding(dp(6), 0, 0, 0)
        row.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        return row
    }

    private fun historyTrendComparison(
        title: String,
        current: Double,
        previous: Double,
        volume: Boolean,
        color: Int,
    ): TextView {
        val currentText = if (volume) current.roundToInt().toString() + " kg" else formatKm(current)
        val change = when {
            current <= 0.0 && previous <= 0.0 -> "sem registro nesta semana"
            previous <= 0.0 -> "novo registro nesta semana"
            else -> {
                val percent = (((current - previous) / previous) * 100.0).roundToInt()
                (if (percent > 0) "+" else "") + percent + "% contra a semana anterior"
            }
        }
        return label(title + ": " + currentText + " | " + change, color, 13f, true)
    }

    private fun historyWeekPoints(
        strengthLogs: List<JSONObject>,
        runs: List<JSONObject>,
    ): List<Mo2HistoryPoint> {
        val monday = Calendar.getInstance()
        monday.set(Calendar.HOUR_OF_DAY, 0)
        monday.set(Calendar.MINUTE, 0)
        monday.set(Calendar.SECOND, 0)
        monday.set(Calendar.MILLISECOND, 0)
        monday.add(Calendar.DAY_OF_YEAR, -((monday.get(Calendar.DAY_OF_WEEK) + 5) % 7))
        val dayFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFormatter = SimpleDateFormat("dd/MM", Locale("pt", "BR"))

        return (7 downTo 0).map { weeksAgo ->
            val start = monday.clone() as Calendar
            start.add(Calendar.DAY_OF_YEAR, -weeksAgo * 7)
            val end = start.clone() as Calendar
            end.add(Calendar.DAY_OF_YEAR, 6)
            val from = dayFormatter.format(start.time)
            val to = dayFormatter.format(end.time)
            val volume = strengthLogs
                    .filter { item ->
                        item.optString("day").let { day -> day >= from && day <= to }
                    }
                .sumOf { it.optDouble("load") * it.optInt("reps") }
            val distance = runs
                .filter { it.optString("day") in from..to }
                .sumOf { it.optDouble("distance") }
            Mo2HistoryPoint(labelFormatter.format(start.time), volume, distance)
        }
    }

    private fun historyPersonalRecordsPanel(): View {
        val selectedType = prefs.getString("history_type", "all") ?: "all"
        val strengthLogs = historyJsonItems(allLogs()).filter { it.optDouble("load") > 0.0 && it.optInt("reps") > 0 }
        val runs = historyJsonItems(runLogs()).filter { it.optDouble("distance") > 0.0 }
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("RECORDES PESSOAIS", green, 13f, true))
        box.addView(label("Melhores marcas de todo o historico, sem limitar pelo periodo selecionado.", muted, 13f, false))

        var hasRecord = false
        if (selectedType != "run" && strengthLogs.isNotEmpty()) {
            hasRecord = true
            val maxLoad = strengthLogs.maxByOrNull { it.optDouble("load") }
            val bestEstimated = strengthLogs.maxByOrNull { estimatedOneRepMax(it) }
            if (maxLoad != null) {
                box.addView(historyRecordRow(
                    title = "Maior carga",
                    value = formatLoad(maxLoad.optDouble("load")),
                    detail = maxLoad.optString("exercise", "Exercicio") + " | " + maxLoad.optInt("reps") + " reps | " + maxLoad.optString("day"),
                    color = green,
                ))
            }
            if (bestEstimated != null) {
                box.addView(historyRecordRow(
                    title = "Melhor e1RM estimado",
                    value = formatLoad(estimatedOneRepMax(bestEstimated)),
                    detail = bestEstimated.optString("exercise", "Exercicio") + " | formula de Epley pela melhor serie",
                    color = green,
                ))
            }

            box.addView(label("MELHORES POR EXERCICIO", muted, 12f, true))
            strengthLogs
                .groupBy { it.optString("exercise", "Exercicio") }
                .mapValues { entry -> entry.value.maxByOrNull { estimatedOneRepMax(it) }!! }
                .entries
                .sortedByDescending { estimatedOneRepMax(it.value) }
                .take(5)
                .forEach { entry ->
                    val item = entry.value
                    box.addView(label(
                        entry.key + ": e1RM " + formatLoad(estimatedOneRepMax(item)) +
                            " | serie " + formatLoad(item.optDouble("load")) + " x " + item.optInt("reps"),
                        white,
                        13f,
                        true,
                    ))
                }
        }

        if (selectedType != "strength" && runs.isNotEmpty()) {
            hasRecord = true
            val longest = runs.maxByOrNull { it.optDouble("distance") }
            val fastest = runs
                .filter { it.optDouble("distance") >= 1.0 && historyRunPaceSeconds(it) > 0L }
                .minByOrNull { historyRunPaceSeconds(it) }
            if (longest != null) {
                box.addView(historyRecordRow(
                    title = "Corrida mais longa",
                    value = formatKm(longest.optDouble("distance")),
                    detail = longest.optString("workout_title", "Corrida") + " | " + longest.optString("day"),
                    color = Mo2Colors.Running,
                ))
            }
            if (fastest != null) {
                box.addView(historyRecordRow(
                    title = "Melhor ritmo (minimo 1 km)",
                    value = formatPaceSeconds(historyRunPaceSeconds(fastest)),
                    detail = formatKm(fastest.optDouble("distance")) + " | " + fastest.optString("day"),
                    color = Mo2Colors.Running,
                ))
            } else if (runs.any { it.optDouble("distance") >= 1.0 }) {
                box.addView(label(
                    "Melhor ritmo indisponivel: o registro precisa ter duracao ou velocidade plausivel.",
                    muted,
                    13f,
                    false,
                ))
            }
        }

        if (!hasRecord) {
            box.addView(label("Registre cargas ou corridas para liberar seus recordes pessoais.", muted, 14f, false))
        }
        return box
    }

    private fun historyRecordRow(
        title: String,
        value: String,
        detail: String,
        color: Int,
    ): View {
        val wrap = LinearLayout(this)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.setPadding(0, dp(10), 0, dp(8))
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val marker = View(this)
        marker.background = rounded(color, dp(Mo2Radius.Pill))
        row.addView(marker, LinearLayout.LayoutParams(dp(4), dp(54)))
        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        text.setPadding(dp(10), 0, dp(8), 0)
        text.addView(label(title, white, 15f, true))
        text.addView(label(detail, muted, 12f, false))
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val valueView = label(value, color, 18f, true)
        valueView.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        row.addView(valueView)
        wrap.addView(row)
        val divider = View(this)
        divider.setBackgroundColor(border)
        val dividerParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
        dividerParams.setMargins(dp(14), dp(8), 0, 0)
        wrap.addView(divider, dividerParams)
        return wrap
    }

    private fun historyJsonItems(items: JSONArray): List<JSONObject> {
        return (0 until items.length()).map { index -> items.getJSONObject(index) }
    }

    private fun estimatedOneRepMax(item: JSONObject): Double {
        val load = item.optDouble("load")
        val reps = item.optInt("reps").coerceIn(1, 30)
        return load * (1.0 + reps / 30.0)
    }

    private fun historyRunPaceSeconds(item: JSONObject): Long {
        val stored = item.optLong("pace_seconds_per_km", 0L)
        if (isPlausibleRunningPace(stored)) return stored
        val distance = item.optDouble("distance")
        val seconds = item.optLong("duration_seconds", 0L).takeIf { it > 0L }
            ?: parseHistoryDurationSeconds(item.optString("duration"))
        if (distance > 0.0 && seconds > 0L) {
            val calculated = (seconds.toDouble() / distance).roundToInt().toLong()
            if (isPlausibleRunningPace(calculated)) return calculated
        }
        val speed = item.optDouble("speed")
        val speedPace = if (speed > 0.0) (3600.0 / speed).roundToInt().toLong() else 0L
        return speedPace.takeIf(::isPlausibleRunningPace) ?: 0L
    }

    private fun isPlausibleRunningPace(secondsPerKm: Long): Boolean = secondsPerKm in 120L..1800L

    private fun exerciseEvolutionPanel(strengthLogs: List<JSONObject>): View {
        val box = card(surface2)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("EVOLUCAO POR EXERCICIO", green, 13f, true))
        if (strengthLogs.isEmpty()) {
            box.addView(label("Nenhuma serie no filtro atual.", muted, 15f, false))
            return box
        }

        val grouped = linkedMapOf<String, MutableList<JSONObject>>()
        strengthLogs.forEach { item ->
            val key = item.optString("exercise").ifBlank { "Exercicio" }
            grouped.getOrPut(key) { mutableListOf() }.add(item)
        }
        grouped.entries
            .sortedByDescending { entry -> entry.value.sumOf { it.optDouble("load") * it.optInt("reps") } }
            .take(8)
            .forEach { entry ->
                val items = entry.value.sortedBy { it.optString("day") + it.optString("time") }
                val first = items.first()
                val last = items.last()
                val best = items.maxOf { it.optDouble("load") }
                val volume = items.sumOf { it.optDouble("load") * it.optInt("reps") }.roundToInt()
                val delta = last.optDouble("load") - first.optDouble("load")
                val sign = if (delta > 0.0) "+" else ""
                box.addView(label(entry.key, white, 17f, true))
                box.addView(label(items.size.toString() + " series | volume " + volume + " kg | melhor " + formatLoad(best) + " | carga " + sign + formatLoad(delta), muted, 13f, false))
            }
        return box
    }

    private fun strengthHistoryActivities(
        strengthLogs: List<JSONObject>,
        filteredSessions: List<JSONObject>,
    ): List<HistoryActivity> {
        val setsByKey = linkedMapOf<String, MutableList<JSONObject>>()
        strengthLogs.forEach { item ->
            val key = strengthHistoryKey(item.optString("day"), item.optString("plan", "Treino"))
            setsByKey.getOrPut(key) { mutableListOf() }.add(item)
        }

        val allSessionsByKey = linkedMapOf<String, JSONObject>()
        val allSessions = strengthSessionLogs()
        for (index in 0 until allSessions.length()) {
            val session = allSessions.getJSONObject(index)
            val key = strengthHistoryKey(session.optString("day"), session.optString("plan_title", "Treino"))
            allSessionsByKey[key] = session
        }

        val eligibleKeys = linkedSetOf<String>()
        eligibleKeys.addAll(setsByKey.keys)
        filteredSessions.forEach { session ->
            eligibleKeys.add(strengthHistoryKey(session.optString("day"), session.optString("plan_title", "Treino")))
        }

        val completeSetsByKey = linkedMapOf<String, MutableList<JSONObject>>()
        val allSetLogs = allLogs()
        for (index in 0 until allSetLogs.length()) {
            val item = allSetLogs.getJSONObject(index)
            val key = strengthHistoryKey(item.optString("day"), item.optString("plan", "Treino"))
            if (eligibleKeys.contains(key)) completeSetsByKey.getOrPut(key) { mutableListOf() }.add(item)
        }

        return eligibleKeys.map { key ->
            val sets = completeSetsByKey[key].orEmpty().sortedBy { it.optString("time") }
            val completion = allSessionsByKey[key]
            val firstSet = sets.firstOrNull()
            val latestSet = sets.maxByOrNull { it.optString("time") }
            val day = completion?.optString("day")?.takeIf { it.isNotBlank() } ?: firstSet?.optString("day").orEmpty()
            val plan = completion?.optString("plan_title")?.takeIf { it.isNotBlank() }
                ?: firstSet?.optString("plan", "Treino")
                ?: "Treino"
            val time = completion?.optString("time")?.takeIf { it.isNotBlank() }
                ?: latestSet?.optString("time").orEmpty()
            val item = JSONObject()
                .put("id", "strength:" + strengthHistoryKey(day, plan))
                .put("day", day)
                .put("time", time)
                .put("plan", plan)
            HistoryActivity("strength", item, sets, completion)
        }
    }

    private fun strengthHistoryKey(day: String, plan: String): String = day + "::" + plan

    private fun historyActivityPanel(strengthActivities: List<HistoryActivity>, runs: List<JSONObject>): View {
        val activities = (strengthActivities + runs.map { HistoryActivity("run", it) })
            .sortedByDescending { activity -> activity.item.optString("day") + activity.item.optString("time") }

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        val header = LinearLayout(this)
        header.orientation = LinearLayout.VERTICAL
        header.setPadding(0, dp(14), 0, dp(4))
        header.addView(label("ATIVIDADES RECENTES", white, 20f, true))
        header.addView(label("Edite ou exclua registros salvos neste celular.", muted, 13f, false))
        box.addView(header)

        if (activities.isEmpty()) {
            val empty = card(surface2)
            empty.orientation = LinearLayout.VERTICAL
            empty.addView(label("Nenhuma atividade encontrada", white, 18f, true))
            empty.addView(label("Ajuste os filtros ou registre um novo treino.", muted, 14f, false))
            box.addView(empty)
            return box
        }

        activities.take(60).forEach { activity -> box.addView(historyActivityCard(activity)) }
        if (activities.size > 60) {
            box.addView(label("Mostrando 60 de " + activities.size + ". Use os filtros avancados para refinar.", amber, 14f, true))
        }
        return box
    }

    private fun historyActivityCard(activity: HistoryActivity): View {
        return if (activity.type == "run") runHistoryActivityCard(activity) else strengthHistoryActivityCard(activity)
    }

    private fun strengthHistoryActivityCard(activity: HistoryActivity): View {
        val item = activity.item
        val sets = activity.strengthSets
        val completion = activity.completion
        val day = item.optString("day")
        val plan = item.optString("plan", "Treino")
        val expansionKey = strengthHistoryKey(day, plan)
        val expanded = prefs.getString("history_expanded_strength", "") == expansionKey
        val exercises = sets.map { it.optString("exercise", "Exercicio") }.distinct()
        val volume = sets.sumOf { it.optDouble("load") * it.optInt("reps") }.roundToInt()
        val partial = jsonStringList(completion?.optJSONArray("partial_exercises"))
        val skipped = jsonStringList(completion?.optJSONArray("skipped_exercises"))

        val box = card(surface2)
        box.orientation = LinearLayout.VERTICAL
        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        val titleBox = LinearLayout(this)
        titleBox.orientation = LinearLayout.VERTICAL
        titleBox.addView(label(plan, white, 19f, true))
        titleBox.addView(label(day + " | " + item.optString("time"), muted, 12f, false))
        top.addView(titleBox, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(historyTypeBadge(if (completion != null) "CONCLUIDO" else "MUSCULACAO", green))
        box.addView(top)
        box.addView(label(
            sets.size.toString() + " series | " + exercises.size + " exercicios | volume " + volume + " kg",
            green,
            15f,
            true,
        ))
        if (partial.isNotEmpty()) box.addView(label("Parciais: " + partial.joinToString(", "), amber, 13f, true))
        if (skipped.isNotEmpty()) box.addView(label("Pulados: " + skipped.joinToString(", "), muted, 13f, false))

        if (expanded) {
            if (sets.isEmpty()) {
                box.addView(label("Treino concluido sem series registradas.", muted, 14f, false))
            } else {
                sets.groupBy { it.optString("exercise", "Exercicio") }.forEach { entry ->
                    box.addView(label(entry.key.uppercase(Locale("pt", "BR")), white, 14f, true))
                    entry.value.forEachIndexed { index, set -> box.addView(strengthHistorySetRow(set, index + 1)) }
                }
            }
            val deleteWorkout = actionButton("Excluir treino do historico", surface, danger)
            deleteWorkout.setOnClickListener { showDeleteStrengthHistorySessionDialog(activity) }
            box.addView(buttonParams(deleteWorkout))
        }
        val expand = actionButton(if (expanded) "Ocultar series" else "Ver todas as series", surface, if (expanded) muted else white)
        expand.setOnClickListener { toggleHistoryExpansion("history_expanded_strength", expansionKey, expanded) }
        box.addView(buttonParams(expand))
        box.setOnClickListener { toggleHistoryExpansion("history_expanded_strength", expansionKey, expanded) }
        return box
    }

    private fun strengthHistorySetRow(item: JSONObject, number: Int): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.VERTICAL
        row.setPadding(0, dp(10), 0, dp(6))
        val divider = View(this)
        divider.setBackgroundColor(border)
        row.addView(divider, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)))
        val rpe = item.optString("rpe").ifBlank { "-" }
        row.addView(label(
            "Serie " + number + ": " + item.optInt("reps") + " reps x " + formatLoad(item.optDouble("load")) + " | RPE " + rpe,
            white,
            14f,
            true,
        ))
        val notes = item.optString("notes")
        if (notes.isNotBlank()) row.addView(label(notes, muted, 12f, false))
        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        val edit = actionButton("Editar serie", surface, white)
        edit.setOnClickListener { showEditStrengthHistoryDialog(item) }
        actions.addView(edit, LinearLayout.LayoutParams(0, dp(56), 1f))
        val delete = actionButton("Excluir", surface, danger)
        delete.setOnClickListener { showDeleteHistoryActivityDialog(HistoryActivity("strength", item)) }
        actions.addView(delete, LinearLayout.LayoutParams(0, dp(56), 1f))
        row.addView(spacedRow(actions))
        return row
    }

    private fun runHistoryActivityCard(activity: HistoryActivity): View {
        val item = activity.item
        val stages = runStagesForLog(item)
        val expansionKey = item.optString("id").ifBlank {
            item.optString("day") + "::" + item.optString("time") + "::" + item.optString("workout_title")
        }
        val expanded = prefs.getString("history_expanded_run", "") == expansionKey
        val box = card(surface2)
        box.orientation = LinearLayout.VERTICAL

        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        val titleBox = LinearLayout(this)
        titleBox.orientation = LinearLayout.VERTICAL
        val isRace = item.optBoolean("is_race", false)
        titleBox.addView(label(item.optString("workout_title", "Corrida"), if (isRace) green else white, 19f, true))
        val source = item.optString("source").ifBlank { if (item.optBoolean("manual", false)) "manual" else "app" }
        val planWeek = item.optInt("plan_week", 0)
        titleBox.addView(label(
            item.optString("day") + " | " + item.optString("time") +
                (if (planWeek > 0) " | semana $planWeek" else "") + " | " + source,
            muted,
            12f,
            false,
        ))
        top.addView(titleBox, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(historyTypeBadge(if (isRace) "PROVA" else "CORRIDA", if (isRace) green else Mo2Colors.Running))
        box.addView(top)

        val paceSeconds = historyRunPaceSeconds(item)
        val pace = if (paceSeconds > 0L) formatPaceSeconds(paceSeconds) else "ritmo indisponivel"
        box.addView(label(
            formatKm(item.optDouble("distance")) + " | " + item.optString("duration", "-") + " | " + pace,
            Mo2Colors.Running,
            15f,
            true,
        ))
        if (stages.length() > 0) {
            val completedStages = item.optInt("completed_stages", stages.length()).coerceIn(0, stages.length())
            box.addView(label(completedStages.toString() + "/" + stages.length() + " etapas concluidas", muted, 13f, false))
        }
        val notes = item.optString("feedback_notes").ifBlank { item.optString("notes") }
        if (notes.isNotBlank()) box.addView(label(notes, muted, 13f, false))

        if (expanded) {
            for (index in 0 until stages.length()) {
                box.addView(runHistoryStageRow(item, stages.getJSONObject(index), index))
            }
        }

        if (stages.length() > 0) {
            val expand = actionButton(if (expanded) "Ocultar etapas" else "Ver e editar etapas", surface, if (expanded) muted else Mo2Colors.Running)
            expand.setOnClickListener { toggleHistoryExpansion("history_expanded_run", expansionKey, expanded) }
            box.addView(buttonParams(expand))
        }
        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        val edit = actionButton("Editar corrida", surface, white)
        edit.setOnClickListener { showEditRunHistoryDialog(item) }
        actions.addView(edit, LinearLayout.LayoutParams(0, dp(56), 1f))
        val delete = actionButton("Excluir", surface, danger)
        delete.setOnClickListener { showDeleteHistoryActivityDialog(activity) }
        actions.addView(delete, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(actions))
        box.setOnClickListener {
            if (stages.length() > 0) toggleHistoryExpansion("history_expanded_run", expansionKey, expanded)
        }
        return box
    }

    private fun historyTypeBadge(text: String, color: Int): TextView {
        val badge = label(text, color, 11f, true)
        badge.gravity = Gravity.CENTER
        badge.setPadding(dp(10), dp(5), dp(10), dp(5))
        badge.background = rounded(surface, dp(Mo2Radius.Pill), border)
        return badge
    }

    private fun runHistoryStageRow(run: JSONObject, stage: JSONObject, index: Int): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.VERTICAL
        row.setPadding(0, dp(10), 0, dp(6))
        val divider = View(this)
        divider.setBackgroundColor(border)
        row.addView(divider, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)))
        row.addView(label("ETAPA " + (index + 1) + " | " + stage.optString("title", "Etapa"), white, 14f, true))
        val distance = stage.optDouble("distance")
        val speed = stage.optDouble("speed")
        val durationSeconds = if (distance > 0.0 && speed > 0.0) ((distance / speed) * 3600.0).roundToInt().toLong() else 0L
        row.addView(label(
            formatKm(distance) + " | " + formatSpeed(speed) + " | " + formatPaceForSpeed(speed) +
                if (durationSeconds > 0L) " | " + formatDuration(durationSeconds) else "",
            Mo2Colors.Running,
            14f,
            true,
        ))
        val note = stage.optString("note")
        if (note.isNotBlank()) row.addView(label(note, muted, 12f, false))
        val plannedSpeed = stage.optDouble("planned_speed", speed)
        if (plannedSpeed > 0.0 && kotlin.math.abs(plannedSpeed - speed) >= 0.05) {
            row.addView(label(
                "Planejado: " + formatSpeed(plannedSpeed) + " | " + formatPaceForSpeed(plannedSpeed),
                muted,
                12f,
                false,
            ))
        }
        val edit = actionButton("Editar etapa", surface, Mo2Colors.Running)
        edit.setOnClickListener { showEditRunStageDialog(run, index) }
        row.addView(buttonParams(edit))
        return row
    }

    private fun toggleHistoryExpansion(preference: String, key: String, expanded: Boolean) {
        prefs.edit().putString(preference, if (expanded) "" else key).apply()
        render()
    }

    private fun showEditStrengthHistoryDialog(item: JSONObject) {
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(14), dp(14), dp(14), dp(8))
        content.addView(label("EDITAR MUSCULACAO", green, 13f, true))
        content.addView(label(item.optString("exercise", "Exercicio"), white, 22f, true))

        val day = input("Data yyyy-mm-dd", item.optString("day"))
        val time = input("Hora hh:mm", item.optString("time"))
        content.addView(historyEditorRow(day, time))
        val plan = input("Treino", item.optString("plan"))
        val exercise = input("Exercicio", item.optString("exercise"))
        content.addView(plan)
        content.addView(exercise)

        val reps = input("Repeticoes", item.optString("reps"))
        reps.inputType = InputType.TYPE_CLASS_NUMBER
        val load = input("Carga kg", item.optString("load"))
        load.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        content.addView(historyEditorRow(reps, load))

        val rir = input("RIR", item.optString("rir"))
        rir.inputType = InputType.TYPE_CLASS_NUMBER
        val rpe = input("RPE 1-10", item.optString("rpe"))
        rpe.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        content.addView(historyEditorRow(rir, rpe))
        val notes = textArea("Observacoes", item.optString("notes"))
        content.addView(notes)

        val scroll = ScrollView(this)
        scroll.addView(content)
        val dialog = AlertDialog.Builder(this)
            .setView(scroll)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar", null)
            .create()
        dialog.setOnShowListener {
            styleHistoryDialog(dialog, content)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (updateStrengthHistoryItem(
                        item,
                        day.textValue(),
                        time.textValue(),
                        plan.textValue(),
                        exercise.textValue(),
                        reps.textValue(),
                        load.textValue(),
                        rir.textValue(),
                        rpe.textValue(),
                        notes.textValue(),
                    )) {
                    dialog.dismiss()
                    render()
                }
            }
        }
        dialog.show()
    }

    private fun showEditRunHistoryDialog(item: JSONObject) {
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(14), dp(14), dp(14), dp(8))
        content.addView(label("EDITAR CORRIDA", Mo2Colors.Running, 13f, true))
        content.addView(label(item.optString("workout_title", "Corrida"), white, 22f, true))

        val day = input("Data yyyy-mm-dd", item.optString("day"))
        val time = input("Hora hh:mm", item.optString("time"))
        content.addView(historyEditorRow(day, time))
        val title = input("Nome da atividade", item.optString("workout_title", "Corrida"))
        content.addView(title)

        val distance = input("Distancia km", item.optString("distance"))
        distance.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        val speed = input("Velocidade km/h", item.optString("speed"))
        speed.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        content.addView(historyEditorRow(distance, speed))

        val duration = input("Duracao mm:ss", item.optString("duration"))
        val rpe = input("RPE 1-10", item.optString("rpe"))
        rpe.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        content.addView(historyEditorRow(duration, rpe))
        val notes = textArea("Como foi a corrida?", item.optString("feedback_notes"))
        content.addView(notes)

        val scroll = ScrollView(this)
        scroll.addView(content)
        val dialog = AlertDialog.Builder(this)
            .setView(scroll)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar", null)
            .create()
        dialog.setOnShowListener {
            styleHistoryDialog(dialog, content)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (updateRunHistoryItem(
                        item,
                        day.textValue(),
                        time.textValue(),
                        title.textValue(),
                        distance.textValue(),
                        speed.textValue(),
                        duration.textValue(),
                        rpe.textValue(),
                        notes.textValue(),
                    )) {
                    dialog.dismiss()
                    render()
                }
            }
        }
        dialog.show()
    }

    private fun runStagesForLog(item: JSONObject): JSONArray {
        val stored = item.optJSONArray("stages")
        if (stored != null && stored.length() > 0) return JSONArray(stored.toString())
        val workout = runningWorkoutById(item.optString("run_workout_id"))
        if (workout != null) return runStageSnapshot(workout, false)
        val distance = item.optDouble("distance")
        val speed = item.optDouble("speed")
        if (distance <= 0.0 && speed <= 0.0) return JSONArray()
        return JSONArray().put(JSONObject()
            .put("title", item.optString("workout_title", "Corrida"))
            .put("distance", roundKm(distance))
            .put("speed", roundSpeed(speed))
            .put("note", "Registro sem etapas originais."))
    }

    private fun showEditRunStageDialog(item: JSONObject, stageIndex: Int) {
        val stages = runStagesForLog(item)
        if (stageIndex !in 0 until stages.length()) {
            Toast.makeText(this, "Etapa nao encontrada.", Toast.LENGTH_SHORT).show()
            return
        }
        val stage = stages.getJSONObject(stageIndex)
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(14), dp(14), dp(14), dp(8))
        content.addView(label("EDITAR ETAPA " + (stageIndex + 1), Mo2Colors.Running, 13f, true))
        content.addView(label(stage.optString("title", "Etapa"), white, 22f, true))
        val title = input("Nome da etapa", stage.optString("title", "Etapa"))
        content.addView(title)
        val distance = input("Distancia km", stage.optString("distance"))
        distance.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        val speed = input("Velocidade km/h", stage.optString("speed"))
        speed.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        content.addView(historyEditorRow(distance, speed))
        val note = textArea("Observacao da etapa", stage.optString("note"))
        content.addView(note)
        content.addView(label("A alteracao recalcula o total da corrida a partir das etapas salvas.", muted, 13f, false))

        val dialog = AlertDialog.Builder(this)
            .setView(content)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar", null)
            .create()
        dialog.setOnShowListener {
            styleHistoryDialog(dialog, content)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (updateRunStageDetails(item, stageIndex, title.textValue(), distance.textValue(), speed.textValue(), note.textValue())) {
                    dialog.dismiss()
                    render()
                }
            }
        }
        dialog.show()
    }

    private fun updateRunStageDetails(
        target: JSONObject,
        stageIndex: Int,
        titleRaw: String,
        distanceRaw: String,
        speedRaw: String,
        noteRaw: String,
    ): Boolean {
        val distance = distanceRaw.replace(',', '.').toDoubleOrNull()
        val speed = speedRaw.replace(',', '.').toDoubleOrNull()
        if (titleRaw.isBlank()) {
            Toast.makeText(this, "Informe o nome da etapa.", Toast.LENGTH_SHORT).show()
            return false
        }
        if (distance == null || distance <= 0.0) {
            Toast.makeText(this, "Informe uma distancia maior que zero.", Toast.LENGTH_SHORT).show()
            return false
        }
        if (speed == null || speed !in 1.0..30.0) {
            Toast.makeText(this, "Informe uma velocidade entre 1 e 30 km/h.", Toast.LENGTH_SHORT).show()
            return false
        }
        val logs = runLogs()
        val index = findHistoryRecordIndex(logs, target, "run")
        if (index < 0) {
            Toast.makeText(this, "Corrida nao encontrada no historico.", Toast.LENGTH_SHORT).show()
            return false
        }
        val updated = logs.getJSONObject(index)
        val stages = runStagesForLog(updated)
        if (stageIndex !in 0 until stages.length()) {
            Toast.makeText(this, "Etapa nao encontrada.", Toast.LENGTH_SHORT).show()
            return false
        }
        val stage = stages.getJSONObject(stageIndex)
            .put("title", titleRaw.trim())
            .put("distance", roundKm(distance))
            .put("speed", roundSpeed(speed))
            .put("note", noteRaw.trim())
            .put("edited_at", timestamp())
        stages.put(stageIndex, stage)
        applyRunStageTotals(updated, stages)
        updated.put("stages", stages).put("edited_at", timestamp())
        logs.put(index, updated)
        prefs.edit().putString("run_logs", logs.toString()).apply()
        Toast.makeText(this, "Etapa atualizada.", Toast.LENGTH_SHORT).show()
        return true
    }

    private fun applyRunStageTotals(run: JSONObject, stages: JSONArray) {
        var distance = 0.0
        var durationSeconds = 0L
        for (index in 0 until stages.length()) {
            val stage = stages.getJSONObject(index)
            val stageDistance = stage.optDouble("distance").coerceAtLeast(0.0)
            val stageSpeed = stage.optDouble("speed").coerceAtLeast(0.0)
            distance += stageDistance
            if (stageDistance > 0.0 && stageSpeed > 0.0) {
                durationSeconds += ((stageDistance / stageSpeed) * 3600.0).roundToInt().toLong().coerceAtLeast(1L)
            }
        }
        val safeDistance = roundKm(distance)
        val safeDuration = durationSeconds.coerceAtLeast(1L)
        val avgSpeed = if (safeDistance <= 0.0) 0.0 else safeDistance / (safeDuration.toDouble() / 3600.0)
        run
            .put("distance", safeDistance)
            .put("speed", roundSpeed(avgSpeed))
            .put("duration", formatDuration(safeDuration))
            .put("duration_seconds", safeDuration)
            .put("pace_seconds_per_km", if (safeDistance <= 0.0) 0L else (safeDuration.toDouble() / safeDistance).roundToInt().toLong())
            .put("total_stages", stages.length())
            .put("completed_stages", run.optInt("completed_stages", stages.length()).coerceIn(0, stages.length()))
    }

    private fun historyEditorRow(first: EditText, second: EditText): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.addView(first, LinearLayout.LayoutParams(0, dp(54), 1f))
        row.addView(second, LinearLayout.LayoutParams(0, dp(54), 1f))
        return spacedRow(row)
    }

    private fun styleHistoryDialog(dialog: AlertDialog, content: View) {
        dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(green)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
        content.startAnimation(smoothPopupAnimation())
    }

    private fun updateStrengthHistoryItem(
        target: JSONObject,
        dayRaw: String,
        timeRaw: String,
        planRaw: String,
        exerciseRaw: String,
        repsRaw: String,
        loadRaw: String,
        rirRaw: String,
        rpeRaw: String,
        notesRaw: String,
    ): Boolean {
        val originalDay = target.optString("day")
        val originalPlan = target.optString("plan", "Treino")
        val day = dayRaw.trim()
        val reps = repsRaw.trim().toIntOrNull()
        val load = loadRaw.replace(',', '.').toDoubleOrNull()
        val rir = rirRaw.trim().toIntOrNull()
        val rpe = rpeRaw.replace(',', '.').toDoubleOrNull()
        if (!isValidHistoryDay(day)) {
            Toast.makeText(this, "Use a data no formato yyyy-mm-dd.", Toast.LENGTH_SHORT).show()
            return false
        }
        if (exerciseRaw.isBlank() || reps == null || reps <= 0 || load == null || load < 0.0) {
            Toast.makeText(this, "Revise exercicio, repeticoes e carga.", Toast.LENGTH_SHORT).show()
            return false
        }
        if (rirRaw.isNotBlank() && (rir == null || rir !in 0..10)) {
            Toast.makeText(this, "RIR precisa estar entre 0 e 10.", Toast.LENGTH_SHORT).show()
            return false
        }
        if (rpeRaw.isNotBlank() && (rpe == null || rpe !in 1.0..10.0)) {
            Toast.makeText(this, "RPE precisa estar entre 1 e 10.", Toast.LENGTH_SHORT).show()
            return false
        }

        val logs = allLogs()
        val index = findHistoryRecordIndex(logs, target, "strength")
        if (index < 0) {
            Toast.makeText(this, "Serie nao encontrada no historico.", Toast.LENGTH_SHORT).show()
            return false
        }
        val updated = logs.getJSONObject(index)
        if (updated.optString("id").isBlank()) updated.put("id", UUID.randomUUID().toString())
        updated
            .put("day", day)
            .put("week", weekKeyForDay(day))
            .put("time", timeRaw.trim().ifBlank { "00:00" })
            .put("plan", planRaw.trim().ifBlank { "Treino" })
            .put("exercise", exerciseRaw.trim())
            .put("reps", reps)
            .put("load", load)
            .put("notes", notesRaw.trim())
            .put("edited_at", timestamp())
        if (rir != null) updated.put("rir", rir) else updated.remove("rir")
        if (rpe != null) updated.put("rpe", rpe) else updated.remove("rpe")
        logs.put(index, updated)
        prefs.edit().putString("set_logs", logs.toString()).apply()
        refreshStrengthSessionSummary(originalDay, originalPlan)
        val updatedPlan = updated.optString("plan", "Treino")
        if (day != originalDay || updatedPlan != originalPlan) refreshStrengthSessionSummary(day, updatedPlan)
        Toast.makeText(this, "Serie atualizada.", Toast.LENGTH_SHORT).show()
        return true
    }

    private fun updateRunHistoryItem(
        target: JSONObject,
        dayRaw: String,
        timeRaw: String,
        titleRaw: String,
        distanceRaw: String,
        speedRaw: String,
        durationRaw: String,
        rpeRaw: String,
        notesRaw: String,
    ): Boolean {
        val day = dayRaw.trim()
        val distance = distanceRaw.replace(',', '.').toDoubleOrNull()
        val speedInput = speedRaw.replace(',', '.').toDoubleOrNull()
        val durationInput = parseHistoryDurationSeconds(durationRaw)
        val rpe = rpeRaw.replace(',', '.').toDoubleOrNull()
        if (!isValidHistoryDay(day)) {
            Toast.makeText(this, "Use a data no formato yyyy-mm-dd.", Toast.LENGTH_SHORT).show()
            return false
        }
        if (distance == null || distance <= 0.0) {
            Toast.makeText(this, "Informe uma distancia maior que zero.", Toast.LENGTH_SHORT).show()
            return false
        }
        if ((speedInput == null || speedInput <= 0.0) && durationInput <= 0L) {
            Toast.makeText(this, "Informe velocidade ou duracao valida.", Toast.LENGTH_SHORT).show()
            return false
        }
        if (durationInput <= 0L && (speedInput == null || speedInput !in 1.0..30.0)) {
            Toast.makeText(this, "Velocidade precisa estar entre 1 e 30 km/h.", Toast.LENGTH_SHORT).show()
            return false
        }
        if (rpeRaw.isNotBlank() && (rpe == null || rpe !in 1.0..10.0)) {
            Toast.makeText(this, "RPE precisa estar entre 1 e 10.", Toast.LENGTH_SHORT).show()
            return false
        }

        val durationSeconds = if (durationInput > 0L) {
            durationInput
        } else {
            ((distance / speedInput!!) * 3600.0).roundToInt().toLong().coerceAtLeast(1L)
        }
        val speed = if (durationInput > 0L) {
            distance / (durationSeconds.toDouble() / 3600.0)
        } else {
            speedInput!!
        }
        val paceSeconds = (durationSeconds.toDouble() / distance).roundToInt().toLong()
        if (!isPlausibleRunningPace(paceSeconds)) {
            Toast.makeText(this, "A duracao precisa equivaler a um ritmo entre 2:00 e 30:00 por km.", Toast.LENGTH_SHORT).show()
            return false
        }
        val logs = runLogs()
        val index = findHistoryRecordIndex(logs, target, "run")
        if (index < 0) {
            Toast.makeText(this, "Corrida nao encontrada no historico.", Toast.LENGTH_SHORT).show()
            return false
        }
        val updated = logs.getJSONObject(index)
        if (updated.optString("id").isBlank()) updated.put("id", UUID.randomUUID().toString())
        updated
            .put("day", day)
            .put("week", weekKeyForDay(day))
            .put("time", timeRaw.trim().ifBlank { "00:00" })
            .put("workout_title", titleRaw.trim().ifBlank { "Corrida" })
            .put("distance", roundKm(distance))
            .put("speed", roundSpeed(speed))
            .put("duration", formatDuration(durationSeconds))
            .put("duration_seconds", durationSeconds)
            .put("pace_seconds_per_km", paceSeconds)
            .put("feedback_notes", notesRaw.trim())
            .put("edited_at", timestamp())
        if (rpe != null) updated.put("rpe", rpe) else updated.remove("rpe")
        logs.put(index, updated)
        prefs.edit().putString("run_logs", logs.toString()).apply()
        Toast.makeText(this, "Corrida atualizada.", Toast.LENGTH_SHORT).show()
        return true
    }

    private fun showDeleteStrengthHistorySessionDialog(activity: HistoryActivity) {
        val plan = activity.item.optString("plan", "Treino")
        val dialog = AlertDialog.Builder(this)
            .setTitle("Excluir treino completo?")
            .setMessage(plan + " e todas as suas series deste dia serao removidos do historico local.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Excluir treino") { _, _ -> deleteStrengthHistorySession(activity) }
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(danger)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
        }
        dialog.show()
    }

    private fun deleteStrengthHistorySession(activity: HistoryActivity) {
        val day = activity.item.optString("day")
        val plan = activity.item.optString("plan", "Treino")
        val setLogs = allLogs()
        for (index in setLogs.length() - 1 downTo 0) {
            val item = setLogs.getJSONObject(index)
            if (item.optString("day") == day && item.optString("plan") == plan) setLogs.remove(index)
        }
        val sessions = strengthSessionLogs()
        for (index in sessions.length() - 1 downTo 0) {
            val item = sessions.getJSONObject(index)
            if (item.optString("day") == day && item.optString("plan_title") == plan) sessions.remove(index)
        }
        val editor = prefs.edit()
            .putString("set_logs", setLogs.toString())
            .putString("strength_session_logs", sessions.toString())
            .remove("history_expanded_strength")
        if (day == dayKey() && prefs.getString("last_finished_day", "") == day) editor.remove("last_finished_day")
        editor.apply()
        Toast.makeText(this, "Treino excluido do historico.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun showDeleteHistoryActivityDialog(activity: HistoryActivity) {
        val item = activity.item
        val title = if (activity.type == "run") item.optString("workout_title", "Corrida") else item.optString("exercise", "Serie")
        val dialog = AlertDialog.Builder(this)
            .setTitle("Excluir atividade?")
            .setMessage(title + " sera removido definitivamente do historico local.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Excluir") { _, _ -> deleteHistoryActivity(activity) }
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(danger)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
        }
        dialog.show()
    }

    private fun deleteHistoryActivity(activity: HistoryActivity) {
        val isRun = activity.type == "run"
        val strengthDay = activity.item.optString("day")
        val strengthPlan = activity.item.optString("plan", "Treino")
        val logs = if (isRun) runLogs() else allLogs()
        val index = findHistoryRecordIndex(logs, activity.item, activity.type)
        if (index < 0) {
            Toast.makeText(this, "Atividade nao encontrada.", Toast.LENGTH_SHORT).show()
            return
        }
        logs.remove(index)
        prefs.edit().putString(if (isRun) "run_logs" else "set_logs", logs.toString()).apply()
        if (!isRun) refreshStrengthSessionSummary(strengthDay, strengthPlan)
        Toast.makeText(this, "Atividade excluida.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun findHistoryRecordIndex(logs: JSONArray, target: JSONObject, type: String): Int {
        val id = target.optString("id")
        for (index in 0 until logs.length()) {
            val candidate = logs.getJSONObject(index)
            if (id.isNotBlank() && candidate.optString("id") == id) return index
            val sameBase = candidate.optString("day") == target.optString("day") &&
                candidate.optString("time") == target.optString("time")
            if (!sameBase) continue
            if (type == "run") {
                if (candidate.optString("workout_title") == target.optString("workout_title") &&
                    candidate.optDouble("distance") == target.optDouble("distance")) return index
            } else {
                if (candidate.optString("plan") == target.optString("plan") &&
                    candidate.optString("exercise") == target.optString("exercise") &&
                    candidate.optInt("reps") == target.optInt("reps") &&
                    candidate.optDouble("load") == target.optDouble("load")) return index
            }
        }
        return -1
    }

    private fun isValidHistoryDay(day: String): Boolean {
        if (!Regex("\\d{4}-\\d{2}-\\d{2}").matches(day)) return false
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            parser.isLenient = false
            parser.parse(day) != null
        } catch (_: Exception) {
            false
        }
    }

    private fun weekKeyForDay(day: String): String {
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day) ?: return weekKey()
            SimpleDateFormat("yyyy-ww", Locale.US).format(parsed)
        } catch (_: Exception) {
            weekKey()
        }
    }

    private fun parseHistoryDurationSeconds(raw: String): Long {
        val value = raw.trim().lowercase(Locale.US)
        if (value.isBlank()) return 0L
        if (value.contains(":")) {
            val parts = value.split(":").mapNotNull { it.trim().toLongOrNull() }
            return when (parts.size) {
                2 -> parts[0] * 60L + parts[1]
                3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
                else -> 0L
            }
        }
        val numbers = Regex("\\d+").findAll(value).mapNotNull { it.value.toLongOrNull() }.toList()
        if (numbers.isEmpty()) return 0L
        return when {
            value.contains("h") -> numbers[0] * 3600L + (numbers.getOrNull(1) ?: 0L) * 60L
            value.contains("seg") -> numbers[0]
            else -> numbers[0] * 60L
        }
    }

    private fun filteredStrengthSessionHistory(): List<JSONObject> {
        val type = prefs.getString("history_type", "all") ?: "all"
        if (type == "run") return emptyList()
        val sessions = strengthSessionLogs()
        val items = mutableListOf<JSONObject>()
        for (index in sessions.length() - 1 downTo 0) {
            val item = sessions.getJSONObject(index)
            val haystack = listOf(
                item.optString("plan_title"),
                item.optString("plan_focus"),
                jsonStringList(item.optJSONArray("completed_exercises")).joinToString(" "),
                jsonStringList(item.optJSONArray("partial_exercises")).joinToString(" "),
                jsonStringList(item.optJSONArray("skipped_exercises")).joinToString(" "),
            ).joinToString(" ")
            if (matchesHistoryFilters(item.optString("day"), haystack)) items.add(item)
        }
        return items
    }

    private fun filteredStrengthHistory(): List<JSONObject> {
        val type = prefs.getString("history_type", "all") ?: "all"
        if (type == "run") return emptyList()
        val logs = allLogs()
        val items = mutableListOf<JSONObject>()
        for (i in logs.length() - 1 downTo 0) {
            val item = logs.getJSONObject(i)
            val haystack = listOf(
                item.optString("plan"),
                item.optString("exercise"),
                item.optString("notes"),
            ).joinToString(" ")
            if (matchesHistoryFilters(item.optString("day"), haystack)) items.add(item)
        }
        return items
    }

    private fun filteredRunHistory(): List<JSONObject> {
        val type = prefs.getString("history_type", "all") ?: "all"
        if (type == "strength") return emptyList()
        val logs = runLogs()
        val items = mutableListOf<JSONObject>()
        for (i in logs.length() - 1 downTo 0) {
            val item = logs.getJSONObject(i)
            val haystack = listOf(
                item.optString("workout_title"),
                item.optString("notes"),
                item.optString("feedback_notes"),
                item.optString("duration"),
                item.optString("rpe"),
                item.optJSONArray("stages")?.toString().orEmpty(),
            ).joinToString(" ")
            if (matchesHistoryFilters(item.optString("day"), haystack)) items.add(item)
        }
        return items
    }

    private fun matchesHistoryFilters(day: String, haystack: String): Boolean {
        val from = prefs.getString("history_from", "") ?: ""
        val to = prefs.getString("history_to", "") ?: ""
        val query = prefs.getString("history_query", "") ?: ""
        if (from.isNotBlank() && day < from) return false
        if (to.isNotBlank() && day > to) return false
        if (query.isBlank()) return true
        return normalized(haystack).contains(normalized(query))
    }

    private fun filteredHistoryDays(strengthLogs: List<JSONObject>, runs: List<JSONObject>): Int {
        val days = mutableSetOf<String>()
        strengthLogs.forEach { days.add(it.optString("day")) }
        runs.forEach { days.add(it.optString("day")) }
        return days.count { it.isNotBlank() }
    }

    private fun formatLoad(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString() + " kg" else String.format(Locale("pt", "BR"), "%.1f kg", value)
    }

    private fun renderStats(root: LinearLayout) {
        val stats = computeStats(allLogs())
        root.addView(sectionTitle("Central de evolucao"))
        root.addView(v12EvolutionPanel())
        root.addView(v12MuscleVolumePanel())
        root.addView(v12CurrentProgressionPanel())
        root.addView(metricGrid(listOf(
            Pair("Series totais", stats.optInt("total_sets").toString()),
            Pair("Volume total", stats.optInt("total_volume").toString() + " kg"),
            Pair("Series semana", stats.optInt("week_sets").toString()),
            Pair("Volume hoje", stats.optInt("today_volume").toString() + " kg"),
            Pair("RPE medio", stats.optString("avg_rpe")),
            Pair("Melhor carga", stats.optString("best_load")),
        )))

        val coach = card(surface3)
        coach.orientation = LinearLayout.VERTICAL
        coach.addView(label("COACH INTELIGENTE", green, 13f, true))
        smartCoachLines().forEach { line -> coach.addView(label(line, white, 15f, false)) }
        root.addView(coach)

        val prs = card()
        prs.orientation = LinearLayout.VERTICAL
        prs.addView(label("TOP EXERCICIOS POR CARGA", green, 13f, true))
        bestLoadsByExercise().forEach { line -> prs.addView(label(line, white, 15f, false)) }
        root.addView(prs)
    }

    private fun v12EvolutionPanel(): View {
        val current = periodSummary(historyDateOffset(-6), dayKey())
        val previous = periodSummary(historyDateOffset(-13), historyDateOffset(-7))
        val setTrend = Mo2ProgressEngine.trend(current.optDouble("sets"), previous.optDouble("sets"))
        val volumeTrend = Mo2ProgressEngine.trend(current.optDouble("volume"), previous.optDouble("volume"))
        val runTrend = Mo2ProgressEngine.trend(current.optDouble("run_distance"), previous.optDouble("run_distance"))
        val consistency = Mo2ProgressEngine.consistencyScore(
            current.optInt("strength_sessions") + current.optInt("runs"),
            8,
            current.optInt("active_days"),
            5,
        )

        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("EVOLUCAO V12", green, 13f, true))
        box.addView(label("Ultimos 7 dias", white, 27f, true))
        box.addView(label("Comparacao com os 7 dias anteriores usando somente registros salvos no aparelho.", muted, 14f, false))

        val metrics = LinearLayout(this)
        metrics.orientation = LinearLayout.HORIZONTAL
        metrics.addView(compactMetric("Consistencia", consistency.toString() + "%"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(compactMetric("Treinos", (current.optInt("strength_sessions") + current.optInt("runs")).toString()), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(compactMetric("Dias ativos", current.optInt("active_days").toString()), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(spacedRow(metrics))

        box.addView(v12TrendLine("Series", current.optInt("sets").toString(), setTrend))
        box.addView(v12TrendLine("Volume", current.optInt("volume").toString() + " kg", volumeTrend))
        box.addView(v12TrendLine("Corrida", formatKm(current.optDouble("run_distance")), runTrend))

        val copy = actionButton("Copiar relatorio V12", surface2, green)
        copy.setOnClickListener { copyV12Report(current, previous, consistency) }
        box.addView(buttonParams(copy))
        return box
    }

    private fun v12TrendLine(title: String, value: String, trend: Mo2Trend): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(12), 0, 0)
        row.addView(label(title + ": " + value, white, 15f, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val trendText = trend.percent?.let { percent ->
            (if (percent > 0) "+" else "") + percent + "%"
        } ?: trend.direction
        val color = when (trend.direction) {
            "subiu" -> green
            "caiu" -> amber
            else -> muted
        }
        row.addView(label(trendText, color, 14f, true))
        return row
    }

    private fun periodSummary(from: String, to: String): JSONObject {
        var sets = 0
        var volume = 0.0
        var strengthSessions = 0
        var runs = 0
        var runDistance = 0.0
        val activeDays = mutableSetOf<String>()

        val setLogs = allLogs()
        for (index in 0 until setLogs.length()) {
            val item = setLogs.getJSONObject(index)
            val day = item.optString("day")
            if (day !in from..to) continue
            sets += 1
            volume += item.optDouble("load") * item.optInt("reps")
            if (day.isNotBlank()) activeDays.add(day)
        }
        val sessions = strengthSessionLogs()
        for (index in 0 until sessions.length()) {
            val item = sessions.getJSONObject(index)
            val day = item.optString("day")
            if (day in from..to && item.optString("status", "completed") == "completed") strengthSessions += 1
        }
        val runItems = runLogs()
        for (index in 0 until runItems.length()) {
            val item = runItems.getJSONObject(index)
            val day = item.optString("day")
            if (day !in from..to) continue
            runs += 1
            runDistance += item.optDouble("distance")
            if (day.isNotBlank()) activeDays.add(day)
        }
        return JSONObject()
            .put("sets", sets)
            .put("volume", volume.roundToInt())
            .put("strength_sessions", strengthSessions)
            .put("runs", runs)
            .put("run_distance", roundKm(runDistance))
            .put("active_days", activeDays.size)
    }

    private fun v12MuscleVolumePanel(): View {
        val volumes = muscleVolumes(historyDateOffset(-27), dayKey())
        val box = card(surface)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("VOLUME POR GRUPO", green, 13f, true))
        box.addView(label("Ultimos 28 dias", white, 22f, true))
        if (volumes.isEmpty()) {
            box.addView(label("Registre series com carga para liberar a comparacao muscular.", muted, 14f, false))
            return box
        }
        val maximum = volumes.values.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
        volumes.entries.sortedByDescending { it.value }.take(7).forEach { entry ->
            val percent = ((entry.value / maximum) * 100.0).roundToInt()
            box.addView(dashboardProgressLine(entry.key, entry.value.roundToInt().toString() + " kg", percent, green))
        }
        box.addView(label(Mo2ProgressEngine.volumeBalance(volumes), muted, 14f, false))
        return box
    }

    private fun muscleVolumes(from: String, to: String): Map<String, Double> {
        val result = mutableMapOf<String, Double>()
        val muscleByExercise = mutableMapOf<String, String>()
        val logs = allLogs()
        for (index in 0 until logs.length()) {
            val item = logs.getJSONObject(index)
            val day = item.optString("day")
            if (day !in from..to) continue
            val exercise = item.optString("exercise", "Outro")
            val muscle = muscleByExercise.getOrPut(exercise) {
                catalogMatchForWorkoutExercise(exercise)?.muscle ?: "Outros"
            }
            val volume = item.optDouble("load") * item.optInt("reps")
            result[muscle] = (result[muscle] ?: 0.0) + volume
        }
        return result.filterValues { it > 0.0 }
    }

    private fun v12CurrentProgressionPanel(): View {
        val exercise = currentExercise()
        val adjustment = strengthAdjustmentFor(exercise)
        val box = card(surface2)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("PROXIMA PROGRESSAO", green, 13f, true))
        box.addView(label(exercise.name, white, 22f, true))
        box.addView(label("Carga sugerida: " + formatLoad(adjustment.nextLoad), white, 16f, true))
        box.addView(label("Volume sugerido: " + adjustment.suggestedSetCount + " series", white, 15f, true))
        box.addView(label(adjustment.loadReason, muted, 14f, false))
        box.addView(label(adjustment.volumeReason, muted, 14f, false))
        val open = actionButton("Abrir exercicio no treino", green, onGreen)
        open.setOnClickListener { switchTab("workout") }
        box.addView(buttonParams(open))
        return box
    }

    private fun copyV12Report(current: JSONObject, previous: JSONObject, consistency: Int) {
        val report = listOf(
            "Mo2 LOG v" + versionName + " - Relatorio pessoal",
            "Periodo: " + historyDateOffset(-6) + " a " + dayKey(),
            "Consistencia: " + consistency + "%",
            "Series: " + current.optInt("sets") + " (anterior " + previous.optInt("sets") + ")",
            "Volume: " + current.optInt("volume") + " kg (anterior " + previous.optInt("volume") + " kg)",
            "Corrida: " + formatKm(current.optDouble("run_distance")) + " (anterior " + formatKm(previous.optDouble("run_distance")) + ")",
            "Previsao " + goalDistanceLabel() + ": " + formatDuration(runningRaceForecast().predictedSeconds),
        ).joinToString("\n")
        copyTextToClipboard("Mo2 LOG relatorio V12", report, "Relatorio V12 copiado.")
    }

    private fun renderExercises(root: LinearLayout) {
        val renderGeneration = ++exerciseRenderGeneration
        syncCatalogPrefs()
        val catalogItems = catalogCache
        if (catalogItems == null) {
            root.addView(exerciseCatalogAppBar(-1, "Todos", null))
            val loading = card(surface)
            loading.orientation = LinearLayout.VERTICAL
            loading.addView(label("Carregando biblioteca...", white, 18f, true))
            loading.addView(label("Preparando exercicios, filtros e midias locais.", muted, 14f, false))
            root.addView(loading)
            loadExerciseCatalogAsync()
            return
        }
        if (catalogItems.isEmpty()) {
            root.addView(exerciseCatalogAppBar(0, "Todos", null))
            val empty = card()
            empty.orientation = LinearLayout.VERTICAL
            empty.addView(label("Catalogo indisponivel", white, 20f, true))
            empty.addView(label("Nao foi possivel carregar o asset local de exercicios.", muted, 15f, false))
            root.addView(empty)
            return
        }

        val favoriteIds = favoriteCatalogIds()
        val hiddenIds = hiddenCatalogIds()
        val muscleOptions = listOf("Todos", "Favoritos", "Ocultos", "Pernas") +
            catalogItems.map { it.muscle }.distinct().sorted()
        val savedMuscle = prefs.getString("catalog_muscle", "Todos") ?: "Todos"
        val selectedMuscle = if (muscleOptions.contains(savedMuscle)) savedMuscle else "Todos"
        val currentQuery = prefs.getString("catalog_query", "") ?: ""

        val filtered = catalogItems
            .filter { exercise ->
                Mo2ExerciseCatalogUiRules.matchesFilter(
                    filter = selectedMuscle,
                    muscle = exercise.muscle,
                    isFavorite = exercise.id in favoriteIds,
                    isHidden = exercise.id in hiddenIds,
                )
            }
            .filter { matchesCatalogQuery(it, currentQuery) }
        val selectedId = prefs.getString("catalog_selected", null)
        val selected = filtered.firstOrNull { it.id == selectedId } ?: filtered.firstOrNull()

        root.addView(exerciseCatalogAppBar(catalogItems.size, selectedMuscle, selected))
        root.addView(exerciseSearchBar(currentQuery))
        root.addView(exerciseQuickFilters(selectedMuscle))

        if (selected == null) {
            val empty = card()
            empty.orientation = LinearLayout.VERTICAL
            empty.addView(label("Nenhum exercicio encontrado", white, 20f, true))
            empty.addView(label("Tente outro grupo muscular ou ajuste a busca.", muted, 15f, false))
            val reset = actionButton("Limpar busca e filtros", green, onGreen)
            reset.setOnClickListener {
                prefs.edit()
                    .remove("catalog_query")
                    .putString("catalog_muscle", "Todos")
                    .remove("catalog_selected")
                    .apply()
                render()
            }
            empty.addView(buttonParams(reset))
            root.addView(empty)
            return
        }

        val titleRow = LinearLayout(this)
        titleRow.orientation = LinearLayout.HORIZONTAL
        titleRow.gravity = Gravity.TOP
        val titleColumn = LinearLayout(this)
        titleColumn.orientation = LinearLayout.VERTICAL
        val exerciseTitle = label(selected.name, white, 25f, true)
        exerciseTitle.maxLines = 3
        titleColumn.addView(exerciseTitle)
        titleRow.addView(titleColumn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val favorite = favoriteIds.contains(selected.id)
        val favoriteButton = exerciseIconButton(
            if (favorite) Mo2ActionIcon.HeartFilled else Mo2ActionIcon.Heart,
            if (favorite) amber else white,
            if (favorite) "Remover dos favoritos" else "Adicionar aos favoritos",
        )
        favoriteButton.setOnClickListener { toggleFavorite(selected) }
        titleRow.addView(favoriteButton, LinearLayout.LayoutParams(dp(48), dp(48)).apply {
            marginStart = dp(Mo2Spacing.Sm)
        })
        val editButton = exerciseIconButton(Mo2ActionIcon.Edit, green, "Editar titulo, descricao e GIF")
        editButton.setOnClickListener { showEditCatalogExerciseDialog(selected) }
        titleRow.addView(editButton, LinearLayout.LayoutParams(dp(48), dp(48)).apply {
            marginStart = dp(Mo2Spacing.Sm)
        })
        root.addView(titleRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(Mo2Spacing.Xl)
        })

        val tagsScroll = HorizontalScrollView(this)
        tagsScroll.isHorizontalScrollBarEnabled = false
        val tags = LinearLayout(this)
        tags.orientation = LinearLayout.HORIZONTAL
        Mo2ExerciseCatalogUiRules.displayTags(
            selected.muscle,
            Mo2ExerciseCatalogUiRules.equipmentLabel(selected.name, selected.equipment),
            selected.type,
            selected.level,
        ).forEach { tag -> tags.addView(exerciseTag(tag)) }
        tagsScroll.addView(tags)
        root.addView(tagsScroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(Mo2Spacing.Sm)
        })

        val mediaFrame = FrameLayout(this)
        mediaFrame.background = rounded(surface, dp(Mo2Radius.Sm), border)
        mediaFrame.clipToOutline = true
        val media = RemoteExerciseMediaView(this, selected.links, showSourceLabel = false)
        mediaFrame.addView(media, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT,
        ))
        val playbackButton = exerciseIconButton(Mo2ActionIcon.Pause, white, "Pausar ou reproduzir GIF")
        val playbackIcon = playbackButton.getChildAt(0) as Mo2ActionIconView
        playbackButton.setOnClickListener {
            val playing = media.togglePlayback()
            playbackIcon.updateIcon(if (playing) Mo2ActionIcon.Pause else Mo2ActionIcon.Play)
        }
        mediaFrame.addView(playbackButton, FrameLayout.LayoutParams(dp(44), dp(44), Gravity.BOTTOM or Gravity.END).apply {
            setMargins(0, 0, dp(Mo2Spacing.Md), dp(Mo2Spacing.Md))
        })
        val mediaSize = (resources.displayMetrics.widthPixels - dp(Mo2Spacing.Lg * 2))
            .coerceAtMost(dp(420))
            .coerceAtLeast(dp(240))
        root.addView(mediaFrame, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            mediaSize,
        ).apply {
            topMargin = dp(Mo2Spacing.Lg)
        })

        val primaryActions = LinearLayout(this)
        primaryActions.orientation = LinearLayout.HORIZONTAL
        val addToWorkout = exerciseCommandButton(
            Mo2ActionIcon.Plus,
            "Adicionar ao treino",
            primary = true,
        )
        addToWorkout.setOnClickListener { showAddCatalogExerciseToWorkoutDialog(selected) }
        primaryActions.addView(addToWorkout, LinearLayout.LayoutParams(0, dp(56), 1f))
        val registerSet = exerciseCommandButton(
            Mo2ActionIcon.Register,
            "Registrar serie",
            primary = false,
        )
        registerSet.setOnClickListener { showRegisterCatalogExerciseDialog(selected) }
        primaryActions.addView(registerSet, LinearLayout.LayoutParams(0, dp(56), 1f).apply {
            marginStart = dp(Mo2Spacing.Sm)
        })
        root.addView(primaryActions, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(Mo2Spacing.Md)
        })

        root.addView(exerciseSectionHeading("Como executar"))
        Mo2ExerciseCatalogUiRules.executionSteps(
            selected.name,
            selected.equipment,
            selected.movement,
            selected.description,
        ).forEachIndexed { index, step ->
            root.addView(exerciseInstructionStep(index + 1, step))
        }

        if (selected.technicalCare.isNotBlank()) {
            root.addView(exerciseSafetyNote(selected.technicalCare))
        }

        val musclesRow = LinearLayout(this)
        musclesRow.orientation = LinearLayout.HORIZONTAL
        val primaryMuscleInfo = exerciseMuscleInfo(
            "Principal",
            selected.primary.ifBlank { selected.muscle },
        )
        val secondaryMuscleInfo = exerciseMuscleInfo(
            "Secundarios",
            selected.secondary.ifBlank { "Sem destaque" },
        )
        musclesRow.addView(
            primaryMuscleInfo,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        musclesRow.addView(
            secondaryMuscleInfo,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(Mo2Spacing.Sm)
            },
        )
        musclesRow.post {
            val contentHeight = maxOf(primaryMuscleInfo.measuredHeight, secondaryMuscleInfo.measuredHeight)
            listOf(primaryMuscleInfo, secondaryMuscleInfo).forEach { muscleInfo ->
                val params = muscleInfo.layoutParams as LinearLayout.LayoutParams
                if (params.height != contentHeight) {
                    params.height = contentHeight
                    muscleInfo.layoutParams = params
                }
            }
        }
        root.addView(musclesRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(Mo2Spacing.Md)
        })

        val manualAlternatives = manualAlternativeIdsFor(selected.id)
        root.addView(exerciseSectionHeading(
            if (manualAlternatives == null) "Alternativas" else "Alternativas personalizadas",
            "Editar",
        ) { showEditCatalogAlternativesDialog(selected) })
        val alternativesHost = LinearLayout(this)
        alternativesHost.orientation = LinearLayout.VERTICAL
        alternativesHost.minimumHeight = dp(64)
        alternativesHost.addView(label("Carregando alternativas...", muted, 14f, false))
        root.addView(alternativesHost)
        Thread {
            val alternatives = alternativesFor(selected)
            val alternativeIds = alternatives.map(CatalogExercise::id).toSet()
            val preferred = preferredAlternativeFor(selected)?.takeIf { it.id in alternativeIds }
            runOnUiThread {
                if (currentTab != "exercises" || exerciseRenderGeneration != renderGeneration) {
                    return@runOnUiThread
                }
                alternativesHost.removeAllViews()
                if (alternatives.isEmpty()) {
                    alternativesHost.addView(label(
                        "Nenhum alternativo configurado para este exercicio.",
                        muted,
                        14f,
                        false,
                    ))
                }
                alternatives.forEach { alternative ->
                    alternativesHost.addView(
                        exerciseAlternativeRow(
                            selected,
                            alternative,
                            preferred?.id == alternative.id,
                        ),
                    )
                }
            }
        }.start()

        val relatedItems = if (currentQuery.isBlank() && selectedMuscle == "Todos") {
            catalogItems.filter { exercise ->
                exercise.id != selected.id &&
                    exercise.muscle == selected.muscle &&
                    exercise.id !in hiddenIds
            }
        } else {
            filtered.filter { it.id != selected.id }
        }
        val relatedTitle = when {
            currentQuery.isNotBlank() -> "Resultados (" + filtered.size + ")"
            selectedMuscle !in setOf("Todos", "Favoritos", "Ocultos") -> selectedMuscle
            else -> "Mais para " + selected.muscle
        }
        root.addView(exerciseSectionHeading(relatedTitle))
        if (relatedItems.isEmpty()) {
            root.addView(label("Nenhum outro exercicio neste recorte.", muted, 14f, false))
        } else {
            val resultLimit = prefs.getInt("catalog_compact_result_limit", 8).coerceIn(8, 48)
            relatedItems.take(resultLimit).forEach { exercise ->
                root.addView(exerciseCatalogListRow(exercise, exercise.id in favoriteIds))
            }
            if (relatedItems.size > resultLimit) {
                val more = actionButton("Mostrar mais", surface2, green)
                more.setOnClickListener {
                    prefs.edit()
                        .putInt("catalog_compact_result_limit", (resultLimit + 8).coerceAtMost(48))
                        .apply()
                    render()
                }
                root.addView(buttonParams(more))
            }
        }
    }

    private fun loadExerciseCatalogAsync() {
        if (catalogLoading) return
        catalogLoading = true
        Thread {
            val loaded = loadExerciseCatalog()
            runOnUiThread {
                catalogCache = loaded
                catalogLoading = false
                resetCatalogDerivedCaches()
                if (currentTab == "exercises") render()
            }
        }.start()
    }

    private fun exerciseCatalogAppBar(
        catalogSize: Int,
        selectedFilter: String,
        selected: CatalogExercise?,
    ): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL

        val back = exerciseIconButton(Mo2ActionIcon.Back, white, "Voltar para Mais", surfaceColor = bg, strokeColor = null)
        back.setOnClickListener { switchTab("more") }
        row.addView(back, LinearLayout.LayoutParams(dp(48), dp(48)))

        val titleColumn = LinearLayout(this)
        titleColumn.orientation = LinearLayout.VERTICAL
        val title = label("Exercicios", white, 24f, true)
        title.includeFontPadding = false
        titleColumn.addView(title)
        titleColumn.addView(label(
            if (catalogSize < 0) "Carregando biblioteca" else
                catalogSize.toString() + " movimentos na sua biblioteca",
            muted,
            12f,
            false,
        ))
        row.addView(titleColumn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(Mo2Spacing.Md)
        })

        val favorites = exerciseIconButton(
            if (selectedFilter == "Favoritos") Mo2ActionIcon.HeartFilled else Mo2ActionIcon.Heart,
            if (selectedFilter == "Favoritos") amber else white,
            if (selectedFilter == "Favoritos") "Mostrar todos" else "Ver favoritos",
            surfaceColor = bg,
            strokeColor = null,
        )
        favorites.setOnClickListener {
            prefs.edit()
                .putString("catalog_muscle", if (selectedFilter == "Favoritos") "Todos" else "Favoritos")
                .remove("catalog_selected")
                .putInt("catalog_compact_result_limit", 8)
                .apply()
            render()
        }
        row.addView(favorites, LinearLayout.LayoutParams(dp(48), dp(48)))

        val more = exerciseIconButton(Mo2ActionIcon.More, white, "Mais opcoes", surfaceColor = bg, strokeColor = null)
        more.setOnClickListener { anchor -> showExerciseCatalogMenu(anchor, selected, selectedFilter) }
        row.addView(more, LinearLayout.LayoutParams(dp(48), dp(48)))
        return row
    }

    private fun exerciseSearchBar(currentQuery: String): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL

        val searchBox = LinearLayout(this)
        searchBox.orientation = LinearLayout.HORIZONTAL
        searchBox.gravity = Gravity.CENTER_VERTICAL
        searchBox.setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Xs), 0)
        searchBox.background = rounded(surface2, dp(Mo2Radius.Sm), border)

        searchBox.addView(
            Mo2ActionIconView(this, Mo2ActionIcon.Search, muted),
            LinearLayout.LayoutParams(dp(22), dp(22)),
        )
        val search = EditText(this)
        search.hint = "Buscar exercicio"
        search.setText(currentQuery)
        search.setSingleLine(true)
        search.setTextColor(white)
        search.setHintTextColor(muted)
        search.textSize = accessibleTextSize(15f)
        search.background = null
        search.imeOptions = EditorInfo.IME_ACTION_SEARCH
        search.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        search.setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Sm), 0)
        searchBox.addView(search, LinearLayout.LayoutParams(0, dp(56), 1f))

        val clear = exerciseIconButton(
            Mo2ActionIcon.Clear,
            muted,
            "Limpar busca",
            sizeDp = 40,
            surfaceColor = surface2,
            strokeColor = null,
        )
        clear.visibility = if (currentQuery.isBlank()) View.GONE else View.VISIBLE
        clear.setOnClickListener {
            prefs.edit()
                .remove("catalog_query")
                .remove("catalog_selected")
                .putInt("catalog_compact_result_limit", 8)
                .apply()
            hideKeyboard()
            render()
        }
        searchBox.addView(clear, LinearLayout.LayoutParams(dp(48), dp(48)))
        row.addView(searchBox, LinearLayout.LayoutParams(0, dp(56), 1f))

        val filters = exerciseIconButton(Mo2ActionIcon.Filter, green, "Filtrar exercicios", sizeDp = 52)
        filters.setOnClickListener { showExerciseCatalogFilterDialog() }
        row.addView(filters, LinearLayout.LayoutParams(dp(52), dp(52)).apply {
            marginStart = dp(Mo2Spacing.Sm)
        })

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(value: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(value: CharSequence?, start: Int, before: Int, count: Int) {
                clear.visibility = if (value.isNullOrBlank()) View.GONE else View.VISIBLE
            }
            override fun afterTextChanged(value: Editable?) {
                prefs.edit().putString("catalog_query", value?.toString().orEmpty()).apply()
            }
        })
        search.setOnEditorActionListener { _, actionId, _ ->
            if (actionId != EditorInfo.IME_ACTION_SEARCH && actionId != EditorInfo.IME_ACTION_DONE) {
                return@setOnEditorActionListener false
            }
            prefs.edit()
                .putString("catalog_query", search.textValue())
                .remove("catalog_selected")
                .putInt("catalog_compact_result_limit", 8)
                .apply()
            hideKeyboard()
            render()
            true
        }

        return row.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dp(Mo2Spacing.Xl)
            }
        }
    }

    private fun exerciseQuickFilters(selectedFilter: String): View {
        val scroll = HorizontalScrollView(this)
        scroll.isHorizontalScrollBarEnabled = false
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val filters = Mo2ExerciseCatalogUiRules.quickFilters.toMutableList()
        if (selectedFilter !in filters) filters.add(selectedFilter)
        filters.forEach { filter ->
            val active = filter == selectedFilter
            val chip = label(filter, if (active) onGreen else white, 14f, true)
            chip.gravity = Gravity.CENTER
            chip.setPadding(dp(Mo2Spacing.Lg), 0, dp(Mo2Spacing.Lg), 0)
            chip.minHeight = dp(42)
            chip.background = rounded(
                if (active) green else surface,
                dp(Mo2Radius.Sm),
                if (active) green else border,
            )
            chip.isClickable = true
            chip.isFocusable = true
            chip.contentDescription = "Filtrar por " + filter
            chip.setOnClickListener {
                prefs.edit()
                    .putString("catalog_muscle", filter)
                    .remove("catalog_selected")
                    .putInt("catalog_compact_result_limit", 8)
                    .apply()
                render()
            }
            row.addView(chip, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(42),
            ).apply {
                marginEnd = dp(Mo2Spacing.Sm)
            })
        }
        scroll.addView(row)
        return scroll.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dp(Mo2Spacing.Md)
            }
        }
    }

    private fun exerciseIconButton(
        icon: Mo2ActionIcon,
        tint: Int,
        description: String,
        sizeDp: Int = 48,
        surfaceColor: Int = surface2,
        strokeColor: Int? = border,
    ): FrameLayout {
        val button = FrameLayout(this)
        button.background = rounded(surfaceColor, dp(Mo2Radius.Pill), strokeColor)
        button.foreground = Mo2Drawables.rippleForeground(
            this,
            Mo2Colors.Ripple,
            Mo2Radius.Pill,
        )
        button.clipToOutline = true
        button.isClickable = true
        button.isFocusable = true
        button.contentDescription = description
        button.tooltipText = description
        val iconView = Mo2ActionIconView(this, icon, tint)
        button.addView(iconView, FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
        button.minimumWidth = dp(sizeDp)
        button.minimumHeight = dp(sizeDp)
        return button
    }

    private fun exerciseTag(text: String): View {
        val tag = label(text, white, 12f, true)
        tag.gravity = Gravity.CENTER
        tag.setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Md), 0)
        tag.background = rounded(surface2, dp(Mo2Radius.Sm), border)
        return tag.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(32),
            ).apply {
                marginEnd = dp(Mo2Spacing.Sm)
            }
        }
    }

    private fun exerciseCommandButton(
        icon: Mo2ActionIcon,
        text: String,
        primary: Boolean,
    ): LinearLayout {
        val button = LinearLayout(this)
        button.orientation = LinearLayout.HORIZONTAL
        button.gravity = Gravity.CENTER
        button.background = Mo2Drawables.pressed(
            context = this,
            color = if (primary) green else surface2,
            pressedColor = if (primary) Mo2Colors.PrimaryDark else surface3,
            radiusDp = Mo2Radius.Pill,
            strokeColor = if (primary) green else border,
        )
        button.foreground = Mo2Drawables.rippleForeground(
            this,
            Mo2Colors.Ripple,
            Mo2Radius.Pill,
        )
        button.clipToOutline = true
        button.isClickable = true
        button.isFocusable = true
        button.contentDescription = text
        button.addView(
            Mo2ActionIconView(this, icon, if (primary) onGreen else green),
            LinearLayout.LayoutParams(dp(21), dp(21)),
        )
        val textView = label(text, if (primary) onGreen else white, 14f, true)
        textView.gravity = Gravity.CENTER
        textView.maxLines = 2
        button.addView(textView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            marginStart = dp(Mo2Spacing.Sm)
        })
        return button
    }

    private fun exerciseSectionHeading(
        text: String,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
    ): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val heading = label(text, white, 20f, true)
        heading.includeFontPadding = false
        row.addView(heading, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        if (actionLabel != null && onAction != null) {
            val action = LinearLayout(this)
            action.orientation = LinearLayout.HORIZONTAL
            action.gravity = Gravity.CENTER
            action.setPadding(dp(Mo2Spacing.Sm), 0, 0, 0)
            action.isClickable = true
            action.isFocusable = true
            action.contentDescription = actionLabel + " " + text
            action.addView(
                Mo2ActionIconView(this, Mo2ActionIcon.Edit, green),
                LinearLayout.LayoutParams(dp(18), dp(18)),
            )
            action.addView(label(actionLabel, green, 14f, true), LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                marginStart = dp(Mo2Spacing.Xs)
            })
            action.setOnClickListener { onAction() }
            row.addView(action, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(44),
            ))
        }
        return row.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dp(Mo2Spacing.Xxl)
                bottomMargin = dp(Mo2Spacing.Md)
            }
        }
    }

    private fun exerciseInstructionStep(number: Int, text: String): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.TOP
        val marker = label(number.toString(), green, 13f, true)
        marker.gravity = Gravity.CENTER
        marker.background = rounded(Mo2Colors.PrimarySoft, dp(Mo2Radius.Pill))
        row.addView(marker, LinearLayout.LayoutParams(dp(28), dp(28)))
        val instruction = label(text, white, 15f, false)
        instruction.setLineSpacing(0f, 1.12f)
        row.addView(instruction, LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ).apply {
            marginStart = dp(Mo2Spacing.Md)
        })
        return row.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                bottomMargin = dp(Mo2Spacing.Md)
            }
        }
    }

    private fun exerciseSafetyNote(text: String): View {
        val note = LinearLayout(this)
        note.orientation = LinearLayout.HORIZONTAL
        note.gravity = Gravity.TOP
        note.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md))
        note.background = rounded(surface2, dp(Mo2Radius.Sm), amber)
        note.addView(
            Mo2ActionIconView(this, Mo2ActionIcon.Warning, amber),
            LinearLayout.LayoutParams(dp(22), dp(22)),
        )
        val message = label(text, white, 14f, false)
        note.addView(message, LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ).apply {
            marginStart = dp(Mo2Spacing.Md)
        })
        return note
    }

    private fun exerciseMuscleInfo(title: String, value: String): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md))
        box.background = rounded(surface, dp(Mo2Radius.Sm), border)
        box.addView(label(title, muted, 11f, true))
        val valueLabel = label(value, white, 14f, true)
        box.addView(valueLabel)
        return box
    }

    private fun exerciseAlternativeRow(
        selected: CatalogExercise,
        alternative: CatalogExercise,
        preferred: Boolean,
    ): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm))
        row.background = rounded(surface2, dp(Mo2Radius.Sm), if (preferred) amber else border)
        row.isClickable = true
        row.isFocusable = true
        row.contentDescription = "Abrir " + alternative.name
        row.setOnClickListener {
            prefs.edit()
                .putString("catalog_selected", alternative.id)
                .putString("catalog_muscle", "Todos")
                .remove("catalog_query")
                .apply()
            render()
        }

        val iconBox = FrameLayout(this)
        iconBox.background = rounded(surface3, dp(Mo2Radius.Sm))
        iconBox.addView(
            Mo2ActionIconView(this, Mo2ActionIcon.Dumbbell, green),
            FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER),
        )
        row.addView(iconBox, LinearLayout.LayoutParams(dp(48), dp(48)))

        val textColumn = LinearLayout(this)
        textColumn.orientation = LinearLayout.VERTICAL
        val name = label(alternative.name, white, 15f, true)
        name.maxLines = 2
        textColumn.addView(name)
        val compatibility = Mo2ExerciseAlternativeEngine.compatibilityLabel(
            selected.toAlternativeProfile(),
            alternative.toAlternativeProfile(),
        )
        textColumn.addView(label(
            compatibility + " | " +
                Mo2ExerciseCatalogUiRules.equipmentLabel(alternative.name, alternative.equipment),
            if (preferred) amber else muted,
            12f,
            preferred,
        ))
        row.addView(textColumn, LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ).apply {
            marginStart = dp(Mo2Spacing.Md)
        })

        val star = exerciseIconButton(
            if (preferred) Mo2ActionIcon.StarFilled else Mo2ActionIcon.Star,
            if (preferred) amber else muted,
            if (preferred) "Alternativo preferido" else "Definir como preferido",
            sizeDp = 40,
            surfaceColor = surface2,
            strokeColor = null,
        )
        star.setOnClickListener { setPreferredAlternative(selected, alternative) }
        row.addView(star, LinearLayout.LayoutParams(dp(48), dp(48)))
        row.addView(
            Mo2ActionIconView(this, Mo2ActionIcon.ChevronRight, muted),
            LinearLayout.LayoutParams(dp(20), dp(20)),
        )
        return row.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                bottomMargin = dp(Mo2Spacing.Sm)
            }
        }
    }

    private fun exerciseCatalogListRow(exercise: CatalogExercise, favorite: Boolean): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Md))
        row.background = rounded(surface, dp(Mo2Radius.Sm), border)
        row.isClickable = true
        row.isFocusable = true
        row.contentDescription = "Abrir " + exercise.name
        row.setOnClickListener {
            prefs.edit().putString("catalog_selected", exercise.id).apply()
            render()
        }
        val iconBox = FrameLayout(this)
        iconBox.background = rounded(surface2, dp(Mo2Radius.Sm))
        iconBox.addView(
            Mo2ActionIconView(this, Mo2ActionIcon.Dumbbell, green),
            FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER),
        )
        row.addView(iconBox, LinearLayout.LayoutParams(dp(48), dp(48)))

        val textColumn = LinearLayout(this)
        textColumn.orientation = LinearLayout.VERTICAL
        val name = label(exercise.name, white, 15f, true)
        name.maxLines = 2
        textColumn.addView(name)
        textColumn.addView(label(
            exercise.muscle + " | " +
                Mo2ExerciseCatalogUiRules.equipmentLabel(exercise.name, exercise.equipment),
            muted,
            12f,
            false,
        ))
        row.addView(textColumn, LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ).apply {
            marginStart = dp(Mo2Spacing.Md)
        })
        if (favorite) {
            row.addView(
                Mo2ActionIconView(this, Mo2ActionIcon.HeartFilled, amber),
                LinearLayout.LayoutParams(dp(20), dp(20)).apply {
                    marginEnd = dp(Mo2Spacing.Sm)
                },
            )
        }
        row.addView(
            Mo2ActionIconView(this, Mo2ActionIcon.ChevronRight, muted),
            LinearLayout.LayoutParams(dp(20), dp(20)),
        )
        return row.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                bottomMargin = dp(Mo2Spacing.Sm)
            }
        }
    }

    private fun showExerciseCatalogMenu(
        anchor: View,
        selected: CatalogExercise?,
        selectedFilter: String,
    ) {
        val popup = PopupMenu(this, anchor)
        popup.menu.add(0, 1, 0, "Preparar midias do treino")
        popup.menu.add(
            0,
            2,
            1,
            if (selectedFilter == "Ocultos") "Voltar ao catalogo" else "Ver exercicios ocultos",
        )
        if (selected != null) {
            popup.menu.add(
                0,
                3,
                2,
                if (selected.id in hiddenCatalogIds()) "Restaurar exercicio" else "Ocultar exercicio",
            )
        }
        popup.menu.add(0, 4, 3, "Limpar cache de midia (" + mediaCacheSizeLabel() + ")")
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> prefetchCurrentWorkoutMedia()
                2 -> {
                    prefs.edit()
                        .putString("catalog_muscle", if (selectedFilter == "Ocultos") "Todos" else "Ocultos")
                        .remove("catalog_selected")
                        .apply()
                    render()
                }
                3 -> selected?.let(::toggleHiddenCatalogExercise)
                4 -> clearMediaCache()
            }
            true
        }
        popup.show()
    }

    private fun showExerciseCatalogFilterDialog() {
        val filters = (listOf("Todos", "Favoritos", "Ocultos", "Pernas") +
            catalog.map(CatalogExercise::muscle).distinct().sorted()).distinct()
        val selected = prefs.getString("catalog_muscle", "Todos") ?: "Todos"
        val checked = filters.indexOf(selected).coerceAtLeast(0)
        val dialog = AlertDialog.Builder(this)
            .setTitle("Filtrar exercicios")
            .setSingleChoiceItems(filters.toTypedArray(), checked) { target, index ->
                prefs.edit()
                    .putString("catalog_muscle", filters[index])
                    .remove("catalog_selected")
                    .putInt("catalog_compact_result_limit", 8)
                    .apply()
                target.dismiss()
                render()
            }
            .setNegativeButton("Cancelar", null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
        }
        dialog.show()
    }

    private fun showAddCatalogExerciseToWorkoutDialog(exercise: CatalogExercise) {
        val availablePlans = plans
        val labels = availablePlans.map { plan -> plan.title + " - " + plan.focus }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Adicionar ao treino")
            .setItems(labels.toTypedArray()) { _, index ->
                val plan = availablePlans[index]
                if (plan.exercises.any {
                    it.catalogExerciseId == exercise.id || normalized(it.name) == normalized(exercise.name)
                }) {
                    Toast.makeText(this, "Este exercicio ja esta em " + plan.title + ".", Toast.LENGTH_SHORT).show()
                    return@setItems
                }
                val notes = exercise.technicalCare
                    .ifBlank { exercise.description }
                    .ifBlank { "Mantenha a execucao controlada." }
                replacePlanExercises(
                    index,
                    plan.exercises + ExercisePlan(
                        name = exercise.name,
                        target = "3 x 10",
                        rest = "60s",
                        notes = notes,
                        catalogExerciseId = exercise.id,
                    ),
                )
                Toast.makeText(this, exercise.name + " adicionado a " + plan.title + ".", Toast.LENGTH_LONG).show()
            }
            .setNegativeButton("Cancelar", null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
        }
        dialog.show()
    }

    private fun showRegisterCatalogExerciseDialog(exercise: CatalogExercise) {
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Md))
        content.addView(label(exercise.name, white, 21f, true))
        content.addView(label("Registre a serie feita agora. Os dados ficam no historico local.", muted, 13f, false))
        val reps = input("Repeticoes", "10")
        reps.inputType = InputType.TYPE_CLASS_NUMBER
        val lastLoad = lastLoadFor(exercise.name)
        val load = input(
            "Carga em kg",
            lastLoad.takeUnless { it.replace(',', '.').toDoubleOrNull() == 0.0 }.orEmpty(),
        )
        load.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        val rir = input("RIR (opcional)", "2")
        rir.inputType = InputType.TYPE_CLASS_NUMBER
        val rpe = input("RPE (opcional)", "8")
        rpe.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        content.addView(label("Repeticoes", muted, 12f, true).apply {
            setPadding(0, dp(Mo2Spacing.Sm), 0, 0)
        })
        content.addView(reps)
        content.addView(label("Carga em kg", muted, 12f, true).apply {
            setPadding(0, dp(Mo2Spacing.Sm), 0, 0)
        })
        content.addView(load)
        content.addView(label("RIR", muted, 12f, true).apply {
            setPadding(0, dp(Mo2Spacing.Sm), 0, 0)
        })
        content.addView(rir)
        content.addView(label("RPE", muted, 12f, true).apply {
            setPadding(0, dp(Mo2Spacing.Sm), 0, 0)
        })
        content.addView(rpe)

        val dialog = AlertDialog.Builder(this)
            .setView(content)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Registrar", null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(green)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if ((reps.textValue().toIntOrNull() ?: 0) <= 0) {
                    reps.error = "Informe as repeticoes"
                    return@setOnClickListener
                }
                saveSet(
                    exercise = exercise.name,
                    repsRaw = reps.textValue(),
                    loadRaw = load.textValue(),
                    rirRaw = rir.textValue(),
                    rpeRaw = rpe.textValue(),
                    notes = "Catalogo: " + exercise.muscle,
                    renderAfter = false,
                )
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun showEditCatalogExerciseDialog(exercise: CatalogExercise) {
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(16), dp(16), dp(16), dp(10))
        content.addView(label("EDITAR EXERCICIO", green, 13f, true))
        content.addView(label(exercise.name, white, 22f, true))
        content.addView(label("As alteracoes ficam somente neste celular e podem ser restauradas.", muted, 13f, false))
        val title = input("Titulo", exercise.name)
        val description = textArea("Descricao da execucao", exercise.description)
        val links = textArea("Links HTTPS ou midia incluida no app, um por linha", exercise.links.joinToString("\n"))
        links.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_VARIATION_URI
        content.addView(title)
        content.addView(description)
        content.addView(links)
        content.addView(label("Uma URL de GIF animado e exibida diretamente; varias URLs alternam como frames.", muted, 12f, false))

        val scroll = ScrollView(this)
        scroll.addView(content)
        val hasOverride = safeObject("catalog_exercise_overrides").has(exercise.id)
        val dialog = AlertDialog.Builder(this)
            .setView(scroll)
            .setNegativeButton("Cancelar", null)
            .setNeutralButton("Restaurar", null)
            .setPositiveButton("Salvar", null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(green)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(if (hasOverride) danger else muted)
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).isEnabled = hasOverride
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (saveCatalogExerciseOverride(exercise, title.textValue(), description.textValue(), links.textValue())) {
                    dialog.dismiss()
                }
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                restoreCatalogExercise(exercise.id)
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun showEditCatalogAlternativesDialog(exercise: CatalogExercise) {
        val hiddenIds = hiddenCatalogIds()
        val available = catalog.filter { candidate ->
            candidate.id != exercise.id && candidate.id !in hiddenIds
        }
        val validIds = available.map(CatalogExercise::id).toSet()
        val manualIds = manualAlternativeIdsFor(exercise.id)
        val selectedIds = linkedSetOf<String>()
        val initialIds = manualIds ?: automaticAlternativesFor(exercise).take(8).map(CatalogExercise::id)
        selectedIds.addAll(
            Mo2ExerciseAlternativeEngine.normalizeManualIds(
                currentId = exercise.id,
                ids = initialIds,
                validIds = validIds,
            ),
        )

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(18), dp(18), dp(18), dp(12))
        content.addView(label("EDITAR ALTERNATIVOS", green, 13f, true))
        content.addView(label(exercise.name, white, 22f, true))
        content.addView(label(
            "Selecione ate " + Mo2ExerciseAlternativeEngine.maxManualAlternatives() +
                " substitutos. O ranking automatico prioriza regiao e padrao de movimento.",
            muted,
            13f,
            false,
        ))

        val search = input("Buscar exercicio, musculo ou equipamento", "")
        val selectedCount = label("", muted, 13f, true)
        val results = LinearLayout(this)
        results.orientation = LinearLayout.VERTICAL
        content.addView(search)
        content.addView(selectedCount)
        content.addView(results)

        fun updateSelectedCount() {
            selectedCount.text = selectedIds.size.toString() + " selecionados"
        }

        lateinit var renderResults: () -> Unit
        renderResults = {
            results.removeAllViews()
            val query = search.textValue()
            val candidates = if (query.isBlank()) {
                val byId = available.associateBy(CatalogExercise::id)
                val selected = selectedIds.mapNotNull(byId::get)
                (selected + automaticAlternativesFor(exercise))
                    .distinctBy(CatalogExercise::id)
                    .take(24)
            } else {
                available.filter { candidate -> matchesCatalogQuery(candidate, query) }.take(30)
            }

            if (candidates.isEmpty()) {
                results.addView(label("Nenhum exercicio encontrado para esta busca.", muted, 14f, false))
            }
            candidates.forEach { candidate ->
                val item = card(if (candidate.id in selectedIds) surface3 else surface2)
                item.orientation = LinearLayout.VERTICAL
                val check = CheckBox(this)
                check.text = candidate.name
                check.isChecked = candidate.id in selectedIds
                check.setTextColor(white)
                check.textSize = accessibleTextSize(16f)
                check.gravity = Gravity.CENTER_VERTICAL
                check.minHeight = dp(48)
                check.buttonTintList = ColorStateList(
                    arrayOf(
                        intArrayOf(android.R.attr.state_checked),
                        intArrayOf(),
                    ),
                    intArrayOf(green, border),
                )
                item.addView(check)
                val compatibility = Mo2ExerciseAlternativeEngine.compatibilityLabel(
                    exercise.toAlternativeProfile(),
                    candidate.toAlternativeProfile(),
                )
                item.addView(label(
                    compatibility + " | " +
                        Mo2ExerciseCatalogUiRules.equipmentLabel(candidate.name, candidate.equipment),
                    muted,
                    12f,
                    false,
                ))
                check.setOnCheckedChangeListener { button, checked ->
                    if (checked && candidate.id !in selectedIds &&
                        selectedIds.size >= Mo2ExerciseAlternativeEngine.maxManualAlternatives()
                    ) {
                        Toast.makeText(
                            this,
                            "Limite de " + Mo2ExerciseAlternativeEngine.maxManualAlternatives() + " alternativos.",
                            Toast.LENGTH_SHORT,
                        ).show()
                        button.isChecked = false
                        return@setOnCheckedChangeListener
                    }
                    if (checked) selectedIds.add(candidate.id) else selectedIds.remove(candidate.id)
                    item.background = rounded(
                        if (checked) surface3 else surface2,
                        dp(Mo2Radius.Lg),
                        border,
                    )
                    updateSelectedCount()
                }
                item.setOnClickListener { check.toggle() }
                results.addView(item)
            }
            updateSelectedCount()
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(value: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(value: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(value: Editable?) = renderResults()
        })
        renderResults()

        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.isVerticalScrollBarEnabled = true
        scroll.addView(content)
        val dialog = AlertDialog.Builder(this)
            .setView(scroll)
            .setNegativeButton("Cancelar", null)
            .setNeutralButton("Usar automatico", null)
            .setPositiveButton("Salvar", null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.window?.setLayout(
                (resources.displayMetrics.widthPixels * 0.94f).roundToInt(),
                (resources.displayMetrics.heightPixels * 0.88f).roundToInt(),
            )
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(green)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(if (manualIds == null) muted else amber)
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).isEnabled = manualIds != null
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                saveCatalogAlternativeOverride(exercise, selectedIds)
                dialog.dismiss()
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                clearCatalogAlternativeOverride(exercise.id)
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun manualAlternativeIdsFor(exerciseId: String): List<String>? {
        val overrides = safeObject("catalog_alternative_overrides")
        if (!overrides.has(exerciseId)) return null
        return jsonStringList(overrides.optJSONArray(exerciseId)).distinct()
    }

    private fun saveCatalogAlternativeOverride(exercise: CatalogExercise, selectedIds: Iterable<String>) {
        val normalizedIds = Mo2ExerciseAlternativeEngine.normalizeManualIds(
            currentId = exercise.id,
            ids = selectedIds,
            validIds = catalog.map(CatalogExercise::id).toSet(),
        )
        val array = JSONArray()
        normalizedIds.forEach(array::put)
        val overrides = safeObject("catalog_alternative_overrides")
        overrides.put(exercise.id, array)

        val preferred = safeObject("preferred_catalog_alternatives")
        if (preferred.optString(exercise.id) !in normalizedIds) preferred.remove(exercise.id)
        prefs.edit()
            .putString("catalog_alternative_overrides", overrides.toString())
            .putString("preferred_catalog_alternatives", preferred.toString())
            .apply()
        Toast.makeText(this, "Alternativos personalizados salvos.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun clearCatalogAlternativeOverride(exerciseId: String) {
        val overrides = safeObject("catalog_alternative_overrides")
        overrides.remove(exerciseId)
        val editor = prefs.edit()
        if (overrides.length() == 0) {
            editor.remove("catalog_alternative_overrides")
        } else {
            editor.putString("catalog_alternative_overrides", overrides.toString())
        }
        editor.apply()
        Toast.makeText(this, "Ranking automatico restaurado.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun saveCatalogExerciseOverride(
        exercise: CatalogExercise,
        titleRaw: String,
        descriptionRaw: String,
        linksRaw: String,
    ): Boolean {
        val title = titleRaw.trim()
        if (title.isBlank()) {
            Toast.makeText(this, "O titulo nao pode ficar vazio.", Toast.LENGTH_SHORT).show()
            return false
        }
        val validation = Mo2PersonalPlanRules.validateMediaLinks(linksRaw)
        if (!validation.isValid) {
            Toast.makeText(this, "Use links HTTPS validos ou uma midia incluida no app.", Toast.LENGTH_SHORT).show()
            return false
        }
        val linksJson = JSONArray()
        validation.links.forEach { link -> linksJson.put(link) }
        val overrides = safeObject("catalog_exercise_overrides")
        overrides.put(exercise.id, JSONObject()
            .put("name", title)
            .put("description", descriptionRaw.trim())
            .put("links", linksJson))
        prefs.edit().putString("catalog_exercise_overrides", overrides.toString()).apply()
        catalogCache = null
        resetCatalogDerivedCaches()
        Toast.makeText(this, "Exercicio personalizado.", Toast.LENGTH_SHORT).show()
        render()
        return true
    }

    private fun restoreCatalogExercise(exerciseId: String) {
        val overrides = safeObject("catalog_exercise_overrides")
        overrides.remove(exerciseId)
        prefs.edit().putString("catalog_exercise_overrides", overrides.toString()).apply()
        catalogCache = null
        resetCatalogDerivedCaches()
        Toast.makeText(this, "Titulo, descricao e GIF originais restaurados.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun syncCatalogPrefs() {
        val catalogVersion = "8.5.0"
        if (prefs.getString("catalog_source_version", "") != catalogVersion) {
            prefs.edit()
                .putString("catalog_source_version", catalogVersion)
                .remove("catalog_muscle")
                .remove("catalog_selected")
                .remove("catalog_query")
                .apply()
        }
    }

    private fun loadExerciseCatalog(): List<CatalogExercise> {
        return try {
            val raw = assets.open("exercise_catalog.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val array = JSONArray(raw)
            val overrides = safeObject("catalog_exercise_overrides")
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                val base = CatalogExercise(
                    id = item.optString("id"),
                    name = item.optString("name"),
                    slug = item.optString("slug"),
                    muscle = item.optString("muscle"),
                    subgroup = item.optString("subgroup"),
                    movement = item.optString("movement"),
                    type = item.optString("type"),
                    level = item.optString("level"),
                    primary = item.optString("primary"),
                    secondary = item.optString("secondary"),
                    equipment = item.optString("equipment"),
                    alternatives = item.optString("alternatives"),
                    description = item.optString("description"),
                    technicalCare = item.optString("technicalCare"),
                    source = item.optString("source"),
                    sourceId = item.optString("sourceId"),
                    status = item.optString("status"),
                    review = item.optString("review"),
                    links = jsonStringList(item.optJSONArray("links")),
                )
                applyCatalogExerciseOverride(base, overrides.optJSONObject(base.id))
            }.filter { it.name.isNotBlank() && it.muscle.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun resetCatalogDerivedCaches() {
        catalogQueryTokensCache.clear()
        catalogSearchIndexCache.clear()
        catalogNameIndexCache.clear()
        catalogMatchCache.clear()
        catalogMatchMissCache.clear()
    }

    private fun applyCatalogExerciseOverride(base: CatalogExercise, override: JSONObject?): CatalogExercise {
        if (override == null) return base
        return base.copy(
            name = override.optString("name", base.name).ifBlank { base.name },
            description = if (override.has("description")) override.optString("description") else base.description,
            links = if (override.has("links")) jsonStringList(override.optJSONArray("links")) else base.links,
        )
    }

    private fun jsonStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            array.optString(index).takeIf { it.isNotBlank() }
        }
    }

    private fun alternativesFor(exercise: CatalogExercise): List<CatalogExercise> {
        val hiddenIds = hiddenCatalogIds()
        val byId = catalog.associateBy(CatalogExercise::id)
        val manualIds = manualAlternativeIdsFor(exercise.id)
        if (manualIds != null) {
            return manualIds.mapNotNull(byId::get)
                .filter { candidate -> candidate.id != exercise.id && candidate.id !in hiddenIds }
        }
        return automaticAlternativesFor(exercise)
            .filter { candidate -> candidate.id !in hiddenIds }
            .take(8)
    }

    private fun automaticAlternativesFor(
        exercise: CatalogExercise,
        excludedIds: Set<String> = emptySet(),
    ): List<CatalogExercise> {
        val byId = catalog.associateBy(CatalogExercise::id)
        val profiles = catalog.map { candidate -> candidate.toAlternativeProfile() }
        return Mo2ExerciseAlternativeEngine.rank(
            current = exercise.toAlternativeProfile(),
            candidates = profiles,
            excludedIds = excludedIds,
        ).mapNotNull { match -> byId[match.id] }
    }

    private fun CatalogExercise.toAlternativeProfile(): Mo2ExerciseProfile {
        return Mo2ExerciseProfile(
            id = id,
            name = name,
            slug = slug,
            muscle = muscle,
            subgroup = subgroup,
            movement = movement,
            type = type,
            level = level,
            primary = primary,
            equipment = equipment,
            alternatives = alternatives,
        )
    }

    private fun matchesCatalogQuery(exercise: CatalogExercise, query: String): Boolean {
        val tokens = catalogQueryTokensCache.getOrPut(query) {
            normalized(query).split(" ").filter { it.isNotBlank() }
        }
        if (tokens.isEmpty()) return true
        val haystack = catalogSearchIndexCache.getOrPut(exercise.id) {
            normalized(listOf(
                exercise.name,
                exercise.slug,
                exercise.muscle,
                exercise.subgroup,
                exercise.primary,
                exercise.secondary,
                exercise.equipment,
                exercise.movement,
            ).joinToString(" "))
        }
        return tokens.all { haystack.contains(it) }
    }

    private fun catalogMatchForWorkoutExercise(exercise: ExercisePlan): CatalogExercise? {
        exercise.catalogExerciseId?.let { id ->
            catalog.firstOrNull { it.id == id }?.let { return it }
        }
        return catalogMatchForWorkoutExercise(exercise.name)
    }

    private fun catalogMatchForWorkoutExercise(name: String): CatalogExercise? {
        val cacheKey = normalized(name)
        catalogMatchCache[cacheKey]?.let { return it }
        if (cacheKey in catalogMatchMissCache) return null

        val hidden = hiddenCatalogIds()
        val available = catalog.filter { !hidden.contains(it.id) }
        val aliases = workoutCatalogAliases(name)
        val matched = bestCatalogMatch(aliases, available.filter { it.links.isNotEmpty() })
            ?: bestCatalogMatch(aliases, available)
        if (matched == null) {
            catalogMatchMissCache.add(cacheKey)
        } else {
            catalogMatchCache[cacheKey] = matched
        }
        return matched
    }

    private fun bestCatalogMatch(aliases: List<String>, candidates: List<CatalogExercise>): CatalogExercise? {
        var best: CatalogExercise? = null
        var bestScore = 0
        aliases.forEach { alias ->
            val aliasNorm = normalized(alias)
            val tokens = aliasNorm.split(" ").filter { it.length > 2 && it !in listOf("com", "para", "sem") }
            candidates.forEach { candidate ->
                val nameNorm = catalogNameIndexCache.getOrPut(candidate.id) {
                    normalized(candidate.name)
                }
                val haystack = catalogSearchIndexCache.getOrPut(candidate.id) {
                    normalized(listOf(
                        candidate.name,
                        candidate.slug,
                        candidate.muscle,
                        candidate.subgroup,
                        candidate.primary,
                        candidate.secondary,
                        candidate.equipment,
                        candidate.movement,
                    ).joinToString(" "))
                }
                var score = 0
                if (nameNorm == aliasNorm) score += 120
                if (nameNorm.contains(aliasNorm) || aliasNorm.contains(nameNorm)) score += 70
                score += tokens.count { haystack.contains(it) } * 14
                if (candidate.links.isNotEmpty()) score += 4
                if (score > bestScore) {
                    bestScore = score
                    best = candidate
                }
            }
        }
        return best.takeIf { bestScore >= 28 }
    }

    private fun workoutCatalogAliases(name: String): List<String> {
        val key = normalized(name)
        val manual = mapOf(
            normalized("Supino reto ou maquina peitoral") to listOf("Supino reto na maquina", "Supino reto com barra", "Supino reto com halteres", "Chest press horizontal"),
            normalized("Supino reto") to listOf("Supino reto com barra", "Supino reto com halteres", "Supino reto na maquina", "Chest press horizontal"),
            normalized("Supino maquina") to listOf("Supino reto na maquina", "Chest press horizontal", "Supino reto com barra"),
            normalized("Supino inclinado com halteres") to listOf("Supino inclinado com halteres", "Supino inclinado com barra", "Supino inclinado na maquina"),
            normalized("Desenvolvimento de ombros") to listOf("Desenvolvimento na maquina", "Desenvolvimento com halteres", "Desenvolvimento militar com barra"),
            normalized("Elevacao lateral") to listOf("Elevacao lateral com halteres", "Elevacao lateral na maquina", "Elevacao lateral na polia"),
            normalized("Triceps corda") to listOf("Triceps corda na polia", "Triceps barra V na polia", "Triceps barra reta na polia"),
            normalized("Prancha") to listOf("Prancha frontal", "Prancha com toque no ombro", "Prancha lateral"),
            normalized("Puxada frente") to listOf("Puxada frente pegada aberta", "Puxada frente pegada neutra", "Puxada articulada na maquina"),
            normalized("Puxada ou remada") to listOf("Puxada frente pegada aberta", "Remada baixa com triangulo", "Remada sentado na maquina"),
            normalized("Remada baixa") to listOf("Remada baixa com triangulo", "Remada baixa com barra reta", "Remada sentado na maquina"),
            normalized("Remada unilateral") to listOf("Remada unilateral com halter", "Remada baixa unilateral", "Remada serrote"),
            normalized("Face pull") to listOf("Face pull", "Crucifixo inverso na polia", "Remada alta para posterior de ombro"),
            normalized("Rosca direta") to listOf("Rosca direta com barra reta", "Rosca direta com barra W", "Rosca direta com halteres"),
            normalized("Rosca martelo") to listOf("Rosca martelo com halteres", "Rosca martelo na corda", "Rosca martelo cruzada"),
            normalized("Leg press") to listOf("Leg press 45", "Leg press horizontal", "Leg press vertical"),
            normalized("Leg press leve") to listOf("Leg press 45", "Leg press horizontal", "Leg press vertical"),
            normalized("Agachamento livre ou guiado") to listOf("Agachamento livre com barra", "Agachamento no Smith", "Agachamento hack"),
            normalized("Agachamento livre") to listOf("Agachamento livre com barra", "Agachamento frontal", "Agachamento goblet"),
            normalized("Agachamento guiado") to listOf("Agachamento no Smith"),
            normalized("Agachamento no Smith") to listOf("Agachamento no Smith"),
            normalized("Cadeira extensora") to listOf("Cadeira extensora bilateral", "Cadeira extensora com pausa", "Cadeira extensora unilateral"),
            normalized("Mesa flexora") to listOf("Mesa flexora", "Cadeira flexora", "Flexora unilateral"),
            normalized("Stiff") to listOf("Stiff com barra", "Stiff com halteres", "Levantamento terra romeno"),
            normalized("Panturrilha") to listOf("Panturrilha em pe na maquina", "Panturrilha no leg press", "Panturrilha sentada na maquina"),
            normalized("Abdominal na polia") to listOf("Abdominal crunch na polia", "Abdominal crunch na maquina", "Abdominal crunch no solo"),
            normalized("Abdominal ou prancha") to listOf("Abdominal crunch no solo", "Prancha frontal", "Abdominal remador"),
            normalized("Mobilidade final") to listOf("Bird dog", "Dead bug", "Pallof press"),
        )

        val aliases = mutableListOf<String>()
        aliases.addAll(manual[key].orEmpty())
        aliases.add(name)
        name.split(" ou ", ignoreCase = true).map { it.trim() }.filter { it.length > 3 }.forEach { aliases.add(it) }
        return aliases.distinctBy { normalized(it) }
    }

    private fun exerciseMeta(exercise: CatalogExercise): String {
        val equipment = exercise.equipment.ifBlank { "equipamento variavel" }
        val primary = exercise.primary.ifBlank { exercise.subgroup.ifBlank { exercise.muscle } }
        return exercise.muscle + " | " + equipment + " | " + primary
    }

    private fun mediaHealthLabel(exercise: CatalogExercise): String {
        val bundledCount = exercise.links.count { link -> link.startsWith("asset://") }
        val media = when {
            exercise.links.isEmpty() -> "indisponivel"
            bundledCount == exercise.links.size && bundledCount == 1 -> "GIF local"
            bundledCount == exercise.links.size -> bundledCount.toString() + " arquivos locais"
            bundledCount > 0 -> bundledCount.toString() + " locais + " +
                (exercise.links.size - bundledCount).toString() + " remotos"
            exercise.links.size == 1 -> "1 arquivo remoto"
            else -> exercise.links.size.toString() + " frames remotos"
        }
        val status = exercise.status.ifBlank { "fonte externa" }
        return "Midia: " + media + " | " + status
    }

    private fun normalized(text: String): String {
        return Normalizer.normalize(text.lowercase(Locale("pt", "BR")), Normalizer.Form.NFD)
            .replace(combiningMarksRegex, "")
            .replace(nonAlphaNumericRegex, " ")
            .trim()
    }

    private fun renderGoals(root: LinearLayout) {
        val days = goalDaysUntilRace()
        val completed = days != null && days < 0L
        root.addView(goalsRaceHero(days, completed))
        root.addView(goalsRaceEditorCard())
        root.addView(goalsPlanConnectionCard())
        root.addView(goalsTrainingTargetsCard())
    }

    private fun goalsRaceHero(days: Long?, completed: Boolean): View {
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        val icon = FrameLayout(this)
        icon.background = rounded(Mo2Colors.RunningSoft, dp(Mo2Radius.Md), null)
        icon.addView(
            br.com.mo2log.mobile.ui.Mo2NavIconView(this, Mo2NavIcon.Running, Mo2Colors.Running),
            FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER),
        )
        header.addView(icon, LinearLayout.LayoutParams(dp(52), dp(52)))
        val title = LinearLayout(this)
        title.orientation = LinearLayout.VERTICAL
        title.setPadding(dp(Mo2Spacing.Md), 0, 0, 0)
        title.addView(label(if (completed) "PROVA CONCLUIDA" else "META PRINCIPAL", Mo2Colors.Running, 12f, true))
        title.addView(label(goalTitle(), white, 22f, true))
        title.addView(label(goalDistanceLabel() + " | " + goalRaceLongLabel(), muted, 13f, false))
        header.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(Mo2Components.badge(this, if (completed) "CONCLUIDA" else "ATIVA", !completed))
        box.addView(header)

        val metrics = LinearLayout(this)
        metrics.orientation = LinearLayout.HORIZONTAL
        metrics.addView(goalsMetric(
            when {
                days == null -> "-"
                days < 0L -> "Finalizada"
                days == 0L -> "Hoje"
                else -> "D-$days"
            },
            "Contagem",
        ), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(goalsMetric(formatDuration(goalTargetSeconds()), "Tempo alvo"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        metrics.addView(goalsMetric(formatPaceSeconds((goalTargetSeconds().toDouble() / goalTargetDistanceKm()).roundToInt().toLong()), "Pace alvo"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(spacedRow(metrics))
        return box
    }

    private fun goalsMetric(value: String, caption: String): View {
        val item = LinearLayout(this)
        item.orientation = LinearLayout.VERTICAL
        item.gravity = Gravity.CENTER
        item.setPadding(dp(Mo2Spacing.Sm), dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Md))
        item.background = rounded(surface, dp(Mo2Radius.Sm), border)
        item.addView(label(value, white, 16f, true).apply { gravity = Gravity.CENTER })
        item.addView(label(caption, muted, 10f, false).apply { gravity = Gravity.CENTER })
        return item
    }

    private fun goalsRaceEditorCard(): View {
        val box = card(surface)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("PLANEJAMENTO DA PROVA", green, 12f, true))
        box.addView(label("A base que alimenta Home e Corrida", white, 21f, true))
        box.addView(label(
            "Edite aqui a data, a distancia e o tempo alvo. O ciclo e os indicadores das outras abas acompanham esta meta.",
            muted,
            13f,
            false,
        ))

        val date = goalsSettingRow(Mo2ActionIcon.Calendar, "Data da prova", goalRaceLongLabel(), Mo2Colors.Running)
        date.setOnClickListener { showRaceDateEditor() }
        box.addView(date, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = dp(Mo2Spacing.Sm) })

        val distance = goalsSettingRow(Mo2ActionIcon.Target, "Distancia objetivo", goalDistanceLabel(), Mo2Colors.Running)
        distance.setOnClickListener { showRaceDistanceEditor() }
        box.addView(distance, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = dp(Mo2Spacing.Sm) })

        val target = goalsSettingRow(Mo2ActionIcon.Chart, "Tempo alvo", formatDuration(goalTargetSeconds()), Mo2Colors.Running)
        target.setOnClickListener { showRaceTargetEditor() }
        box.addView(target, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = dp(Mo2Spacing.Sm) })
        return box
    }

    private fun goalsSettingRow(icon: Mo2ActionIcon, title: String, value: String, accent: Int): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm))
        row.background = rounded(surface2, dp(Mo2Radius.Sm), border)
        row.addView(Mo2ActionIconView(this, icon, accent), LinearLayout.LayoutParams(dp(22), dp(22)))
        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        text.addView(label(title, muted, 11f, false))
        text.addView(label(value, white, 15f, true))
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(Mo2Spacing.Md)
        })
        row.addView(Mo2ActionIconView(this, Mo2ActionIcon.ChevronRight, muted), LinearLayout.LayoutParams(dp(20), dp(20)))
        return row
    }

    private fun goalsPlanConnectionCard(): View {
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("PLANEJAMENTO CONECTADO", Mo2Colors.Running, 12f, true))
        box.addView(label(
            runningPlan.size.toString() + " sessoes de corrida e " + plans.size + " treinos de musculacao",
            white,
            18f,
            true,
        ))
        box.addView(label(
            "A data da prova desloca as datas relativas do ciclo. As sessoes ja concluidas e o historico permanecem intactos.",
            muted,
            13f,
            false,
        ))
        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        val running = actionButton("Abrir corrida", surface2, Mo2Colors.Running)
        running.setOnClickListener { switchTab("running") }
        actions.addView(running, LinearLayout.LayoutParams(0, dp(56), 1f))
        val plan = actionButton("Abrir plano", surface2, green)
        plan.setOnClickListener { switchTab("more"); prefs.edit().putString("more_section", "plan").apply(); render() }
        actions.addView(plan, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(actions))
        return box
    }

    private fun goalsTrainingTargetsCard(): View {
        val weeklyTarget = input("Meta semanal de series", prefs.getString("goal_week_sets", "60") ?: "60")
        val volumeTarget = input("Meta semanal de volume kg", prefs.getString("goal_week_volume", "12000") ?: "12000")
        val weight = input("Peso corporal", prefs.getString("body_weight", "") ?: "")
        val stats = computeStats(allLogs())
        val box = card(surface)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("METAS DE TREINO", green, 12f, true))
        box.addView(progressLine("Series semana", stats.optInt("week_sets"), weeklyTarget.textValue().toIntOrNull() ?: 60))
        box.addView(progressLine("Volume semana", stats.optInt("week_volume"), volumeTarget.textValue().toIntOrNull() ?: 12000))
        box.addView(weeklyTarget)
        box.addView(volumeTarget)
        box.addView(weight)
        val save = actionButton("Salvar metas de treino", green, onGreen)
        save.setOnClickListener {
            prefs.edit()
                .putString("goal_week_sets", weeklyTarget.textValue())
                .putString("goal_week_volume", volumeTarget.textValue())
                .putString("body_weight", weight.textValue())
                .apply()
            Toast.makeText(this, "Metas de treino salvas.", Toast.LENGTH_SHORT).show()
            render()
        }
        box.addView(buttonParams(save))
        return box
    }

    private fun showRaceDateEditor() {
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Sm))
        content.addView(label("DATA DA PROVA", Mo2Colors.Running, 12f, true))
        content.addView(label("Quando voce quer estar pronto?", white, 21f, true))
        val selected = Calendar.getInstance()
        runCatching {
            selected.time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(goalRaceDay()) ?: Date()
        }
        val picker = DatePicker(this)
        picker.calendarViewShown = true
        picker.spinnersShown = false
        picker.init(
            selected.get(Calendar.YEAR),
            selected.get(Calendar.MONTH),
            selected.get(Calendar.DAY_OF_MONTH),
            null,
        )
        content.addView(picker, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = dp(Mo2Spacing.Md) })
        val dialog = AlertDialog.Builder(this)
            .setView(content)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar data", null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Mo2Colors.Running)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val chosen = Calendar.getInstance()
                chosen.set(picker.year, picker.month, picker.dayOfMonth)
                saveGoalRaceDate(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(chosen.time))
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun showRaceDistanceEditor() {
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Sm))
        content.addView(label("DISTANCIA OBJETIVO", Mo2Colors.Running, 12f, true))
        content.addView(label("Qual distancia voce quer completar?", white, 21f, true))
        val distance = input("km", formatKm(goalTargetDistanceKm()))
        distance.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        content.addView(distance)
        content.addView(label(
            "A estrutura de etapas existente sera preservada; a distancia passa a ser a referencia da meta e dos indicadores.",
            muted,
            12f,
            false,
        ))
        val dialog = AlertDialog.Builder(this)
            .setView(content)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar distancia", null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Mo2Colors.Running)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val value = distance.textValue().replace(',', '.').toDoubleOrNull()
                if (value == null || value !in 1.0..100.0) {
                    Toast.makeText(this, "Use uma distancia entre 1 e 100 km.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                prefs.edit().putString("running_plan_target_distance_km", roundKm(value).toString()).apply()
                dialog.dismiss()
                Toast.makeText(this, "Distancia da prova atualizada.", Toast.LENGTH_SHORT).show()
                render()
            }
        }
        dialog.show()
    }

    private fun showRaceTargetEditor() {
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Sm))
        content.addView(label("TEMPO ALVO", Mo2Colors.Running, 12f, true))
        content.addView(label("Qual resultado voce quer buscar?", white, 21f, true))
        val target = input("mm:ss ou hh:mm:ss", formatDuration(goalTargetSeconds()))
        content.addView(target)
        content.addView(label(
            "Esse tempo alimenta o pace alvo da Home, da Corrida e desta tela.",
            muted,
            12f,
            false,
        ))
        val dialog = AlertDialog.Builder(this)
            .setView(content)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar tempo", null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Mo2Colors.Running)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val seconds = parseHistoryDurationSeconds(target.textValue())
                if (seconds !in 900L..21600L) {
                    Toast.makeText(this, "Defina um tempo entre 15 minutos e 6 horas.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                prefs.edit().putLong("running_goal_5k_seconds", seconds).apply()
                dialog.dismiss()
                Toast.makeText(this, "Tempo alvo atualizado.", Toast.LENGTH_SHORT).show()
                render()
            }
        }
        dialog.show()
    }

    private fun saveGoalRaceDate(value: String) {
        if (!isValidDayKey(value)) return
        val previous = goalRaceDay()
        val delta = signedDaysBetween(previous, value) ?: 0L
        val oldStart = goalStartDay()
        val shiftedStart = addDays(oldStart, delta.toInt())
        val previousShift = prefs.getInt("running_goal_schedule_shift_days", 0)
        prefs.edit()
            .putString("running_plan_race_day", value)
            .putString("running_plan_start_day", shiftedStart)
            .putInt("running_goal_schedule_shift_days", previousShift + delta.toInt())
            .remove("selected_run_id")
            .apply()
        clearActiveRun()
        Toast.makeText(this, "Data da prova atualizada e ciclo reposicionado.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun renderCoach(root: LinearLayout) {
        val box = card()
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("COACH V12", green, 13f, true))
        box.addView(label("Musculacao e corrida no mesmo contexto", white, 24f, true))
        localInsights().forEach { insight -> box.addView(label("- " + insight, white, 15f, false)) }
        root.addView(box)
        root.addView(v12CoachDecisionPanel())
        root.addView(runningRaceForecastPanel())

        val report = card()
        report.orientation = LinearLayout.VERTICAL
        val stats = computeStats(allLogs())
        report.addView(label("RELATORIO RAPIDO", green, 13f, true))
        report.addView(label("Series: " + stats.optInt("total_sets") + " | Volume: " + stats.optInt("total_volume") + " kg", white, 16f, true))
        report.addView(label("Consistencia semanal: " + stats.optInt("week_sets") + " series.", muted, 15f, false))
        report.addView(label("Se a academia estiver cheia, troque por exercicio do mesmo padrao: empurrar, puxar, pernas ou core.", muted, 15f, false))
        root.addView(report)
    }

    private fun v12CoachDecisionPanel(): View {
        val strength = strengthAdjustmentFor(currentExercise())
        val running = smartRunningAdjustment()
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("PROXIMAS DECISOES", green, 13f, true))
        box.addView(label("Musculacao", white, 18f, true))
        box.addView(label(currentExercise().name + ": " + formatLoad(strength.nextLoad) + " em " + strength.suggestedSetCount + " series.", muted, 14f, false))
        box.addView(label("Corrida", Mo2Colors.Running, 18f, true))
        box.addView(label(running.headline + ". " + running.reason, muted, 14f, false))
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val workout = actionButton("Abrir treino", green, onGreen)
        workout.setOnClickListener { switchTab("workout") }
        row.addView(workout, LinearLayout.LayoutParams(0, dp(56), 1f))
        val run = actionButton("Abrir corrida", surface2, Mo2Colors.Running)
        run.setOnClickListener { switchTab("running") }
        row.addView(run, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(row))
        return box
    }

    private fun renderProfile(root: LinearLayout) {
        val profileName = prefs.getString("profile_name", "Gabriel").orEmpty().ifBlank { "Gabriel" }
        val overview = card(Mo2Colors.PrimarySoft)
        overview.orientation = LinearLayout.VERTICAL
        overview.setPadding(dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl))
        val onSoft = Mo2Colors.OnPrimarySoft
        val person = LinearLayout(this)
        person.orientation = LinearLayout.HORIZONTAL
        person.gravity = Gravity.CENTER_VERTICAL
        person.addView(
            Mo2AvatarView(this, profileName.take(1).uppercase(Locale("pt", "BR")), green, onGreen),
            LinearLayout.LayoutParams(dp(76), dp(76)),
        )
        val identity = LinearLayout(this)
        identity.orientation = LinearLayout.VERTICAL
        identity.addView(label(profileName, onSoft, 26f, true))
        identity.addView(label("Dados neste celular · v" + versionName, onSoft, 14f, false))
        person.addView(identity, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(Mo2Spacing.Lg)
        })
        overview.addView(person)
        val metrics = LinearLayout(this)
        metrics.orientation = LinearLayout.HORIZONTAL
        listOf(
            "séries" to allLogs().length().toString(),
            "corridas" to runLogs().length().toString(),
            "favoritos" to favoriteCatalogIds().size.toString(),
        ).forEach { metric ->
            val column = LinearLayout(this)
            column.orientation = LinearLayout.VERTICAL
            column.addView(label(metric.second, onSoft, 26f, true))
            column.addView(label(metric.first, onSoft, 14f, false))
            metrics.addView(column, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        overview.addView(metrics, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = dp(Mo2Spacing.Lg) })
        root.addView(overview)

        root.addView(profileAppearanceSection())

        root.addView(profileActionSection(
            "Preferências",
            listOf(
                MoreMenuItem("accessibility", "Acessibilidade", accessibilitySummary(), Mo2ActionIcon.Accessibility) to { showAccessibilitySheet() },
                MoreMenuItem("voice", "Avisos de voz", if (isRunningVoiceEnabled()) "Ativos durante a corrida" else "Desativados", Mo2ActionIcon.Voice) to { showVoiceSettingsSheet() },
            ),
        ))

        val lastBackup = prefs.getString("last_backup_day", "").orEmpty()
        val recordCount = allLogs().length() + strengthSessionLogs().length() + runLogs().length()
        val health = Mo2ProgressEngine.dataHealth(
            invalidLocalCollectionCount(),
            lastBackup.let { day -> if (isValidDayKey(day)) daysBetween(day, dayKey()) else null },
            recordCount,
        )
        val backupLabel = when {
            lastBackup.isBlank() -> "Ainda não criado"
            isValidDayKey(lastBackup) -> "Último em " + formatDayForDisplay(lastBackup)
            else -> "Último em $lastBackup"
        }
        root.addView(profileActionSection(
            "Seus dados",
            listOf(
                MoreMenuItem("backup", "Criar backup", backupLabel, Mo2ActionIcon.Backup) to { exportToClipboard() },
                MoreMenuItem("import", "Importar backup", "Selecionar arquivo JSON", Mo2ActionIcon.Import) to { showBackupImportSheet() },
                MoreMenuItem("media", "Mídias e histórico", mediaCacheFileCount().toString() + " arquivos · " + mediaCacheSizeLabel(), Mo2ActionIcon.Image) to { showMoreDataOptionsSheet() },
                MoreMenuItem("diagnostics", "Diagnóstico", health.status + " · " + recordCount + " registros", Mo2ActionIcon.Diagnostics) to { showDataDiagnosticsDialog() },
            ),
        ))
    }

    private fun profileAppearanceSection(): View {
        val section = LinearLayout(this)
        section.orientation = LinearLayout.VERTICAL
        section.addView(profileSectionLabel("Aparência"))
        val group = LinearLayout(this)
        group.orientation = LinearLayout.VERTICAL

        val selected = Mo2Theme.mode(this)
        val options = LinearLayout(this)
        options.orientation = LinearLayout.HORIZONTAL
        listOf(
            Mo2ThemeMode.Light to "Claro",
            Mo2ThemeMode.Dark to "Escuro",
            Mo2ThemeMode.System to "Seguir o sistema",
        ).forEachIndexed { index, (mode, title) ->
            val active = mode == selected
            val option = LinearLayout(this)
            option.orientation = LinearLayout.VERTICAL
            option.gravity = Gravity.CENTER_HORIZONTAL
            option.isClickable = true
            option.isFocusable = true
            option.isSelected = active
            option.contentDescription = "Tema $title" + if (active) ", selecionado" else ""
            option.addView(
                Mo2ThemePreviewView(this, mode, active),
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(116)),
            )
            option.addView(label(title, if (active) white else muted, 14f, active).apply {
                gravity = Gravity.CENTER
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(Mo2Spacing.Sm) })
            option.setOnClickListener {
                if (!active) {
                    Mo2Theme.setMode(this, mode)
                    applyVisualTheme(force = true)
                }
            }
            options.addView(option, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = if (index == 0) 0 else dp(Mo2Spacing.Sm)
            })
        }
        group.addView(options)

        if (Mo2Theme.supportsWallpaperColors()) {
            val enabled = Mo2Theme.usesWallpaperColors(this)
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            val text = LinearLayout(this)
            text.orientation = LinearLayout.VERTICAL
            text.addView(label("Cores do papel de parede", white, 16f, true))
            text.addView(label("Usa as cores do Android no lugar do verde", muted, 14f, false))
            row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            val toggle = Switch(this)
            toggle.isChecked = enabled
            toggle.isClickable = false
            toggle.isFocusable = false
            toggle.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            toggle.thumbTintList = ColorStateList.valueOf(if (enabled) green else Mo2Colors.Outline)
            toggle.trackTintList = ColorStateList.valueOf(if (enabled) green else Mo2Colors.Outline)
            row.addView(toggle, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(48)))
            row.isFocusable = true
            row.contentDescription = "Cores do papel de parede, " + if (enabled) "ligado" else "desligado"
            row.setOnClickListener {
                Mo2Theme.setWallpaperColors(this, !enabled)
                applyVisualTheme(force = true)
            }
            group.addView(row)
        }
        section.addView(styleSegments(group))
        return section
    }

    private fun profileSectionLabel(text: String): View {
        return label(text, white, 20f, false).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dp(Mo2Spacing.Xxl)
                bottomMargin = dp(Mo2Spacing.Sm)
                marginStart = dp(Mo2Spacing.Xs)
            }
        }
    }

    private fun profileActionSection(
        title: String,
        items: List<Pair<MoreMenuItem, () -> Unit>>,
    ): View {
        val section = LinearLayout(this)
        section.orientation = LinearLayout.VERTICAL
        section.addView(profileSectionLabel(title))
        val group = LinearLayout(this)
        group.orientation = LinearLayout.VERTICAL
        group.setPadding(dp(Mo2Spacing.Sm), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Xs))
        group.background = rounded(surface, dp(Mo2Radius.Md), border)
        items.forEachIndexed { index, item ->
            if (index > 0) {
                group.addView(View(this).apply { setBackgroundColor(border) }, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(1),
                ).apply {
                    marginStart = dp(60)
                    marginEnd = dp(Mo2Spacing.Sm)
                })
            }
            val row = moreMenuRow(item.first)
            row.setOnClickListener { item.second() }
            group.addView(row)
        }
        section.addView(styleSegments(group))
        return section
    }

    private fun accessibilitySummary(): String {
        val enabled = mutableListOf<String>()
        if (prefs.getBoolean("accessibility_large_text", false)) enabled.add("texto ampliado")
        if (prefs.getBoolean("accessibility_reduce_motion", false)) enabled.add("movimento reduzido")
        return if (enabled.isEmpty()) "Padrao" else enabled.joinToString(" e ")
    }

    private fun showMoreDataOptionsSheet() {
        lateinit var dialog: AlertDialog
        val sheet = moreSheetContent(
            "Opcoes de dados",
            "Backup, restauracao e armazenamento local",
        )
        sheet.addView(sheetActionRow("Criar backup", "Copiar JSON para o clipboard", Mo2ActionIcon.Backup) {
            dialog.dismiss()
            exportToClipboard()
        })
        sheet.addView(sheetActionRow("Importar backup", "Selecionar arquivo JSON do aparelho", Mo2ActionIcon.Import) {
            dialog.dismiss()
            showBackupImportSheet()
        })
        sheet.addView(sheetActionRow("Limpar cache de midia", mediaCacheFileCount().toString() + " arquivos | " + mediaCacheSizeLabel(), Mo2ActionIcon.Image) {
            dialog.dismiss()
            clearMediaCache()
        })
        if (prefs.contains(preImportBackupKey)) {
            sheet.addView(sheetActionRow("Desfazer ultima importacao", "Restaurar a copia anterior", Mo2ActionIcon.History, amber) {
                dialog.dismiss()
                showUndoBackupImportDialog()
            })
        }
        val divider = View(this)
        divider.setBackgroundColor(border)
        sheet.addView(divider, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply {
            topMargin = dp(Mo2Spacing.Sm)
            bottomMargin = dp(Mo2Spacing.Sm)
        })
        sheet.addView(sheetActionRow("Apagar historico", "Remover series e corridas salvas", Mo2ActionIcon.Trash, danger) {
            dialog.dismiss()
            showClearLocalDataDialog()
        })
        val cancel = actionButton("Cancelar", surface2, white)
        cancel.setOnClickListener { dialog.dismiss() }
        sheet.addView(buttonParams(cancel))
        dialog = AlertDialog.Builder(this).setView(sheet).create()
        showWorkoutBottomSheet(dialog, sheet, 0.76f)
    }

    private fun showBackupImportSheet() {
        lateinit var dialog: AlertDialog
        val sheet = moreSheetContent(
            "Importar backup",
            "Selecione um arquivo JSON exportado pelo Mo2 LOG",
        )
        val fileInfo = card(surface2)
        fileInfo.orientation = LinearLayout.VERTICAL
        fileInfo.addView(label("ARQUIVO DE BACKUP", Mo2Colors.Running, 11f, true))
        fileInfo.addView(label("Escolha um .json exportado pelo app.", white, 16f, true))
        fileInfo.addView(label("A importacao valida o arquivo e pede confirmacao antes de substituir os dados.", muted, 12f, false))
        sheet.addView(fileInfo)
        val choose = actionButton("Selecionar arquivo JSON", green, onGreen)
        choose.setOnClickListener {
            dialog.dismiss()
            openBackupFilePicker()
        }
        sheet.addView(buttonParams(choose))
        val cancel = actionButton("Cancelar", surface2, muted)
        cancel.setOnClickListener { dialog.dismiss() }
        sheet.addView(buttonParams(cancel))
        dialog = AlertDialog.Builder(this).setView(sheet).create()
        showWorkoutBottomSheet(dialog, sheet, 0.54f)
    }

    private fun openBackupFilePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "text/json", "text/plain"))
        }
        try {
            startActivityForResult(intent, BACKUP_FILE_REQUEST_CODE)
        } catch (_: Exception) {
            Toast.makeText(this, "Nao foi possivel abrir o seletor de arquivos.", Toast.LENGTH_LONG).show()
        }
    }

    private fun showAccessibilitySheet() {
        lateinit var dialog: AlertDialog
        val sheet = moreSheetContent(
            "Acessibilidade",
            "Preferencias aplicadas em todo o app",
        )
        val largeText = runningVoiceCheckBox(
            "Texto ampliado",
            prefs.getBoolean("accessibility_large_text", false),
        ) { checked ->
            prefs.edit().putBoolean("accessibility_large_text", checked).apply()
        }
        val reducedMotion = runningVoiceCheckBox(
            "Movimento reduzido em pop-ups",
            prefs.getBoolean("accessibility_reduce_motion", false),
        ) { checked ->
            prefs.edit().putBoolean("accessibility_reduce_motion", checked).apply()
        }
        sheet.addView(largeText)
        sheet.addView(reducedMotion)
        val done = actionButton("Concluir", green, onGreen)
        done.setOnClickListener {
            dialog.dismiss()
            render()
        }
        sheet.addView(buttonParams(done))
        dialog = AlertDialog.Builder(this).setView(sheet).create()
        showWorkoutBottomSheet(dialog, sheet, 0.58f)
    }

    private fun showVoiceSettingsSheet() {
        lateinit var dialog: AlertDialog
        val sheet = moreSheetContent(
            "Avisos de voz",
            "Orientacoes durante os treinos de corrida",
        )
        val tenSeconds = runningVoiceCheckBox(
            "Aviso adicional aos 10 segundos",
            prefs.getBoolean("running_voice_10_seconds", true),
        ) { checked -> prefs.edit().putBoolean("running_voice_10_seconds", checked).apply() }
        val enabled = runningVoiceCheckBox(
            "Avisos de voz durante a corrida",
            isRunningVoiceEnabled(),
        ) { checked ->
            prefs.edit().putBoolean("running_voice_enabled", checked).apply()
            tenSeconds.isEnabled = checked
            tenSeconds.alpha = if (checked) 1f else 0.45f
            if (!checked) voiceCoach?.stop()
        }
        tenSeconds.isEnabled = enabled.isChecked
        tenSeconds.alpha = if (enabled.isChecked) 1f else 0.45f
        sheet.addView(enabled)
        sheet.addView(tenSeconds)
        val test = actionButton("Testar voz", surface2, Mo2Colors.Running)
        test.setOnClickListener {
            when {
                !isRunningVoiceEnabled() -> Toast.makeText(this, "Ative os avisos de voz primeiro.", Toast.LENGTH_SHORT).show()
                !voiceCoachReady -> Toast.makeText(this, "A voz do Android ainda nao esta pronta.", Toast.LENGTH_SHORT).show()
                else -> speakRunCue("Comandos de voz ativos. Bom treino.", flush = true)
            }
        }
        sheet.addView(buttonParams(test))
        val done = actionButton("Concluir", green, onGreen)
        done.setOnClickListener {
            dialog.dismiss()
            render()
        }
        sheet.addView(buttonParams(done))
        dialog = AlertDialog.Builder(this).setView(sheet).create()
        showWorkoutBottomSheet(dialog, sheet, 0.68f)
    }

    private fun showDataDiagnosticsDialog() {
        val recordCount = allLogs().length() + strengthSessionLogs().length() + runLogs().length()
        val invalidCollections = invalidLocalCollectionCount()
        val backupDay = prefs.getString("last_backup_day", "").orEmpty()
        val backupAge = if (isValidDayKey(backupDay)) daysBetween(backupDay, dayKey()) else null
        val health = Mo2ProgressEngine.dataHealth(invalidCollections, backupAge, recordCount)
        val detail = if (health.issues.isEmpty()) {
            "Colecoes locais legiveis e sem inconsistencias detectadas."
        } else {
            health.issues.joinToString("\n")
        }
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Sm))
        content.addView(label("DIAGNOSTICO", green, 12f, true))
        content.addView(label(health.status, if (health.status == "Integro") green else amber, 24f, true))
        content.addView(label(detail, muted, 14f, false))
        content.addView(label(recordCount.toString() + " registros | cache " + mediaCacheSizeLabel(), white, 14f, true))
        val dialog = AlertDialog.Builder(this)
            .setView(content)
            .setNegativeButton("Fechar", null)
            .setPositiveButton("Criar backup") { _, _ -> exportToClipboard() }
            .create()
        dialog.setOnShowListener { styleHistoryDialog(dialog, content) }
        dialog.show()
    }

    private fun moreSheetContent(title: String, subtitle: String): LinearLayout {
        val sheet = LinearLayout(this)
        sheet.orientation = LinearLayout.VERTICAL
        sheet.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Md), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg))
        sheet.background = rounded(surface, dp(Mo2Radius.Modal), border)
        val handle = View(this)
        handle.background = rounded(Mo2Colors.Outline, dp(Mo2Radius.Pill))
        sheet.addView(handle, LinearLayout.LayoutParams(dp(42), dp(4)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            bottomMargin = dp(Mo2Spacing.Lg)
        })
        sheet.addView(label(title, white, 22f, true))
        sheet.addView(label(subtitle, muted, 13f, false), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            bottomMargin = dp(Mo2Spacing.Md)
        })
        return sheet
    }

    private fun sheetActionRow(
        title: String,
        subtitle: String,
        icon: Mo2ActionIcon,
        tint: Int = green,
        onClick: () -> Unit,
    ): View {
        val item = MoreMenuItem("sheet_action", title, subtitle, icon)
        return moreMenuRow(item, tint).apply {
            setOnClickListener { onClick() }
        }
    }

    private fun v12DataHealthPanel(): View {
        val recordCount = allLogs().length() + strengthSessionLogs().length() + runLogs().length()
        val invalidCollections = invalidLocalCollectionCount()
        val backupDay = prefs.getString("last_backup_day", "").orEmpty()
        val backupAge = if (isValidDayKey(backupDay)) daysBetween(backupDay, dayKey()) else null
        val health = Mo2ProgressEngine.dataHealth(invalidCollections, backupAge, recordCount)
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("INTEGRIDADE V12", green, 13f, true))
        box.addView(label(health.status, if (health.status == "Integro") green else amber, 24f, true))
        val detail = if (health.issues.isEmpty()) {
            "Colecoes locais legiveis e backup dentro do periodo recomendado."
        } else {
            health.issues.joinToString(" | ")
        }
        box.addView(label(detail, muted, 14f, false))
        box.addView(label(recordCount.toString() + " registros | cache " + mediaCacheSizeLabel(), white, 14f, true))
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val verify = actionButton("Verificar", surface2, white)
        verify.setOnClickListener {
            Toast.makeText(this, "Integridade: " + health.status + ". " + detail, Toast.LENGTH_LONG).show()
        }
        row.addView(verify, LinearLayout.LayoutParams(0, dp(56), 1f))
        val backup = actionButton("Criar backup", green, onGreen)
        backup.setOnClickListener { exportToClipboard() }
        row.addView(backup, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(row))
        return box
    }

    private fun v12AccessibilityPanel(): View {
        val box = card(surface)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("ACESSIBILIDADE", green, 13f, true))
        box.addView(label("Leitura e movimento", white, 22f, true))
        box.addView(label("Preferencias aplicadas localmente em todas as proximas aberturas.", muted, 14f, false))
        val largeText = runningVoiceCheckBox(
            "Texto ampliado",
            prefs.getBoolean("accessibility_large_text", false),
        ) { checked ->
            prefs.edit().putBoolean("accessibility_large_text", checked).apply()
            render()
        }
        val reducedMotion = runningVoiceCheckBox(
            "Movimento reduzido em pop-ups",
            prefs.getBoolean("accessibility_reduce_motion", false),
        ) { checked ->
            prefs.edit().putBoolean("accessibility_reduce_motion", checked).apply()
        }
        box.addView(largeText)
        box.addView(reducedMotion)
        return box
    }

    private fun invalidLocalCollectionCount(): Int {
        val arrayKeys = setOf(
            "set_logs",
            "strength_session_logs",
            "run_logs",
            "favorite_catalog_ids",
            "hidden_catalog_ids",
            "running_active_stage_speeds",
            "custom_workout_plans",
        )
        val objectKeys = setOf(
            "catalog_alternative_overrides",
            "catalog_exercise_overrides",
            "unavailable_equipment",
            "preferred_catalog_alternatives",
            "running_schedule_overrides",
            "exercise_available_weights",
        )
        var invalid = 0
        prefs.all.forEach { entry ->
            val raw = entry.value as? String ?: return@forEach
            val expectsArray = entry.key in arrayKeys || entry.key.startsWith("planned_sets_")
            val expectsObject = entry.key in objectKeys
            if (!expectsArray && !expectsObject) return@forEach
            try {
                if (expectsArray) JSONArray(raw) else JSONObject(raw)
            } catch (_: Exception) {
                invalid += 1
            }
        }
        return invalid
    }

    private fun daysBetween(from: String, to: String): Int? {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        parser.isLenient = false
        return try {
            val start = parser.parse(from)?.time ?: return null
            val end = parser.parse(to)?.time ?: return null
            max(0L, (end - start) / 86400000L).toInt()
        } catch (_: Exception) {
            null
        }
    }

    private fun showClearLocalDataDialog() {
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.gravity = Gravity.CENTER_HORIZONTAL
        content.setPadding(dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl), dp(Mo2Spacing.Sm))
        val icon = FrameLayout(this)
        icon.background = rounded(Mo2Colors.ErrorSoft, dp(Mo2Radius.Pill))
        icon.addView(
            Mo2ActionIconView(this, Mo2ActionIcon.Trash, danger),
            FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER),
        )
        content.addView(icon, LinearLayout.LayoutParams(dp(52), dp(52)).apply {
            bottomMargin = dp(Mo2Spacing.Md)
        })
        content.addView(label("Apagar historico?", white, 22f, true).apply { gravity = Gravity.CENTER })
        content.addView(label(
            "Series e corridas salvas serao removidas. Plano, metas e favoritos permanecem.",
            muted,
            14f,
            false,
        ).apply { gravity = Gravity.CENTER })
        val dialog = AlertDialog.Builder(this)
            .setView(content)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Apagar") { _, _ ->
                prefs.edit().remove("set_logs").remove("run_logs").remove("strength_session_logs").apply()
                Toast.makeText(this, "Historico local apagado.", Toast.LENGTH_SHORT).show()
                render()
            }
            .create()
        dialog.setOnShowListener {
            styleHistoryDialog(dialog, content)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(danger)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
        }
        dialog.show()
    }

    private fun planSelector(): View {
        val scroll = HorizontalScrollView(this)
        scroll.isHorizontalScrollBarEnabled = false
        scroll.isFillViewport = true
        scroll.setPadding(dp(Mo2Spacing.Xs), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Xs))
        scroll.background = rounded(surface, dp(Mo2Radius.Md), null)
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        plans.forEachIndexed { index, plan ->
            val active = selectedPlanIndex == index
            val button = LinearLayout(this)
            button.orientation = LinearLayout.VERTICAL
            button.gravity = Gravity.CENTER
            button.setPadding(dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm))
            button.background = rounded(
                if (active) Mo2Colors.PrimarySoft else android.graphics.Color.TRANSPARENT,
                dp(Mo2Radius.Sm),
                if (active) green else null,
            )
            val shortTitle = plan.title.removePrefix("Treino ").ifBlank { plan.title }
            button.addView(label(shortTitle, if (active) white else muted, 14f, true))
            val focus = plan.focus
                .substringAfter("-", plan.focus)
                .substringBefore("+")
                .trim()
                .replace("/", " · ")
            val focusLabel = label(focus, if (active) green else Mo2Colors.TextMuted, 10f, active)
            focusLabel.maxLines = 1
            focusLabel.ellipsize = TextUtils.TruncateAt.END
            focusLabel.gravity = Gravity.CENTER
            button.addView(focusLabel, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ))
            button.contentDescription = plan.title + ", " + focus
            button.isClickable = true
            button.isFocusable = true
            button.setOnClickListener {
                selectedPlanIndex = index
                selectedExerciseIndex = 0
                prefs.edit().putInt("selected_plan", index).putInt("selected_exercise", 0).apply()
                render()
            }
            val buttonParams = LinearLayout.LayoutParams(dp(104), dp(58))
            buttonParams.setMargins(if (index == 0) 0 else dp(Mo2Spacing.Xs), 0, 0, 0)
            row.addView(button, buttonParams)
        }
        scroll.addView(row)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        params.setMargins(0, 0, 0, dp(Mo2Spacing.Sm))
        scroll.layoutParams = params
        return scroll
    }

    private fun exerciseList(): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        val canReorder = !isCurrentStrengthVariantActive()
        currentPlan().exercises.forEachIndexed { index, exercise ->
            val active = selectedExerciseIndex == index
            val sets = plannedSetsForExercise(index)
            val doneSets = countDonePlannedSets(sets)
            val completed = sets.length() > 0 && doneSets >= sets.length()
            val itemColor = when {
                completed -> Mo2Colors.PrimarySoft
                active -> surface3
                else -> surface
            }
            val itemBorder = when {
                completed -> green
                active -> Mo2Colors.Running
                else -> border
            }
            val item = LinearLayout(this)
            item.orientation = LinearLayout.HORIZONTAL
            item.gravity = Gravity.CENTER_VERTICAL
            item.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm))
            item.background = rounded(itemColor, dp(Mo2Radius.Md), itemBorder)
            val itemParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            itemParams.setMargins(0, dp(Mo2Spacing.Xs), 0, dp(Mo2Spacing.Xs))
            item.layoutParams = itemParams
            item.setOnClickListener {
                selectedExerciseIndex = index
                prefs.edit().putInt("selected_exercise", index).apply()
                requestedSection = "workout_current"
                render()
            }

            val indexBadge = label((index + 1).toString(), if (completed || active) onGreen else muted, 13f, true)
            indexBadge.gravity = Gravity.CENTER
            indexBadge.background = rounded(if (completed || active) green else surface2, dp(Mo2Radius.Pill), if (completed || active) green else border)
            item.addView(indexBadge, LinearLayout.LayoutParams(dp(30), dp(30)))

            val title = LinearLayout(this)
            title.orientation = LinearLayout.VERTICAL
            title.setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Sm), 0)
            val titleLabel = label(exercise.name, if (completed) green else white, 15f, true)
            titleLabel.maxLines = 2
            titleLabel.ellipsize = TextUtils.TruncateAt.END
            title.addView(titleLabel)
            val status = when {
                completed -> doneSets.toString() + "/" + sets.length() + " series · concluido"
                active -> doneSets.toString() + "/" + sets.length() + " series · atual"
                else -> doneSets.toString() + "/" + sets.length() + " series · " + exercise.target
            }
            val statusLabel = label(
                status,
                if (completed) green else muted,
                11f,
                completed,
            )
            statusLabel.maxLines = 1
            statusLabel.ellipsize = TextUtils.TruncateAt.END
            title.addView(statusLabel)
            item.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            if (canReorder) {
                item.addView(Mo2DragHandleView(this), LinearLayout.LayoutParams(dp(34), dp(42)))
                attachExerciseDragGesture(item, index)
                item.setOnDragListener { view, event ->
                    when (event.action) {
                        DragEvent.ACTION_DRAG_STARTED -> event.localState is Int
                        DragEvent.ACTION_DRAG_ENTERED -> {
                            view.scaleX = 1.02f
                            view.scaleY = 1.02f
                            view.background = rounded(itemColor, dp(Mo2Radius.Md), green)
                            true
                        }
                        DragEvent.ACTION_DRAG_EXITED -> {
                            view.scaleX = 1f
                            view.scaleY = 1f
                            view.background = rounded(itemColor, dp(Mo2Radius.Md), itemBorder)
                            true
                        }
                        DragEvent.ACTION_DROP -> {
                            val fromIndex = event.localState as? Int ?: return@setOnDragListener false
                            if (fromIndex != index) reorderCurrentPlanExercise(fromIndex, index)
                            true
                        }
                        DragEvent.ACTION_DRAG_ENDED -> {
                            view.scaleX = 1f
                            view.scaleY = 1f
                            view.background = rounded(itemColor, dp(Mo2Radius.Md), itemBorder)
                            true
                        }
                        else -> true
                    }
                }
            } else {
                item.addView(View(this), LinearLayout.LayoutParams(dp(34), dp(42)))
            }
            box.addView(item)
        }
        box.setOnDragListener { _, event ->
            if (event.action == DragEvent.ACTION_DRAG_LOCATION) {
                val edge = dp(72)
                when {
                    event.y < edge -> pageScrollView?.smoothScrollBy(0, -dp(28))
                    event.y > box.height - edge -> pageScrollView?.smoothScrollBy(0, dp(28))
                }
            }
            event.localState is Int
        }
        return box
    }

    private fun seriesProgressDots(sets: JSONArray): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(Mo2Spacing.Md), 0, 0)
        val caption = label("SERIES", muted, 11f, true)
        row.addView(caption, LinearLayout.LayoutParams(dp(58), LinearLayout.LayoutParams.WRAP_CONTENT))
        for (index in 0 until sets.length()) {
            val done = sets.getJSONObject(index).optBoolean("done", false)
            val dot = label((index + 1).toString(), if (done) onGreen else green, 12f, true)
            dot.gravity = Gravity.CENTER
            dot.background = rounded(if (done) green else itemTransparentColor(), dp(Mo2Radius.Pill), green)
            val params = LinearLayout.LayoutParams(dp(28), dp(28))
            params.setMargins(0, 0, dp(Mo2Spacing.Sm), 0)
            row.addView(dot, params)
        }
        return row
    }

    private fun itemTransparentColor(): Int = android.graphics.Color.TRANSPARENT

    private fun attachExerciseDragGesture(item: View, index: Int) {
        val handler = Handler(Looper.getMainLooper())
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop.toFloat()
        var downX = 0f
        var downY = 0f
        var dragStarted = false
        val beginDrag = Runnable {
            dragStarted = item.startDragAndDrop(
                ClipData.newPlainText("exercise_index", index.toString()),
                View.DragShadowBuilder(item),
                index,
                0,
            )
            if (dragStarted) {
                item.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                Toast.makeText(this, "Arraste o exercicio para a nova posicao.", Toast.LENGTH_SHORT).show()
            }
        }
        item.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dragStarted = false
                    downX = event.rawX
                    downY = event.rawY
                    handler.postDelayed(beginDrag, 1000L)
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!dragStarted && (kotlin.math.abs(event.rawX - downX) > touchSlop || kotlin.math.abs(event.rawY - downY) > touchSlop)) {
                        handler.removeCallbacks(beginDrag)
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> handler.removeCallbacks(beginDrag)
            }
            false
        }
    }

    private fun registerPanel(): View {
        val exercise = currentExercise()
        val matched = catalogMatchForWorkoutExercise(exercise)
        val sets = plannedSetsForCurrentExercise()
        val doneCount = countDonePlannedSets(sets)
        val box = card(surface)
        box.orientation = LinearLayout.VERTICAL
        box.background = rounded(surface, dp(Mo2Radius.Lg), green)

        val heading = LinearLayout(this)
        heading.orientation = LinearLayout.HORIZONTAL
        heading.gravity = Gravity.CENTER_VERTICAL
        heading.addView(label(
            "EXERCICIO ATUAL · " + (selectedExerciseIndex + 1) + " DE " + currentPlan().exercises.size,
            green,
            11f,
            true,
        ), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        heading.addView(statusChip(if (doneCount >= sets.length()) "CONCLUIDO" else "EM CURSO"))
        box.addView(heading)

        val titleRow = LinearLayout(this)
        titleRow.orientation = LinearLayout.HORIZONTAL
        titleRow.gravity = Gravity.CENTER_VERTICAL
        val exerciseTitle = label(exercise.name, white, 22f, true)
        exerciseTitle.maxLines = 2
        exerciseTitle.ellipsize = TextUtils.TruncateAt.END
        titleRow.addView(exerciseTitle, LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ))
        val previous = workoutIconButton(Mo2ActionIcon.Back, if (selectedExerciseIndex > 0) white else muted, surface2, "Exercicio anterior")
        previous.isEnabled = selectedExerciseIndex > 0
        previous.setOnClickListener {
            selectedExerciseIndex -= 1
            prefs.edit().putInt("selected_exercise", selectedExerciseIndex).apply()
            renderWorkoutInPlace()
        }
        val previousParams = LinearLayout.LayoutParams(dp(48), dp(48))
        previousParams.setMargins(dp(Mo2Spacing.Sm), 0, 0, 0)
        titleRow.addView(previous, previousParams)
        val next = workoutIconButton(
            Mo2ActionIcon.ChevronRight,
            if (selectedExerciseIndex < currentPlan().exercises.lastIndex) white else muted,
            surface2,
            "Proximo exercicio",
        )
        next.isEnabled = selectedExerciseIndex < currentPlan().exercises.lastIndex
        next.setOnClickListener {
            selectedExerciseIndex += 1
            prefs.edit().putInt("selected_exercise", selectedExerciseIndex).apply()
            renderWorkoutInPlace()
        }
        val nextParams = LinearLayout.LayoutParams(dp(48), dp(48))
        nextParams.setMargins(dp(Mo2Spacing.Xs), 0, 0, 0)
        titleRow.addView(next, nextParams)
        val titleParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        titleParams.setMargins(0, dp(Mo2Spacing.Sm), 0, 0)
        box.addView(titleRow, titleParams)

        val attributes = HorizontalScrollView(this)
        attributes.isHorizontalScrollBarEnabled = false
        val attributeRow = LinearLayout(this)
        attributeRow.orientation = LinearLayout.HORIZONTAL
        attributeRow.addView(workoutInfoChip(exercise.target))
        attributeRow.addView(workoutInfoChip("Descanso " + exercise.rest))
        matched?.muscle?.takeIf(String::isNotBlank)?.let { muscle ->
            attributeRow.addView(workoutInfoChip(muscle))
        }
        attributes.addView(attributeRow)
        val attributeParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        attributeParams.setMargins(0, dp(Mo2Spacing.Sm), 0, 0)
        box.addView(attributes, attributeParams)

        box.addView(currentExerciseGuidancePanel(exercise, matched))
        box.addView(restTimerPanel())

        val seriesHeader = LinearLayout(this)
        seriesHeader.orientation = LinearLayout.HORIZONTAL
        seriesHeader.gravity = Gravity.CENTER_VERTICAL
        seriesHeader.setPadding(0, dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Xs))
        seriesHeader.addView(label("Series", white, 16f, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        seriesHeader.addView(label(doneCount.toString() + "/" + sets.length(), if (doneCount >= sets.length()) green else muted, 14f, true))
        box.addView(seriesHeader)
        box.addView(plannedSetColumnHeader())

        for (index in 0 until sets.length()) {
            box.addView(plannedSetRow(index, sets.getJSONObject(index)))
        }

        val add = actionButton("+  Adicionar serie", surface2, green)
        add.textSize = accessibleTextSize(14f)
        add.contentDescription = "Adicionar serie"
        add.setOnClickListener { addPlannedSetForCurrentExercise() }
        val addParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44))
        addParams.setMargins(0, dp(Mo2Spacing.Sm), 0, 0)
        box.addView(add, addParams)

        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        val swap = actionButton("Trocar", surface2, green)
        swap.setOnClickListener { swapCurrentExerciseForRecommended() }
        actions.addView(swap, LinearLayout.LayoutParams(0, dp(56), 0.72f))
        val finish = actionButton("Concluir treino", green, onGreen)
        finish.setOnClickListener { finishStrengthWorkout() }
        actions.addView(finish, LinearLayout.LayoutParams(0, dp(48), 1.28f))
        box.addView(spacedRow(actions))
        return box
    }

    private fun currentExerciseGuidancePanel(exercise: ExercisePlan, matched: CatalogExercise?): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(0, dp(Mo2Spacing.Md), 0, 0)

        if (matched == null) {
            val unavailable = label("Midia de execucao ainda nao vinculada.", amber, 13f, true)
            box.addView(unavailable)
            val guidance = label(exercise.notes, muted, 12f, false)
            guidance.maxLines = 2
            guidance.ellipsize = TextUtils.TruncateAt.END
            box.addView(guidance)
            return box
        }

        val unavailable = isEquipmentUnavailable(matched.equipment)
        if (unavailable) {
            val warning = label("Equipamento indisponivel: " + matched.equipment, danger, 12f, true)
            warning.setPadding(0, 0, 0, dp(Mo2Spacing.Sm))
            box.addView(warning)
        }

        if (matched.links.isNotEmpty()) {
            val media = RemoteExerciseMediaView(this, matched.links, showSourceLabel = false)
            media.background = rounded(surface2, dp(Mo2Radius.Md), border)
            media.clipToOutline = true
            val mediaParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            mediaParams.setMargins(0, dp(Mo2Spacing.Sm), 0, dp(Mo2Spacing.Sm))
            box.addView(media, mediaParams)
        } else {
            box.addView(label("GIF ainda nao disponivel para este exercicio.", amber, 13f, true))
        }

        val description = matched.description.ifBlank {
            "Exercicio do catalogo para " + matched.muscle + " com foco em " + matched.primary.ifBlank { matched.subgroup } + "."
        }
        val disclosure = LinearLayout(this)
        disclosure.orientation = LinearLayout.VERTICAL
        disclosure.background = rounded(surface2, dp(Mo2Radius.Sm), border)
        val disclosureHeader = LinearLayout(this)
        disclosureHeader.orientation = LinearLayout.HORIZONTAL
        disclosureHeader.gravity = Gravity.CENTER_VERTICAL
        disclosureHeader.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm))
        val disclosureText = LinearLayout(this)
        disclosureText.orientation = LinearLayout.VERTICAL
        disclosureText.addView(label("Tecnica e cuidados", white, 12f, true))
        val previewText = exercise.notes.ifBlank { description }
        val preview = label(previewText, muted, 10f, false)
        preview.maxLines = 1
        preview.ellipsize = TextUtils.TruncateAt.END
        disclosureText.addView(preview)
        disclosureHeader.addView(disclosureText, LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ))
        val chevron = Mo2ActionIconView(this, Mo2ActionIcon.ChevronRight, green)
        disclosureHeader.addView(chevron, LinearLayout.LayoutParams(dp(24), dp(24)))
        disclosure.addView(disclosureHeader)

        val details = LinearLayout(this)
        details.orientation = LinearLayout.VERTICAL
        details.setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Md), dp(Mo2Spacing.Md))
        details.visibility = View.GONE
        details.addView(label(description, white, 12f, false))
        if (matched.technicalCare.isNotBlank()) {
            val care = label("Cuidado: " + matched.technicalCare, muted, 11f, false)
            care.setPadding(0, dp(Mo2Spacing.Sm), 0, 0)
            details.addView(care)
        }
        details.addView(label(
            matched.muscle + " · " + matched.equipment.ifBlank { "equipamento variavel" },
            Mo2Colors.TextMuted,
            10f,
            false,
        ))
        disclosure.addView(details)
        disclosureHeader.isClickable = true
        disclosureHeader.isFocusable = true
        disclosureHeader.setOnClickListener {
            val opening = details.visibility != View.VISIBLE
            details.visibility = if (opening) View.VISIBLE else View.GONE
            chevron.rotation = if (opening) 90f else 0f
        }
        box.addView(disclosure)
        return box
    }

    private fun workoutInfoChip(text: String): TextView {
        val chip = label(text, muted, 10f, true)
        chip.gravity = Gravity.CENTER
        chip.setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Md), 0)
        chip.background = rounded(surface2, dp(Mo2Radius.Sm), border)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            dp(32),
        )
        params.setMargins(0, 0, dp(Mo2Spacing.Sm), 0)
        chip.layoutParams = params
        return chip
    }

    private fun plannedSetColumnHeader(): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(Mo2Spacing.Xs), 0, dp(Mo2Spacing.Xs), 0)
        val spacerParams = LinearLayout.LayoutParams(dp(36), LinearLayout.LayoutParams.WRAP_CONTENT)
        row.addView(label("SERIE", muted, 9f, true), spacerParams)
        val load = label("CARGA", muted, 9f, true)
        load.gravity = Gravity.CENTER
        val loadParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        loadParams.setMargins(0, 0, dp(Mo2Spacing.Sm), 0)
        row.addView(load, loadParams)
        val reps = label("REPS", muted, 9f, true)
        reps.gravity = Gravity.CENTER
        val repsParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        repsParams.setMargins(0, 0, dp(Mo2Spacing.Sm), 0)
        row.addView(reps, repsParams)
        val done = label("FEITA", muted, 9f, true)
        done.gravity = Gravity.CENTER
        row.addView(done, LinearLayout.LayoutParams(dp(44), LinearLayout.LayoutParams.WRAP_CONTENT))
        return row
    }

    private fun plannedSetRow(index: Int, item: JSONObject): View {
        val done = item.optBoolean("done", false)
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(Mo2Spacing.Xs), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Xs))
        val rowParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        rowParams.setMargins(0, dp(3), 0, dp(3))
        row.layoutParams = rowParams
        row.background = plannedSetRowBackground(done)

        val number = label((index + 1).toString(), if (done) onGreen else muted, 13f, true)
        number.gravity = Gravity.CENTER
        number.background = rounded(if (done) green else surface2, dp(Mo2Radius.Pill), if (done) green else border)
        val numberParams = LinearLayout.LayoutParams(dp(28), dp(28))
        numberParams.setMargins(0, 0, dp(Mo2Spacing.Sm), 0)
        row.addView(number, numberParams)

        val storedLoad = item.optString("load", lastLoadFor(currentExercise().name))
        val load = input("kg", editableLoadText(storedLoad))
        load.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        load.gravity = Gravity.CENTER
        val loadParams = LinearLayout.LayoutParams(0, dp(56), 1f)
        loadParams.setMargins(0, 0, dp(Mo2Spacing.Sm), 0)
        row.addView(load, loadParams)

        val reps = input("reps", item.optString("reps", defaultRepsFor(currentExercise().target)))
        reps.inputType = InputType.TYPE_CLASS_NUMBER
        reps.gravity = Gravity.CENTER
        val repsParams = LinearLayout.LayoutParams(0, dp(56), 1f)
        repsParams.setMargins(0, 0, dp(Mo2Spacing.Sm), 0)
        row.addView(reps, repsParams)

        val check = CheckBox(this)
        check.isChecked = done
        check.gravity = Gravity.CENTER
        check.buttonTintList = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(green, muted),
        )
        check.contentDescription = if (done) "Desmarcar serie " + (index + 1) else "Concluir serie " + (index + 1)
        row.addView(check, LinearLayout.LayoutParams(dp(48), dp(48)))
        check.setOnClickListener {
            if (done) {
                uncompletePlannedSet(index, load.textValue(), reps.textValue())
            } else {
                completePlannedSet(index, load.textValue(), reps.textValue())
            }
        }
        if (done) {
            val watcher = object : TextWatcher {
                override fun beforeTextChanged(value: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(value: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(value: Editable?) {
                    syncCompletedPlannedSetValues(index, load.textValue(), reps.textValue())
                }
            }
            load.addTextChangedListener(watcher)
            reps.addTextChangedListener(watcher)
        }

        var startX = 0f
        row.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val delta = event.rawX - startX
                    if (delta < -dp(24)) view.background = rounded(danger, dp(Mo2Radius.Sm), danger)
                    false
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val delta = event.rawX - startX
                    if (delta < -dp(96)) {
                        deletePlannedSet(index)
                        true
                    } else {
                        view.background = plannedSetRowBackground(done)
                        false
                    }
                }
                else -> false
            }
        }
        return row
    }

    private fun plannedSetRowBackground(done: Boolean): GradientDrawable {
        return rounded(if (done) Mo2Colors.PrimarySoft else surface, dp(Mo2Radius.Sm), if (done) green else border)
    }

    private fun plannedSetKey(): String {
        return plannedSetKey(
            dayKey(),
            currentPlan().id,
            persistedExerciseIndex(currentPlan(), selectedExerciseIndex),
        )
    }

    private fun plannedSetKey(day: String, planId: String, exerciseIndex: Int): String {
        return "planned_sets_" + day + "_" + planId + "_" + exerciseIndex
    }

    private fun plannedSetsForCurrentExercise(): JSONArray {
        return plannedSetsForExercise(selectedExerciseIndex)
    }

    private fun plannedSetsForExercise(exerciseIndex: Int): JSONArray {
        val plan = currentPlan()
        val safeIndex = exerciseIndex.coerceIn(plan.exercises.indices)
        val exercise = plan.exercises[safeIndex]
        val key = plannedSetKey(dayKey(), plan.id, persistedExerciseIndex(plan, safeIndex))
        val stored = safeArray(key)
        if (stored.length() > 0) return stored

        val defaults = JSONArray()
        val count = defaultSetCountFor(exercise.target)
        val reps = defaultRepsFor(exercise.target)
        val load = lastLoadFor(exercise.name)
        for (index in 0 until count) {
            defaults.put(JSONObject()
                .put("id", UUID.randomUUID().toString())
                .put("load", load)
                .put("reps", reps)
                .put("done", false))
        }
        prefs.edit().putString(key, defaults.toString()).apply()
        return defaults
    }

    private fun savePlannedSets(sets: JSONArray) {
        prefs.edit().putString(plannedSetKey(), sets.toString()).apply()
    }

    private fun savePlannedSetsForExercise(exerciseIndex: Int, sets: JSONArray) {
        val plan = currentPlan()
        prefs.edit().putString(
            plannedSetKey(dayKey(), plan.id, persistedExerciseIndex(plan, exerciseIndex)),
            sets.toString(),
        ).apply()
    }

    private fun completePlannedSet(index: Int, loadRaw: String, repsRaw: String) {
        hideKeyboard()
        val sets = plannedSetsForCurrentExercise()
        val item = sets.getJSONObject(index)
        if (item.optBoolean("done", false)) return

        val loadValue = loadRaw.ifBlank { "0" }
        val repsValue = repsRaw.ifBlank { defaultRepsFor(currentExercise().target) }
        val logId = saveSet(currentExercise().name, repsValue, loadValue, "2", "8", "Checklist do treino", false, false)
        item
            .put("load", loadValue)
            .put("reps", repsValue)
            .put("done", true)
            .put("log_id", logId)
        sets.put(index, item)
        savePlannedSets(sets)

        if (countDonePlannedSets(sets) >= sets.length()) {
            moveAfterExerciseCompleted()
        } else {
            Toast.makeText(this, "Serie concluida. Descanso iniciado.", Toast.LENGTH_SHORT).show()
            renderWorkoutInPlace()
        }
    }

    private fun uncompletePlannedSet(index: Int, loadRaw: String, repsRaw: String) {
        hideKeyboard()
        syncCompletedPlannedSetValues(index, loadRaw, repsRaw)
        val sets = plannedSetsForCurrentExercise()
        if (index !in 0 until sets.length()) return
        val item = sets.getJSONObject(index)
        val logId = item.optString("log_id")
        item
            .put("load", loadRaw.ifBlank { item.optString("load", "0") })
            .put("reps", repsRaw.ifBlank { item.optString("reps", defaultRepsFor(currentExercise().target)) })
            .put("done", false)
        item.remove("log_id")
        sets.put(index, item)
        savePlannedSets(sets)
        if (logId.isNotBlank()) removeSetLogById(logId)
        Toast.makeText(this, "Serie desmarcada e removida do historico.", Toast.LENGTH_SHORT).show()
        renderWorkoutInPlace()
    }

    private fun syncCompletedPlannedSetValues(index: Int, loadRaw: String, repsRaw: String) {
        val sets = plannedSetsForCurrentExercise()
        if (index !in 0 until sets.length()) return
        val item = sets.getJSONObject(index)
        if (!item.optBoolean("done", false)) return

        val parsedLoad = loadRaw.trim().replace(',', '.').toDoubleOrNull()
        val parsedReps = repsRaw.trim().toIntOrNull()
        if (parsedLoad == null && parsedReps == null) return
        val loadValue = if (parsedLoad != null) loadRaw.trim() else item.optString("load", "0")
        val repsValue = if (parsedReps != null) repsRaw.trim() else item.optString("reps", defaultRepsFor(currentExercise().target))
        if (item.optString("load") == loadValue && item.optString("reps") == repsValue) return

        item.put("load", loadValue).put("reps", repsValue)
        sets.put(index, item)
        savePlannedSets(sets)
        val logId = item.optString("log_id")
        if (logId.isNotBlank()) updateSetLogValues(logId, loadValue, repsValue)
    }

    private fun updateSetLogValues(logId: String, loadRaw: String, repsRaw: String) {
        val load = loadRaw.replace(',', '.').toDoubleOrNull() ?: return
        val reps = repsRaw.toIntOrNull() ?: return
        val logs = allLogs()
        for (index in 0 until logs.length()) {
            val item = logs.getJSONObject(index)
            if (item.optString("id") == logId) {
                item
                    .put("load", load)
                    .put("reps", reps)
                    .put("edited_at", timestamp())
                logs.put(index, item)
                prefs.edit().putString("set_logs", logs.toString()).apply()
                return
            }
        }
    }

    private fun removeSetLogById(logId: String) {
        val logs = allLogs()
        for (index in logs.length() - 1 downTo 0) {
            if (logs.getJSONObject(index).optString("id") == logId) logs.remove(index)
        }
        prefs.edit().putString("set_logs", logs.toString()).apply()
    }

    private fun addPlannedSetForCurrentExercise() {
        val sets = plannedSetsForCurrentExercise()
        val adjustment = strengthAdjustmentFor(currentExercise())
        sets.put(JSONObject()
            .put("id", UUID.randomUUID().toString())
            .put("load", loadInputText(adjustment.nextLoad))
            .put("reps", defaultRepsFor(currentExercise().target))
            .put("done", false))
        savePlannedSets(sets)
        renderWorkoutInPlace()
    }

    private fun deletePlannedSet(index: Int) {
        val sets = plannedSetsForCurrentExercise()
        if (sets.length() <= 1) {
            Toast.makeText(this, "Mantenha pelo menos uma serie.", Toast.LENGTH_SHORT).show()
            renderWorkoutInPlace()
            return
        }
        val removed = sets.getJSONObject(index)
        sets.remove(index)
        savePlannedSets(sets)
        removed.optString("log_id").takeIf { it.isNotBlank() }?.let { logId -> removeSetLogById(logId) }
        Toast.makeText(this, "Serie removida.", Toast.LENGTH_SHORT).show()
        renderWorkoutInPlace()
    }

    private fun countDonePlannedSets(sets: JSONArray): Int {
        var count = 0
        for (i in 0 until sets.length()) {
            if (sets.getJSONObject(i).optBoolean("done", false)) count += 1
        }
        return count
    }

    private fun isExerciseCompleted(exerciseIndex: Int): Boolean {
        val sets = plannedSetsForExercise(exerciseIndex)
        return sets.length() > 0 && countDonePlannedSets(sets) >= sets.length()
    }

    private fun completedExerciseCount(): Int {
        return currentPlan().exercises.indices.count { exerciseIndex -> isExerciseCompleted(exerciseIndex) }
    }

    private fun firstIncompleteExerciseIndex(excludeCurrent: Boolean = false): Int? {
        return currentPlan().exercises.indices.firstOrNull { exerciseIndex ->
            (!excludeCurrent || exerciseIndex != selectedExerciseIndex) && !isExerciseCompleted(exerciseIndex)
        }
    }

    private fun reorderCurrentPlanExercise(fromIndex: Int, toIndex: Int) {
        if (isCurrentStrengthVariantActive()) return
        val plan = currentPlan()
        if (fromIndex !in plan.exercises.indices || toIndex !in plan.exercises.indices || fromIndex == toIndex) return

        val oldOrder = plan.exercises.indices.toMutableList()
        val moved = oldOrder.removeAt(fromIndex)
        oldOrder.add(toIndex, moved)
        val reordered = oldOrder.map { oldIndex -> plan.exercises[oldIndex] }

        val storedGroups = prefs.all.keys
            .filter { key ->
                key.startsWith("planned_sets_") &&
                    key.substringAfterLast('_').toIntOrNull() != null &&
                    key.substringBeforeLast('_').endsWith("_" + plan.id)
            }
            .groupBy { key -> key.substringBeforeLast('_') }
        val editor = prefs.edit()
        storedGroups.forEach { (baseKey, keys) ->
            val valuesByOldIndex = keys.associate { key ->
                Pair(key.substringAfterLast('_').toInt(), prefs.getString(key, "[]") ?: "[]")
            }
            keys.forEach { key -> editor.remove(key) }
            oldOrder.forEachIndexed { newIndex, oldIndex ->
                valuesByOldIndex[oldIndex]?.let { raw -> editor.putString(baseKey + "_" + newIndex, raw) }
            }
        }
        editor.apply()

        selectedExerciseIndex = oldOrder.indexOf(selectedExerciseIndex).coerceAtLeast(0)
        replacePlanExercises(selectedPlanIndex.coerceIn(plans.indices), reordered)
        prefs.edit().putInt("selected_exercise", selectedExerciseIndex).apply()
        Toast.makeText(this, "Ordem dos exercicios atualizada.", Toast.LENGTH_SHORT).show()
        renderWorkoutInPlace()
    }

    private fun finishStrengthWorkout() {
        hideKeyboard()
        val completion = saveStrengthSessionCompletion()
        prefs.edit()
            .putString("last_finished_day", dayKey())
            .remove("strength_session_started_at_ms")
            .remove("strength_session_identity")
            .remove("rest_timer_end_at")
            .remove("rest_timer_duration_secs")
            .remove("rest_timer_exercise")
            .remove("rest_timer_notified")
            .apply()
        render()
        showWorkoutSummaryPopup(completion)
    }

    private fun saveStrengthSessionCompletion(): JSONObject {
        val plan = currentPlan()
        val day = dayKey()
        val planSetCounts = mutableMapOf<String, Int>()
        val setLogs = allLogs()
        for (index in 0 until setLogs.length()) {
            val item = setLogs.getJSONObject(index)
            if (item.optString("day") == day && item.optString("plan") == plan.title) {
                val exercise = item.optString("exercise")
                planSetCounts[exercise] = (planSetCounts[exercise] ?: 0) + 1
            }
        }

        val completed = mutableListOf<String>()
        val partial = mutableListOf<String>()
        val skipped = mutableListOf<String>()
        var totalPlannedSets = 0
        plan.exercises.forEachIndexed { exerciseIndex, exercise ->
            val stored = safeArray(plannedSetKey(day, plan.id, persistedExerciseIndex(plan, exerciseIndex)))
            val plannedCount = if (stored.length() > 0) stored.length() else defaultSetCountFor(exercise.target)
            val checkedCount = countDonePlannedSets(stored)
            val loggedCount = planSetCounts[exercise.name] ?: 0
            val doneCount = max(checkedCount, loggedCount)
            totalPlannedSets += plannedCount
            when {
                doneCount <= 0 -> skipped.add(exercise.name)
                doneCount >= plannedCount -> completed.add(exercise.name)
                else -> partial.add(exercise.name)
            }
        }

        val sessions = strengthSessionLogs()
        val existingIndex = findStrengthSessionIndex(sessions, day, plan.id, plan.title)
        val existing = if (existingIndex >= 0) sessions.getJSONObject(existingIndex) else null
        val startedAt = prefs.getLong("strength_session_started_at_ms", 0L)
        val recordedDuration = if (startedAt > 0L) {
            ((System.currentTimeMillis() - startedAt) / 1000L).coerceIn(60L, 4L * 3600L)
        } else {
            estimateStrengthSessionSeconds(day, plan.title)
        }
        val session = JSONObject()
            .put("id", existing?.optString("id")?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString())
            .put("day", day)
            .put("week", weekKey())
            .put("time", timeKey())
            .put("plan_id", plan.id)
            .put("plan_title", plan.title)
            .put("plan_focus", workoutPlanSubtitle(plan, plans.indexOfFirst { it.id == plan.id }.coerceAtLeast(0)))
            .put("status", "completed")
            .put("completed_sets", planSetCounts.values.sum())
            .put("total_planned_sets", totalPlannedSets)
            .put("completed_exercises", jsonStringArray(completed))
            .put("partial_exercises", jsonStringArray(partial))
            .put("skipped_exercises", jsonStringArray(skipped))
            .put("finished_with_skips", partial.isNotEmpty() || skipped.isNotEmpty())
            .put("duration_seconds", recordedDuration)
            .put("updated_at", timestamp())
        if (existingIndex >= 0) sessions.put(existingIndex, session) else sessions.put(session)
        prefs.edit().putString("strength_session_logs", sessions.toString()).apply()
        return session
    }

    private fun ensureStrengthSessionStarted() {
        val plan = currentPlan()
        val identity = dayKey() + "::" + plan.id
        if (prefs.getString("strength_session_identity", "") == identity && prefs.getLong("strength_session_started_at_ms", 0L) > 0L) return
        prefs.edit()
            .putString("strength_session_identity", identity)
            .putLong("strength_session_started_at_ms", System.currentTimeMillis())
            .apply()
    }

    private fun currentStrengthSessionCompletion(): JSONObject? {
        val plan = currentPlan()
        val sessions = strengthSessionLogs()
        val index = findStrengthSessionIndex(sessions, dayKey(), plan.id, plan.title)
        return if (index >= 0) sessions.getJSONObject(index) else null
    }

    private fun reopenCurrentStrengthWorkout() {
        val plan = currentPlan()
        val sessions = strengthSessionLogs()
        val index = findStrengthSessionIndex(sessions, dayKey(), plan.id, plan.title)
        if (index >= 0) sessions.remove(index)
        val editor = prefs.edit().putString("strength_session_logs", sessions.toString())
        if (prefs.getString("last_finished_day", "") == dayKey()) editor.remove("last_finished_day")
        editor.apply()
        Toast.makeText(this, "Treino reaberto com as series ja registradas.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun findStrengthSessionIndex(sessions: JSONArray, day: String, planId: String, planTitle: String): Int {
        for (index in 0 until sessions.length()) {
            val item = sessions.getJSONObject(index)
            val samePlan = item.optString("plan_id") == planId || item.optString("plan_title") == planTitle
            if (item.optString("day") == day && samePlan && item.optString("status", "completed") == "completed") return index
        }
        return -1
    }

    private fun refreshStrengthSessionSummary(day: String, planTitle: String) {
        val sessions = strengthSessionLogs()
        var sessionIndex = -1
        for (index in 0 until sessions.length()) {
            val item = sessions.getJSONObject(index)
            if (item.optString("day") == day && item.optString("plan_title") == planTitle) {
                sessionIndex = index
                break
            }
        }
        if (sessionIndex < 0) return

        val session = sessions.getJSONObject(sessionIndex)
        val plan = plans.firstOrNull { it.title == planTitle }
        val counts = linkedMapOf<String, Int>()
        val logs = allLogs()
        for (index in 0 until logs.length()) {
            val item = logs.getJSONObject(index)
            if (item.optString("day") == day && item.optString("plan") == planTitle) {
                val exercise = item.optString("exercise", "Exercicio")
                counts[exercise] = (counts[exercise] ?: 0) + 1
            }
        }
        val names = if (plan != null) {
            plan.exercises.map { it.name }
        } else {
            (jsonStringList(session.optJSONArray("completed_exercises")) +
                jsonStringList(session.optJSONArray("partial_exercises")) +
                jsonStringList(session.optJSONArray("skipped_exercises")) +
                counts.keys).distinct()
        }
        val completed = mutableListOf<String>()
        val partial = mutableListOf<String>()
        val skipped = mutableListOf<String>()
        var totalPlannedSets = 0
        names.forEachIndexed { exerciseIndex, exerciseName ->
            val exercise = plan?.exercises?.getOrNull(exerciseIndex)
            val stored = if (plan != null) safeArray(plannedSetKey(day, plan.id, exerciseIndex)) else JSONArray()
            val plannedCount = when {
                stored.length() > 0 -> stored.length()
                exercise != null -> defaultSetCountFor(exercise.target)
                else -> 1
            }
            val doneCount = counts[exerciseName] ?: 0
            totalPlannedSets += plannedCount
            when {
                doneCount <= 0 -> skipped.add(exerciseName)
                doneCount >= plannedCount -> completed.add(exerciseName)
                else -> partial.add(exerciseName)
            }
        }
        session
            .put("completed_sets", counts.values.sum())
            .put("total_planned_sets", totalPlannedSets)
            .put("completed_exercises", jsonStringArray(completed))
            .put("partial_exercises", jsonStringArray(partial))
            .put("skipped_exercises", jsonStringArray(skipped))
            .put("finished_with_skips", partial.isNotEmpty() || skipped.isNotEmpty())
            .put("updated_at", timestamp())
        sessions.put(sessionIndex, session)
        prefs.edit().putString("strength_session_logs", sessions.toString()).apply()
    }

    private fun jsonStringArray(values: List<String>): JSONArray {
        val array = JSONArray()
        values.forEach { value -> array.put(value) }
        return array
    }

    private fun moveAfterExerciseCompleted() {
        val nextIncomplete = firstIncompleteExerciseIndex()
        if (nextIncomplete == null) {
            finishStrengthWorkout()
            return
        }
        selectedExerciseIndex = nextIncomplete
        prefs.edit().putInt("selected_exercise", selectedExerciseIndex).apply()
        Toast.makeText(this, "Exercicio concluido. Primeiro pendente aberto.", Toast.LENGTH_SHORT).show()
        renderWorkoutInPlace()
    }

    private fun defaultSetCountFor(target: String): Int {
        val first = Regex("(\\d+)").find(target)?.value?.toIntOrNull() ?: 3
        return first.coerceIn(1, 8)
    }

    private fun defaultRepsFor(target: String): String {
        val afterX = Regex("[xX]\\s*(\\d+)").find(target)?.groupValues?.getOrNull(1)
        if (!afterX.isNullOrBlank()) return afterX
        return if (target.contains("s", ignoreCase = true)) "10" else "10"
    }

    private fun nextPendingSetLine(sets: JSONArray): String {
        for (index in 0 until sets.length()) {
            val item = sets.getJSONObject(index)
            if (!item.optBoolean("done", false)) {
                val load = item.optString("load", lastLoadFor(currentExercise().name))
                val reps = item.optString("reps", defaultRepsFor(currentExercise().target))
                return "proxima " + (index + 1) + ": " + load + " kg x " + reps
            }
        }
        return "todas as series deste exercicio foram feitas"
    }

    private fun nextExerciseName(): String {
        val plan = currentPlan()
        val nextIncomplete = firstIncompleteExerciseIndex(excludeCurrent = true)
        return nextIncomplete?.let { index -> plan.exercises[index].name } ?: "concluir treino"
    }

    private fun strengthAdjustmentFor(exercise: ExercisePlan): StrengthAdjustment {
        val recent = recentSetsForExercise(exercise.name, 6)
        val targetSets = defaultSetCountFor(exercise.target)
        val plannedSets = plannedSetsForCurrentExercise()
        val completedSets = countDonePlannedSets(plannedSets)
        if (recent.isEmpty()) {
            val baseLoad = lastLoadFor(exercise.name).replace(',', '.').toDoubleOrNull() ?: 0.0
            return constrainAdjustmentToAvailableWeights(exercise, StrengthAdjustment(
                nextLoad = baseLoad,
                suggestedSetCount = targetSets.coerceAtLeast(completedSets),
                loadReason = if (baseLoad <= 0.0) "Sem historico para este exercicio. Use a primeira serie para registrar uma carga real." else "Use a ultima carga conhecida como ponto de partida.",
                volumeReason = "Comece pelo volume planejado e deixe o app ajustar depois dos registros.",
            ))
        }

        val recentUsed = recent.take(3)
        val repBounds = targetRepBounds(exercise.target)
        val avgReps = recentUsed.map { it.optInt("reps") }.average()
        val rpeValues = recentUsed
            .map { it.optDouble("rpe", -1.0) }
            .filter { it >= 0.0 }
        val avgRpe = if (rpeValues.isEmpty()) null else rpeValues.average()
        val baseLoad = recentUsed.first().optDouble("load")
        val step = smartLoadStep(baseLoad)

        var nextLoad = baseLoad
        val loadReason = when {
            baseLoad <= 0.0 -> {
                nextLoad = 0.0
                "A ultima serie nao tem carga registrada. Preencha a carga real antes de progredir."
            }
            avgRpe == null -> "Sem RPE recente suficiente. Repita a ultima carga e registre RPE para calibrar melhor."
            avgRpe <= 7.5 && avgReps >= repBounds.second -> {
                nextLoad = roundLoad(baseLoad + step)
                "RPE medio baixo e reps no topo da faixa. Boa hora para subir " + formatLoad(step) + "."
            }
            avgRpe >= 9.0 || avgReps < repBounds.first -> {
                nextLoad = roundLoad((baseLoad - step).coerceAtLeast(0.0))
                "RPE alto ou reps abaixo da faixa. Reduza um passo e preserve tecnica."
            }
            avgRpe <= 8.5 -> "Zona boa de trabalho. Repita a carga e tente fechar todas as series limpas."
            else -> "Fadiga um pouco alta. Mantenha carga e evite series extras hoje."
        }

        val rawSuggestedSets = when {
            avgRpe != null && avgRpe <= 7.0 && completedSets >= targetSets -> targetSets + 1
            avgRpe != null && avgRpe >= 9.0 -> targetSets - 1
            else -> targetSets
        }
        val suggestedSets = rawSuggestedSets.coerceIn(1, 8).coerceAtLeast(completedSets)
        val volumeReason = when {
            suggestedSets > targetSets -> "Voce ja fechou o planejado com folga. Uma serie extra leve e opcional."
            suggestedSets < targetSets -> "Volume reduzido para hoje por sinal de fadiga recente."
            completedSets < targetSets -> "Faltam " + (targetSets - completedSets).coerceAtLeast(0) + " series para o volume base."
            else -> "Volume do exercicio esta dentro do planejado."
        }

        return constrainAdjustmentToAvailableWeights(exercise, StrengthAdjustment(
            nextLoad = nextLoad,
            suggestedSetCount = suggestedSets,
            loadReason = loadReason,
            volumeReason = volumeReason,
        ))
    }

    private fun applySmartLoadToPendingSets() {
        val exercise = currentExercise()
        val customWeights = customAvailableWeightsFor(exercise)
        if (customWeights != null && customWeights.isEmpty()) {
            Toast.makeText(this, "Adicione ao menos um peso disponivel para este exercicio.", Toast.LENGTH_SHORT).show()
            return
        }
        val adjustment = strengthAdjustmentFor(exercise)
        if (adjustment.nextLoad <= 0.0) {
            Toast.makeText(this, "Preencha uma carga real antes de aplicar a sugestao.", Toast.LENGTH_SHORT).show()
            return
        }
        val sets = plannedSetsForCurrentExercise()
        var changed = 0
        for (i in 0 until sets.length()) {
            val item = sets.getJSONObject(i)
            if (!item.optBoolean("done", false)) {
                item.put("load", loadInputText(adjustment.nextLoad))
                sets.put(i, item)
                changed += 1
            }
        }
        if (changed == 0) {
            Toast.makeText(this, "Todas as series ja foram concluidas.", Toast.LENGTH_SHORT).show()
            return
        }
        savePlannedSets(sets)
        Toast.makeText(this, "Carga sugerida aplicada nas series pendentes.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun applySmartVolumeToCurrentExercise() {
        val adjustment = strengthAdjustmentFor(currentExercise())
        val sets = plannedSetsForCurrentExercise()
        val desired = adjustment.suggestedSetCount.coerceIn(1, 8)
        var changed = false

        while (sets.length() < desired) {
            sets.put(JSONObject()
                .put("id", UUID.randomUUID().toString())
                .put("load", loadInputText(adjustment.nextLoad))
                .put("reps", defaultRepsFor(currentExercise().target))
                .put("done", false))
            changed = true
        }

        while (sets.length() > desired) {
            var removed = false
            for (i in sets.length() - 1 downTo 0) {
                if (!sets.getJSONObject(i).optBoolean("done", false)) {
                    sets.remove(i)
                    removed = true
                    changed = true
                    break
                }
            }
            if (!removed) break
        }

        if (!changed) {
            Toast.makeText(this, "Volume ja esta no ponto sugerido.", Toast.LENGTH_SHORT).show()
            return
        }
        savePlannedSets(sets)
        Toast.makeText(this, "Series ajustadas pelo coach.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun recentSetsForExercise(exercise: String, limit: Int): List<JSONObject> {
        val logs = allLogs()
        val result = mutableListOf<JSONObject>()
        for (i in logs.length() - 1 downTo 0) {
            val item = logs.getJSONObject(i)
            if (item.optString("exercise") == exercise) {
                result.add(item)
                if (result.size >= limit) break
            }
        }
        return result
    }

    private fun targetRepBounds(target: String): Pair<Int, Int> {
        val match = Regex("[xX]\\s*(\\d+)(?:\\s*-\\s*(\\d+))?").find(target)
        val first = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: defaultRepsFor(target).toIntOrNull() ?: 10
        val second = match?.groupValues?.getOrNull(2)?.toIntOrNull() ?: first
        return Pair(first.coerceAtLeast(1), second.coerceAtLeast(first))
    }

    private fun smartLoadStep(load: Double): Double {
        return when {
            load <= 0.0 -> 0.0
            load < 12.0 -> 1.0
            load < 40.0 -> 2.5
            else -> 5.0
        }
    }

    private fun roundLoad(value: Double): Double = (value * 2.0).roundToInt().toDouble() / 2.0

    private fun loadInputText(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
    }

    private fun editableLoadText(value: String): String {
        val parsed = value.trim().replace(',', '.').toDoubleOrNull()
        return if (parsed == 0.0) "" else value
    }

    private fun exerciseWeightKey(exercise: ExercisePlan): String =
        exercise.catalogExerciseId?.let { "catalog:$it" } ?: normalized(exercise.name)

    private fun customAvailableWeightsFor(exercise: ExercisePlan): List<Double>? {
        val map = safeObject("exercise_available_weights")
        val key = exerciseWeightKey(exercise)
        val legacyKey = normalized(exercise.name)
        val storedKey = when {
            key.isNotBlank() && map.has(key) -> key
            legacyKey.isNotBlank() && map.has(legacyKey) -> legacyKey
            else -> return null
        }
        val values = map.optJSONArray(storedKey) ?: return emptyList()
        val result = mutableListOf<Double>()
        for (index in 0 until values.length()) {
            values.optDouble(index, Double.NaN).takeIf { value -> value.isFinite() }?.let { value -> result.add(value) }
        }
        return Mo2ProgressEngine.normalizeAvailableWeights(result)
    }

    private fun defaultAvailableWeightsFor(exercise: ExercisePlan, suggestedLoad: Double): List<Double> {
        val lastLoad = lastLoadFor(exercise.name).replace(',', '.').toDoubleOrNull() ?: 0.0
        val anchor = suggestedLoad.takeIf { value -> value > 0.0 } ?: lastLoad
        if (anchor <= 0.0) {
            return listOf(1.0, 2.0, 3.0, 4.0, 5.0, 7.5, 10.0, 12.5, 15.0, 17.5, 20.0)
        }
        val step = smartLoadStep(anchor).takeIf { value -> value > 0.0 } ?: 2.5
        val values = (-5..6).map { offset -> roundLoad(anchor + step * offset) }
        return Mo2ProgressEngine.normalizeAvailableWeights(values + anchor + suggestedLoad)
    }

    private fun availableWeightsFor(exercise: ExercisePlan, suggestedLoad: Double): List<Double> {
        return customAvailableWeightsFor(exercise) ?: defaultAvailableWeightsFor(exercise, suggestedLoad)
    }

    private fun constrainAdjustmentToAvailableWeights(exercise: ExercisePlan, adjustment: StrengthAdjustment): StrengthAdjustment {
        val custom = customAvailableWeightsFor(exercise) ?: return adjustment
        if (custom.isEmpty() || adjustment.nextLoad <= 0.0) {
            val reason = if (custom.isEmpty()) adjustment.loadReason + " Adicione pelo menos um peso disponivel." else adjustment.loadReason
            return adjustment.copy(loadReason = reason)
        }
        val constrained = Mo2ProgressEngine.nearestAvailableWeight(adjustment.nextLoad, custom)
        if (kotlin.math.abs(constrained - adjustment.nextLoad) < 0.001) return adjustment
        return adjustment.copy(
            nextLoad = constrained,
            loadReason = adjustment.loadReason + " Ajustada para " + formatLoad(constrained) + ", disponivel neste exercicio.",
        )
    }

    private fun saveAvailableWeights(exercise: ExercisePlan, values: List<Double>) {
        val normalizedWeights = Mo2ProgressEngine.normalizeAvailableWeights(values)
        val array = JSONArray()
        normalizedWeights.forEach { value -> array.put(value) }
        val map = safeObject("exercise_available_weights")
        map.put(exerciseWeightKey(exercise), array)
        prefs.edit().putString("exercise_available_weights", map.toString()).apply()
    }

    private fun clearAvailableWeights(exercise: ExercisePlan) {
        val map = safeObject("exercise_available_weights")
        map.remove(exerciseWeightKey(exercise))
        val editor = prefs.edit()
        if (map.length() == 0) editor.remove("exercise_available_weights") else editor.putString("exercise_available_weights", map.toString())
        editor.apply()
    }

    private fun availableWeightSummary(weights: List<Double>): String {
        if (weights.isEmpty()) return "nenhum"
        val visible = weights.take(6).joinToString(", ") { value -> formatLoad(value) }
        return visible + if (weights.size > 6) " +" + (weights.size - 6) else ""
    }

    private fun exerciseNamesPlannedForSelectedWorkoutDay(): List<String> {
        val planIndex = selectedPlanIndex.coerceIn(plans.indices)
        val selectedDay = workoutPlanDayIndex(plans[planIndex], planIndex)
        return plans.mapIndexed { index, plan -> index to plan }
            .filter { (index, plan) -> workoutPlanDayIndex(plan, index) == selectedDay }
            .flatMap { (_, plan) -> plan.exercises.map(ExercisePlan::name) }
    }

    private fun catalogIdsPlannedForSelectedWorkoutDay(): Set<String> {
        val planIndex = selectedPlanIndex.coerceIn(plans.indices)
        val selectedDay = workoutPlanDayIndex(plans[planIndex], planIndex)
        return plans.mapIndexed { index, plan -> index to plan }
            .filter { (index, plan) -> workoutPlanDayIndex(plan, index) == selectedDay }
            .flatMap { (_, plan) -> plan.exercises }
            .mapNotNull(::catalogMatchForWorkoutExercise)
            .map(CatalogExercise::id)
            .toSet()
    }

    private fun isExercisePlannedForSelectedWorkoutDay(candidate: CatalogExercise): Boolean {
        if (candidate.id in catalogIdsPlannedForSelectedWorkoutDay()) return true
        val candidateName = normalized(candidate.name)
        return exerciseNamesPlannedForSelectedWorkoutDay().any { plannedName ->
            normalized(plannedName) == candidateName ||
                workoutCatalogAliases(plannedName).any { alias -> normalized(alias) == candidateName }
        }
    }

    private fun swapCurrentExerciseForRecommended() {
        val reason = prefs.getString("swap_reason_filter", "occupied") ?: "occupied"
        requestWorkoutSwapOptions(reason)
    }

    private fun requestWorkoutSwapOptions(reason: String) {
        val planIndex = selectedPlanIndex.coerceIn(plans.indices)
        val exerciseIndex = selectedExerciseIndex.coerceIn(plans[planIndex].exercises.indices)
        val selectedExercise = plans[planIndex].exercises[exerciseIndex]
        val exerciseName = selectedExercise.name
        val request = Mo2WorkoutSwapRequest(
            currentAliases = workoutCatalogAliases(exerciseName),
            plannedAliasGroups = exerciseNamesPlannedForSelectedWorkoutDay()
                .map(::workoutCatalogAliases),
            reason = reason,
            currentExerciseId = selectedExercise.catalogExerciseId,
            plannedExerciseIds = catalogIdsPlannedForSelectedWorkoutDay(),
            hiddenIds = hiddenCatalogIds(),
            unavailableEquipmentKeys = unavailableEquipmentKeysSnapshot(),
            manualAlternativesByExerciseId = catalogAlternativeOverridesSnapshot(),
            preferredAlternativeByExerciseId = preferredAlternativesSnapshot(),
        )

        workoutSwapTask?.cancel(true)
        workoutSwapRequestGeneration += 1
        val generation = workoutSwapRequestGeneration
        dismissWorkoutSwapLoadingDialog()
        workoutSwapLoadingDialog = showWorkoutSwapLoadingDialog(exerciseName)
        workoutSwapTask = workoutSwapExecutor.submit {
            val outcome = runCatching {
                Mo2WorkoutSwapEngine.resolve(catalog, request)
            }
            runOnUiThread {
                if (generation != workoutSwapRequestGeneration || isFinishing || isDestroyed) {
                    return@runOnUiThread
                }
                workoutSwapTask = null
                dismissWorkoutSwapLoadingDialog()
                if (
                    currentTab != "workout" ||
                    selectedPlanIndex != planIndex ||
                    selectedExerciseIndex != exerciseIndex ||
                    currentExercise().name != exerciseName
                ) {
                    return@runOnUiThread
                }
                val result = outcome.getOrNull()
                if (outcome.isFailure) {
                    Log.e("Mo2WorkoutSwap", "Falha ao preparar alternativas", outcome.exceptionOrNull())
                    Toast.makeText(this, "Nao foi possivel preparar as alternativas.", Toast.LENGTH_SHORT).show()
                    return@runOnUiThread
                }
                if (result == null || result.baseOptions.isEmpty()) {
                    Toast.makeText(this, "Nenhuma alternativa recomendada encontrada.", Toast.LENGTH_SHORT).show()
                    return@runOnUiThread
                }
                catalogMatchCache[normalized(exerciseName)] = result.current
                result.baseOptions.forEach { option ->
                    catalogMatchCache.putIfAbsent(normalized(option.name), option)
                }
                showRecommendedExerciseDialog(result, reason)
            }
        }
    }

    private fun showWorkoutSwapLoadingDialog(exerciseName: String): AlertDialog {
        val content = LinearLayout(this)
        content.orientation = LinearLayout.HORIZONTAL
        content.gravity = Gravity.CENTER_VERTICAL
        content.setPadding(dp(20), dp(20), dp(20), dp(20))
        content.background = rounded(surface, dp(Mo2Radius.Modal), border)

        val progress = ProgressBar(this)
        progress.isIndeterminate = true
        progress.indeterminateTintList = ColorStateList.valueOf(green)
        content.addView(progress, LinearLayout.LayoutParams(dp(48), dp(48)))

        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        text.setPadding(dp(Mo2Spacing.Md), 0, 0, 0)
        text.addView(label("Buscando alternativas", white, 17f, true))
        text.addView(label(exerciseName, muted, 13f, false))
        content.addView(text, LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ))

        val dialog = AlertDialog.Builder(this)
            .setView(content)
            .setNegativeButton("Cancelar") { _, _ -> cancelWorkoutSwapRequest(dismissDialog = false) }
            .create()
        dialog.setCanceledOnTouchOutside(false)
        dialog.setOnCancelListener { cancelWorkoutSwapRequest(dismissDialog = false) }
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
        }
        dialog.show()
        return dialog
    }

    private fun cancelWorkoutSwapRequest(dismissDialog: Boolean = true) {
        workoutSwapRequestGeneration += 1
        workoutSwapTask?.cancel(true)
        workoutSwapTask = null
        if (dismissDialog) dismissWorkoutSwapLoadingDialog()
    }

    private fun dismissWorkoutSwapLoadingDialog() {
        val dialog = workoutSwapLoadingDialog
        workoutSwapLoadingDialog = null
        if (dialog?.isShowing == true) dialog.dismiss()
    }

    private fun catalogAlternativeOverridesSnapshot(): Map<String, List<String>> {
        val overrides = safeObject("catalog_alternative_overrides")
        val result = mutableMapOf<String, List<String>>()
        val keys = overrides.keys()
        while (keys.hasNext()) {
            val exerciseId = keys.next()
            result[exerciseId] = jsonStringList(overrides.optJSONArray(exerciseId))
        }
        return result
    }

    private fun preferredAlternativesSnapshot(): Map<String, String> {
        val preferred = safeObject("preferred_catalog_alternatives")
        val result = mutableMapOf<String, String>()
        val keys = preferred.keys()
        while (keys.hasNext()) {
            val exerciseId = keys.next()
            preferred.optString(exerciseId)
                .takeIf(String::isNotBlank)
                ?.let { alternativeId -> result[exerciseId] = alternativeId }
        }
        return result
    }

    private fun unavailableEquipmentKeysSnapshot(): Set<String> {
        val unavailable = unavailableEquipmentMap()
        val result = mutableSetOf<String>()
        val keys = unavailable.keys()
        while (keys.hasNext()) result.add(keys.next())
        return result
    }

    private fun unavailableEquipmentMap(): JSONObject = safeObject("unavailable_equipment")

    private fun equipmentKey(equipment: String): String = normalized(equipment)

    private fun isEquipmentUnavailable(equipment: String): Boolean {
        val key = equipmentKey(equipment)
        if (key.isBlank()) return false
        return unavailableEquipmentMap().has(key)
    }

    private fun markEquipmentUnavailable(equipment: String, reason: String) {
        val key = equipmentKey(equipment)
        if (key.isBlank()) {
            Toast.makeText(this, "Equipamento variavel; use a troca manual.", Toast.LENGTH_SHORT).show()
            return
        }
        val map = unavailableEquipmentMap()
        map.put(key, JSONObject()
            .put("label", equipment)
            .put("reason", reason)
            .put("day", dayKey()))
        prefs.edit().putString("unavailable_equipment", map.toString()).apply()
    }

    private fun clearUnavailableEquipment(equipment: String) {
        val key = equipmentKey(equipment)
        if (key.isBlank()) return
        val map = unavailableEquipmentMap()
        map.remove(key)
        prefs.edit().putString("unavailable_equipment", map.toString()).apply()
    }

    private fun showEquipmentUnavailableDialog(exercise: CatalogExercise) {
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(18), dp(18), dp(18), dp(12))
        content.background = rounded(surface, dp(Mo2Radius.Modal), border)
        content.addView(label("EQUIPAMENTO INDISPONIVEL", danger, 13f, true))
        content.addView(label(exercise.equipment.ifBlank { "Equipamento variavel" }, white, 22f, true))
        content.addView(label("Marcar aqui tira esse equipamento das sugestoes automaticas. Os exercicios continuam disponiveis manualmente no catalogo.", muted, 14f, false))

        lateinit var dialog: AlertDialog
        val occupied = actionButton("Equipamento ocupado hoje", surface2, amber)
        occupied.setOnClickListener {
            markEquipmentUnavailable(exercise.equipment, "ocupado")
            dialog.dismiss()
            Toast.makeText(this, "Equipamento oculto das sugestoes automaticas.", Toast.LENGTH_SHORT).show()
            swapCurrentExerciseForRecommended()
        }
        content.addView(buttonParams(occupied))

        val missing = actionButton("Nao existe nesta academia", surface2, danger)
        missing.setOnClickListener {
            markEquipmentUnavailable(exercise.equipment, "inexistente")
            dialog.dismiss()
            Toast.makeText(this, "Equipamento removido das sugestoes automaticas.", Toast.LENGTH_SHORT).show()
            swapCurrentExerciseForRecommended()
        }
        content.addView(buttonParams(missing))

        if (isEquipmentUnavailable(exercise.equipment)) {
            val restore = actionButton("Liberar equipamento", surface2, green)
            restore.setOnClickListener {
                clearUnavailableEquipment(exercise.equipment)
                dialog.dismiss()
                Toast.makeText(this, "Equipamento liberado nas sugestoes.", Toast.LENGTH_SHORT).show()
                render()
            }
            content.addView(buttonParams(restore))
        }

        val cancel = actionButton("Cancelar", surface2, white)
        cancel.setOnClickListener { dialog.dismiss() }
        content.addView(buttonParams(cancel))

        dialog = AlertDialog.Builder(this)
            .setView(content)
            .create()
        dialog.setOnShowListener { content.startAnimation(smoothPopupAnimation()) }
        dialog.show()
    }

    private fun showRecommendedExerciseDialog(result: Mo2WorkoutSwapResult, reason: String) {
        val current = result.current
        if (result.baseOptions.isEmpty()) {
            Toast.makeText(this, "Nenhuma alternativa livre para esse filtro.", Toast.LENGTH_SHORT).show()
            return
        }
        lateinit var dialog: AlertDialog
        var activeReason = reason
        var preferredId = result.preferredId
        var selectedOption: CatalogExercise? = preferredId
            ?.let { id -> result.baseOptions.firstOrNull { option -> option.id == id } }
            ?: Mo2WorkoutSwapEngine.optionsForReason(result, activeReason).firstOrNull()

        val sheet = LinearLayout(this)
        sheet.orientation = LinearLayout.VERTICAL
        sheet.setPadding(dp(18), dp(12), dp(18), dp(18))
        sheet.background = rounded(surface, dp(Mo2Radius.Modal), border)

        val handle = View(this)
        handle.background = rounded(Mo2Colors.Outline, dp(Mo2Radius.Pill), null)
        val handleParams = LinearLayout.LayoutParams(dp(42), dp(4))
        handleParams.gravity = Gravity.CENTER_HORIZONTAL
        handleParams.setMargins(0, 0, 0, dp(Mo2Spacing.Md))
        sheet.addView(handle, handleParams)

        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        val headerText = LinearLayout(this)
        headerText.orientation = LinearLayout.VERTICAL
        headerText.addView(label("Trocar exercicio", white, 21f, true))
        headerText.addView(label("Escolha uma alternativa compativel.", muted, 12f, false))
        header.addView(headerText, LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ))
        val close = workoutIconButton(Mo2ActionIcon.Clear, white, surface2, "Fechar")
        close.setOnClickListener { dialog.dismiss() }
        header.addView(close, LinearLayout.LayoutParams(dp(48), dp(48)))
        sheet.addView(header)

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(0, dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Md))

        val currentSummary = LinearLayout(this)
        currentSummary.orientation = LinearLayout.HORIZONTAL
        currentSummary.gravity = Gravity.CENTER_VERTICAL
        currentSummary.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm))
        currentSummary.background = rounded(surface2, dp(Mo2Radius.Sm), border)
        val currentIcon = workoutIconButton(Mo2ActionIcon.Dumbbell, green, surface3, "Exercicio atual")
        currentIcon.isClickable = false
        currentSummary.addView(currentIcon, LinearLayout.LayoutParams(dp(48), dp(48)))
        val currentText = LinearLayout(this)
        currentText.orientation = LinearLayout.VERTICAL
        currentText.setPadding(dp(Mo2Spacing.Md), 0, 0, 0)
        currentText.addView(label("EXERCICIO ATUAL", muted, 9f, true))
        val currentName = label(currentExercise().name, white, 13f, true)
        currentName.maxLines = 2
        currentName.ellipsize = TextUtils.TruncateAt.END
        currentText.addView(currentName)
        currentSummary.addView(currentText, LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ))
        content.addView(currentSummary)

        val reasons = listOf(
            Pair("occupied", "Equip. ocupado"),
            Pair("missing", "Equip. inexistente"),
            Pair("same_muscle", "Mesmo musculo"),
            Pair("same_level", "Nivel similar"),
        )

        content.addView(label("MOTIVO DA TROCA", muted, 10f, true).also { view ->
            view.setPadding(0, dp(Mo2Spacing.Lg), 0, 0)
        })
        val reasonScroll = HorizontalScrollView(this)
        reasonScroll.isHorizontalScrollBarEnabled = false
        val reasonRow = LinearLayout(this)
        reasonRow.orientation = LinearLayout.HORIZONTAL
        val reasonViews = mutableMapOf<String, TextView>()
        reasons.forEach { item ->
            val chip = label(item.second, muted, 10f, true)
            chip.gravity = Gravity.CENTER
            chip.maxLines = 1
            chip.isClickable = true
            chip.isFocusable = true
            reasonViews[item.first] = chip
            val params = LinearLayout.LayoutParams(dp(112), dp(34))
            params.setMargins(0, dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), 0)
            reasonRow.addView(chip, params)
        }
        reasonScroll.addView(reasonRow)
        content.addView(reasonScroll)

        val hideEquipment = CheckBox(this)
        hideEquipment.text = "Ocultar " + current.equipment.ifBlank { "este equipamento" } + " nas sugestoes de hoje"
        hideEquipment.setTextColor(muted)
        hideEquipment.textSize = accessibleTextSize(11f)
        hideEquipment.isChecked = isEquipmentUnavailable(current.equipment)
        hideEquipment.buttonTintList = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(green, muted),
        )
        content.addView(hideEquipment)

        content.addView(label("ALTERNATIVAS RECOMENDADAS", muted, 10f, true).also { view ->
            view.setPadding(0, dp(Mo2Spacing.Md), 0, 0)
        })
        val optionsContainer = LinearLayout(this)
        optionsContainer.orientation = LinearLayout.VERTICAL
        content.addView(optionsContainer)

        lateinit var renderOptions: () -> Unit
        fun updateReasonStyles() {
            reasonViews.forEach { (key, chip) ->
                val active = key == activeReason
                chip.setTextColor(if (active) green else muted)
                chip.background = rounded(
                    if (active) Mo2Colors.PrimarySoft else surface2,
                    dp(Mo2Radius.Pill),
                    if (active) green else border,
                )
            }
        }

        renderOptions = {
            optionsContainer.removeAllViews()
            val hiddenEquipmentKey = if (hideEquipment.isChecked) equipmentKey(current.equipment) else ""
            val options = Mo2WorkoutSwapEngine.optionsForReason(result, activeReason)
                .filterNot { option ->
                    hiddenEquipmentKey.isNotBlank() && equipmentKey(option.equipment) == hiddenEquipmentKey
                }
                .ifEmpty { Mo2WorkoutSwapEngine.optionsForReason(result, activeReason) }
            if (options.none { option -> option.id == selectedOption?.id }) {
                selectedOption = preferredId
                    ?.let { id -> options.firstOrNull { option -> option.id == id } }
                    ?: options.firstOrNull()
            }

            options.forEach { option ->
                val selected = option.id == selectedOption?.id
                val item = LinearLayout(this)
                item.orientation = LinearLayout.HORIZONTAL
                item.gravity = Gravity.CENTER_VERTICAL
                item.setPadding(dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm))
                item.background = rounded(
                    if (selected) Mo2Colors.PrimarySoft else surface2,
                    dp(Mo2Radius.Md),
                    if (selected) green else border,
                )
                item.isClickable = true
                item.isFocusable = true
                item.setOnClickListener {
                    selectedOption = option
                    renderOptions()
                }

                val optionIcon = workoutIconButton(Mo2ActionIcon.Dumbbell, if (selected) green else muted, surface3, option.name)
                optionIcon.isClickable = false
                item.addView(optionIcon, LinearLayout.LayoutParams(dp(44), dp(48)))
                val text = LinearLayout(this)
                text.orientation = LinearLayout.VERTICAL
                text.setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Sm), 0)
                val name = label(option.name, white, 13f, true)
                name.maxLines = 2
                name.ellipsize = TextUtils.TruncateAt.END
                text.addView(name)
                val compatibility = Mo2ExerciseAlternativeEngine.compatibilityLabel(
                    current.toAlternativeProfile(),
                    option.toAlternativeProfile(),
                )
                val meta = label(
                    compatibility + " · " + option.muscle + " · " + option.equipment.ifBlank { "equipamento variavel" },
                    if (selected) green else muted,
                    10f,
                    selected,
                )
                meta.maxLines = 2
                meta.ellipsize = TextUtils.TruncateAt.END
                text.addView(meta)
                item.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

                val trailing = LinearLayout(this)
                trailing.orientation = LinearLayout.VERTICAL
                trailing.gravity = Gravity.CENTER
                val prefer = workoutIconButton(
                    if (option.id == preferredId) Mo2ActionIcon.StarFilled else Mo2ActionIcon.Star,
                    if (option.id == preferredId) amber else muted,
                    surface2,
                    if (option.id == preferredId) "Alternativa preferida" else "Definir como preferida",
                )
                prefer.setOnClickListener {
                    setPreferredAlternative(current, option, renderAfterSave = false)
                    preferredId = option.id
                    selectedOption = option
                    renderOptions()
                }
                trailing.addView(prefer, LinearLayout.LayoutParams(dp(34), dp(34)))
                val choice = CheckBox(this)
                choice.isChecked = selected
                choice.isClickable = false
                choice.buttonTintList = ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(green, muted),
                )
                trailing.addView(choice, LinearLayout.LayoutParams(dp(34), dp(34)))
                item.addView(trailing, LinearLayout.LayoutParams(dp(40), dp(68)))

                val itemParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                )
                itemParams.setMargins(0, dp(Mo2Spacing.Xs), 0, dp(Mo2Spacing.Xs))
                optionsContainer.addView(item, itemParams)
            }
        }

        reasonViews.forEach { (key, chip) ->
            chip.setOnClickListener {
                activeReason = key
                prefs.edit().putString("swap_reason_filter", key).apply()
                updateReasonStyles()
                renderOptions()
            }
        }
        hideEquipment.setOnClickListener {
            if (hideEquipment.isChecked) {
                val equipmentReason = if (activeReason == "missing") "inexistente" else "ocupado"
                markEquipmentUnavailable(current.equipment, equipmentReason)
            } else {
                clearUnavailableEquipment(current.equipment)
            }
            renderOptions()
        }
        updateReasonStyles()
        renderOptions()

        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.isVerticalScrollBarEnabled = true
        scroll.addView(content)
        sheet.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f,
        ))

        val apply = actionButton("Trocar exercicio", green, onGreen)
        apply.setOnClickListener {
            val selected = selectedOption
            if (selected == null) {
                Toast.makeText(this, "Selecione uma alternativa.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            dialog.dismiss()
            applyRecommendedExerciseSwap(selected)
        }
        val applyParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(50),
        )
        applyParams.setMargins(0, dp(Mo2Spacing.Sm), 0, 0)
        sheet.addView(apply, applyParams)

        dialog = AlertDialog.Builder(this)
            .setView(sheet)
            .create()
        showWorkoutBottomSheet(dialog, sheet, 0.88f)
    }

    private fun showWorkoutBottomSheet(
        dialog: AlertDialog,
        animatedView: View,
        heightFraction: Float,
    ) {
        dialog.setOnShowListener {
            animatedView.startAnimation(smoothPopupAnimation())
            dialog.window?.let { window ->
                window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                window.decorView.setPadding(dp(Mo2Spacing.Sm), 0, dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm))
                val windowAttributes = window.attributes
                windowAttributes.gravity = Gravity.BOTTOM
                window.attributes = windowAttributes
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                window.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    (resources.displayMetrics.heightPixels * heightFraction.coerceIn(0.55f, 0.94f)).roundToInt(),
                )
            }
        }
        dialog.show()
    }

    private fun smoothPopupAnimation(): AnimationSet {
        val set = AnimationSet(true)
        if (prefs.getBoolean("accessibility_reduce_motion", false)) {
            set.addAnimation(AlphaAnimation(1f, 1f))
            set.duration = 0L
            return set
        }
        val fade = AlphaAnimation(0f, 1f)
        val slide = TranslateAnimation(0f, 0f, dp(18).toFloat(), 0f)
        set.addAnimation(fade)
        set.addAnimation(slide)
        set.duration = 220L
        return set
    }

    private fun applyRecommendedExerciseSwap(recommended: CatalogExercise) {
        if (isExercisePlannedForSelectedWorkoutDay(recommended)) {
            Toast.makeText(this, "Esse exercicio ja esta planejado para este dia.", Toast.LENGTH_SHORT).show()
            return
        }
        val planIndex = selectedPlanIndex.coerceIn(plans.indices)
        val plan = plans[planIndex]
        val exercises = plan.exercises.toMutableList()
        val current = currentExercise()
        val persistedIndex = persistedExerciseIndex(currentPlan(), selectedExerciseIndex)
        exercises[persistedIndex] = current.copy(
            name = recommended.name,
            notes = "Substituido por recomendado para " + recommended.muscle + ". " + current.notes,
            catalogExerciseId = recommended.id,
        )
        replacePlanExercises(planIndex, exercises)
        prefs.edit().remove(plannedSetKey()).apply()
        catalogMatchCache[normalized(recommended.name)] = recommended
        Toast.makeText(this, "Exercicio trocado por " + recommended.name + ".", Toast.LENGTH_SHORT).show()
        renderWorkoutInPlace()
    }

    private fun showWorkoutSummaryPopup(completion: JSONObject) {
        val logs = todayLogs()
        val exerciseCounts = linkedMapOf<String, Int>()
        var totalVolume = 0.0
        var bestLoad = 0.0
        var bestExercise = "-"
        var rpeSum = 0.0
        var rpeCount = 0
        for (i in 0 until logs.length()) {
            val item = logs.getJSONObject(i)
            if (item.optString("plan") == currentPlan().title) {
                val name = item.optString("exercise")
                exerciseCounts[name] = (exerciseCounts[name] ?: 0) + 1
                val load = item.optDouble("load")
                totalVolume += load * item.optInt("reps")
                if (load > bestLoad) {
                    bestLoad = load
                    bestExercise = name
                }
                val rpe = item.optDouble("rpe", -1.0)
                if (rpe >= 0.0) {
                    rpeSum += rpe
                    rpeCount += 1
                }
            }
        }
        val runLines = todayRunSummaryLines()
        val partialExercises = jsonStringList(completion.optJSONArray("partial_exercises"))
        val skippedExercises = jsonStringList(completion.optJSONArray("skipped_exercises"))
        val avgRpe = if (rpeCount == 0) "-" else String.format(Locale("pt", "BR"), "%.1f", rpeSum / rpeCount)
        val exerciseLines = if (exerciseCounts.isEmpty()) {
            "Nenhuma serie registrada hoje."
        } else {
            exerciseCounts.entries.joinToString("\n") { entry -> "- " + entry.key + ": " + entry.value + " series" }
        }
        val message = listOf(
            "Treino: " + currentPlan().title,
            "Series: " + exerciseCounts.values.sum(),
            "Exercicios feitos: " + exerciseCounts.size,
            "Volume: " + totalVolume.roundToInt() + " kg",
            "RPE medio: " + avgRpe,
            "Melhor carga: " + if (bestLoad <= 0.0) "-" else bestExercise + " " + formatLoad(bestLoad),
            "",
            "Exercicios:",
            exerciseLines,
            "Parciais: " + if (partialExercises.isEmpty()) "Nenhum." else partialExercises.joinToString(", "),
            "Pulados: " + if (skippedExercises.isEmpty()) "Nenhum." else skippedExercises.joinToString(", "),
            "",
            "Corrida hoje:",
            if (runLines.isEmpty()) "Nenhuma corrida registrada hoje." else runLines.joinToString("\n"),
            "",
            "Proximo ajuste:",
            smartCoachLines().joinToString("\n"),
        ).joinToString("\n")

        lateinit var dialog: AlertDialog
        val sheet = LinearLayout(this)
        sheet.orientation = LinearLayout.VERTICAL
        sheet.setPadding(dp(18), dp(12), dp(18), dp(18))
        sheet.background = rounded(surface, dp(Mo2Radius.Modal), border)

        val handle = View(this)
        handle.background = rounded(Mo2Colors.Outline, dp(Mo2Radius.Pill), null)
        val handleParams = LinearLayout.LayoutParams(dp(42), dp(4))
        handleParams.gravity = Gravity.CENTER_HORIZONTAL
        handleParams.setMargins(0, 0, 0, dp(Mo2Spacing.Md))
        sheet.addView(handle, handleParams)

        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        val headerText = LinearLayout(this)
        headerText.orientation = LinearLayout.VERTICAL
        headerText.addView(label(currentPlan().title + " concluido", white, 22f, true))
        headerText.addView(label("Resumo da sessao", muted, 12f, false))
        header.addView(headerText, LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ))
        header.addView(statusChip("CONCLUIDO"))
        val close = workoutIconButton(Mo2ActionIcon.Clear, white, surface2, "Fechar")
        close.setOnClickListener { dialog.dismiss() }
        val closeParams = LinearLayout.LayoutParams(dp(48), dp(48))
        closeParams.setMargins(dp(Mo2Spacing.Sm), 0, 0, 0)
        header.addView(close, closeParams)
        sheet.addView(header)

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(0, dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Md))
        content.addView(label(
            if (partialExercises.isEmpty() && skippedExercises.isEmpty()) {
                "Todos os exercicios planejados foram concluidos e salvos no historico."
            } else {
                "Treino encerrado. O app registrou o que foi feito e marcou o restante como parcial ou pulado."
            },
            muted,
            12f,
            false,
        ))
        content.addView(workoutMetricStrip(listOf(
            Pair("EXERCICIOS", exerciseCounts.size.toString() + "/" + currentPlan().exercises.size),
            Pair("SERIES", exerciseCounts.values.sum().toString()),
            Pair("DURACAO", formatDuration(completion.optLong("duration_seconds", 0L))),
        )))
        content.addView(summaryMetricRow(
            Triple("Volume", totalVolume.roundToInt().toString() + " kg", "movimentado"),
            Triple("Melhor carga", if (bestLoad <= 0.0) "-" else formatLoad(bestLoad), if (bestLoad <= 0.0) "sem carga" else bestExercise),
            green,
        ))

        val details = card(surface2)
        details.orientation = LinearLayout.VERTICAL
        details.addView(label("EXERCICIOS REALIZADOS", muted, 10f, true))
        details.addView(label(exerciseLines, white, 12f, false))
        if (partialExercises.isNotEmpty()) {
            details.addView(label("EXERCICIOS PARCIAIS", amber, 10f, true))
            details.addView(label(partialExercises.joinToString("\n") { exercise -> "- " + exercise }, white, 12f, false))
        }
        if (skippedExercises.isNotEmpty()) {
            details.addView(label("EXERCICIOS PULADOS", muted, 10f, true))
            details.addView(label(skippedExercises.joinToString("\n") { exercise -> "- " + exercise }, white, 12f, false))
        }
        if (runLines.isNotEmpty()) {
            details.addView(label("CORRIDA HOJE", muted, 10f, true))
            details.addView(label(runLines.joinToString("\n"), white, 12f, false))
        }
        content.addView(details)

        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.addView(content)
        sheet.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f,
        ))

        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        val copy = actionButton("Copiar", surface2, Mo2Colors.Running)
        copy.setOnClickListener { copyTextToClipboard("Resumo Mo2 LOG", message, "Resumo copiado.") }
        actions.addView(copy, LinearLayout.LayoutParams(0, dp(50), 0.7f))
        val done = actionButton("OK", green, onGreen)
        done.setOnClickListener { dialog.dismiss() }
        actions.addView(done, LinearLayout.LayoutParams(0, dp(50), 1.3f))
        sheet.addView(spacedRow(actions))

        dialog = AlertDialog.Builder(this)
            .setView(sheet)
            .create()
        showWorkoutBottomSheet(dialog, sheet, 0.78f)
    }

    private fun todayRunSummaryLines(): List<String> {
        val runs = runLogs()
        val lines = mutableListOf<String>()
        for (i in 0 until runs.length()) {
            val item = runs.getJSONObject(i)
            if (item.optString("day") == dayKey()) {
                val title = item.optString("workout_title", "Corrida")
                lines.add("- " + title + ": " + formatKm(item.optDouble("distance")) + " em " + item.optString("duration"))
            }
        }
        return lines
    }

    private fun saveSet(exercise: String, repsRaw: String, loadRaw: String, rirRaw: String, rpeRaw: String, notes: String, autoAdvance: Boolean = false, renderAfter: Boolean = true): String {
        val reps = repsRaw.toIntOrNull() ?: 0
        val load = loadRaw.replace(',', '.').toDoubleOrNull() ?: 0.0
        val rir = rirRaw.toIntOrNull()
        val rpe = rpeRaw.replace(',', '.').toDoubleOrNull()
        val id = UUID.randomUUID().toString()
        val log = JSONObject()
            .put("id", id)
            .put("day", dayKey())
            .put("week", weekKey())
            .put("time", timeKey())
            .put("plan", currentPlan().title)
            .put("exercise", exercise)
            .put("reps", reps)
            .put("load", load)
            .put("rir", rir)
            .put("rpe", rpe)
            .put("notes", notes.trim())
        val logs = allLogs()
        logs.put(log)
        val editor = prefs.edit().putString("set_logs", logs.toString())
        val restSeconds = restSecondsFor(exercise)
        if (restSeconds > 0) {
            editor
                .putLong("rest_timer_end_at", System.currentTimeMillis() + restSeconds * 1000L)
                .putInt("rest_timer_duration_secs", restSeconds)
                .putString("rest_timer_exercise", exercise)
                .putBoolean("rest_timer_notified", false)
        }
        editor.apply()
        Toast.makeText(this, if (autoAdvance) "Serie salva. Descanso iniciado." else "Serie salva no celular.", Toast.LENGTH_SHORT).show()
        if (renderAfter) render()
        return id
    }

    private fun updateSet(id: String, repsRaw: String, loadRaw: String, rirRaw: String, rpeRaw: String, notesRaw: String) {
        val logs = allLogs()
        for (i in 0 until logs.length()) {
            val item = logs.getJSONObject(i)
            if (item.optString("id") == id) {
                val notes = notesRaw.ifBlank { item.optString("notes") }
                item
                    .put("reps", repsRaw.toIntOrNull() ?: item.optInt("reps"))
                    .put("load", loadRaw.replace(',', '.').toDoubleOrNull() ?: item.optDouble("load"))
                    .put("rir", rirRaw.toIntOrNull())
                    .put("rpe", rpeRaw.replace(',', '.').toDoubleOrNull())
                    .put("notes", notes.trim())
                    .put("edited_at", timestamp())
                logs.put(i, item)
                prefs.edit().putString("set_logs", logs.toString()).apply()
                Toast.makeText(this, "Ultima serie atualizada.", Toast.LENGTH_SHORT).show()
                render()
                return
            }
        }
        Toast.makeText(this, "Serie nao encontrada para edicao.", Toast.LENGTH_SHORT).show()
    }

    private fun undoLastSet() {
        val logs = allLogs()
        if (logs.length() == 0) {
            Toast.makeText(this, "Nenhuma serie para desfazer.", Toast.LENGTH_SHORT).show()
            return
        }
        val removed = logs.getJSONObject(logs.length() - 1)
        logs.remove(logs.length() - 1)
        val planIndex = plans.indexOfFirst { it.title == removed.optString("plan") }
        if (planIndex >= 0) {
            selectedPlanIndex = planIndex
            selectedExerciseIndex = plans[planIndex].exercises.indexOfFirst { it.name == removed.optString("exercise") }.coerceAtLeast(0)
        }
        prefs.edit()
            .putString("set_logs", logs.toString())
            .putInt("selected_plan", selectedPlanIndex)
            .putInt("selected_exercise", selectedExerciseIndex)
            .apply()
        Toast.makeText(this, "Ultima serie desfeita.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun startRunningWorkout(workout: RunningWorkout) {
        val firstStage = workout.stages.firstOrNull() ?: return
        val countdownEndAt = System.currentTimeMillis() + 5000L
        selectedRunId = workout.id
        prefs.edit()
            .putString("selected_run_id", workout.id)
            .putString("running_active_id", workout.id)
            .putInt("running_active_stage", 0)
            .putString("running_active_distance_done", "0.0")
            .putString("running_active_speed", firstStage.speedKmh.toString())
            .putString("running_active_stage_speeds", runStageSpeedArray(workout).toString())
            .putLong("running_active_last_tick_at", countdownEndAt)
            .putLong("running_countdown_end_at", countdownEndAt)
            .putLong("running_active_started_at_ms", countdownEndAt)
            .putLong("running_active_paused_total_ms", 0L)
            .putBoolean("running_active_paused", false)
            .putBoolean("running_detail_open", false)
            .putBoolean("running_full_plan_open", false)
            .putBoolean("running_settings_open", false)
            .putString("running_session_started_at", timestamp())
            .remove("running_active_pause_started_at")
            .remove("running_start_announced")
            .remove("running_30_announced_key")
            .remove("running_10_announced_key")
            .apply()
        Toast.makeText(this, "Timer de 5 segundos iniciado.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun updateActiveRunProgress(): Boolean {
        val workout = activeRunningWorkout() ?: return false
        if (workout.stages.isEmpty()) return false

        val now = System.currentTimeMillis()
        val countdownEndAt = prefs.getLong("running_countdown_end_at", 0L)
        if (countdownEndAt > now) return false
        if (countdownEndAt > 0L) {
            val alreadyAnnounced = prefs.getBoolean("running_start_announced", false)
            prefs.edit()
                .remove("running_countdown_end_at")
                .putBoolean("running_start_announced", true)
                .apply()
            if (!alreadyAnnounced) {
                speakRunCue("Comece. Primeira etapa: " + speakableStageCue(workout.stages.first()) + ".", flush = true)
            }
        }
        if (isActiveRunPaused()) return false

        var stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        var distanceDone = prefs.getString("running_active_distance_done", "0.0")?.toDoubleOrNull() ?: 0.0
        val speed = currentActiveRunSpeed(workout)
        val lastTick = prefs.getLong("running_active_last_tick_at", if (countdownEndAt > 0L) countdownEndAt else now)
        val elapsedMs = max(0L, now - lastTick)
        if (elapsedMs > 0L && speed > 0.0) {
            distanceDone += speed * (elapsedMs.toDouble() / 3600000.0)
        }

        while (stageIndex < workout.stages.size && distanceDone >= workout.stages[stageIndex].distanceKm) {
            distanceDone -= workout.stages[stageIndex].distanceKm
            stageIndex += 1
            prefs.edit()
                .remove("running_30_announced_key")
                .remove("running_10_announced_key")
                .apply()
            if (stageIndex < workout.stages.size) {
                prefs.edit().putString("running_active_speed", workout.stages[stageIndex].speedKmh.toString()).apply()
                speakRunCue("Etapa concluida. Agora: " + speakableStageCue(workout.stages[stageIndex]) + ".", flush = true)
            }
        }

        if (stageIndex >= workout.stages.size) {
            val elapsed = activeRunElapsedSeconds()
            val distance = totalRunDistance(workout)
            val log = saveRunCompletion(
                workout,
                manual = false,
                rerender = false,
                distanceOverride = distance,
                elapsedSecondsOverride = elapsed,
                completedStagesOverride = workout.stages.size,
            )
            if (log != null) announceRunCompletion(distance, elapsed, completed = true)
            clearActiveRun()
            if (log != null) pendingRunSummary = log
            return true
        }

        prefs.edit()
            .putInt("running_active_stage", stageIndex)
            .putString("running_active_distance_done", distanceDone.toString())
            .putLong("running_active_last_tick_at", now)
            .apply()
        return false
    }

    private fun adjustActiveRunSpeed(delta: Double) {
        val workout = activeRunningWorkout() ?: return
        if (updateActiveRunProgress()) {
            render()
            return
        }
        val speed = (currentActiveRunSpeed(workout) + delta).coerceIn(4.0, 18.0)
        val stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        val stageSpeeds = safeArray("running_active_stage_speeds")
        while (stageSpeeds.length() < workout.stages.size) {
            stageSpeeds.put(workout.stages[stageSpeeds.length()].speedKmh)
        }
        stageSpeeds.put(stageIndex, roundSpeed(speed))
        prefs.edit()
            .putString("running_active_speed", speed.toString())
            .putString("running_active_stage_speeds", stageSpeeds.toString())
            .apply()
        speakRunCue("Velocidade ajustada para " + speakableSpeed(speed) + ".", flush = true)
        refreshRunningSessionViews()
    }

    private fun runStageSpeedArray(workout: RunningWorkout): JSONArray {
        val speeds = JSONArray()
        workout.stages.forEach { stage -> speeds.put(roundSpeed(stage.speedKmh)) }
        return speeds
    }

    private fun runStageSnapshot(workout: RunningWorkout, includeActiveSpeeds: Boolean): JSONArray {
        val useActive = includeActiveSpeeds && prefs.getString("running_active_id", "") == workout.id
        val activeSpeeds = if (useActive) safeArray("running_active_stage_speeds") else JSONArray()
        val snapshot = JSONArray()
        workout.stages.forEachIndexed { index, stage ->
            val speed = activeSpeeds.optDouble(index, stage.speedKmh).takeIf { it > 0.0 } ?: stage.speedKmh
            snapshot.put(JSONObject()
                .put("index", index)
                .put("title", stage.title)
                .put("distance", roundKm(stage.distanceKm))
                .put("speed", roundSpeed(speed))
                .put("planned_speed", roundSpeed(stage.speedKmh))
                .put("note", stage.note))
        }
        return snapshot
    }

    private fun finishCurrentRunStage() {
        val workout = activeRunningWorkout() ?: return
        if (updateActiveRunProgress()) {
            render()
            return
        }
        val currentStage = prefs.getInt("running_active_stage", 0)
        if (currentStage >= workout.stages.lastIndex) {
            val elapsed = activeRunElapsedSeconds()
            val distance = totalRunDistance(workout)
            val log = saveRunCompletion(
                workout,
                manual = false,
                rerender = false,
                distanceOverride = distance,
                elapsedSecondsOverride = elapsed,
                completedStagesOverride = workout.stages.size,
            )
            if (log != null) announceRunCompletion(distance, elapsed, completed = true)
            clearActiveRun()
            if (log != null) pendingRunSummary = log
            render()
            return
        }
        val nextStage = currentStage + 1
        prefs.edit()
            .putInt("running_active_stage", nextStage)
            .putString("running_active_distance_done", "0.0")
            .putString("running_active_speed", workout.stages[nextStage].speedKmh.toString())
            .putLong("running_active_last_tick_at", System.currentTimeMillis())
            .remove("running_30_announced_key")
            .remove("running_10_announced_key")
            .apply()
        speakRunCue("Proxima etapa: " + speakableStageCue(workout.stages[nextStage]) + ".", flush = true)
        refreshRunningSessionViews()
    }

    private fun toggleActiveRunPause() {
        val workout = activeRunningWorkout() ?: return
        if (activeRunCountdownSeconds() > 0L) return
        val now = System.currentTimeMillis()
        if (isActiveRunPaused()) {
            val pausedAt = prefs.getLong("running_active_pause_started_at", now)
            val pausedTotal = prefs.getLong("running_active_paused_total_ms", 0L) + max(0L, now - pausedAt)
            prefs.edit()
                .putBoolean("running_active_paused", false)
                .putLong("running_active_paused_total_ms", pausedTotal)
                .putLong("running_active_last_tick_at", now)
                .remove("running_active_pause_started_at")
                .apply()
            speakRunCue("Treino retomado.", flush = true)
        } else {
            if (updateActiveRunProgress()) {
                render()
                return
            }
            prefs.edit()
                .putBoolean("running_active_paused", true)
                .putLong("running_active_pause_started_at", now)
                .putLong("running_active_last_tick_at", now)
                .apply()
            speakRunCue("Treino pausado.", flush = true)
        }
        refreshRunningSessionViews()
        runningSessionHandler.removeCallbacks(runningSessionRunnable)
        runningSessionHandler.post(runningSessionRunnable)
    }

    private fun finishActiveRunningWorkout(workout: RunningWorkout) {
        if (updateActiveRunProgress()) {
            render()
            return
        }
        val stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        val distance = activeRunCompletedDistance(workout)
        val elapsed = activeRunElapsedSeconds()
        val log = saveRunCompletion(
            workout,
            manual = false,
            rerender = false,
            distanceOverride = distance,
            elapsedSecondsOverride = elapsed,
            completedStagesOverride = stageIndex,
        )
        if (log != null) announceRunCompletion(distance, elapsed, completed = false)
        clearActiveRun()
        if (log != null) pendingRunSummary = log
        render()
    }

    private fun showEndRunningWorkoutDialog(workout: RunningWorkout) {
        val distance = activeRunCompletedDistance(workout)
        val stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Sm))
        content.addView(label("ENCERRAR TREINO", danger, 12f, true))
        content.addView(label("Finalizar antes do fim?", white, 22f, true))
        content.addView(label(
            formatKm(distance) + " percorridos | etapa " + (stageIndex + 1) + " de " + workout.stages.size +
                ". O progresso atual sera salvo no historico.",
            muted,
            14f,
            false,
        ))
        val dialog = AlertDialog.Builder(this)
            .setView(content)
            .setNegativeButton("Continuar treino", null)
            .setPositiveButton("Encerrar e salvar") { _, _ -> finishActiveRunningWorkout(workout) }
            .create()
        dialog.setOnShowListener {
            styleHistoryDialog(dialog, content)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(danger)
            content.startAnimation(smoothPopupAnimation())
        }
        dialog.show()
    }

    private fun showCancelRunningWorkoutDialog() {
        val workout = activeRunningWorkout() ?: return
        AlertDialog.Builder(this)
            .setTitle("Cancelar corrida?")
            .setMessage(workout.title + " sera encerrado sem criar um registro no historico.")
            .setNegativeButton("Continuar treino", null)
            .setPositiveButton("Cancelar") { _, _ ->
                clearActiveRun()
                Toast.makeText(this, "Corrida cancelada.", Toast.LENGTH_SHORT).show()
                render()
            }
            .show()
    }

    private fun isActiveRunPaused(): Boolean = prefs.getBoolean("running_active_paused", false)

    private fun activeRunElapsedSeconds(): Long {
        val now = System.currentTimeMillis()
        val startedAt = prefs.getLong("running_active_started_at_ms", 0L)
        if (startedAt <= 0L) return 0L
        val effectiveNow = if (isActiveRunPaused()) {
            prefs.getLong("running_active_pause_started_at", now)
        } else {
            now
        }
        val pausedTotal = prefs.getLong("running_active_paused_total_ms", 0L)
        return max(0L, (effectiveNow - startedAt - pausedTotal) / 1000L)
    }

    private fun activeRunCompletedDistance(workout: RunningWorkout): Double {
        val stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        val completedDistance = workout.stages.take(stageIndex).sumOf { it.distanceKm }
        val currentDistance = prefs.getString("running_active_distance_done", "0.0")?.toDoubleOrNull() ?: 0.0
        return roundKm(completedDistance + currentDistance.coerceIn(0.0, workout.stages[stageIndex].distanceKm))
    }

    private fun saveRunCompletion(
        workout: RunningWorkout,
        manual: Boolean,
        rerender: Boolean = true,
        distanceOverride: Double? = null,
        elapsedSecondsOverride: Long? = null,
        completedStagesOverride: Int? = null,
    ): JSONObject? {
        if (isRunWorkoutCompleted(workout)) {
            Toast.makeText(this, "Este treino ja esta concluido neste ciclo.", Toast.LENGTH_SHORT).show()
            return null
        }
        val distance = (distanceOverride ?: totalRunDistance(workout)).coerceAtLeast(0.0)
        val seconds = (elapsedSecondsOverride ?: estimatedWorkoutSeconds(workout)).coerceAtLeast(1L)
        val completedStages = (completedStagesOverride ?: workout.stages.size).coerceIn(0, workout.stages.size)
        val avgSpeed = if (seconds <= 0L) 0.0 else distance / (seconds.toDouble() / 3600.0)
        val paceSeconds = if (distance <= 0.0) 0L else (seconds.toDouble() / distance).roundToInt().toLong()
        val log = JSONObject()
            .put("id", UUID.randomUUID().toString())
            .put("day", dayKey())
            .put("week", weekKey())
            .put("time", timeKey())
            .put("run_workout_id", workout.id)
            .put("cycle_id", workout.cycleId)
            .put("plan_week", workout.week)
            .put("scheduled_day", scheduledDayFor(workout))
            .put("workout_title", workout.dayName + " - " + workout.title)
            .put("is_race", workout.isRace)
            .put("race_day", if (workout.isRace) scheduledDayFor(workout) else "")
            .put("target_distance_km", totalRunDistance(workout))
            .put("distance", roundKm(distance))
            .put("speed", roundSpeed(avgSpeed))
            .put("duration", formatDuration(seconds))
            .put("duration_seconds", seconds)
            .put("pace_seconds_per_km", paceSeconds)
            .put("completed_stages", completedStages)
            .put("total_stages", workout.stages.size)
            .put("stages", runStageSnapshot(workout, !manual))
            .put("manual", manual)
            .put("source", if (manual) "manual" else "guided")
            .put("notes", if (manual) "Marcado como concluido sem iniciar pelo app." else "Treino guiado pelo app.")
        val logs = runLogs()
        logs.put(log)
        val nextRunId = if (hasFiveKmCycle()) {
            Mo2FiveKmPlan.nextWorkout(
                runningPlan,
                dayKey(),
                completedRunWorkoutIds() + workout.id,
            )?.id ?: workout.id
        } else {
            workout.id
        }
        selectedRunId = nextRunId
        prefs.edit()
            .putString("run_logs", logs.toString())
            .putString("selected_run_id", nextRunId)
            .apply()
        Toast.makeText(this, if (manual) "Treino marcado como concluido." else "Corrida salva localmente.", Toast.LENGTH_SHORT).show()
        if (rerender) render()
        return log
    }

    private fun showRunningWorkoutSummary(log: JSONObject) {
        val workout = runningWorkoutById(log.optString("run_workout_id"))
        val distance = log.optDouble("distance", 0.0)
        val seconds = log.optLong("duration_seconds", workout?.let { estimatedWorkoutSeconds(it) } ?: 0L)
        val paceSeconds = historyRunPaceSeconds(log)
        val completedStages = log.optInt("completed_stages", workout?.stages?.size ?: 0)
        val totalStages = log.optInt("total_stages", workout?.stages?.size ?: completedStages)

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(12), dp(14), dp(12), dp(8))
        content.addView(label("RESUMO POS-TREINO", green, 13f, true))
        content.addView(label(log.optString("workout_title", "Corrida concluida"), white, 24f, true))
        content.addView(label("Treino salvo localmente. Complete sua percepcao de esforco para melhorar os proximos ajustes.", muted, 14f, false))

        content.addView(summaryMetricRow(
            Triple("Duracao", formatDuration(seconds), "tempo ativo"),
            Triple("Distancia", formatKm(distance), "percorrida"),
            Mo2Colors.Running,
        ))
        content.addView(summaryMetricRow(
            Triple("Pace", if (paceSeconds > 0L) formatPaceSeconds(paceSeconds) else "-", "medio"),
            Triple("Etapas", completedStages.toString() + "/" + totalStages, "concluidas"),
            green,
        ))

        val effort = input("RPE de 1 a 10", log.optInt("rpe", -1).takeIf { it in 1..10 }?.toString().orEmpty())
        effort.inputType = InputType.TYPE_CLASS_NUMBER
        content.addView(label("PERCEPCAO DE ESFORCO", muted, 12f, true))
        content.addView(effort)
        val notes = textArea("Como foi a corrida?", log.optString("feedback_notes", ""))
        content.addView(label("NOTAS", muted, 12f, true))
        content.addView(notes)

        val scroll = ScrollView(this)
        scroll.addView(content)

        val dialog = AlertDialog.Builder(this)
            .setView(scroll)
            .setNegativeButton("Fechar", null)
            .setNeutralButton("Historico", null)
            .setPositiveButton("Salvar", null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(green)
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(Mo2Colors.Running)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
            content.startAnimation(smoothPopupAnimation())
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (updateRunFeedback(log.optString("id"), effort.textValue(), notes.textValue())) {
                    dialog.dismiss()
                    render()
                }
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                if (updateRunFeedback(log.optString("id"), effort.textValue(), notes.textValue())) {
                    dialog.dismiss()
                    switchTab("history")
                }
            }
        }
        dialog.show()
    }

    private fun summaryMetricRow(
        first: Triple<String, String, String>,
        second: Triple<String, String, String>,
        accent: Int,
    ): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val firstMetric = Mo2Components.metricCard(this, first.first, first.second, first.third, accent)
        val secondMetric = Mo2Components.metricCard(this, second.first, second.second, second.third, accent)
        row.addView(firstMetric, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val secondParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        secondParams.setMargins(dp(8), 0, 0, 0)
        row.addView(secondMetric, secondParams)
        return row
    }

    private fun updateRunFeedback(logId: String, rpeRaw: String, notes: String): Boolean {
        val rpe = rpeRaw.trim().toIntOrNull()
        if (rpeRaw.isNotBlank() && (rpe == null || rpe !in 1..10)) {
            Toast.makeText(this, "Informe um RPE entre 1 e 10.", Toast.LENGTH_SHORT).show()
            return false
        }
        val logs = runLogs()
        for (index in 0 until logs.length()) {
            val item = logs.getJSONObject(index)
            if (item.optString("id") != logId) continue
            if (rpe != null) item.put("rpe", rpe) else item.remove("rpe")
            item.put("feedback_notes", notes.trim())
            logs.put(index, item)
            prefs.edit().putString("run_logs", logs.toString()).apply()
            Toast.makeText(this, "Resumo atualizado.", Toast.LENGTH_SHORT).show()
            return true
        }
        Toast.makeText(this, "Corrida nao encontrada no historico.", Toast.LENGTH_SHORT).show()
        return false
    }

    private fun clearActiveRun() {
        val editor = prefs.edit()
        clearActiveRunState(editor)
        editor.apply()
    }

    private fun clearActiveRunState(editor: SharedPreferences.Editor) {
        editor
            .remove("running_active_id")
            .remove("running_active_stage")
            .remove("running_active_distance_done")
            .remove("running_active_speed")
            .remove("running_active_stage_speeds")
            .remove("running_active_last_tick_at")
            .remove("running_countdown_end_at")
            .remove("running_active_started_at_ms")
            .remove("running_active_paused")
            .remove("running_active_pause_started_at")
            .remove("running_active_paused_total_ms")
            .remove("running_session_started_at")
            .remove("running_start_announced")
            .remove("running_30_announced_key")
            .remove("running_10_announced_key")
    }

    private fun activeRunningWorkout(): RunningWorkout? {
        val id = prefs.getString("running_active_id", "") ?: ""
        return if (id.isBlank()) null else runningWorkoutById(id)
    }

    private fun activeRunCountdownSeconds(): Long {
        val endAt = prefs.getLong("running_countdown_end_at", 0L)
        if (endAt <= 0L) return 0L
        return max(0L, ((endAt - System.currentTimeMillis()) + 999L) / 1000L)
    }

    private fun currentActiveRunSpeed(workout: RunningWorkout): Double {
        val stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        return prefs.getString("running_active_speed", workout.stages[stageIndex].speedKmh.toString())?.toDoubleOrNull()
            ?: workout.stages[stageIndex].speedKmh
    }

    private fun activeRunStageRemainingKm(workout: RunningWorkout): Double {
        val stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        val done = prefs.getString("running_active_distance_done", "0.0")?.toDoubleOrNull() ?: 0.0
        return max(0.0, workout.stages[stageIndex].distanceKm - done)
    }

    private fun announceRunTransitionIfNeeded(workout: RunningWorkout, stageIndex: Int, remainingSeconds: Long) {
        val key = workout.id + ":" + stageIndex
        if (remainingSeconds in 28L..30L && prefs.getString("running_30_announced_key", "") != key) {
            val message = if (stageIndex < workout.stages.lastIndex) {
                "Em 30 segundos, voce termina " + workout.stages[stageIndex].title + ". Depois: " +
                    speakableStageCue(workout.stages[stageIndex + 1]) + "."
            } else {
                "Em 30 segundos, voce termina a ultima etapa e conclui o treino."
            }
            prefs.edit().putString("running_30_announced_key", key).apply()
            speakRunCue(message, flush = true)
        }
        if (prefs.getBoolean("running_voice_10_seconds", true) &&
            remainingSeconds in 8L..10L && prefs.getString("running_10_announced_key", "") != key) {
            val message = if (stageIndex < workout.stages.lastIndex) {
                "Dez segundos. Prepare para " + workout.stages[stageIndex + 1].title + "."
            } else {
                "Dez segundos para concluir o treino."
            }
            prefs.edit().putString("running_10_announced_key", key).apply()
            speakRunCue(message, flush = true)
        }
    }

    private fun repeatCurrentRunCue(workout: RunningWorkout) {
        if (!isRunningVoiceEnabled()) {
            Toast.makeText(this, "Ative a voz para repetir a instrucao.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!voiceCoachReady) {
            Toast.makeText(this, "A voz do Android ainda nao esta pronta.", Toast.LENGTH_SHORT).show()
            return
        }
        val stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        val stage = workout.stages[stageIndex]
        val speed = currentActiveRunSpeed(workout)
        val remaining = activeRunStageRemainingKm(workout)
        val next = if (stageIndex < workout.stages.lastIndex) {
            " Proxima etapa: " + speakableStageCue(workout.stages[stageIndex + 1]) + "."
        } else {
            " Esta e a ultima etapa."
        }
        speakRunCue(
            "Etapa atual: " + stage.title + ", restam " + speakableDistance(remaining) +
                ", a " + speakableSpeed(speed) + "." + next,
            flush = true,
        )
    }

    private fun announceRunCompletion(distance: Double, seconds: Long, completed: Boolean) {
        val status = if (completed) "Treino concluido." else "Treino encerrado."
        speakRunCue(
            status + " Distancia " + speakableDistance(distance) + ". Tempo " + speakableDuration(seconds) + ".",
            flush = true,
        )
    }

    private fun initVoiceCoach() {
        voiceCoach = TextToSpeech(this) { status ->
            voiceCoachReady = false
            if (status == TextToSpeech.SUCCESS) {
                val languageStatus = voiceCoach?.setLanguage(Locale("pt", "BR")) ?: TextToSpeech.LANG_NOT_SUPPORTED
                voiceCoachReady = languageStatus != TextToSpeech.LANG_MISSING_DATA && languageStatus != TextToSpeech.LANG_NOT_SUPPORTED
                if (voiceCoachReady) {
                    voiceCoach?.setSpeechRate(0.92f)
                    voiceCoach?.setPitch(1.0f)
                    voiceCoach?.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build(),
                    )
                }
            }
        }
        voiceCoach?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit

            override fun onDone(utteranceId: String?) {
                utteranceId?.let { completedId -> runOnUiThread { finishDuckedUtterance(completedId) } }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                utteranceId?.let { failedId -> runOnUiThread { finishDuckedUtterance(failedId) } }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                utteranceId?.let { failedId -> runOnUiThread { finishDuckedUtterance(failedId) } }
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                utteranceId?.let { stoppedId -> runOnUiThread { finishDuckedUtterance(stoppedId) } }
            }
        })
    }

    private fun isRunningVoiceEnabled(): Boolean = prefs.getBoolean("running_voice_enabled", true)

    private fun speakRunCue(text: String, flush: Boolean = false) {
        if (!isRunningVoiceEnabled() || !voiceCoachReady) return
        val queueMode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val utteranceId = "mo2log_run_" + System.currentTimeMillis()
        requestCueAudioFocus()
        duckedUtteranceIds.add(utteranceId)
        val result = voiceCoach?.speak(text, queueMode, null, utteranceId)
        if (result != TextToSpeech.SUCCESS) {
            finishDuckedUtterance(utteranceId)
        } else {
            runningSessionHandler.postDelayed({ finishDuckedUtterance(utteranceId) }, 15000L)
        }
    }

    private fun saveRun(distance: Double, speed: Double, notes: String) {
        val durationMinutes = ((distance / speed) * 60.0).roundToInt()
        val stages = JSONArray().put(JSONObject()
            .put("index", 0)
            .put("title", "Corrida manual")
            .put("distance", roundKm(distance))
            .put("speed", roundSpeed(speed))
            .put("planned_speed", roundSpeed(speed))
            .put("note", notes.trim()))
        val log = JSONObject()
            .put("id", UUID.randomUUID().toString())
            .put("day", dayKey())
            .put("week", weekKey())
            .put("time", timeKey())
            .put("distance", distance)
            .put("speed", speed)
            .put("duration", durationMinutes.toString() + " min")
            .put("duration_seconds", durationMinutes * 60L)
            .put("pace_seconds_per_km", if (distance <= 0.0) 0L else ((durationMinutes * 60.0) / distance).roundToInt().toLong())
            .put("stages", stages)
            .put("manual", true)
            .put("source", "manual")
            .put("notes", notes.trim())
        val logs = runLogs()
        logs.put(log)
        prefs.edit().putString("run_logs", logs.toString()).putString("run_speed", speed.toString()).putString("run_distance", distance.toString()).apply()
        Toast.makeText(this, "Corrida salva localmente.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun exportToClipboard() {
        val payload = backupPayload().toString(2)
        prefs.edit().putString("last_backup_day", dayKey()).apply()
        copyTextToClipboard("Mo2 LOG backup", payload, "Backup JSON copiado.")
        if (currentTab == "home") render()
    }

    private fun copyTextToClipboard(label: String, text: String, toast: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(this, toast, Toast.LENGTH_SHORT).show()
    }

    private fun backupPayload(): JSONObject {
        val preferences = JSONObject()
        val preferenceTypes = JSONObject()
        prefs.all.forEach { entry ->
            if (entry.key == preImportBackupKey) return@forEach
            when (val value = entry.value) {
                is String -> {
                    preferences.put(entry.key, value)
                    preferenceTypes.put(entry.key, "string")
                }
                is Boolean -> {
                    preferences.put(entry.key, value)
                    preferenceTypes.put(entry.key, "boolean")
                }
                is Int -> {
                    preferences.put(entry.key, value)
                    preferenceTypes.put(entry.key, "int")
                }
                is Long -> {
                    preferences.put(entry.key, value)
                    preferenceTypes.put(entry.key, "long")
                }
                is Float -> {
                    preferences.put(entry.key, value.toDouble())
                    preferenceTypes.put(entry.key, "float")
                }
                is Set<*> -> {
                    val values = JSONArray()
                    value.filterIsInstance<String>().sorted().forEach { item -> values.put(item) }
                    preferences.put(entry.key, values)
                    preferenceTypes.put(entry.key, "string_set")
                }
                else -> {
                    preferences.put(entry.key, value?.toString() ?: "")
                    preferenceTypes.put(entry.key, "string")
                }
            }
        }
        return JSONObject()
            .put("source", backupSource)
            .put("schema", backupSchema)
            .put("version", versionName)
            .put("exported_at", timestamp())
            .put("preferences", preferences)
            .put("preference_types", preferenceTypes)
            .put("strength_logs", allLogs())
            .put("strength_sessions", strengthSessionLogs())
            .put("run_logs", runLogs())
            .put("summary", JSONObject()
                .put("strength_log_count", allLogs().length())
                .put("strength_session_count", strengthSessionLogs().length())
                .put("run_log_count", runLogs().length())
                .put("custom_plan", prefs.contains("custom_workout_plans")))
    }

    private fun importBackupJson(raw: String) {
        if (raw.isBlank()) {
            Toast.makeText(this, "Selecione um arquivo JSON de backup primeiro.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val payload = JSONObject(raw.trim())
            validateBackupPayload(payload)
            showBackupImportConfirmation(payload)
        } catch (error: Exception) {
            Toast.makeText(this, error.message ?: "JSON de backup invalido.", Toast.LENGTH_LONG).show()
        }
    }

    private fun validateBackupPayload(payload: JSONObject) {
        val source = payload.optString("source")
        val schema = payload.optString("schema")
        val hasLegacyContent = payload.optJSONArray("strength_logs") != null ||
            payload.optJSONArray("strength_sessions") != null ||
            payload.optJSONArray("run_logs") != null ||
            payload.optJSONObject("goals") != null
        if (source.isNotBlank() && source != backupSource) {
            throw IllegalArgumentException("Este backup nao pertence ao Mo2 LOG Android.")
        }
        if (schema.isNotBlank() && schema !in supportedBackupSchemas) {
            throw IllegalArgumentException("Versao de backup ainda nao suportada: " + schema + ".")
        }
        if (payload.optJSONObject("preferences") == null && !hasLegacyContent) {
            throw IllegalArgumentException("O JSON nao contem dados restauraveis do Mo2 LOG.")
        }
        listOf("strength_logs", "strength_sessions", "run_logs").forEach { key ->
            if (payload.has(key) && payload.optJSONArray(key) == null) {
                throw IllegalArgumentException("O campo " + key + " esta corrompido no backup.")
            }
        }
    }

    private fun showBackupImportConfirmation(payload: JSONObject) {
        val summary = backupSummary(payload)
        val backupVersion = payload.optString("version", "legado")
        val exportedAt = payload.optString("exported_at", "data nao informada")
        val message = "Backup v" + backupVersion + " | " + exportedAt + "\n\n" +
            summary.first + " series, " + summary.second + " treinos de musculacao e " +
            summary.third + " corridas.\n\n" +
            "Antes de importar, o app guardara automaticamente uma copia dos dados atuais."
        val dialog = AlertDialog.Builder(this)
            .setTitle("Importar este backup?")
            .setMessage(message)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Importar") { _, _ -> applyBackupPayload(payload, createSafetySnapshot = true) }
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(Mo2Drawables.rounded(this, surface, Mo2Radius.Modal, border))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(green)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
        }
        dialog.show()
    }

    private fun backupSummary(payload: JSONObject): Triple<Int, Int, Int> {
        val summary = payload.optJSONObject("summary")
        if (summary != null) {
            return Triple(
                summary.optInt("strength_log_count"),
                summary.optInt("strength_session_count"),
                summary.optInt("run_log_count"),
            )
        }
        val preferences = payload.optJSONObject("preferences")
        return Triple(
            backupArrayLength(payload, preferences, "strength_logs", "set_logs"),
            backupArrayLength(payload, preferences, "strength_sessions", "strength_session_logs"),
            backupArrayLength(payload, preferences, "run_logs", "run_logs"),
        )
    }

    private fun backupArrayLength(payload: JSONObject, preferences: JSONObject?, payloadKey: String, preferenceKey: String): Int {
        payload.optJSONArray(payloadKey)?.let { return it.length() }
        val raw = preferences?.optString(preferenceKey).orEmpty()
        return try {
            JSONArray(raw).length()
        } catch (_: Exception) {
            0
        }
    }

    private fun applyBackupPayload(payload: JSONObject, createSafetySnapshot: Boolean) {
        val safetySnapshot = if (createSafetySnapshot) backupPayload().toString() else null
        val editor = prefs.edit()
        if (!createSafetySnapshot) editor.clear()
        val preferences = payload.optJSONObject("preferences")
        val preferenceTypes = payload.optJSONObject("preference_types")
        if (preferences != null) restorePreferences(editor, preferences, preferenceTypes)

        payload.optJSONArray("strength_logs")?.let { editor.putString("set_logs", it.toString()) }
        payload.optJSONArray("strength_sessions")?.let { editor.putString("strength_session_logs", it.toString()) }
        payload.optJSONArray("run_logs")?.let { editor.putString("run_logs", it.toString()) }
        payload.optJSONObject("goals")?.let { goals ->
            editor.putString("goal_week_sets", goals.optString("week_sets", "60"))
            editor.putString("goal_week_volume", goals.optString("week_volume", "12000"))
            editor.putString("body_weight", goals.optString("body_weight", ""))
        }
        clearActiveRunState(editor)
        editor.remove("rest_timer_end_at")
        if (safetySnapshot != null) editor.putString(preImportBackupKey, safetySnapshot) else editor.remove(preImportBackupKey)
        editor.putString("last_restore_at", timestamp())
        editor.putString("last_restore_version", payload.optString("version", "legado"))

        if (!editor.commit()) {
            Toast.makeText(this, "Nao foi possivel gravar o backup neste aparelho.", Toast.LENGTH_LONG).show()
            return
        }
        catalogCache = null
        resetCatalogDerivedCaches()
        syncTrainingPlanVersion()
        restorePersistedState(currentTab)
        Toast.makeText(this, if (createSafetySnapshot) "Backup importado com copia de seguranca." else "Importacao desfeita.", Toast.LENGTH_LONG).show()
        render()
    }

    private fun restorePreferences(
        editor: SharedPreferences.Editor,
        preferences: JSONObject,
        preferenceTypes: JSONObject?,
    ) {
        val keys = preferences.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key == preImportBackupKey) continue
            val value = preferences.get(key)
            val explicitType = preferenceTypes?.optString(key).orEmpty()
            val type = explicitType.ifBlank { legacyPreferenceType(key, value) }
            when (type) {
                "boolean" -> editor.putBoolean(key, value.toString().toBooleanStrictOrNull() ?: false)
                "int" -> editor.putInt(key, value.toString().toIntOrNull() ?: 0)
                "long" -> editor.putLong(key, value.toString().toLongOrNull() ?: 0L)
                "float" -> editor.putFloat(key, value.toString().toFloatOrNull() ?: 0f)
                "string_set" -> {
                    val array = value as? JSONArray ?: JSONArray()
                    val values = mutableSetOf<String>()
                    for (index in 0 until array.length()) array.optString(index).takeIf { it.isNotBlank() }?.let(values::add)
                    editor.putStringSet(key, values)
                }
                else -> editor.putString(key, value.toString())
            }
        }
    }

    private fun legacyPreferenceType(key: String, value: Any): String {
        return when {
            prefs.all[key] is Long || key in setOf(
                "running_goal_5k_seconds",
                "rest_timer_end_at",
                "running_active_last_tick_at",
                "running_countdown_end_at",
                "running_active_started_at_ms",
                "running_active_pause_started_at",
                "running_active_paused_total_ms",
            ) -> "long"
            prefs.all[key] is Int -> "int"
            prefs.all[key] is Boolean -> "boolean"
            prefs.all[key] is Float -> "float"
            value is Boolean -> "boolean"
            value is Int -> "int"
            value is Long -> "long"
            else -> "string"
        }
    }

    private fun showUndoBackupImportDialog() {
        AlertDialog.Builder(this)
            .setTitle("Desfazer ultima importacao?")
            .setMessage("Os dados que estavam no aparelho antes da ultima importacao serao restaurados.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Desfazer") { _, _ ->
                val raw = prefs.getString(preImportBackupKey, "").orEmpty()
                try {
                    val payload = JSONObject(raw)
                    validateBackupPayload(payload)
                    applyBackupPayload(payload, createSafetySnapshot = false)
                } catch (_: Exception) {
                    Toast.makeText(this, "A copia de seguranca nao esta mais valida.", Toast.LENGTH_LONG).show()
                }
            }
            .show()
    }

    private fun readClipboardText(): String {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        return clipboard.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
    }

    private fun allLogs(): JSONArray = safeArray("set_logs")
    private fun runLogs(): JSONArray = safeArray("run_logs")
    private fun strengthSessionLogs(): JSONArray = safeArray("strength_session_logs")

    private fun hasCompletedStrengthSession(day: String): Boolean {
        val sessions = strengthSessionLogs()
        for (index in 0 until sessions.length()) {
            val item = sessions.getJSONObject(index)
            if (item.optString("day") == day && item.optString("status", "completed") == "completed") return true
        }
        return false
    }

    private fun safeArray(key: String): JSONArray {
        return try {
            JSONArray(prefs.getString(key, "[]") ?: "[]")
        } catch (_: Exception) {
            JSONArray()
        }
    }

    private fun safeObject(key: String): JSONObject {
        return try {
            JSONObject(prefs.getString(key, "{}") ?: "{}")
        } catch (_: Exception) {
            JSONObject()
        }
    }

    private fun favoriteCatalogIds(): MutableSet<String> {
        val ids = mutableSetOf<String>()
        val array = safeArray("favorite_catalog_ids")
        for (i in 0 until array.length()) {
            val id = array.optString(i)
            if (id.isNotBlank()) ids.add(id)
        }
        return ids
    }

    private fun saveFavoriteCatalogIds(ids: Set<String>) {
        val array = JSONArray()
        ids.sorted().forEach { id -> array.put(id) }
        prefs.edit().putString("favorite_catalog_ids", array.toString()).apply()
    }

    private fun toggleFavorite(exercise: CatalogExercise) {
        val ids = favoriteCatalogIds()
        val added = if (ids.contains(exercise.id)) {
            ids.remove(exercise.id)
            false
        } else {
            ids.add(exercise.id)
            true
        }
        saveFavoriteCatalogIds(ids)
        Toast.makeText(this, if (added) "Exercicio favoritado." else "Favorito removido.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun favoriteCatalogExercises(): List<CatalogExercise> {
        val ids = favoriteCatalogIds()
        if (ids.isEmpty()) return emptyList()
        return catalog.filter { ids.contains(it.id) }
    }

    private fun hiddenCatalogIds(): MutableSet<String> {
        val ids = mutableSetOf<String>()
        val array = safeArray("hidden_catalog_ids")
        for (i in 0 until array.length()) {
            val id = array.optString(i)
            if (id.isNotBlank()) ids.add(id)
        }
        return ids
    }

    private fun saveHiddenCatalogIds(ids: Set<String>) {
        val array = JSONArray()
        ids.sorted().forEach { id -> array.put(id) }
        prefs.edit().putString("hidden_catalog_ids", array.toString()).apply()
        catalogMatchCache.clear()
        catalogMatchMissCache.clear()
    }

    private fun toggleHiddenCatalogExercise(exercise: CatalogExercise) {
        val hiddenIds = hiddenCatalogIds()
        val favoriteIds = favoriteCatalogIds()
        val hidden = if (hiddenIds.contains(exercise.id)) {
            hiddenIds.remove(exercise.id)
            false
        } else {
            hiddenIds.add(exercise.id)
            favoriteIds.remove(exercise.id)
            saveFavoriteCatalogIds(favoriteIds)
            true
        }
        saveHiddenCatalogIds(hiddenIds)
        Toast.makeText(this, if (hidden) "Exercicio oculto do catalogo." else "Exercicio restaurado.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun preferredAlternativeFor(exercise: CatalogExercise): CatalogExercise? {
        val preferredId = safeObject("preferred_catalog_alternatives").optString(exercise.id)
        if (preferredId.isBlank()) return null
        return catalog.firstOrNull { it.id == preferredId }
    }

    private fun setPreferredAlternative(
        exercise: CatalogExercise,
        alternative: CatalogExercise,
        renderAfterSave: Boolean = true,
    ) {
        val map = safeObject("preferred_catalog_alternatives")
        map.put(exercise.id, alternative.id)
        prefs.edit().putString("preferred_catalog_alternatives", map.toString()).apply()
        Toast.makeText(this, "Substituto preferido salvo.", Toast.LENGTH_SHORT).show()
        if (renderAfterSave) render()
    }

    private fun todayLogs(): JSONArray {
        val result = JSONArray()
        val logs = allLogs()
        val today = dayKey()
        for (i in 0 until logs.length()) {
            val item = logs.getJSONObject(i)
            if (item.optString("day") == today) result.put(item)
        }
        return result
    }

    private fun computeStats(logs: JSONArray): JSONObject {
        var totalVolume = 0.0
        var todayVolume = 0.0
        var weekVolume = 0.0
        var weekSets = 0
        var rpeSum = 0.0
        var rpeCount = 0
        var bestLoad = 0.0
        var bestExercise = "-"
        val today = dayKey()
        val week = weekKey()
        for (i in 0 until logs.length()) {
            val item = logs.getJSONObject(i)
            val load = Mo2ProgressEngine.finiteOrZero(item.optDouble("load", 0.0))
            val volume = Mo2ProgressEngine.strengthSetVolume(load, item.optInt("reps", 0))
            totalVolume += volume
            if (item.optString("day") == today) todayVolume += volume
            if (item.optString("week") == week || weekKeyForDay(item.optString("day")) == week) {
                weekVolume += volume
                weekSets += 1
            }
            val rpe = item.optDouble("rpe", -1.0).takeIf { it.isFinite() } ?: -1.0
            if (rpe >= 0) {
                rpeSum += rpe
                rpeCount += 1
            }
            if (load > bestLoad) {
                bestLoad = load
                bestExercise = item.optString("exercise")
            }
        }
        val avgRpe = if (rpeCount == 0) "-" else String.format(Locale("pt", "BR"), "%.1f", rpeSum / rpeCount)
        return JSONObject()
            .put("total_sets", logs.length())
            .put("total_volume", totalVolume.roundToInt())
            .put("today_volume", todayVolume.roundToInt())
            .put("week_volume", weekVolume.roundToInt())
            .put("week_sets", weekSets)
            .put("avg_rpe", avgRpe)
            .put("best_load", if (bestLoad <= 0.0) "-" else bestExercise + " " + bestLoad + " kg")
    }

    private fun bestLoadsByExercise(): List<String> {
        val best = linkedMapOf<String, Double>()
        val logs = allLogs()
        for (i in 0 until logs.length()) {
            val item = logs.getJSONObject(i)
            val exercise = item.optString("exercise")
            val load = item.optDouble("load")
            if (load > (best[exercise] ?: 0.0)) best[exercise] = load
        }
        if (best.isEmpty()) return listOf("Sem cargas registradas ainda.")
        return best.entries.sortedByDescending { it.value }.take(8).map { it.key + ": " + it.value + " kg" }
    }

    private fun localInsights(): List<String> {
        val stats = computeStats(allLogs())
        val insights = mutableListOf<String>()
        when (readinessStatus()) {
            "green" -> insights.add("Check-in verde: siga o plano e use progressao controlada.")
            "yellow" -> insights.add("Check-in amarelo: mantenha intensidade moderada e nao adicione volume extra.")
            "red" -> insights.add("Check-in vermelho: priorize recuperacao; se treinar, reduza carga e ritmo.")
            else -> insights.add("Faça o check-in rapido na Home antes de decidir a intensidade do dia.")
        }
        if (stats.optInt("week_sets") < 30) insights.add("Semana ainda com volume baixo. Priorize consistencia antes de aumentar carga.")
        else insights.add("Boa consistencia semanal. Mantenha progressao gradual.")
        if (stats.optString("avg_rpe") != "-") insights.add("Use RPE medio para decidir progressao: acima de 9 pede cautela; abaixo de 7 permite subir carga.")
        if (runLogs().length() == 0) insights.add("Nenhuma corrida salva. Use Corrida para registrar esteira e acompanhar a meta de " + goalDistanceLabel() + ".")
        if (stats.optInt("total_sets") == 0) insights.add("Primeiro passo: salve uma serie real no Treino.")
        return insights
    }

    private fun smartCoachLines(): List<String> {
        val strength = strengthAdjustmentFor(currentExercise())
        val run = smartRunningAdjustment()
        return listOf(
            "Musculacao: " + currentExercise().name + " -> " + formatLoad(strength.nextLoad) + " em " + strength.suggestedSetCount + " series.",
            "Carga: " + strength.loadReason,
            "Corrida: " + run.headline + " -> " + signedSpeedOffset(run.speedOffset) + " e distancia x" + String.format(Locale.US, "%.2f", run.distanceScale) + ".",
            "Ritmo: " + run.reason,
        )
    }

    private fun lastLoadFor(exercise: String): String {
        val logs = allLogs()
        for (i in logs.length() - 1 downTo 0) {
            val item = logs.getJSONObject(i)
            if (item.optString("exercise") == exercise) {
                val value = item.optDouble("load")
                return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
            }
        }
        return "0"
    }

    private fun lastSetFor(exercise: String): JSONObject? {
        val logs = allLogs()
        for (i in logs.length() - 1 downTo 0) {
            val item = logs.getJSONObject(i)
            if (item.optString("exercise") == exercise) return item
        }
        return null
    }

    private fun editorPlanIndex(): Int {
        return prefs.getInt("editor_plan", selectedPlanIndex).coerceIn(plans.indices)
    }

    private fun editorExerciseIndex(plan: WorkoutPlan): Int {
        return prefs.getInt("editor_exercise", 0).coerceIn(plan.exercises.indices)
    }

    private fun saveWorkoutPlanDetails(planIndex: Int, titleRaw: String, focusRaw: String, dayIndex: Int) {
        val title = titleRaw.ifBlank { "Treino" }
        val focus = workoutFocusText(focusRaw).ifBlank { "Foco do treino" }
        val updated = plans.toMutableList()
        updated[planIndex] = updated[planIndex].copy(
            title = title,
            focus = focus,
            dayIndex = dayIndex.coerceIn(1, 7),
        )
        saveWorkoutPlans(updated)
        Toast.makeText(this, "Treino salvo.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun workoutHomeCardOptions(): List<WorkoutHomeCardOption> = listOf(
        WorkoutHomeCardOption(
            key = Mo2WorkoutHomeCard.Push,
            title = "Empurrar",
            subtitle = "Peito, ombros e triceps",
            imageRes = R.drawable.home_tuesday_push,
        ),
        WorkoutHomeCardOption(
            key = Mo2WorkoutHomeCard.Legs,
            title = "Pernas",
            subtitle = "Quadriceps, posterior e core",
            imageRes = R.drawable.home_thursday_legs,
        ),
        WorkoutHomeCardOption(
            key = Mo2WorkoutHomeCard.Pull,
            title = "Puxar",
            subtitle = "Costas e biceps",
            imageRes = R.drawable.home_saturday_pull,
        ),
    )

    private fun workoutHomeCardOption(key: String?, planIndex: Int): WorkoutHomeCardOption {
        val normalized = Mo2WorkoutHomeCard.normalize(key, planIndex)
        return workoutHomeCardOptions().first { option -> option.key == normalized }
    }

    private fun showWorkoutHomeCardDialog(planIndex: Int) {
        val safePlanIndex = planIndex.coerceIn(plans.indices)
        val selectedKey = Mo2WorkoutHomeCard.normalize(plans[safePlanIndex].homeCardKey, safePlanIndex)
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg))
        lateinit var dialog: AlertDialog

        workoutHomeCardOptions().forEach { option ->
            val selected = option.key == selectedKey
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md))
            row.background = rounded(
                if (selected) surface3 else surface2,
                dp(Mo2Radius.Md),
                if (selected) green else border,
            )
            row.isClickable = true
            row.isFocusable = true
            row.contentDescription = option.title + if (selected) ", selecionado" else ""

            val preview = ImageView(this)
            preview.setImageResource(option.imageRes)
            preview.scaleType = ImageView.ScaleType.CENTER_CROP
            preview.background = rounded(surface, dp(Mo2Radius.Sm), border)
            preview.clipToOutline = true
            row.addView(preview, LinearLayout.LayoutParams(dp(112), dp(76)))

            val text = LinearLayout(this)
            text.orientation = LinearLayout.VERTICAL
            text.setPadding(dp(Mo2Spacing.Md), 0, 0, 0)
            text.addView(label(option.title, if (selected) green else white, 17f, true))
            text.addView(label(option.subtitle, muted, 13f, false))
            if (selected) text.addView(label("Selecionado", green, 12f, true))
            row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            row.setOnClickListener {
                val updated = plans.toMutableList()
                updated[safePlanIndex] = updated[safePlanIndex].copy(homeCardKey = option.key)
                saveWorkoutPlans(updated)
                dialog.dismiss()
                Toast.makeText(this, "Card da Home atualizado.", Toast.LENGTH_SHORT).show()
                render()
            }
            content.addView(
                row,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply {
                    setMargins(0, dp(Mo2Spacing.Xs), 0, dp(Mo2Spacing.Xs))
                },
            )
        }

        val scroll = ScrollView(this)
        scroll.addView(content)
        dialog = AlertDialog.Builder(this)
            .setTitle("Card da tela inicial")
            .setView(scroll)
            .setNegativeButton("Cancelar", null)
            .create()
        dialog.setOnShowListener { styleHistoryDialog(dialog, content) }
        dialog.show()
    }

    private fun saveExerciseDetails(planIndex: Int, exerciseIndex: Int, targetRaw: String, restRaw: String, notesRaw: String) {
        val exercises = plans[planIndex].exercises.toMutableList()
        exercises[exerciseIndex] = exercises[exerciseIndex].copy(
            target = targetRaw.ifBlank { "3 x 10" },
            rest = restRaw.ifBlank { "60s" },
            notes = notesRaw.ifBlank { "Sem notas." },
        )
        replacePlanExercises(planIndex, exercises)
        Toast.makeText(this, "Exercicio salvo.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun replacePlanExercises(planIndex: Int, exercises: List<ExercisePlan>) {
        val updated = plans.toMutableList()
        updated[planIndex] = updated[planIndex].copy(exercises = exercises)
        saveWorkoutPlans(updated)
    }

    private fun saveWorkoutPlans(updated: List<WorkoutPlan>) {
        val normalized = updated.mapIndexed { index, plan ->
            plan.copy(homeCardKey = Mo2WorkoutHomeCard.normalize(plan.homeCardKey, index))
        }
        prefs.edit()
            .putString("custom_workout_plans", workoutPlansToJson(normalized).toString())
            .putInt("selected_plan", selectedPlanIndex.coerceIn(normalized.indices))
            .putInt("selected_exercise", selectedExerciseIndex.coerceAtLeast(0))
            .apply()
    }

    private fun workoutPlansToJson(items: List<WorkoutPlan>): JSONArray {
        val array = JSONArray()
        items.forEachIndexed { planIndex, plan ->
            val exercises = JSONArray()
            plan.exercises.forEach { exercise ->
                exercises.put(JSONObject()
                    .put("name", exercise.name)
                    .put("target", exercise.target)
                    .put("rest", exercise.rest)
                    .put("notes", exercise.notes)
                    .put("catalogExerciseId", exercise.catalogExerciseId))
            }
            array.put(JSONObject()
                .put("id", plan.id)
                .put("title", plan.title)
                .put("focus", plan.focus)
                .put("dayIndex", workoutPlanDayIndex(plan, planIndex))
                .put("homeCard", Mo2WorkoutHomeCard.normalize(plan.homeCardKey, planIndex))
                .put("exercises", exercises))
        }
        return array
    }

    private fun customWorkoutPlans(): List<WorkoutPlan>? {
        val raw = prefs.getString("custom_workout_plans", null) ?: return null
        return try {
            val array = JSONArray(raw)
            val result = mutableListOf<WorkoutPlan>()
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val exercisesArray = item.optJSONArray("exercises") ?: JSONArray()
                val exercises = mutableListOf<ExercisePlan>()
                for (j in 0 until exercisesArray.length()) {
                    val exercise = exercisesArray.getJSONObject(j)
                    exercises.add(ExercisePlan(
                        name = exercise.optString("name").ifBlank { "Exercicio" },
                        target = exercise.optString("target").ifBlank { "3 x 10" },
                        rest = exercise.optString("rest").ifBlank { "60s" },
                        notes = exercise.optString("notes").ifBlank { "Sem notas." },
                        catalogExerciseId = exercise.optString("catalogExerciseId")
                            .takeIf { it.isNotBlank() && it != "null" },
                    ))
                }
                result.add(WorkoutPlan(
                    id = item.optString("id").ifBlank { "custom-" + i },
                    title = item.optString("title").ifBlank { "Treino" },
                    focus = item.optString("focus").ifBlank { "Dia e foco" },
                    exercises = exercises.ifEmpty { listOf(ExercisePlan("Exercicio", "3 x 10", "60s", "Sem notas.")) },
                    dayIndex = item.optInt("dayIndex", 0).takeIf { it in 1..7 }
                        ?: legacyWorkoutDayIndex(item.optString("focus"), i),
                    homeCardKey = Mo2WorkoutHomeCard.normalize(item.optString("homeCard"), i),
                ))
            }
            result.ifEmpty { null }
        } catch (_: Exception) {
            null
        }
    }

    private fun legacyWorkoutDayIndex(focus: String, planIndex: Int): Int {
        return Mo2PersonalPlanRules.resolveWorkoutDay(0, focus, planIndex)
    }

    private fun buildRunningPlan(): List<RunningWorkout> {
        val basePlan = customRunningPlan() ?: buildDefaultRunningPlan()
        return basePlan.map { workout ->
            workout.copy(stages = workout.stages.map(::personalizedRunningStage))
        }
    }

    private fun buildDefaultRunningPlan(): List<RunningWorkout> {
        return Mo2FiveKmPlan.runningWorkouts()
    }

    private fun personalizedRunningStage(stage: RunningStage): RunningStage {
        val speedOffset = prefs.getString("running_speed_offset", "0.0")?.toDoubleOrNull() ?: 0.0
        val distanceScale = (prefs.getString("running_distance_scale", "1.0")?.toDoubleOrNull() ?: 1.0).coerceIn(0.60, 1.40)
        return stage.copy(
            distanceKm = roundKm(stage.distanceKm * distanceScale),
            speedKmh = roundSpeed((stage.speedKmh + speedOffset).coerceIn(4.0, 18.0)),
        )
    }

    private fun customRunningPlan(): List<RunningWorkout>? {
        val raw = prefs.getString("custom_running_plan", null) ?: return null
        return try {
            val array = JSONArray(raw)
            val workouts = mutableListOf<RunningWorkout>()
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val stagesJson = item.optJSONArray("stages") ?: JSONArray()
                val stages = mutableListOf<RunningStage>()
                for (stageIndex in 0 until stagesJson.length()) {
                    val stage = stagesJson.getJSONObject(stageIndex)
                    val distance = stage.optDouble("distanceKm", 0.0)
                    val speed = stage.optDouble("speedKmh", 0.0)
                    if (distance > 0.0 && speed > 0.0) {
                        stages.add(RunningStage(
                            title = stage.optString("title").ifBlank { "Etapa " + (stageIndex + 1) },
                            distanceKm = distance,
                            speedKmh = speed,
                            note = stage.optString("note"),
                        ))
                    }
                }
                val dayIndex = item.optInt("dayIndex", 1).coerceIn(1, 7)
                workouts.add(RunningWorkout(
                    id = item.optString("id").ifBlank { "custom-run-" + index },
                    week = item.optInt("week", 1).coerceIn(1, Mo2PersonalPlanRules.MaxRunningPlanWeeks),
                    dayName = weekdayNames()[dayIndex - 1],
                    dayIndex = dayIndex,
                    title = item.optString("title").ifBlank { "Corrida" },
                    focus = item.optString("focus").ifBlank { "Treino de corrida" },
                    description = item.optString("description"),
                    stages = stages.ifEmpty { listOf(RunningStage("Etapa", 1.0, 7.0, "")) },
                    scheduledDate = item.optString("scheduledDate"),
                    cycleId = item.optString("cycleId"),
                    isRace = item.optBoolean("isRace", false),
                ))
            }
            val restoredWeeks = Mo2PersonalPlanRules.restoreCollapsedRunningWeeks(
                workouts.map { Mo2RunningWeekSlot(it.week, it.scheduledDate) },
            )
            workouts
                .mapIndexed { index, workout -> workout.copy(week = restoredWeeks[index]) }
                .ifEmpty { null }
        } catch (_: Exception) {
            null
        }
    }

    private fun saveRunningPlan(effectivePlan: List<RunningWorkout>) {
        if (effectivePlan.isEmpty()) return
        val speedOffset = prefs.getString("running_speed_offset", "0.0")?.toDoubleOrNull() ?: 0.0
        val distanceScale = (prefs.getString("running_distance_scale", "1.0")?.toDoubleOrNull() ?: 1.0)
            .coerceIn(0.60, 1.40)
        prefs.edit().putString(
            "custom_running_plan",
            runningPlanToJson(effectivePlan, speedOffset, distanceScale).toString(),
        ).apply()
    }

    private fun runningPlanToJson(
        effectivePlan: List<RunningWorkout>,
        speedOffset: Double,
        distanceScale: Double,
    ): JSONArray {
        val array = JSONArray()
        effectivePlan.sortedWith(compareBy<RunningWorkout> { it.week }.thenBy { it.dayIndex }).forEach { workout ->
            val stages = JSONArray()
            workout.stages.forEach { stage ->
                stages.put(JSONObject()
                    .put("title", stage.title)
                    .put("distanceKm", Mo2PersonalPlanRules.baseRunningDistance(stage.distanceKm, distanceScale))
                    .put("speedKmh", Mo2PersonalPlanRules.baseRunningSpeed(stage.speedKmh, speedOffset))
                    .put("note", stage.note))
            }
            array.put(JSONObject()
                .put("id", workout.id)
                .put("week", workout.week)
                .put("dayIndex", workout.dayIndex.coerceIn(1, 7))
                .put("title", workout.title)
                .put("focus", workout.focus)
                .put("description", workout.description)
                .put("scheduledDate", workout.scheduledDate)
                .put("cycleId", workout.cycleId)
                .put("isRace", workout.isRace)
                .put("stages", stages))
        }
        return array
    }

    private fun runningRaceForecast(): RunningForecast {
        val goal = goalTargetSeconds()
        val samples = recentRunLogItems(20)
            .filterNot { it.optBoolean("manual", false) }
            .mapNotNull { item ->
                projectedRaceSeconds(item)?.let { seconds -> Pair(seconds, item.optDouble("distance")) }
            }
            .take(8)

        if (samples.isEmpty()) {
            val referenceSpeed = currentRunningWeekWorkouts()
                .flatMap { it.stages }
                .firstOrNull { it.title.equals("Ritmo", ignoreCase = true) }
                ?.speedKmh
                ?.takeIf { it > 0.0 }
                ?: 8.0
            val predicted = Mo2RaceForecastRules.secondsAtSpeed(goalTargetDistanceKm(), referenceSpeed)
            return RunningForecast(
                predictedSeconds = predicted,
                goalSeconds = goal,
                sampleCount = 0,
                confidence = "Inicial",
                source = "Referencia do bloco de ritmo da semana",
                trendSeconds = null,
                usesMeasuredRuns = false,
            )
        }

        val recent = samples.take(5)
        val predicted = medianSeconds(recent.map { it.first })
        val distance = recent.sumOf { it.second }
        val confidence = Mo2RaceForecastRules.confidence(recent.size, distance, goalTargetDistanceKm())
        val trend = if (samples.size >= 4) {
            medianSeconds(samples.take(2).map { it.first }) - medianSeconds(samples.drop(2).take(2).map { it.first })
        } else {
            null
        }
        return RunningForecast(
            predictedSeconds = predicted,
            goalSeconds = goal,
            sampleCount = recent.size,
            confidence = confidence,
            source = "Mediana de " + recent.size + " corrida" + (if (recent.size == 1) " valida" else "s validas"),
            trendSeconds = trend,
            usesMeasuredRuns = true,
        )
    }

    private fun projectedRaceSeconds(item: JSONObject): Long? = Mo2RaceForecastRules.projectedSeconds(
        distanceKm = item.optDouble("distance"),
        paceSecondsPerKm = historyRunPaceSeconds(item),
        targetDistanceKm = goalTargetDistanceKm(),
    )

    private fun medianSeconds(values: List<Long>): Long {
        if (values.isEmpty()) return 0L
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]) / 2L
    }

    private fun validRecentRunItems(limit: Int): List<JSONObject> {
        return recentRunLogItems(max(limit * 3, limit))
            .filterNot { it.optBoolean("manual", false) }
            .filter { projectedRaceSeconds(it) != null }
            .take(limit)
    }

    private fun smartRunningAdjustment(): RunningAdjustment {
        val currentOffset = prefs.getString("running_speed_offset", "0.0")?.toDoubleOrNull() ?: 0.0
        val currentScale = prefs.getString("running_distance_scale", "1.0")?.toDoubleOrNull() ?: 1.0
        val recent = validRecentRunItems(6)
        val weekWorkouts = currentRunningWeekWorkouts()
        val completedThisWeek = validCompletedRunCount(weekWorkouts)
        val plannedAvgSpeed = plannedAverageSpeed(weekWorkouts)
        val forecast = runningRaceForecast()
        val worseningTrend = Mo2RaceForecastRules.scaledTolerance(45L, goalTargetDistanceKm())
        val stableTrend = Mo2RaceForecastRules.scaledTolerance(10L, goalTargetDistanceKm())
        val recentSpeeds = recent.mapNotNull { item ->
            historyRunPaceSeconds(item).takeIf { it > 0L }?.let { 3600.0 / it.toDouble() }
        }
        val avgRecentSpeed = recentSpeeds.takeIf { it.isNotEmpty() }?.average()
        val recentRpe = recent.map { it.optInt("rpe", 0) }.filter { it in 1..10 }
        val avgRpe = recentRpe.takeIf { it.isNotEmpty() }?.average()
        val readiness = readinessStatus()
        var suggestedOffset = currentOffset
        var suggestedScale = currentScale
        val headline: String
        val reason: String

        when {
            readiness == "red" || (avgRpe != null && avgRpe >= 9.0) -> {
                suggestedOffset = (currentOffset - 0.2).coerceIn(-2.0, 2.0)
                suggestedScale = (currentScale - 0.04).coerceIn(0.60, 1.40)
                headline = "Reduzir e recuperar"
                reason = "Prontidao ou RPE recente pede cautela. Reduza velocidade e distancia antes de voltar a progredir."
            }
            readiness == "yellow" || (avgRpe != null && avgRpe >= 8.0) || (forecast.trendSeconds ?: 0L) >= worseningTrend -> {
                suggestedOffset = (currentOffset - 0.1).coerceIn(-2.0, 2.0)
                suggestedScale = (currentScale - 0.02).coerceIn(0.60, 1.40)
                headline = "Consolidar esta semana"
                reason = "O esforco ou a tendencia de " + goalDistanceLabel() + " subiu. Um ajuste pequeno ajuda a recuperar consistencia sem abandonar o ciclo."
            }
            completedThisWeek >= 4 && avgRecentSpeed != null && avgRecentSpeed >= plannedAvgSpeed - 0.2 &&
                (avgRpe == null || avgRpe <= 7.5) && (forecast.trendSeconds == null || forecast.trendSeconds <= stableTrend) -> {
                suggestedOffset = (currentOffset + 0.1).coerceIn(-2.0, 2.0)
                suggestedScale = (currentScale + 0.02).coerceIn(0.60, 1.40)
                headline = "Subir levemente"
                reason = "Consistencia, RPE e previsao de " + goalDistanceLabel() + " estao controlados. Proximo passo: +0,1 km/h e um pequeno aumento de distancia."
            }
            completedThisWeek >= 2 && avgRecentSpeed != null && avgRecentSpeed >= plannedAvgSpeed &&
                (avgRpe == null || avgRpe <= 7.5) -> {
                suggestedOffset = (currentOffset + 0.1).coerceIn(-2.0, 2.0)
                headline = "Acelerar um pouco"
                reason = "Ritmo valido esta igual ou acima do planejado com esforco controlado. Aumente somente 0,1 km/h."
            }
            recent.isEmpty() -> {
                headline = "Base atual mantida"
                reason = "Ainda nao ha corrida com ritmo plausivel para adaptar o plano. Registros incompletos ou de teste sao ignorados."
            }
            completedThisWeek <= 1 && currentRunningPlanWeek() > 1 -> {
                suggestedOffset = (currentOffset - 0.1).coerceIn(-2.0, 2.0)
                suggestedScale = (currentScale - 0.02).coerceIn(0.60, 1.40)
                headline = "Consolidar antes de subir"
                reason = "Poucos treinos concluidos nesta semana. Reduza levemente para voltar a consistencia."
            }
            else -> {
                headline = "Manter ritmo"
                reason = "Consistencia e previsao estao estaveis. Mantenha o ajuste atual e registre a proxima corrida com RPE."
            }
        }

        return RunningAdjustment(
            speedOffset = roundSpeed(suggestedOffset),
            distanceScale = roundScale(suggestedScale),
            headline = headline,
            reason = reason,
        )
    }

    private fun applySmartRunningAdjustment(adjustment: RunningAdjustment) {
        prefs.edit()
            .putString("running_speed_offset", adjustment.speedOffset.toString())
            .putString("running_distance_scale", adjustment.distanceScale.toString())
            .remove("selected_run_id")
            .apply()
        clearActiveRun()
        Toast.makeText(this, "Ajuste de corrida aplicado.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun recentRunLogItems(limit: Int): List<JSONObject> {
        val logs = runLogs()
        val result = mutableListOf<JSONObject>()
        for (i in logs.length() - 1 downTo 0) {
            result.add(logs.getJSONObject(i))
            if (result.size >= limit) break
        }
        return result
    }

    private fun plannedAverageSpeed(workouts: List<RunningWorkout>): Double {
        val distance = workouts.sumOf { totalRunDistance(it) }
        val seconds = workouts.sumOf { estimatedWorkoutSeconds(it) }
        return if (distance <= 0.0 || seconds <= 0L) 0.0 else distance / (seconds.toDouble() / 3600.0)
    }

    private fun validCompletedRunCount(workouts: List<RunningWorkout>): Int {
        val workoutIds = workouts.map { it.id }.toSet()
        val completedIds = mutableSetOf<String>()
        val logs = runLogs()
        for (index in 0 until logs.length()) {
            val item = logs.getJSONObject(index)
            val workoutId = item.optString("run_workout_id")
            if (workoutId in workoutIds && !item.optBoolean("manual", false) && projectedRaceSeconds(item) != null) {
                completedIds.add(workoutId)
            }
        }
        return completedIds.size
    }

    private fun completedRunningDistance(workouts: List<RunningWorkout>): Double {
        val workoutIds = workouts.map { it.id }.toSet()
        val logs = runLogs()
        var distance = 0.0
        for (index in 0 until logs.length()) {
            val item = logs.getJSONObject(index)
            if (item.optString("run_workout_id") in workoutIds) distance += item.optDouble("distance")
        }
        return roundKm(distance)
    }

    private fun signedSpeedOffset(value: Double): String {
        val rounded = roundSpeed(value)
        val sign = if (rounded > 0.0) "+" else ""
        return sign + String.format(Locale("pt", "BR"), "%.1f km/h", rounded)
    }

    private fun roundScale(value: Double): Double = (value * 100.0).roundToInt().toDouble() / 100.0

    private fun treadmillSpeedPlan(workout: RunningWorkout): String {
        val parts = workout.stages
            .distinctBy { stage -> stage.title + stage.speedKmh.toString() }
            .take(5)
            .map { stage ->
                stage.title + " " + formatSpeed(stage.speedKmh) + " (" + formatPaceForSpeed(stage.speedKmh) + ")"
            }
        val suffix = if (workout.stages.size > 5) "..." else ""
        return (parts + suffix).filter { it.isNotBlank() }.joinToString(" | ")
    }

    private fun currentRunningWeekWorkouts(): List<RunningWorkout> {
        if (isRaceCycleCompleted()) return emptyList()
        val week = currentRunningPlanWeek()
        return runningPlan.filter { it.week == week }.ifEmpty { runningPlan.take(5) }
    }

    private fun currentRunningPlanWeek(): Int {
        if (hasFiveKmCycle()) {
            val elapsed = signedDaysBetween(goalStartDay(), dayKey()) ?: 0L
            return ((elapsed.coerceAtLeast(0L) / 7L) + 1L).toInt().coerceIn(1, runningPlanWeekCount())
        }
        val startKey = prefs.getString("running_plan_start_day", dayKey()) ?: dayKey()
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val start = try { parser.parse(startKey)?.time ?: System.currentTimeMillis() } catch (_: Exception) { System.currentTimeMillis() }
        val today = try { parser.parse(dayKey())?.time ?: System.currentTimeMillis() } catch (_: Exception) { System.currentTimeMillis() }
        val days = max(0L, (today - start) / 86400000L)
        return ((days / 7L) + 1L).toInt().coerceIn(1, runningPlanWeekCount())
    }

    private fun runningPlanWeekCount(): Int = runningPlan.maxOfOrNull { it.week }?.coerceAtLeast(1) ?: 1

    private fun todayRunningWorkout(): RunningWorkout? {
        if (isRaceCycleCompleted()) return null
        runningPlan.firstOrNull { workout ->
            !isRunWorkoutCompleted(workout) && scheduledDayFor(workout) == dayKey()
        }?.let { return it }
        if (hasFiveKmCycle()) {
            return Mo2FiveKmPlan.nextWorkout(runningPlan, dayKey(), completedRunWorkoutIds())
        }
        val workouts = currentRunningWeekWorkouts()
        return workouts
            .filterNot { isRunWorkoutCompleted(it) }
            .sortedBy { scheduledDayFor(it) }
            .firstOrNull { scheduledDayFor(it) >= dayKey() }
            ?: workouts.firstOrNull { !isRunWorkoutCompleted(it) }
            ?: workouts.firstOrNull()
    }

    private fun scheduledDayFor(workout: RunningWorkout): String {
        val override = safeObject("running_schedule_overrides").optString(workout.id)
        if (isValidDayKey(override)) return override
        if (isValidDayKey(workout.scheduledDate)) {
            val shift = prefs.getInt("running_goal_schedule_shift_days", 0)
            return if (shift == 0) workout.scheduledDate else addDays(workout.scheduledDate, shift)
        }
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        parser.isLenient = false
        val start = try {
            parser.parse(prefs.getString("running_plan_start_day", dayKey()).orEmpty()) ?: Date()
        } catch (_: Exception) {
            Date()
        }
        val calendar = Calendar.getInstance()
        calendar.time = start
        while (calendar.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        calendar.add(Calendar.WEEK_OF_YEAR, workout.week - 1)
        calendar.add(Calendar.DAY_OF_YEAR, workout.dayIndex - 1)
        return parser.format(calendar.time)
    }

    private fun scheduledDateForWeekAndDay(week: Int, dayIndex: Int): String {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        parser.isLenient = false
        val start = try {
            parser.parse(prefs.getString("running_plan_start_day", dayKey()).orEmpty()) ?: Date()
        } catch (_: Exception) {
            Date()
        }
        val calendar = Calendar.getInstance()
        calendar.time = start
        while (calendar.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        calendar.add(Calendar.WEEK_OF_YEAR, week.coerceAtLeast(1) - 1)
        calendar.add(Calendar.DAY_OF_YEAR, dayIndex.coerceIn(1, 7) - 1)
        return parser.format(calendar.time)
    }

    private fun hasFiveKmCycle(): Boolean {
        return runningPlan.any { workout -> workout.cycleId == Mo2FiveKmPlan.CycleId }
    }

    private fun hasRaceCycle(): Boolean = hasFiveKmCycle() || runningPlan.any { it.isRace }

    private fun isRaceCycleCompleted(): Boolean {
        return hasRaceCycle() && (goalDaysUntilRace()?.let { it < 0L } ?: false)
    }

    private fun completedRunWorkoutIds(): Set<String> {
        val result = mutableSetOf<String>()
        val logs = runLogs()
        for (index in 0 until logs.length()) {
            logs.getJSONObject(index).optString("run_workout_id")
                .takeIf { it.isNotBlank() }
                ?.let(result::add)
        }
        return result
    }

    private fun isValidDayKey(value: String): Boolean {
        if (!Regex("\\d{4}-\\d{2}-\\d{2}").matches(value)) return false
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        parser.isLenient = false
        return try {
            parser.parse(value) != null
        } catch (_: Exception) {
            false
        }
    }

    private fun formatDayForDisplay(value: String): String {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        parser.isLenient = false
        return try {
            val parsed = parser.parse(value) ?: return value
            SimpleDateFormat("dd/MM", Locale("pt", "BR")).format(parsed)
        } catch (_: Exception) {
            value
        }
    }

    private fun runningWorkoutById(id: String): RunningWorkout? = runningPlan.firstOrNull { it.id == id }

    private fun isRunWorkoutCompleted(workout: RunningWorkout): Boolean {
        val logs = runLogs()
        for (i in 0 until logs.length()) {
            val item = logs.getJSONObject(i)
            if (item.optString("run_workout_id") == workout.id) return true
        }
        return false
    }

    private fun totalRunDistance(workout: RunningWorkout): Double = workout.stages.sumOf { it.distanceKm }

    private fun estimatedWorkoutSeconds(workout: RunningWorkout): Long {
        return workout.stages.sumOf { stage ->
            if (stage.speedKmh <= 0.0) 0L else ((stage.distanceKm / stage.speedKmh) * 3600.0).roundToInt().toLong()
        }
    }

    private fun stageCue(stage: RunningStage?): String {
        if (stage == null) return "-"
        return stage.title + " - " + formatKm(stage.distanceKm) + " a " +
            formatSpeed(stage.speedKmh) + " - " + formatPaceForSpeed(stage.speedKmh)
    }

    private fun speakableStageCue(stage: RunningStage): String {
        return stage.title + ", " + speakableDistance(stage.distanceKm) + ", a " + speakableSpeed(stage.speedKmh)
    }

    private fun speakableDistance(distanceKm: Double): String {
        return if (distanceKm < 1.0) {
            (distanceKm * 1000.0).roundToInt().toString() + " metros"
        } else {
            String.format(Locale("pt", "BR"), "%.2f quilometros", distanceKm)
        }
    }

    private fun speakableSpeed(speedKmh: Double): String {
        return String.format(Locale("pt", "BR"), "%.1f quilometros por hora", speedKmh)
    }

    private fun speakableDuration(totalSeconds: Long): String {
        val safeSeconds = totalSeconds.coerceAtLeast(0L)
        val hours = safeSeconds / 3600L
        val minutes = (safeSeconds % 3600L) / 60L
        val seconds = safeSeconds % 60L
        val parts = mutableListOf<String>()
        if (hours > 0L) parts.add(hours.toString() + if (hours == 1L) " hora" else " horas")
        if (minutes > 0L) parts.add(minutes.toString() + if (minutes == 1L) " minuto" else " minutos")
        if (seconds > 0L || parts.isEmpty()) parts.add(seconds.toString() + if (seconds == 1L) " segundo" else " segundos")
        return parts.joinToString(" e ")
    }

    private fun formatKm(value: Double): String = String.format(Locale("pt", "BR"), "%.2f km", value)

    private fun formatSpeed(value: Double): String = String.format(Locale("pt", "BR"), "%.1f km/h", value)

    private fun formatPaceForSpeed(speed: Double): String {
        if (speed <= 0.0) return "-/km"
        return formatPaceSeconds((3600.0 / speed).roundToInt().toLong())
    }

    private fun formatPaceSeconds(secondsPerKm: Long): String {
        if (secondsPerKm <= 0L) return "-/km"
        val minutes = secondsPerKm / 60L
        val seconds = secondsPerKm % 60L
        return minutes.toString() + ":" + seconds.toString().padStart(2, '0') + "/km"
    }

    private fun roundKm(value: Double): Double = (value * 100.0).roundToInt().toDouble() / 100.0

    private fun roundSpeed(value: Double): Double = (value * 10.0).roundToInt().toDouble() / 10.0

    private fun currentPlan(): WorkoutPlan {
        val base = plans[selectedPlanIndex.coerceIn(plans.indices)]
        return Mo2FiveKmPlan.effectiveStrengthPlan(base, dayKey(), readinessStatus())
    }

    private fun isCurrentStrengthVariantActive(): Boolean {
        val effective = currentPlan()
        val base = plans.firstOrNull { it.id == effective.id } ?: return false
        return effective.exercises.map { normalized(it.name) } !=
            base.exercises.map { normalized(it.name) }
    }

    private fun persistedExerciseIndex(effectivePlan: WorkoutPlan, effectiveIndex: Int): Int {
        val safeIndex = effectiveIndex.coerceIn(effectivePlan.exercises.indices)
        val exerciseName = effectivePlan.exercises[safeIndex].name
        val exerciseId = effectivePlan.exercises[safeIndex].catalogExerciseId
        val basePlan = plans.firstOrNull { it.id == effectivePlan.id } ?: return safeIndex
        return basePlan.exercises.indexOfFirst { exercise ->
            (exerciseId != null && exercise.catalogExerciseId == exerciseId) ||
                normalized(exercise.name) == normalized(exerciseName)
        }.takeIf { it >= 0 } ?: safeIndex
    }

    private fun currentExercise() = currentPlan().exercises[selectedExerciseIndex.coerceIn(currentPlan().exercises.indices)]

    private fun buildWorkoutPlans(): List<WorkoutPlan> = customWorkoutPlans() ?: defaultWorkoutPlans()

    private fun resolveWorkoutPlanCatalogLinks(source: List<WorkoutPlan>): List<WorkoutPlan> {
        val identities = catalog.map { Mo2CatalogExerciseIdentity(it.id, it.name) }
        return source.map { plan ->
            plan.copy(exercises = plan.exercises.map { exercise ->
                val linkedIdentity = Mo2ExercisePlanLinker.resolve(
                    exercise.catalogExerciseId,
                    exercise.name,
                    identities,
                )
                val matched = linkedIdentity
                    ?.let { identity -> catalog.firstOrNull { candidate -> candidate.id == identity.id } }
                    ?: catalogMatchForWorkoutExercise(exercise.name)
                if (matched == null) exercise else exercise.copy(
                    name = matched.name,
                    catalogExerciseId = matched.id,
                )
            })
        }
    }

    private fun importBackupFile(uri: Uri) {
        val raw = try {
            val length = contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
            if (length != null && length > MAX_BACKUP_FILE_BYTES) {
                Toast.makeText(this, "O arquivo excede o limite de 8 MB.", Toast.LENGTH_LONG).show()
                return
            }
            contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().also { bytes ->
                    if (bytes.size.toLong() > MAX_BACKUP_FILE_BYTES) {
                        throw IllegalArgumentException("O arquivo excede o limite de 8 MB.")
                    }
                }.toString(Charsets.UTF_8)
            } ?: throw IllegalArgumentException("Nao foi possivel ler o arquivo selecionado.")
        } catch (error: Exception) {
            Toast.makeText(this, error.message ?: "Nao foi possivel ler o arquivo.", Toast.LENGTH_LONG).show()
            return
        }
        if (raw.isBlank()) {
            Toast.makeText(this, "O arquivo selecionado esta vazio.", Toast.LENGTH_LONG).show()
            return
        }
        importBackupJson(raw)
    }

    private fun goalRaceDay(): String {
        return prefs.getString("running_plan_race_day", Mo2FiveKmPlan.RaceDay)
            ?.takeIf(::isValidDayKey)
            ?: Mo2FiveKmPlan.RaceDay
    }

    private fun goalStartDay(): String {
        return prefs.getString("running_plan_start_day", Mo2FiveKmPlan.StartDay)
            ?.takeIf(::isValidDayKey)
            ?: Mo2FiveKmPlan.StartDay
    }

    private fun goalTargetDistanceKm(): Double {
        return (prefs.getString("running_plan_target_distance_km", Mo2FiveKmPlan.TargetDistanceKm.toString())
            ?.replace(',', '.')
            ?.toDoubleOrNull()
            ?: Mo2FiveKmPlan.TargetDistanceKm).coerceIn(1.0, 100.0)
    }

    private fun goalTargetSeconds(): Long {
        return prefs.getLong("running_goal_5k_seconds", Mo2FiveKmPlan.TargetSeconds)
            .coerceIn(900L, 21600L)
    }

    private fun goalTitle(): String {
        return prefs.getString("running_goal_title", "Prova principal")?.ifBlank { "Prova principal" }
            ?: "Prova principal"
    }

    private fun goalDistanceLabel(): String = Mo2RaceForecastRules.distanceLabel(goalTargetDistanceKm())

    private fun goalRaceLongLabel(): String {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val output = SimpleDateFormat("dd MMM yyyy", Locale("pt", "BR"))
        return runCatching { output.format(parser.parse(goalRaceDay()) ?: Date()).uppercase(Locale("pt", "BR")) }
            .getOrDefault(goalRaceDay())
    }

    private fun goalRaceShortLabel(): String {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val output = SimpleDateFormat("dd MMM", Locale("pt", "BR"))
        return runCatching { output.format(parser.parse(goalRaceDay()) ?: Date()).uppercase(Locale("pt", "BR")) }
            .getOrDefault(goalRaceDay())
    }

    private fun weekdayNameForDay(value: String): String {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val output = SimpleDateFormat("EEEE", Locale("pt", "BR"))
        return runCatching { output.format(parser.parse(value) ?: Date()).uppercase(Locale("pt", "BR")) }
            .getOrDefault("PROVA")
    }

    private fun goalDaysUntilRace(): Long? = signedDaysBetween(dayKey(), goalRaceDay())

    private fun signedDaysBetween(from: String, to: String): Long? {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        parser.isLenient = false
        return runCatching {
            val start = parser.parse(from)?.time ?: return@runCatching null
            val end = parser.parse(to)?.time ?: return@runCatching null
            (end - start) / 86400000L
        }.getOrNull()
    }

    private fun addDays(day: String, amount: Int): String {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        parser.isLenient = false
        val calendar = Calendar.getInstance()
        calendar.time = runCatching { parser.parse(day) ?: Date() }.getOrDefault(Date())
        calendar.add(Calendar.DAY_OF_YEAR, amount)
        return parser.format(calendar.time)
    }

    private fun migrateWorkoutPlanCatalogLinks() {
        val stored = customWorkoutPlans()
        val source = stored ?: defaultWorkoutPlans()
        val linked = resolveWorkoutPlanCatalogLinks(source)
        migrateExerciseAvailableWeightKeys(source, linked)
        if (stored == null || linked != stored) saveWorkoutPlans(linked)
    }

    private fun migrateExerciseAvailableWeightKeys(
        source: List<WorkoutPlan>,
        linked: List<WorkoutPlan>,
    ) {
        val weights = safeObject("exercise_available_weights")
        var changed = false
        source.zip(linked).forEach { (oldPlan, linkedPlan) ->
            oldPlan.exercises.zip(linkedPlan.exercises).forEach exerciseLoop@ { (oldExercise, linkedExercise) ->
                val id = linkedExercise.catalogExerciseId ?: return@exerciseLoop
                val oldKey = normalized(oldExercise.name)
                val newKey = "catalog:$id"
                if (!weights.has(newKey) && weights.has(oldKey)) {
                    weights.optJSONArray(oldKey)?.let { values -> weights.put(newKey, values) }
                    changed = true
                }
            }
        }
        if (changed) prefs.edit().putString("exercise_available_weights", weights.toString()).apply()
    }

    private fun defaultWorkoutPlans(): List<WorkoutPlan> = Mo2FiveKmPlan.strengthPlans()

    private fun todayPlanIndex(): Int {
        val day = SimpleDateFormat("u", Locale.US).format(Date()).toIntOrNull() ?: 1
        val exact = plans.indices.firstOrNull { index -> workoutPlanDayIndex(plans[index], index) == day }
        if (exact != null) return exact
        return plans.indices.minByOrNull { index ->
            val scheduled = workoutPlanDayIndex(plans[index], index)
            (scheduled - day + 7) % 7
        } ?: 0
    }

    private fun estimatedRunTime(distanceRaw: String, speedRaw: String): String {
        val distance = distanceRaw.replace(',', '.').toDoubleOrNull() ?: return "-"
        val speed = speedRaw.replace(',', '.').toDoubleOrNull() ?: return "-"
        if (distance <= 0.0 || speed <= 0.0) return "-"
        return ((distance / speed) * 60.0).roundToInt().toString() + " min"
    }

    private fun switchTab(tab: String) {
        currentTab = tab
        prefs.edit().putString("current_tab", tab).apply()
        render()
    }

    private fun currentSectionTitle(): String {
        if (currentTab == "home") return "Essa Semana"
        return navItems.firstOrNull { it.id == currentTab }?.title ?: "Inicio"
    }

    private fun currentSectionSubtitle(): String {
        return when (currentTab) {
            "home" -> ""
            "workout" -> "Registro guiado com timer, midia de execucao, edicao e desfazer serie."
            "running" -> "Seu proximo treino, progresso e meta para os " + goalDistanceLabel() + "."
            "more" -> ""
            "plan_editor" -> "Edite seu plano pessoal de musculacao e corrida direto no celular."
            "exercises" -> "Catalogo completo com busca, midia por link, favoritos e alternativas."
            "history" -> "Calendario, recordes, graficos e edicao completa dos registros locais."
            "stats" -> "Indicadores de volume, frequencia e melhores cargas."
            "goals" -> "Metas semanais para manter treino e corrida em movimento."
            "coach" -> "Leitura simples do seu momento para ajustar a proxima sessao."
            "profile" -> "Configuracoes locais, exportacao e versao instalada."
            else -> "Resumo rapido para abrir o treino certo no menor numero de toques."
        }
    }

    private fun startRestTimerForCurrentExercise() {
        val exercise = currentExercise()
        startRestTimer(restSecondsFor(exercise.name), exercise.name)
    }

    private fun startRestTimer(seconds: Int, exercise: String) {
        if (seconds <= 0) return
        stopRestCompletionAlert()
        prefs.edit()
            .putLong("rest_timer_end_at", System.currentTimeMillis() + seconds * 1000L)
            .putInt("rest_timer_duration_secs", seconds)
            .putString("rest_timer_exercise", exercise)
            .putBoolean("rest_timer_notified", false)
            .apply()
        Toast.makeText(this, "Descanso iniciado: " + formatDuration(seconds.toLong()), Toast.LENGTH_SHORT).show()
        if (currentTab == "workout") renderWorkoutInPlace() else render()
    }

    private fun adjustRestTime(seconds: Int) {
        val now = System.currentTimeMillis()
        val currentEnd = prefs.getLong("rest_timer_end_at", 0L)
        if (currentEnd <= now && seconds < 0) {
            Toast.makeText(this, "O descanso ja esta pronto.", Toast.LENGTH_SHORT).show()
            return
        }
        val currentRemaining = if (currentEnd > now) restTimerRemainingSeconds() else 0L
        val adjustedRemaining = (currentRemaining + seconds).coerceAtLeast(0L)
        val currentDuration = prefs.getInt("rest_timer_duration_secs", currentRemaining.toInt())
        val adjustedDuration = if (currentEnd > now) {
            (currentDuration + seconds).coerceAtLeast(0)
        } else {
            adjustedRemaining.toInt()
        }
        prefs.edit()
            .putLong("rest_timer_end_at", now + adjustedRemaining * 1000L)
            .putInt("rest_timer_duration_secs", adjustedDuration)
            .putString("rest_timer_exercise", prefs.getString("rest_timer_exercise", currentExercise().name) ?: currentExercise().name)
            .putBoolean("rest_timer_notified", false)
            .apply()
        if (adjustedRemaining <= 0L) notifyRestTimerFinishedIfNeeded()
        Toast.makeText(this, if (seconds > 0) "+30s no descanso." else "-30s no descanso.", Toast.LENGTH_SHORT).show()
        if (currentTab == "workout") renderWorkoutInPlace() else render()
    }

    private fun clearRestTimer() {
        prefs.edit()
            .remove("rest_timer_end_at")
            .remove("rest_timer_duration_secs")
            .remove("rest_timer_exercise")
            .remove("rest_timer_notified")
            .apply()
        stopRestCompletionAlert()
        Toast.makeText(this, "Descanso parado.", Toast.LENGTH_SHORT).show()
        if (currentTab == "workout") renderWorkoutInPlace() else render()
    }

    private fun notifyRestTimerFinishedIfNeeded() {
        val endAt = prefs.getLong("rest_timer_end_at", 0L)
        if (endAt <= 0L || System.currentTimeMillis() < endAt) return
        if (prefs.getBoolean("rest_timer_notified", false)) return
        prefs.edit().putBoolean("rest_timer_notified", true).apply()
        playRestCompletionAlert()
    }

    private fun playRestCompletionAlert() {
        stopRestCompletionAlert()
        requestCueAudioFocus()
        if (voiceCoachReady) {
            val utteranceId = "mo2log_rest_" + System.currentTimeMillis()
            activeRestUtteranceId = utteranceId
            duckedUtteranceIds.add(utteranceId)
            val result = voiceCoach?.speak(
                "Descanso finalizado. Inicie a proxima serie.",
                TextToSpeech.QUEUE_FLUSH,
                null,
                utteranceId,
            )
            if (result == TextToSpeech.SUCCESS) {
                restTimerHandler.postDelayed({
                    if (activeRestUtteranceId == utteranceId) {
                        finishDuckedUtterance(utteranceId)
                    }
                }, 7000L)
                return
            }
            finishDuckedUtterance(utteranceId)
        }
        playRestFallbackTone()
    }

    private fun requestCueAudioFocus() {
        if (cueAudioFocusRequest != null) return
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .setAcceptsDelayedFocusGain(false)
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener(cueAudioFocusListener, restTimerHandler)
            .build()
        cueAudioFocusRequest = request
        audioManager.requestAudioFocus(request)
    }

    private fun releaseCueAudioFocus() {
        cueAudioFocusRequest?.let { request -> audioManager.abandonAudioFocusRequest(request) }
        cueAudioFocusRequest = null
    }

    private fun finishDuckedUtterance(utteranceId: String) {
        duckedUtteranceIds.remove(utteranceId)
        if (activeRestUtteranceId == utteranceId) activeRestUtteranceId = null
        if (duckedUtteranceIds.isEmpty() && restToneGenerator == null) releaseCueAudioFocus()
    }

    private fun stopRestCompletionAlert() {
        if (activeRestUtteranceId != null) voiceCoach?.stop()
        activeRestUtteranceId?.let(duckedUtteranceIds::remove)
        activeRestUtteranceId = null
        restToneGenerator?.stopTone()
        restToneGenerator?.release()
        restToneGenerator = null
        if (duckedUtteranceIds.isEmpty()) releaseCueAudioFocus()
    }

    private fun playRestFallbackTone() {
        try {
            requestCueAudioFocus()
            restToneGenerator?.release()
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
            restToneGenerator = tone
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
            restTimerHandler.postDelayed({
                tone.startTone(ToneGenerator.TONE_PROP_ACK, 520)
                restTimerHandler.postDelayed({
                    if (restToneGenerator === tone) {
                        tone.release()
                        restToneGenerator = null
                        if (duckedUtteranceIds.isEmpty()) releaseCueAudioFocus()
                    }
                }, 560L)
            }, 300L)
        } catch (_: Exception) {
            if (duckedUtteranceIds.isEmpty()) releaseCueAudioFocus()
            Toast.makeText(this, "Descanso finalizado.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun restTimerRemainingSeconds(): Long {
        val endAt = prefs.getLong("rest_timer_end_at", 0L)
        if (endAt <= 0L) return 0L
        return max(0L, ((endAt - System.currentTimeMillis()) + 999L) / 1000L)
    }

    private fun restTimerDisplay(): String {
        val remaining = restTimerRemainingSeconds()
        return if (remaining <= 0L) "Pronto" else formatDuration(remaining)
    }

    private fun restTimerSubtitle(): String {
        val exercise = prefs.getString("rest_timer_exercise", currentExercise().name) ?: currentExercise().name
        val duration = prefs.getInt("rest_timer_duration_secs", restSecondsFor(currentExercise().name))
        return if (restTimerRemainingSeconds() > 0L) {
            "Descanso de " + formatDuration(duration.toLong()) + " para " + exercise + "."
        } else {
            "Ao salvar uma serie, o descanso do exercicio atual inicia automaticamente."
        }
    }

    private fun restSecondsFor(exerciseName: String): Int {
        val exercise = currentPlan().exercises.firstOrNull { it.name == exerciseName } ?: currentExercise()
        return restSecondsForPlanExercise(exercise)
    }

    private fun restSecondsForPlanExercise(exercise: ExercisePlan): Int {
        val rest = exercise.rest
        val value = Regex("(\\d+)").find(rest)?.value?.toIntOrNull() ?: return 90
        return if (rest.lowercase(Locale.US).contains("min")) value * 60 else value
    }

    private fun formatDuration(seconds: Long): String {
        val mins = seconds / 60L
        val secs = seconds % 60L
        return mins.toString().padStart(2, '0') + ":" + secs.toString().padStart(2, '0')
    }

    private fun mediaCacheDir(): File = File(cacheDir, "exercise_media")

    private fun mediaCacheFileCount(): Int {
        return mediaCacheDir().listFiles()?.count { it.isFile && it.length() > 0L } ?: 0
    }

    private fun mediaCacheSizeLabel(): String {
        val bytes = mediaCacheDir().listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
        return if (bytes < 1024L * 1024L) {
            (bytes / 1024L).coerceAtLeast(0L).toString() + " KB"
        } else {
            String.format(Locale("pt", "BR"), "%.1f MB", bytes.toDouble() / (1024.0 * 1024.0))
        }
    }

    private fun prefetchCurrentWorkoutMedia() {
        val exercises = currentPlan().exercises
        Toast.makeText(this, "Preparando midias do treino em segundo plano.", Toast.LENGTH_SHORT).show()
        Thread {
            var downloaded = 0
            var available = 0
            exercises.forEach { exercise ->
                val match = catalogMatchForWorkoutExercise(exercise) ?: return@forEach
                match.links.forEach { link ->
                    val file = File(mediaCacheDir(), Integer.toHexString(link.hashCode()) + ".img")
                    if (file.exists() && file.length() > 0L) {
                        available += 1
                    } else if (downloadMediaFrame(link, file)) {
                        downloaded += 1
                        available += 1
                    }
                }
            }
            runOnUiThread {
                Toast.makeText(
                    this,
                    available.toString() + " midias prontas" + if (downloaded > 0) " (" + downloaded + " novas)." else ".",
                    Toast.LENGTH_LONG,
                ).show()
                if (currentTab == "exercises") render()
            }
        }.start()
    }

    private fun downloadMediaFrame(link: String, file: File): Boolean {
        return try {
            mediaCacheDir().mkdirs()
            val connection = URL(link).openConnection()
            connection.connectTimeout = 7000
            connection.readTimeout = 9000
            val bytes = connection.getInputStream().use { input -> input.readBytes() }
            if (bytes.isEmpty()) return false
            file.writeBytes(bytes)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun clearMediaCache() {
        mediaCacheDir().listFiles()?.forEach { file ->
            if (file.isFile) file.delete()
        }
        Toast.makeText(this, "Cache de imagens limpo.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun statusChip(text: String): TextView {
        return Mo2Components.badge(this, text, true)
    }

    private fun workoutIconButton(
        icon: Mo2ActionIcon,
        tint: Int,
        backgroundColor: Int,
        description: String,
    ): FrameLayout {
        val button = FrameLayout(this)
        button.background = rounded(backgroundColor, dp(Mo2Radius.Pill), border)
        button.foreground = Mo2Drawables.rippleForeground(
            this,
            Mo2Colors.Ripple,
            Mo2Radius.Pill,
        )
        button.isClickable = true
        button.isFocusable = true
        button.contentDescription = description
        button.minimumWidth = dp(48)
        button.minimumHeight = dp(48)
        val iconView = Mo2ActionIconView(this, icon, tint)
        val iconParams = FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER)
        button.addView(iconView, iconParams)
        return button
    }

    private fun compactMetric(title: String, value: String): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm))
        box.background = rounded(surface2, dp(Mo2Radius.Md), border)
        box.addView(label(title, muted, 12f, false))
        box.addView(label(value, white, 16f, true))
        return box
    }

    private fun spacedRow(row: LinearLayout): View {
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        params.setMargins(0, dp(12), 0, 0)
        row.layoutParams = params
        for (index in 0 until row.childCount) {
            val child = row.getChildAt(index)
            val childParams = child.layoutParams as LinearLayout.LayoutParams
            childParams.setMargins(if (index == 0) 0 else dp(8), 0, 0, 0)
            child.layoutParams = childParams
        }
        return row
    }

    private fun metricGrid(metrics: List<Pair<String, String>>): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        metrics.chunked(2).forEach { rowItems ->
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            rowItems.forEach { item ->
                val card = card(surface2)
                card.orientation = LinearLayout.VERTICAL
                card.addView(label(item.first.uppercase(Locale("pt", "BR")), muted, 12f, true))
                card.addView(label(item.second, white, 20f, true))
                row.addView(card, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            }
            box.addView(row)
        }
        return box
    }

    private fun progressLine(title: String, value: Int, target: Int): TextView {
        val percent = if (target <= 0) 0 else ((value.toDouble() / target.toDouble()) * 100.0).roundToInt()
        return label(title + ": " + value + "/" + target + " (" + percent + "%)", white, 15f, true)
    }

    private fun heroCard(kicker: String, title: String, subtitle: String): View {
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label(kicker.uppercase(Locale("pt", "BR")), green, 13f, true))
        box.addView(label(title, white, 30f, true))
        box.addView(label(subtitle, muted, 15f, false))
        return box
    }

    private fun input(hint: String, defaultValue: String): EditText {
        val input = EditText(this)
        input.hint = hint
        input.setText(defaultValue)
        input.setSingleLine(true)
        input.setTextColor(white)
        input.setHintTextColor(android.graphics.Color.TRANSPARENT)
        input.textSize = accessibleTextSize(16f)
        input.setPadding(dp(16), dp(18), dp(16), 0)
        input.background = Mo2FieldBackground(this, hint)
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(64))
        params.setMargins(0, dp(8), 0, 0)
        input.layoutParams = params
        return input
    }

    private fun textArea(hint: String, defaultValue: String): EditText {
        val input = EditText(this)
        input.hint = hint
        input.setText(defaultValue)
        input.setSingleLine(false)
        input.minLines = 4
        input.maxLines = 8
        input.gravity = Gravity.TOP
        input.setTextColor(white)
        input.setHintTextColor(android.graphics.Color.TRANSPARENT)
        input.textSize = accessibleTextSize(14f)
        input.setPadding(dp(16), dp(30), dp(16), dp(12))
        input.background = Mo2FieldBackground(this, hint)
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(160))
        params.setMargins(0, dp(8), 0, 0)
        input.layoutParams = params
        return input
    }

    private fun EditText.textValue() = text?.toString().orEmpty()

    private fun sectionTitle(text: String): TextView {
        return Mo2Components.sectionHeader(this, text)
    }

    private fun label(text: String, color: Int, size: Float, bold: Boolean): TextView {
        return Mo2Components.label(this, text, color, accessibleTextSize(size), bold)
    }

    private fun accessibleTextSize(size: Float): Float {
        if (!prefs.getBoolean("accessibility_large_text", false)) return size
        return (size * 1.12f).coerceAtMost(size + 4f)
    }

    private fun pill(text: String, active: Boolean, width: Int, height: Int): TextView {
        val view = label(text, if (active) onGreen else white, 14f, true)
        view.gravity = Gravity.CENTER
        view.setPadding(dp(12), 0, dp(12), 0)
        view.background = rounded(if (active) green else surface2, dp(Mo2Radius.Pill), if (active) green else border)
        val params = LinearLayout.LayoutParams(dp(width), dp(height.coerceAtLeast(48)))
        params.setMargins(0, 0, dp(10), dp(10))
        view.layoutParams = params
        return view
    }

    private fun actionButton(text: String, color: Int, textColor: Int): Button {
        return Mo2Components.actionButton(this, text, color, textColor)
    }

    private fun buttonParams(button: Button): View {
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56))
        params.setMargins(0, dp(10), 0, 0)
        button.layoutParams = params
        return button
    }

    private fun card(color: Int = surface2): LinearLayout {
        return Mo2Components.card(this, color)
    }

    private fun rounded(color: Int, radius: Int, stroke: Int? = null): GradientDrawable {
        return Mo2Drawables.roundedPx(this, color, radius, stroke)
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(window.decorView.windowToken, 0)
    }

    private fun dayKey() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    private fun weekKey() = SimpleDateFormat("yyyy-ww", Locale.US).format(Date())
    private fun timeKey() = SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date())
    private fun timestamp() = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()
}
