package com.banatech.imposter.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
    }
}

@Composable
fun HomeScreen(
    canResume: Boolean,
    onNewGame: () -> Unit,
    onResume: () -> Unit,
    onRules: () -> Unit,
    onCustomPairs: () -> Unit,
) {
    ScreenLayout(title = null) {
        VSpace(48.dp)
        Text("Imposter", style = MaterialTheme.typography.displayLarge)
        VSpace(48.dp)
        PrimaryButton("Nouvelle partie", onNewGame)
        if (canResume) {
            VSpace(12.dp)
            SecondaryButton("Reprendre la partie", onResume)
        }
        VSpace(32.dp)
        Divider()
        LinkRow("Règles", onRules)
        Divider()
        LinkRow("Mes paires", onCustomPairs)
        Divider()
    }
}
