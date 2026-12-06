package com.example.tugasweek12.ai

import com.example.tugasweek12.BuildConfig
import com.example.tugasweek12.model.AiRecommendationResult
import com.example.tugasweek12.model.CulinarySpot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.util.Locale

object GeminiAssistantService {

    private const val BASE_URL =
        "https://generativelanguage.googleapis.com/v1beta/models"
    private val MODEL_CANDIDATES = listOf(
        "gemini-3.5-flash-lite",
        "gemini-flash-latest"
    )

    fun isApiKeyConfigured(): Boolean {
        val key = BuildConfig.GEMINI_API_KEY.trim()
        return key.isNotEmpty() &&
            key != "YOUR_GEMINI_API_KEY" &&
            !key.startsWith("YOUR_", ignoreCase = true) &&
            !key.startsWith("TEMPEL", ignoreCase = true)
    }

    suspend fun askGemini(
        lat: Double,
        lon: Double,
        isGpsActive: Boolean,
        hasGpsFix: Boolean,
        lux: Float,
        lightCategory: String,
        isLightFallback: Boolean,
        spots: List<CulinarySpot>,
        selectedSpot: CulinarySpot? = null,
        userPrompt: String,
        imageBase64: String? = null
    ): AiRecommendationResult = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured()) {
            return@withContext AiRecommendationResult(
                responseText = "API Key Gemini belum diatur.\n\n" +
                    "Cara mengaktifkan LokaRasa AI:\n" +
                    "1. Buka atau buat file local.properties di root proyek.\n" +
                    "2. Tambahkan baris: GEMINI_API_KEY=masukkan_api_key_anda\n" +
                    "3. Lakukan Sync Project & Rebuild di Android Studio.",
                isSuccess = false
            )
        }

        val apiKey = BuildConfig.GEMINI_API_KEY.trim()
        var lastErrorResult: AiRecommendationResult? = null

        for (modelName in MODEL_CANDIDATES) {
            val urlStr = "$BASE_URL/$modelName:generateContent"
            var connection: HttpURLConnection? = null

            try {
                val url = URL(urlStr)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("x-goog-api-key", apiKey)
                    doOutput = true
                    connectTimeout = 15_000
                    readTimeout = 35_000
                }

            val gpsContext = when {
                hasGpsFix -> String.format(
                    Locale.US,
                    "Aktif & terkunci di Lat %.6f, Lon %.6f",
                    lat,
                    lon
                )
                isGpsActive -> String.format(
                    Locale.US,
                    "GPS aktif (sedang mencari sinyal satelit, titik referensi Kampus ITS: Lat %.6f, Lon %.6f)",
                    lat,
                    lon
                )
                else -> String.format(
                    Locale.US,
                    "GPS belum dimulai oleh pengguna (menggunakan titik referensi Kampus ITS: Lat %.6f, Lon %.6f)",
                    lat,
                    lon
                )
            }

            val lightSourceNote = if (isLightFallback) "mode fallback/perkiraan waktu" else "sensor hardware TYPE_LIGHT"
            val lightContext = String.format(
                Locale.US,
                "%.1f lux (%s, %s)",
                lux,
                lightCategory,
                lightSourceNote
            )

            val spotsContext = buildString {
                for ((idx, spot) in spots.take(6).withIndex()) {
                    val distLabel = if (spot.distanceMeters >= 0f) {
                        if (spot.distanceMeters < 1000f) {
                            "${spot.distanceMeters.toInt()} m"
                        } else {
                            String.format(Locale.US, "%.2f km", spot.distanceMeters / 1000.0)
                        }
                    } else {
                        "jarak belum dihitung"
                    }
                    val menuText = if (spot.menuList.isNotEmpty()) {
                        spot.menuList.take(3).joinToString(", ") { "${it.name} (${it.price})" }
                    } else {
                        "Menu bervariasi (${spot.priceRange})"
                    }
                    append("${idx + 1}. ${spot.name} [${spot.category}] • $distLabel • ${spot.priceRange}\n")
                    append("   Alamat: ${spot.address}\n")
                    append("   Menu andalan: $menuText\n")
                }
            }

            val selectedSpotContext = if (selectedSpot != null) {
                val selDist = if (selectedSpot.distanceMeters >= 0f) {
                    "${selectedSpot.distanceMeters.toInt()} m"
                } else {
                    "belum terukur"
                }
                val selMenus = selectedSpot.menuList.joinToString(", ") { "${it.name} (${it.price})" }
                    .ifBlank { selectedSpot.priceRange }
                "\nTempat yang sedang dipilih pengguna:\n" +
                    "- ${selectedSpot.name} (${selectedSpot.category}, $selDist, ${selectedSpot.priceRange})\n" +
                    "- Alamat: ${selectedSpot.address}\n" +
                    "- Menu: $selMenus\n" +
                    "- Deskripsi: ${selectedSpot.description}\n"
            } else {
                ""
            }

            val systemInstructionText = """
                Kamu adalah LokaRasa AI, asisten kuliner & navigasi kampus sekitar ITS Surabaya.
                Aturan jawaban:
                - Gunakan bahasa Indonesia yang natural, hangat, dan mudah dibaca.
                - Format jawaban terstruktur dengan poin-poin ringkas (tidak bertele-tele, maksimal ~180 kata kecuali analisis foto membutuhkan detail).
                - Langsung berikan rekomendasi tempat kuliner spesifik dari daftar konteks beserta alasan kecocokan dengan koordinat GPS dan kondisi cahaya (lux/siang/malam/indoor).
                - Sebutkan menu andalan, kisaran harga, dan saran singkat arah/rutenya (misal: gunakan tab Peta / tombol Rute di LokaRasa).
                - Jika ada foto makanan/menu/suasana yang dilampirkan, analisis foto tersebut terlebih dahulu lalu hubungkan dengan pilihan kuliner sekitar.
            """.trimIndent()

            val userContextPrompt = """
                [KONTEKS PERANGKAT SAAT INI]
                - Status GPS: $gpsContext
                - Sensor Cahaya: $lightContext
                - Daftar Tempat Kuliner Terdekat:
                $spotsContext$selectedSpotContext
                [PERTANYAAN PENGGUNA]
                $userPrompt
            """.trimIndent()

            val requestBody = JSONObject().apply {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", systemInstructionText)
                        })
                    })
                })
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", userContextPrompt)
                            })
                            if (!imageBase64.isNullOrBlank()) {
                                put(JSONObject().apply {
                                    put("inlineData", JSONObject().apply {
                                        put("mimeType", "image/jpeg")
                                        put("data", imageBase64.trim())
                                    })
                                })
                            }
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.7)
                    put("maxOutputTokens", 900)
                })
            }

            connection.outputStream.use { os ->
                os.write(requestBody.toString().toByteArray(Charsets.UTF_8))
                os.flush()
            }

            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val rawResponse = if (stream != null) {
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            } else {
                ""
            }

            if (statusCode in 200..299) {
                return@withContext parseSuccessResponse(rawResponse)
            } else {
                val errorResult = AiRecommendationResult(
                    responseText = formatHttpError(statusCode, rawResponse),
                    isSuccess = false
                )
                if (statusCode == 404) {
                    lastErrorResult = errorResult
                    continue
                }
                return@withContext errorResult
            }
        } catch (e: SocketTimeoutException) {
            return@withContext AiRecommendationResult(
                responseText = "Koneksi ke Gemini AI timeout. Periksa kestabilan internet Anda lalu coba kirim ulang.",
                isSuccess = false
            )
        } catch (e: UnknownHostException) {
            return@withContext AiRecommendationResult(
                responseText = "Tidak ada koneksi internet atau host Gemini tidak terjangkau. Pastikan Wi-Fi / data seluler aktif.",
                isSuccess = false
            )
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext AiRecommendationResult(
                responseText = "Terjadi kendala saat menghubungi Gemini AI: ${e.localizedMessage ?: "Kesalahan tidak diketahui"}",
                isSuccess = false
            )
        } finally {
            connection?.disconnect()
        }
        }

        return@withContext lastErrorResult ?: AiRecommendationResult(
            responseText = "Model Gemini tidak tersedia.",
            isSuccess = false
        )
    }

    private fun parseSuccessResponse(rawJson: String): AiRecommendationResult {
        if (rawJson.isBlank()) {
            return AiRecommendationResult("Respons dari Gemini AI kosong.", false)
        }

        val root = JSONObject(rawJson)
        val candidates = root.optJSONArray("candidates")
        if (candidates == null || candidates.length() == 0) {
            val blockReason = root.optJSONObject("promptFeedback")?.optString("blockReason", "") ?: ""
            val msg = if (blockReason.isNotEmpty()) {
                "Permintaan ditolak oleh filter keamanan Gemini ($blockReason). Coba ubah kalimat pertanyaan Anda."
            } else {
                "Gemini AI tidak mengembalikan rekomendasi untuk permintaan ini."
            }
            return AiRecommendationResult(msg, false)
        }

        val firstCandidate = candidates.getJSONObject(0)
        val content = firstCandidate.optJSONObject("content")
        val parts = content?.optJSONArray("parts")
        val textBuilder = StringBuilder()

        if (parts != null) {
            for (i in 0 until parts.length()) {
                val partText = parts.getJSONObject(i).optString("text", "")
                if (partText.isNotBlank()) {
                    if (textBuilder.isNotEmpty()) textBuilder.append("\n")
                    textBuilder.append(partText.trim())
                }
            }
        }

        val finalText = textBuilder.toString().trim()
        return if (finalText.isNotEmpty()) {
            AiRecommendationResult(finalText, true)
        } else {
            val finishReason = firstCandidate.optString("finishReason", "UNKNOWN")
            AiRecommendationResult(
                "Tidak ada teks respons dari Gemini (status: $finishReason).",
                false
            )
        }
    }

    private fun formatHttpError(statusCode: Int, rawError: String): String {
        val apiMsg = try {
            JSONObject(rawError).optJSONObject("error")?.optString("message", "") ?: ""
        } catch (_: Exception) {
            ""
        }

        val guidance = when (statusCode) {
            400 -> "Permintaan tidak valid (HTTP 400). Periksa format API Key atau ukuran gambar."
            401, 403 -> "Akses API ditolak (HTTP $statusCode). Pastikan GEMINI_API_KEY di local.properties valid dan aktif."
            404 -> "Model Gemini tidak ditemukan (HTTP 404). Periksa endpoint model pada layanan AI."
            429 -> "Kuota / batas permintaan Gemini tercapai (HTTP 429). Tunggu beberapa saat lalu coba lagi."
            in 500..599 -> "Server Gemini sedang sibuk atau bermasalah (HTTP $statusCode). Coba lagi beberapa saat."
            else -> "Gagal terhubung ke Gemini AI (HTTP $statusCode)."
        }

        return if (apiMsg.isNotBlank()) "$guidance\nDetail: $apiMsg" else guidance
    }
}
