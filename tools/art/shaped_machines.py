"""Blocks whose blockstates and item models belong to tools/art/generate_machine_models.py (Stage 7 shaped models).

The older generators still draw their Stage 1-6 textures and cube models (kept for their contact sheets), but must not
write these blockstates or item models, or a rerun would bring the plain cubes back.
"""
SHAPED = frozenset({'battery_bank', 'oxygen_generator', 'fusion_reactor', 'wind_turbine', 'fabricator'})
