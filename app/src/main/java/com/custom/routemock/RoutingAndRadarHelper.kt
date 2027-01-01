package com.custom.routemock

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object RoutingAndRadarHelper {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    // 1. Echte Straßen/Wege über OSRM berechnen (inkl. optionalem Rückweg zum Startpunkt für geschlossenen Kreis)
    suspend fun calculateRoadRoute(waypoints: List<LatLngPoint>, closeLoop: Boolean): List<LatLngPoint> = withContext(Dispatchers.IO) {
        if (waypoints.size < 2) return@withContext waypoints

        val routePoints = waypoints.toMutableList()
        if (closeLoop) {
            routePoints.add(waypoints.first()) // Rückroute über echte Straßen zum Startpunkt
        }

        val coordsString = routePoints.joinToString(";") { "${it.lon},${it.lat}" }
        val url = "https://project-osrm.org"

        try {
            val request = Request.Builder().url(url).header("User-Agent", "RouteMockApp/1.0").build()
            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return@withContext routePoints

            val json = JSONObject(body)
            val routes = json.getJSONArray("routes")
            if (routes.length() > 0) {
                val geometry = routes.getJSONObject(0).getJSONObject("geometry")
                val coordinates = geometry.getJSONArray("coordinates")
                val result = mutableListOf<LatLngPoint>()
                for (i in 0 until coordinates.length()) {
                    val coord = coordinates.getJSONArray(i)
                    result.add(LatLngPoint(coord.getDouble(1), coord.getDouble(0)))
                }
                if (result.isNotEmpty()) return@withContext result
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return@withContext routePoints // Fallback auf direkte Linien, falls offline
    }

    // 2. Ruhe-Radar über Overpass API (Aussichtspunkte, Schutzhütten, Ruinen, Lichtungen)
    suspend fun findQuietPlaces(lat: Double, lon: Double, radiusMeters: Int = 5000): List<FavoritePlace> = withContext(Dispatchers.IO) {
        val query = """
            [out:json][timeout:15];
            (
              node["tourism"="viewpoint"](around:$radiusMeters,$lat,$lon);
              node["amenity"="shelter"](around:$radiusMeters,$lat,$lon);
              node["historic"="ruins"](around:$radiusMeters,$lat,$lon);
              node["leisure"="picnic_table"](around:$radiusMeters,$lat,$lon);
            );
            out body 25;
        """.trimIndent()

        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val url = "https://overpass-api.de"
        val results = mutableListOf<FavoritePlace>()

        try {
            val request = Request.Builder().url(url).header("User-Agent", "RouteMockApp/1.0").build()
            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return@withContext results

            val elements = JSONObject(body).getJSONArray("elements")
            for (i in 0 until elements.length()) {
                val el = elements.getJSONObject(i)
                val pLat = el.getDouble("lat")
                val pLon = el.getDouble("lon")
                val tags = el.optJSONObject("tags")
                val rawName = tags?.optString("name", "") ?: ""
                val type = when {
                    tags?.optString("tourism") == "viewpoint" -> "Aussichtspunkt"
                    tags?.optString("amenity") == "shelter" -> "Schutzhütte"
                    tags?.optString("historic") == "ruins" -> "Ruine / Lost Place"
                    else -> "Ruhiger Rastplatz"
                }
                val title = if (rawName.isNotEmpty()) "$rawName ($type)" else type
                results.add(FavoritePlace(title, pLat, pLon))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return@withContext results
    }

    // 3. GPX-Datei aus alter App einlesen (Wegpunkte & Favoriten)
    fun parseGpxStream(inputStream: InputStream): List<FavoritePlace> {
        val places = mutableListOf<FavoritePlace>()
        try {
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(inputStream, null)

            var eventType = parser.eventType
            var currentLat: Double? = null
            var currentLon: Double? = null
            var currentName: String? = null
            var insideTag = false

            while (eventType != XmlPullParser.END_DOCUMENT) {
                val tagName = parser.name
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        if (tagName == "wpt" || tagName == "trkpt" || tagName == "rtept") {
                            currentLat = parser.getAttributeValue(null, "lat")?.toDoubleOrNull()
                            currentLon = parser.getAttributeValue(null, "lon")?.toDoubleOrNull()
                            currentName = null
                            insideTag = true
                        } else if (insideTag && tagName == "name") {
                            currentName = parser.nextText()
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (tagName == "wpt" || tagName == "trkpt" || tagName == "rtept") {
                            if (currentLat != null && currentLon != null) {
                                val title = currentName?.takeIf { it.isNotBlank() } ?: "Import #${places.size + 1}"
                                places.add(FavoritePlace(title, currentLat, currentLon))
                            }
                            insideTag = false
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return places
    }

    // 4. Koordinaten aus Text oder Google-Maps-Link extrahieren
    fun extractCoordinatesFromText(text: String): LatLngPoint? {
        val regex = Regex("""(-?\d{1,2}\.\d+)[,\s]+(-?\d{1,3}\.\d+)""")
        val match = regex.find(text) ?: return null
        val lat = match.groupValues[1].toDoubleOrNull() ?: return null
        val lon = match.groupValues[2].toDoubleOrNull() ?: return null
        return if (lat in -90.0..90.0 && lon in -180.0..180.0) LatLngPoint(lat, lon) else null
    }
}

