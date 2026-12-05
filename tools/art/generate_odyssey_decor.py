#!/usr/bin/env python3
"""Odyssey decor blocks (Stage 6, workstream O-art): textures, block/item models, blockstates and a contact sheet.

Run:  python3 tools/art/generate_odyssey_decor.py
      -> src/main/resources/assets/starhaven/{textures/block,models/block,models/item,blockstates}/odyssey_*.json|png
      -> docs/art/contact_sheet_odyssey.png (inspect before committing)

The Odyssey's material language is the Starhaven one (white enamel panels, graphite mechanics, teal and orange accents,
lit cyan displays) with one flagship mark of its own: a muted navy wainscot band with a teal pinstripe that runs along
every corridor. Every texel is placed by hand or by a deliberate rule (no noise, no recolours of other textures).

The block list here must match odyssey/OdysseyDecor.java (ids, enum values of HullStyle, DeckStyle, Pictogram, Arrow).
"""
import json
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import (Canvas, hexc, blend, grid, shade, CLEAR, SAFETY,  # noqa: E402
                      SH_WHITE, SH_GREY, SH_GRAPH, SH_TEAL, SH_ORANGE, SH_NAVY, SH_CYAN, SH_O2, SH_GREEN, SH_RED,
                      SH_WARM, WATER)
from generate_textures_stage2 import el, render_model  # noqa: E402

ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/starhaven')
TEX = os.path.join(ASSETS, 'textures/block')
DOC = os.path.join(ROOT, 'docs/art')

W, G, T, O, N, C = SH_WHITE, SH_GRAPH, SH_TEAL, SH_ORANGE, SH_NAVY, SH_CYAN
SCREEN = hexc('071820')

# Enum values shared with OdysseyDecor.java
HULL_STYLES = ('panel', 'trim', 'rib', 'dark', 'vent', 'ceiling', 'window_frame', 'light')
DECK_STYLES = ('plating', 'tile', 'carpet', 'grate', 'hazard', 'guide', 'pad', 'light', 'light_tile', 'light_carpet')
PICTOGRAMS = ('bridge', 'navigation', 'comms', 'lab', 'medical', 'quarters', 'galley', 'observation', 'engineering',
              'reactor', 'life_support', 'fuel', 'cargo', 'workshop', 'hydroponics', 'hangar', 'airlock', 'elevator')
ARROWS = ('up', 'right', 'down', 'left')
# Category colour of each pictogram tab: command (cyan), living (teal), care (red), industry (orange), craft (green)
PICTO_TAB = {'bridge': C, 'navigation': C, 'comms': C, 'lab': C, 'medical': SH_RED, 'quarters': T, 'galley': T,
             'observation': T, 'engineering': O, 'reactor': O, 'life_support': SH_O2, 'fuel': O, 'cargo': O,
             'workshop': O, 'hydroponics': SH_GREEN, 'hangar': SAFETY, 'airlock': SAFETY, 'elevator': T}


# ============================================================================================ textures

def panel_seams(c, base=W, xs=(), ys=()):
    for x in xs:
        c.vline(x, 0, 15, base[1])
        c.vline(x + 1, 0, 15, base[4])
    for y in ys:
        c.hline(0, 15, y, base[1])
        c.hline(0, 15, y + 1, base[4])


def t_wall_panel():
    """White enamel wall panel: a calm surface that tiles into long walls. One soft vertical seam at the block edge,
    a faint horizontal joint every block, two fasteners; no frame, so a wall reads as panels, not as a grid."""
    c = Canvas(fill=W[3])
    for y in range(16):
        c.px(0, y, W[2])
        c.px(1, y, W[4])
    c.hline(0, 15, 15, W[2])
    c.hline(2, 15, 0, W[4])
    for x, y in ((4, 3), (12, 12)):
        c.px(x, y, W[2])
    c.px(9, 6, W[4]); c.px(9, 7, W[4])
    return c


def t_hull_trim():
    """The Odyssey's corridor wainscot: white panel over a navy band with a teal pinstripe and a graphite kick plate."""
    c = t_wall_panel()
    c.rect(0, 8, 15, 12, N[2])
    c.hline(0, 15, 8, N[3])
    c.hline(0, 15, 9, T[3])
    c.hline(0, 15, 12, N[1])
    c.rect(0, 13, 15, 15, G[2])
    c.hline(0, 15, 13, G[3])
    c.vline(0, 8, 15, N[1])
    return c


def t_hull_rib():
    """Structural frame: graphite channel with white flanges and paired rivets."""
    c = Canvas(fill=G[2])
    c.rect(0, 0, 2, 15, W[2])
    c.rect(13, 0, 15, 15, W[2])
    c.vline(0, 0, 15, W[4])
    c.vline(2, 0, 15, W[1])
    c.vline(13, 0, 15, W[3])
    c.vline(15, 0, 15, W[1])
    c.vline(3, 0, 15, G[0])
    c.vline(12, 0, 15, G[1])
    c.rect(5, 0, 10, 15, G[3])
    c.vline(5, 0, 15, G[4])
    c.vline(10, 0, 15, G[1])
    for y in (2, 10):
        c.px(6, y, G[4]); c.px(7, y + 1, G[0])
        c.px(8, y, G[4]); c.px(9, y + 1, G[0])
    c.hline(4, 11, 7, G[0])
    c.hline(4, 11, 8, G[3])
    return c


def t_wall_dark():
    """Service panel for workshops and machine rooms: mid grey (lighter than the mechanics), a soft edge seam, one
    shallow groove and one orange tag per block; calm enough to tile into long walls."""
    R = SH_GREY
    c = Canvas(fill=R[3])
    for y in range(16):
        c.px(0, y, R[2])
        c.px(1, y, R[4])
    c.hline(0, 15, 15, R[2])
    c.hline(2, 15, 7, R[2])
    c.hline(2, 15, 8, R[4])
    c.hline(12, 13, 3, O[2])
    return c


def t_hull_dark():
    """Protected graphite plating (airlocks, the hangar's deck edges, drive casings): plates with paired rivets."""
    c = Canvas(fill=G[2])
    c.hline(0, 15, 0, G[3]); c.vline(0, 0, 15, G[3])
    c.hline(0, 15, 15, G[1]); c.vline(15, 1, 15, G[1])
    c.hline(1, 14, 7, G[1]); c.hline(1, 14, 8, G[3])
    for x, y in ((3, 3), (11, 3), (3, 11), (11, 11)):
        c.px(x, y, G[4]); c.px(x + 1, y + 1, G[0])
    return c


def t_hull_vent():
    c = t_wall_panel()
    c.rect(3, 4, 12, 11, G[1])
    c.hline(3, 12, 4, G[0]); c.vline(3, 4, 11, G[0])
    for y in (5, 7, 9):
        c.hline(4, 11, y, G[3])
        c.hline(4, 11, y + 1, G[0])
    c.hline(3, 12, 12, W[4])
    return c


