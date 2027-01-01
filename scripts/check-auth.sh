#!/bin/bash
# Proves that the gateway only accepts a valid token with the right scope, and refuses everything
# when auth-validator does not answer.
set -euo pipefail
cd "$(dirname "$0")/.."

ORDER=https://localhost:8443/api/v1/warehouses/BE01/orders/4500123
FAILED=0

# check <description> <expected status> [curl options]
check() {
  local status
  # -k: local development certificate
  status=$(curl -sk -o /dev/null -w '%{http_code}' "${@:3}" "$ORDER")
  if [[ $status == "$2" ]]; then echo "OK    $2  $1"; else echo "FAIL  $1: expected $2, got $status"; FAILED=1; fi
}

WMS=$(scripts/get-token.sh wms-client)
OPS=$(scripts/get-token.sh ops-client)

check "no token"                                   401
check "invalid token"                              401 -H "Authorization: Bearer not-a-token"
check "modified token"                             401 -H "Authorization: Bearer ${WMS%??????????}AAAAAAAAAA"
check "ops-client has no orders.read scope"        403 -H "Authorization: Bearer $OPS"
check "wms-client"                                 200 -H "Authorization: Bearer $WMS"

trap 'docker compose unpause auth-validator > /dev/null 2>&1' EXIT
docker compose pause auth-validator > /dev/null 2>&1
check "auth-validator frozen: refused, not open"   503 -H "Authorization: Bearer $WMS"

exit $FAILED
