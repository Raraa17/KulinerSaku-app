package com.example.tugasweek12.data

import android.location.Location
import com.example.tugasweek12.model.RouteInfo
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object OsrmRoutingService {

    fun fetchRoute(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double,
        onResult: (RouteInfo) -> Unit
    ) {
        val urlStr =
            "https://router.project-osrm.org/route/v1/driving/$startLon,$startLat;$endLon,$endLat?overview=full&geometries=geojson&steps=true"

        Thread {
            var success = false
            try {
                val url = URL(urlStr)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("User-Agent", "LokaRasaITS/1.0 (Android)")
                connection.connectTimeout = 7000
                connection.readTimeout = 7000

                if (connection.responseCode == 200) {
                    val responseText = BufferedReader(InputStreamReader(connection.inputStream)).use {
                        it.readText()
                    }

                    val jsonRoot = JSONObject(responseText)
                    val routes = jsonRoot.getJSONArray("routes")
                    if (routes.length() > 0) {
                        val routeObj = routes.getJSONObject(0)
                        val distanceMeters = routeObj.getDouble("distance")
                        val durationSeconds = routeObj.getDouble("duration")

                        val geometryObj = routeObj.getJSONObject("geometry")
                        val coordsArray = geometryObj.getJSONArray("coordinates")

                        val geoPoints = ArrayList<GeoPoint>(coordsArray.length())
                        for (i in 0 until coordsArray.length()) {
                            val coordPair = coordsArray.getJSONArray(i)
                            val lon = coordPair.getDouble(0)
                            val lat = coordPair.getDouble(1)
                            geoPoints.add(GeoPoint(lat, lon))
                        }

                        val legsArray = routeObj.getJSONArray("legs")
                        val stepsArray = legsArray.getJSONObject(0).getJSONArray("steps")
                        val stepLines = mutableListOf<String>()
                        val seenRoads = mutableSetOf<String>()
                        for (i in 0 until stepsArray.length()) {
                            val stepObj = stepsArray.getJSONObject(i)
                            val roadName = stepObj.optString("name", "").trim()
                            val maneuverType = stepObj.optJSONObject("maneuver")?.optString("type", "") ?: ""
                            val label = if (roadName.isNotEmpty()) roadName else "Jalan Lokal"
                            if (seenRoads.add(label) && stepLines.size < 4) {
                                val actionLabel = when (maneuverType) {
                                    "depart" -> "Mulai dari"
                                    "arrive" -> "Tiba melalui"
                                    "turn" -> "Belok ke"
                                    else -> "Lanjut via"
                                }
                                stepLines.add("• $actionLabel $label")
                            }
                        }

                        val summary = if (stepLines.isNotEmpty()) {
                            stepLines.joinToString("\n")
                        } else {
                            "• Ikuti jalur utama menuju lokasi tujuan."
                        }

                        onResult(RouteInfo(distanceMeters, durationSeconds, geoPoints, summary))
                        success = true
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            if (!success) {
                val startLoc = Location("start").apply {
                    latitude = startLat
                    longitude = startLon
                }
                val endLoc = Location("end").apply {
                    latitude = endLat
                    longitude = endLon
                }
                val straightDist = startLoc.distanceTo(endLoc).toDouble()
                val estDuration = (straightDist / 8.0).coerceAtLeast(60.0)

                val fallbackPoints = arrayListOf(
                    GeoPoint(startLat, startLon),
                    GeoPoint(endLat, endLon)
                )
                val fallbackSteps = "• Menuju langsung melalui jalur terdekat (Mode fallback offline)."

                onResult(RouteInfo(straightDist, estDuration, fallbackPoints, fallbackSteps))
            }
        }.start()
    }
}
