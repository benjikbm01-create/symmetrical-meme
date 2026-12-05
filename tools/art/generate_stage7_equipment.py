#!/usr/bin/env python3
"""Stage 7D equipment art: inventory icons of the six equipment families and the Suit Seal Kit (16x16), and the
armour layer textures (64x32, vanilla humanoid armour UV) of every family.

SPOILER NOTE: the look of each family is part of what players discover. The contact sheet goes to
docs/screenshots/spoilers/equipment/contact_sheet_equipment.png (never the public art folder).

Design (each family has its own silhouettes, materials and details, not recolours):
  * titanium  - slim, light blue-grey brushed metal, white enamel and teal bindings; open-face helmet, sleek plates.
  * infernite - heavy basalt-black metal with glowing orange seams; jagged, double-pointed heads; crested helmet.
  * ferrite   - rust-red heavy iron with safety-yellow/black hazard bands; a pick-hammer and a square trench blade;
                hard hat with a lamp and a brim; bulky shoulders, steel-toe boots.
  * abyssal   - deep teal nodular shell with bioluminescent cyan dots; hooked pick, ribbed scoop; diving helmet with a
                porthole, scaled chest, fin boots.
  * cryo      - pale translucent crystal facets; a wide faceted blade; crystal crown and shoulder spikes.
  * verdant   - green vitalis bio-wood with leaf veins and gold buds; a leaf-bladed hoe, vine-wrapped garden boots.
Tools are rasterised along the handle diagonal (u along the handle, v across it, light from the top-left), then given
hand-placed details; armour icons and layers are hand-drawn pixel rows (pixelkit.grid). No noise, no recolours.

Run: python3 tools/art/generate_stage7_equipment.py
"""
import math
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(__file__))
from pixelkit import Canvas, hexc, grid, CLEAR  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
TEX = os.path.join(ROOT, 'src/main/resources/assets/starhaven/textures')
SHEET = os.path.join(ROOT, 'docs/screenshots/spoilers/equipment/contact_sheet_equipment.png')


def ramp(*hexes):
    return [hexc(h) for h in hexes]


# outline, dark, mid, light, highlight
TITAN = ramp('1b2430', '566a80', '8a9db2', 'b9c8d8', 'eef4fa')
TEAL = ramp('0b3532', '16766e', '2bb3a8', '68d5ca', 'baf2ea')
GRAPH = ramp('0e1014', '1d2127', '2d3239', '434a53', '67717c')
BASALT = ramp('0c0a0b', '1e1a1c', '302a2c', '4a4144', '6d6264')
EMBER = ramp('4a1204', 'b8380c', 'f07a1c', 'ffb547', 'fff0b0')
RUST = ramp('2a0f08', '6e2b17', '9c4426', 'c4683f', 'e59a6c')
SAFETY = ramp('3a2a08', '8a6414', 'c99a22', 'f2c53d', 'ffe9a0')
IRON = ramp('1a1c20', '3b4048', '5d646e', '858d98', 'b7bec7')
ABYSS = ramp('061a22', '0f3b48', '1b6170', '2f8d98', '6cc7c4')
CORAL = ramp('1f0a1c', '4d1a40', '7a2c5e', 'a8487e', 'd884ac')
GLOW = ramp('08303a', '139bb5', '3fe0f0', '9ff6ff', 'e8ffff')
ICE = ramp('16324d', '4f86b5', '8fc2e6', 'cfeaf8', 'ffffff')
FROST = ramp('0e2239', '2a5d8f', '4b95cc', '86c9ee', 'd8f4ff')
LEAF = ramp('0d2410', '1f5a24', '358a37', '5cb852', 'a8e88a')
BARK = ramp('1a1020', '2f2240', '46355e', '665084', '9277b0')     # glowwood handles (Aurora's blue-violet wood)
GOLD = ramp('3a2a06', '8a6512', 'c9a02a', 'ecd05a', 'fff3b0')
SKIN = hexc('c69c7a')


def pal(main, accent, handle, glow=None):
    """Character palette: 0-4 main ramp, a-d accent ramp 1-4, w/x handle dark/light, g/G glow, k/K dark/visor."""
    p = {'0': main[0], '1': main[1], '2': main[2], '3': main[3], '4': main[4],
         'a': accent[1], 'b': accent[2], 'c': accent[3], 'd': accent[4], 'A': accent[0],
         'w': handle[1], 'x': handle[3], 'W': handle[0], 'X': handle[4],
         'k': hexc('101418'), 'K': hexc('2a3a4c'), 'v': hexc('5d8fb8'), 'V': hexc('a9d4f2')}
    if glow:
        p.update({'g': glow[2], 'G': glow[4], 'h': glow[1]})
    return p


FAMILY_PAL = {
    'titanium': pal(TITAN, TEAL, GRAPH),
    'infernite': pal(BASALT, EMBER, GRAPH, EMBER),
    'ferrite': pal(RUST, SAFETY, IRON),
    'abyssal': pal(ABYSS, CORAL, CORAL, GLOW),
    'cryo': pal(ICE, FROST, TITAN, GLOW),
    'verdant': pal(LEAF, GOLD, BARK, GOLD),
}
OUTLINE = {'titanium': TITAN[0], 'infernite': hexc('060405'), 'ferrite': RUST[0], 'abyssal': ABYSS[0], 'cryo': ICE[0],
           'verdant': LEAF[0]}


# ============================================================================================ tool rasteriser

O = (1.5, 14.5)          # handle butt
SQ = math.sqrt(0.5)


def uv(x, y):
    px, py = x + 0.5 - O[0], y + 0.5 - O[1]
    return (px - py) * SQ, (px + py) * SQ


