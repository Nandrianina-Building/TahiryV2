# Tahiry

## Compilation
GitHub > Actions > Build APK, puis télécharger l'artefact `tahiry-apk`.

## Maintenance
- Questions : `app/src/main/assets/` (`categories.json` liste les fichiers).
- Données : `Data.kt` (questions, accès aux données), `Store.kt` (Room, DataStore). Police : Poppins (licence OFL dans `assets`).
- Règles de jeu : `Game.kt`. Écrans : `MainActivity.kt`, `Screens.kt`.
- Illustrations : `res/drawable/art_*.xml`.
- Après modification, augmenter `versionCode` dans `app/build.gradle.kts`.
