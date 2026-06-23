package com.example.avatarxdemo.ui.home

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.example.avatarxdemo.MainActivity
import com.example.avatarxdemo.ui.screens.BodyTrackingScreen
import com.example.avatarxdemo.ui.screens.HomeScreen
import com.example.avatarxdemo.ui.theme.AvatarXTheme

enum class Screen { Home, BodyTracking }

class HomeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            AvatarXTheme {
                var currentScreen by remember { mutableStateOf(Screen.Home) }

                when (currentScreen) {
                    Screen.Home -> HomeScreen(
                        onNavigateTracking = { currentScreen = Screen.BodyTracking },
                        onNavigateTryOn = { startMainActivity("try_on") },
                        onNavigateScan = { startMainActivity("scan") },
                    )
                    Screen.BodyTracking -> BodyTrackingScreen(
                        onBack = { currentScreen = Screen.Home }
                    )
                }
            }
        }
    }

    private fun startMainActivity(mode: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra("EXTRA_MODE", mode)
        }
        startActivity(intent)
    }
}
