package com.example.triduofit.garmin

import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

internal enum class WatchMode { BLUETOOTH, CONNECT_IQ }

internal data class WatchDevice(val mode: WatchMode, val id: String, val name: String)

internal val LocalWatch = staticCompositionLocalOf<WatchMonitor?> { null }

// One transport for all destinations, including transitions between two exercises.
internal class WatchMonitor(private val context: Context) {
    private val preferences = context.getSharedPreferences("garmin", Context.MODE_PRIVATE)
    private val handler = Handler(Looper.getMainLooper())
    private var stopLink: (() -> Unit)? = null
    private var iq: ConnectIqLink? = null
    private var visible = false
    private var lastTime = 0L
    private val events = MutableSharedFlow<WatchReading>(extraBufferCapacity = 16)
    val readings = events.asSharedFlow()
    val devices = mutableStateMapOf<String, String>()
    var selected by mutableStateOf(restore())
        private set
    var searching by mutableStateOf<WatchMode?>(null)
        private set
    var status by mutableStateOf("")
        private set
    var latest by mutableStateOf<WatchReading?>(null)
        private set

    private fun restore(): WatchDevice? {
        val mode = WatchMode.entries.find { it.name == preferences.getString("mode", null) } ?: return null
        val id = preferences.getString("id", null) ?: return null
        return WatchDevice(mode, id, preferences.getString("name", null) ?: "Garmin")
    }

    fun select(device: WatchDevice?) {
        preferences.edit().apply {
            if (device == null) clear() else {
                putString("mode", device.mode.name)
                putString("id", device.id)
                putString("name", device.name)
            }
        }.apply()
        selected = device
        restart()
    }

    fun resume() {
        visible = true
        restart(searching)
    }

    fun pause() {
        visible = false
        stop()
    }

    private fun stop() {
        stopLink?.invoke()
        stopLink = null
        iq = null
        handler.removeCallbacksAndMessages(null)
        latest = null
        devices.clear()
        status = ""
    }

    fun restart(scan: WatchMode? = null) {
        stop()
        searching = scan
        if (!visible) return
        val mode = scan ?: selected?.mode ?: return
        val id = if (scan == null) selected?.id else null
        lastTime = 0L
        fun found(key: String, label: String) { devices[key] = label }
        when (mode) {
            WatchMode.BLUETOOTH -> {
                if (!hasBluetoothPermissions(context)) {
                    status = "Autorise la recherche Bluetooth pour voir ton cardio."
                    return
                }
                val link = BleHeartRate(context, ::found, ::updateStatus) { bpm ->
                    receive(WatchReading(System.currentTimeMillis(), bpm))
                }
                stopLink = link::close
                link.start(id)
            }
            WatchMode.CONNECT_IQ -> {
                val link = ConnectIqLink(context, id, ::found, ::updateStatus, ::receive)
                iq = link
                stopLink = link::close
                link.start()
            }
        }
    }

    fun sendCoach(state: WristState) { iq?.sendCoach(state) }

    fun openWatchApp() { iq?.openWatchApp() }

    private fun updateStatus(message: String) {
        handler.removeCallbacks(expired)
        latest = null
        status = message
    }

    private val expired = Runnable { updateStatus("Signal perdu. Vérifie la diffusion sur la montre.") }

    private fun receive(reading: WatchReading) {
        if (!visible || searching != null || selected == null || reading.atMs <= lastTime) return
        lastTime = reading.atMs
        latest = reading
        status = "Mesures reçues"
        events.tryEmit(reading)
        handler.removeCallbacks(expired)
        handler.postDelayed(expired, SIGNAL_TIMEOUT_MS)
    }
}

internal fun hasBluetoothPermissions(context: Context) = heartRatePermissions().all {
    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
}

@Composable
internal fun WatchProvider(content: @Composable () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val monitor = remember(context) { WatchMonitor(context) }
    LifecycleStartEffect(monitor) {
        monitor.resume()
        onStopOrDispose { monitor.pause() }
    }
    CompositionLocalProvider(LocalWatch provides monitor, content = content)
}

@Composable
internal fun CollectReadings(onReading: (WatchReading) -> Unit) {
    val monitor = LocalWatch.current ?: return
    val receive by rememberUpdatedState(onReading)
    LaunchedEffect(monitor) { monitor.readings.collect { receive(it) } }
}
