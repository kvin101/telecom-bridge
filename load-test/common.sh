#!/usr/bin/env bash

setup_jmeter() {
  if [[ -z "${JMETER_HOME:-}" ]] && command -v jmeter >/dev/null 2>&1; then
    JMETER_HOME="$(cd "$(dirname "$(command -v jmeter)")/.." && pwd)"
    export JMETER_HOME
  fi
  if [[ -n "${JMETER_HOME:-}" ]]; then
    export PATH="$JMETER_HOME/bin:$PATH"
  fi
  command -v jmeter >/dev/null 2>&1 || {
    echo "JMeter not found. Install Apache JMeter or set JMETER_HOME."
    exit 1
  }
}

wait_for_gateway() {
  local host="${1:-localhost}"
  local port="${2:-8080}"
  for _ in $(seq 1 60); do
    if curl -sf "http://${host}:${port}/actuator/health" >/dev/null 2>&1; then
      return 0
    fi
    sleep 2
  done
  echo "Gateway not ready at http://${host}:${port}"
  exit 1
}
