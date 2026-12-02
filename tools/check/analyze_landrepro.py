#!/usr/bin/env python3
"""Per-scenario client-vs-server error of a landing repro client log (build/landrepro-results/<label>/client.log).

    python3 tools/check/analyze_landrepro.py build/landrepro-results/baseline/client.log ...

The server position comes from the probe the server sends every tick, so it is one network trip old: while the ship
moves, a small error (one or two ticks of movement) is expected; once both sides say LANDED it must be ~0.
"""
import math
import re
import sys

LINE = re.compile(r"\[landcli\] ct=(\d+) (\w+) (\w+) pos (\S+) (\S+) (\S+) .* srv st=(-?\d+) (\w+) (\S+) (\S+) (\S+) ctrl")

for path in sys.argv[1:]:
    print("==", path)
    stats = {}
    for line in open(path, errors="replace"):
        m = LINE.search(line)
        if not m:
            continue
        _, scenario, state, x, y, z, _, sstate, sx, sy, sz = m.groups()
        if sx == "?" or state == "FLYING":
            continue
        err = math.dist((float(x), float(y), float(z)), (float(sx), float(sy), float(sz)))
        s = stats.setdefault(scenario, {"descent": 0.0, "landed": 0.0, "bad": 0})
        if state == "DESCENDING":
            s["descent"] = max(s["descent"], err)
        elif state == "LANDED" and sstate == "LANDED":
            s["landed"] = max(s["landed"], err)
            if err > 0.5:
                s["bad"] += 1
    for name, s in stats.items():
        print(f"  {name:6s} max error while descending {s['descent']:7.2f}   after landing {s['landed']:7.2f}"
              f"   landed ticks more than 0.5 off: {s['bad']}")
