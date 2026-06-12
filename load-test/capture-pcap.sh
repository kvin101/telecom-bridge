#!/usr/bin/env bash
set -euo pipefail

DURATION="${DURATION:-30}"
OUTPUT="${OUTPUT:-load-test/transaction_flow.pcap}"
CONTAINER="${CONTAINER:-telecom-bridge-gateway}"

mkdir -p "$(dirname "$OUTPUT")"

if ! docker inspect "$CONTAINER" >/dev/null 2>&1; then
  echo "container '$CONTAINER' not running"
  exit 1
fi

echo "capturing ${DURATION}s from $CONTAINER -> $OUTPUT"

docker run --rm \
  --net=container:"$CONTAINER" \
  -v "$(cd "$(dirname "$OUTPUT")" && pwd):/pcap" \
  nicolaka/netshoot \
  timeout "$DURATION" tcpdump -i any -s 0 -w "/pcap/$(basename "$OUTPUT")" \
    'tcp port 8080 or tcp port 3868' 2>/dev/null || true

if [[ -f "$OUTPUT" ]]; then
  echo "saved $(ls -lh "$OUTPUT" | awk '{print $5}')"
else
  echo "pcap not created"
  exit 1
fi
