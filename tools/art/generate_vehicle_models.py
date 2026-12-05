#!/usr/bin/env python3
"""Box models of the vehicles you sit in: Pathfinder Rover, Strider Exosuit and Selkie Submersible (one geometry each,
four outputs each).

Run:  python3 tools/art/generate_vehicle_models.py

Same pipeline as the spacecraft (imported from generate_ship_textures.py, which stays untouched): every vehicle is a
tree of boxes in *ship space* (texels; x = port/left (+), y = up from the ground contact plane, z = aft (+) / nose (-)).
From it this script packs the box-UV atlas, paints every texel by rule (no noise), paints the emissive layer, writes
src/main/java/com/starhaven/client/vehicle/VehicleGeometry.java (LayerDefinitions rover(), exosuit() and submarine())
and src/main/java/com/starhaven/vehicle/VehicleSeats.java, and renders previews into docs/art/vehicle_preview_<id>.png
(the submarine's sheet adds six perspective views from the pilot's eye, render_fp).
Outputs: textures/entity/rover.png, rover_lights.png, exosuit.png, exosuit_lights.png, submarine.png,
submarine_lights.png (lights = emissive pass for RenderType.eyes, transparent elsewhere). The rover and exosuit
cockpits are built with build_cockpit, the submarine's glass bubble with build_bubble; all must pass check_cockpit.

PART HIERARCHY AND ANIMATION AXES (Java model space: x = left, -y = up, -z = forward; angles are ModelPart radians;
the renderer should call resetPose() on every part each frame and ADD its animation to the generated rest pose)

Rover (`VehicleGeometry.rover()`), top-level children of root:
  body       PartPose.ZERO. Cab shell, cockpit (seat, dashboard, displays), hood, bumper, chassis deck, battery
             packs, cargo bed and crates, fenders, suspension arms and coil-overs. Children of interest:
               mast (pivot (8, -22, 0)): scanner mast, may be hidden (visible=false) without the upgrade;
                 mast_head (pivot 0,-13,0 in mast): stereo camera head, may pan around Y;
                 dish (pivot (-5, -8.5, 0) in mast, tilted 35 deg up): small dish, may turn around Y.
  glass      PartPose.ZERO. Windshield + side windows: translucent pass (entityTranslucentCull), same texture.
  steer_fl   pivot (17, -9, -18) = front-left axle centre (left = +x).  yRot = steering angle; POSITIVE yRot turns
  steer_fr   pivot (-17, -9, -18) = front-right axle centre.            the wheels to the RIGHT (-x). Keep |yRot|
             <= 20 deg (0.35 rad): beyond that the tyre corners touch the cab sides.
     wheel_fl / wheel_fr  child of steer_*, PartPose.ZERO (pivot on the same axle centre).
  wheel_rl   pivot (17, -9, 16)  = rear-left axle centre.
  wheel_rr   pivot (-17, -9, 16) = rear-right axle centre.
             Every wheel_*: xRot = roll angle. POSITIVE xRot rolls the wheel FORWARD (its top moves toward -z):
             xRot += distanceTravelledForward[blocks] * 16 / 9 (radius 9 texels = 0.5625 block); same sign on
             both sides. Tyre bottoms touch y = 0 (contact plane = entity position).
  lights     PartPose.ZERO. Headlight lenses, tail lights, amber side markers and roof beacon (all fixed to the body):
             draw with the _lights texture in an eyes() pass (the same pass may also draw body for the lit
             dashboard, charge-port LED and battery gauges, which carry emissive texels too).

Exosuit (`VehicleGeometry.exosuit()`), top-level children of root:
  torso      PartPose.ZERO. Cockpit pod (seat, dashboard, displays), chin, keel, backpack with tanks, radiators,
             sensor and antenna, shoulder housings. (A walk bob should translate the whole model in the PoseStack, so
             glass, lights, arms and legs stay attached.)
  glass      PartPose.ZERO. Canopy windshield and side windows (translucent pass).
  lights     PartPose.ZERO. Two shoulder lamps (fixed to the torso).
  leg_l      pivot (12.5, -23.785, -1) = left hip drum (+x). Rest xRot = +0.5236 (30 deg): thigh slants down and BACK.
  leg_r      pivot (-12.5, -23.785, -1), same rest.
               knee_l / knee_r  pivot (0, 12, 0) in the hip frame (knee, behind the hip). Rest xRot = -1.0472
                                (-60 deg): the shin slants down and FORWARD (reverse-jointed "strider" leg).
                 foot_l / foot_r  pivot (0, 12, 0) in the knee frame (ankle, 3 texels above ground).
                                  Rest xRot = +0.5236 so the foot is level (hip + knee + foot = 0).
             All three rotate around X. POSITIVE xRot on leg_* swings the leg BACKWARD (foot toward +z); negative
             swings it forward. A walk cycle: leg xRot = rest + A*sin(phase) (other leg phase + PI), knee bends
             more while the leg swings forward (knee xRot = rest - B*max(0, -sin)) and foot xRot = -(hip delta +
             knee delta) keeps the sole flat. Soles touch y = 0 in the rest pose.
  arm_l      pivot (12.5, -28.5, -8.5) = left shoulder drum. Rest xRot = -0.1745 (-10 deg): upper arm hangs down,
  arm_r      pivot (-12.5, -28.5, -8.5)  slightly forward. Negative xRot swings the arm forward/up, positive back.
               forearm_l / forearm_r  pivot (0, 9, 0) in the arm frame (elbow). Rest xRot = +0.2618 (15 deg) so the
                                      forearm points forward, tip 5 deg down. Negative xRot lifts the tool.
                 arm_l (claw): claw_top (pivot (0, -1.5, -11) in forearm_l), rest xRot -0.2094 (jaw open 12 deg up),
                               claw_bottom (pivot (0, 1.5, -11)), rest xRot +0.2094. Closing = move both toward 0.
                 arm_r (drill): drill_bit, pivot (0, 0, -11) in forearm_r, PartPose.ZERO; its axis is its local Z
                               (pointing forward along the forearm): spin with drill_bit.zRot += speed.

Submarine (`VehicleGeometry.submarine()`), top-level children of root:
  body       PartPose.ZERO. Chin with sonar window, cabin floor/walls/bulkhead, seat, dashboard and displays, side
             console, O2 bottles, collar ring, hull, deck hatch, keel, sonar dome, tail and fin, pylons, thruster pods
             and their ducts. Child sample_arm (pivot (-11.5, -5.5, -33)): folded sample arm on the starboard cheek,
             fixed (may be swung with xRot). The eyes() pass of body lights the displays, console keys, sonar window
             and dome, and the bulkhead status lamp.
  glass      PartPose.ZERO. The chamfered bubble (front, brow, top, cheeks, shoulders, sides, corner facets):
             translucent pass. Inner faces are nearly clear (alpha 26); outer faces are tinted with reflection bands.
  propeller_left   pivot (15.5, -13, 16) = left (+x, port) duct centre; propeller_right pivot (-15.5, -13, 16).
             Four pitched blades + hub inside the duct; spin with zRot (the thrust axis is Z). Blades reach 2.6
             texels, the duct opening is 3, so any angle is clear.
  lights     PartPose.ZERO. Two headlights in the chin (lens faces -z, centres (+-7, 6, -38) ship space), a red
             port lamp and a green starboard lamp on the pod noses, a white stern light (faces +z).
  Model extent: x +-19.5, y 0..31.2, z -41..31 texels (2.44 x 1.95 x 4.5 blocks); keel and sonar dome touch y = 0.

Seats (VehicleSeats.java, blocks above the entity position / forward along its yaw = -ship z / 16):
  ROVER_UP 0.625, ROVER_FORWARD 0.875 (eye 1.645 above ground); EXOSUIT_UP 1.125, EXOSUIT_FORWARD 0.0625
  (eye 2.145 above ground). Both pass check_cockpit (3.1 texels eye clearance). SUBMARINE_UP 0.375,
  SUBMARINE_FORWARD 1.25 (eye 1.395 above the keel, 16 texels behind the bubble front): 3.9 texels clearance,
  70% of the sphere around the eye clear (forward, both sides, down past the chin, up through the roof).
  Every driver also passes check_occupants (the whole seated body, as for the spacecraft; a hard failure since
  Stage 7): the dashboards sit one (rover) and two (exosuit) texels further forward so the hands clear the tilted
  displays, the side consoles are low and beside the hips (behind the splayed legs), the submersible's chin is one
  texel shorter (its feet reached it), its consoles are low and its seat is the pilot's own.
"""
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import generate_ship_textures as gst  # noqa: E402
from generate_ship_textures import (Part, Ship, HULL, STEEL, STEEL_DARK, TILE, RUBBER, TEAL, ORANGE, NAVY,  # noqa: E402
                                    GLASS, BLACK, GLOW_WARM, metal, hazard, hl, registration, text_on, build_cockpit,
                                    paint_cockpit_part, cabin_face, CABIN, check_cockpit, coplanar_warnings, generate,
                                    java_for, face_samples, view_vectors, LIGHT0, LIGHT1, label, FLIP, COCKPITS)
from pixelkit import hexc, CLEAR, SH_RED, SH_GREEN  # noqa: E402

ROOT = gst.ROOT
TEX_DIR = gst.TEX_DIR
DOC_DIR = gst.DOC_DIR
JAVA_OUT = os.path.join(ROOT, 'src/main/java/com/starhaven/client/vehicle/VehicleGeometry.java')
SEATS_OUT = os.path.join(ROOT, 'src/main/java/com/starhaven/vehicle/VehicleSeats.java')

AMBER = (255, 168, 48, 255)
GLOW_AMBER = (255, 140, 30, 255)
GLOW_TAIL = (255, 50, 40, 255)
GLOW_TEAL = (40, 210, 190, 255)
GLOW_LED = (70, 230, 110, 255)

WHEEL_R = 9            # rover wheel radius (texels); rolling: xRot += distance * 16 / WHEEL_R
WHEEL_X = 17           # wheel centre |x|
AXLE_Y = 9
AXLE_FRONT, AXLE_REAR = -18, 16
MAX_STEER = 20         # degrees

HIP = (12.5, -1.0)     # exosuit hip |x|, z
THIGH, SHIN, ANKLE_H = 12, 12, 3.0
THIGH_DEG = 30.0       # rest: thigh slants back, shin forward (ship-space degrees, see Part)
HIP_Y = ANKLE_H + (THIGH + SHIN) * math.cos(math.radians(THIGH_DEG))
SHOULDER = (12.5, 28.5, -8.5)
UPPER_ARM, ARM_DEG, FOREARM_DEG = 9, 10.0, -5.0

CABINS = {}            # key -> dict(sill=, hatch_top=, lamp_y=) for the interior painter


class Vehicle(Ship):
    """A Ship whose top-level groups are chosen per vehicle (``hull`` aliases the main body group so build_cockpit
    can be reused unchanged)."""

    def __init__(self, key, title):  # noqa: super().__init__ creates ship groups we do not want
        self.key = key
        self.title = title
        self.root = Part('root', None)
        self.groups = {}
        self.names = set()
        self.tex_w = self.tex_h = 0
        self.preview_scale = 5

    def top(self, name, pivot=(0, 0, 0), rot=(0, 0, 0)):
        assert name not in self.names, name
        self.names.add(name)
        p = Part(name, self.root, pivot, rot)
        self.groups[name] = p
        return p

    def part(self, name):
        return next(p for p in self.parts() if p.name == name)


# ============================================================================================ shared painting

