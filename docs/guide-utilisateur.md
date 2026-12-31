# Chess Compagnon : guide utilisateur

Version décrite : 0.9.0 (décembre 2026). Chess Compagnon s'appuie sur ton compte lichess.org pour suivre tes parties.

## Installer
1. Sur ton appareil Android (8.0 ou plus récent), ouvre la page [Releases](https://github.com/XavierRo/hello-claude-world/releases/latest).
2. Télécharge `app-debug.apk`.
3. Ouvre le fichier. Android demande d'autoriser l'installation depuis ton navigateur, car l'application ne vient pas d'un store.

**Mettre à jour** : installe la nouvelle version par-dessus l'ancienne. Si tu as une version 0.4, désinstalle-la une dernière fois, puis reconnecte-toi.

## Se connecter
1. Touche **Se connecter avec Lichess**.
2. La page de lichess.org s'ouvre : connecte-toi et donne ton accord.
3. Tu reviens dans l'application.

Ton mot de passe est saisi sur lichess.org uniquement. L'application reçoit un jeton, conservé sur ton appareil.

## L'écran d'accueil
| Bloc | Ce qu'il montre | Si tu le touches |
|---|---|---|
| Profil | émoji, pseudo, temps passé à jouer, classements Blitz et Rapide | rien |
| Parties | total, victoires, nulles, défaites | ouvre Parties |
| Cette semaine | précision moyenne et classement Blitz sur 7 jours | ouvre Progression |

**Actualiser** relit les données sur Lichess.

- Un « ? » après un classement signifie qu'il est provisoire.
- La précision ne compte que les parties **déjà analysées sur Lichess**. Si rien ne s'affiche, ouvre une partie sur lichess.org et demande une analyse par ordinateur, puis actualise.

## L'écran Parties
- En haut : le nombre de parties, les victoires, nulles et défaites. Ces chiffres suivent les filtres.
- **Filtres** : période, cadence, résultat, couleur et analyse. Ils restent visibles en haut. **Effacer** les remet à zéro.
- Fais défiler la liste, les parties les plus récentes d'abord. **Haut de la liste** ramène au début.
- Chaque partie montre la cadence, la couleur, l'adversaire, l'ouverture et, si elle est analysée, une jauge de précision.
- Les boutons **œil et cavalier** (voir) et **machine** (analyser) ouvrent la partie dans le navigateur. La vue d'analyse dans l'application viendra plus tard.

Au premier passage, l'application copie toutes tes parties sur l'appareil, ce qui peut prendre un moment. Ensuite elle affiche cette copie sans relire Lichess. En bas, la date de la dernière recherche et **Actualiser**, qui lit les nouvelles parties et les analyses. La déconnexion efface cette copie.

## L'écran Progression
Il ne compte que les parties **analysées sur Lichess**.

- **Filtres** : période (12 mois au départ), cadence, ouverture et couleur.
- **Précision moyenne** : la valeur, son écart avec la période précédente et la courbe.
- **Par phase de jeu** : ouverture, milieu de jeu et finale, avec la phase à travailler.
- **Par ouverture** : précision des cinq ouvertures les plus jouées.
- **Fautes par partie** : gaffes, erreurs et imprécisions.

Sous 5 parties, aucune moyenne n'est affichée.

## Soutenir Lichess
La tuile de l'accueil et de Menu ouvre la page de mécénat de lichess.org dans ton navigateur.

## La barre du bas
- **Accueil** : disponible.
- **Parties** : disponible.
- **Progression** : disponible.
- **Tournoi** : bientôt disponible.
- **Menu** : nouveautés de chaque version, CGU, aide sur tes données, soutien à Lichess, se déconnecter, numéro de version, licence, fermer l'application.

## En cas de souci
| Problème | À essayer |
|---|---|
| « Impossible de lire Lichess » | vérifie ta connexion Internet, puis **Réessayer** |
| La connexion n'aboutit pas | recommence depuis **Se connecter avec Lichess** |
| La mise à jour depuis une version 0.4 échoue | désinstalle l'ancienne version d'abord |

## Licence
CC BY-NC 4.0 : « Chess Compagnon, par XavierRo et Claude (Anthropic) ».
