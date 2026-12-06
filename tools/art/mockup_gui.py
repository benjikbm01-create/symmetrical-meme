"""GUI redesign mockup (preview only, not game code): draws two Starhaven screens at Minecraft GUI pixel scale.

Usage: python3 gui_mockup.py <ascii.png> <item textures dir> <out dir>
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import math, random, sys, os
from PIL import Image, ImageDraw, ImageFilter

ASCII, ITEMS, OUT = sys.argv[1], sys.argv[2], sys.argv[3]
S = 4  # GUI scale for the output

# ---------------- palette (Starhaven house style) ----------------
PANEL = (231, 236, 239); PANEL_HI = (250, 252, 253); PANEL_SH = (185, 195, 202); PANEL_DK = (123, 136, 145)
SEAM = (205, 213, 219); SCREW = (150, 162, 171)
DISP = (16, 32, 47); DISP_LT = (23, 48, 74); DISP_EDGE = (8, 16, 24); GRID = (22, 42, 62)
TEAL = (47, 196, 182); TEAL_DK = (30, 127, 120); CYAN = (127, 230, 242); ORANGE = (242, 146, 46)
GO = (107, 214, 107); NOGO = (240, 98, 79); WHITE = (240, 246, 250); MUTED = (140, 165, 185); TEXT_DK = (40, 52, 62)
SLOT = (139, 139, 139); SLOT_DK = (55, 55, 55); SLOT_HI = (255, 255, 255)

# ---------------- Minecraft-style bitmap font from ascii.png ----------------
font = Image.open(ASCII).convert('RGBA')
glyph, gw = {}, {}
for c in range(32, 127):
    gx, gy = (c % 16) * 8, (c // 16) * 8
    g = font.crop((gx, gy, gx + 8, gy + 8))
    w = 0
    for x in range(8):
        if any(g.getpixel((x, y))[3] > 0 for y in range(8)): w = x + 1
    glyph[chr(c)] = g; gw[chr(c)] = 3 if c == 32 else w

def text_w(s):
    return sum(gw.get(ch, 5) + 1 for ch in s) - 1

def text(img, x, y, s, col, shadow=True):
    for ch in s:
        g = glyph.get(ch)
        if g is None: x += 6; continue
        mask = g.split()[3]
        if shadow:
            sc = tuple(max(0, v // 4) for v in col)
            img.paste(Image.new('RGBA', (8, 8), sc + (255,)), (x + 1, y + 1), mask)
        img.paste(Image.new('RGBA', (8, 8), col + (255,)), (x, y), mask)
        x += gw[ch] + 1
    return x

def item(img, name, x, y):
    p = os.path.join(ITEMS, name + '.png')
    if os.path.exists(p):
        t = Image.open(p).convert('RGBA').crop((0, 0, 16, 16))
        img.alpha_composite(t, (x, y))

# ---------------- primitives ----------------
def rect(d, x0, y0, x1, y1, c): d.rectangle([x0, y0, x1 - 1, y1 - 1], fill=c)

def bevel_panel(d, x0, y0, x1, y1):
    rect(d, x0, y0, x1, y1, PANEL_DK)                 # outline
    rect(d, x0 + 1, y0 + 1, x1 - 1, y1 - 1, PANEL)
    rect(d, x0 + 1, y0 + 1, x1 - 1, y0 + 2, PANEL_HI); rect(d, x0 + 1, y0 + 1, x0 + 2, y1 - 1, PANEL_HI)
    rect(d, x0 + 1, y1 - 2, x1 - 1, y1 - 1, PANEL_SH); rect(d, x1 - 2, y0 + 1, x1 - 1, y1 - 1, PANEL_SH)
    for sx, sy in ((x0 + 4, y0 + 4), (x1 - 6, y0 + 4), (x0 + 4, y1 - 6), (x1 - 6, y1 - 6)):  # screws
        rect(d, sx, sy, sx + 2, sy + 2, SCREW); d.point((sx, sy), fill=PANEL_HI)

def seam(d, x0, x1, y):
    rect(d, x0, y, x1, y + 1, SEAM); rect(d, x0, y + 1, x1, y + 2, PANEL_HI)

def display(d, x0, y0, x1, y1, grid=True):
    rect(d, x0 - 1, y0 - 1, x1 + 1, y1 + 1, PANEL_SH)
    rect(d, x0, y0, x1, y1, DISP_EDGE)
    rect(d, x0 + 1, y0 + 1, x1 - 1, y1 - 1, DISP)
    if grid:
        for gx in range(x0 + 6, x1 - 1, 8): rect(d, gx, y0 + 1, gx + 1, y1 - 1, GRID)
        for gy in range(y0 + 6, y1 - 1, 8): rect(d, x0 + 1, gy, x1 - 1, gy + 1, GRID)
    for gy in range(y0 + 2, y1 - 1, 2):                # faint scanlines
        d.line([x0 + 1, gy, x1 - 2, gy], fill=(13, 27, 40))
    rect(d, x0 + 1, y0 + 1, x1 - 1, y0 + 2, DISP_LT)

def slot(d, x, y):
    rect(d, x, y, x + 18, y + 18, SLOT); rect(d, x, y, x + 17, y + 1, SLOT_DK); rect(d, x, y, x + 1, y + 17, SLOT_DK)
    rect(d, x + 1, y + 17, x + 18, y + 18, SLOT_HI); rect(d, x + 17, y + 1, x + 18, y + 18, SLOT_HI)

def bar(d, x0, y0, x1, y1, frac, col, segs=0):
    rect(d, x0, y0, x1, y1, DISP_EDGE); rect(d, x0 + 1, y0 + 1, x1 - 1, y1 - 1, (12, 22, 32))
    fx = x0 + 1 + int((x1 - x0 - 2) * frac)
    rect(d, x0 + 1, y0 + 1, fx, y1 - 1, col)
    rect(d, x0 + 1, y0 + 1, fx, y0 + 2, tuple(min(255, v + 50) for v in col))
    if segs:
        for i in range(1, segs):
            sx = x0 + (x1 - x0) * i // segs; rect(d, sx, y0 + 1, sx + 1, y1 - 1, DISP_EDGE)

def chip(img, d, x, y, label, col, icon):
    w = text_w(label) + 16
    rect(d, x, y, x + w, y + 11, tuple(v // 3 for v in col)); rect(d, x, y, x + 1, y + 11, col)
    icon(d, x + 3, y + 2, col)
    text(img, x + 12, y + 2, label, col)
    return x + w

def icon_check(d, x, y, c):
    for i, (px, py) in enumerate([(0, 4), (1, 5), (2, 6), (3, 5), (4, 4), (5, 3), (6, 2)]): d.point((x + px, y + py), fill=c); d.point((x + px, y + py - 1), fill=c)

def icon_cross(d, x, y, c):
    for i in range(6): d.point((x + i, y + 1 + i), fill=c); d.point((x + 5 - i, y + 1 + i), fill=c)

def icon_bolt(d, x, y, c):
    for px, py in [(3, 0), (2, 1), (1, 2), (1, 3), (2, 3), (3, 3), (4, 3), (3, 4), (2, 5), (1, 6)]: d.point((x + px, y + py), fill=c)

def icon_drop(d, x, y, c):
    for py, (a, b) in enumerate([(3, 3), (2, 4), (2, 4), (1, 5), (1, 5), (1, 5), (2, 4)]): d.line([x + a, y + py, x + b, y + py], fill=c)

def icon_clock(d, x, y, c):
    d.ellipse([x, y, x + 6, y + 6], outline=c); d.line([x + 3, y + 1, x + 3, y + 3], fill=c); d.line([x + 3, y + 3, x + 5, y + 3], fill=c)

def icon_o2(d, x, y, c):
    d.ellipse([x, y + 1, x + 4, y + 5], outline=c); d.ellipse([x + 3, y + 3, x + 6, y + 6], outline=c)

def background(w, h, seed=1):
    """A blurred 'world' behind the screen, like Minecraft's menu blur."""
    rnd = random.Random(seed)
    bg = Image.new('RGB', (w, h), (30, 38, 52))
    d = ImageDraw.Draw(bg)
    for y in range(h):
        t = y / h
        d.line([0, y, w, y], fill=(int(40 + 60 * t), int(52 + 40 * t), int(78 - 10 * t)))
    for _ in range(60):
        x, y, r = rnd.randrange(w), rnd.randrange(h // 2, h), rnd.randrange(20, 90)
        d.ellipse([x - r, y - r // 2, x + r, y + r // 2], fill=(rnd.randrange(60, 120), rnd.randrange(60, 110), rnd.randrange(70, 120)))
    bg = bg.filter(ImageFilter.GaussianBlur(14))
    return Image.blend(bg, Image.new('RGB', (w, h), (0, 0, 0)), 0.45).convert('RGBA')

def finish(screen, name, vw, vh, scale):
    """The screen fills the window minus a 6 px margin; output at the window's real pixel size."""
    canvas = background(vw, vh, seed=len(name))
    sx, sy = (vw - screen.width) // 2, (vh - screen.height) // 2
    canvas.alpha_composite(screen, (sx, sy))
    canvas = canvas.resize((vw * scale, vh * scale), Image.NEAREST)
    canvas.convert('RGB').save(os.path.join(OUT, name), quality=95)

# =================================================================== 1. Oxygen Generator (machine screen)
def oxygen_generator(W, H):
    im = Image.new('RGBA', (W, H), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    bevel_panel(d, 0, 0, W, H)
    # title strip with a block icon and a status chip
    rect(d, 8, 8, W - 8, 22, PANEL_SH); rect(d, 8, 8, 11, 22, TEAL)
    text(im, 15, 11, 'Oxygen Generator', TEXT_DK, shadow=False)
    chip(im, d, W - 66, 9, 'RUNNING', GO, icon_check)
    seam(d, 8, W - 8, 25)
    # main display: water in -> electrolysis cell -> O2 out
    top = H - 134                     # everything above the stats rows + inventory
    display(d, 10, 30, W - 10, top)
    # input slot + label
    # electrolysis cell (glass tank with bubbles and electrodes)
    mid = W // 2
    cx0, cy0, cx1, cy1 = mid - 34, 40, mid + 22, top - 10
    rect(d, cx0, cy0, cx1, cy1, (40, 90, 120)); rect(d, cx0 + 1, cy0 + 1, cx1 - 1, cy1 - 1, (24, 62, 92))
    rect(d, cx0 + 1, cy0 + 22, cx1 - 1, cy1 - 1, (36, 110, 150))        # water level
    rect(d, cx0 + 1, cy0 + 22, cx1 - 1, cy0 + 23, (90, 170, 210))
    for ex in (cx0 + 14, cx1 - 16):                                        # electrodes
        rect(d, ex, cy0 - 4, ex + 3, cy1 - 8, (70, 78, 86)); rect(d, ex, cy0 - 4, ex + 3, cy0 - 2, ORANGE if ex < 90 else CYAN)
    rnd = random.Random(4)
    for _ in range(26):
        bx = rnd.choice([cx0 + 15, cx1 - 15]) + rnd.randrange(-4, 5); by = rnd.randrange(cy0 + 26, cy1 - 4)
        d.point((bx, by), fill=(200, 240, 255)); d.point((bx + 1, by), fill=(150, 210, 240))
    rect(d, cx0 + 2, cy0 + 2, cx0 + 4, cy1 - 2, (110, 170, 200))          # glass glint
    text(im, cx0 + 4, cy1 + 1, 'ELECTROLYSIS', MUTED)
    # flow arrows
    ay = (cy0 + cy1) // 2
    for ax in (cx0 - 24, cx1 + 4):
        for i in range(4): rect(d, ax + i * 4, ay, ax + i * 4 + 3, ay + 2, TEAL if i < 3 else TEAL_DK)
        d.polygon([(ax + 16, ay - 3), (ax + 20, ay + 1), (ax + 16, ay + 5)], fill=TEAL)
    ix = cx0 - 60
    text(im, ix, ay - 20, 'WATER', MUTED); slot(d, ix, ay - 9); item(im, 'water_canister', ix + 1, ay - 8)
    text(im, ix, ay + 12, '12 left', CYAN)
    # O2 output gauge (dial)
    gx, gy, r = cx1 + 64, ay, min(28, (top - 40) // 2 - 6)
    d.ellipse([gx - r, gy - r, gx + r, gy + r], fill=(10, 20, 30), outline=PANEL_SH)
    for a in range(0, 271, 15):
        ang = math.radians(135 + a); c = GO if a > 180 else TEAL
        d.line([gx + (r - 3) * math.cos(ang), gy + (r - 3) * math.sin(ang), gx + (r - 6) * math.cos(ang), gy + (r - 6) * math.sin(ang)], fill=c)
    ang = math.radians(135 + 270 * 0.72)
    d.line([gx, gy, gx + (r - 7) * math.cos(ang), gy + (r - 7) * math.sin(ang)], fill=ORANGE, width=1)
    rect(d, gx - 1, gy - 1, gx + 2, gy + 2, WHITE)
    text(im, gx - text_w('O2 OUT') // 2, gy + 9, 'O2 OUT', MUTED)
    text(im, gx - text_w('20/s') // 2, gy - 18, '20/s', CYAN)
    # second row: power + buffer bars with icons and numbers
    b = top + 4
    seam(d, 8, W - 8, b)
    bw = W - 150
    icon_bolt(d, 12, b + 7, ORANGE); text(im, 22, b + 6, 'Power', TEXT_DK, shadow=False)
    bar(d, 62, b + 6, 62 + bw, b + 15, 0.8, ORANGE, segs=10); text(im, 68 + bw, b + 6, '40 E/t', TEXT_DK, shadow=False)
    icon_o2(d, 12, b + 20, TEAL_DK); text(im, 22, b + 19, 'Buffer', TEXT_DK, shadow=False)
    bar(d, 62, b + 19, 62 + bw, b + 28, 0.55, TEAL, segs=10); text(im, 68 + bw, b + 19, '550/1000', TEXT_DK, shadow=False)
    # inventory
    iy = H - 82
    seam(d, 8, W - 8, iy - 8)
    text(im, 12, iy - 4, 'Inventory', TEXT_DK, shadow=False)
    ox = (W - 162) // 2
    for r_ in range(3):
        for c in range(9): slot(d, ox + c * 18, iy + r_ * 18)
    for c in range(9): slot(d, ox + c * 18, iy + 3 * 18 + 4)
    item(im, 'water_canister', ox + 1, iy + 1); item(im, 'oxygen_tank', ox + 19, iy + 1); item(im, 'circuit_board', ox + 3 * 18 + 1, iy + 1)
    return im

# =================================================================== 2. Navigation (map + destination card)
def navigation(W, H):
    im = Image.new('RGBA', (W, H), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    bevel_panel(d, 0, 0, W, H)
    rect(d, 8, 8, W - 8, 22, PANEL_SH); rect(d, 8, 8, 11, 22, TEAL)
    text(im, 15, 11, 'Navigation', TEXT_DK, shadow=False)
    text(im, 15 + text_w('Navigation') + 8, 11, 'Kestrel  KS-02', (90, 105, 118), shadow=False)
    # tabs
    tx = W - 120
    for label, on in (('Sol', True), ('Galaxy', False), ('Plan', False)):
        w = text_w(label) + 12
        rect(d, tx, 9, tx + w, 22, DISP if on else PANEL); rect(d, tx, 9, tx + w, 10, TEAL if on else PANEL_SH)
        text(im, tx + 6, 12, label, CYAN if on else TEXT_DK, shadow=on); tx += w + 3
    seam(d, 8, W - 8, 25)
    # map display
    mx0, my0, mx1, my1 = 10, 30, int(W * 0.62), H - 10
    display(d, mx0, my0, mx1, my1, grid=False)
    rnd = random.Random(9)
    for _ in range(W * H // 250):
        x, y = rnd.randrange(mx0 + 2, mx1 - 2), rnd.randrange(my0 + 2, my1 - 2)
        d.point((x, y), fill=rnd.choice([(70, 90, 110), (120, 140, 160), (200, 210, 230)]))
    base = im; im = Image.new('RGBA', base.size, (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    sx, sy = mx0 + 18, (my0 + my1) // 2
    for r, a in ((16, 40), (11, 90), (7, 160)):
        d.ellipse([sx - r, sy - r, sx + r, sy + r], fill=(255, 200, 90, a))
    d.ellipse([sx - 5, sy - 5, sx + 5, sy + 5], fill=(255, 236, 170))
    k = (mx1 - mx0 - 40) / 150
    planets = [('Mercury', 26, (170, 160, 150), 2), ('Venus', 40, (230, 200, 130), 3), ('Earth', 56, (70, 130, 220), 3),
               ('Mars', 74, (200, 100, 70), 3), ('Jupiter', 112, (220, 170, 120), 7), ('Saturn', 150, (230, 205, 150), 6)]
    for i, (n, dist, col, rad) in enumerate(planets):
        ang = -0.9 + i * 0.42; dist = dist * k
        d.ellipse([sx - dist, sy - dist * 0.62, sx + dist, sy + dist * 0.62], outline=(30, 52, 72))
        px, py = sx + dist * math.cos(ang), sy + dist * 0.62 * math.sin(ang)
        d.ellipse([px - rad, py - rad, px + rad, py + rad], fill=col)
        if n == 'Saturn': d.ellipse([px - rad - 5, py - 2, px + rad + 5, py + 2], outline=(240, 220, 170))
        if n == 'Earth':
            text(im, int(px) - 12, int(py) + 6, 'YOU', GO); here = (px, py)
        if n == 'Mars':
            for rr in (rad + 4, rad + 6): d.ellipse([px - rr, py - rr, px + rr, py + rr], outline=CYAN)
            target = (px, py); text(im, int(px) + 9, int(py) - 4, 'Mars Orbit', CYAN)
    # route line (dashed)  (still on the map layer)
    (hx, hy), (tx_, ty_) = here, target
    steps = 18
    for i in range(0, steps, 2):
        a = (hx + (tx_ - hx) * i / steps, hy + (ty_ - hy) * i / steps)
        b = (hx + (tx_ - hx) * (i + 1) / steps, hy + (ty_ - hy) * (i + 1) / steps)
        d.line([a, b], fill=TEAL)
    mask = Image.new('L', base.size, 0); ImageDraw.Draw(mask).rectangle([mx0 + 1, my0 + 1, mx1 - 2, my1 - 2], fill=255)
    base.paste(im, (0, 0), Image.composite(im.split()[3], Image.new('L', base.size, 0), mask))
    im = base; d = ImageDraw.Draw(im)
    # legend chips at the bottom of the map (icons + words, not colour alone)
    lx = mx0 + 5
    lx = chip(im, d, lx, my1 - 15, 'reachable', GO, icon_check) + 4
    chip(im, d, lx, my1 - 15, 'needs research', NOGO, icon_cross)
    # destination card
    cx0 = mx1 + 6
    split = 30 + int((H - 70) * 0.62)
    display(d, cx0, 30, W - 10, split, grid=False)
    text(im, cx0 + 6, 35, 'Mars Orbit', WHITE); text(im, cx0 + 6, 46, 'Station Ares  -  Dock 1', MUTED)
    rows = [(icon_clock, CYAN, 'Journey', '3 min 0 s'), (icon_drop, ORANGE, 'Fuel', '2,160 of 2,400'),
            (icon_o2, TEAL, 'Cabin air', '4 h 10 min')]
    y = 60
    for ic, col, k, v in rows:
        ic(d, cx0 + 6, y + 1, col); text(im, cx0 + 16, y, k, MUTED); text(im, W - 14 - text_w(v), y, v, WHITE); y += 12
    # fuel bar with "after the trip" marker
    bar(d, cx0 + 6, y + 2, W - 16, y + 10, 0.9, ORANGE, segs=0)
    rect(d, cx0 + 6 + int((W - 16 - cx0 - 6) * 0.1), y + 1, cx0 + 7 + int((W - 16 - cx0 - 6) * 0.1), y + 11, WHITE)
    text(im, cx0 + 6, y + 13, 'left after trip: 240', MUTED)
    # checklist
    display(d, cx0, split + 6, W - 10, H - 34, grid=False)
    checks = [(True, 'Deep-Space Navigation'), (True, 'Fuel for the trip'), (False, 'Heat Shield (landing)')]
    y = split + 11
    for ok, label in checks:
        (icon_check if ok else icon_cross)(d, cx0 + 6, y + 1, GO if ok else ORANGE)
        text(im, cx0 + 16, y, label, WHITE if ok else (230, 190, 140)); y += 11
    # launch button (hover state)
    bx0, by0, bx1, by1 = cx0, H - 28, W - 10, H - 10
    rect(d, bx0, by0, bx1, by1, TEAL_DK); rect(d, bx0 + 1, by0 + 1, bx1 - 1, by1 - 1, TEAL)
    rect(d, bx0 + 1, by0 + 1, bx1 - 1, by0 + 2, (150, 240, 230)); rect(d, bx0 + 1, by1 - 2, bx1 - 1, by1 - 1, TEAL_DK)
    lbl = 'LAUNCH'
    text(im, (bx0 + bx1) // 2 - text_w(lbl) // 2, by0 + 5, lbl, WHITE)
    return im

os.makedirs(OUT, exist_ok=True)
for (pw, ph, sc) in ((1280, 720, 3), (1920, 1080, 3)):
    vw, vh = pw // sc, ph // sc
    finish(oxygen_generator(vw - 12, vh - 12), f'mockup_oxygen_generator_{pw}x{ph}.png', vw, vh, sc)
    finish(navigation(vw - 12, vh - 12), f'mockup_navigation_{pw}x{ph}.png', vw, vh, sc)
print('ok')