def tool(shape, p, fam):
    """shape(u, v) -> palette char or None, evaluated at every pixel centre; then outlined."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            u, v = uv(x, y)
            ch = shape(u, v, x, y)
            if ch:
                c.px(x, y, p[ch])
    return c


def handle(u, v, length, wrap=None, start=0.0):
    """A two-pixel diagonal handle: lit on the upper-left (v<0) row, dark on the lower-right row."""
    if start <= u <= length:
        if -0.45 < v < 0.3:
            if wrap and wrap(u):
                return 'b'
            return 'x'
        if 0.3 <= v < 1.0:
            if wrap and wrap(u):
                return 'a'
            return 'w'
    return None


def shade_band(t, top_lit=True):
    """t: 0 at the lit edge, 1 at the shadow edge."""
    if t < 0.18:
        return '4' if top_lit else '3'
    if t < 0.5:
        return '3'
    if t < 0.82:
        return '2'
    return '1'


def polar(x, y, cx, cy):
    dx, dy = x + 0.5 - cx, -(y + 0.5 - cy)
    return math.hypot(dx, dy), math.degrees(math.atan2(dy, dx))


# ---------------------------------------------------------------- pickaxes

def pick_titanium(p):
    def s(u, v, x, y):
        r, th = polar(x, y, 2.6, 13.4)
        if 6 <= th <= 84:
            mid = 1 - abs(th - 45) / 39           # 1 in the middle, 0 at the tips
            rin, rout = 10.0 - 0.9 * mid, 10.2 + 0.7 * mid
            if rin <= r <= rout + 0.35:
                t = (rout - r) / max(0.6, rout - rin)
                return '4' if t < 0.25 and th > 30 else ('3' if t < 0.6 else '2') if th > 20 else '2' if t < 0.6 else '1'
        if 8.2 <= u <= 9.9 and -1.1 <= v <= 1.2:   # teal binding where the handle meets the head
            return 'c' if v < 0 else 'b'
        return handle(u, v, 10.6, wrap=lambda q: 2.0 < q < 3.2)
    c = tool(s, p, 'titanium')
    return c


def pick_infernite(p):
    def s(u, v, x, y):
        r, th = polar(x, y, 2.6, 13.4)
        if 2 <= th <= 88:
            mid = 1 - abs(th - 45) / 43
            rin, rout = 8.6 - 1.2 * mid, 10.4 + 0.5 * mid
            jag = 0.6 if int(th) % 14 < 5 and mid < 0.8 else 0.0     # notched outer edge
            if rin <= r <= rout - jag + 0.3:
                core = abs(r - (rin + rout) / 2) < 0.55 and 0.15 < mid
                if core:
                    return 'd' if 0.55 < mid else 'c'
                t = (rout - r) / max(0.6, rout - rin)
                return '3' if t < 0.3 and th > 25 else '2' if t < 0.6 else '1'
        h = handle(u, v, 10.0)
        if h and 3.0 < u < 9.0 and -0.45 < v < 0.3 and int(u * 1.4) % 3 == 0:
            return 'b'                                                    # glowing vein in the handle
        return h
    return tool(s, p, 'infernite')


def pick_ferrite(p):
    """Excavator: a heavy pick-hammer, a square hammer face on the upper end and a short pick on the right."""
    def s(u, v, x, y):
        r, th = polar(x, y, 2.6, 13.4)
        # hammer block (upper-left end of the head)
        if 2 <= x <= 6 and 1 <= y <= 5:
            if y == 1 or x == 2:
                return '4' if (x + y) % 5 else '3'
            if y == 5 or x == 6:
                return '1'
            return 'c' if y == 3 else ('a' if y == 4 else '2')           # hazard band across the face
        if 10 <= th <= 72 and 8.1 <= r <= 10.9:
            t = (10.9 - r) / 2.8
            if 0.42 < t < 0.6 and 30 < th < 66:
                return 'c' if int(th) % 8 < 4 else 'A'                    # yellow/black stripe along the head
            return '3' if t < 0.3 else '2' if t < 0.75 else '1'
        if 0 <= th < 10 and 9.0 <= r <= 10.6:                             # pick tip, downward
            return '2' if r < 10 else '1'
        return handle(u, v, 10.4, wrap=lambda q: q < 3.4)
    return tool(s, p, 'ferrite')


def pick_abyssal(p):
    """A hooked pick: one long curved claw down the right, a rounded nodule knob on the upper end, cyan lights."""
    def s(u, v, x, y):
        r, th = polar(x, y, 2.6, 13.4)
        if 0 <= th <= 62:
            mid = 1 - abs(th - 40) / 40
            rin, rout = 9.2 - 0.6 * mid, 10.3 + 0.4 * mid
            if rin <= r <= rout + 0.3:
                if (x, y) in ((11, 3), (12, 5), (13, 8)):
                    return 'G'
                t = (rout - r) / max(0.6, rout - rin)
                return '3' if t < 0.3 else '2' if t < 0.65 else '1'
        # nodule knob on the upper end
        if (x - 6.5) ** 2 + (y - 2.5) ** 2 <= 3.3:
            if (x, y) == (6, 2):
                return 'g'
            return '4' if x + y < 8 else '3' if x + y < 10 else '2'
        if 62 < th <= 80 and 9.3 <= r <= 10.4:
            return '2'
        return handle(u, v, 10.4, wrap=lambda q: 5.0 < q < 5.9 or 7.4 < q < 8.3)
    return tool(s, p, 'abyssal')


# ---------------------------------------------------------------- shovels

def blade_shovel(u, v, u0, length, width_fn, ribs=False, point=False):
    if u0 <= u <= u0 + length:
        w = width_fn((u - u0) / length)
        if -w <= v <= w:
            t = (v + w) / (2 * w) if w > 0 else 0.5
            ch = shade_band(t)
            if ribs and int((u - u0) * 1.5) % 2 == 1 and 0.2 < t < 0.8:
                ch = '2' if ch in '34' else '1'
            return ch
    return None


def shovel_titanium(p):
    def s(u, v, x, y):
        b = blade_shovel(u, v, 11.4, 6.2, lambda q: 2.3 * math.sqrt(max(0.0, 1 - max(0.0, q - 0.35) ** 2 / 0.42)))
        if b:
            return b
        if 10.4 <= u < 11.4 and -1.2 <= v <= 1.2:
            return 'c' if v < 0 else 'b'
        return handle(u, v, 10.6, wrap=lambda q: 2.0 < q < 3.2)
    return tool(s, p, 'titanium')


def shovel_infernite(p):
    def s(u, v, x, y):
        b = blade_shovel(u, v, 10.6, 7.4, lambda q: 2.7 if q < 0.45 else 2.7 * ((1 - q) / 0.55) ** 0.8)
        if b:
            if abs(v) < 0.4 and 0.6 < u - 10.6 < 6.0:
                return 'd' if u - 10.6 < 3.5 else 'c'                       # glowing spine
            return b
        if 9.8 <= u < 10.6 and -1.4 <= v <= 1.4:
            return '1'
        h = handle(u, v, 10.0)
        if h and 3.0 < u < 9.0 and -0.45 < v < 0.3 and int(u * 1.4) % 3 == 0:
            return 'b'
        return h
    return tool(s, p, 'infernite')


def shovel_ferrite(p):
    """Trench shovel: a big square blade with a hazard band and a D-grip."""
    def s(u, v, x, y):
        if 10.0 <= u <= 17.6 and -2.3 <= v <= 2.3:
            t = (v + 2.3) / 4.6
            if 10.8 <= u <= 11.8:
                return 'c' if int(v + 3) % 2 == 0 else 'A'
            if u > 16.8:
                return '4' if t < 0.5 else '3'                             # bright cutting edge
            if abs(v) < 0.35 and u < 15.5:
                return '1'                                                  # stiffening rib
            return shade_band(t)
        if 0.0 <= u <= 1.6 and -1.6 <= v <= 1.6 and not (0.5 < u < 1.2 and -0.6 < v < 0.8):
            return 'x' if v < 0 else 'w'                                   # D-grip
        return handle(u, v, 10.2, start=1.6)
    return tool(s, p, 'ferrite')


def shovel_abyssal(p):
    """A long shell scoop: lengthwise ribs, a coral collar, one glowing nodule."""
    def s(u, v, x, y):
        if 10.0 <= u <= 17.6:
            q = (u - 10.0) / 7.6
            w = 1.3 + 1.0 * math.sin(math.pi * min(1.0, 0.3 + q * 0.75))
            if -w <= v <= w:
                if (x, y) == (12, 4):
                    return 'G'
                if abs(abs(v) - w * 0.45) < 0.32 and q < 0.9:
                    return '1'                                              # lengthwise ribs
                t = (v + w) / (2 * w)
                return shade_band(t)
        if 9.2 <= u < 10.0 and -1.5 <= v <= 1.5:
            return 'c' if v < 0 else 'b'
        return handle(u, v, 9.6, wrap=lambda q: 5.0 < q < 5.9 or 7.4 < q < 8.3)
    return tool(s, p, 'abyssal')


# ---------------------------------------------------------------- axes

def fan(u, v, reach, u_near, u_far, near_w, far_w):
    """An axe blade fanning out on the -v side: narrow at the handle, wide at the edge (v = -reach)."""
    if -reach <= v <= -0.3:
        q = -v / reach
        lo = u_near - near_w / 2 - (far_w - near_w) / 2 * q
        hi = u_near + near_w / 2 + (far_w - near_w) / 2 * q + (u_far - u_near) * q
        if lo <= u <= hi:
            return q, (u - lo) / max(0.5, hi - lo)
    return None


def axe_titanium(p):
    def s(u, v, x, y):
        f = fan(u, v, 4.6, 11.4, 11.8, 2.4, 5.8)
        if f:
            q, t = f
            if q > 0.82:
                return '4' if t < 0.7 else '3'                              # honed edge
            return '3' if t < 0.35 else '2' if t < 0.8 else '1'
        if 10.6 <= u <= 12.4 and 0.3 <= v <= 1.5:
            return '2' if v < 0.9 else '1'                                  # short poll behind the handle
        if 12.4 < u <= 13.2 and -0.4 <= v <= 1.0:
            return 'c'
        return handle(u, v, 12.6, wrap=lambda q: 2.0 < q < 3.2)
    return tool(s, p, 'titanium')


def axe_infernite(p):
    def s(u, v, x, y):
        f = fan(u, v, 5.0, 11.2, 11.0, 3.0, 7.0)
        if f:
            q, t = f
            if q > 0.8:
                return 'd' if 0.2 < t < 0.8 else 'c'                        # glowing cutting edge
            if abs(t - 0.5) < 0.12 and q > 0.25:
                return 'b'                                                  # a seam of heat through the blade
            return '3' if t < 0.3 else '2' if t < 0.7 else '1'
        if 9.8 <= u <= 12.6 and 0.3 <= v <= 3.0 - abs(u - 11.2) * 1.4:
            return '2' if u < 11.2 else '1'                                 # back spike
        h = handle(u, v, 13.0)
        if h and 3.0 < u < 9.0 and -0.45 < v < 0.3 and int(u * 1.4) % 3 == 0:
            return 'b'
        return h
    return tool(s, p, 'infernite')


# ---------------------------------------------------------------- swords

def sword_titanium(p):
    def s(u, v, x, y):
        if 5.0 <= u <= 17.6:
            w = 1.05 * min(1.0, (17.6 - u) / 2.2)
            if -w - 0.05 <= v <= w:
                if abs(v) < 0.3 and u < 15:
                    return 'c'                                              # teal fuller
                return '4' if v < -0.3 else '2'
        if 4.0 <= u < 5.0 and -3.0 <= v <= 3.0:
            return '3' if v < 0 else '1'
        if 0.6 <= u < 4.0 and -0.45 < v < 0.9:
            return 'x' if v < 0.3 else 'w'
        if 0.0 <= u < 0.9 and -1.0 <= v <= 1.0:
            return 'c'
        return None
    return tool(s, p, 'titanium')


def sword_cryo(p):
    """Rimeglass: a wide faceted crystal blade, a crystal-shard guard, titanium grip."""
    def s(u, v, x, y):
        if 4.8 <= u <= 17.8:
            w = 1.9 * min(1.0, (17.8 - u) / 3.0) * (0.85 + 0.15 * math.sin(u))
            if -w <= v <= w:
                if abs(v) < 0.35:
                    return '4'                                              # bright central ridge
                if v < 0:
                    return '3' if int(u) % 4 else '4'
                return '2' if int(u + 1) % 4 else '1'
        if 3.8 <= u < 4.8 and -3.2 <= v <= 3.2:
            return 'c' if abs(v) > 2.0 else 'b'
        if 4.0 <= u < 5.6 and (abs(v + 2.6) < 0.6 or abs(v - 2.6) < 0.6):
            return 'd'                                                      # shards rising from the guard
        if 0.6 <= u < 3.8 and -0.45 < v < 0.9:
            return 'x' if v < 0.3 else 'w'
        if 0.0 <= u < 0.9 and -1.0 <= v <= 1.0:
            return 'G'
        return None
    return tool(s, p, 'cryo')


# ---------------------------------------------------------------- hoes

def hoe_titanium(p):
    def s(u, v, x, y):
        if 11.2 <= u <= 13.0 and -4.4 <= v <= 0.8:
            return '4' if u < 11.8 else '3' if u < 12.5 else '2'           # the head bar
        if 9.0 <= u < 11.2 and -4.4 <= v <= -3.0:
            return '3' if v < -3.7 else '1'                                 # the blade turning down
        if 11.2 <= u <= 13.0 and 0.8 < v <= 1.6:
            return 'c'
        return handle(u, v, 11.6, wrap=lambda q: 2.0 < q < 3.2)
    return tool(s, p, 'titanium')


def hoe_verdant(p):
    """A leaf blade with a vein and gold buds on a vine-wrapped glowwood handle."""
    def s(u, v, x, y):
        # leaf: an almond along -v, tip at v=-5.4, attached at the handle top
        cu, cv = 11.9, -2.7
        du, dv = (u - cu) / 1.9, (v - cv) / 2.9
        if du * du + dv * dv <= 1.0 and v < 0.6:
            if abs(u - cu) < 0.35:
                return '1'                                                  # vein
            return '4' if u < cu - 0.9 else '3' if u < cu else '2'
        if 11.2 <= u <= 12.6 and 0.0 <= v <= 1.1:
            return 'c'                                                      # gold bud at the joint
        def vine(q):
            return int(q * 1.3) % 3 == 0 and 1.5 < q < 10
        h = handle(u, v, 11.4, wrap=None)
        if h and vine(u):
            return '3' if h == 'x' else '2'
        return h
    return tool(s, p, 'verdant')


# ============================================================================================ armour icons

ARMOR_ICONS = {
    'titanium': {
        'helmet': [
            '................',
            '................',
            '................',
            '.....334443.....',
            '....3444cc43....',
            '...3433bb3332...',
            '...333333332....',
            '...32.....321...',
            '...32.....321...',
            '...321...3221...',
            '....1.....11....',
            '................',
            '................',
            '................',
            '................',
            '................'],
        'chestplate': [
            '................',
            '................',
            '..334.....433...',
            '.34443...34443..',
            '.343333333332c..',
            '.33.3434c333.2..',
            '.c2.343bb332.2..',
            '..1.33333332.1..',
            '....33c33c32....',
            '....3333333.....',
            '....3333332.....',
            '....3322222.....',
            '................',
            '................',
            '................',
            '................'],
        'leggings': [
            '................',
            '................',
            '....3444443.....',
            '....bccccbb.....',
            '....334.332.....',
            '....33...32.....',
            '....43...32.....',
            '....cb...bc.....',
            '....33...32.....',
            '....33...32.....',
            '....32...21.....',
            '................',
            '................',
            '................',
            '................',
            '................'],
        'boots': [
            '................',
            '................',
            '................',
            '................',
            '................',
            '...34......34...',
            '...33......33...',
            '...cb......cb...',
            '...333....3332..',
            '..3333....33332.',
            '..2222....22221.',
            '................',
            '................',
            '................',
            '................',
            '................'],
    },
    'infernite': {
        'helmet': [
            '................',
            '.......2........',
            '......232.......',
            '.....22c22......',
            '....2223222.....',
            '...222cdc2221...',
            '...2kkkkkkk21...',
            '...2kgkkkgk21...',
            '...22kkkkk221...',
            '...12.c.c.211...',
            '...1.......1....',
            '................',
            '................',
            '................',
            '................',
            '................'],
        'chestplate': [
            '................',
            '...222.....222..',
            '..23331...23321.',
            '.2332c22222c2321',
            '.2212223c3222121',
            '.21.22cdc22.21..',
            '.21.222c222.21..',
            '..1.2c22222.1...',
            '....22c2c22.....',
            '....222c222.....',
            '....2222222.....',
            '....1111111.....',
            '................',
            '................',
            '................',
            '................'],
        'leggings': [
            '................',
            '................',
            '....2222222.....',
            '....2cdddc2.....',
            '....223.322.....',
            '....22...22.....',
            '....2c...c2.....',
            '....32...23.....',
            '....22...22.....',
            '....2c...c2.....',
            '....11...11.....',
            '................',
            '................',
            '................',
            '................',
            '................'],
        'boots': [
            '................',
            '................',
            '................',
            '................',
            '...222.....222..',
            '...2c2.....2c2..',
            '...222.....222..',
            '..22c2.....2c22.',
            '..23332...23332.',
            '.2222222.2222222',
            '.1cc1111.1111cc1',
            '................',
            '................',
            '................',
            '................',
            '................'],
    },
    'ferrite': {
        'helmet': [
            '................',
            '................',
            '................',
            '......3443......',
            '....33444443....',
            '...3cAcAcAcA2...',
            '...3333dd3332...',
            '...2333dd3321...',
            '.2333333333332..',
            '.1222222222221..',
            '................',
            '................',
            '................',
            '................',
            '................',
            '................'],
        'chestplate': [
            '................',
            '.3443.....3443..',
            '.444432..344442.',
            '.3333333333332..',
            '.33.cAcAcAcA.21.',
            '.32.3333333.321.',
            '.21.32xx332.21..',
            '....32xx322.....',
            '....3333332.....',
            '....cAcAcAc.....',
            '....3333322.....',
            '....2222211.....',
            '................',
            '................',
            '................',
            '................'],
        'leggings': [
            '................',
            '................',
            '....3333333.....',
            '....xxxwxxx.....',
            '....333.332.....',
            '....33...32.....',
            '....3433432.....',
            '....cA...cA.....',
            '....33...32.....',
            '....33...32.....',
            '....22...21.....',
            '................',
            '................',
            '................',
            '................',
            '................'],
        'boots': [
            '................',
            '................',
            '................',
            '................',
            '................',
            '...33......33...',
            '...33......33...',
            '...33......33...',
            '..3333.....3333.',
            '.xxx332...xxx332',
            '.cAcA21...cAcA21',
            '................',
            '................',
            '................',
            '................',
            '................'],
    },
    'abyssal': {
        'helmet': [
            '................',
            '................',
            '.....233332.....',
            '....23444332....',
            '...234333332....',
            '...23kKvVk321...',
            '...23kKKvk321...',
            '...23kkKKk321...',
            '...223kkk3221...',
            '....2233322g....',
            '.....aabbaa.....',
            '................',
            '................',
            '................',
            '................',
            '................'],
        'chestplate': [
            '................',
            '................',
            '..2332.....2332.',
            '.233332...233332',
            '.23232323232323.',
            '.2.3g323232g3.2.',
            '.g.232323232..g.',
            '...323232323....',
            '...2323g3232....',
            '...3232323232...',
            '....32323232....',
            '.....222222.....',
            '................',
            '................',
            '................',
            '................'],
        'leggings': [
            '................',
            '................',
            '....3333333.....',
            '....abbbbba.....',
            '....323.232.....',
            '....32...23.....',
            '....3g...g3.....',
            '....23...32.....',
            '....32...23.....',
            '....23...32.....',
            '....22...22.....',
            '................',
            '................',
            '................',
            '................',
            '................'],
        'boots': [
            '................',
            '................',
            '................',
            '................',
            '................',
            '...33......33...',
            '...3g......3g...',
            '...33......33...',
            '...333.....333..',
            '..3433b...3433b.',
            '.2222bcc.2222bcc',
            '.......d.......d',
            '................',
            '................',
            '................',
            '................'],
    },
    'cryo': {
        'helmet': [
            '................',
            '....4...4...4...',
            '....34.343.34...',
            '....3334333.3...',
            '...434444434....',
            '...3433333432...',
            '...33bccccb32...',
            '...32.....32....',
            '...32.....321...',
            '...3d.....d21...',
            '....1.....11....',
            '................',
            '................',
            '................',
            '................',
            '................'],
        'chestplate': [
            '................',
            '.4.........4....',
            '.34.......34....',
            '.3343...34332...',
            '.3444333444332..',
            '.33.34443433.2..',
            '.32.3434b3432.2.',
            '..2.3443b4332.1.',
            '....34b4b3332...',
            '....3443b432....',
            '....3434332.....',
            '....2222221.....',
            '................',
            '................',
            '................',
            '................'],
        'leggings': [
            '................',
            '................',
            '....3444443.....',
            '....bcbcbcb.....',
            '....344.432.....',
            '....34...32.....',
            '....4d...d4.....',
            '....34...43.....',
            '....43...32.....',
            '....34...32.....',
            '....22...21.....',
            '................',
            '................',
            '................',
            '................',
            '................'],
        'boots': [
            '................',
            '................',
            '................',
            '................',
            '...4.......4....',
            '...34......34...',
            '...43......43...',
            '...34......34...',
            '...3443....3443.',
            '..344432..344432',
            '..bcbcb1..bcbcb1',
            '................',
            '................',
            '................',
            '................',
            '................'],
    },
    'verdant': {
        'boots': [
            '................',
            '................',
            '................',
            '................',
            '..4.........4...',
            '..34c......34c..',
            '...33......33...',
            '...3x......3x...',
            '...x33.....x33..',
            '..3433x...3433x.',
            '..wwwww1..wwwww1',
            '................',
            '................',
            '................',
            '................',
            '................'],
    },
}


def armor_icon(fam, piece):
    c = Canvas()
    grid(c, ARMOR_ICONS[fam][piece], FAMILY_PAL[fam])
    return c


# ============================================================================================ the kit

def seal_kit():
    p = pal(TITAN, TEAL, GRAPH)
    p.update({'r': hexc('2b2f36'), 'R': hexc('4a515c'), 'y': SAFETY[3]})
    c = Canvas()
    grid(c, [
        '................',
        '................',
        '..3444444443....',
        '..3433333332....',
        '..33.rRRRr.2....',
        '..32rR...Rr2....',
        '..32R.cbc.R2....',
        '..32R.bab.R2....',
        '..32rR...Rr2....',
        '..32.rRRRr.2....',
        '..3322222222....',
        '..3yy2c2c2c1....',
        '..2111111111....',
        '................',
        '................',
        '................'], p)
    return c


# ============================================================================================ armour layers (64x32)

# Vanilla humanoid boxes: (u, v, w, h, d). Faces: top (u+d, v) w*d, bottom (u+d+w, v), right (u, v+d) d*h,
# front (u+d, v+d) w*h, left (u+d+w, v+d) d*h, back (u+2d+w, v+d) w*h.
HEAD = (0, 0, 8, 8, 8)
BODY = (16, 16, 8, 12, 4)
ARM = (40, 16, 4, 12, 4)
LEG = (0, 16, 4, 12, 4)


def faces(box):
    u, v, w, h, d = box
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
            'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}


def plate(c, rect, r, rows=None, skip_top=0, only_rows=None):
    """Fill a face with a bevelled plate (lit top/left, shadowed bottom/right). rows limits to a sub-range of rows."""
    x0, y0, w, h = rect
    for j in range(h):
        if only_rows and not (only_rows[0] <= j <= only_rows[1]):
            continue
        for i in range(w):
            col = r[2]
            if j == (only_rows[0] if only_rows else 0) or i == 0:
                col = r[3]
            if j == h - 1 or (only_rows and j == only_rows[1]) or i == w - 1:
                col = r[1]
            c.px(x0 + i, y0 + j, col)


def paint(c, rect, rows, p):
    x0, y0, w, h = rect
    for j, row in enumerate(rows):
        assert len(row) == w, (rect, row)
        for i, ch in enumerate(row):
            if ch == '.':
                continue
            if ch == '_':
                c.px(x0 + i, y0 + j, CLEAR)
            else:
                c.px(x0 + i, y0 + j, p[ch])
    assert len(rows) <= h


def box_plates(c, box, r, face_names=('top', 'bottom', 'right', 'front', 'left', 'back'), only_rows=None):
    f = faces(box)
    for name in face_names:
        rect = f[name]
        if name in ('top', 'bottom'):
            plate(c, rect, r)
        else:
            plate(c, rect, r, only_rows=only_rows)


class Layers:
    """One family's two armour layers, painted face by face."""

    def __init__(self, fam):
        self.fam = fam
        self.p = FAMILY_PAL[fam]
        self.l1 = Canvas(64, 32)
        self.l2 = Canvas(64, 32)


