package com.example.tjtalks.data

import com.example.tjtalks.data.model.ChatRequest
import com.example.tjtalks.data.model.ChatResponse
import com.example.tjtalks.data.model.Message
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class OpenClawRepository {
  private val client = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .writeTimeout(15, TimeUnit.SECONDS)
    .build()

  private val json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
  }

  suspend fun sendMessage(
    baseUrl: String,
    token: String,
    model: String,
    conversation: List<Message>
  ): String = withContext(Dispatchers.IO) {
    val cleanUrl = if (baseUrl.startsWith("http://") || baseUrl.startsWith("https://")) {
      baseUrl.trim().removeSuffix("/")
    } else {
      "http://${baseUrl.trim().removeSuffix("/")}"
    }
    
    val url = "$cleanUrl/v1/chat/completions"
    val requestBodyObj = ChatRequest(
      model = model,
      messages = conversation,
      stream = false
    )
    val requestBodyString = json.encodeToString(ChatRequest.serializer(), requestBodyObj)
    val requestBody = requestBodyString.toRequestBody("application/json; charset=utf-8".toMediaType())

    val requestBuilder = Request.Builder()
      .url(url)
      .post(requestBody)

    if (token.isNotBlank()) {
      requestBuilder.addHeader("Authorization", "Bearer $token")
    }

    val request = requestBuilder.build()

    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) {
        throw IOException("HTTP Error: ${response.code} - ${response.message}")
      }
      val responseBody = response.body?.string() ?: throw IOException("Empty response body")
      val chatResponse = json.decodeFromString(ChatResponse.serializer(), responseBody)
      return@withContext chatResponse.choices.firstOrNull()?.message?.content 
        ?: throw IOException("No message returned from agent")
    }
  }
}
