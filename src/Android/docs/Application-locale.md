# HeavyFit sur Android

L’application fonctionne de manière autonome. Les séances Basic-Fit, les illustrations et les vidéos du coach sont fournies avec l’application. La reconnaissance vocale nécessite un modèle installé sur l’appareil et une version compatible d’Android. La synthèse vocale utilise une voix française locale. Les boutons restent utilisables sans microphone.

HeavyFit conserve l’identifiant Android et la base de FamilyFit. Installe la mise à jour sans désinstaller l’application pour conserver ton historique.

## Nom et synchronisation facultative

Sur l’accueil, saisis ton **nom ou pseudo** puis appuie sur **Valider**. Tu peux ensuite le modifier. Le téléphone le conserve localement. Lors de l’association, le site reçoit le nom de l’appareil sous la forme « Android · ton pseudo ». Modifier ton pseudo local ne change ni le profil associé ni le nom déjà enregistré sur le site.

1. Sur le site, dans **Membres**, choisis **Inviter son mobile** sur ton profil.
2. Sur le téléphone, ouvre **Synchronisation → Scanner le QR code**. Autorise la caméra et place le QR code de l’invitation dans le viseur. La lecture se fait sur le téléphone. Elle récupère l’adresse HTTPS et le code d’invitation.
3. Vérifie le site et le profil, puis touche **Associer et synchroniser**. Cette confirmation enregistre le site et active les envois automatiques. Si le téléphone était déjà associé, vérifie le changement de profil. Les anciennes séances en attente restent liées à leur site et à leur profil d’origine.

L’invitation expire au bout de dix minutes et ne sert qu’une fois. Si tu annules ou si le code est refusé, l’association existante reste inchangée.

**Sans caméra**, ouvre **Réglages → Site** ou **Synchronisation**. Saisis l’adresse HTTPS, appuie sur **Enregistrer le site**, puis saisis le code d’invitation dans **Synchronisation**. Appuie sur **Vérifier le profil** puis **Associer et synchroniser**. Pour confirmer une connexion par lien personnel, choisis **Connexion au site** dans le même écran.

Le calendrier familial présente les nouvelles séances terminées à la maison et à Basic-Fit, y compris les séances partielles. Le téléphone transmet le titre, les horaires, les exercices validés, les séries et, lorsqu’ils sont disponibles, le temps d’effort et les répétitions confirmées. Les mesures cardio, les mouvements bruts et les paramètres appris restent locaux. L’historique antérieur ne contient pas de dates fiables et reste sur le téléphone.

En cas de coupure, la file d’attente locale conserve les envois. Android réessaie quand le réseau revient. **Synchroniser maintenant** relance l’envoi. Désactiver **Envoi automatique** suspend les envois et garde les séances terminées pendant la pause sur le téléphone. **Dissocier le téléphone** retire l’accès local. Les envois en attente ne reprendront qu’après une nouvelle association avec le même site et le même profil. Pour révoquer l’accès côté serveur, ouvre **Mes appareils** sur le site.

## Montre Garmin

**HeavyFit Reps** est le nouveau nom de **FamilyFit Reps**. La mise à jour garde le même identifiant et le même fichier `FFREPS.PRG`. L’ancienne application cardio **FamilyFit** reste distincte.

L’application reste utilisable sans montre. Le bouton **Montre Garmin** se trouve sur l’accueil et dans le programme Basic-Fit, avant l’échauffement. Le téléphone mémorise uniquement le mode et l’appareil choisis. **Oublier** arrête la réception dans HeavyFit et conserve les bilans existants.

### Cardio et mouvement du poignet

1. Associe ta montre au téléphone dans Garmin Connect.
2. Installe **HeavyFit Reps** sur la montre par USB (voir ci-dessous).
3. Débranche la montre et mets-la au poignet.
4. Appuie sur **START** et ouvre **HeavyFit Reps** sur la montre. Vérifie que l’écran indique **HeavyFit 2.16**. Laisse l’application ouverte pendant la séance.
5. Sur le téléphone, ouvre **Montre Garmin**, puis **Choisir dans Garmin Connect**.
6. Sélectionne ta fēnix. Attends que les mesures s’affichent sur le téléphone avant de lancer une série.

