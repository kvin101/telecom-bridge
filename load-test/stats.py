#!/usr/bin/env python3
import json
import sys

LABEL = "POST /api/v1/charge"


def load(path: str) -> dict:
    with open(path) as f:
        data = json.load(f)
    return data.get(LABEL, data.get("Total", {}))


def main() -> None:
    if len(sys.argv) != 3:
        print(f"usage: {sys.argv[0]} <statistics.json> throughput|error_pct|mean_ms", file=sys.stderr)
        sys.exit(1)

    stats = load(sys.argv[1])
    field = sys.argv[2]

    if field == "throughput":
        print(f"{stats['throughput']:.1f}")
    elif field == "error_pct":
        total = stats["sampleCount"]
        print(f"{100 * stats['errorCount'] / total:.2f}" if total else "0.00")
    elif field == "mean_ms":
        print(f"{stats['meanResTime']:.1f}")
    else:
        print(f"unknown field: {field}", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    main()
