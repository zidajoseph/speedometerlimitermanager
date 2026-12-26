# Limiteur

Compteur de vitesse GPS pour autoradio Android, avec deux limites que l'on active ou coupe d'un appui et des bips en cas de dépassement.

- Package : `xyz.zidajoseph.speedometerlimitermanager`
- Android 8 (API 26) et plus, écran horizontal
- Aucune permission internet

## Fonctions

- Cadran Halo, limites Ville et Route réglables de 20 à 130 km/h, sons différents pour chacune.
- Surveillance en continu par un service de premier plan, même derrière la navigation.
- Bulle déplaçable au-dessus des autres apps, avec les deux boutons.
- Widget : Ville, Route, marche/arrêt.
- Démarrage avec la voiture, si la position est réglée sur « Toujours autoriser ».

Le fonctionnement détaillé est décrit dans [docs/PLAN.md](docs/PLAN.md).

## Développer

Ouvrir le dossier dans Android Studio, ou :

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

L'APK est créé dans `app/build/outputs/apk/debug/`. Les tests dessinent aussi chaque écran dans `app/build/screenshots/`.

Trajet simulé sur un émulateur démarré (la vitesse vient de sa console) :

```bash
scripts/smoke-test.sh app/build/outputs/apk/debug/app-debug.apk
```

## CI

Chaque push lance les tests, lint et les compilations debug et release (`.github/workflows/ci.yml`), puis un trajet simulé sur émulateur, Android 8 et 15 : affichage, alerte, bulle, redémarrage. Les captures sont dans les artefacts `ecrans` et `emulateur-api-*`. L'APK de debug se télécharge depuis la page du run, section « Artifacts ». Il est signé avec une clé différente à chaque run : désinstaller la version précédente avant d'en installer une nouvelle.

## Release

Un tag `v1.2.3` publie un APK signé dans les Releases GitHub (`.github/workflows/release.yml`).

À faire une seule fois :

1. Créer la clé, hors du dépôt, et en garder une sauvegarde. Sans elle, impossible de mettre à jour l'app déjà installée.

   ```bash
   keytool -genkeypair -v -keystore limiteur.jks -alias limiteur -keyalg RSA -keysize 4096 -validity 10000
   ```

2. Ajouter quatre secrets dans GitHub, *Settings > Secrets and variables > Actions* :

   | Secret | Contenu |
   |---|---|
   | `KEYSTORE_BASE64` | le fichier `limiteur.jks` encodé en base64 |
   | `KEYSTORE_PASSWORD` | mot de passe du fichier |
   | `KEY_ALIAS` | `limiteur` |
   | `KEY_PASSWORD` | mot de passe de la clé (identique au précédent par défaut) |

Puis, à chaque version :

```bash
git tag v0.1.0 && git push origin v0.1.0
```

## Licences

La police Outfit est distribuée sous licence SIL Open Font License : [licenses/Outfit-OFL.txt](licenses/Outfit-OFL.txt).
