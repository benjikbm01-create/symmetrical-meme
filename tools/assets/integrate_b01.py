#!/usr/bin/env python3
"""Batch b01_pilot_machines (the five pilot machines): kept so the documented command still works — the integration
itself is ``tools/assets/integrate_batch.py b01_pilot_machines`` (docs/assets/INTEGRATION_GUIDE.md, step 5).

    python3 tools/assets/integrate_b01.py [incoming/b01_pilot_machines] [--install]
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import integrate_batch  # noqa: E402

if __name__ == '__main__':
    sys.exit(integrate_batch.main(['b01_pilot_machines', *sys.argv[1:]]))
