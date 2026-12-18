# Imposter

Jeu familial de mots, de bluff et de déduction, joué en se passant **un seul téléphone**.
Entièrement hors ligne : pas de compte, pas d'Internet (aucune permission demandée), pas de publicité ni de télémétrie.

## Compiler

```bash
./gradlew :app:testDebugUnitTest     # tests unitaires (logique, sauvegarde, fichier de paires)
./gradlew :app:assembleRelease       # APK optimisé → app/build/outputs/apk/release/app-release.apk
./gradlew :app:assembleDebug         # APK debug   → app/build/outputs/apk/debug/app-debug.apk
```

L'APK release est signé avec la clé de debug locale : il est fait pour une installation
personnelle, pas pour le Play Store.

## Installer sur le téléphone

- **Avec un câble** : activer *Options pour les développeurs → Débogage USB*, brancher le téléphone, puis
  `~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/release/app-release.apk`.
- **Sans câble** : copier `app-release.apk` sur le téléphone (Drive, câble, etc.), l'ouvrir avec
  l'app Fichiers, puis autoriser « Installer des applis inconnues » pour cette app.

Android 10 (API 29) minimum.

## Règles retenues

**Rôles**
- Les **Habitants** reçoivent tous le même mot.
- Les **Imposteurs** reçoivent un mot proche, mais différent.
- Le **Sans mot** (optionnel, un seul au maximum) ne reçoit aucun mot. C'est le seul joueur qui connaît son rôle.

**Démarrage**
- Il faut 3 à 20 joueurs, avec des prénoms non vides et distincts (la casse est ignorée).
- Il faut au moins 1 Imposteur et une majorité stricte d'Habitants.
- Par défaut : 1 Imposteur, pas de Sans mot.

**Distribution**
- Un écran neutre affiche « Passe le téléphone à [prénom] ». Le joueur appuie sur « Je suis [prénom] ».
  Cet écran revient aussi si l'app passe en arrière-plan.
- Le mot n'est visible que pendant l'appui maintenu sur « Voir mon mot ».
- « J'ai mémorisé » passe au joueur suivant. On ne peut pas revenir en arrière.

**Tour**
- Le premier joueur est tiré au hasard, puis l'ordre suit les places de la configuration.
- Chacun donne un indice à voix haute. Le vote se fait à voix haute, puis une personne saisit le joueur désigné.
- Toute élimination demande une confirmation.
- En cas d'égalité, on refait un tour d'indices sans élimination.
- Le rôle du joueur éliminé est révélé, mais pas son mot.

**Victoire** (vérifiée après chaque élimination)
1. Les Habitants gagnent quand tous les Imposteurs et le Sans mot ont été éliminés.
2. Les Imposteurs gagnent lorsqu'il reste au moins un Imposteur et que leur nombre est supérieur ou égal au nombre des autres joueurs encore en jeu. Le Sans mot compte parmi ces « autres ».
3. Si le Sans mot est éliminé, il tente d'abord de deviner le mot des Habitants, avant toute autre vérification :
   - il annonce sa réponse à voix haute ;
   - on révèle le mot des Habitants, avec confirmation ;
   - le groupe valide. Si sa réponse est correcte, il gagne seul. Sinon, on vérifie les autres conditions.
4. Si tous les Imposteurs sont éliminés mais que le Sans mot est encore en jeu, la partie continue.
5. Ajout pour éviter un blocage : si le Sans mot est le dernier joueur en jeu, il gagne.

## Organisation du code

| Dossier | Rôle |
|---|---|
| `game/` | Logique pure, testable : modèles, validation, moteur, tirage des paires, sérialisation |
| `data/Storage.kt` | SharedPreferences + JSON, accès hors du thread principal |
| `GameViewModel.kt` | État unique de l'app (`UiState`), actions protégées contre les doubles appuis |
| `ui/` | Écrans Jetpack Compose |
| `assets/pairs.json` | 142 paires dans 6 catégories |

## Contenu

Les paires sont dans `app/src/main/assets/pairs.json`, au format `{"a": …, "b": …, "category": …}`.
Le test `PairsFileTest` vérifie le format, l'absence de doublons (paires inversées comprises),
qu'il y a au moins 120 paires et au moins 10 par catégorie.

Le mot des Habitants est tiré au hasard dans la paire. Une paire ne revient qu'une fois toutes les paires des catégories choisies épuisées.

Les paires personnalisées (« Mes paires ») restent uniquement sur le téléphone.
