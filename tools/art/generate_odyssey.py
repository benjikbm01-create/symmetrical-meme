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

W, H, L = 63, 19, 112          # x across, y up, z along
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
WINDOW = st('vessel_window')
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
        """An O-sys anchor (left as air unless ``expect`` names the block placed here)."""
        if lst:
            self.lists[lst].append((x, y, z, f))
        else:
            self.anchors[name] = (x, y, z, f)
        self.v[x][y][z] = expect if expect else AIR
        self.reserved[(x, y, z)] = expect if expect else AIR


S = Ship()


def half_width(z):
    """Half-width of the hull (wall included) at z: a stepped bow, a straight midship, a slight taper at the stern."""
    if z <= 5:
        return 10
    if z <= 11:
        return 15
    if z <= 17:
        return 21
    if z <= 23:
        return 27
    if z <= 105:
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


def roof_y(x, z):
    if 1 <= z <= 16:
        return 16                       # bridge
    if 46 <= z <= 57 and 4 <= x <= 58:
        return 18                       # observation dome
    return ROOF


# ---------------------------------------------------------------- zones
WELL = (15, 59, 47, 90)                 # hangar well interior (x0, z0, x1, z1), open through both decks
ENG_Z = (103, 110)                      # engineering, open through both decks
STAIR = (24, 26, 19, 26)                # forward stair (x0, x1, z0, z1): rises north->south from the lower hall


def open_through(x, z):
    """Cells where the y 7 deck is absent (hangar well, engineering hall, the forward stairwell)."""
    if WELL[0] <= x <= WELL[2] and WELL[1] <= z <= WELL[3]:
        return True
    if ENG_Z[0] + 3 <= z <= ENG_Z[1] and not outer_wall(x, z):
        return True                     # engineering keeps a y 7 catwalk along its forward wall (z 103-105)
    if STAIR[0] <= x <= STAIR[1] and STAIR[2] <= z <= STAIR[3]:
        return True
    return False


def build_shell():
    rib_every = 6
    for x in range(W):
        for z in range(L):
            if not inside(x, z):
                continue
            ry = roof_y(x, z)
            wall = outer_wall(x, z)
            for y in range(0, ry + 1):
                if wall:
                    b = hull('rib') if (z % rib_every == 0 and y not in (0, 7, ry)) else hull('trim' if y in (1, 8) else 'panel')
                    if y == 0 or y == 7 or y == ry:
                        b = hull('panel')
                    S.v[x][y][z] = b
                elif y == 0:
                    S.v[x][y][z] = deck('plating')
                elif y == 7:
                    S.v[x][y][z] = None if open_through(x, z) else deck('plating')
                elif y == ry:
                    S.v[x][y][z] = hull('ceiling')
                elif y > ROOF and not wall:
                    pass
            # the dome and bridge: everything between the y 14 roof line and the raised roof is open
    # roof lights for the upper deck: a regular grid, offset per row
    for x in range(W):
        for z in range(L):
            if inside(x, z) and not outer_wall(x, z):
                ry = roof_y(x, z)
                if (x - CX) % 5 == 0 and z % 5 == 2 and S.v[x][ry][z] == hull('ceiling'):
                    S.v[x][ry][z] = hull('light')
    # hangar field over the well
    for x in range(WELL[0], WELL[2] + 1):
        for z in range(WELL[1], WELL[3] + 1):
            S.v[x][ROOF][z] = FIELD


def lower_lights(x0, z0, x1, z1, step=5, top='light'):
    """Ceiling lights of a lower-deck room, set into the y 7 deck (their top face matches the room above)."""
    for x in range(x0 + 2, x1 - 1, step):
        for z in range(z0 + 2, z1 - 1, step):
            if S.get(x, 7, z) and S.get(x, 7, z).startswith('starhaven:odyssey_deck'):
                S.set(x, 7, z, deck(top))


def upper_floor(x0, z0, x1, z1, style):
    """Restyle the upper floor of a rectangle (lights below keep their matching light style)."""
    light = {'tile': 'light_tile', 'carpet': 'light_carpet'}.get(style, 'light')
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b = S.get(x, 7, z)
            if b is None or not b.startswith('starhaven:odyssey_deck'):
                continue
            S.v[x][7][z] = deck(light if 'light' in b else style)


def lower_floor(x0, z0, x1, z1, style):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b = S.get(x, 0, z)
            if b is not None and b.startswith('starhaven:odyssey_deck'):
                S.v[x][0][z] = deck(style)


# ---------------------------------------------------------------- partitions and doors

def deck_span(deck_index):
    return (1, 6) if deck_index == 0 else (8, 13)


def wall_x(x, z0, z1, d, kind='living'):
    """Partition along z at column x on deck d (1 block thick, ordinary decor blocks)."""
    y0, y1 = deck_span(d)
    for z in range(z0, z1 + 1):
        if not inside(x, z) or outer_wall(x, z):
            continue
        for y in range(y0, y1 + 1):
            S.set(x, y, z, partition(kind, y - y0))


def wall_z(z, x0, x1, d, kind='living'):
    y0, y1 = deck_span(d)
    for x in range(x0, x1 + 1):
        if not inside(x, z) or outer_wall(x, z):
            continue
        for y in range(y0, y1 + 1):
            S.set(x, y, z, partition(kind, y - y0))


def partition(kind, level):
    if kind == 'glass':
        return WINDOW if 1 <= level <= 4 else (WAINSCOT if level == 0 else PANEL)
    if kind == 'industrial':
        return PANEL_DARK if level != 0 else WAINSCOT
    return WAINSCOT if level == 0 else PANEL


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
                if S.get(side, y0 + 2, zc - half - 2) is None:
                    pass
                S.set(side, y0 + 2, zc - half - 2 + (0 if f == 'west' else 0), st('odyssey_sign', facing=f, room=sign))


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
    S.lifts.append((x, z))
    S.anchor(None, x, 0, z, expect=ELEVATOR, lst=None) if False else None
    S.v[x][0][z] = ELEVATOR
    S.v[x][7][z] = ELEVATOR
    S.reserved[(x, 0, z)] = ELEVATOR
    S.reserved[(x, 7, z)] = ELEVATOR
    for y in (1, 2, 8, 9):
        S.reserved[(x, y, z)] = AIR
        S.v[x][y][z] = AIR


def deck_map(x, y, z, f):
    S.lists['DECK_MAPS'].append((x, y, z, f))
    S.set(x, y, z, facing('deck_map_terminal', f))
    S.reserved[(x, y, z)] = facing('deck_map_terminal', f)


def status_display(x, y, z, f):
    S.lists['STATUS_DISPLAYS'].append((x, y, z, f))
    S.set(x, y, z, facing('status_display', f))
    S.reserved[(x, y, z)] = facing('status_display', f)


