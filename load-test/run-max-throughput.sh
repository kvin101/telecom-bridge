#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "$SCRIPT_DIR/common.sh"

setup_jmeter

VERSION="${VERSION:-1.0.0-SNAPSHOT}"
RUN_ID="${RUN_ID:-max-$(date +%Y%m%d-%H%M%S)}"
RESULTS_ROOT="$SCRIPT_DIR/results/${VERSION}/${RUN_ID}"
HOST="${HOST:-localhost}"
PORT="${PORT:-8080}"
JMX="${JMX:-$SCRIPT_DIR/charge-load-test.jmx}"
DURATION_SEC="${DURATION_SEC:-45}"
ERROR_THRESHOLD="${ERROR_THRESHOLD:-1.0}"

mkdir -p "$RESULTS_ROOT"
wait_for_gateway "$HOST" "$PORT"

run_phase() {
  local tps="$1" threads="$2" loops="$3"
  local dir="$RESULTS_ROOT/tps${tps}"
  mkdir -p "$dir"

  echo ""
  echo "=== ${tps} TPS, threads=${threads}, loops=${loops} ==="

  jmeter -n \
    -t "$JMX" \
    -Jhost="$HOST" \
    -Jport="$PORT" \
    -Jtps="$tps" \
    -Jthroughput_per_min="$((tps * 60))" \
    -Jthreads="$threads" \
    -Jloops="$loops" \
    -Jramp=5 \
    -l "$dir/results.jtl" \
    -j "$dir/jmeter.log" \
    -e -o "$dir/report" 2>&1 | tee "$dir/console.log"

  cp "$dir/report/statistics.json" "$dir/statistics.json"
}

LEVELS=(500 750 1000 1500 2000 2500 3000 4000)
BEST_TPS=0
BEST_ACHIEVED=0

for tps in "${LEVELS[@]}"; do
  threads=$tps
  loops=$(( (DURATION_SEC * tps + threads - 1) / threads ))
  [[ "$loops" -lt 10 ]] && loops=10

  run_phase "$tps" "$threads" "$loops"

  stats="$RESULTS_ROOT/tps${tps}/statistics.json"
  achieved=$(python3 "$SCRIPT_DIR/stats.py" "$stats" throughput)
  err_pct=$(python3 "$SCRIPT_DIR/stats.py" "$stats" error_pct)
  avg_ms=$(python3 "$SCRIPT_DIR/stats.py" "$stats" mean_ms)

  echo "achieved=${achieved}/s errors=${err_pct}% avg=${avg_ms}ms"

  if awk "BEGIN { exit !($achieved > $BEST_ACHIEVED) }"; then
    BEST_ACHIEVED=${achieved%.*}
    BEST_TPS=$tps
  fi

  if awk "BEGIN { exit !($err_pct >= $ERROR_THRESHOLD || $achieved < $tps * 0.9) }"; then
    echo "stopping: errors=${err_pct}% or throughput below 90% of target"
    break
  fi
done

echo ""
echo "best: ${BEST_ACHIEVED}/s at ${BEST_TPS} TPS target"
echo "results: $RESULTS_ROOT"
