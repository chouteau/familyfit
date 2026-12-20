#!/usr/bin/env sh
set -eu
umask 077
cd "${HEAVYFIT_ROOT:?}"
export COMPOSE_FILE="${HEAVYFIT_COMPOSE_FILE:?}"
stamp=$(date -u +%Y%m%d-%H%M%S)
destination="${HEAVYFIT_BACKUP_ROOT:?}/$stamp"
backup_name="heavyfit-$stamp.db"
mkdir -p "$destination"
docker compose exec -T web dotnet HeavyFit.Web.dll --backup --backup-name "$backup_name"
docker compose cp "web:/data/backups/$backup_name" "$destination/familyfit.db"
docker compose cp web:/data/keys "$destination/keys"
docker compose cp web:/data/media "$destination/media"
printf 'Sauvegarde créée dans %s\n' "$destination"
