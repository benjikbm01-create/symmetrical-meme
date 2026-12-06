"""Generator protection for externally authored assets (docs/assets/INTEGRATION_GUIDE.md, "Generator protection").

Starhaven's art and data generators (tools/art, tools/data) regenerate models, textures, blockstates and Java geometry
every time they run. Once an asset made outside the repository (by the external asset author, through incoming/<batch>/
and tools/assets/import_bbmodel.py) replaces a generated file, a rerun of the old generator must not bring the
generated version back. Every path listed in ``art_src/external_assets.json`` is therefore owned by its external asset:

* importing this module (pixelkit.py and every generator that does not import pixelkit do so) installs the guard once
  per process;
* any write to a protected path is skipped with a printed ``[external]`` note: ``open()`` in a writing mode (builtins,
  io and pathlib), ``PIL.Image.Image.save``, ``os.remove``/``os.unlink``, ``os.replace``/``os.rename`` onto it;
* a registry entry ending in ``/`` protects everything below that directory;
* the generator carries on with every other file; a summary of skipped writes is printed when the process exits.

``STARHAVEN_EXTERNAL_ASSETS=<file>`` points at another registry (the self-tests use it). Setting
``STARHAVEN_ALLOW_EXTERNAL_OVERWRITE=1`` switches the guard off for one run: only for deliberately rolling an asset
back to its generated version (then remove its registry entry in the same commit).
"""
import atexit
import builtins
import io
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
DEFAULT_REGISTRY = os.path.join(ROOT, 'art_src', 'external_assets.json')
_MARK = '_starhaven_external_guard'

_files = {}       # absolute path -> owning asset id
_dirs = []        # (absolute dir path with trailing separator, owning asset id)
skipped = []      # (relative path, asset id, operation) for this process


def registry_path():
    return os.environ.get('STARHAVEN_EXTERNAL_ASSETS') or DEFAULT_REGISTRY


def load(path=None):
    """(Re)reads the registry. Entries: {"id": ..., "paths": [repo-relative paths, '/'-suffixed = directory]}."""
    _files.clear()
    _dirs.clear()
    path = path or registry_path()
    if not os.path.exists(path):
        return
    with io.open(path, encoding='utf-8') as fh:
        data = json.load(fh)
    for entry in data.get('assets', []):
        owner = entry.get('id', '?')
        for p in entry.get('paths', []):
            full = os.path.normpath(os.path.join(ROOT, p))
            if p.endswith('/'):
                _dirs.append((full + os.sep, owner))
            else:
                _files[full] = owner


def owner_of(path):
    """The external asset id owning ``path``, or None."""
    try:
        full = os.path.normpath(os.path.abspath(os.fspath(path)))
    except TypeError:
        return None
    if full in _files:
        return _files[full]
    for d, owner in _dirs:
        if full.startswith(d):
            return owner
    return None


def _note(path, owner, op):
    rel = os.path.relpath(os.path.abspath(os.fspath(path)), ROOT)
    skipped.append((rel, owner, op))
    print(f'[external] skipped {op} of {rel} (owned by external asset {owner}; art_src/external_assets.json)')


def _writing(mode):
    return any(c in mode for c in 'wax+')


def _wrap_open(orig):
    def guarded_open(file, mode='r', *args, **kwargs):
        if isinstance(file, (str, bytes, os.PathLike)) and _writing(mode):
            owner = owner_of(file)
            if owner:
                _note(file, owner, 'write')
                return orig(os.devnull, mode.replace('x', 'w').replace('r+', 'w').replace('a+', 'a'), *args, **kwargs)
        return orig(file, mode, *args, **kwargs)
    guarded_open.__wrapped__ = orig
    return guarded_open


def _wrap_remove(orig, op):
    def guarded(path, *args, **kwargs):
        owner = owner_of(path)
        if owner:
            _note(path, owner, op)
            return None
        return orig(path, *args, **kwargs)
    guarded.__wrapped__ = orig
    return guarded


def _wrap_move(orig, op):
    def guarded(src, dst, *args, **kwargs):
        owner = owner_of(dst)
        if owner:
            _note(dst, owner, op)
            return None
        return orig(src, dst, *args, **kwargs)
    guarded.__wrapped__ = orig
    return guarded


def _summary():
    if skipped:
        owners = sorted({o for _, o, _ in skipped})
        print(f'[external] {len(skipped)} write(s) to externally owned files skipped ({", ".join(owners)})')


def install():
    """Installs the guard once per process (idempotent, also when loaded under two module names)."""
    if getattr(builtins, _MARK, False):
        return
    if os.environ.get('STARHAVEN_ALLOW_EXTERNAL_OVERWRITE') == '1':
        print('[external] STARHAVEN_ALLOW_EXTERNAL_OVERWRITE=1: externally owned files are NOT protected in this run')
        setattr(builtins, _MARK, True)
        return
    load()
    guarded_open = _wrap_open(builtins.open)
    builtins.open = guarded_open
    io.open = guarded_open
    os.remove = _wrap_remove(os.remove, 'delete')
    os.unlink = _wrap_remove(os.unlink, 'delete')
    os.replace = _wrap_move(os.replace, 'replace')
    os.rename = _wrap_move(os.rename, 'rename')
    try:
        from PIL import Image
        orig_save = Image.Image.save

        def guarded_save(self, fp, *args, **kwargs):
            if isinstance(fp, (str, bytes, os.PathLike)):
                owner = owner_of(fp)
                if owner:
                    _note(fp, owner, 'image save')
                    return None
            return orig_save(self, fp, *args, **kwargs)
        guarded_save.__wrapped__ = orig_save
        Image.Image.save = guarded_save
    except ImportError:
        pass
    atexit.register(_summary)
    setattr(builtins, _MARK, True)


install()
