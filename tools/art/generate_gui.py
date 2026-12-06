"""Stage 7 GUI pieces: 16x16-style pixel-art sprites for the shared Starhaven screen framework (client.ui).

Writes nine-slice sprites (with their .mcmeta) and 8x8 white icons (tinted in game) into
src/main/resources/assets/starhaven/textures/gui/sprites/ui/, and a contact sheet to docs/art/contact_sheet_gui.png.

    python3 tools/art/generate_gui.py

House style (docs/STAGE7_GUI.md, the approved mockups in docs/art/gui_mockups/): bevelled white plating with screws and
seams, dark navy displays with faint scanlines, teal accents, vanilla-grey item slots.
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src/main/resources/assets/starhaven/textures/gui/sprites/ui')
SHEET = os.path.join(ROOT, 'docs/art/contact_sheet_gui.png')

# ---- palette (same values as client/ui/UiColors.java)
PANEL = (231, 236, 239); PANEL_HI = (250, 252, 253); PANEL_SH = (185, 195, 202); PANEL_DK = (123, 136, 145)
SEAM = (205, 213, 219); SCREW = (150, 162, 171); SCREW_DK = (110, 122, 131)
DISP = (16, 32, 47); DISP_LT = (23, 48, 74); DISP_EDGE = (8, 16, 24); SCAN = (13, 27, 40); GRID = (22, 42, 62)
TEAL = (47, 196, 182); TEAL_DK = (30, 127, 120); TEAL_LT = (150, 240, 230)
SLOT = (139, 139, 139); SLOT_DK = (55, 55, 55); SLOT_HI = (255, 255, 255)
WHITE = (255, 255, 255)

SPRITES = {}   # name -> (image, nine-slice border or None)


def img(w, h, fill=None):
    im = Image.new('RGBA', (w, h), (0, 0, 0, 0) if fill is None else fill + (255,))
    return im, ImageDraw.Draw(im)


def rect(d, x0, y0, x1, y1, c):
    """Filled rectangle, exclusive end."""
    if x1 > x0 and y1 > y0:
        d.rectangle([x0, y0, x1 - 1, y1 - 1], fill=c)


def put(name, im, border=None):
    SPRITES[name] = (im, border)


# ------------------------------------------------------------------ panels
def plating(screws):
    """White plating: dark outline, highlight top/left, shade bottom/right, a screw in each corner."""
    im, d = img(16, 16, PANEL)
    rect(d, 0, 0, 16, 16, PANEL_DK)
    rect(d, 1, 1, 15, 15, PANEL)
    rect(d, 1, 1, 15, 2, PANEL_HI); rect(d, 1, 1, 2, 15, PANEL_HI)
    rect(d, 1, 14, 15, 15, PANEL_SH); rect(d, 14, 1, 15, 15, PANEL_SH)
    if screws:
        for sx, sy in ((3, 3), (11, 3), (3, 11), (11, 11)):
            rect(d, sx, sy, sx + 2, sy + 2, SCREW)
            d.point((sx, sy), fill=PANEL_HI)
            d.point((sx + 1, sy + 1), fill=SCREW_DK)
    return im


put('panel', plating(True), 6)
put('plate', plating(False), 3)


def inset_plate():
    """A recessed light plate (sections inside a panel): shade top/left, highlight bottom/right."""
    im, d = img(16, 16, PANEL)
    rect(d, 0, 0, 16, 1, PANEL_SH); rect(d, 0, 0, 1, 16, PANEL_SH)
    rect(d, 0, 15, 16, 16, PANEL_HI); rect(d, 15, 0, 16, 16, PANEL_HI)
    return im


put('inset', inset_plate(), 2)


def display(grid):
    """Dark display glass: light rim, dark edge, faint scanlines (every 2 px), optional 8 px grid, top glint."""
    size = 20 if grid else 16
    im, d = img(size, size, DISP)
    rect(d, 0, 0, size, size, PANEL_SH)
    rect(d, 1, 1, size - 1, size - 1, DISP_EDGE)
    rect(d, 2, 2, size - 2, size - 2, DISP)
    if grid:
        for g in (5, 13):
            rect(d, g, 2, g + 1, size - 2, GRID)
            rect(d, 2, g, size - 2, g + 1, GRID)
    for y in range(3, size - 2, 2):
        for x in range(2, size - 2):
            if im.getpixel((x, y))[:3] == DISP:
                d.point((x, y), fill=SCAN)
    rect(d, 2, 2, size - 2, 3, DISP_LT)
    return im


put('display', display(False), 2)
put('display_grid', display(True), 2)


def title_strip():
    im, d = img(16, 16, PANEL_SH)
    rect(d, 0, 0, 3, 16, TEAL)
    rect(d, 3, 0, 16, 1, (170, 181, 189))
    rect(d, 3, 15, 16, 16, (198, 207, 213))
    return im


put('title_strip', title_strip(), 4)


def seam():
    im, d = img(16, 2)
    rect(d, 0, 0, 16, 1, SEAM); rect(d, 0, 1, 16, 2, PANEL_HI)
    return im


put('seam', seam(), None)


# ------------------------------------------------------------------ slots
def slot():
    im, d = img(18, 18, SLOT)
    rect(d, 0, 0, 17, 1, SLOT_DK); rect(d, 0, 0, 1, 17, SLOT_DK)
    rect(d, 1, 17, 18, 18, SLOT_HI); rect(d, 17, 1, 18, 18, SLOT_HI)
    return im


put('slot', slot(), None)


def slot_big():
    """A 26x26 machine slot with a teal corner tick (the slot the machine takes from)."""
    im, d = img(26, 26, SLOT)
    rect(d, 0, 0, 26, 26, PANEL_SH)
    rect(d, 1, 1, 25, 25, SLOT)
    rect(d, 1, 1, 24, 2, SLOT_DK); rect(d, 1, 1, 2, 24, SLOT_DK)
    rect(d, 2, 24, 25, 25, SLOT_HI); rect(d, 24, 2, 25, 25, SLOT_HI)
    rect(d, 21, 3, 23, 5, TEAL)
    return im


put('slot_big', slot_big(), None)


# ------------------------------------------------------------------ buttons and tabs
def button(face, hi, lo, edge, pressed=False):
    im, d = img(16, 16, face)
    rect(d, 0, 0, 16, 16, edge)
    rect(d, 1, 1, 15, 15, face)
    if pressed:
        rect(d, 1, 1, 15, 2, lo); rect(d, 1, 1, 2, 15, lo)
    else:
        rect(d, 1, 1, 15, 2, hi); rect(d, 1, 1, 2, 14, hi)
        rect(d, 1, 13, 15, 15, lo); rect(d, 14, 1, 15, 15, lo)
    return im


put('button', button(TEAL_DK, (60, 160, 150), (18, 84, 80), DISP_EDGE), 3)
put('button_hover', button(TEAL, TEAL_LT, TEAL_DK, DISP_EDGE), 3)
put('button_pressed', button((24, 104, 98), TEAL_DK, (14, 66, 62), DISP_EDGE, pressed=True), 3)
put('button_disabled', button((52, 66, 78), (70, 86, 98), (36, 46, 56), (26, 34, 42)), 3)
put('button_light', button(PANEL, PANEL_HI, PANEL_SH, PANEL_DK), 3)
put('button_light_hover', button((244, 248, 250), WHITE, (200, 210, 216), TEAL_DK), 3)
put('button_light_pressed', button(PANEL_SH, PANEL, (160, 170, 178), PANEL_DK, pressed=True), 3)


def tab(on, hover=False):
    im, d = img(16, 16, DISP if on else PANEL)
    if on:
        rect(d, 0, 0, 16, 16, DISP_EDGE)
        rect(d, 1, 2, 15, 16, DISP)
        rect(d, 0, 0, 16, 2, TEAL)
        for y in range(4, 16, 2):
            rect(d, 1, y, 15, y + 1, SCAN)
    else:
        rect(d, 0, 0, 16, 16, PANEL_DK)
        rect(d, 1, 1, 15, 16, (244, 248, 250) if hover else PANEL)
        rect(d, 1, 1, 15, 2, TEAL if hover else PANEL_SH)
        rect(d, 1, 15, 15, 16, PANEL_SH)
    return im


put('tab_on', tab(True), 3)
put('tab_off', tab(False), 3)
put('tab_hover', tab(False, True), 3)


def focus_ring():
    im, d = img(8, 8)
    rect(d, 0, 0, 8, 8, (255, 214, 64))
    rect(d, 1, 1, 7, 7, (0, 0, 0, 0))
    for i in range(0, 8, 2):
        d.point((i, 0), fill=WHITE); d.point((0, i), fill=WHITE); d.point((7, 7 - i), fill=WHITE); d.point((7 - i, 7), fill=WHITE)
    return im


put('focus', focus_ring(), 1)


def scroll_thumb():
    im, d = img(4, 8, TEAL)
    rect(d, 0, 0, 4, 1, TEAL_LT); rect(d, 0, 7, 4, 8, TEAL_DK)
    return im


put('scroll_thumb', scroll_thumb(), 1)

# ------------------------------------------------------------------ 8x8 icons (white: tinted in game)
ICONS = {
    'check':   ["........", ".......#", "......##", "#....##.", "##..##..", ".####...", "..##....", "........"],
    'cross':   ["........", ".##..##.", "..####..", "...##...", "..####..", ".##..##.", "........", "........"],
    'bolt':    ["....##..", "...##...", "..##....", ".#####..", "...##...", "..##....", ".##.....", "........"],
    'drop':    ["...#....", "...##...", "..###...", ".#####..", ".#####..", ".#####..", "..###...", "........"],
    'clock':   ["..###...", ".#...#..", "#..#..#.", "#..##.#.", "#.....#.", ".#...#..", "..###...", "........"],
    'o2':      [".##.....", "#..#....", "#..#....", ".##.###.", "......#.", "....###.", "....#...", "....###."],
    'warning': ["...#....", "..#.#...", "..#.#...", ".#.#.#..", ".#.#.#..", "#.....#.", "#..#..#.", "#######."],
    'lock':    ["..###...", ".#...#..", ".#...#..", "#######.", "###.###.", "###.###.", "#######.", "........"],
    'plus':    ["........", "...#....", "...#....", ".#####..", "...#....", "...#....", "........", "........"],
    'arrow':   ["........", "....#...", "....##..", "#######.", "....##..", "....#...", "........", "........"],
    'gear':    ["...#....", ".#.#.#..", "..###...", "###.###.", "..###...", ".#.#.#..", "...#....", "........"],
    'star':    ["...#....", "...#....", "..###...", "#######.", "..###...", ".##.##..", ".#...#..", "........"],
    'pin':     ["..###...", ".#####..", ".##.##..", ".#####..", "..###...", "...#....", "...#....", "........"],
    'tank':    ["..###...", ".#...#..", ".#.#.#..", ".#.#.#..", ".#...#..", ".#...#..", ".#####..", "........"],
    'seat':    [".##.....", ".##.....", ".##.....", ".#####..", ".#####..", ".#...#..", ".#...#..", "........"],
    'info':    ["...#....", "........", "..##....", "...#....", "...#....", "...#....", "..###...", "........"],
    'route':   ["#.......", ".#......", "..#.#.#.", "........", ".#.#.#..", "......#.", ".......#", "........"],
    'hull':    ["..###...", ".#####..", "#######.", "##.#.##.", "#######.", ".#####..", "..###...", "........"],
    'power':   ["...#....", ".#.#.#..", "#..#..#.", "#.....#.", "#.....#.", ".#...#..", "..###...", "........"],
    'air':     ["........", "####....", "....#...", "######..", "......#.", "####..#.", "....##..", "........"],
    'water':   ["........", ".#..#...", "#.##.##.", "........", ".#..#...", "#.##.##.", "........", "........"],
    'down':    ["...#....", "...#....", "...#....", "#..#..#.", ".#.#.#..", "..###...", "...#....", "........"],
    'up':      ["...#....", "..###...", ".#.#.#..", "#..#..#.", "...#....", "...#....", "...#....", "........"],
    'dot':     ["........", "........", "..##....", ".####...", ".####...", "..##....", "........", "........"],
    'here':    ["..###...", ".#...#..", "#..#..#.", "#.###.#.", "#..#..#.", ".#...#..", "..###...", "........"],
    # ---- 7B-gui-all: every other screen, the HUD and the settings
    'search':  [".###....", "#...#...", "#...#...", "#...#...", ".###....", "....#...", ".....#..", "......#."],
    'eye':     ["........", "..###...", ".#...#..", "#..#..#.", ".#...#..", "..###...", "........", "........"],
    'move':    ["...#....", "..###...", "...#....", "#.###.#.", "###.###.", "#.###.#.", "...#....", "..###..."],
    'map':     ["#.##.##.", "##.##.#.", "#.#.#.#.", "#.#.#.#.", "#.#.#.#.", "#.#.#.#.", "##.##.#.", "#.##.##."],
    'flame':   ["...#....", "...##...", "..###...", ".##.##..", ".#...#..", ".##.##..", "..###...", "........"],
    'snow':    ["...#....", ".#.#.#..", "..###...", "#######.", "..###...", ".#.#.#..", "...#....", "........"],
    'sun':     ["#..#..#.", ".#...#..", "..###...", "#.###.#.", "..###...", ".#...#..", "#..#..#.", "........"],
    'storm':   ["..###...", ".#####..", "#######.", "...#....", "..#.....", ".###....", "...#....", "..#....."],
    'flask':   ["..###...", "...#....", "...#....", "..#.#...", ".#...#..", "#.###.#.", "#######.", "........"],
    'antenna': ["#.....#.", ".#...#..", "..#.#...", "...#....", "...#....", "..#.#...", ".#...#..", "#######."],
    'ship':    ["...#....", "..###...", "..#.#...", "..###...", ".#####..", "#######.", "#.#.#.#.", "........"],
    'person':  ["..###...", "..###...", "...#....", ".#####..", "#.###.#.", "..#.#...", "..#.#...", "........"],
    'fuel':    [".####...", "#....#..", "#.##.#..", "#.##.#..", "#....#..", "#....#..", "######..", "........"],
    'battery': ["..##....", ".####...", ".#..#...", ".####...", ".####...", ".####...", ".####...", "........"],
    'sound':   ["...#....", "..##..#.", "###.#..#", "###.#..#", "###.#..#", "..##..#.", "...#....", "........"],
    'text':    ["..#.....", ".#.#....", "#...#...", "#####.##", "#...#.#.", "#...#.##", "......#.", "......##"],
    'contrast':["..###...", ".#.###..", "#..####.", "#..####.", "#..####.", ".#.###..", "..###...", "........"],
    'list':    ["#.#####.", "........", "#.#####.", "........", "#.#####.", "........", "#.#####.", "........"],
    'minus':   ["........", "........", "........", ".#####..", "........", "........", "........", "........"],
    'left':    ["........", "..#.....", ".##.....", "#######.", ".##.....", "..#.....", "........", "........"],
    'home':    ["...#....", "..###...", ".#####..", "#######.", ".#...#..", ".#.#.#..", ".#.#.#..", "........"],
    'book':    ["######..", "#....##.", "#.##.##.", "#....##.", "#.##.##.", "#....##.", "#######.", "........"],
    'drill':   ["#######.", ".#####..", "..###...", "..###...", "...#....", "...#....", "...#....", "........"],
    'crystal': ["...#....", "..###...", ".#.#.#..", "#..#..#.", ".#.#.#..", "..###...", "...#....", "........"],
    'data':    ["#######.", "#.....#.", "#.###.#.", "#.....#.", "#.##..#.", "#.....#.", "#######.", "........"],
    'motion':  ["#.......", ".#......", "..#.###.", ".#..#.#.", "#...###.", "........", "####....", "........"],
    'scale':   ["####....", "#..#....", "#..#....", "####....", ".....###", ".....#.#", ".....###", "........"],
    'reset':   ["..###...", ".#...#..", "#.......", "#....###", "#......#", ".#...#..", "..###...", "........"],
}

for name, rows in ICONS.items():
    im, d = img(8, 8)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == '#':
                d.point((x, y), fill=WHITE)
    put('icon_' + name, im, None)


# ------------------------------------------------------------------ write
def write():
    os.makedirs(OUT, exist_ok=True)
    keep = set()
    for name, (im, border) in SPRITES.items():
        path = os.path.join(OUT, name + '.png')
        im.save(path)
        keep.add(name + '.png')
        meta = path + '.mcmeta'
        if border is not None:
            with open(meta, 'w') as f:
                json.dump({'gui': {'scaling': {'type': 'nine_slice', 'width': im.width, 'height': im.height,
                                               'border': border}}}, f, indent=2)
                f.write('\n')
            keep.add(name + '.png.mcmeta')
        elif os.path.exists(meta):
            os.remove(meta)
    for f in os.listdir(OUT):
        if f not in keep:
            os.remove(os.path.join(OUT, f))


def nine(im, border, w, h):
    """Nine-slice preview (corners kept, edges and centre tiled) as the game draws it."""
    out = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    b = border
    sw, sh = im.width, im.height

    def tile(src, x0, y0, x1, y1):
        if src.width <= 0 or src.height <= 0:
            return
        for yy in range(y0, y1, src.height):
            for xx in range(x0, x1, src.width):
                piece = src.crop((0, 0, min(src.width, x1 - xx), min(src.height, y1 - yy)))
                out.alpha_composite(piece, (xx, yy))
    cx = im.crop((b, b, sw - b, sh - b))
    tile(cx, b, b, w - b, h - b)
    tile(im.crop((b, 0, sw - b, b)), b, 0, w - b, b)
    tile(im.crop((b, sh - b, sw - b, sh)), b, h - b, w - b, h)
    tile(im.crop((0, b, b, sh - b)), 0, b, b, h - b)
    tile(im.crop((sw - b, b, sw, sh - b)), w - b, b, w, h - b)
    out.alpha_composite(im.crop((0, 0, b, b)), (0, 0))
    out.alpha_composite(im.crop((sw - b, 0, sw, b)), (w - b, 0))
    out.alpha_composite(im.crop((0, sh - b, b, sh)), (0, h - b))
    out.alpha_composite(im.crop((sw - b, sh - b, sw, sh)), (w - b, h - b))
    return out


def contact_sheet():
    S = 4
    sheet = Image.new('RGBA', (300, 230), (40, 48, 60, 255))
    x, y = 6, 6
    # the pieces at native size
    for name, (im, border) in SPRITES.items():
        if name.startswith('icon_'):
            continue
        if x + im.width + 6 > 300:
            x = 6; y += 30
        sheet.alpha_composite(im, (x, y))
        x += im.width + 6
    y += 32; x = 6
    # nine-slice previews: a panel with a display inside, buttons, tabs
    p = nine(*SPRITES['panel'], 150, 90)
    p.alpha_composite(nine(*SPRITES['title_strip'], 138, 14), (6, 6))
    p.alpha_composite(nine(*SPRITES['display_grid'], 138, 40), (6, 24))
    p.alpha_composite(nine(*SPRITES['button'], 50, 14), (6, 70))
    p.alpha_composite(nine(*SPRITES['button_hover'], 50, 14), (60, 70))
    p.alpha_composite(nine(*SPRITES['focus'], 54, 18), (58, 68))
    sheet.alpha_composite(p, (x, y))
    t = Image.new('RGBA', (130, 90), (0, 0, 0, 0))
    t.alpha_composite(nine(*SPRITES['tab_on'], 30, 14), (0, 0))
    t.alpha_composite(nine(*SPRITES['tab_off'], 40, 14), (32, 0))
    t.alpha_composite(nine(*SPRITES['tab_hover'], 40, 14), (74, 0))
    t.alpha_composite(nine(*SPRITES['button_light'], 60, 16), (0, 20))
    t.alpha_composite(nine(*SPRITES['button_disabled'], 60, 16), (64, 20))
    t.alpha_composite(nine(*SPRITES['display'], 120, 30), (0, 40))
    t.alpha_composite(nine(*SPRITES['inset'], 60, 16), (0, 74))
    sheet.alpha_composite(t, (x + 160, y))
    y += 96; x = 6
    # icons, tinted like the game does
    tints = [(47, 196, 182), (242, 146, 46), (107, 214, 107), (240, 98, 79), (127, 230, 242), (233, 243, 246)]
    for i, (name, (im, _)) in enumerate([kv for kv in SPRITES.items() if kv[0].startswith('icon_')]):
        c = tints[i % len(tints)]
        tinted = Image.new('RGBA', im.size, c + (255,))
        tinted.putalpha(im.split()[3])
        bg = Image.new('RGBA', (12, 12), DISP + (255,))
        bg.alpha_composite(tinted, (2, 2))
        sheet.alpha_composite(bg, (x, y))
        x += 14
        if x > 286:
            x = 6; y += 14
    sheet = sheet.resize((sheet.width * S, sheet.height * S), Image.NEAREST)
    os.makedirs(os.path.dirname(SHEET), exist_ok=True)
    sheet.convert('RGB').save(SHEET)


if __name__ == '__main__':
    write()
    contact_sheet()
    print('gui sprites:', len(SPRITES), '->', OUT)
    print('contact sheet ->', SHEET)
