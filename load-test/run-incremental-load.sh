#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "$SCRIPT_DIR/common.sh"

setup_jmeter

VERSION="${VERSION:-1.0.0-SNAPSHOT}"
RUN_ID="${RUN_ID:-$(date +%Y%m%d-%H%M%S)}"
RESULTS_ROOT="$SCRIPT_DIR/results/${VERSION}/${RUN_ID}"
HOST="${HOST:-localhost}"
PORT="${PORT:-8080}"
JMX="${JMX:-$SCRIPT_DIR/charge-load-test.jmx}"

mkdir -p "$RESULTS_ROOT"
wait_for_gateway "$HOST" "$PORT"

run_phase() {
  local phase="$1" tps="$2" threads="$3" loops="$4" ramp="${5:-10}"
  local dir="$RESULTS_ROOT/phase-${phase}-tps${tps}"
  mkdir -p "$dir"

  echo ""
  echo "=== phase $phase: ${tps} TPS, threads=$threads, loops=$loops ==="

  jmeter -n \
    -t "$JMX" \
    -Jhost="$HOST" \
    -Jport="$PORT" \
    -Jtps="$tps" \
    -Jthroughput_per_min="$((tps * 60))" \
    -Jthreads="$threads" \
    -Jloops="$loops" \
    -Jramp="$ramp" \
    -l "$dir/results.jtl" \
    -j "$dir/jmeter.log" \
    -e -o "$dir/report" 2>&1 | tee "$dir/console.log"

  cp "$dir/report/statistics.json" "$dir/statistics.json"
  echo "phase=$phase tps=$tps threads=$threads loops=$loops total=$((threads * loops))" > "$dir/meta.txt"
}

PCAP_PID=""
if docker inspect telecom-bridge-gateway >/dev/null 2>&1; then
  DURATION=300 OUTPUT="$RESULTS_ROOT/transaction_flow.pcap" "$SCRIPT_DIR/capture-pcap.sh" &
  PCAP_PID=$!
fi

run_phase "01-warmup"   10  10  10  5
run_phase "02-ramp-50"  50  50  20  10
run_phase "03-target"   100 100 60  10
run_phase "04-stress"   200 200 30  15
run_phase "05-peak"     500 500 20  20

[[ -n "$PCAP_PID" ]] && wait "$PCAP_PID" 2>/dev/null || true

VERSION="$VERSION" python3 "$SCRIPT_DIR/generate-summary.py" "$RESULTS_ROOT"

echo ""
echo "Results: $RESULTS_ROOT"
echo "Summary: $RESULTS_ROOT/summary.md"
