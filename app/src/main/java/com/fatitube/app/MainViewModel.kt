package com.fatitube.app

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel

enum class ThemeMode(val label: String) { SYSTEM("Sistem"), LIGHT("Terang"), DARK("Gelap") }

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var themeMode by mutableStateOf(
        ThemeMode.entries.firstOrNull { it.name == prefs.getString("theme", null) } ?: ThemeMode.SYSTEM
    )
        private set

    /** Alamat yang menunggu dibuka browser. */
    var pendingUrl by mutableStateOf<String?>(null)
    /** Riwayat halaman, agar tidak hilang saat pindah menu. */
    var webState: android.os.Bundle? = null

    fun updateTheme(mode: ThemeMode) {
        themeMode = mode
        prefs.edit().putString("theme", mode.name).apply()
    }
}
