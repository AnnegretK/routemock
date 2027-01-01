package com.custom.routemock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import kotlin.math.*

class MockLocationService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var simulationJob: Job? = null
    private lateinit var locationManager: LocationManager
    private lateinit var storageManager: StorageManager

    companion object {
        const val CHANNEL_ID = "RouteMockChannel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        var isRunning = false
        var currentPosition: LatLngPoint? = null
    }

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        storageManager = StorageManager(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSimulation()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                val points = storageManager.getActivePoints()
                val speedKmh = storageManager.getActiveSpeed()
                val isLoop = storageManager.getActiveLoop()

                if (points.isNotEmpty()) {
                    startForeground(NOTIFICATION_ID, buildNotification("Simulation aktiv (${speedKmh.toInt()} km/h)"))
                    startSimulation(points, speedKmh, isLoop)
                }
            }
        }
        return START_STICKY
    }

    private fun setupTestProvider() {
        try {
            if (locationManager.allProviders.contains(LocationManager.GPS_PROVIDER)) {
                locationManager.removeTestProvider(LocationManager.GPS_PROVIDER)
            }
        } catch (_: Exception) {}

        try {
            locationManager.addTestProvider(
                LocationManager.GPS_PROVIDER,
                false, false, false, false, true, true, true,
                ProviderProperties.POWER_USAGE_LOW,
                ProviderProperties.ACCURACY_FINE
            )
            locationManager.setTestProviderEnabled(LocationManager.GPS_PROVIDER, true)
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    private fun startSimulation(points: List<LatLngPoint>, speedKmh: Float, isLoop: Boolean) {
        simulationJob?.cancel()
        isRunning = true
        setupTestProvider()

        simulationJob = serviceScope.launch {
            // Einzelner fester Standort (kein Routing)
            if (points.size == 1) {
                while (isActive) {
                    pushLocation(points[0].lat, points[0].lon, 0f)
                    delay(1000L)
                }
                return@launch
            }

            // Route abfahren (inkl. geschlossener Kreis)
            var currentIndex = 0
            var segmentProgressMeters = 0.0
            val updateIntervalMs = 500L // Aktualisierung alle 0,5 Sekunden

            while (isActive) {
                val p1 = points[currentIndex]
                val nextIndex = if (currentIndex + 1 < points.size) currentIndex + 1 else 0

                // Falls kein Kreis gewünscht und am Ende angekommen -> letzten Punkt halten
                if (!isLoop && currentIndex == points.size - 1) {
                    pushLocation(p1.lat, p1.lon, 0f)
                    delay(1000L)
                    continue
                }

                val p2 = points[nextIndex]
                val segmentDistance = calculateDistanceMeters(p1, p2)
                val speedMetersPerSec = (speedKmh * 1000.0) / 3600.0
                val stepMeters = speedMetersPerSec * (updateIntervalMs / 1000.0)

                if (segmentDistance < 0.5) {
                    currentIndex = nextIndex
                    segmentProgressMeters = 0.0
                    continue
                }

                segmentProgressMeters += stepMeters

                if (segmentProgressMeters >= segmentDistance) {
                    segmentProgressMeters -= segmentDistance
                    currentIndex = nextIndex
                } else {
                    val fraction = segmentProgressMeters / segmentDistance
                    val lat = p1.lat + (p2.lat - p1.lat) * fraction
                    val lon = p1.lon + (p2.lon - p1.lon) * fraction
                    pushLocation(lat, lon, speedMetersPerSec.toFloat())
                }

                delay(updateIntervalMs)
            }
        }
    }

    private fun pushLocation(lat: Double, lon: Double, speedMps: Float) {
        currentPosition = LatLngPoint(lat, lon)
        val mockLocation = Location(LocationManager.GPS_PROVIDER).apply {
            latitude = lat
            longitude = lon
            altitude = 50.0
            time = System.currentTimeMillis()
            elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            accuracy = 3.0f
            speed = speedMps
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                bearingAccuracyDegrees = 1.0f
                verticalAccuracyMeters = 1.0f
                speedAccuracyMetersPerSecond = 0.5f
            }
        }
        try {
            locationManager.setTestProviderLocation(LocationManager.GPS_PROVIDER, mockLocation)
        } catch (_: Exception) {}
    }

    private fun stopSimulation() {
        isRunning = false
        simulationJob?.cancel()
        storageManager.setSimulationState(false, emptyList(), 15f, true)
        try {
            locationManager.removeTestProvider(LocationManager.GPS_PROVIDER)
        } catch (_: Exception) {}
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun calculateDistanceMeters(p1: LatLngPoint, p2: LatLngPoint): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(p2.lat - p1.lat)
        val dLon = Math.toRadians(p2.lon - p1.lon)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(p1.lat)) * cos(Math.toRadians(p2.lat)) * sin(dLon / 2).pow(2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Standort-Simulation", NotificationManager.IMPORTANCE_LOW)
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("RouteMock läuft")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

