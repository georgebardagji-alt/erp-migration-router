#!/bin/bash
# Calls one order per migration phase through the gateway, then shows which ERP was called.
# Expects DE01 = LEGACY, BE01 = SHADOW and FR01 = CUTOVER in gateway/conf/migration-waves.conf.
set -euo pipefail
cd "$(dirname "$0")/.."

BASE=https://localhost:8443/api/v1/warehouses
TOKEN=$(scripts/get-token.sh wms-client)
FAILED=0

query() {
  docker compose exec -T mysql sh -c \
    'MYSQL_PWD="$ADAPTER_DB_PASSWORD" mysql -uadapter_app integration -N -e "$1"' sh "$1"
}

# check <warehouse> <expected calls>
check() {
  local last status calls
  last=$(query "SELECT COALESCE(MAX(id), 0) FROM erp_call")
  # -k: local development certificate
  status=$(curl -sk -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $TOKEN" "$BASE/$1/orders/4500123")
  sleep 1   # calls are recorded in the background
  calls=$(query "SELECT GROUP_CONCAT(CONCAT(erp_system, '-', call_mode) ORDER BY erp_system SEPARATOR ' + ')
                 FROM erp_call WHERE id > $last AND warehouse_code = '$1'
                 GROUP BY correlation_id")
  if [[ $status == 200 && $calls == "$2" ]]; then
    echo "OK    $1  $calls"
  else
    echo "FAIL  $1  status=$status  expected [$2]  got [$calls]"
    FAILED=1
  fi
}

check DE01 "ECC-PRIMARY"
check BE01 "ECC-PRIMARY + S4-SHADOW"
check FR01 "S4-PRIMARY"

status=$(curl -sk -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $TOKEN" "$BASE/BE01/orders/ABC")
if [[ $status == 404 ]]; then echo "OK    invalid order ID refused by nginx"; else echo "FAIL  invalid order ID: $status"; FAILED=1; fi

exit $FAILED
