package com.custom.routemock

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.preference.PreferenceManager
import android.widget.EditText
import android.widget.SeekBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import com.custom.routemock.databinding.ActivityMainBinding
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var storage: StorageManager

    private val rawWaypoints = mutableListOf<LatLngPoint>()
    private var calculatedRoute = mutableListOf<LatLngPoint>()
    private var liveMarker: Marker? = null
    private val uiHandler = Handler(Looper.getMainLooper())

    private val livePositionUpdater = object : Runnable {
        override fun run() {
            val pos = MockLocationService.currentPosition
            if (MockLocationService.isRunning && pos != null) {
                updateLiveMarker(pos)
            }
            uiHandler.postDelayed(this, 1000L)
        }
    }

    private val gpxPickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@registerForActivityResult
        contentResolver.openInputStream(uri)?.use { stream ->
            val imported = RoutingAndRadarHelper.parseGpxStream(stream)
            if (imported.isNotEmpty()) {
                val favs = storage.getFavorites()
                favs.addAll(imported)
                storage.saveFavorites(favs)
                Toast.makeText(this, "${imported.size} Orte importiert!", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this, "Keine gültigen Punkte in der GPX-Datei gefunden.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this))
        Configuration.getInstance().userAgentValue = packageName

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        storage = StorageManager(this)

        requestPermissionsIfNeeded()
        setupMap()
        setupControls()
    }

    private fun setupMap() {
        binding.mapView.setTileSource(TileSourceFactory.MAPNIK)
        binding.mapView.setMultiTouchControls(true)
        binding.mapView.controller.setZoom(14.0)
        binding.mapView.controller.setCenter(GeoPoint(51.1310, 9.5460))

        val tapReceiver = object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                addWaypointAndRoute(LatLngPoint(p.latitude, p.longitude))
                return true
            }
            override fun longPressHelper(p: GeoPoint): Boolean {
                showSaveFavoriteDialog(p.latitude, p.longitude)
                return true
            }
        }
        binding.mapView.overlays.add(MapEventsOverlay(tapReceiver))
    }

    private fun addWaypointAndRoute(point: LatLngPoint) {
        rawWaypoints.add(point)
        recalculateRoadAutomatically()
    }

    private fun recalculateRoadAutomatically() {
        if (rawWaypoints.isEmpty()) {
            calculatedRoute.clear()
            redrawMap()
            binding.tvStatus.text = "v2.0 – Tippe auf die Karte für echte Straßenroute"
            return
        }
        if (rawWaypoints.size == 1) {
            calculatedRoute = rawWaypoints.toMutableList()
            redrawMap()
            binding.tvStatus.text = "Startpunkt gesetzt – tippe 2. Punkt für Straßenroute"
            return
        }

        binding.tvStatus.text = "Berechne echte Straße..."
        lifecycleScope.launch {
            val roadPoints = RoutingAndRadarHelper.calculateRoadRoute(rawWaypoints, binding.cbLoop.isChecked)
            calculatedRoute = roadPoints.toMutableList()
            redrawMap()
            val loopInfo = if (binding.cbLoop.isChecked) " (Kreis geschlossen)" else ""
            binding.tvStatus.text = "Straßenroute aktiv: ${calculatedRoute.size} Wegpunkte$loopInfo"
        }
    }

    private fun redrawMap() {
        val eventsOverlay = binding.mapView.overlays.firstOrNull()
        binding.mapView.overlays.clear()
        if (eventsOverlay != null) binding.mapView.overlays.add(eventsOverlay)

        if (calculatedRoute.size >= 2) {
            val routeLine = Polyline().apply {
                outlinePaint.color = Color.parseColor("#1565C0")
                outlinePaint.strokeWidth = 10f
                setPoints(calculatedRoute.map { GeoPoint(it.lat, it.lon) })
            }
            binding.mapView.overlays.add(routeLine)
        }

        rawWaypoints.forEachIndexed { index, pt ->
            val marker = Marker(binding.mapView).apply {
                position = GeoPoint(pt.lat, pt.lon)
                title = if (index == 0) "Start" else "Punkt ${index + 1}"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            binding.mapView.overlays.add(marker)
        }

        liveMarker?.let { binding.mapView.overlays.add(it) }
        binding.mapView.invalidate()
    }

    private fun updateLiveMarker(pos: LatLngPoint) {
        if (liveMarker == null) {
            liveMarker = Marker(binding.mapView).apply {
                title = "Aktueller Fake-Standort"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            }
            binding.mapView.overlays.add(liveMarker)
        }
        liveMarker?.position = GeoPoint(pos.lat, pos.lon)
        binding.mapView.invalidate()
    }
    private fun setupControls() {
        binding.seekSpeed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val speed = maxOf(1, progress)
                binding.tvSpeedLabel.text = "$speed km/h"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.cbLoop.setOnCheckedChangeListener { _, _ ->
            if (rawWaypoints.size >= 2) {
                recalculateRoadAutomatically()
            }
        }

        binding.btnUndo.setOnClickListener {
            if (rawWaypoints.isNotEmpty()) {
                rawWaypoints.removeAt(rawWaypoints.lastIndex)
                recalculateRoadAutomatically()
            }
        }

        binding.btnSaveRoute.setOnClickListener {
            if (calculatedRoute.isEmpty()) {
                Toast.makeText(this, "Keine Route zum Speichern vorhanden.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val input = EditText(this).apply { hint = "z.B. Route 1" }
            AlertDialog.Builder(this)
                .setTitle("Route speichern")
                .setView(input)
                .setPositiveButton("Speichern") { _, _ ->
                    val name = input.text.toString().ifBlank { "Route ${storage.getRoutes().size + 1}" }
                    val list = storage.getRoutes()
                    list.add(SavedRoute(name, calculatedRoute.toList(), binding.cbLoop.isChecked))
                    storage.saveRoutes(list)
                    Toast.makeText(this, "'$name' gespeichert!", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Abbrechen", null)
                .show()
        }

        binding.btnSavedRoutes.setOnClickListener {
            val routes = storage.getRoutes()
            if (routes.isEmpty()) {
                Toast.makeText(this, "Noch keine Routen gespeichert.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val names = routes.map { "${it.name} (${it.points.size} Pkt.)" }.toTypedArray()
            AlertDialog.Builder(this)
                .setTitle("Gespeicherte Routen (${routes.size})")
                .setItems(names) { _, which ->
                    val selected = routes[which]
                    AlertDialog.Builder(this)
                        .setTitle(selected.name)
                        .setPositiveButton("Route laden") { _, _ ->
                            rawWaypoints.clear()
                            rawWaypoints.add(selected.points.first())
                            if (selected.points.size > 1) rawWaypoints.add(selected.points[selected.points.size / 2])
                            calculatedRoute = selected.points.toMutableList()
                            binding.cbLoop.isChecked = selected.isLoop
                            redrawMap()
                            binding.mapView.controller.animateTo(GeoPoint(selected.points.first().lat, selected.points.first().lon))
                            binding.tvStatus.text = "Geladen: ${selected.name}"
                        }
                        .setNegativeButton("Löschen") { _, _ ->
                            routes.removeAt(which)
                            storage.saveRoutes(routes)
                            Toast.makeText(this, "'${selected.name}' gelöscht.", Toast.LENGTH_SHORT).show()
                        }
                        .setNeutralButton("Abbrechen", null)
                        .show()
                }
                .show()
        }

        binding.btnQuietRadar.setOnClickListener {
            val center = binding.mapView.mapCenter
            binding.tvStatus.text = "Suche ruhige Orte im Umkreis (5 km)..."
            lifecycleScope.launch {
                val quietPlaces = RoutingAndRadarHelper.findQuietPlaces(center.latitude, center.longitude)
                if (quietPlaces.isEmpty()) {
                    binding.tvStatus.text = "Keine ruhigen Orte im aktuellen Bereich gefunden."
                    return@launch
                }
                binding.tvStatus.text = "${quietPlaces.size} ruhige Orte gefunden"
                val names = quietPlaces.map { it.name }.toTypedArray()
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Ruhe-Radar Treffer")
                    .setItems(names) { _, which ->
                        val place = quietPlaces[which]
                        addWaypointAndRoute(LatLngPoint(place.lat, place.lon))
                        binding.mapView.controller.animateTo(GeoPoint(place.lat, place.lon))
                    }
                    .show()
            }
        }
        binding.btnFavorites.setOnClickListener {
            val favs = storage.getFavorites()
            if (favs.isEmpty()) {
                Toast.makeText(this, "Keine Favoriten vorhanden (Lange auf Karte drücken oder importieren).", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            val names = favs.map { it.name }.toTypedArray()
            AlertDialog.Builder(this)
                .setTitle("Favoriten (${favs.size})")
                .setItems(names) { _, which ->
                    val fav = favs[which]
                    AlertDialog.Builder(this)
                        .setTitle(fav.name)
                        .setPositiveButton("Zur Route hinzufügen") { _, _ ->
                            addWaypointAndRoute(LatLngPoint(fav.lat, fav.lon))
                            binding.mapView.controller.animateTo(GeoPoint(fav.lat, fav.lon))
                        }
                        .setNegativeButton("Löschen") { _, _ ->
                            favs.removeAt(which)
                            storage.saveFavorites(favs)
                            Toast.makeText(this, "'${fav.name}' gelöscht.", Toast.LENGTH_SHORT).show()
                        }
                        .setNeutralButton("Abbrechen", null)
                        .show()
                }
                .show()
        }

        binding.btnImport.setOnClickListener {
            val options = arrayOf("GPX-Datei aus alter App wählen", "Koordinaten / Link einfügen")
            AlertDialog.Builder(this)
                .setTitle("Favoriten übernehmen")
                .setItems(options) { _, which ->
                    if (which == 0) {
                        gpxPickerLauncher.launch("*/*")
                    } else {
                        showTextImportDialog()
                    }
                }
                .show()
        }

        binding.btnClear.setOnClickListener {
            rawWaypoints.clear()
            calculatedRoute.clear()
            redrawMap()
            binding.tvStatus.text = "v2.0 – Karte geleert"
        }

        binding.btnStart.setOnClickListener {
            if (calculatedRoute.isEmpty()) {
                Toast.makeText(this, "Bitte zuerst mindestens 1 Punkt auf der Karte setzen!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val speed = maxOf(1, binding.seekSpeed.progress).toFloat()
            val isLoop = binding.cbLoop.isChecked

            storage.setSimulationState(true, calculatedRoute, speed, isLoop)

            val intent = Intent(this, MockLocationService::class.java).apply {
                action = MockLocationService.ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
            binding.tvStatus.text = "Läuft (${speed.toInt()} km/h, ${calculatedRoute.size} Pkt.)"
        }

        binding.btnStop.setOnClickListener {
            val intent = Intent(this, MockLocationService::class.java).apply {
                action = MockLocationService.ACTION_STOP
            }
            startService(intent)
            liveMarker = null
            redrawMap()
            binding.tvStatus.text = "Simulation gestoppt"
        }
    }

    private fun showSaveFavoriteDialog(lat: Double, lon: Double) {
        val input = EditText(this).apply { hint = "Name des Favoriten" }
        AlertDialog.Builder(this)
            .setTitle("Ort als Favorit speichern?")
            .setView(input)
            .setPositiveButton("Speichern") { _, _ ->
                val name = input.text.toString().ifBlank { "Favorit ${storage.getFavorites().size + 1}" }
                val favs = storage.getFavorites()
                favs.add(FavoritePlace(name, lat, lon))
                storage.saveFavorites(favs)
                Toast.makeText(this, "Favorit '$name' gespeichert!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Abbrechen", null)
            .show()
    }

    private fun showTextImportDialog() {
        val input = EditText(this).apply { hint = "z.B. 51.2345, 9.4567 oder Google Maps Link" }
        AlertDialog.Builder(this)
            .setTitle("Koordinaten einfügen")
            .setView(input)
            .setPositiveButton("Importieren") { _, _ ->
                val pt = RoutingAndRadarHelper.extractCoordinatesFromText(input.text.toString())
                if (pt != null) {
                    showSaveFavoriteDialog(pt.lat, pt.lon)
                    binding.mapView.controller.animateTo(GeoPoint(pt.lat, pt.lon))
                } else {
                    Toast.makeText(this, "Keine gültigen Koordinaten erkannt.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Abbrechen", null)
            .show()
    }

    private fun requestPermissionsIfNeeded() {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = perms.filter {
            ActivityCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 100)
        }
    }

    override fun onResume() {
        super.onResume()
        binding.mapView.onResume()
        uiHandler.post(livePositionUpdater)
    }

    override fun onPause() {
        super.onPause()
        binding.mapView.onPause()
        uiHandler.removeCallbacks(livePositionUpdater)
    }
}

