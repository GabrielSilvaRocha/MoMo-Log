package br.com.mo2log.mobile.bluetooth

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context

/** Le a bateria pelo canal da Soundcore. Sem esse canal no fone, responde que nao ha leitura. */
class SportX20BatteryDataSource(context: Context) : BluetoothBatteryDataSource {
    private val bluetoothManager = context.applicationContext.getSystemService(BluetoothManager::class.java)
    private val reader = SoundcoreBatteryReader()

    override fun readBattery(
        device: BluetoothDeviceCandidate,
        callback: (BluetoothBatteryReadResult) -> Unit,
    ): BluetoothOperation {
        val bonded: BluetoothDevice?
        val service = try {
            bonded = bluetoothManager?.adapter?.bondedDevices
                ?.firstOrNull { it.address.equals(device.address, ignoreCase = true) }
            SoundcoreProtocol.findService(bonded?.uuids.orEmpty().map { it.uuid })
        } catch (_: SecurityException) {
            callback(BluetoothBatteryReadResult.Failure("Permissao Bluetooth indisponivel"))
            return CompletedBluetoothOperation
        }
        if (bonded == null || service == null) {
            callback(BluetoothBatteryReadResult.Unavailable)
            return CompletedBluetoothOperation
        }
        reader.read(bonded, service) { result ->
            callback(
                result.battery?.toReadResult()
                    ?: BluetoothBatteryReadResult.Failure(result.errorMessage ?: "Leitura de bateria sem resposta"),
            )
        }
        return BluetoothOperation { reader.cancel() }
    }

    override fun close() = reader.cancel()
}

internal fun SoundcoreBatteryReading.toReadResult() = BluetoothBatteryReadResult.Success(
    values = BluetoothBatteryValues(
        leftBatteryPercent = leftPercent,
        rightBatteryPercent = rightPercent,
        caseBatteryPercent = casePercent,
        leftCharging = leftCharging,
        rightCharging = rightCharging,
    ),
    dataSource = BluetoothBatteryDataSourceType.SPORT_X20_PROPRIETARY_PROTOCOL,
)
