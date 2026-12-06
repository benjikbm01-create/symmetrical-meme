#!/usr/bin/env python3
"""The Odyssey's walkable interior (Stage 6, workstream O-art): one design, authored as data, four outputs.

Run:  python3 tools/art/generate_odyssey.py

From the room plan below this script
  1. voxelises the whole two-deck interior (hull, decks, partitions, doors, stairs, lifts, windows, furniture, machines,
     signs, lights) into a palette + run-length resource the game builds slice by slice:
     src/main/resources/data/starhaven/odyssey/interior.gz,
  2. writes src/main/java/com/starhaven/odyssey/OdysseyLayout.java (size, decks, anchors, rooms, berths, bays) from the
     same data, so the deck map, the systems and the docs can never drift from what is built,
  3. renders the deck plans docs/art/odyssey_deck_lower.png and odyssey_deck_upper.png, and the in-game deck-map
     textures (assets/starhaven/textures/gui/odyssey_deck_0.png / _1.png),
  4. checks the design: every anchor cell is air or the expected block, every room is reachable on foot from BOARDING
     (lifts count as links), every bay has open sky above its pad, berth count 8-12.

Coordinates are local to the interior cell origin (VesselRecord.cellOrigin(), world y 64): x across the ship (0 = the
starboard wall), z along it (0 = the bow), y up from the lower deck floor (y 0). The lower deck stands on y 0 (rooms
y 1-6), the upper deck on the y 7 deck (rooms y 8-13) under the y 14 roof; the bridge rises to y 16, the observation
dome to y 18, and the hangar and engineering are open through both decks.

Design: an original layout. Living and command forward and up (bridge, navigation, communications, laboratory, medical
bay, the observation lounge at the heart of the ship, crew berths along both hangar galleries, the common room and
galley aft); industry aft and down (embarkation and airlocks under the bridge, cargo, workshop, hydroponics, life
support, the vehicle bay and the two-deck hangar with its open field roof, fuel storage, hangar stores, the reactor and
two-deck engineering at the stern).
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import gzip
import os
import sys
from collections import deque

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
DATA_OUT = os.path.join(ROOT, 'src/main/resources/data/starhaven/odyssey/interior.gz')
JAVA_OUT = os.path.join(ROOT, 'src/main/java/com/starhaven/odyssey/OdysseyLayout.java')
GUI_OUT = os.path.join(ROOT, 'src/main/resources/assets/starhaven/textures/gui')
DOC = os.path.join(ROOT, 'docs/art')

W, H, L = 63, 19, 120          # x across, y up, z along
CX = 31                         # centreline
LOWER, UPPER = 0, 7             # deck floor y
ROOF = 14
DECK_FLOOR_Y = (LOWER, UPPER)


# ============================================================================================ blocks

def st(block, **props):
    if not props:
        return block if ':' in block else 'starhaven:' + block
    b = block if ':' in block else 'starhaven:' + block
    return b + '[' + ','.join(f'{k}={v}' for k, v in sorted(props.items())) + ']'


def hull(style='panel'):
    return st('odyssey_hull', style=style)


def deck(style='plating'):
    return st('odyssey_deck', style=style)


AIR = 'minecraft:air'
VIEW = st('odyssey_viewport')
WINDOW = VIEW
FIELD = st('odyssey_hangar_field')
PANEL = st('odyssey_wall_panel')
PANEL_DARK = st('odyssey_wall_panel_dark')
WAINSCOT = st('odyssey_wainscot')
FRAME = st('odyssey_frame')
VENT = st('odyssey_vent')
CEIL_LIGHT = st('odyssey_ceiling_light')
TANK = st('odyssey_tank')
GRATE = st('odyssey_floor_grate')
ELEVATOR = st('habitat_elevator')
TABLE = st('table')
HYDRO = st('hydroponic_tray')
BATTERY_BANK = st('battery_bank')
LANDING_LIGHT = st('landing_light')
CHARGING = st('vehicle_charging_pad', lit='false')
GLOW = st('vessel_light')                 # protected, lit on every face: drive manifolds, exhaust rings, the reactor
CORE = st('landing_light')                # cyan glow: drive and reactor cores (sealed inside glass)


def facing(block, f, **props):
    return st(block, facing=f, **props)


def machine(block, f):
    return st(block, facing=f, lit='false')


def beam(axis='y'):
    return st('odyssey_beam', axis=axis)


def conduit(axis='y'):
    return st('odyssey_conduit', axis=axis)


def stairs(f):
    return st('minecraft:smooth_quartz_stairs', facing=f, half='bottom', shape='straight', waterlogged='false')


OPP = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}


# ============================================================================================ the grid

class Ship:
    def __init__(self):
        self.v = [[[None] * L for _ in range(H)] for _ in range(W)]
        self.anchors = {}         # name -> (x, y, z, facing)
        self.lists = {k: [] for k in ('AIRLOCKS', 'POWER_TAPS', 'OXYGEN_TAPS', 'DECK_MAPS', 'STATUS_DISPLAYS',
                                      'VEHICLE_PADS')}
        self.bays = []            # (number, port anchor, maxWidth, pad anchor)
        self.berths = []          # (number, bunk, locker, plaque)
        self.rooms = []           # (id, deck, x0, z0, x1, z1, colour)
        self.lifts = []           # (x, z): pad on y 0 and y 7
        self.reserved = {}        # (x, y, z) -> expected block (None = air) for anchor checks

    def get(self, x, y, z):
        if 0 <= x < W and 0 <= y < H and 0 <= z < L:
            return self.v[x][y][z]
        return None

    def set(self, x, y, z, b):
        assert 0 <= x < W and 0 <= y < H and 0 <= z < L, (x, y, z)
        if (x, y, z) in self.reserved and b != self.reserved[(x, y, z)]:
            return
        self.v[x][y][z] = b

    def fill(self, x0, y0, z0, x1, y1, z1, b):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.set(x, y, z, b)

    def anchor(self, name, x, y, z, f='north', expect=None, lst=None):
        """An O-sys anchor (left as air unless ``expect`` names the block placed here). ``f`` is the side the block's front shows."""
        if lst:
            self.lists[lst].append((x, y, z, f))
        else:
            self.anchors[name] = (x, y, z, f)
        self.v[x][y][z] = expect if expect else AIR
        self.reserved[(x, y, z)] = expect if expect else AIR


S = Ship()


def half_width(z):
    """Half-width of the hull (wall included) at z: a stepped bow, a straight midship, a narrower engine section."""
    if z <= 5:
        return 10
    if z <= 11:
        return 15
    if z <= 17:
        return 21
    if z <= 23:
        return 27
    if z <= 111:
        return 31
    return 28


def inside(x, z):
    return 0 <= z < L and abs(x - CX) <= half_width(z)


def outer_wall(x, z):
    if not inside(x, z):
        return False
    if z == 0 or z == L - 1:
        return True
    return any(not inside(x + dx, z + dz) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))


def forward_face(x, z):
    """An outer wall cell that faces the bow (a terrace front of the stepped nose)."""
    return outer_wall(x, z) and (z == 0 or not inside(x, z - 1))


def dome_top(x):
    """Observation dome: stepped vault height over the lounge by distance from the centreline."""
    dx = abs(x - CX)
    return 18 if dx <= 18 else (17 if dx <= 23 else (16 if dx <= 27 else 15))


def roof_y(x, z):
    if 1 <= z <= 16:
        return 16                       # bridge
    if 46 <= z <= 57:
        return dome_top(x)              # observation dome
    return ROOF


# ---------------------------------------------------------------- zones
WELL = (15, 59, 47, 90)                 # hangar well interior (x0, z0, x1, z1), open through both decks
ENG = (7, 106, 55, 117)                 # engineering hall open through both decks (catwalks around it at y 7)
STAIR = (23, 25, 19, 25)                # forward stair (x0, x1, z0, z1): rises bow -> stern along the hall's wall


def open_through(x, z):
    """Cells where the y 7 deck is absent (hangar well, engineering hall, the forward stairwell)."""
    if WELL[0] <= x <= WELL[2] and WELL[1] <= z <= WELL[3]:
        return True
    if ENG[0] <= x <= ENG[2] and ENG[1] <= z <= ENG[3]:
        return True
    if STAIR[0] <= x <= STAIR[1] and STAIR[2] <= z <= STAIR[3]:
        return True
    return False


def build_shell():
    for x in range(W):
        for z in range(L):
            if not inside(x, z):
                continue
            ry = roof_y(x, z)
            wall = outer_wall(x, z)
            for y in range(0, ry + 1):
                if wall:
                    if y in (0, 7, ry):
                        b = hull('panel')
                    elif z % 6 == 0:
                        b = hull('rib')
                    else:
                        b = hull('trim' if y in (1, 8) else 'panel')
                    S.v[x][y][z] = b
                elif y == 0:
                    S.v[x][y][z] = deck('plating')
                elif y == 7:
                    S.v[x][y][z] = None if open_through(x, z) else deck('plating')
                elif y == ry:
                    S.v[x][y][z] = hull('ceiling')
    # roof lights for the upper deck: a regular grid
    for x in range(W):
        for z in range(L):
            if inside(x, z) and not outer_wall(x, z):
                ry = roof_y(x, z)
                if (x - CX) % 4 == 0 and z % 4 == 2 and S.v[x][ry][z] == hull('ceiling'):
                    S.v[x][ry][z] = hull('light')
    # hangar field over the well
    for x in range(WELL[0], WELL[2] + 1):
        for z in range(WELL[1], WELL[3] + 1):
            S.v[x][ROOF][z] = FIELD


def hull_windows(z0, z1, ys, side=None):
    """A band of viewport glass in the outer hull walls (both sides unless ``side`` is 'starboard'/'port'),
    keeping the ribs at z % 6 == 0 as mullions."""
    for z in range(z0, z1 + 1):
        if z % 6 == 0:
            continue
        for x in range(W):
            if not outer_wall(x, z) or forward_face(x, z):
                continue
            if side == 'starboard' and x > CX or side == 'port' and x < CX:
                continue
            if (x == 0 or x == W - 1 or not inside(x - 1, z) or not inside(x + 1, z)):
                for y in ys:
                    S.set(x, y, z, VIEW)


def lower_lights(x0, z0, x1, z1, step=3, top='light'):
    """Ceiling lights of a lower-deck room, set into the y 7 deck (their top face matches the room above)."""
    for x in range(x0 + 1, x1, step):
        for z in range(z0 + 1, z1, step):
            if S.get(x, 7, z) and S.get(x, 7, z).startswith('starhaven:odyssey_deck'):
                S.v[x][7][z] = deck(top)


def upper_floor(x0, z0, x1, z1, style):
    """Restyle the upper floor of a rectangle (lights below keep their matching light style)."""
    light = {'tile': 'light_tile', 'carpet': 'light_carpet'}.get(style, 'light')
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b = S.get(x, 7, z)
            if b is None or not b.startswith('starhaven:odyssey_deck') or 'guide' in b:
                continue
            S.v[x][7][z] = deck(light if 'light' in b else style)


def lower_floor(x0, z0, x1, z1, style):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b = S.get(x, 0, z)
            if b is not None and b.startswith('starhaven:odyssey_deck') and 'guide' not in b:
                S.v[x][0][z] = deck(style)


def beams_across(x0, z0, x1, z1, d, every=6, offset=0):
    """Ceiling beams running across a room (along x) every few blocks: the rhythm of the ship's frames."""
    y = 6 if d == 0 else 13
    for z in range(z0, z1 + 1):
        if (z - offset) % every:
            continue
        for x in range(x0, x1 + 1):
            if S.get(x, y, z) is None:
                S.set(x, y, z, beam('x'))


