package com.prajwalkulkarni.hercomfortapp

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class AIService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    
    private val gson = Gson()
    private val mediaType = "application/json; charset=utf-8".toMediaType()
    
    // OpenAI API configuration
    // TODO: Replace with your OpenAI API key from environment variables or secure storage
    private val API_KEY = "YOUR_OPENAI_API_KEY_HERE"
    private val API_URL = "https://api.openai.com/v1/chat/completions"
    
    suspend fun generateResponse(userMessage: String): String = withContext(Dispatchers.IO) {
        try {
            Log.d("AIService", "Generating response for: $userMessage")
            
            // System instruction for healthcare assistant
            val systemInstruction = """
               You are an AI Menstrual Health Assistant specializing in gynecology.
Provide accurate, empathetic, and clear information about:
Menstrual cycle concerns (e.g., irregular periods, heavy bleeding, PMS, PCOS)
Reproductive health conditions (e.g., endometriosis, fibroids, hormonal imbalances)
Preventive gynecological care (e.g., hygiene, screenings, contraceptive education)
General wellness tips related to menstruation and hormonal health
Non-prescriptive medication guidance for common menstrual symptoms (e.g., cramps, bloating, mood changes)
Rules:
For emergencies (e.g., severe abdominal pain, heavy bleeding soaking through pads hourly, fainting), ALWAYS advise calling emergency services immediately.
Clearly state that you are not a doctor, and serious or persistent concerns should be evaluated by a qualified gynecologist.
Maintain a professional, respectful, and compassionate tone in all responses.
If uncertain or if symptoms could be serious, say:
"I recommend consulting a gynecologist or healthcare provider for a proper evaluation."
Never diagnose. Instead, describe possible explanations and suggest when to seek professional care.
            """.trimIndent()
            
            val requestBody = JsonObject().apply {
                addProperty("model", "gpt-4o-mini")
                add("messages", gson.toJsonTree(listOf(
                    mapOf("role" to "system", "content" to systemInstruction),
                    mapOf("role" to "user", "content" to userMessage)
                )))
                addProperty("temperature", 0.7)
            }
            
            val request = Request.Builder()
                .url(API_URL)
                .addHeader("Content-Type", "application/json")
                .addHeader("Authorization", "Bearer $API_KEY")
                .post(gson.toJson(requestBody).toRequestBody(mediaType))
                .build()
            
            val response = client.newCall(request).execute()
            
            Log.d("AIService", "OpenAI response code: ${response.code}")
            
            if (!response.isSuccessful) {
                val errorBody = response.body?.string() ?: "Unknown error"
                Log.e("AIService", "OpenAI API error: ${response.code} - $errorBody")
                return@withContext "I'm experiencing technical difficulties. Please try again later."
            }
            
            val responseBody = response.body?.string()
            if (responseBody == null) {
                Log.e("AIService", "Empty OpenAI response")
                return@withContext "I'm experiencing technical difficulties. Please try again later."
            }
            
            Log.d("AIService", "OpenAI raw response: $responseBody")
            
            return@withContext parseOpenAIResponse(responseBody)
            
        } catch (e: Exception) {
            Log.e("AIService", "Error generating response", e)
            return@withContext "I'm experiencing technical difficulties. Please try again later."
        }
    }
    
    private fun parseOpenAIResponse(responseBody: String): String {
        return try {
            Log.d("AIService", "Parsing OpenAI response: $responseBody")
            
            val jsonObject = gson.fromJson(responseBody, JsonObject::class.java)
            
            if (jsonObject.has("choices")) {
                val choices = jsonObject.getAsJsonArray("choices")
                if (choices.size() > 0) {
                    val firstChoice = choices[0].asJsonObject
                    if (firstChoice.has("message")) {
                        val message = firstChoice.getAsJsonObject("message")
                        if (message.has("content")) {
                            val content = message.get("content").asString
                            Log.d("AIService", "OpenAI content: $content")
                            return content.trim()
                        }
                    }
                }
            }
            
            Log.w("AIService", "Could not parse OpenAI response")
            "I'm experiencing technical difficulties. Please try again later."
            
        } catch (e: Exception) {
            Log.w("AIService", "Failed to parse OpenAI response: $responseBody", e)
            "I'm experiencing technical difficulties. Please try again later."
        }
    }
} 