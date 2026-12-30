# Chess Compagnon

Application Android (Kotlin + Jetpack Compose) pour tablette : analyser ses parties lichess.org et, plus tard, gérer des tournois.

## Installer l'application

1. Ouvrir sur la tablette la page [Releases](https://github.com/XavierRo/hello-claude-world/releases/latest).
2. Télécharger `app-debug.apk`.
3. Ouvrir le fichier et autoriser l'installation depuis le navigateur si Android le demande.

À partir de la version 0.5.0, l'APK est signé avec une clé fixe : les mises à jour s'installent par-dessus. Pour passer d'une version 0.4 à la 0.5.0, désinstaller une dernière fois l'ancienne.

## Automatisation

Chaque modification du code sur `main` construit l'APK, pour vérifier qu'il compile. Une release n'est publiée que sur demande : onglet Actions, « Construire l'APK », « Run workflow » (`.github/workflows/build.yml`).

Le numéro de version (`version` dans `app/build.gradle.kts`) se change à la main avant une release. Deux releases ne peuvent pas porter le même numéro. Chaque release demande aussi une section à son numéro dans [CHANGELOG.md](CHANGELOG.md), qui sert de notes de version.

## Licence

[CC BY-NC 4.0](LICENSE) : réutilisation et modification permises, sans but lucratif, en citant :

> Chess Compagnon, par XavierRo et Claude (Anthropic)

## Documentation

- [Guide utilisateur](docs/guide-utilisateur.md)
- [Créer une application mobile avec Claude (guide pour débutants)](docs/guide-pour-les-nuls.md)
