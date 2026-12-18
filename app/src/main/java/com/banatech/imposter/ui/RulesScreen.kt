package com.banatech.imposter.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val rulesSections: List<Pair<String, List<String>>> = listOf(
    "Les rôles" to listOf(
        "Les Habitants reçoivent tous le même mot.",
        "Les Imposteurs reçoivent un mot proche, différent.",
        "Le Sans mot ne reçoit aucun mot.",
        "Seul le Sans mot sait qu'il n'a pas de mot ; les autres ne connaissent pas leur rôle.",
    ),
    "Déroulement" to listOf(
        "Chacun donne à voix haute un indice sur son mot, dans l'ordre affiché.",
        "On discute, puis le groupe vote à voix haute et une personne saisit le joueur désigné.",
        "En cas d'égalité, nouveau tour d'indices sans élimination.",
        "Le rôle du joueur éliminé est révélé, pas son mot.",
    ),
    "Victoire" to listOf(
        "Les Habitants gagnent quand tous les Imposteurs et le Sans mot ont été éliminés.",
        "Les Imposteurs gagnent lorsqu'il reste au moins un Imposteur et que leur nombre est supérieur ou égal au nombre des autres joueurs encore en jeu.",
        "Si le Sans mot est éliminé, il peut tenter de deviner le mot des Habitants, avant toute autre vérification. Il annonce sa réponse à voix haute, puis on révèle le mot des Habitants et le groupe valide.",
        "Si sa réponse est correcte, il gagne seul immédiatement. Sinon, il reste éliminé et on vérifie les autres conditions.",
        "Si tous les Imposteurs sont éliminés mais que le Sans mot est encore en jeu, la partie continue.",
        "Si le Sans mot est le dernier joueur en jeu, il gagne.",
    ),
)

@Composable
fun RulesScreen(onBack: () -> Unit) {
    ScreenLayout(title = "Règles", onBack = onBack) {
        rulesSections.forEachIndexed { i, (title, paragraphs) ->
            SectionTitle(title, if (i == 0) Modifier.padding(top = 8.dp) else Modifier)
            paragraphs.forEach { p ->
                Text(
                    p,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        }
        VSpace(16.dp)
    }
}
