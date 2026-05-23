package com.example.tjtalks.ui.main

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.example.tjtalks.data.model.Message
import com.example.tjtalks.ui.components.VoiceState
import com.example.tjtalks.ui.components.VoiceWaveform

// Apple-inspired anodized aluminum space-gray palette
val AnodizedBlack = Color(0xFF000000)        // Deep anodized pure black
val SatinSilver = Color(0xFFE5E5EA)          // Refined light silver
val SlateMuted = Color(0xFF86868B)           // Apple system secondary text slate gray
val AluminumContainer = Color(0xFF16161A)    // Extremely dark graphite aluminum
val SatinDarkGray = Color(0xFF2C2C35)        // Matte keyboard/bubble space gray
val FineLineColor = Color(0xFF2E2E36)        // Perfect thin border slate line

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
  onItemClick: (NavKey) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: MainScreenViewModel = viewModel()
) {
  val context = LocalContext.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val focusManager = LocalFocusManager.current

  val conversation by viewModel.conversation.collectAsState()
  val voiceState by viewModel.voiceState.collectAsState()
  val rmsDb by viewModel.rmsDb.collectAsState()
  val partialText by viewModel.partialText.collectAsState()
  val errorMessage by viewModel.errorMessage.collectAsState()

  // Settings states
  val vpsUrl by viewModel.vpsUrl.collectAsState()
  val vpsToken by viewModel.vpsToken.collectAsState()
  val modelName by viewModel.modelName.collectAsState()
  val autoTts by viewModel.autoTts.collectAsState()

  var showSettings by remember { mutableStateOf(false) }
  var textInput by remember { mutableStateOf("") }
  
  val listState = rememberLazyListState()

  // Scroll to bottom when conversation size changes
  LaunchedEffect(conversation.size) {
    if (conversation.isNotEmpty()) {
      listState.animateScrollToItem(conversation.size - 1)
    }
  }

  // Handle error messages with short toasts
  LaunchedEffect(errorMessage) {
    errorMessage?.let {
      Toast.makeText(context, it, Toast.LENGTH_LONG).show()
      viewModel.clearError()
    }
  }

  // Audio permission launcher
  val requestPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    if (isGranted) {
      viewModel.toggleVoice()
    } else {
      Toast.makeText(context, "Microphone permission is required for voice conversation.", Toast.LENGTH_SHORT).show()
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "TJTalks",
            fontWeight = FontWeight.Bold,
            color = Color.White
          )
        },
        actions = {
          IconButton(onClick = { viewModel.clearConversation() }) {
            Icon(Icons.Default.Delete, contentDescription = "Clear chat", tint = SlateMuted)
          }
          IconButton(onClick = { showSettings = true }) {
            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = SlateMuted)
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = AnodizedBlack,
          titleContentColor = Color.White
        ),
        modifier = Modifier.border(width = 0.5.dp, color = FineLineColor)
      )
    },
    containerColor = AnodizedBlack
  ) { paddingValues ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(paddingValues)
        .imePadding()
        .navigationBarsPadding(),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // 1. Conversation feed
      LazyColumn(
        state = listState,
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        items(conversation) { message ->
          ChatBubble(message = message)
        }
      }

      // 2. Transcribing partial text readout
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        AnimatedVisibility(
          visible = partialText.isNotBlank(),
          enter = fadeIn(),
          exit = fadeOut()
        ) {
          Text(
            text = partialText,
            color = SlateMuted,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth(),
            maxLines = 2
          )
        }
      }

      // 3. Monochromatic matte voice orb centerpiece
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(bottom = 24.dp)
      ) {
        Box(
          modifier = Modifier
            .size(120.dp)
            .clip(CircleShape)
            .clickable {
              // CRITICAL: Unfocus typewriter and keep keyboard hidden
              focusManager.clearFocus()
              keyboardController?.hide()

              val permissionCheck = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
              if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
                viewModel.toggleVoice()
              } else {
                requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
              }
            },
          contentAlignment = Alignment.Center
        ) {
          VoiceWaveform(
            state = voiceState,
            rmsDb = rmsDb,
            modifier = Modifier.size(120.dp)
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // State subtitle description: Monochromatic & clean
        Text(
          text = when (voiceState) {
            VoiceState.Idle -> "Tap to Speak"
            VoiceState.Listening -> "Listening..."
            VoiceState.Processing -> "Thinking..."
            VoiceState.Speaking -> "Speaking..."
          },
          color = when (voiceState) {
            VoiceState.Idle -> SlateMuted
            else -> Color.White
          },
          fontWeight = FontWeight.SemiBold,
          style = MaterialTheme.typography.bodyMedium
        )
      }

      // 4. Text Input Fallback Bar at the bottom
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        OutlinedTextField(
          value = textInput,
          onValueChange = { textInput = it },
          placeholder = { Text("Type a message...", color = SlateMuted) },
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SlateMuted,
            unfocusedBorderColor = FineLineColor,
            focusedContainerColor = AluminumContainer,
            unfocusedContainerColor = AluminumContainer,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White
          ),
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.weight(1f),
          maxLines = 3
        )
        Spacer(modifier = Modifier.width(8.dp))
        IconButton(
          onClick = {
            if (textInput.isNotBlank()) {
              viewModel.sendTextMessage(textInput)
              textInput = ""
              keyboardController?.hide()
              focusManager.clearFocus()
            }
          },
          modifier = Modifier
            .size(48.dp)
            .background(
              color = Color.White,
              shape = CircleShape
            )
        ) {
          Icon(
            imageVector = Icons.Default.Send,
            contentDescription = "Send text",
            tint = AnodizedBlack,
            modifier = Modifier.size(20.dp)
          )
        }
      }
    }
  }

  // Settings Configuration Dialog
  if (showSettings) {
    SettingsDialog(
      currentUrl = vpsUrl,
      currentToken = vpsToken,
      currentModel = modelName,
      currentTts = autoTts,
      onDismiss = { showSettings = false },
      onSave = { url, token, model, ttsEnabled ->
        viewModel.saveSettings(url, token, model, ttsEnabled)
        showSettings = false
        Toast.makeText(context, "Settings Saved!", Toast.LENGTH_SHORT).show()
      }
    )
  }
}

