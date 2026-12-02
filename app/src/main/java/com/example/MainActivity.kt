package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.data.ai.LocalSampleAiRepository
import com.example.data.local.GymDatabase
import com.example.data.preferences.SessionPreferences
import com.example.data.repository.GymRepository
import com.example.ui.GymRecoveryApp

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val db = GymDatabase.getInstance(applicationContext)
    val prefs = SessionPreferences(applicationContext)
    val repository = GymRepository(db, prefs)
    val aiRepository = LocalSampleAiRepository()

    setContent {
      GymRecoveryApp(
        repository = repository,
        aiRepository = aiRepository,
      )
    }
  }
}