def t_ceiling():
    """Ceiling panel: light grey, a soft joint on two edges and a small perforated vent dot pattern."""
    c = Canvas(fill=W[2])
    c.hline(0, 15, 0, W[1]); c.vline(0, 0, 15, W[1])
    c.hline(1, 15, 1, W[3]); c.vline(1, 1, 15, W[3])
    for x in range(5, 12, 2):
        for y in range(5, 12, 2):
            c.px(x, y, W[1])
    return c


def t_window_frame():
    """Heavy window mullion: white with a navy inner reveal and a teal seal line."""
    c = Canvas(fill=W[3])
    c.rect(0, 0, 15, 15, W[2])
    c.rect(2, 2, 13, 13, N[2])
    c.hline(2, 13, 2, N[1]); c.vline(2, 2, 13, N[1])
    c.hline(2, 13, 13, N[3]); c.vline(13, 2, 13, N[3])
    c.rect(4, 4, 11, 11, T[2])
    c.rect(5, 5, 10, 10, W[3])
    c.hline(0, 15, 0, W[4]); c.vline(0, 0, 15, W[4])
    c.hline(0, 15, 15, W[1]); c.vline(15, 0, 15, W[1])
    return c


# ---- floors

def t_deck_plating():
    """Corridor plating: four light-grey plates with bevels and a diamond tread on two of them."""
    R = [SH_GREY[1], SH_GREY[2], SH_GREY[3], SH_GREY[4], hexc('a9b2ba')]
    c = Canvas(fill=R[2])
    for x0, y0 in ((0, 0), (8, 0), (0, 8), (8, 8)):
        c.hline(x0, x0 + 7, y0, R[3])
        c.vline(x0, y0, y0 + 7, R[3])
        c.hline(x0, x0 + 7, y0 + 7, R[1])
        c.vline(x0 + 7, y0 + 1, y0 + 7, R[1])
    for x0, y0 in ((0, 0), (8, 8)):
        for j in range(2, 6, 2):
            for i in range(2, 6, 2):
                c.px(x0 + i, y0 + j, R[4])
                c.px(x0 + i + 1, y0 + j + 1, R[1])
    return c


def t_deck_tile():
    """Living-area floor: warm pale tiles, 2x2 per block, with soft joints."""
    base = [hexc('4a4640'), hexc('a69e90'), hexc('c4bcad'), hexc('d6cfc1'), hexc('e6e0d4')]
    c = Canvas(fill=base[3])
    for x0, y0 in ((0, 0), (8, 0), (0, 8), (8, 8)):
        c.hline(x0, x0 + 7, y0, base[2])
        c.vline(x0, y0, y0 + 7, base[2])
        c.hline(x0 + 1, x0 + 7, y0 + 1, base[4])
    return c


def t_carpet():
    """Quarters and lounge carpet: deep navy, large soft tiles (one per block) with a woven border and a teal stitch."""
    c = Canvas(fill=N[2])
    c.hline(0, 15, 0, N[1])
    c.vline(0, 0, 15, N[1])
    c.hline(1, 15, 1, N[3])
    c.vline(1, 1, 15, N[3])
    for i in range(3, 15, 4):
        c.px(i, 8, N[3])
        c.px(8, i, N[3])
    c.px(8, 8, T[1])
    return c


def t_grate():
    """Industrial grating: mid-grey bars over a dark sump, with two support rails."""
    c = Canvas(fill=G[1])
    for y in range(16):
        if y % 3 == 1:
            c.hline(0, 15, y, SH_GREY[3])
        elif y % 3 == 2:
            c.hline(0, 15, y, SH_GREY[1])
    for x in (0, 8):
        c.vline(x, 0, 15, SH_GREY[2])
    c.vline(7, 0, 15, G[0])
    c.vline(15, 0, 15, G[0])
    return c


