package com.example.triduofit.gym

import android.app.Activity
import android.app.ActivityManager
import android.app.ActivityOptions
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

// On the Flip7 both panels are built in. Other displays (casting, DeX) must
// never receive the workout. Android still controls access and the lock screen.
@Composable
internal fun FollowCoverDisplay() {
    if (Build.VERSION.SDK_INT < 30 || !Build.MODEL.startsWith("SM-F766")) return
    val view = LocalView.current
    val activity = view.context as? Activity ?: return
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(activity, lifecycle) {
        // Scope the exception to the workout destination, never to the launcher.
        activity.setShowWhenLocked(true)
        activity.setTurnScreenOn(true)
        val displays = activity.getSystemService(DisplayManager::class.java)
        val manager = activity.getSystemService(ActivityManager::class.java)
        val coverId = 1
        val handler = Handler(Looper.getMainLooper())
        val sensors = activity.getSystemService(SensorManager::class.java)
        val hinge = sensors.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE)
        var armed = false
        var opened = false
        val disarm = Runnable { armed = false }
        fun checkTransition(closing: Boolean = false) {
            if (!armed || activity.isFinishing || activity.isDestroyed) return
            val inner = displays.getDisplay(Display.DEFAULT_DISPLAY) ?: return
            val cover = displays.getDisplay(coverId) ?: return
            if (!closing && (inner.state == Display.STATE_ON ||
                    cover.state !in listOf(Display.STATE_ON, Display.STATE_DOZE, Display.STATE_DOZE_SUSPEND))) return
            if (view.display?.displayId == coverId) return
            val intent = Intent(activity, activity.javaClass)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val allowed = manager.isActivityStartAllowedOnDisplay(activity, coverId, intent)
            android.util.Log.i("FamilyFitCover", "Fold detected, transfer allowed=$allowed")
            if (!allowed) return
            val options = ActivityOptions.makeBasic().setLaunchDisplayId(coverId)
            try {
                activity.startActivity(intent, options.toBundle())
                armed = false
            } catch (_: SecurityException) {
                // A locked cover can reject the transfer. Reopening restores the saved step.
            } catch (_: IllegalArgumentException) {
                // The cover can disappear during a rapid fold/unfold.
            }
        }
        val angleListener = object : SensorEventListener {
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            override fun onSensorChanged(event: SensorEvent) {
                val angle = event.values[0]
                if (angle > 35f) opened = true
                if (opened && angle <= 8f) {
                    opened = false
                    checkTransition(closing = true)
                }
            }
        }
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(id: Int) = onDisplayChanged(id)
            override fun onDisplayRemoved(id: Int) = Unit
            override fun onDisplayChanged(id: Int) {
                if (id == Display.DEFAULT_DISPLAY || id == coverId) checkTransition()
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    handler.removeCallbacks(disarm)
                    armed = view.display?.displayId == Display.DEFAULT_DISPLAY
                    opened = false
                    if (armed && hinge != null) {
                        sensors.registerListener(angleListener, hinge, SensorManager.SENSOR_DELAY_UI)
                    }
                    android.util.Log.i("FamilyFitCover", "Workout display=${view.display?.displayId}, armed=$armed")
                }
                Lifecycle.Event.ON_PAUSE -> {
                    sensors.unregisterListener(angleListener)
                    checkTransition()
                    handler.postDelayed(disarm, 1200)
                }
                else -> Unit
            }
        }
        displays.registerDisplayListener(listener, handler)
        lifecycle.addObserver(observer)
        onDispose {
            activity.setTurnScreenOn(false)
            activity.setShowWhenLocked(false)
            handler.removeCallbacks(disarm)
            sensors.unregisterListener(angleListener)
            displays.unregisterDisplayListener(listener)
            lifecycle.removeObserver(observer)
        }
    }
}