def layers_titanium():
    L = Layers('titanium')
    c, p = L.l1, L.p
    box_plates(c, HEAD, TITAN)
    f = faces(HEAD)
    paint(c, f['front'], [
        '34444443',
        '3bccccb2',
        '3k____k2',
        '3______2',
        '3______2',
        '3k____k2',
        '32____21',
        '21____11'], p)                                     # open face, teal brow band
    for side in ('right', 'left'):
        paint(c, f[side], ['34444443', '3333bb32', '33333332', '3cb33332', '3cb33332', '33333332', '32222221',
                           '22111111'], p)
    paint(c, f['back'], ['34444443', '33333332', '3333c332', '333cc332', '3333c332', '33333332', '32222221',
                         '22111111'], p)
    paint(c, f['top'], ['33444433', '3344c433', '334cc433', '334cc433', '334cc433', '334cc433', '3344c433',
                        '33333333'], p)
    # body + arms (chestplate)
    box_plates(c, BODY, TITAN)
    fb = faces(BODY)
    paint(c, fb['front'], [
        '34444443',
        '33c33c32',
        '3c3333c2',
        '33bccb32',
        '333bb332',
        '33333332',
        '33333332',
        '3cccccc2',
        '33333332',
        '32333322',
        '32222221',
        '21111111'], p)
    paint(c, fb['back'], [
        '34444443',
        '3kkkkkk2',
        '3kKvvKk2',
        '3kKKKKk2',
        '3kkkkkk2',
        '33333332',
        '33333332',
        '3cccccc2',
        '33333332',
        '33333332',
        '32222221',
        '21111111'], p)
    box_plates(c, ARM, TITAN)
    fa = faces(ARM)
    for name in ('right', 'front', 'left', 'back'):
        paint(c, fa[name], ['4444', '3443', '3333', 'cbbc', '3332', '3332', '3332', '3332', '3332', '2222', 'c__c',
                            '____'], p)
    paint(c, fa['top'], ['4444', '4443', '4433', '3332'], p)
    # boots on the leg box
    fl = faces(LEG)
    for name in ('right', 'front', 'left', 'back'):
        x0, y0, w, h = fl[name]
        paint(c, (x0, y0 + 7, w, 5), ['3443', 'cbbc', '3332', '3332', '2111'], p)
    paint(c, fl['bottom'], ['2222', '2112', '2112', '2222'], p)
    # leggings
    c2 = L.l2
    fb2 = faces(BODY)
    for name in ('front', 'back', 'right', 'left'):
        x0, y0, w, h = fb2[name]
        rows = ['3' * w, 'b' + 'c' * (w - 2) + 'b', '3' * (w - 1) + '2', '2' * (w - 1) + '1']
        paint(c2, (x0, y0 + 8, w, 4), rows, p)
    plate(c2, fb2['bottom'], TITAN)
    fl2 = faces(LEG)
    for name in ('right', 'front', 'left', 'back'):
        knee = ['3443', '3332', '3332', '3332', '3332', 'cbbc', '3443', '3332', '3332', '3332', '3221', '____']
        paint(c2, fl2[name], knee if name == 'front' else ['3443', '3332', '3332', '3332', '3332', '3332', '3332',
                                                           '3332', '3332', '3332', '3221', '____'], p)
    plate(c2, fl2['top'], TITAN)
    return L


