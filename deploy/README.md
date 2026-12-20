# HeavyFit sur Arcane

Créer le projet `heavyfit` avec le fichier `compose.yaml` du dépôt et renseigner son `.env` sur le serveur à partir de `example.env`. Remplacer les exemples de réseau, d’adresses et de domaine. Le domaine est un nom DNS sans protocole ni chemin. Le réseau Traefik et le volume désigné par `HEAVYFIT_DATA_VOLUME` doivent déjà exister. Pour une migration, utiliser le nom physique du volume en service. Le fichier SQLite reste `familyfit.db`.

Pour ouvrir une session administrateur de 12 heures, saisir sur la page de connexion le GUID aléatoire défini dans `HEAVYFIT_BOOTSTRAP_CODE`. Ce code reste valable après déconnexion. Il donne accès au profil administrateur et doit rester privé. Le laisser vide pour désactiver cet accès. La clé MCP est indépendante. Conserver les secrets dans Arcane. Le serveur lit l’origine HTTPS générée par Compose via `HEAVYFIT_PUBLIC_URL`.

## Publication

Le workflow HeavyFit Web teste la solution et le conteneur. Sur `main`, une modification du serveur ou du déploiement publie la même image sous `ghcr.io/chouteau/heavyfit:latest` et sous `sha-<commit>`. Le lancement manuel sur `main` est également disponible.

GitHub utilise son jeton temporaire pour publier dans GHCR. Toutes les autorisations de déploiement restent sur le serveur. Arcane doit pouvoir lire le paquet GHCR. Reporter les changements de Compose et du .env dans Arcane avant la publication.

## Déploiement côté serveur

Le minuteur `heavyfit-deploy.timer` consulte toutes les cinq minutes le dernier lancement Web sur `main` via l’API publique GitHub. Seuls les envois et lancements manuels réussis sont admissibles. Le service appelle Arcane sur l’interface locale, vérifie le SHA complet et la santé SQLite sur `/health` puis mémorise le lancement traité. Lors de la première exécution, une révision déjà en service est reconnue sans redémarrage.

1. Installer `reconcile.sh` dans `/usr/local/lib/heavyfit/` et les deux unités `heavyfit-deploy.*` dans `/etc/systemd/system/`. Le service utilise curl et jq.
2. Créer `/etc/heavyfit` en mode 0700 sous root. Dans `site`, renseigner `HEAVYFIT_PUBLIC_URL` avec l’origine HTTPS sans barre finale.
3. Créer un webhook Arcane de redéploiement limité au projet HeavyFit. Dans `/etc/heavyfit/arcane` en mode 0600, définir la seule option curl `url` avec l’URL du webhook sur l’interface de boucle locale. systemd fournit ce fichier au service via `LoadCredential`.
4. Exécuter `systemctl daemon-reload`, `systemctl start heavyfit-deploy.service` puis `systemctl enable --now heavyfit-deploy.timer`. Vérifier avec `journalctl -u heavyfit-deploy.service`.

Pour revenir à une version compatible avec les données, arrêter le minuteur de déploiement et sélectionner temporairement son tag SHA dans Arcane. Rétablir `latest` et le minuteur après correction.

## Sauvegarde

Exécuter `backup.sh` sous le compte Docker avec `HEAVYFIT_ROOT` (dossier du projet), `HEAVYFIT_COMPOSE_FILE` et `HEAVYFIT_BACKUP_ROOT` (répertoire privé hors du projet). Chaque exécution sauvegarde SQLite, les clés de protection et les médias dans un nouveau dossier.
