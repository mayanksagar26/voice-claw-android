package com.example.tjtalks.data

import android.content.Context
import android.content.SharedPreferences

class SettingsRepository(context: Context) {
  private val prefs: SharedPreferences = context.getSharedPreferences("tjtalks_prefs", Context.MODE_PRIVATE)

  var vpsUrl: String
    get() = prefs.getString("vps_url", "http://192.168.1.100:18789") ?: "http://192.168.1.100:18789"
    set(value) = prefs.edit().putString("vps_url", value.trim().removeSuffix("/")).apply()

  var vpsToken: String
    get() = prefs.getString("vps_token", "") ?: ""
    set(value) = prefs.edit().putString("vps_token", value.trim()).apply()

  var autoTts: Boolean
    get() = prefs.getBoolean("auto_tts", true)
    set(value) = prefs.edit().putBoolean("auto_tts", value).apply()

  var modelName: String
    get() = prefs.getString("model_name", "openclaw") ?: "openclaw"
    set(value) = prefs.edit().putString("model_name", value.trim()).apply()
}