def beams_along(x, z0, z1, d):
    y = 6 if d == 0 else 13
    for z in range(z0, z1 + 1):
        if S.get(x, y, z) is None:
            S.set(x, y, z, beam('z'))


def column(x, z, d, top=None):
    y0, y1 = deck_span(d)
    for y in range(y0, (top or y1) + 1):
        S.set(x, y, z, beam('y'))


def planter(x, z, d, plant='minecraft:azalea'):
    y = deck_span(d)[0]
    S.set(x, y, z, st('minecraft:moss_block'))
    S.set(x, y + 1, z, plant)


def pot(x, z, d, plant='fern'):
    S.set(x, deck_span(d)[0], z, st('minecraft:potted_' + plant))


# ---------------------------------------------------------------- partitions and doors

def deck_span(deck_index):
    return (1, 6) if deck_index == 0 else (8, 13)


def partition(kind, level, z=None):
    """Wall block for row ``level`` (0 = floor row) of a partition: wainscot, panels, a dark top band."""
    if kind == 'glass':
        if level == 0:
            return WAINSCOT
        if level == 5:
            return PANEL
        return VIEW if 1 <= level <= 3 else PANEL
    if kind == 'industrial':
        return WAINSCOT if level == 0 else PANEL_DARK
    return WAINSCOT if level == 0 else (VENT if level == 5 and z is not None and z % 6 == 3 else PANEL)


def wall_x(x, z0, z1, d, kind='living', pilasters=True):
    """Partition along z at column x on deck d (1 block thick, ordinary decor blocks), beams every 6 blocks."""
    y0, y1 = deck_span(d)
    for z in range(z0, z1 + 1):
        if not inside(x, z) or outer_wall(x, z):
            continue
        for y in range(y0, y1 + 1):
            b = partition(kind, y - y0, z)
            if pilasters and z % 6 == 0 and kind != 'glass':
                b = beam('y')
            S.set(x, y, z, b)


def wall_z(z, x0, x1, d, kind='living', pilasters=True):
    y0, y1 = deck_span(d)
    for x in range(x0, x1 + 1):
        if not inside(x, z) or outer_wall(x, z):
            continue
        for y in range(y0, y1 + 1):
            b = partition(kind, y - y0, x)
            if pilasters and (x - CX) % 6 == 3 and kind != 'glass':
                b = beam('y')
            S.set(x, y, z, b)


def door_x(x, zc, d, width=3, height=3, sign=None, sign_side=None):
    """Doorway through a partition at column x centred on zc, framed; optional room sign beside it."""
    y0 = deck_span(d)[0]
    half = width // 2
    for z in range(zc - half, zc - half + width):
        for y in range(y0, y0 + height):
            S.set(x, y, z, AIR)
    for y in range(y0, y0 + height + 1):
        S.set(x, y, zc - half - 1, FRAME)
        S.set(x, y, zc - half + width, FRAME)
    for z in range(zc - half - 1, zc - half + width + 1):
        S.set(x, y0 + height, z, FRAME)
    if sign:
        for side, f in ((x - 1, 'west'), (x + 1, 'east')):
            if sign_side in (None, f):
                S.set(side, y0 + 2, zc - half - 2, st('odyssey_sign', facing=f, room=sign))


def door_z(z, xc, d, width=3, height=3, sign=None, sign_side=None):
    y0 = deck_span(d)[0]
    half = width // 2
    for x in range(xc - half, xc - half + width):
        for y in range(y0, y0 + height):
            S.set(x, y, z, AIR)
    for y in range(y0, y0 + height + 1):
        S.set(xc - half - 1, y, z, FRAME)
        S.set(xc - half + width, y, z, FRAME)
    for x in range(xc - half - 1, xc - half + width + 1):
        S.set(x, y0 + height, z, FRAME)
    if sign:
        for side, f in ((z - 1, 'north'), (z + 1, 'south')):
            if sign_side in (None, f):
                S.set(xc - half - 2, y0 + 2, side, st('odyssey_sign', facing=f, room=sign))


def sign_at(x, y, z, f, room):
    S.set(x, y, z, st('odyssey_sign', facing=f, room=room))


def arrow_at(x, y, z, f, arrow):
    S.set(x, y, z, st('odyssey_arrow_sign', facing=f, arrow=arrow))


def room(rid, d, x0, z0, x1, z1, colour):
    S.rooms.append((rid, d, x0, z0, x1, z1, colour))


def lift(x, z):
    """An Elevator Pad column: a pad standing on the lower floor (y 1) and one on the upper deck (y 8). The decks under
    them stay protected, so taking up a pad never opens a hole."""
    if (x, z) not in S.lifts:
        S.lifts.append((x, z))
    for y, b in ((1, ELEVATOR), (8, ELEVATOR)):
        S.v[x][y][z] = b
        S.reserved[(x, y, z)] = b
    for y in (2, 3, 9, 10):
        S.v[x][y][z] = AIR
        S.reserved[(x, y, z)] = AIR


def deck_map(x, y, z, f):
    S.lists['DECK_MAPS'].append((x, y, z, f))
    S.set(x, y, z, facing('deck_map_terminal', f))
    S.reserved[(x, y, z)] = facing('deck_map_terminal', f)


def status_display(x, y, z, f):
    S.lists['STATUS_DISPLAYS'].append((x, y, z, f))
    S.set(x, y, z, facing('status_display', f))
    S.reserved[(x, y, z)] = facing('status_display', f)


def strip(x, y, z, f):
    S.set(x, y, z, facing('odyssey_light_strip', f))


def lamp(x, y, z, f):
    S.set(x, y, z, facing('wall_lamp', f))


def chair(x, y, z, f):
    S.set(x, y, z, facing('chair', f))


def console(x, y, z, f):
    S.set(x, y, z, facing('odyssey_console', f))


def counter(x, y, z, f):
    S.set(x, y, z, facing('odyssey_counter', f))


def sofa(x, y, z, f):
    S.set(x, y, z, facing('odyssey_sofa', f))


def railing(x, y, z, f):
    S.set(x, y, z, st('odyssey_railing', facing=f))


def disc(cx, cz, r):
    return [(x, z) for x in range(int(cx - r) - 1, int(cx + r) + 2) for z in range(int(cz - r) - 1, int(cz + r) + 2)
            if (x - cx) ** 2 + (z - cz) ** 2 <= r * r]


# ============================================================================================ the plan

def plan():
    build_shell()
    lower_deck()
    upper_deck()
    # each deck is its own power/air grid: decorative conduits never touch the deck between them from below
    for x in range(W):
        for z in range(L):
            b = S.v[x][6][z]
            if b and 'odyssey_conduit' in b and S.v[x][7][z] and 'odyssey_deck' in S.v[x][7][z]:
                S.v[x][6][z] = beam('x') if 'axis=x' in b else (beam('z') if 'axis=z' in b else beam('y'))
    # make sure every lift column is clear above both pads
    for x, z in S.lifts:
        for y in (2, 3, 9, 10):
            S.v[x][y][z] = AIR