Si les deux applications apparaissent sur la fēnix, choisis **HeavyFit Reps** pour compter les répétitions. Le Galaxy reçoit aussi le cardio et le mouvement moyen du poignet depuis l’ancienne application **FamilyFit**. Avec cette version, la saisie des répétitions reste manuelle.

Pour lancer **HeavyFit Reps** depuis le Galaxy, sélectionne ta fēnix dans **Montre Garmin**, puis appuie sur **Ouvrir sur la montre** et confirme sur la fēnix. Pour retrouver l’application plus facilement, maintiens **MENU** sur la montre, puis choisis **Activités et applications → HeavyFit Reps → Définir comme favori**.

La montre utilise le cardio fourni par Garmin et lit l’accéléromètre et le gyroscope jusqu’à 25 fois par seconde. Si le gyroscope est indisponible, le compteur utilise l’accéléromètre seul. La montre transmet les mouvements toutes les deux secondes. La mention « Diffusion » sur la montre indique un envoi terminé. Seule l’arrivée des mesures dans HeavyFit sur Android confirme la réception. Quitte **HeavyFit Reps** sur la montre avec **BACK** après la séance. Cette application ne crée pas d’activité dans Garmin Connect.

### Démarrer et mettre en pause depuis la montre (2.16)

Choisis la séance sur le téléphone. Ouvre **HeavyFit Reps** et attends que la montre affiche le nom de l’exercice. Les noms longs défilent. Chaque appui court sur **START** (en haut à droite) commande l’action indiquée.

| État | Action de START |
| --- | --- |
| PRÊT | Lancer l’exercice affiché |
| REPS ou EFFORT | Mettre en pause |
| PAUSE | Reprendre sans perdre le compte |
| REPOS ou REPRISE | Démarrer le prochain exercice affiché, même avant la fin du repos |
| CORRIGER ou Téléphone | Finir la validation ou revenir à l’exercice sur le téléphone |

Attends la disparition de « Envoi... » et le changement d’état. La commande part avec les mesures de la montre toutes les deux secondes. Si la liaison est interrompue, vérifie l’état sur le téléphone avant de réessayer. Lorsque la durée de travail Basic-Fit est atteinte, utilise le téléphone pour terminer ou refaire la série.

### Suivre la séance au poignet

Laisse HeavyFit au premier plan sur le téléphone. À l’ouverture d’un exercice tu dois voir **PRÊT** sur la montre. Si la liaison est interrompue, la montre revient à l’affichage des capteurs après environ douze secondes.

- **Start** à la salle ou **GO** à la maison déclenche une vibration de départ. Le cardio reste visible sous le compteur. Le compteur peut avoir quelques secondes de décalage.
- En mode **REPS** ou **CORRIGER**, un appui court sur **UP** ajoute une répétition et **DOWN** en retire une. Le nombre change immédiatement au poignet. Attends que « Envoi... » disparaisse et vérifie le chiffre sur le téléphone avant de valider. Une correction pendant la série laisse le comptage continuer.
- Un signal bref indique la fin du temps d’effort prévu. Pour terminer une série, utilise la commande du téléphone. La validation finale sur le téléphone enregistre le nombre corrigé et sert à l’apprentissage.
- **REPOS** décompte les 90 secondes de récupération Basic-Fit et suit les prolongations de 30 secondes. À la maison, un rappel d’une minute accompagne l’attente du GO après un exercice réalisé. Il est possible de repartir plus tôt.
- Une double vibration annonce la reprise. La série suivante démarre avec **Start** ou **GO**. La pause manuelle reste sans durée imposée.

### Compter et corriger les répétitions

