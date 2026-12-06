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

    private val OVERPASS_MIRRORS = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
        "https://overpass.private.coffee/api/interpreter"
    )

    fun fetchRealtimeSpots(
        lat: Double,
        lon: Double,
        onResult: (List<CulinarySpot>, String?) -> Unit
    ) {
        val query =
            "[out:json][timeout:12];(" +
                "node[\"amenity\"~\"restaurant|cafe|fast_food|food_court\"][\"name\"](around:1600,$lat,$lon);" +
                "way[\"amenity\"~\"restaurant|cafe|fast_food|food_court\"][\"name\"](around:1600,$lat,$lon);" +
                ");out center 25;"

        Thread {
            var lastError: String? = null
            for (endpoint in OVERPASS_MIRRORS) {
                var connection: HttpURLConnection? = null
                try {
                    val url = URL(endpoint)
                    connection = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        setRequestProperty("User-Agent", "LokaRasaITS/1.0 (Android; ITS Student Project)")
                        setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                        doOutput = true
                        connectTimeout = 8000
                        readTimeout = 10000
                    }

                    val postData = "data=" + URLEncoder.encode(query, "UTF-8")
                    connection.outputStream.use { os ->
                        os.write(postData.toByteArray(Charsets.UTF_8))
                        os.flush()
                    }

                    val code = connection.responseCode
                    if (code == 200) {
                        val responseText = BufferedReader(InputStreamReader(connection.inputStream)).use {
                            it.readText()
                        }
                        val parsed = parseOverpassResponse(responseText)
                        onResult(parsed, null)
                        return@Thread
                    } else {
                        lastError = "Server Overpass merespons HTTP $code"
                    }
                } catch (e: Exception) {
                    lastError = e.localizedMessage ?: "Gagal terhubung ke Overpass API"
                } finally {
                    connection?.disconnect()
                }
            }
            onResult(emptyList(), lastError ?: "Server Overpass sedang sibuk.")
        }.start()
    }

    private fun parseOverpassResponse(responseText: String): List<CulinarySpot> {
        val jsonRoot = JSONObject(responseText)
        val elements = jsonRoot.optJSONArray("elements") ?: return emptyList()
        val list = mutableListOf<CulinarySpot>()
        val seenNames = mutableSetOf<String>()

        for (i in 0 until elements.length()) {
            if (list.size >= 20) break
            val el = elements.getJSONObject(i)

            val center = el.optJSONObject("center")
            val elLat = if (el.has("lat")) el.optDouble("lat", 0.0) else center?.optDouble("lat", 0.0) ?: 0.0
            val elLon = if (el.has("lon")) el.optDouble("lon", 0.0) else center?.optDouble("lon", 0.0) ?: 0.0
            if (elLat == 0.0 && elLon == 0.0) continue

            val tags = el.optJSONObject("tags") ?: continue
            val rawName = tags.optString("name", "").trim()
            if (rawName.isEmpty()) continue
            if (!seenNames.add(rawName.lowercase())) continue

            val amenityRaw = tags.optString("amenity", "restaurant")
            val categoryLabel = when (amenityRaw) {
                "cafe" -> "Kafe & Kopi (OSM)"
                "fast_food" -> "Cepat Saji (OSM)"
                "food_court" -> "Pujasera / Food Court (OSM)"
                else -> "Rumah Makan / Restoran (OSM)"
            }

            val cuisineRaw = tags.optString("cuisine", "").trim()
            val cuisineText = if (cuisineRaw.isNotEmpty()) {
                cuisineRaw.split(";").joinToString(", ") { part ->
                    part.replace("_", " ").trim().replaceFirstChar { it.uppercase() }
                }
            } else {
                when (amenityRaw) {
                    "cafe" -> "Kopi, Minuman & Camilan"
                    "fast_food" -> "Makanan Siap Saji"
                    else -> "Aneka Masakan"
                }
            }

            val street = tags.optString("addr:street", "").trim()
            val houseNo = tags.optString("addr:housenumber", "").trim()
            val suburb = tags.optString("addr:suburb", "").trim()
            val hours = tags.optString("opening_hours", "").trim()

            val addressParts = listOfNotNull(
                listOf(street, houseNo).filter { it.isNotEmpty() }.joinToString(" ").ifEmpty { null },
                suburb.ifEmpty { null },
                "Surabaya"
            )
            val addressText = if (street.isNotEmpty()) {
                addressParts.joinToString(", ")
            } else {
                "Titik Peta OpenStreetMap sekitar ITS / Sukolilo, Surabaya"
            }

            val hoursNote = if (hours.isNotEmpty()) " Jam buka: $hours." else ""
            val priceEstimate = if (amenityRaw == "cafe") "Rp 15k - 40k" else "Rp 15k - 35k"

            list.add(
                CulinarySpot(
                    name = rawName,
                    category = categoryLabel,
                    priceRange = priceEstimate,
                    description = "Tempat kuliner nyata terdata di OpenStreetMap. Jenis sajian: $cuisineText.$hoursNote",
                    address = addressText,
                    latitude = elLat,
                    longitude = elLon,
                    menuList = listOf(
                        CulinaryMenuItem("Sajian: $cuisineText", priceEstimate),
                        CulinaryMenuItem("Menu lengkap tersedia di lokasi", "Sesuai daftar tempat")
                    ),
                    isRealtimeOsm = true
                )
            )
        }
        return list
    }
}
