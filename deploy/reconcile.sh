#!/bin/sh
# Runs on the Arcane host, without a Docker socket or GitHub credentials.
set -eu
umask 077
: "${HEAVYFIT_PUBLIC_URL:?}" "${CREDENTIALS_DIRECTORY:?}" "${STATE_DIRECTORY:?}"
cd "$STATE_DIRECTORY"
runs='https://api.github.com/repos/chouteau/familyfit/actions/workflows/web.yml/runs?branch=main&per_page=20'
curl -fsS --max-time 25 "$runs" -o runs.json
# A running or failed publication must never trigger deployment of a previous run.
run=$(jq -er '[.workflow_runs[] | select(.head_branch == "main" and
  (.event == "push" or .event == "workflow_dispatch"))] | max_by(.run_number) |
  if .conclusion == "success" then "\(.id).\(.run_attempt) \(.head_sha)" else "skip" end' runs.json)
[ "$run" != skip ] || exit 0
if [ -f deployed ] && [ "$(cat deployed)" = "$run" ]; then exit 0; fi
sha=${run##* }
printf '%s\n' "$sha" | grep -Eq '^[0-9a-f]{40}$'

healthy() {
  curl -fsS --max-time 8 -D headers -o health "$HEAVYFIT_PUBLIC_URL/health?sha=$sha" &&
    grep -Fxq Healthy health && grep -Fiq "X-HeavyFit-Revision: $sha" headers
}

if [ -f deployed ] || ! healthy; then
  # The credential is a curl configuration with only the loopback webhook URL.
  curl --silent --fail --max-time 180 --output /dev/null --request POST \
    --config "$CREDENTIALS_DIRECTORY/arcane"
fi

for attempt in $(seq 1 36); do
  if healthy; then
    printf '%s\n' "$run" > deployed.tmp
    mv deployed.tmp deployed
    echo "HeavyFit healthy at $sha"
    exit 0
  fi
  sleep 5
done
echo "HeavyFit revision $sha not confirmed" >&2
exit 1