1. Utilise HeavyFit (ou FamilyFit à partir de la version 2.14) sur le téléphone et **HeavyFit Reps** sur la montre.
2. Dans **Montre Garmin**, vérifie que le téléphone affiche **Capteurs prêts pour le comptage**.
3. Lance une série avec **Start** à la salle ou **GO** à la maison. Les premières oscillations permettent d’estimer le rythme. Le compteur affiche un tiret tant qu’il n’a pas identifié au moins deux cycles. L’affichage peut avoir quelques secondes de décalage.
4. Appuie sur **Terminé** à la salle ou **Série finie** à la maison. La commande vocale **GO** permet aussi de terminer la série à la maison.
5. Vérifie le total. Utilise **−** et **+**, ou touche le nombre pour le saisir directement. Si la série alterne les jambes, indique le total des deux côtés.
6. Appuie sur **Valider**. En l’absence de mesure exploitable, tu peux saisir le total ou choisir **Sans saisie**.

Le compteur utilise l’exercice affiché par le coach. Il ne devine pas quel exercice tu as choisi et ne valide jamais une série à ta place. L’échauffement et les exercices à durée fixe du coach à domicile gardent leur fonctionnement habituel. Dans Basic-Fit, **Pause** conserve le compte, **Refaire** le remet à zéro. Le mode Bluetooth cardio seul ne transmet pas les mouvements.

Le téléphone compare les résultats de plusieurs détecteurs qui utilisent chacun un axe, un seuil de mouvement et une ou deux oscillations par répétition. Lorsqu’une série contient assez de mouvements exploitables, le nombre confirmé lui sert à ajuster le poids de chaque détecteur pour les prochaines séries du même exercice. Les paramètres de correction restent locaux. Les séries sans signal, trop courtes ou avec une coupure importante ne servent pas à l’apprentissage. Dans **Montre Garmin**, **Réinitialiser l’apprentissage** efface les réglages appris, sans supprimer les bilans.

Chaque message contient les quatre dernières secondes de mouvements, sous forme de cinq mesures par seconde. Le téléphone utilise le numéro de séquence pour ignorer les doublons. Les pauses interrompent un cycle en cours. Les mesures brutes ne sont jamais ajoutées à l’historique.

### Cardio seul en Bluetooth

1. Quitte **HeavyFit Reps** ou **FamilyFit** sur la montre si l’une des deux applications est ouverte.
2. Sur la montre, affiche le widget de fréquence cardiaque.
3. Maintiens **MENU** et ouvre **Options de fréquence cardiaque**.
4. Choisis **Diffusion de la fréquence cardiaque**, puis appuie sur **START**.
5. Sur le téléphone, ouvre **Montre Garmin** puis **Chercher en Bluetooth**.
6. Autorise la recherche et sélectionne ta montre. Pour arrêter la diffusion, utilise **STOP** sur la montre.

Ce mode lit le service Bluetooth de fréquence cardiaque sans application supplémentaire sur la montre. Android 8 à 11 demande la localisation pour la recherche Bluetooth. Sur Android 12 et plus récent, autorise les appareils à proximité. Si l’adresse Bluetooth de la montre change, relance la recherche.

### Lire le bilan

Le cardio est visible pendant les exercices de Basic-Fit et du coach à la maison. Il reste affiché pendant les pauses et la récupération. L’ouverture d’une fiche dans la bibliothèque permet de le consulter sans enregistrer de séance. Au bout de huit secondes sans signal, la valeur disparaît. Garde HeavyFit au premier plan sur le téléphone pour recevoir les mesures.

**Détail par exercice** affiche la moyenne et le maximum des pulsations en battements par minute (bpm) pour chaque poste et chaque tour. Les moyennes portent sur les mesures reçues pendant l’effort, échauffement compris. Les pauses, les récupérations et les valeurs manquantes sont exclues. Les périodes sans signal ne sont pas reconstituées.

La valeur du poignet en milli-g (mg) représente la moyenne de l’écart absolu entre la norme de l’accélération et la gravité. Cette moyenne seule ne donne ni la charge ni le nombre de répétitions. Pour les pompes ou les machines où les mains restent fixes, le compteur peut manquer des répétitions. **Détail par exercice** distingue le nombre confirmé, le nombre estimé s’il a été corrigé et les saisies entièrement manuelles.

### Compiler et installer la partie montre

