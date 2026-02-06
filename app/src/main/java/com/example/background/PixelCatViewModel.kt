package com.example.background

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

class PixelCatViewModel : ViewModel() {
    var isProcessing by mutableStateOf(false)
    var statusMessage by mutableStateOf("Ready")
    var detectedBreed by mutableStateOf<String?>(null)
    var generatedSticker by mutableStateOf<Bitmap?>(null)
    var catRatings by mutableStateOf<Map<String, Int>?>(null)

    private val geminiApiKey = "AIzaSyAsI38mLasBdS9uzA5zPOcdNfaxOMHi8VA"
    private val pixelLabSecret = "8fc7cd0d-4c27-4952-98ef-2d68ad304dc5"
    private val removeBgApiKey = "btTK4qSrribA3LPqw6Gdihqv"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .build()

    // Change the model name to a stable version
    private val geminiModel = GenerativeModel(
        modelName = "gemini-1.5-flash", // More stable naming convention
        apiKey = geminiApiKey
    )

    fun resetState() {
        isProcessing = false
        statusMessage = "Ready"
        detectedBreed = null
        generatedSticker = null
        catRatings = null
    }

    fun identifyAndPixelate(bitmap: Bitmap, onComplete: () -> Unit) {
        isProcessing = true
        statusMessage = "Identifying Breed..."

        viewModelScope.launch {
            try {
                // 1. GEMINI ID with explicit Error Handling
                val response = try {
                    geminiModel.generateContent(content {
                        image(bitmap)
                        text("Identify the breed. Reply with ONLY the name. If unsure, say 'Cat'.")
                    })
                } catch (e: Exception) {
                    Log.e("PixelCat", "Gemini failed", e)
                    null
                }

                // Fallback to "Cat" if Gemini fails so the rest of the app can still work
                val breed = response?.text?.trim()?.takeIf { it.isNotEmpty() } ?: "Cat"
                detectedBreed = breed
                statusMessage = "Found $breed! Drawing..."

                // 2. PIXELLAB DRAWING
                val base64String = generatePixelArt(bitmap, breed)

                if (base64String != null) {
                    val imageBytes = Base64.decode(base64String, Base64.DEFAULT)
                    val pixelBitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)

                    // 3. REMOVE BACKGROUND
                    statusMessage = "Removing Background..."
                    val transparentSticker = removeBackground(pixelBitmap)

                    generatedSticker = transparentSticker ?: pixelBitmap
                    statusMessage = "Sticker Ready! ✨"
                } else {
                    statusMessage = "PixelLab Generation Failed."
                    Log.e("PixelCat", "PixelLab returned null base64")
                }
                onComplete()
            } catch (e: Exception) {
                statusMessage = "Error: ${e.localizedMessage}"
                Log.e("PixelCatVM", "Critical Failure", e)
                onComplete()
            } finally {
                isProcessing = false
            }
        }
    }

    private suspend fun generatePixelArt(bitmap: Bitmap, breed: String): String? {
        return withContext(Dispatchers.IO) {
            val base64Input = bitmapToBase64(bitmap)
            val jsonBody = JSONObject().apply {
                put("reference_image", base64Input)
                put("description", "A cute $breed cat sticker in pixel art style, isolated on white background")
                put("image_size", JSONObject().apply { put("width", 512); put("height", 512) }) // Slightly larger for better quality
            }

            val request = Request.Builder()
                .url("https://api.pixellab.ai/v1/generate-image-bitforge")
                // TRY THIS: If "Bearer " fails, change this line to just: .addHeader("Authorization", pixelLabSecret)
                .addHeader("Authorization", "Bearer $pixelLabSecret")
                .post(jsonBody.toString().toRequestBody("application/json".toMediaTypeOrNull()))
                .build()

            try {
                val response = client.newCall(request).execute()
                val responseString = response.body?.string() ?: ""

                if (response.isSuccessful) {
                    val jsonResponse = JSONObject(responseString)
                    // Ensure we are pulling the correct field
                    if (jsonResponse.has("image")) {
                        jsonResponse.getJSONObject("image").optString("base64")
                    } else {
                        Log.e("PixelCat", "JSON success but no image field: $responseString")
                        null
                    }
                } else {
                    Log.e("PixelCat", "PixelLab Failed: ${response.code} - $responseString")
                    withContext(Dispatchers.Main) {
                        statusMessage = "PixelLab Error: ${response.code}"
                    }
                    null
                }
            } catch (e: Exception) {
                Log.e("PixelCat", "PixelLab Connection Error", e)
                null
            }
        }
    }

    private suspend fun removeBackground(bitmap: Bitmap): Bitmap? {
        return withContext(Dispatchers.IO) {
            try {
                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                val byteArray = stream.toByteArray()

                val requestBody = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("image_file", "sticker.png", byteArray.toRequestBody("image/png".toMediaType()))
                    .addFormDataPart("size", "auto")
                    .build()

                val request = Request.Builder()
                    .url("https://api.remove.bg/v1.0/removebg")
                    .addHeader("X-Api-Key", removeBgApiKey)
                    .post(requestBody)
                    .build()

                val response = client.newCall(request).execute()

                // DIAGNOSTIC LOG
                Log.d("PixelCat", "RemoveBG Status: ${response.code}")

                if (response.isSuccessful) {
                    val responseBytes = response.body?.bytes()
                    if (responseBytes != null) {
                        BitmapFactory.decodeByteArray(responseBytes, 0, responseBytes.size)
                    } else null
                } else {
                    val errorText = response.body?.string() ?: ""
                    Log.e("PixelCat", "RemoveBG Error Body: $errorText")
                    withContext(Dispatchers.Main) {
                        statusMessage = "RemoveBG Error: ${response.code}"
                    }
                    null
                }
            } catch (e: Exception) {
                Log.e("PixelCat", "RemoveBG Exception", e)
                null
            }
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 80, stream)
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }
}