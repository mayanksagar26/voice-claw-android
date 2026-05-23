package com.example.tjtalks.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class VoiceController(private val context: Context) : RecognitionListener, TextToSpeech.OnInitListener {
  private val tag = "VoiceController"

  private var speechRecognizer: SpeechRecognizer? = null
  private var tts: TextToSpeech? = null
  private var isTtsInitialized = false

  private val _isListening = MutableStateFlow(false)
  val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

  private val _isSpeaking = MutableStateFlow(false)
  val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

  private val _rmsDb = MutableStateFlow(0f)
  val rmsDb: StateFlow<Float> = _rmsDb.asStateFlow()

  private val _spokenText = MutableSharedFlow<String>()
  val spokenText: SharedFlow<String> = _spokenText.asSharedFlow()

  private val _partialText = MutableStateFlow("")
  val partialText: StateFlow<String> = _partialText.asStateFlow()

  private val _error = MutableSharedFlow<String>()
  val error: SharedFlow<String> = _error.asSharedFlow()

  init {
    initializeSpeechRecognizer()
    initializeTextToSpeech()
  }

  private fun initializeSpeechRecognizer() {
    if (SpeechRecognizer.isRecognitionAvailable(context)) {
      speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
        setRecognitionListener(this@VoiceController)
      }
    } else {
      Log.e(tag, "Speech recognition is not available on this device")
    }
  }

  private fun initializeTextToSpeech() {
    tts = TextToSpeech(context, this)
  }

  // --- Speech To Text (STT) Actions ---

  fun startListening() {
    // Stop speaking before listening
    stopSpeaking()

    if (speechRecognizer == null) {
      initializeSpeechRecognizer()
    }

    if (speechRecognizer == null) {
      sendError("Speech recognizer not available")
      return
    }

    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
      putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
      putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
    }

    try {
      _partialText.value = ""
      speechRecognizer?.startListening(intent)
      _isListening.value = true
    } catch (e: Exception) {
      Log.e(tag, "Failed to start listening", e)
      sendError("Failed to start listening: ${e.localizedMessage}")
      _isListening.value = false
    }
  }

  fun stopListening() {
    try {
      speechRecognizer?.stopListening()
    } catch (e: Exception) {
      Log.e(tag, "Failed to stop listening", e)
    }
    _isListening.value = false
    _rmsDb.value = 0f
  }

  fun cancelListening() {
    try {
      speechRecognizer?.cancel()
    } catch (e: Exception) {
      Log.e(tag, "Failed to cancel listening", e)
    }
    _isListening.value = false
    _rmsDb.value = 0f
    _partialText.value = ""
  }

  // --- Text To Speech (TTS) Actions ---

  fun speak(text: String) {
    if (!isTtsInitialized || tts == null) {
      Log.w(tag, "TTS not initialized yet")
      return
    }
    // Stop recording if speaking
    cancelListening()

    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
      override fun onStart(utteranceId: String?) {
        _isSpeaking.value = true
      }

      override fun onDone(utteranceId: String?) {
        _isSpeaking.value = false
      }

      @Deprecated("Deprecated in Java")
      override fun onError(utteranceId: String?) {
        _isSpeaking.value = false
        sendError("TTS Playback Error")
      }

      override fun onError(utteranceId: String?, errorCode: Int) {
        _isSpeaking.value = false
        sendError("TTS Error: code $errorCode")
      }
    })

    try {
      // Use QUEUE_FLUSH to override any ongoing speech
      tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tjtalks_utterance")
    } catch (e: Exception) {
      Log.e(tag, "TTS speak failed", e)
      _isSpeaking.value = false
    }
  }

  fun stopSpeaking() {
    try {
      if (tts?.isSpeaking == true) {
        tts?.stop()
      }
    } catch (e: Exception) {
      Log.e(tag, "Failed to stop speaking", e)
    }
    _isSpeaking.value = false
  }

  // --- RecognitionListener Callbacks ---

  override fun onReadyForSpeech(params: Bundle?) {
    _isListening.value = true
    _rmsDb.value = 0f
  }

  override fun onBeginningOfSpeech() {}

  override fun onRmsChanged(rmsdB: Float) {
    _rmsDb.value = rmsdB
  }

  override fun onBufferReceived(buffer: ByteArray?) {}

  override fun onEndOfSpeech() {
    _isListening.value = false
    _rmsDb.value = 0f
  }

  override fun onError(errorType: Int) {
    _isListening.value = false
    _rmsDb.value = 0f
    val message = when (errorType) {
      SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
      SpeechRecognizer.ERROR_CLIENT -> "Client side error"
      SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permissions missing"
      SpeechRecognizer.ERROR_NETWORK -> "Network error"
      SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
      SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized"
      SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech service busy"
      SpeechRecognizer.ERROR_SERVER -> "Server error"
      SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input detected"
      else -> "Unknown speech error"
    }
    Log.w(tag, "Speech recognizer error: $message (code $errorType)")
    // Avoid spamming NO_MATCH error as it can be common
    if (errorType != SpeechRecognizer.ERROR_NO_MATCH) {
      sendError(message)
    }
  }

  override fun onResults(results: Bundle?) {
    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
    val text = matches?.firstOrNull()
    if (!text.isNullOrBlank()) {
      _partialText.value = text
      try {
        val success = _spokenText.tryEmit(text)
        if (!success) {
          // If tryEmit fails (e.g. no active collectors or buffer overflow), we launch in background
          // But SharedFlow is constructed with replay=0, extraBufferCapacity=1 or more or we handle it in viewModel
        }
      } catch (e: Exception) {
        Log.e(tag, "Error emitting spoken text", e)
      }
    }
    _isListening.value = false
    _rmsDb.value = 0f
  }

  override fun onPartialResults(partialResults: Bundle?) {
    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
    val text = matches?.firstOrNull()
    if (!text.isNullOrBlank()) {
      _partialText.value = text
    }
  }

  override fun onEvent(eventType: Int, params: Bundle?) {}

  // --- TextToSpeech.OnInitListener Callback ---

  override fun onInit(status: Int) {
    if (status == TextToSpeech.SUCCESS) {
      val result = tts?.setLanguage(Locale.getDefault())
      if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
        Log.w(tag, "Language not supported for TTS")
        sendError("System TTS language not supported")
      } else {
        isTtsInitialized = true
      }
    } else {
      Log.e(tag, "TTS Initialization failed")
      sendError("Failed to initialize TextToSpeech engine")
    }
  }

  private fun sendError(msg: String) {
    try {
      _error.tryEmit(msg)
    } catch (e: Exception) {
      Log.e(tag, "Error emitting error", e)
    }
  }

  fun destroy() {
    try {
      speechRecognizer?.destroy()
      speechRecognizer = null
    } catch (e: Exception) {
      Log.e(tag, "Error destroying SpeechRecognizer", e)
    }

    try {
      tts?.stop()
      tts?.shutdown()
      tts = null
    } catch (e: Exception) {
      Log.e(tag, "Error destroying TextToSpeech", e)
    }
  }
}
