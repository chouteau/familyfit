# Identité visuelle HeavyFit

![Pélican HeavyFit](../src/Web/wwwroot/assets/heavyfit.svg)

Le [tracé SVG](../src/Web/wwwroot/assets/heavyfit.svg) reprend le pélican créé avec ImageGen intégré. Le dessin vectoriel utilise deux aplats, orange `#FF832E` et noir anthracite `#101215`, comme le lecteur Android.

- Le Web utilise le SVG pour le logo et l’icône du navigateur.
- Android réutilise le tracé de `ic_pelican.xml` pour l’accueil, le coach, les notifications et l’icône adaptative. Une marge de 19 % protège le motif lors du recadrage par le lanceur.
- Sur iPhone, le catalogue `Assets.xcassets` contient l’icône opaque de 1 024 px et la version aux coins arrondis pour les écrans de l’application.
- La montre utilise une version circulaire de 40 px sur fond noir dans `garmin/resources/icon.svg`.

## Consigne de création

> Logo de HeavyFit, application sportive. Un seul emblème carré sans texte. Dessiner une tête et un cou de pélican de profil vers la droite en aplat orange vif #FF832E sur fond uni noir anthracite #101215, exactement deux couleurs. Long bec incliné, large poche arrondie très reconnaissable, œil décidé, cou puissant en courbe et petite crête effilée vers l’arrière. Silhouette compacte et dynamique, découpes en négatif franches, très peu de formes, lisible à 32 px. Centré dans un disque invisible de 80 % du carré. Aucun cercle visible, aucune bordure, ni dégradé, ni ombre, ni maquette.

## Autres ressources

- Les images et vidéos d’exercices proviennent des ressources Android existantes. Le catalogue commun conserve leurs identifiants et noms de fichiers.
- Police Nunito Sans variable, version servie par Google Fonts, auto-hébergée en WOFF2. Licence SIL Open Font License jointe avec la police. Aucun appel Google Fonts n’est nécessaire au chargement de l’application.
