# Créer une application mobile avec Claude, depuis son téléphone

Un guide pour débutants. L'exemple suivi est Chess Compagnon, une application Android pour suivre ses parties d'échecs sur [Lichess](https://fr.wikipedia.org/wiki/Lichess).

## Qui fait quoi
- **Toi** : tu dis ce que tu veux, tu choisis, tu valides, tu testes.
- **Claude** : il pose des questions, propose, écrit le code et explique.
- **[GitHub](https://fr.wikipedia.org/wiki/GitHub_%28entreprise%29)** : il garde le code et fabrique l'application.

![La méthode de travail](schemas/travail-smartphone.svg)

## Les mots à connaître
| Mot | En clair |
|---|---|
| Application [Android](https://fr.wikipedia.org/wiki/Android_(syst%C3%A8me_d%27exploitation)) | un programme installé sur un téléphone ou une tablette Android |
| [APK](https://fr.wikipedia.org/wiki/APK_%28format_de_fichier%29) | le fichier d'installation de l'application |
| [Kotlin](https://fr.wikipedia.org/wiki/Kotlin_%28langage%29), Jetpack Compose | le langage, et la boîte à outils qui dessine les écrans |
| [Maquette](https://fr.wikipedia.org/wiki/Wireframe_%28design%29) | un dessin des écrans (cliquable ou non), avant de programmer |
| [Dépôt](https://fr.wikipedia.org/wiki/Gestion_de_versions) (repository) | le dossier du projet sur GitHub, avec tout son historique |
| [Commit](https://fr.wikipedia.org/wiki/Gestion_de_versions) | un ensemble de modifications des fichiers (code, documentation, ressources), rassemblées dans un enregistrement daté avec un message |
| Push | l'envoi des commits vers GitHub |
| [Branche](https://fr.wikipedia.org/wiki/Branche_%28gestion_de_configuration%29) | une copie de travail, pour essayer sans toucher à la version principale (`main`) |
| Pull request | la proposition de reporter une branche dans `main` |
| GitHub Actions | un robot qui exécute des tâches, ici fabriquer l'APK |
| [Release](https://fr.wikipedia.org/wiki/Version_d%27un_logiciel) | une version publiée, avec son fichier à télécharger |
| [Signature](https://fr.wikipedia.org/wiki/Signature_de_code) | le cachet numérique de l'APK ; il doit rester le même pour mettre à jour sans désinstaller |
| [Serveur](https://fr.wikipedia.org/wiki/Serveur_informatique) | un ordinateur ou un programme, toujours à l'écoute, qui répond aux demandes d'autres appareils (les « clients ») ; ici, ceux de Lichess répondent à l'application |
| [API](https://fr.wikipedia.org/wiki/Interface_de_programmation) | le guichet par lequel un programme demande des données à un autre |
| Jeton (token) | un laissez-passer donné à l'application, à la place de ton mot de passe |
| OAuth avec PKCE | la façon sécurisée d'obtenir ce laissez-passer |

## Ce qu'il te faut
1. Un smartphone avec l'application Claude.
2. Un compte GitHub, relié à Claude.
3. Un **Projet** dans Claude, pour garder les spécifications et les décisions d'une conversation à l'autre.

## La méthode
1. **Raconte ton idée** simplement : pour qui, pour faire quoi, sur quel appareil.
2. **Écris les spécifications** avec Claude : les fonctions, les couleurs, ce qui attendra plus tard.
3. **Vérifie les données** : avant de promettre un écran, demande à Claude si la source les fournit vraiment.
4. **Valide une maquette**, un écran à la fois.
5. **Fais programmer** cet écran seulement.
6. **Installe et teste.** Envoie une capture d'écran de ce qui ne va pas.
7. **Recommence.**

## Exemple : ce que fait Chess Compagnon
![Les échanges avec Lichess](schemas/application-lichess.svg)

L'application n'a pas de serveur à elle : elle interroge directement lichess.org.

## Des demandes qui marchent
- « Voici une capture de l'application que j'aime bien. Qu'est-ce qu'on peut reprendre ? »
- « Propose une maquette de l'écran d'accueil, en mode clair, avec nos couleurs. »
- « Avant de coder, vérifie que l'API donne la précision des parties. »
- « Explique-moi ce que tu viens de faire comme à un débutant. »

## Les précautions
- Ne colle jamais un mot de passe ou un jeton dans la conversation.
- Un dépôt public est lisible par tout le monde : n'y mets ni clé ni donnée personnelle.
- Relis avant d'accepter une publication : c'est toi qui décides.
- Choisis une licence tôt (ici CC BY-NC 4.0).