def paint_cabin_v(c, em):
    """Cockpit interior (vehicle version of paint_cabin with heights taken from the cabin itself)."""
    info = CABINS[c.ship]
    x, y, z = c.p
    if c.top:
        col = TILE[2] if (hl(x) // 3 + hl(z) // 3) % 2 else TILE[3]
        return (STEEL_DARK[2] if hl(z) % 6 == 0 else col)
    if c.bottom:
        if abs(x) < 1:
            em['lights'] = (150, 140, 110, 255)
            return hexc('e8e0c8')
        return CABIN[2] if hl(z) % 5 == 0 else CABIN[3]
    col = CABIN[3] if hl(y) % 6 else CABIN[2]
    if c.facing(2, -1) or c.facing(2, 1):           # aft bulkhead: hatch outline and a status lamp
        top = info['hatch_top']
        if (abs(abs(x) - 4) < 0.6 and y < top) or (hl(y) == top and abs(x) < 4.5):
            col = CABIN[1]
        if abs(x - 6) < 1 and info['lamp_y'] <= y < info['lamp_y'] + 2:
            em['lights'] = gst.GLOW_GREEN
            col = (90, 220, 120, 255)
    s = info['sill']
    if s - 2 <= y < s:
        col = TEAL[2] if hl(y) == s - 1 else TEAL[1]
    return col


def vehicle_cockpit_aware(painter):
    def paint(c):
        r = paint_cockpit_part(c)
        if r is not None:
            return r
        if c.mat == 'cabin' or cabin_face(c):
            em = {}
            if cabin_face(c):
                return paint_cabin_v(c, em), em
            saved = c.mat
            c.mat = c.tags.get('ext', 'hull')
            try:
                return painter(c)
            finally:
                c.mat = saved
        return painter(c)
    return paint


def lens(c, em, ramp, glow, front):
    """A lamp lens box: bright lens on the ``front`` face (axis, sign), dark bezel elsewhere."""
    if c.facing(*front):
        edge = c.i in (0, c.fw - 1) or c.j in (0, c.fh - 1)
        em['lights'] = glow
        if edge and c.fw > 2 and c.fh > 2:
            return ramp[2]
        return ramp[4] if (c.i + c.j) % 3 == 0 else ramp[3]
    return STEEL_DARK[2]


WARM = [hexc('6a5a3a'), hexc('b89a5a'), hexc('f2dca0'), hexc('fff1c8'), hexc('fffcf0')]


def joint(c, em):
    """Joint drum (axis x): graphite with an orange hub cap and bolt dots on its end faces."""
    if abs(c.n[0]) > 0.7:
        cx, cy = (c.fw - 1) / 2, (c.fh - 1) / 2
        r = max(abs(c.i - cx), abs(c.j - cy))
        if r < 1.0:
            return ORANGE[2]
        if r > cx - 0.6 or r > cy - 0.6:
            return STEEL_DARK[1]
        return STEEL_DARK[3] if (c.i + c.j) % 2 == 0 else STEEL_DARK[2]
    return STEEL_DARK[3] if c.j % 2 == 0 else STEEL_DARK[2]


def piston_rod(c):
    return STEEL[4] if c.i % 2 == 0 else STEEL[3]


def hose(c):
    return ORANGE[2] if (c.j % 4 == 0 and c.side) else RUBBER[2]


# ============================================================================================ rover

def wheel_paint(c, em):
    ax, ay, az = c.tags['axle']
    outer = c.tags['outer']
    dy, dz = c.y - ay, c.z - az
    r = math.hypot(dy, dz)
    ang = math.degrees(math.atan2(dy, dz))
    if c.mat == 'hub':
        if not (c.n[0] * outer > 0.7):
            return STEEL_DARK[1]
        rr = max(abs(dy), abs(dz))
        if rr < 1.0:
            return ORANGE[3] if dy > 0 else ORANGE[2]
        if 1.6 < r < 2.4 and ang % 72 < 28:
            return STEEL[4]                         # wheel nuts
        return STEEL_DARK[3] if rr < 2.5 else STEEL_DARK[2]
    if abs(c.n[0]) > 0.7:                           # sidewall
        if r > 7.0:
            col = RUBBER[2] if r < 8.4 else RUBBER[1]
            if 7.6 < r < 8.6 and (ang + 360) % 30 < 7:
                col = RUBBER[3]                     # moulded sidewall ribs
            return col
        if c.n[0] * outer < 0:
            return STEEL_DARK[1] if r > 3.5 else STEEL_DARK[2]
        if r > 6.2:
            return STEEL_DARK[3] if dy > 0 else STEEL_DARK[2]   # rim lip
        a = (ang + 360) % 60
        if 3.6 < r < 5.6 and 12 < a < 48:
            return STEEL_DARK[0]                    # spoke windows
        return HULL[3] if dy + dz * 0.3 > 0 else HULL[2]       # white dished rim, lit from the top
    # tread: chevron lugs around the circumference, continuous across boxes
    lat = abs(c.x - ax)
    s = math.atan2(dy, dz) * WHEEL_R
    k = (s + lat * 0.9) / 2.25
    lug = math.floor(k) % 2 == 0
    if lat > 2.3 and c.fw > 4:
        return RUBBER[2] if lug else RUBBER[1]      # tyre shoulder
    if lug:
        return RUBBER[4] if (k % 1) < 0.25 else RUBBER[3]
    return RUBBER[0]


def paint_rover(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    side_x = c.side and abs(c.n[0]) > 0.7
    outward = side_x and c.n[0] * x > 0

    if m in ('tyre', 'hub'):
        return wheel_paint(c, em), em

    if m == 'hull':                                  # cab shell
        col = metal(c, HULL, 3 if not c.bottom else 2)
        if c.top and y > 34:                         # roof: two solar panels framed by a white walkway
            if 1 <= abs(x) < 9.5 and -21 <= z < -8:
                cell = (hl(abs(x) - 1) % 3 == 2) or (hl(z + 21) % 3 == 2)
                col = NAVY[3] if cell else (NAVY[2] if (hl(x) + hl(z)) % 5 else NAVY[3])
            elif abs(x) < 1:
                col = TEAL[2]
            elif hl(z) == -23:
                col = HULL[2]
        if c.facing(2, 1) and z > -7 and abs(x) < 9:  # rear hatch to the cargo deck
            if abs(x) < 4.5 and 10 <= y < 29:
                col = HULL[3] if abs(x) < 3.5 and y < 28 else HULL[1]
                if abs(x) < 2 and 22 <= y < 26:
                    col = GLASS[3] if hl(y) == 25 else GLASS[1]
                if 2 <= x < 3 and hl(y) == 17:
                    col = ORANGE[2]
                if hl(y) == 11:
                    col = STEEL_DARK[2]
            elif abs(x) < 5.5 and 10 <= y < 30:
                col = hazard(c, a=hl(x), b=hl(y), width=1)
        if outward and 8 <= y < 18:
            if 15 <= y < 17:
                col = TEAL[3] if hl(y) == 16 else TEAL[2]
            elif hl(y) == 14:
                col = ORANGE[2]
        if outward and y >= 18:                      # C-pillar
            col = TEAL[2] if 20 <= y < 22 else col
        return col, em

    if m == 'nose':                                  # cab front wall and hood
        col = metal(c, HULL, 3)
        if c.facing(2, -1):
            if z > -31:
                return (STEEL_DARK[2] if hl(y) % 2 else STEEL_DARK[1]), em   # wiper housing above the hood
            if abs(x) < 4 and 7 <= y < 13:
                col = STEEL_DARK[1] if hl(y) % 2 else STEEL_DARK[3]           # radiator grille
                if abs(x) >= 3:
                    col = STEEL_DARK[2]
            elif 4 <= abs(x) < 10 and 10 <= y < 15:
                col = STEEL_DARK[2]                                          # headlight bezels
            elif hl(y) == 15:
                col = TEAL[2]
            elif hl(y) == 6:
                col = STEEL_DARK[2]
        if c.top:
            if 2 <= abs(x) < 3:
                col = TEAL[2]
            if hl(z) == -31 and y > 16:
                col = HULL[2]
        if outward:
            if hl(y) == 13:
                col = TEAL[2]
            if hl(y) == 12:
                col = ORANGE[2]
        return col, em

    if m == 'tiles':                                 # cab floor slab outside
        if c.bottom:
            return (TILE[0] if hl(x) % 4 == 0 or hl(z) % 4 == 0 else TILE[2]), em
        return (STEEL_DARK[1] if hl(z) % 4 == 0 and hl(y) == 6 else STEEL_DARK[2]), em

    if m == 'deck':
        if c.bottom:
            return (TILE[0] if hl(z) % 4 == 0 else TILE[2]), em
        if c.top:                                    # diamond grip plate, tie-down rings
            col = STEEL_DARK[3] if (hl(x) + hl(z)) % 2 == 0 else STEEL_DARK[2]
            if (hl(z) - 1) % 6 == 0 and abs(x) > 9:
                col = ORANGE[2]
            return col, em
        if c.facing(2, 1):                           # tail: registration plate
            col = metal(c, HULL, 3)
            if registration(c, 'PF-04', -9.5, 9):
                col = NAVY[2]
            if hl(y) == 5:
                col = hazard(c, a=hl(x), b=0, width=2)
            return col, em
        col = metal(c, HULL, 3)
        if hl(y) == 8:
            col = TEAL[2]
        if hl(y) == 7:
            col = ORANGE[2]
        if hl(y) == 5:
            col = STEEL_DARK[2]
        return col, em

    if m == 'pack':                                  # battery packs behind the cab
        col = metal(c, HULL, 3)
        if c.top:
            col = STEEL_DARK[3] if hl(z) % 2 == 0 else STEEL_DARK[1]          # cooling louvres
            if abs(abs(x) - 8) > 2.5:
                col = HULL[3]
            return col, em
        if outward:
            if 20 <= y < 22:
                col = TEAL[3] if hl(y) == 21 else TEAL[2]
            elif hl(y) == 19:
                col = ORANGE[2]
            elif registration(c, '04', -4 if c.n[0] > 0 else -3.5, 18.5):
                col = NAVY[2]
            elif hl(y) == 10:
                col = STEEL_DARK[2]
            return col, em
        if c.facing(2, 1):                           # rear: charge gauge (5 green bars) and a hazard sill
            u = abs(x)
            if 7 <= u < 10 and 13 <= y < 19:
                col = NAVY[1]
                if 7.5 <= u < 9.5 and hl(y) % 1 == 0 and 14 <= y < 18 and hl(y) != 16 or (7.5 <= u < 9.5 and hl(y) == 16):
                    col = SH_GREEN[3] if y < 17 else NAVY[2]
                    if y < 17:
                        em['lights'] = (40, 160, 70, 255)
            if 10 <= y < 12:
                col = hazard(c, a=hl(x), b=hl(y), width=1)
            return col, em
        if side_x:                                   # aisle walls: conduit and an equipment cabinet
            col = STEEL_DARK[2]
            if hl(y) == 20:
                col = ORANGE[2]
            if 12 <= y < 18 and hl(z) % 4 == 0:
                col = STEEL_DARK[1]
            return col, em
        return col, em

    if m == 'port':                                  # charging port (teal, like the charging pad's socket)
        if not outward:
            return STEEL_DARK[2], em
        i, j, fw, fh = c.i, c.j, c.fw, c.fh
        if i in (0, fw - 1) or j in (0, fh - 1):
            return TEAL[2], em
        if (i, j) == (1, 1):
            em['lights'] = GLOW_LED
            return SH_GREEN[3], em
        return (STEEL_DARK[0] if (i + j) % 2 else STEEL_DARK[1]), em

    if m == 'rail':
        col = STEEL_DARK[3] if c.top else STEEL_DARK[2]
        if c.side and hl(z) % 6 == 0:
            col = ORANGE[2]
        return col, em

    if m == 'tailgate':
        col = metal(c, HULL, 3)
        if c.top or hl(y) == 13:
            col = hazard(c, a=hl(x), b=0, width=2) if c.facing(2, 1) else STEEL_DARK[3]
        return col, em

    if m in ('crate_o', 'crate_g'):
        ramp = ORANGE if m == 'crate_o' else STEEL_DARK
        lvl = 2 if m == 'crate_o' else 3
        edge = c.i in (0, c.fw - 1) or c.j in (0, c.fh - 1)
        col = ramp[lvl - 1] if edge else ramp[lvl]
        if c.top:
            col = ramp[lvl + 1] if not edge else ramp[lvl]
            if m == 'crate_g' and c.j in (2, 3):
                col = TEAL[2]
            if c.i == c.fw // 2 and 1 <= c.j < c.fh - 1:
                col = BLACK if m == 'crate_o' else HULL[3]            # strap / handle
        elif c.side:
            if m == 'crate_o' and c.i == c.fw // 2:
                col = BLACK                                           # tie-down strap
            if m == 'crate_o' and c.j == 1 and c.i in (1, c.fw - 2):
                col = HULL[3]                                         # latches
            if m == 'crate_g' and c.j == 1 and not edge:
                col = TEAL[2]
            if m == 'crate_g' and c.j == 3 and 1 <= c.i <= 3:
                col = HULL[3]                                         # stencil mark
        return col, em

    if m == 'rack':
        return metal(c, STEEL_DARK, 2), em

    if m == 'canister':
        if c.top or c.bottom or c.j in (0, c.fh - 1):
            return HULL[3], em
        return (GLASS[3] if c.i == 0 else GLASS[2]) if c.j != 2 else ORANGE[3], em

    if m == 'fender':
        if c.bottom:
            return STEEL_DARK[1], em
        drop = c.tags.get('drop')
        if drop:
            col = STEEL_DARK[2]
            if c.side and c.j >= c.fh - 3:
                col = RUBBER[2]                      # mud flap
            if c.top:
                col = HULL[3]
            return col, em
        if c.top:
            col = HULL[3] if hl(abs(x)) != 20 else ORANGE[2]
            if hl(abs(x)) == 13:
                col = HULL[2]
            return col, em
        if outward:
            return (HULL[4] if c.j == 0 else ORANGE[2]), em
        return metal(c, HULL, 2), em

    if m == 'arm':
        return (STEEL_DARK[3] if c.top else STEEL_DARK[2]), em
    if m == 'knuckle':
        return (STEEL_DARK[3] if (c.i + c.j) % 3 == 0 else STEEL_DARK[2]), em
    if m == 'shock':
        if c.side:
            return (ORANGE[2] if c.j % 2 == 0 else STEEL_DARK[1]), em   # coil spring
        return STEEL[3], em

    if m == 'bumper':
        if c.facing(2, -1):
            return hazard(c, a=hl(x), b=hl(y), width=2), em
        return (STEEL_DARK[3] if c.top else STEEL_DARK[2]), em
    if m == 'hook':
        return (ORANGE[3] if c.top else ORANGE[2]), em
    if m == 'step':
        return (STEEL[3] if c.top and hl(x) % 2 == 0 else STEEL[2]), em

    if m == 'mast':
        return (STEEL[4] if c.i == 0 else STEEL[3]) if c.side else STEEL[2], em
    if m == 'mast_base':
        return metal(c, STEEL_DARK, 3, bevel=False), em
    if m == 'camhead':
        col = metal(c, HULL, 3)
        if c.facing(2, -1):                          # stereo camera: two round cyan lenses in a graphite bezel
            col = STEEL_DARK[2]
            for cx in (1, c.fw - 2):
                if abs(c.i - cx) < 1 and c.j == 1:
                    col = (90, 210, 235, 255)
                    em['lights'] = (20, 70, 80, 255)
            if c.j == 0:
                col = STEEL_DARK[3]
        if c.top and c.i in (0, c.fw - 1):
            col = TEAL[2]
        return col, em
    if m == 'dish':
        if c.facing(2, -1) or c.tags.get('face_any'):
            cx, cy = (c.fw - 1) / 2, (c.fh - 1) / 2
            r = math.hypot(c.i - cx, c.j - cy)
            if c.face == 'north':
                return (HULL[4] if r < 1.2 else HULL[3] if r < 2.2 else HULL[2]), em
        return STEEL_DARK[2], em
    if m == 'feed':
        return STEEL[3], em
    if m == 'antenna':
        return (STEEL[4] if c.j == 0 else STEEL[2]), em

    # lights group
    if m == 'headlight':
        return lens(c, em, WARM, GLOW_WARM, (2, -1)), em
    if m == 'taillight':
        return lens(c, em, SH_RED, GLOW_TAIL, (2, 1)), em
    if m == 'marker':
        em['lights'] = GLOW_AMBER
        return AMBER, em
    if m == 'beacon':
        em['lights'] = GLOW_AMBER
        return (AMBER if c.top else ORANGE[3]), em

    raise KeyError(m)


def build_wheel(s, frame, outer, axle):
    """Octagonal tyre of three crossed boxes (inset widths so the sidewalls never share a plane) plus a hub."""
    t = dict(axle=axle, outer=outer)
    s.box(frame, 'tyre_a', (-3, -9, -5), (6, 18, 10), 'tyre', **t)
    s.box(frame, 'tyre_b', (-2.5, -5, -9), (5, 10, 18), 'tyre', **t)
    s.box(frame, 'tyre_c', (-2, -7, -7), (4, 14, 14), 'tyre', **t)
    s.box(frame, 'hub', (3 if outer > 0 else -4, -3, -3), (1, 6, 6), 'hub', **t)


def build_rover():
    """Pathfinder Rover: a low four-wheeled chassis with chunky treaded wheels on visible double wishbones and
    coil-overs, a pressurised bubble cab at the front (real cockpit), hood with headlights, two battery packs
    with a charging port, a cargo bed with crates and sample canisters, and a scanner mast with a stereo camera
    and a small dish. Registration PF-04."""
    s = Vehicle('rover', 'Pathfinder Rover')
    body = s.top('body')
    s.top('glass')
    s.groups['hull'] = body
    B = 'body'
    # --- cab: hollow pressurised cockpit; the seated eye at y 26.3 is 8 texels over the sill
    build_cockpit(s, floor=(5, 8), sill=18, roof=(33, 35), half=11, wall=2, z_front=-30, z_back=-6,
                  seat=(0, 10, -14), dash=(-28, -24, 14), windshield_top_z=-23, roof_front=-25,
                  console_box=(4, -4, 9))
    CABINS['rover'] = dict(sill=18, hatch_top=29, lamp_y=24)
    for side in (1, -1):
        s.box(B, 'c_pillar', (9 if side > 0 else -11, 18, -7), (2, 15, 1), 'hull')
    # --- hood, bumper, tow hooks, step
    s.box(B, 'hood', (-10, 6, -34), (20, 10, 4), 'nose')
    s.box(B, 'hood_top', (-9, 16, -32), (18, 1, 2), 'nose')
    s.box(B, 'bumper', (-12, 5, -36), (24, 3, 2), 'bumper')
    for side in (1, -1):
        s.box(B, 'tow_hook', (6 if side > 0 else -8, 5, -37), (2, 2, 1), 'hook')
    # --- chassis deck, battery packs, charging port, cargo bed
    s.box(B, 'deck', (-11, 5, -6), (22, 5, 34), 'deck')
    for side in (1, -1):
        s.box(B, 'battery_pack', (5 if side > 0 else -11, 10, -6), (6, 12, 11), 'pack')
        s.box(B, 'bed_rail', (10 if side > 0 else -11, 10, 5), (1, 4, 23), 'rail')
    s.box(B, 'charge_port', (11, 10.5, -3), (1, 4, 4), 'port')
    s.box(B, 'tailgate', (-10, 10, 27), (20, 4, 1), 'tailgate')
    s.box(B, 'rear_step', (-4, 3, 28), (8, 1, 2), 'step')
    s.box(B, 'crate', (-9, 10, 7), (8, 7, 7), 'crate_o')
    s.box(B, 'crate', (1, 10, 6), (8, 5, 9), 'crate_g')
    s.box(B, 'crate', (-8, 10, 17), (9, 5, 8), 'crate_g')
    s.box(B, 'sample_rack', (2, 10, 18), (7, 2, 5), 'rack')
    for k in range(3):
        s.box(B, 'sample_canister', (2.5 + 2.2 * k, 12, 19.5), (2, 4, 2), 'canister')
    # --- scanner mast: base, pole, stereo camera head (pans), dish on an outrigger, whip antenna
    mast = s.frame(body, 'mast', pivot=(8, 22, 0))
    s.box(mast, 'mast_base', (-2, 0, -2), (4, 1, 4), 'mast_base')
    s.box(mast, 'mast_pole', (-1, 1, -1), (2, 12, 2), 'mast')
    head = s.frame(mast, 'mast_head', pivot=(0, 13, 0))
    s.box(head, 'camera_head', (-3, 0, -2), (6, 3, 4), 'camhead')
    s.box(mast, 'dish_arm', (-4, 8, -0.5), (3, 1, 1), 'mast')
    dish = s.frame(mast, 'dish', pivot=(-5, 8.5, 0), rot=(35, 0, 0))
    s.box(dish, 'dish_back', (-2, -2, 0), (4, 4, 1), 'dish')
    s.box(dish, 'dish_face', (-3, -3, -1), (6, 6, 1), 'dish')
    s.box(dish, 'dish_feed', (-0.5, -0.5, -4), (1, 1, 3), 'feed')
    s.box(B, 'whip_antenna', (-9, 22, 3), (1, 10, 1), 'antenna')
    # --- fenders (arches clear the tyre's 10.3-texel corner radius at any roll angle)
    for side in (1, -1):
        x0 = 13 if side > 0 else -21
        for az in (AXLE_FRONT, AXLE_REAR):
            s.box(B, 'fender', (x0, 20, az - 8.5), (8, 2, 17), 'fender')
            for dz in (-12.5, 8.5):
                s.box(B, 'fender_shoulder', (x0, 18, az + dz), (8, 2, 4), 'fender')
            s.box(B, 'fender_drop', (x0, 12, az - 12.5), (8, 6, 2), 'fender', drop=True)
            s.box(B, 'fender_drop', (x0, 12, az + 10.5), (8, 6, 2), 'fender', drop=True)
    # --- suspension: upper and lower wishbones, upright, coil-over (fixed to the body)
    for side in (1, -1):
        for az, sh in ((AXLE_FRONT, 3), (AXLE_REAR, -5)):
            xa = 11 if side > 0 else -13
            s.box(B, 'wishbone_upper', (xa, 11, az - 2), (2, 1, 4), 'arm')
            s.box(B, 'wishbone_lower', (xa, 5, az - 2.5), (2, 1, 5), 'arm')
            s.box(B, 'upright', (13 if side > 0 else -14, 4.5, az - 1), (1, 8, 2), 'knuckle')
            s.box(B, 'coilover', (11.5 if side > 0 else -13.5, 6, az + sh), (2, 14, 2), 'shock')
    # --- wheels: front ones inside steering frames (pivot = steering axis through the wheel centre)
    for side, tag in ((1, 'l'), (-1, 'r')):
        steer = s.top(f'steer_f{tag}', pivot=(side * WHEEL_X, AXLE_Y, AXLE_FRONT))
        wheel = s.frame(steer, f'wheel_f{tag}')
        build_wheel(s, wheel, side, (side * WHEEL_X, AXLE_Y, AXLE_FRONT))
    for side, tag in ((1, 'l'), (-1, 'r')):
        wheel = s.top(f'wheel_r{tag}', pivot=(side * WHEEL_X, AXLE_Y, AXLE_REAR))
        build_wheel(s, wheel, side, (side * WHEEL_X, AXLE_Y, AXLE_REAR))
    # --- lights
    L = s.top('lights')
    for side in (1, -1):
        s.box(L, 'headlight', (5 if side > 0 else -9, 11, -35), (4, 3, 1), 'headlight')
        s.box(L, 'taillight', (7 if side > 0 else -10, 11, 28), (3, 2, 1), 'taillight')
        s.box(L, 'side_marker', (20 if side > 0 else -21, 16, -31.5), (1, 2, 1), 'marker')
    s.box(L, 'roof_beacon', (-1, 35, -10), (2, 1, 2), 'beacon')
    s.paint = vehicle_cockpit_aware(paint_rover)
    s.preview_scale = 5
    return s


# ============================================================================================ exosuit

def paint_exosuit(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    side_x = c.side and abs(c.n[0]) > 0.7
    outward = side_x and c.n[0] * x > 0

    if m == 'hull':                                  # pod shell (walls, roof, bulkhead, C-pillars)
        col = metal(c, HULL, 3 if not c.bottom else 2)
        if c.top and y > 43.5:                       # roof cap: "05", nose up, read from above, teal edge
            if text_on('05', hl(3.5 - x), hl(z + 4)):
                col = NAVY[2]
            if hl(abs(x)) == 6:
                col = TEAL[2]
        elif c.top and y > 42:
            if hl(abs(x)) == 9:
                col = HULL[2]
        if outward and y < 27:
            if 23 <= y < 25:
                col = TEAL[3] if hl(y) == 24 else TEAL[2]
            elif hl(y) == 22:
                col = ORANGE[2]
            elif hl(y) == 16:
                col = HULL[1]
        if outward and y >= 27:                      # C-pillar
            col = TEAL[2] if hl(y) in (36, 37) else col
        return col, em

    if m == 'nose':                                  # chin and the cabin front above it
        col = metal(c, HULL, 3)
        if c.facing(2, -1):
            if z > -17:
                return STEEL_DARK[2], em
            if c.tags.get('strip'):                  # sensor strip: cyan display segments
                col = STEEL_DARK[1]
                if 1 <= c.j <= 2 and 1 <= c.i < c.fw - 1:
                    col = (80, 200, 225, 255) if c.i % 3 else STEEL_DARK[2]
                    if c.i % 3:
                        em['lights'] = (25, 80, 95, 255)
                if c.j == c.fh - 1:
                    col = STEEL_DARK[2]
                return col, em
            if abs(x) >= 6.5 and y < 19:
                col = hazard(c, a=hl(x), b=hl(y), width=1)
            elif hl(y) == 23:
                col = TEAL[2]
        return col, em

    if m == 'tiles':                                 # pod floor slab
        if c.bottom:
            return (TILE[0] if hl(x) % 4 == 0 or hl(z) % 4 == 0 else TILE[2]), em
        col = metal(c, HULL, 2)
        if hl(y) == 13:
            col = STEEL_DARK[2]
        return col, em

    if m == 'keel':
        col = metal(c, STEEL_DARK, 2)
        if c.side and c.j == 1 and hl(z) % 3 == 0:
            col = ORANGE[2]
        return col, em

    if m == 'pack':                                  # life-support / battery backpack
        col = metal(c, HULL, 3)
        if c.facing(2, 1):
            if abs(x) < 1.5 and 18 <= y < 38:
                col = STEEL_DARK[2] if hl(y) % 2 else STEEL_DARK[1]          # spine vent between the tanks
            if abs(x) >= 7.5 and 20 <= y < 30:
                col = SH_GREEN[3] if hl(y) % 3 else NAVY[1]                  # battery gauge columns
                if hl(y) % 3:
                    em['lights'] = (40, 160, 70, 255)
            if hl(y) == 16:
                col = hazard(c, a=hl(x), b=0, width=2)
        if outward:
            if 38 <= y < 40:
                col = TEAL[3] if hl(y) == 39 else TEAL[2]
            if 16 <= y < 28 and hl(z) % 2 == 0:
                col = STEEL_DARK[2]                                          # intake slots
        if c.top:
            col = STEEL_DARK[3] if hl(z) % 2 == 0 and abs(x) < 6 else HULL[3]
        return col, em

    if m == 'tank':
        col = metal(c, HULL, 3)
        if c.side and c.i == 0 and abs(c.n[2]) > 0.7:
            col = HULL[4]
        if hl(y) in (23, 24, 34, 35):
            col = TEAL[2] if hl(y) in (23, 34) else TEAL[1]
        return col, em
    if m == 'tank_cap':
        return (STEEL[3] if c.top else STEEL[2]), em
    if m == 'fin':
        return (STEEL_DARK[3] if c.j % 2 == 0 else STEEL_DARK[1]), em

    if m == 'shoulder':
        col = metal(c, HULL, 3)
        if c.top:
            col = TEAL[2] if hl(abs(x)) == 12 else HULL[3]
            if abs(x) < 11 or z < -11:
                col = HULL[2]
        if outward:
            if registration(c, '05', -12 if c.n[0] > 0 else 5, 31):
                col = NAVY[2]
            if hl(y) == 25:
                col = STEEL_DARK[2]
        if c.bottom:
            col = STEEL_DARK[1]
        return col, em

    if m == 'joint':
        return joint(c, em), em
    if m == 'armor':                                 # limb armour: white plate, teal stripe, dark edges
        col = metal(c, HULL, 3)
        if c.side and c.fh >= 6:
            if c.i == c.fw // 2 and outward:
                col = TEAL[2]
            if c.j == c.fh - 1:
                col = STEEL_DARK[2]
            if c.j == 1 and c.fw >= 4:
                col = HULL[2]
        if c.bottom or c.top:
            col = metal(c, HULL, 2)
        return col, em
    if m == 'strut':
        return metal(c, STEEL_DARK, 2), em
    if m == 'cyl':
        col = metal(c, STEEL_DARK, 3, bevel=False)
        if c.j in (1, 2) and c.side:
            col = ORANGE[2]
        return col, em
    if m == 'rod':
        return piston_rod(c), em
    if m == 'hose':
        return hose(c), em
    if m == 'foot':
        if c.bottom:
            return RUBBER[1], em
        if c.top:
            return metal(c, HULL, 3), em
        if c.facing(2, -1):
            return hazard(c, width=1), em
        return (STEEL_DARK[2] if c.j < c.fh - 1 else RUBBER[2]), em
    if m == 'toe':
        if c.bottom:
            return RUBBER[1], em
        return (STEEL_DARK[3] if c.top else STEEL_DARK[2]), em
    if m == 'wrist':
        col = STEEL_DARK[2]
        if c.side and c.j == 1:
            col = TEAL[2]
        return col, em
    if m == 'claw':
        col = STEEL_DARK[3] if c.top else STEEL_DARK[2]
        if c.tags.get('tip'):
            col = STEEL[3] if c.top else STEEL[2]
        if c.side and c.tags.get('tip') is None and c.j == 0:
            col = ORANGE[2]
        return col, em
    if m == 'drill_motor':
        col = metal(c, HULL, 3)
        if c.side and c.j == 2:
            col = ORANGE[2]
        if c.facing(2, -1):
            col = STEEL_DARK[2]
        return col, em
    if m == 'bit':
        if c.facing(2, -1) and c.tags.get('tip'):
            return STEEL[4], em
        k = (c.i + c.j + (0 if c.face in ('north', 'south') else 2)) % 3
        return (STEEL[4] if k == 0 else STEEL[2] if k == 1 else STEEL[1]), em
    if m == 'sensor':
        col = metal(c, STEEL_DARK, 3)
        if c.facing(2, -1) and c.j == 0:
            col = (90, 210, 235, 255)
            em['lights'] = (25, 80, 95, 255)
        return col, em
    if m == 'antenna':
        return (STEEL[4] if c.j == 0 else STEEL[2]), em
    if m == 'lamp':
        return lens(c, em, WARM, GLOW_WARM, (2, -1)), em
    raise KeyError(m)


def build_exosuit():
    """Strider Exosuit: an upright white pod with a big raked canopy the pilot sits in, a backpack with twin
    tanks and radiators, long reverse-jointed legs hung from hip drums on the pod sides (armoured thigh with a
    hydraulic ram, knee drum, calf, ankle drum, broad two-toed foot), arms on the front shoulders with a gripper
    claw (left) and a drill (right), shoulder lamps. Registration ST-05."""
    s = Vehicle('exosuit', 'Strider Exosuit')
    torso = s.top('torso')
    s.top('glass')
    s.groups['hull'] = torso
    T = 'torso'
    # --- pod: hollow cockpit; eye at y 34.3, seven texels above the sill, a raked canopy in front
    build_cockpit(s, floor=(13, 16), sill=27, roof=(41, 43), half=10, wall=2, z_front=-16, z_back=5,
                  seat=(0, 18, -1), dash=(-14, -11, 24), windshield_top_z=-9, roof_front=-10,
                  console_box=(3, -3, 8))
    CABINS['exosuit'] = dict(sill=27, hatch_top=37, lamp_y=31)
    for side in (1, -1):
        s.box(T, 'c_pillar', (8 if side > 0 else -10, 27, 4), (2, 14, 1), 'hull')
    s.box(T, 'chin', (-8, 14, -18), (16, 10, 2), 'nose')
    s.box(T, 'chin_sensor', (-6, 17, -19), (12, 4, 1), 'nose', strip=True)
    s.box(T, 'chin_low', (-6, 11, -17), (12, 3, 3), 'keel')
    s.box(T, 'keel', (-7, 10, -14), (14, 3, 17), 'keel')
    s.box(T, 'roof_cap', (-7, 43, -8), (14, 1, 11), 'hull')
    # --- backpack: battery and life support, twin tanks, radiator fins, sensor and antenna on top
    s.box(T, 'backpack', (-8.5, 16, 5), (17, 25, 6), 'pack')
    s.box(T, 'pack_cap', (-7, 41, 5), (14, 2, 5), 'pack')
    s.box(T, 'sensor_head', (-2, 43, 6), (4, 2, 3), 'sensor')
    s.box(T, 'antenna', (5, 43, 7), (1, 4, 1), 'antenna')
    for side in (1, -1):
        cx = 4 * side
        s.box(T, 'tank', (cx - 2.5, 19, 11), (5, 20, 3), 'tank')
        s.box(T, 'tank_cap', (cx - 2, 39, 11.5), (4, 1, 2), 'tank_cap')
        s.box(T, 'tank_cap', (cx - 2, 18, 11.5), (4, 1, 2), 'tank_cap')
        s.box(T, 'radiator_fin', (8.5 if side > 0 else -9.5, 28, 6), (1, 11, 4), 'fin')
        s.box(T, 'shoulder', (10 if side > 0 else -14, 25, -12), (4, 7, 7), 'shoulder')
        s.box(T, 'pack_hose', (8.5 if side > 0 else -9.5, 17, 10), (1, 10, 1), 'hose')
    # --- legs (reverse-jointed): hip frame -> knee frame -> foot frame, all rotating around X
    for side, tag in ((1, 'l'), (-1, 'r')):
        hip = s.top(f'leg_{tag}', pivot=(side * HIP[0], HIP_Y, HIP[1]), rot=(-THIGH_DEG, 0, 0))
        s.box(hip, 'hip_drum', (-3, -3, -3), (6, 6, 6), 'joint')
        s.box(hip, 'thigh', (-2.5, -THIGH + 1, -2.5), (5, THIGH - 3, 5), 'armor')
        s.box(hip, 'thigh_ram', (-1, -9, -4.5), (2, 6, 2), 'cyl')
        s.box(hip, 'thigh_ram_rod', (-0.5, -11.5, -4), (1, 3, 1), 'rod')
        s.box(hip, 'thigh_hose', (2.5 if side > 0 else -3.5, -9, 0.5), (1, 6, 1), 'hose')
        knee = s.frame(hip, f'knee_{tag}', pivot=(0, -THIGH, 0), rot=(2 * THIGH_DEG, 0, 0))
        s.box(knee, 'knee_drum', (-3.5, -2, -2), (7, 4, 4), 'joint')
        s.box(knee, 'calf', (-3, -8, -3), (6, 6, 6), 'armor')
        s.box(knee, 'shin_strut', (-2, -SHIN + 1, -2), (4, 4, 4), 'strut')
        s.box(knee, 'shin_rod', (-0.5, -SHIN + 1, 2), (1, 5, 1), 'rod')
        s.box(knee, 'shin_hose', (3 if side > 0 else -4, -8, -1), (1, 5, 1), 'hose')
        foot = s.frame(knee, f'foot_{tag}', pivot=(0, -SHIN, 0), rot=(-THIGH_DEG, 0, 0))
        s.box(foot, 'ankle_drum', (-2.5, -1.5, -1.5), (5, 3, 3), 'joint')
        s.box(foot, 'foot_plate', (-3.5, -3, -7), (7, 2, 12), 'foot')
        s.box(foot, 'foot_cap', (-3, -1, -6), (6, 1, 7), 'foot')
        for tx in (-3, 1):
            s.box(foot, 'toe', (tx, -3, -9), (2, 2, 2), 'toe')
        s.box(foot, 'heel', (-1.5, -3, 5), (3, 1, 2), 'toe')
    # --- arms: shoulder frame -> forearm frame (claw jaws / drill bit)
    for side, tag in ((1, 'l'), (-1, 'r')):
        arm = s.top(f'arm_{tag}', pivot=(side * SHOULDER[0], SHOULDER[1], SHOULDER[2]), rot=(ARM_DEG, 0, 0))
        s.box(arm, 'shoulder_drum', (-2, -2.5, -2.5) if side > 0 else (-3, -2.5, -2.5), (5, 5, 5), 'joint')
        s.box(arm, 'upper_arm', (-1.5, -8, -2) if side > 0 else (-2.5, -8, -2), (4, 6, 4), 'armor')
        s.box(arm, 'arm_ram', (-1, -7, 2), (2, 5, 1), 'cyl')
        s.box(arm, 'arm_hose', (2.5, -7, -1) if side > 0 else (-3.5, -7, -1), (1, 5, 1), 'hose')
        fore = s.frame(arm, f'forearm_{tag}', pivot=(0, -UPPER_ARM, 0), rot=(FOREARM_DEG - ARM_DEG, 0, 0))
        s.box(fore, 'elbow_drum', (-3, -2, -2), (6, 4, 4), 'joint')
        s.box(fore, 'forearm', (-2, -2.5, -9), (4, 5, 7), 'armor')
        s.box(fore, 'forearm_rod', (-0.5, -3.5, -8), (1, 1, 5), 'rod')
        if tag == 'l':
            s.box(fore, 'wrist', (-2.5, -2.5, -11), (5, 5, 2), 'wrist')
            for jaw, sy in (('claw_top', 1), ('claw_bottom', -1)):
                f = s.frame(fore, jaw, pivot=(0, 1.5 * sy, -11), rot=(12 * sy, 0, 0))
                s.box(f, jaw + '_finger', (-2, -1, -5), (4, 2, 5), 'claw')
                s.box(f, jaw + '_tip', (-1.5, -2 if sy > 0 else 1, -6), (3, 1, 2), 'claw', tip=True)
        else:
            s.box(fore, 'drill_motor', (-2.5, -2.5, -11), (5, 5, 2), 'drill_motor')
            bit = s.frame(fore, 'drill_bit', pivot=(0, 0, -11))
            z = 0
            for w, ln in ((4, 2), (3, 2), (2, 2), (1, 2)):
                z -= ln
                s.box(bit, 'bit', (-w / 2, -w / 2, z), (w, w, ln), 'bit', tip=(w == 1) or None)
    # --- shoulder lamps
    L = s.top('lights')
    for side in (1, -1):
        s.box(L, 'shoulder_lamp', (10.5 if side > 0 else -13.5, 28, -13), (3, 3, 1), 'lamp')
    s.paint = vehicle_cockpit_aware(paint_exosuit)
    s.preview_scale = 6
    return s


# ============================================================================================ submarine

# Glass bubble: a rounded box (outer surface) x +-SUB_X, sill..top, front..back, every edge chamfered by SUB_BEVEL.
SUB_X, SUB_SILL, SUB_TOP, SUB_FRONT, SUB_BACK, SUB_BEVEL = 11, 9, 30, -36, -14, 5
BUBBLE_C = np.array([0.0, 19.5, -25.0])    # inside the bubble: glass faces pointing away from it are the outside
SUB_SEAT = (0, 6, -20)                     # seat surface under the pilot's hips (eye 22.32, 16 texels behind the glass)
PROP_C = (15.5, 13.0, 16.0)                # left propeller hub (ship space); the right one mirrors x
PROP_DUCT = 3.0                            # half the duct opening; blades reach 2.6
SUB_CABIN = dict(sill=SUB_SILL, hatch_top=24, lamp_y=19)
ICE_BLUE = [hexc('0f2c3a'), hexc('2b6f86'), hexc('5fb3c9'), hexc('a6e3ef'), hexc('e3fbff')]   # pale-blue accent


def _euler_model(Rm):
    """ModelPart angles (model radians, Rz * Ry * Rx) of a rotation matrix."""
    ry = math.asin(max(-1.0, min(1.0, -Rm[2, 0])))
    if abs(Rm[2, 0]) > 1 - 1e-9:                # gimbal lock (yaw +-90): put the whole remaining turn into x
        rx, rz = math.atan2(-Rm[1, 2], Rm[1, 1]), 0.0
    else:
        rx = math.atan2(Rm[2, 1], Rm[2, 2])
        rz = math.atan2(Rm[1, 0], Rm[0, 0])
    assert np.allclose(gst.rot_matrix(rx, ry, rz), Rm, atol=1e-9), Rm
    return rx, ry, rz


def pane(s, parent, name, origin, e1, e2, size, mat, inward, thick=1, **tags):
    """A box whose W x H face is the parallelogram origin + a*e1 + b*e2 (ship space, e1/e2 orthogonal unit vectors
    after normalising), ``thick`` texels deep toward ``inward``. Used for the chamfered bubble and its collar."""
    e1 = np.asarray(e1, float) / np.linalg.norm(e1)
    e2 = np.asarray(e2, float) / np.linalg.norm(e2)
    w, h = size
    o = np.asarray(origin, float)
    e3 = -np.cross(e1, e2)                     # box depth axis; det[e1 e2 e3] = -1 (ship space is model y-flipped)
    if e3 @ np.asarray(inward, float) < 0:
        o, e1, e3 = o + e1 * w, -e1, -e3
    rx, ry, rz = _euler_model(FLIP @ np.stack([e1, e2, e3], 1))
    rot = (-math.degrees(rx), math.degrees(ry), -math.degrees(rz))
    return s.box(parent, name, (0, -h, 0), (w, h, thick), mat, pivot=tuple(float(v) for v in o), rot=rot, **tags)


def build_bubble(s):
    """The pilot's glass bubble (translucent 'glass' group) and the white collar ring where it meets the hull."""
    X, sill, top, zf, zb, r = SUB_X, SUB_SILL, SUB_TOP, SUB_FRONT, SUB_BACK, SUB_BEVEL
    yt, zt, xf = top - r, zf + r, X - r          # top of the upright faces, start of the side/top faces, front half-width
    lb = int(math.floor(math.hypot(r, r)))      # chamfer pane width (7 of 7.07: a hairline gap, never an overlap)
    G = 'glass'
    pane(s, G, 'bubble_front', (-xf, sill, zf), (1, 0, 0), (0, 1, 0), (2 * xf, yt - sill), 'bubble', (0, 0, 1))
    pane(s, G, 'bubble_top', (-xf, top, zt), (1, 0, 0), (0, 0, 1), (2 * xf, zb - zt), 'bubble', (0, -1, 0))
    pane(s, G, 'bubble_brow', (-xf, yt, zf), (1, 0, 0), (0, 1, 1), (2 * xf, lb), 'bubble', (0, -1, 1))
    for side in (1, -1):
        pane(s, G, 'bubble_side', (side * X, sill, zt), (0, 0, 1), (0, 1, 0), (zb - zt, yt - sill), 'bubble', (-side, 0, 0))
        pane(s, G, 'bubble_cheek', (side * xf, sill, zf), (side, 0, 1), (0, 1, 0), (lb, yt - sill), 'bubble',
             (-side, 0, 1))
        pane(s, G, 'bubble_shoulder', (side * xf, top, zt), (side, -1, 0), (0, 0, 1), (lb, zb - zt), 'bubble',
             (-side, -1, 0))
        # corner facet: the triangle between brow, cheek and shoulder, filled with strips parallel to its top edge
        b = np.array([side * xf, top, zt], float)
        cpt = np.array([side * X, yt, zt], float)
        a = np.array([side * xf, yt, zf], float)
        e_bc = (cpt - b) / np.linalg.norm(cpt - b)
        mid = (b + cpt) / 2
        h_dir = (a - mid) / np.linalg.norm(a - mid)
        height, half = np.linalg.norm(a - mid), np.linalg.norm(cpt - b) / 2
        for k in range(int(height)):
            w = int(round(2 * half * (1 - (k + 0.6) / height)))
            if w < 1:
                break
            pane(s, G, 'bubble_corner', mid + h_dir * k - e_bc * (w / 2), e_bc, h_dir, (w, 1), 'bubble',
                 (-side, -1, 1))
    # collar: a 2-texel white ring from the glass's inner surface to one texel outside it, at the back of the bubble
    H = 'body'
    s.box(H, 'collar', (-xf, top - 1, zb), (2 * xf, 2, 2), 'collar')
    for side in (1, -1):
        s.box(H, 'collar', (X - 2 if side > 0 else -X - 1, 2, zb), (3, yt - 2, 2), 'collar')
        out = np.array([side, 1, 0]) / math.sqrt(2)
        pane(s, H, 'collar', np.array([side * (xf - 0.5), top + 0.5, zb]) + out, (side, -1, 0), (0, 0, 1), (lb + 1, 2),
             'collar', (-side, -1, 0), thick=2)


def build_submarine():
    """Selkie Submersible: a compact one-person submarine. A big chamfered glass bubble at the front (the pilot sits
    low in it and sees ahead, to the sides, down past the chin and up through the roof), a white hull with a pale
    ice-blue stripe, a white collar ring where bubble and hull meet, a dark ballast keel with a sonar dome under the
    nose, two thruster pods on pylons with ducted propellers, two headlights in the chin, a folded sample arm on the
    starboard cheek, a tail fin and stern light. Registration SL-06."""
    s = Vehicle('submarine', 'Selkie Submersible')
    body = s.top('body')
    s.top('glass')
    s.groups['hull'] = body
    B = 'body'
    sx, sy, sz = SUB_SEAT
    f1 = 4                                       # cabin floor (top of the floor slab)
    s.cockpit = {'seat': SUB_SEAT, 'eye': (sx, sy + gst.EYE_ABOVE_SEAT, sz),
                 'cabin': ((-10, 10), (f1, SUB_TOP - 1), (SUB_FRONT + 1, SUB_BACK - 1))}
    COCKPITS[s.key] = s.cockpit
    CABINS['submarine'] = SUB_CABIN
    build_bubble(s)
    # --- cabin shell under the bubble: floor slab, low side walls up to the sill, chin, rear bulkhead
    s.box(B, 'cabin_floor', (-SUB_X, 2, -31), (2 * SUB_X, f1 - 2, 17), 'cabin', ext='belly')
    for side in (1, -1):
        s.box(B, 'cabin_wall', (9 if side > 0 else -11, f1, -31), (2, SUB_SILL - f1, 16), 'cabin', ext='hull')
        s.box(B, 'chin', (8 if side > 0 else -SUB_X, 2, -37), (SUB_X - 8, SUB_SILL - 2, 6), 'cabin', ext='nose')
    # the middle of the chin stops a texel short of the pilot's feet (Stage 7), over a footwell in the floor
    s.box(B, 'chin', (-8, 2, -37), (16, SUB_SILL - 2, 5), 'cabin', ext='nose')
    s.box(B, 'footwell', (-8, 2, -32), (16, f1 - 2, 1), 'cabin', ext='belly')
    s.box(B, 'bulkhead', (-SUB_X, f1, SUB_BACK - 1), (2 * SUB_X, SUB_SILL - f1, 1), 'cabin', ext='hull')
    s.box(B, 'bulkhead', (-10, SUB_SILL, SUB_BACK - 1), (20, 16, 1), 'cabin', ext='hull')
    s.box(B, 'bulkhead', (-7.5, 25, SUB_BACK - 1), (15, 2, 1), 'cabin', ext='hull')
    s.box(B, 'bulkhead', (-5.5, 27, SUB_BACK - 1), (11, 2, 1), 'cabin', ext='hull')
    # --- cockpit furniture: seat, low dashboard on the chin with tilted displays, side consoles
    s.box(B, 'seat', (sx - 4, f1, sz - 3), (8, sy - f1, 6), 'seat', occ=0)
    s.box(B, 'seat_back', (sx - 4, sy, sz + 2), (8, 13, 2), 'seat', occ=0)
    s.box(B, 'headrest', (sx - 3, sy + 14, sz + 4), (6, 6, 1), 'seat', occ=0)
    s.box(B, 'dashboard', (-7, SUB_SILL, -35), (14, 2, 3), 'dash')
    s.box(B, 'dash_screens', (-6, 0, -1), (12, 4, 1), 'screen', pivot=(0, SUB_SILL + 2, -32), rot=(35, 0, 0))
    s.box(B, 'side_console', (-9, f1, sz - 4), (3, 4, 8), 'console')
    s.box(B, 'o2_rack', (6, f1, sz - 4), (3, 4, 5), 'o2rack')
    # --- hull: a white teardrop behind the collar (narrower than the ring), stepped down toward the tail
    s.box(B, 'hull', (-10, 5, -13), (20, 19, 27), 'hull')
    s.box(B, 'hull_low', (-9, 2, SUB_BACK), (18, 3, 28), 'belly')
    s.box(B, 'hull_shoulder', (-8, 24, -13), (16, 2, 25), 'hull')
    s.box(B, 'hull_deck', (-5, 26, -13), (10, 1, 21), 'hull')
    s.box(B, 'hatch_handle', (-2, 27, -5), (4, 1, 1), 'handle')
    s.box(B, 'antenna', (3, 27, 4), (1, 4, 1), 'antenna')
    s.box(B, 'keel', (-4, 0, -14), (8, 2, 22), 'keel')
    # --- tail: tapering stern, fin, stern cap
    s.box(B, 'hull_aft', (-9, 6, 14), (18, 17, 6), 'hull')
    s.box(B, 'tail', (-7, 8, 20), (14, 13, 5), 'hull')
    s.box(B, 'tail_end', (-5, 10, 25), (10, 9, 3), 'hull')
    s.box(B, 'stern_cap', (-3, 12, 28), (6, 5, 2), 'stern')
    s.box(B, 'tail_fin', (-1, 23, 14), (2, 3, 12), 'fin')
    s.box(B, 'tail_fin_low', (-1, 21, 20), (2, 2, 5), 'fin')
    s.box(B, 'tail_fin_top', (-1, 26, 17), (2, 2, 8), 'fin')
    # --- sonar dome under the nose
    s.box(B, 'sonar_base', (-4, 1, -33), (8, 1, 6), 'sonar')
    s.box(B, 'sonar_dome', (-3, 0, -32), (6, 1, 4), 'sonar')
    # --- sample arm folded on the starboard cheek (fixed): shoulder drum, upper arm, forearm, two-finger claw
    arm = s.frame(body, 'sample_arm', pivot=(-11.5, 5.5, -33), rot=(0, 0, 0))
    s.box(arm, 'arm_shoulder', (-1, -1.5, -1.5), (2, 3, 3), 'joint')
    s.box(arm, 'arm_upper', (-1.5, -1, -6), (2, 2, 5), 'armor')
    s.box(arm, 'arm_elbow', (-2, -2.5, -7.5), (3, 3, 2), 'joint')
    s.box(arm, 'arm_fore', (-1, -4.5, -7), (1, 3, 1), 'rod')
    s.box(arm, 'arm_claw', (-1.5, -5.5, -8), (2, 1, 3), 'claw')
    # --- thruster pods on pylons, open ducts at the back
    px, py, pz = PROP_C
    for side in (1, -1):
        cx = side * px
        s.box(B, 'pylon', (10 if side > 0 else -13, py - 1.5, 2), (3, 3, 8), 'pylon')
        s.box(B, 'pod', (cx - 3, py - 3, 0), (6, 6, int(pz) - 4), 'pod')
        s.box(B, 'pod_nose', (cx - 2, py - 2, -2), (4, 4, 2), 'pod_nose')
        s.box(B, 'pod_tip', (cx - 1, py - 1, -3), (2, 2, 1), 'pod_nose')
        for lo, size in (((-4, 3), (8, 1)), ((-4, -4), (8, 1)), ((-4, -3), (1, 6)), ((3, -3), (1, 6))):
            s.box(B, 'duct', (cx + lo[0], py + lo[1], pz - 4), (size[0], size[1], 7), 'duct')
    for side, tag in ((1, 'left'), (-1, 'right')):
        prop = s.top(f'propeller_{tag}', pivot=(side * px, py, pz))
        s.box(prop, 'prop_hub', (-1, -1, -1.5), (2, 2, 3), 'prop_hub')
        s.box(prop, 'prop_cap', (-0.5, -0.5, 1.5), (1, 1, 1), 'prop_hub')
        for k, (ang, size, lo) in enumerate(((25, (1, 5, 1), (-0.5, -2.5, -0.5)), (25, (5, 1, 1), (-2.5, -0.5, -0.5)))):
            rot = (0, side * ang, 0) if k == 0 else (side * ang, 0, 0)       # pitched blades
            s.box(prop, 'prop_blade', lo, size, 'blade', rot=rot)
    # --- lights: headlights in the chin, port/starboard navigation lamps on the pod noses, white stern light
    L = s.top('lights')
    for side in (1, -1):
        s.box(L, 'headlight', (5 if side > 0 else -9, 4, -38), (4, 4, 1), 'headlight')
        s.box(L, 'nav_lamp', (side * px + (2 if side > 0 else -3), py - 0.5, -1), (1, 1, 1),
              'nav_red' if side > 0 else 'nav_green')
    s.box(L, 'stern_light', (-1, 13.5, 30), (2, 2, 1), 'stern_light')
    s.paint = submarine_aware(paint_submarine)
    s.preview_scale = 5
    return s


def sub_cabin_face(c):
    """True when this texel's face looks into the bubble cabin (painted as the interior)."""
    q = (c.p[0] + c.n[0] * 0.6, c.p[1] + c.n[1] * 0.6, c.p[2] + c.n[2] * 0.6)
    ax = abs(q[0])
    if not (ax < 10 and 4 - 0.01 <= q[1] < SUB_TOP - 1 and SUB_FRONT + 1 - 0.01 <= q[2] <= SUB_BACK - 1 + 0.01):
        return False
    return (ax - (SUB_X - SUB_BEVEL)) - (q[2] - SUB_FRONT) < -1.0      # inside the cheek chamfer


def paint_bubble(c):
    """Bubble glass: the inner faces (seen from the seat) are nearly clear; the outer faces carry a pale ice-blue tint
    and two soft reflection bands across the upper front, so the bubble reads from outside."""
    d = np.array(c.p) - BUBBLE_C
    outer = float(np.dot(c.n, d)) > 0
    if not outer:
        return (130, 205, 225, 26), {}
    x, y, z = c.p
    k = y - z * 0.55 + x * 0.35                 # diagonal reflection bands (world space, continuous over panes)
    if 41.5 <= k < 44 or 46 <= k < 47:
        return (225, 250, 255, 150), {}
    if c.n[1] > 0.7 or (c.n[1] > 0.3 and c.n[2] < -0.3):
        return (175, 230, 245, 90), {}
    return (140, 210, 232, 70), {}


def submarine_aware(painter):
    def paint(c):
        if c.mat == 'bubble':
            return paint_bubble(c)
        r = paint_cockpit_part(c)
        if r is not None:
            return r
        if sub_cabin_face(c):
            em = {}
            return paint_cabin_v(c, em), em
        if c.mat == 'cabin':
            saved = c.mat
            c.mat = c.tags.get('ext', 'hull')
            try:
                return painter(c)
            finally:
                c.mat = saved
        return painter(c)
    return paint


def paint_submarine(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    side_x = c.side and abs(c.n[0]) > 0.7
    outward = side_x and c.n[0] * x > 0

    if m == 'hull':
        col = metal(c, HULL, 3 if not c.bottom else 2)
        if (c.side and abs(c.n[2]) < 0.7 or c.top) and hl(z) == 7:
            col = HULL[2]                                   # panel seam
        if outward:
            if 17 <= y < 19:
                col = ICE_BLUE[3] if hl(y) == 18 else ICE_BLUE[2]
            elif hl(y) == 16:
                col = TEAL[2]
            elif hl(y) == 6:
                col = HULL[2]
            for zc in (-6.5, 1.5):                          # two portholes: dark rim, blue glass with a glint
                r = math.hypot(y - 21.5, z - zc)
                if r < 1.6:
                    col = GLASS[3] if (y - 21.5) > 0.4 and (z - zc) < -0.4 else GLASS[1]
                elif r < 2.5:
                    col = STEEL_DARK[2]
        if c.top:
            if y > 26.5 and abs(x) < 5:                     # deck: entry hatch ring and a pale-blue walkway edge
                r = math.hypot(x, z + 4)
                if 3.0 <= r < 4.0:
                    col = STEEL_DARK[2]
                elif r < 3.0:
                    col = HULL[2] if (hl(x) + hl(z)) % 2 else HULL[3]
                elif hl(abs(x)) == 4:
                    col = ICE_BLUE[2]
            elif 24 < y < 26.5 and hl(abs(x)) == 7:
                col = TEAL[2]
        if c.facing(2, 1) and z > 19 and hl(y) == 9:        # stern faces: hazard band
            col = hazard(c, a=hl(x), b=0, width=2)
        return col, em

    if m == 'belly':                                        # lower hull band: grey-white sides, graphite underside
        if c.bottom:
            return (TILE[0] if hl(x) % 5 == 0 or hl(z) % 5 == 0 else TILE[2]), em
        col = metal(c, HULL, 2, bevel=False)
        if hl(y) == 2:
            col = HULL[1]
        return col, em

    if m == 'nose':                                         # the chin: headlight bezels, sonar window, stripe
        col = metal(c, HULL, 3)
        if c.facing(2, -1):
            ax = abs(x)
            if 4 <= ax < 10 and 3 <= y < 9:
                col = STEEL_DARK[2] if (3 <= y < 4 or 8 <= y) or ax < 5 or ax >= 9 else STEEL_DARK[1]
            elif ax < 3 and 4 <= y < 7:                     # forward sonar window
                col = NAVY[2] if hl(y) != 5 else NAVY[3]
                if hl(y) == 5 and abs(x) < 1:
                    col = (90, 210, 235, 255)
                    em['lights'] = (25, 80, 95, 255)
            elif hl(y) == 2:
                col = hazard(c, a=hl(x), b=0, width=2)
            elif hl(y) == 8:
                col = ICE_BLUE[2]
        if c.top:
            col = HULL[3] if hl(z) != -37 else HULL[4]
        if outward:
            if hl(y) == 8:
                col = ICE_BLUE[2]
            if hl(y) == 7:
                col = TEAL[2]
        return col, em

    if m == 'tiles':                                        # underside: graphite plating
        if c.bottom:
            return (TILE[0] if hl(x) % 5 == 0 or hl(z) % 5 == 0 else TILE[2]), em
        return (STEEL_DARK[1] if hl(z) % 4 == 0 else STEEL_DARK[2]), em

    if m == 'keel':                                         # ballast keel: graphite with orange weight marks
        col = metal(c, STEEL_DARK, 2)
        if c.side and abs(c.n[0]) > 0.7 and hl(z) % 6 == 0:
            col = ORANGE[2]
        if c.bottom:
            col = STEEL_DARK[1]
        return col, em

    if m == 'collar':
        col = metal(c, HULL, 3, bevel=False)
        if c.facing(2, -1):
            col = HULL[4]
        if c.facing(2, 1) or (c.side and abs(c.n[2]) < 0.7 and hl(z) == SUB_BACK + 1):
            col = TEAL[2]
        return col, em

    if m == 'pod':
        col = metal(c, HULL, 3 if not c.bottom else 2)
        if c.side or c.top:
            if hl(z) in (0, 1):
                col = ICE_BLUE[3] if hl(z) == 0 else ICE_BLUE[2]
            elif hl(z) == 2:
                col = TEAL[2]
        if outward and registration(c, '06', 3 if c.n[0] > 0 else -10, PROP_C[1] + 2):
            col = NAVY[2]
        if c.facing(2, 1):
            col = STEEL_DARK[1]
        return col, em
    if m == 'pod_nose':
        col = metal(c, STEEL_DARK, 3, bevel=False)
        if c.facing(2, -1):
            col = STEEL_DARK[1] if (c.i + c.j) % 2 == 0 else STEEL_DARK[2]   # intake grille
        return col, em
    if m == 'duct':
        lip = hl(z) >= PROP_C[2] + 2
        cxv = PROP_C[0] * (1 if x > 0 else -1)
        facing_in = (c.side and ((abs(c.n[0]) > 0.7 and c.n[0] * (cxv - x) > 0) or
                                 (abs(c.n[1]) > 0.7 and c.n[1] * (PROP_C[1] - y) > 0))) or \
                    (c.top and y < PROP_C[1]) or (c.bottom and y > PROP_C[1])
        if facing_in:
            return (STEEL_DARK[1] if hl(z) % 2 else STEEL_DARK[2]), em
        if c.facing(2, 1) or c.facing(2, -1):
            return (ORANGE[2] if c.facing(2, 1) else STEEL_DARK[2]), em
        col = metal(c, HULL, 3, bevel=False)
        if lip:
            col = ORANGE[2]
        elif hl(z) == PROP_C[2] - 4:
            col = HULL[2]
        return col, em
    if m == 'pylon':
        return metal(c, STEEL_DARK, 2), em
    if m == 'prop_hub':
        if c.facing(2, 1):
            return ORANGE[3], em
        return (STEEL_DARK[3] if c.top else STEEL_DARK[2]), em
    if m == 'blade':
        tip = c.i in (0, c.fw - 1) if c.fw > 1 else c.j in (0, c.fh - 1)
        if tip and max(c.fw, c.fh) > 2:
            return ORANGE[3], em
        return (STEEL[4] if (c.i + c.j) % 2 == 0 else STEEL[3]), em

    if m == 'stern':
        col = metal(c, STEEL_DARK, 3, bevel=False)
        if c.facing(2, 1) and c.j in (0, c.fh - 1):
            col = STEEL_DARK[1]
        return col, em
    if m == 'fin':
        col = metal(c, HULL, 3, bevel=False)
        if c.side and y >= 27:
            col = ICE_BLUE[2]
        if c.top or (c.facing(2, -1) and y < 27):
            col = ORANGE[2] if c.top and y > 28 else HULL[4]
        return col, em
    if m == 'handle':
        return (ORANGE[3] if c.top else ORANGE[2]), em
    if m == 'antenna':
        return (ORANGE[2] if c.j == 0 else STEEL[3]), em

    if m == 'sonar':
        col = NAVY[2] if not c.bottom else NAVY[1]
        if c.bottom and c.fw <= 6 and 1 <= c.i < c.fw - 1 and 1 <= c.j < c.fh - 1:
            col = (70, 190, 215, 255) if (c.i + c.j) % 2 == 0 else NAVY[3]
            em['lights'] = (20, 70, 80, 255)
        if c.side and c.fw > 6:
            col = ICE_BLUE[1]
        return col, em

    if m == 'o2rack':                                       # oxygen bottles beside the seat (light blue O2 code)
        col = STEEL_DARK[2]
        if c.side and not c.facing(0, 1) and c.j not in (0,):
            col = (116, 184, 244, 255) if c.i % 2 == 0 else (51, 132, 218, 255)
        if c.top:
            col = STEEL[3] if (c.i + c.j) % 2 == 0 else STEEL_DARK[3]
        return col, em

    if m == 'joint':
        return joint(c, em), em
    if m == 'armor':
        col = metal(c, HULL, 3)
        if c.side and c.j == c.fh - 1:
            col = STEEL_DARK[2]
        if c.side and abs(c.n[0]) > 0.7 and c.j == 0:
            col = ORANGE[2]
        return col, em
    if m == 'rod':
        return piston_rod(c), em
    if m == 'claw':
        return (STEEL[3] if c.top else (STEEL[2] if c.j % 2 else STEEL_DARK[3])), em

    # lights group
    if m == 'headlight':
        return lens(c, em, WARM, GLOW_WARM, (2, -1)), em
    if m in ('nav_red', 'nav_green'):
        em['lights'] = gst.GLOW_RED if m == 'nav_red' else gst.GLOW_GREEN
        return (SH_RED[3] if m == 'nav_red' else (107, 214, 107, 255)), em
    if m == 'stern_light':
        return lens(c, em, WARM, GLOW_WARM, (2, 1)), em
    raise KeyError(m)


# ============================================================================================ checks

def ship_point(part, local_ship):
    """A point given in a part's local ship-space coordinates, in ship space (rest or current pose)."""
    M = part.world_matrix()
    m = np.array([local_ship[0], -local_ship[1], local_ship[2]], float)
    w = M[:3, :3] @ m + M[:3, 3]
    return np.array([w[0], -w[1], w[2]])


def min_y(v, names):
    lo = 1e9
    for cube in v.cubes():
        p = cube.part
        if not any(anc.name in names for anc in _ancestors(p)):
            continue
        M = p.world_matrix()
        o = np.array(cube.origin)
        for dx in (0, cube.size[0]):
            for dy in (0, cube.size[1]):
                for dz in (0, cube.size[2]):
                    w = M[:3, :3] @ (o + [dx, dy, dz]) + M[:3, 3]
                    lo = min(lo, -w[1])
    return lo


def _ancestors(p):
    while p is not None:
        yield p
        p = p.parent


def with_rot(part, d):
    """Adds (dx, dy, dz) model-space radians to a part's rotation; returns the undo value."""
    old = part.rot
    part.rot = (old[0] + d[0], old[1] + d[1], old[2] + d[2])
    return old


# Coplanar pairs that the bounding-box test reports but that never touch: the windshield pillar is a sloped box whose
# bounding box reaches back to z -9, but at the shoulder's height (y 25..32) the pillar itself lies in front of z -12.9
# while the shoulder housing starts at z -12.
gst.HIDDEN_COPLANAR.update({('pillar', 'shoulder'), ('pillar_2', 'shoulder_2')})
# Submarine: the collar ring is five overlapping white boxes of one colour (top bar, side bars, chamfer bars), so their
# shared front/back planes cannot show; the bulkhead's top corners and the bubble's chamfer panes meet at z -14, where
# both faces look into the collar; the dashboard and the cheek panes both stand on the chin (bottom faces hidden).
gst.HIDDEN_COPLANAR.update({(a, b) for a in ('collar', 'collar_2', 'collar_4') for b in ('collar_3', 'collar_5')} |
                           {(a, b) for a in ('bulkhead_2', 'bulkhead_3', 'bulkhead_4')
                            for b in ('bubble_shoulder', 'bubble_shoulder_2')} |
                           {('dashboard', 'bubble_cheek'), ('dashboard', 'bubble_cheek_2')})


def visible_warnings(v):
    """coplanar_warnings without glass/glass pairs (the bubble panes' 1-texel edge faces meet at the chamfers; both
    sides are the same translucent glass, so a tie cannot be seen)."""
    return [w for w in coplanar_warnings(v) if not (w.startswith('bubble_') and ' / bubble_' in w)]


def part_table(v):
    """Model-space pivot and rest rotation of every named frame (the parts the renderer animates)."""
    rows = []
    for p in v.parts():
        if p.parent is None or p.cubes:
            continue
        piv = tuple(round(a, 3) + 0.0 for a in p.pivot)
        rot = tuple(round(a, 4) + 0.0 for a in p.rot)
        rows.append(f'    {p.name:<12} parent {p.parent.name:<10} pivot {piv} rot {rot}')
    return rows


def check_animation(rover, exo):
    out = []
    # rover: positive xRot rolls forward, positive yRot steers right, tyres touch the ground
    w = rover.part('wheel_fl')
    top0 = ship_point(w, (0, 9, 0))
    old = with_rot(w, (0.2, 0, 0))
    top1 = ship_point(w, (0, 9, 0))
    w.rot = old
    assert top1[2] < top0[2], 'wheel roll sign'
    st = rover.part('steer_fl')
    f0 = ship_point(w, (0, 0, -9))
    old = with_rot(st, (0, 0.3, 0))
    f1 = ship_point(w, (0, 0, -9))
    st.rot = old
    assert f1[0] < f0[0], 'steer sign'
    ground = min_y(rover, ('wheel_fl', 'wheel_fr', 'wheel_rl', 'wheel_rr'))
    out.append(f'rover: +xRot rolls forward, +yRot steers right (-x), tyre contact y = {ground:.3f}')
    # exosuit: positive hip xRot swings the foot back; soles on y = 0
    hip = exo.part('leg_l')
    foot = exo.part('foot_l')
    a0 = ship_point(foot, (0, 0, 0))
    old = with_rot(hip, (0.2, 0, 0))
    a1 = ship_point(foot, (0, 0, 0))
    hip.rot = old
    assert a1[2] > a0[2], 'hip sign'
    sole = min_y(exo, ('foot_l', 'foot_r'))
    knee = ship_point(exo.part('knee_l'), (0, 0, 0))
    up = np.linalg.det(foot.world_matrix()[:3, :3])
    flat = foot.world_matrix()[:3, :3]
    out.append(f'exosuit: +xRot on leg_* swings the leg back, knee at y {knee[1]:.2f} z {knee[2]:.2f}, '
               f'ankle at y {a0[1]:.2f} z {a0[2]:.2f}, sole y = {sole:.3f}, foot level = '
               f'{abs(flat[1, 1] - 1) < 1e-9 and up > 0}')
    assert abs(sole) < 1e-6 and abs(ground) < 1e-6
    return out


def _corners(v, names):
    out = []
    for cube in v.cubes():
        if not any(anc.name in names for anc in _ancestors(cube.part)):
            continue
        M = cube.part.world_matrix()
        o = np.array(cube.origin)
        for dx in (0, cube.size[0]):
            for dy in (0, cube.size[1]):
                for dz in (0, cube.size[2]):
                    w = M[:3, :3] @ (o + [dx, dy, dz]) + M[:3, 3]
                    out.append((w[0], -w[1], w[2]))
    return np.array(out)


def check_submarine(sub):
    """Propellers spin about their own Z axis inside the duct opening at every angle; the keel rests on y = 0."""
    out = []
    for tag, side in (('left', 1), ('right', -1)):
        prop = sub.part(f'propeller_{tag}')
        cx, cy, cz = side * PROP_C[0], PROP_C[1], PROP_C[2]
        reach = 0.0
        for deg in range(0, 360, 5):
            old = with_rot(prop, (0, 0, math.radians(deg)))
            pts = _corners(sub, (prop.name,))
            prop.rot = old
            reach = max(reach, float(np.max(np.maximum(np.abs(pts[:, 0] - cx), np.abs(pts[:, 1] - cy)))))
            assert np.all(np.abs(pts[:, 2] - cz) < 3.0), 'propeller leaves its plane'
        assert reach < PROP_DUCT - 0.2, f'propeller_{tag} reaches {reach:.2f}, duct opening {PROP_DUCT}'
        out.append(f'submarine: propeller_{tag} hub ({cx}, {cy}, {cz}) spins with zRot, blade reach {reach:.2f} '
                   f'< duct {PROP_DUCT}')
    pts = _corners(sub, ('body', 'glass', 'lights', 'propeller_left', 'propeller_right'))
    lo, hi = pts.min(0), pts.max(0)
    assert abs(lo[1]) < 1e-6, lo
    out.append(f'submarine: extent x {lo[0]:.1f}..{hi[0]:.1f}, y {lo[1]:.1f}..{hi[1]:.1f}, z {lo[2]:.1f}..{hi[2]:.1f} '
               f'texels = {(hi[0] - lo[0]) / 16:.2f} wide, {(hi[1] - lo[1]) / 16:.2f} tall, '
               f'{(hi[2] - lo[2]) / 16:.2f} long (blocks)')
    return out


# ============================================================================================ java output

def write_java(vehicles):
    body = '\n\n'.join(java_for(v, m) for v, m in vehicles)
    src = f'''package com.starhaven.client.vehicle;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Geometry of the vehicles you sit in: {{@link #rover()}} (Pathfinder Rover), {{@link #exosuit()}} (Strider Exosuit) and
 * {{@link #submarine()}} (Selkie Submersible).
 *
 * <p><b>GENERATED by {{@code tools/art/generate_vehicle_models.py}} — do not edit by hand.</b> The same script paints
 * the matching atlases ({{@code textures/entity/<id>.png}}) and emissive layers ({{@code <id>_lights.png}}), so change
 * the geometry there and re-run it. The script docstring documents every animated part.
 *
 * <p>Rover groups: {{@code body}}, {{@code glass}} (translucent pass), {{@code steer_fl}}/{{@code steer_fr}} (yRot =
 * steering, positive = right; each holds {{@code wheel_fl}}/{{@code wheel_fr}}), {{@code wheel_rl}}, {{@code wheel_rr}}
 * (xRot = roll, positive = forward, radius {{@link #ROVER_WHEEL_RADIUS}} texels) and {{@code lights}}.
 *
 * <p>Exosuit groups: {{@code torso}}, {{@code glass}}, {{@code lights}}, {{@code leg_l}}/{{@code leg_r}} (hip →
 * {{@code knee_*}} → {{@code foot_*}}, all xRot; positive swings back), {{@code arm_l}} (→ {{@code forearm_l}} →
 * {{@code claw_top}}/{{@code claw_bottom}}) and {{@code arm_r}} (→ {{@code forearm_r}} → {{@code drill_bit}}, spun with
 * zRot).
 *
 * <p>Submarine groups: {{@code body}} (hull, cockpit, pods; child {{@code sample_arm}}), {{@code glass}} (the bubble,
 * translucent pass), {{@code propeller_left}}/{{@code propeller_right}} (spin with zRot about the thrust axis) and
 * {{@code lights}} (headlights, navigation lamps, stern light). Coordinates are model space: x = left, -y = up (the
 * contact plane is y = 0), -z = forward.
 */
public final class VehicleGeometry {{

    /** Rover wheel radius in texels: roll angle (radians) = forward distance (blocks) * 16 / radius. */
    public static final float ROVER_WHEEL_RADIUS = {float(WHEEL_R)}F;
    /** Largest steering angle (degrees) at which the front tyres stay clear of the cab. */
    public static final float ROVER_MAX_STEER_DEGREES = {float(MAX_STEER)}F;

    private VehicleGeometry() {{}}

{body}
}}
'''
    os.makedirs(os.path.dirname(JAVA_OUT), exist_ok=True)
    with open(JAVA_OUT, 'w') as f:
        f.write(src)


# The rigid hull of each vehicle (what must not be driven into a wall): the rover's arms of the suspension and wheels
# included, the exosuit's pod without its legs and tool arms (they reach into the rock it mines, like a player's hand).
HULL_GROUPS = {'rover': ('body', 'glass', 'lights', 'steer_fl', 'steer_fr', 'wheel_rl', 'wheel_rr'),
               'exosuit': ('torso', 'glass', 'lights'),
               'submarine': ('body', 'glass', 'lights', 'propeller_left', 'propeller_right')}


def hull_extent(v):
    """(nose, tail, half width, height) of the rigid hull in texels: forward of / behind the centre, either side."""
    pts = _corners(v, HULL_GROUPS[v.key])
    return -pts[:, 2].min(), pts[:, 2].max(), np.abs(pts[:, 0]).max(), pts[:, 1].max()


def write_seats(vehicles):
    lines = []
    for v, _ in vehicles:
        sx, sy, sz = v.cockpit['seat']
        k = v.key.upper()
        lines.append(f'    /** {v.title}: seat surface {sy / 16:.4f} blocks above the ground, {-sz / 16:.4f} forward of the centre. */')
        lines.append(f'    public static final double {k}_UP = {sy / 16!r};')
        lines.append(f'    public static final double {k}_FORWARD = {-sz / 16!r};')
        nose, tail, half, top = (round(float(e), 4) for e in hull_extent(v))
        lines.append(f'    /** {v.title}: rigid hull {nose / 16:.4f} blocks ahead of the centre, {tail / 16:.4f} behind, '
                     f'{half / 16:.4f} to either side, {top / 16:.4f} tall. */')
        lines.append(f'    public static final double {k}_NOSE = {nose / 16!r}, {k}_TAIL = {tail / 16!r}, '
                     f'{k}_HALF_WIDTH = {half / 16!r}, {k}_HEIGHT = {top / 16!r};')
    src = """package com.starhaven.vehicle;

/**
 * Where the driver sits in each surface vehicle, in blocks relative to the entity position (forward = along its yaw).
 *
 * <p><b>GENERATED by {@code tools/art/generate_vehicle_models.py} from the same geometry as the models.</b> The
 * script refuses to write a vehicle whose seated view is blocked (the cockpit standard of
 * {@link com.starhaven.ship.CockpitVehicle}) or whose seated driver would clip (head, torso, arms or legs inside the
 * cab, {@code check_occupants}), so a seat and its cockpit can never drift apart. The hull extents feed the vehicles'
 * wall probe (the model is longer than the square hitbox; see {@link VehicleEntity}).
 */
public final class VehicleSeats {

    private VehicleSeats() {}

""" + '\n'.join(lines) + '\n}\n'
    os.makedirs(os.path.dirname(SEATS_OUT), exist_ok=True)
    with open(SEATS_OUT, 'w') as f:
        f.write(src)


# ============================================================================================ previews

def _box_faces(lo, size):
    x0, y0, z0 = lo
    w, h, d = size
    return [((x0, y0, z0), (0, 0, 1), (0, 1, 0), d, h, (-1, 0, 0)), ((x0 + w, y0, z0), (0, 0, 1), (0, 1, 0), d, h, (1, 0, 0)),
            ((x0, y0, z0), (1, 0, 0), (0, 0, 1), w, d, (0, -1, 0)), ((x0, y0 + h, z0), (1, 0, 0), (0, 0, 1), w, d, (0, 1, 0)),
            ((x0, y0, z0), (1, 0, 0), (0, 1, 0), w, h, (0, 0, -1)), ((x0, y0, z0 + d), (1, 0, 0), (0, 1, 0), w, h, (0, 0, 1))]


def _shade(n_ship, night):
    n_world = np.asarray(n_ship, float) * np.array([1.0, 1.0, -1.0])
    light = 0.4 + 0.6 * min(1.0, max(0.0, float(n_world @ LIGHT0)) + max(0.0, float(n_world @ LIGHT1)))
    return light * (0.28 if night else 1.0)


def render(v, tex, emiss, toward, scale, night=False, extra=(), grid=False):
    """gst.render_view plus: translucent glass (back faces culled, alpha-blended like entityTranslucentCull),
    flat-coloured extra boxes (player silhouettes) and an optional 1-block grid behind the model."""
    right, up, tv = view_vectors(toward)
    sub = max(2, int(scale * 1.6) + 1)
    arr = np.asarray(tex).astype(np.float32)
    glow_arr = np.asarray(emiss['lights']).astype(np.float32)[..., :3]
    gk = 1.0 if night else 0.3
    solid, glassy = [], []
    for cube in v.cubes():
        M = cube.part.world_matrix()
        for face, fw, fh, A, U, V, N, (pu, pv) in face_samples(cube):
            n_ship = FLIP @ (M[:3, :3] @ N)
            ii, jj = np.meshgrid(np.arange(fw * sub), np.arange(fh * sub))
            si, sj = (ii + 0.5) / sub, (jj + 0.5) / sub
            ti, tj = np.floor(si).astype(int), np.floor(sj).astype(int)
            texel = arr[pv + tj, pu + ti]
            glow = glow_arr[pv + tj, pu + ti] * gk
            local = A[None, None, :] + U[None, None, :] * si[..., None] + V[None, None, :] * sj[..., None]
            ship_p = (local @ M[:3, :3].T + M[:3, 3]) * np.array([1.0, -1.0, 1.0])
            col = np.clip(texel[..., :3] * _shade(n_ship, night) + glow, 0, 255)
            a = texel[..., 3]
            op = a > 200
            if op.any():
                solid.append((ship_p[op], col[op]))
            gl = (a > 0) & ~op
            if gl.any() and float(np.dot(n_ship, tv)) > 0:
                glassy.append((ship_p[gl], col[gl], max(0.22, float(a[gl].mean()) / 255)))
    for lo, size, rgb in extra:
        for A, U, V, fw, fh, N in _box_faces(lo, size):
            n = int(max(1, fw * sub)), int(max(1, fh * sub))
            ii, jj = np.meshgrid(np.arange(n[0]), np.arange(n[1]))
            si, sj = (ii + 0.5) / sub, (jj + 0.5) / sub
            p = np.array(A)[None, None, :] + np.array(U)[None, None, :] * si[..., None] + np.array(V)[None, None, :] * sj[..., None]
            c = np.tile(np.array(rgb, np.float32) * _shade(N, night), (p.shape[0], p.shape[1], 1))
            solid.append((p.reshape(-1, 3), c.reshape(-1, 3)))
    allp = np.concatenate([p for p, _ in solid])
    scr = np.stack([allp @ right, allp @ up], -1)
    lo, hi = scr.min(0) - 2, scr.max(0) + 2
    w = int((hi[0] - lo[0]) * scale) + 1
    h = int((hi[1] - lo[1]) * scale) + 1

    def project(p):
        px = ((p @ right - lo[0]) * scale).astype(int)
        py = ((hi[1] - p @ up) * scale).astype(int)
        return py * w + px, p @ tv

    bg = np.array([16, 20, 26] if night else [196, 206, 214], np.float32)
    img = np.tile(bg, (h * w, 1))
    if grid:                                    # block grid (16 texels) in the background
        gx = np.arange(w) / scale + lo[0]
        gy = hi[1] - np.arange(h) / scale
        line = (np.abs(((gy[:, None] + 1e-3) % 16)) < 1.0 / scale) | (np.abs(((gx[None, :] + 1e-3) % 16)) < 1.0 / scale)
        img[line.reshape(-1)] = bg * 0.85
        ground = (gy[:, None] < 0) & np.ones((1, w), bool)
        img[ground.reshape(-1)] = np.array([150, 112, 86], np.float32)
    zbuf = np.full(h * w, -1e9)
    pts = np.concatenate([p for p, _ in solid])
    cols = np.concatenate([c for _, c in solid])
    key, depth = project(pts)
    order = np.lexsort((-depth, key))
    ks = key[order]
    first = np.ones(len(order), bool)
    first[1:] = ks[1:] != ks[:-1]
    win = order[first]
    img[key[win]] = cols[win]
    zbuf[key[win]] = depth[win]
    glassy.sort(key=lambda g: float(np.mean(g[0] @ tv)))
    for p, c, a in glassy:                      # far panes first
        key, depth = project(p)
        vis = depth > zbuf[key] + 0.01
        key, c = key[vis], c[vis]
        uk, idx = np.unique(key, return_index=True)
        img[uk] = img[uk] * (1 - a) + c[idx] * a
    img = np.clip(img, 0, 255).reshape(h, w, 3)
    return Image.fromarray(img.astype(np.uint8), 'RGB')


SKIN, SHIRT, PANTS = (196, 146, 108), (60, 160, 170), (62, 70, 140)


def standing_player(x, z):
    """Minecraft player model (32 texels = 2 blocks tall) standing at (x, 0, z), facing -z."""
    return [((x - 4, 24, z - 4), (8, 8, 8), SKIN), ((x - 4, 12, z - 2), (8, 12, 4), SHIRT),
            ((x - 8, 12, z - 2), (4, 12, 4), SKIN), ((x + 4, 12, z - 2), (4, 12, 4), SKIN),
            ((x - 4, 0, z - 2), (4, 12, 4), PANTS), ((x, 0, z - 2), (4, 12, 4), PANTS)]


def seated_pilot(v):
    """The seated driver as the game poses it: head bottom 14.4 texels over the seat, thighs forward."""
    sx, sy, sz = v.cockpit['seat']
    return [((sx - 4, sy + 14.4, sz - 4), (8, 8, 8), SKIN), ((sx - 4, sy + 2.4, sz - 2), (8, 12, 4), SHIRT),
            ((sx - 7.5, sy + 4, sz - 6), (3.5, 4, 8), SKIN), ((sx + 4, sy + 4, sz - 6), (3.5, 4, 8), SKIN),
            ((sx - 4, sy + 0.4, sz - 10), (8, 4, 12), PANTS)]


def sheet(rows, out):
    pad = 10
    row_imgs = []
    for row in rows:
        hgt = max(i.height for i in row)
        wid = sum(i.width for i in row) + pad * (len(row) - 1)
        r = Image.new('RGB', (wid, hgt), (28, 32, 38))
        x = 0
        for i in row:
            r.paste(i, (x, 0))
            x += i.width + pad
        row_imgs.append(r)
    W = max(r.width for r in row_imgs) + 2 * pad
    Ht = sum(r.height for r in row_imgs) + pad * (len(row_imgs) + 1)
    s = Image.new('RGB', (W, Ht), (28, 32, 38))
    y = pad
    for r in row_imgs:
        s.paste(r, (pad, y))
        y += r.height + pad
    s.save(out)
    return out


def atlas_tiles(tex, emiss):
    zoom = 3 if tex.width <= 256 else 2
    atlas = tex.resize((tex.width * zoom, tex.height * zoom), Image.NEAREST)
    checker = Image.new('RGBA', atlas.size, (60, 64, 70, 255))
    cp = checker.load()
    for yy in range(atlas.height):
        for xx in range(atlas.width):
            if (xx // 12 + yy // 12) % 2:
                cp[xx, yy] = (74, 78, 86, 255)
    checker.alpha_composite(atlas)
    em = Image.new('RGB', tex.size, (0, 0, 0))
    em.paste(emiss['lights'].convert('RGB'), (0, 0), emiss['lights'])
    return [checker.convert('RGB'), em.resize(atlas.size, Image.NEAREST)]


def pose_parts(v, poses):
    saved = []
    for name, d in poses.items():
        p = v.part(name)
        saved.append((p, with_rot(p, tuple(math.radians(a) for a in d))))
    return saved


def unpose(saved):
    for p, r in saved:
        p.rot = r


_FACE_N = {face: np.array(spec[5], float) for face, spec in gst.FACES.items()}


def _cube_hits(cube, o_m, d_m):
    """Slab test of every ray against one cube: (t_enter, t_exit, entry face name per ray, local entry points)."""
    M = cube.part.world_matrix()
    R, t = M[:3, :3], M[:3, 3]
    o = R.T @ (o_m - t)
    d = d_m @ R                                  # rows: R^T d
    lo = np.array(cube.origin, float)
    hi = lo + np.array(cube.size, float)
    with np.errstate(divide='ignore', invalid='ignore'):
        inv = 1.0 / np.where(np.abs(d) < 1e-12, 1e-12, d)
        a, b = (lo - o) * inv, (hi - o) * inv
    tmin, tmax = np.minimum(a, b), np.maximum(a, b)
    t0, t1 = tmin.max(1), tmax.min(1)
    axis = tmin.argmax(1)
    return t0, t1, axis, d, o


def _sample(cube, tex_arr, glow_arr, axis, d, o, t, sel):
    """Texel colour, alpha, glow and ship-space normal where the selected rays enter ``cube``."""
    names = {(0, -1): 'west', (0, 1): 'east', (1, -1): 'down', (1, 1): 'up', (2, -1): 'north', (2, 1): 'south'}
    p = o[None, :] + d[sel] * t[sel, None]
    ax = axis[sel]
    sign = np.where(d[sel, :][np.arange(sel.sum()), ax] > 0, -1, 1)
    rgb = np.zeros((sel.sum(), 3))
    alpha = np.zeros(sel.sum())
    glow = np.zeros((sel.sum(), 3))
    nrm = np.zeros((sel.sum(), 3))
    R = cube.part.world_matrix()[:3, :3]
    samples = {f: (fw, fh, A, U, V, pu, pv) for f, fw, fh, A, U, V, N, (pu, pv) in face_samples(cube)}
    for (a_, s_), name in names.items():
        k = (ax == a_) & (sign == s_)
        if not k.any() or name not in samples:
            continue
        fw, fh, A, U, V, pu, pv = samples[name]
        rel = p[k] - A
        i = np.clip(np.floor(rel @ U).astype(int), 0, fw - 1)
        j = np.clip(np.floor(rel @ V).astype(int), 0, fh - 1)
        tx = tex_arr[pv + j, pu + i]
        rgb[k], alpha[k] = tx[:, :3], tx[:, 3]
        glow[k] = glow_arr[pv + j, pu + i]
        nrm[k] = FLIP @ (R @ _FACE_N[name])
    return rgb, alpha, glow, nrm


def render_fp(v, tex, emiss, yaw, pitch, size=(288, 162), fov=70.0):
    """Perspective view from the seated pilot's eye (Minecraft's default 70 degree vertical FOV) through the glass, in
    open water: depth fog, a silt floor 1.5 blocks below the keel with a block grid, ice glow above."""
    W, H = size
    eye = np.array(v.cockpit['eye'], float)
    f = gst._dir(yaw, pitch)
    up = np.array([0.0, 1.0, 0.0])
    right = np.cross(up, f)
    if np.linalg.norm(right) < 1e-6:
        right = np.array([-1.0, 0.0, 0.0])
    right /= np.linalg.norm(right)
    cam_up = np.cross(f, right)
    th = math.tan(math.radians(fov) / 2)
    u = (np.arange(W) + 0.5) / W * 2 - 1
    w_ = 1 - (np.arange(H) + 0.5) / H * 2
    uu, vv = np.meshgrid(u * th * W / H, w_ * th)
    dirs = f[None, :] + uu.reshape(-1, 1) * right[None, :] + vv.reshape(-1, 1) * cam_up[None, :]
    dirs /= np.linalg.norm(dirs, axis=1, keepdims=True)
    n = len(dirs)
    o_m, d_m = FLIP @ eye, dirs @ FLIP
    tex_arr = np.asarray(tex).astype(np.float32)
    glow_arr = np.asarray(emiss['lights']).astype(np.float32)[..., :3] * 0.3
    best = np.full(n, np.inf)
    col = np.zeros((n, 3))
    glass = []
    for cube in v.cubes():
        t0, t1, axis, d, o = _cube_hits(cube, o_m, d_m)
        hit = (t0 <= t1) & (t0 > 1e-6)
        is_glass = cube.part.group() == 'glass'
        sel = hit & (t0 < best) if not is_glass else hit
        if not sel.any():
            continue
        rgb, a, glow, nrm = _sample(cube, tex_arr, glow_arr, axis, d, o, t0, sel)
        light = np.array([_shade(nn, False) for nn in nrm])
        c = np.clip(rgb * light[:, None] + glow, 0, 255)
        if is_glass:
            g = np.full(n, np.inf)
            g[sel] = t0[sel]
            cc = np.zeros((n, 3))
            cc[sel] = c
            aa = np.zeros(n)
            aa[sel] = a / 255
            glass.append((g, cc, aa))
        else:
            best[sel] = t0[sel]
            col[sel] = c
    # water: silt floor 24 texels under the keel, fog toward a deep teal, brighter overhead (light through the ice)
    sky = np.clip(dirs[:, 1], -1, 1)[:, None]
    water = np.array([18, 62, 78]) * (1 - sky) / 2 + np.array([70, 150, 165]) * (1 + sky) / 2
    floor_y = -24.0
    tf = np.where(dirs[:, 1] < -1e-6, (floor_y - eye[1]) / np.where(dirs[:, 1] < -1e-6, dirs[:, 1], -1), np.inf)
    fp = eye[None, :] + dirs * np.where(np.isfinite(tf), tf, 0)[:, None]
    gridline = (np.abs((fp[:, 0] + 8) % 16 - 8) < 0.5) | (np.abs(fp[:, 2] % 16 - 8) < 0.5)
    silt = np.where(gridline[:, None], [92, 96, 104], [128, 134, 140])
    bg = np.where(np.isfinite(tf)[:, None], silt, water)
    bt = np.where(np.isfinite(tf), tf, 1e4)
    fog = 1 - np.exp(-bt / 260)[:, None]
    bg = bg * (1 - fog) + water * fog
    img = np.where(np.isfinite(best)[:, None], col, bg)
    if glass:
        g = np.stack([x[0] for x in glass])
        cc = np.stack([x[1] for x in glass])
        aa = np.stack([x[2] for x in glass])
        order = np.argsort(-g, axis=0)                  # far panes first
        for k in range(len(glass)):
            idx = order[k]
            gk = g[idx, np.arange(n)]
            ak = np.where(gk < best, aa[idx, np.arange(n)], 0)[:, None]
            img = img * (1 - ak) + cc[idx, np.arange(n)] * ak
    img = np.clip(img, 0, 255).reshape(H, W, 3).astype(np.uint8)
    return Image.fromarray(img, 'RGB')


FP_VIEWS = (('pilot ahead', 0, 0), ('pilot left', 90, 0), ('pilot right', -90, 0), ('pilot down', 0, -55),
            ('pilot up', 0, 80), ('pilot ahead low', 25, -25))


def preview(v, tex, emiss, posed):
    k = v.preview_scale
    day = [label(render(v, tex, emiss, t, k), n) for n, t in (
        ('front', (0, 0, 1)), ('port side', (1, 0, 0)), ('top', (0, 1, 0)))]
    day2 = [label(render(v, tex, emiss, (1.0, 0.75, 1.2), k), 'three quarter'),
            label(render(v, tex, emiss, (-1.0, 0.55, -1.2), k), 'aft three quarter'),
            label(render(v, tex, emiss, (1.0, 0.55, 1.2), k, night=True), 'night', (150, 160, 170))]
    saved = pose_parts(v, posed[1])
    pose_img = [label(render(v, tex, emiss, posed[2], k), posed[0])]
    unpose(saved)
    # Minecraft scale: 3 px per texel, 1-block grid, a 2-block player beside it and the seated pilot inside
    zmax = max(c.origin[2] + c.size[2] for c in v.cubes())
    xmax = max(abs(c.origin[0]) + c.size[0] for c in v.cubes())
    pilot = seated_pilot(v)
    scale_imgs = [label(render(v, tex, emiss, (1, 0, 0), 3, extra=pilot + standing_player(0, zmax + 10), grid=True),
                        'scale side'),
                  label(render(v, tex, emiss, (0, 0, 1), 3, extra=pilot + standing_player(-xmax - 10, 0), grid=True),
                        'scale front'),
                  label(render(v, tex, emiss, (1.0, 0.45, 1.2), 3, extra=pilot + standing_player(xmax + 12, 8)),
                        'pilot')]
    rows = [day, day2, pose_img + scale_imgs, atlas_tiles(tex, emiss)]
    if v.key == 'submarine':                    # first-person views from the seat, two rows of three
        fp = [label(render_fp(v, tex, emiss, yaw, pitch), name, (220, 230, 235)) for name, yaw, pitch in FP_VIEWS]
        rows[3:3] = [fp[:3], fp[3:]]
    return sheet(rows, os.path.join(DOC_DIR, f'vehicle_preview_{v.key}.png'))


# ============================================================================================ main

POSES = {
    'rover': ('steer 20 roll 22', {'steer_fl': (0, 20, 0), 'steer_fr': (0, 20, 0), 'wheel_fl': (22.5, 0, 0),
                                   'wheel_fr': (22.5, 0, 0), 'wheel_rl': (22.5, 0, 0), 'wheel_rr': (22.5, 0, 0)},
              (0.5, 1.0, 1.0)),
    'exosuit': ('walk pose', {'leg_l': (-25, 0, 0), 'knee_l': (-20, 0, 0), 'foot_l': (45, 0, 0),
                              'leg_r': (20, 0, 0), 'foot_r': (-20, 0, 0), 'arm_l': (-30, 0, 0),
                              'arm_r': (15, 0, 0), 'claw_top': (-15, 0, 0), 'claw_bottom': (15, 0, 0)},
                (1.0, 0.25, 0.6)),
    'submarine': ('propellers turned', {'propeller_left': (0, 0, 30), 'propeller_right': (0, 0, -30)},
                  (-0.9, 0.45, -1.3)),
}


def main():
    os.makedirs(TEX_DIR, exist_ok=True)
    built = [(build_rover(), 'rover'), (build_exosuit(), 'exosuit'), (build_submarine(), 'submarine')]
    for v, _ in built:
        tex, emiss = generate(v)
        tex.save(os.path.join(TEX_DIR, f'{v.key}.png'))
        emiss['lights'].save(os.path.join(TEX_DIR, f'{v.key}_lights.png'))
        out = preview(v, tex, emiss, POSES[v.key])
        print(f'{v.key}: {len(v.cubes())} boxes, atlas {v.tex_w}x{v.tex_h}, preview {os.path.relpath(out, ROOT)}')
        print(f'  {check_cockpit(v)}')
        # the seated driver's whole body: enforced like the spacecraft since Stage 7 (0.5.1 only reported it)
        print(f'  {gst.check_occupants(v)}')
        for w in visible_warnings(v):
            print(f'  z-fight: {w}')
    for v, _ in built:
        print(f'  {v.key} frames (model space):')
        for row in part_table(v):
            print('  ' + row)
    for line in check_animation(built[0][0], built[1][0]):
        print('  ' + line)
    for line in check_submarine(built[2][0]):
        print('  ' + line)
    write_java(built)
    write_seats(built)
    for v, _ in built:
        sx, sy, sz = v.cockpit['seat']
        print(f'  seat {v.key}: UP {sy / 16!r} FORWARD {-sz / 16!r}')
    print(f'wrote {os.path.relpath(JAVA_OUT, ROOT)}, {os.path.relpath(SEATS_OUT, ROOT)}')


if __name__ == '__main__':
    main()
