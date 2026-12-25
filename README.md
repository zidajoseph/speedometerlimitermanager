# Limiteur

Compteur de vitesse GPS pour autoradio Android, avec deux limites que l'on active ou coupe d'un appui et des bips en cas de dépassement.

- Package : `xyz.zidajoseph.speedometerlimitermanager`
- Android 8 (API 26) et plus, écran horizontal
- Aucune permission internet

## Développer

Ouvrir le dossier dans Android Studio, ou :

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

L'APK est créé dans `app/build/outputs/apk/debug/`.

## CI

Chaque push lance les tests, lint et les compilations debug et release (`.github/workflows/ci.yml`). L'APK de debug se télécharge depuis la page du run, section « Artifacts ». Il est signé avec une clé différente à chaque run : désinstaller la version précédente avant d'en installer une nouvelle.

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
