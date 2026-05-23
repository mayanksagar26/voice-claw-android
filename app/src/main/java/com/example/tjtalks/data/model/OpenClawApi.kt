package com.example.tjtalks.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Message(
  val role: String,
  val content: String
)

@Serializable
data class ChatRequest(
  val model: String,
  val messages: List<Message>,
  val stream: Boolean = false
)

@Serializable
data class Choice(
  val index: Int,
  val message: Message,
  @SerialName("finish_reason") val finishReason: String? = null
)

@Serializable
data class Usage(
  @SerialName("prompt_tokens") val promptTokens: Int = 0,
  @SerialName("completion_tokens") val completionTokens: Int = 0,
  @SerialName("total_tokens") val totalTokens: Int = 0
)

@Serializable
data class ChatResponse(
  val id: String? = null,
  @SerialName("object") val objectType: String? = null,
  val created: Long? = null,
  val model: String? = null,
  val choices: List<Choice>,
  val usage: Usage? = null
)
