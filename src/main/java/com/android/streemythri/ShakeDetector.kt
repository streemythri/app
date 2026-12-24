package com.android.streemythri

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.sqrt

object SosBus {
    val pendingSos = MutableStateFlow(false)
    fun fire() {
        pendingSos.value = true
    }
}

class ShakeService : Service() {

    private lateinit var sm: SensorManager
    private var listener: SensorEventListener? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannels()
        startAsForeground()
        startListening()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        listener?.let { sm.unregisterListener(it) }
        listener = null
        super.onDestroy()
    }

    private fun createChannels() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_MONITOR, "Safety monitoring",
                NotificationManager.IMPORTANCE_LOW
            )
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SOS, "SOS alerts",
                NotificationManager.IMPORTANCE_HIGH
            )
        )
    }

    private fun openAppIntent(): PendingIntent {
        val i = Intent(this, MainActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        return PendingIntent.getActivity(
            this, 0, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun startAsForeground() {
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_MONITOR)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Stree Mythri Safety Mode is ON")
            .setContentText("Shake your phone to trigger SOS")
            .setOngoing(true)
            .setContentIntent(openAppIntent())
            .build()

        val type = if (Build.VERSION.SDK_INT >= 34)
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, NOTIF_ID, notification, type)
    }


    private fun startListening() {
        sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val gyro = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

        val accelThreshold = 18f
        val gyroThreshold = 6f
        val cooldownMs = 5000L

        var accelHit = false
        var gyroHit = false
        var windowStart = 0L
        var lastTrigger = 0L

        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val now = System.currentTimeMillis()
                val mag = sqrt(
                    e.values[0] * e.values[0] +
                            e.values[1] * e.values[1] +
                            e.values[2] * e.values[2]
                )

                if (now - windowStart > 1000) {
                    accelHit = false
                    gyroHit = false
                    windowStart = now
                }
                when (e.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> if (mag > accelThreshold) accelHit = true
                    Sensor.TYPE_GYROSCOPE -> if (mag > gyroThreshold) gyroHit = true
                }
                val ok = if (gyro == null) accelHit else (accelHit && gyroHit)
                if (ok && now - lastTrigger > cooldownMs) {
                    lastTrigger = now
                    accelHit = false
                    gyroHit = false
                    onShakeDetected()
                }
            }

            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        listener = l

        accel?.let { sm.registerListener(l, it, SensorManager.SENSOR_DELAY_GAME) }
        gyro?.let { sm.registerListener(l, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    private fun onShakeDetected() {
        // 1. Tell the UI to run the SOS flow (works if the app is alive in memory)
        SosBus.fire()

        // 2. Bring the app to the front.
        val launch = Intent(this, MainActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        val canStartDirectly = Build.VERSION.SDK_INT < 29 || Settings.canDrawOverlays(this)
        if (canStartDirectly) {
            try {
                startActivity(launch)
            } catch (_: Exception) {
            }
        }

        // 3. Fallback: high-priority full-screen notification (works on lock screen / when
        //    background launch is blocked, if the user allowed full-screen intents)
        val pi = PendingIntent.getActivity(
            this, 1, launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(this, CHANNEL_SOS)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("SOS triggered")
            .setContentText("Tap to open Stree Mythri")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        // POST_NOTIFICATIONS must be granted on Android 13+ before notify()
        val hasNotifPermission = Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

        if (hasNotifPermission) {
            getSystemService(NotificationManager::class.java).notify(SOS_NOTIF_ID, n)
        }
    }

    companion object {
        private const val CHANNEL_MONITOR = "safety_monitor"
        private const val CHANNEL_SOS = "sos_alert"
        private const val NOTIF_ID = 101
        private const val SOS_NOTIF_ID = 102

        fun start(context: Context) {
            val i = Intent(context, ShakeService::class.java)
            ContextCompat.startForegroundService(context, i)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ShakeService::class.java))
        }
    }
}