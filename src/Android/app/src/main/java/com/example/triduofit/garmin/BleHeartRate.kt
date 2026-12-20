package com.example.triduofit.garmin

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import androidx.annotation.MainThread
import androidx.core.location.LocationManagerCompat
import java.util.UUID

private val HEART_RATE_SERVICE = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
private val MEASUREMENT = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
private val CLIENT_CONFIG = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

internal fun heartRatePermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)

// Bluetooth Heart Rate Service §3.1.1. Contact is optional, heart rate is little-endian.
internal fun decodeHeartRate(value: ByteArray): Int? {
    if (value.size < 2) return null
    val flags = value[0].toInt()
    if (flags and 0x06 == 0x04) return null // Contact supported but not detected.
    val wide = flags and 0x01 != 0
    val energyBytes = if (flags and 0x08 != 0) 2 else 0
    val rrBytes = value.size - (if (wide) 3 else 2) - energyBytes
    if (flags and 0x10 != 0) {
        if (rrBytes < 2 || rrBytes % 2 != 0) return null
    } else if (rrBytes != 0) return null
    val low = value[1].toInt() and 0xff
    val high = if (wide) value[2].toInt() and 0xff else 0
    return (low + (high shl 8)).takeIf { it in 1..255 } // Same range as the Connect IQ receiver.
}

