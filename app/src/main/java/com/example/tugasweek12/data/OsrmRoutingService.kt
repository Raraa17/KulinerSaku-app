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

    fun fetchRoute(startLat: Double, startLon: Double, endLat: Double, endLon: Double, onResult: (RouteInfo) -> Unit) {
        val urlStr = "https://router.project-osrm.org/route/v1/driving/$startLon,$startLat;$endLon,$endLat?overview=full&geometries=geojson&steps=true"

        Thread {
            var success = false
            try {
                val url = URL(urlStr)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("User-Agent", "KulinerSakuITS/1.0 (Android)")
                connection.connectTimeout = 5000
                connection.readTimeout = 5000

                if (connection.responseCode == 200) {
                    val reader = BufferedReader(InputStreamReader(connection.inputStream))
                    val response = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        response.append(line)
                    }
                    reader.close()

                    val jsonRoot = JSONObject(response.toString())
                    val routes = jsonRoot.getJSONArray("routes")
                    if (routes.length() > 0) {
                        val routeObj = routes.getJSONObject(0)
                        val distanceMeters = routeObj.getDouble("distance")
                        val durationSeconds = routeObj.getDouble("duration")

                        val geometryObj = routeObj.getJSONObject("geometry")
                        val coordsArray = geometryObj.getJSONArray("coordinates")

                        val geoPoints = ArrayList<GeoPoint>()
                        for (i in 0 until coordsArray.length()) {
                            val coordPair = coordsArray.getJSONArray(i)
                            val lon = coordPair.getDouble(0)
                            val lat = coordPair.getDouble(1)
                            geoPoints.add(GeoPoint(lat, lon))
                        }

                        val legsArray = routeObj.getJSONArray("legs")
                        val stepsArray = legsArray.getJSONObject(0).getJSONArray("steps")
                        val summarySteps = StringBuilder()
                        for (i in 0 until minOf(3, stepsArray.length())) {
                            val stepObj = stepsArray.getJSONObject(i)
                            val type = stepObj.optString("type", "jalan")
                            val name = stepObj.optString("name", "jalan utama")
                            summarySteps.append("• Lanjut melalui $name ($type)\n")
                        }

                        onResult(RouteInfo(distanceMeters, durationSeconds, geoPoints, summarySteps.toString()))
                        success = true
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            // Fallback if OSRM fails or times out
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
                val estDuration = straightDist / 8.0 // ~30 km/h avg speed

                val fallbackPoints = arrayListOf(
                    GeoPoint(startLat, startLon),
                    GeoPoint(endLat, endLon)
                )
                val fallbackSteps = "• Menuju langsung melalui jalur terdekat (Offline fallback mode)."

                onResult(RouteInfo(straightDist, estDuration, fallbackPoints, fallbackSteps))
            }
        }.start()
    }
}
