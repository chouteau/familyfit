# FamilyFit : bilan de séance et réglages audio

**Objectif :** corriger les alignements du bilan et rendre les réglages existants de voix et de musique accessibles depuis l'accueil familial.

**Architecture :** conserver Jetpack Compose, Navigation 3 et SettingsRepository. Le bilan utilise un contenu défilant et une action séparée. Les réglages utilisent les composants Material 3 et les services audio existants. Aucun nouveau fournisseur, abonnement ou appel automatique à une API.

**Périmètre :** conserver la mascotte, les couleurs, les moteurs Google/OpenAI, leurs voix existantes, la musique techno et ses cadences. Ne pas changer les contrats familiaux, la persistance des résultats ou les requêtes serveur.

## Modifications

- [x] `WorkoutSuccessScreen.kt` : titre centré, cartes de même hauteur, contenu défilant, bouton séparé par au moins 20 dp.
- [x] `SettingsScreen.kt` : navigation Voix / Musique / Rappels, sélection accessible, clés masquées, explication du repli Android, aperçu musical arrêté à la sortie ou en arrière-plan.
- [x] `FamilyHubScreen.kt` et `Navigation.kt` : accès direct « Voix et musique » indépendant du coach local.
- [x] Tests Compose : bilan complet/partiel, hauteurs des cartes, bouton accessible avec grande police, accès aux réglages et persistance des choix.
- [x] Compiler APK et tests, exécuter les tests et vérifier les captures sur émulateur si disponible.

## Points de contrôle

Petits écrans et texte agrandi : aucun contrôle inaccessible. Retour système : remonter normalement. Audio : aucun aperçu après la sortie. Clé absente : annoncer le repli Android, sans promettre la voix distante. Réglages : les choix restent disponibles après réouverture.

## Vérification effectuée

Compilation APK debug et APK de test réussie. Quatre tests unitaires réussis. Sept tests instrumentés réussis sur `medium_phone`, Android 16/API 36, dont cinq nouveaux tests de bilan, navigation et réglages. Captures natives de bilan complet/partiel, bilan 320 × 568 dp avec police 1,3 après défilement, voix, musique et accueil : `.impeccable/review/ui-review/`. Les captures sont locales et ignorées par Git. Aucun appel réel aux fournisseurs vocaux avec une clé API effectué ; qualité sonore distante et téléphone Samsung physique non vérifiés.
