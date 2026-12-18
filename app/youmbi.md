Tu travailles dans mon projet Android « Imposter ».

Ta mission : développer et tester un jeu familial de mots, de bluff et de déduction sociale, adapté au public camerounais. L’application sera installée uniquement sur mon téléphone Android. Pendant les rencontres familiales, nous nous passerons ce téléphone pour découvrir nos mots secrets.

Travaille jusqu’à obtenir une application fonctionnelle et un APK installable. 
Ne t’arrête pas à un plan ou à des maquettes.

1. Organisation du travail

Commence par examiner le projet existant et ses instructions. 
Réutilise sa configuration et conserve son package et son Minimum SDK s’ils sont déjà définis.

Crée deux sous-agents spécialisés :
- Un agent pour la logique du jeu et ses tests.
- Un agent pour les interfaces Jetpack Compose.

Tu restes responsable de l’intégration, du contenu camerounais et de la vérification finale. Un troisième sous-agent QA est autorisé si nécessaire, mais pas davantage.

Définis des responsabilités et des fichiers distincts pour limiter les conflits. Garde une architecture simple, lisible et proportionnée à cette petite application.

2. Contraintes techniques

- Kotlin et Jetpack Compose.
- Application entièrement hors ligne.
- Un seul téléphone partagé entre tous les joueurs.
- Aucun compte utilisateur.
- Aucun backend, API distante, service cloud ou synchronisation.
- Aucune publicité ni télémétrie.
- Aucune permission Internet.
- Paires de mots incluses dans un fichier JSON local.
- Préférences et mots personnalisés enregistrés localement, avec une solution légère.
- Aucune base de données nécessaire.
- Aucun moteur de jeu nécessaire.

Sépare la logique du jeu de l’interface afin de pouvoir la tester. Utilise ViewModel et un état explicite du jeu sans multiplier inutilement les couches, modules ou dépendances.

3. Identité et design

Le nom affiché est « Imposter ».

Crée une identité originale : ne reproduis pas les écrans, illustrations, textes ou ressources graphiques d’Undercover.

Je veux une interface très simple, propre et agréable, conçue pour être utilisée rapidement en famille.

Évite absolument le « design typique IA » :
- Pas de dégradés violets ou bleu néon.
- Pas de glassmorphism.
- Pas de cartes et de badges partout.
- Pas de grandes illustrations décoratives.
- Pas d’emojis à chaque ligne.
- Pas de slogans ou de textes de remplissage.
- Pas d’animations gratuites.

Privilégie :
- Un fond uni clair, une typographie lisible et une seule couleur d’accent sobre.
- Des écrans aérés et des boutons suffisamment grands.
- Des libellés courts en français.
- Un contraste confortable et la prise en charge des grandes tailles de texte.
- Des listes simples quand elles suffisent.

L’identité camerounaise doit surtout venir des mots et du ton. Inutile de recouvrir l’interface de drapeaux ou de couleurs nationales.

4. Configuration d’une partie

Permets de :
- Ajouter, modifier et supprimer les prénoms de 3 à 20 joueurs.
- Choisir le nombre d’Imposteurs.
- Activer ou désactiver un unique joueur « Sans mot ».
- Sélectionner une ou plusieurs catégories.
- Lire les règles avant de commencer.

Rôles :
- Les Habitants reçoivent tous le même mot.
- Les Imposteurs reçoivent un autre mot, proche de celui des Habitants.
- Le joueur Sans mot ne reçoit aucun mot.

Configuration par défaut :
- Un Imposteur.
- Aucun Sans mot.

Impose au démarrage :
- Au moins un Imposteur.
- Une majorité stricte d’Habitants.
- Au maximum un Sans mot.
- Des prénoms non vides et distincts, sans tenir compte de la casse.

Affiche une explication courte si une configuration est impossible.

Les Habitants et les Imposteurs voient uniquement leur mot, sans connaître leur rôle. Seul le joueur Sans mot est informé de sa situation.

5. Distribution secrète sur le téléphone partagé

Pour chaque joueur :
- Affiche « Passe le téléphone à [prénom] ».
- Cache toutes les informations secrètes par défaut.
- Un appui maintenu sur « Voir mon mot » révèle le mot.
- Relâcher le bouton masque immédiatement le mot.
- Un bouton distinct « J’ai mémorisé » passe au joueur suivant, avec le secret déjà masqué.

Empêche de revenir consulter les mots des joueurs précédents.

Si l’application passe en arrière-plan ou si l’écran se verrouille, masque immédiatement le secret. Au retour, impose une nouvelle action volontaire pour le révéler.

Protège les écrans secrets contre les captures et l’aperçu dans les applications récentes lorsque les mécanismes Android le permettent.

Ne mets jamais les mots ni les rôles secrets dans les logs.

6. Déroulement

