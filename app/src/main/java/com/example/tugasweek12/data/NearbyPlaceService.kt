package com.example.tugasweek12.data

import com.example.tugasweek12.model.CulinaryMenuItem
import com.example.tugasweek12.model.CulinarySpot
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object NearbyPlaceService {

    fun fetchRealtimeSpots(lat: Double, lon: Double, onResult: (List<CulinarySpot>) -> Unit) {
        val query = "[out:json];node[amenity~\"(restaurant|cafe|fast_food|food_court)\"](around:1200,$lat,$lon);out;"
        val urlStr = "https://overpass-api.de/api/interpreter"

        Thread {
            try {
                val url = URL(urlStr)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("User-Agent", "LokaRasaITS/1.0 (Android)")
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                connection.doOutput = true
                connection.connectTimeout = 8000
                connection.readTimeout = 8000

                val postData = "data=" + URLEncoder.encode(query, "UTF-8")
                connection.outputStream.use { os ->
                    os.write(postData.toByteArray(Charsets.UTF_8))
                    os.flush()
                }

                if (connection.responseCode == 200) {
                    val responseText = BufferedReader(InputStreamReader(connection.inputStream)).use {
                        it.readText()
                    }

                    val jsonRoot = JSONObject(responseText)
                    val elements = jsonRoot.getJSONArray("elements")
                    val list = mutableListOf<CulinarySpot>()

                    for (i in 0 until elements.length()) {
                        if (list.size >= 15) break
                        val el = elements.getJSONObject(i)
                        val elLat = el.optDouble("lat", 0.0)
                        val elLon = el.optDouble("lon", 0.0)
                        if (elLat == 0.0 && elLon == 0.0) continue

                        val tags = el.optJSONObject("tags") ?: continue
                        val rawName = tags.optString("name", "").trim()
                        if (rawName.isEmpty()) continue

                        val amenity = tags.optString("amenity", "restaurant").replace("_", " ")
                        val cuisine = tags.optString("cuisine", "Aneka Kuliner").replace(";", ", ")
                        val street = tags.optString("addr:street", "").trim()
                        val hours = tags.optString("opening_hours", "").trim()

                        val addressText = if (street.isNotEmpty()) {
                            "$street, Sekitar ITS Surabaya"
                        } else {
                            "Area Sekitar ITS Surabaya (OSM)"
                        }
                        val hoursNote = if (hours.isNotEmpty()) " Jam buka: $hours." else ""

                        list.add(
                            CulinarySpot(
                                name = rawName,
                                category = "OSM Real-Time ($amenity)",
                                priceRange = "Rp 15k - 40k",
                                description = "Lokasi kuliner real-time dari OpenStreetMap Overpass API. Sajian: $cuisine.$hoursNote",
                                address = addressText,
                                latitude = elLat,
                                longitude = elLon,
                                menuList = listOf(
                                    CulinaryMenuItem("Sajian $cuisine", "Kisaran Rp 15.000 - Rp 40.000")
                                ),
                                isRealtimeOsm = true
                            )
                        )
                    }
                    onResult(list)
                } else {
                    onResult(emptyList())
                }
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(emptyList())
            }
        }.start()
    }
}
