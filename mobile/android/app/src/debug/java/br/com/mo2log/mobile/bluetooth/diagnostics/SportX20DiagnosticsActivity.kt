package br.com.mo2log.mobile.bluetooth.diagnostics

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import br.com.mo2log.mobile.BuildConfig
import br.com.mo2log.mobile.bluetooth.BluetoothBatteryDataSourceType
import br.com.mo2log.mobile.bluetooth.BluetoothConnectionStatus
import br.com.mo2log.mobile.bluetooth.BluetoothPermissionController
import br.com.mo2log.mobile.ui.Mo2ActionIcon
import br.com.mo2log.mobile.ui.Mo2ActionIconView
import br.com.mo2log.mobile.ui.Mo2Colors
import br.com.mo2log.mobile.ui.Mo2Components
import br.com.mo2log.mobile.ui.Mo2Drawables
import br.com.mo2log.mobile.ui.Mo2Radius
import br.com.mo2log.mobile.ui.Mo2Spacing
import br.com.mo2log.mobile.ui.Mo2Theme
import br.com.mo2log.mobile.ui.mo2Dp

@SuppressLint("SetTextI18n")
class SportX20DiagnosticsActivity : Activity() {
    private lateinit var controller: SportX20DiagnosticsController
    private lateinit var statusText: TextView
    private lateinit var statusTitle: TextView
    private lateinit var environmentRows: LinearLayout
    private lateinit var deviceRows: LinearLayout
    private lateinit var batteryRows: LinearLayout
    private lateinit var gattText: TextView
    private lateinit var eventsText: TextView
    private lateinit var updateButton: Button
    private lateinit var loadingIndicator: ProgressBar
    private var pendingPermissionRefresh = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!BuildConfig.DEBUG) {
            finish()
            return
        }
        setupContentView()
        val preferences = getSharedPreferences("mo2log_native", Context.MODE_PRIVATE)
        controller = SportX20DiagnosticsController(
            context = applicationContext,
            preferences = preferences,
            onStateChanged = ::renderState,
        )
        renderState(controller.currentState())
    }

    override fun onStart() {
        super.onStart()
        if (::controller.isInitialized) controller.start()
    }

    override fun onStop() {
        if (::controller.isInitialized) controller.stop()
        super.onStop()
    }

    override fun onDestroy() {
        if (::controller.isInitialized) controller.close()
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != BluetoothPermissionController.REQUEST_CODE) return
        val granted = controller.hasConnectPermission()
        statusText.text = if (granted) {
            "Permissão concedida. Preparando a leitura."
        } else {
            "Permissão recusada. A leitura fica desligada."
        }
        if (granted && pendingPermissionRefresh) {
            pendingPermissionRefresh = false
            controller.start()
            requestDiagnosticRefresh()
        }
    }

    private fun setupContentView() {
        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Mo2Colors.Background)
        scroll.isFillViewport = true
        scroll.isVerticalScrollBarEnabled = false

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg))
        scroll.addView(
            content,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
            ),
        )

        val header = LinearLayout(this)
        header.gravity = Gravity.CENTER_VERTICAL
        header.addView(iconButton(Mo2ActionIcon.Back, "Voltar", Mo2Colors.Surface, Mo2Colors.TextPrimary) { finish() }, square(48))
        header.addView(
            Mo2Components.label(this, "Diagnóstico Soundcore", Mo2Colors.TextPrimary, 22f, true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(Mo2Spacing.Md) },
        )
        content.addView(header)

        val hero = LinearLayout(this)
        hero.orientation = LinearLayout.VERTICAL
        hero.background = Mo2Drawables.rounded(this, Mo2Colors.PrimarySoft, 32)
        hero.setPadding(dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl), dp(Mo2Spacing.Xl))
        val status = LinearLayout(this)
        status.gravity = Gravity.CENTER_VERTICAL
        val circle = FrameLayout(this)
        circle.background = Mo2Drawables.rounded(this, Mo2Colors.Surface, Mo2Radius.Pill)
        circle.addView(
            Mo2ActionIconView(this, Mo2ActionIcon.Voice, Mo2Colors.OnPrimarySoft),
            FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER),
        )
        loadingIndicator = ProgressBar(this)
        loadingIndicator.isIndeterminate = true
        loadingIndicator.indeterminateTintList = ColorStateList.valueOf(Mo2Colors.Primary)
        loadingIndicator.visibility = View.GONE
        circle.addView(loadingIndicator, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        status.addView(circle, square(56))
        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        statusTitle = Mo2Components.label(this, "Sport X20", Mo2Colors.OnPrimarySoft, 22f, true)
        statusText = Mo2Components.label(this, "Pronto para ler. Só consulta, não altera o fone.", Mo2Colors.OnPrimarySoft, 14f, false)
        texts.addView(statusTitle)
        texts.addView(statusText)
        status.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(Mo2Spacing.Lg) })
        hero.addView(status)

        val actions = LinearLayout(this)
        actions.gravity = Gravity.CENTER_VERTICAL
        updateButton = Mo2Components.actionButton(this, "Atualizar leitura")
        updateButton.setOnClickListener { requestDiagnosticRefresh() }
        actions.addView(updateButton, LinearLayout.LayoutParams(0, dp(56), 1f))
        actions.addView(
            iconButton(Mo2ActionIcon.Register, "Copiar diagnóstico", Mo2Colors.Surface, Mo2Colors.OnPrimarySoft) { copyDiagnostic() },
            square(56).apply { marginStart = dp(Mo2Spacing.Sm) },
        )
        actions.addView(
            iconButton(Mo2ActionIcon.Trash, "Limpar diagnóstico", Mo2Colors.Surface, Mo2Colors.OnPrimarySoft) {
                controller.clearTemporaryEvents()
                statusText.text = "Eventos removidos."
            },
            square(56).apply { marginStart = dp(6) },
        )
        hero.addView(actions, wide(Mo2Spacing.Xl))
        content.addView(hero, wide(Mo2Spacing.Lg))

        batteryRows = addRowSection(content, "Bateria")
        deviceRows = addRowSection(content, "Fone")
        environmentRows = addRowSection(content, "Celular")
        content.addView(Mo2Components.sectionHeader(this, "Dados técnicos"))
        gattText = addTechnicalSection(content, "Serviços e leituras", first = true, last = false)
        eventsText = addTechnicalSection(content, "Eventos", first = false, last = true)

        applySystemInsets(scroll, content)
        setContentView(scroll)
        // O tema pinta as barras do sistema e precisa da janela ja montada.
        Mo2Theme.apply(this)
    }

    private fun requestDiagnosticRefresh() {
        when (controller.refreshAndInspect()) {
            DiagnosticRefreshRequest.STARTED -> {
                statusText.text = "Lendo o fone."
            }
            DiagnosticRefreshRequest.PERMISSION_REQUIRED -> {
                val permissions = controller.requiredPermissions()
                if (permissions.isNotEmpty()) {
                    pendingPermissionRefresh = true
                    statusText.text = "Permita Dispositivos próximos para continuar."
                    requestPermissions(permissions, BluetoothPermissionController.REQUEST_CODE)
                } else {
                    statusText.text = "Permissão de Bluetooth indisponível."
                }
            }
            DiagnosticRefreshRequest.BLUETOOTH_UNAVAILABLE -> {
                statusText.text = "Este celular não tem Bluetooth disponível."
            }
            DiagnosticRefreshRequest.BLUETOOTH_DISABLED -> {
                statusText.text = "Ligue o Bluetooth e tente novamente."
            }
            DiagnosticRefreshRequest.DEVICE_NOT_FOUND -> {
                statusText.text = "Nenhum Sport X20 pareado."
            }
            DiagnosticRefreshRequest.DEVICE_DISCONNECTED -> {
                statusText.text = "Conecte o fone ao celular e tente de novo."
            }
            DiagnosticRefreshRequest.MULTIPLE_CANDIDATES -> {
                statusText.text = "Há mais de um Sport X20 pareado. Deixe só um."
            }
        }
    }

    private fun renderState(state: SportX20DiagnosticScreenState) {
        val environment = state.environment
        val device = state.device
        val repository = state.repositoryState
        updateButton.isEnabled = !state.isLoading
        updateButton.text = if (state.isLoading) "Lendo" else "Atualizar leitura"
        loadingIndicator.visibility = if (state.isLoading) View.VISIBLE else View.GONE
        if (!state.isLoading && state.lastError != null) {
            statusText.text = "Leitura encerrada: ${state.lastError}"
        } else if (!state.isLoading && state.readings.isNotEmpty()) {
            statusText.text = "Leitura concluída."
        }

        statusTitle.text = when (repository.connectionStatus) {
            BluetoothConnectionStatus.CONNECTED -> "Fone conectado"
            BluetoothConnectionStatus.CONNECTING -> "Conectando"
            BluetoothConnectionStatus.PAIRED_DISCONNECTED -> "Fone desconectado"
            BluetoothConnectionStatus.BLUETOOTH_DISABLED -> "Bluetooth desligado"
            BluetoothConnectionStatus.PERMISSION_REQUIRED -> "Falta permissão"
            BluetoothConnectionStatus.DEVICE_NOT_PAIRED -> "Fone não pareado"
            else -> "Sport X20"
        }
        fun percent(value: Int?): String = value?.let { "$it%" } ?: "–"
        val soundcore = state.soundcoreBattery?.takeIf { !repository.isStale }
        fun side(value: Int?, charging: Boolean?): String =
            percent(value) + if (value != null && charging == true) ", carregando" else ""
        fillRows(batteryRows, listOfNotNull(
            "Esquerdo" to side(repository.leftBatteryPercent, soundcore?.leftCharging),
            "Direito" to side(repository.rightBatteryPercent, soundcore?.rightCharging),
            repository.combinedBatteryPercent?.let { "Fones" to percent(it) },
            "Estojo" to (repository.caseBatteryPercent?.let { "$it%" } ?: repository.caseBatteryRange?.toString() ?: "–"),
            "Última leitura" to formatDiagnosticTimestamp(repository.lastUpdatedAt) + if (repository.isStale && repository.lastUpdatedAt != null) " (antiga)" else "",
            "Origem" to if (repository.dataSource == BluetoothBatteryDataSourceType.SPORT_X20_PROPRIETARY_PROTOCOL) {
                "Canal Soundcore"
            } else {
                repository.dataSource.toString()
            },
            repository.errorMessage?.takeIf { it.isNotBlank() }?.let { "Erro" to it },
        ))
        fillRows(deviceRows, listOf(
            "Nome" to diagnosticValue(device.alias ?: device.name),
            "Endereço" to diagnosticValue(device.maskedAddress),
            "Pareamento" to diagnosticValue(device.bondState),
            "Áudio (A2DP)" to diagnosticValue(device.a2dpState),
            "Chamadas" to diagnosticValue(device.headsetState),
            "Conexão (ACL)" to diagnosticValue(device.aclState),
            "Tipo" to diagnosticValue(device.deviceType),
            "Classe" to diagnosticValue(device.bluetoothClass),
            "Transporte" to diagnosticValue(device.transport),
            "Encontrados" to "${device.candidateCount} (${device.selectionOrigin})",
        ) + device.candidates.map { "Opção" to "${diagnosticValue(it.name)} ${it.maskedAddress}" })
        fillRows(environmentRows, listOf(
            "Aparelho" to "${diagnosticValue(environment.manufacturer)} ${diagnosticValue(environment.phoneModel)}",
            "Android" to "${diagnosticValue(environment.androidVersion)}, API ${environment.androidApi}",
            "Mo² Log" to diagnosticValue(environment.appVersion),
            "Bluetooth" to when {
                !environment.bluetoothAvailable -> "Não tem"
                environment.bluetoothEnabled == true -> "Ligado"
                environment.bluetoothEnabled == false -> "Desligado"
                else -> DIAGNOSTIC_UNAVAILABLE
            },
            "Permissão" to if (environment.connectPermissionGranted) "Concedida" else "Pendente",
            "Início" to formatDiagnosticTimestamp(environment.startedAt),
        ))
        gattText.text = buildString {
            if (state.services.isEmpty()) appendLine(DIAGNOSTIC_UNAVAILABLE)
            state.services.forEach { service ->
                appendLine("SERVICO ${service.uuid}")
                service.characteristics.forEach { characteristic ->
                    appendLine("  CHAR ${characteristic.uuid}")
                    appendLine("  ${characteristic.propertyNames.joinToString(", ")}")
                    characteristic.descriptors.forEach { descriptor ->
                        appendLine("  DESC ${descriptor.uuid}")
                    }
                }
            }
            if (state.readings.isNotEmpty()) appendLine("\nLEITURAS")
            state.readings.forEach { reading ->
                appendLine("${formatDiagnosticTimestamp(reading.timestamp)} ${reading.characteristicUuid}")
                appendLine("  status=${reading.status}")
                appendLine("  hex=${diagnosticValue(reading.rawHex)}")
                appendLine("  decimal=${diagnosticValue(reading.decimalValues)}")
                appendLine("  interpretacao=${reading.interpretation}")
            }
        }.trimEnd()
        eventsText.text = if (state.events.isEmpty()) {
            DIAGNOSTIC_UNAVAILABLE
        } else {
            state.events.joinToString("\n") { event ->
                "${formatDiagnosticTimestamp(event.timestamp)} | ${event.category} | ${event.message}"
            }
        }
    }

    private fun addRowSection(parent: LinearLayout, title: String): LinearLayout {
        parent.addView(Mo2Components.sectionHeader(this, title))
        val group = LinearLayout(this)
        group.orientation = LinearLayout.VERTICAL
        parent.addView(group, wide(0))
        return group
    }

    /** Sem leitura, a secao vira uma linha so em vez de repetir "Indisponivel". */
    private fun fillRows(group: LinearLayout, all: List<Pair<String, String>>) {
        group.removeAllViews()
        val known = all.filter { (_, value) -> value != DIAGNOSTIC_UNAVAILABLE && value != "–" && !value.startsWith("NONE") && value != "0 (NONE)" }
        val rows = known.ifEmpty { listOf("Sem leitura ainda" to "") }
        rows.forEachIndexed { index, (name, value) ->
            val row = LinearLayout(this)
            row.gravity = Gravity.CENTER_VERTICAL
            row.minimumHeight = dp(56)
            row.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Sm), dp(Mo2Spacing.Lg), dp(Mo2Spacing.Sm))
            row.background = Mo2Drawables.segment(this, Mo2Colors.Surface, index == 0, index == rows.lastIndex)
            row.addView(Mo2Components.label(this, name, Mo2Colors.TextSecondary, 16f, false))
            row.addView(
                Mo2Components.label(this, value, Mo2Colors.TextPrimary, 16f, true).apply { gravity = Gravity.END },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(Mo2Spacing.Md) },
            )
            group.addView(row, wide(0).apply { topMargin = if (index == 0) 0 else dp(3) })
        }
    }

    /** Dados brutos ficam fechados ate a pessoa abrir. */
    private fun addTechnicalSection(parent: LinearLayout, title: String, first: Boolean, last: Boolean): TextView {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.background = Mo2Drawables.segment(this, Mo2Colors.Surface, first, last)
        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER_VERTICAL
        head.minimumHeight = dp(60)
        head.setPadding(dp(Mo2Spacing.Lg), 0, dp(Mo2Spacing.Lg), 0)
        head.addView(
            Mo2Components.label(this, title, Mo2Colors.TextPrimary, 16f, true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        val chevron = Mo2Components.chevron(this)
        chevron.rotation = 90f
        head.addView(chevron)
        val text = Mo2Components.label(this, DIAGNOSTIC_UNAVAILABLE, Mo2Colors.TextSecondary, 13f, false)
        text.typeface = Typeface.MONOSPACE
        text.setTextIsSelectable(true)
        text.setPadding(dp(Mo2Spacing.Lg), 0, dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg))
        text.visibility = View.GONE
        head.isFocusable = true
        head.contentDescription = "$title, tocar para abrir"
        head.setOnClickListener {
            val open = text.visibility != View.VISIBLE
            text.visibility = if (open) View.VISIBLE else View.GONE
            chevron.rotation = if (open) 270f else 90f
            head.contentDescription = title + if (open) ", tocar para fechar" else ", tocar para abrir"
        }
        box.addView(head, wide(0))
        box.addView(text, wide(0))
        parent.addView(box, wide(0).apply { topMargin = if (first) 0 else dp(3) })
        return text
    }

    private fun iconButton(icon: Mo2ActionIcon, description: String, background: Int, tint: Int, onClick: () -> Unit): View {
        val button = FrameLayout(this)
        button.background = Mo2Drawables.rounded(this, background, Mo2Radius.Pill)
        button.foreground = Mo2Drawables.rippleForeground(this, Mo2Colors.Ripple, Mo2Radius.Pill)
        button.addView(Mo2ActionIconView(this, icon, tint), FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
        button.isFocusable = true
        button.contentDescription = description
        button.setOnClickListener { onClick() }
        return button
    }

    private fun square(size: Int) = LinearLayout.LayoutParams(dp(size), dp(size))

    private fun wide(top: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
    ).apply { topMargin = dp(top) }

    private fun copyDiagnostic() {
        val report = controller.copyableReport()
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Diagnóstico Soundcore Sport X20", report))
        Toast.makeText(this, "Diagnóstico copiado", Toast.LENGTH_SHORT).show()
    }

    @Suppress("DEPRECATION")
    private fun applySystemInsets(page: View, content: LinearLayout) {
        page.setOnApplyWindowInsetsListener { _, insets ->
            val top = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                insets.getInsets(WindowInsets.Type.statusBars()).top
            } else {
                insets.systemWindowInsetTop
            }
            val bottom = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                insets.getInsets(WindowInsets.Type.navigationBars()).bottom
            } else {
                insets.systemWindowInsetBottom
            }
            content.setPadding(dp(Mo2Spacing.Lg), dp(Mo2Spacing.Lg) + top, dp(Mo2Spacing.Lg), dp(Mo2Spacing.Xxl) + bottom)
            insets
        }
        page.requestApplyInsets()
    }

    private fun dp(value: Int): Int = mo2Dp(value)
}
