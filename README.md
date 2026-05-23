# TJ — Voice Interface for OpenClaw

**TJ** is an Android voice companion app that connects to your self-hosted [OpenClaw](https://github.com/mayanksagar26/openclaw) agent over a local network or VPS. Speak naturally, get spoken responses back — a full voice-first conversation loop, no cloud middleman required.

The name and spirit come from **T.J. Detweiler** from *Recess* — the kid who bends the rules, hustles smarter, and talks his way through everything. TJ the app does the same: it's scrappy, self-hosted, and talks to your agent the way TJ Detweiler talks his way out of trouble.

---

## What It Does

- **Voice in, voice out** — tap the orb to speak; TJ transcribes, sends to your agent, and reads the reply aloud via Android TTS.
- **Text fallback** — a text input bar at the bottom for when you don't want to speak.
- **OpenClaw wire protocol** — speaks OpenAI-compatible `/v1/chat/completions` so it works with any OpenClaw deployment or compatible backend.
- **Configurable endpoint** — point it at any host: LAN IP, VPS, Tailscale address. Set a bearer token if your endpoint is secured.
- **Live mic visualizer** — a monochromatic animated orb reflects voice state (idle / listening / thinking / speaking) with waveform-driven animations.
- **Conversation history** — full chat thread sent on every turn so TJ maintains context.
- **Auto-TTS toggle** — optionally mute spoken responses if you prefer text-only.

---

## Architecture

```
┌──────────────────────────────────┐
│           TJ Android App         │
│                                  │
│  VoiceController (STT + TTS)     │
│       │                          │
│  MainScreenViewModel             │
│       │                          │
│  OpenClawRepository (OkHttp)     │
│       │                          │
│  SettingsRepository (SharedPrefs)│
└────────────┬─────────────────────┘
             │  POST /v1/chat/completions
             ▼
     ┌───────────────┐
     │  OpenClaw VPS │
     │  (your agent) │
     └───────────────┘
```

Built with:

- **Jetpack Compose** + Material 3
- **AndroidViewModel** + Kotlin coroutines + StateFlow
- **Android SpeechRecognizer** (on-device STT)
- **Android TextToSpeech** (on-device TTS)
- **OkHttp** + **kotlinx.serialization** for the OpenClaw HTTP layer
- **Navigation3** for screen routing

---

## Setup

### 1. Clone & open in Android Studio

```bash
git clone https://github.com/mayanksagar26/voice-claw-android.git
cd voice-claw-android
```

Open in Android Studio (Ladybug or newer). Let Gradle sync.

### 2. Run on a physical device

Voice features require a real device — the emulator microphone is unreliable for continuous speech recognition.

```
Run > Run 'app'
```

### 3. Configure the endpoint

Tap the **⚙ Settings** icon in the top bar and fill in:

| Field | Example | Notes |
|---|---|---|
| VPS Host URL | `http://192.168.1.42:18789` | LAN IP, VPS hostname, or Tailscale address |
| API Bearer Token | `your-secret-token` | Leave blank if your endpoint is open |
| Model Name | `openclaw` | Model identifier forwarded in the request body |
| Speak Responses | toggle | Enables Android TTS for agent replies |

Hit **Save** and tap the orb to start talking.

---

## Permissions

| Permission | Why |
|---|---|
| `RECORD_AUDIO` | Microphone access for speech recognition |
| `INTERNET` | HTTP calls to your OpenClaw endpoint |

Both are declared in `AndroidManifest.xml`. `RECORD_AUDIO` is requested at runtime on first use.

---

## Project Structure

```
app/src/main/java/com/example/tjtalks/
├── MainActivity.kt                 # Entry point, edge-to-edge setup
├── Navigation.kt                   # Nav3 host
├── NavigationKeys.kt               # Type-safe route keys
├── data/
│   ├── model/OpenClawApi.kt        # Request/response data classes
│   ├── OpenClawRepository.kt       # HTTP layer (OkHttp)
│   ├── DataRepository.kt
│   └── SettingsRepository.kt       # SharedPreferences persistence
├── ui/
│   ├── main/
│   │   ├── MainScreen.kt           # Full UI (orb, chat, settings dialog)
│   │   └── MainScreenViewModel.kt  # State + voice coordination
│   └── components/
│       └── VoiceWaveform.kt        # Animated orb canvas (Idle/Listening/Processing/Speaking)
├── voice/
│   └── VoiceController.kt          # SpeechRecognizer + TextToSpeech wrapper
└── theme/
    ├── Color.kt
    ├── Theme.kt
    └── Type.kt
```

---

## Requirements

- Android 7.0+ (API 24)
- A running OpenClaw instance reachable from the device
- Physical device recommended for voice input

---

## License

MIT