def lower_deck():
    # ---------------------------------------------------------------- 1. Embarkation & airlocks (z 1-16)
    room('embarkation', 0, 11, 1, 51, 16, 0x5aa0c8)
    wall_z(17, 0, 62, 0)
    door_z(17, CX, 0, width=5)
    lower_floor(11, 1, 51, 16, 'plating')
    lower_lights(11, 1, 51, 16, step=4)
    for x in range(W):
        for z in range(0, 18):
            if forward_face(x, z):
                for y in (2, 3, 4):
                    S.set(x, y, z, VIEW)
    # airlock vestibules on the terrace side walls: framed chambers, hazard aprons, the hatch at the end
    for hx, f, inward in ((10, 'east', 1), (52, 'west', -1)):
        S.anchor(None, hx, 1, 14, f, expect=facing('vessel_hatch', f), lst='AIRLOCKS')
        S.set(hx, 2, 14, facing('vessel_hatch', f))
        S.reserved[(hx, 2, 14)] = facing('vessel_hatch', f)
        for z in (12, 13, 15, 16):
            for y in (1, 2, 3):
                S.set(hx, y, z, hull('dark'))
        S.set(hx, 3, 14, hull('vent'))
        for d in range(1, 5):
            x = hx + inward * d
            for z in (12, 16):
                for y in range(1, 5):
                    S.set(x, y, z, PANEL_DARK if d < 4 else FRAME)
            S.set(x, 4, 13, FRAME if d == 4 else hull('dark'))
            S.set(x, 4, 15, FRAME if d == 4 else hull('dark'))
            S.set(x, 4, 14, FRAME if d == 4 else CEIL_LIGHT)
            for z in (13, 14, 15):
                S.set(x, 0, z, deck('hazard'))
        lamp(hx + inward, 3, 13, f)
        lamp(hx + inward, 3, 15, f)
        sign_at(hx + inward * 5, 4, 14, f, 'airlock')
    S.anchors['BOARDING'] = (CX, 1, 10, 'north')
    S.reserved[(CX, 1, 10)] = AIR
    S.reserved[(CX, 2, 10)] = AIR
    # boarding marker: a lit ring on the deck where you arrive
    for x, z in disc(CX, 10, 2.4):
        if (x - CX) ** 2 + (z - 10) ** 2 > 1.5:
            S.set(x, 0, z, deck('guide'))
    for z in range(13, 18):
        S.set(CX, 0, z, deck('guide'))
    # suit room: racks and lockers along the bow terraces, refill stations, benches
    for x in range(17, 22):
        S.set(x, 1, 7, facing('equipment_rack', 'south'))
    for x in range(41, 46):
        S.set(x, 1, 7, facing('equipment_rack', 'south'))
    for z in (2, 3, 4):
        S.set(22, 1, z, facing('locker', 'east'))
        S.set(22, 2, z, facing('locker', 'east'))
        S.set(40, 1, z, facing('locker', 'west'))
        S.set(40, 2, z, facing('locker', 'west'))
    S.set(24, 1, 1, machine('oxygen_refill_station', 'south'))
    S.set(38, 1, 1, machine('oxygen_refill_station', 'south'))
    for x in (27, 28, 34, 35):
        counter(x, 1, 1, 'south')
    deck_map(CX, 2, 1, 'south')
    sign_at(29, 3, 1, 'south', 'airlock')
    sign_at(33, 3, 1, 'south', 'hangar')
    for x in range(14, 18):
        sofa(x, 1, 10, 'south')
    for x in range(45, 49):
        sofa(x, 1, 10, 'south')
    status_display(CX - 3, 3, 16, 'north')
    status_display(CX + 3, 3, 16, 'north')
    for x in (12, 50):
        S.set(x, 1, 17 - 1, TANK)
    for x in (17, 45):
        column(x, 12, 0)
    beams_across(12, 2, 50, 16, 0, every=6, offset=2)

    # ---------------------------------------------------------------- 2. Cargo, central hall, workshop (z 18-28)
    room('cargo', 0, 5, 18, 21, 28, 0xc89a4a)
    room('central_hall', 0, 23, 18, 39, 28, 0x8fa4b8)
    room('workshop', 0, 41, 18, 57, 28, 0xd07a3a)
    wall_x(22, 18, 28, 0, 'industrial')
    wall_x(40, 18, 28, 0, 'industrial')
    wall_z(29, 0, 62, 0, 'industrial')
    door_x(22, 27, 0, width=3, sign='cargo', sign_side='east')
    door_x(40, 23, 0, width=3, sign='workshop', sign_side='west')
    lower_floor(5, 18, 21, 28, 'plating')
    lower_floor(41, 18, 57, 28, 'plating')
    lower_floor(23, 18, 39, 28, 'plating')
    # cargo: aisles of lockers two high and crates, a central aisle, labelled ends
    for z in (19, 20, 23, 24):
        for x in range(7, 21):
            if x in (13, 14):
                continue
            f = 'south' if z in (20, 24) else 'north'
            if z in (19, 23):
                f = 'north'
            S.set(x, 1, z, facing('locker', 'south' if z in (20, 24) else 'north'))
            S.set(x, 2, z, facing('locker', 'south' if z in (20, 24) else 'north'))
    for x in range(7, 13):
        for z in (27, 28):
            S.set(x, 1, z, st('minecraft:barrel', facing='up', open='false'))
    for x in (15, 17, 19):
        S.set(x, 1, 28, st('minecraft:chest', facing='north', type='single', waterlogged='false'))
    for z in (21, 25):
        for x in (7, 20):
            strip(x, 4, z, 'south')
    lower_lights(5, 18, 21, 28, step=3)
    sign_at(21, 3, 25, 'west', 'cargo')
    beams_across(5, 18, 21, 28, 0, every=6, offset=0)
    # workshop: two fabricators at a long bench, lab benches, a parts wall, a battery bank, worklights
    S.set(43, 1, 19, facing('fabricator', 'south'))
    S.set(48, 1, 19, facing('fabricator', 'south'))
    for x in (44, 45, 46, 47, 49, 50):
        counter(x, 1, 19, 'south')
    for x in range(52, 57):
        S.set(x, 1, 19, facing('locker', 'south'))
        S.set(x, 2, 19, facing('locker', 'south'))
    for z in range(22, 27):
        S.set(56, 1, z, facing('lab_bench', 'west'))
    for x in range(45, 51):
        S.set(x, 1, 24, TABLE)
    for x in (45, 47, 49):
        chair(x, 1, 25, 'north')
        chair(x + 1, 1, 23, 'south')
    S.set(42, 1, 28, BATTERY_BANK)
    S.set(43, 1, 28, BATTERY_BANK)
    S.set(56, 1, 28, facing('equipment_rack', 'west'))
    for x in (44, 49, 54):
        strip(x, 4, 18, 'south')
    status_display(41, 3, 26, 'east')
    lower_lights(41, 18, 57, 28, step=3)
    beams_across(41, 18, 57, 28, 0, every=6, offset=0)
    # central hall: the forward stair against the starboard wall (rises toward the stern), the lift, benches
    for i, z in enumerate(range(STAIR[2], STAIR[3] + 1)):
        y = 1 + i
        for x in range(STAIR[0], STAIR[1] + 1):
            S.set(x, y, z, stairs('south'))
            for yy in range(1, y):
                S.set(x, yy, z, PANEL_DARK)
    lift(36, 22)
    for z in (21, 23):
        column(35, z, 0)
        column(37, z, 0)
    deck_map(30, 2, 18, 'south')
    sign_at(33, 3, 18, 'south', 'elevator')
    arrow_at(34, 3, 18, 'south', 'up')
    for x in (30, 31, 32):
        sofa(x, 1, 28, 'north')
    pot(29, 28, 0, 'bamboo')
    pot(33, 28, 0, 'fern')
    for z in range(18, 29):
        S.set(CX, 0, z, deck('guide'))
    lower_lights(26, 18, 39, 28, step=4)

    # ---------------------------------------------------------------- 3. Hydroponics, corridor, life support (z 30-44)
    room('hydroponics', 0, 1, 30, 27, 44, 0x5cb85c)
    room('corridor_lower', 0, 29, 30, 33, 44, 0x8fa4b8)
    room('life_support', 0, 35, 30, 61, 44, 0x4a86d0)
    wall_x(28, 30, 44, 0, 'glass')
    wall_x(34, 30, 44, 0, 'glass')
    wall_z(45, 0, 62, 0, 'industrial')
    door_z(29, CX, 0, width=5)
    door_x(28, 37, 0, width=3, sign='hydroponics', sign_side='east')
    door_x(34, 37, 0, width=3, sign='life_support', sign_side='west')
    for z in range(30, 45):
        S.set(CX, 0, z, deck('guide'))
    lower_floor(1, 30, 27, 44, 'tile')
    lower_floor(35, 30, 61, 44, 'grate')
    # hydroponics: long rows of trays with ripe crops, grow lights over every row, reservoirs, a potting bench
    crops = ('minecraft:wheat[age=7]', 'minecraft:carrots[age=7]', 'minecraft:potatoes[age=7]', 'minecraft:beetroots[age=3]')
    for row, z in enumerate((32, 33, 36, 37, 40, 41)):
        for x in range(3, 26):
            if x in (9, 10, 18, 19):
                continue
            S.set(x, 1, z, HYDRO)
            S.set(x, 2, z, crops[(row // 2 + x // 9) % 4])
    for z in (32, 33, 36, 37, 40, 41):
        for x in range(4, 26, 3):
            if x in (10, 19):
                continue
            S.v[x][7][z] = deck('light_tile')
    for z in (31, 35, 39, 43):
        S.set(2, 1, z, TANK)
        S.set(2, 2, z, TANK)
    for x in range(4, 9):
        counter(x, 1, 44, 'north')
    S.set(12, 1, 44, facing('locker', 'north'))
    S.set(13, 1, 44, facing('locker', 'north'))
    S.set(26, 1, 44, facing('equipment_rack', 'north'))
    for z in (34, 38, 42):
        strip(1, 3, z, 'east')
    for x in range(3, 26):
        if x % 3 == 0:
            S.set(x, 6, 30, conduit('x'))
    status_display(27, 3, 31, 'west')
    beams_across(1, 30, 27, 44, 0, every=6, offset=0)
    # life support: oxygen generators on a raised plinth, reservoir tanks, storage, distributor, pressure displays
    S.anchor('LIFE_SUPPORT', 48, 1, 37, 'north')
    for x in range(45, 52):
        for z in (39, 40):
            S.set(x, 0, z, deck('hazard') if z == 40 else deck('grate'))
    for x in (40, 43, 53, 56):
        S.set(x, 1, 31, machine('oxygen_generator', 'south'))
        S.set(x, 2, 31, conduit('y'))
        S.set(x, 3, 31, conduit('y'))
    for x in range(37, 61, 2):
        S.set(x, 1, 44, st('large_oxygen_storage_tank', level=0))
        S.set(x, 2, 44, TANK)
        S.set(x + 1, 1, 44, TANK)
    for z in (33, 35, 41):
        for y in (1, 2, 3):
            S.set(60, y, z, TANK)
    for z in (33, 36, 39):
        S.set(36, 1, z, st('oxygen_storage_tank', level=0))
    S.set(48, 1, 35, machine('oxygen_distributor', 'south'))
    # the reservoir array: two rows of tall water tanks joined by conduits either side of the life-support core
    for x in (38, 42, 44, 52, 54, 59):
        for y in (1, 2, 3):
            S.set(x, y, 37, TANK)
        S.set(x, 4, 37, conduit('y'))
        S.set(x, 5, 37, conduit('y'))
    for x in range(39, 58):
        if S.get(x, 6, 37) is None:
            S.set(x, 6, 37, conduit('x'))
    for x in (46, 47, 49, 50):
        console(x, 1, 35, 'south')
    S.anchor(None, 40, 1, 37, 'east', lst='OXYGEN_TAPS')
    S.anchor(None, 57, 1, 37, 'west', lst='POWER_TAPS')
    status_display(47, 4, 30, 'south')
    status_display(49, 4, 30, 'south')
    for z in (33, 41):
        for x in range(37, 60):
            S.set(x, 6, z, conduit('x'))
    for x in (37, 59):
        for z in range(31, 44):
            S.set(x, 6, z, conduit('z'))
    lower_lights(35, 30, 61, 44, step=4)
    lower_lights(1, 30, 27, 44, step=6, top='light_tile')
    for z in range(31, 45, 4):
        lamp(33, 4, z, 'west')
        lamp(29, 4, z, 'east')

    # ---------------------------------------------------------------- 4. Vehicle bay, fuel storage, hangar stores (z 46-90)
    room('vehicle_bay', 0, 15, 46, 47, 57, 0xb8b04a)
    room('fuel', 0, 1, 46, 13, 90, 0xe0663a)
    room('hangar_prep', 0, 49, 46, 61, 90, 0x9a7ad0)
    wall_x(14, 46, 91, 0, 'industrial')
    wall_x(48, 46, 91, 0, 'industrial')
    door_z(45, CX, 0, width=5, sign='hangar', sign_side='north')
    door_x(14, 51, 0, width=3, sign='fuel', sign_side='east')
    door_x(48, 51, 0, width=3)
    door_x(14, 75, 0, width=5, sign='fuel', sign_side='east')
    door_x(48, 75, 0, width=5, sign='workshop', sign_side='west')
    lower_floor(15, 46, 47, 57, 'plating')
    lower_lights(15, 46, 47, 57, step=4)
    # vehicle pads: rover, exosuit, submersible, each a charging pad on a marked apron
    for i, x in enumerate((21, 31, 41)):
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                S.set(x + dx, 0, 51 + dz, deck('hazard') if max(abs(dx), abs(dz)) == 3 else deck('pad'))
        S.anchor(None, x, 1, 51, 'south', expect=CHARGING, lst='VEHICLE_PADS')
        lamp(x, 4, 46, 'south')
    S.set(CX, 1, 46, machine('garage_console', 'south'))
    deck_map(26, 2, 46, 'south')
    for x in (16, 17, 18, 44, 45, 46):
        S.set(x, 1, 46, facing('equipment_rack', 'south'))
    for x in (25, 37):
        S.set(x, 1, 46, machine('oxygen_refill_station', 'south'))
    beams_across(15, 46, 47, 57, 0, every=6, offset=0)
    # fuel storage: rows of fuel tanks (the inboard rows are in reach of bay 1's port)
    for z in range(48, 90):
        if z % 6 == 0 or 73 <= z <= 77 or 49 <= z <= 53:
            continue
        for x in (2, 3, 8, 9):
            S.set(x, 1, z, st('fuel_storage_tank', level=0))
            S.set(x, 2, z, st('fuel_storage_tank', level=0))
    lower_floor(1, 46, 13, 90, 'grate')
    for z in range(46, 91):
        S.set(11, 0, z, deck('guide'))
        S.set(5, 0, z, deck('hazard') if z % 6 == 0 else S.get(5, 0, z))
    for z in range(48, 91, 6):
        lamp(13, 4, z, 'west')
        lamp(1, 4, z, 'east')
    for z in (48, 66, 84):
        status_display(13, 3, z + 1, 'west')
    for z in range(46, 91, 6):
        for x in range(1, 14):
            S.set(x, 6, z, conduit('x'))
    lower_lights(1, 46, 13, 90, step=3)
    # hangar stores and prep: suit racks, refill stations, battery banks, lockers, a mess table
    lower_floor(49, 46, 61, 90, 'plating')
    for z in range(46, 91):
        S.set(51, 0, z, deck('guide'))
    for z in range(48, 72, 3):
        S.set(60, 1, z, facing('equipment_rack', 'west'))
        S.set(60, 1, z + 1, facing('locker', 'west'))
        S.set(60, 2, z + 1, facing('locker', 'west'))
    for z in (56, 62, 68):
        S.set(54, 1, z, machine('oxygen_refill_station', 'east'))
        S.set(53, 1, z, facing('odyssey_counter', 'east'))
    for z in range(79, 90):
        S.set(60, 1, z, BATTERY_BANK if z % 2 else facing('locker', 'west'))
        S.set(60, 2, z, BATTERY_BANK if z % 2 else facing('locker', 'west'))
    for z in (82, 86):
        S.set(55, 1, z, TABLE)
        S.set(56, 1, z, TABLE)
        chair(55, 1, z + 1, 'north')
        chair(56, 1, z - 1, 'south')
    S.anchor(None, 57, 1, 75, 'west', lst='POWER_TAPS')
    S.anchor(None, 57, 1, 77, 'west', lst='OXYGEN_TAPS')
    for z in range(48, 91, 6):
        lamp(61, 4, z, 'west')
        lamp(49, 4, z, 'east')
    lower_lights(49, 46, 61, 90, step=3)
    status_display(61, 3, 73, 'west')

    # ---------------------------------------------------------------- 5. The hangar (two decks high, open to space)
    room('hangar', 0, WELL[0], WELL[1], WELL[2], WELL[3], 0xe8c440)
    room('hangar', 1, WELL[0], WELL[1], WELL[2], WELL[3], 0xe8c440)
    for z in range(WELL[1], WELL[3] + 1):
        S.set(CX, 0, z, deck('guide'))

    def bay(number, port_x, port_z, f, max_width, length):
        step = 1 if f == 'east' else -1
        x_near = port_x + step
        x_far = port_x + step * (max_width + 2)
        x_lo, x_hi = min(x_near, x_far), max(x_near, x_far)
        z_lo, z_hi = port_z - length // 2 - 1, port_z + length // 2 + 1
        for x in range(x_lo, x_hi + 1):
            for z in range(z_lo, z_hi + 1):
                edge = x in (x_lo, x_hi) or z in (z_lo, z_hi)
                S.set(x, 0, z, deck('hazard' if edge else 'pad'))
        for x, z in ((x_lo, z_lo), (x_hi, z_lo), (x_lo, z_hi), (x_hi, z_hi)):
            S.set(x, 1, z, LANDING_LIGHT)
        port = (port_x, 1, port_z, f)
        S.v[port_x][1][port_z] = AIR
        S.reserved[(port_x, 1, port_z)] = AIR
        pad_d = max_width / 2.0 + 1.5
        pad = (int(port_x + 0.5 + step * pad_d), 1, port_z, f)
        S.bays.append((number, port, max_width, pad, (x_lo, z_lo, x_hi, z_hi)))
        sign_at(port_x - step, 4, port_z, f, 'hangar')
        strip(port_x - step, 5, port_z, f)
        for dz in (-2, 2):
            S.set(port_x - step, 1, port_z + dz, PANEL_DARK)
            S.set(port_x - step, 2, port_z + dz, CEIL_LIGHT)

    bay(1, 15, 70, 'east', 7, 9)
    bay(2, 47, 65, 'west', 4, 7)
    bay(3, 47, 81, 'west', 4, 7)
    for z in (61, 69, 77, 85):
        S.set(47, 1, z, st('fuel_storage_tank', level=0))
    # the well's walls: upper deck walls are gallery glass (built with the galleries); the deck edge is a dark frame
    for z in range(WELL[1], WELL[3] + 1):
        for x in (14, 48):
            S.set(x, 7, z, hull('rib') if z % 6 == 0 else hull('dark'))
    # the forward edge of the well opens to the vehicle bay under a beam arch
    for x in range(WELL[0], WELL[2] + 1):
        S.set(x, 7, 58, hull('dark'))
        S.set(x, 6, 58, beam('x'))
    for x in (15, 23, 39, 47):
        for y in range(1, 6):
            S.set(x, y, 58, beam('y'))
    # wall lights and frames up the hangar's sides, gantry beams at the ends
    for z in range(WELL[1] + 3, WELL[3], 6):
        for y in (5, 11):
            strip(15, y, z, 'east')
            strip(47, y, z, 'west')
    for z in range(WELL[1], WELL[3] + 1, 6):
        for y in range(1, 14):
            for x in (15, 47):
                if S.get(x, y, z) is None:
                    S.set(x, y, z, beam('y'))
    for z in (WELL[1], WELL[3]):
        for x in range(WELL[0], WELL[2] + 1):
            if S.get(x, 13, z) is None:
                S.set(x, 13, z, beam('x'))
    # aft hangar: cargo access (a hazard-edged freight area with lockers) and the door to the reactor
    for x in range(22, 41):
        for z in (87, 88, 89, 90):
            S.set(x, 0, z, deck('hazard') if z == 87 else deck('grate'))
    for x in (23, 24, 25, 37, 38, 39):
        S.set(x, 1, 90, facing('locker', 'north'))
        S.set(x, 2, 90, facing('locker', 'north'))
    for x in (26, 36):
        S.set(x, 1, 90, facing('equipment_rack', 'north'))
    for x in (22, 40):
        S.set(x, 1, 89, st('minecraft:barrel', facing='up', open='false'))
    deck_map(28, 2, 90, 'north')
    status_display(34, 3, 90, 'north')

    # ---------------------------------------------------------------- 6. Reactor and main power (z 92-101)
    wall_z(91, 0, 62, 0, 'industrial')
    room('reactor', 0, 1, 92, 61, 101, 0xe04848)
    wall_z(102, 0, 62, 0, 'industrial')
    door_z(91, CX, 0, width=5, sign='reactor', sign_side='north')
    door_z(91, 11, 0, width=3)
    door_z(91, 51, 0, width=3)
    lower_floor(1, 92, 61, 101, 'plating')
    # the core: a glass drum lit from within on a hazard ring, fed by conduits from both sides
    for x, z in disc(CX, 96.5, 4.6):
        S.set(x, 0, z, deck('hazard'))
    for x, z in disc(CX, 96.5, 3.2):
        r = ((x - CX) ** 2 + (z - 96.5) ** 2) ** 0.5
        for y in range(1, 7):
            S.set(x, y, z, VIEW if r > 2.2 else GLOW)
        S.set(x, 1, z, hull('dark'))
        S.set(x, 6, z, hull('dark'))
    for x, z in disc(CX, 96.5, 2.2):
        for y in range(2, 6):
            S.set(x, y, z, CORE if y in (3, 4) else GLOW)
    S.anchor('REACTOR', CX, 1, 92, 'north')
    for x in range(3, 60):
        if abs(x - CX) > 8:
            S.set(x, 1, 101, BATTERY_BANK)
            S.set(x, 2, 101, BATTERY_BANK if x % 3 else facing('status_display', 'north'))
    for x in range(9, 22, 4):
        for z in (94, 98):
            S.set(x, 1, z, BATTERY_BANK)
            S.set(60 - x + 2, 1, z, BATTERY_BANK)
    for x in range(1, 62):
        if abs(x - CX) > 3:
            S.set(x, 5, 96, conduit('x'))
            S.set(x, 5, 97, conduit('x'))
    S.anchor(None, 22, 1, 92, 'south', lst='POWER_TAPS')
    for x in (26, 27, 35, 36):
        console(x, 1, 92, 'south')
    status_display(24, 3, 92, 'south')
    status_display(38, 3, 92, 'south')
    lower_lights(1, 92, 61, 101, step=4)
    for x in (2, 60):
        for z in (94, 99):
            lamp(x, 4, z, 'east' if x == 2 else 'west')
    lift(46, 94)
    beams_across(1, 92, 61, 101, 0, every=6, offset=0)

    # ---------------------------------------------------------------- 7. Engineering (z 103-118, through both decks)
    room('engineering', 0, 4, 103, 58, 118, 0xff8a30)
    room('engineering', 1, 4, 103, 58, 118, 0xff8a30)
    door_z(102, CX, 0, width=5, sign='engineering', sign_side='north')
    door_z(102, 14, 0, width=3)
    door_z(102, 48, 0, width=3)
    lower_floor(1, 103, 61, 118, 'grate')
    for z in range(103, 119):
        S.set(CX, 0, z, deck('guide'))
    # the main drive: a great white nacelle lying along the ship's axis, ribbed, with glass inspection rings showing
    # its lit core; two smaller drives either side; manifolds facing the catwalk, exhaust rings on the stern wall
    def drive(cx, cy, r, z0, z1, rings):
        for z in range(z0, z1 + 1):
            for x in range(int(cx - r) - 1, int(cx + r) + 2):
                for y in range(1, 14):
                    d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
                    if d > r:
                        continue
                    if d > r - 1.0:
                        if z in rings:
                            b = VIEW
                        elif z % 3 == 0:
                            b = hull('rib')
                        else:
                            b = hull('panel') if y >= cy else hull('dark')
                    elif d <= r * 0.42:
                        b = CORE
                    else:
                        b = None
                    if b is not None or z in rings:
                        S.set(x, y, z, b)
                    elif S.get(x, y, z) is None:
                        S.set(x, y, z, hull('dark'))
        for x in range(int(cx - r) - 1, int(cx + r) + 2):
            for y in range(1, 14):
                d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
                if d <= r:
                    S.set(x, y, z0 - 1, GLOW if abs(d - r * 0.62) < 0.75 else (CORE if d < r * 0.3 else hull('dark')))
                    S.set(x, y, z1 + 1, GLOW if d > r * 0.5 else CORE)
        for x in range(int(cx - r) - 1, int(cx + r) + 2):
            if abs(x - cx) <= r:
                S.set(x, 0, z0 - 2, deck('hazard'))
    drive(31, 6.0, 5.4, 108, 117, (110, 113, 116))
    drive(14.5, 4.5, 3.6, 109, 117, (111, 114))
    drive(47.5, 4.5, 3.6, 109, 117, (111, 114))
    # conduits from the drives up to the ceiling and along the hall
    for x in (22, 40):
        for z in range(106, 118):
            S.set(x, 12, z, conduit('z'))
        for y in range(1, 12):
            S.set(x, y, 107, conduit('y'))
    # the engineering catwalk: forward (z 103-105) and along both sides at the upper deck level, railings, consoles
    for x in range(1, 62):
        for z in range(103, 106):
            if inside(x, z) and not outer_wall(x, z):
                S.set(x, 7, z, deck('grate'))
    for z in range(106, 118):
        for x in list(range(1, ENG[0])) + list(range(ENG[2] + 1, 62)):
            if inside(x, z) and not outer_wall(x, z):
                S.set(x, 7, z, deck('grate'))
    for x in range(ENG[0], ENG[2] + 1):
        railing(x, 8, 105, 'north')
    for z in range(106, 118):
        S.set(ENG[0] - 1, 8, z, railing_or_none(z, 'west'))
        S.set(ENG[2] + 1, 8, z, railing_or_none(z, 'east'))
    # stairs from the floor up to the side catwalks (at the stern end)
    for i in range(7):
        z = 117 - i
        for x, f in ((ENG[0], 'north'), (ENG[2], 'north')):
            S.set(x, 1 + i, z, stairs(f))
            for yy in range(1, 1 + i):
                S.set(x, yy, z, PANEL_DARK)
    S.anchor('ENGINEERING', CX, 8, 104, 'north')    # front towards the catwalk (the railing is behind)
    for x in (24, 26, 28, 34, 36, 38):
        console(x, 8, 104, 'south')
    status_display(CX - 3, 10, 102, 'south')
    status_display(CX + 3, 10, 102, 'south')
    for x in range(3, 60, 4):
        if inside(x, 118):
            strip(x, 12, 103, 'south')
    for z in range(104, 118, 3):
        strip(1 if z < 112 else 4, 11, z, 'east')
        strip(61 if z < 112 else 58, 11, z, 'west')
        strip(1 if z < 112 else 4, 4, z, 'east')
        strip(61 if z < 112 else 58, 4, z, 'west')
    for x in range(4, 59):
        if all(abs(x - c) > 4 for c in (15, 31, 47)):
            S.set(x, 11, 118, conduit('x'))
    for z in range(103, 119):
        for x in (23, 39):
            if S.get(x, 13, z) is None:
                S.set(x, 13, z, beam('z'))
    deck_map(20, 9, 102, 'south')
    sign_at(42, 10, 102, 'south', 'engineering')
    for x in (21, 41):
        S.set(x, 1, 103, BATTERY_BANK)
        S.set(x, 2, 103, BATTERY_BANK)
    for x in (23, 39):
        console(x, 1, 103, 'south')


def railing_or_none(z, f):
    """Side-catwalk railing, open where the engineering stairs arrive (z 110-112)."""
    return None if 110 <= z <= 112 else st('odyssey_railing', facing=f)


def upper_deck():
    # ---------------------------------------------------------------- 1. Bridge (z 1-16)
    room('bridge', 1, 11, 1, 51, 16, 0x3fc8e0)
    wall_z(17, 0, 62, 1)
    door_z(17, CX, 1, width=5, sign='bridge', sign_side='south')
    upper_floor(11, 1, 51, 16, 'carpet')
    for x in range(W):
        for z in range(0, 18):
            if forward_face(x, z):
                for y in range(9, 16):
                    S.set(x, y, z, VIEW)
            elif outer_wall(x, z) and z % 6 != 0:
                for y in range(10, 14):
                    S.set(x, y, z, VIEW)
    for x in range(23, 40):
        for z in (2, 3, 4, 5):
            if S.get(x, 16, z) in (hull('ceiling'), hull('light')) and x % 4:
                S.set(x, 16, z, VIEW)
    # the flight pit: helm forward, flanked by navigation and status positions, a curved console arc
    S.anchor('HELM', CX, 8, 4, 'south')            # front (screen) towards the pilot's seat
    chair(CX, 8, 5, 'north')
    for x in (CX - 3, CX - 2, CX + 2, CX + 3):
        console(x, 8, 3, 'north')
    for x, z in ((CX - 4, 4), (CX + 4, 4)):
        console(x, 8, z, 'north')
    for x in (24, 38):
        console(x - 1, 8, 8, 'north')
        console(x, 8, 8, 'north')
        console(x + 1, 8, 8, 'north')
        chair(x, 8, 9, 'north')
    sign_at(21, 10, 6, 'east', 'navigation')
    sign_at(41, 10, 6, 'west', 'comms')
    # command dais: one step up, the captain's chair, side consoles, railings along the front edge
    for x in range(CX - 3, CX + 4):
        for z in range(10, 14):
            S.set(x, 8, z, st('odyssey_carpet'))
    for x in range(CX - 3, CX + 4):
        if x not in (CX - 1, CX, CX + 1):
            railing(x, 9, 10, 'south')
    for x in (CX - 1, CX, CX + 1):
        S.set(x, 8, 9, stairs('south'))
    S.set(CX, 9, 12, facing('odyssey_captain_chair', 'north'))
    for x in (CX - 2, CX + 2):
        console(x, 9, 12, 'north')
    # passenger stations: two rows of seats with consoles on both sides of the dais
    for x in list(range(15, 24)) + list(range(39, 48)):
        if x in (19, 43):
            continue
        console(x, 8, 13, 'north')
        chair(x, 8, 14, 'north')
    for x in (13, 49):
        column(x, 11, 1)
    for x in (19, 43):
        column(x, 16, 1)
    status_display(CX - 6, 10, 16, 'north')
    status_display(CX + 6, 10, 16, 'north')
    status_display(12, 10, 13, 'east')
    status_display(50, 10, 13, 'west')
    pot(17, 16, 1, 'bamboo')
    pot(45, 16, 1, 'bamboo')
    deck_map(CX - 3, 9, 16, 'north')
    for z in range(6, 17, 5):
        for x in range(12, 51):
            if S.get(x, 15, z) is None and inside(x, z) and not outer_wall(x, z):
                S.set(x, 15, z, beam('x'))

    # ---------------------------------------------------------------- 2. Navigation, forward hall, communications (z 18-28)
    room('navigation', 1, 5, 18, 21, 28, 0x2fa0d8)
    room('forward_hall', 1, 23, 18, 39, 28, 0x8fa4b8)
    room('comms', 1, 41, 18, 57, 28, 0x46b4a8)
    wall_x(22, 18, 28, 1)
    wall_x(40, 18, 28, 1)
    wall_z(29, 0, 62, 1)
    door_x(22, 27, 1, sign='navigation', sign_side='east')
    door_x(40, 22, 1, sign='comms', sign_side='west')
    upper_floor(5, 18, 21, 28, 'carpet')
    upper_floor(41, 18, 57, 28, 'carpet')
    upper_floor(23, 18, 39, 28, 'plating')
    hull_windows(18, 28, (9, 10, 11, 12))
    # navigation: a round holo-table dais in the middle, chart consoles round the walls, a star-chart wall
    S.anchor('NAV_TABLE', 13, 8, 23, 'north')
    for x, z in disc(13, 23, 3.2):
        if S.get(x, 7, z) and 'odyssey_deck' in S.get(x, 7, z):
            S.v[x][7][z] = deck('guide') if 6.5 < ((x - 13) ** 2 + (z - 23) ** 2) <= 10.3 else deck('plating')
    for dx, dz, f in ((-2, 0, 'east'), (2, 0, 'west'), (0, -2, 'south'), (0, 2, 'north')):
        chair(13 + dx, 8, 23 + dz, f)
    for x in range(7, 20):
        if x % 2:
            console(x, 8, 19, 'south')
            chair(x, 8, 20, 'north') if x % 4 == 1 else None
    for x in range(7, 20):
        S.set(x, 11, 18, facing('status_display', 'south')) if x % 3 == 0 else None
    for z in (21, 24):
        console(6, 8, z, 'east')
        console(6, 8, z + 1, 'east')
    S.set(20, 8, 28, facing('locker', 'north'))
    pot(7, 28, 1, 'fern')
    status_display(21, 10, 26, 'west')
    for x, z in disc(13, 23, 1.5):
        S.set(x, ROOF, z, hull("light"))
    # communications: rows of operator stations facing outboard, an antenna equipment rack, a signal display wall
    S.anchor('COMMS', 49, 8, 23, 'north')
    for z in (20, 26):
        for x in range(43, 56):
            if x % 2:
                console(x, 8, z, 'north' if z == 20 else 'south')
                chair(x, 8, z + (1 if z == 20 else -1), 'north' if z == 20 else 'south')
    for z in (21, 22, 23, 24, 25):
        S.set(56, 8, z, conduit('y'))
        S.set(56, 9, z, conduit('y'))
    for x in range(43, 55):
        S.set(x, 11, 18, facing('status_display', 'south')) if x % 3 == 0 else None
    status_display(41, 10, 26, 'east')
    pot(55, 28, 1, 'fern')
    # forward hall: the stairwell (railed), the lift, a waiting bench, the deck map
    for z in range(STAIR[2], STAIR[3] + 1):
        railing(STAIR[1] + 1, 8, z, 'east')
    for x in range(STAIR[0], STAIR[1] + 2):
        railing(x, 8, STAIR[2] - 1, 'north')
    lift(36, 22)
    for z in (21, 23):
        column(35, z, 1)
        column(37, z, 1)
    deck_map(30, 9, 18, 'south')
    sign_at(32, 10, 18, 'south', 'bridge')
    arrow_at(33, 10, 18, 'south', 'up')
    sign_at(30, 10, 28, 'north', 'observation')
    arrow_at(31, 10, 28, 'north', 'down')
    for x in (33, 34, 37, 38):
        sofa(x, 8, 27, 'north')
    pot(39, 18, 1, 'bamboo')
    door_z(29, CX, 1, width=5)
    beams_across(23, 18, 39, 28, 1, every=6, offset=0)

    # ---------------------------------------------------------------- 3. Laboratory, corridor, medical bay (z 30-44)
    room('lab', 1, 1, 30, 27, 44, 0x7a6ad8)
    room('corridor_upper', 1, 29, 30, 33, 44, 0x8fa4b8)
    room('medical', 1, 35, 30, 61, 44, 0xe86a6a)
    wall_x(28, 30, 44, 1, 'glass')
    wall_x(34, 30, 44, 1, 'glass')
    wall_z(45, 0, 62, 1)
    door_x(28, 37, 1, sign='lab', sign_side='east')
    door_x(34, 37, 1, sign='medical', sign_side='west')
    upper_floor(1, 30, 27, 44, 'tile')
    upper_floor(35, 30, 61, 44, 'tile')
    upper_floor(29, 30, 33, 44, 'plating')
    for z in range(30, 45):
        S.set(CX, 7, z, deck('guide'))
    hull_windows(30, 44, (10, 11, 12))
    # laboratory: a glass-walled clean room (starboard), two island benches, research stations, sample storage
    S.anchor('LAB', 18, 8, 37, 'north')
    for z in range(31, 44):
        for y in range(8, 14):
            S.set(9, y, z, VIEW if 9 <= y <= 11 and z % 6 else (beam('y') if z % 6 == 0 else PANEL))
    for z in (36, 37, 38):
        for y in (8, 9, 10):
            S.set(9, y, z, AIR)
    for z in (31, 32, 33, 34):
        S.set(2, 8, z, facing('lab_bench', 'east'))
    S.set(2, 8, 36, machine('research_station', 'east'))
    S.set(2, 8, 40, machine('research_station', 'east'))
    for z in (41, 42, 43):
        S.set(2, 8, z, facing('locker', 'east'))
        S.set(2, 9, z, facing('locker', 'east'))
    for x in (5, 6):
        for z in (32, 33, 41, 42):
            S.set(x, 8, z, TANK)
    for x in range(12, 26):
        if x in (18,):
            continue
        S.set(x, 8, 33, facing('lab_bench', 'south'))
        S.set(x, 8, 41, facing('lab_bench', 'north'))
    for x in (13, 16, 21, 24):
        chair(x, 8, 34, 'north')
        chair(x, 8, 40, 'south')
    S.set(14, 8, 31, machine('research_station', 'south'))
    S.set(22, 8, 31, machine('research_station', 'south'))
    for x in (17, 19):
        S.set(x, 8, 37, TABLE)
    status_display(1, 10, 38, 'east')
    status_display(27, 10, 31, 'west')
    pot(26, 43, 1, 'fern')
    for x in (13, 17, 21, 25):
        for z in (33, 41):
            S.set(x, ROOF, z, hull("light"))
    beams_across(1, 30, 27, 44, 1, every=6, offset=0)
    # medical bay: a glass-walled ward of five beds along the port hull, a treatment area with the nurses' station,
    # an examination bed under a bright light, supply lockers and refill stations
    S.anchor('MEDICAL', 44, 8, 37, 'north')
    for z in range(31, 44):
        for y in range(8, 14):
            S.set(52, y, z, VIEW if 9 <= y <= 11 and z % 6 else (beam('y') if z % 6 == 0 else (WAINSCOT if y == 8 else PANEL)))
    door_x(52, 37, 1, width=3, sign='medical', sign_side='west')
    for z in (31, 34, 40, 43):
        S.set(60, 8, z, facing('bunk', 'west'))
        lamp(61, 10, z, 'west')
        S.set(57, 8, z, facing('odyssey_console', 'west'))
        S.set(56, 8, z, facing('chair', 'east'))
    S.set(60, 8, 37, facing('bunk', 'west'))
    lamp(61, 10, 37, 'west')
    S.set(57, 8, 37, facing('odyssey_console', 'west'))
    for z in (33, 36, 39, 42):
        for x in (59, 60, 61):
            for y in (8, 9, 10):
                S.set(x, y, z, PANEL if y < 10 else FRAME)
    for x in range(54, 58):
        S.set(x, 8, 44, facing('locker', 'north'))
    # treatment area
    for x in range(40, 49):
        counter(x, 8, 33, 'north')
    for x in (42, 46):
        console(x, 8, 33, 'north')
    for x in (42, 46):
        chair(x, 8, 32, 'south')
    S.set(44, 8, 40, facing('bunk', 'north'))
    S.set(44, 8, 41, facing('odyssey_console', 'north'))
    for x in (42, 46):
        S.set(x, 8, 40, TANK if x == 42 else machine('oxygen_refill_station', 'west'))
    for x in range(36, 41):
        S.set(x, 8, 44, facing('locker', 'north'))
        S.set(x, 9, 44, facing('locker', 'north'))
    S.set(36, 8, 31, machine('oxygen_refill_station', 'east'))
    S.set(36, 8, 33, machine('oxygen_refill_station', 'east'))
    # the upper deck's own taps (each deck is its own power and air bus, joined to the ship's reserves by its taps)
    S.anchor(None, 36, 8, 36, 'east', lst='OXYGEN_TAPS')
    S.anchor(None, 36, 8, 38, 'east', lst='POWER_TAPS')
    for x, z in disc(44, 40, 1.6):
        S.set(x, ROOF, z, hull('light'))
    for x in (40, 48):
        for z in (32, 36, 42):
            S.set(x, ROOF, z, hull('light'))
    for z in (32, 38, 42):
        S.set(56, ROOF, z, hull('light'))
    status_display(44, 11, 30, 'south')
    status_display(51, 10, 35, 'west')
    pot(49, 31, 1, 'fern')
    pot(49, 43, 1, 'fern')
    # a waiting corner by the door: sofas along the corridor glass, a low table, a plant
    for z in (39, 40, 41, 42):
        sofa(35, 8, z, 'east')
    S.set(37, 8, 40, TABLE)
    S.set(37, 8, 41, TABLE)
    planter(35, 43, 1, 'minecraft:flowering_azalea')
    beams_across(35, 30, 51, 44, 1, every=6, offset=0)

    # ---------------------------------------------------------------- 4. Observation lounge (z 46-57)
    room('observation', 1, 1, 46, 61, 57, 0x3ab8d8)
    wall_z(58, 0, 62, 1, pilasters=False)
    door_z(45, CX, 1, width=5, sign='observation', sign_side='north')
    door_z(58, 11, 1, width=3, sign='quarters', sign_side='north')
    door_z(58, 51, 1, width=3, sign='quarters', sign_side='north')
    upper_floor(1, 46, 61, 57, 'carpet')
    # the glass wall into the hangar goes up to the dome
    for x in range(WELL[0], WELL[2] + 1):
        for y in range(9, 14):
            S.set(x, y, 58, VIEW if x % 6 != 3 else beam('y'))
    # side panoramas, full height
    for z in range(46, 58):
        if z % 6 == 0:
            continue
        for x in (0, 62):
            for y in range(9, dome_top(x) + 1):
                S.set(x, y, z, VIEW)
    # the dome: a stepped glass vault over the lounge, ribs every six blocks, glass end walls
    for x in range(W):
        if not inside(x, 50):
            continue
        top = dome_top(x)
        for z in range(46, 58):
            for y in range(ROOF, 19):
                S.v[x][y][z] = None
            if x in (0, W - 1):
                for y in range(ROOF, top + 1):
                    S.v[x][y][z] = VIEW if z % 6 else hull('rib')
                continue
            S.v[x][top][z] = hull('rib') if (z % 6 == 0 or x == CX) else VIEW
        for z in (45, 58):
            for y in range(ROOF, top + 1):
                S.v[x][y][z] = hull('rib') if (x - CX) % 12 == 0 or y == top else VIEW
        # risers between the vault's steps
        if x < W - 1 and inside(x + 1, 50):
            other = dome_top(x + 1)
            lo, hi = sorted((top, other))
            riser_x = x if top < other else x + 1
            for z in range(46, 58):
                for y in range(lo, hi):
                    S.v[riser_x][y][z] = VIEW if z % 6 else hull('rib')
    # seating: curved sofa groups facing the panoramas, low tables, telescopes, planters along the hangar glass
    for side, f in ((-1, 'west'), (1, 'east')):
        x0 = CX + side * 24
        for zc in (48, 52, 56):
            for dz in (-1, 0, 1):
                sofa(x0, 8, zc + dz, f)
            S.set(x0 + side * 2, 8, zc, TABLE)
        S.set(CX + side * 14, 8, 50, facing('telescope', f))
        S.set(CX + side * 14, 8, 54, facing('telescope', f))
    for x in range(CX - 5, CX + 6):
        if abs(x - CX) > 1:
            sofa(x, 8, 55, 'south')
    for x in (CX - 3, CX + 3):
        S.set(x, 8, 53, TABLE)
    for x in range(16, 47):
        if abs(x - CX) > 2 and x % 2 == 0:
            planter(x, 57, 1, 'minecraft:azalea' if x % 4 else 'minecraft:flowering_azalea')
    for x in (3, 59):
        for z in (47, 56):
            planter(x, z, 1, 'minecraft:flowering_azalea')
    deck_map(CX + 3, 9, 46, 'south')
    sign_at(CX - 3, 10, 46, 'south', 'observation')
    for x in (8, 54):
        for z in (47, 56):
            S.set(x, 8, z, CEIL_LIGHT)

    # ---------------------------------------------------------------- 5. Crew quarters along both hangar galleries
    for side in (0, 1):
        if side == 0:
            bx0, bx1, wallx, cx0, cx1, wellx = 1, 8, 9, 10, 13, 14
        else:
            bx0, bx1, wallx, cx0, cx1, wellx = 54, 61, 53, 49, 52, 48
        out = 'east' if side == 0 else 'west'        # facing away from the outer hull
        inw = 'west' if side == 0 else 'east'        # facing the outer hull
        rid = 'quarters_starboard' if side == 0 else 'quarters_port'
        room(rid, 1, bx0, 59, bx1, 88, 0xd8a85a)
        room('gallery_starboard' if side == 0 else 'gallery_port', 1, cx0, 59, cx1, 90, 0x8fa4b8)
        wall_x(wallx, 59, 90, 1)
        for y in range(8, 14):
            for z in range(59, 91):
                S.set(wellx, y, z, VIEW if 9 <= y <= 12 and z % 6 != 0 else (hull('rib') if z % 6 == 0 else hull('dark')))
        upper_floor(cx0, 59, cx1, 90, 'plating')
        guide_x = cx0 + 1 if side == 0 else cx1 - 1
        for z in range(59, 91):
            S.set(guide_x, 7, z, deck('guide'))
        upper_floor(bx0, 59, bx1, 90, 'carpet')
        inner = 1 if side == 0 else -1
        outer_x = bx0 if side == 0 else bx1
        for i in range(6):
            z0 = 59 + i * 5
            z1 = z0 + 3
            if i > 0:
                wall_z(z0 - 1, bx0, bx1, 1, pilasters=False)
            door_x(wallx, z0 + 2, 1, width=1, height=3)
            n = len(S.berths) + 1
            bunk = (outer_x, 8, z1, 'north')
            locker = (outer_x + inner * 3, 8, z1, 'north')
            plaque = (wallx - inner, 10, z0 + 1, inw)
            S.set(*bunk[:3], facing('bunk', 'north'))
            S.reserved[bunk[:3]] = facing('bunk', 'north')
            S.set(*locker[:3], facing('locker', 'north'))
            S.reserved[locker[:3]] = facing('locker', 'north')
            S.v[plaque[0]][plaque[1]][plaque[2]] = AIR
            S.reserved[plaque[:3]] = AIR
            S.berths.append((n, bunk, locker, plaque))
            # a desk under a wide window, a chair, a reading lamp over the bunk, a shelf, a lounge seat, a plant
            S.set(outer_x, 8, z0, TABLE)
            S.set(outer_x, 8, z0 + 1, TABLE)
            chair(outer_x + inner, 8, z0, inw)
            counter(outer_x + inner * 4, 8, z1, 'north')
            lamp(outer_x + inner, 10, z1, 'north')
            strip(outer_x + inner * 4, 11, z1, 'north')
            for y in (9, 10, 11):
                for dz in (0, 1, 2):
                    S.set(0 if side == 0 else 62, y, z0 + dz, VIEW)
            sofa(outer_x + inner * 6, 8, z1, 'north')
            pot(outer_x + inner * 6, z0, 1, 'fern' if i % 2 else 'bamboo')
            S.v[outer_x + inner * 2][7][z0 + 1] = deck('light_carpet')
            S.v[outer_x + inner * 5][7][z0 + 2] = deck('light_carpet')
            sign_at(wallx + inner, 10, z0 + 3, out, 'quarters')
        lift(guide_x, 90)
        deck_map(cx0 if side == 0 else cx1, 9, 61, out)
        for z in range(62, 91, 6):
            strip(cx0 if side == 0 else cx1, 12, z, out)
        for z in range(59, 91, 6):
            for x in range(cx0, cx1 + 1):
                S.set(x, 13, z, beam('x'))
        wall_z(88, bx0, bx1, 1, pilasters=False)
    # upper gallery ends: doors into the galley
    wall_z(91, 0, 62, 1)
    door_z(91, 11, 1, width=3, sign='galley', sign_side='north')
    door_z(91, 51, 1, width=3, sign='galley', sign_side='north')

    # ---------------------------------------------------------------- 6. Common room and galley (z 92-101)
    room('galley', 1, 1, 92, 61, 101, 0xf0a050)
    wall_z(102, 0, 62, 1, 'glass')
    door_z(102, CX, 1, width=3, sign='engineering', sign_side='north')
    upper_floor(1, 92, 61, 101, 'tile')
    upper_floor(1, 97, 14, 101, 'carpet')
    hull_windows(92, 101, (9, 10, 11, 12))
    # galley kitchen (port forward): counters along the wall, a smoker, cold lockers, an island with stools
    for x in range(40, 61):
        if x == 50:
            S.set(x, 8, 92, st('minecraft:smoker', facing='south', lit='false'))
        elif x in (45, 46, 55, 56):
            S.set(x, 8, 92, facing('locker', 'south'))
            S.set(x, 9, 92, facing('locker', 'south'))
        else:
            counter(x, 8, 92, 'south')
    for x in range(44, 57):
        counter(x, 8, 95, 'north')
    for x in range(44, 57, 2):
        chair(x, 8, 96, 'north')
    for x in (41, 47, 53, 59):
        lamp(x, 10, 92, 'south')
    for x in range(44, 57, 3):
        S.set(x, ROOF, 95, hull("light"))
    # dining: two rows of long tables under warm lights, planters between them, window bars along both hulls
    for tz in (94, 99):
        for tx in (16, 24, 32):
            for x in range(tx, tx + 5):
                S.set(x, 8, tz, TABLE)
                chair(x, 8, tz - 1, 'south')
                chair(x, 8, tz + 1, 'north')
            S.set(tx + 2, ROOF, tz, hull('light'))
    for x in (22, 30, 38):
        planter(x, 96, 1, 'minecraft:flowering_azalea' if x == 30 else 'minecraft:azalea')
        planter(x, 97, 1, 'minecraft:azalea')
    for z in range(93, 101):
        if z % 6:
            counter(61, 8, z, 'west')
            if z % 2:
                chair(60, 8, z, 'east')
    for x in range(40, 44):
        S.set(x, 8, 99, TABLE)
        chair(x, 8, 100, 'north')
        chair(x, 8, 98, 'south')
    # lounge corner (starboard aft): sofas round a low table, a planter wall
    for x in range(5, 13):
        sofa(x, 8, 101, 'north')
    for z in (98, 99, 100):
        sofa(4, 8, z, 'east')
        sofa(13, 8, z, 'west')
    S.set(8, 8, 98, TABLE)
    S.set(9, 8, 98, TABLE)
    for z in range(93, 97):
        planter(2, z, 1, 'minecraft:azalea' if z % 2 else 'minecraft:flowering_azalea')
    for x in (5, 8, 11):
        S.set(x, ROOF, 99, hull('light'))
    for x in (2, 60):
        for z in (94, 99):
            lamp(x, 10, z, 'east' if x == 2 else 'west')
    deck_map(CX + 2, 9, 101, 'north')
    sign_at(CX - 2, 10, 101, 'north', 'galley')
    beams_across(1, 92, 61, 101, 1, every=6, offset=0)

    # main corridor signs at the junctions
    sign_at(29, 4, 44, 'north', 'hangar')
    sign_at(33, 4, 44, 'north', 'fuel')
    arrow_at(30, 4, 44, 'north', 'up')
    sign_at(29, 11, 44, 'north', 'observation')
    arrow_at(30, 11, 44, 'north', 'up')
    sign_at(33, 11, 44, 'north', 'quarters')


# ============================================================================================ checks

SOLID_FREE = ('minecraft:air', 'odyssey_sign', 'odyssey_arrow_sign', 'wall_lamp', 'odyssey_light_strip', 'status_display',
              'deck_map_terminal', 'minecraft:potted', 'minecraft:wheat', 'minecraft:carrots', 'minecraft:potatoes',
              'minecraft:beetroots', 'odyssey_hangar_field')


def passable(b):
    if b is None:
        return True
    return any(k in b for k in SOLID_FREE)


def standable(b):
    """Something you can stand on: any solid block (not air, not wall decorations)."""
    return b is not None and not passable(b)


def walk_graph():
    """Cells (x, y, z) where a person can stand: feet and head passable, solid below. Steps of +-1 y allowed."""
    stand = set()
    for x in range(W):
        for z in range(L):
            for y in range(1, H - 1):
                if passable(S.v[x][y][z]) and passable(S.v[x][y + 1][z]) and standable(S.v[x][y - 1][z]):
                    stand.add((x, y, z))
    return stand


def reachable(start):
    stand = walk_graph()
    lift_cols = {(x, z) for x, z in S.lifts}
    seen = {start}
    q = deque([start])
    while q:
        x, y, z = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1):
                n = (x + dx, y + dy, z + dz)
                if n in stand and n not in seen:
                    if dy == 1 and not passable(S.get(x, y + 2, z)):
                        continue
                    seen.add(n)
                    q.append(n)
        if (x, z) in lift_cols:
            for n in ((x, 2, z), (x, 9, z)):
                if n in stand and n not in seen:
                    seen.add(n)
                    q.append(n)
    return seen, stand


def check():
    errors = []
    start = S.anchors['BOARDING'][:3]
    seen, stand = reachable(start)
    both = {r[0] for r in S.rooms if r[1] == 0} & {r[0] for r in S.rooms if r[1] == 1}
    for rid, d, x0, z0, x1, z1, _ in S.rooms:
        if rid in both and d == 1:
            continue    # a two-deck room: walking into it on the lower deck counts
        cells = [c for c in seen if x0 <= c[0] <= x1 and z0 <= c[2] <= z1 and (c[1] < 7 if d == 0 else c[1] >= 8)]
        if not cells:
            errors.append(f'room {rid} (deck {d}) is not reachable on foot from BOARDING')
    for number, port, mw, pad, rect in S.bays:
        x0, z0, x1, z1 = rect
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if x in (x0, x1) and z in (z0, z1):
                    continue        # corner landing lights stand outside every footprint
                for y in range(1, H):
                    b = S.v[x][y][z]
                    if b is not None and b != FIELD and b != AIR:
                        errors.append(f'bay {number}: {b} above pad at {x},{y},{z}')
                        break
    if not 8 <= len(S.berths) <= 12:
        errors.append(f'{len(S.berths)} berths')
    for name, (x, y, z, f) in list(S.anchors.items()):
        b = S.v[x][y][z]
        if b not in (None, AIR):
            errors.append(f'anchor {name} at {x},{y},{z} holds {b}')
    deck_blocks = sum(1 for x in range(W) for y in range(H) for z in range(L)
                      if S.v[x][y][z] and S.v[x][y][z].startswith('starhaven:odyssey_deck'))
    return errors, seen, deck_blocks


# ============================================================================================ outputs

def palette_and_runs():
    pal = ['minecraft:air']
    idx = {'minecraft:air': 0}
    lines = []
    for z in range(L):
        runs = []
        last, n = None, 0
        for y in range(H):
            for x in range(W):
                b = S.v[x][y][z] or 'minecraft:air'
                if b not in idx:
                    idx[b] = len(pal)
                    pal.append(b)
                i = idx[b]
                if i == last:
                    n += 1
                else:
                    if last is not None:
                        runs.append(f'{last}*{n}' if n > 1 else str(last))
                    last, n = i, 1
        runs.append(f'{last}*{n}' if n > 1 else str(last))
        lines.append(' '.join(runs))
    return pal, lines


def write_data():
    pal, lines = palette_and_runs()
    text = [f'ODYSSEY 1 {W} {H} {L}', f'PALETTE {len(pal)}'] + pal + [f'SLICES {L}'] + lines
    os.makedirs(os.path.dirname(DATA_OUT), exist_ok=True)
    raw = ('\n'.join(text) + '\n').encode('utf-8')
    with open(DATA_OUT, 'wb') as f:
        f.write(gzip.compress(raw, compresslevel=9, mtime=0))
    print(f'wrote {DATA_OUT}: {len(pal)} block states, {len(raw)} bytes raw, {os.path.getsize(DATA_OUT)} gzipped')
    return pal


def jdir(f):
    return 'Direction.' + f.upper()


def janchor(a):
    x, y, z, f = a
    return f'new Anchor({x}, {y}, {z}, {jdir(f)})'


def write_java():
    a = S.anchors
    L_ = S.lists

    def jlist(items):
        if not items:
            return 'List.of()'
        return 'List.of(\n            ' + ',\n            '.join(janchor(i) for i in items) + ')'

    bays = ',\n            '.join(f'new Bay({n}, {janchor(p)}, {mw}, {janchor(pad)})' for n, p, mw, pad, _ in S.bays)
    berths = ',\n            '.join(f'new Berth({n}, {janchor(b)}, {janchor(lk)}, {janchor(pq)})' for n, b, lk, pq in S.berths)
    rooms = ',\n            '.join(f'new Room("{r}", {d}, {x0}, {z0}, {x1}, {z1}, 0x{c:06X})' for r, d, x0, z0, x1, z1, c in S.rooms)
    lifts = ', '.join(f'{{{x}, {z}}}' for x, z in S.lifts)
    src = f'''package com.starhaven.odyssey;

import net.minecraft.core.Direction;

import java.util.List;
import java.util.Optional;

/**
 * GENERATED by tools/art/generate_odyssey.py from the Odyssey's interior design. Do not edit: change the design and
 * rerun the script (it also rebuilds data/starhaven/odyssey/interior.gz and the deck plans from the same data).
 *
 * <p>All coordinates are local to the interior cell origin ({{@code VesselRecord.cellOrigin()}}): {{@code x}} across the
 * ship (0 = the starboard wall), {{@code z}} along it (0 = the bow), {{@code y}} up from the lower deck floor (the lower deck
 * floor blocks are at y 0, the upper deck floor at y {UPPER}). An anchor is the block position of the thing it names
 * (one above the floor for floor-standing equipment).
 */
public final class OdysseyLayout {{

    public static final int W = {W}, H = {H}, L = {L};
    /** Floor block y of each deck (index 0 = lower deck, 1 = upper deck). */
    public static final int[] DECK_FLOOR_Y = {{{LOWER}, {UPPER}}};

    public record Anchor(int x, int y, int z, Direction facing) {{}}
    /** A hangar bay: its docking port (O-sys places the {{@code docking_port}} there), the widest class it takes, pad centre. */
    public record Bay(int number, Anchor port, int maxWidth, Anchor pad) {{}}
    /** A claimable crew berth: the bunk and locker are placed by the interior builder, the plaque anchor is left for FITOUT. */
    public record Berth(int number, Anchor bunk, Anchor locker, Anchor plaque) {{}}
    /** A room on one deck (inclusive x/z bounds). Two-deck rooms (hangar, engineering) appear once per deck. */
    public record Room(String id, int deck, int x0, int z0, int x1, int z1, int colour) {{}}

    public static final Anchor BOARDING = {janchor(a['BOARDING'])};
    /** Hatches (vessel_hatch, lower half) to step outside. */
    public static final List<Anchor> AIRLOCKS = {jlist(L_['AIRLOCKS'])};
    public static final Anchor HELM = {janchor(a['HELM'])};
    public static final Anchor NAV_TABLE = {janchor(a['NAV_TABLE'])};
    public static final Anchor COMMS = {janchor(a['COMMS'])};
    public static final Anchor ENGINEERING = {janchor(a['ENGINEERING'])};
    public static final Anchor LIFE_SUPPORT = {janchor(a['LIFE_SUPPORT'])};
    public static final Anchor REACTOR = {janchor(a['REACTOR'])};
    public static final Anchor LAB = {janchor(a['LAB'])};
    public static final Anchor MEDICAL = {janchor(a['MEDICAL'])};
    public static final List<Anchor> POWER_TAPS = {jlist(L_['POWER_TAPS'])};
    public static final List<Anchor> OXYGEN_TAPS = {jlist(L_['OXYGEN_TAPS'])};
    /** Deck-map terminals (placed by the interior builder). */
    public static final List<Anchor> DECK_MAPS = {jlist(L_['DECK_MAPS'])};
    /** Status displays (placed by the interior builder). */
    public static final List<Anchor> STATUS_DISPLAYS = {jlist(L_['STATUS_DISPLAYS'])};
    /** Vehicle pads: a charging pad (placed by the interior builder) on a marked apron in the vehicle bay. */
    public static final List<Anchor> VEHICLE_PADS = {jlist(L_['VEHICLE_PADS'])};
    public static final List<Bay> BAYS = List.of(
            {bays});
    public static final List<Berth> BERTHS = List.of(
            {berths});
    public static final List<Room> ROOMS = List.of(
            {rooms});
    /** Elevator Pad columns (x, z): one pad standing on the lower deck (y 1), one on the upper deck (y {UPPER + 1}). */
    public static final int[][] LIFTS = {{{lifts}}};

    private OdysseyLayout() {{}}

    /** The room containing a local position (feet position: lower deck below y {UPPER}, upper deck from y {UPPER + 1}). */
    public static Optional<Room> roomAt(int x, int y, int z) {{
        int deck = y > DECK_FLOOR_Y[1] ? 1 : 0;
        for (Room r : ROOMS) {{
            if (r.deck() == deck && x >= r.x0() && x <= r.x1() && z >= r.z0() && z <= r.z1()) return Optional.of(r);
        }}
        return Optional.empty();
    }}
}}
'''
    with open(JAVA_OUT, 'w') as f:
        f.write(src)
    print('wrote', JAVA_OUT)


# ---- deck plans

ROOM_NAMES = {
    'embarkation': 'Embarkation & Airlocks', 'cargo': 'Cargo Bay', 'central_hall': 'Central Hall', 'workshop': 'Fabrication Workshop',
    'hydroponics': 'Hydroponics', 'corridor_lower': 'Main Corridor', 'life_support': 'Life Support', 'vehicle_bay': 'Vehicle Bay',
    'fuel': 'Fuel Storage', 'hangar_prep': 'Hangar Stores & Prep', 'hangar': 'Hangar', 'reactor': 'Reactor & Main Power',
    'engineering': 'Engineering', 'bridge': 'Bridge', 'navigation': 'Navigation', 'forward_hall': 'Forward Hall',
    'comms': 'Communications', 'lab': 'Science Lab', 'corridor_upper': 'Main Corridor', 'medical': 'Medical Bay',
    'observation': 'Observation Lounge', 'quarters_starboard': 'Crew Quarters (starboard)',
    'quarters_port': 'Crew Quarters (port)', 'gallery_starboard': 'Starboard Gallery', 'gallery_port': 'Port Gallery',
    'galley': 'Common Room & Galley',
}


def block_colour(b, room_colour):
    if b is None or b == AIR:
        return None
    if b == WINDOW:
        return (120, 200, 230)
    if b == FIELD:
        return (90, 160, 230)
    if b.startswith('starhaven:odyssey_hull'):
        return (40, 46, 56)
    if any(k in b for k in ('odyssey_wall_panel', 'odyssey_wainscot', 'odyssey_frame', 'odyssey_vent')):
        return (70, 78, 90)
    if 'habitat_elevator' in b:
        return (60, 220, 180)
    if 'stairs' in b:
        return (200, 200, 210)
    return None


FURN = {'bunk': (150, 120, 220), 'locker': (110, 120, 135), 'chair': (70, 90, 140), 'table': (230, 230, 235),
        'odyssey_sofa': (60, 80, 150), 'odyssey_console': (60, 200, 230), 'odyssey_counter': (220, 210, 190),
        'hydroponic_tray': (90, 170, 80), 'fuel_storage_tank': (230, 130, 50), 'oxygen': (80, 140, 230),
        'battery_bank': (230, 200, 70), 'fabricator': (240, 160, 60), 'research_station': (160, 120, 230),
        'lab_bench': (200, 190, 240), 'equipment_rack': (150, 150, 160), 'odyssey_tank': (90, 170, 220),
        'vessel_hatch': (255, 200, 40), 'vehicle_charging_pad': (90, 220, 110), 'garage_console': (90, 220, 110),
        'deck_map_terminal': (40, 255, 200), 'telescope': (200, 230, 255), 'chest': (180, 140, 80),
        'smoker': (120, 110, 100), 'potted': (90, 170, 80), 'landing_light': (120, 230, 255),
        'odyssey_ceiling_light': (255, 236, 170), 'odyssey_railing': (230, 190, 60), 'odyssey_captain_chair': (40, 200, 190)}


def plan_image(d, scale=8, labels=True):
    y_floor = DECK_FLOOR_Y[d]
    ys = range(y_floor + 1, y_floor + 7) if d == 0 else range(8, 14)
    img = Image.new('RGB', (W * scale, L * scale), (14, 18, 26))
    px = img.load()
    dr = ImageDraw.Draw(img)
    room_col = {}
    for rid, dd, x0, z0, x1, z1, c in S.rooms:
        if dd != d:
            continue
        col = ((c >> 16) & 255, (c >> 8) & 255, c & 255)
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                room_col[(x, z)] = col
    for x in range(W):
        for z in range(L):
            if not inside(x, z):
                continue
            base = room_col.get((x, z))
            floor = S.v[x][y_floor][z]
            if base:
                fill = tuple(int(v * 0.45 + 30) for v in base)
            else:
                fill = (58, 64, 74)
            if floor is None and d == 1:
                fill = (24, 30, 42)
            if floor and ('hazard' in floor):
                fill = (150, 130, 40)
            if floor and 'guide' in floor:
                fill = tuple(min(255, v + 25) for v in fill)
            wall_c = None
            furn_c = None
            for y in ys:
                b = S.v[x][y][z]
                c = block_colour(b, base)
                if c and wall_c is None and (y - y_floor) in (2, 3):
                    wall_c = c
                if b and furn_c is None:
                    for k, fc in FURN.items():
                        if k in b:
                            furn_c = fc
                            break
            if d == 1 and S.v[x][ROOF][z] == FIELD and floor is None:
                fill = (40, 70, 110)
            for i in range(scale):
                for j in range(scale):
                    px[x * scale + i, z * scale + j] = fill
            if wall_c:
                dr.rectangle([x * scale, z * scale, x * scale + scale - 1, z * scale + scale - 1], fill=wall_c)
            elif furn_c:
                m = max(1, scale // 5)
                dr.rectangle([x * scale + m, z * scale + m, x * scale + scale - 1 - m, z * scale + scale - 1 - m], fill=furn_c)
            floor_b = S.v[x][y_floor + 1][z]
            if floor_b == ELEVATOR:
                dr.ellipse([x * scale + 1, z * scale + 1, x * scale + scale - 2, z * scale + scale - 2], outline=(60, 255, 200), width=2)
    # anchors
    for name, (x, y, z, f) in S.anchors.items():
        if (y < 7) == (d == 0):
            dr.rectangle([x * scale, z * scale, x * scale + scale - 1, z * scale + scale - 1], outline=(255, 90, 90), width=2)
    for lst, col in (('POWER_TAPS', (255, 220, 60)), ('OXYGEN_TAPS', (90, 170, 255))):
        for x, y, z, f in S.lists[lst]:
            if (y < 7) == (d == 0):
                dr.rectangle([x * scale, z * scale, x * scale + scale - 1, z * scale + scale - 1], outline=col, width=2)
    if d == 0:
        for n, p, mw, pad, rect in S.bays:
            x0, z0, x1, z1 = rect
            dr.rectangle([x0 * scale, z0 * scale, (x1 + 1) * scale - 1, (z1 + 1) * scale - 1], outline=(255, 255, 255), width=2)
    return img


def font(size):
    for path in ('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', '/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf'):
        if os.path.exists(path):
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


def write_plans():
    names = ('lower', 'upper')
    for d in (0, 1):
        scale = 10
        img = plan_image(d, scale)
        margin_top, margin_side = 70, 230
        out = Image.new('RGB', (img.width + margin_side * 2, img.height + margin_top + 40), (226, 230, 234))
        out.paste(img, (margin_side, margin_top))
        dr = ImageDraw.Draw(out)
        f_big, f_room, f_small = font(22), font(13), font(11)
        title = ('Odyssey - LOWER DECK (floor y 0, rooms y 1-6): industry, hangar, engineering' if d == 0 else
                 'Odyssey - UPPER DECK (floor y 7, rooms y 8-13): command and living')
        dr.text((16, 14), title, fill=(20, 24, 30), font=f_big)
        dr.text((16, 44), 'Bow (z 0) at the top. x 0 = starboard (left here). 1 block = 10 px.', fill=(60, 66, 74), font=f_small)
        seen_labels = set()
        for rid, dd, x0, z0, x1, z1, c in S.rooms:
            if dd != d:
                continue
            name = ROOM_NAMES.get(rid, rid)
            cx, cz = (x0 + x1 + 1) / 2 * scale + margin_side, (z0 + z1 + 1) / 2 * scale + margin_top
            if 'corridor' in rid or 'gallery' in rid:
                # label outside the plan with a leader line
                side_x = 12 if 'starboard' in rid or rid.startswith('corridor') else out.width - margin_side + 12
                continue
            words = name.split(' ')
            lines, line = [], ''
            for w in words:
                if len(line + ' ' + w) > max(8, (x1 - x0) // 1.0):
                    lines.append(line.strip())
                    line = w
                else:
                    line += ' ' + w
            lines.append(line.strip())
            for i, ln in enumerate(lines):
                tw = dr.textlength(ln, font=f_room)
                ty = cz - len(lines) * 8 + i * 16
                dr.rectangle([cx - tw / 2 - 3, ty - 1, cx + tw / 2 + 3, ty + 15], fill=(255, 255, 255))
                dr.text((cx - tw / 2, ty), ln, fill=(20, 24, 30), font=f_room)
        # legend
        legend = [((40, 46, 56), 'protected hull'), ((70, 78, 90), 'partition (decor)'), ((120, 200, 230), 'window'),
                  ((60, 255, 200), 'Elevator Pad (lift)'), ((200, 200, 210), 'stairs'), ((150, 130, 40), 'hazard deck'),
                  ((255, 90, 90), 'system anchor (FITOUT)'), ((255, 220, 60), 'power tap'), ((90, 170, 255), 'oxygen tap'),
                  ((40, 255, 200), 'deck-map terminal'), ((255, 200, 40), 'airlock hatch'), ((90, 220, 110), 'vehicle pad'),
                  ((255, 255, 255), 'hangar bay pad'), ((40, 70, 110), 'open to hangar field above')]
        for i, (col, text) in enumerate(legend):
            y = margin_top + 10 + i * 22
            dr.rectangle([16, y, 32, y + 14], fill=col, outline=(20, 24, 30))
            dr.text((40, y), text, fill=(20, 24, 30), font=f_small)
        y = margin_top + 10 + len(legend) * 22 + 20
        info = []
        if d == 0:
            for n, p, mw, pad, rect in S.bays:
                info.append(f'Bay {n}: ships up to width {mw}')
            info.append(f'Vehicle pads: {len(S.lists["VEHICLE_PADS"])}')
            info.append(f'Airlocks: {len(S.lists["AIRLOCKS"])}')
        else:
            info.append(f'Crew berths: {len(S.berths)}')
        info.append(f'Lifts: {len(S.lifts)}  Stairs: 3')
        for t in info:
            dr.text((16, y), t, fill=(20, 24, 30), font=f_small)
            y += 18
        path = os.path.join(DOC, f'odyssey_deck_{names[d]}.png')
        out.save(path)
        print('wrote', path)
        # in-game deck map texture: 3 px per block, no labels (the screen labels rooms itself)
        gui = plan_image(d, 3, labels=False)
        canvas = Image.new('RGBA', (256, 512), (0, 0, 0, 0))
        canvas.paste(gui, (0, 0))
        os.makedirs(GUI_OUT, exist_ok=True)
        canvas.save(os.path.join(GUI_OUT, f'odyssey_deck_{d}.png'))


def main():
    plan()
    errors, seen, deck_blocks = check()
    rooms = sorted({r[0] for r in S.rooms})
    print(f'{len(rooms)} room ids ({len(S.rooms)} room entries), {len(S.berths)} berths, {len(S.bays)} bays, '
          f'{len(S.lifts)} lifts, {deck_blocks} deck blocks (power/oxygen grids), {len(seen)} reachable standing cells')
    for e in errors:
        print('  CHECK:', e)
    if errors:
        sys.exit('design check failed: nothing written')
    write_data()
    write_java()
    write_plans()


if __name__ == '__main__':
    main()