@Composable
fun ChatBubble(message: Message) {
  val isUser = message.role == "user"
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
  ) {
    Box(
      modifier = Modifier
        .widthIn(max = 280.dp)
        .background(
          color = if (isUser) SatinDarkGray else AluminumContainer,
          shape = if (isUser) {
            RoundedCornerShape(16.dp, 16.dp, 0.dp, 16.dp)
          } else {
            RoundedCornerShape(16.dp, 16.dp, 16.dp, 0.dp)
          }
        )
        .border(
          width = 0.5.dp,
          color = if (isUser) Color.Transparent else FineLineColor,
          shape = if (isUser) {
            RoundedCornerShape(16.dp, 16.dp, 0.dp, 16.dp)
          } else {
            RoundedCornerShape(16.dp, 16.dp, 16.dp, 0.dp)
          }
        )
        .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
      Text(
        text = message.content,
        color = Color.White,
        style = MaterialTheme.typography.bodyMedium
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDialog(
  currentUrl: String,
  currentToken: String,
  currentModel: String,
  currentTts: Boolean,
  onDismiss: () -> Unit,
  onSave: (url: String, token: String, model: String, ttsEnabled: Boolean) -> Unit
) {
  var url by remember { mutableStateOf(currentUrl) }
  var token by remember { mutableStateOf(currentToken) }
  var model by remember { mutableStateOf(currentModel) }
  var ttsEnabled by remember { mutableStateOf(currentTts) }

  Dialog(onDismissRequest = onDismiss) {
    Card(
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = AluminumContainer),
      modifier = Modifier
        .fillMaxWidth()
        .border(0.5.dp, FineLineColor, RoundedCornerShape(24.dp))
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Text(
          text = "OpenClaw Endpoint",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = Color.White
        )
        
        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
          value = url,
          onValueChange = { url = it },
          label = { Text("VPS Host URL", color = SlateMuted) },
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = SatinSilver,
            unfocusedBorderColor = FineLineColor
          ),
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
          value = token,
          onValueChange = { token = it },
          label = { Text("API Bearer Token (Optional)", color = SlateMuted) },
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = SatinSilver,
            unfocusedBorderColor = FineLineColor
          ),
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
          value = model,
          onValueChange = { model = it },
          label = { Text("Model Name", color = SlateMuted) },
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = SatinSilver,
            unfocusedBorderColor = FineLineColor
          ),
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = "Speak Responses",
              color = Color.White,
              fontWeight = FontWeight.SemiBold
            )
            Text(
              text = "Read back agent replies (TTS)",
              color = SlateMuted,
              style = MaterialTheme.typography.bodySmall
            )
          }
          Switch(
            checked = ttsEnabled,
            onCheckedChange = { ttsEnabled = it },
            colors = SwitchDefaults.colors(
              checkedThumbColor = Color.White,
              checkedTrackColor = SlateMuted
            )
          )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End
        ) {
          IconButton(onClick = onDismiss) {
            Text("Cancel", color = SlateMuted)
          }
          Spacer(modifier = Modifier.width(16.dp))
          Button(
            onClick = { onSave(url, token, model, ttsEnabled) },
            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp)
          ) {
            Text("Save", color = AnodizedBlack, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