def t_hazard():
    c = t_deck_plating()
    for y in range(16):
        for x in range(16):
            if 4 <= y <= 11:
                c.px(x, y, SAFETY[3] if ((x + y) // 4) % 2 == 0 else G[1])
    c.hline(0, 15, 4, SAFETY[4]); c.hline(0, 15, 11, SAFETY[1])
    return c


def t_guide():
    """Corridor plating with an inset guide light strip (lit cyan) running along the deck."""
    c = t_deck_plating()
    c.rect(6, 0, 9, 15, G[1])
    c.vline(6, 0, 15, G[0])
    c.vline(9, 0, 15, SH_GREY[3])
    for y in range(16):
        if y % 4 != 3:
            c.px(7, y, C[3]); c.px(8, y, C[4] if y % 4 == 1 else C[3])
    return c


def t_pad():
    """Hangar bay deck: dark plates with a white bay-line border (tiles into a framed pad)."""
    c = Canvas(fill=G[2])
    for x0, y0 in ((0, 0), (8, 0), (0, 8), (8, 8)):
        c.hline(x0, x0 + 7, y0, G[3]); c.vline(x0, y0, y0 + 7, G[3])
        c.hline(x0, x0 + 7, y0 + 7, G[1]); c.vline(x0 + 7, y0 + 1, y0 + 7, G[1])
    for x, y in ((3, 3), (11, 3), (3, 11), (11, 11)):
        c.px(x, y, G[4])
    c.hline(0, 15, 7, W[1]); c.hline(0, 15, 8, W[2])
    return c


def t_light_panel():
    """Flush light panel: warm diffuser in a white frame, brighter at the centre."""
    c = Canvas(fill=W[2])
    c.hline(0, 15, 0, W[4]); c.vline(0, 0, 15, W[4])
    c.hline(0, 15, 15, W[1]); c.vline(15, 0, 15, W[1])
    c.rect(2, 2, 13, 13, SH_WARM[2])
    c.rect(3, 3, 12, 12, SH_WARM[3])
    c.rect(5, 5, 10, 10, SH_WARM[4])
    c.hline(2, 13, 2, SH_WARM[1]); c.vline(2, 2, 13, SH_WARM[1])
    c.hline(2, 13, 8, SH_WARM[2])
    return c


def t_deck_edge():
    """Side of a deck slab: graphite with a white edge line (seen at hangar openings and stair wells)."""
    c = Canvas(fill=G[2])
    c.hline(0, 15, 0, SH_GREY[3])
    c.hline(0, 15, 1, SH_GREY[2])
    c.hline(0, 15, 15, G[0])
    c.rect(0, 6, 15, 8, W[2])
    c.hline(0, 15, 6, W[4])
    c.hline(0, 15, 8, W[1])
    for x in (1, 9):
        c.hline(x, x + 4, 7, T[2])
    return c


# ---- structure and fittings

def t_hangar_field():
    """The hangar field: translucent blue membrane with a lit hexagonal lattice (alpha-blended)."""
    c = Canvas(fill=(52, 136, 214, 70))
    lattice = ['....xx......xx..',
               '...x..x....x..x.',
               '..x....xxxx....x',
               '..x....x..x....x',
               '...x..x....x..x.',
               '....xx......xx..',
               '....x........x..',
               '....x........x..',
               '....xx......xx..',
               '...x..x....x..x.',
               'xxx....x..x....x',
               '..x....xxxx....x',
               '...x..x....x..x.',
               '....xx......xx..',
               '....x........x..',
               '....x........x..']
    for y, row in enumerate(lattice):
        for x, ch in enumerate(row):
            if ch == 'x':
                c.px(x, y, (128, 214, 255, 150))
    for x, y in ((4, 0), (13, 0), (7, 10), (10, 2)):
        c.px(x, y, (220, 248, 255, 190))
    return c


def t_beam_side():
    c = t_hull_rib()
    return c


def t_beam_end():
    c = Canvas(fill=G[1])
    c.rect(0, 0, 15, 2, W[2]); c.rect(0, 13, 15, 15, W[2])
    c.hline(0, 15, 0, W[4]); c.hline(0, 15, 15, W[1])
    c.rect(6, 3, 9, 12, G[3])
    c.vline(6, 3, 12, G[4])
    c.vline(9, 3, 12, G[0])
    return c


def t_conduit_side():
    """Conduit bundle: three pipes (coolant teal, power orange, air blue) on a graphite backing with clamps."""
    c = Canvas(fill=G[1])
    for x0, ramp in ((1, T), (6, O), (11, SH_O2)):
        c.cyl_v(x0, x0 + 3, 0, 15, ramp)
    for y in (3, 12):
        c.hline(0, 15, y, G[3])
        c.hline(0, 15, y + 1, G[0])
        for x in (0, 15):
            c.px(x, y, G[4])
    return c


def t_conduit_end():
    c = Canvas(fill=G[1])
    c.hline(0, 15, 0, G[3]); c.vline(0, 0, 15, G[3])
    for cx, ramp in ((3, T), (8, O), (13, SH_O2)):
        for y in range(6, 10):
            for x in range(cx - 2, cx + 2):
                if (x - cx + 0.5) ** 2 + (y - 7.5) ** 2 <= 4.5:
                    c.px(x, y, ramp[3] if x < cx and y < 8 else ramp[2])
        c.px(cx - 1, 7, ramp[0]); c.px(cx, 8, ramp[0])
    return c


def t_vent():
    c = Canvas(fill=W[2])
    c.hline(0, 15, 0, W[4]); c.vline(0, 0, 15, W[4])
    c.hline(0, 15, 15, W[1]); c.vline(15, 0, 15, W[1])
    c.rect(2, 2, 13, 13, G[0])
    for y in range(3, 13, 2):
        c.hline(3, 12, y, G[3])
        c.hline(3, 12, y + 1, G[1])
    c.vline(7, 3, 12, G[2])
    return c


def t_frame():
    """Door frame / trim: white with a lit teal inner edge (outlines doorways and screens)."""
    c = Canvas(fill=W[3])
    c.hline(0, 15, 0, W[4]); c.vline(0, 0, 15, W[4])
    c.hline(0, 15, 15, W[1]); c.vline(15, 0, 15, W[1])
    c.vline(3, 1, 14, T[3]); c.vline(12, 1, 14, T[3])
    c.vline(4, 1, 14, T[1]); c.vline(11, 1, 14, T[1])
    c.rect(5, 1, 10, 14, W[2])
    for y in (4, 11):
        c.hline(6, 9, y, W[1])
    return c


def t_tank_side():
    """Water reservoir: white shell with a tall sight glass full of water and graduated marks."""
    c = Canvas(fill=W[3])
    c.vline(0, 0, 15, W[4]); c.vline(15, 0, 15, W[1])
    c.hline(0, 15, 0, G[2]); c.hline(0, 15, 1, G[3]); c.hline(0, 15, 15, G[1]); c.hline(0, 15, 14, G[2])
    c.rect(5, 3, 10, 12, G[0])
    c.rect(6, 3, 9, 4, WATER[1])
    c.rect(6, 5, 9, 12, WATER[2])
    c.vline(6, 5, 12, WATER[3])
    c.px(7, 6, WATER[4])
    c.hline(6, 9, 5, WATER[4])
    for y in (4, 7, 10):
        c.px(11, y, N[2]); c.px(12, y, N[2])
    c.px(3, 4, T[3]); c.px(3, 5, T[2])
    return c


def t_tank_top():
    c = Canvas(fill=W[2])
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d > 7.2:
                c.px(x, y, G[2])
            elif d > 6.2:
                c.px(x, y, W[4] if x + y < 15 else W[1])
            elif d < 2.5:
                c.px(x, y, G[3] if d > 1.4 else G[1])
    c.px(6, 6, G[4])
    return c


def t_railing():
    c = Canvas(fill=CLEAR)
    c.rect(0, 0, 15, 15, W[3])
    c.hline(0, 15, 0, W[4]); c.hline(0, 15, 15, W[1])
    c.rect(0, 6, 15, 9, SAFETY[3])
    for x in range(0, 16, 4):
        c.rect(x, 6, x + 1, 9, G[1])
    c.hline(0, 15, 6, SAFETY[4])
    return c


def t_console_top():
    """Station console screen: a dark display with a teal frame, data lines and a cyan plot."""
    c = Canvas(fill=SCREEN)
    c.hline(0, 15, 0, T[2]); c.hline(0, 15, 15, T[1]); c.vline(0, 0, 15, T[2]); c.vline(15, 0, 15, T[1])
    for y, w in ((2, 7), (4, 5), (6, 8)):
        c.hline(2, 2 + w, y, C[2])
        c.px(2, y, C[4])
    pts = [(9, 12), (10, 10), (11, 11), (12, 8), (13, 9)]
    for x, y in pts:
        c.px(x, y, C[3])
        c.vline(x, y + 1, 13, C[1])
    for x in range(2, 8):
        c.px(x, 11 if x % 2 else 12, SH_GREEN[3] if x < 5 else O[3])
    c.hline(2, 13, 13, T[1])
    return c


def t_console_front():
    c = Canvas(fill=W[3])
    c.hline(0, 15, 0, W[4]); c.vline(0, 0, 15, W[4]); c.vline(15, 0, 15, W[1])
    c.rect(0, 12, 15, 15, G[2]); c.hline(0, 15, 12, G[3])
    c.rect(2, 3, 13, 8, W[2])
    c.hline(2, 13, 3, W[1])
    for x in (4, 7, 10):
        c.px(x, 5, T[3]); c.px(x, 6, T[1])
    c.px(12, 5, O[3])
    c.hline(1, 14, 10, N[2])
    return c


def t_console_side():
    c = Canvas(fill=W[3])
    c.vline(0, 0, 15, W[4]); c.vline(15, 0, 15, W[1])
    c.rect(0, 12, 15, 15, G[2]); c.hline(0, 15, 12, G[3])
    c.hline(1, 14, 10, N[2])
    c.rect(3, 3, 6, 6, G[1]); c.px(4, 4, G[3])
    return c


def t_cushion():
    """Sofa / seat cushion: navy upholstery with stitched teal piping."""
    c = Canvas(fill=N[3])
    c.hline(0, 15, 0, N[4]); c.vline(0, 0, 15, N[4])
    c.hline(0, 15, 15, N[1]); c.vline(15, 0, 15, N[1])
    for x in (5, 10):
        c.vline(x, 1, 14, N[2])
    for i in range(2, 14, 3):
        c.px(i, 2, T[3]); c.px(i, 13, T[2])
    return c


def t_seat_shell():
    c = Canvas(fill=W[3])
    c.hline(0, 15, 0, W[4]); c.vline(0, 0, 15, W[4])
    c.hline(0, 15, 15, W[1]); c.vline(15, 0, 15, W[1])
    c.hline(1, 14, 7, T[2]); c.hline(1, 14, 8, T[1])
    return c


def t_captain():
    """Command chair upholstery: dark navy with a white headrest band and the ship's teal crest."""
    c = Canvas(fill=N[2])
    c.hline(0, 15, 0, N[4]); c.vline(0, 0, 15, N[3]); c.vline(15, 0, 15, N[0]); c.hline(0, 15, 15, N[0])
    for y in range(2, 15, 3):
        c.hline(2, 13, y, N[1])
    c.rect(6, 5, 9, 8, T[2])
    c.px(6, 5, T[4]); c.px(9, 8, T[0])
    c.rect(7, 6, 8, 7, W[4])
    return c


def t_arm_panel():
    c = Canvas(fill=G[2])
    c.hline(0, 15, 0, G[3]); c.hline(0, 15, 15, G[0])
    for x in range(2, 14, 3):
        c.px(x, 6, C[3]); c.px(x + 1, 6, C[1])
        c.px(x, 9, (O if x % 2 else SH_GREEN)[3])
    return c


def t_counter_top():
    c = Canvas(fill=hexc('dcd6ca'))
    c.hline(0, 15, 0, hexc('f2eee6')); c.vline(0, 0, 15, hexc('f2eee6'))
    c.hline(0, 15, 15, hexc('9c9486')); c.vline(15, 0, 15, hexc('9c9486'))
    for x in range(2, 14, 5):
        c.px(x, x // 2 + 3, hexc('c6bfb2'))
    c.rect(9, 9, 13, 13, G[2])
    c.rect(10, 10, 12, 12, G[3])
    c.px(11, 11, O[3])
    return c


def t_counter_front():
    c = Canvas(fill=W[3])
    c.hline(0, 15, 0, hexc('dcd6ca')); c.hline(0, 15, 1, hexc('9c9486'))
    c.vline(0, 2, 15, W[4]); c.vline(15, 2, 15, W[1])
    for y0 in (3, 9):
        c.rect(2, y0, 13, y0 + 4, W[2])
        c.hline(2, 13, y0, W[1]); c.hline(2, 13, y0 + 4, W[4])
        c.hline(6, 9, y0 + 2, G[2])
    c.hline(0, 15, 15, G[2])
    return c


def t_light_strip():
    c = Canvas(fill=W[2])
    c.hline(0, 15, 0, W[4]); c.hline(0, 15, 15, W[1])
    c.rect(1, 3, 14, 12, SH_WARM[3])
    c.rect(1, 5, 14, 10, SH_WARM[4])
    c.hline(1, 14, 3, SH_WARM[1])
    return c


def t_sign_back():
    c = Canvas(fill=W[3])
    c.hline(0, 15, 0, W[4]); c.hline(0, 15, 15, W[1])
    return c


ICONS = {
    'bridge': ['....xx....', '...x..x...', '..x.xx.x..', '.x.x..x.x.', 'xxx.xx.xxx', 'xxx.xx.xxx', '.x.x..x.x.',
               '..x.xx.x..', '...x..x...', '....xx....'],
    'navigation': ['....x.....', '...xxx....', '..x.x.x...', '.x..x..x..', 'xxxxoxxxxx', '.x..x..x..', '..x.x.x...',
                   '...xxx....', '....x.....', '..........'],
    'comms': ['..........', 'x.......x.', '.x.xx.x...', 'x.x..x..x.', '...xx.....', '....x.....', '...xxx....',
              '..x.x.x...', '.x..x..x..', 'xxxxxxxxx.'],
    'lab': ['...xxxx...', '....xx....', '....xx....', '....xx....', '...x..x...', '..x....x..', '.x.oooo.x.',
            'x.oooooo.x', 'x.oooooo.x', '.xxxxxxxx.'],
    'medical': ['...xxxx...', '...xxxx...', '...xxxx...', 'xxxxxxxxxx', 'xxxxxxxxxx', 'xxxxxxxxxx', 'xxxxxxxxxx',
                '...xxxx...', '...xxxx...', '...xxxx...'],
    'quarters': ['..........', '..........', 'x.........', 'x.oo......', 'x.ooxxxxxx', 'xxxxxxxxxx', 'xxxxxxxxxx',
                 'x........x', 'x........x', '..........'],
    'galley': ['..o.o.....', '.o.o......', '..o.o.....', '..........', 'xxxxxxxx..', 'x......xxx', 'x......x.x',
               'x......xxx', '.x....x...', '..xxxx....'],
    'observation': ['..........', '...xxxx...', '.xx....xx.', 'x...oo...x', 'x..oooo..x', 'x..oooo..x', 'x...oo...x',
                    '.xx....xx.', '...xxxx...', '..........'],
    'engineering': ['...x..x...', '..xxxxxx..', '.xx....xx.', 'xx..xx..xx', '.x.x..x.x.', '.x.x..x.x.', 'xx..xx..xx',
                    '.xx....xx.', '..xxxxxx..', '...x..x...'],
    'reactor': ['....xx....', '.xx.xx.xx.', 'x..xxxx..x', 'x.x.oo.x.x', '.xxooooxx.', '.xxooooxx.', 'x.x.oo.x.x',
                'x..xxxx..x', '.xx.xx.xx.', '....xx....'],
    'life_support': ['....x.....', '...xxx....', '..xxxxx...', '.xxxxxxx..', 'xxoo.oo.xx', 'xo.o.o.oxx', 'xo.o.oo.xx',
                     'xxoo.o..xx', '.xxxxxxx..', '..xxxxx...'],
    'fuel': ['....x.....', '...xx.....', '...xxx....', '..xxxx.x..', '.xxxxxxx..', '.xxoxxxxx.', 'xxoooxxxx.',
             'xxoooxxxx.', '.xxooxxx..', '..xxxxx...'],
    'cargo': ['..........', 'xxxxxxxxxx', 'x...xx...x', 'x...xx...x', 'xxxxxxxxxx', 'x........x', 'x.oo..oo.x',
              'x........x', 'xxxxxxxxxx', '..........'],
    'workshop': ['.xx.......', 'x..x......', 'x...x.....', '.x..xx....', '..xx.xx...', '.....xx...', '......xx..',
                 '.......xx.', '........xx', '.........x'],
    'hydroponics': ['......xxxx', '....xxxxxx', '...xxxxxx.', '..xxxx.xx.', '..xxx.xx..', '..xx.xx...', '...xxx....',
                    '..x.......', '.x........', 'x.........'],
    'hangar': ['....xx....', '....xx....', '...xxxx...', '..xxxxxx..', '.xxxxxxxx.', 'xxx.xx.xxx', 'x...xx...x',
               '....xx....', '...xooх...'.replace('х', 'x'), '..o....o..'],
    'airlock': ['xxxxxxxxxx', 'x...xx...x', 'x...xx...x', 'x..xxxx..x', 'x.oxxxxo.x', 'x.oxxxxo.x', 'x..xxxx..x',
                'x...xx...x', 'x...xx...x', 'xxxxxxxxxx'],
    'elevator': ['....x.....', '...xxx....', '..xxxxx...', '....x.....', '..........', '..........', '....x.....',
                 '..xxxxx...', '...xxx....', '....x.....'],
}


def t_pictogram(name):
    """A room sign: navy plate, white rim, a coloured category tab and a hand-drawn 10x10 symbol."""
    tab = PICTO_TAB[name]
    c = Canvas(fill=N[2])
    c.rect(0, 0, 15, 15, W[3])
    c.hline(0, 15, 0, W[4]); c.vline(0, 0, 15, W[4]); c.hline(0, 15, 15, W[1]); c.vline(15, 0, 15, W[1])
    c.rect(1, 1, 14, 14, N[2])
    c.hline(1, 14, 1, tab[2])
    c.hline(1, 14, 2, tab[1])
    c.hline(1, 14, 14, N[1])
    icon = ICONS[name]
    assert len(icon) == 10 and all(len(r) == 10 for r in icon), name
    grid(c, [r.replace('x', 'W').replace('o', 'A') for r in icon], {'W': W[4], 'A': tab[3]}, 3, 4)
    return c


def t_arrow():
    c = Canvas(fill=N[2])
    c.rect(0, 0, 15, 15, W[3])
    c.hline(0, 15, 0, W[4]); c.vline(0, 0, 15, W[4]); c.hline(0, 15, 15, W[1]); c.vline(15, 0, 15, W[1])
    c.rect(1, 1, 14, 14, N[2])
    arrow = ['......xx......', '.....xxxx.....', '....xxxxxx....', '...xxxxxxxx...', '..xxx.xx.xxx..',
             '.xxx..xx..xxx.', '......xx......', '......xx......', '......xx......', '......xx......',
             '......xx......', '..............']
    grid(c, [r.replace('x', 'W') for r in arrow], {'W': W[4]}, 1, 2)
    c.hline(1, 14, 14, T[2])
    return c


def t_deck_map_screen():
    """Deck-map terminal face: a miniature two-deck plan (bridge forward at the top) in a teal-framed display."""
    c = Canvas(fill=W[3])
    c.hline(0, 15, 0, W[4]); c.vline(0, 0, 15, W[4]); c.hline(0, 15, 15, W[1]); c.vline(15, 0, 15, W[1])
    c.rect(1, 1, 14, 13, SCREEN)
    c.hline(1, 14, 1, T[2])
    hull = ['...xxxx...', '..xx..xx..', '.xx.oo.xx.', '.x.oxxo.x.', '.x.x..x.x.', '.x.x..x.x.', '.x.oxxo.x.',
            '.xx....xx.', '..xxxxxx..', '..x.xx.x..']
    grid(c, [r.replace('x', 'C').replace('o', 'A') for r in hull], {'C': C[3], 'A': O[3]}, 3, 3)
    c.px(7, 7, SH_GREEN[4])
    c.hline(4, 11, 14, T[1])
    c.px(2, 14, SH_GREEN[3])
    return c


def t_viewport():
    """Viewport glass: almost clear with a cool tint and two hand-placed glints; no frame, so big panes read as one
    window (frame them with Window Frame hull)."""
    c = Canvas(fill=(190, 228, 240, 34))
    for i in range(4):
        c.px(3 + i, 9 - i, (240, 252, 255, 110))
    for i in range(2):
        c.px(10 + i, 4 - i, (240, 252, 255, 90))
    return c


TEXTURES = {
    'odyssey_wall_panel': t_wall_panel, 'odyssey_hull_trim': t_hull_trim, 'odyssey_hull_rib': t_hull_rib,
    'odyssey_wall_panel_dark': t_wall_dark, 'odyssey_hull_dark': t_hull_dark, 'odyssey_hull_vent': t_hull_vent, 'odyssey_ceiling': t_ceiling,
    'odyssey_window_frame': t_window_frame, 'odyssey_viewport': t_viewport,
    'odyssey_deck_plating': t_deck_plating, 'odyssey_floor_tile': t_deck_tile, 'odyssey_carpet': t_carpet,
    'odyssey_floor_grate': t_grate, 'odyssey_deck_hazard': t_hazard, 'odyssey_deck_guide': t_guide,
    'odyssey_deck_pad': t_pad, 'odyssey_light_panel': t_light_panel, 'odyssey_deck_edge': t_deck_edge,
    'odyssey_hangar_field': t_hangar_field, 'odyssey_beam_side': t_beam_side, 'odyssey_beam_end': t_beam_end,
    'odyssey_conduit_side': t_conduit_side, 'odyssey_conduit_end': t_conduit_end, 'odyssey_vent': t_vent,
    'odyssey_frame': t_frame, 'odyssey_tank_side': t_tank_side, 'odyssey_tank_top': t_tank_top,
    'odyssey_railing': t_railing, 'odyssey_console_top': t_console_top, 'odyssey_console_front': t_console_front,
    'odyssey_console_side': t_console_side, 'odyssey_cushion': t_cushion, 'odyssey_seat_shell': t_seat_shell,
    'odyssey_captain': t_captain, 'odyssey_arm_panel': t_arm_panel, 'odyssey_counter_top': t_counter_top,
    'odyssey_counter_front': t_counter_front, 'odyssey_light_strip': t_light_strip, 'odyssey_sign_back': t_sign_back,
    'odyssey_arrow': t_arrow, 'deck_map_terminal_screen': t_deck_map_screen,
}
for _p in PICTOGRAMS:
    TEXTURES[f'odyssey_sign_{_p}'] = (lambda n: (lambda: t_pictogram(n)))(_p)


# ============================================================================================ models and states

MODELS = {}
STATES = {}
ITEMS = {}


def tx(name):
    return f'starhaven:block/{name}'


# Stage 7H: the lit faces of the Odyssey's lights take a tint (the owner's lighting theme, OdysseyLook); white = as drawn
TINTED = {'odyssey_ceiling_light': ('#u', '#d'), 'odyssey_light_strip': ('#l',)}


def model(name, textures, elements=None, parent='minecraft:block/block'):
    m = {'parent': parent, 'textures': {k: tx(v) for k, v in textures.items()}}
    if elements is not None:
        for e in elements:
            for face in e['faces'].values():
                if face['texture'] in TINTED.get(name, ()):
                    face['tintindex'] = 0
        m['elements'] = elements
    MODELS[name] = m
    return name


def cube(name, up, down, side, north=None):
    return model(name, {'particle': side, 'u': up, 'd': down, 's': side, 'n': north or side},
                 [el((0, 0, 0), (16, 16, 16), {'up': '#u', 'down': '#d', 'north': '#n', 'south': '#s', 'west': '#s',
                                               'east': '#s'})])


def simple(name, all_tex=None):
    cube(name, all_tex or name, all_tex or name, all_tex or name)
    STATES[name] = {'variants': {'': {'model': f'starhaven:block/{name}'}}}
    ITEMS[name] = f'starhaven:block/{name}'


def facing_variants(fn, extra_props=()):
    """fn(props dict) -> model; y rotation by facing (model faces north)."""
    v = {}
    combos = [{}]
    for prop, values in extra_props:
        combos = [dict(c, **{prop: val}) for c in combos for val in values]
    for combo in combos:
        for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            key = ','.join([f'facing={facing}'] + [f'{k}={val}' for k, val in sorted(combo.items())])
            entry = {'model': f'starhaven:block/{fn(combo)}'}
            if y:
                entry['y'] = y
            v[key] = entry
    return {'variants': v}


def pillar(name, side, end):
    model(name, {'particle': side, 's': side, 'e': end},
          [el((0, 0, 0), (16, 16, 16), {'up': '#e', 'down': '#e', 'north': '#s', 'south': '#s', 'west': '#s',
                                        'east': '#s'})])
    model(name + '_horizontal', {'particle': side, 's': side, 'e': end},
          [el((0, 0, 0), (16, 16, 16), {'north': '#e', 'south': '#e', 'up': ('#s', None, 0), 'down': '#s',
                                        'west': ('#s', None, 90), 'east': ('#s', None, 90)})])
    STATES[name] = {'variants': {
        'axis=y': {'model': f'starhaven:block/{name}'},
        'axis=z': {'model': f'starhaven:block/{name}_horizontal', 'x': 90},
        'axis=x': {'model': f'starhaven:block/{name}_horizontal', 'x': 90, 'y': 90},
    }}
    ITEMS[name] = f'starhaven:block/{name}'


def build_models():
    # ---- protected structure
    hull_tex = {'panel': ('odyssey_wall_panel',) * 3, 'trim': ('odyssey_wall_panel', 'odyssey_ceiling', 'odyssey_hull_trim'),
                'rib': ('odyssey_hull_rib', 'odyssey_hull_rib', 'odyssey_hull_rib'),
                'dark': ('odyssey_hull_dark',) * 3,
                'vent': ('odyssey_wall_panel', 'odyssey_ceiling', 'odyssey_hull_vent'),
                'ceiling': ('odyssey_ceiling',) * 3, 'window_frame': ('odyssey_window_frame',) * 3,
                'light': ('odyssey_ceiling', 'odyssey_light_panel', 'odyssey_ceiling')}
    v = {}
    for s in HULL_STYLES:
        up, down, side = hull_tex[s]
        cube(f'odyssey_hull_{s}', up, down, side)
        v[f'style={s}'] = {'model': f'starhaven:block/odyssey_hull_{s}'}
    STATES['odyssey_hull'] = {'variants': v}
    ITEMS['odyssey_hull'] = 'starhaven:block/odyssey_hull_trim'

    deck_top = {'plating': 'odyssey_deck_plating', 'tile': 'odyssey_floor_tile', 'carpet': 'odyssey_carpet',
                'grate': 'odyssey_floor_grate', 'hazard': 'odyssey_deck_hazard', 'guide': 'odyssey_deck_guide',
                'pad': 'odyssey_deck_pad', 'light': 'odyssey_deck_plating', 'light_tile': 'odyssey_floor_tile',
                'light_carpet': 'odyssey_carpet'}
    v = {}
    for s in DECK_STYLES:
        down = 'odyssey_light_panel' if s.startswith('light') else 'odyssey_ceiling'
        cube(f'odyssey_deck_{s}', deck_top[s], down, 'odyssey_deck_edge')
        v[f'style={s}'] = {'model': f'starhaven:block/odyssey_deck_{s}'}
        if s == 'hazard':
            # hazard bands run across the direction of travel: rotate the top for east/west-running edges
            pass
    STATES['odyssey_deck'] = {'variants': v}
    ITEMS['odyssey_deck'] = 'starhaven:block/odyssey_deck_plating'

    model('odyssey_hangar_field', {'particle': 'odyssey_hangar_field', 'all': 'odyssey_hangar_field'},
          parent='minecraft:block/cube_all')
    STATES['odyssey_hangar_field'] = {'variants': {'': {'model': 'starhaven:block/odyssey_hangar_field'}}}
    ITEMS['odyssey_hangar_field'] = 'starhaven:block/odyssey_hangar_field'

    model('odyssey_viewport', {'particle': 'odyssey_viewport', 'all': 'odyssey_viewport'}, parent='minecraft:block/cube_all')
    STATES['odyssey_viewport'] = {'variants': {'': {'model': 'starhaven:block/odyssey_viewport'}}}
    ITEMS['odyssey_viewport'] = 'starhaven:block/odyssey_viewport'

    # ---- obtainable full blocks
    simple('odyssey_wall_panel')
    simple('odyssey_wall_panel_dark')
    cube('odyssey_wainscot', 'odyssey_wall_panel', 'odyssey_ceiling', 'odyssey_hull_trim')
    STATES['odyssey_wainscot'] = {'variants': {'': {'model': 'starhaven:block/odyssey_wainscot'}}}
    ITEMS['odyssey_wainscot'] = 'starhaven:block/odyssey_wainscot'
    simple('odyssey_floor_tile')
    simple('odyssey_floor_grate')
    simple('odyssey_carpet')
    simple('odyssey_vent')
    simple('odyssey_frame')
    cube('odyssey_ceiling_light', 'odyssey_light_panel', 'odyssey_light_panel', 'odyssey_frame')
    STATES['odyssey_ceiling_light'] = {'variants': {'': {'model': 'starhaven:block/odyssey_ceiling_light'}}}
    ITEMS['odyssey_ceiling_light'] = 'starhaven:block/odyssey_ceiling_light'
    cube('odyssey_tank', 'odyssey_tank_top', 'odyssey_tank_top', 'odyssey_tank_side')
    STATES['odyssey_tank'] = {'variants': {'': {'model': 'starhaven:block/odyssey_tank'}}}
    ITEMS['odyssey_tank'] = 'starhaven:block/odyssey_tank'
    pillar('odyssey_beam', 'odyssey_beam_side', 'odyssey_beam_end')
    pillar('odyssey_conduit', 'odyssey_conduit_side', 'odyssey_conduit_end')

    # ---- facing furniture (models face north: the user stands north of it / the sitter looks north)
    model('odyssey_counter', {'particle': 'odyssey_counter_front', 't': 'odyssey_counter_top',
                              'f': 'odyssey_counter_front', 's': 'odyssey_console_side'},
          [el((0, 0, 0), (16, 15, 16), {'up': '#t', 'down': '#s', 'north': '#f', 'south': '#s', 'west': '#s',
                                        'east': '#s'})])
    STATES['odyssey_counter'] = facing_variants(lambda p: 'odyssey_counter')
    ITEMS['odyssey_counter'] = 'starhaven:block/odyssey_counter'

    model('odyssey_console', {'particle': 'odyssey_console_front', 't': 'odyssey_console_top',
                              'f': 'odyssey_console_front', 's': 'odyssey_console_side'},
          [el((0, 0, 3), (16, 10, 16), {'up': '#s', 'down': '#s', 'north': ('#f', [0, 6, 16, 16]),
                                        'south': ('#s', [0, 6, 16, 16]), 'west': ('#s', [3, 6, 16, 16]),
                                        'east': ('#s', [0, 6, 13, 16])}),
           el((0, 10, 4), (16, 13, 16), {'up': '#t', 'north': ('#f', [0, 0, 16, 3]), 'south': ('#s', [0, 0, 16, 3]),
                                         'west': ('#s', [4, 0, 16, 3]), 'east': ('#s', [0, 0, 12, 3])},
              rot=((8, 10, 16), 'x', -22.5))])
    STATES['odyssey_console'] = facing_variants(lambda p: 'odyssey_console')
    ITEMS['odyssey_console'] = 'starhaven:block/odyssey_console'

    model('odyssey_sofa', {'particle': 'odyssey_cushion', 'c': 'odyssey_cushion', 'w': 'odyssey_seat_shell'},
          [el((0, 0, 1), (16, 3, 16), {'north': ('#w', [0, 13, 16, 16]), 'south': ('#w', [0, 13, 16, 16]),
                                       'west': ('#w', [1, 13, 16, 16]), 'east': ('#w', [0, 13, 15, 16]),
                                       'down': '#w'}),
           el((0, 3, 1), (16, 8, 13), {'up': '#c', 'north': ('#c', [0, 8, 16, 13]), 'west': ('#c', [1, 8, 13, 13]),
                                       'east': ('#c', [3, 8, 15, 13])}),
           el((0, 3, 13), (16, 16, 16), {'up': ('#w', [0, 13, 16, 16]), 'north': '#c', 'south': '#w',
                                         'west': ('#w', [13, 0, 16, 13]), 'east': ('#w', [0, 0, 3, 13])})])
    STATES['odyssey_sofa'] = facing_variants(lambda p: 'odyssey_sofa')
    ITEMS['odyssey_sofa'] = 'starhaven:block/odyssey_sofa'

    model('odyssey_captain_chair', {'particle': 'odyssey_captain', 'c': 'odyssey_captain', 'w': 'odyssey_seat_shell',
                                    'a': 'odyssey_arm_panel', 'g': 'odyssey_wall_panel_dark'},
          [el((5, 0, 5), (11, 4, 11), {'north': ('#g', [5, 12, 11, 16]), 'south': ('#g', [5, 12, 11, 16]),
                                       'west': ('#g', [5, 12, 11, 16]), 'east': ('#g', [5, 12, 11, 16]),
                                       'down': '#g'}),
           el((1, 4, 1), (15, 8, 14), {'up': ('#c', [1, 1, 15, 14]), 'down': '#w', 'north': ('#w', [1, 8, 15, 12]),
                                       'west': ('#w', [1, 8, 14, 12]), 'east': ('#w', [2, 8, 15, 12]),
                                       'south': ('#w', [1, 8, 15, 12])}),
           el((1, 8, 12), (15, 16, 15), {'north': ('#c', [1, 8, 15, 16]), 'south': ('#w', [1, 0, 15, 8]),
                                         'west': ('#w', [12, 0, 15, 8]), 'east': ('#w', [1, 0, 4, 8])}),
           el((2, 16, 12), (14, 22, 15), {'north': ('#c', [2, 0, 14, 6]), 'south': ('#w', [2, 0, 14, 6]),
                                          'up': ('#w', [2, 0, 14, 3]), 'west': ('#w', [12, 0, 15, 6]),
                                          'east': ('#w', [1, 0, 4, 6])}),
           el((0, 8, 2), (2, 11, 12), {'up': ('#a', [0, 2, 2, 12]), 'north': ('#w', [0, 5, 2, 8]),
                                       'west': ('#w', [2, 5, 12, 8]), 'east': ('#w', [2, 5, 12, 8])}),
           el((14, 8, 2), (16, 11, 12), {'up': ('#a', [14, 2, 16, 12]), 'north': ('#w', [14, 5, 16, 8]),
                                         'west': ('#w', [2, 5, 12, 8]), 'east': ('#w', [2, 5, 12, 8])})])
    STATES['odyssey_captain_chair'] = facing_variants(lambda p: 'odyssey_captain_chair')
    ITEMS['odyssey_captain_chair'] = 'starhaven:block/odyssey_captain_chair'

    # railing: the rail runs along the south edge of a north-facing block (the far side from the person placing it)
    model('odyssey_railing', {'particle': 'odyssey_railing', 'r': 'odyssey_railing', 'w': 'odyssey_wall_panel_dark'},
          [el((1, 0, 14), (3, 15, 16), {'north': ('#w', [1, 1, 3, 16]), 'south': ('#w', [1, 1, 3, 16]),
                                        'west': ('#w', [14, 1, 16, 16]), 'east': ('#w', [0, 1, 2, 16]),
                                        'up': ('#w', [1, 14, 3, 16])}),
           el((13, 0, 14), (15, 15, 16), {'north': ('#w', [1, 1, 3, 16]), 'south': ('#w', [1, 1, 3, 16]),
                                          'west': ('#w', [14, 1, 16, 16]), 'east': ('#w', [0, 1, 2, 16]),
                                          'up': ('#w', [13, 14, 15, 16])}),
           el((0, 13, 13.5), (16, 16, 16), {'up': ('#r', [0, 0, 16, 2]), 'down': ('#r', [0, 0, 16, 2]),
                                            'north': ('#r', [0, 0, 16, 3]), 'south': ('#r', [0, 0, 16, 3]),
                                            'west': ('#r', [0, 0, 2, 3]), 'east': ('#r', [0, 0, 2, 3])}),
           el((0, 6, 14.5), (16, 8, 15.5), {'up': ('#r', [0, 6, 16, 7]), 'down': ('#r', [0, 6, 16, 7]),
                                            'north': ('#r', [0, 6, 16, 8]), 'south': ('#r', [0, 6, 16, 8]),
                                            'west': ('#r', [0, 6, 1, 8]), 'east': ('#r', [0, 6, 1, 8])})])
    STATES['odyssey_railing'] = facing_variants(lambda p: 'odyssey_railing')
    ITEMS['odyssey_railing'] = 'starhaven:block/odyssey_railing'

    # ---- wall-mounted (model faces north: the plate sits against the south side of its block)
    model('odyssey_light_strip', {'particle': 'odyssey_light_strip', 'l': 'odyssey_light_strip',
                                  'w': 'odyssey_wall_panel'},
          [el((1, 6, 15), (15, 10, 16), {'north': ('#l', [1, 2, 15, 14]), 'up': ('#w', [1, 0, 15, 1]),
                                         'down': ('#w', [1, 0, 15, 1]), 'west': ('#w', [0, 6, 1, 10]),
                                         'east': ('#w', [0, 6, 1, 10]), 'south': ('#w', [1, 6, 15, 10])}, shade=False)])
    STATES['odyssey_light_strip'] = facing_variants(lambda p: 'odyssey_light_strip')
    ITEMS['odyssey_light_strip'] = 'starhaven:block/odyssey_light_strip'

    def plate(name, front, uv_rot=0):
        return model(name, {'particle': front, 'f': front, 'b': 'odyssey_sign_back'},
                     [el((1, 1, 15), (15, 15, 16), {'north': ('#f', [1, 1, 15, 15], uv_rot), 'south': ('#b', [1, 1, 15, 15]),
                                                    'up': ('#b', [1, 0, 15, 1]), 'down': ('#b', [1, 15, 15, 16]),
                                                    'west': ('#b', [0, 1, 1, 15]), 'east': ('#b', [15, 1, 16, 15])})])

    for p in PICTOGRAMS:
        plate(f'odyssey_sign_{p}', f'odyssey_sign_{p}')
    STATES['odyssey_sign'] = facing_variants(lambda pr: f"odyssey_sign_{pr['room']}", [('room', PICTOGRAMS)])
    ITEMS['odyssey_sign'] = 'starhaven:block/odyssey_sign_bridge'
    for i, a in enumerate(ARROWS):
        plate(f'odyssey_arrow_sign_{a}', 'odyssey_arrow', i * 90)
    STATES['odyssey_arrow_sign'] = facing_variants(lambda pr: f"odyssey_arrow_sign_{pr['arrow']}", [('arrow', ARROWS)])
    ITEMS['odyssey_arrow_sign'] = 'starhaven:block/odyssey_arrow_sign_right'

    model('deck_map_terminal', {'particle': 'deck_map_terminal_screen', 'f': 'deck_map_terminal_screen',
                                'b': 'odyssey_sign_back', 'w': 'odyssey_wall_panel'},
          [el((1, 0, 14), (15, 16, 16), {'north': ('#f', [1, 0, 15, 16]), 'south': ('#b', [1, 0, 15, 16]),
                                         'up': ('#w', [1, 0, 15, 2]), 'down': ('#w', [1, 14, 15, 16]),
                                         'west': ('#w', [0, 0, 2, 16]), 'east': ('#w', [14, 0, 16, 16])})])
    STATES['deck_map_terminal'] = facing_variants(lambda p: 'deck_map_terminal')
    ITEMS['deck_map_terminal'] = 'starhaven:block/deck_map_terminal'


# ============================================================================================ output

def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def contact_sheet(images):
    scale, pad = 6, 12
    names = sorted(images)
    cols = 8
    cell_w, cell_h = 16 * scale + pad, 16 * scale + 22
    rows = (len(names) + cols - 1) // cols
    renders = []
    for name in sorted(MODELS):
        if name.endswith('_horizontal') or (name.startswith('odyssey_sign_') and name not in (
                'odyssey_sign_medical', 'odyssey_sign_hangar', 'odyssey_sign_reactor')):
            continue
        if name.startswith('odyssey_arrow_sign_') and not name.endswith('right'):
            continue
        m = MODELS[name]
        ims = {k.split('/')[-1]: images[k.split('/')[-1]] for k in m['textures'].values()}
        try:
            renders.append((name, render_model(json.loads(json.dumps(m)), ims, scale=4)))
        except Exception as e:  # noqa: BLE001
            print('render failed', name, e)
    rcols = 8
    rrows = (len(renders) + rcols - 1) // rcols
    rcell = 150
    width = max(cols * cell_w, rcols * rcell) + pad
    height = 30 + rows * cell_h + 30 + rrows * (rcell + 16) + pad
    sheet = Image.new('RGBA', (width, height), (226, 230, 234, 255))
    d = ImageDraw.Draw(sheet)
    d.text((pad, 8), 'Starhaven Stage 6 - Odyssey decor: textures at 6x, then block models (software render, '
                     'front = north, seen from the north-east)', fill=(30, 34, 40))
    for i, n in enumerate(names):
        x, y = pad + (i % cols) * cell_w, 30 + (i // cols) * cell_h
        im = images[n].resize((16 * scale, 16 * scale), Image.NEAREST)
        bg = Image.new('RGBA', im.size, (40, 44, 52, 255))
        bg.alpha_composite(im)
        sheet.paste(bg, (x, y))
        d.text((x, y + 16 * scale + 3), n.replace('odyssey_', '')[:20], fill=(30, 34, 40))
    y0 = 30 + rows * cell_h + 20
    for i, (n, im) in enumerate(renders):
        x, y = pad + (i % rcols) * rcell, y0 + (i // rcols) * (rcell + 16)
        if im.width > rcell - 8 or im.height > rcell - 8:
            k = (rcell - 8) / max(im.width, im.height)
            im = im.resize((int(im.width * k), int(im.height * k)), Image.NEAREST)
        sheet.alpha_composite(im, (x, y))
        d.text((x, y + rcell - 4), n.replace('odyssey_', '')[:22], fill=(30, 34, 40))
    path = os.path.join(DOC, 'contact_sheet_odyssey.png')
    sheet.save(path)
    print('wrote', path)


def main():
    os.makedirs(TEX, exist_ok=True)
    images = {}
    for name, fn in TEXTURES.items():
        im = fn().image()
        im.save(os.path.join(TEX, name + '.png'))
        images[name] = im
        alphas = {p[3] for p in im.get_flattened_data()}
        if name not in ('odyssey_hangar_field', 'odyssey_railing', 'odyssey_viewport') and alphas != {255}:
            print(f'  WARNING {name}: alpha values {sorted(alphas)}')
    build_models()
    for name, m in MODELS.items():
        write_json(os.path.join(ASSETS, 'models/block', name + '.json'), m)
    for name, s in STATES.items():
        write_json(os.path.join(ASSETS, 'blockstates', name + '.json'), s)
    for name, parent in ITEMS.items():
        write_json(os.path.join(ASSETS, 'models/item', name + '.json'), {'parent': parent})
    contact_sheet(images)
    print(f'{len(TEXTURES)} textures, {len(MODELS)} models, {len(STATES)} blockstates, {len(ITEMS)} items')


if __name__ == '__main__':
    main()
