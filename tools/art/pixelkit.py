"""Tiny pixel-art toolkit for Starhaven textures.

Conventions (see the art section of docs/MASTER_DESIGN.md and docs/art/contact_sheet.png):
  * 16x16 canvases, light from the top-left.
  * Every material has a 5-step ramp: outline, dark, mid, light, highlight.
  * Items get a 1px dark outline generated from their silhouette, darker on the
    bottom/right edge for depth.
  * No palette swaps and no random noise: each sprite has its own silhouette and
    every detail is placed by hand (``grid``/``stamp``) or by a deliberate rule.
  * Starhaven material language (bottom of this file): white habitat enamel,
    graphite mechanics, teal and orange accents, muted navy, cyan displays.
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
from PIL import Image


def hexc(h, a=255):
    h = h.lstrip('#')
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


# Material ramps: [outline, dark, mid, light, highlight]
STEEL = [hexc('1d232a'), hexc('3b4650'), hexc('5f6e7b'), hexc('8d9caa'), hexc('c9d4dc')]
STEEL_DARK = [hexc('15191e'), hexc('262e36'), hexc('394550'), hexc('55636f'), hexc('7d8b97')]
HAZARD = [hexc('3d1a08'), hexc('8a3c12'), hexc('c9621d'), hexc('ec8d38'), hexc('ffc27a')]
CRYO = [hexc('0e2239'), hexc('1c4672'), hexc('2f7cba'), hexc('62b9e8'), hexc('c4f0ff')]
OSTRUM = [hexc('24141f'), hexc('4b2c46'), hexc('7b4d6c'), hexc('a9789a'), hexc('dcb1cd')]
DESH = [hexc('2e1609'), hexc('6b3518'), hexc('a35626'), hexc('d4833f'), hexc('f6b878')]
CALORITE = [hexc('2a0b0b'), hexc('6a1a1a'), hexc('a52c25'), hexc('d9533e'), hexc('ff9a7a')]
COPPER = [hexc('2b150a'), hexc('6e3a1c'), hexc('a8602e'), hexc('d98f52'), hexc('f7c290')]
YELLOW = hexc('f2c53d')
BLACK = hexc('1a1a1a')
GLOW_CYAN = hexc('4fd1e8')
GLOW_CYAN_DIM = hexc('257e8f')
GLOW_GREEN = hexc('6bd66b')
GLOW_RED = hexc('ff4a3d')
GLOW_RED_HL = hexc('ffb3a8')
HEAT = [hexc('ffe08a'), hexc('ffb347'), hexc('e8682c'), hexc('a3331f')]
WHITE = hexc('eef4f7')
CLEAR = (0, 0, 0, 0)


class Canvas:
    def __init__(self, w=16, h=16, fill=CLEAR):
        self.w, self.h = w, h
        self.p = [[fill for _ in range(w)] for _ in range(h)]

    def px(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h and c is not None:
            self.p[y][x] = c

    def get(self, x, y):
        if 0 <= x < self.w and 0 <= y < self.h:
            return self.p[y][x]
        return CLEAR

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.px(x, y, c)

    def hline(self, x0, x1, y, c):
        self.rect(x0, y, x1, y, c)

    def vline(self, x, y0, y1, c):
        self.rect(x, y0, x, y1, c)

    def opaque(self, x, y):
        return self.get(x, y)[3] > 0

    # -- shading primitives -------------------------------------------------

    def cyl_row(self, x0, x1, y, ramp, highlight_at=0.28):
        """One row of a vertical cylinder lit from the left: highlight near the left third, dark on the right."""
        w = x1 - x0 + 1
        for i in range(w):
            t = i / max(1, w - 1)
            if w >= 3 and abs(t - highlight_at) < 0.5 / w + 0.04:
                c = ramp[4]
            elif t < highlight_at + 0.2:
                c = ramp[3]
            elif t < 0.72:
                c = ramp[2]
            else:
                c = ramp[1]
            self.px(x0 + i, y, c)

    def cyl_v(self, x0, x1, y0, y1, ramp, highlight_at=0.28):
        for y in range(y0, y1 + 1):
            self.cyl_row(x0, x1, y, ramp, highlight_at)

    def cyl_h(self, x0, x1, y0, y1, ramp, highlight_at=0.3):
        """Horizontal cylinder lit from above."""
        h = y1 - y0 + 1
        for j in range(h):
            t = j / max(1, h - 1)
            if h >= 3 and abs(t - highlight_at) < 0.5 / h + 0.04:
                c = ramp[4]
            elif t < highlight_at + 0.2:
                c = ramp[3]
            elif t < 0.72:
                c = ramp[2]
            else:
                c = ramp[1]
            self.hline(x0, x1, y0 + j, c)

    def outline(self, color=None, shadow=None):
        """Draw a 1px outline around the silhouette; bottom/right outline uses the shadow colour."""
        color = color or STEEL[0]
        shadow = shadow or hexc('0b0d10')
        marks = []
        for y in range(self.h):
            for x in range(self.w):
                if self.opaque(x, y):
                    continue
                n = [(x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)]
                if any(self.opaque(a, b) for a, b in n):
                    dark = self.opaque(x - 1, y) or self.opaque(x, y - 1)
                    marks.append((x, y, shadow if dark else color))
        for x, y, c in marks:
            self.px(x, y, c)

    def save(self, path, scale=1):
        img = Image.new('RGBA', (self.w, self.h))
        for y in range(self.h):
            for x in range(self.w):
                img.putpixel((x, y), self.p[y][x])
        if scale != 1:
            img = img.resize((self.w * scale, self.h * scale), Image.NEAREST)
        img.save(path)
        return img

    def image(self):
        img = Image.new('RGBA', (self.w, self.h))
        for y in range(self.h):
            for x in range(self.w):
                img.putpixel((x, y), self.p[y][x])
        return img


def blend(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(4))


# ----------------------------------------------------------------------------- Stage 2 additions
# New material ramps (outline, dark, mid, light, highlight). Each has one job in the material language:
ICE = [hexc('16324d'), hexc('4f7fa6'), hexc('8fb8d6'), hexc('cfe6f4'), hexc('ffffff')]          # frosted cryogenic metal
ENAMEL = [hexc('262d35'), hexc('69757f'), hexc('a7b2ba'), hexc('d6dde2'), hexc('f4f8fa')]       # white life-support enamel
CARGO = [hexc('1b2116'), hexc('3c4a2c'), hexc('5c6e3f'), hexc('83975a'), hexc('b5c48a')]        # olive cargo paint
SAFETY = [hexc('3a2a08'), hexc('8a6414'), hexc('c99a22'), hexc('f2c53d'), hexc('ffe9a0')]       # safety-yellow tool paint
PV = [hexc('0a1328'), hexc('14295a'), hexc('1f4290'), hexc('2f6cc4'), hexc('8fe6f5')]           # photovoltaic cells
NAVY = [hexc('0d1420'), hexc('1c2a40'), hexc('2b3f5e'), hexc('3f5a80'), hexc('6f8fb5')]         # book cloth / dark paint
PAPER = hexc('e9dcc2')
PAPER_DARK = hexc('b9a98a')
AMBER = hexc('f2b33d')
SCREEN_BG = hexc('07131d')
GLOW_GREEN_DIM = hexc('2f6b37')
GLOW_CYAN_HL = hexc('b8f4ff')
CHAR = hexc('241a18')


def bevel(c, x0, y0, x1, y1, ramp, fill=2, raised=True):
    """Filled panel with a 1px bevel: light top/left and dark bottom/right when raised (inverted when recessed)."""
    c.rect(x0, y0, x1, y1, ramp[fill])
    hi, lo = (ramp[min(4, fill + 1)], ramp[max(0, fill - 1)]) if raised else (ramp[max(0, fill - 1)], ramp[min(4, fill + 1)])
    c.hline(x0, x1, y0, hi)
    c.vline(x0, y0, y1, hi)
    c.hline(x0, x1, y1, lo)
    c.vline(x1, y0 + 1, y1, lo)


def rivet(c, x, y, ramp):
    """Two-pixel rivet: lit head with a shadow below-right."""
    c.px(x, y, ramp[4])
    c.px(x + 1, y + 1, ramp[1])


def disc(c, cx, cy, r, col):
    """Filled circle of radius r around a (possibly half-pixel) centre."""
    for y in range(int(cy - r) - 1, int(cy + r) + 2):
        for x in range(int(cx - r) - 1, int(cx + r) + 2):
            if (x - cx) ** 2 + (y - cy) ** 2 <= r * r:
                c.px(x, y, col)


def stamp(c, x0, y0, rows, palette):
    """Hand-placed pixel pattern: rows of characters looked up in palette ('.' = leave unchanged)."""
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch != '.' and ch != ' ':
                c.px(x0 + i, y0 + j, palette[ch])



# ----------------------------------------------------------------------------- Stage 3 additions
# Planetary-industry ramps (outline, dark, mid, light, highlight). Each has one job in the material language:
CHEM = [hexc('0e231f'), hexc('1d4a41'), hexc('2c6d5f'), hexc('4a9884'), hexc('97d4bf')]        # glass-lined reactor paint
REAGENT = [hexc('2a0c33'), hexc('5c1f6e'), hexc('a2369e'), hexc('e05ad0'), hexc('ffb8f2')]     # reacting liquor (magenta)
GRAPHITE = [hexc('0b0c0f'), hexc('202329'), hexc('363a42'), hexc('545a65'), hexc('a3acba')]    # lustrous layered carbon
KAPTON = [hexc('3b1e05'), hexc('8a4d0c'), hexc('c47e1c'), hexc('e8ab45'), hexc('fde2a4')]      # amber polyimide film
PCB = [hexc('07190e'), hexc('11381f'), hexc('1d5a31'), hexc('2f7f45'), hexc('6fb27a')]         # solder-mask green
GOLD = [hexc('3a2a06'), hexc('8a6512'), hexc('c9a02a'), hexc('ecd05a'), hexc('fff3b0')]        # gold traces / contacts
VIOLET = [hexc('1d0b33'), hexc('42207a'), hexc('6c3fc0'), hexc('9d7cf0'), hexc('e6dcff')]      # zero-g crystal
WATER = [hexc('0a2236'), hexc('184d78'), hexc('2a76ad'), hexc('4fa3d6'), hexc('a9e2fa')]       # process water in sight glasses


def frame(c, ramp, inset=0):
    """1px bevelled border on a full face: lit top/left, shadowed bottom/right (the machine family's panel edge)."""
    a, b = inset, 15 - inset
    c.hline(a, b, a, ramp[3]); c.vline(a, a, b, ramp[3])
    c.hline(a, b, b, ramp[1]); c.vline(b, a + 1, b, ramp[1])


def ring(c, cx, cy, r0, r1, lit, mid, dark):
    """Annulus r0 < d <= r1 lit from the top-left: lit pixels on the upper-left arc, dark on the lower-right."""
    import math
    for y in range(int(cy - r1) - 1, int(cy + r1) + 2):
        for x in range(int(cx - r1) - 1, int(cx + r1) + 2):
            d = math.hypot(x - cx, y - cy)
            if r0 < d <= r1:
                s = -(x - cx) - (y - cy)
                c.px(x, y, lit if s > 1.2 else (dark if s < -1.2 else mid))


# ----------------------------------------------------------------------------- Starhaven
# Material language (outline, dark, mid, light, highlight). One job per ramp:
SH_WHITE = [hexc('3c454e'), hexc('9ba6af'), hexc('c8d0d6'), hexc('e3e8eb'), hexc('f8fafb')]     # habitat enamel panels
SH_GREY = [hexc('262b31'), hexc('444c54'), hexc('5b646d'), hexc('707a83'), hexc('8d969e')]      # deck plating
SH_GRAPH = [hexc('0e1014'), hexc('1d2127'), hexc('2d3239'), hexc('434a53'), hexc('67717c')]     # mechanical parts
SH_TEAL = [hexc('0b3532'), hexc('16766e'), hexc('2bb3a8'), hexc('68d5ca'), hexc('baf2ea')]      # accent 1 (habitat)
SH_ORANGE = [hexc('4a2005'), hexc('a24e0e'), hexc('f08a24'), hexc('f9b35f'), hexc('ffdcab')]    # accent 2 (hazard/fuel)
SH_NAVY = [hexc('0b1220'), hexc('172238'), hexc('243656'), hexc('37507a'), hexc('6380a8')]      # muted navy trim / visor
SH_CYAN = [hexc('08222b'), hexc('125263'), hexc('25a6c4'), hexc('5fdff4'), hexc('cafcff')]      # illuminated displays
SH_O2 = [hexc('0c274a'), hexc('1d5294'), hexc('3384da'), hexc('74b8f4'), hexc('cde8ff')]        # oxygen colour code
SH_GREEN = [hexc('0e2a13'), hexc('1d6a2b'), hexc('3bb551'), hexc('82e08b'), hexc('d0f8d2')]     # charge / OK lamps
SH_RED = [hexc('3a0a0a'), hexc('8a1b1b'), hexc('d8392f'), hexc('ff7867'), hexc('ffcbc2')]       # warning lamps
SH_WARM = [hexc('8a6a3a'), hexc('d8b06a'), hexc('f6d48c'), hexc('fff0c6'), hexc('fffbee')]      # warm-white light
SH_TITAN = [hexc('1d2632'), hexc('56677c'), hexc('8597ac'), hexc('b3c2d2'), hexc('e6eef6')]     # titanium
# Moon
SH_REGO = [hexc('5a5c60'), hexc('7c7e82'), hexc('9a9ca0'), hexc('b0b2b5'), hexc('c7c8cb')]      # highland regolith
SH_BASALT = [hexc('22272f'), hexc('323843'), hexc('414956'), hexc('535c6a'), hexc('6a7482')]    # mare basalt
SH_ROCK = [hexc('2f3135'), hexc('46484d'), hexc('5d5f64'), hexc('76787d'), hexc('909297')]        # lunar bedrock
SH_ILM = [hexc('07080a'), hexc('15171c'), hexc('262931'), hexc('586274'), hexc('b7c5d8')]       # ilmenite (metallic black)
SH_ICE = [hexc('2c5677'), hexc('5d92bd'), hexc('98c6e6'), hexc('cde7f6'), hexc('f4fbff')]       # water ice


def grid(c, rows, pal, x0=0, y0=0):
    """Hand-drawn pixel rows (one character per pixel, '.' = leave). Raises on unknown characters."""
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch in '. ':
                continue
            c.px(x0 + i, y0 + j, pal[ch])


def shade(col, k):
    """Multiply a colour's RGB by k (alpha kept)."""
    return tuple(max(0, min(255, int(v * k))) for v in col[:3]) + (col[3],)
