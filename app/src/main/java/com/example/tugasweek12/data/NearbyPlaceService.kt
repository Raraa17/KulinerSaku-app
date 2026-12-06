package com.example.tugasweek12.data

import com.example.tugasweek12.model.CulinarySpot
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object NearbyPlaceService {

    fun fetchRealtimeSpots(lat: Double, lon: Double, onResult: (List<CulinarySpot>) -> Unit) {
        val query = "[out:json];node[amenity~\"(restaurant|cafe|fast_food|food_court)\"](around:1200,$lat,$lon);out;"
        val urlStr = "https://overpass-api.de/api/interpreter"

        Thread {
            try {
                val url = URL(urlStr)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("User-Agent", "KulinerSakuITS/1.0 (Android)")
                connection.doOutput = true
                connection.connectTimeout = 6000
                connection.readTimeout = 6000

                val postData = "data=$query"
                connection.outputStream.write(postData.toByteArray(Charsets.UTF_8))

                if (connection.responseCode == 200) {
                    val reader = BufferedReader(InputStreamReader(connection.inputStream))
                    val response = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        response.append(line)
                    }
                    reader.close()

                    val jsonRoot = JSONObject(response.toString())
                    val elements = jsonRoot.getJSONArray("elements")
                    val list = mutableListOf<CulinarySpot>()

                    for (i in 0 until minOf(15, elements.length())) {
                        val el = elements.getJSONObject(i)
                        val elLat = el.optDouble("lat", 0.0)
                        val elLon = el.optDouble("lon", 0.0)
                        val tags = el.optJSONObject("tags")
                        val name = tags?.optString("name", "Kuliner OSM #${i + 1}") ?: "Kuliner OSM #${i + 1}"
                        val amenity = tags?.optString("amenity", "restaurant") ?: "restaurant"
                        val cuisine = tags?.optString("cuisine", "Aneka Kuliner") ?: "Aneka Kuliner"

                        list.add(
                            CulinarySpot(
                                name = name,
                                category = "Realtime OSM ($amenity)",
                                priceRange = "Rp 15k - 40k",
                                description = "Tempat kuliner/kafe real-time dari data OpenStreetMap Overpass API (Cuisine: $cuisine).",
                                address = "Area Sekitar ITS Surabaya",
                                latitude = elLat,
                                longitude = elLon,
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
