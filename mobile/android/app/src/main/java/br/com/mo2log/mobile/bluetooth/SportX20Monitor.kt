package br.com.mo2log.mobile.bluetooth

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper

fun interface SportX20StateListener {
    fun onStateChanged(state: SportX20BatteryState)
}

fun interface BluetoothCallbackDispatcher {
    fun dispatch(action: () -> Unit)
}

/** Executa uma acao depois de um tempo, na mesma thread do monitor. */
fun interface BluetoothScheduler {
    fun schedule(delayMillis: Long, action: () -> Unit): BluetoothOperation
}

class SportX20Monitor(
    private val platform: BluetoothPlatform,
    private val standardBatteryDataSource: BluetoothBatteryDataSource,
    private val sportX20BatteryDataSource: BluetoothBatteryDataSource,
    private val stateStore: SportX20StatePersistence,
    private val deviceLocator: SportX20DeviceLocator = SportX20DeviceLocator(),
    private val dispatcher: BluetoothCallbackDispatcher = BluetoothCallbackDispatcher { it() },
    private val clock: () -> Long = System::currentTimeMillis,
    private val scheduler: BluetoothScheduler = BluetoothScheduler { _, _ -> CompletedBluetoothOperation },
) {
    private val listeners = linkedSetOf<SportX20StateListener>()
    private var cachedBatteryState = stateStore.loadLastBatteryState()
    private var started = false
    private var closed = false
    private var readInProgress = false
    private var readGeneration = 0L
    private var activeRead: BluetoothOperation? = null
    private var scheduledRefresh: BluetoothOperation? = null
    private var failedReads = 0
    private var selectedDevice: BluetoothDeviceCandidate? = null

    @Volatile
    private var state = cachedBatteryState
        ?: SportX20BatteryState.empty(BluetoothConnectionStatus.DEVICE_NOT_PAIRED)

    private val platformObserver = BluetoothPlatformObserver {
        dispatcher.dispatch {
            if (started && !closed) refreshInternal(forceBatteryRead = false)
        }
    }

    fun currentState(): SportX20BatteryState = state

    fun addListener(listener: SportX20StateListener) {
        dispatcher.dispatch {
            if (closed) return@dispatch
            val added = listeners.add(listener)
            if (added) listener.onStateChanged(state)
        }
    }

    fun removeListener(listener: SportX20StateListener) {
        dispatcher.dispatch { listeners.remove(listener) }
    }

    fun start() {
        dispatcher.dispatch {
            if (closed || started) return@dispatch
            started = true
            platform.startObserving(platformObserver)
            refreshInternal(forceBatteryRead = true)
        }
    }

    fun stop() {
        dispatcher.dispatch {
            if (!started) return@dispatch
            started = false
            cancelActiveRead()
            platform.stopObserving()
        }
    }

    fun refresh() {
        dispatcher.dispatch {
            if (started && !closed) refreshInternal(forceBatteryRead = true)
        }
    }

    fun onPermissionResult() {
        dispatcher.dispatch {
            if (started && !closed) {
                platform.startObserving(platformObserver)
                refreshInternal(forceBatteryRead = true)
            }
        }
    }

    fun close() {
        dispatcher.dispatch {
            if (closed) return@dispatch
            if (started) {
                started = false
                cancelActiveRead()
                platform.stopObserving()
            } else {
                cancelActiveRead()
            }
            closed = true
            listeners.clear()
            standardBatteryDataSource.close()
            sportX20BatteryDataSource.close()
            platform.close()
        }
    }

    private fun refreshInternal(forceBatteryRead: Boolean) {
        if (!platform.hasBluetoothAdapter()) {
            cancelActiveRead()
            selectedDevice = null
            emit(cachedStateWith(BluetoothConnectionStatus.BLUETOOTH_UNAVAILABLE))
            return
        }
        if (!platform.hasConnectPermission()) {
            cancelActiveRead()
            selectedDevice = null
            emit(cachedStateWith(BluetoothConnectionStatus.PERMISSION_REQUIRED))
            return
        }
        if (!platform.isBluetoothEnabled()) {
            cancelActiveRead()
            selectedDevice = null
            emit(cachedStateWith(BluetoothConnectionStatus.BLUETOOTH_DISABLED))
            return
        }

        when (val selection = deviceLocator.locate(platform.bondedDevices(), stateStore.selectedAddress())) {
            SportX20DeviceSelection.NotFound -> {
                cancelActiveRead()
                selectedDevice = null
                emit(cachedStateWith(BluetoothConnectionStatus.DEVICE_NOT_PAIRED))
            }
            is SportX20DeviceSelection.MultipleCandidates -> {
                cancelActiveRead()
                selectedDevice = null
                emit(
                    cachedStateWith(
                        status = BluetoothConnectionStatus.MULTIPLE_CANDIDATES,
                        errorMessage = "Mais de um Sport X20 pareado",
                    ),
                )
            }
            is SportX20DeviceSelection.Found -> {
                val device = selection.device
                selectedDevice = device
                if (!stateStore.selectedAddress().equals(device.address, ignoreCase = true) ||
                    stateStore.selectedName() != device.name
                ) {
                    stateStore.saveSelectedDevice(device)
                }
                when (val connection = platform.connectionState(device)) {
                    BluetoothPlatformConnectionState.CONNECTED -> {
                        handleConnectedDevice(device, forceBatteryRead)
                    }
                    BluetoothPlatformConnectionState.CONNECTING -> {
                        cancelActiveRead()
                        emit(cachedStateWith(BluetoothConnectionStatus.CONNECTING, device))
                    }
                    BluetoothPlatformConnectionState.DISCONNECTED,
                    BluetoothPlatformConnectionState.UNKNOWN -> {
                        // Ao voltar para o app, o Android leva um instante para informar a conexao.
                        if (connection == BluetoothPlatformConnectionState.UNKNOWN && hasFreshBattery(device)) return
                        cancelActiveRead()
                        failedReads = 0
                        emit(cachedStateWith(BluetoothConnectionStatus.PAIRED_DISCONNECTED, device))
                    }
                }
            }
        }
    }

    private fun handleConnectedDevice(device: BluetoothDeviceCandidate, forceBatteryRead: Boolean) {
        if (readInProgress) return
        val currentMatchesDevice = state.deviceAddress.equals(device.address, ignoreCase = true)
        val hasFreshBattery = hasFreshBattery(device)
        val readingExpired = hasFreshBattery &&
            clock() - (state.lastUpdatedAt ?: 0L) >= REFRESH_INTERVAL_MILLIS
        val hasCompletedAttempt = currentMatchesDevice &&
            state.connectionStatus == BluetoothConnectionStatus.CONNECTED_WITHOUT_BATTERY_DATA

        if (!forceBatteryRead && !readingExpired && (hasFreshBattery || hasCompletedAttempt)) {
            val status = if (hasFreshBattery) {
                BluetoothConnectionStatus.CONNECTED
            } else {
                BluetoothConnectionStatus.CONNECTED_WITHOUT_BATTERY_DATA
            }
            emit(state.copy(connectionStatus = status, errorMessage = safeBluetoothErrorMessage(state.errorMessage)))
            if (scheduledRefresh == null) {
                val age = clock() - (state.lastUpdatedAt ?: 0L)
                scheduleRefresh(if (hasFreshBattery) REFRESH_INTERVAL_MILLIS - age.coerceAtLeast(0L) else retryDelayMillis())
            }
            return
        }

        val waitingState = if (hasFreshBattery) {
            state.copy(connectionStatus = BluetoothConnectionStatus.CONNECTED, errorMessage = null)
        } else {
            cachedStateWith(BluetoothConnectionStatus.CONNECTED_WITHOUT_BATTERY_DATA, device)
        }
        emit(waitingState)
        beginBatteryRead(device)
    }

    /** O canal da Soundcore responde por lado; a leitura publica do Android so entra se ele nao existir. */
    private fun beginBatteryRead(device: BluetoothDeviceCandidate) {
        if (readInProgress) return
        cancelScheduledRefresh()
        readInProgress = true
        val generation = ++readGeneration
        launchRead(generation, device, sportX20BatteryDataSource) { result ->
            if (result == BluetoothBatteryReadResult.Unavailable) {
                launchRead(generation, device, standardBatteryDataSource) { finishRead(device, it) }
            } else {
                finishRead(device, result)
            }
        }
    }

    private fun launchRead(
        generation: Long,
        device: BluetoothDeviceCandidate,
        source: BluetoothBatteryDataSource,
        onResult: (BluetoothBatteryReadResult) -> Unit,
    ) {
        var answered = false
        val operation = source.readBattery(device) { result ->
            dispatcher.dispatch {
                if (!answered && isCurrentRead(generation, device)) {
                    answered = true
                    activeRead = null
                    onResult(result)
                }
            }
        }
        if (answered) return
        if (readInProgress && generation == readGeneration) activeRead = operation else operation.cancel()
    }

    private fun finishRead(device: BluetoothDeviceCandidate, result: BluetoothBatteryReadResult) {
        readInProgress = false
        when (result) {
            is BluetoothBatteryReadResult.Success -> {
                if (result.values.hasData()) {
                    failedReads = 0
                    publishSuccessfulRead(device, result)
                    scheduleRefresh(REFRESH_INTERVAL_MILLIS)
                } else {
                    handleFailedRead(device, "Dados de bateria invalidos")
                }
            }
            BluetoothBatteryReadResult.Unavailable -> handleFailedRead(device, null)
            BluetoothBatteryReadResult.Timeout -> handleFailedRead(device, "Tempo limite na leitura de bateria")
            BluetoothBatteryReadResult.InvalidData -> handleFailedRead(device, "Nivel de bateria invalido")
            is BluetoothBatteryReadResult.Failure -> handleFailedRead(device, result.message)
            BluetoothBatteryReadResult.Cancelled -> Unit
        }
    }

    /** Uma falha isolada mantem a ultima leitura; depois de algumas seguidas o valor deixa de valer. */
    private fun handleFailedRead(device: BluetoothDeviceCandidate, message: String?) {
        failedReads += 1
        val keepsReading = failedReads < MAX_QUICK_RETRIES && hasFreshBattery(device)
        emit(
            if (keepsReading) {
                state.copy(errorMessage = safeBluetoothErrorMessage(message))
            } else {
                cachedStateWith(BluetoothConnectionStatus.CONNECTED_WITHOUT_BATTERY_DATA, device, message)
            },
        )
        scheduleRefresh(retryDelayMillis())
    }

    private fun retryDelayMillis(): Long =
        if (failedReads in 1 until MAX_QUICK_RETRIES) RETRY_DELAY_MILLIS else REFRESH_INTERVAL_MILLIS

    private fun scheduleRefresh(delayMillis: Long) {
        cancelScheduledRefresh()
        if (!started || closed) return
        scheduledRefresh = scheduler.schedule(delayMillis) {
            dispatcher.dispatch {
                scheduledRefresh = null
                if (started && !closed) refreshInternal(forceBatteryRead = true)
            }
        }
    }

    private fun cancelScheduledRefresh() {
        scheduledRefresh?.cancel()
        scheduledRefresh = null
    }

    private fun hasFreshBattery(device: BluetoothDeviceCandidate): Boolean =
        state.deviceAddress.equals(device.address, ignoreCase = true) && state.hasBatteryData() && !state.isStale

    private fun publishSuccessfulRead(
        device: BluetoothDeviceCandidate,
        result: BluetoothBatteryReadResult.Success,
    ) {
        val values = result.values
        val freshState = SportX20BatteryState.create(
            deviceName = device.name,
            deviceAddress = device.address,
            connectionStatus = BluetoothConnectionStatus.CONNECTED,
            leftBatteryPercent = values.leftBatteryPercent,
            rightBatteryPercent = values.rightBatteryPercent,
            combinedBatteryPercent = values.combinedBatteryPercent,
            caseBatteryPercent = values.caseBatteryPercent,
            caseBatteryRange = values.caseBatteryRange,
            lastUpdatedAt = clock(),
            dataSource = result.dataSource,
            isStale = false,
            leftCharging = values.leftCharging,
            rightCharging = values.rightCharging,
        )
        stateStore.saveBatteryState(freshState)
        cachedBatteryState = freshState.copy(
            connectionStatus = BluetoothConnectionStatus.PAIRED_DISCONNECTED,
            dataSource = BluetoothBatteryDataSourceType.PERSISTED_CACHE,
            isStale = true,
        )
        emit(freshState)
    }

    private fun cachedStateWith(
        status: BluetoothConnectionStatus,
        device: BluetoothDeviceCandidate? = null,
        errorMessage: String? = null,
    ): SportX20BatteryState {
        val cached = cachedBatteryState
        return SportX20BatteryState.create(
            deviceName = device?.name ?: cached?.deviceName,
            deviceAddress = device?.address ?: cached?.deviceAddress,
            connectionStatus = status,
            leftBatteryPercent = cached?.leftBatteryPercent,
            rightBatteryPercent = cached?.rightBatteryPercent,
            combinedBatteryPercent = cached?.combinedBatteryPercent,
            caseBatteryPercent = cached?.caseBatteryPercent,
            caseBatteryRange = cached?.caseBatteryRange,
            lastUpdatedAt = cached?.lastUpdatedAt,
            dataSource = if (cached?.hasBatteryData() == true) {
                BluetoothBatteryDataSourceType.PERSISTED_CACHE
            } else {
                BluetoothBatteryDataSourceType.NONE
            },
            isStale = cached?.hasBatteryData() == true,
            errorMessage = errorMessage,
        )
    }

    private fun isCurrentRead(generation: Long, device: BluetoothDeviceCandidate): Boolean {
        return started &&
            !closed &&
            readInProgress &&
            generation == readGeneration &&
            selectedDevice?.address.equals(device.address, ignoreCase = true)
    }

    private fun cancelActiveRead() {
        cancelScheduledRefresh()
        readGeneration += 1L
        readInProgress = false
        activeRead?.cancel()
        activeRead = null
    }

    private fun emit(newState: SportX20BatteryState) {
        if (state == newState) return
        state = newState
        listeners.toList().forEach { it.onStateChanged(newState) }
    }

    companion object {
        const val REFRESH_INTERVAL_MILLIS = 5 * 60_000L
        const val RETRY_DELAY_MILLIS = 30_000L
        private const val MAX_QUICK_RETRIES = 3

        fun create(
            applicationContext: Context,
            preferences: SharedPreferences,
            dispatcher: BluetoothCallbackDispatcher,
        ): SportX20Monitor {
            val appContext = applicationContext.applicationContext
            val platform = AndroidBluetoothPlatform(appContext)
            val handler = Handler(Looper.getMainLooper())
            return SportX20Monitor(
                platform = platform,
                standardBatteryDataSource = StandardGattBatteryDataSource(platform),
                sportX20BatteryDataSource = SportX20BatteryDataSource(appContext),
                stateStore = SportX20StateStore(preferences),
                dispatcher = dispatcher,
                scheduler = BluetoothScheduler { delayMillis, action ->
                    val task = Runnable { action() }
                    handler.postDelayed(task, delayMillis)
                    BluetoothOperation { handler.removeCallbacks(task) }
                },
            )
        }
    }
}
