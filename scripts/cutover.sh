#!/bin/bash
# Moves one warehouse to another phase and reloads nginx without dropping connections.
# Usage: scripts/cutover.sh BE01 CUTOVER
set -euo pipefail
cd "$(dirname "$0")/.."

WAREHOUSE=${1:-}
PHASE=${2:-}
WAVES=gateway/conf/migration-waves.conf

[[ $WAREHOUSE =~ ^[A-Z0-9]{4}$ ]] || { echo "Usage: $0 <warehouse> <LEGACY|SHADOW|CUTOVER>"; exit 1; }
[[ $PHASE =~ ^(LEGACY|SHADOW|CUTOVER)$ ]] || { echo "Unknown phase: '$PHASE'"; exit 1; }
grep -qE "^[[:space:]]*$WAREHOUSE[[:space:]]" "$WAVES" || { echo "$WAREHOUSE is not in $WAVES"; exit 1; }

BACKUP=$(mktemp)
trap 'rm -f "$BACKUP"' EXIT
cp "$WAVES" "$BACKUP"
sed -E "s/^([[:space:]]*$WAREHOUSE[[:space:]]+)[A-Z]+;/\1$PHASE;/" "$BACKUP" > "$WAVES"

# A broken file must never reach the running gateway
if ! docker compose exec -T nginx-gateway nginx -t; then
  cat "$BACKUP" > "$WAVES"
  echo "Invalid configuration: $WAVES restored, nginx not reloaded"
  exit 1
fi
docker compose exec -T nginx-gateway nginx -s reload
echo "$WAREHOUSE is now $PHASE"