Après la distribution :
- Choisis aléatoirement un premier joueur.
- Affiche l’ordre de parole des joueurs encore en jeu.
- Chaque joueur donne oralement un indice sur son mot.
- Les discussions se font à voix haute.
- Un bouton « Passer au vote » ouvre la liste des joueurs actifs.

Pour garder l’utilisation simple, les votes se font oralement. Une personne saisit ensuite dans l’application le joueur désigné par le groupe.

Demande confirmation avant toute élimination.

Prévois :
- L’élimination d’un joueur.
- Une égalité, qui entraîne un nouveau tour d’indices sans élimination.
- Un nouveau tour avec les joueurs encore actifs.
- Une demande de confirmation pour abandonner la partie.

Après une élimination, révèle le rôle du joueur, mais ne révèle pas son mot tant que la partie continue.

7. Règles de victoire de cette version

Implémente exactement ces règles et affiche-les dans l’aide :

- Les Habitants gagnent quand tous les Imposteurs et le Sans mot ont été éliminés.
- Les Imposteurs gagnent lorsqu’il reste au moins un Imposteur et que leur nombre est supérieur ou égal au nombre des autres joueurs encore actifs.
- Si le Sans mot est éliminé, il peut tenter de deviner le mot des Habitants avant toute autre vérification de victoire.
- Le Sans mot annonce sa réponse oralement. L’application permet ensuite de révéler le mot des Habitants et de valider collectivement si sa réponse est correcte. Cette révélation nécessite une confirmation.
- Si sa réponse est correcte, il gagne seul immédiatement.
- Sinon, il reste éliminé et on vérifie les autres conditions de victoire.
- Si tous les Imposteurs sont éliminés mais que le Sans mot est encore actif, la partie continue.

Vérifie les conditions après chaque élimination résolue.

À la fin, affiche :
- Le camp gagnant.
- Les deux mots de la partie.
- Les rôles de tous les joueurs.
- « Rejouer avec les mêmes joueurs ».
- « Retour à l’accueil ».

8. Contenu camerounais

Crée au minimum 120 paires originales et réellement jouables, réparties entre :
- Cuisine et boissons sans alcool.
- Vie quotidienne.
- Lieux et déplacements.
- Musique, sport et culture populaire.
- Famille et rencontres.
- Expressions courantes, uniquement lorsque leur sens est fiable.

Exemples de direction :
- Bobolo / Miondo.
- Poulet braisé / Poisson braisé.
- Douala / Yaoundé.
- Taxi / Moto-taxi.
- Makossa / Bikutsi.
- Tontine / Cotisation.

Qualité des paires :
- Les deux mots doivent partager un contexte et permettre des indices communs.
- Évite les synonymes exacts, les variantes orthographiques d’un même mot et les mots trop éloignés.
- Évite les références trop obscures et les termes dont tu n’es pas sûr.
- Ne présente pas une expression comme exclusivement camerounaise sans certitude.
- Contenu familial : pas de contenu sexuel explicite, d’insultes ciblées ou de stéréotypes ethniques.
- Aucun doublon, y compris les paires inversées.
- Fais varier aléatoirement le mot attribué aux Habitants.

Mélange les paires et évite les répétitions avant épuisement des paires disponibles pour la sélection en cours.

Permets également d’ajouter et supprimer des paires personnalisées, enregistrées uniquement sur le téléphone.

9. Robustesse

- Conserve les prénoms, les préférences et les paires personnalisées entre les ouvertures.
- Sauvegarde localement l’état de la partie pour pouvoir la reprendre après une fermeture du processus.
- Une reprise doit toujours afficher un écran neutre avant toute information secrète.
- Évite les doubles validations lors d’appuis rapides.
- Gère correctement le bouton Retour Android.
- Ne bloque pas l’interface pendant les accès au stockage.
- Vérifie l’affichage sur un téléphone, avec des prénoms longs et une grande taille de texte.

10. Tests et livraison

Ajoute des tests utiles sur :
- La validation des configurations.
- L’attribution des rôles et des mots.
- Les éliminations et les égalités.
- Toutes les conditions de victoire.
- La priorité de la tentative du Sans mot.
- L’exclusion des joueurs éliminés de l’ordre de parole.
- La reprise d’une partie.
- La validité du fichier de paires et l’absence de doublons.

Lance les tests et compile l’application.

Si un émulateur ou un téléphone est disponible, vérifie le parcours complet :
configuration → distribution → indices → vote → élimination → victoire → nouvelle partie.

À la livraison :
- Fournis le chemin exact de l’APK généré.
- Explique comment l’installer sur mon téléphone.
- Ajoute un README court avec les commandes de compilation et les règles retenues.
- Indique précisément ce qui a été testé, ce qui ne l’a pas été et les éventuelles limites restantes.
- Ne prétends pas avoir testé sur un appareil si tu as seulement compilé.

Commence par examiner le projet, présente un plan court, puis crée les sous-agents et réalise l’application.