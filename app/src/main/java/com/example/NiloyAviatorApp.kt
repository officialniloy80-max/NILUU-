package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsStore
import com.example.data.repository.AnalyzerRepository

class NiloyAviatorApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val settingsStore: SettingsStore by lazy { SettingsStore(this) }
    val repository: AnalyzerRepository by lazy {
        AnalyzerRepository(
            roundDao = database.roundDao(),
            settingsStore = settingsStore
        )
    }
}