// start() checks runtime grants. Revocation or Bluetooth shutdown can also race a callback.
@SuppressLint("MissingPermission")
internal class BleHeartRate(
    context: Context,
    private val onDevice: (address: String, name: String) -> Unit,
    private val onStatus: (String) -> Unit,
    private val onHeartRate: (Int) -> Unit
) {
    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var scan: ScanCallback? = null
    private var scanner: BluetoothLeScanner? = null
    private var connection: BluetoothGatt? = null
    private var retries = 0
    private val timeout = Runnable { connection?.let { reconnect(it.device) } }

    @MainThread
    fun start(address: String?) {
        close()
        retries = 0
        if (heartRatePermissions().any { app.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }) {
            return onStatus("Autorise la recherche de capteurs Bluetooth.")
        }
        withBluetooth {
            val adapter = app.getSystemService(BluetoothManager::class.java)?.adapter
            when {
                adapter == null -> onStatus("Bluetooth indisponible sur ce téléphone.")
                !adapter.isEnabled -> onStatus("Active le Bluetooth du téléphone.")
                address == null -> search(adapter)
                !BluetoothAdapter.checkBluetoothAddress(address) -> onStatus("Relance la recherche du capteur.")
                else -> connect(adapter.getRemoteDevice(address))
            }
        }
    }

    @MainThread
    fun close() {
        main.removeCallbacksAndMessages(null)
        val callback = scan
        scan = null
        if (callback != null) runCatching { scanner?.stopScan(callback) }
        scanner = null
        val gatt = connection
        connection = null
        if (gatt != null) {
            runCatching { gatt.disconnect() }
            runCatching { gatt.close() }
        }
    }

    private fun stop(message: String) {
        close()
        onStatus(message)
    }

    private inline fun withBluetooth(action: () -> Unit) {
        try {
            action()
        } catch (_: SecurityException) {
            stop("Vérifie les autorisations Bluetooth de HeavyFit.")
        } catch (_: IllegalStateException) {
            stop("Bluetooth indisponible. Réactive-le puis réessaie.")
        }
    }

    private fun search(adapter: BluetoothAdapter) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            val location = app.getSystemService(LocationManager::class.java)
            if (location != null && !LocationManagerCompat.isLocationEnabled(location)) {
                return onStatus("Active la localisation du téléphone pour la recherche Bluetooth.")
            }
        }
        val reader = adapter.bluetoothLeScanner ?: return onStatus("Recherche Bluetooth indisponible.")
        val found = mutableSetOf<String>()
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                main.post {
                    if (scan !== this) return@post
                    val address = result.device.address
                    if (found.add(address)) withBluetooth {
                        val name = result.scanRecord?.deviceName ?: result.device.name
                        onDevice(address, name?.takeIf { it.isNotBlank() } ?: "Capteur cardio")
                    }
                }
            }

            override fun onScanFailed(errorCode: Int) {
                main.post { if (scan === this) stop("Recherche interrompue. Réessaie dans quelques instants.") }
            }
        }
        scanner = reader
        scan = callback
        val filter = ScanFilter.Builder().setServiceUuid(ParcelUuid(HEART_RATE_SERVICE)).build()
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        reader.startScan(listOf(filter), settings, callback)
        main.postDelayed({
            if (scan === callback) stop(
                if (found.isEmpty()) "Aucun capteur trouvé. Active la diffusion de la fréquence cardiaque."
                else "Choisis ton capteur cardio."
            )
        }, 15_000L)
        onStatus("Recherche de capteurs cardio…")
    }

    private fun connect(device: BluetoothDevice) {
        connection = device.connectGatt(app, false, callbacks, BluetoothDevice.TRANSPORT_LE,
            BluetoothDevice.PHY_LE_1M_MASK, main)
        if (connection == null) return reconnect(device)
        main.postDelayed(timeout, 15_000L)
        onStatus("Connexion au capteur cardio…")
    }

    private fun reconnect(device: BluetoothDevice) {
        close()
        if (retries >= 3) return onStatus("Capteur inaccessible. Vérifie la diffusion puis relance la recherche.")
        val delay = 2_000L shl retries
        retries++
        main.postDelayed({ withBluetooth { connect(device) } }, delay)
        onStatus("Signal perdu. Reconnexion en cours…")
    }

    @Suppress("DEPRECATION")
    private fun subscribe(gatt: BluetoothGatt) {
        val measurement = gatt.getService(HEART_RATE_SERVICE)?.getCharacteristic(MEASUREMENT)
        val config = measurement?.getDescriptor(CLIENT_CONFIG)
        if (measurement == null || config == null ||
            measurement.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY == 0) {
            return stop("Ce capteur ne diffuse pas la fréquence cardiaque en Bluetooth.")
        }
        if (!gatt.setCharacteristicNotification(measurement, true)) return reconnect(gatt.device)
        val enable = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        val written = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(config, enable) == BluetoothStatusCodes.SUCCESS
        } else {
            config.setValue(enable) && gatt.writeDescriptor(config)
        }
        if (!written) reconnect(gatt.device)
    }

    // connectGatt posts callbacks to main. Ignore any late events from a previous connection.
    private val callbacks = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (gatt !== connection) return
            withBluetooth {
                if (status != BluetoothGatt.GATT_SUCCESS || newState == BluetoothProfile.STATE_DISCONNECTED) {
                    reconnect(gatt.device)
                } else if (newState == BluetoothProfile.STATE_CONNECTED && !gatt.discoverServices()) {
                    reconnect(gatt.device)
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (gatt !== connection) return
            withBluetooth {
                if (status == BluetoothGatt.GATT_SUCCESS) subscribe(gatt) else reconnect(gatt.device)
            }
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (gatt !== connection || descriptor.uuid != CLIENT_CONFIG) return
            if (status != BluetoothGatt.GATT_SUCCESS) return reconnect(gatt.device)
            main.removeCallbacks(timeout)
            main.postDelayed(timeout, 15_000L)
            onStatus("Capteur connecté. En attente du cardio…")
        }

        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                characteristic.value?.let { receive(gatt, characteristic, it) }
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray
        ) = receive(gatt, characteristic, value)

        private fun receive(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            if (gatt !== connection || characteristic.uuid != MEASUREMENT) return
            main.removeCallbacks(timeout)
            main.postDelayed(timeout, 15_000L)
            retries = 0
            val bpm = decodeHeartRate(value)
                ?: return onStatus("Signal cardio absent. Vérifie le contact de la montre.")
            onHeartRate(bpm)
        }
    }
}
