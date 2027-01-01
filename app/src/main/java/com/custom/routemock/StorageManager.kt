package com.custom.routemock

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class StorageManager(context: Context) {
    private val prefs = context.getSharedPreferences("routemock_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    // --- Routen speichern & laden ---
    fun saveRoutes(routes: List<SavedRoute>) {
        prefs.edit().putString("saved_routes", gson.toJson(routes)).apply()
    }

    fun getRoutes(): MutableList<SavedRoute> {
        val json = prefs.getString("saved_routes", null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<SavedRoute>>() {}.type
        return gson.fromJson(json, type) ?: mutableListOf()
    }

    // --- Favoriten speichern & laden ---
    fun saveFavorites(favorites: List<FavoritePlace>) {
        prefs.edit().putString("saved_favorites", gson.toJson(favorites)).apply()
    }

    fun getFavorites(): MutableList<FavoritePlace> {
        val json = prefs.getString("saved_favorites", null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<FavoritePlace>>() {}.type
        return gson.fromJson(json, type) ?: mutableListOf()
    }

    // --- Aktive Simulation merken (wichtig für Neustart nach Flugmodus) ---
    fun setSimulationState(isRunning: Boolean, points: List<LatLngPoint>, speedKmh: Float, isLoop: Boolean) {
        prefs.edit()
            .putBoolean("was_running", isRunning)
            .putString("active_points", gson.toJson(points))
            .putFloat("active_speed", speedKmh)
            .putBoolean("active_loop", isLoop)
            .apply()
    }

    fun wasSimulationRunning(): Boolean = prefs.getBoolean("was_running", false)

    fun getActivePoints(): List<LatLngPoint> {
        val json = prefs.getString("active_points", null) ?: return emptyList()
        val type = object : TypeToken<List<LatLngPoint>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }

    fun getActiveSpeed(): Float = prefs.getFloat("active_speed", 15f)
    fun getActiveLoop(): Boolean = prefs.getBoolean("active_loop", true)
}

