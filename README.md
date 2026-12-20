# <img src="src/Web/wwwroot/assets/heavyfit.svg" width="56" alt="" align="absmiddle"> HeavyFit

HeavyFit te guide pendant tes séances à la maison et en salle. Sur Android, tu peux t’entraîner hors connexion, sans compte. Si tu actives la synchronisation, **le site HeavyFit conserve en ligne l’historique de tes nouvelles séances**.

Avec [**HeavyFit Reps**](#heavyfit-reps-sur-ta-montre-garmin), l’application pour montre Garmin, tu peux aussi piloter tes exercices et suivre tes répétitions au poignet.

## Télécharger HeavyFit

| Appareil | Dernière version | Installation |
| --- | --- | --- |
| Android 8 ou plus récent | [**Télécharger HeavyFit (.apk)**](https://github.com/chouteau/heavyfit/releases/latest/download/HeavyFit-Android.apk) | Ouvre le fichier sur ton téléphone. Pour conserver ton historique, choisis **Mettre à jour** sans désinstaller l’application. |
| Garmin fēnix 6, 6S et 6X compatibles | [**Télécharger HeavyFit Reps (.prg)**](https://github.com/chouteau/heavyfit/releases/latest/download/FFREPS.PRG) | Branche ta montre en USB, copie `FFREPS.PRG` dans `GARMIN/Apps`, puis débranche-la. |

[Notes de version et empreintes SHA-256](https://github.com/chouteau/heavyfit/releases/latest) · [Associer ta montre à Android](src/Android/docs/Application-locale.md#montre-garmin)

## Ton historique dans le calendrier en ligne

Choisis un membre de la famille et une date dans le **Calendrier**. Les jours marqués d’un point orange contiennent au moins une séance. Tu peux consulter l’heure de début, la durée et les exercices réalisés, avec les séries, les répétitions ou le temps d’effort enregistrés. Les séances partielles apparaissent aussi.

![Calendrier HeavyFit en mode démonstration montrant deux séances le même jour et le détail des exercices réalisés](docs/calendrier-heavyfit.png)

### Associer ton téléphone

1. Sur le site, demande à l’administrateur d’ouvrir **Membres** et de choisir **Inviter son mobile** sur ton profil. Le QR code est valable dix minutes et ne sert qu’une fois.
2. Sur Android, valide ton **nom ou pseudo** sur l’accueil, puis ouvre **Synchronisation → Scanner le QR code**. Cadre l’invitation pour récupérer automatiquement l’adresse du site et le code.
3. Vérifie le site et le profil, puis appuie sur **Associer et synchroniser**. Une fois ta prochaine séance terminée, tu la retrouveras dans le calendrier dès que le téléphone l’aura transmise.

Sur iPhone, ouvre **Connexion → Scanner mon invitation**, vérifie le profil et choisis **Confirmer et activer mon iPhone**.

Si tu termines une séance sans réseau, le téléphone la garde en attente et réessaie dès que la connexion revient. Sur Android, les séances antérieures à l’association et les mesures cardio restent sur le téléphone. Tu peux suspendre les envois dans **Synchronisation → Envoi automatique**.

[Configurer Android et Garmin](src/Android/docs/Application-locale.md) · [Configurer l’iPhone](src/iOS/README.md) · [Héberger son propre site HeavyFit](deploy/README.md)

## HeavyFit Reps sur ta montre Garmin

Choisis ta séance sur Android, puis ouvre **HeavyFit Reps** sur ta Garmin fēnix 6 compatible. La montre affiche le nom de l’exercice, ta fréquence cardiaque et le temps de récupération entre les séries.

- Appuie sur **START** pour lancer l’exercice, le mettre en pause ou le reprendre.
- La montre transmet les mouvements de ton poignet au téléphone pour estimer le nombre de répétitions. Si besoin, corrige le compteur avec **UP** et **DOWN**.
- Termine la série et valide le nombre de répétitions sur ton téléphone.

[Télécharger HeavyFit Reps](https://github.com/chouteau/heavyfit/releases/latest/download/FFREPS.PRG) · [Configurer la montre avec Android](src/Android/docs/Application-locale.md#montre-garmin)

## Ta séance sur l’écran extérieur du Samsung Galaxy Z Flip

**Compatible avec le Samsung Galaxy Z Flip, avec un mode plié testé sur le Z Flip7.** Lance l’échauffement, puis plie ton téléphone. L’exercice reste visible et le chrono continue. Sur le Z Flip7, tu peux suivre l’animation et utiliser les commandes sans poser le doigt sur le lecteur d’empreintes.

| Choisis ton rythme | Suis le mouvement | Prépare la suite |
| :---: | :---: | :---: |
| ![Choix entre un et deux tours avant l’échauffement](src/Android/docs/apercu/seance.png) | ![Vélo droit avec chrono et commandes sur l’écran extérieur](src/Android/docs/apercu/chrono.png) | ![Pendant la récupération, la photo du poste de tirage et le mouvement à effectuer](src/Android/docs/apercu/recuperation.png) |

Le téléphone reste verrouillé. Pendant la séance, toute personne qui le tient peut utiliser les commandes de l’exercice. L’accès à l’accueil et à l’historique demande de déverrouiller le téléphone.

## Les mouvements en images

La bibliothèque propose **60 démonstrations vidéo**. Choisis une zone du corps ou un appareil pour revoir le geste avant de commencer.

| Vélo droit | Tirage divergent | Presse à jambes |
| :---: | :---: | :---: |
| ![Pédalage sur un vélo droit](src/Android/docs/apercu/velo.gif) | ![Tirage assis avec les poignées qui s’écartent](src/Android/docs/apercu/tirage.gif) | ![Flexion et extension des jambes à la presse](src/Android/docs/apercu/presse.gif) |

## Comment se déroule une séance ?

1. **Échauffement progressif de 10 minutes.** Sur le vélo, l’elliptique ou le rameur, le chrono te guide pendant 3 minutes très faciles, 4 minutes d’accélération progressive et 3 minutes à allure modérée.
2. **Six exercices en alternance.** Tu passes du haut au bas du corps, par exemple du tirage assis à la presse à jambes. Choisis un ou deux tours selon ton énergie.
3. **Récupération de 90 secondes entre les exercices.** La photo de l’appareil suivant, l’animation et les consignes apparaissent ensemble. Ajoute 30 secondes si tu en as besoin ou passe au mouvement suivant dès que tu es prêt.

## Reprends quand tu veux

Les **sept séances** s’enchaînent dans l’ordre. Après la dernière, tu retrouves la première. Si tu dois t’interrompre, appuie sur **Pause** pour figer le chrono. Si tu quittes simplement l’application, le décompte continue et tu retrouves l’exercice en cours à ton retour.

## Code source

[![Télécharger les sources actuelles de HeavyFit au format ZIP](src/Android/docs/apercu/telecharger.svg)](https://github.com/chouteau/heavyfit/archive/refs/heads/main.zip)

[L’ancienne version 2.12](https://github.com/chouteau/heavyfit/releases/tag/v2.12) reste disponible sous forme de code source.
