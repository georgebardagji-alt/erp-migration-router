#!/bin/bash
# Sends 40 orders to BE01 (in SHADOW), waits for the reconciliation, then checks what it concluded.
# mock-s4 returns wrong data on purpose for order numbers ending in 7, 8 or 9.
set -euo pipefail
cd "$(dirname "$0")/.."

BASE=https://localhost:8443/api/v1
# Clock of the containers, not of this machine: Docker Desktop's clock can be late after the computer slept
SINCE=$(docker compose exec -T mysql date -u +%Y-%m-%dT%H:%M:%SZ)

TOKEN=$(scripts/get-token.sh wms-client)
ACCEPTED=0
# Not seq: on macOS it prints large numbers as 4.50012e+06
for ((order = 4500120; order <= 4500159; order++)); do
  # -k: local development certificate
  status=$(curl -sk -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $TOKEN" "$BASE/warehouses/BE01/orders/$order")
  if [[ $status == 200 ]]; then ACCEPTED=$((ACCEPTED + 1)); else echo "Order $order: status $status"; fi
  sleep 0.1   # the gateway accepts 20 requests per second
done
echo "$ACCEPTED of 40 orders answered. Waiting for the reconciliation (about 45 s: grace period, then the next batch)."

TOKEN=$(scripts/get-token.sh ops-client)
for _ in $(seq 18); do
  sleep 5
  READINESS=$(curl -sk -m 5 -H "Authorization: Bearer $TOKEN" "$BASE/reconciliation/readiness?warehouse=BE01&since=$SINCE" || true)
  grep -qF '"distinctOrders":40' <<< "$READINESS" && break
done
echo "$READINESS"

FAILED=0
for expected in '"MATCH":29' '"MISMATCH":7' '"SHADOW_ERROR":4' '"MISSING_SHADOW":0' '"verdict":"NOT_READY"'; do
  if grep -qF "$expected" <<< "$READINESS"; then echo "OK    $expected"; else echo "FAIL  $expected"; FAILED=1; fi
done

if [[ $FAILED == 1 ]]; then
  echo "--- Clocks: this machine $(date -u +%H:%M:%S), containers $(docker compose exec -T mysql date -u +%H:%M:%S)"
  echo "--- Calls recorded for BE01 since $SINCE"
  docker compose exec -T mysql sh -c 'MYSQL_PWD="$ADAPTER_DB_PASSWORD" mysql -uadapter_app integration -t -e "$1"' sh \
    "SELECT erp_system, call_mode, migration_phase, outcome, COUNT(*) AS calls, MIN(created_at), MAX(created_at)
     FROM erp_call WHERE warehouse_code = 'BE01' AND created_at >= '${SINCE%Z}' GROUP BY 1, 2, 3, 4"
  echo "--- Last logs of reconciliation-service"
  docker compose logs --tail 15 reconciliation-service
fi
exit $FAILED
