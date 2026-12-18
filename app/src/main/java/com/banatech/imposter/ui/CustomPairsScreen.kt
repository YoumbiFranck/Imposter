package com.banatech.imposter.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.banatech.imposter.GameViewModel
import com.banatech.imposter.game.WordPair

@Composable
fun CustomPairsScreen(
    pairs: List<WordPair>,
    vm: GameViewModel,
    onBack: () -> Unit,
) {
    var first by rememberSaveable { mutableStateOf("") }
    var second by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var toDeleteKey by rememberSaveable { mutableStateOf<String?>(null) }
    val secondFocus = remember { FocusRequester() }

    fun submit() {
        val result = vm.addCustomPair(first.trim(), second.trim())
        error = result
        if (result == null) {
            first = ""
            second = ""
        }
    }

    ScreenLayout(title = "Mes paires", onBack = onBack) {
        Text(
            "Enregistrées uniquement sur ce téléphone.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        VSpace(16.dp)
        OutlinedTextField(
            value = first,
            onValueChange = { first = it; error = null },
            label = { Text("Mot 1") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(onNext = { secondFocus.requestFocus() }),
            modifier = Modifier.fillMaxWidth(),
        )
        VSpace(8.dp)
        OutlinedTextField(
            value = second,
            onValueChange = { second = it; error = null },
            label = { Text("Mot 2") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.fillMaxWidth().focusRequester(secondFocus),
        )
        error?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        VSpace(12.dp)
        PrimaryButton(
            "Ajouter",
            onClick = { submit() },
            enabled = first.isNotBlank() && second.isNotBlank(),
        )

        SectionTitle(if (pairs.size <= 1) "${pairs.size} paire" else "${pairs.size} paires")
        if (pairs.isEmpty()) {
            Text(
                "Aucune paire pour l'instant.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Divider()
            pairs.forEach { pair ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${pair.a} / ${pair.b}",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { toDeleteKey = pair.key }) {
                        Text("Supprimer", color = MaterialTheme.colorScheme.error)
                    }
                }
                Divider()
            }
        }
        VSpace(16.dp)
    }

    val toDelete = toDeleteKey?.let { key -> pairs.firstOrNull { it.key == key } }
    if (toDelete != null) {
        ConfirmDialog(
            title = "Supprimer cette paire ?",
            text = "${toDelete.a} / ${toDelete.b}",
            confirmLabel = "Supprimer",
            onConfirm = { vm.removeCustomPair(toDelete) },
            onDismiss = { toDeleteKey = null },
        )
    }
}