def layers_infernite():
    """Heavy basalt plates edged in bright metal, with a few deliberate glowing seams (no scattered dots)."""
    L = Layers('infernite')
    c, p = L.l1, L.p
    box_plates(c, HEAD, BASALT)
    f = faces(HEAD)
    paint(c, f['front'], [
        '33333333',
        '322ab223',
        '2kkkkkk2',
        'kcckkcck',
        '2kkkkkk2',
        '222aa222',
        '22a22a21',
        '1a1111a1'], p)                                     # closed visor, two glowing eye slits, cheek seams
    for side in ('right', 'left'):
        paint(c, f[side], ['33333333', '32222221', '32111121', '3211a121', '32111121', '32222221', '22222221',
                           '11111111'], p)
    paint(c, f['back'], ['33333333', '32222221', '322aa221', '3222a221', '3222a221', '32222221', '22222221',
                         '11111111'], p)
    paint(c, f['top'], ['332cc233', '332dd233', '332cc233', '332dd233', '332cc233', '332dd233', '332cc233',
                        '22222222'], p)                     # glowing crest along the crown
    box_plates(c, BODY, BASALT)
    fb = faces(BODY)
    paint(c, fb['front'], [
        '33333333',
        '3a2222a2',
        '32a22a21',
        '322cc221',
        '322dd221',
        '3222c221',
        '11111111',
        '32222221',
        '3222a221',
        '11111111',
        '32222221',
        '21111111'], p)                                     # a V of heat to a glowing core, ribbed abdomen
    paint(c, fb['back'], [
        '33333333',
        '32222221',
        '3233a321',
        '3233a321',
        '3233a321',
        '32222221',
        '11111111',
        '32222221',
        '32222221',
        '11111111',
        '32222221',
        '21111111'], p)
    box_plates(c, ARM, BASALT)
    fa = faces(ARM)
    for name in ('right', 'front', 'left', 'back'):
        paint(c, fa[name], ['3333', '3aa2', '3222', '1111', '3222', '3222', '1111', '3222', '3222', '2ab1', '____',
                            '____'], p)                     # layered pauldron and vambrace
    paint(c, fa['top'], ['3333', '3cc2', '3cc2', '2221'], p)
    fl = faces(LEG)
    for name in ('right', 'front', 'left', 'back'):
        x0, y0, w, h = fl[name]
        paint(c, (x0, y0 + 6, w, 6), ['3333', '3222', '1111', '3222' if name != 'front' else '3ab2', '3222', '1aa1'], p)
    paint(c, fl['bottom'], ['1111', '1aa1', '1aa1', '1111'], p)
    c2 = L.l2
    fb2 = faces(BODY)
    for name in ('front', 'back', 'right', 'left'):
        x0, y0, w, h = fb2[name]
        paint(c2, (x0, y0 + 7, w, 5), ['3' * w, '2' * (w - 1) + '1', 'a' + 'c' * (w - 2) + 'a', '2' * (w - 1) + '1',
                                       '1' * w], p)
    plate(c2, fb2['bottom'], BASALT)
    fl2 = faces(LEG)
    for name in ('right', 'front', 'left', 'back'):
        front = name == 'front'
        paint(c2, fl2[name], ['3333', '3222', '3222', '1111', '3222', '3ab2' if front else '3222', '3cc2' if front else '3222',
                              '1111', '3222', '3222', '2221', '____'], p)
    plate(c2, fl2['top'], BASALT)
    return L


