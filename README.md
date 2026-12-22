# Chess Compagnon

Application Android (Kotlin + Jetpack Compose) pour tablette : analyser ses parties lichess.org et, plus tard, gérer des tournois.

## Installer l'application

1. Ouvrir sur la tablette la page [Releases](https://github.com/XavierRo/hello-claude-world/releases/latest).
2. Télécharger `app-debug.apk`.
3. Ouvrir le fichier et autoriser l'installation depuis le navigateur si Android le demande.

Pour installer une nouvelle version, désinstaller d'abord l'ancienne : la clé de signature de test change à chaque build.

## Automatisation

Chaque modification de `main` construit l'APK et le publie dans une release (`.github/workflows/build.yml`).

## Licence

[CC BY-NC 4.0](LICENSE) : réutilisation et modification permises, sans but lucratif, en citant :

> Chess Compagnon, par XavierRo et Claude (Anthropic)
