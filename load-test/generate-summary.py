#!/usr/bin/env python3
import glob
import json
import os
import re
import sys


def main() -> None:
    if len(sys.argv) < 2:
        print(f"usage: {sys.argv[0]} <results_root>", file=sys.stderr)
        sys.exit(1)

    root = sys.argv[1]
    version = os.environ.get("VERSION", "unknown")
    run_id = os.path.basename(root.rstrip("/"))

    lines = [
        f"# Load test run {run_id}",
        "",
        f"Version: {version}",
        "",
        "| Phase | TPS | Threads | Loops | Total | Avg ms | p95 | p99 | Max | Throughput | Errors |",
        "|-------|-----|---------|-------|-------|--------|-----|-----|-----|------------|--------|",
    ]

    for stats_path in sorted(glob.glob(os.path.join(root, "phase-*/statistics.json"))):
        phase_dir = os.path.dirname(stats_path)
        phase = os.path.basename(phase_dir)
        with open(stats_path) as f:
            data = json.load(f)
        total = data.get("Total", data.get("POST /api/v1/charge", {}))

        tps = re.search(r"tps(\d+)", phase)
        tps = tps.group(1) if tps else "?"

        threads = loops = total_req = "?"
        meta_path = os.path.join(phase_dir, "meta.txt")
        if os.path.exists(meta_path):
            with open(meta_path) as meta:
                parts = meta.read().strip().split()
            for part in parts:
                key, _, val = part.partition("=")
                if key == "threads":
                    threads = val
                elif key == "loops":
                    loops = val
                elif key == "total":
                    total_req = val

        lines.append(
            f"| {phase} | {tps} | {threads} | {loops} | {total_req} | "
            f"{total.get('meanResTime', 0):.1f} | {total.get('pct2ResTime', 0):.1f} | "
            f"{total.get('pct3ResTime', 0):.1f} | {total.get('maxResTime', 0):.1f} | "
            f"{total.get('throughput', 0):.1f}/s | {total.get('errorPct', 0):.2f}% |"
        )

    summary_path = os.path.join(root, "summary.md")
    content = "\n".join(lines) + "\n"
    with open(summary_path, "w") as f:
        f.write(content)
    print(content)


if __name__ == "__main__":
    main()
