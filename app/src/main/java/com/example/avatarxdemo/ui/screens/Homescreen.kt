package com.example.avatarxdemo.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.avatarxdemo.ui.components.FeatureCard
import com.example.avatarxdemo.ui.theme.AccentPrimary
import com.example.avatarxdemo.ui.theme.AccentSecondary
import com.example.avatarxdemo.ui.theme.AccentWarm
import com.example.avatarxdemo.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    onNavigateTracking: () -> Unit,
    onNavigateTryOn: () -> Unit,
    onNavigateScan: () -> Unit
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            Text(
                text = "AvatarX",
                style = MaterialTheme.typography.displayLarge
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Real-time body tracking & virtual try-on",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(36.dp))

            FeatureCard(
                title = "Body Tracking",
                description = "Live full-body skeleton tracking with shoulder, hip & height estimation from your camera.",
                accent = AccentSecondary,
                onClick = onNavigateTracking
            )
            Spacer(modifier = Modifier.height(16.dp))
            FeatureCard(
                title = "Virtual Try-On",
                description = "Overlay a garment on your tracked body in real time — scaled and rotated to fit you as you move.",
                accent = AccentPrimary,
                onClick = onNavigateTryOn
            )
            Spacer(modifier = Modifier.height(16.dp))
            FeatureCard(
                title = "Scan a Garment",
                description = "Capture a clothing item laid flat and automatically remove the background to create a try-on asset.",
                accent = AccentWarm,
                onClick = onNavigateScan
            )

            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = "Built by Dhiraj",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}