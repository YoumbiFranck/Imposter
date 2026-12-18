package com.banatech.imposter.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.banatech.imposter.GameViewModel
import com.banatech.imposter.game.GameState
import com.banatech.imposter.game.Phase
import com.banatech.imposter.game.Player
import com.banatech.imposter.game.Role as GameRole
import com.banatech.imposter.game.label

@Composable
fun GameScreen(game: GameState?, vm: GameViewModel) {
    var showQuit by rememberSaveable { mutableStateOf(false) }

    if (game == null) {
        LoadingScreen()
        return
    }
    val phase = game.phase

    BackHandler {
        if (phase is Phase.Finished) vm.quitGame() else showQuit = true
    }

    when (phase) {
        is Phase.Distribution -> DistributionScreen(
            game = game,
            index = phase.index,
            onMemorized = { vm.confirmMemorized(phase.index) },
        )
        is Phase.Round -> RoundScreen(
            game = game,
            phase = phase,
            onVote = { vm.openVote(phase.number) },
            onQuit = { showQuit = true },
        )
        is Phase.Vote -> VoteScreen(
            game = game,
            roundNumber = phase.roundNumber,
            onEliminate = { id -> vm.eliminate(phase.roundNumber, id) },
            onTie = { vm.declareTie(phase.roundNumber) },
        )
        is Phase.Eliminated -> EliminatedScreen(
            player = game.player(phase.playerId),
            onContinue = { vm.continueAfterElimination(phase.playerId) },
        )
        is Phase.BlankGuess -> BlankGuessScreen(
            game = game,
            playerId = phase.playerId,
            onResult = { correct -> vm.blankGuessResult(phase.playerId, correct) },
        )
        is Phase.Finished -> FinishedScreen(
            game = game,
            phase = phase,
            onReplay = { vm.replaySamePlayers() },
            onHome = { vm.quitGame() },
        )
    }

    if (showQuit && phase !is Phase.Finished) {
        ConfirmDialog(
            title = "Abandonner la partie ?",
            text = "La partie en cours sera perdue.",
            confirmLabel = "Abandonner",
            onConfirm = { vm.quitGame() },
            onDismiss = { showQuit = false },
        )
    }
}

