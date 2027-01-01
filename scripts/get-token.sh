#!/bin/bash
# Prints an access token (valid 5 minutes) for wms-client or ops-client. Secrets are read from .env.
# Usage: TOKEN=$(scripts/get-token.sh wms-client)
set -euo pipefail
cd "$(dirname "$0")/.."

case ${1:-} in
  wms-client) KEY=WMS_CLIENT_SECRET ;;
  ops-client) KEY=OPS_CLIENT_SECRET ;;
  *) echo "Usage: $0 <wms-client|ops-client>" >&2; exit 1 ;;
esac
SECRET=$(grep "^$KEY=" .env | cut -d= -f2-)

RESPONSE=$(curl -sS http://localhost:8180/realms/erp-migration/protocol/openid-connect/token \
  -d grant_type=client_credentials -d "client_id=$1" --data-urlencode "client_secret=$SECRET")
TOKEN=$(sed -nE 's/.*"access_token":"([^"]+)".*/\1/p' <<< "$RESPONSE")
[[ -n $TOKEN ]] || { echo "No token: $RESPONSE" >&2; exit 1; }
echo "$TOKEN"
