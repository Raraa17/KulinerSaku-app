package com.example.tugasweek12.ai

import com.example.tugasweek12.BuildConfig
import com.example.tugasweek12.model.AiRecommendationResult
import com.example.tugasweek12.model.CulinarySpot
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object GeminiAssistantService {

    fun askGemini(
        lat: Double,
        lon: Double,
        lux: Float,
        lightCategory: String,
        spots: List<CulinarySpot>,
        userPrompt: String,
        imageBase64: String? = null,
        onResult: (AiRecommendationResult) -> Unit
    ) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "YOUR_GEMINI_API_KEY") {
            onResult(
                AiRecommendationResult(
                    "API Key Gemini belum diatur di local.properties (GEMINI_API_KEY). Silakan tambahkan API key Anda untuk menggunakan asisten AI LokaRasa.",
                    false
                )
            )
            return
        }

        val urlStr = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey"

        Thread {
            try {
                val url = URL(urlStr)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 8000
                connection.readTimeout = 8000

                // Build context prompt
                val spotsContext = StringBuilder()
                for ((idx, spot) in spots.take(5).withIndex()) {
                    spotsContext.append("${idx + 1}. ${spot.name} (${spot.category}, ${spot.priceRange}) - Jarak: ${spot.distanceMeters.toInt()}m. ${spot.description}\n")
                }

                val fullPrompt = """
                    Anda adalah LokaRasa AI, asisten kuliner pintar yang ramah, location-aware, dan sensor-aware (memahami kondisi pencahayaan sekitar) untuk mahasiswa di sekitar ITS Surabaya.
                    Posisi GPS pengguna saat ini: Lat $lat, Lon $lon.
                    Kondisi Pencahayaan Perangkat (Sensor Cahaya TYPE_LIGHT): ${lux} lux ($lightCategory).
                    Daftar tempat kuliner terdekat:
                    $spotsContext
                    
                    Pertanyaan/Permintaan Pengguna: "$userPrompt"
                    
                    Berikan jawaban yang hangat, informatif, dan terstruktur (rekomendasi kuliner yang sesuai dengan kondisi cahaya seperti kafe indoor/outdoor/malam, alasan, estimasi jarak/rute).
                """.trimIndent()

                val jsonBody = JSONObject().apply {
                    val contentsArray = JSONArray()
                    val contentObj = JSONObject()
                    val partsArray = JSONArray()

                    val textPart = JSONObject().apply {
                        put("text", fullPrompt)
                    }
                    partsArray.put(textPart)

                    if (!imageBase64.isNullOrBlank()) {
                        val imagePart = JSONObject().apply {
                            put("inline_data", JSONObject().apply {
                                put("mime_type", "image/jpeg")
                                put("data", imageBase64)
                            })
                        }
                        partsArray.put(imagePart)
                    }

                    contentObj.put("parts", partsArray)
                    contentsArray.put(contentObj)
                    put("contents", contentsArray)
                }

                val os = connection.outputStream
                os.write(jsonBody.toString().toByteArray(Charsets.UTF_8))
                os.flush()
                os.close()

                if (connection.responseCode == 200) {
                    val reader = BufferedReader(InputStreamReader(connection.inputStream))
                    val response = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        response.append(line)
                    }
                    reader.close()

                    val root = JSONObject(response.toString())
                    val candidates = root.getJSONArray("candidates")
                    if (candidates.length() > 0) {
                        val candidate = candidates.getJSONObject(0)
                        val content = candidate.getJSONObject("content")
                        val parts = content.getJSONArray("parts")
                        val text = parts.getJSONObject(0).getString("text")
                        onResult(AiRecommendationResult(text, true))
                    } else {
                        onResult(AiRecommendationResult("Tidak ada respons dari Gemini AI.", false))
                    }
                } else {
                    onResult(AiRecommendationResult("Gagal terhubung ke Gemini AI (Error code: ${connection.responseCode}).", false))
                }
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(AiRecommendationResult("Error koneksi AI: ${e.message}", false))
            }
        }.start()
    }
}