/** Hides a revealed secret as soon as the app is paused or stopped. */
@Composable
private fun HideOnBackground(hide: () -> Unit) {
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { hide() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { hide() }
}

// ---------------------------------------------------------------- Distribution

@Composable
private fun DistributionScreen(game: GameState, index: Int, onMemorized: () -> Unit) {
    val player = game.players.getOrNull(index) ?: return
    // Keyed by index: each player starts on the hand-over screen, with the secret hidden.
    // Plain remember (not saveable): after a restart or rotation the hand-over screen shows again.
    var handedOver by remember(index) { mutableStateOf(false) }
    var revealed by remember(index) { mutableStateOf(false) }
    // Guards against a double tap on "J'ai mémorisé" skipping the next player.
    var seenOnce by remember(index) { mutableStateOf(false) }
    // Leaving the app hides the word and goes back to the hand-over screen.
    HideOnBackground {
        revealed = false
        handedOver = false
    }

    if (!handedOver) {
        HandOverScreen(
            name = player.name,
            position = index + 1,
            total = game.players.size,
            onConfirm = { handedOver = true },
        )
        return
    }

    ScreenLayout(
        title = null,
        bottom = {
            PrimaryButton("J'ai mémorisé", onClick = onMemorized, enabled = seenOnce && !revealed)
        },
    ) {
        Text(
            "Joueur ${index + 1} sur ${game.players.size}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp),
        )
        VSpace(24.dp)
        Text(player.name, style = MaterialTheme.typography.displayMedium)
        Text(
            "Vérifie que personne d'autre ne regarde l'écran.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        VSpace(32.dp)

        val shape = MaterialTheme.shapes.large
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp)
                .clip(shape)
                .background(
                    if (revealed) MaterialTheme.colorScheme.surfaceContainerLowest
                    else MaterialTheme.colorScheme.surfaceVariant
                )
                .border(
                    width = if (revealed) 2.dp else 1.dp,
                    color = if (revealed) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                    shape = shape,
                )
                .pointerInput(index) {
                    detectTapGestures(
                        onPress = {
                            revealed = true
                            seenOnce = true
                            try {
                                tryAwaitRelease()
                            } finally {
                                revealed = false
                            }
                        },
                    )
                }
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (revealed) {
                SecretContent(player)
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.semantics(mergeDescendants = true) {},
                ) {
                    Text(
                        "Voir mon mot",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        "maintenir appuyé",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        VSpace(16.dp)
        Text(
            "Relâche pour cacher le mot, puis appuie sur « J'ai mémorisé ».",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Neutral screen shown before each player's secret: no secret on it, only who must take the phone.
 * The button sits in the middle of the screen, away from the bottom "J'ai mémorisé" button,
 * so a quick double tap on the previous screen cannot go through it.
 */
@Composable
private fun HandOverScreen(name: String, position: Int, total: Int, onConfirm: () -> Unit) {
    ScreenLayout(title = null) {
        Text(
            "Joueur $position sur $total",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp),
        )
        VSpace(48.dp)
        Text("Passe le téléphone à", style = MaterialTheme.typography.headlineSmall)
        Text(name, style = MaterialTheme.typography.displayMedium)
        VSpace(48.dp)
        PrimaryButton("Je suis $name", onClick = onConfirm)
        VSpace(16.dp)
        Text(
            "Appuie seulement si tu es $name.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SecretContent(player: Player) {
    val word = player.word
    if (player.role == GameRole.BLANK || word == null) {
        Text(
            "Tu es le Sans mot. Tu n'as pas de mot : écoute les autres et bluffe.",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
    } else {
        Text(
            word,
            style = MaterialTheme.typography.displayMedium,
            textAlign = TextAlign.Center,
        )
    }
}

// ---------------------------------------------------------------- Round

@Composable
private fun RoundScreen(game: GameState, phase: Phase.Round, onVote: () -> Unit, onQuit: () -> Unit) {
    ScreenLayout(
        title = "Tour ${phase.number}",
        bottom = {
            PrimaryButton("Passer au vote", onVote)
        },
    ) {
        Text("Chacun donne un indice à voix haute.", style = MaterialTheme.typography.bodyLarge)
        // Near the top, far from the bottom button area: a quick double tap on
        // "J'ai mémorisé" can never land on it.
        QuietButton("Abandonner la partie", onQuit)
        SectionTitle("Ordre de parole")
        Divider()
        phase.order.forEachIndexed { i, id ->
            val name = game.players.firstOrNull { it.id == id }?.name ?: return@forEachIndexed
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${i + 1}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.widthIn(min = 40.dp),
                )
                Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            }
            Divider()
        }
        VSpace(16.dp)
    }
}

// ---------------------------------------------------------------- Vote

@Composable
private fun VoteScreen(
    game: GameState,
    roundNumber: Int,
    onEliminate: (Int) -> Unit,
    onTie: () -> Unit,
) {
    var selectedId by rememberSaveable(roundNumber) { mutableStateOf<Int?>(null) }
    var confirmEliminate by rememberSaveable(roundNumber) { mutableStateOf(false) }
    var confirmTie by rememberSaveable(roundNumber) { mutableStateOf(false) }
    val active = game.activePlayers
    val selected = active.firstOrNull { it.id == selectedId }

    ScreenLayout(
        title = "Vote",
        bottom = {
            PrimaryButton("Éliminer", onClick = { confirmEliminate = true }, enabled = selected != null)
            SecondaryButton("Égalité : nouveau tour", onClick = { confirmTie = true })
        },
    ) {
        Text("Qui est désigné par le groupe ?", style = MaterialTheme.typography.bodyLarge)
        VSpace(16.dp)
        Divider()
        active.forEach { player ->
            val isSelected = player.id == selectedId
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { selectedId = player.id },
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioButton(selected = isSelected, onClick = null)
                Text(player.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            }
            Divider()
        }
        VSpace(16.dp)
    }

    if (confirmEliminate && selected != null) {
        ConfirmDialog(
            title = "Éliminer ${selected.name} ?",
            confirmLabel = "Éliminer",
            onConfirm = { onEliminate(selected.id) },
            onDismiss = { confirmEliminate = false },
        )
    }
    if (confirmTie) {
        ConfirmDialog(
            title = "Égalité ?",
            text = "Personne n'est éliminé. Nouveau tour d'indices.",
            confirmLabel = "Nouveau tour",
            onConfirm = onTie,
            onDismiss = { confirmTie = false },
        )
    }
}

// ---------------------------------------------------------------- Eliminated

@Composable
private fun EliminatedScreen(player: Player, onContinue: () -> Unit) {
    ScreenLayout(
        title = null,
        bottom = {
            PrimaryButton(
                if (player.role == GameRole.BLANK) "Tentative du Sans mot" else "Continuer",
                onContinue,
            )
        },
    ) {
        VSpace(32.dp)
        Text("${player.name} quitte la partie.", style = MaterialTheme.typography.headlineLarge)
        VSpace(24.dp)
        Text("Rôle : ${player.role.label()}", style = MaterialTheme.typography.headlineSmall)
    }
}

// ---------------------------------------------------------------- Blank guess

@Composable
private fun BlankGuessScreen(game: GameState, playerId: Int, onResult: (Boolean) -> Unit) {
    val player = game.player(playerId)
    var revealed by remember(playerId) { mutableStateOf(false) }
    var confirmReveal by remember(playerId) { mutableStateOf(false) }
    HideOnBackground { revealed = false }

    ScreenLayout(
        title = "Tentative du Sans mot",
        bottom = {
            PrimaryButton("Bonne réponse", onClick = { onResult(true) }, enabled = revealed)
            SecondaryButton("Mauvaise réponse", onClick = { onResult(false) }, enabled = revealed)
        },
    ) {
        Text(
            "${player.name} annonce à voix haute sa proposition pour le mot des Habitants.",
            style = MaterialTheme.typography.bodyLarge,
        )
        VSpace(24.dp)
        if (revealed) {
            Text(
                "Mot des Habitants",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(game.civilianWord, style = MaterialTheme.typography.displayMedium)
            VSpace(16.dp)
            Text("Le groupe valide la réponse.", style = MaterialTheme.typography.bodyLarge)
        } else {
            SecondaryButton("Révéler le mot des Habitants", onClick = { confirmReveal = true })
        }
    }

    if (confirmReveal && !revealed) {
        ConfirmDialog(
            title = "Révéler le mot des Habitants ?",
            text = "${player.name} doit avoir annoncé sa réponse.",
            confirmLabel = "Révéler",
            onConfirm = { revealed = true },
            onDismiss = { confirmReveal = false },
        )
    }
}

// ---------------------------------------------------------------- Finished

@Composable
private fun FinishedScreen(
    game: GameState,
    phase: Phase.Finished,
    onReplay: () -> Unit,
    onHome: () -> Unit,
) {
    ScreenLayout(
        title = null,
        bottom = {
            PrimaryButton("Rejouer avec les mêmes joueurs", onReplay)
            SecondaryButton("Retour à l'accueil", onHome)
        },
    ) {
        VSpace(24.dp)
        Text(phase.winner.label(), style = MaterialTheme.typography.headlineLarge)
        VSpace(24.dp)
        WordLine("Mot des Habitants", game.civilianWord)
        VSpace(8.dp)
        WordLine("Mot des Imposteurs", game.imposterWord)
        SectionTitle("Joueurs")
        Divider()
        game.players.forEach { p ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(p.name, style = MaterialTheme.typography.bodyLarge)
                    if (p.eliminated) {
                        Text(
                            "hors jeu",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    p.role.label(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (p.role == GameRole.CIVILIAN) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.End,
                )
            }
            Divider()
        }
        VSpace(16.dp)
    }
}

@Composable
private fun WordLine(label: String, word: String) {
    Text(
        label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(word, style = MaterialTheme.typography.headlineSmall)
}
