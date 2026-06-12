#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "$SCRIPT_DIR/common.sh"

setup_jmeter

HOST="${HOST:-localhost}"
PORT="${PORT:-8080}"
TPS="${TPS:-100}"
LOOPS="${LOOPS:-5000}"
JMX="${JMX:-$SCRIPT_DIR/charge-load-test.jmx}"
RESULTS="${RESULTS:-$SCRIPT_DIR/results.jtl}"
REPORT="${REPORT:-$SCRIPT_DIR/report}"

mkdir -p "$(dirname "$RESULTS")" "$REPORT"

echo "Target: http://${HOST}:${PORT}/api/v1/charge (${TPS} TPS, 100 threads, ${LOOPS} loops/thread)"

jmeter -n \
  -t "$JMX" \
  -Jhost="$HOST" \
  -Jport="$PORT" \
  -Jloops="$LOOPS" \
  -Jthroughput_per_min="$((TPS * 60))" \
  -l "$RESULTS" \
  -e -o "$REPORT"

echo "Done. Report: $REPORT/index.html"
