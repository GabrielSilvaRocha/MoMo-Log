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
import android.net.ConnectivityManager
import android.net.Network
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
import android.widget.CompoundButton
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
import br.com.mo2log.mobile.ui.Mo2Fonts
import android.view.ViewGroup
import android.graphics.drawable.InsetDrawable
import android.widget.Toast
import br.com.mo2log.mobile.bluetooth.BluetoothCallbackDispatcher
import br.com.mo2log.mobile.bluetooth.BluetoothPermissionController
import br.com.mo2log.mobile.bluetooth.EarbudBatteryDisplay
import br.com.mo2log.mobile.bluetooth.SportX20BatteryState
import br.com.mo2log.mobile.bluetooth.SportX20Monitor
import br.com.mo2log.mobile.bluetooth.SportX20StateListener
import br.com.mo2log.mobile.bluetooth.shouldShowSoundcoreDiagnostics
import br.com.mo2log.mobile.cloud.Mo2CloudHost
import br.com.mo2log.mobile.cloud.Mo2CloudLocal
import br.com.mo2log.mobile.cloud.Mo2CloudPrefs
import br.com.mo2log.mobile.cloud.Mo2CloudProblem
import br.com.mo2log.mobile.cloud.Mo2CloudRules
import br.com.mo2log.mobile.cloud.Mo2CloudSnapshot
import br.com.mo2log.mobile.cloud.Mo2CloudStatus
import br.com.mo2log.mobile.cloud.Mo2CloudSync
import br.com.mo2log.mobile.cloud.Mo2DriveClient
import br.com.mo2log.mobile.cloud.Mo2EmulatorCloud
import br.com.mo2log.mobile.cloud.Mo2GoogleAccount
import br.com.mo2log.mobile.cloud.Mo2TokenResult
import br.com.mo2log.mobile.ui.Mo2ActionIcon
import br.com.mo2log.mobile.ui.Mo2ApproximateBadgeView
import br.com.mo2log.mobile.ui.Mo2ActionIconView
import br.com.mo2log.mobile.sync.Mo2HealthAccess
import br.com.mo2log.mobile.sync.Mo2HealthConnect
import br.com.mo2log.mobile.sync.Mo2HealthPrivacyActivity
import br.com.mo2log.mobile.ui.Mo2Colors
import br.com.mo2log.mobile.ui.Mo2Components
import br.com.mo2log.mobile.ui.Mo2DragHandleView
import br.com.mo2log.mobile.ui.Mo2Drawables
import br.com.mo2log.mobile.ui.Mo2EarbudBatteryView
import br.com.mo2log.mobile.ui.Mo2ExerciseThumbnailView
import br.com.mo2log.mobile.ui.Mo2AvatarView
import br.com.mo2log.mobile.ui.Mo2FieldBackground
import br.com.mo2log.mobile.ui.Mo2CalendarDayView
import br.com.mo2log.mobile.ui.Mo2HistoryChartView
import br.com.mo2log.mobile.ui.Mo2Palettes
import br.com.mo2log.mobile.ui.Mo2ProgressRingView
import br.com.mo2log.mobile.ui.Mo2ThemePreviewView
import br.com.mo2log.mobile.ui.Mo2WaveProgressView
import br.com.mo2log.mobile.ui.Mo2HistoryPoint
import br.com.mo2log.mobile.ui.Mo2NavIcon
import br.com.mo2log.mobile.ui.Mo2NavIconView
import br.com.mo2log.mobile.ui.Mo2Radius
import br.com.mo2log.mobile.ui.Mo2EffortPicker
import br.com.mo2log.mobile.ui.Mo2MonthPickerView
import br.com.mo2log.mobile.ui.Mo2Sheet
import br.com.mo2log.mobile.ui.Mo2Spacing
import br.com.mo2log.mobile.ui.Mo2StageStripView
import br.com.mo2log.mobile.ui.Mo2StepperField
import br.com.mo2log.mobile.ui.Mo2Tone
import br.com.mo2log.mobile.ui.Mo2SwipeToDeleteLayout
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

private const val EARBUD_FADE_DP = 100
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
    val targets: List<String>,
    val description: String,
    val technicalCare: String,
    val source: String,
    val sourceId: String,
    val status: String,
    val review: String,
    val links: List<String>,
    val mediaNote: String = "",
    val aliases: List<String> = emptyList(),
    val mergedIds: List<String> = emptyList(),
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

        status.text = "Carregando mídia de execução..."
        status.setTextColor(Mo2Colors.TextSecondary)
        status.textSize = 13f
        status.gravity = Gravity.CENTER
        addView(status, LayoutParams(LayoutParams.MATCH_PARENT, 34))

        if (links.isEmpty()) {
            status.text = "Mídia indisponível para este exercício"
        } else if (links.size == 1 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            loadSingleMedia(links.first())
        } else {
            loadFrames()
        }
    }

    @TargetApi(Build.VERSION_CODES.P)
    private fun loadSingleMedia(link: String) {
        Thread {
            val bundled = link.startsWith(BundledMediaPrefix)
            val cachedFile = if (bundled) null else mediaFileWithCache(link)
            val drawable = try {
                if (bundled) {
                    ImageDecoder.decodeDrawable(
                        ImageDecoder.createSource(context.assets, link.removePrefix(BundledMediaPrefix)),
                    )
                } else {
                    cachedFile?.let { (file, _) -> ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) }
                }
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
                        cachedCount > 0 -> "Fonte: link personalizado + cache"
                        else -> "Fonte: link personalizado"
                    }
                    if (!showSourceLabel) status.visibility = GONE
                } else {
                    status.visibility = VISIBLE
                    status.text = "Não foi possível carregar a mídia agora"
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
        const val HISTORY_PAGE_SIZE = 10
        const val BACKUP_FILE_REQUEST_CODE = 2401
        const val GOOGLE_ACCOUNT_REQUEST_CODE = 2402
        const val GOOGLE_CONSENT_REQUEST_CODE = 2403
        const val HEALTH_REQUEST_CODE = 2404
        const val NOTIFICATION_REQUEST_CODE = 2405
        const val MAX_IGNORED_RUNS = 100
        const val CLOUD_SAVE_DELAY_MS = 20_000L
        const val CLOUD_SAVE_AFTER_WORKOUT_MS = 2_000L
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
        get() {
            // Lido dezenas de vezes por tela: so remonta quando o plano salvo ou o catalogo mudam.
            val key = Pair(prefs.getString("custom_workout_plans", null), catalog)
            plansCache?.let { (cachedKey, cached) ->
                if (cachedKey.second === key.second && cachedKey.first == key.first) return cached
            }
            return resolveWorkoutPlanCatalogLinks(buildWorkoutPlans()).also { plansCache = Pair(key, it) }
        }
    private var plansCache: Pair<Pair<String?, List<CatalogExercise>>, List<WorkoutPlan>>? = null
    @Volatile
    private var catalogCache: List<CatalogExercise>? = null
    private var catalogCurrentNamesCache: Map<String, String>? = null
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
        get() {
            val key = listOf("custom_running_plan", "running_speed_offset", "running_distance_scale")
                .map { name -> prefs.getString(name, null) }
            runningPlanCache?.let { (cachedKey, cached) -> if (cachedKey == key) return cached }
            return buildRunningPlan().also { runningPlanCache = Pair(key, it) }
        }
    private var runningPlanCache: Pair<List<String?>, List<RunningWorkout>>? = null
    private val primaryNavItems = listOf(
        NavItem("home", "Início"),
        NavItem("workout", "Treino"),
        NavItem("running", "Corrida"),
        NavItem("more", "Mais"),
    )
    private val secondaryNavItems = listOf(
        NavItem("plan_editor", "Plano"),
        NavItem("exercises", "Exercícios"),
        NavItem("history", "Histórico"),
        NavItem("stats", "Evolução"),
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
    private var homeAgendaIndex: Int? = null
    private var runningCountdownText: TextView? = null
    private var runningCountdownRing: Mo2ProgressRingView? = null
    private var runningPausedHeader: View? = null
    private var runningPausedStageText: TextView? = null
    private var runningSessionTitleText: TextView? = null
    private var runningSessionHeader: View? = null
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
    private var runningStageRing: Mo2ProgressRingView? = null
    private var runningCountdownPanel: View? = null
    private var runningActiveContent: View? = null
    private var runningPauseButton: LinearLayout? = null
    private var runningPauseIcon: Mo2ActionIconView? = null
    private var pendingRunSummary: JSONObject? = null
    private val healthExecutor = Executors.newSingleThreadExecutor()
    private var healthSyncing = false

    /** Ao abrir, a busca espera o Drive responder: importar antes faria os dois lados mudarem ao mesmo tempo. */
    private var healthSyncPending = false
    private var requestedSection = ""
    private var pageScrollTarget: View? = null
    private var pageScrollView: ScrollView? = null
    private val workoutSwapExecutor = Executors.newSingleThreadExecutor()
    private var workoutSwapTask: Future<*>? = null
    private var workoutSwapRequestGeneration = 0
    private var workoutSwapLoadingDialog: AlertDialog? = null
    private var sportX20Monitor: SportX20Monitor? = null
    private var sportX20BatteryState: SportX20BatteryState? = null
    private var earbudBatteryView: Mo2EarbudBatteryView? = null
    private var earbudBatteryFade: View? = null
    private var earbudReservesPage = false
    private var pageRoot: LinearLayout? = null
    private var pageBottomPadding = 0
    private var keyboardOpen = false
    private enum class CloudGate { Open, Login, Loading, Starter, Restore }

    private var cloudGate = CloudGate.Open
    private var cloudGateMessage = ""
    private var cloudRestoreContent = ""
    private var cloudPendingAccount: String? = null
    private var cloudKeepsPreviousCopy = false
    private var cloudSection: LinearLayout? = null
    private var starterChoice = "abc"
    private var starterImport = false
    private val cloudHandler = Handler(Looper.getMainLooper())
    private val cloudExecutor = Executors.newSingleThreadExecutor()
    private val cloudState by lazy { Mo2CloudPrefs(this) }
    private val googleAccount by lazy { Mo2GoogleAccount(this) }
    private val emulatorCloud by lazy { Mo2EmulatorCloud.from(this, intent) }
    private val cloud by lazy {
        Mo2CloudSync(
            cloudState,
            emulatorCloud ?: Mo2DriveClient(),
            emulatorCloud ?: googleAccount,
            cloudHost,
            cloudExecutor,
            { action -> cloudHandler.post(action) },
        )
    }
    private var cloudConflictSheet: Mo2Sheet? = null

    /** A pessoa fechou a escolha de versao, ou esta treinando: so pergunta de novo ao reabrir ou tocar em salvar. */
    private var cloudConflictDeferred = false
    private val cloudSaveRunnable = Runnable {
        if (cloudGate == CloudGate.Open && !cloudConflictDeferred && cloudConflictSheet == null) cloud.sync()
    }
    private val cloudPreferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || Mo2CloudRules.isSynced(key)) {
            scheduleCloudSave(key == "strength_session_logs" || key == "run_logs")
        }
    }
    private val cloudNetworkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            cloudHandler.post {
                if (cloudGate == CloudGate.Open && cloud.status is Mo2CloudStatus.Problem) scheduleCloudSave(soon = true)
            }
        }
    }
    private val sportX20StateListener = SportX20StateListener { state ->
        sportX20BatteryState = state
        refreshEarbudBattery()
        if (BuildConfig.DEBUG) {
            Log.d(
                SPORT_X20_LOG_TAG,
                "Sport X20: ${state.connectionStatus} · combined=${state.combinedBatteryPercent} · " +
                    "left=${state.leftBatteryPercent} · right=${state.rightBatteryPercent} · " +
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
        migrateMergedCatalogIds()
        migrateWorkoutPlanCatalogLinks()
        ensureWorkoutHomeCards()
        restorePersistedState(intent.getStringExtra("tab"))
        requestedSection = intent.getStringExtra("section").orEmpty()
        cloudGate = when {
            !cloud.signedIn -> CloudGate.Login
            cloudState.base == null -> CloudGate.Loading
            else -> CloudGate.Open
        }
        prefs.registerOnSharedPreferenceChangeListener(cloudPreferenceListener)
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
        val typed = pageTextFields().map { field -> field.text.toString() }
        render()
        val fields = pageTextFields()
        if (fields.size == typed.size) {
            fields.forEachIndexed { index, field ->
                if (field.text.toString() != typed[index]) field.setText(typed[index])
            }
        }
        pageScrollView?.let { scroll -> scroll.post { scroll.scrollTo(0, scrollY) } }
    }

    /** Campos da pagina em ordem, para manter o que foi digitado e ainda nao foi salvo. */
    private fun pageTextFields(): List<EditText> {
        val fields = mutableListOf<EditText>()
        fun collect(view: View?) {
            if (view is EditText) fields.add(view)
            if (view is ViewGroup) for (i in 0 until view.childCount) collect(view.getChildAt(i))
        }
        collect(pageScrollView)
        return fields
    }

    /** As fotos dos exercicios sao 3:2; reservar a altura evita que os botoes pulem ao carregar. */
    private fun exerciseMediaMinHeight(): Int = (resources.displayMetrics.widthPixels - dp(Mo2Spacing.Lg * 2)) * 2 / 3

    override fun onStart() {
        super.onStart()
        applyVisualTheme()
        sportX20Monitor?.addListener(sportX20StateListener)
        sportX20Monitor?.start()
        getSystemService(ConnectivityManager::class.java)?.registerDefaultNetworkCallback(cloudNetworkCallback)
        cloudConflictDeferred = false
        healthSyncPending = true
        if (cloudConflictSheet == null && (cloudGate == CloudGate.Open || cloudGate == CloudGate.Loading)) cloud.sync()
    }

    override fun onStop() {
        getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(cloudNetworkCallback)
        cloudHandler.removeCallbacks(cloudSaveRunnable)
        if (cloud.hasPendingChanges) cloudSaveRunnable.run()
        sportX20Monitor?.removeListener(sportX20StateListener)
        sportX20Monitor?.stop()
        super.onStop()
    }

    override fun onDestroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(cloudPreferenceListener)
        cloudHandler.removeCallbacks(cloudSaveRunnable)
        cloud.close()
        cloudExecutor.shutdown()
        healthExecutor.shutdownNow()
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
        if (requestCode == HEALTH_REQUEST_CODE) onHealthPermissionResult(grantResults)
        if (requestCode == NOTIFICATION_REQUEST_CODE) {
            val waiting = prefs.getString("running_active_waiting_id", "").orEmpty()
            prefs.edit().remove("running_active_waiting_id").apply()
            todayOrPlannedRun(waiting)?.let(::beginRunningWorkout)
        }
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        if (cloudGate != CloudGate.Open) {
            super.onBackPressed()
            return
        }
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
                    "Supino reto ou máquina peitoral",
                    "Supino inclinado com halteres",
                    "Desenvolvimento de ombros",
                    "Elevação lateral",
                    "Tríceps corda",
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
            normalized("Supino reto ou máquina peitoral") -> listOf("Supino reto", "Máquina peitoral")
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
        runningCountdownRing = null
        runningPausedHeader = null
        runningPausedStageText = null
        runningSessionTitleText = null
        runningSessionHeader = null
        runningSessionSubtitleText = null
        runningStageText = null
        runningRemainingText = null
        runningDistanceText = null
        runningPaceText = null
        runningTargetText = null
        runningElapsedText = null
        runningSpeedText = null
        runningNextText = null
        runningStageRing = null
        runningPauseIcon = null
        runningCountdownPanel = null
        runningActiveContent = null
        runningPauseButton = null
        pageScrollTarget = null
        earbudBatteryView = null
        earbudBatteryFade = null
        earbudReservesPage = false
        cloudSection = null
        updateRunSessionService()
        if (cloudGate != CloudGate.Open) {
            renderCloudGate()
            return
        }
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
        root.clipToPadding = false
        scroll.addView(root)

        val focusedRunningSession = currentTab == "running" && activeRunningWorkout() != null
        val focusedRunningSubpage = currentTab == "running" &&
            (prefs.getBoolean("running_detail_open", false) ||
                prefs.getBoolean("running_full_plan_open", false) ||
                prefs.getBoolean("running_settings_open", false))
        val focusedStrengthSession = currentTab == "workout"
        val customPageChrome = currentTab == "exercises"
        scroll.isFillViewport = focusedRunningSession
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

        pageRoot = root
        val body = FrameLayout(this)
        body.addView(scroll, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        if (!focusedRunningSession) addEarbudBattery(body)
        page.addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        val navigation = if (focusedRunningSession) null else bottomNav()
        if (navigation != null) page.addView(navigation)
        applySystemBarInsets(page, root, navigation)
        setContentView(page)
        refreshEarbudBattery()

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

    /** Nas abas, o pop-up fica solto acima do menu e o conteudo se apaga aos poucos atras dele. */
    private fun addEarbudBattery(body: FrameLayout) {
        val fade = View(this)
        fade.background = GradientDrawable().apply {
            colors = intArrayOf(bg and 0x00FFFFFF, bg and 0x00FFFFFF or (0xBF shl 24), bg, bg)
        }
        fade.visibility = View.GONE
        body.addView(fade, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(EARBUD_FADE_DP), Gravity.BOTTOM))
        val view = newEarbudBatteryView()
        body.addView(view, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
        ).apply { bottomMargin = dp(Mo2Spacing.Sm) })
        earbudBatteryView = view
        earbudBatteryFade = fade
        earbudReservesPage = true
    }

    private fun newEarbudBatteryView() =
        Mo2EarbudBatteryView(this, accessibleTextSize(15f) / 15f) { sportX20Monitor?.refresh() }

    /** Com o teclado aberto o pop-up sai, para nao cobrir o campo que esta sendo preenchido. */
    private fun refreshEarbudBattery() {
        val view = earbudBatteryView ?: return
        val display = EarbudBatteryDisplay.from(sportX20BatteryState).takeUnless { keyboardOpen }
        view.show(display)
        earbudBatteryFade?.visibility = view.visibility
        applyPageBottomPadding()
    }

    /** O fim da pagina rola ate ficar inteiro acima do pop-up. */
    private fun applyPageBottomPadding() {
        val root = pageRoot ?: return
        val reserve = if (earbudReservesPage && earbudBatteryView?.visibility == View.VISIBLE) dp(EARBUD_FADE_DP) else 0
        val bottom = maxOf(pageBottomPadding, reserve)
        if (root.paddingBottom != bottom) root.setPadding(root.paddingLeft, root.paddingTop, root.paddingRight, bottom)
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

    /** Com a tela bloqueada, e o servico que mantem o cronometro e a voz desta tela funcionando. */
    private fun updateRunSessionService() {
        val workout = activeRunningWorkout()
        val finished = pendingRunSummary
        when {
            workout != null -> Mo2RunSessionService.show(this, runSessionNotice(workout))
            finished != null -> Mo2RunSessionService.finish(
                formatKm(finished.optDouble("distance")) + " em " + finished.optString("duration"),
            )
            else -> Mo2RunSessionService.stop()
        }
    }

    private fun runSessionNotice(workout: RunningWorkout): String {
        val index = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        return (if (isActiveRunPaused()) "Pausada · " else "") + "Etapa " + (index + 1) + " de " + workout.stages.size +
            " · " + workout.stages[index].title + " a " + formatSpeed(currentActiveRunSpeed(workout))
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
        titleBox.addView(label("Android nativo · v" + versionName, muted, 14f, false))
        top.addView(titleBox, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(statusChip("Local"))
        box.addView(top)

        val summary = LinearLayout(this)
        summary.orientation = LinearLayout.HORIZONTAL
        summary.setPadding(0, dp(14), 0, 0)
        summary.addView(compactMetric("Hoje", todayLogs().length().toString() + " séries"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        summary.addView(compactMetric("Semana", stats.optInt("week_sets").toString() + " séries"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        summary.addView(compactMetric("Volume", stats.optInt("today_volume").toString() + " kg"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(summary)

        return box
    }

    private fun pageIntro(): View {
        val home = currentTab == "home"
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(Mo2Spacing.Xs), dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Lg))
        val name = profileName()
        val titles = LinearLayout(this)
        titles.orientation = LinearLayout.VERTICAL
        if (home) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            titles.addView(label(Mo2HomeGreeting.forHour(hour).text(name), muted, 16f, true))
        }
        titles.addView(screenTitle(if (home) "Esta semana" else currentSectionTitle()))
        val subtitle = if (home) "" else currentSectionSubtitle()
        if (subtitle.isNotBlank()) titles.addView(label(subtitle, muted, 14f, false))
        row.addView(titles, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        if (home) {
            val initial = name.ifBlank { "M" }.take(1).uppercase(Locale("pt", "BR"))
            row.addView(Mo2AvatarView(this, initial, Mo2Colors.PrimarySoft, Mo2Colors.OnPrimarySoft).apply {
                contentDescription = "Abrir perfil"
                isFocusable = true
                setOnClickListener { switchTab("profile") }
            }, LinearLayout.LayoutParams(dp(52), dp(52)))
        }
        return row
    }

    private fun screenTitle(text: String): TextView = label(text, white, 36f, true).apply {
        includeFontPadding = false
        setPadding(0, 0, 0, dp(Mo2Spacing.Xs)) // evita cortar a cedilha
        letterSpacing = -0.02f
        maxLines = 2
        setLineSpacing(0f, 1f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) isAccessibilityHeading = true
    }

    private fun moreSubpageHeader(): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.VERTICAL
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
        val bar = LinearLayout(this)
        bar.addView(back, LinearLayout.LayoutParams(dp(48), dp(48)))
        if (currentTab == "history") {
            bar.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            bar.addView(overflowButton("Opções do histórico", listOf(
                "Copiar backup completo" to { exportToClipboard() },
                "Ir para o mês atual" to { showCurrentHistoryMonth() },
            )))
        }
        row.addView(bar)
        row.addView(screenTitle(currentSectionTitle()), matchWrap(top = Mo2Spacing.Md).apply { marginStart = dp(Mo2Spacing.Xs) })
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
            // Deitado, a barra do sistema e o recorte da camera ficam nas laterais.
            val sides = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()).let { it.left to it.right }
            } else {
                insets.systemWindowInsetLeft to insets.systemWindowInsetRight
            }
            page.setPadding(sides.first, if (enforcedEdgeToEdge) topInset else 0, sides.second, 0)
            val horizontalPadding = Mo2Spacing.Lg
            pageBottomPadding = dp(Mo2Spacing.Xxl) + if (navigation == null) bottomInset else 0
            content.setPadding(
                dp(horizontalPadding),
                dp(Mo2Spacing.Sm) + if (enforcedEdgeToEdge) 0 else topInset,
                dp(horizontalPadding),
                content.paddingBottom,
            )
            keyboardOpen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                insets.isVisible(WindowInsets.Type.ime())
            } else {
                insets.systemWindowInsetBottom > insets.stableInsetBottom
            }
            refreshEarbudBattery()
            applyPageBottomPadding()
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
            "Planejamento",
            listOf(
                MoreMenuItem("plan_editor", "Plano", "Treinos, corrida e agenda", Mo2ActionIcon.Calendar),
                MoreMenuItem("goals", "Metas", "Objetivos e progresso semanal", Mo2ActionIcon.Target),
            ),
        ))
        root.addView(moreMenuSection(
            "Acompanhamento",
            listOf(
                MoreMenuItem("history", "Histórico", "Atividades e registros", Mo2ActionIcon.History),
                MoreMenuItem("stats", "Evolução", "Volume, cargas e marcas", Mo2ActionIcon.Chart),
                MoreMenuItem("coach", "Coach", "Ajustes para a rotina", Mo2ActionIcon.Coach),
            ),
        ))
        root.addView(moreMenuSection(
            "Biblioteca",
            listOf(
                MoreMenuItem("exercises", "Exercícios", "GIFs, técnica e alternativas", Mo2ActionIcon.Dumbbell),
            ),
        ))
        val accountItems = mutableListOf(
            MoreMenuItem("profile", "Perfil e dados", "Backup, preferências e acessibilidade", Mo2ActionIcon.Person),
        )
        if (shouldShowSoundcoreDiagnostics(BuildConfig.DEBUG)) {
            accountItems.add(MoreMenuItem(
                SOUNDCORE_DIAGNOSTICS_ID,
                "Diagnóstico Soundcore",
                "Inspeção Bluetooth e GATT somente leitura",
                Mo2ActionIcon.Diagnostics,
            ))
        }
        root.addView(moreMenuSection("Conta e app", accountItems))
    }

    private fun moreMenuSection(title: String, items: List<MoreMenuItem>): View {
        val section = LinearLayout(this)
        section.orientation = LinearLayout.VERTICAL
        section.addView(sectionTitle(title))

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
    private fun styleSegments(group: LinearLayout, color: Int = surface): LinearLayout =
        Mo2Components.styleSegments(group, color)

    private fun openSoundcoreDiagnostics() {
        if (!shouldShowSoundcoreDiagnostics(BuildConfig.DEBUG)) return
        startActivity(Intent().setClassName(this, SOUNDCORE_DIAGNOSTICS_ACTIVITY))
    }

    private fun renderHome(root: LinearLayout) {
        root.addView(weeklyWorkoutCarouselPanel())
        root.addView(weeklyDashboardPanel())
        if (hasRaceCycle()) root.addView(raceStatusPanel())
        root.addView(weeklyAgendaDashboardPanel(), matchWrap(top = Mo2Spacing.Lg))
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
        val onSoft = Mo2Colors.OnRunningSoft
        val box = card(Mo2Colors.RunningSoft)
        box.orientation = LinearLayout.VERTICAL
        box.background = rounded(Mo2Colors.RunningSoft, dp(32))
        box.setPadding(dp(Mo2Spacing.Xl), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Xl), dp(Mo2Spacing.Lg))
        box.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, 32)
        box.isFocusable = true
        box.setOnClickListener { switchTab("running") }

        val header = LinearLayout(this)
        header.gravity = Gravity.CENTER_VERTICAL
        header.addView(
            label(if (completed) "Ciclo de " + goalDistanceLabel() + " concluído" else "Sua meta de " + goalDistanceLabel(), onSoft, 16f, true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        header.addView(Mo2Components.chevron(this, onSoft))
        box.addView(header)

        val hero = LinearLayout(this)
        hero.gravity = Gravity.BOTTOM
        hero.isBaselineAligned = false
        val counting = days != null && days > 0L
        hero.addView(label(
            when {
                counting -> days.toString()
                days == 0L -> "Hoje"
                completed -> "Feito"
                else -> goalRaceDayMonth()
            },
            onSoft,
            if (counting) 47f else 36f,
            true,
        ).apply {
            includeFontPadding = false
            letterSpacing = -0.04f
            if (counting) textSize = 64f
        })
        hero.addView(label(
            if (counting) (if (days == 1L) "dia até\n" else "dias até\n") + goalRaceDayMonth() else goalRaceDayMonth(),
            onSoft, 16f, true,
        ), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(Mo2Spacing.Md)
            bottomMargin = dp(Mo2Spacing.Sm)
        })
        val goal = LinearLayout(this)
        goal.orientation = LinearLayout.VERTICAL
        goal.gravity = Gravity.END
        goal.addView(label(formatDuration(goalSeconds), onSoft, 16f, true).apply { gravity = Gravity.END })
        goal.addView(label(goalPace, onSoft, 14f, false).apply { gravity = Gravity.END })
        hero.addView(goal, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { bottomMargin = dp(Mo2Spacing.Sm) })
        box.addView(hero, matchWrap(top = Mo2Spacing.Sm))
        box.addView(
            Mo2WaveProgressView(this, cycleProgress, onSoft, Mo2Palettes.blend(Mo2Colors.RunningSoft, onSoft, 0.25f)),
            matchWrap(top = Mo2Spacing.Sm),
        )
        val footer = LinearLayout(this)
        footer.addView(
            label("Ciclo desde " + formatDayForDisplay(goalStartDay()), onSoft, 14f, false),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        footer.addView(label("$cycleProgress%", onSoft, 14f, true))
        box.addView(footer, matchWrap(top = Mo2Spacing.Xs))
        if (next != null && !completed) {
            box.addView(
                label("Próximo: " + formatDayForDisplay(scheduledDayFor(next)) + " · " + next.title, onSoft, 14f, false),
                matchWrap(top = Mo2Spacing.Sm),
            )
        }
        return box
    }

    private fun matchWrap(top: Int = 0, bottom: Int = 0) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
    ).apply {
        topMargin = dp(top)
        bottomMargin = dp(bottom)
    }

    /** Painel de baixo padrao do app, com cabecalho, corpo rolavel e acoes no rodape. */
    private fun sheet(
        icon: Mo2ActionIcon,
        title: String,
        subtitle: String = "",
        tone: Mo2Tone = Mo2Tone.Primary,
        fill: Boolean = false,
    ) = Mo2Sheet(this, ::label, prefs.getBoolean("accessibility_reduce_motion", false), icon, title, subtitle, tone, isTightLayout(), fill)

    private fun stepper(
        caption: String,
        value: String,
        step: Double,
        min: Double,
        max: Double,
        decimals: Int = 0,
        tone: Mo2Tone = Mo2Tone.Primary,
        large: Boolean = false,
        start: Double = min,
    ) = Mo2StepperField(this, ::label, caption, value, step, min, max, decimals, tone, large, start)

    private fun primaryAction(text: String, onClick: () -> Unit): Button =
        actionButton(text, green, onGreen).apply { setOnClickListener { onClick() } }

    private fun tonalAction(text: String, textColor: Int = white, onClick: () -> Unit): Button =
        actionButton(text, surface2, textColor).apply { setOnClickListener { onClick() } }

    /** Dois elementos lado a lado com a mesma altura; empilha quando a letra e grande ou a tela e estreita. */
    private fun pairRow(first: View, second: View, heightDp: Int = 0): View {
        val row = LinearLayout(this)
        val tight = isTightLayout()
        row.orientation = if (tight) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        listOf(first, second).forEachIndexed { index, view ->
            val height = if (heightDp > 0) dp(heightDp) else if (tight) LinearLayout.LayoutParams.WRAP_CONTENT else LinearLayout.LayoutParams.MATCH_PARENT
            row.addView(view, (if (tight) LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height) else LinearLayout.LayoutParams(0, height, 1f)).apply {
                if (index == 1) if (tight) topMargin = dp(Mo2Spacing.Sm) else marginStart = dp(Mo2Spacing.Sm)
            })
        }
        return row
    }

    private fun noteField(hint: String, value: String): EditText = textArea(hint, value).apply {
        minLines = 2
        minHeight = dp(96)
        layoutParams = matchWrap(top = Mo2Spacing.Sm)
    }

    private fun longDate(day: String): String = runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(day)!!
        SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale("pt", "BR")).format(parsed)
    }.getOrDefault(day)

    /** Campo de data que abre o calendario no proprio painel. */
    private inner class DateField(
        private val caption: String,
        initial: String,
        private val tone: Mo2Tone = Mo2Tone.Primary,
        private val empty: String = "Escolher data",
    ) : LinearLayout(this@MainActivity) {
        var day: String = initial.trim()
            private set
        private val value = label("", white, 16f, true)
        private val header = LinearLayout(context)
        private var picker: Mo2MonthPickerView? = null

        init {
            orientation = VERTICAL
            header.gravity = Gravity.CENTER_VERTICAL
            header.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Sm))
            header.minimumHeight = dp(64)
            header.background = this@MainActivity.rounded(surface2, dp(20))
            header.foreground = Mo2Drawables.rippleForeground(context, Mo2Colors.Ripple, 20)
            header.isFocusable = true
            val texts = LinearLayout(context)
            texts.orientation = VERTICAL
            texts.addView(label(caption, muted, 13f, false))
            texts.addView(value)
            header.addView(texts, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            header.addView(Mo2ActionIconView(context, Mo2ActionIcon.Calendar, tone.accent), LayoutParams(dp(24), dp(24)))
            header.setOnClickListener { toggle() }
            addView(header, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            refresh()
        }

        fun set(next: String) {
            day = next
            picker?.let(::removeView)
            picker = null
            refresh()
        }

        private fun toggle() {
            val open = picker
            if (open != null) {
                removeView(open)
                picker = null
                return
            }
            val calendar = Mo2MonthPickerView(context, ::label, day.ifBlank { dayKey() }, tone) { chosen -> set(chosen) }
            picker = calendar
            addView(calendar, matchWrap(top = Mo2Spacing.Xs))
        }

        private fun refresh() {
            value.text = if (isValidDayKey(day)) longDate(day) else empty
            header.contentDescription = caption + ", " + value.text + ", tocar para mudar"
        }
    }

    /** Cartao tonal de destaque, com cantos grandes. */
    private fun heroBox(color: Int = Mo2Colors.PrimarySoft): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(color, dp(32))
        setPadding(dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl))
        layoutParams = matchWrap(top = Mo2Spacing.Sm, bottom = Mo2Spacing.Sm)
    }

    /** Numeros lado a lado em blocos conectados: valor em destaque e nome curto embaixo. */
    private fun statTiles(items: List<Pair<String, String>>, cell: Int = surface, onCell: Int = white, caption: Int = muted): View {
        val row = LinearLayout(this)
        items.forEachIndexed { index, (value, name) ->
            val tile = LinearLayout(this)
            tile.orientation = LinearLayout.VERTICAL
            tile.gravity = Gravity.CENTER
            tile.setPadding(dp(6), dp(Mo2Spacing.Md), dp(6), dp(Mo2Spacing.Md))
            val left = if (index == 0) 20 else 6
            val right = if (index == items.lastIndex) 20 else 6
            tile.background = Mo2Drawables.corners(this, cell, left, right, right, left)
            tile.addView(fitText(label(value, onCell, 19f, true), singleLine = true).apply { gravity = Gravity.CENTER; isSingleLine = true; ellipsize = null }, matchWrap())
            tile.addView(fitText(label(name, caption, 13f, false), singleLine = true).apply { gravity = Gravity.CENTER; isSingleLine = true; ellipsize = null }, matchWrap())
            tile.contentDescription = "$name: $value"
            row.addView(tile, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                marginStart = if (index == 0) 0 else dp(3)
            })
        }
        return row
    }

    private fun iconCircle(icon: Mo2ActionIcon, tone: Mo2Tone, sizeDp: Int = 40): FrameLayout = FrameLayout(this).apply {
        background = rounded(tone.soft, dp(Mo2Radius.Pill))
        addView(Mo2ActionIconView(this@MainActivity, icon, tone.onSoft), FrameLayout.LayoutParams(dp(sizeDp / 2 + 2), dp(sizeDp / 2 + 2), Gravity.CENTER))
        layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
    }

    /** Linha curta de lista: inicio opcional, titulo, apoio e um valor ou controle no fim. */
    private fun lineRow(
        title: String,
        subtitle: String = "",
        leading: View? = null,
        trailing: View? = null,
        subtitleColor: Int = muted,
        onClick: (() -> Unit)? = null,
    ): LinearLayout {
        val row = LinearLayout(this)
        row.gravity = Gravity.CENTER_VERTICAL
        if (leading != null) row.addView(leading)
        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        texts.addView(label(title, white, 16f, true))
        if (subtitle.isNotBlank()) texts.addView(label(subtitle, subtitleColor, 14f, false))
        row.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = if (leading == null) 0 else dp(14)
            marginEnd = dp(Mo2Spacing.Sm)
        })
        if (trailing != null) row.addView(trailing)
        row.layoutParams = matchWrap()
        if (onClick != null) {
            row.isFocusable = true
            row.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, 6)
            row.setOnClickListener { onClick() }
        }
        return row
    }

    private fun lineValue(value: String, color: Int = white): TextView = label(value, color, 16f, true).apply {
        maxWidth = dp(168)
        gravity = Gravity.END
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(Mo2Spacing.Xs)
        }
    }

    private fun lineGroup(rows: List<View>, color: Int = surface2): LinearLayout {
        val group = LinearLayout(this)
        group.orientation = LinearLayout.VERTICAL
        rows.forEach { row -> group.addView(row, matchWrap()) }
        styleSegments(group, color)
        // Linhas de uma so informacao ficam mais baixas que os itens de menu.
        rows.forEach { row -> row.minimumHeight = dp(60) }
        return group
    }

    /** Lista de escolha: o item ativo ganha fundo tonal e a marca de selecao. */
    private fun choiceRow(
        title: String,
        subtitle: String,
        selected: Boolean,
        leading: View? = null,
        tone: Mo2Tone = Mo2Tone.Primary,
        onClick: () -> Unit,
    ): LinearLayout {
        val mark = FrameLayout(this)
        mark.layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
        return lineRow(title, subtitle, leading, mark, onClick = onClick).apply { setChoice(this, selected, tone) }
    }

    private fun setChoice(row: LinearLayout, selected: Boolean, tone: Mo2Tone = Mo2Tone.Primary) {
        val mark = row.getChildAt(row.childCount - 1) as FrameLayout
        mark.removeAllViews()
        mark.background = if (selected) rounded(tone.accent, dp(Mo2Radius.Pill)) else GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setStroke(dp(2), Mo2Colors.Outline)
        }
        if (selected) mark.addView(
            Mo2ActionIconView(this, Mo2ActionIcon.Check, if (tone == Mo2Tone.Primary) onGreen else surface),
            FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER),
        )
        row.isSelected = selected
        val group = row.parent as? LinearLayout
        if (group != null) paintChoices(group, tone)
    }

    private fun paintChoices(group: LinearLayout, tone: Mo2Tone = Mo2Tone.Primary) {
        for (index in 0 until group.childCount) {
            val row = group.getChildAt(index)
            row.background = Mo2Drawables.segment(this, if (row.isSelected) tone.soft else surface2, index == 0, index == group.childCount - 1)
        }
    }

    private fun choiceGroup(rows: List<View>, tone: Mo2Tone = Mo2Tone.Primary): LinearLayout =
        lineGroup(rows).also { paintChoices(it, tone) }

    private fun stageStrip(workout: RunningWorkout, color: Int = Mo2Colors.Running): View =
        Mo2StageStripView(this, workout.stages.map { it.distanceKm to it.speedKmh }, color).apply {
            layoutParams = matchWrap(top = Mo2Spacing.Lg).apply { height = dp(44) }
        }

    private fun firstSentence(text: String): String {
        val clean = text.trim()
        val end = clean.indexOf(". ")
        return if (end in 1 until clean.length - 1) clean.take(end + 1) else clean
    }


    private fun quickActionsPanel(): View {
        val box = card(surface2)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("Ações rápidas", green, 13f, true))
        box.addView(label("Comece pelo que você vai usar agora.", white, 20f, true))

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
        val history = actionButton("Histórico", surface3, white)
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
        val todayIso = SimpleDateFormat("u", Locale.US).format(Date()).toIntOrNull() ?: 1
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
                        details = plan.exercises.size.toString() + " exercícios",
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
                        details = runningWorkoutMeta(workout),
                    ),
                )
            }
            if (activities.isEmpty()) return@mapNotNull null
            Mo2WeeklyWorkoutSlide(
                day = dayNames[dayIndex - 1],
                dayIndex = dayIndex,
                activities = activities,
                isToday = dayIndex == todayIso,
            )
        }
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
            params.setMargins(0, 0, -dp(Mo2Spacing.Lg), dp(Mo2Spacing.Sm))
            layoutParams = params
        }
    }

    private fun runningWorkoutMeta(workout: RunningWorkout): String {
        val stages = workout.stages.size
        return formatKm(totalRunDistance(workout)) + " · " + formatDuration(estimatedWorkoutSeconds(workout)) +
            " · " + stages + if (stages == 1) " etapa" else " etapas"
    }

    /** Dia agendado com nome e data, como "Terça, 22/12". */
    private fun runningDayLabel(workout: RunningWorkout): String {
        val day = scheduledDayFor(workout)
        val name = weekdayNames()[(dayIndexFor(day) ?: workout.dayIndex).coerceIn(1, 7) - 1]
        return name + ", " + formatDayForDisplay(day)
    }

    private fun strengthCarouselTitle(plan: WorkoutPlan): String {
        val name = strengthPlanShortName(plan)
        return if (plan.title.contains(name)) plan.title else plan.title + ", " + name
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
                LinearLayout.LayoutParams.WRAP_CONTENT,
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
                strengthPlan != null && running != null -> "Musculação primeiro; depois, " + running.description.lowercase(Locale("pt", "BR"))
                strengthPlan != null -> strengthPlan.focus
                running != null -> running.description
                isRaceEve -> "Hidrate-se, prepare o material da prova e não compense treino perdido."
                else -> "Dia livre para sono, alimentação e recuperação."
            }
            val meta = when {
                hasStrength && hasRunning -> {
                    strengthEntries.sumOf { it.second.exercises.size }.toString() + " exercícios · " +
                        formatKm(runningEntries.sumOf(::totalRunDistance))
                }
                hasStrength -> strengthEntries.sumOf { it.second.exercises.size }.toString() + " exercícios"
                hasRunning -> formatKm(runningEntries.sumOf(::totalRunDistance)) + " · " +
                    formatDuration(runningEntries.sumOf(::estimatedWorkoutSeconds))
                isRaceEve -> "Hidratação · material · sono"
                else -> "Sono · alimentação · recuperação"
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
                strengthTitle = strengthPlan?.let(::strengthCarouselTitle).orEmpty(),
                strengthMeta = strengthEntries.sumOf { it.second.exercises.size }.toString() + " exercícios" +
                    when (if (dayIndex == todayIndex) todayLoadLevel() else weekLoadLevel(calendarDay)) {
                        Mo2LoadLevel.Normal -> ""
                        Mo2LoadLevel.LightWeek -> " · semana leve"
                        Mo2LoadLevel.RaceWeek -> " · semana da prova"
                        Mo2LoadLevel.Tired, Mo2LoadLevel.Exhausted -> " · mais leve hoje"
                    },
                runningTitle = running?.title.orEmpty(),
                runningMeta = running?.let(::runningWorkoutMeta).orEmpty(),
            )
        }
        val completedActivities = days.sumOf { day ->
            listOf(
                day.hasStrength && day.strengthCompleted,
                day.hasRunning && day.runningCompleted,
            ).count { it }
        }
        val totalActivities = days.sumOf { day -> listOf(day.hasStrength, day.hasRunning).count { it } }
        val initialIndex = homeAgendaIndex ?: (todayIndex - 1)

        return Mo2WeeklyAgendaView(
            context = this,
            days = days,
            initialIndex = initialIndex,
            weekLabel = "Semana " + currentRunningPlanWeek() + " de " + runningPlanWeekCount(),
            completedActivities = completedActivities,
            totalActivities = totalActivities,
            reduceMotion = prefs.getBoolean("accessibility_reduce_motion", false),
            onDayChanged = { index -> homeAgendaIndex = index },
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
            if (isThisWeek(item)) total += item.optDouble("distance")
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
            if (isThisWeek(item) &&
                item.optString("status", "completed") == "completed" &&
                dayIndexFor(item.optString("day")) == dayIndex) return true
        }
        val logs = allLogs()
        for (i in 0 until logs.length()) {
            val item = logs.getJSONObject(i)
            if (isThisWeek(item) && dayIndexFor(item.optString("day")) == dayIndex) return true
        }
        return false
    }

    private fun isStrengthPlanCompletedThisWeek(plan: WorkoutPlan, dayIndex: Int): Boolean {
        val sessions = strengthSessionLogs()
        for (index in 0 until sessions.length()) {
            val item = sessions.getJSONObject(index)
            if (!isThisWeek(item) || item.optString("status", "completed") != "completed") continue
            if (item.optString("plan_id") == plan.id || item.optString("plan_title") == plan.title) return true
        }
        val logs = allLogs()
        for (index in 0 until logs.length()) {
            val item = logs.getJSONObject(index)
            if (isThisWeek(item) && item.optString("plan") == plan.title) return true
        }
        val plansOnDay = plans.indices.count { index -> workoutPlanDayIndex(plans[index], index) == dayIndex }
        return plansOnDay == 1 && isStrengthWeekDayCompleted(dayIndex)
    }

    private fun weekdayNames(): List<String> = listOf(
        "Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado", "Domingo",
    )

    private fun weekdayShortNames(): List<String> = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")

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
        box.addView(label("Véspera da prova", green, 13f, true))
        box.addView(label("Descanso total", white, 22f, true))
        box.addView(label("A musculação de hoje foi trocada por descanso. Hidrate-se, separe o material e durma cedo.", muted, 14f, false))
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
        box.addView(label("Cockpit", green, 13f, true))
        box.addView(label(mission.first, white, 24f, true))
        box.addView(label(mission.second, muted, 14f, false))
        box.addView(label("Semana: " + weekSets + "/" + weekTarget + " séries (" + weekPercent + "%) · Corridas " + runningDone + "/" + runningTotal, white, 15f, true))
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
        box.addView(label("Checklist de continuidade", green, 13f, true))
        listOf(
            checklistLine(strengthDone, "Musculação registrada hoje"),
            checklistLine(runDone, "Corrida registrada hoje"),
            checklistLine(checkInDone, "Check-in de prontidão feito"),
            checklistLine(backupDone, "Backup copiado hoje"),
            checklistLine(weekSets >= weekTarget, "Meta semanal de séries em dia"),
        ).forEach { line -> box.addView(label(line, white, 15f, false)) }
        box.addView(label("Use o checklist como manutenção do app pessoal: registrar, correr, proteger dados e fechar semana.", muted, 13f, false))
        return box
    }

    /** Pergunta do dia e, quando ela ou a semana reduzem o treino, o que mudou e como voltar. */
    private fun readinessCheckInPanel(change: String?): View {
        val box = card(surface)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("Como você está hoje?", white, 18f, true))
        val states = listOf(Mo2TrainingLoad.Green to "Bem", Mo2TrainingLoad.Yellow to "Cansado", Mo2TrainingLoad.Red to "Esgotado")
        val status = readinessStatus()
        box.addView(
            connectedGroup(states.map { (_, text) -> text to text }, states.indexOfFirst { it.first == status }) { index ->
                saveReadinessStatus(states[index].first)
            },
            matchWrap(top = Mo2Spacing.Md),
        )
        if (change == null) return box
        val full = isFullTrainingToday()
        val notice = LinearLayout(this)
        notice.orientation = LinearLayout.VERTICAL
        notice.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg))
        notice.background = rounded(if (full) surface2 else Mo2Colors.WarningSoft, dp(Mo2Radius.Md))
        val onNotice = if (full) white else Mo2Colors.OnWarningSoft
        notice.addView(label(if (full) "Treino completo" else loadLevelTitle(requestedLoadLevel()), onNotice, 16f, true))
        notice.addView(label(change, onNotice, 14f, false), matchWrap(top = Mo2Spacing.Xs))
        val toggle = actionButton(if (full) "Voltar ao treino reduzido" else "Fazer o treino completo", surface, green)
        toggle.setOnClickListener {
            changeTrainingLoad { editor ->
                if (full) editor.remove("training_full_day") else editor.putString("training_full_day", dayKey())
            }
            render()
        }
        notice.addView(toggle, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { topMargin = dp(Mo2Spacing.Md) })
        box.addView(notice, matchWrap(top = Mo2Spacing.Md))
        return box
    }

    private fun strengthLoadPanel(): View {
        val requested = requestedLoadLevel()
        if (requested == Mo2LoadLevel.Normal) return readinessCheckInPanel(null)
        val plan = plans[selectedPlanIndex.coerceIn(plans.indices)]
        val planned = plan.exercises.sumOf { defaultSetCountFor(it.target) }
        val reduced = Mo2TrainingLoad.plan(plan, requested).exercises.sumOf { defaultSetCountFor(it.target) }
        val load = if (requested.loadShare < 1.0) "carga ${((1.0 - requested.loadShare) * 100.0).roundToInt()}% menor ou o peso mais próximo" else "mesma carga, sem subir"
        return readinessCheckInPanel(
            if (isFullTrainingToday()) "São $planned séries, como no seu plano."
            else (if (reduced < planned) "$reduced séries em vez de $planned" else "Mesmas séries") + ", $load. Seu plano salvo não muda.",
        )
    }

    private fun runLoadPanel(): View {
        val change = when (readinessStatus()) {
            Mo2TrainingLoad.Yellow -> "Mesma distância, 5% mais devagar. Seu plano salvo não muda."
            Mo2TrainingLoad.Red -> "Distância 40% menor e 10% mais devagar. Seu plano salvo não muda."
            else -> null
        }
        return readinessCheckInPanel(if (change != null && isFullTrainingToday()) "A corrida de hoje está como no seu plano." else change)
    }

    private fun loadLevelTitle(level: Mo2LoadLevel): String = when (level) {
        Mo2LoadLevel.Normal -> "Treino completo"
        Mo2LoadLevel.Tired -> "Treino mais leve hoje"
        Mo2LoadLevel.LightWeek -> "Semana leve"
        Mo2LoadLevel.RaceWeek -> "Semana da prova"
        Mo2LoadLevel.Exhausted -> "Treino de recuperação"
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
                "Musculação primeiro; depois siga as etapas planejadas da corrida.",
            )
            strength != null -> Pair(strength.title, strength.focus)
            running != null -> Pair(running.title, running.description)
            isRaceEve(dayKey()) -> Pair("Descanso total", "Véspera da prova. Hidrate-se, separe o material e durma cedo.")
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
            status == "red" -> "Prontidão: vermelha. Reduza carga, corte extras e priorize recuperar."
            status == "yellow" -> "Prontidão: amarela. Mantenha o plano, mas sem buscar recorde hoje."
            status == "green" -> "Prontidão: verde. Pode seguir o plano com progressão controlada."
            restTimerRemainingSeconds() > 0L -> "Prontidão: em intervalo. Respire e volte quando o descanso terminar."
            avgRpe != null && avgRpe >= 9.0 -> "Prontidão: cautela. RPE recente alto, mantenha técnica e evite extras."
            strengthFinished && todayRunCount() > 0 -> "Prontidão: dia completo registrado. Agora a prioridade é recuperar."
            strengthFinished -> "Prontidão: musculação encerrada. O app preservou feitos, parciais e pulados."
            todayLogs().length() > 0 -> "Prontidão: musculação já entrou. Corrida leve só se combinar com o dia."
            todayRunCount() > 0 -> "Prontidão: corrida registrada. Musculação só se estiver no plano do dia."
            else -> "Prontidão: comece pelo bloco principal do dia e registre tudo no app."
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
        changeTrainingLoad { editor ->
            editor.putString("readiness_day", dayKey())
                .putString("readiness_status", status)
                .remove("training_full_day")
        }
        render()
    }

    private fun weeklyHybridPlanPanel(): View {
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("Plano híbrido da semana", green, 13f, true))
        box.addView(label("Musculação 3x/semana + corrida para " + goalDistanceLabel(), white, 22f, true))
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
                    ": " + workout.title + " · " + runningStageSummary(workout) + "."
            }
    }

    private fun renderWorkout(root: LinearLayout) {
        if (isRaceEve(dayKey())) root.addView(raceEveRestPanel())
        root.addView(workoutHeader())
        root.addView(planSelector())
        val completion = currentStrengthSessionCompletion()
        if (completion != null) {
            root.addView(completedStrengthWorkoutPanel(completion))
            root.addView(sectionTitle("Exercícios"))
            val completedList = exerciseList()
            if (requestedSection == "workout_exercises") pageScrollTarget = completedList
            root.addView(completedList)
            return
        }
        ensureStrengthSessionStarted()
        root.addView(strengthLoadPanel())
        root.addView(workoutProgressPanel())
        val register = registerPanel()
        if (requestedSection == "workout_current") pageScrollTarget = register
        root.addView(register)
        root.addView(smartStrengthCoachPanel())
        root.addView(sectionTitle("Exercícios"))
        val list = exerciseList()
        root.addView(list)
        when (requestedSection) {
            "workout_media" -> pageScrollTarget = register
            "workout_exercises", "workout_support" -> pageScrollTarget = list
        }
    }

    private fun workoutHeader(): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(Mo2Spacing.Xs), dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Lg))
        row.addView(screenTitle("Treino"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val more = workoutIconButton(Mo2ActionIcon.More, white, surface, "Opções do treino")
        more.setOnClickListener { anchor -> showWorkoutMenu(anchor) }
        row.addView(more, LinearLayout.LayoutParams(dp(48), dp(48)))
        return row
    }

    private fun showWorkoutMenu(anchor: View) {
        val popup = PopupMenu(this, anchor)
        val actions = listOf(
            "Editar plano de treinos" to "plan_editor",
            "Ver histórico" to "history",
            "Abrir exercícios" to "exercises",
        )
        actions.forEachIndexed { index, action -> popup.menu.add(0, index, index, action.first) }
        popup.setOnMenuItemClickListener { item ->
            switchTab(actions[item.itemId].second)
            true
        }
        popup.show()
    }

    private fun completedStrengthWorkoutPanel(completion: JSONObject): View {
        val completed = jsonStringList(completion.optJSONArray("completed_exercises"))
        val missing = jsonStringList(completion.optJSONArray("partial_exercises")) +
            jsonStringList(completion.optJSONArray("skipped_exercises"))
        val total = (completed.size + missing.size).coerceAtLeast(1)
        val onSoft = Mo2Colors.OnPrimarySoft
        val box = heroBox()

        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER_VERTICAL
        val ring = FrameLayout(this)
        ring.addView(Mo2ProgressRingView(this, green, surface, 7, wavy = true).apply {
            fraction = completed.size / total.toFloat()
        }, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        ring.addView(Mo2ActionIconView(this, Mo2ActionIcon.Check, onSoft), FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER))
        head.addView(ring, LinearLayout.LayoutParams(dp(72), dp(72)))
        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        texts.addView(label("Treino concluído", onSoft, 14f, true))
        texts.addView(label(completion.optString("plan_title", currentPlan().title), onSoft, 24f, true))
        head.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(Mo2Spacing.Lg) })
        box.addView(head)

        val duration = completion.optLong("duration_seconds", 0L)
        box.addView(statTiles(listOfNotNull(
            completion.optInt("completed_sets").toString() to "séries",
            "${completed.size} de $total" to "completos",
            if (duration > 0L) formatDuration(duration) to "duração" else null,
        )), matchWrap(top = Mo2Spacing.Lg))
        if (missing.isNotEmpty()) {
            box.addView(label("Faltou: " + missing.joinToString(", "), onSoft, 14f, false).apply {
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            }, matchWrap(top = Mo2Spacing.Md))
        }

        val reopen = tonalAction("Reabrir") { reopenCurrentStrengthWorkout() }
        reopen.background = rounded(surface, dp(Mo2Radius.Pill))
        reopen.contentDescription = "Reabrir treino"
        box.addView(pairRow(reopen, primaryAction("Ver histórico") { switchTab("history") }, 56), matchWrap(top = Mo2Spacing.Lg))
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
        box.layoutParams = matchWrap(top = Mo2Spacing.Md, bottom = Mo2Spacing.Md)
        val row = LinearLayout(this)
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(Mo2Spacing.Xs), 0, dp(Mo2Spacing.Xs), 0)
        row.addView(
            label("$completedExercises de ${plan.exercises.size} exercícios", white, 16f, true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        row.addView(label(
            "$elapsedMinutes min · ${planVolumeToday.roundToInt()} kg · $planSetsToday " + if (planSetsToday == 1) "série" else "séries",
            muted,
            14f,
            false,
        ), LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginStart = dp(Mo2Spacing.Sm)
        })
        box.addView(row)
        box.addView(Mo2WaveProgressView(this, planPercent, green, Mo2Colors.PrimarySoft), matchWrap(top = Mo2Spacing.Xs))
        return box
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
            ?.let { equipment -> if (isEquipmentUnavailable(equipment)) "Equipamento indisponível: " + equipment else "Equipamento: " + equipment }
            ?: "Equipamento: variável"

        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("Modo academia", green, 13f, true))
        box.addView(label("Agora: " + exercise.name, white, 21f, true))
        box.addView(label(doneCount.toString() + "/" + sets.length() + " séries · " + pendingLine, white, 15f, true))
        box.addView(label(restLine + " · Próximo: " + nextExercise, muted, 14f, false))
        box.addView(label(equipmentLine, if (matched?.equipment?.let { isEquipmentUnavailable(it) } == true) danger else muted, 13f, false))
        box.addView(label("Tela mantida ativa enquanto você estiver na aba Treino.", muted, 13f, false))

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
        val count = adjustment.suggestedSetCount
        val setText = "$count " + if (count == 1) "série" else "séries"
        val box = card(surface)
        box.orientation = LinearLayout.VERTICAL
        val hasLoad = adjustment.nextLoad > 0.0

        val weights = workoutIconButton(Mo2ActionIcon.Dumbbell, muted, android.graphics.Color.TRANSPARENT, "Pesos disponíveis")
        weights.setOnClickListener { showAvailableWeightsDialog(exercise) }
        weights.layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        val heading = Mo2Components.listItem(
            this,
            Mo2ActionIconView(this, Mo2ActionIcon.StarFilled, Mo2Colors.OnWarningSoft),
            Mo2Colors.WarningSoft,
            if (hasLoad) formatLoad(adjustment.nextLoad) + " em " + setText else setText + " sem carga definida",
            "Ajuste inteligente",
            weights,
        )
        box.addView(heading)
        box.addView(label(adjustment.loadReason + " " + adjustment.volumeReason, muted, 14f, false), matchWrap(top = Mo2Spacing.Md))
        val customWeights = customAvailableWeightsFor(exercise)
        if (customWeights != null) {
            box.addView(label("Seus pesos: " + availableWeightSummary(customWeights), muted, 14f, false), matchWrap(top = Mo2Spacing.Xs))
        }
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val applyLoad = actionButton(if (hasLoad) "Aplicar " + formatLoad(adjustment.nextLoad) else "Aplicar carga", surface2, green)
        applyLoad.setOnClickListener { applySmartLoadToPendingSets() }
        row.addView(applyLoad, LinearLayout.LayoutParams(0, dp(56), 1f))
        val applyVolume = actionButton("Usar $setText", surface2, white)
        applyVolume.setOnClickListener { applySmartVolumeToCurrentExercise() }
        row.addView(applyVolume, LinearLayout.LayoutParams(0, dp(56), 1f))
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
        headerText.addView(label("Pesos disponíveis", white, 21f, true))
        headerText.addView(label(exercise.name, muted, 13f, false))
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
            if (customized) "Valores personalizados" else "Sugestões padrão",
            if (customized) green else muted,
            13f,
            true,
        ))
        content.addView(label(
            "Toque para incluir ou remover um valor das sugestões deste exercício.",
            muted,
            13f,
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
            chip.setTextColor(if (active) Mo2Colors.OnPrimarySoft else muted)
            chip.background = rounded(
                if (active) Mo2Colors.PrimarySoft else surface2,
                dp(if (active) Mo2Radius.Pill else Mo2Radius.Md),
            )
        }

        candidates.forEach { weight ->
            val chip = label(formatLoad(weight).removeSuffix(" kg"), muted, 16f, true)
            chip.gravity = Gravity.CENTER
            chip.isClickable = true
            chip.isFocusable = true
            chip.contentDescription = formatLoad(weight) + if (containsWeight(weight)) ", selecionado" else ", não selecionado"
            styleChip(chip, weight)
            chip.setOnClickListener {
                val existing = selectedWeights.indexOfFirst { selected -> kotlin.math.abs(selected - weight) < 0.001 }
                if (existing >= 0) selectedWeights.removeAt(existing) else selectedWeights.add(weight)
                chip.contentDescription = formatLoad(weight) + if (containsWeight(weight)) ", selecionado" else ", não selecionado"
                styleChip(chip, weight)
            }
            val chipParams = GridLayout.LayoutParams().apply {
                width = 0
                height = dp(48)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }
            grid.addView(chip, chipParams)
        }

        content.addView(label("Adicionar outro peso", muted, 14f, true).also { view ->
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
        addParams.setMargins(dp(Mo2Spacing.Sm), 0, 0, 0)
        customRow.addView(add, addParams)
        content.addView(customRow)

        val restore = actionButton("Restaurar valores padrão", surface2, green)
        restore.setOnClickListener {
            clearAvailableWeights(exercise)
            dialog.dismiss()
            showAvailableWeightsDialog(exercise)
        }
        val restoreParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(56),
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
            dp(56),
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
        val active = restTimerRemainingSeconds() > 0L
        val onSoft = Mo2Colors.OnPrimarySoft
        val box = LinearLayout(this)
        box.orientation = LinearLayout.HORIZONTAL
        box.gravity = Gravity.CENTER_VERTICAL
        box.setPadding(dp(if (isTightLayout()) 14 else 18), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm))
        box.background = rounded(Mo2Colors.PrimarySoft, dp(Mo2Radius.Lg))

        val timerBox = LinearLayout(this)
        timerBox.orientation = LinearLayout.VERTICAL
        timerBox.addView(label("Descanso", onSoft, 13f, true))
        val idleSeconds = restSecondsFor(currentExercise().name).toLong()
        val timer = label(if (active) restTimerDisplay() else formatDuration(idleSeconds), onSoft, 26f, true)
        timer.typeface = Mo2Fonts.Medium
        timer.fontFeatureSettings = "tnum"
        timer.maxLines = 1
        fitText(timer, singleLine = true)
        restTimerText = timer
        timerBox.addView(timer)
        timerBox.contentDescription = restTimerSubtitle()
        box.addView(timerBox, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        fun step(text: String, seconds: Int, description: String, enabled: Boolean) {
            val button = label(text, onSoft, 16f, true)
            button.gravity = Gravity.CENTER
            button.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, Mo2Radius.Pill)
            button.contentDescription = description
            button.isFocusable = true
            button.isEnabled = enabled
            button.alpha = if (enabled) 1f else 0.5f
            if (enabled) button.setOnClickListener { adjustRestTime(seconds) }
            box.addView(button, LinearLayout.LayoutParams(dp(if (isTightLayout()) 48 else 52), dp(56)))
        }
        step("−30", -30, "Reduzir descanso em 30 segundos", active)
        step("+30", 30, "Adicionar 30 segundos ao descanso", true)
        val toggle = workoutIconButton(
            if (active) Mo2ActionIcon.Stop else Mo2ActionIcon.Play,
            onGreen,
            green,
            if (active) "Parar descanso" else "Iniciar descanso",
        )
        toggle.setOnClickListener {
            if (active) clearRestTimer() else startRestTimerForCurrentExercise()
        }
        box.addView(toggle, LinearLayout.LayoutParams(dp(if (isTightLayout()) 56 else 64), dp(56)).apply { marginStart = dp(Mo2Spacing.Xs) })
        if (active) restTimerHandler.post(restTimerRunnable)
        else notifyRestTimerFinishedIfNeeded()
        return box
    }

    private fun renderRunning(root: LinearLayout) {
        updateActiveRunProgress()
        activeRunningWorkout()?.let { workout ->
            root.addView(activeRunPanel(workout), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            return
        }

        if (requestedSection in setOf("forecast", "coach", "voice")) {
            prefs.edit().putBoolean("running_settings_open", true).apply()
        }
        if (prefs.getBoolean("running_detail_open", false)) {
            val detail = runningWorkoutById(selectedRunId)?.let(::dayRun)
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

        if (isRaceCycleCompleted()) {
            root.addView(runningCycleHeaderPanel())
            root.addView(runningCycleCompletedPanel())
            root.addView(healthRunsPanel())
            root.addView(runningFullPlanButton())
            return
        }
        root.addView(runningThisWeekPanel())
    }

    private fun runningCycleHeaderPanel(): View {
        val days = goalDaysUntilRace()
        val goal = goalTargetSeconds()
        val pace = formatPaceSeconds((goal.toDouble() / goalTargetDistanceKm()).roundToInt().toLong().coerceAtLeast(1L))
        val timing = when {
            days == null -> ""
            days < 0L -> "Concluída"
            days == 0L -> "Hoje"
            days == 1L -> "Falta 1 dia"
            else -> "Faltam $days dias"
        }
        return Mo2Components.listItem(
            this,
            Mo2ActionIconView(this, Mo2ActionIcon.Target, Mo2Colors.OnRunningSoft),
            Mo2Colors.RunningSoft,
            goalDistanceLabel() + " em " + goalRaceDayMonth(),
            listOf(timing, "meta " + formatDuration(goal), pace).filter(String::isNotBlank).joinToString(" · "),
        )
    }

    private fun runningCycleCompletedPanel(): View {
        val completed = runningPlan.count(::isRunWorkoutCompleted)
        val raceCompleted = runningPlan.firstOrNull { it.isRace }?.let(::isRunWorkoutCompleted) == true
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("Ciclo concluído", green, 13f, true))
        box.addView(label(if (raceCompleted) "Prova registrada" else "Planejamento encerrado", white, 24f, true))
        box.addView(label(
            "$completed/${runningPlan.size} sessões registradas. O app não reiniciará a semana ${runningPlanWeekCount()}.",
            muted,
            14f,
            false,
        ))
        val history = actionButton("Abrir histórico", surface2, green)
        history.setOnClickListener { switchTab("history") }
        box.addView(buttonParams(history))
        return box
    }

    private fun runningSmartCoachPanel(): View {
        val adjustment = smartRunningAdjustment()
        val offset = prefs.getString("running_speed_offset", "0.0")?.toDoubleOrNull() ?: 0.0
        val scale = prefs.getString("running_distance_scale", "1.0")?.toDoubleOrNull() ?: 1.0
        fun percent(value: Double) = (value * 100.0).roundToInt().toString() + "%"
        val changes = kotlin.math.abs(offset - adjustment.speedOffset) >= 0.05 || kotlin.math.abs(scale - adjustment.distanceScale) >= 0.005
        val outer = LinearLayout(this)
        outer.orientation = LinearLayout.VERTICAL
        outer.addView(sectionTitle("Ritmo do plano"))
        val box = heroBox(surface)
        box.addView(lineRow(adjustment.headline, adjustment.reason, iconCircle(Mo2ActionIcon.Coach, Mo2Tone.Running, 44)).apply {
            gravity = Gravity.TOP
            ((getChildAt(1) as LinearLayout).getChildAt(1) as TextView).apply {
                maxLines = 3
                ellipsize = TextUtils.TruncateAt.END
            }
        })
        box.addView(statTiles(listOf(
            signedSpeedOffset(offset) to "velocidade agora",
            percent(scale) to "distância agora",
        ), surface2), matchWrap(top = Mo2Spacing.Lg))
        if (changes) {
            box.addView(statTiles(listOf(
                signedSpeedOffset(adjustment.speedOffset) to "velocidade sugerida",
                percent(adjustment.distanceScale) to "distância sugerida",
            ), Mo2Colors.RunningSoft, Mo2Colors.OnRunningSoft, Mo2Colors.OnRunningSoft), matchWrap(top = Mo2Spacing.Xs))
            box.addView(buttonParams(primaryAction("Aplicar sugestão") { applySmartRunningAdjustment(adjustment) }))
        }
        outer.addView(box)
        return outer
    }

    private fun runningRaceForecastPanel(): View {
        val forecast = runningRaceForecast()
        val paceSeconds = Mo2RaceForecastRules.paceSeconds(forecast.predictedSeconds, goalTargetDistanceKm())
        val speed = 3600.0 / paceSeconds.coerceAtLeast(1L).toDouble()
        val delta = forecast.predictedSeconds - forecast.goalSeconds
        val tolerance = Mo2RaceForecastRules.scaledTolerance(10L, goalTargetDistanceKm())
        val comparison = when {
            kotlin.math.abs(delta) <= tolerance -> "Na meta"
            delta > 0L -> formatDuration(delta) + " acima da meta"
            else -> formatDuration(-delta) + " abaixo da meta"
        }
        val trend = forecast.trendSeconds?.let { seconds ->
            when {
                seconds <= -tolerance -> "Melhorando " + formatDuration(-seconds)
                seconds >= tolerance -> "Piorando " + formatDuration(seconds)
                else -> "Estável"
            }
        }
        val onSoft = Mo2Colors.OnRunningSoft
        val box = heroBox(Mo2Colors.RunningSoft)
        box.addView(label("Previsão para " + goalDistanceLabel(), onSoft, 14f, true))
        box.addView(label(formatDuration(forecast.predictedSeconds), onSoft, 44f, true).apply { includeFontPadding = false }, matchWrap(top = Mo2Spacing.Xs))
        val chips = LinearLayout(this)
        val good = delta <= tolerance
        chips.addView(workoutInfoChip(comparison, if (good) Mo2Colors.PrimarySoft else Mo2Colors.WarningSoft, if (good) Mo2Colors.OnPrimarySoft else Mo2Colors.OnWarningSoft))
        if (trend != null) chips.addView(workoutInfoChip(trend, surface, onSoft))
        box.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(chips)
        }, matchWrap(top = Mo2Spacing.Sm))
        box.addView(statTiles(listOf(
            formatPaceSeconds(paceSeconds).removeSuffix("/km") to "min/km",
            String.format(Locale("pt", "BR"), "%.1f", speed) to "km/h",
            forecast.confidence to "confiança",
        )), matchWrap(top = Mo2Spacing.Lg))
        val goal = lineRow("Meta", "Tocar para ajustar", null, lineValue(formatDuration(forecast.goalSeconds))) { showRunningGoalDialog() }
        goal.contentDescription = "Ajustar tempo alvo"
        box.addView(lineGroup(listOf(goal), surface).apply { getChildAt(0).background = rounded(surface, dp(20)) }, matchWrap(top = Mo2Spacing.Sm))
        return box
    }

    private fun showRunningGoalDialog() = showTargetTimeSheet()

    private fun showTargetTimeSheet() {
        val distance = goalTargetDistanceKm()
        val current = goalTargetSeconds()
        val sheet = sheet(Mo2ActionIcon.Target, "Tempo alvo", "Prova de " + goalDistanceLabel(), Mo2Tone.Running)
        val hours = stepper("Horas", (current / 3600L).toString(), 1.0, 0.0, 6.0, tone = Mo2Tone.Running)
        val minutes = stepper("Min", (current % 3600L / 60L).toString(), 1.0, 0.0, 59.0, tone = Mo2Tone.Running)
        val seconds = stepper("Seg", (current % 60L).toString(), 5.0, 0.0, 59.0, tone = Mo2Tone.Running)
        val fields = listOf(hours, minutes, seconds)
        fun total(): Long = ((hours.value ?: 0.0) * 3600.0 + (minutes.value ?: 0.0) * 60.0 + (seconds.value ?: 0.0)).roundToInt().toLong()
        val pace = lineValue("", Mo2Colors.OnRunningSoft)
        val speed = lineValue("", Mo2Colors.OnRunningSoft)
        fun refresh() {
            val value = total().coerceAtLeast(1L)
            pace.text = formatPaceSeconds((value / distance).roundToInt().toLong())
            speed.text = formatSpeed(distance / (value / 3600.0))
        }
        val row = LinearLayout(this)
        fields.forEachIndexed { index, field ->
            field.onChange = ::refresh
            row.addView(field, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = if (index == 0) 0 else dp(6) })
        }
        refresh()
        sheet.add(row)
        val result = LinearLayout(this)
        result.gravity = Gravity.CENTER
        result.setPadding(dp(Mo2Spacing.Lg), dp(14), dp(Mo2Spacing.Lg), dp(14))
        result.background = rounded(Mo2Colors.RunningSoft, dp(20))
        result.addView(pace, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        result.addView(speed, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        listOf(pace, speed).forEach { it.gravity = Gravity.CENTER }
        sheet.add(result, Mo2Spacing.Sm)
        sheet.actions(primaryAction("Salvar tempo") {
            val value = total()
            if (value !in 900L..21600L) {
                Toast.makeText(this, "Defina um tempo entre 15 minutos e 6 horas.", Toast.LENGTH_SHORT).show()
                return@primaryAction
            }
            prefs.edit().putLong("running_goal_5k_seconds", value).apply()
            sheet.dismiss()
            Toast.makeText(this, "Tempo alvo atualizado.", Toast.LENGTH_SHORT).show()
            render()
        })
        sheet.show()
    }

    private fun runningVoiceSettingsPanel(): View {
        val outer = LinearLayout(this)
        outer.orientation = LinearLayout.VERTICAL
        outer.addView(sectionTitle("Voz"))
        val tenSecondCue = runningVoiceCheckBox(
            "Aviso nos 10 segundos finais",
            prefs.getBoolean("running_voice_10_seconds", true),
        ) { checked ->
            prefs.edit().putBoolean("running_voice_10_seconds", checked).apply()
        }
        val enabled = runningVoiceCheckBox(
            "Avisos durante a corrida",
            isRunningVoiceEnabled(),
        ) { checked ->
            prefs.edit().putBoolean("running_voice_enabled", checked).apply()
            tenSecondCue.isEnabled = checked
            tenSecondCue.alpha = if (checked) 1f else 0.45f
            if (!checked) voiceCoach?.stop()
        }
        tenSecondCue.isEnabled = enabled.isChecked
        tenSecondCue.alpha = if (enabled.isChecked) 1f else 0.45f
        val test = lineRow("Testar voz", "", null, Mo2ActionIconView(this, Mo2ActionIcon.Play, Mo2Colors.Running).apply {
            layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)).apply { marginEnd = dp(Mo2Spacing.Md) }
        }) {
            when {
                !isRunningVoiceEnabled() -> Toast.makeText(this, "Ative os avisos de voz primeiro.", Toast.LENGTH_SHORT).show()
                !voiceCoachReady -> Toast.makeText(this, "A voz do Android ainda não está pronta.", Toast.LENGTH_SHORT).show()
                else -> speakRunCue("Comandos de voz ativos. Bom treino.", flush = true)
            }
        }
        outer.addView(lineGroup(listOf(enabled, tenSecondCue, test), surface))
        return outer
    }

    private fun runningVoiceCheckBox(
        text: String,
        checked: Boolean,
        onChanged: (Boolean) -> Unit,
    ): CompoundButton {
        val toggle = Switch(this)
        toggle.text = text
        toggle.isChecked = checked
        toggle.setTextColor(white)
        toggle.textSize = accessibleTextSize(16f)
        toggle.gravity = Gravity.CENTER_VERTICAL
        toggle.minHeight = dp(56)
        toggle.switchPadding = dp(Mo2Spacing.Md)
        val colors = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(green, Mo2Colors.Outline),
        )
        toggle.thumbTintList = colors
        toggle.trackTintList = colors
        toggle.layoutParams = matchWrap()
        toggle.setOnCheckedChangeListener { _, isChecked -> onChanged(isChecked) }
        return toggle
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
        box.addView(label(if (workout.isRace) "Pronto para a prova" else "Pronto para a esteira", Mo2Colors.Running, 13f, true))
        box.addView(label(workout.dayName + " · " + workout.title, white, 22f, true))
        box.addView(label(formatKm(totalRunDistance(workout)) + " · " + formatDuration(estimatedWorkoutSeconds(workout)), muted, 14f, false))
        box.addView(label("Plano de velocidade", muted, 13f, true))
        box.addView(label(treadmillSpeedPlan(workout), white, 15f, true))
        box.addView(label(
            if (workout.isRace) "Na rua, use o pace como referência principal. A tela fica ligada durante toda a prova." else
                "Use inclinação de 1% se estiver confortável. A tela fica ligada durante toda a sessão.",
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
            if (completed) "Concluído" else if (runningNow) "Em andamento" else "Iniciar corrida",
            green,
            onGreen,
        )
        start.isEnabled = !completed
        start.alpha = if (completed) 0.55f else 1f
        start.setOnClickListener {
            if (completed) Toast.makeText(this, "Corrida já concluída.", Toast.LENGTH_SHORT).show()
            else if (runningNow) Toast.makeText(this, "Corrida já está em andamento.", Toast.LENGTH_SHORT).show()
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
        if (scheduledDayFor(selected) == dayKey() && !selected.isRace && !isRunWorkoutCompleted(selected)) box.addView(runLoadPanel())

        val header = LinearLayout(this)
        header.gravity = Gravity.BOTTOM
        header.addView(sectionTitle("Esta semana"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(label("$completed de ${workouts.size} feitos", muted, 14f, false).apply {
            setPadding(0, 0, dp(Mo2Spacing.Xs), dp(Mo2Spacing.Md))
        })
        box.addView(header)

        val daysRow = LinearLayout(this)
        daysRow.orientation = LinearLayout.HORIZONTAL
        workouts.forEachIndexed { index, workout ->
            val done = isRunWorkoutCompleted(workout)
            val active = workout.id == selected.id
            val main = if (active) Mo2Colors.OnRunningSoft else white
            val day = LinearLayout(this)
            day.orientation = LinearLayout.VERTICAL
            day.gravity = Gravity.CENTER
            day.setPadding(dp(4), dp(10), dp(4), dp(10))
            day.background = rounded(if (active) Mo2Colors.RunningSoft else surface, dp(if (active) 28 else 16))
            val weekday = runningWeekdayShort(workout)
            day.addView(label(weekday, if (active) main else muted, 13f, true).apply { gravity = Gravity.CENTER })
            day.addView(label(runningScheduledDayNumber(workout), main, 19f, true).apply {
                gravity = Gravity.CENTER
                textSize = accessibleTextSize(20f)
            })
            if (done) {
                day.addView(Mo2ActionIconView(this, Mo2ActionIcon.Check, if (active) main else Mo2Colors.Running), LinearLayout.LayoutParams(dp(18), dp(18)))
            } else {
                day.addView(label(runningWorkoutShortLabel(workout), if (active) main else muted, 13f, false).apply {
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                })
            }
            day.contentDescription = weekday + ", " + workout.title + if (done) ", concluído" else ", pendente"
            day.isFocusable = true
            day.setOnClickListener { openRunningWorkoutDetail(workout) }
            daysRow.addView(day, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = if (index == 0) 0 else dp(Mo2Spacing.Xs)
            })
        }
        box.addView(daysRow)
        box.addView(
            Mo2WaveProgressView(this, progressPercent(completed, workouts.size), Mo2Colors.Running, Mo2Colors.RunningSoft),
            matchWrap(top = Mo2Spacing.Md),
        )
        box.addView(
            label(formatKm(distanceDone) + " de " + formatKm(distancePlanned), muted, 14f, false).apply {
                setPadding(dp(Mo2Spacing.Xs), dp(Mo2Spacing.Xs), 0, 0)
            },
        )

        box.addView(healthRunsPanel())
        box.addView(sectionTitle("Prova"))
        val group = LinearLayout(this)
        group.orientation = LinearLayout.VERTICAL
        group.addView(runningCycleHeaderPanel())
        group.addView(runningCompactForecastPanel())
        group.addView(runningLink("Plano da prova", "Aquecimento e ritmo por quilômetro", Mo2ActionIcon.Target) { showRacePacePlan() })
        group.addView(runningLink("Planejamento completo", "Semana " + currentRunningPlanWeek() + " de " + runningPlanWeekCount(), Mo2ActionIcon.Calendar) {
            prefs.edit().putBoolean("running_full_plan_open", true).apply()
            render()
        })
        group.addView(runningLink("Ajustes da corrida", "Meta, ritmo e comandos de voz", Mo2ActionIcon.Filter) {
            prefs.edit().putBoolean("running_settings_open", true).apply()
            render()
        })
        box.addView(styleSegments(group))
        return box
    }

    private fun runningLink(title: String, subtitle: String, icon: Mo2ActionIcon, onClick: () -> Unit): View {
        val row = Mo2Components.listItem(
            this, Mo2ActionIconView(this, icon, muted), surface2, title, subtitle, Mo2Components.chevron(this),
        )
        row.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, 6)
        row.isFocusable = true
        row.setOnClickListener { onClick() }
        return row
    }

    // --- Corridas do Conexao Saude ---

    private fun isImportedRun(log: JSONObject): Boolean = log.optString("source") == Mo2RunImport.Source

    private fun importedRunOrigin(log: JSONObject): String = Mo2RunImport.originName(log.optString("external_origin"))

    private fun healthRunsPanel(): View {
        val last = prefs.getLong("health_local_last_sync_ms", 0L)
        val connected = Mo2HealthAccess.granted(this)
        val subtitle = when {
            !Mo2HealthAccess.supported -> "Precisa do Android 14 ou mais novo"
            !connected -> "Do Strava, Google Health ou Samsung Health"
            healthSyncing -> "Buscando corridas…"
            last <= 0L -> "Toque para buscar"
            else -> "Última busca: " + (if (dayOf(last) == dayKey()) "hoje" else formatDayForDisplay(dayOf(last))) +
                " às " + SimpleDateFormat("HH:mm", Locale.US).format(Date(last))
        }
        val row = lineRow(
            if (connected) "Buscar corridas" else "Importar corridas", subtitle,
            iconCircle(Mo2ActionIcon.Import, Mo2Tone.Running), Mo2Components.chevron(this),
        ) { if (connected) importHealthRuns(asked = true) else showHealthConnectSheet() }
        return lineGroup(listOf(row), surface).apply { layoutParams = matchWrap(top = Mo2Spacing.Lg) }
    }

    private fun dayOf(millis: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

    private fun showHealthConnectSheet() {
        val sheet = sheet(Mo2ActionIcon.Import, "Importar corridas", "Pelo Conexão Saúde do Android", Mo2Tone.Running)
        if (!Mo2HealthAccess.supported) {
            sheet.add(label("A importação usa o Conexão Saúde, que faz parte do Android 14 em diante. Neste celular, registre a corrida pelo histórico.", muted, 16f, false))
            sheet.actions(primaryAction("Entendi") { sheet.dismiss() })
            sheet.show()
            return
        }
        sheet.add(label("O app lê distância e tempo das corridas gravadas por outros apps e liga cada uma ao treino do dia.", muted, 16f, false))
        sheet.add(stravaSteps(), Mo2Spacing.Md)
        sheet.add(lineGroup(listOf(lineRow("Privacidade", "O que é lido e onde fica", null, Mo2Components.chevron(this)) {
            startActivity(Intent(this, Mo2HealthPrivacyActivity::class.java))
        })), Mo2Spacing.Sm)
        sheet.actions(primaryAction("Conectar") {
            sheet.dismiss()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                requestPermissions(Mo2HealthAccess.permissions, HEALTH_REQUEST_CODE)
            }
        }, tonalAction("Agora não") { sheet.dismiss() })
        sheet.show()
    }

    private fun stravaSteps(): View = lineGroup(listOf(
        lineRow("1. Ligue o Strava ao Conexão Saúde", "No Strava: Você, Configurações, Gerenciar aplicativos e dispositivos, Conexão Saúde"),
        lineRow("2. Corra e salve no Strava", "Ele envia só atividades com GPS"),
        lineRow("3. Abra o Mo² LOG", "A corrida entra sozinha ou pelo botão Buscar corridas"),
    ))

    private fun onHealthPermissionResult(results: IntArray) {
        if (Mo2HealthAccess.granted(this)) {
            importHealthRuns(asked = true)
            return
        }
        // Uma lista vazia e um pedido interrompido, como ao girar a tela: nao houve resposta.
        if (results.isEmpty()) return
        val sheet = sheet(Mo2ActionIcon.Warning, "Sem permissão", "O app não consegue ler as corridas", Mo2Tone.Warning)
        sheet.add(label("Libere Exercício e Distância para o Mo² LOG no Conexão Saúde. Depois de duas recusas o Android não pergunta mais, e a liberação é feita por lá.", muted, 16f, false))
        sheet.actions(primaryAction("Abrir Conexão Saúde") {
            sheet.dismiss()
            openHealthSettings()
        }, tonalAction("Fechar") { sheet.dismiss() })
        sheet.show()
    }

    private fun openHealthSettings() {
        try {
            startActivity(Intent("android.health.connect.action.HEALTH_HOME_SETTINGS"))
        } catch (_: Exception) {
            Toast.makeText(this, "Abra Configurações e procure por Conexão Saúde.", Toast.LENGTH_LONG).show()
        }
    }

    /** @param asked a pessoa tocou no botao; sem isso, a busca so aparece quando traz uma corrida nova. */
    private fun importHealthRuns(asked: Boolean) {
        if (isDestroyed || cloudGate != CloudGate.Open || healthSyncing || !Mo2HealthAccess.granted(this)) return
        // Durante a corrida guiada, uma importacao poderia tomar o lugar do treino em andamento.
        if (activeRunningWorkout() != null) return
        healthSyncPending = false
        healthSyncing = true
        if (asked) render()
        healthExecutor.execute {
            val runs = runCatching { Mo2HealthConnect(applicationContext).recentRuns() }
            cloudHandler.post {
                if (isDestroyed) return@post
                healthSyncing = false
                runs.onSuccess { onHealthRunsRead(it, asked) }.onFailure { error ->
                    Log.w("Mo2Health", "Falha ao ler o Conexao Saude", error)
                    if (asked) {
                        render()
                        Toast.makeText(this, "Não foi possível ler o Conexão Saúde agora. Tente de novo.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun onHealthRunsRead(runs: List<Mo2HealthRun>, asked: Boolean) {
        if (activeRunningWorkout() != null) return
        prefs.edit().putLong("health_local_last_sync_ms", System.currentTimeMillis()).apply()
        val imported = saveHealthRuns(runs)
        val quiet = !asked && currentTab in setOf("workout", "plan_editor")
        if (asked || (imported.isNotEmpty() && !quiet)) render()
        when {
            imported.isEmpty() -> if (asked) showNoNewRuns(runs.isEmpty())
            quiet -> Toast.makeText(this, if (imported.size == 1) "1 corrida importada." else "${imported.size} corridas importadas.", Toast.LENGTH_LONG).show()
            imported.size == 1 -> showRunningWorkoutSummary(imported.first())
            else -> showImportedRuns(imported)
        }
    }

    /** Devolve as corridas que passaram a existir ou a ter numeros reais, da mais nova para a mais antiga. */
    private fun saveHealthRuns(runs: List<Mo2HealthRun>): List<JSONObject> {
        val logs = runLogs()
        val planned = runningPlan.map { workout -> Mo2PlannedRun(workout.id, scheduledDayFor(workout), totalRunDistance(dayRun(workout))) }
        val steps = Mo2RunImport.steps(logs, runs, planned, ignoredRuns())
        if (steps.isEmpty()) return emptyList()
        val items = (0 until logs.length()).map(logs::getJSONObject).toMutableList()
        val imported = mutableListOf<JSONObject>()
        steps.forEach { step ->
            val run = step.run
            when (step) {
                is Mo2RunImportStep.Update -> {
                    val log = items[step.logIndex]
                    Mo2RunImport.writeMeasures(log, run, weekKeyForDay(run.day))
                    if (log.optString("notes") == "Marcado como concluído sem iniciar pelo app.") log.put("notes", "")
                    if (step.measured) imported += log
                }
                is Mo2RunImportStep.Add -> {
                    val log = JSONObject().put("id", UUID.randomUUID().toString()).put("notes", "")
                    Mo2RunImport.writeMeasures(log, run, weekKeyForDay(run.day))
                    linkRun(log, step.workoutId?.let(::runningWorkoutById))
                    items += log
                    imported += log
                }
            }
        }
        // Previsao e coach leem as ultimas da lista como as mais recentes.
        val sorted = JSONArray()
        items.sortedBy { it.optString("day") + it.optString("time") }.forEach(sorted::put)
        prefs.edit().putString("run_logs", sorted.toString()).apply()
        return imported.sortedByDescending { it.optString("day") + it.optString("time") }
    }

    private fun linkRun(log: JSONObject, workout: RunningWorkout?) {
        if (workout != null) {
            putPlannedRun(log, workout)
            return
        }
        listOf("run_workout_id", "cycle_id", "plan_week", "scheduled_day", "is_race", "race_day", "target_distance_km").forEach(log::remove)
        log.put("workout_title", log.optString("external_title").ifBlank { "Corrida livre" })
    }

    private fun ignoredRuns(): List<LongRange> {
        val saved = safeArray("health_ignored_runs")
        return (0 until saved.length()).mapNotNull { index ->
            saved.optJSONObject(index)?.let { it.optLong("start")..it.optLong("end") }
        }
    }

    /** Sem isto, a corrida excluida voltaria na proxima busca. */
    private fun ignoreDeletedRun(log: JSONObject) {
        val interval = Mo2RunImport.interval(log) ?: return
        val kept = JSONArray()
        (ignoredRuns() + listOf(interval)).takeLast(MAX_IGNORED_RUNS).forEach { range ->
            kept.put(JSONObject().put("start", range.first).put("end", range.last))
        }
        prefs.edit().putString("health_ignored_runs", kept.toString()).apply()
    }

    private fun showNoNewRuns(nothingRead: Boolean) {
        val sheet = sheet(
            Mo2ActionIcon.Import, "Nenhuma corrida nova",
            if (nothingRead) "O Conexão Saúde não tem corridas recentes" else "O histórico já está em dia", Mo2Tone.Running,
        )
        sheet.add(label("Se falta uma corrida do Strava, confira se ele está ligado ao Conexão Saúde e abra o Strava uma vez para ele enviar.", muted, 16f, false))
        sheet.add(stravaSteps(), Mo2Spacing.Md)
        sheet.actions(primaryAction("Fechar") { sheet.dismiss() }, tonalAction("Conexão Saúde") {
            sheet.dismiss()
            openHealthSettings()
        })
        sheet.show()
    }

    private fun showImportedRuns(logs: List<JSONObject>) {
        val sheet = sheet(Mo2ActionIcon.Check, "${logs.size} corridas importadas", "Toque para ver ou trocar o treino", Mo2Tone.Running)
        sheet.add(lineGroup(logs.map { log ->
            lineRow(
                formatKm(log.optDouble("distance")) + " em " + log.optString("duration"),
                historyDateTime(log.optString("day"), log.optString("time")) + "\n" +
                    if (log.optString("run_workout_id").isBlank()) "Corrida livre" else "Treino: " + runLogTitle(log),
                null, Mo2Components.chevron(this),
            ) {
                sheet.dismiss()
                showRunningWorkoutSummary(log)
            }
        }))
        sheet.actions(primaryAction("Pronto") { sheet.dismiss() })
        sheet.show()
    }

    private fun showRunLinkSheet(log: JSONObject) {
        val day = log.optString("day")
        val current = log.optString("run_workout_id")
        val options = runningPlan
            .map { workout -> workout to (signedDaysBetween(day, scheduledDayFor(workout)) ?: Long.MAX_VALUE) }
            .filter { (workout, days) -> workout.id == current || (days in -7L..7L && !isRunWorkoutCompleted(workout)) }
            .sortedBy { (_, days) -> kotlin.math.abs(days) }
            .map { it.first }
        val sheet = sheet(
            Mo2ActionIcon.Swap, "Qual treino foi este?",
            formatKm(log.optDouble("distance")) + " · " + historyDateTime(day, log.optString("time")), Mo2Tone.Running,
        )
        fun option(title: String, subtitle: String, selected: Boolean, workout: RunningWorkout?): View = lineRow(
            title, subtitle, null,
            if (selected) Mo2ActionIconView(this, Mo2ActionIcon.Check, Mo2Colors.Running).apply {
                layoutParams = LinearLayout.LayoutParams(dp(24), dp(24))
            } else null,
        ) {
            sheet.dismiss()
            updateRunLink(log.optString("id"), workout)
        }
        sheet.add(lineGroup(options.map { workout ->
            option(workout.title, runningDayLabel(workout) + " · " + formatKm(totalRunDistance(workout)), workout.id == current, workout)
        } + option("Corrida livre", "Entra no histórico sem marcar treino do plano", current.isBlank(), null)))
        sheet.actions(tonalAction("Cancelar") { sheet.dismiss() })
        sheet.show()
    }

    private fun updateRunLink(logId: String, workout: RunningWorkout?) {
        val logs = runLogs()
        val log = (0 until logs.length()).map(logs::getJSONObject).firstOrNull { it.optString("id") == logId }
        if (log == null) {
            Toast.makeText(this, "Corrida não encontrada no histórico.", Toast.LENGTH_SHORT).show()
            return
        }
        linkRun(log, workout)
        prefs.edit().putString("run_logs", logs.toString()).apply()
        Toast.makeText(this, if (workout == null) "Corrida livre." else "Ligada a " + workout.title + ".", Toast.LENGTH_SHORT).show()
        render()
    }

    // --- Plano da prova ---

    private fun showRacePacePlan() {
        val distance = goalTargetDistanceKm()
        val target = goalTargetSeconds()
        val splits = Mo2RacePacePlan.splits(distance, target)
        val average = Mo2RaceForecastRules.paceSeconds(target, distance)
        val sheet = sheet(Mo2ActionIcon.Target, "Plano da prova", goalTitle() + " · " + goalRaceDayMonth(), Mo2Tone.Running)
        val hero = heroBox(Mo2Colors.RunningSoft)
        hero.addView(statTiles(listOf(
            goalDistanceLabel().removeSuffix(" km") to "km",
            formatDuration(target) to "meta",
            formatPaceSeconds(average).removeSuffix("/km") to "min/km",
        )))
        sheet.add(hero)
        val forecast = runningRaceForecast()
        if (forecast.usesMeasuredRuns && forecast.predictedSeconds > target) {
            val pace = formatPaceSeconds(Mo2RaceForecastRules.paceSeconds(forecast.predictedSeconds, distance))
            sheet.add(label(
                "Hoje a sua projeção é " + formatDuration(forecast.predictedSeconds) + ", ou " + pace +
                    ". Se ela não chegar perto da meta até a prova, largue nesse ritmo.",
                Mo2Colors.Warning, 14f, false,
            ), Mo2Spacing.Sm)
        }
        sheet.section("Aquecimento")
        sheet.add(lineGroup(listOf(
            lineRow("25 min antes", "10 min de trote bem leve"),
            lineRow("15 min antes", "3 acelerações de 20 s, andando 1 min entre elas"),
            lineRow("5 min antes", "Pare de correr e vá para a largada"),
        )), Mo2Spacing.Sm)
        sheet.section("Ritmo por quilômetro")
        sheet.add(label("Segure o começo, assente no meio e acelere no fim. O tempo à direita é o do relógio ao completar o trecho.", muted, 14f, false), Mo2Spacing.Xs)
        sheet.add(lineGroup(splits.map { split ->
            lineRow(
                "Km " + Mo2RaceForecastRules.distanceLabel(split.endKm).removeSuffix(" km"),
                formatPaceSeconds(split.paceSecondsPerKm), null, lineValue(formatDuration(split.elapsedSeconds)),
            )
        }), Mo2Spacing.Sm)
        sheet.actions(primaryAction("Fechar") { sheet.dismiss() })
        sheet.show()
    }

    private fun runningNextWorkoutCard(workout: RunningWorkout): View {
        val completed = isRunWorkoutCompleted(workout)
        val day = if (scheduledDayFor(workout) == dayKey()) "Hoje" else runningDayLabel(workout)
        val box = runningHero(workout, if (completed) "Concluído" else day, null)
        val actions = LinearLayout(this)
        actions.gravity = Gravity.CENTER_VERTICAL
        actions.addView(primaryAction(if (completed) "Ver treino concluído" else "Iniciar treino") {
            if (completed) openRunningWorkoutDetail(workout) else startRunningWorkout(workout)
        }, LinearLayout.LayoutParams(0, dp(56), 1f))
        if (!completed) {
            val detail = workoutIconButton(Mo2ActionIcon.ChevronRight, Mo2Colors.OnRunningSoft, surface, "Ver detalhes")
            detail.setOnClickListener { openRunningWorkoutDetail(workout) }
            actions.addView(detail, LinearLayout.LayoutParams(dp(56), dp(56)).apply { marginStart = dp(Mo2Spacing.Sm) })
        }
        box.addView(actions, matchWrap(top = Mo2Spacing.Lg))
        box.setOnClickListener { openRunningWorkoutDetail(workout) }
        return box
    }

    /** Resumo visual de uma corrida: quando, o que, quanto e o desenho das etapas. */
    private fun runningHero(workout: RunningWorkout, day: String, menu: View?): LinearLayout {
        val onSoft = Mo2Colors.OnRunningSoft
        val box = heroBox(Mo2Colors.RunningSoft)
        val top = LinearLayout(this)
        top.gravity = Gravity.CENTER_VERTICAL
        top.addView(workoutInfoChip(day, surface, onSoft))
        if (menu == null || !isTightLayout()) top.addView(workoutInfoChip(runningWorkoutEffortLabel(workout), surface, onSoft))
        if (menu != null) {
            top.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            top.addView(menu, LinearLayout.LayoutParams(dp(48), dp(48)))
        }
        box.addView(top)
        box.addView(label(workout.title, onSoft, 26f, true), matchWrap(top = Mo2Spacing.Md))
        val numbers = LinearLayout(this)
        numbers.gravity = Gravity.BOTTOM
        fun number(value: String, unit: String, start: Int) {
            numbers.addView(label(value, onSoft, 40f, true).apply { includeFontPadding = false },
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(start) })
            numbers.addView(label(unit, onSoft, 16f, true).apply { setPadding(dp(6), 0, 0, dp(4)) })
        }
        number(formatKm(totalRunDistance(workout)).removeSuffix(" km"), "km", 0)
        number((estimatedWorkoutSeconds(workout) / 60L).coerceAtLeast(1L).toString(), "min", 24)
        numbers.contentDescription = runningWorkoutMeta(workout)
        box.addView(numbers, matchWrap(top = Mo2Spacing.Sm))
        box.addView(stageStrip(workout))
        return box
    }

    private fun runningCompactForecastPanel(): View {
        val forecast = runningRaceForecast()
        return runningLink(
            "Projeção de " + formatDuration(forecast.predictedSeconds),
            "Meta de " + formatDuration(forecast.goalSeconds) + " nos " + goalDistanceLabel(),
            Mo2ActionIcon.Chart,
        ) {
            prefs.edit().putBoolean("running_settings_open", true).apply()
            requestedSection = "forecast"
            render()
        }
    }

    private fun runningWorkoutDetailScreen(workout: RunningWorkout): View {
        val screen = LinearLayout(this)
        screen.orientation = LinearLayout.VERTICAL
        screen.addView(runningSubpageHeader(
            title = "Detalhe do treino",
            subtitle = runningDayLabel(workout),
        ) {
            prefs.edit().putBoolean("running_detail_open", false).apply()
            render()
        })

        val more = workoutIconButton(Mo2ActionIcon.More, Mo2Colors.OnRunningSoft, surface, "Mais opções do treino")
        more.setOnClickListener { showRunningWorkoutMenu(more, workout) }
        val stages = workout.stages.size.toString() + if (workout.stages.size == 1) " etapa" else " etapas"
        screen.addView(runningHero(workout, stages, more))
        val goal = lineRow(workout.focus, workout.description, iconCircle(Mo2ActionIcon.Target, Mo2Tone.Running))
        ((goal.getChildAt(1) as LinearLayout).getChildAt(1) as? TextView)?.let { detail ->
            detail.maxLines = 2
            detail.ellipsize = TextUtils.TruncateAt.END
            goal.isFocusable = true
            goal.contentDescription = workout.focus + ". " + workout.description
            goal.setOnClickListener { detail.maxLines = if (detail.maxLines == 2) 20 else 2 }
        }
        screen.addView(lineGroup(listOf(goal), surface))

        if (workout.isRace) screen.addView(lineGroup(listOf(lineRow(
            "Plano da prova", "Aquecimento e ritmo por quilômetro",
            iconCircle(Mo2ActionIcon.Chart, Mo2Tone.Running), Mo2Components.chevron(this),
        ) { showRacePacePlan() }), surface), matchWrap(top = Mo2Spacing.Sm))
        screen.addView(runningStructuredStagesPanel(workout))

        val edit = workoutIconButton(Mo2ActionIcon.Edit, white, surface2, "Reagendar corrida")
        edit.setOnClickListener { showRescheduleRunningWorkoutDialog(workout) }
        edit.layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        val schedule = LinearLayout(this)
        schedule.orientation = LinearLayout.VERTICAL
        schedule.layoutParams = matchWrap(top = Mo2Spacing.Md, bottom = Mo2Spacing.Sm)
        schedule.addView(Mo2Components.listItem(
            this,
            Mo2ActionIconView(this, Mo2ActionIcon.Calendar, Mo2Colors.OnRunningSoft),
            Mo2Colors.RunningSoft,
            runningDayLabel(workout),
            "Data agendada",
            edit,
        ))
        screen.addView(styleSegments(schedule))

        val completed = isRunWorkoutCompleted(workout)
        val start = actionButton(if (completed) "Treino concluído" else "Iniciar treino", if (completed) surface2 else green, if (completed) green else onGreen)
        start.isEnabled = !completed
        start.setOnClickListener { if (!completed) startRunningWorkout(workout) }
        screen.addView(buttonParams(start))
        if (!completed) {
            val done = actionButton("Marcar como concluído", surface2, white)
            done.setOnClickListener { saveRunCompletion(workout, true) }
            screen.addView(buttonParams(done))
        }
        return screen
    }

    private fun runningStructuredStagesPanel(workout: RunningWorkout): View {
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("Etapas", white, 20f, true))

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
            append(" · ")
            append(formatSpeed(hard.speedKmh))
            append(" · ")
            append(formatPaceForSpeed(hard.speedKmh))
            if (recoveries.isNotEmpty()) {
                val recovery = recoveries.first()
                append("\nRecuperação entre repetições: ")
                append(formatKm(recovery.distanceKm))
                append(" a ")
                append(formatSpeed(recovery.speedKmh))
                append(" · ")
                append(recoveries.size)
                append(if (recoveries.size == 1) " intervalo" else " intervalos")
            }
        }
        box.addView(runningStagePresentationRow(
            "x" + hardIndices.size,
            if (hard.title.startsWith("Aceleracao", true)) "Bloco de acelerações" else "Bloco intervalado",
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
        val markerView = label(marker, Mo2Colors.OnRunningSoft, 14f, true)
        markerView.gravity = Gravity.CENTER
        markerView.background = rounded(Mo2Colors.RunningSoft, dp(Mo2Radius.Pill))
        row.addView(markerView, LinearLayout.LayoutParams(dp(44), dp(44)))
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(Mo2Spacing.Md), 0, 0, 0)
        content.addView(label(title, white, 16f, true))
        if (showStageMetrics) {
            content.addView(label(
                formatKm(stage.distanceKm) + " · " + formatSpeed(stage.speedKmh) + " · " + formatPaceForSpeed(stage.speedKmh),
                muted,
                14f,
                false,
            ))
        }
        content.addView(label(detail, muted, 14f, false))
        row.addView(content, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        return row
    }

    private fun showAllRunningStagesDialog(workout: RunningWorkout) {
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Md))
        content.addView(label("Todas as etapas", Mo2Colors.Running, 13f, true))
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
        screen.addView(runningSubpageHeader("Ajustes da corrida", "Meta, ritmo e voz") {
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
        screen.addView(lineGroup(listOf(lineRow(
            "Histórico de corridas", "",
            iconCircle(Mo2ActionIcon.History, Mo2Tone.Running, 44), Mo2Components.chevron(this),
        ) { switchTab("history") }), surface), matchWrap(top = Mo2Spacing.Lg))
        return screen
    }

    private fun runningSubpageHeader(title: String, subtitle: String, onBack: () -> Unit): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(0, 0, 0, dp(Mo2Spacing.Lg))
        val back = workoutIconButton(Mo2ActionIcon.Back, white, surface, "Voltar para Corrida")
        back.setOnClickListener { onBack() }
        box.addView(back, LinearLayout.LayoutParams(dp(48), dp(48)))
        box.addView(screenTitle(title), matchWrap(top = Mo2Spacing.Md).apply { marginStart = dp(Mo2Spacing.Xs) })
        box.addView(label(subtitle, muted, 14f, false), matchWrap(top = Mo2Spacing.Xs).apply { marginStart = dp(Mo2Spacing.Xs) })
        return box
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
        return weekdayShortNames()[(dayIndexFor(scheduledDayFor(workout)) ?: workout.dayIndex).coerceIn(1, 7) - 1]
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
        titleBox.addView(label(workout.dayName + " · " + workout.title, if (completed) green else white, 17f, true))
        titleBox.addView(label(formatKm(totalRunDistance(workout)) + " · " + formatDuration(estimatedWorkoutSeconds(workout)) + " · " + runningStageSummary(workout), muted, 13f, false))
        titleBox.addView(label("Agendado: " + formatDayForDisplay(scheduledDay) + if (overdue) " · atrasado" else "", if (overdue) amber else muted, 13f, overdue))
        top.addView(titleBox, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(Mo2Components.badge(
            this,
            if (workout.isRace) "Prova" else if (completed) "Feito" else if (active) "Rodando" else if (expanded) "Aberto" else "Pendente",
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
                stageRow.addView(label("Etapa " + (index + 1) + " · " + stage.title, white, 13f, true))
                stageRow.addView(label(
                    formatKm(stage.distanceKm) + " · " + formatSpeed(stage.speedKmh) + " · " +
                        formatPaceForSpeed(stage.speedKmh) + " · " + stage.note,
                    muted,
                    13f,
                    false,
                ))
                stageRow.addView(label(
                    "Próxima: " + (workout.stages.getOrNull(index + 1)?.let(::stageCue) ?: "fim do treino"),
                    muted,
                    13f,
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

            val done = actionButton(if (completed) "Concluído" else "Marcar concluído", surface2, if (completed) green else white)
            done.isEnabled = !completed
            done.alpha = if (completed) 0.65f else 1f
            done.setOnClickListener { if (!completed) saveRunCompletion(workout, true) }
            row.addView(done, LinearLayout.LayoutParams(0, dp(56), 1f))
            item.addView(spacedRow(row))
        }
        return item
    }

    private fun showRescheduleRunningWorkoutDialog(workout: RunningWorkout) {
        val current = scheduledDayFor(workout)
        val sheet = sheet(Mo2ActionIcon.Calendar, "Reagendar", workout.title, Mo2Tone.Running)
        val chosen = label("", white, 19f, true)
        fun show(day: String) {
            chosen.text = runCatching {
                SimpleDateFormat("EEEE, d 'de' MMMM", Locale("pt", "BR")).format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day)!!)
            }.getOrDefault(day).replaceFirstChar { it.uppercase() }
        }
        val picker = Mo2MonthPickerView(this, ::label, current, Mo2Tone.Running, ::show)
        show(current)
        sheet.add(chosen.apply { setPadding(dp(Mo2Spacing.Xs), 0, 0, 0) })
        sheet.add(picker, Mo2Spacing.Sm)
        val moved = safeObject("running_schedule_overrides").has(workout.id)
        sheet.actions(
            primaryAction("Salvar data") {
                rescheduleRunningWorkout(workout, picker.day)
                sheet.dismiss()
            },
            if (moved) tonalAction("Data original") {
                clearRunningWorkoutSchedule(workout)
                sheet.dismiss()
            } else null,
        )
        sheet.show()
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
        check.contentDescription = if (completed) "Treino de corrida concluído" else "Treino de corrida pendente"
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
        return workout.stages.size.toString() + " etapas" + if (hardStages > 0) " · " + hardStages + " fortes" else ""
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
            runningPlanWeekCount().toString() + " semanas até a prova de " + goalDistanceLabel(),
        ) {
            prefs.edit().putBoolean("running_full_plan_open", false).apply()
            render()
        })

        val summary = card(surface3)
        summary.orientation = LinearLayout.HORIZONTAL
        summary.gravity = Gravity.CENTER_VERTICAL
        val summaryText = LinearLayout(this)
        summaryText.orientation = LinearLayout.VERTICAL
        summaryText.addView(label("De " + formatDayForDisplay(goalStartDay()) + " a " + goalRaceDayMonth(), white, 16f, true))
        summaryText.addView(label(runningPlan.size.toString() + " sessões planejadas", muted, 13f, false))
        summary.addView(summaryText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        summary.addView(Mo2Components.badge(this, goalDistanceLabel(), true))
        screen.addView(summary)

        val expandedWeek = prefs.getInt("running_plan_expanded_week", currentRunningPlanWeek())
        runningPlan.groupBy { it.week }.forEach { entry ->
            val week = entry.key
            val weekWorkouts = entry.value.filterNot { it.isRace }
            val expanded = week == expandedWeek
            val current = week == currentRunningPlanWeek()
            val weekCard = card(surface3)
            weekCard.orientation = LinearLayout.VERTICAL
            (weekCard.layoutParams as LinearLayout.LayoutParams).setMargins(0, dp(3), 0, dp(3))
            weekCard.background = rounded(surface3, dp(24))
            val header = LinearLayout(this)
            header.orientation = LinearLayout.HORIZONTAL
            header.gravity = Gravity.CENTER_VERTICAL
            val headerText = LinearLayout(this)
            headerText.orientation = LinearLayout.VERTICAL
            headerText.addView(label("Semana $week" + if (current) ", atual" else "", if (current) Mo2Colors.Running else white, 16f, true))
            val firstDay = weekWorkouts.minOfOrNull { scheduledDayFor(it) }.orEmpty()
            val lastDay = weekWorkouts.maxOfOrNull { scheduledDayFor(it) }.orEmpty()
            headerText.addView(label(
                formatDayForDisplay(firstDay) + " a " + formatDayForDisplay(lastDay) + " · " + weekWorkouts.size + " treinos",
                muted,
                13f,
                false,
            ))
            header.addView(headerText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            header.addView(Mo2Components.chevron(this).apply { rotation = if (expanded) 270f else 90f })
            header.minimumHeight = dp(48)
            header.isFocusable = true
            header.contentDescription = "Semana $week, " + if (expanded) "aberta" else "fechada"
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
            val raceCard = card(Mo2Colors.PrimarySoft)
            raceCard.orientation = LinearLayout.VERTICAL
            raceCard.addView(label(weekdayNameForDay(goalRaceDay()) + ", " + goalRaceDayMonth(), Mo2Colors.OnPrimarySoft, 14f, true))
            raceCard.addView(label("Prova de " + goalDistanceLabel(), Mo2Colors.OnPrimarySoft, 26f, true))
            raceCard.addView(label("Meta " + formatDuration(goalTargetSeconds()), Mo2Colors.OnPrimarySoft, 14f, false))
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
        date.background = rounded(Mo2Colors.RunningSoft, dp(16))
        date.addView(label(runningScheduledDayNumber(workout), Mo2Colors.OnRunningSoft, 16f, true).apply { gravity = Gravity.CENTER })
        date.addView(label(scheduledDayFor(workout).substring(5, 7), Mo2Colors.OnRunningSoft, 13f, true).apply { gravity = Gravity.CENTER })
        row.addView(date, LinearLayout.LayoutParams(dp(48), dp(56)))
        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        text.setPadding(dp(Mo2Spacing.Md), 0, 0, 0)
        text.addView(label(workout.title, white, 16f, true))
        text.addView(label(
            formatKm(totalRunDistance(workout)) + " · " + formatDuration(estimatedWorkoutSeconds(workout)),
            muted,
            14f,
            false,
        ))
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(Mo2ActionIconView(this, if (isRunWorkoutCompleted(workout)) Mo2ActionIcon.Check else Mo2ActionIcon.ChevronRight, if (isRunWorkoutCompleted(workout)) green else muted), LinearLayout.LayoutParams(dp(22), dp(22)))
        row.setOnClickListener { openRunningWorkoutDetail(workout) }
        return row
    }

    private fun runningHistoryPanel(): View {
        val history = card()
        history.orientation = LinearLayout.VERTICAL
        history.addView(label("Corridas recentes", green, 13f, true))
        val runs = runLogs()
        if (runs.length() == 0) history.addView(label("Nenhuma corrida salva ainda.", muted, 15f, false))
        for (i in runs.length() - 1 downTo max(0, runs.length() - 6)) {
            val item = runs.getJSONObject(i)
            val title = item.optString("workout_title", "Corrida")
            val source = if (isImportedRun(item)) importedRunOrigin(item) else if (item.optBoolean("manual", false)) "manual" else "app"
            history.addView(label(item.optString("day") + " " + item.optString("time") + " · " + title + " · " + item.optDouble("distance") + " km · " + item.optString("duration") + " · " + source, white, 14f, false))
        }
        return history
    }

    private fun activeRunPanel(workout: RunningWorkout): View {
        val screen = LinearLayout(this)
        screen.orientation = LinearLayout.VERTICAL

        val header = LinearLayout(this)
        header.gravity = Gravity.CENTER_VERTICAL
        header.setPadding(dp(Mo2Spacing.Xs), dp(Mo2Spacing.Xs), 0, dp(Mo2Spacing.Sm))
        val headerText = LinearLayout(this)
        headerText.orientation = LinearLayout.VERTICAL
        runningSessionSubtitleText = label("", Mo2Colors.Running, 16f, true)
        runningSessionTitleText = label(workout.title, white, 19f, true).apply {
            textSize = accessibleTextSize(20f)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        headerText.addView(runningSessionSubtitleText)
        headerText.addView(runningSessionTitleText)
        runningSessionHeader = headerText
        header.addView(headerText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        // Com a corrida pausada, o cabecalho vira um aviso tonal com o estado e a etapa.
        val pausedHeader = LinearLayout(this)
        pausedHeader.gravity = Gravity.CENTER_VERTICAL
        pausedHeader.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Md))
        pausedHeader.background = rounded(Mo2Colors.WarningSoft, dp(28))
        val pausedIcon = FrameLayout(this)
        pausedIcon.background = rounded(surface, dp(Mo2Radius.Pill))
        pausedIcon.addView(Mo2ActionIconView(this, Mo2ActionIcon.Pause, Mo2Colors.Warning), FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
        pausedHeader.addView(pausedIcon, LinearLayout.LayoutParams(dp(40), dp(40)))
        val pausedTexts = LinearLayout(this)
        pausedTexts.orientation = LinearLayout.VERTICAL
        pausedTexts.addView(label(if (isTightLayout()) "Pausada" else "Corrida pausada", Mo2Colors.OnWarningSoft, 19f, true))
        runningPausedStageText = label("", Mo2Colors.OnWarningSoft, 14f, false).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        pausedTexts.addView(runningPausedStageText)
        pausedHeader.addView(pausedTexts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(Mo2Spacing.Md) })
        pausedHeader.visibility = View.GONE
        runningPausedHeader = pausedHeader
        header.addView(pausedHeader, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(Mo2Spacing.Sm) })
        val voiceOn = isRunningVoiceEnabled()
        val voice = workoutIconButton(
            Mo2ActionIcon.Voice,
            if (voiceOn) Mo2Colors.OnRunningSoft else muted,
            if (voiceOn) Mo2Colors.RunningSoft else surface2,
            if (voiceOn) "Avisos de voz ligados, opções" else "Avisos de voz desligados, opções",
        )
        voice.setOnClickListener { showActiveRunVoiceMenu(voice, workout) }
        header.addView(voice, LinearLayout.LayoutParams(dp(48), dp(48)))
        screen.addView(header)

        val countdownGroup = LinearLayout(this)
        countdownGroup.orientation = LinearLayout.VERTICAL
        val countdownCard = heroBox(Mo2Colors.RunningSoft)
        countdownCard.gravity = Gravity.CENTER
        countdownCard.setPadding(dp(18), dp(28), dp(18), dp(28))
        val countdownRing = FrameLayout(this)
        runningCountdownRing = Mo2ProgressRingView(this, Mo2Colors.Running, surface, 13, wavy = true)
        countdownRing.addView(runningCountdownRing, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        val countdownCenter = LinearLayout(this)
        countdownCenter.orientation = LinearLayout.VERTICAL
        countdownCenter.gravity = Gravity.CENTER
        countdownCenter.addView(label("Começa em", Mo2Colors.OnRunningSoft, 16f, true).apply { gravity = Gravity.CENTER })
        runningCountdownText = label("", Mo2Colors.OnRunningSoft, 96f, true).apply {
            gravity = Gravity.CENTER
            fontFeatureSettings = "tnum"
            includeFontPadding = false
        }
        countdownCenter.addView(runningCountdownText)
        countdownRing.addView(countdownCenter, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        val countdownSize = minOf(272, (resources.displayMetrics.widthPixels / resources.displayMetrics.density).roundToInt() - 110)
        countdownCard.addView(countdownRing, LinearLayout.LayoutParams(dp(countdownSize), dp(countdownSize)))
        countdownGroup.addView(countdownCard)
        workout.stages.firstOrNull()?.let { first ->
            val card = heroBox(surface)
            card.addView(lineRow("Ajuste a esteira", first.title, iconCircle(Mo2ActionIcon.Filter, Mo2Tone.Running, 44)))
            card.addView(statTiles(listOf(
                formatSpeed(first.speedKmh).removeSuffix(" km/h") to "km/h",
                formatKm(first.distanceKm).removeSuffix(" km") to "km",
                formatPaceForSpeed(first.speedKmh).removeSuffix("/km") to "min/km",
            ), surface2), matchWrap(top = Mo2Spacing.Lg))
            countdownGroup.addView(card)
        }
        val cancel = actionButton("Cancelar treino", surface2, white)
        cancel.setOnClickListener { showCancelRunningWorkoutDialog() }
        countdownGroup.addView(buttonParams(cancel))
        runningCountdownPanel = countdownGroup
        screen.addView(countdownGroup)

        val activeContent = LinearLayout(this)
        activeContent.orientation = LinearLayout.VERTICAL

        // O anel encolhe em telas baixas para manter Pausar visivel.
        val metrics = resources.displayMetrics
        val widthDp = (metrics.widthPixels / metrics.density).roundToInt() - 48
        val heightDp = (metrics.heightPixels / metrics.density).roundToInt() - 540
        val ringSize = minOf(316, widthDp, heightDp).coerceAtLeast(208)
        val ringBox = FrameLayout(this)
        runningStageRing = Mo2ProgressRingView(this, Mo2Colors.Running, Mo2Colors.RunningSoft, 13, wavy = true)
        ringBox.addView(runningStageRing, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        val center = LinearLayout(this)
        center.orientation = LinearLayout.VERTICAL
        center.gravity = Gravity.CENTER
        runningStageText = workoutInfoChip("", Mo2Colors.RunningSoft, Mo2Colors.OnRunningSoft).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            maxWidth = dp(ringSize * 6 / 10)
        }
        (runningStageText?.layoutParams as LinearLayout.LayoutParams).marginEnd = 0
        center.addView(runningStageText)
        runningRemainingText = label("", white, 48f, true).apply {
            typeface = Mo2Fonts.Medium
            fontFeatureSettings = "tnum"
            letterSpacing = -0.03f
            gravity = Gravity.CENTER
            maxLines = 1
            includeFontPadding = false
            setAutoSizeTextTypeUniformWithConfiguration(32, ringSize * 84 / 316, 2, TypedValue.COMPLEX_UNIT_DIP)
        }
        center.addView(runningRemainingText, LinearLayout.LayoutParams(dp(ringSize * 76 / 100), dp(ringSize * 98 / 316)))
        center.addView(label(if (isTightLayout()) "na etapa" else "restantes na etapa", muted, 16f, true).apply { gravity = Gravity.CENTER })
        ringBox.addView(center, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        activeContent.addView(ringBox, LinearLayout.LayoutParams(dp(ringSize), dp(ringSize)).apply { gravity = Gravity.CENTER_HORIZONTAL })

        fun metric(caption: TextView, tl: Int, tr: Int, br: Int, bl: Int): Pair<View, TextView> {
            val box = LinearLayout(this)
            box.orientation = LinearLayout.VERTICAL
            box.gravity = Gravity.CENTER
            box.setPadding(dp(4), dp(Mo2Spacing.Md), dp(4), dp(Mo2Spacing.Md))
            box.background = Mo2Drawables.corners(this, surface, tl, tr, br, bl)
            val value = label("", white, 19f, true)
            value.textSize = accessibleTextSize(20f)
            value.gravity = Gravity.CENTER
            value.maxLines = 1
            box.addView(value)
            caption.gravity = Gravity.CENTER
            caption.maxLines = 1
            box.addView(caption)
            return box to value
        }
        val stageProgress = label("", muted, 14f, false)
        runningStageProgressText = stageProgress
        val distance = metric(stageProgress, 24, 6, 6, 24)
        val pace = metric(label("min/km", muted, 14f, false), 6, 6, 6, 6)
        val elapsed = metric(label("de treino", muted, 14f, false), 6, 24, 24, 6)
        runningDistanceText = distance.second
        runningPaceText = pace.second
        runningElapsedText = elapsed.second
        val metricRow = LinearLayout(this)
        listOf(distance, pace, elapsed).forEachIndexed { index, item ->
            metricRow.addView(item.first, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = if (index == 0) 0 else dp(3)
            })
        }
        activeContent.addView(metricRow, matchWrap(top = Mo2Spacing.Lg))

        val speedCard = card(surface)
        speedCard.orientation = LinearLayout.VERTICAL
        speedCard.setPadding(dp(Mo2Spacing.Md), dp(14), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md))
        val speedHeader = LinearLayout(this)
        speedHeader.setPadding(dp(6), 0, dp(6), dp(10))
        speedHeader.addView(label("Velocidade", white, 16f, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        runningTargetText = label("", muted, 14f, false)
        speedHeader.addView(runningTargetText)
        speedCard.addView(speedHeader)
        val speedRow = LinearLayout(this)
        speedRow.gravity = Gravity.CENTER_VERTICAL
        fun speedParams(weight: Float, start: Int) = LinearLayout.LayoutParams(0, dp(64), weight).apply { marginStart = dp(start) }
        speedRow.addView(runningSpeedAdjustmentButton("−1,0", -1.0, Mo2Drawables.corners(this, surface2, 32, 10, 10, 32)), speedParams(1f, 0))
        speedRow.addView(runningSpeedAdjustmentButton("−0,1", -0.1, rounded(surface2, dp(10))), speedParams(1f, 4))
        val speedValue = LinearLayout(this)
        speedValue.orientation = LinearLayout.VERTICAL
        speedValue.gravity = Gravity.CENTER
        runningSpeedText = label("", white, 36f, true).apply {
            typeface = Mo2Fonts.Medium
            gravity = Gravity.CENTER
            includeFontPadding = false
            maxLines = 1
        }
        speedValue.addView(runningSpeedText)
        speedValue.addView(label("km/h", muted, 14f, false).apply { gravity = Gravity.CENTER })
        speedRow.addView(speedValue, speedParams(1.5f, 4))
        speedRow.addView(runningSpeedAdjustmentButton("+0,1", 0.1, rounded(surface2, dp(10))), speedParams(1f, 4))
        speedRow.addView(runningSpeedAdjustmentButton("+1,0", 1.0, Mo2Drawables.corners(this, surface2, 10, 32, 32, 10)), speedParams(1f, 4))
        speedCard.addView(speedRow)
        activeContent.addView(speedCard)

        runningNextText = label("", muted, 14f, false).apply {
            gravity = Gravity.CENTER
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        activeContent.addView(runningNextText, matchWrap(top = Mo2Spacing.Xs))
        activeContent.addView(View(this), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        val earbudBattery = newEarbudBatteryView()
        earbudBatteryView = earbudBattery
        val earbudParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = dp(Mo2Spacing.Md)
        }
        // Com pouco espaco o pop-up vai para baixo, para nao empurrar os botoes para fora da tela.
        if (!isTightLayout()) activeContent.addView(earbudBattery, earbudParams)

        val actions = LinearLayout(this)
        fun action(icon: Mo2ActionIcon, text: String, color: Int, onColor: Int, onClick: () -> Unit): View {
            val button = LinearLayout(this)
            button.orientation = LinearLayout.VERTICAL
            button.gravity = Gravity.CENTER
            button.setPadding(dp(Mo2Spacing.Xs), 0, dp(Mo2Spacing.Xs), 0)
            button.background = rounded(color, dp(32))
            button.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, 32)
            button.addView(Mo2ActionIconView(this, icon, onColor), LinearLayout.LayoutParams(dp(24), dp(24)))
            button.addView(label(text, onColor, 14f, true).apply { gravity = Gravity.CENTER }, matchWrap(top = Mo2Spacing.Xs))
            button.contentDescription = text.replace("\n", " ")
            button.isFocusable = true
            button.setOnClickListener { onClick() }
            return button
        }
        actions.addView(
            action(Mo2ActionIcon.Stop, "Encerrar", Mo2Colors.ErrorSoft, Mo2Colors.OnErrorSoft) { showEndRunningWorkoutDialog(workout) },
            LinearLayout.LayoutParams(dp(92), dp(96)),
        )
        val pause = LinearLayout(this)
        pause.gravity = Gravity.CENTER
        pause.background = rounded(green, dp(48))
        pause.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, 48)
        pause.isFocusable = true
        val pauseIcon = Mo2ActionIconView(this, Mo2ActionIcon.Pause, onGreen)
        pause.addView(pauseIcon, LinearLayout.LayoutParams(dp(28), dp(28)))
        pause.addView(label("Pausar", onGreen, 19f, true).apply {
            textSize = accessibleTextSize(20f)
            maxLines = 1
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginStart = dp(6)
        })
        pause.setOnClickListener { toggleActiveRunPause() }
        runningPauseButton = pause
        runningPauseIcon = pauseIcon
        actions.addView(pause, LinearLayout.LayoutParams(0, dp(96), 1f).apply { setMargins(dp(Mo2Spacing.Sm), 0, dp(Mo2Spacing.Sm), 0) })
        actions.addView(
            action(Mo2ActionIcon.Skip, "Finalizar\netapa", Mo2Colors.RunningSoft, Mo2Colors.OnRunningSoft) { finishCurrentRunStage() },
            LinearLayout.LayoutParams(dp(92), dp(96)),
        )
        activeContent.addView(actions, matchWrap(top = Mo2Spacing.Md))
        if (isTightLayout()) activeContent.addView(earbudBattery, earbudParams)

        runningActiveContent = activeContent
        screen.addView(activeContent, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        refreshRunningSessionViews()
        runningSessionHandler.post(runningSessionRunnable)
        return screen
    }

    private fun runningSpeedAdjustmentButton(text: String, delta: Double, shape: GradientDrawable): View {
        val button = label(text, white, 16f, true)
        button.gravity = Gravity.CENTER
        button.maxLines = 1
        button.background = shape
        button.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, 10)
        button.isFocusable = true
        val direction = if (delta < 0) "Diminuir" else "Aumentar"
        button.contentDescription = "$direction velocidade em " +
            String.format(Locale("pt", "BR"), "%.1f quilômetro por hora", kotlin.math.abs(delta))
        button.setOnClickListener { adjustActiveRunSpeed(delta) }
        return button
    }

    private fun showActiveRunVoiceMenu(anchor: View, workout: RunningWorkout) {
        val menu = PopupMenu(this, anchor)
        menu.menu.add(if (isRunningVoiceEnabled()) "Desativar voz" else "Ativar voz")
        menu.menu.add("Repetir instrução")
        menu.setOnMenuItemClickListener { item ->
            if (item.title.toString() == "Repetir instrução") {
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
        val repeat = actionButton("Repetir instrução", surface2, Mo2Colors.Running)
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
            runningCountdownRing?.fraction = countdown / 5f
            runningPausedHeader?.visibility = View.GONE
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
            (if (workout.isRace) " · Prova" else " · Esteira")
        runningStageText?.text = if (paused) "Pausado" else stage.title
        runningStageProgressText?.text = "de " + String.format(Locale("pt", "BR"), "%.2f", stage.distanceKm)
        runningStageRing?.fraction = stagePercent / 100f
        runningRemainingText?.text = formatDuration(remainingSeconds)
        runningRemainingText?.contentDescription = formatDuration(remainingSeconds) + " restantes, $stagePercent% da etapa"
        runningDistanceText?.text = formatKm(completedKm)
        runningPaceText?.text = formatPaceForSpeed(speed).removeSuffix("/km")
        runningTargetText?.text = "Alvo " + formatSpeed(stage.speedKmh)
        runningElapsedText?.text = formatDuration(activeRunElapsedSeconds())
        runningSpeedText?.text = String.format(Locale("pt", "BR"), "%.1f", speed)
        runningPausedHeader?.visibility = if (paused) View.VISIBLE else View.GONE
        runningSessionHeader?.visibility = if (paused) View.GONE else View.VISIBLE
        runningPausedStageText?.text = "Etapa " + (stageIndex + 1) + " de " + workout.stages.size + " · " + workout.title
        (runningPauseButton?.getChildAt(1) as? TextView)?.text = if (paused) "Continuar" else "Pausar"
        if (isTightLayout()) runningPauseButton?.getChildAt(0)?.visibility = if (paused) View.GONE else View.VISIBLE
        runningPauseButton?.contentDescription = if (paused) "Continuar corrida" else "Pausar corrida"
        runningPauseIcon?.updateIcon(if (paused) Mo2ActionIcon.Play else Mo2ActionIcon.Pause)
        val nextStage = workout.stages.getOrNull(stageIndex + 1)
        runningNextText?.text = nextStage?.let { "Próxima: " + it.title + " · " + formatSpeed(it.speedKmh) }.orEmpty()
        runningNextText?.visibility = if (nextStage == null) View.GONE else View.VISIBLE
        if (!paused) announceRunTransitionIfNeeded(workout, stageIndex, remainingSeconds)
        updateRunSessionService()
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
        if (requestCode == GOOGLE_ACCOUNT_REQUEST_CODE || requestCode == GOOGLE_CONSENT_REQUEST_CODE) {
            onGoogleResult(requestCode, resultCode, data)
            return
        }
        if (requestCode != BACKUP_FILE_REQUEST_CODE || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        importBackupFile(uri)
    }

    private fun planEditorModeSelector(): View {
        val modes = listOf("overview", "strength", "running")
        val selected = modes.indexOf(prefs.getString("plan_editor_mode", "overview")).coerceAtLeast(0)
        val running = selected == 2
        return connectedGroup(
            listOf("Visão geral" to "Visão geral", "Musculação" to "Musculação", "Corrida" to "Corrida"),
            selected,
            if (running) Mo2Colors.Running else green,
            if (running) bg else onGreen,
        ) { index ->
            prefs.edit().putString("plan_editor_mode", modes[index]).apply()
            render()
        }
    }

    private fun renderPlanOverviewRedesign(root: LinearLayout) {
        root.addView(planCycleOverviewCard())
        root.addView(planWeekOverviewCard())
    }

    private fun planCycleOverviewCard(): View {
        val elapsed = signedDaysBetween(goalStartDay(), dayKey())?.coerceAtLeast(0L) ?: 0L
        val duration = signedDaysBetween(goalStartDay(), goalRaceDay())?.coerceAtLeast(1L) ?: 1L
        val progress = ((elapsed.toDouble() / duration.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        val remaining = goalDaysUntilRace()?.coerceAtLeast(0L)
        val onSoft = Mo2Colors.OnRunningSoft
        val box = card(Mo2Colors.RunningSoft)
        box.orientation = LinearLayout.VERTICAL
        box.background = rounded(Mo2Colors.RunningSoft, dp(32))
        box.setPadding(dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl))
        box.addView(label("Semana " + currentRunningPlanWeek() + " de " + runningPlanWeekCount(), onSoft, 16f, true))
        box.addView(label("Ciclo para os " + goalDistanceLabel(), onSoft, 26f, true))
        box.addView(
            Mo2WaveProgressView(this, progress, onSoft, Mo2Colors.RunningBar),
            matchWrap(top = Mo2Spacing.Lg),
        )
        val dates = LinearLayout(this)
        dates.addView(label(formatDayForDisplay(goalStartDay()), onSoft, 14f, false), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        dates.addView(label(goalRaceDayMonth(), onSoft, 14f, false))
        box.addView(dates, matchWrap(top = Mo2Spacing.Xs))
        val metrics = LinearLayout(this)
        listOf(
            plans.size.toString() to "treinos por semana",
            runningPlan.size.toString() to "corridas no ciclo",
            (remaining?.toString() ?: "-") to "dias até a prova",
        ).forEach { (value, caption) ->
            val column = LinearLayout(this)
            column.orientation = LinearLayout.VERTICAL
            column.addView(label(value, onSoft, 22f, true))
            column.addView(label(caption, onSoft, 13f, false))
            metrics.addView(column, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(Mo2Spacing.Sm) })
        }
        box.addView(metrics, matchWrap(top = Mo2Spacing.Lg))
        return box
    }

    private fun planWeekOverviewCard(): View {
        data class PlannedActivity(val day: Int, val title: String, val subtitle: String, val running: Boolean)
        val week = currentRunningPlanWeek()
        val activities = mutableListOf<PlannedActivity>()
        runningPlan.filter { it.week == week }.forEach { workout ->
            activities.add(PlannedActivity(
                workout.dayIndex,
                workout.title,
                formatKm(totalRunDistance(workout)) + " · " + workout.stages.size + (if (workout.stages.size == 1) " etapa" else " etapas"),
                true,
            ))
        }
        plans.forEachIndexed { index, plan ->
            activities.add(PlannedActivity(
                workoutPlanDayIndex(plan, index),
                plan.title,
                plan.exercises.size.toString() + " exercícios",
                false,
            ))
        }

        val section = LinearLayout(this)
        section.orientation = LinearLayout.VERTICAL
        section.addView(sectionTitle("Esta semana"))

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
        val dayLabel = label(weekdayShortNames()[day.coerceIn(1, 7) - 1], if (running) Mo2Colors.OnRunningSoft else Mo2Colors.OnPrimarySoft, 14f, true)
        dayLabel.gravity = Gravity.CENTER
        dayLabel.background = rounded(if (running) Mo2Colors.RunningSoft else Mo2Colors.PrimarySoft, dp(Mo2Radius.Pill))
        row.addView(dayLabel, LinearLayout.LayoutParams(dp(48), dp(48)))
        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        text.addView(label(title, white, 16f, true).apply {
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        })
        text.addView(label(subtitle, muted, 14f, false).apply {
            maxLines = 2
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





    private fun renderPlanStrengthRedesign(root: LinearLayout) {
        root.addView(planStrengthTabs())
        val planIndex = editorPlanIndex()
        val plan = plans[planIndex]
        root.addView(planStrengthHeader(planIndex, plan))
        root.addView(planStrengthExerciseList(planIndex, plan))
        val add = actionButton("Adicionar exercício", surface2, green)
        add.setOnClickListener {
            val excluded = plan.exercises.mapNotNull(ExercisePlan::catalogExerciseId).toSet()
            showCatalogExercisePicker("Adicionar ao treino", excluded) { selected ->
                val exercises = plan.exercises + planExerciseFromCatalog(selected)
                replacePlanExercises(planIndex, exercises)
                prefs.edit().putInt("editor_exercise", exercises.lastIndex).apply()
                Toast.makeText(this, "Exercício adicionado.", Toast.LENGTH_SHORT).show()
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
        text.addView(label(totalSets.toString() + " séries · " + plan.exercises.size + " exercícios", muted, 14f, false))
        summary.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val cardOption = workoutHomeCardOption(plan.homeCardKey, planIndex)
        val homeCard = label("Imagem: " + cardOption.title, Mo2Colors.OnPrimarySoft, 14f, true)
        homeCard.gravity = Gravity.CENTER
        homeCard.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm))
        homeCard.minHeight = dp(48)
        homeCard.isFocusable = true
        homeCard.background = rounded(Mo2Colors.PrimarySoft, dp(Mo2Radius.Pill))
        homeCard.setOnClickListener { showWorkoutHomeCardDialog(planIndex) }
        summary.addView(homeCard)
        root.addView(summary)
    }

    private fun planStrengthTabs(): View {
        val row = LinearLayout(this)
        row.gravity = Gravity.CENTER_VERTICAL
        val tabs = connectedGroup(plans.map { strengthPlanShortName(it) to it.title }, editorPlanIndex()) { index ->
            prefs.edit().putInt("editor_plan", index).putInt("editor_exercise", 0).apply()
            render()
        }
        row.addView(tabs, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val add = workoutIconButton(Mo2ActionIcon.Plus, white, surface2, "Adicionar treino")
        add.setOnClickListener { addPlanStrengthWorkout() }
        row.addView(add, LinearLayout.LayoutParams(dp(52), dp(52)).apply { marginStart = dp(Mo2Spacing.Sm) })
        row.layoutParams = matchWrap(top = Mo2Spacing.Xs, bottom = Mo2Spacing.Sm)
        return row
    }

    private fun addPlanStrengthWorkout() {
        showCatalogExercisePicker("Primeiro exercício do treino", emptySet()) { selectedExercise ->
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
        val onSoft = Mo2Colors.OnPrimarySoft
        val box = heroBox()
        val top = LinearLayout(this)
        top.gravity = Gravity.CENTER_VERTICAL
        top.addView(workoutInfoChip(weekdayNames()[workoutPlanDayIndex(plan, planIndex) - 1], surface, onSoft))
        top.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        val edit = workoutIconButton(Mo2ActionIcon.Edit, onSoft, surface, "Editar treino")
        edit.setOnClickListener { showPlanWorkoutEditorSheet(planIndex) }
        top.addView(edit, LinearLayout.LayoutParams(dp(48), dp(48)))
        box.addView(top)
        val short = strengthPlanShortName(plan)
        val prefix = plan.title.removeSuffix(short).trim(' ', '—', '–', '-', ',')
        if (prefix.isNotBlank() && prefix != plan.title) box.addView(label(prefix, onSoft, 14f, true), matchWrap(top = Mo2Spacing.Xs))
        box.addView(label(if (prefix.isBlank() || prefix == plan.title) plan.title else short, onSoft, 26f, true))
        box.addView(statTiles(listOf(
            plan.exercises.size.toString() to if (plan.exercises.size == 1) "exercício" else "exercícios",
            plan.exercises.sumOf { defaultSetCountFor(it.target) }.toString() to "séries",
        )), matchWrap(top = Mo2Spacing.Lg))
        return box
    }

    private fun planStrengthExerciseList(planIndex: Int, plan: WorkoutPlan): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Md), dp(Mo2Spacing.Xs))
        box.background = rounded(surface, dp(Mo2Radius.Md), border)
        plan.exercises.forEachIndexed { index, exercise ->
            if (index > 0) box.addView(View(this).apply { setBackgroundColor(border) }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1),
            ).apply { marginStart = dp(56) })
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(dp(Mo2Spacing.Xs), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Sm))
            row.minimumHeight = dp(68)
            row.background = rounded(android.graphics.Color.TRANSPARENT, dp(Mo2Radius.Sm))
            row.addView(Mo2DragHandleView(this), LinearLayout.LayoutParams(dp(48), dp(48)))
            val number = label((index + 1).toString(), muted, 14f, true)
            number.gravity = Gravity.CENTER
            number.background = rounded(surface2, dp(Mo2Radius.Pill))
            row.addView(number, LinearLayout.LayoutParams(dp(40), dp(40)))
            val text = LinearLayout(this)
            text.orientation = LinearLayout.VERTICAL
            text.addView(label(exercise.name, white, 16f, true).apply {
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            })
            text.addView(label(exercise.target + " · descanso " + exercise.rest, muted, 14f, false))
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
        val sheet = sheet(Mo2ActionIcon.Edit, "Editar treino", plan.title)
        val title = input("Nome", plan.title)
        val focus = noteField("Foco", workoutFocusText(plan.focus))
        var selectedDay = workoutPlanDayIndex(plan, planIndex)
        sheet.add(title)
        sheet.add(focus, Mo2Spacing.Sm)
        sheet.section("Dia da semana")
        sheet.add(weekdaySelector(selectedDay) { day -> selectedDay = day }, Mo2Spacing.Sm)
        val card = workoutHomeCardOption(plan.homeCardKey, planIndex)
        val preview = ImageView(this)
        preview.setImageResource(card.imageRes)
        preview.scaleType = ImageView.ScaleType.CENTER_CROP
        preview.background = rounded(surface, dp(14))
        preview.clipToOutline = true
        preview.layoutParams = LinearLayout.LayoutParams(dp(72), dp(48))
        sheet.add(lineGroup(listOf(
            lineRow("Imagem do Início", card.title, preview, Mo2Components.chevron(this)) {
                sheet.dismiss()
                showWorkoutHomeCardDialog(planIndex)
            },
            lineRow("Duplicar treino", "", iconCircle(Mo2ActionIcon.Plus, Mo2Tone.Primary)) {
                sheet.dismiss()
                duplicatePlanStrengthWorkout(planIndex)
            },
            lineRow("Remover treino", "", iconCircle(Mo2ActionIcon.Trash, Mo2Tone.Danger)) {
                sheet.dismiss()
                showRemovePlanStrengthWorkoutConfirmation(planIndex)
            },
        )), Mo2Spacing.Xl)
        sheet.actions(primaryAction("Salvar treino") {
            sheet.dismiss()
            saveWorkoutPlanDetails(planIndex, title.textValue(), focus.textValue(), selectedDay)
        })
        sheet.show()
    }

    private fun duplicatePlanStrengthWorkout(planIndex: Int) {
        val updated = plans.toMutableList()
        val plan = updated[planIndex.coerceIn(updated.indices)]
        updated.add(plan.copy(id = "custom-" + System.currentTimeMillis(), title = plan.title + " cópia"))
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
        confirmAction("Remover " + plan.title + "?", "O treino sai do planejamento. Seu histórico permanece salvo.", "Remover", destructive = true) {

            val updated = plans.toMutableList()
            updated.removeAt(planIndex)
            saveWorkoutPlans(updated)
            prefs.edit().putInt("editor_plan", 0).putInt("editor_exercise", 0).putInt("selected_plan", 0).apply()
            Toast.makeText(this, "Treino removido.", Toast.LENGTH_SHORT).show()
            render()
        }
    }

    private fun showPlanExerciseEditorSheet(planIndex: Int, exerciseIndex: Int) {
        val plan = plans[planIndex.coerceIn(plans.indices)]
        val exercise = plan.exercises[exerciseIndex.coerceIn(plan.exercises.indices)]
        val sheet = sheet(Mo2ActionIcon.Dumbbell, exercise.name, plan.title)

        // "4 x 8-10" vira dois campos; formatos livres continuam em um so.
        val parts = Regex("^\\s*(\\d+)\\s*[xX×]\\s*(.+?)\\s*$").find(exercise.target)
        val sets = parts?.let { stepper("Séries", it.groupValues[1], 1.0, 1.0, 10.0) }
        val target = input(if (parts == null) "Séries e repetições" else "Repetições", parts?.groupValues?.get(2) ?: exercise.target)
        val restParts = Regex("^\\s*(\\d+)\\s*s\\s*$").find(exercise.rest)
        val restStepper = restParts?.let { stepper("Descanso (s)", it.groupValues[1], 15.0, 0.0, 600.0) }
        val restInput = if (restParts == null) input("Descanso", exercise.rest) else null
        if (sets != null && restStepper != null) {
            sheet.add(pairRow(sets, restStepper))
        } else {
            sets?.let { sheet.add(it) }
            restStepper?.let { sheet.add(it) }
        }
        sheet.add(target, Mo2Spacing.Sm)
        restInput?.let { sheet.add(it, Mo2Spacing.Sm) }
        val notes = noteField("Orientações", exercise.notes)
        sheet.add(notes, Mo2Spacing.Sm)

        fun excluded(): Set<String> = plan.exercises.mapNotNull(ExercisePlan::catalogExerciseId).toMutableSet().apply {
            exercise.catalogExerciseId?.let(::remove)
        }
        sheet.add(lineGroup(listOf(
            lineRow("Ver recomendados", "Mesmo músculo", iconCircle(Mo2ActionIcon.StarFilled, Mo2Tone.Primary), Mo2Components.chevron(this)) {
                val current = catalogMatchForWorkoutExercise(exercise)
                if (current == null) {
                    Toast.makeText(this, "Vincule este item ao catálogo primeiro.", Toast.LENGTH_SHORT).show()
                    return@lineRow
                }
                sheet.dismiss()
                showPlanRecommendedExercisePicker(current, excluded()) { selected ->
                    replacePlanExerciseIdentity(planIndex, exerciseIndex, selected, "Exercício recomendado aplicado.")
                }
            },
            lineRow("Trocar pelo catálogo", "", iconCircle(Mo2ActionIcon.Swap, Mo2Tone.Primary), Mo2Components.chevron(this)) {
                sheet.dismiss()
                showCatalogExercisePicker("Trocar exercício", excluded()) { selected ->
                    replacePlanExerciseIdentity(planIndex, exerciseIndex, selected, "Exercício vinculado ao catálogo.")
                }
            },
            lineRow("Remover do treino", "", iconCircle(Mo2ActionIcon.Trash, Mo2Tone.Danger)) {
                if (plan.exercises.size <= 1) {
                    Toast.makeText(this, "Mantenha pelo menos um exercício.", Toast.LENGTH_SHORT).show()
                    return@lineRow
                }
                sheet.dismiss()
                showRemovePlanExerciseConfirmation(planIndex, exerciseIndex)
            },
        )), Mo2Spacing.Xl)
        sheet.actions(primaryAction("Salvar exercício") {
            sheet.dismiss()
            val reps = target.textValue().trim()
            val targetValue = if (sets == null || reps.isBlank()) reps else (sets.value ?: 3.0).toInt().coerceAtLeast(1).toString() + " x " + reps
            val restValue = if (restStepper != null) restStepper.text.ifBlank { "60" } + "s" else restInput!!.textValue()
            saveExerciseDetails(planIndex, exerciseIndex, targetValue, restValue, notes.textValue())
        })
        sheet.show()
    }

    /** Campo de busca em pilula, com icone e botao de limpar. */
    private fun searchField(hint: String, onChange: (String) -> Unit): LinearLayout {
        val box = LinearLayout(this)
        box.gravity = Gravity.CENTER_VERTICAL
        box.setPadding(dp(Mo2Spacing.Lg), 0, dp(Mo2Spacing.Xs), 0)
        box.background = rounded(surface2, dp(Mo2Radius.Pill))
        box.addView(Mo2ActionIconView(this, Mo2ActionIcon.Search, muted), LinearLayout.LayoutParams(dp(22), dp(22)))
        val field = EditText(this)
        field.hint = hint
        field.setTextColor(white)
        field.setHintTextColor(muted)
        field.textSize = accessibleTextSize(16f)
        field.setSingleLine(true)
        field.background = null
        field.imeOptions = EditorInfo.IME_ACTION_SEARCH
        field.setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Sm), 0)
        box.addView(field, LinearLayout.LayoutParams(0, dp(56), 1f))
        val clear = workoutIconButton(Mo2ActionIcon.Clear, muted, android.graphics.Color.TRANSPARENT, "Limpar busca")
        clear.visibility = View.INVISIBLE
        clear.setOnClickListener { field.setText("") }
        box.addView(clear, LinearLayout.LayoutParams(dp(48), dp(48)))
        field.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(value: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(value: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(value: Editable?) {
                clear.visibility = if (value.isNullOrBlank()) View.INVISIBLE else View.VISIBLE
                onChange(value?.toString().orEmpty())
            }
        })
        box.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56))
        return box
    }

    /** Fileira de filtros; o escolhido vira pilula tonal. */
    private fun filterChips(options: List<String>, initial: String, onSelect: (String) -> Unit): View {
        val scroll = HorizontalScrollView(this)
        scroll.isHorizontalScrollBarEnabled = false
        val row = LinearLayout(this)
        var selected = initial
        val chips = options.map { option -> option to label(option, muted, 14f, true) }
        fun paint() = chips.forEach { (option, chip) ->
            val active = option == selected
            chip.setTextColor(if (active) Mo2Colors.OnPrimarySoft else muted)
            chip.background = GradientDrawable().apply {
                cornerRadius = dp(if (active) 24 else 14).toFloat()
                if (active) setColor(Mo2Colors.PrimarySoft) else setStroke(dp(1), Mo2Colors.Outline)
            }
            chip.isSelected = active
        }
        chips.forEach { (option, chip) ->
            chip.gravity = Gravity.CENTER
            chip.setPadding(dp(Mo2Spacing.Lg), 0, dp(Mo2Spacing.Lg), 0)
            chip.isFocusable = true
            chip.setOnClickListener {
                selected = option
                paint()
                onSelect(option)
            }
            row.addView(chip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(48)).apply { marginEnd = dp(Mo2Spacing.Sm) })
        }
        paint()
        scroll.addView(row)
        return scroll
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
        confirmAction("Remover exercício?", exercise.name + " será removido deste treino.", "Remover", destructive = true) {

            val exercises = plans[planIndex].exercises.toMutableList()
            exercises.removeAt(exerciseIndex)
            replacePlanExercises(planIndex, exercises)
            prefs.edit().putInt("editor_exercise", exerciseIndex.coerceAtMost(exercises.lastIndex)).apply()
            Toast.makeText(this, "Exercício removido.", Toast.LENGTH_SHORT).show()
            render()
        }
    }

    private fun renderPlanRunningRedesign(root: LinearLayout) {
        val weeks = runningPlan.map { it.week }.distinct().sorted().ifEmpty { listOf(1) }
        val requestedWeek = prefs.getInt("editor_running_week", currentRunningPlanWeek())
        val week = weeks.minByOrNull { item -> kotlin.math.abs(item - requestedWeek) } ?: 1
        val sessions = runningPlan.filter { it.week == week }
        val savedId = prefs.getString("editor_running_workout_id", null)
        val selected = sessions.firstOrNull { it.id == savedId } ?: sessions.firstOrNull()
        root.addView(planRunningWeekCard(weeks, week, sessions, selected))
        if (selected != null) {
            val edit = workoutIconButton(Mo2ActionIcon.Edit, Mo2Colors.OnRunningSoft, surface, "Editar sessão")
            edit.setOnClickListener { showPlanRunningWorkoutEditorSheet(selected) }
            root.addView(runningHero(selected, runningDayLabel(selected), edit))
            root.addView(planRunningStageList(selected))
            val addStage = actionButton("Adicionar etapa", surface2, Mo2Colors.Running)
            addStage.setOnClickListener {
                addRunningPlanStage(selected, prefs.getInt("editor_running_stage", 0).coerceIn(selected.stages.indices))
            }
            root.addView(buttonParams(addStage))
        }
        root.addView(sectionTitle("Ciclo"))
        root.addView(planRunningGlobalAdjustmentRow())
    }

    private fun planRunningWeekCard(weeks: List<Int>, week: Int, sessions: List<RunningWorkout>, selected: RunningWorkout?): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.background = rounded(surface, dp(32))
        box.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Lg))
        box.layoutParams = matchWrap(top = Mo2Spacing.Xs, bottom = Mo2Spacing.Xs)
        fun open(next: Int) {
            prefs.edit().putInt("editor_running_week", next).remove("editor_running_workout_id").putInt("editor_running_stage", 0).apply()
            render()
        }
        val position = weeks.indexOf(week)
        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER_VERTICAL
        fun arrow(icon: Mo2ActionIcon, description: String, target: Int?) {
            val button = workoutIconButton(icon, white, surface2, description)
            button.isEnabled = target != null
            button.alpha = if (target == null) 0.45f else 1f
            button.setOnClickListener { target?.let(::open) }
            head.addView(button, LinearLayout.LayoutParams(dp(48), dp(48)))
        }
        arrow(Mo2ActionIcon.ChevronLeft, "Semana anterior", weeks.getOrNull(position - 1))
        val title = LinearLayout(this)
        title.orientation = LinearLayout.VERTICAL
        title.addView(fitText(label("Semana $week de ${weeks.last()}", white, 22f, true), singleLine = true).apply {
            gravity = Gravity.CENTER
            isSingleLine = true
            ellipsize = null
        }, matchWrap())
        title.addView(label(
            (if (week == currentRunningPlanWeek()) "Atual · " else "") + formatKm(sessions.sumOf(::totalRunDistance)),
            muted, 14f, false,
        ).apply { gravity = Gravity.CENTER }, matchWrap())
        head.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        arrow(Mo2ActionIcon.ChevronRight, "Próxima semana", weeks.getOrNull(position + 1))
        box.addView(head)

        val days = LinearLayout(this)
        sessions.forEach { workout ->
            val active = workout.id == selected?.id
            val color = if (active) Mo2Colors.OnRunningSoft else white
            val day = LinearLayout(this)
            day.orientation = LinearLayout.VERTICAL
            day.gravity = Gravity.CENTER
            day.setPadding(dp(4), dp(10), dp(4), dp(10))
            day.background = rounded(if (active) Mo2Colors.RunningSoft else surface2, dp(if (active) 28 else 16))
            day.addView(label(weekdayShortNames()[workout.dayIndex - 1], color, 16f, true).apply { gravity = Gravity.CENTER })
            day.addView(fitText(label(formatKm(totalRunDistance(workout)).let { if (isTightLayout()) it.removeSuffix(" km") else it }, if (active) color else muted, 13f, false), singleLine = true).apply {
                gravity = Gravity.CENTER
                isSingleLine = true
                ellipsize = null
            })
            day.isFocusable = true
            day.isSelected = active
            day.contentDescription = weekdayNames()[workout.dayIndex - 1] + ", " + workout.title + if (active) ", selecionada" else ""
            day.setOnClickListener {
                prefs.edit().putString("editor_running_workout_id", workout.id).putInt("editor_running_stage", 0).apply()
                render()
            }
            days.addView(day, LinearLayout.LayoutParams(0, dp(72), 1f).apply { marginEnd = dp(Mo2Spacing.Xs) })
        }
        val add = workoutIconButton(Mo2ActionIcon.Plus, Mo2Colors.Running, android.graphics.Color.TRANSPARENT, "Adicionar sessão")
        add.background = GradientDrawable().apply {
            cornerRadius = dp(16).toFloat()
            setStroke(dp(1), Mo2Colors.Outline, dp(5).toFloat(), dp(4).toFloat())
        }
        add.setOnClickListener { addRunningPlanWorkout(week) }
        days.addView(add, LinearLayout.LayoutParams(dp(52), dp(72)))
        box.addView(days, matchWrap(top = Mo2Spacing.Md))
        return box
    }

    private fun planRunningGlobalAdjustmentRow(): View {
        val speed = prefs.getString("running_speed_offset", "0.0")?.toDoubleOrNull() ?: 0.0
        val distance = ((prefs.getString("running_distance_scale", "1.0")?.toDoubleOrNull() ?: 1.0) * 100.0).roundToInt()
        val group = LinearLayout(this)
        group.orientation = LinearLayout.VERTICAL
        group.addView(runningLink("Ajuste de todo o ciclo", signedSpeedOffset(speed) + " · distância $distance%", Mo2ActionIcon.Filter) {
            showPlanRunningGlobalAdjustmentSheet()
        })
        group.layoutParams = matchWrap(top = Mo2Spacing.Xs, bottom = Mo2Spacing.Md)
        return styleSegments(group)
    }

    private fun planRunningStageList(workout: RunningWorkout): View {
        val section = LinearLayout(this)
        section.orientation = LinearLayout.VERTICAL
        section.addView(sectionTitle("Etapas"))
        val group = LinearLayout(this)
        group.orientation = LinearLayout.VERTICAL
        workout.stages.forEachIndexed { index, stage ->
            val number = label((index + 1).toString(), Mo2Colors.OnRunningSoft, 14f, true)
            number.gravity = Gravity.CENTER
            number.background = rounded(Mo2Colors.RunningSoft, dp(Mo2Radius.Pill))
            number.layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
            val end = LinearLayout(this)
            end.gravity = Gravity.CENTER_VERTICAL
            if (!isTightLayout()) end.addView(workoutInfoChip(formatPaceForSpeed(stage.speedKmh), Mo2Colors.RunningSoft, Mo2Colors.OnRunningSoft).apply {
                (layoutParams as LinearLayout.LayoutParams).marginEnd = 0
            })
            end.addView(Mo2DragHandleView(this), LinearLayout.LayoutParams(dp(44), dp(48)))
            val row = lineRow(stage.title, formatKm(stage.distanceKm) + " · " + formatSpeed(stage.speedKmh), number, end) {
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
                    DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED -> {
                        view.alpha = 1f
                        true
                    }
                    DragEvent.ACTION_DROP -> {
                        val from = event.localState as? Int ?: return@setOnDragListener false
                        reorderPlanRunningStage(workout, from, index)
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
        val sheet = sheet(Mo2ActionIcon.Filter, "Ajuste do ciclo", "Vale para todas as corridas", Mo2Tone.Running)
        val storedScale = prefs.getString("running_distance_scale", "1.00") ?: "1.00"
        val speed = stepper("Velocidade (km/h)", prefs.getString("running_speed_offset", "0.0") ?: "0.0", 0.1, -2.0, 2.0, 1, Mo2Tone.Running, start = 0.0)
        val scale = stepper("Distância (%)", ((storedScale.toDoubleOrNull() ?: 1.0) * 100.0).roundToInt().toString(), 1.0, 60.0, 140.0, tone = Mo2Tone.Running, start = 100.0)
        val start = DateField("Início do ciclo", prefs.getString("running_plan_start_day", dayKey()) ?: dayKey(), Mo2Tone.Running)
        sheet.add(pairRow(speed, scale))
        sheet.add(start, Mo2Spacing.Sm)
        sheet.actions(primaryAction("Salvar ajustes") {
            if (!isValidDayKey(start.day)) {
                Toast.makeText(this, "Escolha uma data válida.", Toast.LENGTH_SHORT).show()
                return@primaryAction
            }
            prefs.edit()
                .putString("running_speed_offset", (speed.value ?: 0.0).coerceIn(-2.0, 2.0).toString())
                .putString("running_distance_scale", ((scale.value ?: 100.0) / 100.0).coerceIn(0.60, 1.40).toString())
                .putString("running_plan_start_day", start.day)
                .remove("selected_run_id")
                .apply()
            clearActiveRun()
            sheet.dismiss()
            Toast.makeText(this, "Corrida ajustada.", Toast.LENGTH_SHORT).show()
            render()
        }, tonalAction("Zerar") {
            speed.set(0.0)
            scale.set(100.0)
        })
        sheet.show()
    }

    private fun showPlanRunningWorkoutEditorSheet(workout: RunningWorkout) {
        val sheet = sheet(Mo2ActionIcon.Edit, "Editar sessão", workout.title, Mo2Tone.Running)
        var selectedDay = workout.dayIndex.coerceIn(1, 7)
        val title = input("Nome", workout.title)
        val focus = input("Objetivo", workout.focus)
        val description = noteField("Descrição", workout.description)
        val week = stepper("Semana do ciclo", workout.week.toString(), 1.0, 1.0, Mo2PersonalPlanRules.MaxRunningPlanWeeks.toDouble(), tone = Mo2Tone.Running)
        sheet.add(title)
        sheet.add(focus, Mo2Spacing.Sm)
        sheet.add(description, Mo2Spacing.Sm)
        sheet.section("Quando")
        sheet.add(weekdaySelector(selectedDay) { day -> selectedDay = day }, Mo2Spacing.Sm)
        sheet.add(week, Mo2Spacing.Sm)
        sheet.add(lineGroup(listOf(
            lineRow("Duplicar sessão", "", iconCircle(Mo2ActionIcon.Plus, Mo2Tone.Running)) {
                sheet.dismiss()
                duplicateRunningPlanWorkout(workout)
            },
            lineRow("Remover sessão", "", iconCircle(Mo2ActionIcon.Trash, Mo2Tone.Danger)) {
                sheet.dismiss()
                showRemovePlanRunningWorkoutConfirmation(workout)
            },
        )), Mo2Spacing.Xl)
        sheet.actions(primaryAction("Salvar sessão") {
            sheet.dismiss()
            saveRunningWorkoutDetails(workout, week.text, selectedDay, title.textValue(), focus.textValue(), description.textValue())
        })
        sheet.show()
    }

    /** Tempo e ritmo da etapa, recalculados enquanto os numeros mudam. */
    private fun stagePreview(distance: Mo2StepperField, speed: Mo2StepperField): View {
        val host = FrameLayout(this)
        fun refresh() {
            val km = distance.value ?: 0.0
            val kmh = speed.value ?: 0.0
            val seconds = if (km > 0.0 && kmh > 0.0) (km / kmh * 3600.0).roundToInt().toLong() else 0L
            host.removeAllViews()
            host.addView(statTiles(listOf(
                (if (seconds > 0L) formatDuration(seconds) else "–") to "tempo",
                formatPaceForSpeed(kmh).removeSuffix("/km") to "min/km",
            ), Mo2Colors.RunningSoft, Mo2Colors.OnRunningSoft, Mo2Colors.OnRunningSoft))
        }
        distance.onChange = ::refresh
        speed.onChange = ::refresh
        refresh()
        return host
    }

    private fun showRemovePlanRunningWorkoutConfirmation(workout: RunningWorkout) {
        if (runningPlan.size <= 1) {
            Toast.makeText(this, "Mantenha pelo menos uma corrida no plano.", Toast.LENGTH_SHORT).show()
            return
        }
        confirmAction("Remover sessão?", workout.title + " sai do planejamento. O histórico permanece salvo.", "Remover", destructive = true) { removeRunningPlanWorkout(workout) }
    }

    private fun showPlanRunningStageEditorSheet(workout: RunningWorkout, stageIndex: Int) {
        val safeIndex = stageIndex.coerceIn(workout.stages.indices)
        val stage = workout.stages[safeIndex]
        val sheet = sheet(Mo2ActionIcon.Edit, "Editar etapa", "Etapa ${safeIndex + 1} de ${workout.stages.size}", Mo2Tone.Running)
        val title = input("Nome", stage.title)
        val distance = stepper("Distância (km)", stage.distanceKm.toString(), 0.1, 0.05, 100.0, 2, Mo2Tone.Running)
        val speed = stepper("Velocidade (km/h)", stage.speedKmh.toString(), 0.1, 1.0, 30.0, 1, Mo2Tone.Running)
        val note = noteField("Orientação", stage.note)
        sheet.add(title)
        sheet.add(pairRow(distance, speed), Mo2Spacing.Sm)
        sheet.add(stagePreview(distance, speed), Mo2Spacing.Sm)
        sheet.add(note, Mo2Spacing.Sm)
        val rows = mutableListOf<View>(lineRow("Duplicar etapa", "", iconCircle(Mo2ActionIcon.Plus, Mo2Tone.Running)) {
            sheet.dismiss()
            addRunningPlanStage(workout, safeIndex)
        })
        if (workout.stages.size > 1) rows += lineRow("Remover etapa", "", iconCircle(Mo2ActionIcon.Trash, Mo2Tone.Danger)) {
            sheet.dismiss()
            showRemovePlanRunningStageConfirmation(workout, safeIndex)
        }
        sheet.add(lineGroup(rows), Mo2Spacing.Xl)
        sheet.actions(primaryAction("Salvar etapa") {
            sheet.dismiss()
            saveRunningPlanStage(workout, safeIndex, title.textValue(), distance.text, speed.text, note.textValue())
        })
        sheet.show()
    }

    private fun showRemovePlanRunningStageConfirmation(workout: RunningWorkout, stageIndex: Int) {
        if (workout.stages.size <= 1) return
        val stage = workout.stages[stageIndex]
        confirmAction("Remover etapa?", stage.title + " será removida desta sessão.", "Remover", destructive = true) { removeRunningPlanStage(workout, stageIndex) }
    }

    private fun planEditorSummary(): View {
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        val custom = prefs.contains("custom_workout_plans") || prefs.contains("custom_running_plan")
        val presetActive = prefs.getString("active_plan_preset", "") == Mo2FiveKmPlan.PresetId
        box.addView(label("Status do plano", green, 13f, true))
        box.addView(label(
            if (presetActive) Mo2FiveKmPlan.CycleName else if (custom) "Plano personalizado ativo" else "Plano padrão ativo",
            white,
            23f,
            true,
        ))
        box.addView(label(plans.size.toString() + " treinos de musculação · " + runningPlan.size + " corridas planejadas", muted, 15f, false))
        box.addView(label("Edições feitas aqui aparecem imediatamente na aba Treino e nos atalhos do Início.", muted, 14f, false))
        return box
    }




    private fun planEditorSelector(): View {
        val box = card()
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("Treinos", green, 13f, true))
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
                weekdayNames()[workoutPlanDayIndex(plan, index) - 1] + " · " + plan.exercises.size + " exercícios",
                muted,
                13f,
                false,
            ))
            box.addView(item)
        }

        val add = actionButton("Adicionar treino", surface2, green)
        add.setOnClickListener {
            showCatalogExercisePicker("Primeiro exercício do treino", emptySet()) { selectedExercise ->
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
        val row = LinearLayout(this)
        var selected = initialDayIndex.coerceIn(1, 7)
        val buttons = weekdayShortNames().mapIndexed { index, day ->
            fitText(label(day, white, 14f, true), singleLine = true).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                isFocusable = true
                contentDescription = weekdayNames()[index]
            }
        }
        fun paint() = buttons.forEachIndexed { index, button ->
            val active = index + 1 == selected
            button.setTextColor(if (active) onGreen else white)
            button.background = Mo2Drawables.connected(this, if (active) green else surface2, index == 0, index == buttons.lastIndex, active)
            button.isSelected = active
        }
        buttons.forEachIndexed { index, button ->
            button.setOnClickListener {
                selected = index + 1
                paint()
                onSelected(selected)
            }
            row.addView(button, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginStart = if (index == 0) 0 else dp(3) })
        }
        paint()
        return row
    }

    private fun planDetailsEditor(): View {
        val planIndex = editorPlanIndex()
        val plan = plans[planIndex]
        val box = card()
        box.orientation = LinearLayout.VERTICAL
        box.addView(label("Editar treino", green, 13f, true))
        var selectedDayIndex = workoutPlanDayIndex(plan, planIndex)
        val title = input("Nome do treino", plan.title)
        val focus = input("Foco e observações", workoutFocusText(plan.focus))
        box.addView(title)
        box.addView(focus)
        box.addView(label("Dia da semana", muted, 13f, true))
        box.addView(weekdaySelector(selectedDayIndex) { dayIndex -> selectedDayIndex = dayIndex })
        box.addView(label("Card da tela inicial", muted, 13f, true))
        val currentCard = workoutHomeCardOption(plan.homeCardKey, planIndex)
        val cardPreview = ImageView(this)
        cardPreview.setImageResource(currentCard.imageRes)
        cardPreview.scaleType = ImageView.ScaleType.CENTER_CROP
        cardPreview.contentDescription = "Card do Início: " + currentCard.title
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
        val chooseCard = actionButton("Trocar card do Início: " + currentCard.title, surface2, green)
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
            val copy = plan.copy(id = "custom-" + System.currentTimeMillis(), title = plan.title + " cópia")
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
        box.addView(label("Exercícios do treino", green, 13f, true))

        plan.exercises.forEachIndexed { index, item ->
            val active = index == exerciseIndex
            val row = card(if (active) surface3 else surface)
            row.orientation = LinearLayout.VERTICAL
            row.setOnClickListener {
                prefs.edit().putInt("editor_exercise", index).apply()
                render()
            }
            row.addView(label((index + 1).toString() + ". " + item.name, white, 16f, true))
            row.addView(label(item.target + " · descanso " + item.rest, muted, 13f, false))
            box.addView(row)
        }

        val identity = card(surface2)
        identity.orientation = LinearLayout.VERTICAL
        identity.addView(label("Exercício vinculado", muted, 13f, true))
        identity.addView(label(exercise.name, white, 18f, true))
        identity.addView(label("Título, descrição e GIF vêm da aba Exercícios.", muted, 13f, false))
        val replaceActions = LinearLayout(this)
        replaceActions.orientation = LinearLayout.HORIZONTAL
        val replace = actionButton("Trocar pelo catálogo", surface3, green)
        replace.setOnClickListener {
            val excluded = plan.exercises.mapNotNull(ExercisePlan::catalogExerciseId).toMutableSet()
            exercise.catalogExerciseId?.let(excluded::remove)
            showCatalogExercisePicker("Trocar exercício", excluded) { selected ->
                val exercises = plan.exercises.toMutableList()
                exercises[exerciseIndex] = exercise.copy(
                    name = selected.name,
                    catalogExerciseId = selected.id,
                )
                replacePlanExercises(planIndex, exercises)
                Toast.makeText(this, "Exercício vinculado ao catálogo.", Toast.LENGTH_SHORT).show()
                render()
            }
        }
        replaceActions.addView(replace, LinearLayout.LayoutParams(0, dp(56), 1f))
        val recommended = actionButton("Troca recomendada", surface3, green)
        recommended.setOnClickListener {
            val currentCatalogExercise = catalogMatchForWorkoutExercise(exercise)
            if (currentCatalogExercise == null) {
                Toast.makeText(this, "Vincule este item ao catálogo primeiro.", Toast.LENGTH_SHORT).show()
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
                Toast.makeText(this, "Exercício recomendado aplicado.", Toast.LENGTH_SHORT).show()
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

        val save = actionButton("Salvar exercício", green, onGreen)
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
                Toast.makeText(this, "Exercício adicionado.", Toast.LENGTH_SHORT).show()
                render()
            }
        }
        row.addView(add, LinearLayout.LayoutParams(0, dp(56), 1f))
        val remove = actionButton("Remover", surface2, danger)
        remove.setOnClickListener {
            if (plan.exercises.size <= 1) {
                Toast.makeText(this, "Mantenha pelo menos um exercício.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val exercises = plan.exercises.toMutableList()
            exercises.removeAt(exerciseIndex)
            replacePlanExercises(planIndex, exercises)
            prefs.edit().putInt("editor_exercise", exerciseIndex.coerceAtMost(exercises.lastIndex)).apply()
            Toast.makeText(this, "Exercício removido.", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, "Não há outro exercício disponível no catálogo.", Toast.LENGTH_SHORT).show()
            return
        }
        val sheet = sheet(Mo2ActionIcon.Search, title, "${available.size} exercícios", fill = true)
        val list = ListView(this).apply {
            divider = null
            dividerHeight = dp(3)
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            setPadding(0, 0, 0, dp(Mo2Spacing.Md))
        }
        val empty = label("Nenhum exercício encontrado.", muted, 16f, false).apply { gravity = Gravity.CENTER }
        var query = ""
        var muscle = "Todos"
        var filtered = available
        fun refresh() {
            filtered = available.filter { (muscle == "Todos" || it.muscle == muscle) && matchesCatalogQuery(it, query) }
            list.adapter = catalogPickerAdapter(filtered)
            list.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
            empty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        }
        sheet.add(searchField("Buscar exercício") { text ->
            query = text
            refresh()
        })
        sheet.add(filterChips(listOf("Todos") + available.map { it.muscle }.distinct(), muscle) { chosen ->
            muscle = chosen
            refresh()
        }, Mo2Spacing.Sm)
        sheet.body.addView(list, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(Mo2Spacing.Md) })
        sheet.body.addView(empty, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        list.setOnItemClickListener { _, _, position, _ ->
            val chosen = filtered.getOrNull(position)
            sheet.dismiss()
            chosen?.let(onSelected)
        }
        refresh()
        sheet.show()
    }

    private fun exerciseThumbnail(exercise: CatalogExercise?): Mo2ExerciseThumbnailView {
        val animate = !prefs.getBoolean("accessibility_reduce_motion", false)
        return Mo2ExerciseThumbnailView(this, muted, surface3, animate).also { thumbnail ->
            thumbnail.bind(exercise?.links.orEmpty(), exercise?.mediaNote.orEmpty().isNotBlank())
        }
    }

    /** Area de toque de 48dp no canto; tocar explica o que a animacao tem de diferente. */
    private fun addApproximateMediaBadge(frame: FrameLayout, exercise: CatalogExercise) {
        if (exercise.mediaNote.isBlank()) return
        val touch = FrameLayout(this)
        touch.contentDescription = exercise.mediaNote
        touch.setOnClickListener { Toast.makeText(this, exercise.mediaNote, Toast.LENGTH_LONG).show() }
        touch.addView(Mo2ApproximateBadgeView(this), FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER))
        frame.addView(touch, FrameLayout.LayoutParams(dp(48), dp(48), Gravity.BOTTOM or Gravity.END).apply {
            setMargins(0, 0, dp(Mo2Spacing.Xs), dp(Mo2Spacing.Md))
        })
    }

    private fun exerciseThumbnailParams() =
        LinearLayout.LayoutParams(dp(Mo2ExerciseThumbnailView.WidthDp), dp(Mo2ExerciseThumbnailView.HeightDp))

    private fun catalogPickerAdapter(exercises: List<CatalogExercise>): ArrayAdapter<CatalogExercise> {
        return object : ArrayAdapter<CatalogExercise>(this, 0, exercises) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = convertView as? LinearLayout ?: LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(10), dp(10), dp(Mo2Spacing.Lg), dp(10))
                    addView(exerciseThumbnail(null), exerciseThumbnailParams())
                    addView(LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(label("", white, 16f, true))
                        addView(label("", muted, 14f, false))
                    }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = dp(14)
                    })
                    addView(Mo2ActionIconView(this@MainActivity, Mo2ActionIcon.Plus, green), LinearLayout.LayoutParams(dp(22), dp(22)))
                }
                row.background = Mo2Drawables.segment(this@MainActivity, surface2, position == 0, position == exercises.lastIndex)
                val exercise = exercises[position]
                (row.getChildAt(0) as Mo2ExerciseThumbnailView).bind(exercise.links, exercise.mediaNote.isNotBlank())
                val text = row.getChildAt(1) as LinearLayout
                (text.getChildAt(0) as TextView).text = exercise.name
                (text.getChildAt(1) as TextView).text = exercise.muscle + " · " +
                    Mo2ExerciseCatalogUiRules.equipmentLabel(exercise.name, exercise.equipment)
                return row
            }
        }
    }

    private fun planExerciseFromCatalog(exercise: CatalogExercise): ExercisePlan {
        return ExercisePlan(
            name = exercise.name,
            target = "3 x 10",
            rest = "60s",
            notes = exercise.technicalCare
                .ifBlank { exercise.description }
                .ifBlank { "Mantenha a execução controlada." },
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
        val ordered = alternatives.sortedByDescending { it.id == preferredId }.distinctBy(CatalogExercise::id)
        if (ordered.isEmpty()) {
            Toast.makeText(this, "Nenhuma alternativa recomendada disponível.", Toast.LENGTH_SHORT).show()
            return
        }
        val sheet = sheet(Mo2ActionIcon.Swap, "Trocar exercício", "No lugar de " + exercise.name)
        var chosen = ordered.first()
        val rows = mutableListOf<LinearLayout>()
        ordered.forEach { alternative ->
            val thumbnail = exerciseThumbnail(alternative).apply { layoutParams = exerciseThumbnailParams() }
            val detail = (if (alternative.id == preferredId) "Preferido · " else "") +
                Mo2ExerciseCatalogUiRules.equipmentLabel(alternative.name, alternative.equipment)
            rows += choiceRow(alternative.name, detail, alternative.id == chosen.id, thumbnail) {
                chosen = alternative
                ordered.forEachIndexed { index, item -> setChoice(rows[index], item.id == alternative.id) }
                rows.first().performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }.apply { contentDescription = "Trocar por " + alternative.name }
        }
        sheet.add(choiceGroup(rows))
        sheet.actions(primaryAction("Aplicar troca") {
            sheet.dismiss()
            onSelected(chosen)
        })
        sheet.show()
    }

    private fun runningPlanEditor(): View {
        val section = LinearLayout(this)
        section.orientation = LinearLayout.VERTICAL

        val calibration = card()
        calibration.orientation = LinearLayout.VERTICAL
        calibration.addView(label("Ajustes da corrida", green, 13f, true))
        calibration.addView(label("Calibre o ciclo inteiro; as edições individuais abaixo continuam preservadas.", muted, 14f, false))
        val speed = input("Ajuste de velocidade km/h", prefs.getString("running_speed_offset", "0.0") ?: "0.0")
        val scale = input("Multiplicador de distância", prefs.getString("running_distance_scale", "1.00") ?: "1.00")
        val start = input("Início do ciclo aaaa-mm-dd", prefs.getString("running_plan_start_day", dayKey()) ?: dayKey())
        calibration.addView(speed)
        calibration.addView(scale)
        calibration.addView(start)
        calibration.addView(label("Exemplo: velocidade 0.3 soma 0,3 km/h; distância 0.90 usa 90% de cada etapa.", muted, 13f, false))

        val save = actionButton("Salvar ajustes da corrida", green, onGreen)
        save.setOnClickListener {
            val speedValue = speed.textValue().replace(',', '.').toDoubleOrNull() ?: 0.0
            val scaleValue = (scale.textValue().replace(',', '.').toDoubleOrNull() ?: 1.0).coerceIn(0.60, 1.40)
            val startDay = start.textValue().trim()
            if (!isValidDayKey(startDay)) {
                Toast.makeText(this, "Use uma data válida no formato aaaa-mm-dd.", Toast.LENGTH_SHORT).show()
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
        selector.addView(label("Planejamento de corrida", Mo2Colors.Running, 13f, true))
        selector.addView(label("Escolha a semana e a sessão que deseja alterar.", white, 19f, true))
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
                weekdayNames()[workout.dayIndex - 1] + " · " + workout.title +
                    (if (workout.isRace) " · prova" else ""),
                if (workout.isRace) green else white,
                16f,
                true,
            ))
            row.addView(label(
                formatDayForDisplay(scheduledDayFor(workout)) + " · " + workout.stages.size + " etapas · " +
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
        details.addView(label("Editar sessão", Mo2Colors.Running, 13f, true))
        var selectedDayIndex = selectedWorkout.dayIndex.coerceIn(1, 7)
        val title = input("Nome da corrida", selectedWorkout.title)
        val focus = input("Objetivo", selectedWorkout.focus)
        val description = textArea("Descrição", selectedWorkout.description)
        val week = input("Semana do ciclo", selectedWorkout.week.toString())
        week.inputType = InputType.TYPE_CLASS_NUMBER
        details.addView(title)
        details.addView(focus)
        details.addView(description)
        details.addView(week)
        details.addView(label("Dia da semana", muted, 13f, true))
        details.addView(weekdaySelector(selectedDayIndex) { dayIndex -> selectedDayIndex = dayIndex })
        val saveWorkout = actionButton("Salvar sessão", green, onGreen)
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
        stages.addView(label("Etapas", Mo2Colors.Running, 13f, true))
        val selectedStageIndex = prefs.getInt("editor_running_stage", 0).coerceIn(selectedWorkout.stages.indices)
        selectedWorkout.stages.forEachIndexed { index, stage ->
            val active = index == selectedStageIndex
            val stageButton = actionButton(
                (index + 1).toString() + ". " + stage.title + " · " + formatKm(stage.distanceKm) +
                    " · " + formatSpeed(stage.speedKmh) + " · " + formatPaceForSpeed(stage.speedKmh),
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
        val distance = input("Distância km", selectedStage.distanceKm.toString())
        val stageSpeed = input("Velocidade km/h", selectedStage.speedKmh.toString())
        val note = textArea("Orientação da etapa", selectedStage.note)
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
            focus = "Objetivo da sessão",
            description = "Edite o dia e as etapas antes de iniciar.",
            stages = listOf(RunningStage("Etapa 1", 1.0, 7.0, "Ritmo confortável.")),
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
            Toast.makeText(this, "Informe semana e nome válidos.", Toast.LENGTH_SHORT).show()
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
        Toast.makeText(this, "Sessão de corrida salva.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun duplicateRunningPlanWorkout(workout: RunningWorkout) {
        val copy = workout.copy(id = "custom-run-" + System.currentTimeMillis(), title = workout.title + " cópia")
        saveRunningPlan(runningPlan + copy)
        prefs.edit().putString("editor_running_workout_id", copy.id).putInt("editor_running_stage", 0).apply()
        Toast.makeText(this, "Sessão duplicada.", Toast.LENGTH_SHORT).show()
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
        Toast.makeText(this, "Sessão removida; o histórico foi preservado.", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, "Revise nome, distância e velocidade da etapa.", Toast.LENGTH_SHORT).show()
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


    private var historyVisibleActivities = HISTORY_PAGE_SIZE

    private fun renderHistory(root: LinearLayout) {
        val strengthLogs = filteredStrengthHistory()
        val strengthActivities = strengthHistoryActivities(strengthLogs, filteredStrengthSessionHistory())
        val runs = filteredRunHistory()
        root.addView(historyTypeSelectorPanel())
        root.addView(historyPeriodPanel())
        if (allLogs().length() == 0 && runLogs().length() == 0 && strengthSessionLogs().length() == 0) {
            // Sem nenhum registro, a tela continua com o resumo zerado e o convite para comecar.
            root.addView(historyStableSummaryPanel(strengthLogs, strengthActivities, runs))
            root.addView(historyCalendarPanel())
            root.addView(historyTrendPanel(strengthLogs, runs))
            root.addView(historyActivityPanel(strengthActivities, runs))
            root.addView(historyPersonalRecordsPanel())
            return
        }
        root.addView(historySummaryHero(strengthLogs, strengthActivities, runs))
        root.addView(historyCalendarPanel())
        val activityPanel = historyActivityPanel(strengthActivities, runs)
        root.addView(activityPanel)
        if (requestedSection == "activity") pageScrollTarget = activityPanel
        val trendPanel = historyWeeksPanel(strengthLogs, runs)
        root.addView(trendPanel)
        if (requestedSection == "trend") pageScrollTarget = trendPanel
        val recordsPanel = historyRecordCards()
        root.addView(recordsPanel)
        if (requestedSection == "records") pageScrollTarget = recordsPanel
        if (strengthLogs.isNotEmpty()) root.addView(exerciseEvolutionPanel(strengthLogs))
    }

    private fun historySummaryHero(
        strengthLogs: List<JSONObject>,
        strengthActivities: List<HistoryActivity>,
        runs: List<JSONObject>,
    ): View {
        val onSoft = Mo2Colors.OnPrimarySoft
        val total = strengthActivities.size + runs.size
        val volume = strengthLogs.sumOf { it.optDouble("load") * it.optInt("reps") }.roundToInt()
        val activeDays = (strengthActivities.map { it.item.optString("day") } + runs.map { it.optString("day") })
            .filter { it.isNotBlank() }.toSet().size
        val box = heroBox()
        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER_VERTICAL
        head.addView(label(total.toString(), onSoft, 60f, true).apply {
            includeFontPadding = false
            letterSpacing = -0.04f
        })
        head.addView(label(
            (if (total == 1) "atividade" else "atividades") + "\nem $activeDays " + (if (activeDays == 1) "dia" else "dias"),
            onSoft, 16f, true,
        ), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(Mo2Spacing.Md) })
        box.addView(head)
        if (strengthActivities.isNotEmpty() && runs.isNotEmpty()) {
            val split = LinearLayout(this)
            split.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            listOf(Mo2Colors.PrimaryBar to strengthActivities.size, Mo2Colors.RunningBar to runs.size).forEachIndexed { index, (color, count) ->
                split.addView(View(this).apply { background = rounded(color, dp(Mo2Radius.Pill)) },
                    LinearLayout.LayoutParams(0, dp(12), count.toFloat()).apply { marginStart = if (index == 0) 0 else dp(4) })
            }
            box.addView(split, matchWrap(top = Mo2Spacing.Md))
        }
        box.addView(statTiles(listOf(
            strengthActivities.size.toString() to if (strengthActivities.size == 1) "treino" else "treinos",
            formatThousands(volume) to "kg",
            formatKm(roundKm(runs.sumOf { it.optDouble("distance") })).removeSuffix(" km") to "km",
        )), matchWrap(top = Mo2Spacing.Md))
        return box
    }

    /** Oito semanas em um so cartao; com os dois tipos, um seletor alterna o grafico. */
    private fun historyWeeksPanel(strengthLogs: List<JSONObject>, runs: List<JSONObject>): View {
        val points = historyWeekPoints(strengthLogs, runs)
        val type = prefs.getString("history_type", "all") ?: "all"
        val outer = LinearLayout(this)
        outer.orientation = LinearLayout.VERTICAL
        outer.addView(sectionTitle("Últimas 8 semanas"))
        val box = heroBox(surface)
        val switcher = FrameLayout(this)
        val host = FrameLayout(this)
        fun show(strength: Boolean) {
            host.removeAllViews()
            host.addView(historyTrendCard(if (strength) "Musculação" else "Corrida", points, strength))
            if (type != "all") return
            switcher.removeAllViews()
            switcher.addView(connectedGroup(
                listOf("Musculação" to "Musculação", "Corrida" to "Corrida"),
                if (strength) 0 else 1,
                if (strength) Mo2Colors.PrimarySoft else Mo2Colors.RunningSoft,
                if (strength) Mo2Colors.OnPrimarySoft else Mo2Colors.OnRunningSoft,
            ) { index -> show(index == 0) })
        }
        show(type != "run")
        if (type == "all") box.addView(switcher, matchWrap(bottom = Mo2Spacing.Sm))
        box.addView(host, matchWrap())
        outer.addView(box)
        return outer
    }

    private fun historyRecordCards(): View {
        val type = prefs.getString("history_type", "all") ?: "all"
        val strengthLogs = historyJsonItems(allLogs()).filter { it.optDouble("load") > 0.0 && it.optInt("reps") > 0 }
        val runs = historyJsonItems(runLogs()).filter { it.optDouble("distance") > 0.0 }
        val outer = LinearLayout(this)
        outer.orientation = LinearLayout.VERTICAL
        outer.addView(sectionTitle("Recordes"))
        val cards = LinearLayout(this)
        fun record(value: String, title: String, detail: String, tone: Mo2Tone, icon: Mo2ActionIcon) {
            val card = LinearLayout(this)
            card.orientation = LinearLayout.VERTICAL
            card.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg))
            card.background = rounded(tone.soft, dp(28))
            card.addView(Mo2ActionIconView(this, icon, tone.onSoft), LinearLayout.LayoutParams(dp(24), dp(24)))
            card.addView(fitText(label(value, tone.onSoft, 24f, true), singleLine = true).apply { maxLines = 1 }, matchWrap(top = Mo2Spacing.Md))
            card.addView(label(title, tone.onSoft, 14f, true))
            card.addView(label(detail, tone.onSoft, 13f, false).apply {
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            })
            cards.addView(card, LinearLayout.LayoutParams(dp(164), LinearLayout.LayoutParams.MATCH_PARENT).apply { marginEnd = dp(Mo2Spacing.Sm) })
        }
        if (type != "run") {
            strengthLogs.maxByOrNull { it.optDouble("load") }?.let {
                record(formatLoad(it.optDouble("load")), "Maior carga", it.optString("exercise", "Exercício"), Mo2Tone.Primary, Mo2ActionIcon.Dumbbell)
            }
            strengthLogs.maxByOrNull { estimatedOneRepMax(it) }?.let {
                record(formatLoad(estimatedOneRepMax(it)), "1RM estimado", it.optString("exercise", "Exercício"), Mo2Tone.Primary, Mo2ActionIcon.StarFilled)
            }
        }
        if (type != "strength") {
            runs.maxByOrNull { it.optDouble("distance") }?.let {
                record(formatKm(it.optDouble("distance")), "Mais longa", formatDayForDisplay(it.optString("day")) + " · " + runLogTitle(it), Mo2Tone.Running, Mo2ActionIcon.Target)
            }
            runs.filter { it.optDouble("distance") >= 1.0 && historyRunPaceSeconds(it) > 0L }.minByOrNull { historyRunPaceSeconds(it) }?.let {
                record(formatPaceSeconds(historyRunPaceSeconds(it)), "Melhor ritmo", formatDayForDisplay(it.optString("day")) + " · " + formatKm(it.optDouble("distance")), Mo2Tone.Running, Mo2ActionIcon.Chart)
            }
        }
        if (cards.childCount == 0) {
            outer.addView(lineGroup(listOf(lineRow("Ainda sem recordes", "Registre cargas ou corridas", iconCircle(Mo2ActionIcon.Star, Mo2Tone.Primary))), surface))
            return outer
        }
        outer.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(cards)
        })
        val best = strengthLogs.groupBy { it.optString("exercise", "Exercício") }
            .mapValues { entry -> entry.value.maxOf { estimatedOneRepMax(it) } }
            .entries.sortedByDescending { it.value }.take(5)
        if (type != "run" && best.size > 1) {
            outer.addView(label("1RM estimado por exercício", muted, 14f, true), matchWrap(top = Mo2Spacing.Lg, bottom = Mo2Spacing.Sm).apply { marginStart = dp(Mo2Spacing.Xs) })
            outer.addView(lineGroup(best.map { lineRow(it.key, "", null, lineValue(formatLoad(it.value))) }, surface))
        }
        return outer
    }

    private fun formatThousands(value: Int): String = String.format(Locale("pt", "BR"), "%,d", value)

    /** Botão de três pontos com as ações de um item da lista. */
    private fun overflowButton(description: String, actions: List<Pair<String, () -> Unit>>): View {
        val button = workoutIconButton(Mo2ActionIcon.More, muted, android.graphics.Color.TRANSPARENT, description)
        button.setOnClickListener {
            val popup = PopupMenu(this, button)
            actions.forEachIndexed { index, action -> popup.menu.add(0, index, index, action.first) }
            popup.setOnMenuItemClickListener { item ->
                actions[item.itemId].second()
                true
            }
            popup.show()
        }
        button.layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        return button
    }

    private fun historyStableSummaryPanel(
        strengthLogs: List<JSONObject>,
        strengthActivities: List<HistoryActivity>,
        runs: List<JSONObject>,
    ): View {
        val onSoft = Mo2Colors.OnPrimarySoft
        val volume = strengthLogs.sumOf { it.optDouble("load") * it.optInt("reps") }.roundToInt()
        val distance = roundKm(runs.sumOf { it.optDouble("distance") })
        val total = strengthActivities.size + runs.size
        val activeDays = (strengthActivities.map { it.item.optString("day") } + runs.map { it.optString("day") })
            .filter { it.isNotBlank() }.toSet().size
        val bestLoad = strengthLogs.maxOfOrNull { it.optDouble("load") } ?: 0.0
        val box = card(Mo2Colors.PrimarySoft)
        box.orientation = LinearLayout.VERTICAL
        box.background = rounded(Mo2Colors.PrimarySoft, dp(32))
        box.setPadding(dp(Mo2Spacing.Xl), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl))
        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER_VERTICAL
        head.addView(label(total.toString(), onSoft, 60f, true).apply {
            includeFontPadding = false
            letterSpacing = -0.04f
        })
        head.addView(label(
            (if (total == 1) "atividade" else "atividades") + "\nem $activeDays " + (if (activeDays == 1) "dia" else "dias"),
            onSoft, 16f, true,
        ).apply { setPadding(dp(Mo2Spacing.Md), 0, 0, 0) })
        box.addView(head)
        val metrics = LinearLayout(this)
        listOf(
            strengthActivities.size.toString() to if (strengthActivities.size == 1) "treino" else "treinos",
            formatThousands(volume) + " kg" to "volume",
            formatKm(distance) to "de corrida",
        ).forEach { (value, caption) ->
            val column = LinearLayout(this)
            column.orientation = LinearLayout.VERTICAL
            column.addView(label(value, onSoft, 16f, true).apply {
                maxLines = 1
                setAutoSizeTextTypeUniformWithConfiguration(12, accessibleTextSize(18f).roundToInt(), 1, TypedValue.COMPLEX_UNIT_SP)
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(28)))
            column.addView(label(caption, onSoft, 14f, false))
            metrics.addView(column, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(Mo2Spacing.Sm)
            })
        }
        box.addView(metrics, matchWrap(top = Mo2Spacing.Md))
        if (strengthLogs.isNotEmpty()) {
            box.addView(
                label(formatThousands(strengthLogs.size) + " séries · maior carga " + formatLoad(bestLoad), onSoft, 14f, false),
                matchWrap(top = Mo2Spacing.Md),
            )
        }
        return box
    }


    private fun historyTypeSelectorPanel(): View {
        val types = listOf("all", "run", "strength")
        val selected = types.indexOf(prefs.getString("history_type", "all")).coerceAtLeast(0)
        return connectedGroup(
            listOf("Todos" to "Todos", "Corrida" to "Corrida", "Musculação" to "Musculação"),
            selected,
        ) { index ->
            prefs.edit().putString("history_type", types[index]).apply()
            historyVisibleActivities = HISTORY_PAGE_SIZE
            render()
        }
    }

    private fun historyPeriodPanel(): View {
        val scroll = HorizontalScrollView(this)
        scroll.isHorizontalScrollBarEnabled = false
        val row = LinearLayout(this)
        fun chip(text: String, active: Boolean, onClick: () -> Unit) {
            val chip = label(text, if (active) Mo2Colors.OnPrimarySoft else muted, 14f, true)
            chip.gravity = Gravity.CENTER
            chip.setPadding(dp(18), 0, dp(18), 0)
            chip.background = GradientDrawable().apply {
                cornerRadius = dp(if (active) 24 else 14).toFloat()
                if (active) setColor(Mo2Colors.PrimarySoft) else setStroke(dp(1), Mo2Colors.Outline)
            }
            chip.isSelected = active
            chip.isFocusable = true
            chip.setOnClickListener { onClick() }
            row.addView(chip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(48)).apply { marginEnd = dp(Mo2Spacing.Sm) })
        }
        val selectedDay = prefs.getString("history_calendar_day", "").orEmpty()
        if (selectedDay.isNotBlank()) {
            chip(formatDayForDisplay(selectedDay) + "  ×", true) { clearHistoryCalendarDay() }
            (row.getChildAt(0) as TextView).contentDescription = "Dia " + formatDayForDisplay(selectedDay) + ", remover filtro"
        }
        val periods = listOf(30 to "30 dias", 90 to "90 dias", 0 to "Tudo").map { (days, text) -> days.takeIf { it > 0 } to text }
        periods.forEach { (value, text) -> chip(text, historyQuickPeriodActive(value)) { applyHistoryQuickPeriod(value) } }
        val custom = prefs.getString("history_query", "").orEmpty().isNotBlank() ||
            (selectedDay.isBlank() && periods.none { historyQuickPeriodActive(it.first) })
        chip(if (custom) "Filtros ativos" else "Mais filtros", custom) { showHistoryFilterSheet() }
        scroll.addView(row)
        scroll.layoutParams = matchWrap(bottom = Mo2Spacing.Sm)
        return scroll
    }

    private fun showHistoryFilterSheet() {
        val sheet = sheet(Mo2ActionIcon.Filter, "Filtrar histórico")
        var text = prefs.getString("history_query", "").orEmpty()
        val search = searchField("Exercício, treino ou observação") { text = it }
        (search.getChildAt(1) as EditText).setText(text)
        sheet.add(search)
        val from = DateField("De", prefs.getString("history_from", "").orEmpty(), empty = "Início")
        val to = DateField("Até", prefs.getString("history_to", "").orEmpty(), empty = "Hoje")
        sheet.section("Período")
        val quick = LinearLayout(this)
        listOf(7 to "7 dias", 30 to "30 dias", 90 to "90 dias", 0 to "Tudo").forEachIndexed { index, (days, name) ->
            val chip = label(name, white, 14f, true)
            chip.gravity = Gravity.CENTER
            chip.isFocusable = true
            chip.background = Mo2Drawables.connected(this, surface2, index == 0, index == 3, false)
            chip.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, 12)
            chip.setOnClickListener {
                from.set(if (days == 0) "" else historyDateOffset(-(days - 1)))
                to.set(if (days == 0) "" else dayKey())
            }
            quick.addView(chip, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginStart = if (index == 0) 0 else dp(3) })
        }
        sheet.add(quick, Mo2Spacing.Sm)
        sheet.add(from, Mo2Spacing.Sm)
        sheet.add(to, Mo2Spacing.Sm)
        sheet.actions(primaryAction("Aplicar") {
            if (from.day.isNotBlank() && to.day.isNotBlank() && from.day > to.day) {
                Toast.makeText(this, "A data inicial deve vir antes da data final.", Toast.LENGTH_SHORT).show()
                return@primaryAction
            }
            prefs.edit()
                .putString("history_from", from.day)
                .putString("history_to", to.day)
                .putString("history_query", text.trim())
                .remove("history_calendar_day")
                .apply()
            sheet.dismiss()
            render()
        }, tonalAction("Limpar") {
            prefs.edit()
                .remove("history_from")
                .remove("history_to")
                .remove("history_query")
                .remove("history_calendar_day")
                .putString("history_type", "all")
                .apply()
            sheet.dismiss()
            render()
        })
        sheet.show()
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

        val box = card(surface)
        box.orientation = LinearLayout.VERTICAL
        box.background = rounded(surface, dp(32))
        box.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md))

        val header = LinearLayout(this)
        header.gravity = Gravity.CENTER_VERTICAL
        val title = label(monthTitle, white, 19f, true)
        title.isFocusable = true
        title.gravity = Gravity.CENTER_VERTICAL
        title.minHeight = dp(48)
        title.setPadding(dp(Mo2Spacing.Sm), 0, 0, 0)
        title.contentDescription = "$monthTitle, toque para voltar ao mês atual"
        title.setOnClickListener { showCurrentHistoryMonth() }
        header.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val previous = workoutIconButton(Mo2ActionIcon.ChevronLeft, white, surface2, "Mês anterior")
        previous.setOnClickListener { shiftHistoryCalendarMonth(-1) }
        header.addView(previous, LinearLayout.LayoutParams(dp(48), dp(48)))
        val next = workoutIconButton(Mo2ActionIcon.ChevronRight, white, surface2, "Próximo mês")
        next.setOnClickListener { shiftHistoryCalendarMonth(1) }
        header.addView(next, LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginStart = dp(Mo2Spacing.Xs) })
        box.addView(header)

        val weekdays = LinearLayout(this)
        listOf("S", "T", "Q", "Q", "S", "S", "D").forEach { weekday ->
            val view = label(weekday, muted, 13f, true)
            view.gravity = Gravity.CENTER
            view.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            weekdays.addView(view, LinearLayout.LayoutParams(0, dp(28), 1f))
        }
        box.addView(weekdays)

        val firstDayOffset = (month.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val daysInMonth = month.getActualMaximum(Calendar.DAY_OF_MONTH)
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        repeat((firstDayOffset + daysInMonth + 6) / 7) { rowIndex ->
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
                    week.addView(cell, LinearLayout.LayoutParams(0, dp(48), 1f))
                } else {
                    week.addView(View(this), LinearLayout.LayoutParams(0, dp(48), 1f))
                }
            }
            box.addView(week)
        }

        val monthActivities = activities.filterKeys { it.startsWith(monthKey) }.values
        val strengthCount = monthActivities.sumOf { it.strengthWorkouts }
        val runCount = monthActivities.sumOf { it.runs }
        val legend = LinearLayout(this)
        legend.gravity = Gravity.CENTER_VERTICAL
        legend.setPadding(dp(Mo2Spacing.Sm), dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Xs))
        fun legendItem(color: Int, radius: Int, text: String) {
            val mark = View(this)
            mark.background = rounded(color, dp(radius))
            legend.addView(mark, LinearLayout.LayoutParams(dp(14), dp(14)))
            legend.addView(label(text, muted, 13f, false).apply { setPadding(dp(6), 0, dp(Mo2Spacing.Md), 0) },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        legendItem(Mo2Colors.PrimaryBar, 4, "$strengthCount " + if (strengthCount == 1) "treino" else "treinos")
        legendItem(Mo2Colors.RunningBar, 7, "$runCount " + (if (runCount == 1) "corrida" else "corridas") +
            ", " + formatKm(monthActivities.sumOf { it.runningDistance }))
        box.addView(legend)
        return box
    }

    private fun historyCalendarDayCell(
        dayNumber: Int,
        dateKey: String,
        summary: HistoryCalendarSummary,
        selected: Boolean,
        today: Boolean,
    ): View {
        val cell = Mo2CalendarDayView(this, dayNumber, summary.strengthWorkouts > 0, summary.runs > 0, selected, today)
        val parts = mutableListOf(formatDayForDisplay(dateKey))
        if (today) parts += "hoje"
        if (summary.strengthWorkouts > 0) parts += "musculação"
        if (summary.runs > 0) parts += "corrida, " + formatKm(summary.runningDistance)
        if (summary.strengthWorkouts == 0 && summary.runs == 0) parts += "sem atividade"
        if (selected) parts += "selecionado"
        cell.contentDescription = parts.joinToString(", ")
        cell.setOnClickListener { if (selected) clearHistoryCalendarDay() else selectHistoryCalendarDay(dateKey) }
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



    private fun historyTrendPanel(
        strengthLogs: List<JSONObject>,
        runs: List<JSONObject>,
    ): View {
        val points = historyWeekPoints(strengthLogs, runs)
        val selectedType = prefs.getString("history_type", "all") ?: "all"
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.addView(sectionTitle("Últimas 8 semanas"))
        val group = LinearLayout(this)
        group.orientation = LinearLayout.VERTICAL
        if (selectedType != "run") group.addView(historyTrendCard("Musculação", points, true))
        if (selectedType != "strength") group.addView(historyTrendCard("Corrida", points, false))
        box.addView(styleSegments(group))
        return box
    }

    private fun historyTrendCard(title: String, points: List<Mo2HistoryPoint>, strength: Boolean): View {
        val values = points.map { if (strength) it.strengthVolume else it.runningDistance }
        fun format(value: Double) = if (strength) formatThousands(value.roundToInt()) + " kg" else formatKm(value)
        val current = values.lastOrNull() ?: 0.0
        val previous = values.getOrNull(values.lastIndex - 1) ?: 0.0
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER_VERTICAL
        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        text.addView(label("$title, esta semana", muted, 14f, false))
        text.addView(label(format(current), white, 26f, true))
        head.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(workoutInfoChip(
            historyTrendComparison(current, previous),
            if (strength) Mo2Colors.PrimarySoft else Mo2Colors.RunningSoft,
            if (strength) Mo2Colors.OnPrimarySoft else Mo2Colors.OnRunningSoft,
        ).apply { (layoutParams as LinearLayout.LayoutParams).marginEnd = 0 })
        box.addView(head)
        val chart = Mo2HistoryChartView(
            this,
            points.map { it.label.trimStart('0').replace("/0", "/") },
            values,
            if (strength) Mo2Colors.PrimaryBar else Mo2Colors.RunningBar,
            if (strength) green else Mo2Colors.Running,
            title + ", últimas oito semanas: " + points.indices.joinToString("; ") { points[it].label + ", " + format(values[it]) },
        )
        box.addView(chart, matchWrap(top = Mo2Spacing.Md))
        box.addView(label("Maior semana: " + format(values.maxOrNull() ?: 0.0), muted, 14f, false), matchWrap(top = Mo2Spacing.Sm))
        return box
    }


    private fun historyTrendComparison(current: Double, previous: Double): String = when {
        current <= 0.0 && previous <= 0.0 -> "Sem registro"
        previous <= 0.0 -> "Novo na semana"
        else -> {
            val percent = (((current - previous) / previous) * 100.0).roundToInt()
            (if (percent > 0) "+" else if (percent < 0) "−" else "") + kotlin.math.abs(percent) + "% na semana"
        }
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
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        val outer = LinearLayout(this)
        outer.orientation = LinearLayout.VERTICAL
        outer.addView(sectionTitle("Recordes de todo o histórico"))

        var hasRecord = false
        if (selectedType != "run" && strengthLogs.isNotEmpty()) {
            hasRecord = true
            val maxLoad = strengthLogs.maxByOrNull { it.optDouble("load") }
            val bestEstimated = strengthLogs.maxByOrNull { estimatedOneRepMax(it) }
            if (maxLoad != null) {
                box.addView(historyRecordRow(
                    title = "Maior carga",
                    value = formatLoad(maxLoad.optDouble("load")),
                    detail = maxLoad.optString("exercise", "Exercício") + " · " + maxLoad.optInt("reps") + " reps · " + maxLoad.optString("day"),
                    color = green,
                ))
            }
            if (bestEstimated != null) {
                box.addView(historyRecordRow(
                    title = "Melhor 1RM estimado",
                    value = formatLoad(estimatedOneRepMax(bestEstimated)),
                    detail = bestEstimated.optString("exercise", "Exercício") + ", fórmula de Epley",
                    color = green,
                ))
            }

            strengthLogs
                .groupBy { it.optString("exercise", "Exercício") }
                .mapValues { entry -> entry.value.maxByOrNull { estimatedOneRepMax(it) }!! }
                .entries
                .sortedByDescending { estimatedOneRepMax(it.value) }
                .take(5)
                .forEach { entry ->
                    val item = entry.value
                    box.addView(historyRecordRow(
                        title = entry.key,
                        value = formatLoad(estimatedOneRepMax(item)),
                        detail = "1RM estimado, série de " + formatLoad(item.optDouble("load")) + " × " + item.optInt("reps"),
                        color = green,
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
                    detail = runLogTitle(longest) + " · " + formatDayForDisplay(longest.optString("day")),
                    color = Mo2Colors.Running,
                ))
            }
            if (fastest != null) {
                box.addView(historyRecordRow(
                    title = "Melhor ritmo (mínimo 1 km)",
                    value = formatPaceSeconds(historyRunPaceSeconds(fastest)),
                    detail = formatKm(fastest.optDouble("distance")) + " · " + formatDayForDisplay(fastest.optString("day")),
                    color = Mo2Colors.Running,
                ))
            } else if (runs.any { it.optDouble("distance") >= 1.0 }) {
                box.addView(label(
                    "Melhor ritmo indisponível: o registro precisa ter duração ou velocidade plausível.",
                    muted,
                    13f,
                    false,
                ))
            }
        }

        if (!hasRecord) {
            box.addView(label("Registre cargas ou corridas para liberar seus recordes pessoais.", muted, 14f, false))
        }
        outer.addView(styleSegments(box))
        return outer
    }

    private fun historyRecordRow(
        title: String,
        value: String,
        detail: String,
        color: Int,
    ): View {
        val run = color == Mo2Colors.Running
        return Mo2Components.listItem(
            this,
            Mo2ActionIconView(this, if (run) Mo2ActionIcon.Target else Mo2ActionIcon.Dumbbell, if (run) Mo2Colors.OnRunningSoft else Mo2Colors.OnPrimarySoft),
            if (run) Mo2Colors.RunningSoft else Mo2Colors.PrimarySoft,
            title,
            detail,
            label(value, white, 16f, true),
        )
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
        val outer = LinearLayout(this)
        outer.orientation = LinearLayout.VERTICAL
        outer.addView(sectionTitle("Evolução por exercício"))
        val rows = strengthLogs.groupBy { it.optString("exercise").ifBlank { "Exercício" } }.entries
            .sortedByDescending { entry -> entry.value.sumOf { it.optDouble("load") * it.optInt("reps") } }
            .take(8)
            .map { entry ->
                val items = entry.value.sortedBy { it.optString("day") + it.optString("time") }
                val delta = items.last().optDouble("load") - items.first().optDouble("load")
                val chip = when {
                    delta > 0.0 -> workoutInfoChip("+" + formatLoad(delta), Mo2Colors.PrimarySoft, Mo2Colors.OnPrimarySoft)
                    delta < 0.0 -> workoutInfoChip("−" + formatLoad(-delta), Mo2Colors.WarningSoft, Mo2Colors.OnWarningSoft)
                    else -> workoutInfoChip("igual")
                }
                (chip.layoutParams as LinearLayout.LayoutParams).marginEnd = 0
                lineRow(entry.key, "Melhor " + formatLoad(items.maxOf { it.optDouble("load") }) + " · " + items.size + if (items.size == 1) " série" else " séries", null, chip)
            }
        outer.addView(lineGroup(rows, surface))
        return outer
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
        box.addView(sectionTitle("Atividades"))

        if (activities.isEmpty()) {
            val empty = card(surface)
            empty.orientation = LinearLayout.VERTICAL
            empty.addView(label("Nenhuma atividade encontrada", white, 16f, true))
            empty.addView(label("Mude os filtros ou registre um novo treino.", muted, 14f, false))
            box.addView(empty)
            return box
        }

        val group = LinearLayout(this)
        group.orientation = LinearLayout.VERTICAL
        activities.take(historyVisibleActivities).forEach { activity -> group.addView(historyActivityCard(activity)) }
        box.addView(styleSegments(group))
        val remaining = activities.size - historyVisibleActivities
        if (remaining > 0) {
            val more = actionButton("Mostrar mais ($remaining)", surface2, white)
            more.setOnClickListener {
                historyVisibleActivities += HISTORY_PAGE_SIZE
                render()
            }
            box.addView(buttonParams(more))
        }
        return box
    }

    /** Registros antigos guardam "Terca - Nome"; na tela o dia ja aparece na data. */
    private fun runLogTitle(item: JSONObject): String = item.optString("workout_title", "Corrida")
        .replace(Regex("^(Segunda|Ter[cç]a|Quarta|Quinta|Sexta|S[aá]bado|Domingo) - "), "")

    private fun historyDateTime(day: String, time: String): String {
        val locale = Locale("pt", "BR")
        val parsed = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day) }.getOrNull() ?: return "$day $time".trim()
        val weekday = SimpleDateFormat("EEE", locale).format(parsed).trimEnd('.').replaceFirstChar { it.uppercase() }
        val date = SimpleDateFormat("d MMM", locale).format(parsed).trimEnd('.')
        return "$weekday., $date." + if (time.isBlank()) "" else " às $time"
    }

    private fun historyActivityRow(
        run: Boolean,
        title: String,
        lines: List<Pair<String, Int>>,
        menu: View,
    ): LinearLayout {
        val row = LinearLayout(this)
        row.gravity = Gravity.TOP
        val circle = FrameLayout(this)
        circle.background = rounded(if (run) Mo2Colors.RunningSoft else Mo2Colors.PrimarySoft, dp(Mo2Radius.Pill))
        val iconView: View = if (run) {
            Mo2NavIconView(this, Mo2NavIcon.Running, Mo2Colors.OnRunningSoft)
        } else {
            Mo2ActionIconView(this, Mo2ActionIcon.Dumbbell, Mo2Colors.OnPrimarySoft)
        }
        circle.addView(iconView, FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
        row.addView(circle, LinearLayout.LayoutParams(dp(44), dp(44)))
        val text = LinearLayout(this)
        text.orientation = LinearLayout.VERTICAL
        text.addView(label(title, white, 16f, true))
        lines.forEach { (line, color) -> text.addView(label(line, color, 14f, false)) }
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(14) })
        row.addView(menu)
        return row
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
        val exercises = sets.map { it.optString("exercise", "Exercício") }.distinct()
        val volume = sets.sumOf { it.optDouble("load") * it.optInt("reps") }.roundToInt()
        val partial = jsonStringList(completion?.optJSONArray("partial_exercises"))
        val skipped = jsonStringList(completion?.optJSONArray("skipped_exercises"))
        val toggle = { toggleHistoryExpansion("history_expanded_strength", expansionKey, expanded) }

        val state = listOfNotNull(
            if (completion == null) "Não concluído" else null,
            if (partial.isEmpty()) null else "${partial.size} incompleto" + if (partial.size == 1) "" else "s",
            if (skipped.isEmpty()) null else "${skipped.size} pulado" + if (skipped.size == 1) "" else "s",
        ).joinToString(" · ")
        val lines = mutableListOf(historyDateTime(day, item.optString("time")) to muted)
        if (!expanded) lines += (sets.size.toString() + (if (sets.size == 1) " série · " else " séries · ") + formatThousands(volume) + " kg") to white
        if (state.isNotBlank()) lines += state to amber

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.addView(historyActivityRow(
            false, plan, lines,
            overflowButton("Opções de $plan", listOf(
                (if (expanded) "Ocultar séries" else "Ver e editar séries") to toggle,
                "Excluir treino" to { showDeleteStrengthHistorySessionDialog(activity) },
            )),
        ))
        if (expanded) {
            box.addView(statTiles(listOf(
                exercises.size.toString() to if (exercises.size == 1) "exercício" else "exercícios",
                sets.size.toString() to if (sets.size == 1) "série" else "séries",
                formatThousands(volume) + " kg" to "volume",
            ), Mo2Colors.PrimarySoft, Mo2Colors.OnPrimarySoft, Mo2Colors.OnPrimarySoft), matchWrap(top = Mo2Spacing.Md))
            sets.groupBy { it.optString("exercise", "Exercício") }.forEach { entry -> box.addView(strengthHistoryExercise(entry.key, entry.value, entry.key in partial)) }
            if (skipped.isNotEmpty()) box.addView(label("Pulado: " + skipped.joinToString(", "), muted, 14f, false), matchWrap(top = Mo2Spacing.Md))
        }
        box.isFocusable = true
        box.setOnClickListener { toggle() }
        return box
    }

    private fun strengthHistoryExercise(name: String, sets: List<JSONObject>, partial: Boolean): View {
        val block = LinearLayout(this)
        block.orientation = LinearLayout.VERTICAL
        block.background = rounded(surface2, dp(20))
        block.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Xs))
        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER_VERTICAL
        head.addView(label(name, white, 16f, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        if (partial) head.addView(workoutInfoChip("Incompleto", Mo2Colors.WarningSoft, Mo2Colors.OnWarningSoft))
        block.addView(head)
        sets.forEachIndexed { index, set -> block.addView(strengthHistorySetRow(set, index + 1)) }
        block.layoutParams = matchWrap(top = Mo2Spacing.Sm)
        return block
    }

    private fun strengthHistorySetRow(item: JSONObject, number: Int): View {
        val rpe = item.optString("rpe")
        val notes = item.optString("notes").takeUnless { it.startsWith("Catálogo:") || it == Mo2LoadProgression.ChecklistNote }.orEmpty()
        val row = LinearLayout(this)
        row.gravity = Gravity.CENTER_VERTICAL
        val marker = label(number.toString(), Mo2Colors.OnPrimarySoft, 13f, true)
        marker.gravity = Gravity.CENTER
        marker.background = rounded(Mo2Colors.PrimarySoft, dp(Mo2Radius.Pill))
        row.addView(marker, LinearLayout.LayoutParams(dp(28), dp(28)))
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.addView(label(formatLoad(item.optDouble("load")) + " × " + item.optInt("reps"), white, 16f, true))
        if (notes.isNotBlank()) content.addView(label(notes, muted, 13f, false).apply {
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        })
        row.addView(content, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(Mo2Spacing.Md) })
        if (rpe.isNotBlank()) row.addView(label("RPE " + rpe.removeSuffix(".0").replace('.', ','), muted, 14f, false))
        row.addView(overflowButton("Opções da série $number", listOf(
            "Editar série" to { showEditStrengthHistoryDialog(item) },
            "Excluir série" to { showDeleteHistoryActivityDialog(HistoryActivity("strength", item)) },
        )))
        return row
    }

    private fun runHistoryActivityCard(activity: HistoryActivity): View {
        val item = activity.item
        val stages = runStagesForLog(item)
        val expansionKey = item.optString("id").ifBlank {
            item.optString("day") + "::" + item.optString("time") + "::" + item.optString("workout_title")
        }
        val expanded = prefs.getString("history_expanded_run", "") == expansionKey
        val title = runLogTitle(item)
        val toggle = { toggleHistoryExpansion("history_expanded_run", expansionKey, expanded) }
        val paceSeconds = historyRunPaceSeconds(item)
        val planWeek = item.optInt("plan_week", 0)
        val lines = mutableListOf(
            (historyDateTime(item.optString("day"), item.optString("time")) + if (planWeek > 0) " · semana $planWeek" else "") to muted,
        )
        if (!expanded) lines += (formatKm(item.optDouble("distance")) + " · " + item.optString("duration", "-") +
            if (paceSeconds > 0L) " · " + formatPaceSeconds(paceSeconds) else "") to white
        if (item.optBoolean("is_race", false)) lines += "Prova" to green
        if (isImportedRun(item)) lines += ("Importada: " + importedRunOrigin(item)) to muted
        if (stages.length() > 0) {
            val completedStages = item.optInt("completed_stages", stages.length()).coerceIn(0, stages.length())
            if (completedStages < stages.length()) lines += "Incompleta: $completedStages de ${stages.length()} etapas" to amber
        }

        val actions = mutableListOf<Pair<String, () -> Unit>>()
        if (stages.length() > 0) actions += (if (expanded) "Ocultar etapas" else "Ver e editar etapas") to toggle
        actions += "Editar corrida" to { showEditRunHistoryDialog(item) }
        if (isImportedRun(item)) actions += "Trocar treino ligado" to { showRunLinkSheet(item) }
        actions += "Excluir corrida" to { showDeleteHistoryActivityDialog(activity) }

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.addView(historyActivityRow(
            true, title, lines,
            overflowButton("Opções de $title", actions),
        ))
        if (expanded) {
            box.addView(statTiles(listOf(
                formatKm(item.optDouble("distance")) to "distância",
                item.optString("duration", "–") to "duração",
                (if (paceSeconds > 0L) formatPaceSeconds(paceSeconds).removeSuffix("/km") else "–") to "min/km",
            ), Mo2Colors.RunningSoft, Mo2Colors.OnRunningSoft, Mo2Colors.OnRunningSoft), matchWrap(top = Mo2Spacing.Md))
            val items = (0 until stages.length()).map(stages::getJSONObject)
            if (items.size > 1) box.addView(
                Mo2StageStripView(this, items.map { it.optDouble("distance") to it.optDouble("speed") }, Mo2Colors.Running),
                matchWrap(top = Mo2Spacing.Md).apply { height = dp(44) },
            )
            box.addView(lineGroup(items.mapIndexed { index, stage -> runHistoryStageRow(item, stage, index) }), matchWrap(top = Mo2Spacing.Md))
            val notes = item.optString("feedback_notes").ifBlank { item.optString("notes") }
            if (notes.isNotBlank() && notes != "Treino guiado pelo app.") box.addView(label(notes, muted, 14f, false), matchWrap(top = Mo2Spacing.Md))
        }
        if (stages.length() > 0) {
            box.isFocusable = true
            box.setOnClickListener { toggle() }
        }
        return box
    }


    private fun runHistoryStageRow(run: JSONObject, stage: JSONObject, index: Int): View {
        val speed = stage.optDouble("speed")
        val number = label((index + 1).toString(), Mo2Colors.OnRunningSoft, 14f, true)
        number.gravity = Gravity.CENTER
        number.background = rounded(Mo2Colors.RunningSoft, dp(Mo2Radius.Pill))
        number.layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
        val edit = workoutIconButton(Mo2ActionIcon.Edit, muted, android.graphics.Color.TRANSPARENT, "Editar etapa " + (index + 1))
        edit.setOnClickListener { showEditRunStageDialog(run, index) }
        edit.layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        val planned = stage.optDouble("planned_speed", speed)
        val changed = planned > 0.0 && kotlin.math.abs(planned - speed) >= 0.05
        return lineRow(
            stage.optString("title", "Etapa"),
            formatKm(stage.optDouble("distance")) + " · " + formatSpeed(speed) + if (changed) "\nPlano: " + formatSpeed(planned) else "",
            number, edit,
        )
    }

    private fun timeField(value: String): EditText = input("Hora", value).apply {
        inputType = InputType.TYPE_CLASS_DATETIME or InputType.TYPE_DATETIME_VARIATION_TIME
    }

    private fun toggleHistoryExpansion(preference: String, key: String, expanded: Boolean) {
        prefs.edit().putString(preference, if (expanded) "" else key).apply()
        render()
    }

    private fun showEditStrengthHistoryDialog(item: JSONObject) {
        val sheet = sheet(Mo2ActionIcon.Edit, "Editar série", item.optString("exercise", "Exercício"))
        val load = stepper("Carga (kg)", item.optString("load"), 0.5, 0.0, 1000.0, 2)
        val reps = stepper("Repetições", item.optString("reps"), 1.0, 1.0, 200.0, start = 10.0)
        val rir = stepper("RIR", item.optString("rir"), 1.0, 0.0, 10.0, start = 2.0)
        val rpe = stepper("RPE", item.optString("rpe"), 0.5, 1.0, 10.0, 1, start = 8.0)
        val day = DateField("Data", item.optString("day"))
        val time = timeField(item.optString("time"))
        val exercise = input("Exercício", item.optString("exercise"))
        val plan = input("Treino", item.optString("plan"))
        val notes = noteField("Observações", item.optString("notes"))
        sheet.add(pairRow(load, reps))
        sheet.add(pairRow(rir, rpe), Mo2Spacing.Sm)
        sheet.section("Quando e onde")
        sheet.add(day, Mo2Spacing.Sm)
        listOf(time, exercise, plan, notes).forEach { sheet.add(it, Mo2Spacing.Sm) }
        sheet.actions(primaryAction("Salvar série") {
            if (updateStrengthHistoryItem(
                    item, day.day, time.textValue(), plan.textValue(), exercise.textValue(),
                    reps.text, load.text, rir.text, rpe.text, notes.textValue(),
                )) {
                sheet.dismiss()
                render()
            }
        })
        sheet.show()
    }

    private fun showEditRunHistoryDialog(item: JSONObject) {
        val sheet = sheet(Mo2ActionIcon.Edit, "Editar corrida", runLogTitle(item), Mo2Tone.Running)
        val stored = item.optLong("duration_seconds", 0L).takeIf { it > 0L } ?: parseHistoryDurationSeconds(item.optString("duration"))
        val speed = item.optDouble("speed", 0.0)
        val duration = if (stored > 0L || speed <= 0.0) stored else (item.optDouble("distance") / speed * 3600.0).roundToInt().toLong()
        val distance = stepper("Distância (km)", item.optString("distance"), 0.1, 0.05, 200.0, 2, Mo2Tone.Running)
        val minutes = stepper("Minutos", (duration / 60L).toString(), 1.0, 0.0, 1200.0, tone = Mo2Tone.Running)
        val seconds = stepper("Segundos", (duration % 60L).toString(), 5.0, 0.0, 59.0, tone = Mo2Tone.Running)
        fun total(): Long = ((minutes.value ?: 0.0) * 60.0 + (seconds.value ?: 0.0)).toLong()
        val result = FrameLayout(this)
        fun refresh() {
            val km = distance.value ?: 0.0
            val time = total()
            val valid = km > 0.0 && time > 0L
            result.removeAllViews()
            result.addView(statTiles(listOf(
                (if (valid) formatPaceSeconds((time / km).roundToInt().toLong()).removeSuffix("/km") else "–") to "min/km",
                (if (valid) String.format(Locale("pt", "BR"), "%.1f", km / (time / 3600.0)) else "–") to "km/h",
            ), Mo2Colors.RunningSoft, Mo2Colors.OnRunningSoft, Mo2Colors.OnRunningSoft))
        }
        listOf(distance, minutes, seconds).forEach { it.onChange = ::refresh }
        refresh()
        val effort = Mo2EffortPicker(this, ::label, item.optString("rpe"), Mo2Tone.Running)
        val title = input("Nome", item.optString("workout_title", "Corrida"))
        val day = DateField("Data", item.optString("day"), Mo2Tone.Running)
        val time = timeField(item.optString("time"))
        val notes = noteField("Como foi a corrida?", item.optString("feedback_notes"))
        sheet.add(distance)
        sheet.add(pairRow(minutes, seconds), Mo2Spacing.Sm)
        listOf(result, effort).forEach { sheet.add(it, Mo2Spacing.Sm) }
        sheet.section("Detalhes")
        listOf(title, day, time, notes).forEach { sheet.add(it, Mo2Spacing.Sm) }
        sheet.actions(primaryAction("Salvar corrida") {
            val value = total()
            if (updateRunHistoryItem(
                    item, day.day, time.textValue(), title.textValue(), distance.text, item.optString("speed"),
                    if (value > 0L) (value / 60L).toString() + ":" + (value % 60L).toString().padStart(2, '0') else "",
                    effort.value, notes.textValue(),
                )) {
                sheet.dismiss()
                render()
            }
        })
        sheet.show()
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
            Toast.makeText(this, "Etapa não encontrada.", Toast.LENGTH_SHORT).show()
            return
        }
        val stage = stages.getJSONObject(stageIndex)
        val sheet = sheet(Mo2ActionIcon.Edit, "Editar etapa", "Etapa ${stageIndex + 1} de ${stages.length()}", Mo2Tone.Running)
        val title = input("Nome", stage.optString("title", "Etapa"))
        val distance = stepper("Distância (km)", stage.optString("distance"), 0.1, 0.05, 200.0, 2, Mo2Tone.Running)
        val speed = stepper("Velocidade (km/h)", stage.optString("speed"), 0.1, 1.0, 30.0, 1, Mo2Tone.Running)
        val note = noteField("Observação", stage.optString("note"))
        sheet.add(title)
        sheet.add(pairRow(distance, speed), Mo2Spacing.Sm)
        sheet.add(stagePreview(distance, speed), Mo2Spacing.Sm)
        sheet.add(note, Mo2Spacing.Sm)
        sheet.add(label("O total da corrida é recalculado.", muted, 14f, false).apply { setPadding(dp(Mo2Spacing.Xs), 0, 0, 0) })
        sheet.actions(primaryAction("Salvar etapa") {
            if (updateRunStageDetails(item, stageIndex, title.textValue(), distance.text, speed.text, note.textValue())) {
                sheet.dismiss()
                render()
            }
        })
        sheet.show()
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
            Toast.makeText(this, "Informe uma distância maior que zero.", Toast.LENGTH_SHORT).show()
            return false
        }
        if (speed == null || speed !in 1.0..30.0) {
            Toast.makeText(this, "Informe uma velocidade entre 1 e 30 km/h.", Toast.LENGTH_SHORT).show()
            return false
        }
        val logs = runLogs()
        val index = findHistoryRecordIndex(logs, target, "run")
        if (index < 0) {
            Toast.makeText(this, "Corrida não encontrada no histórico.", Toast.LENGTH_SHORT).show()
            return false
        }
        val updated = logs.getJSONObject(index)
        val stages = runStagesForLog(updated)
        if (stageIndex !in 0 until stages.length()) {
            Toast.makeText(this, "Etapa não encontrada.", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, "Use a data no formato aaaa-mm-dd.", Toast.LENGTH_SHORT).show()
            return false
        }
        if (exerciseRaw.isBlank() || reps == null || reps <= 0 || load == null || load < 0.0) {
            Toast.makeText(this, "Revise exercício, repetições e carga.", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, "Série não encontrada no histórico.", Toast.LENGTH_SHORT).show()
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
        // RIR e RPE dizem a mesma coisa: corrigir so o RIR leva o RPE junto.
        val sameRpe = rpe == updated.optDouble("rpe", Double.NaN).takeIf { it.isFinite() }
        val sameRir = rir == updated.optInt("rir", -1).takeIf { it >= 0 }
        val finalRpe = if (sameRpe && !sameRir && rir != null) Mo2LoadProgression.rpeForReserve(rir) else rpe
        if (rir != null) updated.put("rir", rir) else updated.remove("rir")
        if (finalRpe != null) updated.put("rpe", finalRpe) else updated.remove("rpe")
        if (!sameRpe || !sameRir) updated.put("effort_informed", rir != null || finalRpe != null)
        logs.put(index, updated)
        prefs.edit().putString("set_logs", logs.toString()).apply()
        refreshStrengthSessionSummary(originalDay, originalPlan)
        val updatedPlan = updated.optString("plan", "Treino")
        if (day != originalDay || updatedPlan != originalPlan) refreshStrengthSessionSummary(day, updatedPlan)
        Toast.makeText(this, "Série atualizada.", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, "Use a data no formato aaaa-mm-dd.", Toast.LENGTH_SHORT).show()
            return false
        }
        if (distance == null || distance <= 0.0) {
            Toast.makeText(this, "Informe uma distância maior que zero.", Toast.LENGTH_SHORT).show()
            return false
        }
        if ((speedInput == null || speedInput <= 0.0) && durationInput <= 0L) {
            Toast.makeText(this, "Informe velocidade ou duração válida.", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, "A duração precisa equivaler a um ritmo entre 2:00 e 30:00 por km.", Toast.LENGTH_SHORT).show()
            return false
        }
        val logs = runLogs()
        val index = findHistoryRecordIndex(logs, target, "run")
        if (index < 0) {
            Toast.makeText(this, "Corrida não encontrada no histórico.", Toast.LENGTH_SHORT).show()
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
        confirmAction(
            title = "Excluir treino completo?",
            message = activity.item.optString("plan", "Treino") + " e todas as séries deste dia serão removidos do histórico deste celular.",
            confirm = "Excluir treino",
        ) { deleteStrengthHistorySession(activity) }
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
        Toast.makeText(this, "Treino excluído do histórico.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun showDeleteHistoryActivityDialog(activity: HistoryActivity) {
        val item = activity.item
        val run = activity.type == "run"
        val title = if (run) runLogTitle(item) else "A série de " + item.optString("exercise", "exercício")
        confirmAction(
            title = if (run) "Excluir corrida?" else "Excluir série?",
            message = "$title será removida definitivamente do histórico deste celular.",
            confirm = if (run) "Excluir corrida" else "Excluir série",
        ) { deleteHistoryActivity(activity) }
    }

    private fun deleteHistoryActivity(activity: HistoryActivity) {
        val isRun = activity.type == "run"
        val strengthDay = activity.item.optString("day")
        val strengthPlan = activity.item.optString("plan", "Treino")
        val logs = if (isRun) runLogs() else allLogs()
        val index = findHistoryRecordIndex(logs, activity.item, activity.type)
        if (index < 0) {
            Toast.makeText(this, "Atividade não encontrada.", Toast.LENGTH_SHORT).show()
            return
        }
        if (isRun) ignoreDeletedRun(logs.getJSONObject(index))
        logs.remove(index)
        prefs.edit().putString(if (isRun) "run_logs" else "set_logs", logs.toString()).apply()
        if (!isRun) refreshStrengthSessionSummary(strengthDay, strengthPlan)
        Toast.makeText(this, "Atividade excluída.", Toast.LENGTH_SHORT).show()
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
            SimpleDateFormat("YYYY-ww", Locale.US).format(parsed)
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
        if (allLogs().length() == 0 && runLogs().length() == 0) {
            root.addView(statsEmptyPanel())
            return
        }
        val stats = computeStats(allLogs())
        root.addView(v12EvolutionPanel())
        root.addView(v12MuscleVolumePanel())
        root.addView(sectionTitle("Próxima carga"))
        root.addView(v12CurrentProgressionPanel())

        val best = bestLoadsByExercise().filter { ": " in it }.take(5)
        if (best.isNotEmpty()) {
            root.addView(sectionTitle("Maiores cargas"))
            root.addView(lineGroup(best.mapIndexed { index, line ->
                val place = label((index + 1).toString(), Mo2Colors.OnPrimarySoft, 14f, true)
                place.gravity = Gravity.CENTER
                place.background = rounded(Mo2Colors.PrimarySoft, dp(Mo2Radius.Pill))
                place.layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
                lineRow(line.substringBeforeLast(": "), "", place, lineValue(line.substringAfterLast(": ")))
            }, surface))
        }
        root.addView(sectionTitle("Desde o início"))
        root.addView(statTiles(listOf(
            formatThousands(stats.optInt("total_sets")) to "séries",
            formatThousands(stats.optInt("total_volume")) + " kg" to "volume",
            stats.optString("avg_rpe").replace("-", "–") to "RPE médio",
        )))
        root.addView(lineGroup(listOf(lineRow(
            "Ver sugestões do Coach", "", iconCircle(Mo2ActionIcon.Coach, Mo2Tone.Primary, 44), Mo2Components.chevron(this),
        ) { switchTab("coach") }), surface), matchWrap(top = Mo2Spacing.Lg))
    }

    private fun statsEmptyPanel(): View {
        val onSoft = Mo2Colors.OnPrimarySoft
        val box = heroBox()
        box.gravity = Gravity.CENTER
        box.setPadding(dp(Mo2Spacing.Xxl), dp(40), dp(Mo2Spacing.Xxl), dp(Mo2Spacing.Xxl))
        val ring = FrameLayout(this)
        ring.addView(Mo2ProgressRingView(this, green, surface, 10, wavy = true).apply { fraction = 0.12f },
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        ring.addView(Mo2ActionIconView(this, Mo2ActionIcon.Chart, onSoft), FrameLayout.LayoutParams(dp(48), dp(48), Gravity.CENTER))
        box.addView(ring, LinearLayout.LayoutParams(dp(132), dp(132)))
        box.addView(label("Sua evolução começa aqui", onSoft, 24f, true).apply { gravity = Gravity.CENTER }, matchWrap(top = Mo2Spacing.Xl))
        box.addView(label("Registre um treino ou uma corrida.", onSoft, 16f, false).apply { gravity = Gravity.CENTER }, matchWrap(top = Mo2Spacing.Xs))
        val run = tonalAction("Correr") { switchTab("running") }
        run.background = rounded(surface, dp(Mo2Radius.Pill))
        box.addView(pairRow(run, primaryAction("Treinar") { switchTab("workout") }, 56), matchWrap(top = Mo2Spacing.Xxl))
        return box
    }

    private fun v12EvolutionPanel(): View {
        val current = periodSummary(historyDateOffset(-6), dayKey())
        val previous = periodSummary(historyDateOffset(-13), historyDateOffset(-7))
        val activities = current.optInt("strength_sessions") + current.optInt("runs")
        val consistency = Mo2ProgressEngine.consistencyScore(activities, 8, current.optInt("active_days"), 5)
        val onSoft = Mo2Colors.OnPrimarySoft

        val outer = LinearLayout(this)
        outer.orientation = LinearLayout.VERTICAL
        val hero = heroBox()
        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER_VERTICAL
        val ring = FrameLayout(this)
        ring.addView(Mo2ProgressRingView(this, green, surface, 10, wavy = true).apply { fraction = consistency / 100f },
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        ring.addView(label("$consistency%", onSoft, 26f, true).apply { gravity = Gravity.CENTER },
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        head.addView(ring, LinearLayout.LayoutParams(dp(124), dp(124)))
        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        texts.addView(label("Constância", onSoft, 24f, true))
        texts.addView(label("Últimos 7 dias", onSoft, 14f, false))
        val copy = workoutIconButton(Mo2ActionIcon.Register, onSoft, surface, "Copiar relatório")
        copy.setOnClickListener { copyV12Report(current, previous, consistency) }
        texts.addView(copy, LinearLayout.LayoutParams(dp(48), dp(48)).apply { topMargin = dp(Mo2Spacing.Sm) })
        head.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(Mo2Spacing.Xl) })
        hero.addView(head)
        hero.addView(statTiles(listOf(
            activities.toString() to if (activities == 1) "atividade" else "atividades",
            current.optInt("active_days").toString() to "dias ativos",
        )), matchWrap(top = Mo2Spacing.Lg))
        outer.addView(hero)

        outer.addView(sectionTitle("Comparado à semana anterior"))
        outer.addView(lineGroup(listOf(
            v12TrendLine("Séries", current.optInt("sets").toString(), Mo2ProgressEngine.trend(current.optDouble("sets"), previous.optDouble("sets")), Mo2ActionIcon.Dumbbell, Mo2Tone.Primary),
            v12TrendLine("Volume", formatThousands(current.optInt("volume")) + " kg", Mo2ProgressEngine.trend(current.optDouble("volume"), previous.optDouble("volume")), Mo2ActionIcon.Chart, Mo2Tone.Primary),
            v12TrendLine("Corrida", formatKm(current.optDouble("run_distance")), Mo2ProgressEngine.trend(current.optDouble("run_distance"), previous.optDouble("run_distance")), Mo2ActionIcon.Target, Mo2Tone.Running),
        ), surface))
        return outer
    }

    private fun v12TrendLine(title: String, value: String, trend: Mo2Trend, icon: Mo2ActionIcon, tone: Mo2Tone): View {
        val text = trend.percent?.let { percent -> (if (percent > 0) "+" else if (percent < 0) "−" else "") + kotlin.math.abs(percent) + "%" }
            ?: if (trend.direction == "estavel") "estável" else trend.direction
        val chip = when (trend.direction) {
            "subiu" -> workoutInfoChip(text, Mo2Colors.PrimarySoft, Mo2Colors.OnPrimarySoft)
            "caiu" -> workoutInfoChip(text, Mo2Colors.WarningSoft, Mo2Colors.OnWarningSoft)
            else -> workoutInfoChip(text)
        }
        (chip.layoutParams as LinearLayout.LayoutParams).marginEnd = 0
        return lineRow(value, title, iconCircle(icon, tone, 44), chip)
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
        val outer = LinearLayout(this)
        outer.orientation = LinearLayout.VERTICAL
        outer.addView(sectionTitle("Volume em 28 dias"))
        if (volumes.isEmpty()) {
            outer.addView(lineGroup(listOf(lineRow("Sem séries com carga", "Registre cargas para comparar", iconCircle(Mo2ActionIcon.Dumbbell, Mo2Tone.Primary, 44))), surface))
            return outer
        }
        val box = heroBox(surface)
        val maximum = volumes.values.max().coerceAtLeast(1.0)
        volumes.entries.sortedByDescending { it.value }.take(7).forEachIndexed { index, entry ->
            val head = LinearLayout(this)
            head.addView(label(entry.key, white, 16f, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            head.addView(label(formatThousands(entry.value.roundToInt()) + " kg", muted, 14f, true))
            box.addView(head, matchWrap(top = if (index == 0) 0 else 14))
            box.addView(Mo2Components.progressBar(this, ((entry.value / maximum) * 100.0).roundToInt(), if (index == 0) green else Mo2Colors.PrimaryBar),
                matchWrap(top = 6).apply { height = dp(12) })
        }
        outer.addView(box)
        return outer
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
        return coachDecisionCard(
            exercise.name, adjustment.loadReason, Mo2ActionIcon.Dumbbell, Mo2Tone.Primary,
            listOf(formatLoad(adjustment.nextLoad) to "carga sugerida", adjustment.suggestedSetCount.toString() to "séries"),
            "Abrir treino",
        ) { switchTab("workout") }
    }

    /** Uma decisao por cartao: o que fazer, os numeros e o atalho. */
    private fun coachDecisionCard(
        title: String,
        reason: String,
        icon: Mo2ActionIcon,
        tone: Mo2Tone,
        numbers: List<Pair<String, String>>,
        action: String,
        onClick: () -> Unit,
    ): View {
        val box = heroBox(tone.soft)
        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER_VERTICAL
        val circle = FrameLayout(this)
        circle.background = rounded(surface, dp(Mo2Radius.Pill))
        circle.addView(Mo2ActionIconView(this, icon, tone.onSoft), FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
        head.addView(circle, LinearLayout.LayoutParams(dp(44), dp(44)))
        head.addView(label(title, tone.onSoft, 22f, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(14) })
        box.addView(head)
        box.addView(statTiles(numbers), matchWrap(top = Mo2Spacing.Lg))
        box.addView(label(firstSentence(reason), tone.onSoft, 14f, false), matchWrap(top = Mo2Spacing.Md))
        val button = if (tone == Mo2Tone.Primary) primaryAction(action, onClick) else tonalAction(action, white, onClick).apply {
            background = this@MainActivity.rounded(surface, dp(Mo2Radius.Pill))
        }
        box.addView(button, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { topMargin = dp(Mo2Spacing.Lg) })
        return box
    }

    private fun copyV12Report(current: JSONObject, previous: JSONObject, consistency: Int) {
        val report = listOf(
            "Mo2 LOG v" + versionName + " - Relatório pessoal",
            "Período: " + historyDateOffset(-6) + " a " + dayKey(),
            "Consistência: " + consistency + "%",
            "Séries: " + current.optInt("sets") + " (anterior " + previous.optInt("sets") + ")",
            "Volume: " + current.optInt("volume") + " kg (anterior " + previous.optInt("volume") + " kg)",
            "Corrida: " + formatKm(current.optDouble("run_distance")) + " (anterior " + formatKm(previous.optDouble("run_distance")) + ")",
            "Previsão " + goalDistanceLabel() + ": " + formatDuration(runningRaceForecast().predictedSeconds),
        ).joinToString("\n")
        copyTextToClipboard("Mo2 LOG relatório V12", report, "Relatório V12 copiado.")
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
            loading.addView(label("Preparando exercícios, filtros e mídias locais.", muted, 14f, false))
            root.addView(loading)
            loadExerciseCatalogAsync()
            return
        }
        if (catalogItems.isEmpty()) {
            root.addView(exerciseCatalogAppBar(0, "Todos", null))
            val empty = card()
            empty.orientation = LinearLayout.VERTICAL
            empty.addView(label("Catálogo indisponível", white, 20f, true))
            empty.addView(label("Não foi possível carregar o asset local de exercícios.", muted, 15f, false))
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
            empty.addView(label("Nenhum exercício encontrado", white, 20f, true))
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

        val favorite = favoriteIds.contains(selected.id)
        val mediaFrame = FrameLayout(this)
        mediaFrame.background = Mo2Drawables.corners(this, surface2, 32, 32, 6, 6)
        mediaFrame.clipToOutline = true
        val media = RemoteExerciseMediaView(this, selected.links, showSourceLabel = false)
        media.background = null
        media.setPadding(0, 0, 0, 0)
        mediaFrame.minimumHeight = exerciseMediaMinHeight()
        mediaFrame.addView(media, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER,
        ))
        val playbackButton = exerciseIconButton(Mo2ActionIcon.Pause, white, "Pausar ou reproduzir GIF", surfaceColor = surface)
        val playbackIcon = playbackButton.getChildAt(0) as Mo2ActionIconView
        playbackButton.setOnClickListener {
            val playing = media.togglePlayback()
            playbackIcon.updateIcon(if (playing) Mo2ActionIcon.Pause else Mo2ActionIcon.Play)
        }
        mediaFrame.addView(playbackButton, FrameLayout.LayoutParams(dp(48), dp(48), Gravity.BOTTOM or Gravity.END).apply {
            val badgeSpace = if (selected.mediaNote.isBlank()) 0 else dp(48)
            setMargins(0, 0, dp(Mo2Spacing.Md) + badgeSpace, dp(Mo2Spacing.Md))
        })
        addApproximateMediaBadge(mediaFrame, selected)
        root.addView(mediaFrame, matchWrap(top = Mo2Spacing.Lg))

        val summary = LinearLayout(this)
        summary.orientation = LinearLayout.VERTICAL
        summary.background = Mo2Drawables.corners(this, surface, 6, 6, 32, 32)
        summary.setPadding(dp(Mo2Spacing.Xl), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Md), dp(Mo2Spacing.Xl))
        val titleRow = LinearLayout(this)
        titleRow.gravity = Gravity.CENTER_VERTICAL
        titleRow.addView(label(selected.name, white, 26f, true).apply { maxLines = 3 },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val favoriteButton = exerciseIconButton(
            if (favorite) Mo2ActionIcon.HeartFilled else Mo2ActionIcon.Heart,
            if (favorite) amber else white,
            if (favorite) "Remover dos favoritos" else "Adicionar aos favoritos",
        )
        favoriteButton.setOnClickListener { toggleFavorite(selected) }
        titleRow.addView(favoriteButton, LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginStart = dp(Mo2Spacing.Sm) })
        val editButton = exerciseIconButton(Mo2ActionIcon.Edit, white, "Editar título, descrição e GIF")
        editButton.setOnClickListener { showEditCatalogExerciseDialog(selected) }
        titleRow.addView(editButton, LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginStart = dp(6) })
        summary.addView(titleRow)
        val tags = LinearLayout(this)
        Mo2ExerciseCatalogUiRules.displayTags(
            selected.muscle,
            Mo2ExerciseCatalogUiRules.equipmentLabel(selected.name, selected.equipment),
            selected.type,
            selected.level,
        ).forEachIndexed { index, tag ->
            tags.addView(if (index == 0) workoutInfoChip(tag, Mo2Colors.PrimarySoft, Mo2Colors.OnPrimarySoft) else workoutInfoChip(tag))
        }
        summary.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(tags)
        }, matchWrap(top = Mo2Spacing.Md))
        root.addView(summary, matchWrap().apply { topMargin = dp(3) })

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
            "Registrar série",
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
        root.addView(lineGroup(exerciseSteps(selected).mapIndexed { index, step ->
            exerciseInstructionStep(index + 1, step)
        }, surface))
        if (selected.technicalCare.isNotBlank()) {
            root.addView(exerciseSafetyNote(selected.technicalCare), matchWrap(top = Mo2Spacing.Sm))
        }
        val muscles = LinearLayout(this)
        muscles.orientation = LinearLayout.VERTICAL
        muscles.addView(lineRow(selected.primary.ifBlank { selected.muscle }.replaceFirstChar { it.uppercase() }, "Músculo principal", iconCircle(Mo2ActionIcon.Target, Mo2Tone.Primary, 44)))
        if (selected.secondary.isNotBlank()) {
            muscles.addView(lineRow(selected.secondary.replace("; ", ", ").replaceFirstChar { it.uppercase() }, "Também trabalha", iconCircle(Mo2ActionIcon.Plus, Mo2Tone.Primary, 44)))
        }
        root.addView(exerciseSectionHeading("Músculos"))
        root.addView(styleSegments(muscles))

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
                        "Nenhum outro exercício do catálogo trabalha este mesmo músculo. Toque em Editar para escolher um.",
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
                if (alternatives.isNotEmpty()) {
                    for (index in 0 until alternativesHost.childCount) alternativesHost.getChildAt(index).layoutParams = matchWrap()
                    styleSegments(alternativesHost)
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
            root.addView(label("Nenhum outro exercício neste recorte.", muted, 14f, false))
        } else {
            val resultLimit = prefs.getInt("catalog_compact_result_limit", 8).coerceIn(8, 48)
            val related = LinearLayout(this)
            related.orientation = LinearLayout.VERTICAL
            relatedItems.take(resultLimit).forEach { exercise ->
                related.addView(exerciseCatalogListRow(exercise, exercise.id in favoriteIds).apply { layoutParams = matchWrap() })
            }
            root.addView(styleSegments(related))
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
        val title = label("Exercícios", white, 24f, true)
        title.includeFontPadding = false
        titleColumn.addView(title)
        titleColumn.addView(label(
            if (catalogSize < 0) "Carregando biblioteca" else
                catalogSize.toString() + " movimentos na sua biblioteca",
            muted,
            13f,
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

        val more = exerciseIconButton(Mo2ActionIcon.More, white, "Mais opções", surfaceColor = bg, strokeColor = null)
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
        search.hint = "Buscar exercício"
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
            sizeDp = 48,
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

        val filters = exerciseIconButton(Mo2ActionIcon.Filter, green, "Filtrar exercícios", sizeDp = 52)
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
            val chip = label(filter, if (active) Mo2Colors.OnPrimarySoft else muted, 14f, true)
            chip.gravity = Gravity.CENTER
            chip.setPadding(dp(Mo2Spacing.Lg), 0, dp(Mo2Spacing.Lg), 0)
            chip.minHeight = dp(48)
            chip.background = GradientDrawable().apply {
                cornerRadius = dp(if (active) 24 else 14).toFloat()
                if (active) setColor(Mo2Colors.PrimarySoft) else setStroke(dp(1), Mo2Colors.Outline)
            }
            chip.isSelected = active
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
                dp(48),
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
        val heading = label(text, white, 22f, true)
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
                dp(48),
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
        row.isBaselineAligned = false
        val marker = label(number.toString(), Mo2Colors.OnPrimarySoft, 14f, true)
        marker.gravity = Gravity.CENTER
        marker.background = rounded(Mo2Colors.PrimarySoft, dp(Mo2Radius.Pill))
        row.addView(marker, LinearLayout.LayoutParams(dp(32), dp(32)))
        val instruction = label(text, white, 16f, false)
        instruction.setPadding(0, dp(4), 0, 0)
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
        note.isBaselineAligned = false
        note.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Md))
        note.background = rounded(Mo2Colors.WarningSoft, dp(Mo2Radius.Md))
        note.addView(
            Mo2ActionIconView(this, Mo2ActionIcon.Warning, Mo2Colors.OnWarningSoft),
            LinearLayout.LayoutParams(dp(22), dp(22)),
        )
        val message = label(text, Mo2Colors.OnWarningSoft, 14f, false)
        note.addView(message, LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ).apply {
            marginStart = dp(Mo2Spacing.Md)
        })
        return note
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
        row.background = rounded(surface, dp(Mo2Radius.Md))
        row.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, Mo2Radius.Md)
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
        iconBox.background = rounded(Mo2Colors.PrimarySoft, dp(Mo2Radius.Pill))
        iconBox.addView(
            Mo2ActionIconView(this, Mo2ActionIcon.Dumbbell, Mo2Colors.OnPrimarySoft),
            FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER),
        )
        row.addView(iconBox, LinearLayout.LayoutParams(dp(44), dp(44)))

        val textColumn = LinearLayout(this)
        textColumn.orientation = LinearLayout.VERTICAL
        val name = label(alternative.name, white, 16f, true)
        name.maxLines = 2
        textColumn.addView(name)
        val compatibility = Mo2ExerciseAlternativeEngine.compatibilityLabel(
            selected.toAlternativeProfile(),
            alternative.toAlternativeProfile(),
        )
        textColumn.addView(label(
            compatibility + " · " +
                Mo2ExerciseCatalogUiRules.equipmentLabel(alternative.name, alternative.equipment),
            if (preferred) amber else muted,
            14f,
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
            sizeDp = 48,
            surfaceColor = surface,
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
                bottomMargin = dp(Mo2Spacing.Xs)
            }
        }
    }

    private fun exerciseCatalogListRow(exercise: CatalogExercise, favorite: Boolean): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Md))
        row.background = rounded(surface, dp(Mo2Radius.Md))
        row.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, Mo2Radius.Md)
        row.isClickable = true
        row.isFocusable = true
        row.contentDescription = "Abrir " + exercise.name
        row.setOnClickListener {
            prefs.edit().putString("catalog_selected", exercise.id).apply()
            render()
        }
        val iconBox = FrameLayout(this)
        iconBox.background = rounded(Mo2Colors.PrimarySoft, dp(Mo2Radius.Pill))
        iconBox.addView(
            Mo2ActionIconView(this, Mo2ActionIcon.Dumbbell, Mo2Colors.OnPrimarySoft),
            FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER),
        )
        row.addView(iconBox, LinearLayout.LayoutParams(dp(44), dp(44)))

        val textColumn = LinearLayout(this)
        textColumn.orientation = LinearLayout.VERTICAL
        val name = label(exercise.name, white, 16f, true)
        name.maxLines = 2
        textColumn.addView(name)
        textColumn.addView(label(
            exercise.muscle + " · " +
                Mo2ExerciseCatalogUiRules.equipmentLabel(exercise.name, exercise.equipment),
            muted,
            14f,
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
                bottomMargin = dp(Mo2Spacing.Xs)
            }
        }
    }

    private fun showExerciseCatalogMenu(
        anchor: View,
        selected: CatalogExercise?,
        selectedFilter: String,
    ) {
        val popup = PopupMenu(this, anchor)
        popup.menu.add(0, 1, 0, "Preparar mídias do treino")
        popup.menu.add(
            0,
            2,
            1,
            if (selectedFilter == "Ocultos") "Voltar ao catálogo" else "Ver exercícios ocultos",
        )
        if (selected != null) {
            popup.menu.add(
                0,
                3,
                2,
                if (selected.id in hiddenCatalogIds()) "Restaurar exercício" else "Ocultar exercício",
            )
        }
        popup.menu.add(0, 4, 3, "Limpar cache de mídia (" + mediaCacheSizeLabel() + ")")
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
            .setTitle("Filtrar exercícios")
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
        val sheet = sheet(Mo2ActionIcon.Plus, "Adicionar ao treino", exercise.name)
        sheet.add(lineGroup(plans.mapIndexed { index, plan ->
            val already = plan.exercises.any {
                it.catalogExerciseId == exercise.id || normalized(it.name) == normalized(exercise.name)
            }
            val day = label(weekdayShortNames()[workoutPlanDayIndex(plan, index) - 1], Mo2Colors.OnPrimarySoft, 14f, true)
            day.gravity = Gravity.CENTER
            day.background = rounded(Mo2Colors.PrimarySoft, dp(Mo2Radius.Pill))
            day.layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
            val end = Mo2ActionIconView(this, if (already) Mo2ActionIcon.Check else Mo2ActionIcon.Plus, green)
            end.layoutParams = LinearLayout.LayoutParams(dp(24), dp(24))
            lineRow(
                strengthPlanShortName(plan),
                if (already) "Já está neste treino" else plan.exercises.size.toString() + if (plan.exercises.size == 1) " exercício" else " exercícios",
                day, end,
            ) {
                if (already) {
                    Toast.makeText(this, "Este exercício já está em " + plan.title + ".", Toast.LENGTH_SHORT).show()
                    return@lineRow
                }
                sheet.dismiss()
                replacePlanExercises(index, plan.exercises + planExerciseFromCatalog(exercise))
                Toast.makeText(this, exercise.name + " adicionado a " + plan.title + ".", Toast.LENGTH_LONG).show()
            }
        }))
        sheet.show()
    }

    private fun showRegisterCatalogExerciseDialog(exercise: CatalogExercise) {
        val sheet = sheet(Mo2ActionIcon.Register, "Registrar série", exercise.name)
        val lastLoad = lastLoadFor(exercise.name)
        val load = stepper(
            "Carga (kg)",
            lastLoad.takeUnless { it.replace(',', '.').toDoubleOrNull() == 0.0 }.orEmpty(),
            0.5, 0.0, 1000.0, 2,
        )
        val reps = stepper("Repetições", "10", 1.0, 1.0, 200.0)
        val rir = stepper("RIR", "2", 1.0, 0.0, 10.0, start = 2.0)
        val rpe = stepper("RPE", "8", 0.5, 1.0, 10.0, 1, start = 8.0)
        sheet.add(pairRow(load, reps))
        sheet.section("Esforço (opcional)")
        sheet.add(pairRow(rir, rpe), Mo2Spacing.Sm)
        sheet.actions(primaryAction("Registrar") {
            if ((reps.text.toIntOrNull() ?: 0) <= 0) {
                Toast.makeText(this, "Informe as repetições.", Toast.LENGTH_SHORT).show()
                return@primaryAction
            }
            saveSet(
                exercise = exercise.name,
                repsRaw = reps.text,
                loadRaw = load.text,
                rirRaw = rir.text,
                rpeRaw = rpe.text,
                notes = "Catálogo: " + exercise.muscle,
                renderAfter = false,
            )
            sheet.dismiss()
        })
        sheet.show()
    }

    private fun showEditCatalogExerciseDialog(exercise: CatalogExercise) {
        val sheet = sheet(Mo2ActionIcon.Edit, "Editar exercício", "Só neste celular")
        val title = input("Nome", exercise.name)
        val description = noteField("Como executar", exercise.description)
        val links = noteField("Um link ou arquivo por linha", exercise.links.joinToString("\n"))
        links.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_VARIATION_URI
        links.visibility = View.GONE
        sheet.add(title)
        sheet.add(description, Mo2Spacing.Sm)
        val count = exercise.links.size
        val media = lineRow(
            "Animação", if (count == 0) "Nenhuma" else if (count == 1) "1 arquivo" else "$count arquivos",
            exerciseThumbnail(exercise).apply { layoutParams = exerciseThumbnailParams() },
            lineValue("Trocar", green),
        ) { links.visibility = if (links.visibility == View.VISIBLE) View.GONE else View.VISIBLE }
        val rows = mutableListOf<View>(media)
        if (safeObject("catalog_exercise_overrides").has(exercise.id)) {
            rows += lineRow("Restaurar original", "", iconCircle(Mo2ActionIcon.History, Mo2Tone.Danger)) {
                restoreCatalogExercise(exercise.id)
                sheet.dismiss()
            }
        }
        sheet.add(lineGroup(rows), Mo2Spacing.Sm)
        sheet.add(links, Mo2Spacing.Sm)
        sheet.actions(primaryAction("Salvar") {
            if (saveCatalogExerciseOverride(exercise, title.textValue(), description.textValue(), links.textValue())) sheet.dismiss()
        })
        sheet.show()
    }

    private fun showEditCatalogAlternativesDialog(exercise: CatalogExercise) {
        val hiddenIds = hiddenCatalogIds()
        val available = catalog.filter { candidate -> candidate.id != exercise.id && candidate.id !in hiddenIds }
        val manualIds = manualAlternativeIdsFor(exercise.id)
        val automatic = automaticAlternativesFor(exercise)
        val selectedIds = linkedSetOf<String>()
        selectedIds.addAll(Mo2ExerciseAlternativeEngine.normalizeManualIds(
            currentId = exercise.id,
            ids = manualIds ?: automatic.map(CatalogExercise::id),
            validIds = available.map(CatalogExercise::id).toSet(),
        ))
        val initial = selectedIds.toSet()
        val byId = available.associateBy(CatalogExercise::id)

        val sheet = sheet(Mo2ActionIcon.Swap, "Alternativas", exercise.name, fill = true)
        val count = label("", muted, 14f, true).apply { setPadding(dp(Mo2Spacing.Xs), 0, 0, 0) }
        val results = LinearLayout(this)
        results.orientation = LinearLayout.VERTICAL
        fun refreshCount() {
            count.text = if (selectedIds.size == 1) "1 escolhida" else "${selectedIds.size} escolhidas"
        }
        fun showResults(query: String) {
            results.removeAllViews()
            val candidates = if (query.isBlank()) {
                (initial.mapNotNull(byId::get) + selectedIds.mapNotNull(byId::get) + automatic).distinctBy(CatalogExercise::id)
            } else {
                available.filter { matchesCatalogQuery(it, query) }.take(30)
            }
            if (candidates.isEmpty()) {
                results.addView(label("Nenhum exercício encontrado.", muted, 16f, false).apply { gravity = Gravity.CENTER }, matchWrap(top = Mo2Spacing.Xl))
                return
            }
            val rows = mutableListOf<LinearLayout>()
            candidates.forEachIndexed { index, candidate ->
                rows += choiceRow(
                    candidate.name,
                    candidate.muscle + " · " + Mo2ExerciseCatalogUiRules.equipmentLabel(candidate.name, candidate.equipment),
                    candidate.id in selectedIds,
                    exerciseThumbnail(candidate).apply { layoutParams = exerciseThumbnailParams() },
                ) {
                    if (!selectedIds.remove(candidate.id)) selectedIds.add(candidate.id)
                    setChoice(rows[index], candidate.id in selectedIds)
                    refreshCount()
                }
            }
            results.addView(choiceGroup(rows))
        }
        sheet.add(searchField("Buscar exercício") { showResults(it) })
        sheet.add(count)
        val scroll = ScrollView(this)
        scroll.isVerticalScrollBarEnabled = false
        scroll.addView(results)
        sheet.body.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(Mo2Spacing.Sm) })
        refreshCount()
        showResults("")
        sheet.actions(
            primaryAction("Salvar") {
                saveCatalogAlternativeOverride(exercise, selectedIds)
                sheet.dismiss()
            },
            if (manualIds == null) null else tonalAction("Automático") {
                clearCatalogAlternativeOverride(exercise.id)
                sheet.dismiss()
            },
        )
        sheet.show()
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
        Toast.makeText(this, "Ranking automático restaurado.", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, "O título não pode ficar vazio.", Toast.LENGTH_SHORT).show()
            return false
        }
        val validation = Mo2PersonalPlanRules.validateMediaLinks(linksRaw)
        if (!validation.isValid) {
            Toast.makeText(this, "Use links HTTPS válidos ou uma mídia incluída no app.", Toast.LENGTH_SHORT).show()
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
        Toast.makeText(this, "Exercício personalizado.", Toast.LENGTH_SHORT).show()
        render()
        return true
    }

    private fun restoreCatalogExercise(exerciseId: String) {
        val overrides = safeObject("catalog_exercise_overrides")
        overrides.remove(exerciseId)
        prefs.edit().putString("catalog_exercise_overrides", overrides.toString()).apply()
        catalogCache = null
        resetCatalogDerivedCaches()
        Toast.makeText(this, "Título, descrição e GIF originais restaurados.", Toast.LENGTH_SHORT).show()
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
                    targets = jsonStringList(item.optJSONArray("targets")),
                    description = item.optString("description"),
                    technicalCare = item.optString("technicalCare"),
                    source = item.optString("source"),
                    sourceId = item.optString("sourceId"),
                    status = item.optString("status"),
                    review = item.optString("review"),
                    links = jsonStringList(item.optJSONArray("links")),
                    mediaNote = item.optString("mediaNote"),
                    aliases = jsonStringList(item.optJSONArray("aliases")),
                    mergedIds = jsonStringList(item.optJSONArray("mergedIds")),
                )
                applyCatalogExerciseOverride(base, overrides.optJSONObject(base.id))
            }.filter { it.name.isNotBlank() && it.muscle.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun resetCatalogDerivedCaches() {
        catalogCurrentNamesCache = null
        catalogQueryTokensCache.clear()
        catalogSearchIndexCache.clear()
        catalogNameIndexCache.clear()
        catalogMatchCache.clear()
        catalogMatchMissCache.clear()
    }

    private fun applyCatalogExerciseOverride(base: CatalogExercise, override: JSONObject?): CatalogExercise {
        if (override == null) return base
        val customized = base.copy(
            name = override.optString("name", base.name).ifBlank { base.name },
            description = if (override.has("description")) override.optString("description") else base.description,
            links = if (override.has("links")) {
                Mo2PersonalPlanRules.replaceRetiredMediaLinks(
                    jsonStringList(override.optJSONArray("links")),
                    base.links,
                )
            } else {
                base.links
            },
        )
        return if (customized.links == base.links) customized else customized.copy(mediaNote = "")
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
            targets = targets,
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
                exercise.aliases.joinToString(" "),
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
                        candidate.aliases.joinToString(" "),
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
            normalized("Supino reto ou máquina peitoral") to listOf("Supino reto na máquina", "Supino reto com barra", "Supino reto com halteres"),
            normalized("Supino reto") to listOf("Supino reto com barra", "Supino reto com halteres", "Supino reto na máquina"),
            normalized("Máquina peitoral") to listOf("Supino reto na máquina"),
            normalized("Supino máquina") to listOf("Supino reto na máquina", "Supino reto com barra"),
            normalized("Supino inclinado com halteres") to listOf("Supino inclinado com halteres", "Supino inclinado com barra", "Supino inclinado na máquina"),
            normalized("Desenvolvimento de ombros") to listOf("Desenvolvimento na máquina", "Desenvolvimento com halteres", "Desenvolvimento militar com barra"),
            normalized("Elevação lateral") to listOf("Elevação lateral com halteres", "Elevação lateral na máquina", "Elevação lateral na polia"),
            normalized("Tríceps corda") to listOf("Tríceps corda na polia", "Tríceps barra reta na polia"),
            normalized("Prancha") to listOf("Prancha frontal", "Prancha com toque no ombro", "Prancha lateral"),
            normalized("Puxada frente") to listOf("Puxada frente pegada aberta", "Puxada alta com triângulo", "Puxada articulada na máquina"),
            normalized("Puxada ou remada") to listOf("Puxada frente pegada aberta", "Remada baixa com triângulo", "Remada na máquina pegada neutra"),
            normalized("Remada baixa") to listOf("Remada baixa com triângulo", "Remada baixa com barra reta", "Remada na máquina pegada neutra"),
            normalized("Remada unilateral") to listOf("Remada unilateral com halter", "Remada baixa unilateral"),
            normalized("Face pull") to listOf("Face pull", "Crucifixo inverso na polia", "Remada para deltoide posterior na polia"),
            normalized("Rosca direta") to listOf("Rosca direta com barra reta", "Rosca direta com barra W", "Rosca direta com halteres"),
            normalized("Rosca martelo") to listOf("Rosca martelo com halteres", "Rosca martelo na corda", "Rosca martelo cruzada"),
            normalized("Leg press") to listOf("Leg press 45", "Leg press horizontal", "Leg press vertical"),
            normalized("Leg press leve") to listOf("Leg press 45", "Leg press horizontal", "Leg press vertical"),
            normalized("Agachamento livre ou guiado") to listOf("Agachamento livre com barra", "Agachamento no Smith", "Agachamento hack"),
            normalized("Agachamento livre") to listOf("Agachamento livre com barra", "Agachamento frontal", "Agachamento goblet"),
            normalized("Agachamento guiado") to listOf("Agachamento no Smith"),
            normalized("Agachamento no Smith") to listOf("Agachamento no Smith"),
            normalized("Cadeira extensora") to listOf("Cadeira extensora bilateral", "Cadeira extensora unilateral"),
            normalized("Mesa flexora") to listOf("Mesa flexora", "Cadeira flexora", "Flexora unilateral"),
            normalized("Stiff") to listOf("Stiff com barra", "Stiff com halteres", "Levantamento terra romeno"),
            normalized("Panturrilha") to listOf("Panturrilha em pé na máquina", "Panturrilha no leg press", "Panturrilha sentada na máquina"),
            normalized("Panturrilha sentado") to listOf("Panturrilha sentada na máquina", "Panturrilha sentada com halteres"),
            normalized("Abdominal na polia") to listOf("Abdominal crunch na polia", "Abdominal crunch na máquina", "Abdominal crunch no solo"),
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
        val equipment = exercise.equipment.ifBlank { "equipamento variável" }
        val primary = exercise.primary.ifBlank { exercise.subgroup.ifBlank { exercise.muscle } }
        return exercise.muscle + " · " + equipment + " · " + primary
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
        return "Mídia: " + media + " · " + status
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
        val onSoft = Mo2Colors.OnRunningSoft
        val box = card(Mo2Colors.RunningSoft)
        box.orientation = LinearLayout.VERTICAL
        box.background = rounded(Mo2Colors.RunningSoft, dp(32))
        box.setPadding(dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl))
        box.addView(label(if (completed) "Prova concluída" else "Meta principal", onSoft, 16f, true))
        box.addView(label(goalTitle(), onSoft, 26f, true))
        val countdown = LinearLayout(this)
        countdown.gravity = Gravity.CENTER_VERTICAL
        if (days != null && days > 0L) {
            countdown.addView(label(days.toString(), onSoft, 60f, true).apply { includeFontPadding = false })
            countdown.addView(label((if (days == 1L) "dia" else "dias") + "\naté " + goalRaceDayMonth(), onSoft, 16f, true).apply {
                setPadding(dp(Mo2Spacing.Md), 0, 0, 0)
            })
        } else {
            countdown.addView(label(if (days == 0L) "A prova é hoje" else goalRaceDayMonth(), onSoft, 24f, true))
        }
        box.addView(countdown, matchWrap(top = Mo2Spacing.Md))
        val pace = formatPaceSeconds((goalTargetSeconds().toDouble() / goalTargetDistanceKm()).roundToInt().toLong())
        box.addView(label("Alvo " + formatDuration(goalTargetSeconds()) + " · " + pace, onSoft, 16f, true), matchWrap(top = Mo2Spacing.Md))
        return box
    }


    private fun goalsRaceEditorCard(): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.addView(sectionTitle("Prova"))
        val group = LinearLayout(this)
        group.orientation = LinearLayout.VERTICAL
        group.addView(runningLink("Data da prova", goalRaceDayMonth() + " de " + goalRaceDay().take(4), Mo2ActionIcon.Calendar) { showRaceDateEditor() })
        group.addView(runningLink("Distância", goalDistanceLabel(), Mo2ActionIcon.Target) { showRaceDistanceEditor() })
        group.addView(runningLink("Tempo alvo", formatDuration(goalTargetSeconds()), Mo2ActionIcon.Chart) { showRaceTargetEditor() })
        box.addView(styleSegments(group))
        box.addView(label("Mudar a data reposiciona o ciclo. Corridas concluídas e o histórico não mudam.", muted, 14f, false),
            matchWrap(top = Mo2Spacing.Sm).apply { marginStart = dp(Mo2Spacing.Xs) })
        return box
    }


    private fun goalsPlanConnectionCard(): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.addView(sectionTitle("Planejamento"))
        val group = LinearLayout(this)
        group.orientation = LinearLayout.VERTICAL
        group.addView(runningLink("Corrida", runningPlan.size.toString() + " sessões no ciclo", Mo2ActionIcon.Calendar) { switchTab("running") })
        group.addView(runningLink("Musculação", plans.size.toString() + " treinos por semana", Mo2ActionIcon.Dumbbell) {
            prefs.edit().putString("plan_editor_mode", "strength").apply()
            switchTab("plan_editor")
        })
        val marked = lightWeeks().filter { it >= currentMonday() }.sorted()
        group.addView(runningLink(
            "Semanas leves",
            if (marked.isEmpty()) "Nenhuma marcada" else (if (marked.size == 1) "Começa em " else "Começam em ") + marked.joinToString(", ") { formatDayForDisplay(it) },
            Mo2ActionIcon.Swap,
        ) { showLightWeeksSheet() })
        box.addView(styleSegments(group))
        return box
    }

    private fun currentMonday(): String = Mo2TrainingLoad.mondayOf(dayKey()) ?: dayKey()

    /** Marca as semanas em que a musculacao diminui. Mostra os quilometros para casar com as semanas leves da corrida. */
    private fun showLightWeeksSheet() {
        val first = currentMonday()
        val raceDay = goalRaceDay().takeIf { hasRaceCycle() && it >= dayKey() }
        val count = raceDay?.let { ((signedDaysBetween(first, it) ?: 0L) / 7L + 1L).toInt() } ?: 12
        val distances = runningPlan.groupBy { Mo2TrainingLoad.mondayOf(scheduledDayFor(it)).orEmpty() }
            .mapValues { (_, runs) -> runs.sumOf(::totalRunDistance) }
        val chosen = lightWeeks().toMutableSet()
        val sheet = sheet(Mo2ActionIcon.Calendar, "Semanas leves", "Menos séries e carga um pouco menor")
        val rows = (0 until count.coerceIn(1, Mo2PersonalPlanRules.MaxRunningPlanWeeks)).map { index ->
            val monday = addDays(first, index * 7)
            val distance = distances[monday]
            val previous = distances[addDays(monday, -7)]
            val isRaceWeek = raceDay != null && Mo2TrainingLoad.mondayOf(raceDay) == monday
            val details = listOfNotNull(
                distance?.let { formatKm(it) + " de corrida" },
                "corrida já mais leve".takeIf { !isRaceWeek && distance != null && previous != null && distance < previous * 0.9 },
                "prova, já reduzida".takeIf { isRaceWeek },
            ).joinToString(" · ")
            val check = CheckBox(this)
            check.isChecked = isRaceWeek || monday in chosen
            check.isEnabled = !isRaceWeek
            check.isClickable = false
            check.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            check.buttonTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(green, muted),
            )
            check.alpha = if (isRaceWeek) 0.55f else 1f
            val title = formatDayForDisplay(monday) + " a " + formatDayForDisplay(addDays(monday, 6))
            lateinit var row: LinearLayout
            fun describe() {
                row.contentDescription = listOf(title, details, if (check.isChecked) "leve" else "normal").filter(String::isNotBlank).joinToString(", ")
            }
            row = lineRow(title, details, trailing = check, onClick = if (isRaceWeek) null else ({
                check.isChecked = !check.isChecked
                if (check.isChecked) chosen.add(monday) else chosen.remove(monday)
                describe()
            }))
            describe()
            row
        }
        sheet.add(lineGroup(rows))
        sheet.actions(primaryAction("Salvar semanas") {
            changeTrainingLoad { editor -> editor.putString("training_light_weeks", chosen.sorted().joinToString(",")) }
            sheet.dismiss()
            render()
        })
        sheet.show()
    }

    private fun goalsTrainingTargetsCard(): View {
        val sets = prefs.getString("goal_week_sets", "60")?.toIntOrNull() ?: 60
        val volume = prefs.getString("goal_week_volume", "12000")?.toIntOrNull() ?: 12000
        val weight = prefs.getString("body_weight", "").orEmpty().replace(',', '.').toDoubleOrNull()
        val stats = computeStats(allLogs())
        val outer = LinearLayout(this)
        outer.orientation = LinearLayout.VERTICAL
        outer.addView(sectionTitle("Metas da semana"))
        fun goal(title: String, value: Int, target: Int, unit: String): View {
            val percent = progressPercent(value, target.coerceAtLeast(1))
            val card = LinearLayout(this)
            card.orientation = LinearLayout.VERTICAL
            card.gravity = Gravity.CENTER
            card.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Md), dp(Mo2Spacing.Lg))
            card.background = rounded(surface, dp(28))
            val ring = FrameLayout(this)
            ring.addView(Mo2ProgressRingView(this, green, Mo2Colors.PrimarySoft, 9, wavy = true).apply { fraction = percent.coerceIn(0, 100) / 100f },
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            ring.addView(label("$percent%", white, 22f, true).apply { gravity = Gravity.CENTER },
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            card.addView(ring, LinearLayout.LayoutParams(dp(112), dp(112)))
            card.addView(label(title, white, 16f, true).apply { gravity = Gravity.CENTER }, matchWrap(top = Mo2Spacing.Md))
            card.addView(label(formatThousands(value) + " de " + formatThousands(target) + unit, muted, 14f, false).apply { gravity = Gravity.CENTER }, matchWrap())
            card.isFocusable = true
            card.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, 28)
            card.contentDescription = "$title, ${formatThousands(value)} de ${formatThousands(target)}$unit"
            card.setOnClickListener { showTrainingTargetsSheet() }
            return card
        }
        outer.addView(pairRow(
            goal("Séries", stats.optInt("week_sets"), sets, ""),
            goal("Volume", stats.optInt("week_volume"), volume, " kg"),
        ))
        outer.addView(lineGroup(listOf(
            lineRow("Peso corporal", "", iconCircle(Mo2ActionIcon.Person, Mo2Tone.Primary, 44), lineValue(weight?.let(::formatLoad) ?: "Informar")) { showTrainingTargetsSheet() },
            lineRow("Editar metas", "", iconCircle(Mo2ActionIcon.Edit, Mo2Tone.Primary, 44), Mo2Components.chevron(this)) { showTrainingTargetsSheet() },
        ), surface), matchWrap(top = Mo2Spacing.Sm))
        return outer
    }

    private fun showTrainingTargetsSheet() {
        val sheet = sheet(Mo2ActionIcon.Target, "Metas da semana", "Musculação")
        val sets = stepper("Séries", prefs.getString("goal_week_sets", "60") ?: "60", 1.0, 1.0, 500.0, start = 60.0)
        val volume = stepper("Volume (kg)", prefs.getString("goal_week_volume", "12000") ?: "12000", 500.0, 0.0, 500000.0, start = 12000.0)
        val weight = stepper("Peso corporal (kg)", prefs.getString("body_weight", "") ?: "", 0.5, 20.0, 300.0, 1, start = 70.0)
        sheet.add(pairRow(sets, volume))
        sheet.add(weight, Mo2Spacing.Sm)
        sheet.actions(primaryAction("Salvar metas") {
            prefs.edit()
                .putString("goal_week_sets", sets.text)
                .putString("goal_week_volume", volume.text)
                .putString("body_weight", weight.text.replace(',', '.'))
                .apply()
            sheet.dismiss()
            Toast.makeText(this, "Metas de treino salvas.", Toast.LENGTH_SHORT).show()
            render()
        })
        sheet.show()
    }

    private fun showRaceDateEditor() {
        val sheet = sheet(Mo2ActionIcon.Calendar, "Data da prova", "O ciclo acompanha a nova data", Mo2Tone.Running)
        val headline = LinearLayout(this)
        headline.gravity = Gravity.CENTER_VERTICAL
        headline.setPadding(dp(Mo2Spacing.Xl), dp(Mo2Spacing.Md), dp(Mo2Spacing.Xl), dp(Mo2Spacing.Md))
        headline.background = rounded(Mo2Colors.RunningSoft, dp(28))
        val count = label("", Mo2Colors.OnRunningSoft, 40f, true).apply { includeFontPadding = false }
        val detail = label("", Mo2Colors.OnRunningSoft, 16f, true)
        headline.addView(count)
        headline.addView(detail, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(Mo2Spacing.Md) })
        fun show(day: String) {
            val left = signedDaysBetween(dayKey(), day) ?: 0L
            count.text = if (left < 0L) "–" else left.toString()
            detail.text = (if (left < 0L) "data no passado" else if (left == 1L) "dia até" else "dias até") + "\n" + longDate(day)
        }
        val picker = Mo2MonthPickerView(this, ::label, goalRaceDay(), Mo2Tone.Running, ::show)
        show(goalRaceDay())
        sheet.add(headline)
        sheet.add(picker, Mo2Spacing.Sm)
        sheet.actions(primaryAction("Salvar data") {
            sheet.dismiss()
            saveGoalRaceDate(picker.day)
        })
        sheet.show()
    }

    private fun showRaceDistanceEditor() {
        val sheet = sheet(Mo2ActionIcon.Target, "Distância da prova", "As etapas do plano não mudam", Mo2Tone.Running)
        val distance = stepper("Quilômetros", goalTargetDistanceKm().toString(), 0.5, 1.0, 100.0, 2, Mo2Tone.Running, large = true)
        sheet.add(distance)
        val presets = LinearLayout(this)
        listOf(5.0 to "5", 10.0 to "10", 13.0 to "13", 21.1 to "21,1", 42.2 to "42,2").forEachIndexed { index, (value, text) ->
            val chip = label(text, white, 16f, true)
            chip.gravity = Gravity.CENTER
            chip.isFocusable = true
            chip.contentDescription = "$text quilômetros"
            chip.background = Mo2Drawables.connected(this, surface2, index == 0, index == 4, false)
            chip.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, 12)
            chip.setOnClickListener { distance.set(value) }
            presets.addView(chip, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginStart = if (index == 0) 0 else dp(3) })
        }
        sheet.add(presets, Mo2Spacing.Sm)
        sheet.actions(primaryAction("Salvar distância") {
            val value = distance.value
            if (value == null || value !in 1.0..100.0) {
                Toast.makeText(this, "Use uma distância entre 1 e 100 km.", Toast.LENGTH_SHORT).show()
                return@primaryAction
            }
            prefs.edit().putString("running_plan_target_distance_km", roundKm(value).toString()).apply()
            sheet.dismiss()
            Toast.makeText(this, "Distância da prova atualizada.", Toast.LENGTH_SHORT).show()
            render()
        })
        sheet.show()
    }

    private fun showRaceTargetEditor() = showTargetTimeSheet()

    private fun saveGoalRaceDate(value: String) {
        if (!isValidDayKey(value)) return
        val previous = goalRaceDay()
        val delta = signedDaysBetween(previous, value) ?: 0L
        val oldStart = goalStartDay()
        val shiftedStart = addDays(oldStart, delta.toInt())
        val previousShift = prefs.getInt("running_goal_schedule_shift_days", 0)
        val shiftedWeeks = Mo2TrainingLoad.shiftWeeks(lightWeeks(), delta).sorted().joinToString(",")
        changeTrainingLoad { editor ->
            editor.putString("running_plan_race_day", value)
                .putString("running_plan_start_day", shiftedStart)
                .putInt("running_goal_schedule_shift_days", previousShift + delta.toInt())
                .putString("training_light_weeks", shiftedWeeks)
                .remove("selected_run_id")
        }
        clearActiveRun()
        Toast.makeText(this, "Data da prova atualizada e ciclo reposicionado.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun renderCoach(root: LinearLayout) {
        root.addView(v12CoachDecisionPanel())
        root.addView(sectionTitle("Prova"))
        root.addView(runningRaceForecastPanel())
        root.addView(sectionTitle("Dicas para hoje"))
        root.addView(lineGroup(coachTips().map { (icon, title, detail) -> lineRow(title, detail, iconCircle(icon, Mo2Tone.Primary, 44)) }, surface))
        root.addView(lineGroup(listOf(lineRow(
            "Ver evolução", "", iconCircle(Mo2ActionIcon.Chart, Mo2Tone.Primary, 44), Mo2Components.chevron(this),
        ) { switchTab("stats") }), surface), matchWrap(top = Mo2Spacing.Lg))
    }

    private fun coachTips(): List<Triple<Mo2ActionIcon, String, String>> {
        val stats = computeStats(allLogs())
        val tips = mutableListOf<Triple<Mo2ActionIcon, String, String>>()
        when (readinessStatus()) {
            "green" -> tips += Triple(Mo2ActionIcon.Check, "Corpo pronto", "Siga o plano normalmente")
            "yellow" -> tips += Triple(Mo2ActionIcon.Info, "Vá com calma", "Mantenha a intensidade moderada")
            "red" -> tips += Triple(Mo2ActionIcon.Warning, "Priorize recuperar", "Se treinar, reduza carga e ritmo")
        }
        if (stats.optInt("total_sets") == 0) {
            tips += Triple(Mo2ActionIcon.Dumbbell, "Comece por uma série", "Registre no Treino para receber sugestões")
        } else if (stats.optInt("week_sets") < 30) {
            tips += Triple(Mo2ActionIcon.Calendar, "Semana com pouco volume", "Priorize constância antes da carga")
        } else {
            tips += Triple(Mo2ActionIcon.StarFilled, "Boa constância", "Aumente a carga aos poucos")
        }
        if (stats.optString("avg_rpe") != "-") {
            tips += Triple(Mo2ActionIcon.Chart, "RPE médio " + stats.optString("avg_rpe"), "Acima de 9, segure. Abaixo de 7, pode subir")
        }
        if (runLogs().length() == 0) tips += Triple(Mo2ActionIcon.Target, "Nenhuma corrida salva", "Use Corrida para acompanhar a meta")
        tips += Triple(Mo2ActionIcon.Swap, "Academia cheia?", "Troque por um exercício do mesmo músculo")
        return tips
    }

    private fun v12CoachDecisionPanel(): View {
        val strength = strengthAdjustmentFor(currentExercise())
        val running = smartRunningAdjustment()
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.addView(coachDecisionCard(
            currentExercise().name, strength.loadReason, Mo2ActionIcon.Dumbbell, Mo2Tone.Primary,
            listOf(formatLoad(strength.nextLoad) to "carga", strength.suggestedSetCount.toString() to "séries"),
            "Abrir treino",
        ) { switchTab("workout") })
        box.addView(coachDecisionCard(
            running.headline, running.reason, Mo2ActionIcon.Target, Mo2Tone.Running,
            listOf(signedSpeedOffset(running.speedOffset) to "velocidade", (running.distanceScale * 100.0).roundToInt().toString() + "%" to "distância"),
            "Abrir corrida",
        ) { switchTab("running") })
        return box
    }

    private fun renderProfile(root: LinearLayout) {
        val profileName = profileName().ifBlank { "Seu perfil" }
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
        identity.addView(label((if (cloud.signedIn) "Conta Google conectada" else "Sem conta Google") + " · v" + versionName, onSoft, 14f, false))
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

        val drive = LinearLayout(this)
        drive.orientation = LinearLayout.VERTICAL
        cloudSection = drive
        refreshCloudSection()
        root.addView(drive)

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

    private fun profileName(): String = prefs.getString("profile_name", "").orEmpty().ifBlank {
        cloudState.user?.name.orEmpty().trim().substringBefore(' ')
    }

    // --- Conta Google e Drive ---

    private val cloudHost = object : Mo2CloudHost {
        override fun snapshot(): Mo2CloudSnapshot {
            val values = cloudValues()
            val local = Mo2CloudLocal(Mo2CloudRules.hasUserData(values), Mo2CloudRules.fingerprint(values))
            return Mo2CloudSnapshot(local, cloudPayload().toString())
        }

        override fun canReplaceData(): Boolean = activeRunningWorkout() == null &&
            restTimerRemainingSeconds() <= 0L && currentTab !in setOf("workout", "plan_editor")

        override fun replaceData(content: String) = applyCloudPayload(content)

        override fun onStatus(status: Mo2CloudStatus) {
            if (isDestroyed) return
            if (cloudGate == CloudGate.Loading) {
                when {
                    status is Mo2CloudStatus.Problem -> showCloudGate(CloudGate.Login, cloudProblemText(status.problem))
                    status == Mo2CloudStatus.Idle && cloudState.base != null -> {
                        openCloudGate()
                        render()
                    }
                }
            }
            refreshCloudSection()
            if (healthSyncPending && status != Mo2CloudStatus.Working && cloudGate == CloudGate.Open) cloudHandler.post {
                // Se o Drive pediu uma escolha de versao, a busca fica para a proxima abertura ou para o botao.
                if (healthSyncPending && cloudConflictSheet == null && !cloudConflictDeferred) importHealthRuns(asked = false)
            }
        }

        override fun onNewUser() = showCloudGate(CloudGate.Starter)

        override fun onRestoreAvailable(content: String) {
            cloudRestoreContent = content
            showCloudGate(CloudGate.Restore)
        }

        override fun onConflict(content: String) {
            if (cloudGate == CloudGate.Open && !canReplaceData()) cloudConflictDeferred = true
            else showCloudConflictSheet(content)
        }
    }

    /** Tema fica em outro arquivo no aparelho, mas acompanha a conta. */
    private fun cloudValues(): Map<String, Any?> = prefs.all +
        mapOf("ui_theme_mode" to Mo2Theme.mode(this).key, "ui_wallpaper_colors" to Mo2Theme.usesWallpaperColors(this))

    private fun cloudPayload(): JSONObject {
        val payload = backupPayload()
        // Os registros ja estao em "preferences"; as copias soltas so dobrariam o arquivo.
        listOf("strength_logs", "strength_sessions", "run_logs").forEach(payload::remove)
        listOf("preferences", "preference_types").forEach { name ->
            val values = payload.getJSONObject(name)
            values.keys().asSequence().toList().filterNot(Mo2CloudRules::isSynced).forEach(values::remove)
        }
        return payload.put("appearance", JSONObject()
            .put("theme_mode", Mo2Theme.mode(this).key)
            .put("wallpaper_colors", Mo2Theme.usesWallpaperColors(this)))
    }

    private fun applyCloudPayload(content: String) {
        val keepCopy = cloudKeepsPreviousCopy
        cloudKeepsPreviousCopy = false
        val payload = JSONObject(content)
        validateBackupPayload(payload)
        val preferences = payload.getJSONObject("preferences")
        preferences.keys().asSequence().toList().filterNot(Mo2CloudRules::isSynced).forEach(preferences::remove)
        val previous = if (keepCopy) cloudPayload().toString() else null
        val editor = prefs.edit()
        prefs.all.keys.filter { key -> Mo2CloudRules.isSynced(key) && !preferences.has(key) }.forEach { editor.remove(it) }
        restorePreferences(editor, preferences, payload.optJSONObject("preference_types"))
        if (previous != null) editor.putString(preImportBackupKey, previous)
        check(editor.commit()) { "Não foi possível gravar os dados neste celular." }
        payload.optJSONObject("appearance")?.let { appearance ->
            Mo2ThemeMode.values().firstOrNull { it.key == appearance.optString("theme_mode") }?.let { Mo2Theme.setMode(this, it) }
            Mo2Theme.setWallpaperColors(this, appearance.optBoolean("wallpaper_colors", false))
            Mo2Theme.apply(this)
        }
        reloadAfterDataChange()
        if (cloudGate == CloudGate.Open) render()
    }

    private fun scheduleCloudSave(soon: Boolean = false) {
        if (cloudGate != CloudGate.Open || !cloud.signedIn) return
        cloudHandler.removeCallbacks(cloudSaveRunnable)
        cloudHandler.postDelayed(cloudSaveRunnable, if (soon) CLOUD_SAVE_AFTER_WORKOUT_MS else CLOUD_SAVE_DELAY_MS)
    }

    private fun startGoogleLogin() {
        if (emulatorCloud != null) {
            signInWith(Mo2EmulatorCloud.ACCOUNT)
            return
        }
        try {
            startActivityForResult(googleAccount.chooseAccountIntent(), GOOGLE_ACCOUNT_REQUEST_CODE)
        } catch (_: Exception) {
            showCloudGate(CloudGate.Login, "Este celular não tem os serviços do Google.")
        }
    }

    private fun onGoogleResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == GOOGLE_ACCOUNT_REQUEST_CODE) {
            val account = data?.getStringExtra(android.accounts.AccountManager.KEY_ACCOUNT_NAME)
            if (resultCode == RESULT_OK && account != null) requestGoogleConsent(account)
            return
        }
        val account = cloudPendingAccount ?: return
        cloudPendingAccount = null
        if (resultCode == RESULT_OK && googleAccount.consentGranted(data)) {
            signInWith(account)
        } else {
            onGoogleRefused("O Mo²Log precisa da sua permissão para salvar no Drive.")
        }
    }

    private fun requestGoogleConsent(account: String) {
        cloudPendingAccount = account
        googleAccount.requestConsent(account, GOOGLE_CONSENT_REQUEST_CODE, onGranted = {
            cloudPendingAccount = null
            signInWith(account)
        }, onError = { result ->
            cloudPendingAccount = null
            val offline = result is Mo2TokenResult.Failed && result.offline
            onGoogleRefused(cloudProblemText(if (offline) Mo2CloudProblem.Offline else Mo2CloudProblem.Other))
        })
    }

    private fun onGoogleRefused(message: String) {
        if (cloudGate == CloudGate.Open) Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        else showCloudGate(CloudGate.Login, message)
    }

    private fun signInWith(account: String) {
        if (cloudState.base == null || cloudState.account != account) showCloudGate(CloudGate.Loading)
        cloud.signIn(account)
    }

    private fun showCloudGate(gate: CloudGate, message: String = "") {
        cloudGate = gate
        cloudGateMessage = message
        render()
    }

    private fun openCloudGate() {
        cloudGate = CloudGate.Open
        cloudGateMessage = ""
        cloudRestoreContent = ""
    }

    private fun cloudProblemText(problem: Mo2CloudProblem): String = when (problem) {
        Mo2CloudProblem.Offline -> "Sem internet. Conecte e tente de novo."
        Mo2CloudProblem.NeedsConsent -> "O Google pediu para você entrar de novo."
        Mo2CloudProblem.DriveFull -> "Seu Google Drive está cheio."
        Mo2CloudProblem.UnreadableData -> "Atualize o Mo²Log para abrir os dados desta conta."
        Mo2CloudProblem.Other -> "O Google não respondeu como esperado. Tente de novo."
    }

    private fun renderCloudGate() {
        pageScrollView = null
        pageRoot = null
        val page = LinearLayout(this)
        page.orientation = LinearLayout.VERTICAL
        page.setBackgroundColor(bg)
        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        when (cloudGate) {
            CloudGate.Starter -> renderStarterGate(content)
            CloudGate.Restore -> renderRestoreGate(content)
            else -> renderLoginGate(content)
        }
        applySystemBarInsets(page, content, null)
        pageRoot = content
        setContentView(page)
    }

    private fun gateSpacer(parent: LinearLayout) =
        parent.addView(View(this), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

    private fun gateTitle(parent: LinearLayout, title: String, subtitle: String) {
        parent.addView(screenTitle(title), matchWrap(top = Mo2Spacing.Xxl))
        parent.addView(label(subtitle, muted, 16f, false), matchWrap(bottom = Mo2Spacing.Xxl))
    }

    private fun renderLoginGate(content: LinearLayout) {
        val loading = cloudGate == CloudGate.Loading
        val hasData = Mo2CloudRules.hasUserData(prefs.all)
        gateSpacer(content)
        content.addView(ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(dp(112), dp(112)).apply { gravity = Gravity.CENTER_HORIZONTAL })
        content.addView(screenTitle("Mo²Log").apply { gravity = Gravity.CENTER }, matchWrap(top = Mo2Spacing.Xxl))
        content.addView(label(
            when {
                loading && hasData -> "Salvando seus dados no Drive…"
                loading -> "Procurando seus dados no Drive…"
                hasData -> "Entre para salvar no seu Google Drive o plano e o histórico deste celular."
                else -> "Seu plano e seu histórico salvos no seu Google Drive."
            },
            muted, 17f, false,
        ).apply { gravity = Gravity.CENTER }, matchWrap(top = Mo2Spacing.Md))
        gateSpacer(content)
        if (loading) {
            content.addView(ProgressBar(this).apply {
                indeterminateTintList = ColorStateList.valueOf(green)
            }, LinearLayout.LayoutParams(dp(48), dp(48)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(48)
            })
            return
        }
        if (cloudGateMessage.isNotBlank()) {
            content.addView(label(cloudGateMessage, Mo2Colors.Warning, 16f, true).apply {
                gravity = Gravity.CENTER
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            }, matchWrap(bottom = Mo2Spacing.Lg))
        }
        content.addView(buttonParams(googleButton()))
        // So quem ja treinava antes do login pode abrir quando o Google falha, para nunca perder o acesso aos dados.
        if (hasData && cloudGateMessage.isNotBlank()) {
            content.addView(buttonParams(tonalAction("Abrir sem salvar no Drive agora") {
                openCloudGate()
                render()
            }))
        }
        content.addView(label(
            "Cada pessoa usa a própria conta. O Mo²Log só enxerga a pasta dele, não os outros arquivos do Drive.",
            muted, 14f, false,
        ).apply { gravity = Gravity.CENTER }, matchWrap(top = Mo2Spacing.Lg, bottom = Mo2Spacing.Lg))
    }

    private fun googleButton(): Button = actionButton("Continuar com o Google", 0xFFFFFFFF.toInt(), 0xFF1F1F1F.toInt()).apply {
        background = Mo2Drawables.rounded(this@MainActivity, 0xFFFFFFFF.toInt(), Mo2Radius.Pill, 0xFF747775.toInt())
        val icon = getDrawable(R.drawable.ic_google_g)
        icon?.setBounds(0, 0, dp(20), dp(20))
        setCompoundDrawablesRelative(icon, null, null, null)
        compoundDrawablePadding = dp(Mo2Spacing.Md)
        // O icone acompanha o texto no centro, em vez de colar na borda.
        val textWidth = paint.measureText(text.toString()).roundToInt()
        val side = ((resources.displayMetrics.widthPixels - dp(Mo2Spacing.Lg * 2) - textWidth - dp(20 + Mo2Spacing.Md)) / 2).coerceAtLeast(dp(Mo2Spacing.Lg))
        setPaddingRelative(side, 0, side, 0)
        setOnClickListener { startGoogleLogin() }
    }

    private fun renderStarterGate(content: LinearLayout) {
        gateTitle(content, "Como quer começar?", "Dá para mudar depois em Plano.")
        content.addView(choiceGroup(listOf(
            Triple("blank", "Montar do zero", "Escolher dias e exercícios") to Mo2ActionIcon.Edit,
            Triple("abc", "Usar o modelo A, B e C", "Três treinos de musculação e corrida leve") to Mo2ActionIcon.Dumbbell,
            Triple("import", "Importar um plano", "Arquivo do Mo²Log") to Mo2ActionIcon.Import,
        ).map { (option, icon) ->
            choiceRow(option.second, option.third, starterChoice == option.first, iconCircle(icon, Mo2Tone.Primary, 44)) {
                starterChoice = option.first
                render()
            }
        }))
        gateSpacer(content)
        content.addView(buttonParams(primaryAction("Continuar") {
            if (starterChoice == "import") {
                starterImport = true
                openBackupFilePicker()
            } else {
                applyStarterPlan(blank = starterChoice == "blank")
            }
        }))
    }

    private fun applyStarterPlan(blank: Boolean) {
        val strength = if (blank) Mo2StarterPlans.blankStrength() else Mo2StarterPlans.abcStrength()
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith("planned_sets_") }.forEach { editor.remove(it) }
        editor
            .putString("custom_workout_plans", workoutPlansToJson(strength).toString())
            .putString("plan_editor_mode", if (blank) "strength" else "overview")
            .remove("training_light_weeks")
        putStarterRunning(editor, if (blank) Mo2StarterPlans.running(1, 1) else Mo2StarterPlans.running(2))
        editor.commit()
        currentTab = if (blank) "plan_editor" else "home"
        reloadAfterDataChange()
        openCloudGate()
        render()
        cloud.sync()
    }

    /** Um arquivo so com musculacao nao pode deixar a pessoa com o plano de corrida antigo do app. */
    private fun finishStarterImport() {
        if (!prefs.contains("custom_running_plan")) {
            val editor = prefs.edit()
            putStarterRunning(editor, Mo2StarterPlans.running(2))
            editor.commit()
            reloadAfterDataChange()
        }
        currentTab = "home"
        openCloudGate()
        cloud.sync()
    }

    private fun putStarterRunning(editor: SharedPreferences.Editor, running: List<RunningWorkout>) {
        val today = dayKey()
        editor
            .remove("active_plan_preset")
            .remove("running_schedule_overrides")
            .remove("running_goal_schedule_shift_days")
            .remove("running_plan_cycle_id")
            .remove("running_plan_cycle_name")
            .putString("custom_running_plan", runningPlanToJson(running, 0.0, 1.0).toString())
            .putString("running_plan_start_day", today)
            .putString("running_plan_race_day", addDays(today, Mo2StarterPlans.RunningWeeks * 7))
            .putString("running_plan_target_distance_km", "5.0")
            .putLong("running_goal_5k_seconds", 2_100L)
            .putString("running_goal_title", "Minha meta")
    }

    private fun renderRestoreGate(content: LinearLayout) {
        val payload = runCatching { JSONObject(cloudRestoreContent) }.getOrDefault(JSONObject())
        val values = payload.optJSONObject("preferences") ?: JSONObject()
        gateTitle(content, "Encontramos seus dados", "Salvos no Drive em " + cloudSavedLabel(payload))
        content.addView(backupCountsTiles(payload))
        val race = values.optString("running_plan_race_day")
        content.addView(lineGroup(listOf(
            lineRow("Plano e metas", if (isValidDayKey(race)) "Meta para " + longDate(race) else "", iconCircle(Mo2ActionIcon.Calendar, Mo2Tone.Primary, 44),
                Mo2ActionIconView(this, Mo2ActionIcon.Check, green).apply { layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)) }),
            lineRow("Preferências", "Tema, voz e favoritos", iconCircle(Mo2ActionIcon.Person, Mo2Tone.Primary, 44),
                Mo2ActionIconView(this, Mo2ActionIcon.Check, green).apply { layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)) }),
        ), surface), matchWrap(top = Mo2Spacing.Lg))
        gateSpacer(content)
        content.addView(buttonParams(primaryAction("Restaurar neste celular") {
            // Fica em Loading ate os dados serem trocados; o aviso de status abre o app.
            cloudGate = CloudGate.Loading
            cloud.restore()
        }))
        content.addView(buttonParams(tonalAction("Usar outra conta") {
            cloud.forget()
            showCloudGate(CloudGate.Login)
        }))
    }

    private fun cloudSavedLabel(payload: JSONObject): String {
        val raw = payload.optString("exported_at")
        return if (raw.length >= 16) formatDayForDisplay(raw.take(10)) + ", às " + raw.substring(11, 16) else "data desconhecida"
    }

    private fun showCloudConflictSheet(content: String) {
        val payload = runCatching { JSONObject(content) }.getOrNull() ?: return
        val sheet = sheet(Mo2ActionIcon.Swap, "Qual versão manter?", "O celular e o Drive têm dados diferentes", Mo2Tone.Warning)
        sheet.add(label("Neste celular", white, 16f, true))
        sheet.add(backupCountsTiles(cloudPayload()), Mo2Spacing.Sm)
        sheet.add(label("No Drive, salvo em " + cloudSavedLabel(payload), white, 16f, true), Mo2Spacing.Lg)
        sheet.add(backupCountsTiles(payload), Mo2Spacing.Sm)
        sheet.add(label("A outra versão fica guardada. Para voltar: Perfil e dados, Mídias e histórico, Desfazer última importação.", muted, 14f, false), Mo2Spacing.Lg)
        var chosen = false
        cloudConflictSheet = sheet
        sheet.actions(primaryAction("Manter a do celular") {
            chosen = true
            sheet.dismiss()
            prefs.edit().putString(preImportBackupKey, content).apply()
            cloud.keepPhone()
        }, tonalAction("Usar a do Drive") {
            chosen = true
            sheet.dismiss()
            cloudKeepsPreviousCopy = true
            cloud.restore()
        })
        sheet.dialog.setOnDismissListener {
            cloudConflictSheet = null
            cloudConflictDeferred = !chosen
            if (!chosen && cloudGate == CloudGate.Loading) showCloudGate(CloudGate.Login, "Escolha qual versão manter para continuar.")
        }
        sheet.show()
    }

    /** Atualiza so este bloco do Perfil, sem perder a rolagem. */
    private fun refreshCloudSection() {
        val section = cloudSection ?: return
        section.removeAllViews()
        if (!cloud.signedIn) {
            section.addView(profileActionSection("Google Drive", listOf(
                MoreMenuItem("drive_login", "Entrar com o Google", "Seus dados ainda não estão no Drive", Mo2ActionIcon.Backup) to {
                    showCloudGate(CloudGate.Login)
                },
            )))
            return
        }
        val problem = (cloud.status as? Mo2CloudStatus.Problem)?.problem
        val pending = cloud.hasPendingChanges
        val savedAt = cloudState.savedAt
        val lastSave = if (savedAt == 0L) "Ainda não salvo" else {
            val saved = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(savedAt))
            val day = if (saved.take(10) == dayKey()) "hoje" else formatDayForDisplay(saved.take(10))
            "Último salvamento " + day + ", às " + saved.takeLast(5)
        }
        val (title, subtitle) = when {
            cloud.status == Mo2CloudStatus.Working -> "Salvando…" to lastSave
            problem == Mo2CloudProblem.Offline && pending -> "Esperando internet" to "As mudanças estão guardadas no celular"
            problem != null && problem != Mo2CloudProblem.Offline -> "Não foi possível salvar" to cloudProblemText(problem)
            pending -> "Mudanças para salvar" to lastSave
            else -> "Tudo salvo" to lastSave
        }
        section.addView(profileActionSection("Google Drive", listOf(
            MoreMenuItem("drive_status", title, subtitle, Mo2ActionIcon.Backup) to { saveToCloudNow() },
            MoreMenuItem("drive_save", "Salvar agora", "Também salva sozinho após cada treino", Mo2ActionIcon.Swap) to { saveToCloudNow() },
            MoreMenuItem("drive_account", "Conta Google", cloudState.user?.email ?: cloudState.account.orEmpty(), Mo2ActionIcon.Person) to { showCloudAccountSheet() },
        )))
    }

    private fun saveToCloudNow() {
        cloudConflictDeferred = false
        val status = cloud.status
        if (status is Mo2CloudStatus.Problem && status.problem == Mo2CloudProblem.NeedsConsent) {
            cloudState.account?.let(::requestGoogleConsent)
        } else {
            cloud.sync()
        }
    }

    private fun showCloudAccountSheet() {
        val sheet = sheet(Mo2ActionIcon.Person, "Conta Google", cloudState.user?.email ?: cloudState.account.orEmpty())
        sheet.add(label(
            "Ao sair, seus dados continuam no seu Drive e são apagados deste celular. Entre de novo para trazer tudo de volta.",
            muted, 16f, false,
        ))
        sheet.actions(primaryAction("Continuar conectado") { sheet.dismiss() }, tonalAction("Sair da conta", danger) {
            sheet.dismiss()
            leaveCloudAccount()
        })
        sheet.show()
    }

    private fun leaveCloudAccount() {
        if (cloud.status == Mo2CloudStatus.Working || cloud.hasPendingChanges) {
            // Sair agora perderia o que ainda nao chegou ao Drive.
            cloud.sync()
            Toast.makeText(this, "Salvando suas últimas mudanças. Tente sair de novo quando aparecer Tudo salvo.", Toast.LENGTH_LONG).show()
            return
        }
        confirmAction("Sair da conta?", "O plano e o histórico saem deste celular e continuam no seu Drive.", "Sair") {
            if (cloud.hasPendingChanges) return@confirmAction leaveCloudAccount()
            cloudGate = CloudGate.Login
            cloudGateMessage = ""
            cloud.forget()
            prefs.edit().clear().commit()
            currentTab = "home"
            reloadAfterDataChange()
            render()
        }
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
                    scheduleCloudSave()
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
            val palette = FrameLayout(this)
            palette.background = rounded(surface2, dp(Mo2Radius.Pill))
            palette.addView(Mo2ActionIconView(this, Mo2ActionIcon.Palette, muted), FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
            row.addView(palette, LinearLayout.LayoutParams(dp(44), dp(44)).apply { marginEnd = dp(14) })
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
                scheduleCloudSave()
                applyVisualTheme(force = true)
            }
            group.addView(row)
        }
        section.addView(styleSegments(group))
        return section
    }

    private fun profileSectionLabel(text: String): View {
        return sectionTitle(text).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = 0
                bottomMargin = 0
                marginStart = 0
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
        return if (enabled.isEmpty()) "Padrão" else enabled.joinToString(" e ")
    }

    private fun showMoreDataOptionsSheet() {
        lateinit var dialog: AlertDialog
        val sheet = moreSheetContent(
            "Opções de dados",
            "Backup, restauração e armazenamento local",
        )
        sheet.addView(sheetActionRow("Criar backup", "Copiar JSON para o clipboard", Mo2ActionIcon.Backup) {
            dialog.dismiss()
            exportToClipboard()
        })
        sheet.addView(sheetActionRow("Importar backup", "Selecionar arquivo JSON do aparelho", Mo2ActionIcon.Import) {
            dialog.dismiss()
            showBackupImportSheet()
        })
        sheet.addView(sheetActionRow("Limpar cache de mídia", mediaCacheFileCount().toString() + " arquivos · " + mediaCacheSizeLabel(), Mo2ActionIcon.Image) {
            dialog.dismiss()
            clearMediaCache()
        })
        sheet.addView(sheetActionRow("Créditos", "Fontes e licenças das animações e dos ícones", Mo2ActionIcon.Image) {
            dialog.dismiss()
            showMediaCreditsDialog()
        })
        if (prefs.contains(preImportBackupKey)) {
            sheet.addView(sheetActionRow("Desfazer última importação", "Restaurar a cópia anterior", Mo2ActionIcon.History, amber) {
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
        sheet.addView(sheetActionRow("Apagar histórico", "Remover séries e corridas salvas", Mo2ActionIcon.Trash, danger) {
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
        val sheet = sheet(Mo2ActionIcon.Import, "Importar backup")
        sheet.add(lineGroup(listOf(
            "Escolha o arquivo .json",
            "Confira o que será importado",
            "Uma cópia dos dados atuais é guardada",
        ).mapIndexed { index, text ->
            val number = label((index + 1).toString(), Mo2Colors.OnPrimarySoft, 14f, true)
            number.gravity = Gravity.CENTER
            number.background = rounded(Mo2Colors.PrimarySoft, dp(Mo2Radius.Pill))
            number.layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
            lineRow(text, "", number)
        }))
        sheet.actions(primaryAction("Selecionar arquivo") {
            sheet.dismiss()
            openBackupFilePicker()
        })
        sheet.show()
    }

    private fun backupCountsTiles(payload: JSONObject): View {
        val (sets, sessions, runs) = backupSummary(payload)
        return statTiles(listOf(
            formatThousands(sets) to "séries",
            formatThousands(sessions) to "treinos",
            formatThousands(runs) to "corridas",
        ), Mo2Colors.PrimarySoft, Mo2Colors.OnPrimarySoft, Mo2Colors.OnPrimarySoft)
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
            Toast.makeText(this, "Não foi possível abrir o seletor de arquivos.", Toast.LENGTH_LONG).show()
        }
    }

    private fun showAccessibilitySheet() {
        lateinit var dialog: AlertDialog
        val sheet = moreSheetContent(
            "Acessibilidade",
            "Preferências aplicadas em todo o app",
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
            "Orientações durante os treinos de corrida",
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
                !voiceCoachReady -> Toast.makeText(this, "A voz do Android ainda não está pronta.", Toast.LENGTH_SHORT).show()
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
        val backupDay = prefs.getString("last_backup_day", "").orEmpty()
        val backupAge = if (isValidDayKey(backupDay)) daysBetween(backupDay, dayKey()) else null
        val health = Mo2ProgressEngine.dataHealth(invalidLocalCollectionCount(), backupAge, recordCount)
        val healthy = health.status == "Íntegro"
        val tone = if (healthy) Mo2Tone.Primary else Mo2Tone.Warning
        val sheet = sheet(Mo2ActionIcon.Diagnostics, "Diagnóstico", "Dados deste celular", tone)
        val hero = LinearLayout(this)
        hero.gravity = Gravity.CENTER_VERTICAL
        hero.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg))
        hero.background = rounded(tone.soft, dp(28))
        val circle = FrameLayout(this)
        circle.background = rounded(surface, dp(Mo2Radius.Pill))
        circle.addView(Mo2ActionIconView(this, if (healthy) Mo2ActionIcon.Check else Mo2ActionIcon.Warning, tone.onSoft), FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER))
        hero.addView(circle, LinearLayout.LayoutParams(dp(56), dp(56)))
        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        texts.addView(label(health.status, tone.onSoft, 24f, true))
        texts.addView(label(if (health.issues.isEmpty()) "Nenhum problema encontrado" else health.issues.joinToString("\n"), tone.onSoft, 14f, false))
        hero.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(Mo2Spacing.Lg) })
        sheet.add(hero)
        sheet.add(lineGroup(listOf(
            lineRow("Registros", "", null, lineValue(formatThousands(recordCount))),
            lineRow("Último backup", "", null, lineValue(when (backupAge) {
                null -> "nunca"
                0 -> "hoje"
                1 -> "ontem"
                else -> "há $backupAge dias"
            })),
            lineRow("Animações salvas", "", null, lineValue(mediaCacheSizeLabel())),
        )), Mo2Spacing.Sm)
        sheet.actions(primaryAction("Criar backup") {
            sheet.dismiss()
            exportToClipboard()
        })
        sheet.show()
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
        box.addView(label("Integridade", green, 13f, true))
        box.addView(label(health.status, if (health.status == "Íntegro") green else amber, 24f, true))
        val detail = if (health.issues.isEmpty()) {
            "Coleções locais legíveis e backup dentro do período recomendado."
        } else {
            health.issues.joinToString(" · ")
        }
        box.addView(label(detail, muted, 14f, false))
        box.addView(label(recordCount.toString() + " registros · cache " + mediaCacheSizeLabel(), white, 14f, true))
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
        box.addView(label("Acessibilidade", green, 13f, true))
        box.addView(label("Leitura e movimento", white, 22f, true))
        box.addView(label("Preferências aplicadas localmente em todas as próximas aberturas.", muted, 14f, false))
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
        content.addView(label("Apagar histórico?", white, 22f, true).apply { gravity = Gravity.CENTER })
        content.addView(label(
            "Séries e corridas salvas serão removidas do celular e do Drive. Plano, metas e favoritos permanecem.",
            muted,
            14f,
            false,
        ).apply { gravity = Gravity.CENTER })
        val dialog = AlertDialog.Builder(this)
            .setView(content)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Apagar") { _, _ ->
                prefs.edit().remove("set_logs").remove("run_logs").remove("strength_session_logs").apply()
                Toast.makeText(this, "Histórico apagado.", Toast.LENGTH_SHORT).show()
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
        val options = plans.map { plan -> strengthPlanShortName(plan) to plan.title }
        return connectedGroup(options, selectedPlanIndex) { index ->
            selectedPlanIndex = index
            selectedExerciseIndex = 0
            prefs.edit().putInt("selected_plan", index).putInt("selected_exercise", 0).apply()
            render()
        }
    }

    /** Nome curto para abas: "Treino A — Empurrar" vira "Empurrar". */
    private fun strengthPlanShortName(plan: WorkoutPlan): String {
        val named = plan.title.split(" — ", " – ", " - ", ", ").last().trim()
        if (named != plan.title.trim()) return named
        val focus = workoutFocusText(plan.focus).substringBefore('+').trim()
        val generic = focus.isBlank() || focus.length > 18 || focus.equals("Dia e foco", true)
        return if (generic) plan.title.removePrefix("Treino ").ifBlank { plan.title } else focus
    }

    /** Grupo de opcoes unidas; a escolhida vira pilula. Rola na horizontal quando nao cabe. */
    private fun connectedGroup(
        options: List<Pair<String, String>>,
        selected: Int,
        accent: Int = green,
        onAccent: Int = onGreen,
        onSelect: (Int) -> Unit,
    ): View {
        val scroll = HorizontalScrollView(this)
        scroll.isHorizontalScrollBarEnabled = false
        scroll.isFillViewport = true
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        options.forEachIndexed { index, option ->
            val active = index == selected
            val button = label(option.first, if (active) onAccent else muted, 14f, true)
            button.gravity = Gravity.CENTER
            button.maxLines = 1
            button.ellipsize = TextUtils.TruncateAt.END
            button.minWidth = dp(if (options.size > 3) 92 else 72)
            button.setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Md), 0)
            button.background = Mo2Drawables.connected(
                this, if (active) accent else surface2, index == 0, index == options.lastIndex, active,
            )
            button.contentDescription = option.second + if (option.second == option.first) "" else ", " + option.first
            button.isSelected = active
            button.isFocusable = true
            button.setOnClickListener { if (!active) onSelect(index) }
            row.addView(button, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(52), 1f).apply {
                marginStart = if (index == 0) 0 else dp(3)
            })
        }
        // Se nao couber tudo, a opcao selecionada fica visivel.
        row.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val chosen = row.getChildAt(selected) ?: return@addOnLayoutChangeListener
            if (chosen.right > scroll.width) scroll.post { scroll.scrollTo(chosen.right - scroll.width, 0) }
        }
        scroll.addView(row, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        scroll.layoutParams = matchWrap(bottom = Mo2Spacing.Sm)
        return scroll
    }

    private fun exerciseList(): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        currentPlan().exercises.forEachIndexed { index, exercise ->
            val active = selectedExerciseIndex == index
            val sets = plannedSetsForExercise(index)
            val doneSets = countDonePlannedSets(sets)
            val completed = sets.length() > 0 && doneSets >= sets.length()
            val item = Mo2Components.listItem(
                this,
                View(this),
                android.graphics.Color.TRANSPARENT,
                exercise.name,
                when {
                    completed -> "$doneSets de ${sets.length()} séries · concluído"
                    active -> "$doneSets de ${sets.length()} séries · atual"
                    doneSets > 0 -> "$doneSets de ${sets.length()} séries · " + exercise.target
                    else -> exercise.target
                },
            )
            val badge = item.getChildAt(0) as FrameLayout
            badge.removeAllViews()
            badge.background = rounded(if (completed || active) green else surface2, dp(Mo2Radius.Pill))
            badge.addView(
                if (completed) Mo2ActionIconView(this, Mo2ActionIcon.Check, onGreen)
                else label((index + 1).toString(), if (active) onGreen else white, 16f, true).apply { gravity = Gravity.CENTER },
                FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER),
            )
            if (active) {
                val texts = item.getChildAt(1) as LinearLayout
                for (position in 0 until texts.childCount) (texts.getChildAt(position) as TextView).setTextColor(Mo2Colors.OnPrimarySoft)
            }
            item.background = Mo2Drawables.segment(
                this,
                if (active) Mo2Colors.PrimarySoft else surface,
                index == 0,
                index == currentPlan().exercises.lastIndex,
            )
            item.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Md), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Md))
            item.minimumHeight = dp(72)
            (item.layoutParams as LinearLayout.LayoutParams).topMargin = if (index == 0) 0 else dp(3)
            item.setOnClickListener {
                selectedExerciseIndex = index
                prefs.edit().putInt("selected_exercise", index).apply()
                requestedSection = "workout_current"
                render()
            }

            item.addView(Mo2DragHandleView(this), LinearLayout.LayoutParams(dp(48), dp(48)))
            attachExerciseDragGesture(item, index)
            item.setOnDragListener { view, event ->
                when (event.action) {
                    DragEvent.ACTION_DRAG_STARTED -> event.localState is Int
                    DragEvent.ACTION_DRAG_ENTERED -> {
                        view.scaleX = 1.02f
                        view.scaleY = 1.02f
                        view.alpha = 0.6f
                        true
                    }
                    DragEvent.ACTION_DRAG_EXITED -> {
                        view.scaleX = 1f
                        view.scaleY = 1f
                        view.alpha = 1f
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
                        view.alpha = 1f
                        true
                    }
                    else -> true
                }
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
        val caption = label("Séries", muted, 13f, true)
        row.addView(caption, LinearLayout.LayoutParams(dp(58), LinearLayout.LayoutParams.WRAP_CONTENT))
        for (index in 0 until sets.length()) {
            val done = sets.getJSONObject(index).optBoolean("done", false)
            val dot = label((index + 1).toString(), if (done) onGreen else green, 13f, true)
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
                Toast.makeText(this, "Arraste o exercício para a nova posição.", Toast.LENGTH_SHORT).show()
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
        val total = currentPlan().exercises.size
        val panel = LinearLayout(this)
        panel.orientation = LinearLayout.VERTICAL
        panel.layoutParams = matchWrap(top = Mo2Spacing.Sm, bottom = Mo2Spacing.Sm)

        val hasMedia = matched != null && matched.links.isNotEmpty()
        val position = "${selectedExerciseIndex + 1} de $total"
        if (hasMedia) {
            val frame = FrameLayout(this)
            frame.background = Mo2Drawables.corners(this, surface2, 32, 32, 6, 6)
            frame.clipToOutline = true
            val media = RemoteExerciseMediaView(this, matched!!.links, showSourceLabel = false)
            media.background = null
            media.setPadding(0, 0, 0, 0)
            frame.minimumHeight = exerciseMediaMinHeight()
            frame.addView(media, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER,
            ))
            val chip = label(position, android.graphics.Color.WHITE, 13f, true)
            chip.gravity = Gravity.CENTER
            chip.setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Md), 0)
            chip.background = rounded(0xD00A140C.toInt(), dp(10))
            frame.addView(chip, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, dp(32)).apply {
                setMargins(dp(14), dp(14), 0, 0)
            })
            addApproximateMediaBadge(frame, matched)
            panel.addView(frame, matchWrap())
        }

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg))
        val top = if (hasMedia) 6 else 32
        box.background = Mo2Drawables.corners(this, surface, top, top, 32, 32)
        panel.addView(box, matchWrap().apply { topMargin = if (hasMedia) dp(3) else 0 })

        val titleRow = LinearLayout(this)
        titleRow.gravity = Gravity.CENTER_VERTICAL
        val titles = LinearLayout(this)
        titles.orientation = LinearLayout.VERTICAL
        if (!hasMedia) titles.addView(label(position, muted, 14f, true))
        titles.addView(label(exercise.name, white, 26f, true))
        titleRow.addView(titles, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        fun step(icon: Mo2ActionIcon, delta: Int, description: String) {
            val enabled = selectedExerciseIndex + delta in 0 until total
            val button = workoutIconButton(icon, white, surface2, description)
            button.isEnabled = enabled
            button.alpha = if (enabled) 1f else 0.45f
            button.setOnClickListener {
                selectedExerciseIndex += delta
                prefs.edit().putInt("selected_exercise", selectedExerciseIndex).apply()
                renderWorkoutInPlace()
            }
            titleRow.addView(button, LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginStart = dp(6) })
        }
        step(Mo2ActionIcon.ChevronLeft, -1, "Exercício anterior")
        step(Mo2ActionIcon.ChevronRight, 1, "Próximo exercício")
        box.addView(titleRow)

        val technique = exerciseTechniquePanel(exercise, matched)
        val attributes = HorizontalScrollView(this)
        attributes.isHorizontalScrollBarEnabled = false
        val chips = LinearLayout(this)
        chips.gravity = Gravity.CENTER_VERTICAL
        chips.addView(workoutInfoChip(exercise.target, Mo2Colors.PrimarySoft, Mo2Colors.OnPrimarySoft))
        chips.addView(workoutInfoChip(exercise.rest))
        matched?.muscle?.takeIf(String::isNotBlank)?.let { muscle -> chips.addView(workoutInfoChip(muscle)) }
        val toggle = label("Técnica", green, 14f, true)
        toggle.gravity = Gravity.CENTER
        toggle.setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Md), 0)
        toggle.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, Mo2Radius.Pill)
        toggle.contentDescription = "Mostrar técnica e cuidados"
        toggle.isFocusable = true
        toggle.setOnClickListener {
            val opening = technique.visibility != View.VISIBLE
            technique.visibility = if (opening) View.VISIBLE else View.GONE
            toggle.text = if (opening) "Ocultar técnica" else "Técnica"
            toggle.contentDescription = if (opening) "Ocultar técnica e cuidados" else "Mostrar técnica e cuidados"
        }
        chips.addView(toggle, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(48)))
        attributes.addView(chips)
        box.addView(attributes, matchWrap(top = Mo2Spacing.Xs, bottom = Mo2Spacing.Sm))

        if (matched != null && isEquipmentUnavailable(matched.equipment)) {
            box.addView(label("Equipamento indisponível: " + matched.equipment, danger, 14f, true), matchWrap(bottom = Mo2Spacing.Sm))
        }
        if (!hasMedia) box.addView(label("Imagem de execução ainda não disponível.", muted, 14f, false), matchWrap(bottom = Mo2Spacing.Sm))
        box.addView(technique, matchWrap(bottom = Mo2Spacing.Md))

        for (index in 0 until sets.length()) {
            box.addView(plannedSetRow(index, sets.length(), sets.getJSONObject(index)))
        }
        if (sets.length() > 0 && countDonePlannedSets(sets) >= sets.length()) {
            val reserve = reserveRepsFor(plannedSetLogIds())
            val text = when (reserve) {
                null -> "Quantas ainda dava?"
                0 -> "Não sobrou nenhuma repetição"
                1 -> "Sobrou 1 repetição"
                Mo2LoadProgression.MaxReserveReps -> "Sobraram $reserve ou mais repetições"
                else -> "Sobraram $reserve repetições"
            }
            box.addView(tonalAction(text, green) { showExerciseEffortSheet { renderWorkoutInPlace() } },
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { topMargin = dp(Mo2Spacing.Sm) })
        }
        box.addView(restTimerPanel(), matchWrap(top = Mo2Spacing.Md))

        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        val add = actionButton("+ Série", surface2, white)
        add.contentDescription = "Adicionar série"
        add.setOnClickListener { addPlannedSetForCurrentExercise() }
        actions.addView(add, LinearLayout.LayoutParams(0, dp(56), 1f))
        val swap = actionButton("Trocar", surface2, white)
        swap.contentDescription = "Trocar exercício"
        swap.setOnClickListener { swapCurrentExerciseForRecommended() }
        actions.addView(swap, LinearLayout.LayoutParams(0, dp(56), 1f))
        box.addView(spacedRow(actions))
        val finish = actionButton("Concluir treino", green, onGreen)
        finish.textSize = accessibleTextSize(18f)
        finish.setOnClickListener { requestFinishStrengthWorkout() }
        box.addView(finish, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(64)).apply {
            topMargin = dp(Mo2Spacing.Md)
        })
        return panel
    }

    private fun exerciseTechniquePanel(exercise: ExercisePlan, matched: CatalogExercise?): View {
        val group = LinearLayout(this)
        group.orientation = LinearLayout.VERTICAL
        group.visibility = View.GONE
        val notes = exercise.notes.takeUnless { it.isBlank() || it == "Sem notas." }.orEmpty()
        val care = matched?.technicalCare.orEmpty().ifBlank { notes }
        fun tip(icon: Mo2ActionIcon, text: String, tone: Mo2Tone) {
            val row = LinearLayout(this)
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(dp(Mo2Spacing.Md), dp(Mo2Spacing.Md), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Md))
            row.addView(iconCircle(icon, tone))
            row.addView(label(text, white, 14f, false), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(Mo2Spacing.Md) })
            group.addView(row, matchWrap())
        }
        if (matched != null) tip(Mo2ActionIcon.Dumbbell, firstSentence(exerciseSteps(matched).getOrElse(1) { "" }), Mo2Tone.Primary)
        if (care.isNotBlank()) tip(Mo2ActionIcon.Warning, firstSentence(care), Mo2Tone.Warning)
        if (notes.isNotBlank() && normalized(notes) != normalized(care)) tip(Mo2ActionIcon.Info, firstSentence(notes), Mo2Tone.Primary)
        if (matched != null) {
            val more = LinearLayout(this)
            more.gravity = Gravity.CENTER_VERTICAL
            more.setPadding(dp(Mo2Spacing.Lg), 0, dp(Mo2Spacing.Md), 0)
            more.minimumHeight = dp(52)
            more.addView(label("Passo a passo", green, 14f, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            more.addView(Mo2Components.chevron(this, green))
            more.isFocusable = true
            more.setOnClickListener { showTechniqueSheet(matched) }
            group.addView(more, matchWrap())
        }
        if (group.childCount == 0) tip(Mo2ActionIcon.Info, "Sem orientações para este exercício.", Mo2Tone.Primary)
        for (index in 0 until group.childCount) {
            val row = group.getChildAt(index)
            row.background = Mo2Drawables.segment(this, surface2, index == 0, index == group.childCount - 1)
            if (row.hasOnClickListeners()) row.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, 6)
            (row.layoutParams as LinearLayout.LayoutParams).topMargin = if (index == 0) 0 else dp(3)
        }
        return group
    }

    private fun exerciseSteps(exercise: CatalogExercise): List<String> = Mo2ExerciseCatalogUiRules.executionSteps(
        exercise.name, exercise.equipment, exercise.movement, exercise.description,
    )

    private fun showTechniqueSheet(exercise: CatalogExercise) {
        val sheet = sheet(
            Mo2ActionIcon.Dumbbell, exercise.name,
            exercise.muscle + " · " + Mo2ExerciseCatalogUiRules.equipmentLabel(exercise.name, exercise.equipment),
        )
        exerciseSteps(exercise).forEachIndexed { index, step -> sheet.add(exerciseInstructionStep(index + 1, step), Mo2Spacing.Md) }
        if (exercise.technicalCare.isNotBlank()) sheet.add(exerciseSafetyNote(exercise.technicalCare), Mo2Spacing.Md)
        sheet.show()
    }

    private fun workoutInfoChip(text: String, color: Int = surface2, textColor: Int = muted): TextView {
        val chip = label(text, textColor, 13f, true)
        chip.gravity = Gravity.CENTER
        chip.setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Md), 0)
        chip.background = rounded(color, dp(10))
        chip.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(32)).apply {
            marginEnd = dp(6)
        }
        return chip
    }

    private fun plannedSetRow(index: Int, count: Int, item: JSONObject): View {
        val done = item.optBoolean("done", false)
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(Mo2Spacing.Xs), dp(10), dp(10), dp(10))
        row.background = plannedSetRowBackground(index, count, done)

        val number = label((index + 1).toString(), if (done) Mo2Colors.OnPrimarySoft else muted, 16f, true)
        number.gravity = Gravity.CENTER
        number.contentDescription = "Série ${index + 1}, opções"
        number.isFocusable = true
        number.setOnClickListener { anchor ->
            val popup = PopupMenu(this, anchor)
            popup.menu.add("Excluir série ${index + 1}")
            popup.setOnMenuItemClickListener {
                deletePlannedSet(index)
                true
            }
            popup.show()
        }
        row.addView(number, LinearLayout.LayoutParams(dp(36), dp(56)))

        val storedLoad = item.optString("load", lastLoadFor(currentExercise().name))
        val load = plannedSetField(row, editableLoadText(storedLoad), "kg", "Carga da série ${index + 1}")
        load.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        val reps = plannedSetField(
            row, item.optString("reps", defaultRepsFor(currentExercise().target)), "reps", "Repetições da série ${index + 1}",
        )
        reps.inputType = InputType.TYPE_CLASS_NUMBER

        val check = FrameLayout(this)
        check.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (done) green else android.graphics.Color.TRANSPARENT)
            if (!done) setStroke(dp(2), Mo2Colors.Outline)
        }
        check.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, Mo2Radius.Pill)
        if (done) {
            check.addView(Mo2ActionIconView(this, Mo2ActionIcon.Check, onGreen), FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER))
        }
        check.isFocusable = true
        check.contentDescription = if (done) "Desmarcar série " + (index + 1) else "Concluir série " + (index + 1)
        row.addView(check, LinearLayout.LayoutParams(dp(56), dp(56)))
        check.setOnClickListener {
            if (done) {
                uncompletePlannedSet(index, load.textValue(), reps.textValue())
            } else {
                completePlannedSet(index, load.textValue(), reps.textValue())
            }
        }
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(value: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(value: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(value: Editable?) {
                if (done) {
                    syncCompletedPlannedSetValues(index, load.textValue(), reps.textValue())
                } else {
                    savePendingSetValues(index, load.textValue(), reps.textValue())
                }
            }
        }
        load.addTextChangedListener(watcher)
        reps.addTextChangedListener(watcher)

        return Mo2SwipeToDeleteLayout(
            this,
            row,
            first = index == 0,
            last = index == count - 1,
            canDelete = count > 1,
            onBlocked = { Toast.makeText(this, "Mantenha pelo menos uma série.", Toast.LENGTH_SHORT).show() },
            onDelete = { deletePlannedSet(index) },
        ).apply { layoutParams = matchWrap().apply { topMargin = if (index == 0) 0 else dp(3) } }
    }

    /** Campo de serie: numero grande e unidade sempre visivel. */
    private fun plannedSetField(row: LinearLayout, value: String, unit: String, description: String): EditText {
        val box = LinearLayout(this)
        box.gravity = Gravity.CENTER
        box.background = rounded(bg, dp(14))
        val field = EditText(this)
        field.setText(value)
        field.setSingleLine(true)
        field.background = null
        field.setPadding(0, 0, 0, 0)
        field.minWidth = dp(28)
        field.gravity = Gravity.CENTER
        field.setTextColor(white)
        field.textSize = accessibleTextSize(20f)
        field.typeface = Mo2Fonts.Medium
        field.contentDescription = description
        field.setSelectAllOnFocus(true)
        field.setOnFocusChangeListener { _, focused ->
            box.background = rounded(bg, dp(14), if (focused) green else null)
        }
        box.addView(field, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT))
        box.addView(label(unit, muted, 14f, false).apply {
            setPadding(dp(Mo2Spacing.Xs), 0, 0, 0)
            maxLines = 1
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        })
        box.setOnClickListener {
            field.requestFocus()
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(field, 0)
        }
        row.addView(box, LinearLayout.LayoutParams(0, dp(56), 1f).apply { marginEnd = dp(Mo2Spacing.Sm) })
        return field
    }

    private fun plannedSetRowBackground(index: Int, count: Int, done: Boolean): GradientDrawable =
        Mo2Drawables.segment(this, if (done) Mo2Colors.PrimarySoft else surface2, index == 0, index == count - 1)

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
        val level = todayLoadLevel()
        for (index in 0 until count) {
            defaults.put(newPlannedSet(load, reps).also { applyLoadLevel(exercise, it, level) })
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
        val logId = saveSet(currentExercise().name, repsValue, loadValue, "", "", Mo2LoadProgression.ChecklistNote, false, false)
        item
            .put("load", loadValue)
            .put("reps", repsValue)
            .put("done", true)
            .put("log_id", logId)
        sets.put(index, item)
        savePlannedSets(sets)

        if (countDonePlannedSets(sets) >= sets.length()) {
            renderWorkoutInPlace()
            showExerciseEffortSheet { moveAfterExerciseCompleted() }
        } else {
            Toast.makeText(this, "Série concluída. Descanso iniciado.", Toast.LENGTH_SHORT).show()
            renderWorkoutInPlace()
        }
    }

    /** Um toque por exercicio: quantas repeticoes ainda sairiam. Fechar sem responder nao grava esforco nenhum. */
    private fun showExerciseEffortSheet(after: () -> Unit) {
        val exercise = currentExercise()
        val logIds = plannedSetLogIds()
        val current = reserveRepsFor(logIds)
        val sheet = sheet(Mo2ActionIcon.Dumbbell, "Quantas ainda dava?", exercise.name)
        val row = LinearLayout(this)
        for (reserve in 0..Mo2LoadProgression.MaxReserveReps) {
            val text = if (reserve == Mo2LoadProgression.MaxReserveReps) "$reserve+" else reserve.toString()
            val active = reserve == current
            val chip = label(text, if (active) Mo2Colors.OnPrimarySoft else white, 22f, true)
            chip.gravity = Gravity.CENTER
            chip.isFocusable = true
            chip.isSelected = active
            chip.contentDescription = when (reserve) {
                0 -> "Nenhuma repetição a mais"
                1 -> "Mais 1 repetição"
                Mo2LoadProgression.MaxReserveReps -> "Mais $reserve repetições ou além"
                else -> "Mais $reserve repetições"
            } + if (active) ", selecionado" else ""
            chip.background = Mo2Drawables.connected(
                this, if (active) Mo2Colors.PrimarySoft else surface2, reserve == 0, reserve == Mo2LoadProgression.MaxReserveReps, active,
            )
            chip.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, 12)
            chip.setOnClickListener {
                saveExerciseEffort(logIds, reserve)
                sheet.dismiss()
            }
            row.addView(chip, LinearLayout.LayoutParams(0, dp(64), 1f).apply { marginStart = if (reserve == 0) 0 else dp(3) })
        }
        sheet.add(row)
        val ends = LinearLayout(this)
        ends.addView(label("Nenhuma", muted, 14f, false), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        ends.addView(label("Sobrou bastante", muted, 14f, false))
        sheet.add(ends, Mo2Spacing.Xs)
        sheet.add(label("Repetições que ainda sairiam na última série. Ajusta a próxima carga.", muted, 14f, false), Mo2Spacing.Md)
        sheet.dialog.setOnDismissListener { if (!isFinishing && !isDestroyed) after() }
        sheet.show()
    }

    private fun plannedSetLogIds(): Set<String> {
        val sets = plannedSetsForCurrentExercise()
        return (0 until sets.length()).map { sets.getJSONObject(it).optString("log_id") }.filter(String::isNotBlank).toSet()
    }

    private fun reserveRepsFor(logIds: Set<String>): Int? {
        val logs = allLogs()
        return (0 until logs.length()).map(logs::getJSONObject)
            .lastOrNull { it.optString("id") in logIds && it.optBoolean("effort_informed", false) }
            ?.optInt("rir", -1)?.takeIf { it >= 0 }
    }

    private fun saveExerciseEffort(logIds: Set<String>, reserveReps: Int) {
        val logs = allLogs()
        for (index in 0 until logs.length()) {
            val item = logs.getJSONObject(index)
            if (item.optString("id") !in logIds) continue
            item.put("rir", reserveReps)
                .put("rpe", Mo2LoadProgression.rpeForReserve(reserveReps))
                .put("effort_informed", true)
        }
        prefs.edit().putString("set_logs", logs.toString()).apply()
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
        Toast.makeText(this, "Série desmarcada e removida do histórico.", Toast.LENGTH_SHORT).show()
        renderWorkoutInPlace()
    }

    /** Guarda o que foi digitado numa serie ainda aberta, para nao sumir quando outra serie e concluida. */
    private fun savePendingSetValues(index: Int, loadRaw: String, repsRaw: String) {
        val sets = plannedSetsForCurrentExercise()
        if (index !in 0 until sets.length()) return
        val item = sets.getJSONObject(index)
        if (item.optBoolean("done", false)) return
        val load = loadRaw.trim().ifBlank { "0" }
        val reps = repsRaw.trim().ifBlank { item.optString("reps") }
        if (item.optString("load") == load && item.optString("reps") == reps) return
        item.put("load", load).put("reps", reps)
        sets.put(index, item)
        savePlannedSets(sets)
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
            Toast.makeText(this, "Mantenha pelo menos uma série.", Toast.LENGTH_SHORT).show()
            renderWorkoutInPlace()
            return
        }
        val setKey = plannedSetKey()
        val removed = sets.getJSONObject(index)
        val logId = removed.optString("log_id")
        val logs = allLogs()
        val logIndex = (0 until logs.length()).firstOrNull { logId.isNotBlank() && logs.getJSONObject(it).optString("id") == logId }
        val removedLog = logIndex?.let(logs::getJSONObject)
        sets.remove(index)
        savePlannedSets(sets)
        if (logId.isNotBlank()) removeSetLogById(logId)
        renderWorkoutInPlace()
        showUndoBar("Série ${index + 1} excluída") {
            // Devolve a serie e o registro as posicoes originais, sem tocar no restante.
            val editor = prefs.edit().putString(setKey, insertJson(safeArray(setKey), index, removed).toString())
            if (removedLog != null) editor.putString("set_logs", insertJson(allLogs(), logIndex, removedLog).toString())
            editor.apply()
            renderWorkoutInPlace()
        }
    }

    private fun insertJson(source: JSONArray, index: Int, item: JSONObject): JSONArray {
        val items = (0 until source.length()).map(source::get).toMutableList<Any>()
        items.add(index.coerceIn(0, items.size), item)
        return JSONArray(items)
    }

    /** Aviso com desfazer. Some sozinho ou quando a tela muda. */
    private fun showUndoBar(message: String, onUndo: () -> Unit) {
        val content = findViewById<ViewGroup>(android.R.id.content) ?: return
        val bar = LinearLayout(this)
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setPadding(dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xs), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Xs))
        bar.background = rounded(white, dp(Mo2Radius.Md))
        bar.elevation = dp(6).toFloat()
        bar.addView(label(message, bg, 14f, false), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val inverse = if (Mo2Colors.palette.isDark) Mo2Palettes.Light.primary else Mo2Palettes.Dark.primary
        val undo = label("Desfazer", inverse, 16f, true)
        undo.gravity = Gravity.CENTER
        undo.setPadding(dp(Mo2Spacing.Lg), 0, dp(Mo2Spacing.Lg), 0)
        undo.isFocusable = true
        undo.setOnClickListener {
            content.removeView(bar)
            onUndo()
        }
        bar.addView(undo, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(48)))
        content.addView(bar, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM,
        ).apply { setMargins(dp(Mo2Spacing.Lg), 0, dp(Mo2Spacing.Lg), dp(124)) })
        bar.announceForAccessibility("$message. Desfazer disponível.")
        bar.postDelayed({ content.removeView(bar) }, 7000L)
    }

    private fun requestFinishStrengthWorkout() {
        val exercises = currentPlan().exercises
        val pending = exercises.indices.filterNot(::isExerciseCompleted).map { exercises[it].name }
        if (pending.isEmpty()) {
            finishStrengthWorkout()
            return
        }
        val done = exercises.size - pending.size
        val sheet = sheet(Mo2ActionIcon.Dumbbell, "Concluir agora?", "O que você registrou fica salvo")
        val row = LinearLayout(this)
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg))
        row.background = rounded(surface2, dp(28))
        val ring = FrameLayout(this)
        ring.addView(Mo2ProgressRingView(this, green, Mo2Colors.PrimarySoft, 8, wavy = true).apply { fraction = done / exercises.size.toFloat() },
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        ring.addView(label("$done/${exercises.size}", white, 22f, true).apply { gravity = Gravity.CENTER },
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        row.addView(ring, LinearLayout.LayoutParams(dp(92), dp(92)))
        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        texts.addView(label(if (pending.size == 1) "Falta 1 exercício" else "Faltam ${pending.size} exercícios", white, 19f, true))
        pending.take(2).forEach { name ->
            texts.addView(label(name, muted, 14f, false).apply {
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
        }
        if (pending.size > 2) texts.addView(label("e mais ${pending.size - 2}", muted, 14f, false))
        row.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(Mo2Spacing.Lg) })
        sheet.add(row)
        sheet.actions(
            primaryAction("Concluir treino") {
                sheet.dismiss()
                finishStrengthWorkout()
            },
            tonalAction("Continuar") { sheet.dismiss() },
        )
        sheet.show()
    }

    private fun confirmAction(
        title: String,
        message: String,
        confirm: String,
        destructive: Boolean = true,
        cancel: String = "Cancelar",
        onConfirm: () -> Unit,
    ) {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(Mo2Spacing.Xxl), dp(Mo2Spacing.Xxl), dp(Mo2Spacing.Xxl), dp(Mo2Spacing.Xl))
        box.addView(label(title, white, 24f, true))
        box.addView(label(message, muted, 14f, false), matchWrap(top = Mo2Spacing.Md, bottom = Mo2Spacing.Xl))
        val dialog = AlertDialog.Builder(this).setView(ScrollView(this).apply { addView(box) }).create()
        val accept = if (destructive) actionButton(confirm, surface2, danger) else actionButton(confirm, green, onGreen)
        accept.setOnClickListener {
            dialog.dismiss()
            onConfirm()
        }
        box.addView(accept, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)))
        val dismiss = actionButton(cancel, surface2, white)
        dismiss.setOnClickListener { dialog.dismiss() }
        box.addView(dismiss, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { topMargin = dp(Mo2Spacing.Sm) })
        dialog.show()
        dialog.window?.setBackgroundDrawable(InsetDrawable(rounded(surface, dp(Mo2Radius.Modal)), dp(Mo2Spacing.Lg)))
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
        val plan = plans[selectedPlanIndex.coerceIn(plans.indices)]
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
        Toast.makeText(this, "Ordem dos exercícios atualizada.", Toast.LENGTH_SHORT).show()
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
        Toast.makeText(this, "Treino reaberto com as séries já registradas.", Toast.LENGTH_SHORT).show()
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
                val exercise = item.optString("exercise", "Exercício")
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
        Toast.makeText(this, "Exercício concluído. Primeiro pendente aberto.", Toast.LENGTH_SHORT).show()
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
                return "próxima " + (index + 1) + ": " + load + " kg x " + reps
            }
        }
        return "todas as séries deste exercício foram feitas"
    }

    private fun nextExerciseName(): String {
        val plan = currentPlan()
        val nextIncomplete = firstIncompleteExerciseIndex(excludeCurrent = true)
        return nextIncomplete?.let { index -> plan.exercises[index].name } ?: "concluir treino"
    }

    private fun strengthAdjustmentFor(exercise: ExercisePlan): StrengthAdjustment {
        val recent = recentSetsForExercise(exercise.name, 8)
        val targetSets = defaultSetCountFor(exercise.target)
        val plannedSets = plannedSetsForCurrentExercise()
        val completedSets = countDonePlannedSets(plannedSets)
        val level = todayLoadLevel()
        if (level != Mo2LoadLevel.Normal && recent.isNotEmpty()) {
            val base = Mo2ProgressEngine.finiteOrZero(recent.first().optDouble("load"))
            return StrengthAdjustment(
                nextLoad = reducedLoad(exercise, base, level),
                suggestedSetCount = targetSets.coerceAtLeast(completedSets),
                loadReason = if (level == Mo2LoadLevel.Tired) "Hoje não é dia de subir. Repita a carga e pare com folga."
                    else "Carga mais leve de propósito. Pare cada série com pelo menos 4 repetições de sobra.",
                volumeReason = "As séries de hoje não mudam a sugestão dos próximos treinos.",
            )
        }
        if (recent.isEmpty()) {
            val baseLoad = lastLoadFor(exercise.name).replace(',', '.').toDoubleOrNull() ?: 0.0
            return constrainAdjustmentToAvailableWeights(exercise, StrengthAdjustment(
                nextLoad = baseLoad,
                suggestedSetCount = targetSets.coerceAtLeast(completedSets),
                loadReason = if (baseLoad <= 0.0) "Sem histórico para este exercício. Use a primeira série para registrar uma carga real." else "Use a última carga conhecida como ponto de partida.",
                volumeReason = "Comece pelo volume planejado e deixe o app ajustar depois dos registros.",
            ))
        }

        val lastDay = recent.first().optString("day")
        val repBounds = targetRepBounds(exercise.target)
        val decision = Mo2LoadProgression.decide(
            sets = recent.filter { it.optString("day") == lastDay }
                .map { Mo2LoadSet(Mo2ProgressEngine.finiteOrZero(it.optDouble("load")), it.optInt("reps"), reportedRpe(it)) },
            lowReps = repBounds.first,
            highReps = repBounds.second,
            available = customAvailableWeightsFor(exercise)?.takeIf { it.isNotEmpty() },
            step = ::smartLoadStep,
        )
        val avgRpe = decision.averageRpe
        val nextLoad = decision.nextLoad
        val loadReason = when (decision.move) {
            Mo2LoadMove.NoLoad -> "A última série não tem carga registrada. Preencha a carga real antes de progredir."
            Mo2LoadMove.NoEffort -> "Repita a carga e, ao terminar, diga quantas repetições sobraram. É isso que libera a progressão."
            Mo2LoadMove.Up -> "Você cumpriu as repetições com folga. Hora de subir de " + formatLoad(decision.currentLoad) + " para " + formatLoad(nextLoad) + "."
            Mo2LoadMove.TopWeight -> "Você já domina o maior peso cadastrado. Cadastre um peso maior ou faça mais repetições."
            Mo2LoadMove.Hold -> "Carga certa. Repita até fechar todas as séries com " + repBounds.second + " repetições e 2 de folga."
            Mo2LoadMove.HoldHard -> "Ficou mais pesado que o planejado. Mantenha a carga até sobrarem 2 repetições."
            Mo2LoadMove.Down -> "Faltaram repetições ou não sobrou nenhuma. Reduza um passo e preserve a técnica."
        }

        val rawSuggestedSets = when {
            avgRpe != null && avgRpe <= 7.0 && completedSets >= targetSets -> targetSets + 1
            avgRpe != null && avgRpe >= 9.0 -> targetSets - 1
            else -> targetSets
        }
        val suggestedSets = rawSuggestedSets.coerceIn(1, 8).coerceAtLeast(completedSets)
        val volumeReason = when {
            suggestedSets > targetSets -> "Você já fechou o planejado com folga. Uma série extra leve é opcional."
            suggestedSets < targetSets -> "Volume reduzido para hoje por sinal de fadiga recente."
            completedSets < targetSets -> "Faltam " + (targetSets - completedSets).coerceAtLeast(0) + " séries para o volume base."
            else -> "Volume do exercício está dentro do planejado."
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
            Toast.makeText(this, "Adicione ao menos um peso disponível para este exercício.", Toast.LENGTH_SHORT).show()
            return
        }
        val adjustment = strengthAdjustmentFor(exercise)
        if (adjustment.nextLoad <= 0.0) {
            Toast.makeText(this, "Preencha uma carga real antes de aplicar a sugestão.", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, "Todas as séries já foram concluídas.", Toast.LENGTH_SHORT).show()
            return
        }
        savePlannedSets(sets)
        Toast.makeText(this, "Carga sugerida aplicada nas séries pendentes.", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, "Volume já está no ponto sugerido.", Toast.LENGTH_SHORT).show()
            return
        }
        savePlannedSets(sets)
        Toast.makeText(this, "Séries ajustadas pelo coach.", Toast.LENGTH_SHORT).show()
        render()
    }

    /** Esforco que a pessoa informou, sem o valor fixo que versoes antigas gravavam. */
    private fun reportedRpe(item: JSONObject): Double? = Mo2LoadProgression.reportedRpe(
        notes = item.optString("notes"),
        reserveReps = item.optInt("rir", -1).takeIf { it >= 0 },
        rpe = item.optDouble("rpe", Double.NaN).takeIf { it.isFinite() },
        informed = item.optBoolean("effort_informed", false),
    )

    /** Series mais novas primeiro. Dias de treino reduzido so contam quando nao ha nenhum treino normal. */
    private fun recentSetsForExercise(exercise: String, limit: Int): List<JSONObject> {
        val logs = allLogs()
        val all = (logs.length() - 1 downTo 0).asSequence()
            .map(logs::getJSONObject)
            .filter { it.optString("exercise") == exercise }
        return all.filterNot { it.optBoolean("reduced_day", false) }.take(limit).toList()
            .ifEmpty { all.take(limit).toList() }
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
            val reason = if (custom.isEmpty()) adjustment.loadReason + " Adicione pelo menos um peso disponível." else adjustment.loadReason
            return adjustment.copy(loadReason = reason)
        }
        val constrained = Mo2ProgressEngine.nearestAvailableWeight(adjustment.nextLoad, custom)
        if (kotlin.math.abs(constrained - adjustment.nextLoad) < 0.001) return adjustment
        return adjustment.copy(
            nextLoad = constrained,
            loadReason = adjustment.loadReason + " Ajustada para " + formatLoad(constrained) + ", disponível neste exercício.",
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
                    Toast.makeText(this, "Não foi possível preparar as alternativas.", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, "Equipamento variável; use a troca manual.", Toast.LENGTH_SHORT).show()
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
        content.addView(label("Equipamento indisponível", danger, 13f, true))
        content.addView(label(exercise.equipment.ifBlank { "Equipamento variável" }, white, 22f, true))
        content.addView(label("Marcar aqui tira esse equipamento das sugestões automáticas. Os exercícios continuam disponíveis manualmente no catálogo.", muted, 14f, false))

        lateinit var dialog: AlertDialog
        val occupied = actionButton("Equipamento ocupado hoje", surface2, amber)
        occupied.setOnClickListener {
            markEquipmentUnavailable(exercise.equipment, "ocupado")
            dialog.dismiss()
            Toast.makeText(this, "Equipamento oculto das sugestões automáticas.", Toast.LENGTH_SHORT).show()
            swapCurrentExerciseForRecommended()
        }
        content.addView(buttonParams(occupied))

        val missing = actionButton("Não existe nesta academia", surface2, danger)
        missing.setOnClickListener {
            markEquipmentUnavailable(exercise.equipment, "inexistente")
            dialog.dismiss()
            Toast.makeText(this, "Equipamento removido das sugestões automáticas.", Toast.LENGTH_SHORT).show()
            swapCurrentExerciseForRecommended()
        }
        content.addView(buttonParams(missing))

        if (isEquipmentUnavailable(exercise.equipment)) {
            val restore = actionButton("Liberar equipamento", surface2, green)
            restore.setOnClickListener {
                clearUnavailableEquipment(exercise.equipment)
                dialog.dismiss()
                Toast.makeText(this, "Equipamento liberado nas sugestões.", Toast.LENGTH_SHORT).show()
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
        headerText.addView(label("Trocar exercício", white, 21f, true))
        headerText.addView(label("Escolha uma alternativa compatível.", muted, 14f, false))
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
        currentSummary.addView(exerciseThumbnail(current), exerciseThumbnailParams())
        val currentText = LinearLayout(this)
        currentText.orientation = LinearLayout.VERTICAL
        currentText.setPadding(dp(Mo2Spacing.Md), 0, 0, 0)
        currentText.addView(label("Exercício atual", muted, 14f, true))
        val currentName = label(currentExercise().name, white, 16f, true)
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
            Pair("occupied", "Equipamento ocupado"),
            Pair("missing", "Não tenho"),
            Pair("same_muscle", "Mesmo músculo"),
            Pair("same_level", "Nível similar"),
        )

        content.addView(label("Motivo da troca", muted, 14f, true).also { view ->
            view.setPadding(0, dp(Mo2Spacing.Lg), 0, 0)
        })
        val reasonScroll = HorizontalScrollView(this)
        reasonScroll.isHorizontalScrollBarEnabled = false
        val reasonRow = LinearLayout(this)
        reasonRow.orientation = LinearLayout.HORIZONTAL
        val reasonViews = mutableMapOf<String, TextView>()
        reasons.forEach { item ->
            val chip = label(item.second, muted, 14f, true)
            chip.setPadding(dp(Mo2Spacing.Lg), 0, dp(Mo2Spacing.Lg), 0)
            chip.gravity = Gravity.CENTER
            chip.maxLines = 1
            chip.isClickable = true
            chip.isFocusable = true
            reasonViews[item.first] = chip
            val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(48))
            params.setMargins(0, dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), 0)
            reasonRow.addView(chip, params)
        }
        reasonScroll.addView(reasonRow)
        content.addView(reasonScroll)

        val hideEquipment = CheckBox(this)
        hideEquipment.text = "Hoje, não sugerir o mesmo equipamento"
        hideEquipment.setTextColor(muted)
        hideEquipment.textSize = accessibleTextSize(14f)
        hideEquipment.minHeight = dp(48)
        hideEquipment.isChecked = isEquipmentUnavailable(current.equipment)
        hideEquipment.buttonTintList = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(green, muted),
        )
        content.addView(hideEquipment)

        content.addView(label("Alternativas recomendadas", muted, 14f, true).also { view ->
            view.setPadding(0, dp(Mo2Spacing.Md), 0, 0)
        })
        val optionsContainer = LinearLayout(this)
        optionsContainer.orientation = LinearLayout.VERTICAL
        content.addView(optionsContainer)

        // As linhas sao refeitas a cada toque; reaproveitar a miniatura evita que a animacao pisque.
        val thumbnails = mutableMapOf<String, Mo2ExerciseThumbnailView>()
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
                )
                item.isClickable = true
                item.isFocusable = true
                item.setOnClickListener {
                    selectedOption = option
                    renderOptions()
                }

                val thumbnailFrame = FrameLayout(this)
                val thumbnail = thumbnails.getOrPut(option.id) { exerciseThumbnail(option) }
                (thumbnail.parent as? ViewGroup)?.removeView(thumbnail)
                thumbnailFrame.addView(thumbnail, FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                ))
                if (selected) {
                    val check = FrameLayout(this)
                    check.background = rounded(green, dp(Mo2Radius.Pill))
                    check.addView(
                        Mo2ActionIconView(this, Mo2ActionIcon.Check, onGreen),
                        FrameLayout.LayoutParams(dp(14), dp(14), Gravity.CENTER),
                    )
                    thumbnailFrame.addView(check, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.TOP or Gravity.START).apply {
                        setMargins(dp(Mo2Spacing.Xs), dp(Mo2Spacing.Xs), 0, 0)
                    })
                }
                item.addView(thumbnailFrame, exerciseThumbnailParams())
                val text = LinearLayout(this)
                text.orientation = LinearLayout.VERTICAL
                text.setPadding(dp(Mo2Spacing.Md), 0, dp(Mo2Spacing.Sm), 0)
                val name = label(option.name, white, 16f, true)
                text.addView(name)
                val compatibility = Mo2ExerciseAlternativeEngine.compatibilityLabel(
                    current.toAlternativeProfile(),
                    option.toAlternativeProfile(),
                )
                val meta = label(
                    compatibility + " · " + Mo2ExerciseCatalogUiRules.equipmentLabel(option.name, option.equipment),
                    if (selected) Mo2Colors.OnPrimarySoft else muted,
                    14f,
                    false,
                )
                meta.maxLines = 2
                meta.ellipsize = TextUtils.TruncateAt.END
                text.addView(meta)
                item.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

                val prefer = workoutIconButton(
                    if (option.id == preferredId) Mo2ActionIcon.StarFilled else Mo2ActionIcon.Star,
                    if (option.id == preferredId) amber else muted,
                    android.graphics.Color.TRANSPARENT,
                    if (option.id == preferredId) "Alternativa preferida" else "Definir como preferida",
                )
                prefer.setOnClickListener {
                    setPreferredAlternative(current, option, renderAfterSave = false)
                    preferredId = option.id
                    selectedOption = option
                    renderOptions()
                }
                item.addView(prefer, LinearLayout.LayoutParams(dp(48), dp(48)))
                item.isSelected = selected
                item.contentDescription = option.name + ", " + compatibility + if (selected) ", selecionado" else ""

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

        val apply = actionButton("Trocar exercício", green, onGreen)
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
        dialog.setOnShowListener { animatedView.startAnimation(smoothPopupAnimation()) }
        dialog.show()
        dialog.window?.let { window ->
            window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
            window.decorView.setPadding(dp(Mo2Spacing.Sm), 0, dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm))
            val windowAttributes = window.attributes
            windowAttributes.gravity = Gravity.BOTTOM
            window.attributes = windowAttributes
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            // O painel pode ser menor que a janela: encosta o conteudo na base da tela.
            (dialog.findViewById<ViewGroup>(android.R.id.content)?.getChildAt(0))?.let { panel ->
                (panel.layoutParams as? FrameLayout.LayoutParams)?.let { params ->
                    params.gravity = Gravity.BOTTOM
                    panel.layoutParams = params
                }
            }
            window.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                (resources.displayMetrics.heightPixels * heightFraction.coerceIn(0.55f, 0.94f)).roundToInt(),
            )
        }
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
            Toast.makeText(this, "Esse exercício já está planejado para este dia.", Toast.LENGTH_SHORT).show()
            return
        }
        val planIndex = selectedPlanIndex.coerceIn(plans.indices)
        val plan = plans[planIndex]
        val exercises = plan.exercises.toMutableList()
        val persistedIndex = persistedExerciseIndex(currentPlan(), selectedExerciseIndex)
        val current = exercises[persistedIndex]
        exercises[persistedIndex] = current.copy(
            name = recommended.name,
            notes = "Substituído por recomendado para " + recommended.muscle + ". " + current.notes,
            catalogExerciseId = recommended.id,
        )
        replacePlanExercises(planIndex, exercises)
        prefs.edit().remove(plannedSetKey()).apply()
        catalogMatchCache[normalized(recommended.name)] = recommended
        Toast.makeText(this, "Exercício trocado por " + recommended.name + ".", Toast.LENGTH_SHORT).show()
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
                val rpe = reportedRpe(item)
                if (rpe != null) {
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
            "Nenhuma série registrada hoje."
        } else {
            exerciseCounts.entries.joinToString("\n") { entry -> "- " + entry.key + ": " + entry.value + " séries" }
        }
        val message = listOf(
            "Treino: " + currentPlan().title,
            "Séries: " + exerciseCounts.values.sum(),
            "Exercícios feitos: " + exerciseCounts.size,
            "Volume: " + totalVolume.roundToInt() + " kg",
            "RPE médio: " + avgRpe,
            "Melhor carga: " + if (bestLoad <= 0.0) "-" else bestExercise + " " + formatLoad(bestLoad),
            "",
            "Exercícios:",
            exerciseLines,
            "Parciais: " + if (partialExercises.isEmpty()) "Nenhum." else partialExercises.joinToString(", "),
            "Pulados: " + if (skippedExercises.isEmpty()) "Nenhum." else skippedExercises.joinToString(", "),
            "",
            "Corrida hoje:",
            if (runLines.isEmpty()) "Nenhuma corrida registrada hoje." else runLines.joinToString("\n"),
            "",
            "Próximo ajuste:",
            smartCoachLines().joinToString("\n"),
        ).joinToString("\n")

        val sheet = sheet(Mo2ActionIcon.Check, "Treino concluído", currentPlan().title)
        val hero = heroBox()
        val onSoft = Mo2Colors.OnPrimarySoft
        hero.addView(label("Volume levantado", onSoft, 14f, true))
        hero.addView(label(formatThousands(totalVolume.roundToInt()) + " kg", onSoft, 44f, true).apply { includeFontPadding = false })
        hero.addView(statTiles(listOf(
            exerciseCounts.values.sum().toString() to "séries",
            exerciseCounts.size.toString() + " de " + currentPlan().exercises.size to "exercícios",
            formatDuration(completion.optLong("duration_seconds", 0L)) to "duração",
        )), matchWrap(top = Mo2Spacing.Lg))
        sheet.add(hero)

        val rows = mutableListOf<View>()
        if (bestLoad > 0.0) rows += lineRow("Maior carga", bestExercise, iconCircle(Mo2ActionIcon.StarFilled, Mo2Tone.Primary), lineValue(formatLoad(bestLoad)))
        runLines.forEach { line -> rows += lineRow("Corrida hoje", line, iconCircle(Mo2ActionIcon.Target, Mo2Tone.Running)) }
        if (rows.isNotEmpty()) sheet.add(lineGroup(rows))

        val names = (exerciseCounts.keys + partialExercises + skippedExercises).distinct()
        if (names.isNotEmpty()) {
            sheet.section("Exercícios")
            sheet.add(lineGroup(names.map { name ->
                val sets = exerciseCounts[name] ?: 0
                val (icon, tone, state) = when (name) {
                    in skippedExercises -> Triple(Mo2ActionIcon.Skip, Mo2Tone.Warning, "Pulado")
                    in partialExercises -> Triple(Mo2ActionIcon.Pause, Mo2Tone.Warning, "Incompleto")
                    else -> Triple(Mo2ActionIcon.Check, Mo2Tone.Primary, "")
                }
                lineRow(name, state, iconCircle(icon, tone, 36), lineValue(if (sets == 0) "–" else if (sets == 1) "1 série" else "$sets séries", muted))
            }), Mo2Spacing.Sm)
        }
        sheet.actions(
            primaryAction("Pronto") { sheet.dismiss() },
            tonalAction("Copiar") { copyTextToClipboard("Resumo Mo2 LOG", message, "Resumo copiado.") },
        )
        sheet.show()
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
        if (todayLoadLevel() != Mo2LoadLevel.Normal) log.put("reduced_day", true)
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
        Toast.makeText(this, if (autoAdvance) "Série salva. Descanso iniciado." else "Série salva no celular.", Toast.LENGTH_SHORT).show()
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
                Toast.makeText(this, "Última série atualizada.", Toast.LENGTH_SHORT).show()
                render()
                return
            }
        }
        Toast.makeText(this, "Série não encontrada para edição.", Toast.LENGTH_SHORT).show()
    }

    private fun undoLastSet() {
        val logs = allLogs()
        if (logs.length() == 0) {
            Toast.makeText(this, "Nenhuma série para desfazer.", Toast.LENGTH_SHORT).show()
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
        Toast.makeText(this, "Última série desfeita.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun startRunningWorkout(workout: RunningWorkout) {
        val askNotification = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
            !prefs.getBoolean("health_local_notification_asked", false)
        if (!askNotification) return beginRunningWorkout(workout)
        // Pergunta uma vez, antes da contagem; a corrida comeca com qualquer resposta.
        prefs.edit()
            .putBoolean("health_local_notification_asked", true)
            .putString("running_active_waiting_id", workout.id)
            .apply()
        requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), NOTIFICATION_REQUEST_CODE)
    }

    private fun todayOrPlannedRun(id: String): RunningWorkout? = runningWorkoutById(id)?.let(::dayRun)

    private fun beginRunningWorkout(workout: RunningWorkout) {
        val firstStage = workout.stages.firstOrNull() ?: return
        val countdownEndAt = System.currentTimeMillis() + 5000L
        selectedRunId = workout.id
        prefs.edit()
            .putString("selected_run_id", workout.id)
            .putString("running_active_id", workout.id)
            .putString("running_active_readiness", if (scheduledDayFor(workout) == dayKey()) runReadiness() else "")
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
                speakRunCue("Etapa concluída. Agora: " + speakableStageCue(workout.stages[stageIndex]) + ".", flush = true)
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
        speakRunCue("Próxima etapa: " + speakableStageCue(workout.stages[nextStage]) + ".", flush = true)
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
        confirmAction(
            title = "Encerrar antes do fim?",
            message = formatKm(distance) + " percorridos, etapa " + (stageIndex + 1) + " de " + workout.stages.size +
                ". O progresso atual será salvo no histórico.",
            confirm = "Encerrar e salvar",
            cancel = "Continuar treino",
        ) { finishActiveRunningWorkout(workout) }
    }

    private fun showCancelRunningWorkoutDialog() {
        val workout = activeRunningWorkout() ?: return
        confirmAction(
            title = "Cancelar corrida?",
            message = workout.title + " será encerrada sem criar um registro no histórico.",
            confirm = "Cancelar corrida",
            cancel = "Continuar treino",
        ) {
            clearActiveRun()
            Toast.makeText(this, "Corrida cancelada.", Toast.LENGTH_SHORT).show()
            render()
        }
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
            Toast.makeText(this, "Este treino já está concluído neste ciclo.", Toast.LENGTH_SHORT).show()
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
            .put("notes", if (manual) "Marcado como concluído sem iniciar pelo app." else "Treino guiado pelo app.")
        putPlannedRun(log, workout)
        val startedAt = prefs.getLong("running_active_started_at_ms", 0L)
        if (!manual && startedAt > 0L) log.put("started_at_ms", startedAt).put("ended_at_ms", System.currentTimeMillis())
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
        Toast.makeText(this, if (manual) "Treino marcado como concluído." else "Corrida salva.", Toast.LENGTH_SHORT).show()
        if (rerender) render()
        return log
    }

    private fun putPlannedRun(log: JSONObject, workout: RunningWorkout) {
        log.put("run_workout_id", workout.id)
            .put("cycle_id", workout.cycleId)
            .put("plan_week", workout.week)
            .put("scheduled_day", scheduledDayFor(workout))
            .put("workout_title", workout.dayName + " - " + workout.title)
            .put("is_race", workout.isRace)
            .put("race_day", if (workout.isRace) scheduledDayFor(workout) else "")
            .put("target_distance_km", totalRunDistance(workout))
    }

    private fun showRunningWorkoutSummary(log: JSONObject) {
        val imported = isImportedRun(log)
        val workout = runningWorkoutById(log.optString("run_workout_id"))
        val seconds = log.optLong("duration_seconds", workout?.let { estimatedWorkoutSeconds(it) } ?: 0L)
        val paceSeconds = historyRunPaceSeconds(log)
        val completedStages = log.optInt("completed_stages", workout?.stages?.size ?: 0)
        val totalStages = log.optInt("total_stages", workout?.stages?.size ?: completedStages)

        val sheet = sheet(Mo2ActionIcon.Check, if (imported) "Corrida importada" else "Corrida salva",
            (if (imported) historyDateTime(log.optString("day"), log.optString("time")) + " · " else "") + runLogTitle(log), Mo2Tone.Running)
        val onSoft = Mo2Colors.OnRunningSoft
        val hero = heroBox(Mo2Colors.RunningSoft)
        hero.addView(label("Distância", onSoft, 14f, true))
        hero.addView(label(formatKm(log.optDouble("distance", 0.0)), onSoft, 44f, true).apply { includeFontPadding = false })
        hero.addView(statTiles(listOf(
            formatDuration(seconds) to "duração",
            (if (paceSeconds > 0L) formatPaceSeconds(paceSeconds).removeSuffix("/km") else "–") to "min/km",
            if (imported) importedRunOrigin(log) to "origem" else "$completedStages de $totalStages" to "etapas",
        )), matchWrap(top = Mo2Spacing.Lg))
        sheet.add(hero)
        if (imported) sheet.add(lineGroup(listOf(lineRow(
            if (log.optString("run_workout_id").isBlank()) "Corrida livre" else "Conta como o treino do plano",
            if (log.optString("run_workout_id").isBlank()) "Toque para ligar a um treino do plano" else runLogTitle(log) + ". Toque para trocar",
            iconCircle(Mo2ActionIcon.Swap, Mo2Tone.Running), Mo2Components.chevron(this),
        ) {
            sheet.dismiss()
            showRunLinkSheet(log)
        })), Mo2Spacing.Sm)
        val effort = Mo2EffortPicker(this, ::label, log.optInt("rpe", -1).takeIf { it in 1..10 }?.toString().orEmpty(), Mo2Tone.Running)
        sheet.add(effort)
        val notes = noteField("Como foi a corrida?", log.optString("feedback_notes", ""))
        sheet.add(notes, Mo2Spacing.Sm)
        fun save(after: () -> Unit) {
            if (updateRunFeedback(log.optString("id"), effort.value, notes.textValue())) {
                sheet.dismiss()
                after()
            }
        }
        sheet.actions(primaryAction("Salvar") { save { render() } }, tonalAction("Histórico") { save { switchTab("history") } })
        sheet.show()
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
        Toast.makeText(this, "Corrida não encontrada no histórico.", Toast.LENGTH_SHORT).show()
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
            .remove("running_active_readiness")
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
        if (id.isBlank()) return null
        // O ajuste vale ate o fim da corrida, mesmo que o dia vire.
        return runningWorkoutById(id)?.let { Mo2TrainingLoad.run(it, prefs.getString("running_active_readiness", "").orEmpty()) }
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
                "Em 30 segundos, você termina " + workout.stages[stageIndex].title + ". Depois: " +
                    speakableStageCue(workout.stages[stageIndex + 1]) + "."
            } else {
                "Em 30 segundos, você termina a última etapa e conclui o treino."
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
            Toast.makeText(this, "Ative a voz para repetir a instrução.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!voiceCoachReady) {
            Toast.makeText(this, "A voz do Android ainda não está pronta.", Toast.LENGTH_SHORT).show()
            return
        }
        val stageIndex = prefs.getInt("running_active_stage", 0).coerceIn(workout.stages.indices)
        val stage = workout.stages[stageIndex]
        val speed = currentActiveRunSpeed(workout)
        val remaining = activeRunStageRemainingKm(workout)
        val next = if (stageIndex < workout.stages.lastIndex) {
            " Próxima etapa: " + speakableStageCue(workout.stages[stageIndex + 1]) + "."
        } else {
            " Esta é a última etapa."
        }
        speakRunCue(
            "Etapa atual: " + stage.title + ", restam " + speakableDistance(remaining) +
                ", a " + speakableSpeed(speed) + "." + next,
            flush = true,
        )
    }

    private fun announceRunCompletion(distance: Double, seconds: Long, completed: Boolean) {
        val status = if (completed) "Treino concluído." else "Treino encerrado."
        speakRunCue(
            status + " Distância " + speakableDistance(distance) + ". Tempo " + speakableDuration(seconds) + ".",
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
        Toast.makeText(this, "Corrida salva.", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, error.message ?: "JSON de backup inválido.", Toast.LENGTH_LONG).show()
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
            throw IllegalArgumentException("Este backup não pertence ao Mo2 LOG Android.")
        }
        if (schema.isNotBlank() && schema !in supportedBackupSchemas) {
            throw IllegalArgumentException("Versão de backup ainda não suportada: " + schema + ".")
        }
        if (payload.optJSONObject("preferences") == null && !hasLegacyContent) {
            throw IllegalArgumentException("O JSON não contém dados restauráveis do Mo2 LOG.")
        }
        listOf("strength_logs", "strength_sessions", "run_logs").forEach { key ->
            if (payload.has(key) && payload.optJSONArray(key) == null) {
                throw IllegalArgumentException("O campo " + key + " está corrompido no backup.")
            }
        }
    }

    private fun showBackupImportConfirmation(payload: JSONObject) {
        val exported = payload.optString("exported_at", "")
        val sheet = sheet(Mo2ActionIcon.Import, "Importar este backup?", "Substitui os dados atuais")
        sheet.add(backupCountsTiles(payload))
        sheet.add(lineGroup(listOf(
            lineRow("Exportado em", "", null, lineValue(if (exported.length >= 10) longDate(exported.take(10)) else "sem data", muted)),
            lineRow("Versão do app", "", null, lineValue(payload.optString("version", "antiga"), muted)),
            lineRow("Cópia de segurança", "Dá para desfazer depois", null, Mo2ActionIconView(this, Mo2ActionIcon.Check, green).apply {
                layoutParams = LinearLayout.LayoutParams(dp(24), dp(24))
            }),
        )), Mo2Spacing.Sm)
        sheet.actions(primaryAction("Importar") {
            sheet.dismiss()
            applyBackupPayload(payload, createSafetySnapshot = true)
        }, tonalAction("Cancelar") { sheet.dismiss() })
        sheet.show()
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
        val preferences = payload.optJSONObject("preferences")
        // A copia guardada num conflito com o Drive nao traz o que e so deste aparelho, como o fone escolhido.
        if (!createSafetySnapshot) {
            prefs.all.keys.filter { key -> Mo2CloudRules.isSynced(key) || preferences?.has(key) == true }.forEach { editor.remove(it) }
        }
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
            Toast.makeText(this, "Não foi possível gravar o backup neste aparelho.", Toast.LENGTH_LONG).show()
            return
        }
        reloadAfterDataChange()
        if (starterImport) {
            starterImport = false
            finishStarterImport()
        }
        Toast.makeText(this, if (createSafetySnapshot) "Backup importado com cópia de segurança." else "Importação desfeita.", Toast.LENGTH_LONG).show()
        render()
    }

    private fun reloadAfterDataChange() {
        catalogCache = null
        resetCatalogDerivedCaches()
        syncTrainingPlanVersion()
        migrateMergedCatalogIds()
        migrateWorkoutPlanCatalogLinks()
        ensureWorkoutHomeCards()
        restorePersistedState(currentTab)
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
        val raw = prefs.getString(preImportBackupKey, "").orEmpty()
        val payload = runCatching { JSONObject(raw).also(::validateBackupPayload) }.getOrNull()
        val sheet = sheet(Mo2ActionIcon.History, "Desfazer importação?", "Volta aos dados de antes", Mo2Tone.Warning)
        if (payload == null) {
            sheet.add(lineGroup(listOf(lineRow("Cópia indisponível", "Ela não está mais válida", iconCircle(Mo2ActionIcon.Warning, Mo2Tone.Warning)))))
            sheet.actions(tonalAction("Fechar") { sheet.dismiss() })
        } else {
            sheet.section("O que será restaurado")
            sheet.add(backupCountsTiles(payload), Mo2Spacing.Sm)
            sheet.actions(primaryAction("Desfazer") {
                sheet.dismiss()
                try {
                    applyBackupPayload(payload, createSafetySnapshot = false)
                } catch (_: Exception) {
                    Toast.makeText(this, "A cópia de segurança não está mais válida.", Toast.LENGTH_LONG).show()
                }
            }, tonalAction("Cancelar") { sheet.dismiss() })
        }
        sheet.show()
    }

    private fun readClipboardText(): String {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        return clipboard.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
    }

    /** Series de exercicios renomeados ou unidos aparecem com o nome atual, entao historico e recordes seguem juntos. */
    private fun allLogs(): JSONArray {
        val logs = safeArray("set_logs")
        val currentNames = catalogCurrentNamesCache
            ?: Mo2ExercisePlanLinker.currentNamesByAlias(catalogIdentities()).also { catalogCurrentNamesCache = it }
        for (index in 0 until logs.length()) {
            val item = logs.optJSONObject(index) ?: continue
            currentNames[item.optString("exercise")]?.let { name -> item.put("exercise", name) }
        }
        return logs
    }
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
        Toast.makeText(this, if (added) "Exercício favoritado." else "Favorito removido.", Toast.LENGTH_SHORT).show()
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
        Toast.makeText(this, if (hidden) "Exercício oculto do catálogo." else "Exercício restaurado.", Toast.LENGTH_SHORT).show()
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
            val rpe = reportedRpe(item)
            if (rpe != null) {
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
            .put("best_load", if (bestLoad <= 0.0) "-" else bestExercise + " " + formatLoad(bestLoad))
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
        return best.entries.sortedByDescending { it.value }.take(8).map { it.key + ": " + formatLoad(it.value) }
    }

    private fun smartCoachLines(): List<String> {
        val strength = strengthAdjustmentFor(currentExercise())
        val run = smartRunningAdjustment()
        return listOf(
            "Musculação: " + currentExercise().name + " -> " + formatLoad(strength.nextLoad) + " em " + strength.suggestedSetCount + " séries.",
            "Carga: " + strength.loadReason,
            "Corrida: " + run.headline + " -> " + signedSpeedOffset(run.speedOffset) + " e distância x" + String.format(Locale.US, "%.2f", run.distanceScale) + ".",
            "Ritmo: " + run.reason,
        )
    }

    private fun lastLoadFor(exercise: String): String {
        val value = recentSetsForExercise(exercise, 1).firstOrNull()?.optDouble("load") ?: return "0"
        return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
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
            subtitle = "Peito, ombros e tríceps",
            imageRes = R.drawable.home_tuesday_push,
        ),
        WorkoutHomeCardOption(
            key = Mo2WorkoutHomeCard.Legs,
            title = "Pernas",
            subtitle = "Quadríceps, posterior e core",
            imageRes = R.drawable.home_thursday_legs,
        ),
        WorkoutHomeCardOption(
            key = Mo2WorkoutHomeCard.Pull,
            title = "Puxar",
            subtitle = "Costas e bíceps",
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
        val sheet = sheet(Mo2ActionIcon.Image, "Imagem do Início", plans[safePlanIndex].title)
        workoutHomeCardOptions().forEachIndexed { index, option ->
            val selected = option.key == selectedKey
            val frame = FrameLayout(this)
            frame.background = rounded(surface2, dp(28))
            frame.clipToOutline = true
            val preview = ImageView(this)
            preview.setImageResource(option.imageRes)
            preview.scaleType = ImageView.ScaleType.CENTER_CROP
            frame.addView(preview, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            val caption = LinearLayout(this)
            caption.gravity = Gravity.CENTER_VERTICAL
            caption.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Sm))
            caption.background = rounded(if (selected) Mo2Colors.PrimarySoft else surface, dp(20))
            val textColor = if (selected) Mo2Colors.OnPrimarySoft else white
            val texts = LinearLayout(this)
            texts.orientation = LinearLayout.VERTICAL
            texts.addView(label(option.title, textColor, 16f, true))
            texts.addView(label(option.subtitle, if (selected) textColor else muted, 13f, false))
            caption.addView(texts)
            if (selected) caption.addView(Mo2ActionIconView(this, Mo2ActionIcon.Check, textColor), LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginStart = dp(Mo2Spacing.Md) })
            frame.addView(caption, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.START).apply {
                setMargins(dp(10), dp(10), dp(10), dp(10))
            })
            frame.isFocusable = true
            frame.contentDescription = option.title + ", " + option.subtitle + if (selected) ", selecionado" else ""
            frame.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, 28)
            frame.setOnClickListener {
                val updated = plans.toMutableList()
                updated[safePlanIndex] = updated[safePlanIndex].copy(homeCardKey = option.key)
                saveWorkoutPlans(updated)
                sheet.dismiss()
                Toast.makeText(this, "Imagem do Início atualizada.", Toast.LENGTH_SHORT).show()
                render()
            }
            frame.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(148))
            sheet.add(frame, if (index == 0) 0 else Mo2Spacing.Sm)
        }
        sheet.show()
    }

    private fun saveExerciseDetails(planIndex: Int, exerciseIndex: Int, targetRaw: String, restRaw: String, notesRaw: String) {
        val exercises = plans[planIndex].exercises.toMutableList()
        exercises[exerciseIndex] = exercises[exerciseIndex].copy(
            target = targetRaw.ifBlank { "3 x 10" },
            rest = restRaw.ifBlank { "60s" },
            notes = notesRaw.ifBlank { "Sem notas." },
        )
        replacePlanExercises(planIndex, exercises)
        Toast.makeText(this, "Exercício salvo.", Toast.LENGTH_SHORT).show()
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
                        name = exercise.optString("name").ifBlank { "Exercício" },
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
                    exercises = exercises.ifEmpty { listOf(ExercisePlan("Exercício", "3 x 10", "60s", "Sem notas.")) },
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
                source = "Referência do bloco de ritmo da semana",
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
            source = "Mediana de " + recent.size + " corrida" + (if (recent.size == 1) " válida" else "s válidas"),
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
                reason = "Prontidão ou RPE recente pede cautela. Reduza velocidade e distância antes de voltar a progredir."
            }
            readiness == "yellow" || (avgRpe != null && avgRpe >= 8.0) || (forecast.trendSeconds ?: 0L) >= worseningTrend -> {
                suggestedOffset = (currentOffset - 0.1).coerceIn(-2.0, 2.0)
                suggestedScale = (currentScale - 0.02).coerceIn(0.60, 1.40)
                headline = "Consolidar esta semana"
                reason = "O esforço ou a tendência de " + goalDistanceLabel() + " subiu. Um ajuste pequeno ajuda a recuperar consistência sem abandonar o ciclo."
            }
            completedThisWeek >= 4 && avgRecentSpeed != null && avgRecentSpeed >= plannedAvgSpeed - 0.2 &&
                (avgRpe == null || avgRpe <= 7.5) && (forecast.trendSeconds == null || forecast.trendSeconds <= stableTrend) -> {
                suggestedOffset = (currentOffset + 0.1).coerceIn(-2.0, 2.0)
                suggestedScale = (currentScale + 0.02).coerceIn(0.60, 1.40)
                headline = "Subir levemente"
                reason = "Consistência, RPE e previsão de " + goalDistanceLabel() + " estão controlados. Próximo passo: +0,1 km/h e um pequeno aumento de distância."
            }
            completedThisWeek >= 2 && avgRecentSpeed != null && avgRecentSpeed >= plannedAvgSpeed &&
                (avgRpe == null || avgRpe <= 7.5) -> {
                suggestedOffset = (currentOffset + 0.1).coerceIn(-2.0, 2.0)
                headline = "Acelerar um pouco"
                reason = "Ritmo válido está igual ou acima do planejado com esforço controlado. Aumente somente 0,1 km/h."
            }
            recent.isEmpty() -> {
                headline = "Base atual mantida"
                reason = "Ainda não há corrida com ritmo plausível para adaptar o plano. Registros incompletos ou de teste são ignorados."
            }
            completedThisWeek <= 1 && currentRunningPlanWeek() > 1 -> {
                suggestedOffset = (currentOffset - 0.1).coerceIn(-2.0, 2.0)
                suggestedScale = (currentScale - 0.02).coerceIn(0.60, 1.40)
                headline = "Consolidar antes de subir"
                reason = "Poucos treinos concluídos nesta semana. Reduza levemente para voltar à consistência."
            }
            else -> {
                headline = "Manter ritmo"
                reason = "Consistência e previsão estão estáveis. Mantenha o ajuste atual e registre a próxima corrida com RPE."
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
        return (parts + suffix).filter { it.isNotBlank() }.joinToString(" · ")
    }

    private fun currentRunningWeekWorkouts(): List<RunningWorkout> {
        if (isRaceCycleCompleted()) return emptyList()
        val week = currentRunningPlanWeek()
        return runningPlan.filter { it.week == week }.ifEmpty { runningPlan.take(5) }.map(::dayRun)
    }

    /** A corrida de hoje com o ajuste do check-in; as outras, a prova e as ja feitas ficam como no plano. */
    private fun dayRun(workout: RunningWorkout): RunningWorkout {
        val readiness = runReadiness()
        if (readiness.isBlank() || scheduledDayFor(workout) != dayKey() || isRunWorkoutCompleted(workout)) return workout
        return Mo2TrainingLoad.run(workout, readiness)
    }

    private fun runReadiness(): String = if (isFullTrainingToday()) "" else readinessStatus()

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

    private fun todayRunningWorkout(): RunningWorkout? = plannedTodayRun()?.let(::dayRun)

    private fun plannedTodayRun(): RunningWorkout? {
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
        return stage.title + " · " + formatKm(stage.distanceKm) + " a " +
            formatSpeed(stage.speedKmh) + " · " + formatPaceForSpeed(stage.speedKmh)
    }

    private fun speakableStageCue(stage: RunningStage): String {
        return stage.title + ", " + speakableDistance(stage.distanceKm) + ", a " + speakableSpeed(stage.speedKmh)
    }

    private fun speakableDistance(distanceKm: Double): String {
        return if (distanceKm < 1.0) {
            (distanceKm * 1000.0).roundToInt().toString() + " metros"
        } else {
            String.format(Locale("pt", "BR"), "%.2f quilômetros", distanceKm)
        }
    }

    private fun speakableSpeed(speedKmh: Double): String {
        return String.format(Locale("pt", "BR"), "%.1f quilômetros por hora", speedKmh)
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
        return Mo2TrainingLoad.plan(plans[selectedPlanIndex.coerceIn(plans.indices)], todayLoadLevel())
    }

    private fun lightWeeks(): Set<String> =
        prefs.getString("training_light_weeks", "").orEmpty().split(',').filter(::isValidDayKey).toSet()

    private fun weekLoadLevel(day: String): Mo2LoadLevel =
        Mo2TrainingLoad.weekLevel(day, if (hasRaceCycle()) goalRaceDay() else null, lightWeeks())

    /** Ajuste que o dia pede pela semana e pelo check-in, mesmo que a pessoa tenha preferido o treino completo. */
    private fun requestedLoadLevel(): Mo2LoadLevel = Mo2TrainingLoad.dayLevel(weekLoadLevel(dayKey()), readinessStatus())

    private fun isFullTrainingToday(): Boolean = prefs.getString("training_full_day", "") == dayKey()

    private fun todayLoadLevel(): Mo2LoadLevel = if (isFullTrainingToday()) Mo2LoadLevel.Normal else requestedLoadLevel()

    private fun reducedLoad(exercise: ExercisePlan, base: Double, level: Mo2LoadLevel): Double =
        Mo2TrainingLoad.load(base, level, customAvailableWeightsFor(exercise)?.takeIf { it.isNotEmpty() }, smartLoadStep(base))

    /** Reduz a carga de uma serie aberta e guarda a original, para poder voltar. Carga digitada no dia reduzido fica. */
    private fun applyLoadLevel(exercise: ExercisePlan, set: JSONObject, level: Mo2LoadLevel) {
        fun number(key: String) = set.optString(key).replace(',', '.').toDoubleOrNull()
        if (set.has("day_load")) {
            if (number("load") != number("day_load")) return
            set.put("load", set.optString("full_load"))
            set.remove("day_load")
            set.remove("full_load")
        }
        val full = number("load") ?: return
        val reduced = reducedLoad(exercise, full, level)
        if (reduced == full) return
        set.put("full_load", set.optString("load"))
            .put("load", loadInputText(reduced))
            .put("day_load", loadInputText(reduced))
    }

    /** Aplica uma mudanca que pode alterar o tamanho do treino de hoje e acerta as series ja abertas. */
    private fun changeTrainingLoad(change: (SharedPreferences.Editor) -> Unit) {
        val before = todayLoadLevel()
        prefs.edit().also(change).apply()
        val after = todayLoadLevel()
        if (before != after) resizeOpenSets(before, after)
    }

    private fun resizeOpenSets(before: Mo2LoadLevel, after: Mo2LoadLevel) {
        val sessions = strengthSessionLogs()
        val editor = prefs.edit()
        // Series retiradas hoje ficam guardadas, com o que foi digitado nelas, para voltarem iguais.
        val saved = safeObject("reduced_sets_aside")
        val aside = if (saved.optString("day") == dayKey()) saved else JSONObject().put("day", dayKey())
        plans.forEach { plan ->
            if (findStrengthSessionIndex(sessions, dayKey(), plan.id, plan.title) >= 0) return@forEach
            plan.exercises.forEachIndexed { index, exercise ->
                val key = plannedSetKey(dayKey(), plan.id, persistedExerciseIndex(plan, index))
                val stored = safeArray(key)
                if (stored.length() == 0) return@forEachIndexed
                val sets = (0 until stored.length()).map(stored::getJSONObject).toMutableList()
                val asideKey = plan.id + "::" + exercise.name
                val kept = aside.optJSONArray(asideKey) ?: JSONArray()
                val removed = (0 until kept.length()).map(kept::getJSONObject).toMutableList()
                // Quem adicionou ou excluiu series escolheu a quantidade; ela fica.
                if (sets.size == defaultSetCountFor(Mo2TrainingLoad.target(exercise.target, before))) {
                    val wanted = defaultSetCountFor(Mo2TrainingLoad.target(exercise.target, after))
                    while (sets.size > wanted) {
                        val open = sets.indexOfLast { !it.optBoolean("done", false) }
                        if (open < 0) break
                        removed.add(0, sets.removeAt(open).put("position", open))
                    }
                    while (sets.size < wanted) {
                        val back = removed.removeFirstOrNull()
                        if (back == null) {
                            sets.add(newPlannedSet(lastLoadFor(exercise.name), defaultRepsFor(exercise.target)))
                        } else {
                            sets.add(back.optInt("position", sets.size).coerceIn(0, sets.size), back)
                            back.remove("position")
                        }
                    }
                    aside.put(asideKey, JSONArray(removed))
                }
                sets.filterNot { it.optBoolean("done", false) }.forEach { applyLoadLevel(exercise, it, after) }
                editor.putString(key, JSONArray(sets).toString())
            }
        }
        editor.putString("reduced_sets_aside", aside.toString()).apply()
    }

    private fun newPlannedSet(load: String, reps: String): JSONObject = JSONObject()
        .put("id", UUID.randomUUID().toString())
        .put("load", load)
        .put("reps", reps)
        .put("done", false)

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

    private fun catalogIdentities(): List<Mo2CatalogExerciseIdentity> =
        catalog.map { Mo2CatalogExerciseIdentity(it.id, it.name, it.aliases, it.mergedIds) }

    /** Leva favoritos, cargas e personalizacoes de exercicios unidos para o exercicio que ficou no catalogo. */
    private fun migrateMergedCatalogIds() {
        val currentIds = Mo2ExercisePlanLinker.currentIdsByMergedId(catalogIdentities())
        if (currentIds.isEmpty()) return
        val editor = prefs.edit()
        var changed = false

        val favorites = favoriteCatalogIds()
        if (favorites.any(currentIds::containsKey)) {
            editor.putString("favorite_catalog_ids", JSONArray(favorites.map { currentIds[it] ?: it }.distinct()).toString())
            changed = true
        }
        val hidden = hiddenCatalogIds()
        if (hidden.any(currentIds::containsKey)) {
            editor.putString("hidden_catalog_ids", JSONArray(hidden.filterNot(currentIds::containsKey)).toString())
            changed = true
        }
        fun moveKeys(prefKey: String, keyPrefix: String = "", convert: (Any) -> Any = { it }) {
            val source = safeObject(prefKey)
            if (currentIds.keys.none { source.toString().contains(it) }) return
            val target = JSONObject()
            // Primeiro o que ja esta no exercicio atual: ele tem prioridade sobre o que veio do unido.
            source.keys().asSequence().toList()
                .sortedBy { it.removePrefix(keyPrefix) in currentIds }
                .forEach { key ->
                    val id = key.removePrefix(keyPrefix)
                    val newKey = currentIds[id]?.let { keyPrefix + it } ?: key
                    if (!target.has(newKey)) target.put(newKey, convert(source.get(key)))
                }
            editor.putString(prefKey, target.toString())
            changed = true
        }
        moveKeys("exercise_available_weights", "catalog:")
        moveKeys("catalog_exercise_overrides")
        moveKeys("catalog_alternative_overrides") { value ->
            JSONArray(jsonStringList(value as? JSONArray).map { currentIds[it] ?: it }.distinct())
        }
        moveKeys("preferred_catalog_alternatives") { value -> currentIds[value.toString()] ?: value }
        prefs.getString("catalog_selected", null)?.let(currentIds::get)?.let { id ->
            editor.putString("catalog_selected", id)
            changed = true
        }
        if (!changed) return
        editor.apply()
        catalogCache = null
        resetCatalogDerivedCaches()
    }

    private fun resolveWorkoutPlanCatalogLinks(source: List<WorkoutPlan>): List<WorkoutPlan> {
        val identities = catalogIdentities()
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
            } ?: throw IllegalArgumentException("Não foi possível ler o arquivo selecionado.")
        } catch (error: Exception) {
            Toast.makeText(this, error.message ?: "Não foi possível ler o arquivo.", Toast.LENGTH_LONG).show()
            return
        }
        if (raw.isBlank()) {
            Toast.makeText(this, "O arquivo selecionado está vazio.", Toast.LENGTH_LONG).show()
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



    private fun goalRaceDayMonth(): String = runCatching {
        SimpleDateFormat("d 'de' MMMM", Locale("pt", "BR"))
            .format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(goalRaceDay())!!)
    }.getOrDefault(goalRaceDay())

    private fun weekdayNameForDay(value: String): String {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val output = SimpleDateFormat("EEEE", Locale("pt", "BR"))
        return runCatching { output.format(parser.parse(value) ?: Date()).replaceFirstChar { it.uppercase() } }
            .getOrDefault("Prova")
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
        return navItems.firstOrNull { it.id == currentTab }?.title ?: "Início"
    }

    private fun currentSectionSubtitle(): String {
        return when (currentTab) {
            "home" -> ""
            "workout" -> "Registro guiado com timer, mídia de execução, edição e desfazer série."
            "running" -> "Seu próximo treino, progresso e meta para os " + goalDistanceLabel() + "."
            "more" -> ""
            "plan_editor" -> "Edite seu plano pessoal de musculação e corrida direto no celular."
            "exercises" -> "Catálogo completo com busca, mídia por link, favoritos e alternativas."
            "history" -> "Calendário, recordes, gráficos e edição completa dos registros locais."
            "stats" -> "Indicadores de volume, frequência e melhores cargas."
            "goals" -> "Metas semanais para manter treino e corrida em movimento."
            "coach" -> "Leitura simples do seu momento para ajustar a próxima sessão."
            "profile" -> "Configurações locais, exportação e versão instalada."
            else -> "Resumo rápido para abrir o treino certo no menor número de toques."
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
            Toast.makeText(this, "O descanso já está pronto.", Toast.LENGTH_SHORT).show()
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
                "Descanso finalizado. Inicie a próxima série.",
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
            "Ao salvar uma série, o descanso do exercício atual inicia automaticamente."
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
        Toast.makeText(this, "Preparando mídias do treino em segundo plano.", Toast.LENGTH_SHORT).show()
        Thread {
            var downloaded = 0
            var available = 0
            exercises.forEach { exercise ->
                val match = catalogMatchForWorkoutExercise(exercise) ?: return@forEach
                match.links.forEach { link ->
                    if (link.startsWith("asset://")) {
                        available += 1
                        return@forEach
                    }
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
                    available.toString() + " mídias prontas" + if (downloaded > 0) " (" + downloaded + " novas)." else ".",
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

    /** Cada bloco do arquivo de creditos vira um cartao; o texto e os links sao mostrados por inteiro. */
    private fun showMediaCreditsDialog() {
        val credits = assets.open("exercise_media_credits.txt").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val sheet = sheet(Mo2ActionIcon.HeartFilled, "Créditos", "Quem fez as animações e os ícones")
        credits.replace("\r\n", "\n").split("\n\n").map(String::trim).filter(String::isNotBlank).forEachIndexed { index, block ->
            val lines = block.lines()
            val card = LinearLayout(this)
            card.orientation = LinearLayout.VERTICAL
            card.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg))
            card.background = rounded(surface2, dp(24))
            card.addView(label(lines.first().substringBefore(", de "), white, 19f, true))
            val author = lines.first().substringAfter(", de ", "")
            if (author.isNotBlank()) card.addView(label("de $author", muted, 14f, true))
            val body = label("", white, 14f, false)
            body.autoLinkMask = android.text.util.Linkify.WEB_URLS
            body.setLinkTextColor(green)
            body.text = lines.drop(1).joinToString("\n")
            card.addView(body, matchWrap(top = Mo2Spacing.Sm))
            sheet.add(card, if (index == 0) 0 else Mo2Spacing.Sm)
        }
        sheet.show()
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
        box.minimumHeight = dp(64)
        box.setPadding(dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Sm))
        box.background = rounded(surface2, dp(Mo2Radius.Md), border)
        box.addView(fitText(label(title, muted, 13f, false), singleLine = true))
        box.addView(fitText(label(value, white, 16f, true), singleLine = true))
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

    private fun heroCard(kicker: String, title: String, subtitle: String): View {
        val box = card(surface3)
        box.orientation = LinearLayout.VERTICAL
        box.addView(label(kicker, green, 13f, true))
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
        val view = Mo2Components.label(this, text, color, accessibleTextSize(size), bold)
        return if (isTightLayout()) fitText(view) else view
    }

    /** Tela estreita ou texto ampliado: o espaco e curto e o texto precisa se ajustar. */
    private fun isTightLayout(): Boolean =
        resources.configuration.screenWidthDp < 360 ||
            resources.configuration.fontScale > 1.1f ||
            prefs.getBoolean("accessibility_large_text", false)

    /** Reduz a fonte so o necessario para nao partir uma palavra ao meio ou, em uma linha, nao cortar o texto. */
    private fun <T : TextView> fitText(view: T, singleLine: Boolean = false): T {
        view.addOnLayoutChangeListener { changed, left, _, right, _, _, _, _, _ ->
            val field = changed as TextView
            val available = right - left - field.compoundPaddingLeft - field.compoundPaddingRight
            val text = field.text.toString()
            if (available <= 0 || text.isBlank()) return@addOnLayoutChangeListener
            val pieces = if (singleLine) listOf(text) else text.split(' ', '\n')
            val widest = pieces.maxOf { piece -> field.paint.measureText(piece) }
            val minimum = resources.displayMetrics.scaledDensity * 11f
            if (widest > available && field.textSize > minimum) {
                val size = (field.textSize * available / widest * 0.98f).coerceAtLeast(minimum)
                field.post { field.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size) }
            }
        }
        return view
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
        val button = Mo2Components.actionButton(this, text, color, textColor)
        return if (isTightLayout()) fitText(button, singleLine = true) else button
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
    /** Pelo dia, e nao pela semana gravada: registros antigos do fim de dezembro foram gravados com o ano errado. */
    private fun isThisWeek(item: JSONObject): Boolean = item.optString("day") in currentWeekDays()

    private fun currentWeekDays(): ClosedRange<String> {
        val sunday = Calendar.getInstance()
        sunday.add(Calendar.DAY_OF_YEAR, Calendar.SUNDAY - sunday.get(Calendar.DAY_OF_WEEK))
        val first = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(sunday.time)
        return first..addDays(first, 6)
    }

    private fun weekKey() = SimpleDateFormat("YYYY-ww", Locale.US).format(Date())
    private fun timeKey() = SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date())
    private fun timestamp() = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()
}
