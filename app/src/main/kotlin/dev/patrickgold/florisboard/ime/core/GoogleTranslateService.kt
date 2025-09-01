package dev.patrickgold.florisboard.ime.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class GoogleTranslateService {

    companion object {
        // Replace with your actual Google Translate API key
        private const val API_KEY = BuildConfig.GOOGLE_TRANSLATE_API_KEY
        private const val BASE_URL = "https://translation.googleapis.com/language/translate/v2"
        private const val TIMEOUT_SECONDS = 30L
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    /**
     * Translate text using Google Translate API
     * @param text Text to translate
     * @param targetLanguage Target language code (e.g. "es", "fr", "de")
     * @param sourceLanguage Source language code ("auto" for auto-detection)
     * @return Translated text
     */
    suspend fun translateText(
        text: String,
        targetLanguage: String,
        sourceLanguage: String = "auto"
    ): String = withContext(Dispatchers.IO) {

        if (text.isBlank()) {
            return@withContext ""
        }

        try {
            // Create request body
            val requestBody = createTranslateRequestBody(text, targetLanguage, sourceLanguage)

            // Build HTTP request
            val request = Request.Builder()
                .url("$BASE_URL?key=$API_KEY")
                .post(requestBody)
                .addHeader("Content-Type", "application/json; charset=utf-8")
                .addHeader("Accept", "application/json")
                .build()

            // Execute request
            val response = client.newCall(request).execute()

            if (!response.isSuccessful) {
                throw IOException("HTTP error: ${response.code}")
            }

            // Parse response
            val responseBody = response.body?.string() ?: ""
            return@withContext parseTranslateResponse(responseBody)

        } catch (e: Exception) {
            throw IOException("Translation failed: ${e.message}", e)
        }
    }

    /**
     * Create JSON request body for Google Translate API
     */
    private fun createTranslateRequestBody(
        text: String,
        targetLanguage: String,
        sourceLanguage: String
    ): okhttp3.RequestBody {

        val jsonBody = JSONObject().apply {
            put("q", text)
            put("target", targetLanguage)
            if (sourceLanguage != "auto") {
                put("source", sourceLanguage)
            }
            put("format", "text")
        }

        return jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
    }

    /**
     * Parse Google Translate API response
     */
    private fun parseTranslateResponse(responseBody: String): String {
        try {
            val jsonResponse = JSONObject(responseBody)

            // Check for API errors
            if (jsonResponse.has("error")) {
                val error = jsonResponse.getJSONObject("error")
                val message = error.optString("message", "Unknown API error")
                throw IOException("API Error: $message")
            }

            // Extract translated text
            val data = jsonResponse.getJSONObject("data")
            val translations = data.getJSONArray("translations")

            if (translations.length() > 0) {
                val firstTranslation = translations.getJSONObject(0)
                return firstTranslation.getString("translatedText")
            }

            return ""

        } catch (e: Exception) {
            throw IOException("Failed to parse response: ${e.message}", e)
        }
    }

    /**
     * Detect language of given text
     * @param text Text to analyze
     * @return Detected language code
     */
    suspend fun detectLanguage(text: String): String = withContext(Dispatchers.IO) {

        if (text.isBlank()) {
            return@withContext "unknown"
        }

        try {
            // Create request body for language detection
            val jsonBody = JSONObject().apply {
                put("q", text)
            }

            val requestBody = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType())

            // Build HTTP request
            val request = Request.Builder()
                .url("$BASE_URL/detect?key=$API_KEY")
                .post(requestBody)
                .addHeader("Content-Type", "application/json; charset=utf-8")
                .addHeader("Accept", "application/json")
                .build()

            // Execute request
            val response = client.newCall(request).execute()

            if (!response.isSuccessful) {
                return@withContext "unknown"
            }

            // Parse response
            val responseBody = response.body?.string() ?: ""
            val jsonResponse = JSONObject(responseBody)

            val data = jsonResponse.getJSONObject("data")
            val detections = data.getJSONArray("detections")

            if (detections.length() > 0) {
                val firstDetection = detections.getJSONArray(0)
                if (firstDetection.length() > 0) {
                    val detection = firstDetection.getJSONObject(0)
                    return@withContext detection.getString("language")
                }
            }

            return@withContext "unknown"

        } catch (e: Exception) {
            return@withContext "unknown"
        }
    }

    /**
     * Get list of supported languages from Google Translate API
     * @param targetLanguage Language code for language names (default: "en")
     * @return List of supported languages
     */
    suspend fun getSupportedLanguages(targetLanguage: String = "en"): List<Pair<String, String>> = withContext(Dispatchers.IO) {

        try {
            // Build HTTP request
            val request = Request.Builder()
                .url("$BASE_URL/languages?key=$API_KEY&target=$targetLanguage")
                .get()
                .addHeader("Accept", "application/json")
                .build()

            // Execute request
            val response = client.newCall(request).execute()

            if (!response.isSuccessful) {
                return@withContext getHardcodedLanguages() // Fallback to hardcoded list
            }

            // Parse response
            val responseBody = response.body?.string() ?: ""
            val jsonResponse = JSONObject(responseBody)

            val data = jsonResponse.getJSONObject("data")
            val languages = data.getJSONArray("languages")

            val result = mutableListOf<Pair<String, String>>()

            for (i in 0 until languages.length()) {
                val language = languages.getJSONObject(i)
                val code = language.getString("language")
                val name = language.optString("name", code)
                result.add(code to name)
            }

            return@withContext result.sortedBy { it.second } // Sort by name

        } catch (e: Exception) {
            return@withContext getHardcodedLanguages() // Fallback to hardcoded list
        }
    }

    /**
     * Hardcoded fallback language list in case API call fails
     */
    private fun getHardcodedLanguages(): List<Pair<String, String>> {
        return listOf(
            "en" to "English",
            "es" to "Spanish",
            "fr" to "French",
            "de" to "German",
            "it" to "Italian",
            "pt" to "Portuguese",
            "ru" to "Russian",
            "zh" to "Chinese",
            "ja" to "Japanese",
            "ko" to "Korean",
            "ar" to "Arabic",
            "hi" to "Hindi",
            "tr" to "Turkish",
            "pl" to "Polish",
            "nl" to "Dutch",
            "sv" to "Swedish",
            "da" to "Danish",
            "no" to "Norwegian",
            "fi" to "Finnish"
        )
    }

    /**
     * Batch translate multiple texts (for efficiency)
     * @param texts List of texts to translate
     * @param targetLanguage Target language code
     * @param sourceLanguage Source language code
     * @return List of translated texts
     */
    suspend fun translateBatch(
        texts: List<String>,
        targetLanguage: String,
        sourceLanguage: String = "auto"
    ): List<String> = withContext(Dispatchers.IO) {

        if (texts.isEmpty()) {
            return@withContext emptyList()
        }

        try {
            // Create request body with multiple texts
            val jsonBody = JSONObject().apply {
                put("q", JSONArray(texts))
                put("target", targetLanguage)
                if (sourceLanguage != "auto") {
                    put("source", sourceLanguage)
                }
                put("format", "text")
            }

            val requestBody = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType())

            // Build HTTP request
            val request = Request.Builder()
                .url("$BASE_URL?key=$API_KEY")
                .post(requestBody)
                .addHeader("Content-Type", "application/json; charset=utf-8")
                .addHeader("Accept", "application/json")
                .build()

            // Execute request
            val response = client.newCall(request).execute()

            if (!response.isSuccessful) {
                throw IOException("HTTP error: ${response.code}")
            }

            // Parse response
            val responseBody = response.body?.string() ?: ""
            val jsonResponse = JSONObject(responseBody)

            val data = jsonResponse.getJSONObject("data")
            val translations = data.getJSONArray("translations")

            val results = mutableListOf<String>()
            for (i in 0 until translations.length()) {
                val translation = translations.getJSONObject(i)
                results.add(translation.getString("translatedText"))
            }

            return@withContext results

        } catch (e: Exception) {
            throw IOException("Batch translation failed: ${e.message}", e)
        }
    }

    /**
     * Check if API key is valid by making a test request
     */
    suspend fun validateApiKey(): Boolean = withContext(Dispatchers.IO) {
        try {
            val testResult = translateText("hello", "es", "en")
            return@withContext testResult.isNotEmpty()
        } catch (e: Exception) {
            return@withContext false
        }
    }
}
