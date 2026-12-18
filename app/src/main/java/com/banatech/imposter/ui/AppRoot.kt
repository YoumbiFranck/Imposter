package com.banatech.imposter.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.banatech.imposter.GameViewModel
import com.banatech.imposter.Screen
import com.banatech.imposter.UiState
import com.banatech.imposter.game.Phase

@Composable
fun AppRoot(state: UiState, vm: GameViewModel) {
    // RULES returns to SETUP when it was opened from there.
    var rulesFromSetup by rememberSaveable { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (state.loading) {
            LoadingScreen()
            return@Surface
        }
        when (state.screen) {
            Screen.HOME -> HomeScreen(
                canResume = state.game != null && state.game.phase !is Phase.Finished,
                onNewGame = { vm.navigate(Screen.SETUP) },
                onResume = { vm.resumeGame() },
                onRules = {
                    rulesFromSetup = false
                    vm.navigate(Screen.RULES)
                },
                onCustomPairs = { vm.navigate(Screen.CUSTOM_PAIRS) },
            )

            Screen.SETUP -> {
                BackHandler { vm.navigate(Screen.HOME) }
                SetupScreen(
                    state = state,
                    vm = vm,
                    onBack = { vm.navigate(Screen.HOME) },
                    onRules = {
                        rulesFromSetup = true
                        vm.navigate(Screen.RULES)
                    },
                )
            }

            Screen.RULES -> {
                val back = { vm.navigate(if (rulesFromSetup) Screen.SETUP else Screen.HOME) }
                BackHandler(onBack = back)
                RulesScreen(onBack = back)
            }

            Screen.CUSTOM_PAIRS -> {
                BackHandler { vm.navigate(Screen.HOME) }
                CustomPairsScreen(
                    pairs = state.customPairs,
                    vm = vm,
                    onBack = { vm.navigate(Screen.HOME) },
                )
            }

            Screen.GAME -> GameScreen(game = state.game, vm = vm)
        }
    }
}
