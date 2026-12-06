"""Shim so tools/data generators can ``import external_guard``: loads tools/art/external_guard.py, which skips every
write to a file owned by an externally authored asset (art_src/external_assets.json; docs/assets/INTEGRATION_GUIDE.md).
"""
import importlib.util
import os
import sys

_path = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'art', 'external_guard.py')
_spec = importlib.util.spec_from_file_location('starhaven_art_external_guard', _path)
_mod = importlib.util.module_from_spec(_spec)
sys.modules['starhaven_art_external_guard'] = _mod
_spec.loader.exec_module(_mod)

owner_of = _mod.owner_of
skipped = _mod.skipped