def lamp(x, y, z, f):
    S.set(x, y, z, facing('wall_lamp', f))


def strip(x, y, z, f):
    S.set(x, y, z, facing('odyssey_light_strip', f))


# ============================================================================================ the plan

def plan():
    build_shell()

    # ---------------------------------------------------------------- LOWER DECK (y 0, rooms y 1-6)
    # 1. Embarkation & airlocks (z 1-16): hatches both sides, suit racks, refill stations, the boarding point.
    room('embarkation', 0, 11, 1, 51, 16, 0x5aa0c8)
    wall_z(17, 0, 62, 0, 'living')
    door_z(17, CX, 0, width=5, sign='cargo', sign_side='north')
    lower_lights(11, 1, 51, 16, step=4)
    lower_floor(11, 1, 51, 16, 'plating')
    for x in range(26, 37):
        S.set(x, 0, 9, deck('guide'))
    # forward observation windows of the lower terraces
    for z in range(L):
        for x in range(W):
            if outer_wall(x, z) and z <= 23 and inside(x, z + 1) and not outer_wall(x, z + 1) and not inside(x, z - 1) if z > 0 else (outer_wall(x, z) and z == 0):
                for y in (2, 3, 4):
                    S.set(x, y, z, WINDOW)
    # airlock hatches in the terrace side walls (x 10 starboard, x 52 port at z 13-14)
    for hx, f in ((10, 'east'), (52, 'west')):
        S.anchor(None, hx, 1, 14, f, expect=facing('vessel_hatch', f), lst='AIRLOCKS')
        S.set(hx, 2, 14, facing('vessel_hatch', f))
        S.reserved[(hx, 2, 14)] = facing('vessel_hatch', f)
        for z in (12, 13, 15, 16):
            S.set(hx, 1, z, hull('dark'))
            S.set(hx, 2, z, hull('dark'))
        S.set(hx, 3, 14, hull('vent'))
        for dz in (-1, 1):
            S.set(hx + (1 if f == 'east' else -1), 4, 14 + dz, facing('wall_lamp', f))
        # hazard apron in front of the hatch
        for dx in range(1, 4):
            for dz in (-1, 0, 1):
                S.set(hx + (dx if f == 'east' else -dx), 0, 14 + dz, deck('hazard'))
        sign_at(hx + (1 if f == 'east' else -1), 3, 12, f, 'airlock')
    S.anchors['BOARDING'] = (CX, 1, 10, 'north')
    S.reserved[(CX, 1, 10)] = AIR
    S.reserved[(CX, 2, 10)] = AIR
    # suit racks and lockers along the bow terrace walls, refill stations either side
    for x in (17, 18, 19):
        S.set(x, 1, 8, facing('equipment_rack', 'east' if x == 17 else 'south'))
    for x in (43, 44, 45):
        S.set(x, 1, 8, facing('equipment_rack', 'south'))
    for x, f in ((22, 'south'), (40, 'south')):
        S.set(x, 1, 3, machine('oxygen_refill_station', f))
    for z in (2, 3, 4):
        S.set(22, 1, z + 1, facing('locker', 'east'))
        S.set(40, 1, z + 1, facing('locker', 'west'))
    for x in range(27, 36):
        if x != CX:
            S.set(x, 1, 2, facing('odyssey_counter', 'south'))
    deck_map(CX, 2, 1, 'south')
    sign_at(29, 3, 1, 'south', 'airlock')
    sign_at(33, 3, 1, 'south', 'hangar')
    for x in (13, 49):
        S.set(x, 1, 16, facing('odyssey_sofa', 'north'))
        S.set(x + 1, 1, 16, facing('odyssey_sofa', 'north'))
    status_display(CX - 3, 3, 16, 'north')
    for x in (14, 48):
        S.set(x, 1, 12, TANK)

    # 2. Cargo bay (starboard), central hall with the forward stair and lift, fabrication workshop (port)
    room('cargo', 0, 5, 18, 21, 28, 0xc89a4a)
    room('central_hall', 0, 23, 18, 39, 28, 0x8fa4b8)
    room('workshop', 0, 41, 18, 57, 28, 0xd07a3a)
    wall_x(22, 18, 28, 0, 'industrial')
    wall_x(40, 18, 28, 0, 'industrial')
    wall_z(29, 0, 62, 0, 'industrial')
    door_x(22, 23, 0, width=3, sign='cargo', sign_side='east')
    door_x(40, 23, 0, width=3, sign='workshop', sign_side='west')
    lower_lights(5, 18, 21, 28)
    lower_lights(41, 18, 57, 28)
    lower_floor(5, 18, 21, 28, 'grate')
    lower_floor(41, 18, 57, 28, 'grate')
    # cargo: aisles of lockers two high, crates of chests at the ends
    for z in (19, 22, 25):
        for x in range(7, 20):
            if x in (12, 13):
                continue
            f = 'south' if z != 25 else 'north'
            S.set(x, 1, z, facing('locker', f))
            S.set(x, 2, z, facing('locker', f))
    for z in (20, 21, 23, 24, 26, 27):
        for x in (7, 8):
            pass
    for x in (6, 20):
        for z in range(19, 28):
            if z % 3 == 1:
                S.set(x, 1, z, st('minecraft:chest', facing='east' if x == 6 else 'west', type='single', waterlogged='false'))
    for z in (20, 23, 26):
        strip(21, 4, z, 'west')
    sign_at(21, 3, 19, 'west', 'cargo')
    # workshop: two fabricators, lab benches, equipment racks, a parts locker wall
    S.set(43, 1, 19, facing('fabricator', 'south'))
    S.set(47, 1, 19, facing('fabricator', 'south'))
    for x in (44, 45, 46):
        S.set(x, 1, 19, facing('odyssey_counter', 'south'))
    for x in (49, 50, 51, 52, 53):
        S.set(x, 1, 19, facing('locker', 'south'))
        S.set(x, 2, 19, facing('locker', 'south'))
    for z in (23, 24, 25):
        S.set(56, 1, z, facing('lab_bench', 'west'))
    S.set(56, 1, 21, facing('equipment_rack', 'west'))
    S.set(56, 1, 27, facing('equipment_rack', 'west'))
    for x in (46, 47, 48):
        S.set(x, 1, 24, TABLE)
    S.set(46, 1, 25, facing('chair', 'north'))
    S.set(48, 1, 25, facing('chair', 'north'))
    S.set(45, 1, 27, BATTERY_BANK)
    for x in (43, 50, 54):
        strip(x, 4, 18, 'south')
    status_display(41, 3, 26, 'east')
    # central hall: forward stair (rises south), lift, deck map, signs
    for i, z in enumerate(range(STAIR[2], STAIR[3] + 1)):
        y = 1 + i
        if y > 7:
            break
        for x in range(STAIR[0], STAIR[1] + 1):
            S.set(x, y, z, stairs('south'))
            for yy in range(1, y):
                S.set(x, yy, z, PANEL)
    # landing on the upper deck at z 27 is the deck itself; railings around the stairwell upstairs
    S.set(CX + 4, 0, 24, None)
    lift(36, 24)
    S.set(36, 3, 22, facing('odyssey_light_strip', 'south'))
    deck_map(30, 2, 18, 'south')
    sign_at(34, 3, 18, 'south', 'elevator')
    lower_lights(23, 18, 39, 28, step=4)
    for z in range(18, 29):
        S.set(CX, 0, z, deck('guide'))

    # 3. Hydroponics (starboard), main corridor, life support (port)
    room('hydroponics', 0, 1, 30, 27, 44, 0x5cb85c)
    room('corridor_lower', 0, 29, 30, 33, 44, 0x8fa4b8)
    room('life_support', 0, 35, 30, 61, 44, 0x4a86d0)
    wall_x(28, 30, 44, 0, 'glass')
    wall_x(34, 30, 44, 0, 'industrial')
    wall_z(45, 0, 62, 0, 'industrial')
    door_z(29, CX, 0, width=5)
    door_x(28, 37, 0, width=3, sign='hydroponics', sign_side='east')
    door_x(34, 37, 0, width=3, sign='life_support', sign_side='west')
    lower_floor(29, 30, 33, 44, 'guide')
    for z in range(30, 45):
        for x in (29, 30, 32, 33):
            S.set(x, 0, z, deck('plating'))
    lower_floor(1, 30, 27, 44, 'tile')
    lower_floor(35, 30, 61, 44, 'grate')
    for x in range(30, 34):
        for z in range(30, 45):
            pass
    # hydroponics: long rows of trays with crops under bright grow lights
    crops = ('minecraft:wheat[age=6]', 'minecraft:carrots[age=7]', 'minecraft:potatoes[age=6]', 'minecraft:beetroots[age=3]')
    for row, z in enumerate((32, 33, 36, 37, 40, 41)):
        for x in range(3, 26):
            if x in (9, 10, 17, 18):
                continue
            S.set(x, 1, z, HYDRO)
            S.set(x, 2, z, crops[(row + x // 8) % 4])
    for z in (32, 36, 40):
        for x in range(4, 26, 3):
            S.set(x, 7, z if z != 32 else 33, deck('light_tile'))
            S.set(x, 7, z + 1 if z != 32 else 32, deck('light_tile'))
    for x in (2, 26):
        for z in (31, 35, 39, 43):
            S.set(x, 1, z, TANK)
    S.set(26, 1, 43, facing('locker', 'west'))
    S.set(2, 1, 43, facing('locker', 'east'))
    for z in (34, 38, 42):
        S.set(1, 3, z, facing('odyssey_light_strip', 'east'))
    status_display(27, 3, 31, 'west')
    # life support: water reservoirs, oxygen generators, storage tanks, distributor, pressure displays
    S.anchor('LIFE_SUPPORT', 48, 1, 37, 'north')
    for x in (42, 45, 51, 54):
        S.set(x, 1, 31, machine('oxygen_generator', 'south'))
    for x in range(36, 61, 2):
        S.set(x, 1, 43, st('large_oxygen_storage_tank', level=0))
        S.set(x, 2, 43, TANK)
    for z in (33, 35, 37, 39, 41):
        S.set(60, 1, z, TANK)
        S.set(60, 2, z, TANK)
        S.set(60, 3, z, TANK)
    for z in (33, 36, 39):
        S.set(36, 1, z, st('oxygen_storage_tank', level=0))
    S.set(48, 1, 35, machine('oxygen_distributor', 'south'))
    S.anchor(None, 40, 1, 37, 'east', lst='OXYGEN_TAPS')
    S.anchor(None, 56, 1, 37, 'west', lst='POWER_TAPS')
    status_display(47, 4, 30, 'south')
    status_display(49, 4, 30, 'south')
    for z in (32, 40):
        for x in range(38, 59):
            S.set(x, 5, z, conduit('x'))
    lower_lights(35, 30, 61, 44, step=5)
    lower_lights(1, 30, 27, 44, step=6, top='light_tile')
    for z in range(31, 45, 4):
        S.set(33, 4, z, facing('wall_lamp', 'west'))
        S.set(29, 4, z, facing('wall_lamp', 'east'))

    # 4. Vehicle bay (centre, opens into the hangar), fuel storage (starboard), hangar stores and prep (port)
    room('vehicle_bay', 0, 15, 46, 47, 57, 0xb8b04a)
    room('fuel', 0, 1, 46, 13, 90, 0xe0663a)
    room('hangar_prep', 0, 49, 46, 61, 90, 0x9a7ad0)
    wall_x(14, 46, 91, 0, 'industrial')
    wall_x(48, 46, 91, 0, 'industrial')
    door_z(45, CX, 0, width=5, sign='hangar', sign_side='north')
    door_x(14, 51, 0, width=3, sign='fuel', sign_side='east')
    door_x(48, 51, 0, width=3)
    door_x(14, 75, 0, width=5)
    door_x(48, 75, 0, width=5, sign='workshop', sign_side='west')
    lower_floor(15, 46, 47, 57, 'plating')
    lower_lights(15, 46, 47, 57, step=5)
    # vehicle pads: rover, exosuit, submersible, each on a charging pad with a marked apron
    for i, x in enumerate((20, 31, 42)):
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                if max(abs(dx), abs(dz)) == 3:
                    S.set(x + dx, 0, 51 + dz, deck('hazard'))
                else:
                    S.set(x + dx, 0, 51 + dz, deck('pad'))
        S.v[x][0][51] = deck('pad')
        S.anchor(None, x, 1, 51, 'south', expect=CHARGING, lst='VEHICLE_PADS')
    S.set(CX, 1, 46, machine('garage_console', 'south'))
    deck_map(26, 2, 46, 'south')
    for x in (16, 17, 18, 44, 45, 46):
        S.set(x, 1, 46, facing('equipment_rack', 'south'))
    for x in (24, 38):
        S.set(x, 1, 46, machine('oxygen_refill_station', 'south'))
    # fuel storage: rows of fuel tanks (bay 1's port is within reach of the inboard row)
    for z in range(48, 89):
        if z % 4 == 0:
            continue
        for x in (2, 3, 7, 8):
            if z in (74, 75, 76) or (50 <= z <= 52 and x >= 7):
                continue
            S.set(x, 1, z, st('fuel_storage_tank', level=0))
            if x in (2, 7):
                S.set(x, 2, z, st('fuel_storage_tank', level=0))
    for z in range(46, 91):
        for x in (1, 4, 5, 6, 9):
            pass
    lower_floor(1, 46, 13, 90, 'grate')
    for z in range(47, 91):
        S.set(11, 0, z, deck('guide'))
    for z in range(48, 91, 5):
        S.set(13, 4, z, facing('wall_lamp', 'west'))
        S.set(1, 4, z, facing('wall_lamp', 'east'))
    for z in (49, 66, 83):
        status_display(13, 3, z + 1, 'west')
    for z in range(47, 91, 8):
        S.set(5, 6, z, conduit('x'))
        for x in range(1, 14):
            S.set(x, 6, z, conduit('x'))
    lower_lights(1, 46, 13, 90, step=5)
    # hangar stores and prep: suit racks, refill stations, battery banks, lockers, a parts counter
    lower_floor(49, 46, 61, 90, 'plating')
    for z in range(47, 91):
        S.set(51, 0, z, deck('guide'))
    for z in range(48, 72, 3):
        S.set(60, 1, z, facing('equipment_rack', 'west'))
        S.set(60, 1, z + 1, facing('locker', 'west'))
        S.set(60, 2, z + 1, facing('locker', 'west'))
    for z in (56, 62, 68):
        S.set(54, 1, z, machine('oxygen_refill_station', 'east'))
    for z in range(78, 89):
        S.set(60, 1, z, BATTERY_BANK if z % 2 else facing('locker', 'west'))
    for z in (80, 84):
        S.set(55, 1, z, TABLE)
        S.set(56, 1, z, TABLE)
        S.set(55, 1, z + 1, facing('chair', 'north'))
    S.anchor(None, 57, 1, 75, 'west', lst='POWER_TAPS')
    S.anchor(None, 57, 1, 77, 'west', lst='OXYGEN_TAPS')
    for z in range(48, 91, 5):
        S.set(61, 4, z, facing('wall_lamp', 'west'))
        S.set(49, 4, z, facing('wall_lamp', 'east'))
    lower_lights(49, 46, 61, 90, step=5)
    status_display(61, 3, 73, 'west')

    # 5. The hangar (two decks high, open to space through the field): one large and two small bays
    room('hangar', 0, WELL[0], WELL[1], WELL[2], WELL[3], 0xe8c440)
    room('hangar', 1, WELL[0], WELL[1], WELL[2], WELL[3], 0xe8c440)
    for x in range(WELL[0], WELL[2] + 1):
        for z in range(WELL[1], WELL[3] + 1):
            S.set(x, 0, z, deck('plating'))
    for z in range(WELL[1], WELL[3] + 1):
        for x in (30, 31, 32):
            S.set(x, 0, z, deck('guide') if x == CX else deck('plating'))

    def bay(number, port_x, port_z, f, max_width, length):
        pad_d = max_width / 2.0 + 1.5
        step = 1 if f == 'east' else -1
        cx = port_x + 0.5 + step * pad_d
        x_lo = int(port_x + step * 1) if step > 0 else int(port_x - (max_width + 2))
        x_hi = x_lo + max_width + 1
        z_lo, z_hi = port_z - length // 2 - 1, port_z + length // 2 + 1
        for x in range(min(x_lo, x_hi), max(x_lo, x_hi) + 1):
            for z in range(z_lo, z_hi + 1):
                edge = x in (x_lo, x_hi) or z in (z_lo, z_hi)
                S.set(x, 0, z, deck('hazard' if edge else 'pad'))
        for x, z in ((x_lo, z_lo), (x_hi, z_lo), (x_lo, z_hi), (x_hi, z_hi)):
            S.set(x, 0, z, LANDING_LIGHT)
        S.anchor(None, port_x, 1, port_z, f, lst=None) if False else None
        port = (port_x, 1, port_z, f)
        S.v[port_x][1][port_z] = AIR
        S.reserved[(port_x, 1, port_z)] = AIR
        pad = (int(cx - 0.5) if step > 0 else int(cx - 0.5), 1, port_z, 'north' if f in ('east', 'west') else f)
        S.bays.append((number, port, max_width, pad, (min(x_lo, x_hi), z_lo, max(x_lo, x_hi), z_hi)))
        # bay number board over the port and a sign
        sign_at(port_x - step, 4, port_z, f, 'hangar')
        S.set(port_x - step, 5, port_z, facing('odyssey_light_strip', f))

    bay(1, 15, 70, 'east', 7, 9)
    bay(2, 47, 65, 'west', 4, 7)
    bay(3, 47, 81, 'west', 4, 7)
    # fuel tanks beside the small bays' ports (in reach of them: Docks.TANK_RANGE)
    for z in (62, 68, 78, 84):
        S.set(47, 1, z, st('fuel_storage_tank', level=0))
    # the hangar walls: lower deck walls are the fuel/prep partitions; upper deck walls are gallery glass
    for z in range(WELL[1], WELL[3] + 1):
        for x in (14, 48):
            S.set(x, 7, z, hull('rib') if z % 6 == 0 else hull('dark'))
    # forward wall of the well on the lower deck is open to the vehicle bay (a wide arch between beams)
    for x in range(WELL[0], WELL[2] + 1):
        S.set(x, 7, 58, hull('dark'))
        S.set(x, 6, 58, hull('dark') if x % 4 == 3 else None)
    for x in (15, 23, 39, 47):
        for y in range(1, 7):
            S.set(x, y, 58, beam('y'))
    # lights on the hangar walls (lower and upper), beams up the walls
    for z in range(WELL[1] + 2, WELL[3], 6):
        for y in (5, 12):
            S.set(15, y, z, facing('odyssey_light_strip', 'east'))
            S.set(47, y, z, facing('odyssey_light_strip', 'west'))
    for z in range(WELL[1], WELL[3] + 1, 8):
        for y in range(1, 14):
            if S.get(15, y, z) is None and z not in (65, 70, 81):
                S.set(15, y, z, beam('y'))
            if S.get(47, y, z) is None and z not in (65, 70, 81):
                S.set(47, y, z, beam('y'))
    # aft hangar: prep area with racks and a cargo lift platform
    for x in range(24, 39):
        for z in (88, 89, 90):
            S.set(x, 0, z, deck('hazard') if z == 88 else deck('grate'))
    for x in (25, 27, 35, 37):
        S.set(x, 1, 90, facing('locker', 'north'))
        S.set(x, 2, 90, facing('locker', 'north'))
    for x in (26, 36):
        S.set(x, 1, 90, facing('equipment_rack', 'north'))
    deck_map(CX, 2, 90, 'north')
    sign_at(29, 4, 90, 'north', 'reactor')
    sign_at(33, 4, 90, 'north', 'engineering')
    status_display(CX, 4, 90, 'north')
    # ceiling cranes: beams across the top of the well
    for z in (58, 91):
        for x in range(WELL[0], WELL[2] + 1):
            if S.get(x, 13, z) in (None, AIR):
                S.set(x, 13, z, beam('x'))

    # 6. Reactor and main power (z 92-101)
    wall_z(91, 0, 62, 0, 'industrial')
    room('reactor', 0, 1, 92, 61, 101, 0xe04848)
    wall_z(102, 0, 62, 0, 'industrial')
    door_z(91, CX, 0, width=5, sign='reactor', sign_side='north')
    door_z(91, 11, 0, width=3)
    door_z(91, 51, 0, width=3)
    lower_floor(1, 92, 61, 101, 'grate')
    # the core: a glass-walled drum lit from within, hazard ring on the floor
    for x in range(27, 36):
        for z in range(93, 101):
            dx, dz = x - CX, z - 96.5
            r = (dx * dx + dz * dz) ** 0.5
            if r <= 4.6:
                S.set(x, 0, z, deck('hazard'))
            if r <= 3.2:
                for y in range(1, 7):
                    S.set(x, y, z, WINDOW if r > 2.2 else CEIL_LIGHT)
                S.set(x, 1, z, hull('dark') if r > 2.2 else CEIL_LIGHT)
                S.set(x, 6, z, hull('dark'))
    S.anchor('REACTOR', CX, 1, 92, 'north')
    for x in range(4, 59, 3):
        if abs(x - CX) > 6:
            S.set(x, 1, 101, BATTERY_BANK)
            S.set(x, 2, 101, BATTERY_BANK)
    for x in (8, 54):
        for z in (94, 97):
            S.set(x, 1, z, BATTERY_BANK)
    for z in range(93, 101):
        for x in (1, 61):
            S.set(x, 5, z, conduit('z'))
    for x in range(1, 62):
        if abs(x - CX) > 4:
            S.set(x, 6, 96, conduit('x'))
    S.anchor(None, 22, 1, 92, 'south', lst='POWER_TAPS')
    status_display(24, 3, 101, 'north')
    status_display(38, 3, 101, 'north')
    lower_lights(1, 92, 61, 101, step=5)
    for x in (2, 60):
        S.set(x, 4, 94, facing('wall_lamp', 'east' if x == 2 else 'west'))
        S.set(x, 4, 99, facing('wall_lamp', 'east' if x == 2 else 'west'))
    lift(46, 94)

    # 7. Engineering (z 103-110, open through both decks): drive cores, conduits, catwalk at the y 7 level
    room('engineering', 0, 3, 103, 59, 110, 0xff8a30)
    room('engineering', 1, 3, 103, 59, 110, 0xff8a30)
    door_z(102, CX, 0, width=5, sign='engineering', sign_side='north')
    door_z(102, 14, 0, width=3)
    door_z(102, 48, 0, width=3)
    lower_floor(1, 103, 61, 110, 'grate')
    # drive cores against the stern wall: three, each a lit column wrapped in conduit
    for cx in (12, 31, 50):
        for y in range(1, 14):
            for dx in (-2, -1, 0, 1, 2):
                for z in (109, 110):
                    edge = abs(dx) == 2
                    if y in (1, 13):
                        S.set(cx + dx, y, z, hull('dark'))
                    else:
                        S.set(cx + dx, y, z, conduit('y') if edge else (CEIL_LIGHT if z == 110 or abs(dx) == 0 else WINDOW))
            S.set(cx, y, 108, WINDOW if y not in (1, 13) else hull('dark'))
        for dz in range(-2, 3):
            pass
        for x in range(cx - 3, cx + 4):
            S.set(x, 0, 107, deck('hazard'))
        S.set(cx - 3, 1, 108, facing('railing', 'east') if False else st('odyssey_railing', facing='south'))
        S.set(cx + 3, 1, 108, st('odyssey_railing', facing='south'))
    # catwalk at the y 7 level along the forward engineering wall (z 103-105), railings on the open side
    for x in range(3, 60):
        if inside(x, 105) and not outer_wall(x, 105):
            S.set(x, 7, 103, deck('grate'))
            S.set(x, 7, 104, deck('grate'))
            S.set(x, 7, 105, deck('grate'))
            S.set(x, 8, 105, st('odyssey_railing', facing='north'))
    # stairs up to the catwalk on both sides
    for i in range(7):
        for x, z in ((4 + i, 106), (58 - i, 106)):
            f = 'east' if x < CX else 'west'
            S.set(x, 1 + i, z, stairs(f))
            for yy in range(1, 1 + i):
                S.set(x, yy, z, PANEL_DARK)
    for i in range(7):
        S.set(4 + i, 8 + 0, 106, None) if False else None
    S.set(10, 8, 105, None)
    S.set(52, 8, 105, None)
    S.set(11, 8, 105, None)
    S.set(51, 8, 105, None)
    S.anchor('ENGINEERING', CX, 8, 104, 'south')
    for x in (25, 28, 34, 37):
        S.set(x, 8, 104, facing('odyssey_console', 'south'))
    status_display(CX - 4, 10, 102, 'south')
    status_display(CX + 4, 10, 102, 'south')
    for x in range(3, 60, 4):
        for y in (12,):
            if inside(x, 110):
                S.set(x, y, 103, facing('odyssey_light_strip', 'south'))
    for z in range(103, 111):
        for y in (3, 10):
            S.set(4 if z < 106 else 7, y, z, facing('odyssey_light_strip', 'east'))
            S.set(58 if z < 106 else 55, y, z, facing('odyssey_light_strip', 'west'))
    # horizontal conduit runs along the stern and up the sides
    for x in range(4, 59):
        if abs(x - 12) > 2 and abs(x - 31) > 2 and abs(x - 50) > 2:
            S.set(x, 4, 110, conduit('x'))
            S.set(x, 11, 110, conduit('x'))
    deck_map(20, 9, 102, 'south')
    sign_at(42, 10, 102, 'south', 'engineering')
    S.set(CX, 1, 104, facing('engineering_console', 'south')) if False else None
    for x in (22, 40):
        S.set(x, 1, 103, BATTERY_BANK)
    S.set(CX, 7, 104, deck('grate'))

    # main corridors' lighting on the lower deck
    lower_lights(29, 30, 33, 44, step=4)

    # ---------------------------------------------------------------- UPPER DECK (y 7, rooms y 8-13)
    # 1. Bridge (z 1-16): stepped forward windows, captain's dais, helm, navigation and comms positions, passenger row
    room('bridge', 1, 11, 1, 51, 16, 0x3fc8e0)
    wall_z(17, 0, 62, 1, 'glass')
    door_z(17, CX, 1, width=5, sign='bridge', sign_side='south')
    upper_floor(11, 1, 51, 16, 'carpet')
    for x in range(W):
        for z in range(0, 18):
            if outer_wall(x, z):
                front = not inside(x, z - 1) if z > 0 else True
                for y in range(9, 16):
                    if front or (9 <= y <= 13 and z % 6 != 0):
                        S.set(x, y, z, WINDOW)
    for x in range(22, 41):
        for z in (3, 4, 7, 8):
            if S.get(x, 16, z) == hull('ceiling'):
                S.set(x, 16, z, WINDOW)
    S.anchor('HELM', CX, 8, 4, 'north')
    S.set(CX, 8, 5, facing('chair', 'north'))
    for x in (CX - 2, CX - 1, CX + 1, CX + 2):
        S.set(x, 8, 4, facing('odyssey_console', 'south' if False else 'north'))
    for x, f in ((25, 'north'), (37, 'north')):
        S.set(x, 8, 7, facing('odyssey_console', f))
        S.set(x - 1, 8, 7, facing('odyssey_console', f))
        S.set(x + 1, 8, 7, facing('odyssey_console', f))
        S.set(x, 8, 8, facing('chair', 'north'))
    # captain's dais
    for x in range(CX - 2, CX + 3):
        for z in range(10, 14):
            S.set(x, 8, z, deck('carpet') if False else GRATE if False else st('odyssey_carpet'))
    S.set(CX, 9, 11, facing('odyssey_captain_chair', 'north'))
    for x in (CX - 3, CX + 3):
        S.set(x, 8, 11, stairs('south' if False else ('east' if x < CX else 'west')))
    for x in (CX - 2, CX + 2):
        S.set(x, 9, 11, facing('odyssey_console', 'north'))
    # passenger stations: two rows of seats with consoles
    for x in list(range(16, 24)) + list(range(39, 47)):
        if x in (19, 20, 42, 43):
            continue
        S.set(x, 8, 14, facing('odyssey_console', 'north'))
        S.set(x, 8, 15, facing('chair', 'north'))
    status_display(13, 10, 13, 'east')
    status_display(49, 10, 13, 'west')
    status_display(CX - 6, 10, 16, 'north')
    status_display(CX + 6, 10, 16, 'north')
    for x in (19, 43):
        S.set(x, 8, 16, st('minecraft:potted_azalea_bush'))
    deck_map(CX - 3, 9, 16, 'north')

    # 2. Navigation (starboard), forward hall with the stair and lift, communications (port)
    room('navigation', 1, 5, 18, 21, 28, 0x2fa0d8)
    room('forward_hall', 1, 23, 18, 39, 28, 0x8fa4b8)
    room('comms', 1, 41, 18, 57, 28, 0x46b4a8)
    wall_x(22, 18, 28, 1)
    wall_x(40, 18, 28, 1)
    wall_z(29, 0, 62, 1)
    door_x(22, 23, 1, sign='navigation', sign_side='east')
    door_x(40, 23, 1, sign='comms', sign_side='west')
    upper_floor(5, 18, 21, 28, 'carpet')
    upper_floor(41, 18, 57, 28, 'carpet')
    upper_floor(23, 18, 39, 28, 'plating')
    S.anchor('NAV_TABLE', 13, 8, 23, 'north')
    for dx, dz, f in ((-2, 0, 'east'), (2, 0, 'west'), (0, -2, 'south'), (0, 2, 'north')):
        S.set(13 + dx, 8, 23 + dz, facing('chair', f))
    for x in range(8, 20, 2):
        S.set(x, 8, 18, facing('odyssey_console', 'south'))
    for z in (20, 22, 24, 26):
        S.set(6, 8, z, facing('odyssey_console', 'east'))
    S.set(20, 8, 27, facing('locker', 'north'))
    S.set(8, 8, 27, st('minecraft:potted_fern'))
    status_display(21, 10, 26, 'west')
    S.anchor('COMMS', 49, 8, 23, 'north')
    for x in range(44, 55, 2):
        S.set(x, 8, 18, facing('odyssey_console', 'south'))
        S.set(x, 8, 19, facing('chair', 'north'))
    for z in (21, 23, 25):
        S.set(56, 8, z, facing('odyssey_console', 'west'))
    S.set(55, 8, 23, facing('chair', 'east'))
    status_display(41, 10, 26, 'east')
    S.set(54, 8, 27, st('minecraft:potted_fern'))
    # forward hall: stairwell railings, lift, benches, deck map
    for z in range(STAIR[2], STAIR[3] + 1):
        S.set(STAIR[0] - 1, 8, z, st('odyssey_railing', facing='east'))
        S.set(STAIR[1] + 1, 8, z, st('odyssey_railing', facing='west'))
    for x in range(STAIR[0], STAIR[1] + 1):
        S.set(x, 8, STAIR[2] - 1 if False else STAIR[2], None)
    for x in range(STAIR[0] - 1, STAIR[1] + 2):
        S.set(x, 8, STAIR[2] - 1, st('odyssey_railing', facing='south'))
    deck_map(30, 9, 18, 'south')
    sign_at(34, 10, 18, 'south', 'bridge')
    arrow_at(35, 10, 18, 'south', 'up')
    sign_at(30, 10, 28, 'north', 'observation')
    arrow_at(31, 10, 28, 'north', 'down')
    for x in (33, 34, 37, 38):
        S.set(x, 8, 27, facing('odyssey_sofa', 'north'))
    S.set(38, 8, 19, st('minecraft:potted_azalea_bush'))
    door_z(29, CX, 1, width=5)

    # 3. Laboratory (starboard), corridor, medical bay (port)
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
    S.anchor('LAB', 14, 8, 37, 'north')
    S.set(8, 8, 31, machine('research_station', 'south'))
    S.set(20, 8, 31, machine('research_station', 'south'))
    for x in range(3, 26, 1):
        if x in (8, 20, 13, 14, 15):
            continue
        S.set(x, 8, 31, facing('lab_bench', 'south'))
    for x in range(4, 25, 1):
        if 12 <= x <= 16:
            continue
        S.set(x, 8, 41, facing('lab_bench', 'north'))
    for x in (6, 10, 18, 22):
        S.set(x, 8, 40, facing('chair', 'south'))
        S.set(x, 8, 32, facing('chair', 'north'))
    S.set(2, 8, 37, facing('locker', 'east'))
    S.set(2, 8, 38, facing('locker', 'east'))
    S.set(2, 8, 36, facing('equipment_rack', 'east'))
    S.set(26, 8, 43, TANK)
    for x in (13, 15):
        S.set(x, 8, 37, TABLE)
    status_display(1, 10, 34, 'east')
    status_display(1, 10, 40, 'east')
    S.set(26, 8, 31, st('minecraft:potted_fern'))
    S.anchor('MEDICAL', 48, 8, 37, 'north')
    for z in (31, 35, 39, 43):
        S.set(59, 8, z, facing('bunk', 'west'))
        S.set(60, 10, z, facing('wall_lamp', 'west'))
        S.set(57, 8, z, facing('odyssey_console', 'east') if z != 43 else facing('odyssey_console', 'east'))
    for x in range(38, 46):
        S.set(x, 8, 43, facing('locker', 'north') if x % 2 else facing('odyssey_counter', 'north'))
    S.set(36, 8, 31, machine('oxygen_refill_station', 'east'))
    S.set(46, 8, 31, facing('odyssey_counter', 'south'))
    S.set(47, 8, 31, facing('odyssey_counter', 'south'))
    S.set(49, 8, 31, facing('odyssey_counter', 'south'))
    S.set(50, 8, 31, facing('odyssey_counter', 'south'))
    status_display(48, 11, 30, 'south')
    S.set(37, 8, 43, st('minecraft:potted_azalea_bush'))
    sign_at(61 - 1, 11, 37, 'west', 'medical')

    # 4. Observation lounge (z 46-57, the heart of the ship): panoramic windows both sides, glass dome, a view down
    #    into the hangar through its aft glass wall
    room('observation', 1, 1, 46, 61, 57, 0x3ab8d8)
    wall_z(58, 0, 62, 1, 'glass')
    door_z(45, CX, 1, width=5, sign='observation', sign_side='north')
    door_z(58, 11, 1, width=3, sign='quarters', sign_side='north')
    door_z(58, 51, 1, width=3, sign='quarters', sign_side='north')
    upper_floor(1, 46, 61, 57, 'carpet')
    for z in range(46, 58):
        for x in (0, 62):
            for y in range(9, 14):
                if z % 6 != 0:
                    S.set(x, y, z, WINDOW)
    for x in range(W):
        for z in range(46, 58):
            if inside(x, z) and not outer_wall(x, z):
                for y in range(14, 19):
                    S.set(x, y, z, None)
                ry = 18 if 10 <= x <= 52 else (16 if 4 <= x <= 58 else 14)
                for y in range(14, ry):
                    pass
    # the dome: stepped glass vault rising from the y 14 roof line to y 18 over the centre
    for x in range(W):
        for z in range(45, 59):
            if not inside(x, z):
                continue
            dx = abs(x - CX)
            top = 18 if dx <= 21 else (17 if dx <= 25 else (16 if dx <= 28 else 15))
            edge_z = z in (45, 58)
            for y in range(14, 19):
                S.v[x][y][z] = None
            if edge_z:
                for y in range(14, top + 1):
                    S.v[x][y][z] = hull('panel')
                continue
            S.v[x][top][z] = WINDOW if (dx % 6 != 0 and z % 6 != 0) else hull('rib')
            # the vault's stepped sides
            nxt = 18 if dx + 1 <= 21 else (17 if dx + 1 <= 25 else (16 if dx + 1 <= 28 else 15))
            if dx == 31:
                for y in range(14, top + 1):
                    S.v[x][y][z] = WINDOW if z % 6 else hull('rib')
            for y in range(nxt + 1, top):
                pass
            if nxt < top:
                pass
            if dx < 31 and nxt < top:
                pass
            if dx < 31:
                # side step: wall from the next ring's top up to this one's top, glass
                pass
    for x in range(W):
        for z in range(46, 58):
            if not inside(x, z):
                continue
            dx = abs(x - CX)
            top = 18 if dx <= 21 else (17 if dx <= 25 else (16 if dx <= 28 else 15))
            outer = 18 if dx + 1 <= 21 else (17 if dx + 1 <= 25 else (16 if dx + 1 <= 28 else 15))
            if outer < top and dx < 31:
                # the cell outward of this one is lower: glass riser on that outer cell between the two heights
                ox = x + (1 if x >= CX else -1)
                for y in range(outer, top + 1):
                    S.v[ox][y][z] = WINDOW
    # seating: sofa islands facing outward to the windows, low tables, a telescope, plants
    for side, f in ((1, 'west'), (-1, 'east')):
        for zc in (48, 52, 56):
            x0 = CX - side * 22
            for dz in (-1, 0, 1):
                S.set(x0, 8, zc + dz, facing('odyssey_sofa', f))
            S.set(x0 - side * 2, 8, zc, TABLE)
    for x in range(CX - 6, CX + 7):
        if x not in (CX - 1, CX, CX + 1):
            S.set(x, 8, 56, facing('odyssey_sofa', 'south'))
    for x in (CX - 4, CX - 2, CX + 2, CX + 4):
        S.set(x, 8, 54, TABLE)
    for x in (CX - 12, CX + 12):
        S.set(x, 8, 51, facing('telescope', 'north'))
        S.set(x, 8, 47, st('minecraft:potted_azalea_bush'))
    for x in (4, 58):
        for z in (47, 57):
            S.set(x, 8, z, st('minecraft:potted_flowering_azalea_bush'))
    for x in range(14, 49):
        if x % 3 == 0:
            S.set(x, 8, 57, st('odyssey_railing', facing='north'))
    deck_map(CX + 3, 9, 46, 'south')
    sign_at(CX - 3, 10, 46, 'south', 'observation')
    # warm floor lamps at the dome's edge
    for x in (6, 56):
        for z in (49, 54):
            S.set(x, 8, z, CEIL_LIGHT)

    # 5. Crew quarters along both hangar galleries: six berths each side, gallery corridors with hangar windows
    for side in (0, 1):
        if side == 0:
            bx0, bx1, wallx, cx0, cx1, wellx = 1, 8, 9, 10, 13, 14
        else:
            bx0, bx1, wallx, cx0, cx1, wellx = 54, 61, 53, 49, 52, 48
        rid = 'quarters_starboard' if side == 0 else 'quarters_port'
        room(rid, 1, bx0, 59, bx1, 88, 0xd8a85a)
        room('gallery_starboard' if side == 0 else 'gallery_port', 1, cx0, 59, cx1, 90, 0x8fa4b8)
        wall_x(wallx, 59, 90, 1)
        for y in range(8, 14):
            for z in range(59, 91):
                S.set(wellx, y, z, WINDOW if 9 <= y <= 12 and z % 6 != 0 else (hull('rib') if z % 6 == 0 else hull('dark')))
        upper_floor(cx0, 59, cx1, 90, 'plating')
        for z in range(59, 91):
            S.set((cx0 + cx1) // 2 + (0 if side == 0 else 1), 7, z, deck('guide'))
        upper_floor(bx0, 59, bx1, 90, 'carpet')
        for i in range(6):
            z0 = 59 + i * 5
            z1 = z0 + 3
            if i > 0:
                wall_z(z0 - 1, bx0, bx1, 1)
            # door from the gallery
            door_x(wallx, z0 + 1, 1, width=1 + 1, height=3)
            n = len(S.berths) + 1
            inner = 1 if side == 0 else -1
            outer_x = bx0 if side == 0 else bx1
            bunk = (outer_x, 8, z1, 'east' if side == 0 else 'west')
            locker = (outer_x, 8, z0, 'east' if side == 0 else 'west')
            plaque = (wallx + (1 if side == 0 else -1), 10, z0 + 3, 'east' if side == 0 else 'west')
            S.set(*bunk[:3], facing('bunk', 'north' if side == 0 else 'north'))
            S.reserved[bunk[:3]] = facing('bunk', 'north')
            S.set(*locker[:3], facing('locker', locker[3]))
            S.reserved[locker[:3]] = facing('locker', locker[3])
            S.v[plaque[0]][plaque[1]][plaque[2]] = AIR
            S.reserved[plaque[:3]] = AIR
            S.berths.append((n, bunk, locker, plaque))
            # each berth: desk and chair, a lamp, a small window, room to decorate
            desk_x = outer_x + inner * 2
            S.set(outer_x + inner * 3, 8, z0, TABLE)
            S.set(outer_x + inner * 3, 8, z0 + 1, facing('chair', 'north'))
            S.set(outer_x, 10, z0 + 1, facing('wall_lamp', 'east' if side == 0 else 'west'))
            for y in (10, 11):
                S.set(0 if side == 0 else 62, y, z0 + 2, WINDOW)
            S.set(outer_x + inner * 5, 8, z1, st('minecraft:potted_fern') if i % 2 else st('minecraft:potted_azalea_bush'))
            S.set(outer_x, 13, z0 + 2, None)
            S.set(outer_x + inner, 7, z0 + 2, deck('light_carpet'))
        sign_at(cx0 if side == 1 else cx1, 10, 89, 'south' if False else ('west' if side == 0 else 'east'), 'quarters')
        lift(cx0 + 1 if side == 0 else cx1 - 1, 90)
        deck_map(cx0 if side == 0 else cx1, 9, 60, 'east' if side == 0 else 'west')
        for z in range(61, 91, 5):
            S.set(cx0 if side == 0 else cx1, 11, z, facing('odyssey_light_strip', 'east' if side == 0 else 'west'))
    # the lower wing corridors' lifts land in the fuel store / prep room (same columns)
    # upper gallery ends: doors into the galley
    wall_z(91, 0, 62, 1)
    door_z(91, 11, 1, width=3, sign='galley', sign_side='north')
    door_z(91, 51, 1, width=3, sign='galley', sign_side='north')

    # 6. Common room and galley (z 92-101): kitchen along the forward wall, tables, sofas, windows both sides
    room('galley', 1, 1, 92, 61, 101, 0xf0a050)
    wall_z(102, 0, 62, 1, 'glass')
    door_z(102, CX, 1, width=3, sign='engineering', sign_side='north')
    upper_floor(1, 92, 61, 101, 'tile')
    for z in range(92, 102):
        for x in (0, 62):
            for y in (9, 10, 11, 12):
                if z % 6 != 0:
                    S.set(x, y, z, WINDOW)
    # galley kitchen: counters, a smoker, cold lockers (port forward corner)
    for x in range(40, 60):
        if x == 50:
            S.set(x, 8, 92, st('minecraft:smoker', facing='south', lit='false'))
        elif x in (45, 55):
            S.set(x, 8, 92, facing('locker', 'south'))
        else:
            S.set(x, 8, 92, facing('odyssey_counter', 'south'))
    for x in range(44, 57):
        S.set(x, 8, 95, facing('odyssey_counter', 'north'))
    for x in range(44, 57, 3):
        S.set(x, 8, 96, facing('chair', 'north'))
    for x in (41, 47, 53, 59):
        S.set(x, 10, 92, facing('wall_lamp', 'south'))
    # dining: four long tables with chairs
    for tx_ in (8, 18, 30):
        for x in range(tx_, tx_ + 5):
            S.set(x, 8, 95, TABLE)
            S.set(x, 8, 94, facing('chair', 'south'))
            S.set(x, 8, 96, facing('chair', 'north'))
    # lounge corner: sofas round a low table
    for x in range(6, 13):
        S.set(x, 8, 100, facing('odyssey_sofa', 'north'))
    for z in (98, 99):
        S.set(5, 8, z, facing('odyssey_sofa', 'east'))
        S.set(13, 8, z, facing('odyssey_sofa', 'west'))
    S.set(9, 8, 98, TABLE)
    S.set(20, 8, 100, st('minecraft:potted_azalea_bush'))
    S.set(42, 8, 100, st('minecraft:potted_flowering_azalea_bush'))
    for x in (24, 38):
        for z in (99, 100):
            S.set(x, 8, z, facing('odyssey_sofa', 'north' if z == 100 else 'south'))
    for x in (2, 60):
        for z in (94, 99):
            S.set(x, 10, z, facing('wall_lamp', 'east' if x == 2 else 'west'))
    deck_map(CX + 2, 9, 101, 'north')
    sign_at(CX - 2, 10, 101, 'north', 'galley')
    lift(46, 94)
    S.set(46, 8, 94, None)

    # forward hall stair arrows on the lower deck and signs at the main corridor junctions
    sign_at(29, 4, 44, 'north', 'hangar')
    sign_at(33, 4, 44, 'north', 'fuel')
    arrow_at(30, 4, 44, 'north', 'up')
    sign_at(29, 11, 44, 'north', 'observation')
    arrow_at(30, 11, 44, 'north', 'up')
    sign_at(33, 11, 44, 'north', 'quarters')

    # make sure every lift column is clear above both pads
    for x, z in S.lifts:
        for y in (1, 2, 8, 9):
            S.v[x][y][z] = AIR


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
            for n in ((x, 1, z), (x, 8, z)):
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
    /** Elevator Pad columns (x, z): one pad in the lower deck floor (y 0), one in the upper deck floor (y {UPPER}). */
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
            floor_b = S.v[x][y_floor][z]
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
    pal = write_data()
    write_java()
    write_plans()
    rooms = sorted({r[0] for r in S.rooms})
    print(f'{len(rooms)} rooms, {len(S.berths)} berths, {len(S.bays)} bays, {len(S.lifts)} lifts, '
          f'{deck_blocks} deck blocks (power/oxygen grid), {len(seen)} reachable standing cells')
    for e in errors:
        print('  CHECK:', e)
    if errors:
        sys.exit(1)


if __name__ == '__main__':
    main()