Dans le [SDK Manager de Garmin](https://developer.garmin.com/connect-iq/connect-iq-basics/getting-started/), installe le SDK et le profil de ta montre. La [fēnix 6X Sapphire](https://developer.garmin.com/connect-iq/device-reference/fenix6xpro/) utilise `fenix6xpro`. La [fēnix 6 Sapphire](https://developer.garmin.com/connect-iq/device-reference/fenix6pro/) utilise `fenix6pro`.

Depuis le dossier Android, exécute `./garmin/build.ps1 -DeveloperKey <chemin-vers-la-clé-Connect-IQ> -Device fenix6xpro`. Conserve la clé de développeur Connect IQ hors du dépôt et réutilise cette même clé pour signer les futures versions de **HeavyFit Reps**.

Pour reproduire la compilation locale de la 6X sur ce PC, utilise `./garmin/build.ps1 -LocalDevelopmentKey -Device fenix6xpro` dans PowerShell 7. Cette commande crée au premier lancement une clé de développement protégée par Windows pour le compte courant dans `%LOCALAPPDATA%\FamilyFit\ConnectIQ`, puis la réutilise. Elle ne sert pas à publier sur le magasin Garmin.

Pour une [installation locale par USB](https://developer.garmin.com/connect-iq/connect-iq-basics/your-first-app/), copie `garmin/bin/fenix6xpro/HeavyFit.prg` sur la montre sous le nom `GARMIN/Apps/FFREPS.PRG`. Débranche ensuite la montre et vérifie que **HeavyFit Reps** apparaît dans la liste des activités.

**HeavyFit Reps** possède son propre identifiant Connect IQ (UUID), distinct de celui de l’ancienne application **FamilyFit** (`FAMFIT.PRG`). Les deux peuvent rester installées. Android reconnaît les deux identifiants et cible celui de **HeavyFit Reps** pour l’ouverture à distance. Aucun compte de service ni clé d’API Garmin Connect n’est nécessaire dans HeavyFit.

Si le dossier de la montre ne s’affiche pas dans Windows, débranche-la. Depuis le cadran, maintiens **MENU**, choisis **Système → Mode USB → MTP**, puis rebranche-la. Consulte les [paramètres système de la série fēnix 6](https://www8.garmin.com/manuals/webhelp/fenix66s6xpro/FR-FR/GUID-1500E73F-F386-49AF-A542-25D4B1655A08.html) pour distinguer le transfert de fichiers du mode Garmin.

## Stockage

Room gère la base SQLite privée `familyfit.db`. La version 2 du schéma ajoute la progression Basic-Fit et l’historique des séances. La version 3 ajoute le temps écoulé à la progression. La version 4 enregistre la fin de récupération avec la position du prochain appareil pour pouvoir reprendre après fermeture. La version 5 mémorise le départ du chrono actif pour reprendre le décompte après un pliage ou un redémarrage de l’application. Les photos privées de la salle se trouvent sur le téléphone dans `files/gym`. L’APK contient uniquement des illustrations de remplacement pour ces appareils. Les tables de la version 1 sont conservées pour éviter toute perte de données. Le premier accès à Basic-Fit importe les préférences des versions 2.1 et 2.2 si la progression n’existe pas encore dans la base.

La version 6 ajoute un bilan facultatif à la progression Basic-Fit et à l’historique. Le bilan local conserve les sommes, les nombres de mesures, les maxima cardiaques par exercice, l’heure de la dernière mesure et les répétitions validées. La progression peut également contenir les compteurs intermédiaires d’une série en pause. Les séances antérieures à la version 2.14 restent lisibles.

Les réglages audio, les rappels et les points restent dans les préférences privées d’Android. Les sauvegardes automatiques sont désactivées. Pour conserver tes données lors d’une mise à jour, installe la nouvelle version sans désinstaller l’ancienne. Effacer les données de l’application ou la désinstaller supprime le suivi local.

## Vérification

Depuis le dossier Android, exécuter `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest`. Utiliser un émulateur isolé pour les tests instrumentés. Vérifier les autorisations de l’APK avec `aapt dump permissions app/build/outputs/apk/debug/app-debug.apk`.
