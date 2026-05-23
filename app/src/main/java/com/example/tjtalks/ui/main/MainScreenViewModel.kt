package com.example.tjtalks.ui.main

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tjtalks.data.OpenClawRepository
import com.example.tjtalks.data.SettingsRepository
import com.example.tjtalks.data.model.Message
import com.example.tjtalks.ui.components.VoiceState
import com.example.tjtalks.voice.VoiceController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

class MainScreenViewModel(application: Application) : AndroidViewModel(application) {
  private val tag = "MainScreenViewModel"

  private val settingsRepository = SettingsRepository(application)
  private val openClawRepository = OpenClawRepository()
  private val voiceController = VoiceController(application)

  private val _conversation = MutableStateFlow<List<Message>>(emptyList())
  val conversation: StateFlow<List<Message>> = _conversation.asStateFlow()

  private val _processing = MutableStateFlow(false)
  
  // Combine internal states to derive UI VoiceState
  val voiceState: StateFlow<VoiceState> = combine(
    voiceController.isListening,
    voiceController.isSpeaking,
    _processing
  ) { isListening, isSpeaking, isProcessing ->
    when {
      isProcessing -> VoiceState.Processing
      isListening -> VoiceState.Listening
      isSpeaking -> VoiceState.Speaking
      else -> VoiceState.Idle
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VoiceState.Idle)

  val rmsDb: StateFlow<Float> = voiceController.rmsDb
  val partialText: StateFlow<String> = voiceController.partialText

  private val _errorMessage = MutableStateFlow<String?>(null)
  val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

  // Setting fields exposed to the UI
  private val _vpsUrl = MutableStateFlow(settingsRepository.vpsUrl)
  val vpsUrl: StateFlow<String> = _vpsUrl.asStateFlow()

  private val _vpsToken = MutableStateFlow(settingsRepository.vpsToken)
  val vpsToken: StateFlow<String> = _vpsToken.asStateFlow()

  private val _modelName = MutableStateFlow(settingsRepository.modelName)
  val modelName: StateFlow<String> = _modelName.asStateFlow()

  private val _autoTts = MutableStateFlow(settingsRepository.autoTts)
  val autoTts: StateFlow<Boolean> = _autoTts.asStateFlow()

  init {
    // Welcome message
    _conversation.value = listOf(
      Message("assistant", "Hello! I am your OpenClaw voice agent. Tap the microphone to start talking.")
    )

    // Listen to transcribed speech from VoiceController
    viewModelScope.launch {
      voiceController.spokenText.collect { text ->
        if (text.isNotBlank() && voiceState.value == VoiceState.Listening) {
          sendUserMessage(text)
        }
      }
    }

    // Collect errors from VoiceController
    viewModelScope.launch {
      voiceController.error.collect { errorMsg ->
        _errorMessage.value = errorMsg
      }
    }
  }

  fun toggleVoice() {
    _errorMessage.value = null
    val currentState = voiceState.value
    when (currentState) {
      VoiceState.Idle -> {
        voiceController.startListening()
      }
      VoiceState.Listening -> {
        voiceController.stopListening()
      }
      VoiceState.Speaking -> {
        voiceController.stopSpeaking()
      }
      VoiceState.Processing -> {
        // Can interrupt if needed, or do nothing
      }
    }
  }

  fun sendTextMessage(text: String) {
    if (text.isBlank()) return
    _errorMessage.value = null
    voiceController.stopSpeaking()
    sendUserMessage(text)
  }

  private fun sendUserMessage(text: String) {
    viewModelScope.launch {
      val userMessage = Message("user", text)
      val currentList = _conversation.value
      val updatedList = currentList + userMessage
      _conversation.value = updatedList
      _processing.value = true

      try {
        val response = openClawRepository.sendMessage(
          baseUrl = _vpsUrl.value,
          token = _vpsToken.value,
          model = _modelName.value,
          conversation = updatedList
        )
        
        _conversation.value = _conversation.value + Message("assistant", response)
        
        if (_autoTts.value) {
          voiceController.speak(response)
        }
      } catch (e: IOException) {
        Log.e(tag, "Network error calling OpenClaw", e)
        _errorMessage.value = "Network Error: ${e.localizedMessage}"
      } catch (e: Exception) {
        Log.e(tag, "Unexpected error", e)
        _errorMessage.value = "Error: ${e.localizedMessage}"
      } finally {
        _processing.value = false
      }
    }
  }

  fun clearConversation() {
    voiceController.stopSpeaking()
    voiceController.cancelListening()
    _conversation.value = listOf(
      Message("assistant", "Conversation cleared. Ready to start again.")
    )
    _errorMessage.value = null
  }

  fun saveSettings(url: String, token: String, model: String, ttsEnabled: Boolean) {
    settingsRepository.vpsUrl = url
    settingsRepository.vpsToken = token
    settingsRepository.modelName = model
    settingsRepository.autoTts = ttsEnabled

    _vpsUrl.value = settingsRepository.vpsUrl
    _vpsToken.value = settingsRepository.vpsToken
    _modelName.value = settingsRepository.modelName
    _autoTts.value = settingsRepository.autoTts
  }

  fun clearError() {
    _errorMessage.value = null
  }

  override fun onCleared() {
    super.onCleared()
    voiceController.destroy()
  }
}
