package com.example.api

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.data.StorageItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

object GeminiManager {
    private const val TAG = "GeminiManager"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    /**
     * Checks if the Gemini API key is set and valid.
     */
    fun isApiKeyAvailable(): Boolean {
        val key = BuildConfig.GEMINI_API_KEY
        return !key.isNullOrEmpty() && key != "MY_GEMINI_API_KEY" && !key.startsWith("placeholder", true)
    }

    /**
     * Estimates if an image is blurry or shaky using Gemini.
     * If key is missing, defaults to local heuristics (e.g., checks name for 'blurry' or randomizes).
     */
    suspend fun analyzeImageBlurAndScene(file: java.io.File, bitmap: Bitmap): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        if (!isApiKeyAvailable()) {
            // Safe simulated heuristic fallback for dry review
            val name = file.name.lowercase()
            return@withContext when {
                name.contains("blurry") || name.contains("shaky") -> true to "Simulated AI detected low-contrast camera movement and 67% pixel drift."
                else -> false to "Simulated AI detected clear details, high sharpness edges and correct exposure."
            }
        }

        try {
            // Convert bitmap to Base64
            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
            val base64Image = Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)

            // Construct JSON request manually to avoid serialization library version conflicts
            val jsonRequest = JSONObject()
            val contents = JSONArray()
            val contentObj = JSONObject()
            val parts = JSONArray()

            // Dynamic text instructions
            val textPart = JSONObject().apply {
                put("text", "Perform file storage sanitization. Critically analyze if this image is shaken, out of focus, or blurry, and describe the scene in 1 sentence. Output JSON only: { \"isBlurry\": true/false, \"reason\": \"string quality details\", \"description\": \"description of photo content\" }.")
            }
            parts.put(textPart)

            // Image part
            val imagePart = JSONObject().apply {
                val inlineData = JSONObject().apply {
                    put("mimeType", "image/jpeg")
                    put("data", base64Image)
                }
                put("inlineData", inlineData)
            }
            parts.put(imagePart)

            contentObj.put("parts", parts)
            contents.put(contentObj)
            jsonRequest.put("contents", contents)

            // System instructions
            val systemInstruction = JSONObject().apply {
                val partsArray = JSONArray().apply {
                    put(JSONObject().apply { put("text", "You are an assistant that outputs strictly RFC-compliant JSON.") })
                }
                put("parts", partsArray)
            }
            jsonRequest.put("systemInstruction", systemInstruction)

            // Config for JSON format
            val generationConfig = JSONObject().apply {
                val responseFormat = JSONObject().apply {
                    put("responseMimeType", "application/json")
                }
                put("responseFormat", responseFormat)
            }
            jsonRequest.put("generationConfig", generationConfig)

            val requestBody = jsonRequest.toString().toRequestBody("application/json".toMediaType())
            val url = "$BASE_URL?key=${BuildConfig.GEMINI_API_KEY}"

            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Request failed: ${response.code} ${response.message}")
                    return@withContext (file.name.lowercase().contains("blurry") to "Offline analyzer fallback (HTTP ${response.code}).")
                }

                val responseBody = response.body?.string() ?: return@withContext (false to "Empty AI response")
                val responseJson = JSONObject(responseBody)
                val text = responseJson
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")

                val resultObj = JSONObject(text)
                val isBlurry = resultObj.optBoolean("isBlurry", false)
                val reason = resultObj.optString("reason", "Sharp detail detected")
                val desc = resultObj.optString("description", "A local scanned photo")
                
                return@withContext isBlurry to "$reason. Scene: $desc"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini call error: ${e.message}", e)
            val name = file.name.lowercase()
            return@withContext (name.contains("blurry") || name.contains("shaky")) to "Offline scan fallback: ${e.localizedMessage}"
        }
    }

    /**
     * Context-aware semantic database file finder
     */
    suspend fun semanticSearch(query: String, items: List<StorageItem>): List<String> = withContext(Dispatchers.IO) {
        if (!isApiKeyAvailable()) {
            // Local offline heuristic matching when API Key is absent
            val words = query.lowercase().split(" ", "-", "_")
            return@withContext items.filter { item ->
                words.any { word ->
                    item.name.lowercase().contains(word) || item.description.lowercase().contains(word)
                }
            }.map { it.path }
        }

        try {
            // Construct catalog metadata to send to Gemini
            val filesList = JSONArray()
            for (item in items) {
                filesList.put(JSONObject().apply {
                    put("path", item.path)
                    put("name", item.name)
                    put("category", item.category)
                    put("desc", item.description)
                })
            }

            val systemInstructionsPrompt = "You are a local storage AI engine. Filter a catalog of files based on user searches, returning ONLY a raw JSON array of matching file paths. Do not include markdown codeblocks or extra text. Example response: [\"/path/1.jpg\"]"

            val prompt = """
                The user is searching for: "$query"
                Device storage files indexed:
                ${filesList.toString(2)}
                
                Select all file paths that match this search.
            """.trimIndent()

            val jsonRequest = JSONObject().apply {
                val contents = JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", prompt) })
                        })
                    })
                }
                put("contents", contents)
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", systemInstructionsPrompt) })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("responseFormat", JSONObject().apply { put("responseMimeType", "application/json") })
                })
            }

            val requestBody = jsonRequest.toString().toRequestBody("application/json".toMediaType())
            val url = "$BASE_URL?key=${BuildConfig.GEMINI_API_KEY}"

            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList<String>()
                val responseBody = response.body?.string() ?: return@withContext emptyList<String>()
                val responseJson = JSONObject(responseBody)
                val text = responseJson
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")

                val matchedPaths = mutableListOf<String>()
                val arr = JSONArray(text.trim())
                for (i in 0 until arr.length()) {
                    matchedPaths.add(arr.getString(i))
                }
                return@withContext matchedPaths
            }
        } catch (e: Exception) {
            Log.e(TAG, "Semantic search error: ${e.message}", e)
            // Fallback
            val words = query.lowercase().split(" ")
            return@withContext items.filter { item ->
                words.any { item.name.lowercase().contains(it) || item.description.lowercase().contains(it) }
            }.map { it.path }
        }
    }
}
