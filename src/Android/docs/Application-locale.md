# FamilyFit sur Android

L’application fonctionne de manière autonome. Les séances Basic-Fit, les illustrations et les vidéos du coach sont fournies avec l’application. La reconnaissance vocale nécessite un modèle installé sur l’appareil et une version compatible d’Android. La synthèse vocale utilise une voix française locale. Les boutons restent utilisables sans microphone.

## Stockage

Room gère la base SQLite privée `familyfit.db`. La version 2 du schéma ajoute la progression Basic-Fit et l’historique des séances. La version 3 ajoute le temps écoulé à la progression. La version 4 enregistre la fin de récupération avec la position du prochain appareil pour pouvoir reprendre après fermeture. La version 5 mémorise le départ du chrono actif pour reprendre le décompte après un pliage ou un redémarrage de l’application. Les photos privées de la salle se trouvent sur le téléphone dans `files/gym`. L’APK contient uniquement des illustrations de remplacement pour ces appareils. Les tables de la version 1 sont conservées pour éviter toute perte de données. Le premier accès à Basic-Fit importe les préférences des versions 2.1 et 2.2 si la progression n’existe pas encore dans la base.

Les réglages audio, les rappels et les points restent dans les préférences privées d’Android. Les sauvegardes automatiques sont désactivées. Pour conserver tes données lors d’une mise à jour, installe la nouvelle version sans désinstaller l’ancienne. Effacer les données de l’application ou la désinstaller supprime le suivi local.

## Vérification

Depuis le dossier Android, exécuter `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest`. Utiliser un émulateur isolé pour les tests instrumentés. Vérifier les autorisations de l’APK avec `aapt dump permissions app/build/outputs/apk/debug/app-debug.apk`.
