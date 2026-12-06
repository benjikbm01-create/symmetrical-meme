# Asset progress tracker

One row per external asset (registry id), in the order of `docs/assets/ASSET_MASTER_LIST.md`. The workflow and the
tools behind each column are in `docs/assets/INTEGRATION_GUIDE.md`; the delivery rules are in
`docs/assets/TECHNICAL_STANDARDS.md`. Spoiler assets are **not** listed here: they are tracked in
`docs/spoilers/assets/` with a spoiler banner and appear in this file only as one count line per batch.

## Legend

| Column | Meaning | Filled when |
|---|---|---|
| id | registry id (`starhaven:<name>`), exactly as in the manifest | the entry is in a manifest fragment |
| batch | batch name (`b<NN>_<category>`, spoiler batches `s<NN>`) | `make_batch.py` wrote the bundle |
| spec | ✅ = spec section exists and `build_manifest.py --check` passes for the id | step 1 |
| delivered | date the files were placed in `incoming/<batch>/`, or `—` | step 3 |
| validated | ✅ = `validate_delivery.py` passed with 0 errors; ❌ = report has errors (link the revision request) | step 4 |
| integrated | ✅ = installed in `src/main/resources` (and registered in `art_src/external_assets.json`); 🛠 = staged only | steps 5–6 |
| screenshots | path of the in-game screenshot set (`docs/screenshots/...`), or `—` | step 8 |
| revisions | `_r2`, `_r3` … with a few words on what changed; empty if the first delivery was accepted | step 9 |

Status symbols: ✅ done, 🛠 in progress or planned, ❌ rejected or failed, `—` not started.
Record real dates (YYYY-MM-DD). A row is finished only when every column up to "screenshots" is ✅ or filled.

## Tracker

| id | batch | spec | delivered | validated | integrated | screenshots | revisions |
|---|---|---|---|---|---|---|---|
| `starhaven:<id>` | `b01_<category>` | — | — | — | — | — | |

## Spoiler batches (counts only)

| batch | assets | delivered | validated | integrated |
|---|---|---|---|---|
| `s01` | 0 | — | — | — |

## Log

Dated notes about decisions that affect several assets (budget exceptions, format changes, rejected approaches).

- YYYY-MM-DD: …