def layers_ferrite():
    L = Layers('ferrite')
    c, p = L.l1, L.p
    f = faces(HEAD)
    # hard hat: only the crown and a brim (the face stays open, no full helmet)
    paint(c, f['top'], ['34444443', '34433443', '3443c443', '344cc443', '344cc443', '3443c443', '34433443',
                        '33333332'], p)
    paint(c, f['front'], [
        '33dddd33',
        '3dxxxxd2',
        'cAcAcAcA',
        '22222221',
        '________',
        '________',
        '________',
        '________'], p)                                     # lamp on the front, hazard band
    for side in ('right', 'left', 'back'):
        paint(c, f[side], ['34444443', '33333332', 'cAcAcAcA', '22222221', '________', '________', '________',
                           '________'], p)
    box_plates(c, BODY, RUST)
    fb = faces(BODY)
    paint(c, fb['front'], [
        '34444443',
        '33333332',
        'cAcAcAcA',
        '33333332',
        '33xxxx32',
        '33xwwx32',
        '33xxxx32',
        '33333332',
        'AcAcAcAc',
        '33333332',
        '32222221',
        '21111111'], p)
    paint(c, fb['back'], [
        '34444443',
        '3xxxxxx2',
        '3xwwwwx2',
        '3xwwwwx2',
        '3xxxxxx2',
        '33333332',
        '33333332',
        '33333332',
        'AcAcAcAc',
        '33333332',
        '32222221',
        '21111111'], p)
    box_plates(c, ARM, RUST)
    fa = faces(ARM)
    for name in ('right', 'front', 'left', 'back'):
        paint(c, fa[name], ['4444', '4443', '3333', 'xxxx', 'cAcA', '3332', '3332', '3332', '3332', '3221', '____',
                            '____'], p)                     # bulky shoulder pads
    paint(c, fa['top'], ['4444', '4443', '4433', '3332'], p)
    fl = faces(LEG)
    for name in ('right', 'front', 'left', 'back'):
        x0, y0, w, h = fl[name]
        paint(c, (x0, y0 + 7, w, 5), ['3443', '3332', '3332', 'xxxx' if name == 'front' else '3332', 'cAcA'], p)
    paint(c, fl['bottom'], ['xxxx', 'xwwx', 'xwwx', 'xxxx'], p)
    c2 = L.l2
    fb2 = faces(BODY)
    for name in ('front', 'back', 'right', 'left'):
        x0, y0, w, h = fb2[name]
        paint(c2, (x0, y0 + 8, w, 4), ['x' * w, 'xw' * (w // 2), '3' * (w - 1) + '2', '2' * (w - 1) + '1'], p)
    plate(c2, fb2['bottom'], RUST)
    fl2 = faces(LEG)
    for name in ('right', 'front', 'left', 'back'):
        paint(c2, fl2[name], ['3443', '3332', '3332', '3332', 'xxxx' if name == 'front' else '3332',
                              'xwwx' if name == 'front' else '3332', 'xxxx' if name == 'front' else '3332', '3332',
                              'cAcA', '3332', '3221', '____'], p)
    plate(c2, fl2['top'], RUST)
    return L


def layers_abyssal():
    L = Layers('abyssal')
    c, p = L.l1, L.p
    box_plates(c, HEAD, ABYSS)
    f = faces(HEAD)
    paint(c, f['front'], [
        '23333332',
        '3kKKKKk2',
        '3KvVvKK2',
        '3KVvKKK2',
        '3KKKKKK2',
        '3kKKKKk2',
        '23333322',
        'abbbbbba'], p)                                     # big round porthole, coral collar
    for side in ('right', 'left'):
        paint(c, f[side], ['23333332', '33333332', '33kKKk32', '3gKvKKg2', '33kKKk32', '33333332', '23333221',
                           'abbbbbba'], p)
    paint(c, f['back'], ['23333332', '33333332', '33g33g32', '33333332', '33333332', '3g3333g2', '23333221',
                         'abbbbbba'], p)
    paint(c, f['top'], ['22333322', '23344332', '33444433', '33444433', '33444433', '33344333', '23333332',
                        '22333322'], p)
    box_plates(c, BODY, ABYSS)
    fb = faces(BODY)
    scale = ['33433343', '22322232', '43334333', '32223222']           # overlapping scales, lit upper rims
    paint(c, fb['front'], [
        'abbbbbba',
        scale[0], scale[1], scale[2], '3222g222', scale[0], scale[1], scale[2], scale[3], scale[0], scale[1],
        '11111111'], p)
    paint(c, fb['back'], ['abbbbbba', scale[0], 'kKKkkKKk', 'kKvkkKvk', 'kKKkkKKk', 'kKKkkKKk', 'kkkkkkkk', scale[2],
                          scale[3], scale[0], scale[1], '11111111'], p)   # two air cylinders on the back
    box_plates(c, ARM, ABYSS)
    fa = faces(ARM)
    for name in ('right', 'front', 'left', 'back'):
        paint(c, fa[name], ['3443', '3343', '2232', '4333', '3222', 'abba', '3343', '2232', '4g33', '3222', 'abba',
                            '____'], p)
    fl = faces(LEG)
    for name in ('right', 'front', 'left', 'back'):
        x0, y0, w, h = fl[name]
        paint(c, (x0, y0 + 7, w, 5), ['abba', '3343', '2g32', '3333', 'bccb' if name == 'front' else '2221'], p)
    paint(c, fl['bottom'], ['bccb', 'cddc', 'cddc', 'bccb'], p)
    c2 = L.l2
    fb2 = faces(BODY)
    for name in ('front', 'back', 'right', 'left'):
        x0, y0, w, h = fb2[name]
        paint(c2, (x0, y0 + 8, w, 4), ['a' + 'b' * (w - 2) + 'a', ('3343' * w)[:w], ('2232' * w)[:w], '1' * w], p)
    plate(c2, fb2['bottom'], ABYSS)
    fl2 = faces(LEG)
    for name in ('right', 'front', 'left', 'back'):
        paint(c2, fl2[name], ['3343', '2232', '4333', '3222', '3g43', 'abba', '3343', '2232', '4333', '3222', '2221',
                              '____'], p)
    plate(c2, fl2['top'], ABYSS)
    return L


def facets(w, h, band=6, seed=0):
    """Crystal plate rows: bands of two big facets split by a bright diagonal ridge (lit upper-left, shaded lower-right)."""
    rows = []
    for j in range(h):
        jj = (j + seed) % band
        row = ''
        for i in range(w):
            edge = (i + seed) % w - jj * w / band
            if j == h - 1:
                ch = '1'
            elif jj == band - 1:
                ch = '2'
            elif abs(edge) < 0.75:
                ch = '4'
            elif edge > 0:
                ch = '3'
            else:
                ch = '2' if jj > 1 else '3'
            row += ch
        rows.append(row)
    return rows


def layers_cryo():
    L = Layers('cryo')
    c, p = L.l1, L.p
    box_plates(c, HEAD, ICE)
    f = faces(HEAD)
    paint(c, f['front'], [
        '4d4dd4d4',
        '34433443',
        '3bccccb2',
        '3k____k2',
        '3______2',
        '3______2',
        '34____32',
        '2d____d1'], p)                                     # crystal crown points and an open face
    crown = ['4d4dd4d4']
    for side in ('right', 'left', 'back'):
        paint(c, f[side], crown + facets(8, 7, band=7, seed=1 if side == 'back' else 0), p)
    paint(c, f['top'], ['44d44d44', '43333334', 'd3d44d3d', '434dd434', '434dd434', 'd3d44d3d', '43333334',
                        '44d44d44'], p)
    box_plates(c, BODY, ICE)
    fb = faces(BODY)
    paint(c, fb['front'], [
        '4dd44dd4',
        '34433442',
        '3433b342',
        '343bcb32',
        '33bcdcb2',
        '343bcb32',
        '3433b322',
        '33333322',
        '34444442',
        '33333222',
        '32222221',
        '21111111'], p)                                     # a crystal heart set in a faceted cuirass
    paint(c, fb['back'], ['4dd44dd4'] + facets(8, 11, band=6, seed=2), p)
    box_plates(c, ARM, ICE)
    fa = faces(ARM)
    for name in ('right', 'front', 'left', 'back'):
        paint(c, fa[name], ['d44d', '4dd4', '3443', '3342', '3322', '2222', '3443', '3342', '3322', 'bccb', '____',
                            '____'], p)
    paint(c, fa['top'], ['4dd4', 'd44d', 'd44d', '4dd4'], p)   # shoulder spikes catch the light
    fl = faces(LEG)
    for name in ('right', 'front', 'left', 'back'):
        x0, y0, w, h = fl[name]
        paint(c, (x0, y0 + 7, w, 5), ['4dd4', '3443', '3342', '3322', 'bccb'], p)
    paint(c, fl['bottom'], ['bccb', 'cbbc', 'cbbc', 'bccb'], p)
    c2 = L.l2
    fb2 = faces(BODY)
    for name in ('front', 'back', 'right', 'left'):
        x0, y0, w, h = fb2[name]
        paint(c2, (x0, y0 + 8, w, 4), [('4d' * w)[:w], ('bc' * w)[:w], '3' * (w - 1) + '2', '2' * w], p)
    plate(c2, fb2['bottom'], ICE)
    fl2 = faces(LEG)
    for name in ('right', 'front', 'left', 'back'):
        paint(c2, fl2[name], ['3443', '3342', '3322', '2222', '4dd4' if name == 'front' else '3443', '3342', '3322',
                              '2222', '3443', '3342', '2221', '____'], p)
    plate(c2, fl2['top'], ICE)
    return L


def layers_verdant():
    L = Layers('verdant')
    c, p = L.l1, L.p
    fl = faces(LEG)
    for name in ('right', 'front', 'left', 'back'):
        x0, y0, w, h = fl[name]
        paint(c, (x0, y0 + 6, w, 6), ['4_c4' if name == 'front' else '4__4', '343x', '3x33', 'x343', '3343', 'wwww'], p)
    paint(c, fl['bottom'], ['wwww', 'wWWw', 'wWWw', 'wwww'], p)
    return L


LAYERS = {'titanium': layers_titanium, 'infernite': layers_infernite, 'ferrite': layers_ferrite,
          'abyssal': layers_abyssal, 'cryo': layers_cryo, 'verdant': layers_verdant}


# ============================================================================================ build

TOOLS = {
    'titanium_sword': sword_titanium, 'titanium_pickaxe': pick_titanium, 'titanium_axe': axe_titanium,
    'titanium_shovel': shovel_titanium, 'titanium_hoe': hoe_titanium,
    'infernite_pickaxe': pick_infernite, 'infernite_axe': axe_infernite, 'infernite_shovel': shovel_infernite,
    'ferrite_pickaxe': pick_ferrite, 'ferrite_shovel': shovel_ferrite,
    'abyssal_pickaxe': pick_abyssal, 'abyssal_shovel': shovel_abyssal,
    'cryo_sword': sword_cryo,
    'verdant_hoe': hoe_verdant,
}


def build_icons():
    out = {}
    for iid, fn in TOOLS.items():
        fam = iid.split('_')[0]
        c = fn(FAMILY_PAL[fam])
        c.outline(OUTLINE[fam], hexc('050608'))
        out[iid] = c
    for fam, pieces in ARMOR_ICONS.items():
        for piece in pieces:
            c = armor_icon(fam, piece)
            c.outline(OUTLINE[fam], hexc('050608'))
            out[f'{fam}_{piece}'] = c
    k = seal_kit()
    k.outline(TITAN[0], hexc('050608'))
    out['suit_seal_kit'] = k
    return out


def mannequin(l1, l2, view='front', pieces=('helmet', 'chestplate', 'leggings', 'boots')):
    """A flat front/back view of a player wearing the layers (for the contact sheet only)."""
    img = Image.new('RGBA', (16, 32), (0, 0, 0, 0))
    base = Image.new('RGBA', (16, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(base)
    d.rectangle([4, 0, 11, 7], fill=SKIN)
    d.rectangle([4, 8, 11, 19], fill=(70, 90, 120, 255))
    d.rectangle([0, 8, 3, 19], fill=SKIN)
    d.rectangle([12, 8, 15, 19], fill=SKIN)
    d.rectangle([4, 20, 11, 31], fill=(60, 60, 80, 255))
    img.alpha_composite(base)
    a, b = l1.image(), l2.image()

    def face(src, box, name, dest, mirror=False):
        x, y, w, h = faces(box)[name]
        part = src.crop((x, y, x + w, y + h))
        if mirror:
            part = part.transpose(Image.FLIP_LEFT_RIGHT)
        img.alpha_composite(part, dest)

    f = 'front' if view == 'front' else 'back'
    if 'helmet' in pieces:
        face(a, HEAD, f, (4, 0))
    if 'chestplate' in pieces:
        face(a, BODY, f, (4, 8))
        face(a, ARM, f, (0, 8))
        face(a, ARM, f, (12, 8), mirror=True)
    if 'leggings' in pieces:
        face(b, BODY, f, (4, 8))
        face(b, LEG, f, (4, 20))
        face(b, LEG, f, (8, 20), mirror=True)
    if 'boots' in pieces:
        face(a, LEG, f, (4, 20))
        face(a, LEG, f, (8, 20), mirror=True)
    return img


def contact(icons, layers):
    S = 6
    cols = 9
    names = list(icons)
    rows = (len(names) + cols - 1) // cols
    W = cols * (16 * S + 12) + 24
    H = rows * (16 * S + 26) + 40 + 2 * (32 * S + 30) + 260
    sheet = Image.new('RGBA', (W, H), (34, 38, 46, 255))
    d = ImageDraw.Draw(sheet)
    d.text((12, 8), 'SPOILERS - Stage 7D equipment: icons (6x), armour on a flat mannequin (front/back, 6x), layers (2x)',
           fill=(230, 230, 230, 255))
    for i, n in enumerate(names):
        x = 12 + (i % cols) * (16 * S + 12)
        y = 30 + (i // cols) * (16 * S + 26)
        d.rectangle([x - 2, y - 2, x + 16 * S + 1, y + 16 * S + 1], fill=(139, 139, 139, 255))
        sheet.alpha_composite(icons[n].image().resize((16 * S, 16 * S), Image.NEAREST), (x, y))
        d.text((x, y + 16 * S + 3), n[:17], fill=(220, 220, 220, 255))
    y0 = 30 + rows * (16 * S + 26) + 10
    x = 12
    for fam, L in layers.items():
        for view in ('front', 'back'):
            if x + 16 * S > W:
                x = 12
                y0 += 32 * S + 24
            pieces = ('boots',) if fam == 'verdant' else ('helmet', 'chestplate', 'leggings', 'boots')
            m = mannequin(L.l1, L.l2, view, pieces)
            sheet.alpha_composite(m.resize((16 * S, 32 * S), Image.NEAREST), (x, y0))
            d.text((x, y0 + 32 * S + 2), f'{fam} {view}', fill=(220, 220, 220, 255))
            x += 16 * S + 14
    y1 = y0 + 32 * S + 24
    x = 12
    for fam, L in layers.items():
        for img in (L.l1.image(), L.l2.image()):
            if x + 128 > W:
                x = 12
                y1 += 70
            sheet.alpha_composite(img.resize((128, 64), Image.NEAREST), (x, y1))
            x += 136
    return sheet


def main():
    icons = build_icons()
    os.makedirs(os.path.join(TEX, 'item'), exist_ok=True)
    for n, c in icons.items():
        c.save(os.path.join(TEX, 'item', n + '.png'))
    layers = {}
    os.makedirs(os.path.join(TEX, 'models/armor'), exist_ok=True)
    for fam, fn in LAYERS.items():
        L = fn()
        layers[fam] = L
        L.l1.save(os.path.join(TEX, 'models/armor', f'{fam}_layer_1.png'))
        if fam != 'verdant':
            L.l2.save(os.path.join(TEX, 'models/armor', f'{fam}_layer_2.png'))
    os.makedirs(os.path.dirname(SHEET), exist_ok=True)
    contact(icons, layers).save(SHEET)
    print(f'Stage 7D equipment art: {len(icons)} icons, {len(layers)} armour materials, sheet {SHEET}')


if __name__ == '__main__':
    main()
