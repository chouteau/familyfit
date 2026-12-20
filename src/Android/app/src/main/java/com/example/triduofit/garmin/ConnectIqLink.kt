package com.example.triduofit.garmin

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.garmin.android.connectiq.ConnectIQ
import com.garmin.android.connectiq.IQApp
import com.garmin.android.connectiq.IQDevice

internal const val WATCH_APP_ID = "434d44a4d78b468cbd673ab19f0934c8"
private const val LEGACY_APP_ID = "f35e2448cc08403684b4fda0e609bbb7"

internal class ConnectIqLink(
    private val context: Context,
    private val selected: String?,
    private val onDevice: (String, String) -> Unit,
    private val onStatus: (String) -> Unit,
    private val onReading: (WatchReading) -> Unit
) : ConnectIQ.ConnectIQListener {
    private val main = Handler(Looper.getMainLooper())
    private val sdk = ConnectIQ.getInstance(context, ConnectIQ.IQConnectType.WIRELESS)
    private val app = IQApp(WATCH_APP_ID)
    private var watch: IQDevice? = null
    private var connected = false
    private var closed = false

    fun start() {
        onStatus("Ouverture de Garmin Connect…")
        try {
            sdk.initialize(context, false, this)
        } catch (_: Exception) {
            onStatus("Impossible de démarrer Garmin Connect. Ouvre l’application puis réessaie.")
        }
    }

    private fun dispatch(block: () -> Unit) {
        main.post {
            if (!closed) {
                try { block() }
                catch (_: Exception) { onStatus("Garmin Connect indisponible. Relance la connexion.") }
            }
        }
    }

    override fun onSdkReady() = dispatch {
        val devices = sdk.knownDevices.orEmpty()
        if (selected == null) {
            onStatus(if (devices.isEmpty()) "Associe ta montre dans Garmin Connect." else "Choisis ta montre.")
            devices.forEach { onDevice(it.deviceIdentifier.toString(), it.friendlyName ?: "Garmin") }
            return@dispatch
        }
        val device = devices.firstOrNull { it.deviceIdentifier.toString() == selected }
        if (device == null) {
            onStatus("Montre introuvable. Vérifie le couplage dans Garmin Connect.")
            return@dispatch
        }
        watch = device
        sdk.registerForDeviceEvents(device) { updated, status ->
            if (updated?.deviceIdentifier == device.deviceIdentifier) dispatch { update(device, status) }
        }
        update(device, sdk.getDeviceStatus(device))
    }

    private fun update(device: IQDevice, status: IQDevice.IQDeviceStatus?) {
        if (status != IQDevice.IQDeviceStatus.CONNECTED) {
            connected = false
            onStatus("Montre déconnectée. Vérifie Garmin Connect et le Bluetooth.")
            return
        }
        if (connected) return
        onStatus("Ouvre HeavyFit Reps sur ta montre.")
        listen(device, app)
        // Existing installations still provide heart rate and wrist movement.
        runCatching { listen(device, IQApp(LEGACY_APP_ID)) }
        connected = true
    }

    private fun listen(device: IQDevice, target: IQApp) {
        sdk.registerForAppEvents(device, target) { source, sender, messages, result ->
            if (source?.deviceIdentifier != device.deviceIdentifier ||
                !sender?.applicationId?.replace("-", "").equals(target.applicationId.replace("-", ""), ignoreCase = true)) return@registerForAppEvents
            dispatch {
                if (!connected) return@dispatch
                if (result != ConnectIQ.IQMessageStatus.SUCCESS) {
                    onStatus("Transmission interrompue. Vérifie la montre.")
                } else {
                    val now = System.currentTimeMillis()
                    messages.orEmpty().mapNotNull { WatchReading.decode(it, now) }
                        .sortedBy { it.atMs }.forEach(onReading)
                }
            }
        }
    }

    override fun onInitializeError(error: ConnectIQ.IQSdkErrorStatus?) = dispatch {
        onStatus(when (error) {
            ConnectIQ.IQSdkErrorStatus.GCM_NOT_INSTALLED -> "Installe Garmin Connect sur ce téléphone."
            ConnectIQ.IQSdkErrorStatus.GCM_UPGRADE_NEEDED -> "Mets Garmin Connect à jour."
            else -> "Ouvre Garmin Connect puis réessaie."
        })
    }

    override fun onSdkShutDown() = dispatch { onStatus("Garmin Connect arrêté. Relance la connexion.") }

    private var sending = false
    private var queued: WristState? = null
    private var generation = 0

    fun sendCoach(state: WristState) {
        val device = watch ?: return
        if (!connected || closed) return
        if (sending) {
            queued = state
            return
        }
        sending = true
        val ticket = ++generation
        fun advance() {
            if (generation != ticket || !sending || closed) return
            sending = false
            val next = queued
            queued = null
            if (next != null) sendCoach(next)
        }
        main.postDelayed({ advance() }, 3000)
        try {
            sdk.sendMessage(device, app, state.packet(System.currentTimeMillis())) { _, _, _ ->
                dispatch { advance() }
            }
        } catch (_: Exception) { advance() }
    }

    fun openWatchApp() = dispatch {
        val device = watch
        if (device == null || !connected) {
            onStatus("Vérifie la connexion de la montre dans Garmin Connect.")
            return@dispatch
        }
        onStatus("Demande envoyée. Regarde ta montre.")
        sdk.openApplication(device, app) { _, _, result ->
            dispatch {
                onStatus(when (result) {
                    ConnectIQ.IQOpenApplicationStatus.PROMPT_SHOWN_ON_DEVICE -> "Confirme l’ouverture sur la montre avec START."
                    ConnectIQ.IQOpenApplicationStatus.APP_IS_NOT_INSTALLED -> "HeavyFit Reps n’est pas détectée sur la montre. Vérifie son installation."
                    ConnectIQ.IQOpenApplicationStatus.APP_IS_ALREADY_RUNNING -> "HeavyFit Reps est ouverte. En attente des mesures."
                    else -> "Sur la montre, appuie sur START puis choisis HeavyFit Reps dans la liste des activités."
                })
            }
        }
    }

    fun close() {
        closed = true
        watch?.let {
            runCatching { sdk.unregisterForApplicationEvents(it, app) }
            runCatching { sdk.unregisterForDeviceEvents(it) }
        }
        runCatching { sdk.shutdown(context) }
    }
}
