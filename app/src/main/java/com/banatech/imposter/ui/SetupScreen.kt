package com.banatech.imposter.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.banatech.imposter.GameViewModel
import com.banatech.imposter.UiState
import com.banatech.imposter.game.MAX_PLAYERS
import com.banatech.imposter.game.MIN_PLAYERS

@Composable
fun SetupScreen(
    state: UiState,
    vm: GameViewModel,
    onBack: () -> Unit,
    onRules: () -> Unit,
) {
    val setup = state.setup
    val names = setup.names
    var newName by rememberSaveable { mutableStateOf("") }
    var renameIndex by rememberSaveable { mutableStateOf(-1) }
    val canAdd = names.size < MAX_PLAYERS
    // With a large font scale, put the row actions under the name so long names stay readable.
    val stacked = LocalDensity.current.fontScale > 1.3f

    fun submitName() {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty() && canAdd) {
            vm.addPlayer(trimmed)
            newName = ""
        }
    }

    ScreenLayout(
        title = "Nouvelle partie",
        onBack = onBack,
        bottom = {
            state.setupError?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            PrimaryButton(
                "Commencer",
                onClick = { vm.startGame() },
                enabled = state.setupError == null,
            )
        },
    ) {
        // Players
        SectionTitle("Joueurs", Modifier.padding(top = 8.dp))
        Text(
            "${names.size} joueur${if (names.size > 1) "s" else ""} ($MIN_PLAYERS à $MAX_PLAYERS)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        VSpace(12.dp)
        OutlinedTextField(
            value = newName,
            onValueChange = { newName = it },
            label = { Text("Prénom") },
            enabled = canAdd,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { submitName() }),
            modifier = Modifier.fillMaxWidth(),
        )
        VSpace(8.dp)
        SecondaryButton(
            "Ajouter",
            onClick = { submitName() },
            enabled = canAdd && newName.isNotBlank(),
        )
        if (!canAdd) {
            VSpace(4.dp)
            Text(
                "Maximum $MAX_PLAYERS joueurs.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        VSpace(12.dp)
        if (names.isNotEmpty()) Divider()
        names.forEachIndexed { index, name ->
            PlayerRow(
                position = index + 1,
                name = name,
                stacked = stacked,
                onRename = { renameIndex = index },
                onRemove = { vm.removePlayer(index) },
            )
            Divider()
        }

        // Imposters
        SectionTitle("Imposteurs")
        ImposterStepper(
            count = setup.imposterCount,
            max = state.maxImposters,
            onChange = { vm.setImposterCount(it) },
        )

        // Blank player
        VSpace(8.dp)
        Divider()
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .toggleable(
                    value = setup.blankEnabled,
                    role = Role.Switch,
                    onValueChange = { vm.setBlankEnabled(it) },
                )
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text("Joueur Sans mot", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Un joueur ne reçoit aucun mot.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = setup.blankEnabled, onCheckedChange = null)
        }
        Divider()

        // Categories
        SectionTitle("Catégories")
        if (state.categories.isNotEmpty()) Divider()
        state.categories.forEach { info ->
            val checked = info.category in setup.categories
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(
                        value = checked,
                        role = Role.Checkbox,
                        onValueChange = { vm.toggleCategory(info.category) },
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = checked, onCheckedChange = null)
                Text(
                    info.category.label,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f).padding(start = 16.dp),
                )
                Text(
                    "${info.pairCount}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .semantics { contentDescription = if (info.pairCount > 1) "${info.pairCount} paires" else "${info.pairCount} paire" },
                )
            }
            Divider()
        }

        VSpace(16.dp)
        QuietButton("Lire les règles", onRules)
        VSpace(8.dp)
    }

    if (renameIndex in names.indices) {
        RenameDialog(
            initial = names[renameIndex],
            onConfirm = { newValue ->
                val index = renameIndex
                renameIndex = -1
                vm.renamePlayer(index, newValue)
            },
            onDismiss = { renameIndex = -1 },
        )
    }
}

@Composable
private fun ImposterStepper(count: Int, max: Int, onChange: (Int) -> Unit) {
    val upper = max.coerceAtLeast(1)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedButton(
            onClick = { onChange((count - 1).coerceIn(1, upper)) },
            enabled = count > 1,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .heightIn(min = MinButtonHeight)
                .widthIn(min = 64.dp)
                .semantics { contentDescription = "Un imposteur de moins" },
        ) { Text("−", style = MaterialTheme.typography.headlineSmall) }
        Text(
            "$count",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 48.dp),
        )
        OutlinedButton(
            onClick = { onChange((count + 1).coerceIn(1, upper)) },
            enabled = count < upper,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .heightIn(min = MinButtonHeight)
                .widthIn(min = 64.dp)
                .semantics { contentDescription = "Un imposteur de plus" },
        ) { Text("+", style = MaterialTheme.typography.headlineSmall) }
    }
    Text(
        "Maximum $upper pour ce nombre de joueurs.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun RenameDialog(initial: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var value by rememberSaveable(initial) { mutableStateOf(initial) }
    val valid = value.isNotBlank()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Modifier le prénom") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { if (valid) onConfirm(value.trim()) }),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value.trim()) }, enabled = valid) { Text("Enregistrer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}

@Composable
private fun PlayerRow(
    position: Int,
    name: String,
    stacked: Boolean,
    onRename: () -> Unit,
    onRemove: () -> Unit,
) {
    val rowModifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
        .clickable(onClickLabel = "Modifier", onClick = onRename)
        .padding(vertical = 4.dp)
    val actions: @Composable () -> Unit = {
        TextButton(onClick = onRename) { Text("Modifier") }
        TextButton(onClick = onRemove) {
            Text("Supprimer", color = MaterialTheme.colorScheme.error)
        }
    }
    if (stacked) {
        Column(rowModifier) {
            Text("$position. $name", style = MaterialTheme.typography.bodyLarge)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { actions() }
        }
    } else {
        Row(rowModifier, verticalAlignment = Alignment.CenterVertically) {
            Text(
                "$position. $name",
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            actions()
        }
    }
}
