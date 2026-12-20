# HeavyFit sur Arcane

Créer le projet `heavyfit` avec le fichier `compose.yaml` du dépôt et renseigner son `.env` sur le serveur à partir de `example.env`. Remplacer les exemples de réseau, d’adresses et de domaine. Le domaine est un nom DNS sans protocole ni chemin. Le réseau Traefik et le volume désigné par `HEAVYFIT_DATA_VOLUME` doivent déjà exister. Pour une migration, utiliser le nom physique du volume en service. Le fichier SQLite reste `familyfit.db`.

Laisser les clés d’amorçage et MCP vides pour désactiver ces accès. Conserver les secrets dans Arcane. Le serveur lit l’origine HTTPS générée par Compose via `HEAVYFIT_PUBLIC_URL`.

## Publication

Le workflow HeavyFit Web teste la solution et le conteneur. Sur `main`, une modification du serveur ou du déploiement publie la même image sous `ghcr.io/chouteau/heavyfit:latest` et sous `sha-<commit>`. Le lancement manuel sur `main` est également disponible.

Configurer dans GitHub Actions le secret `HEAVYFIT_DEPLOY_WEBHOOK` avec l’URL du webhook de redéploiement limité au projet, la variable `HEAVYFIT_PUBLIC_URL` avec l’origine HTTPS à contrôler et `HEAVYFIT_DEPLOY_ENABLED=true`. Arcane doit pouvoir lire le paquet GHCR. Le workflow déclenche le redéploiement et vérifie le SHA complet sur `/health`. Les changements du fichier Compose et du .env sont à reporter dans Arcane avant la publication.

Pour revenir à une version compatible avec les données, suspendre le déploiement automatique et sélectionner temporairement son tag SHA dans Arcane. Rétablir `latest` et le déploiement automatique après correction.

## Sauvegarde

Exécuter `backup.sh` sous le compte Docker avec `HEAVYFIT_ROOT` (dossier du projet), `HEAVYFIT_COMPOSE_FILE` et `HEAVYFIT_BACKUP_ROOT` (répertoire privé hors du projet). Chaque exécution sauvegarde SQLite, les clés de protection et les médias dans un nouveau dossier.
