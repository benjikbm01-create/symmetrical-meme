"""Stage 7A mix review (docs/AUDIO.md): EBU R128 loudness of every repetitive sound vs. the music, at the volume the
game plays it (update the volumes here when the code changes them). Usage: python3 tools/audio/mix_review.py"""
import os, re, subprocess, sys, math, json
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
S = os.path.join(ROOT, 'src/main/resources/assets/starhaven/sounds')

def lufs(path):
    # loop short files 8x so the 400 ms gating has material (loops are exact circular signals)
    out = subprocess.run(['ffmpeg', '-hide_banner', '-nostats', '-stream_loop', '7', '-i', path, '-af', 'ebur128=peak=true',
                          '-f', 'null', '-'], capture_output=True, text=True).stderr
    m = re.findall(r'I:\s+(-?[\d.]+) LUFS', out)
    p = re.findall(r'Peak:\s+(-?[\d.]+) dBFS', out)
    return float(m[-1]) if m else float('nan'), float(p[-1]) if p else float('nan')

# (label, file, client volume as played (max), how it repeats)
ROWS = [
    # music reference
    ('music: Safe Harbour', 'music/safe_harbour.ogg', 1.0, 'music'),
    ('music: Tranquility', 'music/tranquility.ogg', 1.0, 'music'),
    ('music: Hearth of Stars', 'music/hearth_of_stars.ogg', 1.0, 'music'),
    ('music: Light Years', 'music/light_years.ogg', 1.0, 'music'),
    # machinery (repetitive)
    ('oxygen.generator loop (OxygenCues)', 'sfx/oxygen/generator.ogg', 0.6, 'loop, up to 3'),
    ('machine_hum (server, every 3-5 s)', 'sfx/machine_hum.ogg', 0.4, 'one-shot every 60-100 t'),
    ('charging (dock, every 5 s)', 'sfx/charging.ogg', 0.3, 'one-shot every 100 t'),
    ('rover.charge (pad, every 3 s)', 'sfx/rover_charge.ogg', 0.4, 'one-shot every 60 t'),
    ('drill.asteroid (Deep Drill, every 2 s)', 'sfx/drill_asteroid.ogg', 0.4, 'one-shot every 40 t'),
    ('machine.extractor', 'sfx/machine_extractor.ogg', 0.4, 'per water unit, 1 in 4'),
    # vehicles
    ('ship.engine_idle (crewed, in cabin)', 'sfx/ship/engine_idle.ogg', 0.45 * 0.6, 'loop'),
    ('ship.engine_idle (crewed, outside)', 'sfx/ship/engine_idle.ogg', 0.45, 'loop'),
    ('ship.thrust (full, in cabin)', 'sfx/ship/thrust.ogg', 1.0 * 0.6, 'loop'),
    ('ship.hover (in cabin)', 'sfx/ship/hover.ogg', 0.55 * 0.6, 'loop'),
    ('engine_roar (server, every 2 s, cruise)', 'sfx/engine_roar.ogg', 0.6, 'one-shot every 40 t'),
    ('rover.motor loop (driver)', 'sfx/rover_motor.ogg', 0.48, 'one-shot per 2 s'),
    ('rover.wheels (full speed)', 'sfx/vehicle/rover_wheels.ogg', 0.55, 'loop'),
    ('exosuit.jets (every 20 t)', 'sfx/exosuit_jets.ogg', 0.45, 'one-shot every 20 t'),
    ('exosuit.drill loop', 'sfx/exosuit_drill.ogg', 0.55, 'loop'),
    ('submarine.motor (full)', 'sfx/submarine_motor.ogg', 0.7, 'loop'),
    ('submarine.water (full)', 'sfx/vehicle/submarine_water.ogg', 0.7, 'loop'),
    ('drive.interstellar (Odyssey)', 'sfx/drive/interstellar.ogg', 0.6, 'loop for the journey'),
    # Odyssey rooms
    ('odyssey.reactor (engineering)', 'sfx/odyssey/reactor.ogg', 0.85, 'room loop'),
    ('odyssey.life_support', 'sfx/odyssey/life_support.ogg', 0.7, 'room loop'),
    ('odyssey.hangar_field', 'sfx/odyssey/hangar_field.ogg', 0.7, 'room loop'),
    ('odyssey.bridge', 'sfx/odyssey/bridge.ogg', 0.65, 'room loop'),
    ('odyssey.ventilation (corridor)', 'sfx/odyssey/ventilation.ogg', 0.55, 'room loop'),
    ('odyssey.room_tone (quarters)', 'sfx/odyssey/room_tone.ogg', 0.7, 'room loop'),
    ('odyssey.engine_deep (hull bed)', 'sfx/odyssey/engine_deep.ogg', 0.45, 'bed, whole ship'),
    # ambience beds
    ('ambient.habitat (bed)', 'sfx/ambient/habitat.ogg', 0.55, 'bed'),
    ('ambient.suit (bed)', 'sfx/ambient/suit.ogg', 0.5, 'bed in vacuum'),
    ('ambient.mars_wind', 'sfx/ambient/mars_wind.ogg', 0.4, 'bed'),
    ('ambient.tempest', 'sfx/ambient/tempest.ogg', 0.55, 'bed'),
    ('ambient.infernum', 'sfx/ambient/infernum.ogg', 0.55, 'bed'),
    # warnings (must stay audible)
    ('oxygen_low', 'sfx/oxygen_low.ogg', 1.0, 'warning'),
    ('oxygen_critical', 'sfx/oxygen_critical.ogg', 1.0, 'warning'),
]
res = []
for label, f, vol, how in ROWS:
    path = os.path.join(S, f)
    if not os.path.isfile(path):
        print('missing', f); continue
    i, pk = lufs(path)
    eff = i + 20 * math.log10(vol)
    res.append((label, f, i, vol, eff, how))
    print(f'{label:42s} {i:7.1f} LUFS  vol {vol:4.2f}  as played {eff:7.1f}  {how}', flush=True)

