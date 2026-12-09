package com.example.tugasweek12.ai

import com.example.tugasweek12.BuildConfig
import com.example.tugasweek12.model.AiRecommendationResult
import com.example.tugasweek12.model.CulinarySpot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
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

    // Ordered by reliability for current Google AI Studio keys (AQ.* and AIza*):
    // gemini-2.5-flash returns 404 for newer keys, so active models are tried first.
    private val MODEL_CANDIDATES = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3-flash-preview",
        "gemini-flash-latest",
        "gemini-2.5-flash"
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
        motionSummary: String = "Diam / Stasioner",
        cameraSummary: String = "Kamera tersedia (belum ada foto)",
        spots: List<CulinarySpot>,
        selectedSpot: CulinarySpot? = null,
        userPrompt: String,
        imageBase64: String? = null
    ): AiRecommendationResult = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured()) {
            return@withContext AiRecommendationResult(
                responseText = "API Key Gemini belum terbaca di aplikasi.\n\n" +
                    "Langkah perbaikan:\n" +
                    "1. Buka file local.properties di root proyek.\n" +
                    "2. Tambahkan: GEMINI_API_KEY=kunci_api_anda\n" +
                    "3. Di Android Studio klik 'Sync Project with Gradle Files' lalu Build -> Rebuild Project.",
                isSuccess = false
            )
        }

        val apiKey = BuildConfig.GEMINI_API_KEY.trim()
        val requestJson = buildRequestBody(
            lat = lat,
            lon = lon,
            isGpsActive = isGpsActive,
            hasGpsFix = hasGpsFix,
            lux = lux,
            lightCategory = lightCategory,
            isLightFallback = isLightFallback,
            motionSummary = motionSummary,
            cameraSummary = cameraSummary,
            spots = spots,
            selectedSpot = selectedSpot,
            userPrompt = userPrompt,
            imageBase64 = imageBase64
        ).toString()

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

                connection.outputStream.use { os ->
                    os.write(requestJson.toByteArray(Charsets.UTF_8))
                    os.flush()
                }

                val statusCode = connection.responseCode
                val stream = if (statusCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }
                val rawResponse = if (stream != null) {
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                } else {
                    ""
                }

                if (statusCode in 200..299) {
                    return@withContext parseSuccessResponse(rawResponse)
                }

                val errorResult = AiRecommendationResult(
                    responseText = formatHttpError(statusCode, modelName, rawResponse),
                    isSuccess = false
                )

                // Retry next model candidate on deprecated/missing model (404) or transient overload (503)
                if (statusCode == 404 || statusCode == 503) {
                    lastErrorResult = errorResult
                    continue
                }
                return@withContext errorResult
            } catch (e: SocketTimeoutException) {
                lastErrorResult = AiRecommendationResult(
                    responseText = "Koneksi ke Gemini AI timeout (model: $modelName). Periksa kestabilan internet Anda lalu coba kirim ulang.",
                    isSuccess = false
                )
            } catch (e: UnknownHostException) {
                return@withContext AiRecommendationResult(
                    responseText = "Tidak ada koneksi internet atau server Gemini tidak terjangkau. Pastikan Wi-Fi / data seluler aktif.",
                    isSuccess = false
                )
            } catch (e: JSONException) {
                return@withContext AiRecommendationResult(
                    responseText = "Gagal membaca format JSON dari Gemini AI: ${e.localizedMessage}",
                    isSuccess = false
                )
            } catch (e: Exception) {
                e.printStackTrace()
                return@withContext AiRecommendationResult(
                    responseText = "Kendala koneksi AI (${e.javaClass.simpleName}): ${e.localizedMessage ?: "Kesalahan tidak diketahui"}",
                    isSuccess = false
                )
            } finally {
                connection?.disconnect()
            }
        }

        return@withContext lastErrorResult ?: AiRecommendationResult(
            responseText = "Semua model Gemini sementara tidak tersedia. Silakan coba beberapa saat lagi.",
            isSuccess = false
        )
    }

    private fun buildRequestBody(
        lat: Double,
        lon: Double,
        isGpsActive: Boolean,
        hasGpsFix: Boolean,
        lux: Float,
        lightCategory: String,
        isLightFallback: Boolean,
        motionSummary: String,
        cameraSummary: String,
        spots: List<CulinarySpot>,
        selectedSpot: CulinarySpot?,
        userPrompt: String,
        imageBase64: String?
    ): JSONObject {
        val gpsContext = when {
            hasGpsFix -> String.format(
                Locale.US,
                "Aktif & terkunci di Lat %.6f, Lon %.6f",
                lat,
                lon
            )
            isGpsActive -> String.format(
                Locale.US,
                "GPS aktif (menunggu sinyal, titik referensi Kampus ITS: Lat %.6f, Lon %.6f)",
                lat,
                lon
            )
            else -> String.format(
                Locale.US,
                "GPS belum dijalankan (titik referensi Kampus ITS: Lat %.6f, Lon %.6f)",
                lat,
                lon
            )
        }

        val lightSourceNote = if (isLightFallback) {
            "mode fallback/perkiraan waktu"
        } else {
            "sensor hardware TYPE_LIGHT"
        }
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
                append("   Menu: $menuText\n")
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
            Kamu adalah Loka Rasa AI, asisten kuliner & navigasi kampus sekitar ITS Surabaya, Keputih, Gebang, dan Mulyosari.
            Aturan jawaban:
            - Gunakan bahasa Indonesia yang natural, bersih tanpa emoji, dan mudah dibaca.
            - Format jawaban terstruktur dengan poin-poin ringkas (tidak bertele-tele).
            - Langsung rekomendasikan tempat kuliner nyata dari daftar konteks beserta alasan kecocokan dengan koordinat GPS, kondisi cahaya (lux/siang/malam), dan status gerak pengguna.
            - Sebutkan menu makanan/minuman nyata, kisaran harga, dan saran singkat arah rutenya (misal: ketuk tombol Rute untuk jalur OSRM di tab Peta).
            - Jika ada foto makanan/menu/suasana dari kamera/galeri yang dilampirkan, analisis foto tersebut terlebih dahulu lalu hubungkan dengan pilihan kuliner sekitar.
        """.trimIndent()

        val userContextPrompt = """
            [KONTEKS PERANGKAT SAAT INI]
            - Status GPS: $gpsContext
            - Sensor Kamera: $cameraSummary
            - Sensor Cahaya (TYPE_LIGHT): $lightContext
            - Sensor Gerak (TYPE_ACCELEROMETER): $motionSummary
            - Daftar Tempat Kuliner Terdekat:
            $spotsContext$selectedSpotContext
            [PERTANYAAN PENGGUNA]
            $userPrompt
        """.trimIndent()

        return JSONObject().apply {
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
                put("maxOutputTokens", 1500)
            })
        }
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

    private fun formatHttpError(statusCode: Int, modelName: String, rawError: String): String {
        val apiMsg = try {
            JSONObject(rawError).optJSONObject("error")?.optString("message", "") ?: ""
        } catch (_: Exception) {
            ""
        }

        val guidance = when (statusCode) {
            400 -> "Permintaan tidak valid (HTTP 400). Periksa format API Key, isi prompt, atau ukuran foto."
            401, 403 -> "Akses API ditolak (HTTP $statusCode). Pastikan GEMINI_API_KEY di local.properties valid & sudah di-Sync Gradle."
            404 -> "Model '$modelName' tidak ditemukan / tidak didukung (HTTP 404)."
            429 -> "Batas kuota permintaan Gemini tercapai (HTTP 429). Tunggu sekitar 1 menit lalu coba lagi."
            in 500..599 -> "Server Gemini sedang sibuk/gangguan (HTTP $statusCode). Coba kirim ulang sebentar lagi."
            else -> "Gagal terhubung ke Gemini AI (HTTP $statusCode)."
        }

        return if (apiMsg.isNotBlank()) "$guidance\nDetail server: $apiMsg" else guidance
    }
}
